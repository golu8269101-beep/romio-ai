package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.accessibility.DeviceNavAction
import com.example.accessibility.ExternalAppTarget
import com.example.accessibility.ScreenControlStatus
import com.example.accessibility.ScrollDirection
import com.example.data.RomioFeatureSettings
import com.example.ui.components.Clay3DButton
import com.example.ui.components.ClayCard
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioThemeTokens
import com.example.ui.theme.RomioViolet

/**
 * Dedicated Hindi Full Android Screen Control panel powered by RomioAccessibilityService.
 * Strictly follows Android Accessibility and safety rules:
 * - Requires explicit Hindi consent dialog + OS Accessibility Settings enablement.
 * - Shows a clear live status indicator when active.
 * - Provides a one-tap Emergency Stop button that immediately halts everything.
 * - Never performs hidden monitoring or reads password fields.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenControlScreen(
    status: ScreenControlStatus,
    featureSettings: RomioFeatureSettings,
    onToggleMasterControl: (Boolean) -> Unit,
    onToggleSubFeature: (screenRead: Boolean?, autoTap: Boolean?, autoScroll: Boolean?) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResetEmergencyStop: () -> Unit,
    onLaunchApp: (ExternalAppTarget) -> Unit,
    onReadScreenText: () -> Unit,
    onScroll: (ScrollDirection) -> Unit,
    onTapByText: (String) -> Unit,
    onNavigate: (DeviceNavAction) -> Unit,
    onVoiceCommandTrigger: () -> Unit,
    onQuickVoicePhrase: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RomioThemeTokens.colors
    var showConsentDialog by remember { mutableStateOf(false) }
    var tapTargetInput by remember { mutableStateOf("") }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            containerColor = if (colors.isDark) Color(0xFF23103D) else Color.White,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AccessibilityNew,
                    contentDescription = null,
                    tint = RomioPink,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "Accessibility अनुमति की स्पष्ट घोषणा",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Romio AI का फ़ुल स्क्रीन कंट्रोल केवल आपकी स्पष्ट अनुमति और आपके वॉइस कमांड पर काम करता है।\n\n" +
                        "• स्क्रीन टेक्स्ट केवल तभी पढ़ा जाता है जब आप 'स्क्रीन पढ़ो' कहते या दबाते हैं।\n" +
                        "• पासवर्ड फ़ील्ड और निजी इनपुट कभी नहीं पढ़े जाते।\n" +
                        "• कोई छिपी निगरानी नहीं होती।\n" +
                        "• बंद या 'इमरजेंसी स्टॉप' दबाते ही सभी गतिविधियाँ तुरंत रुक जाती हैं।\n\n" +
                        "जारी रखने पर Android एक्सेसिबिलिटी सेटिंग्स खुलेंगी, जहाँ आप 'Romio AI स्क्रीन कंट्रोल' चालू कर सकते हैं।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText
                )
            },
            confirmButton = {
                Clay3DButton(
                    onClick = {
                        showConsentDialog = false
                        onToggleMasterControl(true)
                        if (!status.isServiceEnabledInOs) {
                            onOpenAccessibilitySettings()
                        }
                    },
                    gradStart = RomioViolet,
                    gradEnd = RomioPink,
                    bevelColor = Color(0xFF4C1D95),
                    bevelDepth = 3.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("sc_consent_accept")
                ) {
                    Text(
                        text = if (status.isServiceEnabledInOs) "सहमति दें और चालू करें" else "सेटिंग्स खोलें",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConsentDialog = false },
                    modifier = Modifier.testTag("sc_consent_cancel")
                ) {
                    Text("रद्द करें", color = colors.mutedText)
                }
            }
        )
    }

    val statusBannerBrush = when {
        status.emergencyStopped -> Brush.linearGradient(listOf(Color(0xFFB91C1C), Color(0xFF7F1D1D)))
        status.isControlActive -> Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF7C3AED)))
        featureSettings.fullPhoneControlEnabled && !status.isServiceEnabledInOs ->
            Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFF9333EA)))
        else -> Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFF6D28D9)))
    }

    val statusTitle = when {
        status.emergencyStopped -> "इमरजेंसी स्टॉप सक्रिय"
        status.isControlActive -> "फ़ुल स्क्रीन कंट्रोल चालू है"
        featureSettings.fullPhoneControlEnabled && !status.isServiceEnabledInOs -> "Android अनुमति प्रतीक्षित"
        else -> "फ़ुल स्क्रीन कंट्रोल बंद है"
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
            // Top bar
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
                            modifier = Modifier.testTag("screen_control_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "पीछे जाएं",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "फ़ुल Android स्क्रीन कंट्रोल",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "आपकी अनुमति पर आधारित सुरक्षित नियंत्रण",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Live status + Master ON/OFF switch card
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    bevelDepth = 6.dp,
                    gradient = statusBannerBrush,
                    bevelColor = Color(0xFF2E1065),
                    borderColor = Color.White.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            status.emergencyStopped -> Color(0xFFFCA5A5)
                                            status.isControlActive -> Color(0xFF6EE7B7)
                                            else -> Color(0xFFE9D5FF)
                                        }
                                    )
                                    .border(2.dp, Color.White, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = statusTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = status.lastActionHi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            Switch(
                                checked = featureSettings.fullPhoneControlEnabled && !status.emergencyStopped,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        showConsentDialog = true
                                    } else {
                                        onToggleMasterControl(false)
                                    }
                                },
                                modifier = Modifier.testTag("full_screen_control_master_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFFEC4899),
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color.Black.copy(alpha = 0.35f)
                                )
                            )
                        }

                        // OS Accessibility service chip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (status.isServiceEnabledInOs) {
                                        "Android सेवा: चालू"
                                    } else {
                                        "Android सेवा: अनुमति आवश्यक"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            if (!status.isServiceEnabledInOs) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White)
                                        .clickable { showConsentDialog = true }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("open_accessibility_settings_chip")
                                ) {
                                    Text(
                                        text = "सेटिंग्स खोलें",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF5B21B6)
                                    )
                                }
                            }
                        }

                        if (status.emergencyStopped) {
                            Clay3DButton(
                                onClick = onResetEmergencyStop,
                                gradStart = Color(0xFF9333EA),
                                gradEnd = Color(0xFFEC4899),
                                bevelColor = Color(0xFF4C1D95),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reset_emergency_stop_button"),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text("इमरजेंसी स्टॉप हटाएँ", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Prominent red Emergency Stop button
            item {
                Clay3DButton(
                    onClick = onEmergencyStop,
                    gradStart = Color(0xFFEF4444),
                    gradEnd = Color(0xFFBE123C),
                    bevelColor = Color(0xFF7F1D1D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("screen_control_emergency_stop"),
                    contentPadding = PaddingValues(vertical = 15.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "इमरजेंसी स्टॉप",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "इमरजेंसी स्टॉप — सब तुरंत रोकें",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Individual permission switches inside Screen Control panel
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "नियंत्रण अनुमतियाँ (अलग-अलग)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SubPermissionRow(
                            title = "स्क्रीन टेक्स्ट रीडिंग",
                            subtitle = "केवल आपके कहने पर दिखने वाला टेक्स्ट पढ़ें",
                            icon = Icons.Rounded.RemoveRedEye,
                            checked = featureSettings.screenReadingEnabled,
                            tag = "sc_sub_read",
                            onCheckedChange = { onToggleSubFeature(it, null, null) }
                        )
                        SubPermissionRow(
                            title = "ऑटो टैप सहायता",
                            subtitle = "वॉइस कमांड से बटन/टेक्स्ट पर टैप करें",
                            icon = Icons.Rounded.TouchApp,
                            checked = featureSettings.autoTapEnabled,
                            tag = "sc_sub_tap",
                            onCheckedChange = { onToggleSubFeature(null, it, null) }
                        )
                        SubPermissionRow(
                            title = "ऑटो स्क्रॉल सहायता",
                            subtitle = "ऊपर, नीचे, बाएँ या दाएँ स्क्रॉल करें",
                            icon = Icons.Rounded.KeyboardArrowDown,
                            checked = featureSettings.autoScrollEnabled,
                            tag = "sc_sub_scroll",
                            onCheckedChange = { onToggleSubFeature(null, null, it) }
                        )
                    }
                }
            }

            // Real App Launchers (WhatsApp, YouTube, Settings)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ऐप तुरंत खोलें",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppLaunchCard(
                            label = "WhatsApp",
                            icon = Icons.Rounded.Chat,
                            tint = Color(0xFF10B981),
                            tag = "launch_whatsapp",
                            onClick = { onLaunchApp(ExternalAppTarget.WHATSAPP) },
                            modifier = Modifier.weight(1f)
                        )
                        AppLaunchCard(
                            label = "YouTube",
                            icon = Icons.Rounded.PlayArrow,
                            tint = Color(0xFFEF4444),
                            tag = "launch_youtube",
                            onClick = { onLaunchApp(ExternalAppTarget.YOUTUBE) },
                            modifier = Modifier.weight(1f)
                        )
                        AppLaunchCard(
                            label = "सेटिंग्स",
                            icon = Icons.Rounded.Settings,
                            tint = Color(0xFF8B5CF6),
                            tag = "launch_system_settings",
                            onClick = { onLaunchApp(ExternalAppTarget.SETTINGS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Real Screen Actions & Tap Input
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "तुरंत स्क्रीन एक्शन",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Clay3DButton(
                                onClick = onReadScreenText,
                                gradStart = RomioViolet,
                                gradEnd = RomioPink,
                                bevelColor = Color(0xFF4C1D95),
                                bevelDepth = 3.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sc_read_screen_button"),
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                            ) {
                                Icon(Icons.Rounded.RemoveRedEye, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("स्क्रीन पढ़ें", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            Clay3DButton(
                                onClick = onVoiceCommandTrigger,
                                gradStart = Color(0xFF6366F1),
                                gradEnd = Color(0xFFEC4899),
                                bevelColor = Color(0xFF312E81),
                                bevelDepth = 3.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sc_voice_command_button"),
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("वॉइस कमांड", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }

                        // Scroll controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactActionChip("ऊपर", Icons.Rounded.KeyboardArrowUp, Modifier.weight(1f), "sc_scroll_up") {
                                onScroll(ScrollDirection.UP)
                            }
                            CompactActionChip("नीचे", Icons.Rounded.KeyboardArrowDown, Modifier.weight(1f), "sc_scroll_down") {
                                onScroll(ScrollDirection.DOWN)
                            }
                            CompactActionChip("बाएँ", Icons.AutoMirrored.Rounded.KeyboardArrowLeft, Modifier.weight(1f), "sc_scroll_left") {
                                onScroll(ScrollDirection.LEFT)
                            }
                            CompactActionChip("दाएँ", Icons.AutoMirrored.Rounded.KeyboardArrowRight, Modifier.weight(1f), "sc_scroll_right") {
                                onScroll(ScrollDirection.RIGHT)
                            }
                        }

                        // Navigation controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactActionChip("बैक", Icons.AutoMirrored.Rounded.ArrowBack, Modifier.weight(1f), "sc_nav_back") {
                                onNavigate(DeviceNavAction.BACK)
                            }
                            CompactActionChip("होम", Icons.Rounded.Home, Modifier.weight(1f), "sc_nav_home") {
                                onNavigate(DeviceNavAction.HOME)
                            }
                            CompactActionChip("रीसेंट", Icons.Rounded.Apps, Modifier.weight(1f), "sc_nav_recents") {
                                onNavigate(DeviceNavAction.RECENTS)
                            }
                            CompactActionChip("अलर्ट", Icons.Rounded.Notifications, Modifier.weight(1f), "sc_nav_notifications") {
                                onNavigate(DeviceNavAction.NOTIFICATIONS)
                            }
                        }

                        // Tap by text input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = tapTargetInput,
                                onValueChange = { tapTargetInput = it },
                                label = { Text("जिस बटन पर टैप करना है") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sc_tap_input"),
                                shape = RoundedCornerShape(16.dp)
                            )
                            Clay3DButton(
                                onClick = {
                                    val target = tapTargetInput.trim()
                                    if (target.isNotBlank()) {
                                        onTapByText(target)
                                        tapTargetInput = ""
                                    }
                                },
                                gradStart = RomioViolet,
                                gradEnd = RomioPink,
                                bevelColor = Color(0xFF4C1D95),
                                bevelDepth = 3.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier.testTag("sc_tap_execute_button")
                            ) {
                                Text("टैप करें", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (status.lastReadTextPreview.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "आख़िरी बार पढ़ा गया स्क्रीन टेक्स्ट:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = status.lastReadTextPreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Hindi Voice Command suggestions
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    bevelDepth = 4.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "ये हिंदी वॉइस कमांड आज़माएँ:",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val examples = listOf(
                            "WhatsApp खोलो",
                            "YouTube खोलो",
                            "फ़ोन सेटिंग्स खोलो",
                            "स्क्रीन पढ़ो",
                            "नीचे स्क्रॉल करो",
                            "ऊपर स्क्रॉल करो",
                            "बैक जाओ",
                            "इमरजेंसी स्टॉप"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            examples.forEach { phrase ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (phrase == "इमरजेंसी स्टॉप") Color(0xFFEF4444).copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.primaryContainer
                                        )
                                        .border(
                                            1.dp,
                                            if (phrase == "इमरजेंसी स्टॉप") Color(0xFFEF4444).copy(alpha = 0.5f)
                                            else RomioPink.copy(alpha = 0.45f),
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { onQuickVoicePhrase(phrase) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = phrase,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (phrase == "इमरजेंसी स्टॉप") Color(0xFFEF4444)
                                        else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Transparent action history
            if (status.actionLogs.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "हाल की गतिविधियाँ (पारदर्शी लॉग)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                items(status.actionLogs.take(6), key = { it.id }) { log ->
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        bevelDepth = 2.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.messageHi,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = log.timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedText
                            )
                        }
                    }
                }
            }

            // Security & Privacy guarantee footer
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    bevelDepth = 3.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "सुरक्षा वादा: कोई छिपी हुई निगरानी नहीं। पासवर्ड फ़ील्ड कभी नहीं पढ़े जाते। Android एक्सेसिबिलिटी अनुमति केवल आपकी सहमति से ही उपयोग होती है और बंद करने पर सब तुरंत रुक जाता है।",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SubPermissionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = RomioThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) RomioPink.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) RomioPink else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = RomioPink
            )
        )
    }
}

@Composable
private fun AppLaunchCard(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClayCard(
        modifier = modifier.testTag(tag),
        cornerRadius = 20.dp,
        bevelDepth = 4.dp,
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactActionChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    ClayCard(
        modifier = modifier.testTag(tag),
        cornerRadius = 16.dp,
        bevelDepth = 3.dp,
        onClick = onClick,
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
