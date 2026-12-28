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
            CoverScene.NIGHT ->
                base.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp,
                )
            CoverScene.GRAIN ->
                base.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp,
                )
            else -> base
        }
}
