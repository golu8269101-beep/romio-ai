package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.RomioFeatureKey
import com.example.data.RomioFeatureSettings
import com.example.ui.components.Clay3DButton
import com.example.ui.components.ClayCard
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioThemeTokens
import com.example.ui.theme.RomioViolet

private data class FeatureItemSpec(
    val key: RomioFeatureKey,
    val titleHi: String,
    val subtitleHi: String,
    val icon: ImageVector,
    val accentColor: Color,
    val checked: Boolean,
    val permissionNoteHi: String? = null,
    val needsAccessibilityConsent: Boolean = false,
    val needsBackgroundVoiceNotice: Boolean = false
)

/**
 * Dedicated Hindi Settings Dashboard with 12 individual ON/OFF switches.
 * Every feature defaults to OFF and requires explicit user permission/consent before enabling.
 * Turning any switch OFF stops that feature immediately.
 */
@Composable
fun SettingsDashboardScreen(
    settings: RomioFeatureSettings,
    onToggleFeature: (RomioFeatureKey, Boolean) -> Unit,
    onDisableAll: () -> Unit,
    onOpenScreenControl: () -> Unit = {},
    onBack: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = RomioThemeTokens.colors

    var consentDialogItem by remember { mutableStateOf<FeatureItemSpec?>(null) }
    var pendingPermissionKey by remember { mutableStateOf<RomioFeatureKey?>(null) }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val key = pendingPermissionKey
        pendingPermissionKey = null
        if (key != null) {
            if (granted) {
                onToggleFeature(key, true)
                onShowNotice("अनुमति मिल गई — फीचर चालू कर दिया गया है।")
            } else {
                onToggleFeature(key, false)
                onShowNotice("अनुमति नहीं मिली, इसलिए फीचर बंद रखा गया है।")
            }
        }
    }

    fun isPermissionGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun handleSwitchRequest(item: FeatureItemSpec, targetEnabled: Boolean) {
        if (!targetEnabled) {
            // Immediately stop/disable feature without friction
            onToggleFeature(item.key, false)
            return
        }

        // Check explicit consent dialogs for Accessibility or Background Voice
        if (item.needsAccessibilityConsent || item.needsBackgroundVoiceNotice) {
            consentDialogItem = item
            return
        }

        // Check Android runtime permissions when enabling sensitive hardware toggles
        when (item.key) {
            RomioFeatureKey.MICROPHONE_ACCESS -> {
                if (isPermissionGranted(Manifest.permission.RECORD_AUDIO)) {
                    onToggleFeature(item.key, true)
                } else {
                    pendingPermissionKey = item.key
                    runtimePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
            RomioFeatureKey.CAMERA_ACCESS -> {
                if (isPermissionGranted(Manifest.permission.CAMERA)) {
                    onToggleFeature(item.key, true)
                } else {
                    pendingPermissionKey = item.key
                    runtimePermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
            RomioFeatureKey.NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
                        onToggleFeature(item.key, true)
                    } else {
                        pendingPermissionKey = item.key
                        runtimePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    onToggleFeature(item.key, true)
                }
            }
            else -> onToggleFeature(item.key, true)
        }
    }

    val voiceAndAiGroup = listOf(
        FeatureItemSpec(
            key = RomioFeatureKey.VOICE_ASSISTANT,
            titleHi = "वॉइस असिस्टेंट",
            subtitleHi = "बोलकर हिन्दी कमांड सुनने और समझने की सुविधा",
            icon = Icons.Rounded.RecordVoiceOver,
            accentColor = RomioPink,
            checked = settings.voiceAssistantEnabled
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.AI_VOICE_REPLY,
            titleHi = "AI वॉइस जवाब",
            subtitleHi = "रोमियो के हर जवाब को बोलकर सुनाएं",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            accentColor = Color(0xFFC084FC),
            checked = settings.aiVoiceReplyEnabled
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.BACKGROUND_VOICE,
            titleHi = "बैकग्राउंड वॉइस",
            subtitleHi = "ऐप बैकग्राउंड में रहने पर भी आवाज़ सुनने की प्राथमिकता",
            icon = Icons.Rounded.GraphicEq,
            accentColor = Color(0xFFF472B6),
            checked = settings.backgroundVoiceEnabled,
            permissionNoteHi = "माइक्रोफ़ोन अनुमति व स्पष्ट सहमति ज़रूरी",
            needsBackgroundVoiceNotice = true
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.CHARACTER_ANIMATION,
            titleHi = "कैरेक्टर एनीमेशन",
            subtitleHi = "3D कैरेक्टर की चाल, चमक और पल्स एनीमेशन",
            icon = Icons.Rounded.Animation,
            accentColor = Color(0xFFE879F9),
            checked = settings.characterAnimationEnabled
        )
    )

    val phoneControlGroup = listOf(
        FeatureItemSpec(
            key = RomioFeatureKey.FULL_PHONE_CONTROL,
            titleHi = "फ़ुल फ़ोन कंट्रोल",
            subtitleHi = "आपकी अनुमति से Android एक्सेसिबिलिटी नियंत्रण",
            icon = Icons.Rounded.PhoneAndroid,
            accentColor = Color(0xFFA855F7),
            checked = settings.fullPhoneControlEnabled,
            permissionNoteHi = "एक्सेसिबिलिटी सेटिंग्स से अनुमति आवश्यक",
            needsAccessibilityConsent = true
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.SCREEN_READING,
            titleHi = "स्क्रीन रीडिंग",
            subtitleHi = "स्क्रीन पर दिख रहे टेक्स्ट को पढ़कर समझना",
            icon = Icons.Rounded.RemoveRedEye,
            accentColor = Color(0xFF818CF8),
            checked = settings.screenReadingEnabled,
            permissionNoteHi = "एक्सेसिबिलिटी अनुमति ज़रूरी",
            needsAccessibilityConsent = true
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.AUTO_TAP,
            titleHi = "ऑटो टैप",
            subtitleHi = "आपके निर्देश पर स्क्रीन पर टैप करने की सहायता",
            icon = Icons.Rounded.TouchApp,
            accentColor = Color(0xFFEC4899),
            checked = settings.autoTapEnabled,
            permissionNoteHi = "एक्सेसिबिलिटी अनुमति ज़रूरी",
            needsAccessibilityConsent = true
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.AUTO_SCROLL,
            titleHi = "ऑटो स्क्रॉल",
            subtitleHi = "आपके कहने पर पेज को ऊपर या नीचे स्क्रॉल करना",
            icon = Icons.Rounded.SwapVert,
            accentColor = Color(0xFFD946EF),
            checked = settings.autoScrollEnabled,
            permissionNoteHi = "एक्सेसिबिलिटी अनुमति ज़रूरी",
            needsAccessibilityConsent = true
        )
    )

    val permissionAndSyncGroup = listOf(
        FeatureItemSpec(
            key = RomioFeatureKey.NOTIFICATIONS,
            titleHi = "नोटिफ़िकेशन",
            subtitleHi = "अलर्ट और ज़रूरी सूचनाएँ दिखाना",
            icon = Icons.Rounded.Notifications,
            accentColor = Color(0xFFFBBF24),
            checked = settings.notificationsEnabled,
            permissionNoteHi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) "अनुमति प्राप्त" else "नोटिफ़िकेशन अनुमति आवश्यक"
            } else "चालू करने के लिए तैयार"
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.CAMERA_ACCESS,
            titleHi = "कैमरा अनुमति",
            subtitleHi = "फ़ोटो विज़न के लिए कैमरे का उपयोग",
            icon = Icons.Rounded.CameraAlt,
            accentColor = Color(0xFF38BDF8),
            checked = settings.cameraAccessEnabled,
            permissionNoteHi = if (isPermissionGranted(Manifest.permission.CAMERA)) "अनुमति प्राप्त" else "कैमरा अनुमति आवश्यक"
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.MICROPHONE_ACCESS,
            titleHi = "माइक्रोफ़ोन अनुमति",
            subtitleHi = "बोलकर बात करने के लिए माइक की अनुमति",
            icon = Icons.Rounded.Mic,
            accentColor = Color(0xFFF43F5E),
            checked = settings.microphoneAccessEnabled,
            permissionNoteHi = if (isPermissionGranted(Manifest.permission.RECORD_AUDIO)) "अनुमति प्राप्त" else "माइक्रोफ़ोन अनुमति आवश्यक"
        ),
        FeatureItemSpec(
            key = RomioFeatureKey.CLOUD_SYNC,
            titleHi = "क्लाउड सिंक",
            subtitleHi = "अपनी चैट को Firebase क्लाउड में सुरक्षित सिंक करें",
            icon = Icons.Rounded.CloudSync,
            accentColor = Color(0xFF34D399),
            checked = settings.cloudSyncEnabled,
            permissionNoteHi = if (settings.cloudSyncEnabled) "Firebase सिंक चालू" else "केवल इस सत्र में (ऑफ़लाइन)"
        )
    )

    // Explicit Hindi Disclosure / Consent Dialog for Accessibility & Background Voice
    val activeDialogItem = consentDialogItem
    if (activeDialogItem != null) {
        AlertDialog(
            onDismissRequest = { consentDialogItem = null },
            containerColor = if (colors.isDark) Color(0xFF23103D) else Color.White,
            icon = {
                Icon(
                    imageVector = if (activeDialogItem.needsAccessibilityConsent) {
                        Icons.Rounded.AccessibilityNew
                    } else {
                        Icons.Rounded.GraphicEq
                    },
                    contentDescription = null,
                    tint = RomioPink,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "${activeDialogItem.titleHi} की स्पष्ट अनुमति",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = if (activeDialogItem.needsAccessibilityConsent) {
                        "यह फीचर (${activeDialogItem.titleHi}) Android की एक्सेसिबिलिटी अनुमति का उपयोग करता है। " +
                            "आपकी सुरक्षा के लिए ऐप इसे अपने आप चालू नहीं करता।\n\n" +
                            "चालू करने के लिए आप नीचे से सहमति दें और चाहें तो Android एक्सेसिबिलिटी सेटिंग्स खोलकर अनुमति दें।"
                    } else {
                        "बैकग्राउंड वॉइस फीचर को आपकी स्पष्ट अनुमति चाहिए। माइक्रोफ़ोन बंद करने पर यह तुरंत रुक जाएगा।"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText
                )
            },
            confirmButton = {
                Clay3DButton(
                    onClick = {
                        val item = activeDialogItem
                        consentDialogItem = null
                        onToggleFeature(item.key, true)
                        if (item.needsAccessibilityConsent) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                )
                            }.onFailure {
                                onShowNotice("कृपया फ़ोन की सेटिंग्स > एक्सेसिबिलिटी में जाकर अनुमति देखें।")
                            }
                        }
                    },
                    gradStart = RomioViolet,
                    gradEnd = RomioPink,
                    bevelColor = Color(0xFF4C1D95),
                    bevelDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("consent_dialog_accept")
                ) {
                    Text(
                        text = if (activeDialogItem.needsAccessibilityConsent) "सेटिंग्स खोलें और चालू करें" else "सहमति दें",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { consentDialogItem = null },
                    modifier = Modifier.testTag("consent_dialog_cancel")
                ) {
                    Text(
                        text = "रद्द करें",
                        color = colors.mutedText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            modifier = Modifier.testTag("dashboard_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "पीछे जाएं",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "सेटिंग्स डैशबोर्ड",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "सभी 12 फीचर आपके हाथ में (डिफ़ॉल्ट: बंद)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Live Summary Banner + Turn Off All safety button
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    bevelDepth = 6.dp,
                    bevelColor = colors.primaryBevel,
                    borderColor = Color.White.copy(alpha = 0.45f),
                    gradient = Brush.linearGradient(
                        listOf(Color(0xFF7C3AED), Color(0xFFEC4899))
                    ),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${settings.activeCount} / 12 फीचर चालू",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (settings.activeCount == 0) {
                                    "सभी अनुमतियाँ अभी सुरक्षित रूप से बंद हैं।"
                                } else {
                                    "किसी भी स्विच को बंद करते ही वह फीचर तुरंत रुक जाएगा।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                        Clay3DButton(
                            onClick = {
                                onDisableAll()
                                onShowNotice("सभी 12 फीचर तुरंत बंद कर दिए गए हैं।")
                            },
                            enabled = settings.activeCount > 0,
                            gradStart = Color.White,
                            gradEnd = Color(0xFFFCE7F3),
                            bevelColor = Color(0xFFD8B4FE),
                            contentColor = Color(0xFF6D28D9),
                            cornerRadius = 18.dp,
                            bevelDepth = 3.dp,
                            modifier = Modifier.testTag("dashboard_disable_all_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "सभी बंद",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Quick link to dedicated Full Android Screen Control panel (Emergency Stop & actions)
            item {
                ClayCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_open_screen_control"),
                    cornerRadius = 22.dp,
                    bevelDepth = 4.dp,
                    borderColor = RomioPink.copy(alpha = 0.5f),
                    onClick = onOpenScreenControl,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = "फ़ुल स्क्रीन कंट्रोल खोलें",
                            tint = RomioPink,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "फ़ुल स्क्रीन कंट्रोल पैनल खोलें",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "स्क्रीन रीडिंग, टैप, स्क्रॉल, WhatsApp/YouTube व इमरजेंसी स्टॉप",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Section 1: Voice & AI
            item {
                DashboardSectionHeader("वॉइस और AI नियंत्रण")
            }
            items(voiceAndAiGroup, key = { it.key.name }) { item ->
                FeatureToggleCard(
                    item = item,
                    onCheckedChange = { checked -> handleSwitchRequest(item, checked) }
                )
            }

            // Section 2: Phone & Accessibility Controls
            item {
                DashboardSectionHeader("फ़ोन और एक्सेसिबिलिटी नियंत्रण")
            }
            items(phoneControlGroup, key = { it.key.name }) { item ->
                FeatureToggleCard(
                    item = item,
                    onCheckedChange = { checked -> handleSwitchRequest(item, checked) }
                )
            }

            // Section 3: Permissions & Sync
            item {
                DashboardSectionHeader("Android अनुमतियाँ और क्लाउड सिंक")
            }
            items(permissionAndSyncGroup, key = { it.key.name }) { item ->
                FeatureToggleCard(
                    item = item,
                    onCheckedChange = { checked -> handleSwitchRequest(item, checked) }
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun DashboardSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
    )
}

@Composable
private fun FeatureToggleCard(
    item: FeatureItemSpec,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = RomioThemeTokens.colors
    ClayCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feature_card_${item.key.name.lowercase()}"),
        cornerRadius = 24.dp,
        bevelDepth = if (item.checked) 5.dp else 3.dp,
        borderColor = if (item.checked) item.accentColor.copy(alpha = 0.72f) else colors.cardBorder,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (item.checked) {
                            Brush.linearGradient(listOf(item.accentColor, RomioViolet))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    item.accentColor.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (item.checked) Color.White.copy(alpha = 0.55f) else item.accentColor.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.titleHi,
                    tint = if (item.checked) Color.White else item.accentColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.titleHi,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (item.checked) Color(0xFF10B981).copy(alpha = 0.18f)
                                else colors.mutedText.copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (item.checked) "चालू" else "बंद",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (item.checked) Color(0xFF10B981) else colors.mutedText
                        )
                    }
                }

                Text(
                    text = item.subtitleHi,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!item.permissionNoteHi.isNullOrBlank()) {
                    Text(
                        text = item.permissionNoteHi,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.checked) item.accentColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Switch(
                checked = item.checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("switch_${item.key.name.lowercase()}"),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = RomioPink,
                    checkedThumbColor = Color.White,
                    checkedBorderColor = Color.White.copy(alpha = 0.45f),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = colors.mutedText.copy(alpha = 0.35f)
                )
            )
        }
    }
}
