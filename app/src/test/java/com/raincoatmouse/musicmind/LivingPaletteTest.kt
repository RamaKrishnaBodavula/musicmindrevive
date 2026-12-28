package com.raincoatmouse.musicmind

import androidx.compose.ui.graphics.Color
import com.raincoatmouse.musicmind.ui.livingcovers.CoverScene
import com.raincoatmouse.musicmind.ui.livingcovers.LivingPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LivingPaletteTest {
    @Test
    fun coverSceneFromTagIsStrictAndNeverGuesses() {
        assertEquals(CoverScene.SNOW, CoverScene.fromTag("snow"))
        assertEquals(CoverScene.NIGHT, CoverScene.fromTag(" NIGHT "))
        assertNull(CoverScene.fromTag(null))
        assertNull(CoverScene.fromTag(""))
        assertNull(CoverScene.fromTag("electronic"))
        assertNull(CoverScene.fromTag("unknown"))
    }

    @Test
    fun ensureContrastGuaranteesMinimum45To1OnDarkAndLightBases() {
        val darkBase = Color(0xFF0A0A0C)
        val lightBase = Color(0xFFEAECEF)
        val midGrayPreferred = Color(0xFF777A80)

        val onDark = LivingPalette.ensureContrast(darkBase, midGrayPreferred)
        val onLight = LivingPalette.ensureContrast(lightBase, midGrayPreferred)

        assertTrue(LivingPalette.calculateContrast(onDark, darkBase) >= 4.5)
        assertTrue(LivingPalette.calculateContrast(onLight, lightBase) >= 4.5)
    }
}
