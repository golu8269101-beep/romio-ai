package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LocalAppLanguage
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioViolet
import com.example.ui.theme.RomioVioletSoft
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class PrivacyLockMode {
    UNLOCK, SETUP, DISABLE
}

/**
 * Purple neon 3D in-app 4-digit PIN privacy lock screen.
 * PINs are verified/stored exclusively via salted SHA-256 hashes in DataStore.
 */
@Composable
fun PrivacyLockScreen(
    mode: PrivacyLockMode,
    canCancel: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onSavePin: suspend (String) -> Unit,
    onDisableLock: suspend () -> Unit,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(0f) }

    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val titleText = when (mode) {
        PrivacyLockMode.UNLOCK -> lang.pick("Romio AI लॉक है", "Romio AI is Locked")
        PrivacyLockMode.SETUP -> if (firstSetupPin == null) {
            lang.pick("नया 4-अंकों का PIN बनाएं", "Create 4-Digit PIN")
        } else {
            lang.pick("PIN की पुष्टि करें", "Confirm Your PIN")
        }
        PrivacyLockMode.DISABLE -> lang.pick("लॉक हटाने के लिए PIN डालें", "Enter PIN to Remove Lock")
    }

    val subtitleText = when (mode) {
        PrivacyLockMode.UNLOCK -> lang.pick("आगे बढ़ने के लिए अपना 4-अंकों का PIN डालें", "Enter your 4-digit privacy PIN to continue")
        PrivacyLockMode.SETUP -> if (firstSetupPin == null) {
            lang.pick("आपकी चैट और ऐप की सुरक्षा के लिए PIN सेट करें", "Protect your chats and app with a private PIN")
        } else {
            lang.pick("वही 4 अंक दोबारा डालें", "Re-enter the same 4 digits")
        }
        PrivacyLockMode.DISABLE -> lang.pick("प्राइवेसी लॉक बंद करने के लिए वर्तमान PIN जांचें", "Verify current PIN to turn off privacy lock")
    }

    fun triggerError(msg: String) {
        errorMessage = msg
        enteredPin = ""
        scope.launch {
            shakeOffset.snapTo(0f)
            repeat(3) {
                shakeOffset.animateTo(18f, tween(45))
                shakeOffset.animateTo(-18f, tween(45))
            }
            shakeOffset.animateTo(0f, tween(45))
        }
    }

    fun onDigit(digit: String) {
        if (enteredPin.length >= 4) return
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            scope.launch {
                when (mode) {
                    PrivacyLockMode.UNLOCK -> {
                        if (onVerifyPin(updated)) {
                            onUnlocked()
                        } else {
                            triggerError(lang.pick("गलत PIN! कृपया फिर से कोशिश करें।", "Wrong PIN! Please try again."))
                        }
                    }
                    PrivacyLockMode.SETUP -> {
                        val first = firstSetupPin
                        if (first == null) {
                            firstSetupPin = updated
                            enteredPin = ""
                        } else if (first == updated) {
                            onSavePin(updated)
                            onUnlocked()
                        } else {
                            firstSetupPin = null
                            triggerError(lang.pick("दोनों PIN मेल नहीं खाए। फिर से बनाएं।", "PINs did not match. Try again."))
                        }
                    }
                    PrivacyLockMode.DISABLE -> {
                        if (onVerifyPin(updated)) {
                            onDisableLock()
                            onUnlocked()
                        } else {
                            triggerError(lang.pick("गलत PIN! लॉक अभी चालू है।", "Wrong PIN! Lock remains active."))
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF14072A), Color(0xFF2B0E54), Color(0xFF190830))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (canCancel) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .testTag("privacy_lock_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = lang.pick("पीछे जाएं", "Back"),
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Glowing Neon Lock Orb
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .shadow(24.dp, CircleShape, ambientColor = RomioPink, spotColor = RomioViolet)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(RomioViolet, RomioPink)))
                    .border(2.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mode == PrivacyLockMode.DISABLE) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = titleText,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD8B4FE),
                    textAlign = TextAlign.Center
                )
            }

            // 4 PIN Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            ) {
                repeat(4) { idx ->
                    val filled = idx < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) Brush.linearGradient(listOf(RomioPink, RomioVioletSoft))
                                else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.14f)))
                            )
                            .border(
                                width = 2.dp,
                                color = if (filled) Color.White else RomioVioletSoft.copy(alpha = 0.65f),
                                shape = CircleShape
                            )
                    )
                }
            }

            Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFCA5A5),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Neon Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(modifier = Modifier.size(68.dp))
                                "DEL" -> Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(1.dp, Color(0xFFC084FC).copy(alpha = 0.45f), CircleShape)
                                        .clickable {
                                            if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                            errorMessage = null
                                        }
                                        .testTag("pin_key_backspace"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = lang.pick("हटाएं", "Backspace"),
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                else -> Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF4C1D95).copy(alpha = 0.72f), Color(0xFF831843).copy(alpha = 0.56f))
                                            )
                                        )
                                        .border(1.5.dp, Color(0xFFE879F9).copy(alpha = 0.65f), CircleShape)
                                        .clickable { onDigit(key) }
                                        .testTag("pin_key_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
