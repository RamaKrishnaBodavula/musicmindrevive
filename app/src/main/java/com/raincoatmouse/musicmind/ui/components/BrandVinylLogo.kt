package com.raincoatmouse.musicmind.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme
import kotlinx.coroutines.isActive

/**
 * Vinyl record + centered "M" brand mark that smoothly rotates when [isSpinning] is true,
 * holding its exact angle cleanly when paused (never snapping back to 0°).
 */
@Composable
fun BrandVinylLogo(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    isSpinning: Boolean = false,
) {
    val angle = remember { Animatable(0f) }

    LaunchedEffect(isSpinning) {
        if (isSpinning) {
            while (isActive) {
                val target = angle.value + 360f
                angle.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 6_000, easing = LinearEasing),
                )
            }
        } else {
            angle.stop()
        }
    }

    Box(
        modifier =
            modifier
                .size(size)
                .graphicsLayer { rotationZ = angle.value },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f

            // Disc body
            drawCircle(color = Color(0xFF16161A), radius = r, center = center)
            drawCircle(
                color = Color(0xFF3A3A44),
                radius = r - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Groove rings
            drawCircle(
                color = Color(0xFF2E2E36),
                radius = r * 0.80f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFF27272E),
                radius = r * 0.64f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            // Center label
            val labelR = r * 0.44f
            drawCircle(color = Color(0xFFF5F5F7), radius = labelR, center = center)
            // Bold centered M
            val w = labelR * 0.56f
            val h = labelR * 0.52f
            val path =
                Path().apply {
                    moveTo(center.x - w, center.y + h)
                    lineTo(center.x - w, center.y - h)
                    lineTo(center.x, center.y + h * 0.25f)
                    lineTo(center.x + w, center.y - h)
                    lineTo(center.x + w, center.y + h)
                }
            drawPath(
                path = path,
                color = Color(0xFF0A0A0C),
                style =
                    Stroke(
                        width = (r * 0.09f).coerceAtLeast(2.dp.toPx()),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
            )
        }
    }
}

/**
 * Brief branded splash overlay displaying the spinning vinyl+M mark and "Music Mind" subtext.
 */
@Composable
fun MusicMindSplashOverlay(modifier: Modifier = Modifier) {
    val spacing = MusicMindTheme.spacing
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            BrandVinylLogo(size = 112.dp, isSpinning = true)
            Text(
                text = "Music Mind",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}
