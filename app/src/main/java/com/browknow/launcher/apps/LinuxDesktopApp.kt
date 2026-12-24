package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.AptPackageManager
import com.browknow.launcher.platform.BrowKnowNative
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun LinuxDesktopApp(
    state: LauncherUiState,
    onOpenSession: () -> Unit,
    onToast: (String, String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { RfbVncClient() }

    val rootfs = remember { BrowKnowNative.rootfsDir(ctx) }
    val rootfsInstalled = state.realDevice?.rootfsInstalled == true || AptPackageManager.isRootfsReady(ctx)
    var x11Installed by remember(rootfsInstalled) {
        mutableStateOf(
            File(rootfs, "usr/bin/Xvnc").exists() ||
                File(rootfs, "usr/bin/tigervncserver").exists() ||
                File(rootfs, "usr/bin/vncserver").exists()
        )
    }

    var host by remember { mutableStateOf("127.0.0.1") }
    var portText by remember { mutableStateOf("5901") }
    var password by remember { mutableStateOf("") }
    var resolution by remember { mutableStateOf("1280x720") }
    var installBusy by remember { mutableStateOf(false) }
    var installLogs by remember { mutableStateOf<List<String>>(emptyList()) }
    var vncProcess by remember { mutableStateOf<Process?>(null) }
    var vncServerRunning by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("Listo para iniciar o conectar escritorio X11/VNC") }

    var frameBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var fbW by remember { mutableIntStateOf(1280) }
    var fbH by remember { mutableIntStateOf(720) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    var ctrlHeld by remember { mutableStateOf(false) }
    var altHeld by remember { mutableStateOf(false) }
    var rightClickMode by remember { mutableStateOf(false) }
    var typeText by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            client.disconnect()
            runCatching { vncProcess?.destroyForcibly() }
        }
    }

    fun connectVnc() {
        val port = portText.toIntOrNull() ?: 5901
        client.connect(
            scope = scope,
            host = host.trim().ifEmpty { "127.0.0.1" },
            port = port,
            password = password,
            onStatus = { msg ->
                statusMsg = msg
                connected = client.connected
            },
            onFrame = { bmp, w, h ->
                frameBitmap = bmp
                fbW = w
                fbH = h
                connected = true
            },
            onDisconnected = { reason ->
                connected = false
                statusMsg = reason
            }
        )
    }

    fun startLocalX11Server() {
        if (!rootfsInstalled) {
            onToast("Instala un rootfs Linux en Sesión primero.", "warn")
            return
        }
        scope.launch(Dispatchers.IO) {
            runCatching { vncProcess?.destroyForcibly() }
            val startCmd = buildString {
                append("mkdir -p /root/.vnc /tmp/.X11-unix && chmod 1777 /tmp/.X11-unix; ")
                append("cat <<'EOF' > /root/.vnc/xstartup\n#!/bin/sh\nexport DISPLAY=:1\ndbus-launch --exit-with-session fluxbox &\nxterm &\nwait\nEOF\n")
                append("chmod +x /root/.vnc/xstartup; ")
                append("pkill -f 'Xvnc :1' 2>/dev/null || true; ")
                append("Xvnc :1 -geometry $resolution -depth 24 -SecurityTypes None -AlwaysShared -localhost no >/tmp/xvnc.log 2>&1 & ")
                append("sleep 1; DISPLAY=:1 sh /root/.vnc/xstartup")
            }
            val args = BrowKnowNative.buildProotCommand(ctx, innerCommand = startCmd, fakeRoot = true)
            if (args == null) {
                withContext(Dispatchers.Main) {
                    statusMsg = "libproot.so no disponible"
                    onToast("libproot.so no disponible", "err")
                }
                return@launch
            }
            val pb = ProcessBuilder(args).redirectErrorStream(true)
            BrowKnowNative.buildProotEnv(ctx, pb.environment())
            pb.environment()["HOME"] = "/root"
            pb.environment()["DISPLAY"] = ":1"
            val proc = pb.start()
            vncProcess = proc
            withContext(Dispatchers.Main) {
                vncServerRunning = true
                host = "127.0.0.1"
                portText = "5901"
                statusMsg = "Iniciando Xvnc :1 ($resolution)..."
            }
            delay(1600L)
            withContext(Dispatchers.Main) {
                connectVnc()
            }
        }
    }

    fun stopLocalX11Server() {
        client.disconnect()
        connected = false
        vncServerRunning = false
        runCatching { vncProcess?.destroyForcibly() }
        vncProcess = null
        scope.launch(Dispatchers.IO) {
            BrowKnowNative.execInDebianRootfs(ctx, "pkill -f 'Xvnc :1' || true", timeoutMs = 3000L)
        }
        statusMsg = "Servidor X11 detenido"
    }

    fun installX11Suite() {
        if (installBusy || !rootfsInstalled) return
        installBusy = true
        installLogs = listOf("$ apt-get update && apt-get install -y tigervnc-standalone-server fluxbox xterm dbus-x11")
        scope.launch(Dispatchers.IO) {
            val (code, msg) = AptPackageManager.runAptStreaming(
                ctx,
                state.config.aptMirror,
                "apt-get update && apt-get install -y tigervnc-standalone-server fluxbox xterm dbus-x11"
            ) { line ->
                installLogs = (installLogs + line).takeLast(40)
            }
            val nowInstalled = File(rootfs, "usr/bin/Xvnc").exists() ||
                File(rootfs, "usr/bin/tigervncserver").exists() ||
                File(rootfs, "usr/bin/vncserver").exists()
            withContext(Dispatchers.Main) {
                installBusy = false
                x11Installed = nowInstalled
                onToast(if (code == 0) "Suite X11/Fluxbox instalada" else msg, if (code == 0) "ok" else "err")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (frameBitmap != null && connected) {
            // Active Live VNC Framebuffer Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val aspect = (fbW.toFloat() / fbH.toFloat().coerceAtLeast(1f)).coerceIn(0.4f, 3f)
                Image(
                    bitmap = frameBitmap!!,
                    contentDescription = "Escritorio Linux X11",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(rightClickMode, fbW, fbH) {
                            detectTapGestures(
                                onTap = { offset ->
                                    val vx = (offset.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (offset.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    val btn = if (rightClickMode) 4 else 1
                                    client.sendPointerEvent(btn, vx, vy)
                                    client.sendPointerEvent(0, vx, vy)
                                    if (rightClickMode) rightClickMode = false
                                }
                            )
                        }
                        .pointerInput(fbW, fbH) {
                            detectDragGestures(
                                onDrag = { change, _ ->
                                    val vx = (change.position.x / canvasSize.width.coerceAtLeast(1) * fbW).toInt()
                                    val vy = (change.position.y / canvasSize.height.coerceAtLeast(1) * fbH).toInt()
                                    client.sendPointerEvent(1, vx, vy)
                                },
                                onDragEnd = {
                                    client.sendPointerEvent(0, fbW / 2, fbH / 2)
                                }
                            )
                        }
                )
                StatusPill("X11 ${fbW}x${fbH}", BkAndroid, compact = true, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
            }

            // Virtual X11 Toolbar
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = rightClickMode, onClick = { rightClickMode = !rightClickMode }, label = { Text("Click Der.") })
                FilterChip(selected = ctrlHeld, onClick = {
                    ctrlHeld = !ctrlHeld
                    client.sendKeyEvent(ctrlHeld, 0xFFE3)
                }, label = { Text("Ctrl") })
                FilterChip(selected = altHeld, onClick = {
                    altHeld = !altHeld
                    client.sendKeyEvent(altHeld, 0xFFE9)
                }, label = { Text("Alt") })
                OutlinedButton(onClick = {
                    client.sendKeyEvent(true, 0xFF1B)
                    client.sendKeyEvent(false, 0xFF1B)
                }) { Text("Esc") }
                OutlinedButton(onClick = {
                    client.sendKeyEvent(true, 0xFF09)
                    client.sendKeyEvent(false, 0xFF09)
                }) { Text("Tab") }
                OutlinedButton(onClick = {
                    client.sendKeyEvent(true, 0xFF0D)
                    client.sendKeyEvent(false, 0xFF0D)
                }) { Text("Enter") }
                OutlinedButton(onClick = {
                    client.disconnect()
                    connected = false
                }) {
                    Icon(Icons.Rounded.LinkOff, contentDescription = "Desconectar", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salir VNC")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = typeText,
                    onValueChange = { typeText = it },
                    placeholder = { Text("Enviar texto a X11...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (typeText.isNotEmpty()) {
                        client.sendText(typeText)
                        typeText = ""
                    }
                }) { Text("Enviar") }
            }
        } else {
            // Setup & Connection Console
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = BkCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Escritorio Gráfico Linux (X11/VNC)", color = c.tx, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(statusMsg, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            StatusPill(if (x11Installed) "X11 LISTO" else "SIN X11", if (x11Installed) BkAndroid else BkAmber, compact = true)
                        }

                        if (!rootfsInstalled) {
                            Text("Para iniciar Fluxbox/xterm en local, primero instala Debian/Ubuntu en Sesión. También puedes conectar a un servidor VNC externo.", color = BkAmber, style = MaterialTheme.typography.bodySmall)
                            Button(onClick = onOpenSession, modifier = Modifier.fillMaxWidth()) { Text("Ir a Sesión Linux") }
                        } else if (!x11Installed) {
                            Text("Instala TigerVNC + Fluxbox + xterm dentro del rootfs proot con un toque:", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = ::installX11Suite,
                                enabled = !installBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                                modifier = Modifier.fillMaxWidth().testTag("desktop_install_x11")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (installBusy) "Instalando X11..." else "Instalar X11 + Fluxbox")
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("1024x600", "1280x720", "1600x900").forEach { res ->
                                    FilterChip(selected = resolution == res, onClick = { resolution = res }, label = { Text(res) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = ::startLocalX11Server,
                                    colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                                    modifier = Modifier.weight(1f).testTag("desktop_start_x11")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Iniciar Escritorio")
                                }
                                if (vncServerRunning) {
                                    OutlinedButton(onClick = ::stopLocalX11Server, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = BkRed)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Detener X11")
                                    }
                                }
                            }
                        }
                    }
                }

                if (installBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp), color = BkCyan)
                }

                if (installLogs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.ink.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, c.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp).heightIn(max = 120.dp).verticalScroll(rememberScrollState())) {
                            installLogs.takeLast(14).forEach { line ->
                                Text(line, color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Cliente RFB VNC directo", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(2f))
                            OutlinedTextField(value = portText, onValueChange = { portText = it }, label = { Text("Puerto") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Contraseña VNC (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = ::connectVnc, modifier = Modifier.fillMaxWidth().testTag("desktop_connect_vnc")) {
                            Text("Conectar VNC")
                        }
                    }
                }
            }
        }
    }
}
