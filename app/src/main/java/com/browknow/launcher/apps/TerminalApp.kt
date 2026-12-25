package com.browknow.launcher.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browknow.launcher.bridge.TerminalEngine
import com.browknow.launcher.bridge.TerminalSessionMode
import com.browknow.launcher.bridge.shortTerminalPath
import com.browknow.launcher.platform.AnsiTerminalParser
import com.browknow.launcher.platform.BrowKnowNative
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LauncherProStore
import com.browknow.launcher.platform.TerminalAutocomplete
import com.browknow.launcher.platform.TerminalColorTheme
import com.browknow.launcher.platform.TerminalSnippet
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun TerminalApp(
    state: LauncherUiState,
    onSubmitSession: (String, String) -> Unit,
    onClearSession: (String) -> Unit,
    onNewSession: (TerminalSessionMode) -> Unit,
    onSelectSession: (String) -> Unit,
    onRenameSession: (String, String) -> Unit,
    onSetSessionMode: (String, TerminalSessionMode) -> Unit,
    onDuplicateSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onSetSessionCwd: (String, String) -> Unit,
    onStartPty: (String) -> Unit = {},
    onStopPty: (String) -> Unit = {},
    onSendPtyCtrl: (String, Char) -> Unit = { _, _ -> },
    onSendPtyRaw: (String, String) -> Unit = { _, _ -> }
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val session = state.activeTerminalSession
    var input by remember(session.id) { mutableStateOf("") }
    var histIdx by remember(session.id) { mutableIntStateOf(-1) }
    var showNewMenu by remember { mutableStateOf(false) }
    var showSessionMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var snippets by remember { mutableStateOf(LauncherExpansionStore.loadSnippets(ctx)) }
    var showAddSnippetDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var colorTheme by remember { mutableStateOf(LauncherProStore.loadTerminalTheme(ctx)) }
    var persistentHistory by remember { mutableStateOf(LauncherProStore.loadTerminalHistory(ctx)) }

    val exportLogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = session.lines.joinToString("\n") { AnsiTerminalParser.stripAnsi(it.text) }
                ctx.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(text.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    fun submitWithHistory(cmd: String) {
        if (cmd.trim().isNotEmpty()) {
            LauncherProStore.appendTerminalHistory(ctx, cmd)
            persistentHistory = LauncherProStore.loadTerminalHistory(ctx)
        }
        onSubmitSession(session.id, cmd)
    }

    val listState = rememberLazyListState()
    val rootfsPath = state.realDevice?.rootfsPath ?: ""
    val shortPath = shortTerminalPath(session.cwd, rootfsPath)
    val promptColor = when (session.mode) {
        TerminalSessionMode.ROOT -> BkDebian
        TerminalSessionMode.PROOT -> BkCyan
        TerminalSessionMode.ANDROID -> BkAndroid
        TerminalSessionMode.CHROOT -> BkAmber
    }

    val suggestions = remember(input, persistentHistory, snippets) {
        TerminalAutocomplete.suggest(input, persistentHistory + session.history, snippets, limit = 5)
    }

    val visibleLines = remember(session.lines, searchOpen, searchQuery) {
        if (!searchOpen || searchQuery.isBlank()) session.lines
        else {
            val q = searchQuery.trim().lowercase()
            session.lines.filter { AnsiTerminalParser.stripAnsi(it.text).lowercase().contains(q) }
        }
    }

    LaunchedEffect(session.id) {
        if (!session.ptyAlive && BrowKnowNative.isLoaded()) {
            onStartPty(session.id)
        }
        val pending = LauncherExpansionStore.consumePendingTerminalCmd()
        if (!pending.isNullOrBlank()) {
            submitWithHistory(pending)
        }
    }

    LaunchedEffect(session.id, visibleLines.size) {
        if (visibleLines.isNotEmpty() && !searchOpen) listState.animateScrollToItem(visibleLines.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(colorTheme.bgHex))
            .imePadding()
    ) {
        // Multi-session tab bar + PTY live toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.s1.copy(alpha = 0.96f))
                .padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.terminalSessions.forEach { s ->
                    val selected = s.id == session.id
                    val dotColor = when (s.mode) {
                        TerminalSessionMode.ROOT -> BkDebian
                        TerminalSessionMode.PROOT -> BkCyan
                        TerminalSessionMode.ANDROID -> BkAndroid
                        TerminalSessionMode.CHROOT -> BkAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) dotColor.copy(alpha = 0.2f) else c.s2,
                        border = BorderStroke(1.dp, if (selected) dotColor.copy(alpha = 0.65f) else Color.Transparent),
                        modifier = Modifier
                            .clickable { onSelectSession(s.id) }
                            .testTag("terminal_tab_${s.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = if (state.terminalSessions.size > 1) 4.dp else 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (s.ptyAlive) BkAndroid else if (s.running) BkAmber else dotColor)
                            )
                            Text(
                                text = s.title,
                                color = if (selected) Color.White else c.tx2,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.terminalSessions.size > 1) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar ${s.title}",
                                    tint = c.tx3,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onCloseSession(s.id) }
                                )
                            }
                        }
                    }
                }
            }

            if (BrowKnowNative.isLoaded()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (session.ptyAlive) BkAndroid.copy(alpha = 0.22f) else c.s2,
                    border = BorderStroke(1.dp, if (session.ptyAlive) BkAndroid else c.line),
                    modifier = Modifier
                        .clickable {
                            if (session.ptyAlive) onStopPty(session.id) else onStartPty(session.id)
                        }
                        .testTag("terminal_pty_toggle")
                ) {
                    Text(
                        text = if (session.ptyAlive) "PTY ON" else "PTY",
                        color = if (session.ptyAlive) BkAndroid else c.tx3,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showNewMenu = true },
                    modifier = Modifier.testTag("terminal_new_session")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nueva sesión", tint = BkAndroid)
                }
                DropdownMenu(expanded = showNewMenu, onDismissRequest = { showNewMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Android shell ($)") },
                        onClick = { showNewMenu = false; onNewSession(TerminalSessionMode.ANDROID) }
                    )
                    DropdownMenuItem(
                        text = { Text("Root su (#)") },
                        onClick = { showNewMenu = false; onNewSession(TerminalSessionMode.ROOT) }
                    )
                    DropdownMenuItem(
                        text = { Text("Linux proot (λ)") },
                        onClick = { showNewMenu = false; onNewSession(TerminalSessionMode.PROOT) }
                    )
                    DropdownMenuItem(
                        text = { Text("Linux chroot (#λ)") },
                        onClick = { showNewMenu = false; onNewSession(TerminalSessionMode.CHROOT) }
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showSessionMenu = true },
                    modifier = Modifier.testTag("terminal_session_menu")
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones de sesión", tint = c.tx2)
                }
                DropdownMenu(expanded = showSessionMenu, onDismissRequest = { showSessionMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(if (session.ptyAlive) "Detener PTY vivo" else "Iniciar PTY interactivo") },
                        onClick = {
                            showSessionMenu = false
                            if (session.ptyAlive) onStopPty(session.id) else onStartPty(session.id)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Renombrar sesión") },
                        onClick = {
                            showSessionMenu = false
                            renameText = session.title
                            showRenameDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicar sesión") },
                        onClick = { showSessionMenu = false; onDuplicateSession(session.id) }
                    )
                    DropdownMenuItem(
                        text = { Text("Ir a /sdcard (~)") },
                        onClick = {
                            showSessionMenu = false
                            onSetSessionCwd(session.id, Environment.getExternalStorageDirectory().absolutePath)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cambiar a Android (sh)") },
                        onClick = { showSessionMenu = false; onSetSessionMode(session.id, TerminalSessionMode.ANDROID) }
                    )
                    DropdownMenuItem(
                        text = { Text("Cambiar a Root (su)") },
                        onClick = { showSessionMenu = false; onSetSessionMode(session.id, TerminalSessionMode.ROOT) }
                    )
                    DropdownMenuItem(
                        text = { Text("Cambiar a Linux (proot)") },
                        onClick = { showSessionMenu = false; onSetSessionMode(session.id, TerminalSessionMode.PROOT) }
                    )
                    DropdownMenuItem(
                        text = { Text("Cambiar a Linux (chroot)") },
                        onClick = { showSessionMenu = false; onSetSessionMode(session.id, TerminalSessionMode.CHROOT) }
                    )
                    DropdownMenuItem(
                        text = { Text("Buscar en salida") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        onClick = { showSessionMenu = false; searchOpen = !searchOpen }
                    )
                    DropdownMenuItem(
                        text = { Text("Tema de color (${colorTheme.label})") },
                        leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                        onClick = { showSessionMenu = false; showThemeDialog = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Exportar log (.txt)") },
                        leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                        onClick = {
                            showSessionMenu = false
                            exportLogLauncher.launch("browknow_${session.title.replace(' ', '_')}.txt")
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Copiar salida") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = {
                            showSessionMenu = false
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = session.lines.joinToString("\n") { AnsiTerminalParser.stripAnsi(it.text) }
                            cm.setPrimaryClip(ClipData.newPlainText("terminal_output", text))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Limpiar pantalla") },
                        onClick = { showSessionMenu = false; onClearSession(session.id) }
                    )
                    DropdownMenuItem(
                        text = { Text("Cerrar sesión") },
                        onClick = { showSessionMenu = false; onCloseSession(session.id) }
                    )
                }
            }
        }

        if (searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(colorTheme.barBgHex))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar en la salida...", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("terminal_search_input")
                )
                Text(
                    "${visibleLines.size}",
                    color = Color(colorTheme.infoHex),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall
                )
                IconButton(onClick = { searchOpen = false; searchQuery = "" }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar búsqueda", tint = c.tx2)
                }
            }
        }

        // ANSI-colored selectable output buffer
        SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(visibleLines, key = { it.id }) { line ->
                    val defaultColor = when (line.kind) {
                        "prompt" -> promptColor
                        "info" -> Color(colorTheme.infoHex)
                        "ok" -> Color(colorTheme.okHex)
                        "warn" -> Color(colorTheme.warnHex)
                        "err" -> Color(colorTheme.errHex)
                        else -> Color(colorTheme.textHex)
                    }
                    val rendered = remember(line.text, defaultColor) {
                        AnsiTerminalParser.parseToAnnotatedString(line.text, defaultColor)
                    }
                    Text(
                        text = rendered,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (line.kind == "prompt") FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        // Live autocomplete suggestions from persistent history & snippets
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(colorTheme.barBgHex))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestions.forEach { sug ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(colorTheme.okHex).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color(colorTheme.okHex).copy(alpha = 0.45f)),
                        modifier = Modifier.clickable { input = sug }
                    ) {
                        Text(
                            text = sug,
                            color = Color(colorTheme.okHex),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Quick command chips + compact path badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = promptColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "${session.mode.badge}:$shortPath",
                    color = promptColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            snippets.forEach { sn ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = c.s2,
                    modifier = Modifier.clickable {
                        submitWithHistory(sn.command)
                        histIdx = -1
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 9.dp, end = if (sn.id.startsWith("custom_")) 4.dp else 9.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = sn.label,
                            color = BkCyan,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (sn.id.startsWith("custom_")) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Eliminar ${sn.label}",
                                tint = c.tx3,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable {
                                        val updated = snippets.filterNot { it.id == sn.id }
                                        snippets = updated
                                        LauncherExpansionStore.saveSnippets(ctx, updated)
                                    }
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = BkAndroid.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BkAndroid.copy(alpha = 0.4f)),
                modifier = Modifier
                    .clickable { showAddSnippetDialog = true }
                    .testTag("terminal_add_snippet_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Guardar snippet", tint = BkAndroid, modifier = Modifier.size(14.dp))
                    Text("Snippet", color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Extra keys bar with real PTY Ctrl+C, Ctrl+D, Ctrl+Z, ESC, TAB
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TermKey("Ctrl+C", tint = BkRed) { onSendPtyCtrl(session.id, 'C') }
            TermKey("Ctrl+D", tint = BkAmber) { onSendPtyCtrl(session.id, 'D') }
            TermKey("Ctrl+Z", tint = BkAmber) { onSendPtyCtrl(session.id, 'Z') }
            TermKey("ESC") { onSendPtyRaw(session.id, "\u001B") }
            TermKey("TAB") {
                if (session.ptyAlive) onSendPtyRaw(session.id, "\t")
                else input = TerminalEngine.autocomplete(input, state)
            }
            TermKey("↑") {
                if (session.ptyAlive && input.isEmpty()) {
                    onSendPtyRaw(session.id, "\u001B[A")
                } else if (session.history.isNotEmpty()) {
                    val next = if (histIdx < 0) session.history.lastIndex else (histIdx - 1).coerceAtLeast(0)
                    histIdx = next
                    input = session.history[next]
                }
            }
            TermKey("↓") {
                if (session.ptyAlive && input.isEmpty()) {
                    onSendPtyRaw(session.id, "\u001B[B")
                } else if (histIdx >= 0 && histIdx < session.history.lastIndex) {
                    histIdx++
                    input = session.history[histIdx]
                } else {
                    histIdx = -1
                    input = ""
                }
            }
            TermKey("Ctrl+L") { onSendPtyCtrl(session.id, 'L') }
            TermKey("bash", tint = BkCyan) { input = if (input.isEmpty()) "bash " else "bash $input" }
            TermKey("./", tint = BkAndroid) { input += "./" }
            TermKey(".sh", tint = BkAmber) { input += ".sh" }
            TermKey("/") { input += "/" }
            TermKey("~") { input += "~/" }
            TermKey("|") { input += " | " }
            TermKey("-") { input += "-" }
            TermKey("&&") { input += " && " }
        }

        // Compact single-line prompt input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.s1)
                .padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = promptColor.copy(alpha = 0.2f),
                modifier = Modifier.clickable { showSessionMenu = true }
            ) {
                Text(
                    text = session.mode.symbol,
                    color = promptColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (session.ptyAlive) "PTY ($shortPath)..." else "comando ($shortPath)...", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, color = Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (input.isNotEmpty() || session.ptyAlive) {
                        submitWithHistory(input)
                        input = ""
                        histIdx = -1
                    }
                }),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("terminal_input")
            )
            IconButton(
                onClick = {
                    if (input.isNotEmpty()) {
                        submitWithHistory(input)
                        input = ""
                        histIdx = -1
                    } else if (session.ptyAlive) {
                        onSendPtyRaw(session.id, "\n")
                    }
                },
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ejecutar orden", tint = promptColor)
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            modifier = Modifier.imePadding(),
            containerColor = c.s1,
            title = { Text("Renombrar sesión", color = c.tx) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    placeholder = { Text("Ej: server, build, logs") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameSession(session.id, renameText)
                    showRenameDialog = false
                }) { Text("Guardar", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    if (showAddSnippetDialog) {
        var labelDraft by remember { mutableStateOf("") }
        var cmdDraft by remember { mutableStateOf(input) }
        AlertDialog(
            onDismissRequest = { showAddSnippetDialog = false },
            modifier = Modifier.imePadding(),
            containerColor = c.s1,
            title = { Text("Nuevo snippet de terminal", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labelDraft,
                        onValueChange = { labelDraft = it },
                        singleLine = true,
                        label = { Text("Etiqueta") },
                        placeholder = { Text("Ej: Actualizar") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cmdDraft,
                        onValueChange = { cmdDraft = it },
                        singleLine = true,
                        label = { Text("Comando") },
                        placeholder = { Text("Ej: apt-get update && apt-get upgrade -y") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = cmdDraft.isNotBlank(),
                    onClick = {
                        val cmd = cmdDraft.trim()
                        val lbl = labelDraft.trim().ifBlank { cmd.take(14) }
                        val updated = snippets + TerminalSnippet("custom_${System.currentTimeMillis()}", lbl, cmd)
                        snippets = updated
                        LauncherExpansionStore.saveSnippets(ctx, updated)
                        showAddSnippetDialog = false
                    }
                ) { Text("Guardar", maxLines = 1, softWrap = false) }
            },
            dismissButton = { TextButton(onClick = { showAddSnippetDialog = false }) { Text("Cancelar", maxLines = 1, softWrap = false) } }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            modifier = Modifier.imePadding(),
            containerColor = c.s1,
            title = { Text("Tema de la terminal", color = c.tx) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TerminalColorTheme.entries.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(t.bgHex),
                            border = BorderStroke(
                                width = if (colorTheme == t) 2.dp else 1.dp,
                                color = if (colorTheme == t) Color(t.okHex) else c.line
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    colorTheme = t
                                    LauncherProStore.saveTerminalTheme(ctx, t)
                                    showThemeDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(t.label, color = Color(t.textHex), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                Text("$ ls -la", color = Color(t.okHex), fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Cerrar", maxLines = 1, softWrap = false) }
            }
        )
    }
}

@Composable
private fun TermKey(label: String, tint: Color = Color(0xFFEDF7F4), onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFF162730),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = tint,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}
