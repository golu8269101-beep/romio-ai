package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.AppLanguage
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val HINDI_INDIA_TAG = "hi-IN"

/**
 * Coordinates on-device SpeechRecognizer dictation (with live RMS levels) and
 * female-preferred Hindi (hi-IN) TextToSpeech replies with speaker mute toggle.
 */
class VoiceController(private val appContext: Context) {

    private val hindiLocale: Locale = Locale.forLanguageTag(HINDI_INDIA_TAG)

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var pendingAutoSpeak: Pair<String, String>? = null
    private var activeCharacter: RomioCharacterProfile = RomioCharacters.CUTE
    private var activeLanguage: AppLanguage = AppLanguage.HI

    val isSpeechAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        val result = engine.setLanguage(hindiLocale)
                        if (result == TextToSpeech.LANG_MISSING_DATA ||
                            result == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            val genericHindi = engine.setLanguage(Locale.forLanguageTag("hi"))
                            if (genericHindi == TextToSpeech.LANG_MISSING_DATA ||
                                genericHindi == TextToSpeech.LANG_NOT_SUPPORTED
                            ) {
                                Log.w(TAG, "hi-IN TTS voice unavailable; falling back to device default.")
                                engine.setLanguage(Locale.getDefault())
                            }
                        }
                        preferFemaleVoice(engine, activeLanguage, activeCharacter.voiceHintTokens)
                        engine.setPitch(activeCharacter.pitch)
                        engine.setSpeechRate(activeCharacter.speechRate)
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _speakingMessageId.value = utteranceId
                            }

                            override fun onDone(utteranceId: String?) {
                                if (_speakingMessageId.value == utteranceId) {
                                    _speakingMessageId.value = null
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                if (_speakingMessageId.value == utteranceId) {
                                    _speakingMessageId.value = null
                                }
                            }
                        })
                    }
                    _isTtsReady.value = true
                    pendingAutoSpeak?.let { (id, text) ->
                        pendingAutoSpeak = null
                        if (!_isMuted.value) {
                            speak(id, text)
                        }
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status $status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "TextToSpeech unavailable", e)
        }
    }

    fun applyLanguage(language: AppLanguage) {
        activeLanguage = language
        val engine = tts ?: return
        try {
            val targetLocale = Locale.forLanguageTag(language.speechTag)
            val result = engine.setLanguage(targetLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.setLanguage(Locale.forLanguageTag(language.code))
            }
            preferFemaleVoice(engine, language, activeCharacter.voiceHintTokens)
            engine.setPitch(activeCharacter.pitch)
            engine.setSpeechRate(activeCharacter.speechRate)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply language: ${e.message}")
        }
    }

    fun applyCharacterVoice(profile: RomioCharacterProfile) {
        activeCharacter = profile
        val engine = tts ?: return
        try {
            preferFemaleVoice(engine, activeLanguage, profile.voiceHintTokens)
            engine.setPitch(profile.pitch)
            engine.setSpeechRate(profile.speechRate)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply character voice: ${e.message}")
        }
    }

    private fun preferFemaleVoice(engine: TextToSpeech, language: AppLanguage, hints: List<String>) {
        try {
            val voices: Set<Voice> = engine.voices ?: return
            val langVoices = voices.filter { v ->
                v.locale.language.equals(language.code, ignoreCase = true)
            }
            if (langVoices.isEmpty()) return

            val matched = hints.firstNotNullOfOrNull { token ->
                langVoices.firstOrNull { v ->
                    v.name.lowercase(Locale.ROOT).contains(token) && !v.isNetworkConnectionRequired
                }
            } ?: hints.firstNotNullOfOrNull { token ->
                langVoices.firstOrNull { v ->
                    v.name.lowercase(Locale.ROOT).contains(token)
                }
            } ?: langVoices.firstOrNull { !it.isNetworkConnectionRequired }
                ?: langVoices.firstOrNull()

            if (matched != null) {
                engine.voice = matched
                Log.d(TAG, "Selected ${language.code} voice (${activeCharacter.id}): ${matched.name}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not select preferred voice: ${e.message}")
        }
    }

    fun startListening(onFinalResult: (String) -> Unit) {
        if (!isSpeechAvailable) {
            _voiceError.value = "इस डिवाइस पर वॉइस इनपुट उपलब्ध नहीं है।"
            return
        }
        stopSpeaking()
        _voiceError.value = null
        _partialText.value = ""
        _rmsLevel.value = 0f

        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            }
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Android typically emits ~ -2f..10f dB; normalize smoothly to 0f..1f.
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _partialText.value = ""
                    _rmsLevel.value = 0f
                    if (error != SpeechRecognizer.ERROR_NO_MATCH &&
                        error != SpeechRecognizer.ERROR_CLIENT
                    ) {
                        _voiceError.value = speechErrorLabel(error)
                    }
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _partialText.value = ""
                    if (text.isNotBlank()) {
                        onFinalResult(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _partialText.value = partial
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguage.speechTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, activeLanguage.speechTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer?.startListening(intent)
            _isListening.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start speech recognizer", e)
            _isListening.value = false
            _rmsLevel.value = 0f
            _voiceError.value = "वॉइस सुनना शुरू नहीं हो पाया। कृपया फिर से कोशिश करें।"
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _partialText.value = ""
        _rmsLevel.value = 0f
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        if (muted) {
            stopSpeaking()
        }
    }

    fun toggleMute() {
        setMuted(!_isMuted.value)
    }

    fun speak(messageId: String, rawText: String, forceWhenMuted: Boolean = false) {
        if (_isMuted.value && !forceWhenMuted) return
        val cleaned = cleanMarkdownForSpeech(rawText)
        if (cleaned.isBlank()) return
        if (!_isTtsReady.value || tts == null) {
            pendingAutoSpeak = messageId to cleaned
            return
        }
        _speakingMessageId.value = messageId
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun toggleSpeak(messageId: String, rawText: String) {
        if (_speakingMessageId.value == messageId) {
            stopSpeaking()
        } else {
            // Manual tap on a message's play button speaks it even if muted.
            speak(messageId, rawText, forceWhenMuted = true)
        }
    }

    fun stopSpeaking() {
        pendingAutoSpeak = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _speakingMessageId.value = null
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun cleanMarkdownForSpeech(input: String): String {
        return input
            .replace(Regex("```[\\s\\S]*?```"), " कोड ब्लॉक छोड़ दिया गया ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]+)\\*"), "$1")
            .replace(Regex("#{1,6}\\s+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3500)
    }

    private fun speechErrorLabel(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "ऑडियो रिकॉर्ड करने में दिक्कत आई। कृपया माइक जांचें।"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "बोलने के लिए माइक्रोफ़ोन की अनुमति ज़रूरी है।"
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "इंटरनेट कनेक्शन धीमा है। कृपया फिर से कोशिश करें।"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "वॉइस सेवा अभी व्यस्त है। एक पल बाद कोशिश करें।"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "कुछ सुनाई नहीं दिया। माइक दबाकर फिर बोलें।"
        else -> "आवाज़ साफ़ नहीं आई। कृपया फिर से बोलें।"
    }

    companion object {
        private const val TAG = "VoiceController"
    }
}
