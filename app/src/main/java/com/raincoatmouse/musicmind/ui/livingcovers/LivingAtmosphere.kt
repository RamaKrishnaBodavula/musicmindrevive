package com.raincoatmouse.musicmind.ui.livingcovers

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

private data class SnowFlake(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speed: Float,
    val drift: Float,
    val alpha: Float,
)

/**
 * Single-Canvas Living Covers atmosphere layer rendered behind Spotlight & Vinyl Player.
 * - Untagged albums ([scene] == null): calm palette-tinted ambient glow only.
 * - [CoverScene.SNOW] (Kid A): subtle layered mountain peak silhouettes + drifting snow.
 * - Respects [animateMotion] (freezes peacefully when system animations are off or invisible).
 */
@Composable
fun LivingAtmosphereBackground(
    palette: LivingPalette,
    scene: CoverScene?,
    animateMotion: Boolean,
    showTint: Boolean,
    modifier: Modifier = Modifier,
) {
    val flakes =
        remember {
            val rng = Random(2000)
            List(28) {
                SnowFlake(
                    xFrac = rng.nextFloat(),
                    yFrac = rng.nextFloat(),
                    radiusDp = 1.0f + rng.nextFloat() * 1.9f,
                    speed = 0.55f + rng.nextFloat() * 0.85f,
                    drift = 0.012f + rng.nextFloat() * 0.025f,
                    alpha = 0.22f + rng.nextFloat() * 0.45f,
                )
            }
        }

    val phase =
        if (animateMotion && showTint) {
            val transition = rememberInfiniteTransition(label = "living_atmosphere")
            val t by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 16_000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "atmosphere_phase",
            )
            t
        } else {
            0f
        }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.base)

        if (showTint) {
            val drift = sin(phase * Math.PI * 2.0).toFloat() * 0.06f
            // Subtle palette-tinted radial blooms
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(palette.glowPrimary.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(size.width * (0.22f + drift), size.height * 0.18f),
                        radius = size.width * 0.92f,
                    ),
                center = Offset(size.width * (0.22f + drift), size.height * 0.18f),
                radius = size.width * 0.92f,
            )
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(palette.glowSecondary.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * (0.82f - drift), size.height * 0.52f),
                        radius = size.width * 0.85f,
                    ),
                center = Offset(size.width * (0.82f - drift), size.height * 0.52f),
                radius = size.width * 0.85f,
            )

            if (scene == CoverScene.SNOW) {
                drawSnowPeaks(palette)
                drawSnowFlakes(flakes, phase, palette.isLight)
            }
        }
    }
}

private fun DrawScope.drawSnowPeaks(palette: LivingPalette) {
    val w = size.width
    val h = size.height
    val baseHorizon = h * 0.90f

    // Far jagged peak range sitting calmly beneath the dissolved cover area
    val farColor = lerp(palette.base, if (palette.isLight) Color(0xFF6E8299) else Color(0xFF2B4157), 0.44f)
    val farPath =
        Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseHorizon - h * 0.08f)
            lineTo(w * 0.16f, baseHorizon - h * 0.16f)
            lineTo(w * 0.31f, baseHorizon - h * 0.09f)
            lineTo(w * 0.49f, baseHorizon - h * 0.20f)
            lineTo(w * 0.67f, baseHorizon - h * 0.11f)
            lineTo(w * 0.84f, baseHorizon - h * 0.18f)
            lineTo(w, baseHorizon - h * 0.10f)
            lineTo(w, h)
            close()
        }
    drawPath(path = farPath, color = farColor.copy(alpha = 0.34f))

    // Foreground sharper ridge
    val nearColor = lerp(palette.base, if (palette.isLight) Color(0xFF4F6278) else Color(0xFF1A2838), 0.56f)
    val nearPath =
        Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseHorizon - h * 0.01f)
            lineTo(w * 0.22f, baseHorizon - h * 0.11f)
            lineTo(w * 0.42f, baseHorizon - h * 0.03f)
            lineTo(w * 0.64f, baseHorizon - h * 0.13f)
            lineTo(w * 0.88f, baseHorizon - h * 0.04f)
            lineTo(w, baseHorizon - h * 0.09f)
            lineTo(w, h)
            close()
        }
    drawPath(path = nearPath, color = nearColor.copy(alpha = 0.46f))
}

private fun DrawScope.drawSnowFlakes(
    flakes: List<SnowFlake>,
    phase: Float,
    isLight: Boolean,
) {
    val flakeColor = if (isLight) Color(0xFF5C7085) else Color(0xFFEAF4FF)
    for (f in flakes) {
        val y = ((f.yFrac + phase * f.speed) % 1f) * size.height
        val x = ((f.xFrac + sin((phase * 2f + f.yFrac) * Math.PI * 2.0).toFloat() * f.drift + 1f) % 1f) * size.width
        drawCircle(
            color = flakeColor.copy(alpha = f.alpha),
            radius = f.radiusDp.dp.toPx(),
            center = Offset(x, y),
        )
    }
}

/**
 * Subtle scene-specific halo hugging the spinning vinyl record rim.
 * For [CoverScene.SNOW] (Kid A): a delicate scattered dotted frost-crystal ring.
 */
@Composable
fun VinylRimEffect(
    scene: CoverScene?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (scene != CoverScene.SNOW) return

    val dots =
        remember {
            val rng = Random(20001002)
            List(120) { i ->
                val baseAngle = (i / 120f) * (Math.PI * 2.0)
                val jitterAngle = (rng.nextFloat() - 0.5f) * 0.09
                val radiusOffsetDp = -1.5f + rng.nextFloat() * 14f
                val sizeDp = 0.7f + rng.nextFloat() * 1.6f
                val alpha = 0.14f + rng.nextFloat() * 0.46f
                Triple(baseAngle + jitterAngle, radiusOffsetDp, Pair(sizeDp, alpha))
            }
        }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val frostColor = lerp(Color(0xFFEAF4FF), accent, 0.18f)

        // Soft outer frost aura
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            Color.Transparent,
                            frostColor.copy(alpha = 0.18f),
                            frostColor.copy(alpha = 0.0f),
                        ),
                    center = center,
                    radius = radius * 1.12f,
                ),
            radius = radius * 1.12f,
            center = center,
        )

        // Dotted frost-crystal ring orbiting just outside the record rim
        for ((angle, radiusOffsetDp, sizeAndAlpha) in dots) {
            val r = radius + radiusOffsetDp.dp.toPx()
            val x = center.x + kotlin.math.cos(angle).toFloat() * r
            val y = center.y + kotlin.math.sin(angle).toFloat() * r
            drawCircle(
                color = frostColor.copy(alpha = sizeAndAlpha.second),
                radius = sizeAndAlpha.first.dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}
