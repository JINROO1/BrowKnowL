package com.browknow.launcher.apps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomOutMap
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.LauncherProStore
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.platform.VncHardwareInput
import com.browknow.launcher.platform.VncSessionSlot
import com.browknow.launcher.platform.VncSessionStats
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun LinuxDesktopViewer(
    frameBitmap: ImageBitmap,
    stats: VncSessionStats,
    connected: Boolean,
    lastRemoteClip: String,
    isFullscreen: Boolean,
    client: RfbVncClient,
    onToggleFullscreen: () -> Unit,
    onScreenshot: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onToast: (String, String) -> Unit,
    autoFitScreen: Boolean = true,
    onToggleAutoFit: () -> Unit = {},
    onViewportChanged: (widthPx: Int, heightPx: Int) -> Unit = { _, _ -> },
    sessionSlots: List<VncSessionSlot> = emptyList(),
    activeSlotId: String? = null,
    onSwitchSlot: (String) -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val fbW = stats.width.coerceAtLeast(1)
    val fbH = stats.height.coerceAtLeast(1)

    var trackpadMode by remember { mutableStateOf(true) }
    var rightClickMode by remember { mutableStateOf(false) }
    var ctrlHeld by remember { mutableStateOf(false) }
    var altHeld by remember { mutableStateOf(false) }
    var shiftHeld by remember { mutableStateOf(false) }
    var superHeld by remember { mutableStateOf(false) }
    var showFKeys by remember { mutableStateOf(false) }
    var showMacrosBar by remember { mutableStateOf(false) }
    var showTextBar by remember { mutableStateOf(false) }
    var controlsVisible by remember(isFullscreen) { mutableStateOf(true) }
    var typeText by remember { mutableStateOf("") }
    val macros = remember { LauncherProStore.loadVncMacros(ctx) }
    var trackpadSensitivity by remember { mutableFloatStateOf(LauncherProStore.loadVncSensitivity(ctx)) }

    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var cursorX by remember(fbW) { mutableFloatStateOf(fbW / 2f) }
    var cursorY by remember(fbH) { mutableFloatStateOf(fbH / 2f) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var pinchMode by remember { mutableStateOf(false) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
        zoom = nextZoom
        if (nextZoom <= 1.02f) {
            panOffset = Offset.Zero
        } else {
            val maxPanX = canvasSize.width * (nextZoom - 1f) * 0.5f
            val maxPanY = canvasSize.height * (nextZoom - 1f) * 0.5f
            panOffset = Offset(
                x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
            )
        }
    }

    fun releaseModifiersIfNeeded() {
        // Sticky modifiers stay active until toggled off by user
    }

    fun sendTapAt(vx: Int, vy: Int, right: Boolean = false) {
        val btn = if (right || rightClickMode) 4 else 1
        client.sendMouseClick(btn, vx, vy)
        if (rightClickMode) rightClickMode = false
        releaseModifiersIfNeeded()
    }

    val fillEdgeToEdge = isFullscreen && autoFitScreen
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(connected) {
        if (connected) runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040A0E))
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvt ->
                if (!connected) return@onPreviewKeyEvent false
                val native = keyEvt.nativeKeyEvent
                val sym = VncHardwareInput.androidKeyCodeToKeySym(native.keyCode, native.unicodeChar)
                if (sym == 0) return@onPreviewKeyEvent false
                when (keyEvt.type) {
                    KeyEventType.KeyDown -> {
                        client.sendKeyEvent(true, sym)
                        true
                    }
                    KeyEventType.KeyUp -> {
                        client.sendKeyEvent(false, sym)
                        true
                    }
                    else -> false
                }
            }
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    onViewportChanged(size.width, size.height)
                }
            }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isFullscreen && !fillEdgeToEdge) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                else Modifier
            )
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(if (fillEdgeToEdge && !controlsVisible) 0.dp else 4.dp)
    ) {
        // Compact HUD bar above/integrated with live framebuffer
        AnimatedVisibility(visible = !isFullscreen || controlsVisible) {
        Surface(
            color = Color(0xD9071318),
            border = BorderStroke(1.dp, c.line.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillEdgeToEdge) Modifier.statusBarsPadding().displayCutoutPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (connected) "${fbW}x${fbH} · ${stats.fps} FPS · ${stats.lastEncoding}" else "DESCONECTADO",
                    color = if (connected) BkAndroid else BkRed,
                    compact = true,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                if (zoom > 1.05f) {
                    IconButton(
                        onClick = {
                            zoom = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier.testTag("vnc_reset_zoom")
                    ) {
                        Icon(
                            Icons.Rounded.ZoomOutMap,
                            contentDescription = "Restablecer zoom",
                            tint = BkAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { client.requestFullRefresh() },
                    modifier = Modifier.testTag("vnc_refresh_btn")
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Refrescar pantalla X11",
                        tint = BkCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onScreenshot,
                    modifier = Modifier.testTag("vnc_screenshot_btn")
                ) {
                    Icon(
                        Icons.Rounded.CameraAlt,
                        contentDescription = "Guardar captura del escritorio",
                        tint = BkAndroid,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isFullscreen) {
                    IconButton(
                        onClick = { controlsVisible = false },
                        modifier = Modifier.testTag("vnc_hide_controls_btn")
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Ocultar barra de controles",
                            tint = c.tx2,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("vnc_fullscreen_btn")
                ) {
                    Icon(
                        if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "Salir de pantalla completa" else "Pantalla completa",
                        tint = c.tx,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDisconnect,
                    modifier = Modifier.testTag("vnc_disconnect_btn")
                ) {
                    Icon(
                        Icons.Rounded.LinkOff,
                        contentDescription = "Desconectar VNC",
                        tint = BkRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        }

        // Live Framebuffer viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val aspect = (fbW.toFloat() / fbH.toFloat()).coerceIn(0.35f, 3.2f)
            val fbSizingModifier = if (fillEdgeToEdge) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect, matchHeightConstraintsFirst = true)
            }
            Box(
                modifier = fbSizingModifier
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panOffset.x
                        translationY = panOffset.y
                    }
                    .then(
                        if (pinchMode) Modifier.transformable(state = transformState)
                        else Modifier
                    )
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(fbW, fbH) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: continue
                                when (event.type) {
                                    PointerEventType.Scroll -> {
                                        val dy = change.scrollDelta.y
                                        if (dy != 0f) {
                                            val vx = (change.position.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                            val vy = (change.position.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                            client.sendMouseWheel(up = dy < 0f, x = vx, y = vy)
                                            change.consume()
                                        }
                                    }
                                    PointerEventType.Move -> {
                                        if (change.type == androidx.compose.ui.input.pointer.PointerType.Mouse) {
                                            val vx = (change.position.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                            val vy = (change.position.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                            cursorX = vx.toFloat().coerceIn(0f, (fbW - 1).toFloat())
                                            cursorY = vy.toFloat().coerceIn(0f, (fbH - 1).toFloat())
                                            client.sendPointerEvent(0, cursorX.toInt(), cursorY.toInt())
                                        }
                                    }
                                    PointerEventType.Press -> {
                                        if (event.buttons.isSecondaryPressed) {
                                            val vx = (change.position.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                            val vy = (change.position.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                            client.sendMouseClick(4, vx, vy)
                                            change.consume()
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .pointerInput(pinchMode, trackpadMode, rightClickMode, fbW, fbH) {
                        if (pinchMode) return@pointerInput
                        detectTapGestures(
                            onTap = { offset ->
                                if (trackpadMode) {
                                    sendTapAt(cursorX.toInt(), cursorY.toInt(), right = false)
                                } else {
                                    val vx = (offset.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (offset.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    cursorX = vx.toFloat()
                                    cursorY = vy.toFloat()
                                    sendTapAt(vx, vy, right = false)
                                }
                            },
                            onDoubleTap = { offset ->
                                if (trackpadMode) {
                                    val cx = cursorX.toInt()
                                    val cy = cursorY.toInt()
                                    client.sendMouseClick(1, cx, cy)
                                    client.sendMouseClick(1, cx, cy)
                                } else {
                                    val vx = (offset.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (offset.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    cursorX = vx.toFloat()
                                    cursorY = vy.toFloat()
                                    client.sendMouseClick(1, vx, vy)
                                    client.sendMouseClick(1, vx, vy)
                                }
                            },
                            onLongPress = { offset ->
                                if (trackpadMode) {
                                    sendTapAt(cursorX.toInt(), cursorY.toInt(), right = true)
                                } else {
                                    val vx = (offset.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (offset.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    cursorX = vx.toFloat()
                                    cursorY = vy.toFloat()
                                    sendTapAt(vx, vy, right = true)
                                }
                            }
                        )
                    }
                    .pointerInput(pinchMode, trackpadMode, fbW, fbH) {
                        if (pinchMode) return@pointerInput
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                if (!trackpadMode) {
                                    val vx = (startOffset.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (startOffset.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    cursorX = vx.toFloat()
                                    cursorY = vy.toFloat()
                                    client.sendPointerEvent(1, vx, vy)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (trackpadMode) {
                                    val speed = trackpadSensitivity / zoom.coerceAtLeast(1f)
                                    cursorX = (cursorX + dragAmount.x * speed).coerceIn(0f, (fbW - 1).toFloat())
                                    cursorY = (cursorY + dragAmount.y * speed).coerceIn(0f, (fbH - 1).toFloat())
                                    client.sendPointerEvent(0, cursorX.toInt(), cursorY.toInt())
                                } else {
                                    val vx = (change.position.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (change.position.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    cursorX = vx.toFloat().coerceIn(0f, (fbW - 1).toFloat())
                                    cursorY = vy.toFloat().coerceIn(0f, (fbH - 1).toFloat())
                                    client.sendPointerEvent(1, cursorX.toInt(), cursorY.toInt())
                                }
                            },
                            onDragEnd = {
                                if (!trackpadMode) {
                                    client.sendPointerEvent(0, cursorX.toInt(), cursorY.toInt())
                                }
                            }
                        )
                    }
            ) {
                Image(
                    bitmap = frameBitmap,
                    contentDescription = "Escritorio Linux X11 integrado",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
                if (trackpadMode && connected) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val px = (cursorX / fbW.toFloat()) * size.width
                        val py = (cursorY / fbH.toFloat()) * size.height
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = 9f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = BkCyan,
                            radius = 6f,
                            center = Offset(px, py),
                            style = Stroke(width = 2.5f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2f,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            if (!connected) {
                Surface(
                    color = Color(0xCC071318),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BkAmber.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Sesión VNC interrumpida",
                            color = c.tx,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onReconnect,
                                colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                                modifier = Modifier.testTag("vnc_reconnect_btn")
                            ) {
                                Text("Reconectar")
                            }
                            OutlinedButton(onClick = onDisconnect) {
                                Text("Volver")
                            }
                        }
                    }
                }
            }
        }

        // Expandable F1–F12 key strip
        AnimatedVisibility(visible = showFKeys && (!isFullscreen || controlsVisible)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (1..12).forEach { n ->
                    OutlinedButton(
                        onClick = { client.sendKeyTap(RfbVncClient.fKeySym(n)) }
                    ) { Text("F$n", fontFamily = JetBrainsMonoFontFamily) }
                }
            }
        }

        // Expandable macros strip + trackpad sensitivity controls + multi-session switcher
        AnimatedVisibility(visible = showMacrosBar && (!isFullscreen || controlsVisible)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    macros.forEach { macro ->
                        OutlinedButton(
                            onClick = {
                                if (macro.modifiers.isEmpty()) client.sendKeyTap(macro.keySym)
                                else client.sendKeyCombo(macro.modifiers, macro.keySym)
                            }
                        ) { Text(macro.label, fontFamily = JetBrainsMonoFontFamily) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Sensibilidad ${"%.1f".format(trackpadSensitivity)}x",
                        color = c.tx2,
                        style = MaterialTheme.typography.labelSmall
                    )
                    androidx.compose.material3.Slider(
                        value = trackpadSensitivity,
                        onValueChange = { v ->
                            trackpadSensitivity = v
                            LauncherProStore.saveVncSensitivity(ctx, v)
                        },
                        valueRange = 0.5f..2.5f,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (sessionSlots.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sessionSlots.forEach { slot ->
                            FilterChip(
                                selected = slot.id == activeSlotId,
                                onClick = { onSwitchSlot(slot.id) },
                                label = { Text("${slot.label} (${if (slot.connected) "ON" else "OFF"})") }
                            )
                        }
                    }
                }
            }
        }

        // Expandable text & bidirectional clipboard bar
        AnimatedVisibility(visible = showTextBar && (!isFullscreen || controlsVisible)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = typeText,
                        onValueChange = { typeText = it },
                        placeholder = { Text("Escribir texto o comandos a X11...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("vnc_text_input")
                    )
                    Button(
                        onClick = {
                            if (typeText.isNotEmpty()) {
                                client.sendText(typeText)
                                typeText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BkCyan, contentColor = BkInk)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar texto", modifier = Modifier.size(18.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotEmpty()) {
                                client.sendClientCutText(clip)
                                client.sendText(clip)
                                onToast("Portapapeles enviado a X11", "ok")
                            } else {
                                onToast("Portapapeles de Android vacío", "warn")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pegar→X11")
                    }
                    OutlinedButton(
                        onClick = {
                            if (lastRemoteClip.isNotEmpty()) {
                                clipboard.setText(AnnotatedString(lastRemoteClip))
                                onToast("Texto X11 copiado a Android", "ok")
                            } else {
                                onToast("Sin texto reciente desde X11", "warn")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("X11→Copiar")
                    }
                }
            }
        }

        // Main virtual control bar (always scrollable horizontally for phones)
        AnimatedVisibility(visible = !isFullscreen || controlsVisible) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .then(if (fillEdgeToEdge) Modifier.navigationBarsPadding().displayCutoutPadding() else Modifier)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = autoFitScreen,
                onClick = onToggleAutoFit,
                label = { Text(if (autoFitScreen) "Auto" else "Fija") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.AspectRatio,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("vnc_autofit_toggle")
            )
            FilterChip(
                selected = trackpadMode,
                onClick = {
                    trackpadMode = !trackpadMode
                    if (trackpadMode) pinchMode = false
                },
                label = { Text(if (trackpadMode) "Trackpad" else "Táctil") },
                leadingIcon = {
                    Icon(
                        if (trackpadMode) Icons.Rounded.Mouse else Icons.Rounded.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("vnc_mode_toggle")
            )
            FilterChip(
                selected = pinchMode,
                onClick = { pinchMode = !pinchMode },
                label = { Text("Zoom ${"%.1f".format(zoom)}x") }
            )
            FilterChip(
                selected = showTextBar,
                onClick = { showTextBar = !showTextBar },
                label = { Text("Teclado") },
                leadingIcon = {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            )
            FilterChip(
                selected = rightClickMode,
                onClick = { rightClickMode = !rightClickMode },
                label = { Text("Click Der.") }
            )
            OutlinedButton(onClick = { client.sendMouseWheel(true, cursorX.toInt(), cursorY.toInt()) }) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Rueda arriba", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = { client.sendMouseWheel(false, cursorX.toInt(), cursorY.toInt()) }) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Rueda abajo", modifier = Modifier.size(16.dp))
            }
            FilterChip(
                selected = ctrlHeld,
                onClick = {
                    ctrlHeld = !ctrlHeld
                    client.sendKeyEvent(ctrlHeld, RfbVncClient.KEY_CTRL_L)
                },
                label = { Text("Ctrl") }
            )
            FilterChip(
                selected = altHeld,
                onClick = {
                    altHeld = !altHeld
                    client.sendKeyEvent(altHeld, RfbVncClient.KEY_ALT_L)
                },
                label = { Text("Alt") }
            )
            FilterChip(
                selected = shiftHeld,
                onClick = {
                    shiftHeld = !shiftHeld
                    client.sendKeyEvent(shiftHeld, RfbVncClient.KEY_SHIFT_L)
                },
                label = { Text("Shift") }
            )
            FilterChip(
                selected = superHeld,
                onClick = {
                    superHeld = !superHeld
                    client.sendKeyEvent(superHeld, RfbVncClient.KEY_SUPER_L)
                },
                label = { Text("Win") }
            )
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_ESCAPE) }) { Text("Esc") }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_TAB) }) { Text("Tab") }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_RETURN) }) { Text("Enter") }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_BACKSPACE) }) {
                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Retroceso", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_LEFT) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Flecha izquierda", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_UP) }) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Flecha arriba", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_DOWN) }) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Flecha abajo", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = { client.sendKeyTap(RfbVncClient.KEY_RIGHT) }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Flecha derecha", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = { client.sendKeyCombo(listOf(RfbVncClient.KEY_CTRL_L), 'c'.code) }) { Text("Ctrl+C") }
            OutlinedButton(onClick = { client.sendKeyCombo(listOf(RfbVncClient.KEY_CTRL_L), 'v'.code) }) { Text("Ctrl+V") }
            OutlinedButton(onClick = { client.sendKeyCombo(listOf(RfbVncClient.KEY_ALT_L), RfbVncClient.fKeySym(4)) }) { Text("Alt+F4") }
            OutlinedButton(onClick = { client.sendKeyCombo(listOf(RfbVncClient.KEY_CTRL_L, RfbVncClient.KEY_ALT_L), 't'.code) }) { Text("Terminal") }
            FilterChip(
                selected = showMacrosBar,
                onClick = { showMacrosBar = !showMacrosBar },
                label = { Text("Macros") },
                modifier = Modifier.testTag("vnc_macros_toggle")
            )
            FilterChip(
                selected = showFKeys,
                onClick = { showFKeys = !showFKeys },
                label = { Text("F1–F12") }
            )
        }
        }
    }

    // Minimal floating handle to bring controls back in unobstructed fullscreen mode
    if (isFullscreen && !controlsVisible) {
        Surface(
            color = Color(0x99071318),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, BkCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(8.dp)
        ) {
            IconButton(
                onClick = { controlsVisible = true },
                modifier = Modifier.testTag("vnc_show_controls_btn")
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Mostrar controles del escritorio",
                    tint = BkCyan,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
    }
}
