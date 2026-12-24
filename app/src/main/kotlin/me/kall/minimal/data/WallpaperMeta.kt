package me.kall.minimal.data

data class WallpaperMeta(
    val id: String,
    val source: String,
    val width: Int,
    val height: Int,
    val brightness: Float,
    val topBrightness: Float,
    val importedAt: Long,
    val syncSystem: Boolean,
    val blurBoost: Float,
    val cropZoom: Float = 1f,
    val cropX: Float = 0.5f,
    val cropY: Float = 0.5f,
    val scrimOverride: Float = AUTO_SCRIM,
) {
    val fileName: String get() = "wall_$id.jpg"
    val blurFileName: String get() = "wall_${id}_blur.png"

    companion object {
        const val SOURCE_PICKER = "picker"
        const val SOURCE_SYSTEM = "system"
        const val DEFAULT_BLUR_BOOST = 1f
        const val AUTO_SCRIM = -1f
    }
}
