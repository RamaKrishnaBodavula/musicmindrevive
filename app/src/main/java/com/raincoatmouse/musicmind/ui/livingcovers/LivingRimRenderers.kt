package com.raincoatmouse.musicmind.ui.livingcovers

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal data class RimDot(
    val angleRad: Double,
    val radiusOffsetDp: Float,
    val sizeDp: Float,
    val alpha: Float,
)

internal class LivingRimAssets {
    val frostDots: List<RimDot> =
        Random(20001002).let { rng ->
            List(120) { i ->
                val baseAngle = (i / 120f) * (PI * 2.0)
                RimDot(
                    angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.09,
                    radiusOffsetDp = -1.5f + rng.nextFloat() * 14f,
                    sizeDp = 0.7f + rng.nextFloat() * 1.6f,
                    alpha = 0.14f + rng.nextFloat() * 0.46f,
                )
            }
        }
    val rainDroplets: List<RimDot> =
        Random(199506).let { rng ->
            List(14) { i ->
                val baseAngle = (i / 14f) * (PI * 2.0)
                RimDot(
                    angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.25,
                    radiusOffsetDp = 10f + rng.nextFloat() * 16f,
                    sizeDp = 2.2f + rng.nextFloat() * 3.8f,
                    alpha = 0.22f + rng.nextFloat() * 0.34f,
                )
            }
        }
}

internal fun DrawScope.drawVinylRim(
    scene: CoverScene,
    accent: Color,
    isLight: Boolean,
    assets: LivingRimAssets,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f

    when (scene) {
        CoverScene.GRAIN -> {
            // Dusty offset sleeve shadow beneath the vinyl
            drawCircle(
                color = Color.Black.copy(alpha = if (isLight) 0.14f else 0.34f),
                radius = radius + 6.dp.toPx(),
                center = Offset(center.x + 8.dp.toPx(), center.y + 10.dp.toPx()),
            )
        }

        CoverScene.NIGHT -> {
            // Soft moonlit crescent arc grazing the upper-right rim
            val moonTint = if (isLight) Color(0xFF3E4E6E) else Color(0xFFFFF4D6)
            val r = radius + 4.dp.toPx()
            drawArc(
                color = moonTint.copy(alpha = 0.48f),
                startAngle = -85f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = moonTint.copy(alpha = 0.18f),
                startAngle = 55f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        CoverScene.SNOW -> {
            val frostColor = lerp(Color(0xFFEAF4FF), accent, 0.18f)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                frostColor.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                        center = center,
                        radius = radius * 1.12f,
                    ),
                radius = radius * 1.12f,
                center = center,
            )
            for (d in assets.frostDots) {
                val r = radius + d.radiusOffsetDp.dp.toPx()
                drawCircle(
                    color = frostColor.copy(alpha = d.alpha),
                    radius = d.sizeDp.dp.toPx(),
                    center =
                        Offset(
                            center.x + cos(d.angleRad).toFloat() * r,
                            center.y + sin(d.angleRad).toFloat() * r,
                        ),
                )
            }
        }

        CoverScene.WATER -> {
            val rippleColor = if (isLight) Color(0xFF1C5E78) else Color(0xFF8BE0EE)
            listOf(7f, 16f, 26f).forEachIndexed { idx, offsetDp ->
                drawCircle(
                    color = rippleColor.copy(alpha = 0.34f - idx * 0.09f),
                    radius = radius + offsetDp.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }

        CoverScene.LIGHT -> {
            val warm = lerp(accent, Color(0xFFFFA35C), 0.55f)
            val rose = lerp(accent, Color(0xFFD65DB1), 0.55f)
            drawCircle(
                color = warm.copy(alpha = 0.42f),
                radius = radius + 4.dp.toPx(),
                center = center,
                style = Stroke(width = 1.8.dp.toPx()),
            )
            drawCircle(
                color = rose.copy(alpha = 0.28f),
                radius = radius + 11.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        CoverScene.PAINT -> {
            // Five tight concentric rainbow rings framing the vinyl edge
            val ringColors =
                listOf(
                    Color(0xFFEF476F),
                    Color(0xFFFF9F1C),
                    Color(0xFFFFD166),
                    Color(0xFF06D6A0),
                    Color(0xFF4EA8DE),
                )
            ringColors.forEachIndexed { idx, c ->
                drawCircle(
                    color = c.copy(alpha = 0.62f),
                    radius = radius + (2.5f + idx * 3.0f).dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.8.dp.toPx()),
                )
            }
        }

        CoverScene.ROAD -> {
            val blue = lerp(accent, Color(0xFF1E6EA7), 0.55f)
            listOf(6f, 15f, 25f).forEachIndexed { idx, offsetDp ->
                drawCircle(
                    color = blue.copy(alpha = 0.30f - idx * 0.07f),
                    radius = radius + offsetDp.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }

        CoverScene.CLOUDS -> {
            val mist = if (isLight) Color.White else Color(0xFFDCEBF7)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                mist.copy(alpha = if (isLight) 0.52f else 0.22f),
                                Color.Transparent,
                            ),
                        center = center,
                        radius = radius * 1.22f,
                    ),
                radius = radius * 1.22f,
                center = center,
            )
        }

        CoverScene.RAIN -> {
            val dropColor = if (isLight) Color(0xFF395066) else Color(0xFFCDE0EE)
            val strokePx = 1.1.dp.toPx()
            for (d in assets.rainDroplets) {
                val r = radius + d.radiusOffsetDp.dp.toPx()
                drawCircle(
                    color = dropColor.copy(alpha = d.alpha),
                    radius = d.sizeDp.dp.toPx(),
                    center =
                        Offset(
                            center.x + cos(d.angleRad).toFloat() * r,
                            center.y + sin(d.angleRad).toFloat() * r,
                        ),
                    style = Stroke(width = strokePx),
                )
            }
        }

        CoverScene.SUNSET -> {
            val gold = lerp(accent, Color(0xFFFFC15E), 0.55f)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                gold.copy(alpha = 0.34f),
                                Color.Transparent,
                            ),
                        center = center,
                        radius = radius * 1.12f,
                    ),
                radius = radius * 1.12f,
                center = center,
            )
            drawCircle(
                color = gold.copy(alpha = 0.58f),
                radius = radius + 2.5.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        CoverScene.CITY -> {
            // Dual offset chromatic neon rings (cyan + magenta)
            drawCircle(
                color = Color(0xFF4CC9F0).copy(alpha = 0.55f),
                radius = radius + 6.dp.toPx(),
                center = Offset(center.x + 2.dp.toPx(), center.y - 1.5.dp.toPx()),
                style = Stroke(width = 1.8.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFFFF5E9A).copy(alpha = 0.55f),
                radius = radius + 6.dp.toPx(),
                center = Offset(center.x - 2.dp.toPx(), center.y + 1.5.dp.toPx()),
                style = Stroke(width = 1.8.dp.toPx()),
            )
        }

        CoverScene.FOREST -> {
            val leafTint = if (isLight) Color(0xFF3E6338) else Color(0xFF8AB568)
            val r = radius + 9.dp.toPx()
            drawArc(
                color = leafTint.copy(alpha = 0.28f),
                startAngle = -40f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = leafTint.copy(alpha = 0.22f),
                startAngle = 140f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        CoverScene.FIRE -> {
            val ember = lerp(accent, Color(0xFFFF6D2E), 0.62f)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                ember.copy(alpha = 0.36f),
                                Color.Transparent,
                            ),
                        center = center,
                        radius = radius * 1.14f,
                    ),
                radius = radius * 1.14f,
                center = center,
            )
            drawCircle(
                color = ember.copy(alpha = 0.64f),
                radius = radius + 2.5.dp.toPx(),
                center = center,
                style = Stroke(width = 2.2.dp.toPx()),
            )
        }

        CoverScene.PAPER -> {
            // Subtle offset hand-drawn pencil rings around the record
            val ink = if (isLight) Color(0xFF3F362E) else Color(0xFFE6DACA)
            val offsets =
                listOf(
                    Triple(1.5f, -1.0f, 8f),
                    Triple(-1.8f, 1.2f, 12f),
                    Triple(0.8f, 1.8f, 16f),
                )
            for ((dx, dy, rOff) in offsets) {
                drawCircle(
                    color = ink.copy(alpha = 0.30f),
                    radius = radius + rOff.dp.toPx(),
                    center = Offset(center.x + dx.dp.toPx(), center.y + dy.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        CoverScene.MONO -> {
            val ringInk = if (isLight) Color(0xFF1D1D1F) else Color(0xFFF2F2F7)
            drawCircle(
                color = ringInk.copy(alpha = 0.72f),
                radius = radius + 10.dp.toPx(),
                center = center,
                style = Stroke(width = 1.8.dp.toPx()),
            )
        }
    }
}
