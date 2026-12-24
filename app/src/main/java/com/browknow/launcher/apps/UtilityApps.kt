package com.browknow.launcher.apps

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

private fun realPhotosDir(context: android.content.Context): File =
    File(context.filesDir, "photos").apply { mkdirs() }

private fun saveRealPhotoBitmap(context: android.content.Context, bmp: Bitmap): File {
    val file = File(realPhotosDir(context), "bk_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, out) }
    return file
}

@Composable
fun CalcApp(
    state: LauncherUiState,
    onAddHistory: (String) -> Unit
) {
    val c = LocalBrowKnowColors.current
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    fun evaluate(input: String): String {
        val clean = input.replace("×", "*").replace("÷", "/")
        val tokens = Regex("([0-9.]+|[+\\-*/])").findAll(clean).map { it.value }.toList()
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
                    "/" -> if (v == 0.0) Double.NaN else acc / v
                    else -> acc
                }
                i += 2
            }
            if (acc.isNaN()) "Error" else if (acc % 1.0 == 0.0) acc.toLong().toString() else "%.4f".format(acc).trimEnd('0').trimEnd('.')
        }.getOrDefault("Error")
    }

    val rows = listOf(
        listOf("C", "⌫", "÷", "×"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", ".", "00", "=")
    )

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text(expr.ifEmpty { "0" }, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
                Text(result, color = c.tx, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            }
        }
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+", "=", "C", "⌫")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (key == "=") c.accent else if (isOp) c.s3 else c.s1,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable {
                                when (key) {
                                    "C" -> { expr = ""; result = "0" }
                                    "⌫" -> expr = expr.dropLast(1)
                                    "=" -> {
                                        val out = evaluate(expr)
                                        if (expr.isNotBlank()) onAddHistory("$expr = $out")
                                        result = out
                                        expr = out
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
        Text("Historial", color = c.tx3, style = MaterialTheme.typography.labelMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.calcHistory) { entry ->
                Text(entry, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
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
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var editorOpen by remember { mutableStateOf(false) }

    if (editorOpen) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Contenido") }, modifier = Modifier.weight(1f).fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editorOpen = false }, modifier = Modifier.weight(1f)) { Text("Volver") }
                Button(onClick = {
                    onSave(editingId, title, body)
                    editorOpen = false
                }, modifier = Modifier.weight(1f)) { Text("Guardar") }
            }
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Button(
                    onClick = { editingId = null; title = ""; body = ""; editorOpen = true },
                    modifier = Modifier.fillMaxWidth().testTag("notes_new_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nueva nota")
                }
            }
            items(state.notes, key = { it.id }) { n ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.s1,
                    border = BorderStroke(1.dp, c.line),
                    modifier = Modifier.fillMaxWidth().clickable {
                        editingId = n.id; title = n.title; body = n.body; editorOpen = true
                    }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, color = c.tx, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(n.body, color = c.tx2, style = MaterialTheme.typography.bodySmall, maxLines = 3)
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
fun CameraApp(onCapture: (Int) -> Unit) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var lastBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lastSavedPath by remember { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            val f = saveRealPhotoBitmap(ctx, bmp)
            lastBitmap = bmp
            lastSavedPath = f.absolutePath
            onCapture(0)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth().weight(1f), solid = true) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val bmp = lastBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Foto capturada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(56.dp))
                        Text("Cámara real del dispositivo", color = c.tx, style = MaterialTheme.typography.titleMedium)
                        Text("Captura fotos reales y las guarda en ${realPhotosDir(ctx).absolutePath}", color = c.tx3, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    }
                }
                StatusPill("CÁMARA REAL", BkAndroid, compact = true, modifier = Modifier.align(Alignment.TopStart).padding(12.dp))
            }
        }
        lastSavedPath?.let { path ->
            Text("Guardada: $path", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
        }
        Button(
            onClick = { cameraLauncher.launch(null) },
            colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("camera_shutter_button")
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tomar foto real", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun GalleryApp(state: LauncherUiState, onDelete: (String) -> Unit) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var files by remember { mutableStateOf(realPhotosDir(ctx).listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    saveRealPhotoBitmap(ctx, bmp)
                    files = realPhotosDir(ctx).listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
                }
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Importar foto real del dispositivo")
            }
        }
        if (files.isEmpty()) {
            item {
                Text("No hay fotos guardadas aún. Usa Cámara o Importar.", color = c.tx3, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        } else {
            items(files.chunked(2)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { file ->
                        val bmp = remember(file.absolutePath) { runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull() }
                        Surface(shape = RoundedCornerShape(18.dp), color = c.s1, border = BorderStroke(1.dp, c.line), modifier = Modifier.weight(1f)) {
                            Column {
                                if (bmp != null) {
                                    Image(bitmap = bmp, contentDescription = file.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp))
                                }
                                Row(modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(file.name, color = c.tx, style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        file.delete()
                                        files = realPhotosDir(ctx).listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar foto", tint = c.tx3, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MusicApp(
    state: LauncherUiState,
    onTogglePlay: () -> Unit,
    onSkip: (Int) -> Unit,
    onSeek: (Float) -> Unit,
    onSelectTrack: (Int) -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioName by remember { mutableStateOf("Ningún archivo cargado") }
    var playing by remember { mutableStateOf(false) }
    var durationMs by remember { mutableFloatStateOf(1f) }
    var posMs by remember { mutableFloatStateOf(0f) }
    val player = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            posMs = runCatching { player.currentPosition.toFloat() }.getOrDefault(posMs)
            playing = runCatching { player.isPlaying }.getOrDefault(false)
            delay(350L)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                player.reset()
                player.setDataSource(ctx, uri)
                player.prepare()
                audioUri = uri
                audioName = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio"
                durationMs = player.duration.coerceAtLeast(1).toFloat()
                posMs = 0f
                player.start()
                playing = true
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp)).background(c.s3), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(38.dp))
                    }
                    Text(audioName, color = c.tx, style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = posMs.coerceIn(0f, durationMs),
                        onValueChange = {
                            posMs = it
                            if (audioUri != null) runCatching { player.seekTo(it.toInt()) }
                        },
                        valueRange = 0f..durationMs
                    )
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(formatSec((posMs / 1000f).toInt()), color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text(formatSec((durationMs / 1000f).toInt()), color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (audioUri != null) c.accent else c.s3,
                        modifier = Modifier.size(56.dp).clickable(enabled = audioUri != null) {
                            runCatching {
                                if (player.isPlaying) {
                                    player.pause()
                                    playing = false
                                } else {
                                    player.start()
                                    playing = true
                                }
                            }
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Reproducir o pausar", tint = Color.Black)
                        }
                    }
                    Button(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir audio real (MediaPlayer)")
                    }
                }
            }
        }
    }
}

private fun formatSec(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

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
                Text("SMS / Mensajería real del dispositivo", color = c.tx, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Número de teléfono") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Mensaje") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${phone.trim()}")).apply {
                                putExtra("sms_body", body)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            ctx.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enviar con app SMS real")
                }
            }
        }
        if (state.realNotifications.isNotEmpty()) {
            Text("Notificaciones reales capturadas (${state.realNotifications.size})", color = BkAndroid, style = MaterialTheme.typography.titleSmall)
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

@Composable
fun BrowserApp(state: LauncherUiState, onSelectPage: (Int) -> Unit) {
    val c = LocalBrowKnowColors.current
    var urlInput by remember { mutableStateOf("https://www.debian.org") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun loadNormalized(raw: String) {
        val target = raw.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
        urlInput = target
        webViewRef?.loadUrl(target)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(c.s1).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás", tint = c.tx2)
            }
            IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Adelante", tint = c.tx2)
            }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = c.tx),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { loadNormalized(urlInput) }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { loadNormalized(urlInput) }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Cargar", tint = c.accent)
            }
        }
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) urlInput = url
                        }
                    }
                    loadUrl(urlInput)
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
    val sec = (state.stopwatchMs / 1000L)
    val min = sec / 60L
    val ds = (state.stopwatchMs % 1000L) / 100L
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onToggleStopwatch, colors = ButtonDefaults.buttonColors(containerColor = if (state.stopwatchRunning) BkDebian else BkAndroid)) {
                            Text(if (state.stopwatchRunning) "Pausar" else "Iniciar")
                        }
                        OutlinedButton(onClick = onLap, enabled = state.stopwatchRunning) { Text("Vuelta") }
                        OutlinedButton(onClick = onReset) { Text("Cero") }
                    }
                }
            }
        }
        itemsIndexed(state.stopwatchLaps) { idx, lapMs ->
            val s = lapMs / 1000L
            Text("Vuelta #${state.stopwatchLaps.size - idx} · %02d:%02d.%d".format(s / 60, s % 60, (lapMs % 1000) / 100), color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
        }
    }
}
