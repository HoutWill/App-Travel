package com.example.travelapp.feature.featuredmap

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.sin

private data class CloudSeed(
    val xStart: Float,
    val yFrac: Float,
    val scale: Float,
    val speed: Float,
)

private val CLOUD_SEEDS = listOf(
    CloudSeed(0.05f, 0.08f, 1.05f, 1.00f),
    CloudSeed(0.42f, 0.14f, 0.85f, 0.72f),
    CloudSeed(0.76f, 0.06f, 1.25f, 0.88f),
)

private data class StarSeed(val x: Float, val y: Float, val r: Float, val phase: Float)

private val STAR_SEEDS = List(26) { i ->
    StarSeed(
        x = ((i * 37 + 13) % 100) / 100f,
        y = ((i * 23 + 7) % 18) / 100f,
        r = if (i % 5 == 0) 2.2f else 1.3f,
        phase = i * 0.73f,
    )
}

/**
 * Optional draw-phase sky overlay (OFF by default to save battery & GPU redraws on budget phones).
 * Shows soft drifting clouds in Day mode or twinkling stars at Night.
 */
@Composable
internal fun WorldAtmosphereOverlay(
    lighting: EffectiveLighting,
    tilt: Float,
    showClouds: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!showClouds || tilt < 34f) return
    val isNight = lighting == EffectiveLighting.NIGHT

    val transition = rememberInfiniteTransition(label = "world_atmo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(42_000, easing = LinearEasing), RepeatMode.Restart),
        label = "sky_phase",
    )
    val skyFade = ((tilt - 30f) / 30f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (isNight) {
            val angle = phase * 75.398f // ~12 twinkle cycles per cloud loop
            STAR_SEEDS.forEach { s ->
                val tw = 0.45f + 0.55f * (0.5f + 0.5f * sin(angle + s.phase))
                drawCircle(
                    color = Color(0xFFE0F2FE).copy(alpha = tw * 0.72f * skyFade),
                    radius = s.r * density,
                    center = Offset(s.x * w, s.y * h),
                )
            }
        } else {
            val col = Color.White.copy(alpha = 0.28f * skyFade)
            CLOUD_SEEDS.forEach { c ->
                val cx = (((c.xStart + phase * c.speed) % 1.38f) - 0.19f) * w
                val cy = c.yFrac * h
                val baseR = 36f * density * c.scale
                drawCircle(col, radius = baseR * 0.78f, center = Offset(cx - baseR * 0.85f, cy + baseR * 0.12f))
                drawCircle(col, radius = baseR, center = Offset(cx, cy - baseR * 0.08f))
                drawCircle(col, radius = baseR * 0.72f, center = Offset(cx + baseR * 0.90f, cy + baseR * 0.14f))
            }
        }
    }
}
