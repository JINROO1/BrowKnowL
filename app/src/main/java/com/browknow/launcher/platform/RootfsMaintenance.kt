package com.browknow.launcher.platform

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class RootfsUsageSummary(
    val totalMb: Long,
    val aptCacheMb: Long,
    val logsMb: Long
)

/**
 * Real PRoot rootfs maintenance: disk usage stats, APT cache cleanup, and
 * compressed snapshot backup/restore using Java GZIP + PRoot tar.
 */
object RootfsMaintenance {

    fun calculateUsage(context: Context): RootfsUsageSummary {
        val rootfs = BrowKnowNative.rootfsDir(context)
        if (!rootfs.exists()) return RootfsUsageSummary(0, 0, 0)
        val total = dirSizeBytes(rootfs) / (1024L * 1024L)
        val cache = dirSizeBytes(File(rootfs, "var/cache/apt/archives")) / (1024L * 1024L)
        val logs = dirSizeBytes(File(rootfs, "var/log")) / (1024L * 1024L)
        return RootfsUsageSummary(total, cache, logs)
    }

    private fun dirSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var sum = 0L
        runCatching {
            dir.walkTopDown().maxDepth(6).forEach { f ->
                if (f.isFile) sum += f.length()
            }
        }
        return sum
    }

    suspend fun cleanAptCacheAndOrphans(
        context: Context,
        mirror: String,
        onLine: (String) -> Unit
    ): Pair<Int, String> = withContext(Dispatchers.IO) {
        AptPackageManager.runAptStreaming(
            context = context,
            mirror = mirror,
            actionCommand = "apt-get clean && apt-get autoclean -y && apt-get autoremove -y && rm -rf /tmp/xvnc.log /tmp/xstartup.log /tmp/pulse.log 2>/dev/null || true",
            onLine = onLine
        )
    }

    /**
     * Exports the installed Debian rootfs into a `.tar.gz` snapshot at the chosen SAF Uri.
     */
    suspend fun exportRootfsSnapshot(
        context: Context,
        destUri: Uri,
        onProgress: (String) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val rootfs = BrowKnowNative.rootfsDir(context)
        if (!AptPackageManager.isRootfsReady(context)) {
            return@withContext false to "No hay rootfs Linux instalado para respaldar."
        }
        val tempTar = File(context.cacheDir, "browknow_rootfs_snapshot.tar.gz")
        runCatching {
            if (tempTar.exists()) tempTar.delete()
            onProgress("Empaquetando rootfs en snapshot .tar.gz...")
            val tarCmd = "tar --exclude='./proc/*' --exclude='./sys/*' --exclude='./dev/*' --exclude='./tmp/*' -czf /tmp/bk_snapshot.tar.gz -C / ."
            val (code, out) = BrowKnowNative.execInDebianRootfs(context, tarCmd, timeoutMs = 300_000L)
            val rootfsSnapshot = File(rootfs, "tmp/bk_snapshot.tar.gz")
            if (code != 0 || !rootfsSnapshot.exists()) {
                return@withContext false to "Error creando snapshot ($code): ${out.takeLast(180)}"
            }
            onProgress("Copiando snapshot al destino seleccionado...")
            context.contentResolver.openOutputStream(destUri)?.use { os ->
                BufferedOutputStream(os, 65536).use { bos ->
                    BufferedInputStream(FileInputStream(rootfsSnapshot), 65536).use { bis ->
                        bis.copyTo(bos)
                    }
                }
            } ?: return@withContext false to "No se pudo abrir el archivo de destino."
            val sizeMb = rootfsSnapshot.length() / (1024L * 1024L)
            rootfsSnapshot.delete()
            true to "Snapshot exportado correctamente (${sizeMb} MB)."
        }.getOrElse { ex ->
            false to "Error exportando snapshot: ${ex.message}"
        }
    }

    /**
     * Verifies and restores a `.tar.gz` snapshot archive chosen via SAF into the PRoot rootfs.
     */
    suspend fun restoreRootfsSnapshot(
        context: Context,
        srcUri: Uri,
        onProgress: (String) -> Unit
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val rootfs = BrowKnowNative.rootfsDir(context).apply { mkdirs() }
        val tmpIn = File(context.cacheDir, "bk_restore_in.tar.gz")
        runCatching {
            onProgress("Copiando snapshot seleccionado...")
            context.contentResolver.openInputStream(srcUri)?.use { inp ->
                BufferedOutputStream(FileOutputStream(tmpIn), 65536).use { out ->
                    inp.copyTo(out)
                }
            } ?: return@withContext false to "No se pudo leer el snapshot seleccionado."
            if (tmpIn.length() < 1024L) {
                tmpIn.delete()
                return@withContext false to "El archivo parece vacío o inválido."
            }
            // Validate gzip header before restoring
            GZIPInputStream(BufferedInputStream(FileInputStream(tmpIn))).use { gz ->
                val testBuf = ByteArray(64)
                if (gz.read(testBuf) <= 0) {
                    return@withContext false to "El archivo no es un snapshot gzip válido."
                }
            }
            onProgress("Restaurando snapshot en el rootfs...")
            val (code, out) = if (AptPackageManager.isRootfsReady(context)) {
                val destInRootfs = File(rootfs, "tmp/bk_restore.tar.gz").apply { parentFile?.mkdirs() }
                tmpIn.copyTo(destInRootfs, overwrite = true)
                val res = BrowKnowNative.execInDebianRootfs(
                    context,
                    "tar -xzf /tmp/bk_restore.tar.gz -C / && rm -f /tmp/bk_restore.tar.gz",
                    timeoutMs = 300_000L
                )
                destInRootfs.delete()
                res
            } else {
                // Fallback to LinuxDistroManager extraction when starting from empty rootfs
                val (ok, msg) = LinuxDistroManager.extractLocalUri(context, srcUri) { st ->
                    onProgress(st.message)
                }
                (if (ok) 0 else 1) to msg
            }
            tmpIn.delete()
            if (code == 0) true to "Snapshot restaurado correctamente."
            else false to "Error restaurando snapshot ($code): ${out.takeLast(180)}"
        }.getOrElse { ex ->
            tmpIn.delete()
            false to "Error restaurando snapshot: ${ex.message}"
        }
    }

    /** Utility used by backup/tests to verify GZIP stream integrity. */
    fun compressTextToGzip(bytes: ByteArray): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(bytes) }
        return baos.toByteArray()
    }
}
