package me.kall.minimal.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import me.kall.minimal.core.WallpaperMath
import me.kall.minimal.data.BackupStore
import me.kall.minimal.data.DockPrefs
import me.kall.minimal.data.IconPackStore
import me.kall.minimal.data.WallpaperMeta
import me.kall.minimal.data.WallpaperStore

private val PANEL_BG = Color(0xFF1C1C1E).copy(alpha = 0.98f)
private val TEXT_PRIMARY = Color.White.copy(alpha = 0.92f)
private val TEXT_SOFT = Color.White.copy(alpha = 0.55f)

private val BLUR_LEVELS: List<Pair<String, Float>> = listOf(
    "无" to 0f,
    "低" to 0.6f,
    "中" to 1.0f,
    "高" to 1.6f,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPanel(
    meta: WallpaperMeta?,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
    onPickUri: (android.net.Uri) -> Unit,
    onAdjustCrop: () -> Unit,
    onIconPackChanged: () -> Unit,
    onDockChanged: () -> Unit,
    onRestored: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var dockOn by remember { mutableStateOf(DockPrefs.enabled(context)) }
    var dockCount by remember { mutableIntStateOf(DockPrefs.count(context)) }
    var blurBoost by remember(meta?.blurBoost) {
        mutableFloatStateOf(meta?.blurBoost ?: WallpaperMeta.DEFAULT_BLUR_BOOST)
    }
    var syncOn by remember(meta?.syncSystem) { mutableStateOf(meta?.syncSystem ?: true) }
    var pack by remember { mutableStateOf(IconPackStore.selected(context)) }
    var packPickerOpen by remember { mutableStateOf(false) }
    val iconPacks = remember { IconPackStore.available(context) }
    val autoAlpha = if (meta == null) 0.62f else WallpaperMath.scrimAlpha(meta.brightness)
    var autoScrim by remember(meta?.scrimOverride) {
        mutableStateOf(meta == null || meta.scrimOverride < 0f)
    }
    var scrimValue by remember(meta?.scrimOverride, meta?.brightness) {
        mutableFloatStateOf(
            if (meta == null || meta.scrimOverride < 0f) autoAlpha else meta.scrimOverride,
        )
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickUri(uri)
    }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { BackupStore.export(context, uri) }
            Toast.makeText(
                context,
                if (ok) "配置已导出" else "导出失败，换个位置试试",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) { BackupStore.import(context, uri) }
            Toast.makeText(
                context,
                if (ok) "配置已导入" else "导入失败，文件格式不对",
                Toast.LENGTH_SHORT,
            ).show()
            if (ok) onRestored()
        }
    }

    val edgeLimitPx = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    val dismissDistancePx = with(androidx.compose.ui.platform.LocalDensity.current) { 96.dp.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PANEL_BG,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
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
                }
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 30.dp),
        ) {
            Text("壁纸", color = TEXT_PRIMARY, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(14.dp))

            PanelAction(
                title = "选择图片",
                subtitle = "从相册导入，桌面只显示这张图",
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
            )
            if (meta != null) {
                PanelAction(
                    title = "调整位置",
                    subtitle = "拖动/双指缩放，重新安排这张壁纸的裁剪",
                    onClick = onAdjustCrop,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text("模糊强度", color = TEXT_SOFT, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((label, value) in BLUR_LEVELS) {
                    BlurChip(
                        label = label,
                        selected = kotlin.math.abs(blurBoost - value) < 0.01f,
                        onClick = {
                            blurBoost = value
                            if (meta != null) {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        WallpaperStore.updateBlur(context, value)
                                    }
                                    onChanged()
                                }
                            }
                        },
                    )
                }
            }

            if (meta != null) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("开始菜单遮罩", color = TEXT_PRIMARY, fontSize = 15.sp)
                        Text(
                            text = if (autoScrim) {
                                "自动 · " + (scrimValue * 100).roundToInt() + "%"
                            } else {
                                (scrimValue * 100).roundToInt().toString() + "%"
                            },
                            color = TEXT_SOFT,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        text = "自动",
                        color = if (autoScrim) Color(0xFF0A84FF) else TEXT_SOFT,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable {
                                autoScrim = true
                                scrimValue = autoAlpha
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        WallpaperStore.updateScrim(context, WallpaperMeta.AUTO_SCRIM)
                                    }
                                    onChanged()
                                }
                            }
                            .padding(8.dp),
                    )
                }
                Slider(
                    value = scrimValue,
                    onValueChange = {
                        autoScrim = false
                        scrimValue = it
                    },
                    onValueChangeFinished = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                WallpaperStore.updateScrim(context, scrimValue)
                            }
                            onChanged()
                        }
                    },
                    valueRange = 0f..0.9f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White.copy(alpha = 0.72f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.20f),
                    ),
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("同步到系统壁纸", color = TEXT_PRIMARY, fontSize = 15.sp)
                    Text(
                        "写入系统桌面和锁屏，部分机型可能失败",
                        color = TEXT_SOFT,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = syncOn,
                    onCheckedChange = { checked ->
                        syncOn = checked
                        scope.launch {
                            val updated = withContext(Dispatchers.IO) {
                                WallpaperStore.updateSync(context, checked)
                            }
                            if (updated != null) {
                                onChanged()
                                if (checked) {
                                    val ok = withContext(Dispatchers.IO) {
                                        WallpaperStore.syncToSystem(context)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) "已同步到系统壁纸" else "系统不允许写入，仅应用内生效",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF0A84FF),
                        checkedTrackColor = Color(0xFF0A84FF).copy(alpha = 0.5f),
                    ),
                )
            }

            Spacer(Modifier.height(22.dp))
            Text("桌面 Dock", color = TEXT_SOFT, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("最近应用 Dock", color = TEXT_PRIMARY, fontSize = 15.sp)
                    Text(
                        text = if (dockOn) "底部一行，显示正在运行的应用" else "已隐藏",
                        color = TEXT_SOFT,
                        fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = dockOn,
                    onCheckedChange = { checked ->
                        dockOn = checked
                        DockPrefs.setEnabled(context, checked)
                        onDockChanged()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF0A84FF),
                        checkedTrackColor = Color(0xFF0A84FF).copy(alpha = 0.5f),
                    ),
                )
            }
            if (dockOn) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (value in DockPrefs.MIN_COUNT..DockPrefs.MAX_COUNT) {
                        BlurChip(
                            label = value.toString(),
                            selected = dockCount == value,
                            onClick = {
                                dockCount = value
                                DockPrefs.setCount(context, value)
                                onDockChanged()
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("图标包", color = TEXT_SOFT, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            PanelAction(
                title = IconPackStore.displayName(context, pack),
                subtitle = "标准 appfilter 图标包；缺少的图标回退原图",
                onClick = { packPickerOpen = true },
            )

            Spacer(Modifier.height(12.dp))
            Text("配置备份", color = TEXT_SOFT, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            PanelAction(
                title = "导出配置",
                subtitle = "固定列表 / 使用记录 / 壁纸参数写进 JSON（不含图片）",
                onClick = { exporter.launch("minimal-launcher-backup.json") },
            )
            PanelAction(
                title = "导入配置",
                subtitle = "从 JSON 恢复并覆盖当前配置",
                onClick = { importer.launch(arrayOf("application/json", "text/plain", "*/*")) },
            )
        }
    }

    if (packPickerOpen) {
        AlertDialog(
            onDismissRequest = { packPickerOpen = false },
            containerColor = PANEL_BG,
            title = { Text("图标包", color = TEXT_PRIMARY, fontSize = 17.sp) },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    PackOption(
                        label = "跟随系统",
                        selected = pack.isNullOrEmpty(),
                        onClick = {
                            pack = null
                            IconPackStore.setSelected(context, null)
                            packPickerOpen = false
                            onIconPackChanged()
                        },
                    )
                    if (iconPacks.isEmpty()) {
                        Text(
                            "未检测到已安装的图标包",
                            color = TEXT_SOFT,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                    for (item in iconPacks) {
                        PackOption(
                            label = item.label,
                            selected = pack == item.packageName,
                            onClick = {
                                pack = item.packageName
                                IconPackStore.setSelected(context, item.packageName)
                                packPickerOpen = false
                                onIconPackChanged()
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { packPickerOpen = false }) {
                    Text("关闭", color = Color(0xFF0A84FF))
                }
            },
        )
    }
}

@Composable
private fun PackOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF0A84FF) else TEXT_PRIMARY,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        if (selected) Text("✓", color = Color(0xFF0A84FF), fontSize = 15.sp)
    }
}

@Composable
private fun PanelAction(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TEXT_PRIMARY, fontSize = 15.sp)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TEXT_SOFT, fontSize = 12.sp)
        }
    }
}

@Composable
private fun BlurChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else TEXT_SOFT,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}





