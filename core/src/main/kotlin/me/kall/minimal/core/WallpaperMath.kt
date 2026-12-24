package me.kall.minimal.core

object WallpaperMath {
    const val MAX_EDGE = 4096

    fun sampleSizeFor(width: Int, height: Int, maxEdge: Int = MAX_EDGE): Int {
        if (width <= 0 || height <= 0 || maxEdge <= 0) return 1
        var sample = 1
        while (maxOf(width / sample, height / sample) > maxEdge) sample *= 2
        return sample
    }

    fun scrimAlpha(brightness: Float): Float =
        (0.42f + 0.30f * brightness.coerceIn(0f, 1f)).coerceIn(0.42f, 0.72f)

    fun prefersLightText(topBrightness: Float): Boolean = topBrightness <= 0.55f
}
