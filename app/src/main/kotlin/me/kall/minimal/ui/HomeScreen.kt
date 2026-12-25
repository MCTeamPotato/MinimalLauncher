package me.kall.minimal.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kall.minimal.core.CropFrame
import me.kall.minimal.data.AppEntry
import me.kall.minimal.data.DockPrefs
import me.kall.minimal.data.IconPackStore
import me.kall.minimal.data.LauncherApps
import me.kall.minimal.data.OpenAppsStore
import me.kall.minimal.data.RecentAppsProvider
import me.kall.minimal.data.WallpaperMeta
import me.kall.minimal.data.WallpaperStore

private class CropSession(
    val image: ImageBitmap,
    val frame: CropFrame,
    val uri: Uri?,
)

@Composable
fun HomeScreen(context: Context) {
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var snapshot by remember { mutableStateOf<WallpaperStore.Snapshot?>(null) }
    var sheetOpen by remember { mutableStateOf(false) }
    var editOpen by remember { mutableStateOf(false) }
    var cropSession by remember { mutableStateOf<CropSession?>(null) }
    var wallpaperRevision by remember { mutableIntStateOf(0) }
    var appRevision by remember { mutableIntStateOf(0) }
    var dockEnabled by remember { mutableStateOf(DockPrefs.enabled(context)) }
    var dockCount by remember { mutableIntStateOf(DockPrefs.count(context)) }
    var dockApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var dockRevision by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    // 不要关闭 editOpen：选择图片/导入导出会拉起系统界面触发 ON_PAUSE，
                    // 关闭面板会注销其中的 ActivityResultLauncher，导致结果回调丢失。
                    sheetOpen = false
                }
                Lifecycle.Event.ON_RESUME -> dockRevision++
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(appRevision) {
        apps = withContext(Dispatchers.IO) {
            LauncherApps.load(context, IconPackStore.selected(context))
        }
    }

    LaunchedEffect(apps, dockEnabled, dockCount, dockRevision) {
        if (!dockEnabled) {
            dockApps = emptyList()
            return@LaunchedEffect
        }
        dockApps = withContext(Dispatchers.IO) {
            RecentAppsProvider.load(context, apps, dockCount)
        }
    }

    LaunchedEffect(wallpaperRevision) {
        snapshot = withContext(Dispatchers.IO) { WallpaperStore.load(context) }
    }

    val meta = snapshot?.meta
    val cropFrame = remember(snapshot) {
        if (meta == null) CropFrame() else CropFrame(meta.cropZoom, meta.cropX, meta.cropY)
    }
    val display = remember(snapshot) { snapshot?.display?.asImageBitmap() }
    val backdropImage = remember(snapshot) {
        val current = snapshot
        when {
            current == null -> null
            current.meta.blurBoost <= 0f -> current.display.asImageBitmap()
            else -> current.blur?.asImageBitmap()
        }
    }

    BackHandler(enabled = !sheetOpen && !editOpen && cropSession == null) {
        // 桌面本身就是最底层，返回键不做任何事，避免 finish 后系统重拉导致壁纸闪烁
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(Modifier.fillMaxSize()) {
            if (display != null) {
                WallpaperCanvas(display, cropFrame, Modifier.fillMaxSize())
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onLongPress = { editOpen = true })
                    },
            )

            SearchPill(
                modifier = Modifier.align(Alignment.BottomCenter),
                onClick = { sheetOpen = true },
            )

            if (dockEnabled && dockApps.isNotEmpty() && !sheetOpen) {
                HomeDock(
                    entries = dockApps,
                    onLaunch = { entry ->
                        OpenAppsStore.markOpen(context, entry.packageName)
                        LauncherApps.launch(context, entry)
                        dockApps = listOf(entry) + dockApps.filter { it.key != entry.key }
                    },
                    onRemove = { entry ->
                        OpenAppsStore.markClosed(context, entry.packageName)
                        dockApps = dockApps.filter { it.key != entry.key }
                        scope.launch {
                            val refreshed = withContext(Dispatchers.IO) {
                                RecentAppsProvider.load(context, apps, dockCount)
                            }
                            dockApps = refreshed
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                )
            }

            AnimatedVisibility(
                visible = sheetOpen,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(animationSpec = tween(durationMillis = 320)) +
                    scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                    ),
                exit = fadeOut(animationSpec = tween(durationMillis = 240)) +
                    scaleOut(targetScale = 0.98f, animationSpec = tween(durationMillis = 240)),
            ) {
                StartSheet(
                    context = context,
                    backdrop = backdropImage,
                    backdropBrightness = meta?.brightness ?: 0.5f,
                    backdropFrame = cropFrame,
                    scrimOverride = meta?.scrimOverride ?: WallpaperMeta.AUTO_SCRIM,
                    apps = apps,
                    onDismiss = { sheetOpen = false },
                    onLaunch = { entry ->
                        OpenAppsStore.markOpen(context, entry.packageName)
                        LauncherApps.launch(context, entry)
                        sheetOpen = false
                    },
                )
            }

            if (editOpen) {
                EditPanel(
                    meta = meta,
                    onDismiss = { editOpen = false },
                    onChanged = { wallpaperRevision++ },
                    onPickUri = { uri ->
                        editOpen = false
                        scope.launch {
                            val preview = try {
                                withContext(Dispatchers.IO) {
                                    WallpaperStore.previewFromUri(context, uri)
                                }
                            } catch (e: Throwable) {
                                null
                            }
                            if (preview != null) {
                                cropSession = CropSession(preview.asImageBitmap(), CropFrame(), uri)
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "图片读取失败，换一张试试",
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    onAdjustCrop = {
                        val image = display
                        if (image != null) {
                            editOpen = false
                            cropSession = CropSession(image, cropFrame, null)
                        }
                    },
                    onIconPackChanged = { appRevision++ },
                    onDockChanged = {
                        dockEnabled = DockPrefs.enabled(context)
                        dockCount = DockPrefs.count(context)
                        dockRevision++
                    },
                    onRestored = {
                        appRevision++
                        wallpaperRevision++
                        dockEnabled = DockPrefs.enabled(context)
                        dockCount = DockPrefs.count(context)
                        dockRevision++
                    },
                )
            }

            val session = cropSession
            if (session != null) {
                BackHandler { cropSession = null }
                CropEditor(
                    image = session.image,
                    initialFrame = session.frame,
                    onCancel = { cropSession = null },
                    onConfirm = { frame ->
                        val uri = session.uri
                        cropSession = null
                        scope.launch {
                            val imported = withContext(Dispatchers.IO) {
                                if (uri != null) {
                                    WallpaperStore.importFromUri(
                                        context,
                                        uri,
                                        meta?.blurBoost ?: WallpaperMeta.DEFAULT_BLUR_BOOST,
                                        meta?.syncSystem ?: true,
                                        frame,
                                    )
                                } else {
                                    val updated = WallpaperStore.updateCrop(context, frame)
                                    if (updated != null && updated.syncSystem) {
                                        WallpaperStore.syncToSystem(context)
                                    }
                                    updated
                                }
                            }
                            if (imported != null) wallpaperRevision++
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchPill(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth(0.82f)
            .fillMaxHeight(0.5f)
            .navigationBarsPadding()
            .padding(bottom = 24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
    )
}


