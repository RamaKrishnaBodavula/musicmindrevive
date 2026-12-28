package com.raincoatmouse.musicmind.ui.livingcovers

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Precomputed deterministic particle pools so Canvas frames allocate nothing. */
internal data class Particle(
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val speed: Float,
    val drift: Float,
    val alpha: Float,
    val extra: Float = 0f,
    val colorIndex: Int = 0,
)

internal class LivingSceneAssets {
    val snowFlakes: List<Particle> = generate(2000, 28, 1.0f..2.9f, 0.55f..1.40f, 0.012f..0.037f, 0.22f..0.67f)
    val grainSpecks: List<Particle> = generate(1975, 95, 0.6f..1.3f, 0f..0f, 0f..0f, 0.08f..0.24f)
    val stars: List<Particle> = generate(1994, 52, 0.7f..1.9f, 0.4f..1.8f, 0f..1f, 0.18f..0.72f)
    val bubbles: List<Particle> = generate(1991, 20, 3.0f..8.5f, 0.35f..0.85f, 0.01f..0.03f, 0.16f..0.42f)
    val paintFlecks: List<Particle> =
        Random(20071010).let { rng ->
            List(36) { i ->
                Particle(
                    xFrac = rng.nextFloat(),
                    yFrac = rng.nextFloat(),
                    sizeDp = 1.4f + rng.nextFloat() * 3.8f,
                    speed = 0.25f + rng.nextFloat() * 0.55f,
                    drift = 0.015f + rng.nextFloat() * 0.03f,
                    alpha = 0.22f + rng.nextFloat() * 0.44f,
                    extra = rng.nextFloat() * 180f,
                    colorIndex = i % 5,
                )
            }
        }
    val rainStreaks: List<Particle> = generate(1995, 30, 12f..28f, 1.2f..2.3f, 0.08f..0.12f, 0.14f..0.34f)
    val cityBokeh: List<Particle> =
        Random(2008).let { rng ->
            List(22) { i ->
                Particle(
                    xFrac = rng.nextFloat(),
                    yFrac = rng.nextFloat(),
                    sizeDp = 8f + rng.nextFloat() * 20f,
                    speed = 0.08f + rng.nextFloat() * 0.18f,
                    drift = 0.015f + rng.nextFloat() * 0.025f,
                    alpha = 0.07f + rng.nextFloat() * 0.15f,
                    extra = rng.nextFloat(),
                    colorIndex = i % 3,
                )
            }
        }
    val leaves: List<Particle> = generate(2001, 18, 5.5f..11f, 0.32f..0.68f, 0.025f..0.055f, 0.18f..0.40f)
    val embers: List<Particle> = generate(2010, 28, 1.0f..2.6f, 0.55f..1.25f, 0.015f..0.04f, 0.24f..0.72f)
    val inkMarks: List<Particle> = generate(1997, 14, 18f..52f, 0f..0f, 0f..1f, 0.08f..0.18f)

    private fun generate(
        seed: Int,
        count: Int,
        sizeRange: ClosedFloatingPointRange<Float>,
        speedRange: ClosedFloatingPointRange<Float>,
        driftRange: ClosedFloatingPointRange<Float>,
        alphaRange: ClosedFloatingPointRange<Float>,
    ): List<Particle> {
        val rng = Random(seed)
        return List(count) {
            Particle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                sizeDp = lerpF(sizeRange.start, sizeRange.endInclusive, rng.nextFloat()),
                speed = lerpF(speedRange.start, speedRange.endInclusive, rng.nextFloat()),
                drift = lerpF(driftRange.start, driftRange.endInclusive, rng.nextFloat()),
                alpha = lerpF(alphaRange.start, alphaRange.endInclusive, rng.nextFloat()),
                extra = rng.nextFloat(),
            )
        }
    }

    private fun lerpF(
        a: Float,
        b: Float,
        t: Float,
    ): Float = a + (b - a) * t
}

internal fun DrawScope.drawSceneBackground(
    scene: CoverScene,
    palette: LivingPalette,
    phase: Float,
    assets: LivingSceneAssets,
) {
    when (scene) {
        CoverScene.GRAIN -> drawGrainBackground(palette, phase, assets.grainSpecks)
        CoverScene.NIGHT -> drawNightBackground(palette, phase, assets.stars)
        CoverScene.SNOW -> drawSnowBackground(palette, phase, assets.snowFlakes)
        CoverScene.WATER -> drawWaterBackground(palette, phase, assets.bubbles)
        CoverScene.LIGHT -> drawLightBackground(palette, phase)
        CoverScene.PAINT -> drawPaintBackground(palette, phase, assets.paintFlecks)
        CoverScene.ROAD -> drawRoadBackground(palette, phase)
        CoverScene.CLOUDS -> drawCloudsBackground(palette, phase)
        CoverScene.RAIN -> drawRainBackground(palette, phase, assets.rainStreaks)
        CoverScene.SUNSET -> drawSunsetBackground(palette)
        CoverScene.CITY -> drawCityBackground(palette, phase, assets.cityBokeh)
        CoverScene.FOREST -> drawForestBackground(palette, phase, assets.leaves)
        CoverScene.FIRE -> drawFireBackground(palette, phase, assets.embers)
        CoverScene.PAPER -> drawPaperBackground(palette, assets.inkMarks, assets.grainSpecks)
        CoverScene.MONO -> drawMonoBackground(palette)
    }
}

private fun DrawScope.drawGrainBackground(
    palette: LivingPalette,
    phase: Float,
    specks: List<Particle>,
) {
    val sway = sin(phase * PI * 2.0).toFloat() * 0.04f
    // Soft feathered warm side light blooming from upper-right (no hard circle edge)
    val lightColor = lerp(palette.glowPrimary, Color(0xFFFFCF86), 0.48f)
    drawCircle(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        lightColor.copy(alpha = if (palette.isLight) 0.22f else 0.26f),
                        lightColor.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                center = Offset(size.width * (0.88f + sway), size.height * 0.16f),
                radius = size.width * 0.95f,
            ),
        radius = size.width * 0.95f,
        center = Offset(size.width * (0.88f + sway), size.height * 0.16f),
    )
    val speckColor = if (palette.isLight) Color(0xFF4B3D30) else Color(0xFFF6E8D2)
    for (p in specks) {
        drawCircle(
            color = speckColor.copy(alpha = p.alpha),
            radius = p.sizeDp.dp.toPx(),
            center = Offset(p.xFrac * size.width, p.yFrac * size.height),
        )
    }
}

private fun DrawScope.drawNightBackground(
    palette: LivingPalette,
    phase: Float,
    stars: List<Particle>,
) {
    val starColor = if (palette.isLight) Color(0xFF33415C) else Color(0xFFF5F3E7)
    // Soft moon with radial halo tucked in upper-right
    val moonCenter = Offset(size.width * 0.82f, size.height * 0.13f)
    val moonColor = if (palette.isLight) Color(0xFF4C5B7A) else Color(0xFFFFF4D6)
    drawCircle(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        moonColor.copy(alpha = 0.30f),
                        moonColor.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                center = moonCenter,
                radius = 64.dp.toPx(),
            ),
        radius = 64.dp.toPx(),
        center = moonCenter,
    )
    drawCircle(
        color = moonColor.copy(alpha = 0.78f),
        radius = 15.dp.toPx(),
        center = moonCenter,
    )
    for (s in stars) {
        val twinkle = 0.55f + 0.45f * sin((phase * s.speed + s.drift) * PI * 2.0).toFloat()
        drawCircle(
            color = starColor.copy(alpha = (s.alpha * twinkle).coerceIn(0.08f, 0.9f)),
            radius = s.sizeDp.dp.toPx(),
            center = Offset(s.xFrac * size.width, s.yFrac * size.height),
        )
    }
}

private fun DrawScope.drawSnowBackground(
    palette: LivingPalette,
    phase: Float,
    flakes: List<Particle>,
) {
    val w = size.width
    val h = size.height
    val baseHorizon = h * 0.90f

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

    val flakeColor = if (palette.isLight) Color(0xFF5C7085) else Color(0xFFEAF4FF)
    for (f in flakes) {
        val y = ((f.yFrac + phase * f.speed) % 1f) * h
        val x = ((f.xFrac + sin((phase * 2f + f.yFrac) * PI * 2.0).toFloat() * f.drift + 1f) % 1f) * w
        drawCircle(
            color = flakeColor.copy(alpha = f.alpha),
            radius = f.sizeDp.dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawWaterBackground(
    palette: LivingPalette,
    phase: Float,
    bubbles: List<Particle>,
) {
    val ringColor = if (palette.isLight) Color(0xFF1C5E78) else Color(0xFF8BE0EE)
    val strokePx = 1.2.dp.toPx()
    for (b in bubbles) {
        val y = ((1f - ((b.yFrac + phase * b.speed) % 1f)) * size.height)
        val x = ((b.xFrac + sin((phase * 2f + b.yFrac) * PI * 2.0).toFloat() * b.drift + 1f) % 1f) * size.width
        drawCircle(
            color = ringColor.copy(alpha = b.alpha),
            radius = b.sizeDp.dp.toPx(),
            center = Offset(x, y),
            style = Stroke(width = strokePx),
        )
    }
}

private fun DrawScope.drawLightBackground(
    palette: LivingPalette,
    phase: Float,
) {
    val center = Offset(size.width * 0.5f, size.height * 0.42f)
    val warm = lerp(palette.accent, Color(0xFFFFA35C), 0.5f)
    val rose = lerp(palette.glowSecondary, Color(0xFFD65DB1), 0.45f)
    val strokePx = 1.3.dp.toPx()
    repeat(6) { idx ->
        val angle = idx * 24f + phase * 360f * 0.12f
        val rx = size.width * (0.48f + idx * 0.055f)
        val ry = size.width * (0.28f + idx * 0.032f)
        val tint = if (idx % 2 == 0) warm else rose
        rotate(degrees = angle, pivot = center) {
            drawOval(
                color = tint.copy(alpha = 0.20f - idx * 0.018f),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = strokePx),
            )
        }
    }
}

private fun DrawScope.drawPaintBackground(
    palette: LivingPalette,
    phase: Float,
    flecks: List<Particle>,
) {
    val swatches =
        listOf(
            Color(0xFFEF476F),
            Color(0xFFFF9F1C),
            Color(0xFFFFD166),
            Color(0xFF06D6A0),
            Color(0xFF4EA8DE),
        )
    for (p in flecks) {
        val color = lerp(swatches[p.colorIndex % swatches.size], palette.accent, 0.20f)
        val x = ((p.xFrac + sin((phase + p.extra) * PI * 2.0).toFloat() * p.drift + 1f) % 1f) * size.width
        val y = ((p.yFrac + phase * p.speed) % 1f) * size.height
        rotate(degrees = p.extra, pivot = Offset(x, y)) {
            drawOval(
                color = color.copy(alpha = p.alpha),
                topLeft = Offset(x - p.sizeDp.dp.toPx(), y - p.sizeDp.dp.toPx() * 0.55f),
                size = Size(p.sizeDp.dp.toPx() * 2f, p.sizeDp.dp.toPx() * 1.1f),
            )
        }
    }
}

private fun DrawScope.drawRoadBackground(
    palette: LivingPalette,
    phase: Float,
) {
    val w = size.width
    val h = size.height
    val lineColor = lerp(palette.accent, if (palette.isLight) Color(0xFF1E6EA7) else Color(0xFF7CB8E8), 0.55f)
    val strokePx = 1.4.dp.toPx()
    val shift = sin(phase * PI * 2.0).toFloat() * 12.dp.toPx()
    repeat(5) { idx ->
        val t = idx / 4f
        val startY = h * (0.64f + t * 0.30f)
        val path =
            Path().apply {
                moveTo(-w * 0.08f, startY)
                cubicTo(
                    w * 0.28f,
                    startY - h * 0.09f + shift * 0.4f,
                    w * 0.68f,
                    startY + h * 0.03f - shift * 0.4f,
                    w * 1.08f,
                    h * (0.48f + t * 0.28f),
                )
            }
        drawPath(
            path = path,
            color = lineColor.copy(alpha = 0.14f + (1f - t) * 0.12f),
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCloudsBackground(
    palette: LivingPalette,
    phase: Float,
) {
    val puffColor = if (palette.isLight) Color.White else lerp(palette.glowPrimary, Color(0xFFD6E6F5), 0.65f)
    val puffs =
        listOf(
            Triple(0.18f, 0.14f, 0.36f),
            Triple(0.76f, 0.22f, 0.42f),
            Triple(0.32f, 0.36f, 0.34f),
            Triple(0.84f, 0.52f, 0.38f),
            Triple(0.16f, 0.68f, 0.32f),
        )
    for ((idx, puff) in puffs.withIndex()) {
        val drift = sin((phase + idx * 0.2f) * PI * 2.0).toFloat() * 0.06f
        val c = Offset(size.width * (puff.first + drift), size.height * puff.second)
        val r = size.width * puff.third
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            puffColor.copy(alpha = if (palette.isLight) 0.42f else 0.18f),
                            puffColor.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                    center = c,
                    radius = r,
                ),
            radius = r,
            center = c,
        )
    }
}

private fun DrawScope.drawRainBackground(
    palette: LivingPalette,
    phase: Float,
    streaks: List<Particle>,
) {
    val streakColor = if (palette.isLight) Color(0xFF395066) else Color(0xFFCDE0EE)
    val strokePx = 1.0.dp.toPx()
    for (r in streaks) {
        val len = r.sizeDp.dp.toPx()
        val y = ((r.yFrac + phase * r.speed * 1.4f) % 1.15f - 0.1f) * size.height
        val x = ((r.xFrac - phase * r.drift + 1f) % 1f) * size.width
        drawLine(
            color = streakColor.copy(alpha = r.alpha),
            start = Offset(x, y),
            end = Offset(x - len * 0.14f, y + len),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSunsetBackground(palette: LivingPalette) {
    val topGlow = lerp(palette.glowPrimary, Color(0xFFE07A3F), 0.52f)
    val bottomTint = lerp(palette.base, Color(0xFF3B1B36), 0.55f)
    drawRect(
        brush =
            Brush.verticalGradient(
                0.0f to topGlow.copy(alpha = if (palette.isLight) 0.28f else 0.40f),
                0.48f to Color.Transparent,
                1.0f to bottomTint.copy(alpha = if (palette.isLight) 0.18f else 0.48f),
            ),
    )
    // Subtle retro horizontal horizon bands in the lower half
    val bandColor = lerp(topGlow, Color(0xFFF3B778), 0.45f)
    val startY = size.height * 0.56f
    repeat(6) { idx ->
        val y = startY + idx * 14.dp.toPx()
        val bandH = (2.5f + idx * 1.1f).dp.toPx()
        drawRect(
            color = bandColor.copy(alpha = (0.14f - idx * 0.016f).coerceAtLeast(0.03f)),
            topLeft = Offset(0f, y),
            size = Size(size.width, bandH),
        )
    }
}

private fun DrawScope.drawCityBackground(
    palette: LivingPalette,
    phase: Float,
    bokeh: List<Particle>,
) {
    val colors =
        listOf(
            Color(0xFFFF5E9A),
            Color(0xFF4CC9F0),
            lerp(palette.accent, Color(0xFFFFBE55), 0.45f),
        )
    for (b in bokeh) {
        val color = colors[b.colorIndex % colors.size]
        val y = ((b.yFrac - phase * b.speed + 1f) % 1f) * size.height
        val x = ((b.xFrac + sin((phase + b.extra) * PI * 2.0).toFloat() * b.drift + 1f) % 1f) * size.width
        val r = b.sizeDp.dp.toPx()
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            color.copy(alpha = b.alpha),
                            color.copy(alpha = b.alpha * 0.35f),
                            Color.Transparent,
                        ),
                    center = Offset(x, y),
                    radius = r,
                ),
            radius = r,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawForestBackground(
    palette: LivingPalette,
    phase: Float,
    leaves: List<Particle>,
) {
    // Soft canopy light dapples
    val dappleColor = lerp(palette.glowPrimary, Color(0xFF9AC965), 0.45f)
    drawCircle(
        brush =
            Brush.radialGradient(
                colors = listOf(dappleColor.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.24f),
                radius = size.width * 0.58f,
            ),
        radius = size.width * 0.58f,
        center = Offset(size.width * 0.25f, size.height * 0.24f),
    )
    val leafColor = if (palette.isLight) Color(0xFF3E6338) else Color(0xFF8AB568)
    for (l in leaves) {
        val y = ((l.yFrac + phase * l.speed) % 1f) * size.height
        val sway = sin((phase * 2f + l.extra) * PI * 2.0).toFloat()
        val x = ((l.xFrac + sway * l.drift + 1f) % 1f) * size.width
        val len = l.sizeDp.dp.toPx()
        val halfW = len * 0.42f
        val path =
            Path().apply {
                moveTo(x, y - len * 0.6f)
                quadraticTo(x + halfW, y, x, y + len * 0.6f)
                quadraticTo(x - halfW, y, x, y - len * 0.6f)
                close()
            }
        rotate(degrees = sway * 32f + l.extra * 140f, pivot = Offset(x, y)) {
            drawPath(path = path, color = leafColor.copy(alpha = l.alpha))
        }
    }
}

private fun DrawScope.drawFireBackground(
    palette: LivingPalette,
    phase: Float,
    embers: List<Particle>,
) {
    val emberGlow = lerp(palette.accent, Color(0xFFFF6D2E), 0.58f)
    // Soft radial warmth rising from bottom center (no flat dome edge)
    val glowCenter = Offset(size.width * 0.5f, size.height * 1.04f)
    drawCircle(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        emberGlow.copy(alpha = if (palette.isLight) 0.24f else 0.36f),
                        emberGlow.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                center = glowCenter,
                radius = size.width * 0.92f,
            ),
        radius = size.width * 0.92f,
        center = glowCenter,
    )
    for (e in embers) {
        val y = ((1f - ((e.yFrac + phase * e.speed) % 1f)) * size.height)
        val x = ((e.xFrac + sin((phase * 3f + e.extra) * PI * 2.0).toFloat() * e.drift + 1f) % 1f) * size.width
        val sparkColor = if (e.extra > 0.5f) Color(0xFFFFB74D) else emberGlow
        drawCircle(
            color = sparkColor.copy(alpha = e.alpha),
            radius = e.sizeDp.dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawPaperBackground(
    palette: LivingPalette,
    inkMarks: List<Particle>,
    specks: List<Particle>,
) {
    val ink = if (palette.isLight) Color(0xFF4A4036) else Color(0xFFD9CBB8)
    // Fine paper grain speckles
    for (p in specks.take(55)) {
        drawCircle(
            color = ink.copy(alpha = p.alpha * 0.55f),
            radius = (p.sizeDp * 0.85f).dp.toPx(),
            center = Offset(p.xFrac * size.width, p.yFrac * size.height),
        )
    }
    // Delicate sparse pencil/ink scratch marks (no harsh diagonal tear line)
    val strokePx = 0.9.dp.toPx()
    for (m in inkMarks) {
        val cx = m.xFrac * size.width
        val cy = m.yFrac * size.height
        val len = m.sizeDp.dp.toPx()
        val angle = m.extra * PI * 2.0
        val dx = cos(angle).toFloat() * len * 0.5f
        val dy = sin(angle).toFloat() * len * 0.5f
        drawLine(
            color = ink.copy(alpha = m.alpha),
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawMonoBackground(palette: LivingPalette) {
    val dotColor = if (palette.isLight) Color(0xFF1D1D1F) else Color(0xFFF2F2F7)
    val spacing = 22.dp.toPx()
    val cols = (size.width / spacing).toInt() + 2
    val rows = (size.height / spacing).toInt() + 2
    for (row in 0 until rows) {
        val y = row * spacing
        val vFrac = (y / size.height).coerceIn(0f, 1f)
        // Fade dot radius gracefully from top down so lower controls stay clean
        val radius = ((1f - vFrac * 0.78f) * 3.0f).dp.toPx().coerceAtLeast(0.5.dp.toPx())
        val alpha = (1f - vFrac * 0.75f) * (if (palette.isLight) 0.14f else 0.16f)
        val xOffset = if (row % 2 == 0) 0f else spacing * 0.5f
        for (col in -1 until cols) {
            drawCircle(
                color = dotColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(col * spacing + xOffset, y),
            )
        }
    }
}
