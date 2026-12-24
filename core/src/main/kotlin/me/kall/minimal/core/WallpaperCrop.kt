package me.kall.minimal.core

data class CropFrame(
    val zoom: Float = 1f,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
)

data class CropPlacement(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

object WallpaperCrop {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f

    fun clampZoom(zoom: Float): Float = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)

    fun normalize(frame: CropFrame, imageWidth: Int, imageHeight: Int, viewWidth: Float, viewHeight: Float): CropFrame {
        val zoom = clampZoom(frame.zoom)
        if (imageWidth <= 0 || imageHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) return CropFrame(zoom, 0.5f, 0.5f)
        val scale = maxOf(viewWidth / imageWidth, viewHeight / imageHeight) * zoom
        val drawnWidth = imageWidth * scale
        val drawnHeight = imageHeight * scale
        return CropFrame(
            zoom = zoom,
            centerX = clampCenter(frame.centerX, viewWidth, drawnWidth),
            centerY = clampCenter(frame.centerY, viewHeight, drawnHeight),
        )
    }

    fun placement(frame: CropFrame, imageWidth: Int, imageHeight: Int, viewWidth: Float, viewHeight: Float): CropPlacement {
        val normalized = normalize(frame, imageWidth, imageHeight, viewWidth, viewHeight)
        val scale = maxOf(viewWidth / imageWidth, viewHeight / imageHeight) * normalized.zoom
        val drawnWidth = imageWidth * scale
        val drawnHeight = imageHeight * scale
        return CropPlacement(
            x = viewWidth / 2f - normalized.centerX * drawnWidth,
            y = viewHeight / 2f - normalized.centerY * drawnHeight,
            width = drawnWidth,
            height = drawnHeight,
        )
    }

    private fun clampCenter(center: Float, viewSize: Float, drawnSize: Float): Float {
        if (drawnSize <= viewSize) return 0.5f
        val half = viewSize / (2f * drawnSize)
        val min = half
        val max = 1f - half
        if (min >= max) return 0.5f
        return center.coerceIn(min, max)
    }
}
