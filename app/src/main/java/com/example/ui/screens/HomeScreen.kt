package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.Conversation
import com.example.data.LocalAppLanguage
import com.example.data.LocalCharacterAnimationEnabled
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.data.UiState
import com.example.ui.components.ClayCard
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioThemeTokens
import com.example.ui.theme.RomioViolet
import com.example.ui.theme.RomioVioletSoft
import com.example.ui.theme.ThemeMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private data class NeonActionTile(
    val label: String,
    val icon: ImageVector,
    val iconTint: Color,
    val tag: String,
    val onClick: () -> Unit,
    val activeBadge: Boolean = false
)

/**
 * Purple Neon 3D Home Screen styled directly after the user's reference image:
 * - Glowing heart + golden-crowned "Romio AI" header with language switch & Settings orb
 * - Split Hero Stage with large glowing selected 3D girl portrait + floating speech bubble on the left
 *   and live chat bubbles + working mini voice-message waveform preview on the right
 * - Interactive 7-character jewel strip keeping all 7 selectable 3D AI girls visible together
 * - 3x2 translucent purple-pink neon glass action grid (AI Chat, Voice Chat, Photo, Document, Theme, Screen Lock)
 * - Giant pulsing glowing Neon Microphone "Tap to Talk" button flanked by audio waveforms
 * - Floating pill "Ask Romio AI..." quick-ask bar
 */
@Composable
fun HomeScreen(
    userName: String,
    themeMode: ThemeMode,
    selectedCharacter: RomioCharacterProfile = RomioCharacters.CUTE,
    conversationsState: UiState<List<Conversation>>,
    privacyLockEnabled: Boolean = false,
    isSpeakingGreeting: Boolean = false,
    lastAssistantReply: String = "",
    onToggleLanguage: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenCharacterPicker: () -> Unit = {},
    onSelectCharacter: (RomioCharacterProfile) -> Unit = {},
    onCharacterVoiceChat: (RomioCharacterProfile) -> Unit = {},
    onPreviewActiveGreeting: () -> Unit = {},
    onOpenPrivacyLock: () -> Unit = {},
    onStartNewChat: (String?) -> Unit,
    onStartVoiceChat: () -> Unit,
    onStartPhotoChat: () -> Unit,
    onStartDocChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val colors = RomioThemeTokens.colors
    val firstName = userName.trim().substringBefore(" ").ifBlank { lang.pick("दोस्त", "Friend") }
    var quickPrompt by remember { mutableStateOf("") }

    val previewBackdrop = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_romio_backdrop)
    } else null

    val animEnabled = LocalCharacterAnimationEnabled.current
    val infinite = rememberInfiniteTransition(label = "neon_home_anim")
    val animFloatY by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = selectedCharacter.bobDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_float"
    )
    val animMicPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse"
    )
    val animWavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_wave_phase"
    )
    val floatY = if (animEnabled) animFloatY else 0f
    val micPulse = if (animEnabled) animMicPulse else 1f
    val wavePhase = if (animEnabled) animWavePhase else 0.6f

    val actionTiles = listOf(
        NeonActionTile(
            label = lang.pick("AI चैट\nअसिस्टेंट", "AI Chat\nAssistant"),
            icon = Icons.Rounded.ChatBubble,
            iconTint = Color(0xFF67E8F9),
            tag = "neon_action_chat",
            onClick = { onStartNewChat(null) }
        ),
        NeonActionTile(
            label = lang.pick("वॉइस\nचैट", "Voice\nChat"),
            icon = Icons.Rounded.Mic,
            iconTint = Color(0xFF38BDF8),
            tag = "neon_action_voice",
            onClick = onStartVoiceChat
        ),
        NeonActionTile(
            label = lang.pick("फ़ोटो\nविज़न", "Upload\nPhoto"),
            icon = Icons.Rounded.Image,
            iconTint = Color(0xFF60A5FA),
            tag = "neon_action_photo",
            onClick = onStartPhotoChat
        ),
        NeonActionTile(
            label = lang.pick("डॉक्यूमेंट\nरीडर", "Upload\nDocument"),
            icon = Icons.Rounded.Description,
            iconTint = Color(0xFF34D399),
            tag = "neon_action_doc",
            onClick = onStartDocChat
        ),
        NeonActionTile(
            label = lang.pick("थीम\nबदलें", "Change\nTheme"),
            icon = Icons.Rounded.Palette,
            iconTint = Color(0xFFFBBF24),
            tag = "neon_action_theme",
            onClick = onToggleTheme
        ),
        NeonActionTile(
            label = lang.pick("स्क्रीन\nलॉक", "Screen\nLock"),
            icon = if (privacyLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            iconTint = Color(0xFFE879F9),
            tag = "neon_action_lock",
            onClick = onOpenPrivacyLock,
            activeBadge = privacyLockEnabled
        )
    )

    val heroBgBrush = if (colors.isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF1A0738), Color(0xFF36106B), Color(0xFF280B4D), Color(0xFF140529))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFF4C1D95), Color(0xFF7E22CE), Color(0xFF9333EA), Color(0xFF581C87))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(heroBgBrush)
    ) {
        // Subtle ambient room artwork + glowing bokeh hearts
        AsyncImage(
            model = R.drawable.img_romio_backdrop,
            contentDescription = null,
            placeholder = previewBackdrop,
            error = previewBackdrop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.22f),
            contentScale = ContentScale.Crop
        )

        NeonHeartsBackdrop(modifier = Modifier.fillMaxSize())

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Glowing Heart + Golden Crown "Romio AI" Header + Language Switch + Settings Orb
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Glowing neon pink heart icon
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(14.dp, CircleShape, ambientColor = RomioPink, spotColor = Color(0xFFE879F9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFF472B6),
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Box {
                            Text(
                                text = "Romio AI",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            // Playful tilted golden crown above "AI"
                            GoldenCrownIcon(
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-10).dp)
                                    .rotate(18f)
                            )
                        }
                        Text(
                            text = lang.pick("आपकी पर्सनल AI दोस्त", "Your Personal AI Friend"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF5D0FE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Compact HI / EN Language Toggle Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF2E1065).copy(alpha = 0.72f))
                            .border(1.2.dp, Color(0xFFE879F9).copy(alpha = 0.7f), RoundedCornerShape(50))
                            .clickable(onClick = onToggleLanguage)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("home_language_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (lang == AppLanguage.HI) "हिं | EN" else "EN | हिं",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Glowing Circular Settings Button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(12.dp, CircleShape, ambientColor = RomioPink, spotColor = RomioViolet)
                            .clip(CircleShape)
                            .background(Color(0xFF3B0764).copy(alpha = 0.72f))
                            .border(1.5.dp, Color(0xFFF0ABFC).copy(alpha = 0.75f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = lang.pick("सेटिंग्स", "Settings"),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // 2. Hero Split Stage: Glowing 3D Girl Portrait (left) + Live Chat Bubbles & Voice Card (right)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT: Active Selected 3D Character Portrait with Speech Bubble
                    Box(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        selectedCharacter.auraPrimary.copy(alpha = 0.55f),
                                        selectedCharacter.auraSecondary.copy(alpha = 0.35f),
                                        Color(0xFF1E0B3B).copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .border(
                                width = 1.6.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFF0ABFC), selectedCharacter.auraPrimary, Color(0xFFA855F7))
                                ),
                                shape = RoundedCornerShape(26.dp)
                            )
                            .clickable { onCharacterVoiceChat(selectedCharacter) }
                            .testTag("home_hero_character_card")
                    ) {
                        Crossfade(
                            targetState = selectedCharacter.drawableRes,
                            animationSpec = tween(380),
                            label = "hero_portrait_fade"
                        ) { resId ->
                            AsyncImage(
                                model = resId,
                                contentDescription = selectedCharacter.displayName(lang),
                                placeholder = previewBackdrop,
                                error = previewBackdrop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offsetY(floatY * 0.5f),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Soft purple neon bottom scrim for floating speech bubble readability
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xDD230A44))
                                    )
                                )
                        )

                        // Floating "I'm {name}" glass speech pill
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xAA260C47))
                                .border(1.dp, Color(0xFFF0ABFC).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = lang.pick(
                                    "मैं ${selectedCharacter.displayGivenName(lang)} हूँ ❤️",
                                    "I'm ${selectedCharacter.displayGivenName(lang)} ❤️"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = selectedCharacter.displayTagline(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = Color(0xFFF5D0FE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // RIGHT: Live Mini Chat Preview + Audio Waveform Message
                    Column(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        // Bubble 1: AI greeting bubble
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable { onStartNewChat(null) }
                        ) {
                            MiniAvatar(resId = selectedCharacter.drawableRes, borderColor = selectedCharacter.auraPrimary)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                                    .background(Color.White.copy(alpha = 0.94f))
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = lang.pick(
                                        "नमस्ते $firstName! ❤️\nआज क्या मदद करूँ?",
                                        "Hello $firstName! ❤️\nHow can I help?"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2E1065),
                                    lineHeight = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Bubble 2: Purple neon user bubble with double checks
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                                    .background(
                                        Brush.linearGradient(listOf(Color(0xFF9333EA), Color(0xFFEC4899)))
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        onStartNewChat(
                                            lang.pick("अपने बारे में बताओ", "Tell me about Romio AI")
                                        )
                                    }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = lang.pick("रोमियो AI क्या है?", "Tell me about Romio?"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(top = 1.dp, end = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = null,
                                    tint = Color(0xFFF5D0FE),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        // Bubble 3: Compact AI reply snippet
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable { onStartNewChat(null) }
                        ) {
                            MiniAvatar(resId = selectedCharacter.drawableRes, borderColor = selectedCharacter.auraSecondary)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                                    .background(Color.White.copy(alpha = 0.92f))
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = lastAssistantReply.ifBlank { selectedCharacter.displayGreeting(lang) },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2E1065),
                                    lineHeight = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Bubble 4: Real playable mini voice message waveform pill!
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.92f))
                                .border(1.dp, Color(0xFFE879F9).copy(alpha = 0.6f), RoundedCornerShape(50))
                                .clickable(onClick = onPreviewActiveGreeting)
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                .testTag("home_voice_preview_pill")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(RomioViolet, RomioPink))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingGreeting) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = lang.pick("आवाज़ सुनें", "Play greeting"),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            MiniWaveformBars(
                                phase = wavePhase,
                                isPlaying = isSpeakingGreeting,
                                barCount = 12,
                                activeColor = RomioViolet,
                                secondaryColor = RomioPink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "0:05",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = Color(0xFF4C1D95),
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. ALL 7 Selectable 3D AI Girl Characters Jewel Bar (All 7 visible together!)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF280D4F).copy(alpha = 0.68f))
                        .border(1.dp, Color(0xFFE879F9).copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = lang.pick("7 AI दोस्त • टैप करके बदलें", "7 AI Girls • Tap to Switch"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF5D0FE)
                        )
                        Text(
                            text = lang.pick("सब देखें", "See All"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24),
                            modifier = Modifier
                                .clickable(onClick = onOpenCharacterPicker)
                                .padding(horizontal = 4.dp)
                                .testTag("home_see_all_characters")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RomioCharacters.ALL.forEach { profile ->
                            val isSelected = profile.id == selectedCharacter.id
                            CharacterJewelOrb(
                                profile = profile,
                                isSelected = isSelected,
                                lang = lang,
                                onClick = { onSelectCharacter(profile) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 4. Exact 3×2 Purple Neon Glass Action Grid matching the reference image
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actionTiles.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tile ->
                                NeonGlassActionCard(
                                    tile = tile,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Giant Pulsing Neon Microphone "Tap to Talk" Orb flanked by Glowing Waveforms
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        MiniWaveformBars(
                            phase = wavePhase,
                            isPlaying = true,
                            barCount = 7,
                            activeColor = Color(0xFFF472B6),
                            secondaryColor = Color(0xFFA855F7),
                            maxHeight = 28.dp
                        )

                        Box(contentAlignment = Alignment.Center) {
                            // Outer pulsing neon halo ring
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(micPulse)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(0xFFEC4899).copy(alpha = 0.42f),
                                                Color(0xFF7C3AED).copy(alpha = 0.25f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = Color(0xFFF0ABFC).copy(alpha = 0.72f),
                                        shape = CircleShape
                                    )
                            )

                            // Core glowing 3D mic button
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .shadow(
                                        elevation = 20.dp,
                                        shape = CircleShape,
                                        ambientColor = Color(0xFF7C3AED),
                                        spotColor = Color(0xFFEC4899)
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF6366F1), Color(0xFF9333EA), Color(0xFFEC4899))
                                        )
                                    )
                                    .border(2.5.dp, Color.White.copy(alpha = 0.88f), CircleShape)
                                    .clickable(onClick = onStartVoiceChat)
                                    .testTag("home_big_neon_mic"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = lang.pick("बोलने के लिए टैप करें", "Tap to Talk"),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        MiniWaveformBars(
                            phase = wavePhase + 1.2f,
                            isPlaying = true,
                            barCount = 7,
                            activeColor = Color(0xFFA855F7),
                            secondaryColor = Color(0xFFF472B6),
                            maxHeight = 28.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = lang.pick("बोलने के लिए टैप करें", "Tap to Talk"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // 6. Bottom Floating Neon Pill Quick-Ask Input Bar ("Ask Romio AI...")
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF5F0FF).copy(alpha = 0.94f))
                        .border(
                            width = 1.8.dp,
                            brush = Brush.linearGradient(listOf(Color(0xFFF472B6), Color(0xFF9333EA))),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(start = 14.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SentimentSatisfiedAlt,
                        contentDescription = null,
                        tint = Color(0xFF6D28D9),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (quickPrompt.isEmpty()) {
                            Text(
                                text = lang.pick(
                                    "${selectedCharacter.displayGivenName(lang)} से कुछ भी पूछें...",
                                    "Ask ${selectedCharacter.displayGivenName(lang)} AI..."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF6D28D9).copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = quickPrompt,
                            onValueChange = { quickPrompt = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF23103A)),
                            cursorBrush = SolidColor(RomioViolet),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                val text = quickPrompt.trim()
                                quickPrompt = ""
                                onStartNewChat(text.ifBlank { null })
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_quick_ask_input")
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFEC4899))))
                            .clickable {
                                val text = quickPrompt.trim()
                                quickPrompt = ""
                                onStartNewChat(text.ifBlank { null })
                            }
                            .testTag("home_quick_ask_send"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = lang.pick("भेजें", "Send"),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 7. Recent Cloud-Synced Chats (scroll down to browse seamlessly)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lang.pick("हाल की चैट (Cloud Sync)", "Recent Cloud Chats"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (conversationsState is UiState.Success && conversationsState.data.isNotEmpty()) {
                        Text(
                            text = lang.pick("सभी देखें", "See All"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF9A8D4),
                            modifier = Modifier
                                .clickable(onClick = onOpenHistory)
                                .padding(4.dp)
                                .testTag("home_see_all_chats")
                        )
                    }
                }
            }

            when (conversationsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFFF472B6), modifier = Modifier.size(28.dp))
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = conversationsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val recents = conversationsState.data.take(3)
                    if (recents.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF2A0F52).copy(alpha = 0.72f))
                                    .border(1.dp, Color(0xFFE879F9).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                    .clickable { onStartNewChat(null) }
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = lang.pick(
                                        "अभी कोई चैट नहीं है। ${selectedCharacter.displayGivenName(lang)} से पहली बात शुरू करें!",
                                        "No chats yet. Start your first chat with ${selectedCharacter.displayGivenName(lang)}!"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF5D0FE)
                                )
                            }
                        }
                    } else {
                        items(recents, key = { it.id }) { conv ->
                            ConversationRowCard(
                                conversation = conv,
                                onClick = { onOpenConversation(conv.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }
}

@Composable
private fun CharacterJewelOrb(
    profile: RomioCharacterProfile,
    isSelected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else if (isSelected) 1.12f else 1f,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.65f),
        label = "jewel_scale_${profile.id}"
    )

    Column(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = profile.displayName(lang) }
            .testTag("home_character_${profile.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .scale(scale)
                .size(if (isSelected) 42.dp else 36.dp)
                .shadow(
                    elevation = if (isSelected) 10.dp else 3.dp,
                    shape = CircleShape,
                    ambientColor = profile.auraPrimary,
                    spotColor = profile.auraSecondary
                )
                .clip(CircleShape)
                .border(
                    width = if (isSelected) 2.5.dp else 1.2.dp,
                    brush = Brush.linearGradient(
                        if (isSelected) listOf(Color(0xFFFDE047), profile.auraPrimary, Color.White)
                        else listOf(profile.auraPrimary.copy(alpha = 0.85f), Color.White.copy(alpha = 0.5f))
                    ),
                    shape = CircleShape
                )
        ) {
            AsyncImage(
                model = profile.drawableRes,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = profile.displayShortName(lang),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (isSelected) Color(0xFFFDE047) else Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NeonGlassActionCard(
    tile: NeonActionTile,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 460f, dampingRatio = 0.65f),
        label = "tile_scale_${tile.tag}"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .height(78.dp)
            .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = Color(0xFF9333EA), spotColor = Color(0xFFEC4899))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF5B21B6).copy(alpha = 0.62f),
                        Color(0xFF3B0764).copy(alpha = 0.78f)
                    )
                )
            )
            .border(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF0ABFC).copy(alpha = 0.85f), Color(0xFFEC4899).copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = tile.onClick
            )
            .testTag(tile.tag),
        contentAlignment = Alignment.Center
    ) {
        if (tile.activeBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF34D399))
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = tile.label.replace("\n", " "),
                tint = tile.iconTint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = tile.label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun MiniAvatar(resId: Int, borderColor: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .border(1.2.dp, borderColor, CircleShape)
    ) {
        AsyncImage(
            model = resId,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun MiniWaveformBars(
    phase: Float,
    isPlaying: Boolean,
    barCount: Int,
    activeColor: Color,
    secondaryColor: Color,
    maxHeight: androidx.compose.ui.unit.Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val mid = (barCount - 1) / 2f
        for (i in 0 until barCount) {
            val bias = 1f - (abs(i - mid) / (mid + 1f)) * 0.55f
            val wave = if (isPlaying) (sin(phase + i * 0.9f) * 0.5f + 0.5f) else 0.3f
            val fraction = (0.22f + wave * 0.72f * bias).coerceIn(0.18f, 1f)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(maxHeight * fraction)
                    .clip(RoundedCornerShape(50))
                    .background(if (i % 2 == 0) activeColor else secondaryColor)
            )
        }
    }
}

@Composable
private fun GoldenCrownIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.85f)
            lineTo(w * 0.02f, h * 0.25f)
            lineTo(w * 0.30f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.98f, h * 0.25f)
            lineTo(w * 0.92f, h * 0.85f)
            close()
        }
        drawPath(path = path, color = Color(0xFFFDE047))
    }
}

@Composable
private fun NeonHeartsBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55EC4899), Color.Transparent),
                center = Offset(w * 0.18f, h * 0.16f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.18f, h * 0.16f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44A855F7), Color.Transparent),
                center = Offset(w * 0.86f, h * 0.62f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.86f, h * 0.62f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33F472B6), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.88f),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(w * 0.5f, h * 0.88f)
        )
    }
}

private fun Modifier.offsetY(yDp: Float): Modifier =
    this.offset(y = yDp.dp)

@Composable
fun ConversationRowCard(
    conversation: Conversation,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = RomioThemeTokens.colors
    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("conversation_card_${conversation.id}"),
        cornerRadius = 22.dp,
        bevelDepth = 4.dp,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                colors.primaryGradStart.copy(alpha = 0.18f),
                                colors.primaryGradEnd.copy(alpha = 0.22f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = conversation.preview.ifBlank { "${conversation.messageCount} मैसेज" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
