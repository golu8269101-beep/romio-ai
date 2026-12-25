package com.example.voice

import com.example.accessibility.DeviceNavAction
import com.example.accessibility.ExternalAppTarget
import com.example.accessibility.ScrollDirection
import com.example.data.RomioCharacters

/**
 * Recognizes common natural Hindi (and Hinglish) voice commands so Romio can
 * perform app and real Android screen-control actions and confirm them out loud in Hindi.
 */
sealed interface HindiVoiceCommand {
    data class OpenScreen(val target: TargetScreen, val spokenReply: String) : HindiVoiceCommand
    data class OpenExternalApp(val app: ExternalAppTarget, val spokenReply: String) : HindiVoiceCommand
    data class ReadScreenText(val spokenReply: String) : HindiVoiceCommand
    data class ScrollDeviceScreen(val direction: ScrollDirection, val spokenReply: String) : HindiVoiceCommand
    data class TapOnScreen(val targetQuery: String, val spokenReply: String) : HindiVoiceCommand
    data class DeviceNavigation(val action: DeviceNavAction, val spokenReply: String) : HindiVoiceCommand
    data class SetScreenControlEnabled(val enabled: Boolean, val spokenReply: String) : HindiVoiceCommand
    data class EmergencyStop(val spokenReply: String) : HindiVoiceCommand
    data class SelectCharacter(val characterId: String, val spokenReply: String) : HindiVoiceCommand
    data class SetDarkTheme(val dark: Boolean, val spokenReply: String) : HindiVoiceCommand
    data class ToggleTheme(val spokenReply: String) : HindiVoiceCommand
    data class SetSpeakerMuted(val muted: Boolean, val spokenReply: String) : HindiVoiceCommand
    data class StartNewChat(val spokenReply: String) : HindiVoiceCommand
    data class OpenAttachment(val isPhoto: Boolean, val spokenReply: String) : HindiVoiceCommand
    data class AskGemini(val prompt: String) : HindiVoiceCommand

    enum class TargetScreen {
        HOME, CHAT, HISTORY, SETTINGS, CHARACTERS, SCREEN_CONTROL
    }
}

object HindiVoiceCommandHandler {

    fun parse(rawInput: String): HindiVoiceCommand {
        val text = rawInput.trim().lowercase()
        if (text.isBlank()) {
            return HindiVoiceCommand.AskGemini(rawInput)
        }

        // 1. Highest priority: Emergency Stop
        if (containsAny(
                text,
                "इमरजेंसी स्टॉप", "आपातकालीन रोक", "तुरंत रुको", "सब बंद करो",
                "सभी रोक दो", "ऑटो बंद करो", "रोक दो सब", "emergency stop", "stop all"
            )
        ) {
            return HindiVoiceCommand.EmergencyStop(
                spokenReply = "इमरजेंसी स्टॉप चालू किया गया। सभी स्वचालित गतिविधियाँ तुरंत रोक दी गई हैं।"
            )
        }

        // 2. Full Screen Control panel & ON/OFF switches
        if (containsAny(
                text,
                "स्क्रीन कंट्रोल बंद", "फ़ुल कंट्रोल बंद", "फुल कंट्रोल बंद", "कंट्रोल बंद करो",
                "screen control off", "disable screen control"
            )
        ) {
            return HindiVoiceCommand.SetScreenControlEnabled(
                enabled = false,
                spokenReply = "फ़ुल स्क्रीन कंट्रोल बंद कर दिया गया है।"
            )
        }
        if (containsAny(
                text,
                "स्क्रीन कंट्रोल चालू", "फ़ुल कंट्रोल चालू", "फुल कंट्रोल चालू", "कंट्रोल चालू करो",
                "screen control on", "enable screen control"
            )
        ) {
            return HindiVoiceCommand.SetScreenControlEnabled(
                enabled = true,
                spokenReply = "फ़ुल स्क्रीन कंट्रोल के लिए आपकी अनुमति ज़रूरी है।"
            )
        }
        if (containsAny(
                text,
                "स्क्रीन कंट्रोल खोलो", "फ़ुल स्क्रीन कंट्रोल", "फुल स्क्रीन कंट्रोल",
                "स्क्रीन कंट्रोल पैनल", "open screen control"
            )
        ) {
            return HindiVoiceCommand.OpenScreen(
                target = HindiVoiceCommand.TargetScreen.SCREEN_CONTROL,
                spokenReply = "फ़ुल स्क्रीन कंट्रोल पैनल खोल रही हूँ।"
            )
        }

        // 3. External real Android apps (WhatsApp, YouTube, Phone Settings)
        if (containsAny(text, "व्हाट्सऐप", "व्हाट्सएप", "वाट्सऐप", "वाट्सएप", "whatsapp")) {
            return HindiVoiceCommand.OpenExternalApp(
                app = ExternalAppTarget.WHATSAPP,
                spokenReply = "WhatsApp खोल रही हूँ।"
            )
        }
        if (containsAny(text, "यूट्यूब", "यू ट्यूब", "youtube")) {
            return HindiVoiceCommand.OpenExternalApp(
                app = ExternalAppTarget.YOUTUBE,
                spokenReply = "YouTube खोल रही हूँ।"
            )
        }
        if (containsAny(
                text,
                "फ़ोन सेटिंग", "फोन सेटिंग", "मोबाइल सेटिंग", "एंड्रॉइड सेटिंग",
                "सिस्टम सेटिंग", "phone settings", "system settings", "android settings"
            )
        ) {
            return HindiVoiceCommand.OpenExternalApp(
                app = ExternalAppTarget.SETTINGS,
                spokenReply = "फ़ोन की सेटिंग्स खोल रही हूँ।"
            )
        }

        // 4. Screen text reading
        if (containsAny(
                text,
                "स्क्रीन पढ़ो", "स्क्रीन पढ़कर सुनाओ", "स्क्रीन पर क्या है",
                "स्क्रीन पर क्या लिखा है", "स्क्रीन टेक्स्ट पढ़ो", "यह क्या लिखा है", "read screen"
            )
        ) {
            return HindiVoiceCommand.ReadScreenText(
                spokenReply = "स्क्रीन का टेक्स्ट पढ़ रही हूँ।"
            )
        }

        // 5. Screen scroll commands
        if (containsAny(text, "नीचे स्क्रॉल", "स्क्रॉल डाउन", "नीचे जाओ", "नीचे करो", "आगे बढ़ाओ", "scroll down")) {
            return HindiVoiceCommand.ScrollDeviceScreen(
                direction = ScrollDirection.DOWN,
                spokenReply = "नीचे स्क्रॉल कर रही हूँ।"
            )
        }
        if (containsAny(text, "ऊपर स्क्रॉल", "स्क्रॉल अप", "ऊपर जाओ", "ऊपर करो", "scroll up")) {
            return HindiVoiceCommand.ScrollDeviceScreen(
                direction = ScrollDirection.UP,
                spokenReply = "ऊपर स्क्रॉल कर रही हूँ।"
            )
        }
        if (containsAny(text, "बाएँ स्क्रॉल", "बायें स्क्रॉल", "left scroll", "scroll left")) {
            return HindiVoiceCommand.ScrollDeviceScreen(
                direction = ScrollDirection.LEFT,
                spokenReply = "बाएँ स्क्रॉल कर रही हूँ।"
            )
        }
        if (containsAny(text, "दाएँ स्क्रॉल", "दायें स्क्रॉल", "right scroll", "scroll right")) {
            return HindiVoiceCommand.ScrollDeviceScreen(
                direction = ScrollDirection.RIGHT,
                spokenReply = "दाएँ स्क्रॉल कर रही हूँ।"
            )
        }

        // 6. Device global navigation actions
        if (containsAny(text, "बैक जाओ", "पीछे जाओ", "बैक दबाओ", "गो बैक", "back button", "go back")) {
            return HindiVoiceCommand.DeviceNavigation(
                action = DeviceNavAction.BACK,
                spokenReply = "बैक नेविगेशन कर रही हूँ।"
            )
        }
        if (containsAny(text, "मोबाइल होम", "फ़ोन होम", "फोन होम", "होम बटन", "device home")) {
            return HindiVoiceCommand.DeviceNavigation(
                action = DeviceNavAction.HOME,
                spokenReply = "फ़ोन की होम स्क्रीन पर जा रही हूँ।"
            )
        }
        if (containsAny(text, "रीसेंट ऐप्स", "हाल के ऐप", "रिसेंट ऐप", "recent apps", "recents")) {
            return HindiVoiceCommand.DeviceNavigation(
                action = DeviceNavAction.RECENTS,
                spokenReply = "रीसेंट ऐप्स दिखा रही हूँ।"
            )
        }
        if (containsAny(text, "नोटिफ़िकेशन दिखाओ", "नोटिफिकेशन दिखाओ", "नोटिफ़िकेशन खोलो", "notifications")) {
            return HindiVoiceCommand.DeviceNavigation(
                action = DeviceNavAction.NOTIFICATIONS,
                spokenReply = "नोटिफ़िकेशन पैनल खोल रही हूँ।"
            )
        }

        // 7. Tap by Hindi/English target phrase (e.g., "सर्च पर टैप करो", "बीच में टैप करो", "tap Send")
        extractTapTarget(rawInput.trim())?.let { target ->
            return HindiVoiceCommand.TapOnScreen(
                targetQuery = target,
                spokenReply = "\"$target\" पर टैप कर रही हूँ।"
            )
        }

        // Character selection voice commands
        if (containsAny(text, "क्वीन", "रानी", "मीरा", "queen", "meera")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.QUEEN.id,
                spokenReply = RomioCharacters.QUEEN.greetingHi
            )
        }
        if (containsAny(text, "फ़ेयरी", "फेयरी", "परी", "fairy", "pari")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.FAIRY.id,
                spokenReply = RomioCharacters.FAIRY.greetingHi
            )
        }
        if (containsAny(text, "एनीमे", "अनिमे", "मिज़ू", "मिजू", "anime", "mizu")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.ANIME.id,
                spokenReply = RomioCharacters.ANIME.greetingHi
            )
        }
        if (containsAny(text, "प्रिंसेस", "राजकुमारी", "अनाया", "princess", "anaya")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.PRINCESS.id,
                spokenReply = RomioCharacters.PRINCESS.greetingHi
            )
        }
        if (containsAny(text, "स्टाइलिश", "ज़ोया", "जोया", "stylish", "zoya")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.STYLISH.id,
                spokenReply = RomioCharacters.STYLISH.greetingHi
            )
        }
        if (containsAny(text, "पारंपरिक", "ट्रेडिशनल", "भारतीय गर्ल", "काव्या", "traditional", "indian girl", "kavya")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.TRADITIONAL.id,
                spokenReply = RomioCharacters.TRADITIONAL.greetingHi
            )
        }
        if (containsAny(text, "क्यूट गर्ल", "रोमी", "cute girl", "romi")) {
            return HindiVoiceCommand.SelectCharacter(
                characterId = RomioCharacters.CUTE.id,
                spokenReply = RomioCharacters.CUTE.greetingHi
            )
        }
        if (containsAny(text, "कैरेक्टर बदलो", "पात्र बदलो", "दोस्त बदलो", "अवतार बदलो", "change character")) {
            return HindiVoiceCommand.OpenScreen(
                target = HindiVoiceCommand.TargetScreen.CHARACTERS,
                spokenReply = "कैरेक्टर चुनने की स्क्रीन खोल रही हूँ।"
            )
        }

        // Speaker / mute controls
        if (containsAny(text, "स्पीकर बंद", "आवाज़ बंद", "आवाज बंद", "म्यूट करो", "चुप हो जाओ", "बोलना बंद", "mute", "speaker off")) {
            return HindiVoiceCommand.SetSpeakerMuted(
                muted = true,
                spokenReply = "ठीक है, मैंने स्पीकर बंद कर दिया है।"
            )
        }
        if (containsAny(text, "स्पीकर चालू", "स्पीकर ऑन", "आवाज़ चालू", "आवाज चालू", "अनम्यूट", "unmute", "speaker on")) {
            return HindiVoiceCommand.SetSpeakerMuted(
                muted = false,
                spokenReply = "जी, अब मैं बोलकर जवाब दूँगी।"
            )
        }

        // Theme commands
        if (containsAny(text, "डार्क मोड", "डार्क थीम", "अँधेरी थीम", "dark mode", "dark theme")) {
            return HindiVoiceCommand.SetDarkTheme(
                dark = true,
                spokenReply = "डार्क मोड चालू कर दिया गया है।"
            )
        }
        if (containsAny(text, "लाइट मोड", "लाइट थीम", "उजली थीम", "सफेद थीम", "light mode", "light theme")) {
            return HindiVoiceCommand.SetDarkTheme(
                dark = false,
                spokenReply = "लाइट मोड चालू कर दिया गया है।"
            )
        }
        if (containsAny(text, "थीम बदलो", "थीम बदल दो", "change theme")) {
            return HindiVoiceCommand.ToggleTheme(
                spokenReply = "थीम बदल दी गई है।"
            )
        }

        // New chat
        if (containsAny(text, "नई चैट", "नया चैट", "new chat")) {
            return HindiVoiceCommand.StartNewChat(
                spokenReply = "चलिए, नई चैट शुरू करते हैं!"
            )
        }

        // Attachment shortcuts
        if (containsAny(text, "फ़ोटो अपलोड", "फोटो अपलोड", "फ़ोटो भेजो", "फोटो भेजो", "तस्वीर भेजो", "upload photo")) {
            return HindiVoiceCommand.OpenAttachment(
                isPhoto = true,
                spokenReply = "फ़ोटो चुनने के लिए गैलरी खोल रही हूँ।"
            )
        }
        if (containsAny(text, "डॉक्यूमेंट अपलोड", "डॉक्यूमेंट भेजो", "डॉक्यूमेंट खोलो", "पीडीएफ खोलो", "upload document", "pdf")) {
            return HindiVoiceCommand.OpenAttachment(
                isPhoto = false,
                spokenReply = "डॉक्यूमेंट चुनने के लिए फ़ाइल पिकर खोल रही हूँ।"
            )
        }

        // Navigation commands
        if (containsAny(text, "होम खोलो", "होम पर जाओ", "होम स्क्रीन", "open home")) {
            return HindiVoiceCommand.OpenScreen(
                target = HindiVoiceCommand.TargetScreen.HOME,
                spokenReply = "होम स्क्रीन खोल रही हूँ।"
            )
        }
        if (containsAny(text, "पुरानी चैट", "चैट हिस्ट्री", "मेरी चैट", "open history")) {
            return HindiVoiceCommand.OpenScreen(
                target = HindiVoiceCommand.TargetScreen.HISTORY,
                spokenReply = "आपकी पुरानी चैट दिखा रही हूँ।"
            )
        }
        if (containsAny(text, "सेटिंग्स खोलो", "सेटिंग खोलो", "सेटिंग्स पर जाओ", "open settings")) {
            return HindiVoiceCommand.OpenScreen(
                target = HindiVoiceCommand.TargetScreen.SETTINGS,
                spokenReply = "सेटिंग्स खोल रही हूँ।"
            )
        }
        if (containsAny(text, "चैट खोलो", "चैट स्क्रीन", "open chat")) {
            return HindiVoiceCommand.OpenScreen(
                target = HindiVoiceCommand.TargetScreen.CHAT,
                spokenReply = "चैट स्क्रीन खोल रही हूँ।"
            )
        }

        return HindiVoiceCommand.AskGemini(rawInput.trim())
    }

    private fun extractTapTarget(raw: String): String? {
        val trimmed = raw.trim()
        val lower = trimmed.lowercase()
        val hindiSuffixPatterns = listOf(
            "पर टैप करो", "पर टैप करें", "पर क्लिक करो", "पर क्लिक करें",
            "टैप करो", "टैप करें", "क्लिक करो", "क्लिक करें",
            "बटन दबाओ", "दबाओ", "दबाएं"
        )
        for (suffix in hindiSuffixPatterns) {
            if (lower.endsWith(suffix)) {
                val target = trimmed.substring(0, trimmed.length - suffix.length)
                    .trim()
                    .removeSuffix("में")
                    .let { if (it.isBlank() && lower.contains("बीच")) "बीच" else it }
                    .trim()
                if (target.isNotBlank()) return target
            }
        }
        val englishPrefixes = listOf("tap on ", "click on ", "tap ", "click ", "press ")
        for (prefix in englishPrefixes) {
            if (lower.startsWith(prefix)) {
                val target = trimmed.substring(prefix.length).trim()
                if (target.isNotBlank()) return target
            }
        }
        return null
    }

    private fun containsAny(haystack: String, vararg phrases: String): Boolean {
        return phrases.any { phrase -> haystack.contains(phrase) }
    }
}
