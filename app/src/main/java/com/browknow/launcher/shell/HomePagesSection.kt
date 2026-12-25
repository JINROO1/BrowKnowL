package com.browknow.launcher.shell

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import com.browknow.launcher.platform.AppWidgetHostManager
import com.browknow.launcher.platform.AvailableWidgetProvider
import com.browknow.launcher.platform.DEFAULT_HOME_PAGE_ID
import com.browknow.launcher.platform.HomePage
import com.browknow.launcher.platform.HostedAppWidget
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LinuxShortcut
import com.browknow.launcher.platform.LinuxShortcutKind
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

/**
 * Manages real Android AppWidgets binding/configuration flows and renders
 * hosted AppWidgetHostViews + Linux/VNC shortcuts on any Home screen page.
 */
@Composable
fun rememberHomeWidgetController(
    pages: List<HomePage>,
    currentPageId: String,
    hostedWidgets: List<HostedAppWidget>,
    onWidgetsChanged: (List<HostedAppWidget>) -> Unit,
    onToast: (String) -> Unit
): HomeWidgetController {
    val ctx = LocalContext.current
    val hostManager = remember { AppWidgetHostManager(ctx) }
    var pendingWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    var pendingProvider by remember { mutableStateOf<AvailableWidgetProvider?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    DisposableEffect(hostManager) {
        hostManager.startListening()
        onDispose { hostManager.stopListening() }
    }

    fun finalizeWidget(appWidgetId: Int, prov: AvailableWidgetProvider) {
        val entry = HostedAppWidget(
            appWidgetId = appWidgetId,
            pageId = currentPageId.ifBlank { DEFAULT_HOME_PAGE_ID },
            providerPackage = prov.packageName,
            providerClass = prov.providerClass,
            label = prov.widgetLabel,
            heightDp = prov.minHeightDp.coerceIn(110, 340)
        )
        val updated = hostedWidgets.filterNot { it.appWidgetId == appWidgetId } + entry
        onWidgetsChanged(updated)
        LauncherExpansionStore.saveHostedWidgets(ctx, updated)
        onToast("Widget añadido: ${prov.widgetLabel}")
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val prov = pendingProvider
        val wid = pendingWidgetId
        pendingProvider = null
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (wid > 0 && prov != null) {
            if (res.resultCode == Activity.RESULT_OK) {
                finalizeWidget(wid, prov)
            } else {
                hostManager.deleteWidgetId(wid)
            }
        }
    }

    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val prov = pendingProvider
        val wid = pendingWidgetId
        if (wid > 0 && prov != null && res.resultCode == Activity.RESULT_OK) {
            val cfgIntent = hostManager.createConfigureIntent(wid, prov.info)
            if (cfgIntent != null) {
                runCatching { configureLauncher.launch(cfgIntent) }
                    .onFailure { finalizeWidget(wid, prov); pendingProvider = null; pendingWidgetId = -1 }
            } else {
                finalizeWidget(wid, prov)
                pendingProvider = null
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
        } else {
            if (wid > 0) hostManager.deleteWidgetId(wid)
            pendingProvider = null
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    if (showPicker) {
        val pageTitle = pages.firstOrNull { it.id == currentPageId }?.title ?: "Principal"
        AppWidgetPickerDialog(
            hostManager = hostManager,
            targetPageTitle = pageTitle,
            onSelect = { prov ->
                showPicker = false
                val wid = hostManager.allocateWidgetId()
                if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) {
                    onToast("No se pudo reservar ID de widget del sistema.")
                    return@AppWidgetPickerDialog
                }
                val comp = ComponentName(prov.packageName, prov.providerClass)
                if (hostManager.bindIfAllowed(wid, comp)) {
                    val cfgIntent = hostManager.createConfigureIntent(wid, prov.info)
                    if (cfgIntent != null) {
                        pendingWidgetId = wid
                        pendingProvider = prov
                        runCatching { configureLauncher.launch(cfgIntent) }
                            .onFailure { finalizeWidget(wid, prov); pendingProvider = null; pendingWidgetId = -1 }
                    } else {
                        finalizeWidget(wid, prov)
                    }
                } else {
                    pendingWidgetId = wid
                    pendingProvider = prov
                    runCatching { bindLauncher.launch(hostManager.createBindIntent(wid, comp)) }
                        .onFailure {
                            hostManager.deleteWidgetId(wid)
                            pendingProvider = null
                            pendingWidgetId = -1
                            onToast("No se pudo enlazar el widget en este dispositivo.")
                        }
                }
            },
            onDismiss = { showPicker = false }
        )
    }

    return remember(hostManager, hostedWidgets, pages) {
        HomeWidgetController(
            hostManager = hostManager,
            openPicker = { showPicker = true },
            removeWidget = { wid ->
                hostManager.deleteWidgetId(wid)
                val updated = hostedWidgets.filterNot { it.appWidgetId == wid }
                onWidgetsChanged(updated)
                LauncherExpansionStore.saveHostedWidgets(ctx, updated)
                onToast("Widget eliminado")
            },
            resizeWidget = { wid, deltaDp ->
                val updated = hostedWidgets.map { w ->
                    if (w.appWidgetId == wid) w.copy(heightDp = (w.heightDp + deltaDp).coerceIn(80, 520))
                    else w
                }
                onWidgetsChanged(updated)
                LauncherExpansionStore.saveHostedWidgets(ctx, updated)
            },
            moveWidgetToPage = { wid, newPageId ->
                val updated = hostedWidgets.map { w ->
                    if (w.appWidgetId == wid) w.copy(pageId = newPageId) else w
                }
                onWidgetsChanged(updated)
                LauncherExpansionStore.saveHostedWidgets(ctx, updated)
                val destTitle = pages.firstOrNull { it.id == newPageId }?.title
                onToast(if (destTitle != null) "Widget movido a $destTitle" else "Widget movido a otra pantalla")
            },
            reorderWidget = { fromId, toId ->
                if (fromId != toId) {
                    val list = hostedWidgets.toMutableList()
                    val fromIdx = list.indexOfFirst { it.appWidgetId == fromId }
                    val toIdx = list.indexOfFirst { it.appWidgetId == toId }
                    if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                        val item = list.removeAt(fromIdx)
                        list.add(toIdx, item)
                        onWidgetsChanged(list)
                        LauncherExpansionStore.saveHostedWidgets(ctx, list)
                    }
                }
            }
        )
    }
}

class HomeWidgetController(
    val hostManager: AppWidgetHostManager,
    val openPicker: () -> Unit,
    val removeWidget: (Int) -> Unit,
    val resizeWidget: (Int, Int) -> Unit,
    val moveWidgetToPage: (Int, String) -> Unit,
    val reorderWidget: (Int, Int) -> Unit = { _, _ -> }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HostedAndroidWidgetsBlock(
    widgets: List<HostedAppWidget>,
    pages: List<HomePage>,
    controller: HomeWidgetController,
    currentPageIndex: Int = 0,
    onSelectPage: (Int) -> Unit = {},
    onDragEdgeHint: (Int?) -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val haptic = LocalHapticFeedback.current
    var editingWidgetId by remember { mutableStateOf<Int?>(null) }
    var draggingWidgetId by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var containerWidthPx by remember { mutableStateOf(1f) }
    var hoverPageIdx by remember { mutableStateOf<Int?>(null) }
    val cardRects = remember { mutableStateMapOf<Int, Rect>() }

    fun updateHoverEdge(widgetId: Int, offset: Offset) {
        if (pages.size <= 1 || containerWidthPx <= 1f) {
            if (hoverPageIdx != null) {
                hoverPageIdx = null
                onDragEdgeHint(null)
            }
            return
        }
        val baseRect = cardRects[widgetId] ?: Rect(0f, 0f, containerWidthPx, 160f)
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

    fun finishDrag(w: HostedAppWidget) {
        val targetPage = hoverPageIdx
        val finalOffset = dragOffset
        val dist = finalOffset.getDistance()
        draggingWidgetId = null
        dragOffset = Offset.Zero
        hoverPageIdx = null
        onDragEdgeHint(null)

        if (targetPage != null && targetPage in pages.indices && targetPage != currentPageIndex) {
            controller.moveWidgetToPage(w.appWidgetId, pages[targetPage].id)
            onSelectPage(targetPage)
            return
        }
        if (dist < 20f) {
            editingWidgetId = if (editingWidgetId == w.appWidgetId) null else w.appWidgetId
            return
        }
        val baseRect = cardRects[w.appWidgetId] ?: return
        val dropCenter = baseRect.center + finalOffset
        val nearest = widgets
            .filter { it.appWidgetId != w.appWidgetId }
            .minByOrNull { other ->
                val r = cardRects[other.appWidgetId] ?: return@minByOrNull Float.MAX_VALUE
                (r.center - dropCenter).getDistance()
            }
        if (nearest != null) {
            val targetRect = cardRects[nearest.appWidgetId]
            if (targetRect != null && (targetRect.center - dropCenter).getDistance() < (targetRect.center - baseRect.center).getDistance() + 70f) {
                controller.reorderWidget(w.appWidgetId, nearest.appWidgetId)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { sz ->
                if (sz.width > 0) containerWidthPx = sz.width.toFloat()
            },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (draggingWidgetId != null) {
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
                        else "Arrastra para reordenar o al borde izq./der. para mover de pantalla"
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

        widgets.forEachIndexed { idx, w ->
            val info = remember(w.appWidgetId) { controller.hostManager.findProviderInfo(w.appWidgetId) }
            val isEditing = editingWidgetId == w.appWidgetId
            val isDragging = draggingWidgetId == w.appWidgetId
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging) 20f else 0f)
                    .onGloballyPositioned { coords ->
                        cardRects[w.appWidgetId] = coords.boundsInParent()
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
                    .pointerInput(w.appWidgetId, pages.size, currentPageIndex, widgets.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingWidgetId = w.appWidgetId
                                dragOffset = Offset.Zero
                            },
                            onDragCancel = {
                                draggingWidgetId = null
                                dragOffset = Offset.Zero
                                hoverPageIdx = null
                                onDragEdgeHint(null)
                            },
                            onDragEnd = { finishDrag(w) },
                            onDrag = { change, amount ->
                                change.consume()
                                dragOffset += amount
                                updateHoverEdge(w.appWidgetId, dragOffset)
                            }
                        )
                    }
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pointerInput(w.appWidgetId, pages.size, currentPageIndex, widgets.size) {
                                        detectDragGestures(
                                            onDragStart = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingWidgetId = w.appWidgetId
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingWidgetId = null
                                                dragOffset = Offset.Zero
                                                hoverPageIdx = null
                                                onDragEdgeHint(null)
                                            },
                                            onDragEnd = { finishDrag(w) },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                                updateHoverEdge(w.appWidgetId, dragOffset)
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DragIndicator,
                                    contentDescription = "Arrastrar widget ${w.label}",
                                    tint = if (isDragging) BkCyan else c.tx3,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = BkCyan, modifier = Modifier.size(16.dp))
                            Text(
                                w.label,
                                color = c.tx2,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(start = 6.dp)
                            )
                            IconButton(onClick = { editingWidgetId = if (isEditing) null else w.appWidgetId }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar widget ${w.label}", tint = if (isEditing) BkCyan else c.tx2, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (isEditing) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(onClick = { controller.resizeWidget(w.appWidgetId, -36) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Reducir altura", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Alto", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = { controller.resizeWidget(w.appWidgetId, 36) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar altura", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Alto", maxLines = 1, softWrap = false)
                                }
                                if (idx > 0) {
                                    OutlinedButton(onClick = { controller.reorderWidget(w.appWidgetId, widgets[idx - 1].appWidgetId) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Subir", maxLines = 1, softWrap = false)
                                    }
                                }
                                if (idx < widgets.lastIndex) {
                                    OutlinedButton(onClick = { controller.reorderWidget(w.appWidgetId, widgets[idx + 1].appWidgetId) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Bajar", maxLines = 1, softWrap = false)
                                    }
                                }
                                pages.filter { it.id != w.pageId }.forEach { destPage ->
                                    OutlinedButton(onClick = {
                                        controller.moveWidgetToPage(w.appWidgetId, destPage.id)
                                        editingWidgetId = null
                                        val destIdx = pages.indexOfFirst { it.id == destPage.id }
                                        if (destIdx >= 0) onSelectPage(destIdx)
                                    }) {
                                        Icon(Icons.Rounded.DriveFileMove, contentDescription = "Mover widget", tint = BkCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Mover: ${destPage.title}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(onClick = { controller.removeWidget(w.appWidgetId); editingWidgetId = null }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar widget", tint = BkRed, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Quitar", color = BkRed, maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        if (info != null) {
                            AndroidView(
                                factory = { viewCtx ->
                                    controller.hostManager.createHostView(viewCtx, w.appWidgetId, info)
                                        ?: android.widget.TextView(viewCtx).apply { text = "Widget no disponible" }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(w.heightDp.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text("Widget no disponible o app desinstalada.", color = c.tx3, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinuxShortcutsStrip(
    shortcuts: List<LinuxShortcut>,
    onLaunch: (LinuxShortcut) -> Unit,
    onDelete: (LinuxShortcut) -> Unit
) {
    val c = LocalBrowKnowColors.current
    if (shortcuts.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        shortcuts.forEach { sc ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.s1.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, if (sc.kind == LinuxShortcutKind.VNC_PROFILE) BkCyan.copy(alpha = 0.45f) else BkAndroid.copy(alpha = 0.45f)),
                modifier = Modifier.clickable { onLaunch(sc) }
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (sc.kind == LinuxShortcutKind.VNC_PROFILE) Icons.Rounded.DesktopWindows else Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = if (sc.kind == LinuxShortcutKind.VNC_PROFILE) BkCyan else BkAndroid,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(sc.label, color = c.tx, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { onDelete(sc) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar atajo ${sc.label}", tint = c.tx3, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun HomePagerIndicatorRow(
    pages: List<HomePage>,
    currentIndex: Int,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onAddWidget: () -> Unit,
    onAddShortcut: () -> Unit,
    onManagePages: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .weight(1f)
                .clickable { onManagePages() }
                .padding(vertical = 4.dp)
                .testTag("home_pages_indicator")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                pages.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .size(if (idx == currentIndex) 18.dp else 7.dp, 7.dp)
                            .clip(CircleShape)
                            .background(if (idx == currentIndex) BkCyan else c.tx3.copy(alpha = 0.45f))
                            .clickable { onSelectPage(idx) }
                    )
                }
            }
            Text(
                pages.getOrNull(currentIndex)?.title ?: "Principal",
                color = c.tx2,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onAddWidget, modifier = Modifier.testTag("home_add_android_widget")) {
                Icon(Icons.Rounded.Widgets, contentDescription = "Añadir widget de app", tint = BkCyan, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onAddShortcut, modifier = Modifier.testTag("home_add_linux_shortcut")) {
                Icon(Icons.Rounded.Terminal, contentDescription = "Añadir atajo Linux/VNC", tint = BkAndroid, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onAddPage, modifier = Modifier.testTag("home_add_page")) {
                Icon(Icons.Rounded.Add, contentDescription = "Crear nueva pantalla en inicio", tint = c.tx, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun ManageHomePagesDialog(
    pages: List<HomePage>,
    onRenamePage: (String, String) -> Unit,
    onDeletePage: (String) -> Unit,
    onAddPage: (String) -> Unit,
    onMovePage: (Int, Int) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    var newTitle by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        title = { Text("Pantallas del inicio (${pages.size})") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pages.forEachIndexed { idx, page ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        var edit by remember(page.id, page.title) { mutableStateOf(page.title) }
                        OutlinedTextField(
                            value = edit,
                            onValueChange = { edit = it; onRenamePage(page.id, it.ifBlank { page.title }) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (pages.size > 1) {
                            IconButton(
                                enabled = idx > 0,
                                onClick = { onMovePage(idx, idx - 1) }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir ${page.title}", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                enabled = idx < pages.lastIndex,
                                onClick = { onMovePage(idx, idx + 1) }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar ${page.title}", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (page.id != DEFAULT_HOME_PAGE_ID) {
                            IconButton(onClick = { onDeletePage(page.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar pantalla ${page.title}", tint = BkRed)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text("Nueva pantalla...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        onAddPage(newTitle.trim().ifBlank { "Pantalla ${pages.size + 1}" })
                        newTitle = ""
                    }) { Text("Añadir", maxLines = 1, softWrap = false) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateLinuxShortcutDialog(
    pageId: String,
    onCreate: (LinuxShortcut) -> Unit,
    onDismiss: () -> Unit
) {
    var kind by remember { mutableStateOf(LinuxShortcutKind.LINUX_CMD) }
    var label by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        title = { Text("Nuevo atajo Linux / VNC") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinuxShortcutKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nombre") },
                    placeholder = { Text(if (kind == LinuxShortcutKind.VNC_PROFILE) "Escritorio Local" else "htop") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(if (kind == LinuxShortcutKind.VNC_PROFILE) "ID de perfil (ej. 127.0.0.1_5901)" else "Comando a ejecutar") },
                    placeholder = { Text(if (kind == LinuxShortcutKind.VNC_PROFILE) "127.0.0.1_5901" else "htop") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTarget = target.trim()
                    if (cleanTarget.isNotEmpty()) {
                        onCreate(
                            LinuxShortcut(
                                id = "sc_${System.currentTimeMillis()}",
                                label = label.trim().ifBlank { cleanTarget.take(18) },
                                kind = kind,
                                target = cleanTarget,
                                pageId = pageId
                            )
                        )
                    }
                }
            ) { Text("Crear", maxLines = 1, softWrap = false) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", maxLines = 1, softWrap = false) } }
    )
}
