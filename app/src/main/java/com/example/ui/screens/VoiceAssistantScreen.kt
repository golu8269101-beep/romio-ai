package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LocalAppLanguage
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.ui.components.Clay3DButton
import com.example.ui.components.ClayCard
import com.example.ui.components.RomioCharacter
import com.example.ui.components.RomioMood
import com.example.ui.components.VoiceEqualizerBars
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioPinkSoft
import com.example.ui.theme.RomioThemeTokens
import com.example.ui.theme.RomioViolet
import com.example.ui.theme.RomioVioletSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(
    selectedCharacter: RomioCharacterProfile = RomioCharacters.CUTE,
    isListening: Boolean,
    isGenerating: Boolean,
    isSpeaking: Boolean,
    isMuted: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    lastUserUtterance: String,
    lastAssistantReply: String,
    streamingReply: String,
    transientError: String?,
    autoStartListening: Boolean,
    onAutoStartConsumed: () -> Unit,
    onBack: () -> Unit,
    onOpenCharacterPicker: () -> Unit = {},
    onOpenChat: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onToggleMute: () -> Unit,
    onStopSpeaking: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onDismissError: () -> Unit,
    onShowError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val colors = RomioThemeTokens.colors
    val previewBackdrop = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_romio_backdrop)
    } else null

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartListening()
        } else {
            onShowError(context.getString(R.string.voice_permission_needed))
        }
    }

    fun triggerMic() {
        if (isListening) {
            onStopListening()
            return
        }
        if (isSpeaking) {
            onStopSpeaking()
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onStartListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(autoStartListening) {
        if (autoStartListening) {
            onAutoStartConsumed()
            triggerMic()
        }
    }

    val mood = when {
        isListening -> RomioMood.LISTENING
        isGenerating -> RomioMood.THINKING
        isSpeaking -> RomioMood.SPEAKING
        else -> RomioMood.HAPPY
    }

    val statusLabel = when {
        isListening -> lang.pick("आपकी आवाज़ सुन रही हूँ...", "Listening to you...")
        isGenerating -> lang.pick("सोच रही हूँ...", "Thinking...")
        isSpeaking -> lang.pick("बोल रही हूँ...", "Speaking...")
        isMuted -> lang.pick("स्पीकर बंद", "Speaker Off")
        else -> lang.pick("बोलने के लिए माइक दबाएं", "Tap mic to speak")
    }

    val statusColor = when {
        isListening -> RomioPink
        isSpeaking -> RomioVioletSoft
        isGenerating -> Color(0xFFFBBF24)
        isMuted -> colors.mutedText
        else -> MaterialTheme.colorScheme.primary
    }

    val displayReply = when {
        streamingReply.isNotBlank() -> streamingReply
        lastAssistantReply.isNotBlank() -> lastAssistantReply
        else -> selectedCharacter.displayGreeting(lang)
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_mic_pulse")
    val micRingScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.24f else if (isSpeaking) 1.1f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 600 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_ring_scale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle ambient 3D backdrop art
        AsyncImage(
            model = R.drawable.img_romio_backdrop,
            contentDescription = null,
            placeholder = previewBackdrop,
            error = previewBackdrop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (colors.isDark) 0.22f else 0.30f),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Back, Title/Status, and Speaker On/Off button
            ClayCard(
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.testTag("voice_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = selectedCharacter.displayName(lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenCharacterPicker,
                        modifier = Modifier.testTag("voice_character_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = stringResource(R.string.char_switch),
                            tint = selectedCharacter.auraPrimary
                        )
                    }
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("voice_header_speaker_toggle")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (isMuted) R.string.cd_speaker_off else R.string.cd_speaker_on
                            ),
                            tint = if (isMuted) colors.mutedText else selectedCharacter.auraPrimary
                        )
                    }
                }
            }

            // Dismissible error banner
            AnimatedVisibility(visible = !transientError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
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

            // Scrollable centerpiece: Animated 3D Female AI Character + Live Equalizer + Transcripts
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                RomioCharacter(
                    character = selectedCharacter,
                    mood = mood,
                    rmsLevel = rmsLevel,
                    size = 240.dp
                )

                VoiceEqualizerBars(
                    mood = mood,
                    rmsLevel = rmsLevel,
                    barCount = 11,
                    maxHeight = 38.dp,
                    primaryColor = selectedCharacter.auraPrimary,
                    secondaryColor = selectedCharacter.auraSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Live user speech bubble
                val userShown = if (isListening && partialTranscript.isNotBlank()) {
                    partialTranscript
                } else {
                    lastUserUtterance
                }
                if (userShown.isNotBlank()) {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        bevelDepth = 3.dp,
                        gradient = Brush.linearGradient(
                            listOf(
                                colors.primaryGradStart.copy(alpha = 0.92f),
                                colors.primaryGradEnd.copy(alpha = 0.92f)
                            )
                        ),
                        bevelColor = colors.primaryBevel,
                        borderColor = Color.White.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.voice_you_said),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = userShown,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Romio spoken Hindi reply bubble
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Column {
                        Text(
                            text = lang.pick(
                                "${selectedCharacter.displayGivenName(lang)} ने कहा",
                                "${selectedCharacter.displayGivenName(lang)} replied"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = selectedCharacter.auraPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = displayReply,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = lang.pick("ये बोलकर आज़माएं:", "Try saying:"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.mutedText
                )
                Spacer(modifier = Modifier.height(8.dp))

                val sampleCommands = if (lang == com.example.data.AppLanguage.HI) {
                    listOf(
                        "एक प्यारी कहानी सुनाओ",
                        "डार्क मोड चालू करो",
                        "लाइट मोड लगाओ",
                        "क्वीन मीरा से बात करो"
                    )
                } else {
                    listOf(
                        "Tell me a short story",
                        "Turn on dark mode",
                        "Switch to Queen Meera",
                        "Open my old chats"
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    sampleCommands.forEach { cmd ->
                        ClayCard(
                            cornerRadius = 50.dp,
                            bevelDepth = 3.dp,
                            onClick = { onQuickCommand(cmd) },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom 3D Voice Control Dock: Speaker On/Off, Big Glowing Mic, Chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Speaker On/Off 3D Button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Clay3DButton(
                        onClick = onToggleMute,
                        gradStart = if (isMuted) Color(0xFF64748B) else RomioViolet,
                        gradEnd = if (isMuted) Color(0xFF475569) else RomioPink,
                        bevelColor = if (isMuted) Color(0xFF334155) else colors.primaryBevel,
                        cornerRadius = 50.dp,
                        bevelDepth = 4.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("voice_speaker_button"),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (isMuted) R.string.cd_speaker_off else R.string.cd_speaker_on
                            ),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = stringResource(
                            if (isMuted) R.string.voice_speaker_off else R.string.voice_speaker_on
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText
                    )
                }

                // Giant Glowing 3D Microphone Orb
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        // Pulsing neon halo ring
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .scale(micRingScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            (if (isListening) Color(0xFFF43F5E) else RomioPink)
                                                .copy(alpha = if (isListening) 0.45f else 0.25f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .border(
                                    width = 2.dp,
                                    color = (if (isListening) RomioPink else RomioVioletSoft).copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                        )

                        Clay3DButton(
                            onClick = { triggerMic() },
                            gradStart = if (isListening) Color(0xFFF43F5E) else colors.primaryGradStart,
                            gradEnd = if (isListening) Color(0xFFBE123C) else colors.primaryGradEnd,
                            bevelColor = if (isListening) Color(0xFF881337) else colors.primaryBevel,
                            cornerRadius = 50.dp,
                            bevelDepth = 6.dp,
                            modifier = Modifier
                                .size(82.dp)
                                .shadow(
                                    elevation = 18.dp,
                                    shape = CircleShape,
                                    ambientColor = RomioViolet.copy(alpha = 0.5f),
                                    spotColor = RomioPink.copy(alpha = 0.6f)
                                )
                                .testTag("voice_big_mic_button"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(
                                    if (isListening) R.string.cd_stop_listening else R.string.cd_voice_input
                                ),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            if (isListening) R.string.voice_tap_to_stop else R.string.voice_tap_to_speak
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isListening) RomioPink else MaterialTheme.colorScheme.onBackground
                    )
                }

                // Jump to Full Chat 3D Button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Clay3DButton(
                        onClick = onOpenChat,
                        gradStart = colors.pinkGradStart,
                        gradEnd = colors.pinkGradEnd,
                        bevelColor = colors.pinkBevel,
                        cornerRadius = 50.dp,
                        bevelDepth = 4.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("voice_open_chat_button"),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = stringResource(R.string.voice_open_chat),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = stringResource(R.string.voice_open_chat),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText
                    )
                }
            }
        }
    }
}
