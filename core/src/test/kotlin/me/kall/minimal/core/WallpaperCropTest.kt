package me.kall.minimal.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WallpaperCropTest {

    private val imageWidth = 1000
    private val imageHeight = 2000
    private val viewWidth = 500f
    private val viewHeight = 1000f

    @Test
    fun placement_coversViewAtDefaultFrame() {
        val placement = WallpaperCrop.placement(CropFrame(), imageWidth, imageHeight, viewWidth, viewHeight)
        assertTrue(placement.x <= 0.001f)
        assertTrue(placement.y <= 0.001f)
        assertTrue(placement.x + placement.width >= viewWidth - 0.001f)
        assertTrue(placement.y + placement.height >= viewHeight - 0.001f)
    }

    @Test
    fun placement_centersImageWithEqualAspect() {
        val placement = WallpaperCrop.placement(CropFrame(), 500, 1000, viewWidth, viewHeight)
        assertEquals(0f, placement.x, 0.001f)
        assertEquals(0f, placement.y, 0.001f)
        assertEquals(500f, placement.width, 0.001f)
        assertEquals(1000f, placement.height, 0.001f)
    }

    @Test
    fun placement_cropsWideImageHorizontally() {
        val placement = WallpaperCrop.placement(CropFrame(), 2000, 2000, viewWidth, viewHeight)
        assertEquals(1000f, placement.width, 0.001f)
        assertEquals(-250f, placement.x, 0.001f)
    }

    @Test
    fun normalize_clampsCenterToKeepCover() {
        val normalized = WallpaperCrop.normalize(
            CropFrame(zoom = 1f, centerX = 0f, centerY = 1f),
            2000,
            3000,
            viewWidth,
            viewHeight,
        )
        assertEquals(0.375f, normalized.centerX, 0.0001f)
        assertEquals(0.5f, normalized.centerY, 0.0001f)
    }

    @Test
    fun normalize_clampsZoomIntoRange() {
        assertEquals(1f, WallpaperCrop.clampZoom(0.2f))
        assertEquals(4f, WallpaperCrop.clampZoom(9f))
        assertEquals(2f, WallpaperCrop.clampZoom(2f))
    }

    @Test
    fun normalize_centersWhenImageSmallerThanView() {
        val normalized = WallpaperCrop.normalize(CropFrame(1f, 0f, 0.2f), 500, 1000, viewWidth, viewHeight)
        assertEquals(0.5f, normalized.centerX, 0.0001f)
        assertEquals(0.5f, normalized.centerY, 0.0001f)
    }

    @Test
    fun placement_shiftsWithCenter() {
        val left = WallpaperCrop.placement(CropFrame(1f, 0.25f, 0.5f), 2000, 2000, viewWidth, viewHeight)
        val right = WallpaperCrop.placement(CropFrame(1f, 0.75f, 0.5f), 2000, 2000, viewWidth, viewHeight)
        assertTrue(right.x < left.x)
    }

    @Test
    fun zoom_makesDrawnImageLarger() {
        val normal = WallpaperCrop.placement(CropFrame(1f, 0.5f, 0.5f), 1000, 2000, viewWidth, viewHeight)
        val zoomed = WallpaperCrop.placement(CropFrame(2f, 0.5f, 0.5f), 1000, 2000, viewWidth, viewHeight)
        assertEquals(normal.width * 2f, zoomed.width, 0.001f)
        assertEquals(normal.height * 2f, zoomed.height, 0.001f)
    }
}

