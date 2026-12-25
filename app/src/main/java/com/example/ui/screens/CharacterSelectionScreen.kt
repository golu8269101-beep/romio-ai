package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LocalAppLanguage
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.ui.components.Clay3DButton
import com.example.ui.components.ClayCard
import com.example.ui.components.RomioCharacter
import com.example.ui.components.RomioMood
import com.example.ui.theme.RomioThemeTokens

@Composable
fun CharacterSelectionScreen(
    selectedCharacter: RomioCharacterProfile,
    speakingPreviewId: String?,
    onSelectCharacter: (RomioCharacterProfile) -> Unit,
    onPreviewVoice: (RomioCharacterProfile) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val colors = RomioThemeTokens.colors
    val previewBackdrop = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_romio_backdrop)
    } else null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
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
                            modifier = Modifier.testTag("character_picker_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.pick("अपनी 7 AI दोस्त चुनें", "Choose Your 7 AI Girls"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lang.pick(
                                    "हर दोस्त का अलग नाम, आवाज़ और अंदाज़ है",
                                    "Unique name, personality & voice style"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Spotlight card for currently active 3D character
            item {
                val isPreviewSpeaking = speakingPreviewId == "preview_${selectedCharacter.id}"
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 30.dp,
                    bevelDepth = 7.dp,
                    bevelColor = colors.primaryBevel,
                    borderColor = Color.White.copy(alpha = 0.48f),
                    gradient = Brush.linearGradient(
                        colors = listOf(
                            selectedCharacter.cardGradStart,
                            selectedCharacter.cardGradEnd
                        )
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_romio_backdrop,
                            contentDescription = null,
                            placeholder = previewBackdrop,
                            error = previewBackdrop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.20f),
                            contentScale = ContentScale.Crop
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RomioCharacter(
                                character = selectedCharacter,
                                mood = if (isPreviewSpeaking) RomioMood.SPEAKING else RomioMood.HAPPY,
                                size = 128.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.24f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = selectedCharacter.sparkleColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = lang.pick("अभी चुनी हुई", "Currently Active"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = selectedCharacter.displayName(lang),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = selectedCharacter.displayGreeting(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // All 4 Character Preview Cards
            items(RomioCharacters.ALL, key = { it.id }) { profile ->
                val isSelected = profile.id == selectedCharacter.id
                val isPreviewingThis = speakingPreviewId == "preview_${profile.id}"
                CharacterPreviewCard(
                    profile = profile,
                    isSelected = isSelected,
                    isPreviewSpeaking = isPreviewingThis,
                    onSelect = { onSelectCharacter(profile) },
                    onPreviewVoice = { onPreviewVoice(profile) }
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun CharacterPreviewCard(
    profile: RomioCharacterProfile,
    isSelected: Boolean,
    isPreviewSpeaking: Boolean,
    onSelect: () -> Unit,
    onPreviewVoice: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val colors = RomioThemeTokens.colors
    val cardBorderColor = if (isSelected) profile.auraPrimary else colors.cardBorder

    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("character_card_${profile.id}"),
        cornerRadius = 28.dp,
        bevelDepth = if (isSelected) 6.dp else 4.dp,
        bevelColor = if (isSelected) profile.cardGradEnd.copy(alpha = 0.55f) else colors.cardBevel,
        borderColor = cardBorderColor,
        onClick = onSelect,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RomioCharacter(
                    character = profile,
                    mood = when {
                        isPreviewSpeaking -> RomioMood.SPEAKING
                        isSelected -> RomioMood.HAPPY
                        else -> RomioMood.IDLE
                    },
                    size = 104.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName(lang),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.englishTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = profile.auraPrimary
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(profile.auraPrimary.copy(alpha = 0.16f))
                                    .border(1.dp, profile.auraPrimary.copy(alpha = 0.5f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = profile.auraPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = lang.pick("सक्रिय", "Active"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = profile.auraPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = profile.displayPersonality(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }

            // Outfit & Voice metadata pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.55f else 0.72f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checkroom,
                        contentDescription = null,
                        tint = profile.auraPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${lang.pick("पोशाक:", "Outfit:")} ${profile.displayOutfit(lang)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = profile.auraSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${lang.pick("आवाज़:", "Voice:")} ${profile.displayVoiceStyle(lang)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action row: Voice preview + Select / Active
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Clay3DButton(
                    onClick = onPreviewVoice,
                    gradStart = if (colors.isDark) Color(0xFF3B1D5E) else Color(0xFFF5F0FF),
                    gradEnd = if (colors.isDark) Color(0xFF581C87) else Color(0xFFFCE7F3),
                    bevelColor = if (colors.isDark) Color(0xFF1E1033) else Color(0xFFD8B4FE),
                    contentColor = if (colors.isDark) Color.White else Color(0xFF5B21B6),
                    cornerRadius = 18.dp,
                    bevelDepth = 3.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("character_preview_voice_${profile.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = if (isPreviewSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isPreviewSpeaking) lang.pick("रोकें", "Stop")
                        else lang.pick("आवाज़ सुनें", "Preview Voice"),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                Clay3DButton(
                    onClick = onSelect,
                    gradStart = profile.cardGradStart,
                    gradEnd = profile.cardGradEnd,
                    bevelColor = if (colors.isDark) Color(0xFF1E0B33) else profile.cardGradEnd.copy(alpha = 0.72f),
                    contentColor = Color.White,
                    cornerRadius = 18.dp,
                    bevelDepth = if (isSelected) 2.dp else 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("character_select_${profile.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isSelected) lang.pick("सक्रिय", "Active") else lang.pick("चुनें", "Select"),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
