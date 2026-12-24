package me.kall.minimal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.kall.minimal.core.CropFrame
import me.kall.minimal.core.WallpaperCrop

@Composable
fun CropEditor(
    image: ImageBitmap,
    initialFrame: CropFrame,
    onCancel: () -> Unit,
    onConfirm: (CropFrame) -> Unit,
) {
    var frame by remember(image) { mutableStateOf(initialFrame) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(viewSize) {
        if (viewSize.width > 0 && viewSize.height > 0) {
            frame = WallpaperCrop.normalize(
                frame,
                image.width,
                image.height,
                viewSize.width.toFloat(),
                viewSize.height.toFloat(),
            )
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        WallpaperCanvas(
            image = image,
            frame = frame,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewSize = it }
                .pointerInput(image, viewSize) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (viewSize.width <= 0 || viewSize.height <= 0) return@detectTransformGestures
                        val scale = maxOf(
                            viewSize.width.toFloat() / image.width,
                            viewSize.height.toFloat() / image.height,
                        ) * frame.zoom
                        val centerX = frame.centerX - pan.x / (image.width * scale)
                        val centerY = frame.centerY - pan.y / (image.height * scale)
                        frame = WallpaperCrop.normalize(
                            CropFrame(frame.zoom * zoom, centerX, centerY),
                            image.width,
                            image.height,
                            viewSize.width.toFloat(),
                            viewSize.height.toFloat(),
                        )
                    }
                },
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.60f),
                            Color.Black.copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                    ),
                )
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "取消",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    modifier = Modifier.padding(8.dp).clickable { onCancel() },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "重置",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    modifier = Modifier.padding(8.dp).clickable {
                        frame = WallpaperCrop.normalize(
                            CropFrame(),
                            image.width,
                            image.height,
                            viewSize.width.toFloat(),
                            viewSize.height.toFloat(),
                        )
                    },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "完成",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(8.dp).clickable { onConfirm(frame) },
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.28f),
                            Color.Black.copy(alpha = 0.60f),
                        ),
                    ),
                )
                .navigationBarsPadding()
                .padding(top = 16.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "拖动调整位置，双指缩放",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 13.sp,
            )
        }
    }
}
