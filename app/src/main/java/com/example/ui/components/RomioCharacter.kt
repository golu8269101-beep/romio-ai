package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RomioCharacterProfile
import com.example.data.RomioCharacters
import com.example.ui.theme.RomioGoldSparkle
import com.example.ui.theme.RomioPink
import com.example.ui.theme.RomioPinkSoft
import com.example.ui.theme.RomioViolet
import com.example.ui.theme.RomioVioletSoft
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class RomioMood {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    HAPPY
}

/**
 * Cute animated 3D female AI character with live aura halo, per-character animation style,
 * RMS-reactive listening rings, speaking bounce, and orbiting sparkles.
 */
@Composable
fun RomioCharacter(
    mood: RomioMood,
    size: Dp = 156.dp,
    rmsLevel: Float = 0f,
    character: RomioCharacterProfile = RomioCharacters.CUTE,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = com.example.data.LocalCharacterAnimationEnabled.current
    val infinite = rememberInfiniteTransition(label = "romio_anim_${character.id}")

    val smoothRms by animateFloatAsState(
        targetValue = if (animationsEnabled && mood == RomioMood.LISTENING) rmsLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.72f),
        label = "smooth_rms"
    )

    val bobAmp = when (mood) {
        RomioMood.SPEAKING -> character.bobAmplitude * 1.15f
        RomioMood.LISTENING -> character.bobAmplitude * 0.9f
        else -> character.bobAmplitude
    }

    val rawBob by infinite.animateFloat(
        initialValue = -bobAmp,
        targetValue = bobAmp,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    RomioMood.SPEAKING -> (character.bobDurationMs * 0.42f).toInt().coerceAtLeast(520)
                    RomioMood.LISTENING -> (character.bobDurationMs * 0.65f).toInt().coerceAtLeast(780)
                    else -> character.bobDurationMs
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val bob = if (animationsEnabled) rawBob else 0f

    val baseTilt = when (mood) {
        RomioMood.THINKING -> character.tiltAngle * 1.45f
        RomioMood.SPEAKING -> character.tiltAngle * 1.1f
        else -> character.tiltAngle
    }

    val rawTilt by infinite.animateFloat(
        initialValue = -baseTilt,
        targetValue = baseTilt,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    RomioMood.SPEAKING -> (character.bobDurationMs * 0.48f).toInt().coerceAtLeast(620)
                    RomioMood.THINKING -> 1250
                    else -> (character.bobDurationMs * 1.25f).toInt().coerceAtLeast(1500)
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )
    val tilt = if (animationsEnabled) rawTilt else 0f

    val rawBasePulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = when (mood) {
            RomioMood.LISTENING -> 1.07f
            RomioMood.SPEAKING -> 1.06f
            RomioMood.HAPPY -> 1.04f
            else -> 1.02f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (mood == RomioMood.LISTENING || mood == RomioMood.SPEAKING) 460 else 1800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val basePulse = if (animationsEnabled) rawBasePulse else 1f

    val effectiveScale = basePulse + (smoothRms * 0.08f)

    val rawOrbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    RomioMood.THINKING -> (character.orbitDurationMs * 0.4f).toInt().coerceAtLeast(2400)
                    RomioMood.SPEAKING -> (character.orbitDurationMs * 0.6f).toInt().coerceAtLeast(3600)
                    else -> character.orbitDurationMs
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val orbitAngle = if (animationsEnabled) rawOrbitAngle else 28f

    val rawWaveProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == RomioMood.SPEAKING) 1050 else 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )
    val waveProgress = if (animationsEnabled) rawWaveProgress else 0f

    val auraColors = when (mood) {
        RomioMood.LISTENING -> listOf(character.auraPrimary, Color(0xFFF43F5E), character.auraSecondary)
        RomioMood.THINKING -> listOf(character.auraSecondary, character.sparkleColor, character.auraPrimary)
        RomioMood.SPEAKING -> listOf(character.auraPrimary, character.auraSecondary, RomioPinkSoft)
        else -> listOf(character.auraSecondary, character.auraPrimary, character.auraSecondary)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(character.drawableRes)
    } else null

    val cdText = "${character.nameHi} - ${stringResource(R.string.cd_romio_avatar)}"

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Animated aura halo, voice soundwave ripples & orbiting sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.36f

            // Soft radial glow behind the character
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColors[0].copy(alpha = 0.52f + smoothRms * 0.2f),
                        auraColors[1].copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * (1.46f + smoothRms * 0.24f) * basePulse
                ),
                radius = baseRadius * (1.46f + smoothRms * 0.24f) * basePulse,
                center = center
            )

            // Active listening & speaking expanding soundwave rings
            if (mood == RomioMood.LISTENING || mood == RomioMood.SPEAKING) {
                val ringCount = if (size >= 160.dp) 3 else 2
                for (i in 0 until ringCount) {
                    val p = (waveProgress + i.toFloat() / ringCount) % 1f
                    val boost = if (mood == RomioMood.LISTENING) smoothRms * 0.16f else 0.04f
                    drawCircle(
                        color = (if (mood == RomioMood.LISTENING) character.auraPrimary else character.auraSecondary)
                            .copy(alpha = (1f - p) * 0.65f),
                        radius = baseRadius * (1.03f + p * (0.42f + boost)),
                        center = center,
                        style = Stroke(width = (3.2.dp.toPx()) * (1f - p * 0.5f))
                    )
                }
            }

            // Rotating glowing halo ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        auraColors[0].copy(alpha = 0.85f),
                        Color.Transparent,
                        auraColors[1].copy(alpha = 0.9f),
                        Color.Transparent,
                        auraColors[0].copy(alpha = 0.85f)
                    ),
                    center = center
                ),
                radius = baseRadius * (1.14f + smoothRms * 0.06f),
                center = center,
                style = Stroke(width = if (size >= 150.dp) 4.dp.toPx() else 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Orbiting sparkle pearls tuned per character
            val sparkleCount = when {
                size >= 96.dp -> character.sparkleCount
                size >= 74.dp -> character.sparkleCount.coerceAtMost(4)
                else -> 2
            }
            for (i in 0 until sparkleCount) {
                val angleRad = (orbitAngle + i * (360f / sparkleCount)) * PI.toFloat() / 180f
                val dist = baseRadius * (1.22f + 0.07f * sin(angleRad * 2f) + smoothRms * 0.1f)
                val sx = center.x + cos(angleRad) * dist
                val sy = center.y + sin(angleRad) * dist
                val dotColor = if (i % 2 == 0) character.auraPrimary else character.sparkleColor
                drawCircle(
                    color = dotColor.copy(alpha = 0.94f),
                    radius = (if (i % 2 == 0) 4.dp else 2.8.dp).toPx()
                        .coerceAtMost(this.size.minDimension * 0.036f),
                    center = Offset(sx, sy)
                )
            }
        }

        // Levitating glossy 3D orb containing the active 3D female AI character
        val innerSize = size * 0.72f
        Box(
            modifier = Modifier
                .size(innerSize)
                .graphicsLayer {
                    translationY = bob * (size.value / 160f) * density
                    rotationZ = tilt
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                }
                .shadow(
                    elevation = if (size >= 150.dp) 22.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = character.auraSecondary.copy(alpha = 0.45f),
                    spotColor = character.auraPrimary.copy(alpha = 0.52f)
                )
                .clip(CircleShape)
                .border(
                    width = if (size >= 90.dp) 3.5.dp else 2.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.95f), character.auraPrimary, character.auraSecondary)
                    ),
                    shape = CircleShape
                )
                .padding(0.dp),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(
                targetState = character.drawableRes,
                animationSpec = tween(durationMillis = 360),
                label = "character_portrait_crossfade"
            ) { resId ->
                AsyncImage(
                    model = resId,
                    contentDescription = cdText,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

/**
 * Animated equalizer bars reacting to user mic volume (LISTENING) or natural speaking rhythm (SPEAKING).
 */
@Composable
fun VoiceEqualizerBars(
    mood: RomioMood,
    rmsLevel: Float = 0f,
    barCount: Int = 9,
    maxHeight: Dp = 44.dp,
    primaryColor: Color = RomioPink,
    secondaryColor: Color = RomioVioletSoft,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "eq_bars")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == RomioMood.SPEAKING) 680 else 920, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val mid = (barCount - 1) / 2f
        for (i in 0 until barCount) {
            val centerBias = 1f - (abs(i - mid) / (mid + 1f)) * 0.55f
            val wave = (sin(phase + i * 0.85f) * 0.5f + 0.5f)
            val heightFraction = when (mood) {
                RomioMood.LISTENING -> (0.18f + (rmsLevel.coerceIn(0f, 1f) * 0.55f + wave * 0.35f) * centerBias)
                    .coerceIn(0.14f, 1f)
                RomioMood.SPEAKING -> (0.22f + wave * 0.72f * centerBias).coerceIn(0.16f, 1f)
                RomioMood.THINKING -> (0.16f + wave * 0.28f * centerBias).coerceIn(0.14f, 0.5f)
                else -> (0.14f + 0.08f * centerBias).coerceIn(0.12f, 0.28f)
            }

            val barColor = when {
                mood == RomioMood.LISTENING -> if (i % 2 == 0) primaryColor else secondaryColor
                mood == RomioMood.SPEAKING -> if (i % 2 == 0) secondaryColor else primaryColor
                else -> secondaryColor.copy(alpha = 0.55f)
            }

            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(maxHeight * heightFraction)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

