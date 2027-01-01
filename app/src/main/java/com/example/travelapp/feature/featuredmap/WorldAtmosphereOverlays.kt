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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.sin

private data class CloudSeed(
    val xStart: Float,
    val yFrac: Float,
    val scale: Float,
    val speed: Float,
    val isShadow: Boolean,
)

private val CLOUD_SEEDS = listOf(
    CloudSeed(0.05f, 0.08f, 1.05f, 1.00f, false),
    CloudSeed(0.42f, 0.14f, 0.85f, 0.72f, false),
    CloudSeed(0.76f, 0.06f, 1.25f, 0.88f, false),
    CloudSeed(0.18f, 0.22f, 0.90f, 1.15f, false),
    CloudSeed(0.62f, 0.26f, 1.10f, 0.65f, false),
    // Soft translucent ground cloud shadows drifting across the city
    CloudSeed(0.12f, 0.45f, 2.20f, 0.78f, true),
    CloudSeed(0.68f, 0.62f, 2.60f, 0.62f, true),
    CloudSeed(0.35f, 0.80f, 1.95f, 0.90f, true),
)

private data class StarSeed(val x: Float, val y: Float, val r: Float, val phase: Float)

private val STAR_SEEDS = List(28) { i ->
    StarSeed(
        x = ((i * 37 + 13) % 100) / 100f,
        y = ((i * 23 + 7) % 19) / 100f,
        r = if (i % 5 == 0) 2.2f else 1.3f,
        phase = i * 0.73f,
    )
}

private data class RainDropSeed(val x: Float, val yOffset: Float, val speed: Float, val len: Float)

private val RAIN_SEEDS = List(58) { i ->
    RainDropSeed(
        x = ((i * 41 + 19) % 100) / 100f,
        yOffset = ((i * 53 + 11) % 100) / 100f,
        speed = 0.85f + (i % 5) * 0.14f,
        len = 24f + (i % 4) * 9f,
    )
}

/**
 * Lightweight draw-phase atmospheric layer (stars at night, soft drifting clouds + ground cloud shadows,
 * angled tropical rain streaks) with ZERO recomposition per frame.
 */
@Composable
internal fun WorldAtmosphereOverlay(
    lighting: EffectiveLighting,
    weather: EffectiveWeather,
    tilt: Float,
    showClouds: Boolean,
    modifier: Modifier = Modifier,
) {
    val showRain = weather == EffectiveWeather.RAIN
    val showStars = lighting == EffectiveLighting.NIGHT && weather == EffectiveWeather.CLEAR && tilt >= 36f
    val showAnyClouds = showClouds && (weather != EffectiveWeather.CLEAR || tilt >= 32f)
    if (!showRain && !showStars && !showAnyClouds) return

    val transition = rememberInfiniteTransition(label = "world_atmo")
    val cloudPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(42_000, easing = LinearEasing), RepeatMode.Restart),
        label = "cloud_drift",
    )
    val rainPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Restart),
        label = "rain_fall",
    )
    val twinklePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(3_600, easing = LinearEasing), RepeatMode.Restart),
        label = "star_twinkle",
    )

    val cloudColor = when (lighting) {
        EffectiveLighting.DAY -> if (showRain) Color(0xFF94A3B8) else Color(0xFFFFFFFF)
        EffectiveLighting.SUNSET -> if (showRain) Color(0xFF7C6B78) else Color(0xFFFED7AA)
        EffectiveLighting.NIGHT -> Color(0xFF334155)
    }
    val cloudAlpha = when (weather) {
        EffectiveWeather.RAIN -> if (lighting == EffectiveLighting.NIGHT) 0.34f else 0.48f
        EffectiveWeather.CLOUDY -> if (lighting == EffectiveLighting.NIGHT) 0.24f else 0.38f
        EffectiveWeather.CLEAR -> if (lighting == EffectiveLighting.NIGHT) 0.0f else 0.22f
    }
    val shadowAlpha = when (weather) {
        EffectiveWeather.RAIN -> 0.14f
        EffectiveWeather.CLOUDY -> 0.10f
        EffectiveWeather.CLEAR -> 0.0f
    }
    val skyFade = ((tilt - 24f) / 34f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Twinkling stars at night (clear sky strip)
        if (showStars) {
            STAR_SEEDS.forEach { s ->
                val tw = 0.45f + 0.55f * (0.5f + 0.5f * sin(twinklePhase + s.phase))
                drawCircle(
                    color = Color(0xFFE0F2FE).copy(alpha = tw * 0.72f * skyFade),
                    radius = s.r * density,
                    center = Offset(s.x * w, s.y * h),
                )
            }
        }

        // Drifting clouds (sky puffs near horizon + soft ground shadows over city)
        if (showAnyClouds) {
            CLOUD_SEEDS.forEachIndexed { idx, c ->
                if (c.isShadow && shadowAlpha <= 0f) return@forEachIndexed
                if (!c.isShadow && weather == EffectiveWeather.CLEAR && idx >= 3) return@forEachIndexed
                val wrapX = ((c.xStart + cloudPhase * c.speed) % 1.38f) - 0.19f
                val cx = wrapX * w
                val cy = c.yFrac * h
                val baseR = 38f * density * c.scale
                if (c.isShadow) {
                    drawOval(
                        color = Color(0xFF0F172A).copy(alpha = shadowAlpha),
                        topLeft = Offset(cx - baseR * 1.6f, cy - baseR * 0.55f),
                        size = androidx.compose.ui.geometry.Size(baseR * 3.2f, baseR * 1.1f),
                    )
                } else {
                    val col = cloudColor.copy(alpha = cloudAlpha * (if (weather == EffectiveWeather.CLEAR) skyFade else 1f))
                    drawCircle(col, radius = baseR * 0.78f, center = Offset(cx - baseR * 0.85f, cy + baseR * 0.12f))
                    drawCircle(col, radius = baseR, center = Offset(cx, cy - baseR * 0.08f))
                    drawCircle(col, radius = baseR * 0.72f, center = Offset(cx + baseR * 0.90f, cy + baseR * 0.14f))
                }
            }
        }

        // Crisp angled rain streaks (zero allocations!)
        if (showRain) {
            val dropColor = when (lighting) {
                EffectiveLighting.NIGHT -> Color(0xFFBAE6FD).copy(alpha = 0.42f)
                EffectiveLighting.SUNSET -> Color(0xFFE0F2FE).copy(alpha = 0.45f)
                EffectiveLighting.DAY -> Color(0xFFE2E8F0).copy(alpha = 0.52f)
            }
            val slantX = -10f * density
            RAIN_SEEDS.forEach { d ->
                val yProg = (d.yOffset + rainPhase * d.speed) % 1.0f
                val x = ((d.x - yProg * 0.12f) + 1.0f) % 1.0f * w
                val y = yProg * (h + 60f * density) - 30f * density
                val len = d.len * density
                drawLine(
                    color = dropColor,
                    start = Offset(x, y),
                    end = Offset(x + slantX, y + len),
                    strokeWidth = 1.35f * density,
                    cap = StrokeCap.Round,
                    pathEffect = null,
                )
            }
        }
    }
}
