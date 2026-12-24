package me.kall.minimal.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import me.kall.minimal.core.AppListRow
import me.kall.minimal.core.AppQuery
import me.kall.minimal.core.CropFrame
import me.kall.minimal.core.WallpaperMath
import me.kall.minimal.data.AppEntry
import me.kall.minimal.data.UsageStore
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun StartSheet(

    context: Context,
    backdrop: ImageBitmap?,
    backdropBrightness: Float,
    backdropFrame: CropFrame,
    scrimOverride: Float,
    apps: List<AppEntry>,
    onDismiss: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
) {
    BackHandler { onDismiss() }

    var query by remember { mutableStateOf("") }
    var usage by remember { mutableStateOf(UsageStore.loadStats(context)) }
    var pinnedKeys by remember { mutableStateOf(UsageStore.loadPinned(context)) }

    val filtered = remember(query, apps) { AppQuery.filter(apps, query) }
    val rows = remember(filtered) { AppQuery.alphabetRows(filtered) }
    val recent = remember(usage, apps) { AppQuery.recentlyUsed(apps, usage) }
    val pinnedApps = remember(pinnedKeys, apps) { AppQuery.pinned(apps, pinnedKeys) }
    val headerIndex = remember(rows) { buildHeaderIndex(rows) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val showExtraSections = query.isBlank()
    val recentVisible = showExtraSections && recent.isNotEmpty()
    val pinnedVisible = showExtraSections && pinnedApps.isNotEmpty()
    val extraRows = (if (recentVisible) 1 else 0) + (if (pinnedVisible) 1 else 0)
    val scrimAlpha = if (scrimOverride >= 0f) {
        scrimOverride.coerceIn(0f, 0.9f)
    } else if (backdrop != null) {
        WallpaperMath.scrimAlpha(backdropBrightness)
    } else {
        0.62f
    }

    val recordAndLaunch: (AppEntry) -> Unit = { entry ->
        UsageStore.record(context, entry.key)
        usage = UsageStore.loadStats(context)
        onLaunch(entry)
    }

    val togglePin: (AppEntry) -> Unit = { entry ->
        val pinnedNow = UsageStore.togglePinned(context, entry.key)
        pinnedKeys = UsageStore.loadPinned(context)
        val text = if (pinnedNow) "已固定到开始菜单" else "已取消固定"
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    var draggingEntry by remember { mutableStateOf<AppEntry?>(null) }
    var dragPoint by remember { mutableStateOf(Offset.Zero) }
    var dropZone by remember { mutableStateOf<Rect?>(null) }
    var pinFlash by remember { mutableStateOf<AppEntry?>(null) }
    var flashScale by remember { mutableFloatStateOf(0.82f) }
    val flashAlpha by animateFloatAsState(
        targetValue = if (pinFlash != null) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "pinFlashAlpha",
    )
    LaunchedEffect(pinFlash) {
        val entry = pinFlash ?: return@LaunchedEffect
        flashScale = 0.82f
        delay(16)
        flashScale = 1.08f
        delay(160)
        pinFlash = null
    }

    val finishDrag: (AppEntry, Boolean) -> Unit = { entry, dropped ->
        draggingEntry = null
        if (dropped) {
            val zone = dropZone
            val inside = zone != null && zone.contains(dragPoint)
            if (inside) {
                if (!pinnedKeys.contains(entry.key)) togglePin(entry)
                pinFlash = entry
            }
        }
    }

    val edgeLimitPx = with(LocalDensity.current) { 28.dp.toPx() }
    val dismissDistancePx = with(LocalDensity.current) { 96.dp.toPx() }
    val pointerInsideZone = draggingEntry != null && dropZone?.contains(dragPoint) == true

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(onDismiss) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x > edgeLimitPx) return@awaitEachGesture
                    var travelled = 0f
                    var shouldDismiss = false
                    while (!shouldDismiss) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        travelled += change.position.x - change.previousPosition.x
                        change.consume()
                        if (!change.pressed) break
                        if (travelled > dismissDistancePx) shouldDismiss = true
                    }
                    if (shouldDismiss) onDismiss()
                }
            },
    ) {
        if (backdrop != null) {
            WallpaperCanvas(
                image = backdrop,
                frame = backdropFrame,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrimAlpha)))
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrimAlpha)))
        }

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            SearchBar(
                query = query,
                onQueryChange = { query = it },
                atTop = !listState.canScrollBackward,
                onBackToTop = { scope.launch { listState.animateScrollToItem(0) } },
            )

            if (rows.isEmpty() && !recentVisible && !pinnedVisible) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "没有找到应用",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 15.sp,
                    )
                }
            } else {
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 10.dp, end = 26.dp),
                    ) {
                        if (pinnedVisible) {
                            item(key = "pinned") {
                                PinnedSection(pinnedApps, recordAndLaunch, togglePin)
                            }
                        }
                        if (recentVisible) {
                            item(key = "recent") {
                                RecentSection(recent, recordAndLaunch)
                            }
                        }

                        itemsIndexed(
                            items = rows,
                            key = { _, row ->
                                when (row) {
                                    is AppListRow.Header -> "header-" + row.letter
                                    is AppListRow.Item -> "app-" + row.app.key
                                }
                            },
                        ) { _, row ->
                            when (row) {
                                is AppListRow.Header -> HeaderRow(row.letter)
                                is AppListRow.Item -> AppRow(
                                    entry = row.app,
                                    pinned = pinnedKeys.contains(row.app.key),
                                    onClick = { recordAndLaunch(row.app) },
                                    onOpenDetails = { openAppDetails(context, row.app) },
                                    onDragStart = { point ->
                                        draggingEntry = row.app
                                        dragPoint = point
                                    },
                                    onDrag = { point -> dragPoint = point },
                                    onDragEnd = { dropped ->
                                        val entry = draggingEntry
                                        if (entry != null) finishDrag(entry, dropped)
                                    },
                                )
                            }
                        }
                        item(key = "bottom-space") {
                            Spacer(Modifier.height(LocalConfiguration.current.screenHeightDp.dp * 0.25f))
                        }
                    }


                    if (showExtraSections && headerIndex.isNotEmpty()) {
                        AlphabetIndex(
                            letters = headerIndex.keys.toList(),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .padding(top = 4.dp, bottom = 12.dp),
                            onPick = { letter ->
                                val target = headerIndex[letter] ?: return@AlphabetIndex
                                scope.launch {
                                    listState.scrollToItem(target + extraRows)
                                }
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = draggingEntry != null,
            enter = fadeIn(animationSpec = tween(durationMillis = 120)),
            exit = fadeOut(animationSpec = tween(durationMillis = 120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(64.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Color.Black.copy(alpha = if (pointerInsideZone) 0.75f else 0.55f),
                    )
                    .onGloballyPositioned { dropZone = it.boundsInRoot() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "拖到这里固定",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                )
            }
        }

        val floating = draggingEntry
        val floatingIcon = remember(floating?.key) { floating?.icon?.toImageBitmap() }
        if (floating != null && floatingIcon != null) {
            val halfPx = with(LocalDensity.current) { 24.dp.toPx() }
            Image(
                bitmap = floatingIcon,
                contentDescription = floating.label,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPoint.x - halfPx).roundToInt(),
                            (dragPoint.y - halfPx).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
        }

        val flash = pinFlash
        val flashIcon = remember(flash?.key) { flash?.icon?.toImageBitmap() }
        if (flash != null && flashIcon != null) {
            val halfPx = with(LocalDensity.current) { 22.dp.toPx() }
            Image(
                bitmap = flashIcon,
                contentDescription = flash.label,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPoint.x - halfPx).roundToInt(),
                            (dragPoint.y - halfPx - 60.dp.toPx() * flashScale).roundToInt(),
                        )
                    }
                    .size((44 * flashScale).dp)
                    .graphicsLayer { alpha = flashAlpha }
                    .clip(RoundedCornerShape(12.dp)),
            )
        }
    }
}


private fun openAppDetails(context: Context, entry: AppEntry) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", entry.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: Throwable) {
        Toast.makeText(context, "打不开应用信息页", Toast.LENGTH_SHORT).show()
    }
}

private fun buildHeaderIndex(rows: List<AppListRow<AppEntry>>): Map<String, Int> {    val index = LinkedHashMap<String, Int>()
    rows.forEachIndexed { position, row ->
        if (row is AppListRow.Header && !index.containsKey(row.letter)) {
            index[row.letter] = position
        }
    }
    return index
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    atTop: Boolean,
    onBackToTop: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(26.dp)),
            placeholder = {
                Text(text = "搜索应用", color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp)
            },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.14f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.14f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        Spacer(Modifier.width(10.dp))
        BackToTopButton(atTop = atTop, onClick = onBackToTop)
    }
}

@Composable
private fun BackToTopButton(atTop: Boolean, onClick: () -> Unit) {
    val enabledAlpha by animateFloatAsState(
        targetValue = if (atTop) 0.34f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "backToTopAlpha",
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.14f * enabledAlpha))
            .clickable(enabled = !atTop) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "↑",
            color = Color.White.copy(alpha = 0.9f * enabledAlpha),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 8.dp),
    )
}

@Composable
private fun RecentSection(apps: List<AppEntry>, onLaunch: (AppEntry) -> Unit) {
    Column {
        SectionLabel("最近使用")
        Row(
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            for (entry in apps) {
                AppIcon(entry = entry, size = 46.dp, onClick = { onLaunch(entry) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun PinnedSection(

    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onUnpin: (AppEntry) -> Unit,
) {
    Column {
        SectionLabel("已固定")
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, bottom = 4.dp),
            maxItemsInEachRow = 5,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (entry in apps) {
                Column(
                    modifier = Modifier
                        .width(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onLaunch(entry) },
                            onLongClick = { onUnpin(entry) },
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(entry = entry, size = 44.dp, onClick = null)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = entry.label,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppIcon(entry: AppEntry, size: Dp, onClick: (() -> Unit)?) {

    val icon = remember(entry.key) { entry.icon.toImageBitmap() }
    val modifier = if (onClick == null) {
        Modifier.size(size)
    } else {
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .clickable { onClick() }
    }
    Image(
        bitmap = icon,
        contentDescription = entry.label,
        modifier = modifier,
    )
}

@Composable
private fun HeaderRow(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    entry: AppEntry,
    pinned: Boolean,
    onClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: (dropped: Boolean) -> Unit,
) {
    val icon = remember(entry.key) { entry.icon.toImageBitmap() }
    val density = LocalDensity.current
    val dragStartPx = with(density) { 12.dp.toPx() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var armed by remember { mutableStateOf(false) }
    val rowBackground by androidx.compose.animation.animateColorAsState(
        targetValue = if (armed) Color(0xFF8E8E93).copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(durationMillis = 120),
        label = "rowArmed",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft }
            .clip(RoundedCornerShape(12.dp))
            .background(rowBackground)
            .pointerInput(entry.key) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val phase = withTimeoutOrNull(450L) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: return@withTimeoutOrNull null
                            if (!change.pressed) return@withTimeoutOrNull "tap"
                            if ((change.position - down.position).getDistance() > dragStartPx) {
                                return@withTimeoutOrNull "scroll"
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        null
                    }
                    when (phase) {
                        "tap" -> onClick()
                        "scroll" -> Unit
                        else -> {
                            armed = true
                            var moved = false
                            var lastPoint = down.position
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                lastPoint = change.position
                                if (!moved && (lastPoint.y - down.position.y) > dragStartPx) {
                                    moved = true
                                    onDragStart(origin + down.position)
                                }
                                if (moved) {
                                    onDrag(origin + lastPoint)
                                    change.consume()
                                }
                                if (!change.pressed) break
                            }
                            armed = false
                            if (moved) onDragEnd(true) else onOpenDetails()
                        }
                    }
                }
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = icon,
            contentDescription = entry.label,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = entry.label,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (pinned) {
            Text(
                text = "已固定",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp,
            )
        }
    }
    Spacer(Modifier.height(2.dp))
}

@Composable
private fun AlphabetIndex(
    letters: List<String>,
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit,
) {
    Column(
        modifier = modifier
            .width(26.dp)
            .pointerInput(letters) {
                val heightPx = size.height
                fun letterAt(y: Float): String? {
                    if (letters.isEmpty() || heightPx <= 0) return null
                    val ratio = (y / heightPx).coerceIn(0f, 0.999f)
                    val position = (ratio * letters.size).toInt().coerceIn(0, letters.size - 1)
                    return letters[position]
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    letterAt(down.position.y)?.let(onPick)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        letterAt(change.position.y)?.let(onPick)
                        change.consume()
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (letter in letters) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}




