package me.kall.minimal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import me.kall.minimal.core.CropFrame
import me.kall.minimal.core.WallpaperCrop
import kotlin.math.roundToInt

@Composable
fun WallpaperCanvas(
    image: ImageBitmap,
    frame: CropFrame,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val placement = WallpaperCrop.placement(
            frame,
            image.width,
            image.height,
            size.width,
            size.height,
        )
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, image.height),
            dstOffset = IntOffset(placement.x.roundToInt(), placement.y.roundToInt()),
            dstSize = IntSize(placement.width.roundToInt(), placement.height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
    }
}
