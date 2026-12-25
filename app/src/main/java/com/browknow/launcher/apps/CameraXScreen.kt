package com.browknow.launcher.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.PublicMediaStore
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CameraXScreen(onCapture: (Int) -> Unit) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var hasAudioPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        hasCameraPerm = res[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPerm = res[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    var isVideoMode by remember { mutableStateOf(false) }
    var useFrontLens by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var timerSec by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(4f) }

    var cameraError by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("Visor CameraX en vivo") }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var lastMime by remember { mutableStateOf("image/jpeg") }
    var lastThumb by remember { mutableStateOf<ImageBitmap?>(null) }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }

    // Fallback system camera launcher for devices without CameraX lens
    var pendingFallbackPhoto by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    val systemPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val p = pendingFallbackPhoto
        if (ok && p != null) {
            lastUri = p.first
            lastMime = "image/jpeg"
            statusText = "Foto guardada: ${p.second}"
            lastThumb = loadSmallThumb(ctx, p.first)
            onCapture(0)
        } else if (p != null) {
            PublicMediaStore.deleteMediaUri(ctx, p.first)
        }
        pendingFallbackPhoto = null
    }

    val previewView = remember {
        PreviewView(ctx).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(hasCameraPerm, useFrontLens, isVideoMode) {
        if (!hasCameraPerm) return@LaunchedEffect
        cameraError = null
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            runCatching {
                val provider = future.get()
                provider.unbindAll()

                val selector = if (useFrontLens && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    throw IllegalStateException("No se detectó cámara disponible en el dispositivo")
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imgCap = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.HD))
                    .build()
                val vidCap = VideoCapture.withOutput(recorder)

                val cam = if (isVideoMode) {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCap)
                } else {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                }
                boundCamera = cam
                imageCapture = imgCap
                videoCapture = vidCap
                maxZoom = (cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f).coerceAtLeast(1.5f)
                zoomRatio = 1f
                if (torchOn && cam.cameraInfo.hasFlashUnit()) {
                    cam.cameraControl.enableTorch(true)
                }
            }.onFailure { ex ->
                cameraError = ex.message ?: "Error al iniciar CameraX"
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                activeRecording?.stop()
                ProcessCameraProvider.getInstance(ctx).get().unbindAll()
            }
        }
    }

    fun takePhotoNow() {
        val ic = imageCapture ?: return
        val name = "IMG_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val relPath = "${Environment.DIRECTORY_DCIM}/BrowKnow"
        val opts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cv = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, relPath)
            }
            ImageCapture.OutputFileOptions.Builder(ctx.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv).build()
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "BrowKnow").apply { mkdirs() }
            ImageCapture.OutputFileOptions.Builder(File(dir, name)).build()
        }

        ic.takePicture(
            opts,
            ContextCompat.getMainExecutor(ctx),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val saved = outputFileResults.savedUri
                    lastUri = saved
                    lastMime = "image/jpeg"
                    lastThumb = saved?.let { loadSmallThumb(ctx, it) }
                    statusText = "Guardado en $relPath/$name"
                    onCapture(0)
                }

                override fun onError(exception: ImageCaptureException) {
                    statusText = "Error foto: ${exception.message}"
                }
            }
        )
    }

    @SuppressLint("MissingPermission")
    fun toggleVideoRecording() {
        val cur = activeRecording
        if (cur != null) {
            cur.stop()
            activeRecording = null
            isRecording = false
            return
        }
        val vc = videoCapture ?: return
        val name = "VID_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
        val relPath = "${Environment.DIRECTORY_MOVIES}/BrowKnow"
        val pending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cv = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, relPath)
            }
            val msOpts = MediaStoreOutputOptions.Builder(ctx.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                .setContentValues(cv)
                .build()
            vc.output.prepareRecording(ctx, msOpts)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "BrowKnow").apply { mkdirs() }
            vc.output.prepareRecording(ctx, FileOutputOptions.Builder(File(dir, name)).build())
        }
        val prepared = if (hasAudioPerm) pending.withAudioEnabled() else pending
        isRecording = true
        statusText = "Grabando video en $relPath..."
        activeRecording = prepared.start(ContextCompat.getMainExecutor(ctx)) { evt ->
            if (evt is VideoRecordEvent.Finalize) {
                isRecording = false
                activeRecording = null
                if (!evt.hasError()) {
                    lastUri = evt.outputResults.outputUri
                    lastMime = "video/mp4"
                    statusText = "Video guardado: $relPath/$name"
                } else {
                    statusText = "Error grabando video (${evt.error})"
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!hasCameraPerm) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(22.dp)).background(c.s1),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(48.dp))
                    Text("Permiso de cámara requerido", color = c.tx, style = MaterialTheme.typography.titleMedium)
                    Text("Concede acceso a cámara y micrófono para usar el visor en vivo.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = { permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) },
                        colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk)
                    ) {
                        Text("Conceder permisos")
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black)
            ) {
                if (cameraError == null) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("CameraX no disponible: $cameraError", color = BkAmber, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = {
                            val (uri, path) = PublicMediaStore.createFullResPhotoUri(ctx)
                            if (uri != null) {
                                pendingFallbackPhoto = uri to path
                                systemPhotoLauncher.launch(uri)
                            }
                        }) {
                            Text("Abrir cámara del sistema")
                        }
                    }
                }

                if (showGrid && cameraError == null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineCol = Color.White.copy(alpha = 0.28f)
                        drawLine(lineCol, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokeWidth = 1.5f)
                        drawLine(lineCol, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokeWidth = 1.5f)
                        drawLine(lineCol, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), strokeWidth = 1.5f)
                        drawLine(lineCol, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), strokeWidth = 1.5f)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp).align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (isRecording) "REC" else if (isVideoMode) "VIDEO" else "FOTO · DCIM",
                        color = if (isRecording) BkRed else BkAndroid,
                        compact = true
                    )
                    Row {
                        IconButton(onClick = {
                            torchOn = !torchOn
                            boundCamera?.cameraControl?.enableTorch(torchOn)
                        }) {
                            Icon(
                                if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Flash",
                                tint = if (torchOn) BkAmber else Color.White
                            )
                        }
                        IconButton(onClick = { showGrid = !showGrid }) {
                            Icon(
                                if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                contentDescription = "Cuadrícula",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = {
                            timerSec = when (timerSec) {
                                0 -> 3
                                3 -> 5
                                else -> 0
                            }
                        }) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = "Temporizador ${timerSec}s",
                                tint = if (timerSec > 0) BkCyan else Color.White
                            )
                        }
                        IconButton(onClick = { useFrontLens = !useFrontLens }) {
                            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Cambiar cámara", tint = Color.White)
                        }
                    }
                }

                if (countdown > 0) {
                    Text(
                        text = countdown.toString(),
                        color = Color.White,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                lastThumb?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = "Última foto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { lastUri?.let { PublicMediaStore.openMediaUriWithSystem(ctx, it, lastMime) } }
                    )
                }
            }
        }

        if (cameraError == null && hasCameraPerm) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${"%.1f".format(zoomRatio)}x", color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = zoomRatio,
                    onValueChange = {
                        zoomRatio = it
                        boundCamera?.cameraControl?.setZoomRatio(it)
                    },
                    valueRange = 1f..maxZoom.coerceAtLeast(1.5f),
                    modifier = Modifier.weight(1f)
                )
                if (timerSec > 0) StatusPill("${timerSec}s", BkCyan, compact = true)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                statusText,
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !isVideoMode,
                onClick = { if (!isRecording) isVideoMode = false },
                label = { Text("Foto") }
            )
            FilterChip(
                selected = isVideoMode,
                onClick = { if (!isRecording) isVideoMode = true },
                label = { Text("Video") }
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = CircleShape,
                color = if (isRecording) BkRed else if (isVideoMode) BkAmber else BkAndroid,
                modifier = Modifier
                    .size(56.dp)
                    .clickable(enabled = hasCameraPerm && cameraError == null && countdown == 0) {
                        if (isVideoMode) {
                            toggleVideoRecording()
                        } else if (timerSec > 0) {
                            scope.launch {
                                for (t in timerSec downTo 1) {
                                    countdown = t
                                    delay(1000L)
                                }
                                countdown = 0
                                takePhotoNow()
                            }
                        } else {
                            takePhotoNow()
                        }
                    }
                    .testTag("camera_shutter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else if (isVideoMode) Icons.Rounded.Videocam else Icons.Rounded.CameraAlt,
                        contentDescription = if (isVideoMode) "Grabar video" else "Capturar foto",
                        tint = BkInk
                    )
                }
            }
        }
    }
}

private fun loadSmallThumb(context: Context, uri: Uri): ImageBitmap? = runCatching {
    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
}.getOrNull()
