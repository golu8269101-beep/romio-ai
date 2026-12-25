package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.romioDataStore by preferencesDataStore(name = "romio_preferences")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val SELECTED_CHARACTER = stringPreferencesKey("selected_character")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val PRIVACY_LOCK_ENABLED = booleanPreferencesKey("privacy_lock_enabled")
        val PIN_HASH = stringPreferencesKey("privacy_pin_hash")
        val PIN_SALT = stringPreferencesKey("privacy_pin_salt")

        // All 12 individual feature toggles — strictly OFF (false) by default
        val FEAT_VOICE_ASSISTANT = booleanPreferencesKey("feat_voice_assistant")
        val FEAT_FULL_PHONE_CONTROL = booleanPreferencesKey("feat_full_phone_control")
        val FEAT_SCREEN_READING = booleanPreferencesKey("feat_screen_reading")
        val FEAT_AUTO_TAP = booleanPreferencesKey("feat_auto_tap")
        val FEAT_AUTO_SCROLL = booleanPreferencesKey("feat_auto_scroll")
        val FEAT_BACKGROUND_VOICE = booleanPreferencesKey("feat_background_voice")
        val FEAT_NOTIFICATIONS = booleanPreferencesKey("feat_notifications")
        val FEAT_CAMERA_ACCESS = booleanPreferencesKey("feat_camera_access")
        val FEAT_MICROPHONE_ACCESS = booleanPreferencesKey("feat_microphone_access")
        val FEAT_AI_VOICE_REPLY = booleanPreferencesKey("feat_ai_voice_reply")
        val FEAT_CHARACTER_ANIMATION = booleanPreferencesKey("feat_character_animation")
        val FEAT_CLOUD_SYNC = booleanPreferencesKey("feat_cloud_sync")
    }

    val themeMode: Flow<ThemeMode> = context.romioDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val autoSpeak: Flow<Boolean> = context.romioDataStore.data.map { prefs ->
        prefs[Keys.AUTO_SPEAK] ?: false
    }

    val selectedCharacter: Flow<RomioCharacterProfile> = context.romioDataStore.data.map { prefs ->
        RomioCharacters.fromId(prefs[Keys.SELECTED_CHARACTER])
    }

    val appLanguage: Flow<AppLanguage> = context.romioDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
    }

    val privacyLockEnabled: Flow<Boolean> = context.romioDataStore.data.map { prefs ->
        val enabled = prefs[Keys.PRIVACY_LOCK_ENABLED] ?: false
        val hasPin = !prefs[Keys.PIN_HASH].isNullOrBlank() && !prefs[Keys.PIN_SALT].isNullOrBlank()
        enabled && hasPin
    }

    val featureSettings: Flow<RomioFeatureSettings> = context.romioDataStore.data.map { prefs ->
        RomioFeatureSettings(
            voiceAssistantEnabled = prefs[Keys.FEAT_VOICE_ASSISTANT] ?: false,
            fullPhoneControlEnabled = prefs[Keys.FEAT_FULL_PHONE_CONTROL] ?: false,
            screenReadingEnabled = prefs[Keys.FEAT_SCREEN_READING] ?: false,
            autoTapEnabled = prefs[Keys.FEAT_AUTO_TAP] ?: false,
            autoScrollEnabled = prefs[Keys.FEAT_AUTO_SCROLL] ?: false,
            backgroundVoiceEnabled = prefs[Keys.FEAT_BACKGROUND_VOICE] ?: false,
            notificationsEnabled = prefs[Keys.FEAT_NOTIFICATIONS] ?: false,
            cameraAccessEnabled = prefs[Keys.FEAT_CAMERA_ACCESS] ?: false,
            microphoneAccessEnabled = prefs[Keys.FEAT_MICROPHONE_ACCESS] ?: false,
            aiVoiceReplyEnabled = prefs[Keys.FEAT_AI_VOICE_REPLY] ?: false,
            characterAnimationEnabled = prefs[Keys.FEAT_CHARACTER_ANIMATION] ?: false,
            cloudSyncEnabled = prefs[Keys.FEAT_CLOUD_SYNC] ?: false
        )
    }

    suspend fun setFeatureEnabled(key: RomioFeatureKey, enabled: Boolean) {
        context.romioDataStore.edit { prefs ->
            when (key) {
                RomioFeatureKey.VOICE_ASSISTANT -> prefs[Keys.FEAT_VOICE_ASSISTANT] = enabled
                RomioFeatureKey.FULL_PHONE_CONTROL -> {
                    prefs[Keys.FEAT_FULL_PHONE_CONTROL] = enabled
                    if (!enabled) {
                        prefs[Keys.FEAT_SCREEN_READING] = false
                        prefs[Keys.FEAT_AUTO_TAP] = false
                        prefs[Keys.FEAT_AUTO_SCROLL] = false
                    }
                }
                RomioFeatureKey.SCREEN_READING -> prefs[Keys.FEAT_SCREEN_READING] = enabled
                RomioFeatureKey.AUTO_TAP -> prefs[Keys.FEAT_AUTO_TAP] = enabled
                RomioFeatureKey.AUTO_SCROLL -> prefs[Keys.FEAT_AUTO_SCROLL] = enabled
                RomioFeatureKey.BACKGROUND_VOICE -> prefs[Keys.FEAT_BACKGROUND_VOICE] = enabled
                RomioFeatureKey.NOTIFICATIONS -> prefs[Keys.FEAT_NOTIFICATIONS] = enabled
                RomioFeatureKey.CAMERA_ACCESS -> prefs[Keys.FEAT_CAMERA_ACCESS] = enabled
                RomioFeatureKey.MICROPHONE_ACCESS -> {
                    prefs[Keys.FEAT_MICROPHONE_ACCESS] = enabled
                    if (!enabled) {
                        prefs[Keys.FEAT_BACKGROUND_VOICE] = false
                    }
                }
                RomioFeatureKey.AI_VOICE_REPLY -> {
                    prefs[Keys.FEAT_AI_VOICE_REPLY] = enabled
                    prefs[Keys.AUTO_SPEAK] = enabled
                }
                RomioFeatureKey.CHARACTER_ANIMATION -> prefs[Keys.FEAT_CHARACTER_ANIMATION] = enabled
                RomioFeatureKey.CLOUD_SYNC -> prefs[Keys.FEAT_CLOUD_SYNC] = enabled
            }
        }
    }

    suspend fun disableAllFeatures() {
        context.romioDataStore.edit { prefs ->
            prefs[Keys.FEAT_VOICE_ASSISTANT] = false
            prefs[Keys.FEAT_FULL_PHONE_CONTROL] = false
            prefs[Keys.FEAT_SCREEN_READING] = false
            prefs[Keys.FEAT_AUTO_TAP] = false
            prefs[Keys.FEAT_AUTO_SCROLL] = false
            prefs[Keys.FEAT_BACKGROUND_VOICE] = false
            prefs[Keys.FEAT_NOTIFICATIONS] = false
            prefs[Keys.FEAT_CAMERA_ACCESS] = false
            prefs[Keys.FEAT_MICROPHONE_ACCESS] = false
            prefs[Keys.FEAT_AI_VOICE_REPLY] = false
            prefs[Keys.AUTO_SPEAK] = false
            prefs[Keys.FEAT_CHARACTER_ANIMATION] = false
            prefs[Keys.FEAT_CLOUD_SYNC] = false
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.romioDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.romioDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK] = enabled
            prefs[Keys.FEAT_AI_VOICE_REPLY] = enabled
        }
    }

    suspend fun setSelectedCharacter(characterId: String) {
        context.romioDataStore.edit { prefs ->
            prefs[Keys.SELECTED_CHARACTER] = RomioCharacters.fromId(characterId).id
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.romioDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun savePrivacyPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltEncoded = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashEncoded = hashPin(pin, salt)
        context.romioDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = saltEncoded
            prefs[Keys.PIN_HASH] = hashEncoded
            prefs[Keys.PRIVACY_LOCK_ENABLED] = true
        }
    }

    suspend fun verifyPrivacyPin(pin: String): Boolean {
        val prefs = context.romioDataStore.data.first()
        val saltEncoded = prefs[Keys.PIN_SALT] ?: return false
        val expectedHash = prefs[Keys.PIN_HASH] ?: return false
        val salt = runCatching { Base64.decode(saltEncoded, Base64.NO_WRAP) }.getOrNull() ?: return false
        val candidateHash = hashPin(pin, salt)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun clearPrivacyLock() {
        context.romioDataStore.edit { prefs ->
            prefs[Keys.PRIVACY_LOCK_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
