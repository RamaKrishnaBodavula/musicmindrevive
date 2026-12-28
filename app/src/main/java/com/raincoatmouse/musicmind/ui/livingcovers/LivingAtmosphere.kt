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
import kotlin.math.PI
import kotlin.math.sin

/**
 * Single-Canvas Living Covers atmosphere layer rendered behind Spotlight & Vinyl Player.
 * - Untagged albums ([scene] == null): calm palette-tinted ambient glow only.
 * - Tagged catalog albums: renders one subtle curated scene from [LivingSceneRenderers].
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
    val assets = remember { LivingSceneAssets() }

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
            val drift = sin(phase * PI * 2.0).toFloat() * 0.06f
            // Subtle palette-tinted radial blooms
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(palette.glowPrimary.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * (0.22f + drift), size.height * 0.18f),
                        radius = size.width * 0.92f,
                    ),
                center = Offset(size.width * (0.22f + drift), size.height * 0.18f),
                radius = size.width * 0.92f,
            )
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(palette.glowSecondary.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(size.width * (0.82f - drift), size.height * 0.52f),
                        radius = size.width * 0.85f,
                    ),
                center = Offset(size.width * (0.82f - drift), size.height * 0.52f),
                radius = size.width * 0.85f,
            )

            if (scene != null) {
                drawSceneBackground(
                    scene = scene,
                    palette = palette,
                    phase = phase,
                    assets = assets,
                )
            }
        }
    }
}

/**
 * Subtle scene-specific halo hugging the spinning vinyl record rim.
 * Dispatches all 15 moods to [drawVinylRim].
 */
@Composable
fun VinylRimEffect(
    scene: CoverScene?,
    accent: Color,
    modifier: Modifier = Modifier,
    isLight: Boolean = false,
) {
    if (scene == null) return
    val assets = remember { LivingRimAssets() }

    Canvas(modifier = modifier) {
        drawVinylRim(
            scene = scene,
            accent = accent,
            isLight = isLight,
            assets = assets,
        )
    }
}
