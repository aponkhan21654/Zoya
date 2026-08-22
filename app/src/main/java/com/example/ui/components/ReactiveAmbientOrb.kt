package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.VoiceSessionState
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletGlow
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanGlow
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPinkGlow
import com.example.ui.theme.StateConnectingGold
import com.example.ui.theme.StateListeningCyan
import com.example.ui.theme.StateSpeakingMagenta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ReactiveAmbientOrb(
    sessionState: VoiceSessionState,
    inputAmplitude: Float,
    outputAmplitude: Float,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OrbTransitions")

    // Continuous rotation angle for orbiting particles and plasma
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "OrbRotation"
    )

    // Fast rotation for Connecting state
    val fastRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "FastRotation"
    )

    // Idle breathing scale
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "IdlePulse"
    )

    // Smooth animated amplitude response
    val animatedMicAmp = remember { Animatable(0f) }
    LaunchedEffect(inputAmplitude) {
        animatedMicAmp.animateTo(
            targetValue = inputAmplitude.coerceIn(0f, 1f),
            animationSpec = tween(60, easing = LinearEasing)
        )
    }

    val animatedSpeakerAmp = remember { Animatable(0f) }
    LaunchedEffect(outputAmplitude) {
        animatedSpeakerAmp.animateTo(
            targetValue = outputAmplitude.coerceIn(0f, 1f),
            animationSpec = tween(60, easing = LinearEasing)
        )
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(300.dp)
            .testTag("central_ambient_orb")
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(bounded = false, radius = 150.dp),
                onClick = onOrbClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.28f

            when (sessionState) {
                VoiceSessionState.IDLE -> {
                    // IDLE STATE: Static dimmed pulse with orbital rings
                    val currentRadius = baseRadius * idlePulse

                    // Outer soft glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricVioletGlow, Color.Transparent),
                            center = center,
                            radius = currentRadius * 1.8f
                        ),
                        radius = currentRadius * 1.8f,
                        center = center
                    )

                    // Ambient orbital ring 1
                    drawCircle(
                        color = ElectricViolet.copy(alpha = 0.35f),
                        radius = currentRadius * 1.35f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Ambient orbital ring 2
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.25f),
                        radius = currentRadius * 1.55f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Core Orb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ElectricViolet.copy(alpha = 0.85f),
                                Color(0xFF4A00E0).copy(alpha = 0.9f),
                                Color(0xFF190033)
                            ),
                            center = center,
                            radius = currentRadius
                        ),
                        radius = currentRadius,
                        center = center
                    )

                    // Inner bright core
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.7f), Color.Transparent),
                            center = center,
                            radius = currentRadius * 0.45f
                        ),
                        radius = currentRadius * 0.45f,
                        center = center
                    )

                    // Orbital satellite dot
                    val satAngle = Math.toRadians(rotationAngle.toDouble())
                    val satX = center.x + (currentRadius * 1.35f) * cos(satAngle).toFloat()
                    val satY = center.y + (currentRadius * 1.35f) * sin(satAngle).toFloat()
                    drawCircle(
                        color = NeonCyan,
                        radius = 4.dp.toPx(),
                        center = Offset(satX, satY)
                    )
                }

                VoiceSessionState.CONNECTING -> {
                    // CONNECTING STATE: Rapid spinning glowing rings & gold/cyan energy ring
                    val pulse = baseRadius * (1f + 0.08f * sin(Math.toRadians(fastRotation.toDouble() * 3)).toFloat())

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(StateConnectingGold.copy(alpha = 0.4f), Color.Transparent),
                            center = center,
                            radius = pulse * 2f
                        ),
                        radius = pulse * 2f,
                        center = center
                    )

                    // Fast rotating arc ring 1
                    for (i in 0 until 4) {
                        val startAngle = fastRotation + (i * 90f)
                        drawArc(
                            color = StateConnectingGold,
                            startAngle = startAngle,
                            sweepAngle = 55f,
                            useCenter = false,
                            topLeft = Offset(center.x - pulse * 1.4f, center.y - pulse * 1.4f),
                            size = androidx.compose.ui.geometry.Size(pulse * 2.8f, pulse * 2.8f),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    // Fast rotating inner ring (reverse)
                    for (i in 0 until 3) {
                        val startAngle = -fastRotation * 1.5f + (i * 120f)
                        drawArc(
                            color = NeonCyan,
                            startAngle = startAngle,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(center.x - pulse * 1.15f, center.y - pulse * 1.15f),
                            size = androidx.compose.ui.geometry.Size(pulse * 2.3f, pulse * 2.3f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Center Gold core
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, StateConnectingGold, Color(0xFF5A3E00)),
                            center = center,
                            radius = pulse
                        ),
                        radius = pulse,
                        center = center
                    )
                }

                VoiceSessionState.LISTENING -> {
                    // LISTENING STATE: Fluid neon-cyan wave expansion tracking mic input
                    val amp = animatedMicAmp.value
                    val currentRadius = baseRadius * (1f + amp * 0.45f)

                    // Multi-layer outer reactive shockwaves
                    val waveCount = 4
                    for (w in 1..waveCount) {
                        val waveRadius = currentRadius + (w * 22.dp.toPx() * (0.3f + amp * 0.8f))
                        val alpha = (1f - (w.toFloat() / (waveCount + 1))) * (0.35f + amp * 0.65f)
                        drawCircle(
                            color = StateListeningCyan.copy(alpha = alpha.coerceIn(0f, 1f)),
                            radius = waveRadius,
                            center = center,
                            style = Stroke(width = (3.dp.toPx() * (1f - w * 0.15f)))
                        )
                    }

                    // Fluid harmonic polygon waveform
                    val path = Path()
                    val points = 32
                    val angleStep = (2 * PI) / points
                    for (p in 0 until points) {
                        val rad = p * angleStep
                        val waveOffset = sin(rad * 4 + rotationAngle * 0.1) * (15f * amp) +
                                         cos(rad * 6 - rotationAngle * 0.15) * (10f * amp)
                        val r = currentRadius + waveOffset.toFloat()
                        val px = center.x + r * cos(rad).toFloat()
                        val py = center.y + r * sin(rad).toFloat()
                        if (p == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()

                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                NeonCyan.copy(alpha = 0.9f),
                                Color(0xFF005577)
                            ),
                            center = center,
                            radius = currentRadius * 1.2f
                        )
                    )

                    // Inner bright acoustic core
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, NeonCyanGlow, Color.Transparent),
                            center = center,
                            radius = currentRadius * 0.55f
                        ),
                        radius = currentRadius * 0.55f,
                        center = center
                    )
                }

                VoiceSessionState.SPEAKING -> {
                    // SPEAKING STATE: Dynamic magenta/pink aura scaling to audio output amplitude
                    val amp = animatedSpeakerAmp.value
                    val currentRadius = baseRadius * (1f + amp * 0.6f)

                    // Outer intense magenta aura glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonPinkGlow.copy(alpha = 0.8f * (0.5f + amp * 0.5f)),
                                ElectricVioletGlow,
                                Color.Transparent
                            ),
                            center = center,
                            radius = currentRadius * (2.2f + amp * 0.5f)
                        ),
                        radius = currentRadius * (2.2f + amp * 0.5f),
                        center = center
                    )

                    // Animated undulating flame aura
                    val flamePath = Path()
                    val flamePoints = 40
                    val angleStep = (2 * PI) / flamePoints
                    for (p in 0 until flamePoints) {
                        val rad = p * angleStep
                        val frequencyScale = (sin(rad * 5 + rotationAngle * 0.2) * 20f +
                                              sin(rad * 8 - rotationAngle * 0.3) * 12f) * (0.3f + amp * 0.9f)
                        val r = currentRadius + frequencyScale.toFloat()
                        val px = center.x + r * cos(rad).toFloat()
                        val py = center.y + r * sin(rad).toFloat()
                        if (p == 0) flamePath.moveTo(px, py) else flamePath.lineTo(px, py)
                    }
                    flamePath.close()

                    drawPath(
                        path = flamePath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White,
                                NeonMagenta,
                                ElectricViolet,
                                Color(0xFF33001B)
                            ),
                            center = center,
                            radius = currentRadius * 1.3f
                        )
                    )

                    // Sassy electric rings
                    drawCircle(
                        color = NeonMagenta.copy(alpha = (0.4f + amp * 0.5f).coerceIn(0f, 1f)),
                        radius = currentRadius * (1.3f + amp * 0.3f),
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                VoiceSessionState.THINKING -> {
                    // THINKING STATE: Cosmic swirling multicolored plasma ring
                    val pulse = baseRadius * (1f + 0.1f * sin(Math.toRadians(rotationAngle.toDouble() * 2)).toFloat())

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricVioletGlow, NeonCyanGlow, Color.Transparent),
                            center = center,
                            radius = pulse * 1.8f
                        ),
                        radius = pulse * 1.8f,
                        center = center
                    )

                    // Tri-color swirling arcs
                    for (i in 0 until 3) {
                        val angle = rotationAngle * 2f + (i * 120f)
                        val color = when (i) {
                            0 -> NeonCyan
                            1 -> NeonMagenta
                            else -> ElectricViolet
                        }
                        drawArc(
                            color = color,
                            startAngle = angle,
                            sweepAngle = 80f,
                            useCenter = false,
                            topLeft = Offset(center.x - pulse * 1.25f, center.y - pulse * 1.25f),
                            size = androidx.compose.ui.geometry.Size(pulse * 2.5f, pulse * 2.5f),
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, ElectricViolet, Color(0xFF100028)),
                            center = center,
                            radius = pulse
                        ),
                        radius = pulse,
                        center = center
                    )
                }

                VoiceSessionState.ERROR -> {
                    drawCircle(
                        color = Color(0xFFFF3366).copy(alpha = 0.5f),
                        radius = baseRadius * 1.4f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xFFFF3366), Color(0xFF33000D)),
                            center = center,
                            radius = baseRadius
                        ),
                        radius = baseRadius,
                        center = center
                    )
                }
            }
        }
    }
}
