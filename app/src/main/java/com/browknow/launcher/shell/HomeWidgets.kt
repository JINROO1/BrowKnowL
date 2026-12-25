package com.browknow.launcher.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.HomeWidgetConfig
import com.browknow.launcher.bridge.HomeWidgetType
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.CoreGauge
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.design.Text
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.platform.DEFAULT_HOME_PAGE_ID
import com.browknow.launcher.platform.HomePage
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfiguredWidgetFeed(
    state: LauncherUiState,
    pageId: String = DEFAULT_HOME_PAGE_ID,
    pages: List<HomePage> = emptyList(),
    currentPageIndex: Int = 0,
    onOpenApp: (AppId) -> Unit,
    onOpenPalette: () -> Unit,
    onToggleEngineRunning: () -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onLock: () -> Unit,
    onMoveToPage: (widgetId: String, targetPageId: String, targetTitle: String) -> Unit = { _, _, _ -> },
    onReorderWidget: (fromId: String, toId: String) -> Unit = { _, _ -> },
    onToggleSpan: (String) -> Unit = {},
    onDisableWidget: (String) -> Unit = {},
    onDragEdgeHint: (Int?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val m = LocalAdaptiveMetrics.current
    val c = LocalBrowKnowColors.current
    val haptic = LocalHapticFeedback.current
    val active = remember(state.widgets, pageId) {
        state.widgets.filter { it.enabled && it.pageId == pageId }
    }
    if (active.isEmpty()) return

    var draggingId by remember(pageId) { mutableStateOf<String?>(null) }
    var dragOffset by remember(pageId) { mutableStateOf(Offset.Zero) }
    var containerWidthPx by remember(pageId) { mutableStateOf(1f) }
    var hoverPageIdx by remember(pageId) { mutableStateOf<Int?>(null) }
    var actionWidgetId by remember(pageId) { mutableStateOf<String?>(null) }
    val widgetRects = remember(pageId) { mutableStateMapOf<String, Rect>() }

    // Pair consecutive half-width widgets into 2-column rows
    val rows = remember(active) {
        val out = mutableListOf<List<HomeWidgetConfig>>()
        var i = 0
        while (i < active.size) {
            val w = active[i]
            if (w.halfWidth && i + 1 < active.size && active[i + 1].halfWidth) {
                out.add(listOf(w, active[i + 1]))
                i += 2
            } else {
                out.add(listOf(w))
                i++
            }
        }
        out
    }

    fun updateHoverEdge(widgetId: String, offset: Offset) {
        if (pages.size <= 1 || containerWidthPx <= 1f) {
            if (hoverPageIdx != null) {
                hoverPageIdx = null
                onDragEdgeHint(null)
            }
            return
        }
        val baseRect = widgetRects[widgetId] ?: Rect(0f, 0f, containerWidthPx, 120f)
        val centerX = baseRect.center.x + offset.x
        val nextHover = when {
            centerX < containerWidthPx * 0.18f && currentPageIndex > 0 -> currentPageIndex - 1
            centerX > containerWidthPx * 0.82f && currentPageIndex < pages.lastIndex -> currentPageIndex + 1
            else -> null
        }
        if (nextHover != hoverPageIdx) {
            hoverPageIdx = nextHover
            onDragEdgeHint(nextHover)
            if (nextHover != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun finishDrag(cfg: HomeWidgetConfig) {
        val targetPageIdx = hoverPageIdx
        val finalOffset = dragOffset
        val dist = finalOffset.getDistance()
        draggingId = null
        dragOffset = Offset.Zero
        hoverPageIdx = null
        onDragEdgeHint(null)

        if (targetPageIdx != null && targetPageIdx in pages.indices && targetPageIdx != currentPageIndex) {
            val dest = pages[targetPageIdx]
            onMoveToPage(cfg.id, dest.id, dest.title)
            return
        }
        if (dist < 22f) {
            // Long-press without drag opens relocation & quick-edit toolbar for this widget
            actionWidgetId = if (actionWidgetId == cfg.id) null else cfg.id
            return
        }
        val baseRect = widgetRects[cfg.id] ?: return
        val dropCenter = baseRect.center + finalOffset
        val nearest = active
            .filter { it.id != cfg.id }
            .minByOrNull { other ->
                val r = widgetRects[other.id] ?: return@minByOrNull Float.MAX_VALUE
                (r.center - dropCenter).getDistance()
            }
        if (nearest != null) {
            val targetRect = widgetRects[nearest.id]
            if (targetRect != null && (targetRect.center - dropCenter).getDistance() < (targetRect.center - baseRect.center).getDistance() + 60f) {
                onReorderWidget(cfg.id, nearest.id)
            }
        }
    }

    @Composable
    fun WidgetQuickActionsBar(cfg: HomeWidgetConfig) {
        if (actionWidgetId != cfg.id) return
        val idxInActive = active.indexOfFirst { it.id == cfg.id }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.s1.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, BkCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = BkCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        cfg.type.title,
                        color = c.tx,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { actionWidgetId = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = c.tx2, modifier = Modifier.size(18.dp))
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = cfg.halfWidth,
                        onClick = { onToggleSpan(cfg.id) },
                        label = { Text(if (cfg.halfWidth) "1/2 ancho" else "1/1 completo", maxLines = 1, softWrap = false) }
                    )
                    if (idxInActive > 0) {
                        OutlinedButton(onClick = { onReorderWidget(cfg.id, active[idxInActive - 1].id) }) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Subir", maxLines = 1, softWrap = false)
                        }
                    }
                    if (idxInActive in 0 until active.lastIndex) {
                        OutlinedButton(onClick = { onReorderWidget(cfg.id, active[idxInActive + 1].id) }) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bajar", maxLines = 1, softWrap = false)
                        }
                    }
                    pages.filter { it.id != pageId }.forEach { destPage ->
                        OutlinedButton(
                            onClick = {
                                actionWidgetId = null
                                onMoveToPage(cfg.id, destPage.id, destPage.title)
                            }
                        ) {
                            Icon(Icons.Rounded.DriveFileMove, contentDescription = null, tint = BkCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mover: ${destPage.title}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            actionWidgetId = null
                            onDisableWidget(cfg.id)
                        }
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ocultar", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .onSizeChanged { sz ->
                if (sz.width > 0) containerWidthPx = sz.width.toFloat()
            },
        verticalArrangement = Arrangement.spacedBy(m.gap)
    ) {
        if (draggingId != null) {
            Surface(
                shape = CircleShape,
                color = c.s1.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, BkCyan.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (pages.size > 1) {
                        val hoverTitle = hoverPageIdx?.let { pages.getOrNull(it)?.title }
                        if (hoverTitle != null) "Suelta para mover a: $hoverTitle"
                        else "Arrastra para reordenar o al borde izq./der. para cambiar de pantalla"
                    } else {
                        "Arrastra arriba o abajo para reordenar este widget"
                    },
                    color = BkCyan,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        rows.forEach { row ->
            if (row.size == 2) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(m.gap), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { cfg ->
                            val isDragging = draggingId == cfg.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .zIndex(if (isDragging) 20f else 0f)
                                    .onGloballyPositioned { coords ->
                                        widgetRects[cfg.id] = coords.boundsInParent()
                                    }
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationX = dragOffset.x
                                            translationY = dragOffset.y
                                            scaleX = 1.03f
                                            scaleY = 1.03f
                                            shadowElevation = 18f
                                        }
                                    }
                                    .pointerInput(cfg.id, pages.size, currentPageIndex, active.size) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingId = cfg.id
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragOffset = Offset.Zero
                                                hoverPageIdx = null
                                                onDragEdgeHint(null)
                                            },
                                            onDragEnd = { finishDrag(cfg) },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                                updateHoverEdge(cfg.id, dragOffset)
                                            }
                                        )
                                    }
                            ) {
                                RenderHomeWidget(
                                    type = cfg.type,
                                    state = state,
                                    highlighted = isDragging || actionWidgetId == cfg.id,
                                    onOpenApp = onOpenApp,
                                    onOpenPalette = onOpenPalette,
                                    onToggleEngineRunning = onToggleEngineRunning,
                                    onToggleRadio = onToggleRadio,
                                    onOpenWallpaperSettings = onOpenWallpaperSettings,
                                    onOpenPermissions = onOpenPermissions,
                                    onLock = onLock,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    row.forEach { cfg -> WidgetQuickActionsBar(cfg) }
                }
            } else {
                val cfg = row[0]
                val isDragging = draggingId == cfg.id
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 20f else 0f)
                            .onGloballyPositioned { coords ->
                                widgetRects[cfg.id] = coords.boundsInParent()
                            }
                            .graphicsLayer {
                                if (isDragging) {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                    scaleX = 1.03f
                                    scaleY = 1.03f
                                    shadowElevation = 18f
                                }
                            }
                            .pointerInput(cfg.id, pages.size, currentPageIndex, active.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        draggingId = cfg.id
                                        dragOffset = Offset.Zero
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = Offset.Zero
                                        hoverPageIdx = null
                                        onDragEdgeHint(null)
                                    },
                                    onDragEnd = { finishDrag(cfg) },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                        updateHoverEdge(cfg.id, dragOffset)
                                    }
                                )
                            }
                    ) {
                        RenderHomeWidget(
                            type = cfg.type,
                            state = state,
                            highlighted = isDragging || actionWidgetId == cfg.id,
                            onOpenApp = onOpenApp,
                            onOpenPalette = onOpenPalette,
                            onToggleEngineRunning = onToggleEngineRunning,
                            onToggleRadio = onToggleRadio,
                            onOpenWallpaperSettings = onOpenWallpaperSettings,
                            onOpenPermissions = onOpenPermissions,
                            onLock = onLock,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    WidgetQuickActionsBar(cfg)
                }
            }
        }
    }
}

@Composable
private fun RenderHomeWidget(
    type: HomeWidgetType,
    state: LauncherUiState,
    highlighted: Boolean = false,
    onOpenApp: (AppId) -> Unit,
    onOpenPalette: () -> Unit,
    onToggleEngineRunning: () -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val highlightMod = if (highlighted) {
        modifier.clip(RoundedCornerShape(m.cornerRadius)).let {
            SurfaceHighlightBorder(it, BkCyan)
        }
    } else modifier
    when (type) {
        HomeWidgetType.CLOCK_SEARCH -> {
            GlassCard(modifier = highlightMod, cornerRadius = m.cornerRadius) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.clockTime,
                                color = c.tx,
                                style = if (m.ultraCompact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium
                            )
                            Text(
                                text = "${state.clockDate} · ${state.realDevice?.deviceModel ?: state.caps.api.androidName}",
                                color = c.tx2,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onLock, modifier = Modifier.testTag("home_lock_button")) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Bloquear", tint = c.tx2, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.s2.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPalette).testTag("home_search_bar")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Search, contentDescription = "Buscar", tint = c.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar apps, paquetes o comandos...", color = c.tx3, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            StatusPill("⌘K", c.tx2, compact = true)
                        }
                    }
                }
            }
        }
        HomeWidgetType.CORE_ENGINE -> {
            val priv = state.privilege
            val cpuAvg = state.telemetryHistory.lastOrNull()?.cpuCores?.average()?.toInt() ?: 18
            GlassCard(
                modifier = highlightMod.clickable { onOpenApp(AppId.ENGINE) }.testTag("widget_core_status"),
                cornerRadius = m.cornerRadius,
                solid = true
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CoreGauge(priv, state.engine, state.config.animationsEnabled, sizeDp = if (m.ultraCompact) 84.dp else 100.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Debian 13 · ${priv.engineLabel.text}", color = c.tx, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(priv.tier.label, color = if (priv.uid == 0) BkAmber else if (priv.uid == 2000) BkShizuku else c.tx2, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("CPU $cpuAvg%", BkAndroid, compact = true)
                            StatusPill(if (state.engineRunning) "ACTIVO" else "STOP", if (state.engineRunning) BkCyan else BkDebian, compact = true)
                        }
                        if (priv.blockReason != null && state.engine == Engine.PROOT) {
                            Text(priv.blockReason, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onToggleEngineRunning, modifier = Modifier.testTag("widget_engine_toggle")) {
                        Icon(if (state.engineRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = "Iniciar o detener Debian", tint = if (state.engineRunning) BkDebian else BkAndroid)
                    }
                }
            }
        }
        HomeWidgetType.STORAGE -> {
            val total = state.totalStorageGb.let { if (it.isFinite()) it.coerceAtLeast(1f) else 32f }
            val used = state.usedStorageGb.let { if (it.isFinite()) it.coerceIn(0f, total) else 0f }
            val storageFrac = (used / total).let { if (it.isFinite()) it.coerceIn(0.05f, 1f) else 0.05f }
            GlassCard(modifier = highlightMod.clickable { onOpenApp(AppId.SESSION) }, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = BkDebian, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.realDevice != null) "Almacén real" else "Rootfs", color = c.tx2, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${"%.1f".format(used)} / ${"%.0f".format(total)} GB", color = c.tx, style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMonoFontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LinearProgressIndicator(progress = { storageFrac }, color = BkDebian, trackColor = c.line, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                }
            }
        }
        HomeWidgetType.BRIDGE_API -> {
            val real = state.realDevice
            GlassCard(modifier = highlightMod.clickable { onOpenApp(AppId.SETTINGS) }, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("API ${real?.sdkInt ?: state.caps.api.code}", color = c.accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("W^X: ${real?.bundledSoLibs?.size ?: 0} lib*.so", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${state.caps.pageSize / 1024} KB · ${if (state.caps.selinux.label == "enforcing") "SELinux ON" else state.caps.selinux.label}", color = BkAndroid, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HomeWidgetType.QUICK_TOGGLES -> {
            GlassCard(modifier = highlightMod, cornerRadius = 18.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    WidgetMiniToggle("Wi-Fi", Icons.Rounded.Wifi, state.phone.wifi) { onToggleRadio("wifi", !state.phone.wifi) }
                    WidgetMiniToggle("BT", Icons.Rounded.Bluetooth, state.phone.bt) { onToggleRadio("bt", !state.phone.bt) }
                    WidgetMiniToggle("Linterna", Icons.Rounded.FlashlightOn, state.phone.torch) { onToggleRadio("torch", !state.phone.torch) }
                    WidgetMiniToggle("DND", Icons.Rounded.DoNotDisturbOn, state.phone.dnd) { onToggleRadio("dnd", !state.phone.dnd) }
                }
            }
        }
        HomeWidgetType.BATTERY_RAM -> {
            val real = state.realDevice
            val ramTot = (real?.ramTotalMb ?: 8192f).let { if (it.isFinite()) it.coerceAtLeast(1f) else 8192f }
            val ramUsed = (real?.ramUsedMb ?: 3200f).let { if (it.isFinite()) it.coerceIn(0f, ramTot) else 3200f }
            val ramFrac = (ramUsed / ramTot).let { if (it.isFinite()) it.coerceIn(0.05f, 1f) else 0.4f }
            GlassCard(modifier = highlightMod.clickable { onOpenApp(AppId.MONITOR) }, cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(if (state.phone.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Battery5Bar, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Batería ${state.phone.batteryLevel}% · RAM ${"%.1f".format(ramUsed / 1024f)}/${"%.1f".format(ramTot / 1024f)} GB", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(progress = { ramFrac }, color = BkCyan, trackColor = c.line, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape))
                    }
                }
            }
        }
        HomeWidgetType.REAL_NOTIFS -> {
            GlassCard(modifier = highlightMod.clickable { if (!state.notifListenerConnected) onOpenPermissions() }, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                        Text("Avisos reales (${state.realNotifications.size})", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    }
                    if (!state.notifListenerConnected) {
                        Text("Activa el permiso NotificationListener en Ajustes → Permisos.", color = BkAmber, style = MaterialTheme.typography.bodySmall)
                    } else if (state.realNotifications.isEmpty()) {
                        Text("Sin notificaciones activas en el teléfono.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.realNotifications.take(3).forEach { n ->
                            Text("${n.title}: ${n.text}", color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        HomeWidgetType.WALLPAPER_CARD -> {
            GlassCard(modifier = highlightMod.clickable(onClick = onOpenWallpaperSettings), cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fondo de pantalla", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (state.config.useCustomWallpaper) "Imagen personalizada activa" else "Preset: ${state.config.wallpaper.title}", color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    StatusPill("CAMBIAR", c.accent, compact = true)
                }
            }
        }
    }
}

@Composable
private fun SurfaceHighlightBorder(modifier: Modifier, color: androidx.compose.ui.graphics.Color): Modifier {
    val m = LocalAdaptiveMetrics.current
    val shape = RoundedCornerShape(m.cornerRadius)
    return modifier
        .clip(shape)
        .background(color.copy(alpha = 0.08f))
        .border(2.dp, color, shape)
}

@Composable
private fun WidgetMiniToggle(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    val c = LocalBrowKnowColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) c.accent else c.tx2, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = if (active) c.tx else c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetConfiguratorOverlay(
    widgets: List<HomeWidgetConfig>,
    pages: List<HomePage> = emptyList(),
    onToggleEnabled: (String, Boolean) -> Unit,
    onToggleSpan: (String) -> Unit,
    onMove: (String, Int) -> Unit,
    onMoveToPage: (String, String, String) -> Unit = { _, _, _ -> },
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(onClick = onClose),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clickable(enabled = false) {}
                .testTag("widget_config_sheet"),
            cornerRadius = 26.dp,
            solid = true
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Configurar widgets", color = c.tx, style = MaterialTheme.typography.titleLarge)
                        Text("Activa, ordena o cambia de pantalla cada widget (o mantén pulsado en Inicio para arrastrar)", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = c.tx) }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(widgets, key = { _, it -> it.id }) { idx, w ->
                        val curPage = pages.firstOrNull { it.id == w.pageId }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = c.s2,
                            border = BorderStroke(1.dp, if (w.enabled) c.accent.copy(alpha = 0.45f) else c.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(w.type.title, color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(w.type.description, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Switch(checked = w.enabled, onCheckedChange = { onToggleEnabled(w.id, it) })
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = w.halfWidth,
                                        onClick = { onToggleSpan(w.id) },
                                        label = { Text(if (w.halfWidth) "1/2" else "1/1", color = c.accent, fontFamily = JetBrainsMonoFontFamily, maxLines = 1, softWrap = false) }
                                    )
                                    if (pages.size > 1) {
                                        val curIdx = pages.indexOfFirst { it.id == w.pageId }.coerceAtLeast(0)
                                        val nextPage = pages[(curIdx + 1) % pages.size]
                                        FilterChip(
                                            selected = false,
                                            onClick = { onMoveToPage(w.id, nextPage.id, nextPage.title) },
                                            leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp), tint = BkCyan) },
                                            label = { Text(curPage?.title ?: "Principal", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                                        )
                                    }
                                    IconButton(onClick = { onMove(w.id, -1) }, enabled = idx > 0) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", tint = if (idx > 0) c.tx else c.tx3, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onMove(w.id, 1) }, enabled = idx < widgets.lastIndex) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", tint = if (idx < widgets.lastIndex) c.tx else c.tx3, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restablecer", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Button(onClick = onClose, modifier = Modifier.weight(1f)) {
                        Text("Listo", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
