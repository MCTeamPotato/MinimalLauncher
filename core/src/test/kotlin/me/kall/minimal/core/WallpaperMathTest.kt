package me.kall.minimal.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WallpaperMathTest {

    @Test
    fun sampleSize_keepsSmallImageUntouched() {
        assertEquals(1, WallpaperMath.sampleSizeFor(1080, 2400, 2560))
    }

    @Test
    fun sampleSize_halvesOversizedImage() {
        assertEquals(2, WallpaperMath.sampleSizeFor(4000, 3000, 2560))
    }

    @Test
    fun sampleSize_handlesHugeImage() {
        assertEquals(4, WallpaperMath.sampleSizeFor(8000, 6000, 2560))
    }

    @Test
    fun sampleSize_boundaryIsInclusive() {
        assertEquals(1, WallpaperMath.sampleSizeFor(2560, 1440, 2560))
        assertEquals(2, WallpaperMath.sampleSizeFor(2561, 1440, 2560))
    }

    @Test
    fun sampleSize_defaultKeeps2kPhoneNative() {
        assertEquals(1, WallpaperMath.sampleSizeFor(3200, 1440))
        assertEquals(1, WallpaperMath.sampleSizeFor(1440, 3200))
    }

    @Test
    fun sampleSize_invalidInputFallsBackToOne() {
        assertEquals(1, WallpaperMath.sampleSizeFor(0, 0))
        assertEquals(1, WallpaperMath.sampleSizeFor(-1, 100))
    }

    @Test
    fun scrimAlpha_mapsBrightnessLinearly() {
        assertEquals(0.42f, WallpaperMath.scrimAlpha(0f), 0.0001f)
        assertEquals(0.57f, WallpaperMath.scrimAlpha(0.5f), 0.0001f)
        assertEquals(0.72f, WallpaperMath.scrimAlpha(1f), 0.0001f)
    }

    @Test
    fun scrimAlpha_clampsOutOfRangeBrightness() {
        assertEquals(0.42f, WallpaperMath.scrimAlpha(-2f), 0.0001f)
        assertEquals(0.72f, WallpaperMath.scrimAlpha(2f), 0.0001f)
    }

    @Test
    fun prefersLightText_isTrueOnDarkAndBrightImage() {
        assertTrue(WallpaperMath.prefersLightText(0.2f))
        assertFalse(WallpaperMath.prefersLightText(0.9f))
        assertFalse(WallpaperMath.prefersLightText(0.56f))
    }
}
