package com.example.data

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Holds all 12 individually controllable Romio AI feature toggles.
 * Every single feature defaults to OFF (false) for maximum user privacy and control.
 */
@Immutable
data class RomioFeatureSettings(
    val voiceAssistantEnabled: Boolean = false,
    val fullPhoneControlEnabled: Boolean = false,
    val screenReadingEnabled: Boolean = false,
    val autoTapEnabled: Boolean = false,
    val autoScrollEnabled: Boolean = false,
    val backgroundVoiceEnabled: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val cameraAccessEnabled: Boolean = false,
    val microphoneAccessEnabled: Boolean = false,
    val aiVoiceReplyEnabled: Boolean = false,
    val characterAnimationEnabled: Boolean = false,
    val cloudSyncEnabled: Boolean = false
) {
    val activeCount: Int
        get() = listOf(
            voiceAssistantEnabled,
            fullPhoneControlEnabled,
            screenReadingEnabled,
            autoTapEnabled,
            autoScrollEnabled,
            backgroundVoiceEnabled,
            notificationsEnabled,
            cameraAccessEnabled,
            microphoneAccessEnabled,
            aiVoiceReplyEnabled,
            characterAnimationEnabled,
            cloudSyncEnabled
        ).count { it }
}

/**
 * Lets any animated Romio 3D character or neon surface react immediately when the user
 * toggles Character Animation ON/OFF from the Settings Dashboard.
 */
val LocalCharacterAnimationEnabled = staticCompositionLocalOf { false }

enum class RomioFeatureKey {
    VOICE_ASSISTANT,
    FULL_PHONE_CONTROL,
    SCREEN_READING,
    AUTO_TAP,
    AUTO_SCROLL,
    BACKGROUND_VOICE,
    NOTIFICATIONS,
    CAMERA_ACCESS,
    MICROPHONE_ACCESS,
    AI_VOICE_REPLY,
    CHARACTER_ANIMATION,
    CLOUD_SYNC
}
