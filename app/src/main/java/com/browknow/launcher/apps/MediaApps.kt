package com.browknow.launcher.apps

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Size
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.DeviceMediaEntry
import com.browknow.launcher.platform.PublicMediaStore
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.delay

@Composable
fun CameraApp(onCapture: (Int) -> Unit) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var pendingPhoto by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    var pendingVideo by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var lastMime by remember { mutableStateOf("image/jpeg") }
    var lastSavedPath by remember { mutableStateOf<String?>(null) }
    var lastPreview by remember { mutableStateOf<ImageBitmap?>(null) }

    val fullPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val p = pendingPhoto
        if (ok && p != null) {
            lastUri = p.first
            lastMime = "image/jpeg"
            lastSavedPath = p.second
            lastPreview = loadSafeThumb(ctx, p.first, isVideo = false, maxSize = 900)
            onCapture(0)
        } else if (p != null) {
            PublicMediaStore.deleteMediaUri(ctx, p.first)
        }
        pendingPhoto = null
    }

    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok ->
        val v = pendingVideo
        if (ok && v != null) {
            lastUri = v.first
            lastMime = "video/mp4"
            lastSavedPath = v.second
            lastPreview = loadSafeThumb(ctx, v.first, isVideo = true, maxSize = 900)
        } else if (v != null) {
            PublicMediaStore.deleteMediaUri(ctx, v.first)
        }
        pendingVideo = null
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth().weight(1f), solid = true) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val bmp = lastPreview
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Última captura",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(56.dp))
                        Text("Cámara y Video real", color = c.tx, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Fotos → DCIM/BrowKnow\nVideos → Movies/BrowKnow\nCapturas → Pictures/Screenshots",
                            color = c.tx3,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                StatusPill(
                    if (lastMime.startsWith("video")) "VIDEO · MOVIES" else "MEDIASTORE PÚBLICO",
                    BkAndroid,
                    compact = true,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                )
            }
        }
        lastSavedPath?.let { path ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Guardado: $path",
                    color = BkCyan,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                lastUri?.let { uri ->
                    TextButton(onClick = { PublicMediaStore.openMediaUriWithSystem(ctx, uri, lastMime) }) {
                        Text("Abrir")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val (uri, path) = PublicMediaStore.createFullResPhotoUri(ctx)
                    if (uri != null) {
                        pendingPhoto = uri to path
                        fullPhotoLauncher.launch(uri)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                modifier = Modifier.weight(1f).height(50.dp).testTag("camera_shutter_button")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Foto HD", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    val (uri, path) = PublicMediaStore.createVideoCaptureUri(ctx)
                    if (uri != null) {
                        pendingVideo = uri to path
                        videoLauncher.launch(uri)
                    }
                },
                modifier = Modifier.weight(1f).height(50.dp).testTag("camera_video_button")
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = BkAmber)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Grabar video")
            }
        }
    }
}

@Composable
fun GalleryApp(state: LauncherUiState, onDelete: (String) -> Unit) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0 Fotos, 1 Capturas, 2 Videos
    var reloadKey by remember { mutableIntStateOf(0) }
    var viewing by remember { mutableStateOf<DeviceMediaEntry?>(null) }

    val entries = remember(filterTab, reloadKey) {
        when (filterTab) {
            0 -> PublicMediaStore.queryDeviceImages(ctx, limit = 80, onlyScreenshots = false)
            1 -> PublicMediaStore.queryDeviceImages(ctx, limit = 80, onlyScreenshots = true)
            else -> PublicMediaStore.queryDeviceVideos(ctx, limit = 60)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    PublicMediaStore.savePhoto(ctx, bmp, prefix = "IMP")
                    reloadKey++
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Fotos", "Capturas", "Videos").forEachIndexed { idx, label ->
                FilterChip(
                    selected = filterTab == idx,
                    onClick = { filterTab = idx },
                    label = { Text(label) }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { reloadKey++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Recargar galería", tint = c.tx2)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar copia en DCIM/BrowKnow")
                }
            }
            if (entries.isEmpty()) {
                item {
                    Text(
                        "No se encontraron elementos en MediaStore (concede acceso a Fotos/Videos o Todos los archivos).",
                        color = c.tx3,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                items(entries.chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { item ->
                            val thumb = remember(item.uri) { loadSafeThumb(ctx, item.uri, item.isVideo, 360) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.s1,
                                border = BorderStroke(1.dp, c.line),
                                modifier = Modifier.weight(1f).clickable { viewing = item }
                            ) {
                                Column {
                                    Box(modifier = Modifier.fillMaxWidth().height(120.dp).background(c.s2)) {
                                        if (thumb != null) {
                                            Image(
                                                bitmap = thumb,
                                                contentDescription = item.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = c.tx3,
                                                modifier = Modifier.align(Alignment.Center).size(30.dp)
                                            )
                                        }
                                        if (item.isVideo) {
                                            StatusPill(
                                                formatMediaSec((item.durationMs / 1000L).toInt()),
                                                BkAmber,
                                                compact = true,
                                                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 3.dp, bottom = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, color = c.tx, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(PublicMediaStore.formatSize(item.sizeBytes), color = c.tx3, style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = {
                                            PublicMediaStore.deleteMediaUri(ctx, item.uri)
                                            reloadKey++
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = c.tx3, modifier = Modifier.size(16.dp))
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

    viewing?.let { item ->
        val fullBmp = remember(item.uri) { loadSafeThumb(ctx, item.uri, item.isVideo, 1024) }
        AlertDialog(
            onDismissRequest = { viewing = null },
            containerColor = c.s1,
            title = { Text(item.name, color = c.tx, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (fullBmp != null) {
                        Image(
                            bitmap = fullBmp,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text("${item.relativePath} · ${PublicMediaStore.formatSize(item.sizeBytes)}", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { PublicMediaStore.openMediaUriWithSystem(ctx, item.uri, item.mimeType, item.name) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Abrir")
                        }
                        OutlinedButton(onClick = {
                            val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = item.mimeType
                                putExtra(android.content.Intent.EXTRA_STREAM, item.uri)
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { ctx.startActivity(android.content.Intent.createChooser(share, "Compartir")) }
                        }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Compartir")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { viewing = null }) { Text("Cerrar") } }
        )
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
    var reloadKey by remember { mutableIntStateOf(0) }
    val library = remember(reloadKey) { PublicMediaStore.queryDeviceAudio(ctx) }
    var currentIdx by remember { mutableIntStateOf(-1) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioTitle by remember { mutableStateOf("Elige una pista del teléfono") }
    var audioArtist by remember { mutableStateOf("Biblioteca MediaStore") }
    var playing by remember { mutableStateOf(false) }
    var durationMs by remember { mutableFloatStateOf(1f) }
    var posMs by remember { mutableFloatStateOf(0f) }
    val player = remember { MediaPlayer() }

    fun playUri(uri: Uri, title: String, artist: String, idx: Int = -1) {
        runCatching {
            player.reset()
            player.setDataSource(ctx, uri)
            player.prepare()
            audioUri = uri
            audioTitle = title
            audioArtist = artist
            currentIdx = idx
            durationMs = player.duration.coerceAtLeast(1).toFloat()
            posMs = 0f
            player.start()
            playing = true
        }
    }

    DisposableEffect(Unit) {
        player.setOnCompletionListener {
            if (library.isNotEmpty() && currentIdx >= 0) {
                val next = (currentIdx + 1) % library.size
                val t = library[next]
                playUri(t.uri, t.title, t.artist, next)
            } else {
                playing = false
            }
        }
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
            playUri(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Audio", "Archivo local", -1)
        }
    }

    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(68.dp).clip(RoundedCornerShape(18.dp)).background(c.s3), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(34.dp))
                    }
                    Text(audioTitle, color = c.tx, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(audioArtist, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    Slider(
                        value = posMs.coerceIn(0f, durationMs),
                        onValueChange = {
                            posMs = it
                            if (audioUri != null) runCatching { player.seekTo(it.toInt()) }
                        },
                        valueRange = 0f..durationMs
                    )
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(formatMediaSec((posMs / 1000f).toInt()), color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text(formatMediaSec((durationMs / 1000f).toInt()), color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = library.isNotEmpty(),
                            onClick = {
                                val prev = if (currentIdx <= 0) library.lastIndex else currentIdx - 1
                                val t = library[prev]
                                playUri(t.uri, t.title, t.artist, prev)
                            }
                        ) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = c.tx) }
                        Surface(
                            shape = CircleShape,
                            color = if (audioUri != null) c.accent else c.s3,
                            modifier = Modifier.size(52.dp).clickable(enabled = audioUri != null) {
                                runCatching {
                                    if (player.isPlaying) { player.pause(); playing = false }
                                    else { player.start(); playing = true }
                                }
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Reproducir o pausar", tint = Color.Black)
                            }
                        }
                        IconButton(
                            enabled = library.isNotEmpty(),
                            onClick = {
                                val next = (currentIdx + 1) % library.size
                                val t = library[next]
                                playUri(t.uri, t.title, t.artist, next)
                            }
                        ) { Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = c.tx) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir archivo")
                        }
                        OutlinedButton(onClick = { reloadKey++ }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar biblioteca")
                        }
                    }
                }
            }
        }
        if (library.isNotEmpty()) {
            item {
                Text("Música en el dispositivo (${library.size})", color = BkCyan, style = MaterialTheme.typography.titleSmall)
            }
            itemsIndexed(library) { idx, t ->
                val isCurrent = idx == currentIdx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrent) BkAndroid.copy(alpha = 0.16f) else c.s1,
                    border = BorderStroke(1.dp, if (isCurrent) BkAndroid else c.line),
                    modifier = Modifier.fillMaxWidth().clickable { playUri(t.uri, t.title, t.artist, idx) }
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (isCurrent) BkAndroid else c.tx3)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, color = c.tx, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t.artist, color = c.tx3, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        Text(formatMediaSec((t.durationMs / 1000L).toInt()), color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

private fun formatMediaSec(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

private fun loadSafeThumb(ctx: android.content.Context, uri: Uri, isVideo: Boolean, maxSize: Int): ImageBitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ctx.contentResolver.loadThumbnail(uri, Size(maxSize, maxSize), null).asImageBitmap()
    } else if (!isVideo) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
    } else null
}.getOrNull()
