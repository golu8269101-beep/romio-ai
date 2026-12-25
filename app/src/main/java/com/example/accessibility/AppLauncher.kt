package com.example.accessibility

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Launches external Android apps cleanly using standard Intents with honest Hindi feedback.
 */
object RomioAppLauncher {

    fun openExternalApp(context: Context, target: ExternalAppTarget): ScreenControlResult {
        return when (target) {
            ExternalAppTarget.SETTINGS -> {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(intent)
                    ScreenControlResult.Success("फ़ोन सेटिंग्स खोल दी गई हैं।")
                }.getOrElse {
                    ScreenControlResult.NotFound("फ़ोन सेटिंग्स नहीं खुल सकीं।")
                }
            }

            ExternalAppTarget.WHATSAPP -> {
                val pm = context.packageManager
                val intent = pm.getLaunchIntentForPackage(target.primaryPackage)
                    ?: target.fallbackPackage?.let { pm.getLaunchIntentForPackage(it) }
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching {
                        context.startActivity(intent)
                        ScreenControlResult.Success("WhatsApp खोल दिया गया है।")
                    }.getOrElse {
                        ScreenControlResult.NotFound("WhatsApp खोलने में समस्या आई।")
                    }
                } else {
                    ScreenControlResult.NotFound("इस फ़ोन में WhatsApp इंस्टॉल नहीं मिला।")
                }
            }

            ExternalAppTarget.YOUTUBE -> {
                val pm = context.packageManager
                val intent = pm.getLaunchIntentForPackage(target.primaryPackage)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching {
                        context.startActivity(intent)
                        ScreenControlResult.Success("YouTube खोल दिया गया है।")
                    }.getOrElse {
                        ScreenControlResult.NotFound("YouTube खोलने में समस्या आई।")
                    }
                } else {
                    val webIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://m.youtube.com")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching {
                        context.startActivity(webIntent)
                        ScreenControlResult.Success("YouTube ब्राउज़र में खोल दिया गया है।")
                    }.getOrElse {
                        ScreenControlResult.NotFound("YouTube उपलब्ध नहीं है।")
                    }
                }
            }
        }
    }

    fun openAccessibilitySettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
