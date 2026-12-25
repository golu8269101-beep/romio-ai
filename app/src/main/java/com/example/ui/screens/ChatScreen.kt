package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatMessage
import com.example.data.LocalAppLanguage
import com.example.data.PendingAttachment
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.data.UiState
import com.example.ui.components.Clay3DButton
import com.example.ui.components.ClayCard
import com.example.ui.components.RomioCharacter
import com.example.ui.components.RomioMood
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioThemeTokens
import com.example.ui.theme.RomioViolet
import com.example.util.AttachmentLoader
import kotlinx.coroutines.launch

enum class PendingChatAction {
    NONE, PHOTO, DOCUMENT, VOICE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    selectedCharacter: RomioCharacterProfile = RomioCharacters.CUTE,
    messagesState: UiState<List<ChatMessage>>,
    draftText: String,
    pendingAttachment: PendingAttachment?,
    isGenerating: Boolean,
    streamingReply: String,
    transientError: String?,
    isListening: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    speakingMessageId: String?,
    isMuted: Boolean,
    autoSpeak: Boolean,
    pendingAction: PendingChatAction,
    onPendingActionConsumed: () -> Unit,
    onBack: () -> Unit,
    onOpenCharacterPicker: () -> Unit = {},
    onNewChat: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onDraftChange: (String) -> Unit,
    onAttachmentSelected: (PendingAttachment?) -> Unit,
    onSend: (String?) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onDismissError: () -> Unit,
    onShowError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = RomioThemeTokens.colors
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                AttachmentLoader.loadImage(context, uri)
                    .onSuccess { onAttachmentSelected(it) }
                    .onFailure { onShowError(it.localizedMessage ?: "यह फ़ोटो लोड नहीं हो सकी।") }
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                AttachmentLoader.loadDocument(context, uri)
                    .onSuccess { onAttachmentSelected(it) }
                    .onFailure { onShowError(it.localizedMessage ?: "यह डॉक्यूमेंट लोड नहीं हो सका।") }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoice()
        } else {
            onShowError(context.getString(R.string.voice_permission_needed))
        }
    }

    fun triggerVoice() {
        if (isListening) {
            onStopVoice()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            onStartVoice()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(pendingAction) {
        when (pendingAction) {
            PendingChatAction.PHOTO -> {
                onPendingActionConsumed()
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
            PendingChatAction.DOCUMENT -> {
                onPendingActionConsumed()
                documentPicker.launch(
                    arrayOf("application/pdf", "text/*", "application/json", "application/xml")
                )
            }
            PendingChatAction.VOICE -> {
                onPendingActionConsumed()
                triggerVoice()
            }
            PendingChatAction.NONE -> Unit
        }
    }

    val currentMood = when {
        isListening -> RomioMood.LISTENING
        isGenerating -> RomioMood.THINKING
        speakingMessageId != null -> RomioMood.SPEAKING
        else -> RomioMood.IDLE
    }

    val statusText = when {
        isListening -> lang.pick("आपकी आवाज़ सुन रही हूँ...", "Listening...")
        isGenerating -> lang.pick("सोच रही हूँ...", "Thinking...")
        speakingMessageId != null -> lang.pick("बोल रही हूँ...", "Speaking...")
        else -> lang.pick("Gemini AI • हिन्दी", "Gemini AI • English")
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size, streamingReply.length, isGenerating) {
        val totalItems = messages.size + (if (isGenerating) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top 3D Companion Header Bar
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                cornerRadius = 26.dp,
                bevelDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    RomioCharacter(
                        character = selectedCharacter,
                        mood = currentMood,
                        rmsLevel = rmsLevel,
                        size = 50.dp
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedCharacter.displayName(lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (currentMood != RomioMood.IDLE) selectedCharacter.auraPrimary else colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onOpenCharacterPicker,
                        modifier = Modifier.testTag("chat_character_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = stringResource(R.string.char_switch),
                            tint = selectedCharacter.auraPrimary
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isMuted || !autoSpeak) {
                                if (isMuted) onToggleMute()
                                if (!autoSpeak) onToggleAutoSpeak()
                            } else {
                                onToggleMute()
                            }
                        },
                        modifier = Modifier.testTag("chat_speaker_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted || !autoSpeak) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (isMuted || !autoSpeak) R.string.cd_speaker_off else R.string.cd_speaker_on
                            ),
                            tint = if (isMuted || !autoSpeak) colors.mutedText else MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("chat_new_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.chat_new),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Error banner
            AnimatedVisibility(visible = !transientError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = transientError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_error),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Messages Area
            Box(modifier = Modifier.weight(1f)) {
                when {
                    messagesState is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    messagesState is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = messagesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    messages.isEmpty() && !isGenerating -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            RomioCharacter(
                                character = selectedCharacter,
                                mood = currentMood,
                                rmsLevel = rmsLevel,
                                size = 164.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = lang.pick(
                                    "नमस्ते! मैं ${selectedCharacter.displayGivenName(lang)} हूँ",
                                    "Hi! I'm ${selectedCharacter.displayGivenName(lang)}"
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = selectedCharacter.displayGreeting(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            val starters = if (lang == com.example.data.AppLanguage.HI) {
                                listOf(
                                    "एक प्यारी सी कहानी सुनाओ",
                                    "वीकेंड का बढ़िया प्लान बनाओ",
                                    "आसान भाषा में AI समझाओ",
                                    "जन्मदिन की प्यारी शुभकामना लिखो"
                                )
                            } else {
                                listOf(
                                    "Tell me a cute short story",
                                    "Plan a fun weekend",
                                    "Explain AI simply",
                                    "Write a birthday wish"
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                starters.forEach { starter ->
                                    ClayCard(
                                        cornerRadius = 20.dp,
                                        bevelDepth = 3.dp,
                                        onClick = { onSend(starter) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = starter,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                MessageBubble(
                                    message = msg,
                                    isSpeaking = speakingMessageId == msg.id,
                                    onToggleSpeak = { onToggleSpeak(msg.id, msg.text) },
                                    onCopy = { copyToClipboard(context, msg.text) }
                                )
                            }
                            if (isGenerating) {
                                item(key = "streaming_bubble") {
                                    if (streamingReply.isNotBlank()) {
                                        MessageBubble(
                                            message = ChatMessage(
                                                id = "streaming",
                                                role = ChatMessage.ROLE_MODEL,
                                                text = streamingReply
                                            ),
                                            isSpeaking = false,
                                            onToggleSpeak = {},
                                            onCopy = {},
                                            isStreaming = true
                                        )
                                    } else {
                                        TypingDotsBubble()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live voice listening transcript pill
            AnimatedVisibility(visible = isListening) {
                ClayCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    cornerRadius = 20.dp,
                    bevelDepth = 3.dp,
                    gradient = Brush.horizontalGradient(
                        listOf(RomioPink.copy(alpha = 0.18f), RomioViolet.copy(alpha = 0.18f))
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = RomioPink,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = partialTranscript.ifBlank { stringResource(R.string.chat_listening) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Pending attachment preview chip
            AnimatedVisibility(visible = pendingAttachment != null) {
                pendingAttachment?.let { att ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        ClayCard(
                            cornerRadius = 18.dp,
                            bevelDepth = 3.dp,
                            contentPadding = PaddingValues(start = 8.dp, top = 4.dp, bottom = 4.dp, end = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (att) {
                                    is PendingAttachment.ImageAttachment -> {
                                        AsyncImage(
                                            model = att.uri,
                                            contentDescription = att.displayName,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    is PendingAttachment.DocumentAttachment -> {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = att.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 180.dp)
                                )
                                IconButton(
                                    onClick = { onAttachmentSelected(null) },
                                    modifier = Modifier.testTag("remove_attachment_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_remove_attachment),
                                        tint = colors.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Floating 3D Composer Bar
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                cornerRadius = 28.dp,
                bevelDepth = 5.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("attach_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = stringResource(R.string.cd_attach_photo),
                            tint = RomioPink
                        )
                    }

                    IconButton(
                        onClick = {
                            documentPicker.launch(
                                arrayOf("application/pdf", "text/*", "application/json", "application/xml")
                            )
                        },
                        modifier = Modifier.testTag("attach_document_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = stringResource(R.string.cd_attach_document),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 120.dp)
                            .padding(horizontal = 4.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = lang.pick(
                                    "${selectedCharacter.displayGivenName(lang)} से कुछ भी पूछें...",
                                    "Ask ${selectedCharacter.displayGivenName(lang)} anything..."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = onDraftChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_input"),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSend(null) })
                        )
                    }

                    val showSend = draftText.isNotBlank() || pendingAttachment != null
                    if (showSend) {
                        Clay3DButton(
                            onClick = { onSend(null) },
                            enabled = !isGenerating,
                            cornerRadius = 50.dp,
                            bevelDepth = 3.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_message_button"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        val pulseScale by rememberInfiniteTransition(label = "mic_pulse")
                            .animateFloat(
                                initialValue = 1f,
                                targetValue = if (isListening) 1.1f else 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(480),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "mic_scale"
                            )
                        Clay3DButton(
                            onClick = { triggerVoice() },
                            gradStart = if (isListening) Color(0xFFF43F5E) else colors.pinkGradStart,
                            gradEnd = if (isListening) Color(0xFFBE123C) else colors.pinkGradEnd,
                            bevelColor = if (isListening) Color(0xFF881337) else colors.pinkBevel,
                            cornerRadius = 50.dp,
                            bevelDepth = 3.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(pulseScale)
                                .testTag("voice_input_button"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(
                                    if (isListening) R.string.cd_stop_listening else R.string.cd_voice_input
                                ),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    isStreaming: Boolean = false
) {
    val isUser = message.role == ChatMessage.ROLE_USER
    val colors = RomioThemeTokens.colors

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { 16 }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            ClayCard(
                modifier = Modifier.widthIn(max = 310.dp),
                cornerRadius = 22.dp,
                bevelDepth = 3.dp,
                surfaceColor = if (isUser) colors.primaryGradStart else colors.modelBubble,
                bevelColor = if (isUser) colors.primaryBevel else colors.modelBubbleBevel,
                borderColor = if (isUser) Color.White.copy(alpha = 0.35f) else colors.cardBorder,
                gradient = if (isUser) {
                    Brush.linearGradient(listOf(colors.primaryGradStart, colors.primaryGradEnd))
                } else null,
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!message.attachmentName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isUser) Color.White.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (message.attachmentType == ChatMessage.ATTACHMENT_IMAGE) {
                                    Icons.Rounded.PhotoCamera
                                } else {
                                    Icons.Rounded.Description
                                },
                                contentDescription = null,
                                tint = if (isUser) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = message.attachmentName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!isUser && !isStreaming) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                ) {
                    IconButton(
                        onClick = onToggleSpeak,
                        modifier = Modifier.testTag("tts_button_${message.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(
                                if (isSpeaking) R.string.tts_stop else R.string.tts_speak
                            ),
                            tint = if (isSpeaking) RomioPink else colors.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_button_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_message),
                            tint = colors.mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingDotsBubble() {
    val colors = RomioThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "typing")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        ClayCard(
            cornerRadius = 22.dp,
            bevelDepth = 3.dp,
            surfaceColor = colors.modelBubble,
            bevelColor = colors.modelBubbleBevel,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val scale by infinite.animateFloat(
                        initialValue = 0.65f,
                        targetValue = 1.2f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 480, delayMillis = idx * 140),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(if (idx == 1) RomioPink else RomioViolet)
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("रोमियो AI जवाब", text))
    Toast.makeText(context, context.getString(R.string.copied_toast), Toast.LENGTH_SHORT).show()
}
