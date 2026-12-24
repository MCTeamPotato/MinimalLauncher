package me.kall.minimal.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.kall.minimal.data.AppEntry
import me.kall.minimal.data.LauncherApps
import me.kall.minimal.util.BlurredWallpaper
import me.kall.minimal.util.WallpaperLoader

@Composable
fun HomeScreen(context: Context) {
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    var backdrop by remember { mutableStateOf<ImageBitmap?>(null) }
    var backdropBrightness by remember { mutableFloatStateOf(0.5f) }
    var sheetOpen by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) sheetOpen = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { LauncherApps.load(context) }
        val loaded = withContext(Dispatchers.IO) { WallpaperLoader.loadBitmap(context) }
        if (loaded != null) {
            wallpaper = loaded.asImageBitmap()
            val blurred = withContext(Dispatchers.IO) { BlurredWallpaper.prepare(loaded) }
            backdropBrightness = withContext(Dispatchers.IO) { BlurredWallpaper.averageBrightness(blurred) }
            backdrop = blurred.asImageBitmap()
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(Modifier.fillMaxSize()) {
            val image = wallpaper
            if (image != null) {
                Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }

            SearchPill(
                modifier = Modifier.align(Alignment.BottomCenter),
                onClick = { sheetOpen = true },
            )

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
                    backdrop = backdrop,
                    backdropBrightness = backdropBrightness,
                    apps = apps,
                    onDismiss = { sheetOpen = false },
                    onLaunch = { entry ->
                        LauncherApps.launch(context, entry)
                        sheetOpen = false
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
