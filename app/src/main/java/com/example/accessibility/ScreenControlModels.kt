package com.example.accessibility

import androidx.compose.runtime.Immutable

enum class ScrollDirection(val labelHi: String) {
    DOWN("नीचे"),
    UP("ऊपर"),
    LEFT("बाएँ"),
    RIGHT("दाएँ")
}

enum class DeviceNavAction(val labelHi: String) {
    BACK("बैक"),
    HOME("होम"),
    RECENTS("रीसेंट ऐप्स"),
    NOTIFICATIONS("नोटिफ़िकेशन")
}

enum class ExternalAppTarget(
    val labelHi: String,
    val primaryPackage: String,
    val fallbackPackage: String? = null
) {
    WHATSAPP("WhatsApp", "com.whatsapp", "com.whatsapp.w4b"),
    YOUTUBE("YouTube", "com.google.android.youtube"),
    SETTINGS("फ़ोन सेटिंग्स", "com.android.settings")
}

@Immutable
data class ScreenControlActionLog(
    val id: Long,
    val messageHi: String,
    val timeLabel: String
)

@Immutable
data class ScreenControlStatus(
    val isServiceEnabledInOs: Boolean = false,
    val isControlActive: Boolean = false,
    val emergencyStopped: Boolean = false,
    val screenReadingAllowed: Boolean = false,
    val autoTapAllowed: Boolean = false,
    val autoScrollAllowed: Boolean = false,
    val lastPackageName: String = "",
    val lastReadTextPreview: String = "",
    val lastActionHi: String = "कंट्रोल अभी बंद है।",
    val actionLogs: List<ScreenControlActionLog> = emptyList()
)

sealed interface ScreenControlResult {
    data class Success(val messageHi: String, val readText: String? = null) : ScreenControlResult
    data class Denied(val reasonHi: String) : ScreenControlResult
    data class NotFound(val reasonHi: String) : ScreenControlResult
}
