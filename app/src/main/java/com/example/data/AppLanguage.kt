package com.example.data

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Supported in-app languages for Romio AI. Hindi (India) is the default.
 */
enum class AppLanguage(val code: String, val speechTag: String, val badgeLabel: String) {
    HI(code = "hi", speechTag = "hi-IN", badgeLabel = "हिं"),
    EN(code = "en", speechTag = "en-IN", badgeLabel = "EN");

    fun pick(hi: String, en: String): String = if (this == HI) hi else en

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HI
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.HI }
