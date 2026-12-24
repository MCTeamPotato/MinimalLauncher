package me.kall.minimal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import me.kall.minimal.data.AppEntry

private val DOCK_HEIGHT = 64.dp
private val ICON_SIZE = 48.dp

@Composable
fun HomeDock(
    entries: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onRemove: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    Box(
        modifier = modifier
            .height(DOCK_HEIGHT)
            .clip(RoundedCornerShape(DOCK_HEIGHT / 2))
            .background(Color.Black.copy(alpha = 0.18f))
            .padding(horizontal = 16.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            for (entry in entries) {
                DockItem(entry = entry, onLaunch = onLaunch, onRemove = onRemove)
            }
        }
    }
}

@Composable
private fun DockItem(
    entry: AppEntry,
    onLaunch: (AppEntry) -> Unit,
    onRemove: (AppEntry) -> Unit,
) {
    val icon: ImageBitmap = remember(entry.key) { entry.icon.toImageBitmap() }
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    var offsetY by remember(entry.key) { mutableFloatStateOf(0f) }
    var dragging by remember(entry.key) { mutableStateOf(false) }

    Image(
        bitmap = icon,
        contentDescription = entry.label,
        modifier = Modifier
            .size(ICON_SIZE)
            .clip(RoundedCornerShape(ICON_SIZE * 0.28f))
            .graphicsLayer {
                translationY = offsetY.coerceAtMost(0f)
                alpha = if (dragging) {
                    (1f - (-offsetY.coerceAtMost(0f) / (threshold * 2f))).coerceIn(0.25f, 1f)
                } else {
                    1f
                }
            }
            .pointerInput(entry.key) {
                detectTapGestures(onTap = { onLaunch(entry) })
            }
            .pointerInput(entry.key) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDrag = { change, drag ->
                        change.consume()
                        offsetY += drag.y
                    },
                    onDragEnd = {
                        val removed = offsetY < -threshold
                        dragging = false
                        offsetY = 0f
                        if (removed) onRemove(entry)
                    },
                    onDragCancel = {
                        dragging = false
                        offsetY = 0f
                    },
                )
            },
    )
}
