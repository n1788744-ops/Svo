package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.SnowIntensity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SnowflakeParticle(
    val xFraction: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val alpha: Float,
    val isCrystal: Boolean,
    val rotationSpeed: Float,
)

@Composable
fun SnowfallOverlay(
    intensity: SnowIntensity,
    tintColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    if (intensity == SnowIntensity.OFF || intensity.flakeCount <= 0) return

    val particles = remember(intensity) {
        val rng = Random(2027)
        List(intensity.flakeCount) { index ->
            SnowflakeParticle(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radiusDp = if (index % 3 == 0) rng.nextFloat() * 5.5f + 4.5f else rng.nextFloat() * 2.8f + 1.8f,
                speedFactor = (rng.nextFloat() * 0.7f + 0.55f) * intensity.speedMultiplier,
                swayAmp = rng.nextFloat() * 22f + 8f,
                swayFreq = rng.nextFloat() * 1.4f + 0.8f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = if (index % 3 == 0) rng.nextFloat() * 0.45f + 0.4f else rng.nextFloat() * 0.5f + 0.25f,
                isCrystal = index % 3 == 0,
                rotationSpeed = (if (rng.nextBoolean()) 1f else -1f) * (rng.nextFloat() * 120f + 40f),
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "snowfall_transition")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "snowfall_progress",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val timeRad = progress * 2f * PI.toFloat()

        for (p in particles) {
            // Wrap vertically cleanly for continuous snowfall
            val yNorm = (p.yOffset + progress * p.speedFactor * 2f) % 1.12f - 0.06f
            val y = yNorm * h
            val sway = sin(timeRad * p.swayFreq + p.phase) * p.swayAmp * density
            val x = ((p.xFraction * w + sway) + w) % w
            val radiusPx = p.radiusDp * density
            val flakeColor = tintColor.copy(alpha = p.alpha)

            if (p.isCrystal) {
                rotate(
                    degrees = progress * p.rotationSpeed + p.phase * 57f,
                    pivot = Offset(x, y),
                ) {
                    drawCrystalSnowflake(
                        center = Offset(x, y),
                        radius = radiusPx,
                        color = flakeColor,
                        strokeWidth = (1.1f * density).coerceAtLeast(1f),
                    )
                }
            } else {
                drawCircle(
                    color = flakeColor,
                    radius = radiusPx,
                    center = Offset(x, y),
                )
            }
        }
    }
}

private fun DrawScope.drawCrystalSnowflake(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
) {
    for (i in 0 until 6) {
        val angle = i * (PI / 3.0)
        val endX = center.x + (cos(angle) * radius).toFloat()
        val endY = center.y + (sin(angle) * radius).toFloat()
        drawLine(
            color = color,
            start = center,
            end = Offset(endX, endY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        val branchBase = radius * 0.56f
        val branchLen = radius * 0.30f
        val bx = center.x + (cos(angle) * branchBase).toFloat()
        val by = center.y + (sin(angle) * branchBase).toFloat()
        for (dir in intArrayOf(-1, 1)) {
            val bAngle = angle + dir * 0.72
            val bex = bx + (cos(bAngle) * branchLen).toFloat()
            val bey = by + (sin(bAngle) * branchLen).toFloat()
            drawLine(
                color = color,
                start = Offset(bx, by),
                end = Offset(bex, bey),
                strokeWidth = strokeWidth * 0.8f,
                cap = StrokeCap.Round,
            )
        }
    }
}
