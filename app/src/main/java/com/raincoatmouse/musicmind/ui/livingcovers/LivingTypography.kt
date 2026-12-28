package com.raincoatmouse.musicmind.ui.livingcovers

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Mood-matched system typography tweaks for Living Covers titles.
 * Never mimics copyrighted cover lettering — only subtle weight/tracking mood shifts.
 */
object LivingTypography {
    fun titleStyleFor(
        scene: CoverScene?,
        base: TextStyle,
    ): TextStyle =
        when (scene) {
            CoverScene.SNOW ->
                base.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                )
            CoverScene.NIGHT,
            CoverScene.CLOUDS,
            CoverScene.RAIN,
            ->
                base.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp,
                )
            CoverScene.GRAIN,
            CoverScene.FIRE,
            ->
                base.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                )
            CoverScene.PAPER,
            CoverScene.FOREST,
            ->
                base.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.1.sp,
                )
            CoverScene.MONO,
            CoverScene.ROAD,
            ->
                base.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                )
            CoverScene.CITY,
            CoverScene.LIGHT,
            CoverScene.SUNSET,
            ->
                base.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                )
            else -> base
        }
}
