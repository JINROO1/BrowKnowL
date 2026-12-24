package com.browknow.launcher.platform

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class SavedMediaResult(
    val uri: Uri?,
    val displayPath: String,
    val ok: Boolean,
    val error: String? = null
)

@Immutable
data class DeviceMediaEntry(
    val id: Long,
    val uri: Uri,
    val name: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val isVideo: Boolean,
    val durationMs: Long = 0L
)

@Immutable
data class DeviceAudioEntry(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val relativePath: String
)

object PublicMediaStore {
    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    fun hasAllFilesAccess(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager() else true
    }.getOrDefault(false)

    fun preferredTerminalHome(context: Context): String = runCatching {
        val sdcard = Environment.getExternalStorageDirectory()
        if (sdcard.exists() && sdcard.canRead()) sdcard.absolutePath else context.filesDir.absolutePath
    }.getOrDefault(context.filesDir.absolutePath)

    /** Saves a captured camera photo directly into DCIM/BrowKnow (real public gallery folder). */
    fun savePhoto(context: Context, bmp: Bitmap, prefix: String = "IMG"): SavedMediaResult {
        val name = "${prefix}_${timestamp()}.jpg"
        return saveImageToMediaStore(
            context = context,
            bmp = bmp,
            fileName = name,
            mimeType = "image/jpeg",
            format = Bitmap.CompressFormat.JPEG,
            quality = 94,
            relativeDir = "${Environment.DIRECTORY_DCIM}/BrowKnow",
            legacyDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "BrowKnow")
        )
    }

    /** Saves a real screenshot directly into Pictures/Screenshots (standard Android location). */
    fun saveScreenshot(context: Context, bmp: Bitmap): SavedMediaResult {
        val name = "Screenshot_${timestamp()}_BrowKnow.png"
        return saveImageToMediaStore(
            context = context,
            bmp = bmp,
            fileName = name,
            mimeType = "image/png",
            format = Bitmap.CompressFormat.PNG,
            quality = 100,
            relativeDir = "${Environment.DIRECTORY_PICTURES}/Screenshots",
            legacyDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots")
        )
    }

    /** Copies a recorded video Uri into Movies/BrowKnow so it appears in the user's video gallery. */
    fun copyVideoToPublicMovies(context: Context, sourceUri: Uri): SavedMediaResult = runCatching {
        val name = "VID_${timestamp()}.mp4"
        val relDir = "${Environment.DIRECTORY_MOVIES}/BrowKnow"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, relDir)
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val destUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return SavedMediaResult(null, "", false, "MediaStore no pudo crear el video")
            resolver.openOutputStream(destUri)?.use { out ->
                resolver.openInputStream(sourceUri)?.use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(destUri, values, null, null)
            SavedMediaResult(destUri, "$relDir/$name", true)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "BrowKnow").apply { mkdirs() }
            val outFile = File(dir, name)
            context.contentResolver.openInputStream(sourceUri)?.use { inp ->
                FileOutputStream(outFile).use { out -> inp.copyTo(out) }
            }
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("video/mp4"), null)
            SavedMediaResult(Uri.fromFile(outFile), outFile.absolutePath, true)
        }
    }.getOrElse { ex ->
        SavedMediaResult(null, "", false, ex.message ?: "Error guardando video")
    }

    /** Creates a pending MediaStore Uri in Movies/BrowKnow for direct ACTION_VIDEO_CAPTURE recording. */
    fun createVideoCaptureUri(context: Context): Pair<Uri?, String> {
        val name = "VID_${timestamp()}.mp4"
        val relDir = "${Environment.DIRECTORY_MOVIES}/BrowKnow"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, relDir)
            }
            context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) to "$relDir/$name"
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "BrowKnow").apply { mkdirs() }
            val file = File(dir, name)
            fileUriFor(context, file) to file.absolutePath
        }
    }

    /** Creates a pending MediaStore Uri in DCIM/BrowKnow for full-resolution ACTION_IMAGE_CAPTURE photos. */
    fun createFullResPhotoUri(context: Context): Pair<Uri?, String> {
        val name = "IMG_${timestamp()}.jpg"
        val relDir = "${Environment.DIRECTORY_DCIM}/BrowKnow"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, relDir)
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) to "$relDir/$name"
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "BrowKnow").apply { mkdirs() }
            val file = File(dir, name)
            fileUriFor(context, file) to file.absolutePath
        }
    }

    /** Saves text/document exports (notes, reports, configs) into Documents/BrowKnow. */
    fun saveDocument(context: Context, fileName: String, content: String, mimeType: String = "text/plain"): SavedMediaResult = runCatching {
        val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "nota_${timestamp()}.txt" }
        val relDir = "${Environment.DIRECTORY_DOCUMENTS}/BrowKnow"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
                ?: return SavedMediaResult(null, "", false, "No se pudo crear archivo en Documents")
            resolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SavedMediaResult(uri, "$relDir/$safeName", true)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "BrowKnow").apply { mkdirs() }
            val file = File(dir, safeName)
            file.writeText(content, Charsets.UTF_8)
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
            SavedMediaResult(Uri.fromFile(file), file.absolutePath, true)
        }
    }.getOrElse { ex ->
        SavedMediaResult(null, "", false, ex.message ?: "Error guardando documento")
    }

    /** Saves downloads/ZIP modules into Download/BrowKnow. */
    fun saveDownloadBytes(context: Context, fileName: String, bytes: ByteArray, mimeType: String = "application/octet-stream"): SavedMediaResult = runCatching {
        val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val relDir = "${Environment.DIRECTORY_DOWNLOADS}/BrowKnow"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relDir)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return SavedMediaResult(null, "", false, "No se pudo crear archivo en Download")
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SavedMediaResult(uri, "$relDir/$safeName", true)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BrowKnow").apply { mkdirs() }
            val file = File(dir, safeName)
            file.writeBytes(bytes)
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
            SavedMediaResult(Uri.fromFile(file), file.absolutePath, true)
        }
    }.getOrElse { ex ->
        SavedMediaResult(null, "", false, ex.message ?: "Error guardando en Download")
    }

    /** Streams any file (e.g., APK backup) into Download/BrowKnow without holding huge buffers in RAM. */
    fun saveDownloadFromFile(context: Context, fileName: String, sourceFile: File, mimeType: String = "application/octet-stream"): SavedMediaResult = runCatching {
        val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val relDir = "${Environment.DIRECTORY_DOWNLOADS}/BrowKnow"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relDir)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return SavedMediaResult(null, "", false, "No se pudo crear archivo en Download")
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SavedMediaResult(uri, "$relDir/$safeName", true)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "BrowKnow").apply { mkdirs() }
            val dest = File(dir, safeName)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(mimeType), null)
            SavedMediaResult(Uri.fromFile(dest), dest.absolutePath, true)
        }
    }.getOrElse { ex ->
        SavedMediaResult(null, "", false, ex.message ?: "Error exportando archivo a Download")
    }

    private fun saveImageToMediaStore(
        context: Context,
        bmp: Bitmap,
        fileName: String,
        mimeType: String,
        format: Bitmap.CompressFormat,
        quality: Int,
        relativeDir: String,
        legacyDir: File
    ): SavedMediaResult = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, relativeDir)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return SavedMediaResult(null, "", false, "MediaStore no pudo crear la imagen")
            resolver.openOutputStream(uri)?.use { out ->
                if (!bmp.compress(format, quality, out)) {
                    throw IllegalStateException("Error codificando imagen")
                }
            } ?: throw IllegalStateException("No se pudo abrir flujo de salida")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            SavedMediaResult(uri, "$relativeDir/$fileName", true)
        } else {
            legacyDir.mkdirs()
            val file = File(legacyDir, fileName)
            FileOutputStream(file).use { out -> bmp.compress(format, quality, out) }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
            SavedMediaResult(Uri.fromFile(file), file.absolutePath, true)
        }
    }.getOrElse { ex ->
        SavedMediaResult(null, "", false, ex.message ?: "Error guardando imagen")
    }

    /** Queries real device photos + screenshots from MediaStore. */
    fun queryDeviceImages(context: Context, limit: Int = 80, onlyScreenshots: Boolean = false): List<DeviceMediaEntry> = runCatching {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_MODIFIED,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Images.Media.RELATIVE_PATH else MediaStore.Images.Media.DATA
        )
        val selection = if (onlyScreenshots) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            else "${MediaStore.Images.Media.DATA} LIKE ?"
        } else null
        val args = if (onlyScreenshots) arrayOf("%Screenshots%") else null
        val out = mutableListOf<DeviceMediaEntry>()
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
            val pathIdx = cursor.getColumnIndex(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Images.Media.RELATIVE_PATH else MediaStore.Images.Media.DATA
            )
            while (cursor.moveToNext() && out.size < limit) {
                val id = cursor.getLong(idIdx)
                out.add(
                    DeviceMediaEntry(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                        name = cursor.getString(nameIdx) ?: "imagen_$id",
                        relativePath = if (pathIdx >= 0) cursor.getString(pathIdx) ?: "" else "",
                        mimeType = cursor.getString(mimeIdx) ?: "image/*",
                        sizeBytes = cursor.getLong(sizeIdx),
                        dateModifiedSec = cursor.getLong(dateIdx),
                        isVideo = false
                    )
                )
            }
        }
        out
    }.getOrDefault(emptyList())

    /** Queries real device videos from MediaStore. */
    fun queryDeviceVideos(context: Context, limit: Int = 60): List<DeviceMediaEntry> = runCatching {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DURATION,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.RELATIVE_PATH else MediaStore.Video.Media.DATA
        )
        val out = mutableListOf<DeviceMediaEntry>()
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
            val durIdx = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val pathIdx = cursor.getColumnIndex(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.RELATIVE_PATH else MediaStore.Video.Media.DATA
            )
            while (cursor.moveToNext() && out.size < limit) {
                val id = cursor.getLong(idIdx)
                out.add(
                    DeviceMediaEntry(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        name = cursor.getString(nameIdx) ?: "video_$id",
                        relativePath = if (pathIdx >= 0) cursor.getString(pathIdx) ?: "" else "",
                        mimeType = cursor.getString(mimeIdx) ?: "video/*",
                        sizeBytes = cursor.getLong(sizeIdx),
                        dateModifiedSec = cursor.getLong(dateIdx),
                        isVideo = true,
                        durationMs = cursor.getLong(durIdx)
                    )
                )
            }
        }
        out
    }.getOrDefault(emptyList())

    /** Queries real device audio files from MediaStore. */
    fun queryDeviceAudio(context: Context, limit: Int = 100): List<DeviceAudioEntry> = runCatching {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA
        )
        val out = mutableListOf<DeviceAudioEntry>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durIdx = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val pathIdx = cursor.getColumnIndex(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA
            )
            while (cursor.moveToNext() && out.size < limit) {
                val id = cursor.getLong(idIdx)
                out.add(
                    DeviceAudioEntry(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                        title = cursor.getString(titleIdx) ?: "Pista $id",
                        artist = cursor.getString(artistIdx)?.takeIf { it != "<unknown>" } ?: "Artista desconocido",
                        durationMs = cursor.getLong(durIdx),
                        relativePath = if (pathIdx >= 0) cursor.getString(pathIdx) ?: "" else ""
                    )
                )
            }
        }
        out
    }.getOrDefault(emptyList())

    fun deleteMediaUri(context: Context, uri: Uri): Boolean = runCatching {
        context.contentResolver.delete(uri, null, null) > 0
    }.getOrDefault(false)

    fun scanFile(context: Context, file: File) {
        val mime = guessMimeType(file.name)
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext == "apk") return "application/vnd.android.package-archive"
        if (ext == "sh") return "text/x-shellscript"
        if (ext == "md" || ext == "conf" || ext == "log" || ext == "prop" || ext == "json" || ext == "xml" || ext == "kts" || ext == "kt" || ext == "py" || ext == "rs") {
            return "text/plain"
        }
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    fun fileUriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun openFileWithSystem(context: Context, file: File): Boolean = runCatching {
        val uri = fileUriFor(context, file)
        val mime = guessMimeType(file.name)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir ${file.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    fun shareFile(context: Context, file: File): Boolean = runCatching {
        val uri = fileUriFor(context, file)
        val mime = guessMimeType(file.name)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir ${file.name}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    fun shareText(context: Context, subject: String, text: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    fun openMediaUriWithSystem(context: Context, uri: Uri, mimeType: String, title: String = "Abrir"): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        bytes < 1024L * 1024L * 1024L -> "%.1f MB".format(bytes / (1024f * 1024f))
        else -> "%.2f GB".format(bytes / (1024f * 1024f * 1024f))
    }
}
