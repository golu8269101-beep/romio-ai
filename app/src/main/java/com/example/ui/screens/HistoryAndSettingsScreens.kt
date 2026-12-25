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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.Conversation
import com.example.data.LocalAppLanguage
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
import com.example.ui.theme.ThemeMode

@Composable
fun HistoryScreen(
    selectedCharacter: RomioCharacterProfile = RomioCharacters.CUTE,
    conversationsState: UiState<List<Conversation>>,
    onOpenConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val colors = RomioThemeTokens.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.history_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.history_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                    Clay3DButton(
                        onClick = onNewChat,
                        cornerRadius = 20.dp,
                        bevelDepth = 3.dp,
                        modifier = Modifier.testTag("history_new_chat_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.history_new), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when (conversationsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        ClayCard(
                            modifier = Modifier.fillMaxWidth(),
                            surfaceColor = MaterialTheme.colorScheme.errorContainer,
                            bevelColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = conversationsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val itemsList = conversationsState.data
                    if (itemsList.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                RomioCharacter(
                                    character = selectedCharacter,
                                    mood = RomioMood.IDLE,
                                    size = 140.dp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.home_no_chats),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = lang.pick(
                                        "पुरानी चैट सेव करने के लिए सेटिंग्स डैशबोर्ड से Cloud Sync चालू करें।",
                                        "Turn on Cloud Sync from the Settings Dashboard to save chat history."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(itemsList, key = { it.id }) { conv ->
                            ConversationRowCard(
                                conversation = conv,
                                onClick = { onOpenConversation(conv.id) },
                                trailing = {
                                    IconButton(
                                        onClick = { onDeleteConversation(conv.id) },
                                        modifier = Modifier.testTag("delete_conversation_${conv.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_conversation),
                                            tint = colors.mutedText
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun SettingsScreen(
    displayName: String,
    email: String,
    photoUrl: String?,
    themeMode: ThemeMode,
    autoSpeak: Boolean,
    privacyLockEnabled: Boolean = false,
    activeFeatureCount: Int = 0,
    screenControlActive: Boolean = false,
    screenControlEmergencyStopped: Boolean = false,
    selectedCharacter: RomioCharacterProfile = RomioCharacters.CUTE,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onOpenFeatureDashboard: () -> Unit = {},
    onOpenScreenControl: () -> Unit = {},
    onOpenPrivacyLockSetup: () -> Unit = {},
    onOpenPrivacyLockDisable: () -> Unit = {},
    onOpenCharacterPicker: () -> Unit = {},
    onThemeChange: (ThemeMode) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val colors = RomioThemeTokens.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            // User profile card
            ClayCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                bevelDepth = 5.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(RomioViolet, RomioPink)))
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = displayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { "रोमियो के दोस्त" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (email.isNotBlank()) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Dedicated 12-switch Hindi Feature Control Dashboard card
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_feature_dashboard_card"),
                cornerRadius = 26.dp,
                bevelDepth = 5.dp,
                gradient = Brush.linearGradient(listOf(colors.primaryGradStart, colors.primaryGradEnd)),
                bevelColor = colors.primaryBevel,
                borderColor = Color.White.copy(alpha = 0.45f),
                onClick = onOpenFeatureDashboard,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "फीचर कंट्रोल डैशबोर्ड",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "फीचर कंट्रोल डैशबोर्ड (12 स्विच)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$activeFeatureCount / 12 फीचर चालू • अपनी इच्छा से नियंत्रित करें",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "डैशबोर्ड खोलें",
                        tint = Color.White
                    )
                }
            }

            // Full Android Screen Control panel card
            ClayCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_screen_control_card"),
                cornerRadius = 24.dp,
                bevelDepth = 4.dp,
                borderColor = when {
                    screenControlEmergencyStopped -> Color(0xFFEF4444).copy(alpha = 0.65f)
                    screenControlActive -> Color(0xFF10B981).copy(alpha = 0.65f)
                    else -> RomioPink.copy(alpha = 0.45f)
                },
                onClick = onOpenScreenControl,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    screenControlEmergencyStopped -> Color(0xFFEF4444).copy(alpha = 0.18f)
                                    screenControlActive -> Color(0xFF10B981).copy(alpha = 0.18f)
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = "फ़ुल Android स्क्रीन कंट्रोल",
                            tint = when {
                                screenControlEmergencyStopped -> Color(0xFFEF4444)
                                screenControlActive -> Color(0xFF10B981)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "फ़ुल Android स्क्रीन कंट्रोल",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                screenControlEmergencyStopped -> "इमरजेंसी स्टॉप सक्रिय • रीसेट करने के लिए खोलें"
                                screenControlActive -> "चालू — आपकी अनुमति से स्क्रीन नियंत्रण सक्रिय"
                                else -> "बंद — टैप, स्क्रॉल, स्क्रीन रीडिंग व इमरजेंसी स्टॉप"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "स्क्रीन कंट्रोल खोलें",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Active AI character picker card
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.char_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ClayCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_character_picker_card"),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    borderColor = selectedCharacter.auraPrimary.copy(alpha = 0.5f),
                    onClick = onOpenCharacterPicker,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RomioCharacter(
                            character = selectedCharacter,
                            mood = RomioMood.HAPPY,
                            size = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedCharacter.displayName(lang),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedCharacter.displayVoiceStyle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = selectedCharacter.auraPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.char_switch),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Language selector (Hindi default / English)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lang.pick("भाषा (Language)", "Language (भाषा)"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeOptionCard(
                        title = "हिन्दी (hi-IN)",
                        icon = Icons.Rounded.Translate,
                        selected = lang == AppLanguage.HI,
                        onClick = { onLanguageChange(AppLanguage.HI) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lang_hindi_button")
                    )
                    ThemeOptionCard(
                        title = "English",
                        icon = Icons.Rounded.Translate,
                        selected = lang == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lang_english_button")
                    )
                }
            }

            // In-App Privacy Lock card
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lang.pick("प्राइवेसी लॉक", "Privacy Lock"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ClayCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_privacy_lock_card"),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    onClick = {
                        if (privacyLockEnabled) onOpenPrivacyLockDisable() else onOpenPrivacyLockSetup()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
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
                                    if (privacyLockEnabled) Color(0xFF10B981).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (privacyLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (privacyLockEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.pick(
                                    if (privacyLockEnabled) "4-अंकों का PIN लॉक चालू है" else "ऐप PIN लॉक सेट करें",
                                    if (privacyLockEnabled) "4-Digit PIN Lock Active" else "Enable App PIN Lock"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = lang.pick(
                                    if (privacyLockEnabled) "बंद करने के लिए टैप करें" else "अपनी चैट को सुरक्षित रखें",
                                    if (privacyLockEnabled) "Tap to verify and disable" else "Protect your private chats"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeOptionCard(
                        title = stringResource(R.string.theme_system),
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeChange(ThemeMode.SYSTEM) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_system_button")
                    )
                    ThemeOptionCard(
                        title = stringResource(R.string.theme_light),
                        icon = Icons.Rounded.LightMode,
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeChange(ThemeMode.LIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_light_button")
                    )
                    ThemeOptionCard(
                        title = stringResource(R.string.theme_dark),
                        icon = Icons.Rounded.DarkMode,
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onThemeChange(ThemeMode.DARK) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_dark_button")
                    )
                }
            }

            // Voice settings
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_voice),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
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
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_auto_speak),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_auto_speak_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText
                            )
                        }
                        Switch(
                            checked = autoSpeak,
                            onCheckedChange = onAutoSpeakChange,
                            modifier = Modifier.testTag("auto_speak_switch"),
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = RomioPink,
                                checkedThumbColor = Color.White
                            )
                        )
                    }
                }
            }

            // Account note for Email/Phone OTP
            ClayCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                bevelDepth = 4.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.settings_account),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.auth_provider_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }
            }

            Clay3DButton(
                onClick = onSignOut,
                gradStart = Color(0xFFF43F5E),
                gradEnd = Color(0xFFBE185D),
                bevelColor = Color(0xFF881337),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button"),
                contentPadding = PaddingValues(vertical = 15.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.settings_sign_out),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RomioThemeTokens.colors
    ClayCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        bevelDepth = if (selected) 5.dp else 3.dp,
        gradient = if (selected) {
            Brush.linearGradient(listOf(colors.primaryGradStart, colors.primaryGradEnd))
        } else null,
        bevelColor = if (selected) colors.primaryBevel else colors.cardBevel,
        borderColor = if (selected) Color.White.copy(alpha = 0.45f) else colors.cardBorder,
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
