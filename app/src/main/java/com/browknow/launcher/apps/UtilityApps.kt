package com.browknow.launcher.apps

import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.platform.PublicMediaStore
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.delay
import kotlin.math.sqrt

@Composable
fun CalcApp(
    state: LauncherUiState,
    onAddHistory: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    fun evaluate(input: String): String {
        val clean = input.replace("×", "*").replace("÷", "/").replace("π", Math.PI.toString())
        val tokens = Regex("([0-9.]+|[+\\-*/%])").findAll(clean).map { it.value }.toList()
        if (tokens.isEmpty()) return "0"
        return runCatching {
            var acc = tokens[0].toDouble()
            var i = 1
            while (i + 1 < tokens.size) {
                val op = tokens[i]
                val v = tokens[i + 1].toDouble()
                acc = when (op) {
                    "+" -> acc + v
                    "-" -> acc - v
                    "*" -> acc * v
                    "%" -> acc * (v / 100.0)
                    "/" -> if (v == 0.0) Double.NaN else acc / v
                    else -> acc
                }
                i += 2
            }
            if (acc.isNaN() || acc.isInfinite()) "Error"
            else if (acc % 1.0 == 0.0) acc.toLong().toString()
            else "%.6f".format(acc).trimEnd('0').trimEnd('.')
        }.getOrDefault("Error")
    }

    val rows = listOf(
        listOf("√", "x²", "%", "π"),
        listOf("C", "⌫", "÷", "×"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", ".", "00", "=")
    )

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp).fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text(expr.ifEmpty { "0" }, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
                Text(result, color = c.tx, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            }
        }
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+", "=", "C", "⌫", "√", "x²", "%", "π")
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (key == "=") c.accent else if (isOp) c.s3 else c.s1,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                when (key) {
                                    "C" -> { expr = ""; result = "0" }
                                    "⌫" -> expr = expr.dropLast(1)
                                    "√" -> {
                                        val v = evaluate(expr).toDoubleOrNull() ?: 0.0
                                        val out = if (v < 0) "Error" else "%.6f".format(sqrt(v)).trimEnd('0').trimEnd('.')
                                        if (expr.isNotBlank()) onAddHistory("√($expr) = $out")
                                        result = out; expr = out
                                    }
                                    "x²" -> {
                                        val v = evaluate(expr).toDoubleOrNull() ?: 0.0
                                        val sq = v * v
                                        val out = if (sq % 1.0 == 0.0) sq.toLong().toString() else "%.6f".format(sq).trimEnd('0').trimEnd('.')
                                        if (expr.isNotBlank()) onAddHistory("($expr)² = $out")
                                        result = out; expr = out
                                    }
                                    "=" -> {
                                        val out = evaluate(expr)
                                        if (expr.isNotBlank()) onAddHistory("$expr = $out")
                                        result = out; expr = out
                                    }
                                    else -> {
                                        expr += key
                                        result = evaluate(expr)
                                    }
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(key, color = if (key == "=") Color.Black else c.tx, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Text("Historial (toca para reutilizar)", color = c.tx3, style = MaterialTheme.typography.labelSmall)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.calcHistory) { entry ->
                Text(
                    entry,
                    color = c.tx2,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.clickable {
                        val rhs = entry.substringAfterLast('=').trim()
                        expr = rhs; result = rhs
                    }
                )
            }
        }
    }
}

@Composable
fun NotesApp(
    state: LauncherUiState,
    onSave: (String?, String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var editorOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var exportStatus by remember { mutableStateOf("") }

    if (editorOpen) {
        val words = body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        Column(modifier = Modifier.fillMaxSize().padding(14.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Contenido ($words palabras · ${body.length} chars)") }, modifier = Modifier.weight(1f).fillMaxWidth())
            if (exportStatus.isNotEmpty()) {
                Text(exportStatus, color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = {
                    val res = PublicMediaStore.saveDocument(ctx, "${title.ifBlank { "nota" }}.md", "# $title\n\n$body\n", "text/markdown")
                    exportStatus = if (res.ok) "Exportada: ${res.displayPath}" else (res.error ?: "Error")
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Documents", maxLines = 1, softWrap = false)
                }
                OutlinedButton(onClick = {
                    PublicMediaStore.shareText(ctx, title.ifBlank { "Nota BrowKnow" }, body)
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Compartir", maxLines = 1, softWrap = false)
                }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { editorOpen = false; exportStatus = "" }) { Text("Volver", maxLines = 1, softWrap = false) }
                Button(onClick = {
                    onSave(editingId, title, body)
                    editorOpen = false; exportStatus = ""
                }) { Text("Guardar", maxLines = 1, softWrap = false) }
            }
        }
    } else {
        val filtered = remember(state.notes, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) state.notes else state.notes.filter { it.title.lowercase().contains(q) || it.body.lowercase().contains(q) }
        }
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Buscar notas...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Button(
                    onClick = { editingId = null; title = ""; body = ""; exportStatus = ""; editorOpen = true },
                    modifier = Modifier.fillMaxWidth().testTag("notes_new_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nueva nota")
                }
            }
            items(filtered, key = { it.id }) { n ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.s1,
                    border = BorderStroke(1.dp, c.line),
                    modifier = Modifier.fillMaxWidth().clickable {
                        editingId = n.id; title = n.title; body = n.body; exportStatus = ""; editorOpen = true
                    }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(n.title, color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(n.body, color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text(n.updatedAt, color = c.tx3, style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { onDelete(n.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar nota", tint = c.tx3)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessagesApp(
    state: LauncherUiState,
    onMarkRead: (String) -> Unit,
    onSend: (String, String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Teléfono y Mensajería", color = c.tx, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Número de teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Mensaje SMS") }, modifier = Modifier.fillMaxWidth())
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.trim()}")).apply {
                                    putExtra("sms_body", body)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                ctx.startActivity(intent)
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SMS", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                ctx.startActivity(intent)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Llamar", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        if (state.realNotifications.isNotEmpty()) {
            Text("Notificaciones reales (${state.realNotifications.size})", color = BkAndroid, style = MaterialTheme.typography.titleSmall)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.realNotifications, key = { it.key }) { rn ->
                    Surface(shape = RoundedCornerShape(14.dp), color = c.s1, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${rn.title} · ${rn.timeLabel}", color = c.tx, style = MaterialTheme.typography.titleSmall)
                            Text(rn.text, color = c.tx2, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

private data class BrowserTabItem(val id: Int, var title: String, var url: String)

@Composable
fun BrowserApp(state: LauncherUiState, onSelectPage: (Int) -> Unit) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val tabs = remember {
        mutableStateListOf(
            BrowserTabItem(1, "Debian", "https://www.debian.org"),
            BrowserTabItem(2, "LXC", "https://images.linuxcontainers.org")
        )
    }
    var activeTabId by remember { mutableIntStateOf(1) }
    var nextTabId by remember { mutableIntStateOf(3) }
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlInput by remember(activeTabId) { mutableStateOf(activeTab.url) }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun normalizeUrl(raw: String): String {
        val t = raw.trim()
        return when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(" ") || !t.contains(".") -> "https://duckduckgo.com/?q=${Uri.encode(t)}"
            else -> "https://$t"
        }
    }

    fun loadNormalized(raw: String) {
        val target = normalizeUrl(raw)
        urlInput = target
        activeTab.url = target
        webViewRef?.loadUrl(target)
    }

    LaunchedEffect(activeTabId) {
        webViewRef?.loadUrl(activeTab.url)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Multi-tab strip
        Row(
            modifier = Modifier.fillMaxWidth().background(c.s1).padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                tabs.forEach { t ->
                    val sel = t.id == activeTabId
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) BkCyan.copy(alpha = 0.2f) else c.s2,
                        modifier = Modifier.clickable { activeTabId = t.id }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(t.title, color = if (sel) BkCyan else c.tx2, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            if (tabs.size > 1) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar pestaña", tint = c.tx3, modifier = Modifier.size(14.dp).clickable {
                                    tabs.remove(t)
                                    if (activeTabId == t.id) activeTabId = tabs.first().id
                                })
                            }
                        }
                    }
                }
            }
            IconButton(onClick = {
                val id = nextTabId++
                tabs.add(BrowserTabItem(id, "Nueva", "https://duckduckgo.com"))
                activeTabId = id
            }) { Icon(Icons.Rounded.Add, contentDescription = "Nueva pestaña", tint = BkAndroid) }
        }

        // Address bar + nav controls
        Column(modifier = Modifier.fillMaxWidth().background(c.s1)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    placeholder = { Text("URL o buscar...") },
                    textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = c.tx),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { loadNormalized(urlInput) }),
                    trailingIcon = {
                        IconButton(onClick = { loadNormalized(urlInput) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Cargar", tint = c.accent)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás", tint = c.tx2)
                }
                IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Adelante", tint = c.tx2)
                }
                IconButton(onClick = { loadNormalized(urlInput) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Recargar página", tint = c.accent)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizeUrl(urlInput))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Abrir en navegador externo", tint = c.tx2)
                }
            }
        }
        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, color = BkCyan, modifier = Modifier.fillMaxWidth())
        }
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) {
                                val idx = tabs.indexOfFirst { it.id == activeTabId }
                                if (idx >= 0) tabs[idx] = tabs[idx].copy(title = title.take(12))
                            }
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) {
                                urlInput = url
                                val idx = tabs.indexOfFirst { it.id == activeTabId }
                                if (idx >= 0) tabs[idx] = tabs[idx].copy(url = url)
                            }
                        }
                    }
                    loadUrl(activeTab.url)
                    webViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize().weight(1f)
        )
    }
}

@Composable
fun ClockApp(
    state: LauncherUiState,
    onToggleStopwatch: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    var tab by remember { mutableIntStateOf(0) } // 0 Reloj+Crono, 1 Temporizador
    var timerSec by remember { mutableLongStateOf(300L) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0L) {
            delay(1000L)
            timerSec--
            if (timerSec <= 0L) timerRunning = false
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Reloj / Cronómetro", maxLines = 1, softWrap = false) })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Temporizador", maxLines = 1, softWrap = false) })
            }
        }
        if (tab == 0) {
            val sec = (state.stopwatchMs / 1000L)
            val min = sec / 60L
            val ds = (state.stopwatchMs % 1000L) / 100L
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.clockTime, color = c.tx, style = MaterialTheme.typography.displayLarge)
                    Text(state.clockDate, color = c.tx2, style = MaterialTheme.typography.titleMedium)
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                    Column(modifier = Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Cronómetro", color = c.tx3, style = MaterialTheme.typography.labelMedium)
                        Text("%02d:%02d.%d".format(min, sec % 60L, ds), color = c.accent, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.displayMedium)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = onToggleStopwatch, colors = ButtonDefaults.buttonColors(containerColor = if (state.stopwatchRunning) BkDebian else BkAndroid)) {
                                Text(if (state.stopwatchRunning) "Pausar" else "Iniciar", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = onLap, enabled = state.stopwatchRunning) { Text("Vuelta", maxLines = 1, softWrap = false) }
                            OutlinedButton(onClick = onReset) { Text("Cero", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
            itemsIndexed(state.stopwatchLaps) { idx, lapMs ->
                val s = lapMs / 1000L
                Text("Vuelta #${state.stopwatchLaps.size - idx} · %02d:%02d.%d".format(s / 60, s % 60, (lapMs % 1000) / 100), color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            val hh = timerSec / 3600L
            val mm = (timerSec % 3600L) / 60L
            val ss = timerSec % 60L
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                    Column(modifier = Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Temporizador", color = c.tx3, style = MaterialTheme.typography.labelMedium)
                        Text("%02d:%02d:%02d".format(hh, mm, ss), color = if (timerSec == 0L) BkAmber else c.accent, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.displayMedium)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("1m" to 60L, "5m" to 300L, "10m" to 600L, "30m" to 1800L).forEach { (lbl, s) ->
                                OutlinedButton(onClick = { timerRunning = false; timerSec = s }) { Text(lbl, maxLines = 1, softWrap = false) }
                            }
                        }
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { if (timerSec > 0) timerRunning = !timerRunning }) {
                                Text(if (timerRunning) "Pausar" else "Iniciar", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = { timerRunning = false; timerSec = 0L }) { Text("Cero", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }
    }
}
