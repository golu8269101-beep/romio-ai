package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.RomioAiService
import com.example.data.AppLanguage
import com.example.data.ChatMessage
import com.example.data.ChatRepository
import com.example.data.Conversation
import com.example.data.PendingAttachment
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "RomioViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class RomioViewModel(
    private val repository: ChatRepository,
    private val aiService: RomioAiService = RomioAiService()
) : ViewModel() {

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _cloudSyncEnabled = MutableStateFlow(false)
    private val _localSessionMessages = MutableStateFlow<List<ChatMessage>>(emptyList())

    private val _draftText = MutableStateFlow("")
    val draftText: StateFlow<String> = _draftText.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _transientError = MutableStateFlow<String?>(null)
    val transientError: StateFlow<String?> = _transientError.asStateFlow()

    private val _lastCompletedReply = MutableStateFlow<Pair<String, String>?>(null)
    val lastCompletedReply: StateFlow<Pair<String, String>?> = _lastCompletedReply.asStateFlow()

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        _cloudSyncEnabled
            .flatMapLatest { syncOn ->
                if (!syncOn) {
                    flowOf<UiState<List<Conversation>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeConversations()
                        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            emit(UiState.Error(rootError.message ?: "चैट लोड नहीं हो सकी।"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Success(emptyList())
            )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        _cloudSyncEnabled
            .flatMapLatest { syncOn ->
                if (!syncOn) {
                    _localSessionMessages.map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                } else {
                    _activeConversationId.flatMapLatest { convId ->
                        if (convId.isNullOrBlank()) {
                            flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
                        } else {
                            repository.observeMessages(convId)
                                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                                .catch { error ->
                                    val firestoreError = generateSequence(error) { it.cause }
                                        .filterIsInstance<FirebaseFirestoreException>()
                                        .firstOrNull()
                                    if (firestoreError == null && error is CancellationException) throw error
                                    val rootError = firestoreError ?: error
                                    emit(UiState.Error(rootError.message ?: "मैसेज लोड नहीं हो सके।"))
                                }
                        }
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Success(emptyList())
            )

    fun setCloudSyncEnabled(enabled: Boolean) {
        val wasEnabled = _cloudSyncEnabled.value
        _cloudSyncEnabled.value = enabled
        if (enabled && !wasEnabled) {
            viewModelScope.launch {
                repository.upsertUserProfile()
            }
        }
    }

    fun updateDraft(text: String) {
        _draftText.value = text
    }

    fun setAttachment(attachment: PendingAttachment?) {
        _pendingAttachment.value = attachment
    }

    fun clearError() {
        _transientError.value = null
    }

    fun showError(message: String) {
        _transientError.value = message
    }

    fun consumeLastCompletedReply() {
        _lastCompletedReply.value = null
    }

    fun startNewChat() {
        _activeConversationId.value = null
        _localSessionMessages.value = emptyList()
        _streamingReply.value = ""
        _transientError.value = null
        _pendingAttachment.value = null
    }

    fun openConversation(conversationId: String) {
        _activeConversationId.value = conversationId
        _streamingReply.value = ""
        _transientError.value = null
    }

    fun deleteConversation(conversationId: String) {
        if (!_cloudSyncEnabled.value) return
        viewModelScope.launch {
            val result = repository.deleteConversation(conversationId)
            result.onSuccess {
                if (_activeConversationId.value == conversationId) {
                    _activeConversationId.value = null
                    _streamingReply.value = ""
                }
            }.onFailure { err ->
                _transientError.value = err.localizedMessage ?: "चैट हटाई नहीं जा सकी।"
            }
        }
    }

    fun sendMessage(
        promptOverride: String? = null,
        character: RomioCharacterProfile = RomioCharacters.CUTE,
        language: AppLanguage = AppLanguage.HI
    ) {
        if (_isGenerating.value) return
        val rawPrompt = (promptOverride ?: _draftText.value).trim()
        val attachment = _pendingAttachment.value
        if (rawPrompt.isBlank() && attachment == null) return

        val displayPrompt = rawPrompt.ifBlank {
            when (attachment) {
                is PendingAttachment.ImageAttachment -> language.pick(
                    "इस फ़ोटो को समझाएं: ${attachment.displayName}",
                    "Explain this photo: ${attachment.displayName}"
                )
                is PendingAttachment.DocumentAttachment -> language.pick(
                    "इस डॉक्यूमेंट का सार बताएं: ${attachment.displayName}",
                    "Summarize this document: ${attachment.displayName}"
                )
                null -> ""
            }
        }

        val syncEnabled = _cloudSyncEnabled.value
        val priorHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()

        _draftText.value = ""
        _pendingAttachment.value = null
        _transientError.value = null
        _isGenerating.value = true
        _streamingReply.value = ""

        viewModelScope.launch {
            try {
                var convId: String? = null
                val countAfterUser = (priorHistory.size + 1).toLong()

                if (syncEnabled) {
                    convId = _activeConversationId.value ?: run {
                        val created = repository.createConversation(displayPrompt)
                        val newId = created.getOrElse { err ->
                            _transientError.value = err.localizedMessage ?: "नई चैट शुरू नहीं हो सकी।"
                            return@launch
                        }
                        _activeConversationId.value = newId
                        newId
                    }

                    repository.appendMessage(
                        conversationId = convId,
                        role = ChatMessage.ROLE_USER,
                        text = displayPrompt,
                        newMessageCount = countAfterUser,
                        attachmentName = attachment?.displayName,
                        attachmentType = attachment?.typeKey
                    ).onFailure { err ->
                        _transientError.value = err.localizedMessage ?: "मैसेज सेव नहीं हो पाया।"
                    }
                } else {
                    // Local session-only mode when Cloud Sync switch is OFF
                    _localSessionMessages.value = _localSessionMessages.value + ChatMessage(
                        id = "local_u_${UUID.randomUUID()}",
                        role = ChatMessage.ROLE_USER,
                        text = displayPrompt,
                        attachmentName = attachment?.displayName,
                        attachmentType = attachment?.typeKey
                    )
                }

                val replyText = aiService.streamReply(
                    historyMessages = priorHistory,
                    userPrompt = rawPrompt,
                    attachment = attachment,
                    character = character,
                    language = language,
                    onDelta = { partial ->
                        if (partial.isNotEmpty()) {
                            _streamingReply.value = partial
                        }
                    }
                )

                if (replyText.isNotBlank()) {
                    val savedId = if (syncEnabled && convId != null) {
                        repository.appendMessage(
                            conversationId = convId,
                            role = ChatMessage.ROLE_MODEL,
                            text = replyText,
                            newMessageCount = countAfterUser + 1L
                        ).getOrNull() ?: "latest"
                    } else {
                        val localId = "local_m_${UUID.randomUUID()}"
                        _localSessionMessages.value = _localSessionMessages.value + ChatMessage(
                            id = localId,
                            role = ChatMessage.ROLE_MODEL,
                            text = replyText
                        )
                        localId
                    }
                    _lastCompletedReply.value = savedId to replyText
                } else {
                    _transientError.value = language.pick(
                        "रोमियो से खाली जवाब मिला। कृपया फिर से पूछें।",
                        "Received an empty reply. Please try asking again."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _transientError.value = language.pick(
                    "जवाब आने में थोड़ा ज़्यादा समय लगा। कृपया फिर से कोशिश करें।",
                    "The reply took too long. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _transientError.value = e.localizedMessage
                    ?: language.pick(
                        "Gemini से जुड़ने में दिक्कत आई। कृपया फिर से कोशिश करें।",
                        "Unable to reach Gemini right now. Please try again."
                    )
            } finally {
                _streamingReply.value = ""
                _isGenerating.value = false
            }
        }
    }
}
