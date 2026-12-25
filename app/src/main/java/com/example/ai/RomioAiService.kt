package com.example.ai

import android.util.Log
import com.example.data.AppLanguage
import com.example.data.ChatMessage
import com.example.data.PendingAttachment
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "RomioAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SHARED_HINDI_GUIDELINES =
    "यूज़र चाहे शुद्ध हिन्दी, आसान हिंग्लिश, या अंग्रेज़ी में पूछें, हमेशा सरल, स्वाभाविक भारतीय हिन्दी (देवनागरी, hi-IN) में ही उत्तर दें। " +
        "जब यूज़र फ़ोटो या डॉक्यूमेंट भेजें, तो उसे ध्यान से समझकर साफ़ व उपयोगी बातें बताएं।"

private const val SHARED_ENGLISH_GUIDELINES =
    "Always reply in natural, friendly, easy-to-read English suitable for a mobile AI companion. " +
        "When the user attaches a photo or document, analyze it carefully and explain the key points clearly."

class RomioAiService {

    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun getOrCreateModel(
        modelName: String,
        level: ThinkingLevel,
        character: RomioCharacterProfile,
        language: AppLanguage
    ): GenerativeModel {
        val key = "$modelName:${character.id}:${language.code}"
        val guideline = if (language == AppLanguage.HI) SHARED_HINDI_GUIDELINES else SHARED_ENGLISH_GUIDELINES
        return modelCache.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                },
                systemInstruction = content {
                    text("${character.systemInstruction(language)}\n$guideline")
                }
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        character: RomioCharacterProfile,
        language: AppLanguage,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = getOrCreateModel("gemini-4-hydrogen", ThinkingLevel.LOW, character, language)
        val fallback = getOrCreateModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, character, language)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachment: PendingAttachment?,
        character: RomioCharacterProfile = RomioCharacters.CUTE,
        language: AppLanguage = AppLanguage.HI,
        onDelta: (String) -> Unit
    ): String {
        val sdkHistory = historyMessages
            .takeLast(20)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == ChatMessage.ROLE_MODEL) "model" else "user"
                content(role) {
                    text(msg.text)
                }
            }

        val promptContent = content("user") {
            when (attachment) {
                is PendingAttachment.ImageAttachment -> {
                    image(attachment.bitmap)
                }
                is PendingAttachment.DocumentAttachment -> {
                    val bytes = attachment.bytes
                    if (bytes != null && attachment.mimeType == "application/pdf") {
                        inlineData(bytes, "application/pdf")
                    } else if (!attachment.textContent.isNullOrBlank()) {
                        val header = language.pick(
                            "संलग्न डॉक्यूमेंट (${attachment.displayName}):\n",
                            "Attached document (${attachment.displayName}):\n"
                        )
                        text(header + attachment.textContent.take(24_000) + "\n\n")
                    }
                }
                null -> Unit
            }
            val effectivePrompt = userPrompt.trim().ifBlank {
                when (attachment) {
                    is PendingAttachment.ImageAttachment -> language.pick(
                        "कृपया इस फ़ोटो को देखकर सरल हिन्दी में विस्तार से समझाएं।",
                        "Please analyze this photo and explain it clearly in English."
                    )
                    is PendingAttachment.DocumentAttachment -> language.pick(
                        "कृपया इस डॉक्यूमेंट का सार सरल हिन्दी में बताएं।",
                        "Please summarize this document clearly in English."
                    )
                    null -> language.pick("नमस्ते!", "Hello!")
                }
            }
            text(effectivePrompt)
        }

        return runWithFallback(character, language) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            onDelta("")
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onDelta(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
