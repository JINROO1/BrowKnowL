package com.browknow.launcher.platform

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.system.Os
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.tukaani.xz.XZInputStream
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

private const val LXC_STREAMS_URL = "https://images.linuxcontainers.org/streams/v1/images.json"
private const val LXC_BASE_URL = "https://images.linuxcontainers.org/"
private const val META_FILE = ".browknow_distro.json"

@Immutable
data class DistroCatalogItem(
    val id: String,
    val label: String,
    val productKey: String,
    val distro: String,
    val release: String,
    val arch: String,
    val version: String,
    val sizeBytes: Long,
    val url: String,
    val sha256: String,
    val description: String
)

enum class DistroInstallStage(val label: String) {
    IDLE("INACTIVO"),
    FETCHING_CATALOG("CONSULTANDO"),
    DOWNLOADING("DESCARGANDO"),
    VERIFYING("VERIFICANDO"),
    EXTRACTING("EXTRAYENDO"),
    DONE("LISTO"),
    ERROR("ERROR"),
    CANCELLED("CANCELADO")
}

@Immutable
data class DistroInstallState(
    val stage: DistroInstallStage = DistroInstallStage.IDLE,
    val selectedId: String? = null,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBps: Long = 0L,
    val extractedEntries: Int = 0,
    val message: String = "",
    val error: String? = null
) {
    val isBusy: Boolean
        get() = stage == DistroInstallStage.FETCHING_CATALOG ||
            stage == DistroInstallStage.DOWNLOADING ||
            stage == DistroInstallStage.VERIFYING ||
            stage == DistroInstallStage.EXTRACTING
}

@Immutable
data class InstalledDistroMeta(
    val label: String,
    val distro: String,
    val release: String,
    val arch: String,
    val version: String,
    val sha256: String,
    val installedAtMs: Long,
    val diskSizeBytes: Long
)

object LinuxDistroManager {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun detectLinuxArch(): String {
        val abis = Build.SUPPORTED_ABIS.map { it.lowercase() }
        return when {
            abis.any { it.contains("arm64") || it.contains("aarch64") } -> "arm64"
            abis.any { it.contains("x86_64") || it.contains("amd64") } -> "amd64"
            else -> "arm64"
        }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024f)
        bytes < 1024L * 1024L * 1024L -> "%.1f MB".format(bytes / (1024f * 1024f))
        else -> "%.2f GB".format(bytes / (1024f * 1024f * 1024f))
    }

    /**
     * Queries the official Linux Containers SimpleStreams JSON index over HTTPS
     * and returns the latest builds with exact sizes and SHA-256 checksums.
     */
    fun fetchCatalog(arch: String = detectLinuxArch()): List<DistroCatalogItem> {
        val targets = listOf(
            Triple("debian-trixie", "debian:trixie:$arch:default", "Debian 13 (trixie)"),
            Triple("debian-bookworm", "debian:bookworm:$arch:default", "Debian 12 (bookworm)"),
            Triple("ubuntu-noble", "ubuntu:noble:$arch:default", "Ubuntu 24.04 LTS (noble)"),
            Triple("alpine-3.22", "alpine:3.22:$arch:default", "Alpine Linux 3.22")
        )
        val descriptions = mapOf(
            "debian-trixie" to "Distro principal recomendada · apt + glibc",
            "debian-bookworm" to "Estable clásica de larga duración · apt + glibc",
            "ubuntu-noble" to "Ecosistema Ubuntu LTS · apt + glibc",
            "alpine-3.22" to "Ultra ligera (~3.5 MB) · apk + musl (prueba rápida)"
        )
        val request = Request.Builder()
            .url(LXC_STREAMS_URL)
            .header("User-Agent", "BrowKnowLauncher/1.0")
            .build()

        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Catálogo LXC HTTP ${resp.code}")
            }
            val body = resp.body?.string() ?: throw IllegalStateException("Respuesta vacía del catálogo")
            val products = JSONObject(body).optJSONObject("products")
                ?: throw IllegalStateException("Formato inválido en images.json")

            return targets.mapNotNull { (id, key, label) ->
                val prod = products.optJSONObject(key) ?: return@mapNotNull null
                val versions = prod.optJSONObject("versions") ?: return@mapNotNull null
                val latestVer = versions.keys().asSequence().toList().maxOrNull() ?: return@mapNotNull null
                val verObj = versions.optJSONObject(latestVer) ?: return@mapNotNull null
                val rootItem = verObj.optJSONObject("items")?.optJSONObject("root.tar.xz") ?: return@mapNotNull null
                val path = rootItem.optString("path").trimStart('/')
                val sha256 = rootItem.optString("sha256").lowercase()
                val size = rootItem.optLong("size", 0L)
                if (path.isBlank() || sha256.length != 64 || size <= 0L) return@mapNotNull null

                val parts = key.split(":")
                DistroCatalogItem(
                    id = id,
                    label = label,
                    productKey = key,
                    distro = parts.getOrElse(0) { "linux" },
                    release = parts.getOrElse(1) { "" },
                    arch = arch,
                    version = latestVer,
                    sizeBytes = size,
                    url = LXC_BASE_URL + path,
                    sha256 = sha256,
                    description = descriptions[id] ?: ""
                )
            }
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        item: DistroCatalogItem,
        onState: (DistroInstallState) -> Unit
    ): Pair<Boolean, String> {
        require(item.url.startsWith("https://")) { "Solo se permiten descargas HTTPS." }

        val targetDir = BrowKnowNative.rootfsDir(context)
        val stagingDir = File(context.noBackupFilesDir, "${targetDir.name}.staging")
        val backupDir = File(context.noBackupFilesDir, "${targetDir.name}.bak")
        val archiveFile = File(context.cacheDir, "distro_${item.id}.tar.xz")

        return try {
            // Check free storage (at least ~3.5x archive size, min 150 MB)
            val stat = runCatching { StatFs(context.noBackupFilesDir.absolutePath) }.getOrNull()
            val minNeeded = maxOf(item.sizeBytes * 4L, 120L * 1024L * 1024L)
            if (stat != null && stat.availableBytes < minNeeded) {
                val msg = "Espacio insuficiente (${formatBytes(stat.availableBytes)} libres; se requieren al menos ${formatBytes(minNeeded)})."
                onState(DistroInstallState(DistroInstallStage.ERROR, item.id, error = msg, message = msg))
                return false to msg
            }

            // 1. Download over HTTPS while computing SHA-256 on the fly
            onState(
                DistroInstallState(
                    stage = DistroInstallStage.DOWNLOADING,
                    selectedId = item.id,
                    totalBytes = item.sizeBytes,
                    message = "Conectando con images.linuxcontainers.org..."
                )
            )
            val req = Request.Builder()
                .url(item.url)
                .header("User-Agent", "BrowKnowLauncher/1.0")
                .build()

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var total = item.sizeBytes
            val startMs = System.currentTimeMillis()
            var lastEmitMs = 0L

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Error descargando (${resp.code})")
                }
                val body = resp.body ?: throw IllegalStateException("Cuerpo de respuesta vacío")
                if (body.contentLength() > 0L) total = body.contentLength()

                archiveFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(archiveFile).use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            digest.update(buf, 0, n)
                            downloaded += n

                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 150L || downloaded == total) {
                                lastEmitMs = now
                                val elapsedSec = ((now - startMs) / 1000.0).coerceAtLeast(0.1)
                                val speed = (downloaded / elapsedSec).toLong()
                                val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                onState(
                                    DistroInstallState(
                                        stage = DistroInstallStage.DOWNLOADING,
                                        selectedId = item.id,
                                        progress = frac,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        speedBps = speed,
                                        message = "${formatBytes(downloaded)} / ${formatBytes(total)} · ${formatBytes(speed)}/s"
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Verify SHA-256 checksum
            currentCoroutineContext().ensureActive()
            onState(
                DistroInstallState(
                    stage = DistroInstallStage.VERIFYING,
                    selectedId = item.id,
                    progress = 1f,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    message = "Verificando integridad SHA-256..."
                )
            )
            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (actualSha != item.sha256.lowercase()) {
                archiveFile.delete()
                val msg = "Checksum SHA-256 inválido (esperado ${item.sha256.take(10)}…, obtenido ${actualSha.take(10)}…)."
                onState(DistroInstallState(DistroInstallStage.ERROR, item.id, error = msg, message = msg))
                return false to msg
            }

            // 3. Extract into staging directory with pure-JVM XZ + safe POSIX tar
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            onState(
                DistroInstallState(
                    stage = DistroInstallStage.EXTRACTING,
                    selectedId = item.id,
                    progress = 0f,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    message = "Descomprimiendo ${item.label}..."
                )
            )

            var lastExtractEmitMs = 0L
            val extractedCount = FileInputStream(archiveFile).use { fis ->
                extractArchiveStream(fis, stagingDir) { entries, bytesIn ->
                    val now = System.currentTimeMillis()
                    if (now - lastExtractEmitMs >= 160L) {
                        lastExtractEmitMs = now
                        val approxProgress = if (item.sizeBytes > 0L) {
                            (bytesIn.toFloat() / (item.sizeBytes * 3.2f)).coerceIn(0f, 0.98f)
                        } else 0f
                        onState(
                            DistroInstallState(
                                stage = DistroInstallStage.EXTRACTING,
                                selectedId = item.id,
                                progress = approxProgress,
                                extractedEntries = entries,
                                message = "Extrayendo… $entries archivos/enlaces"
                            )
                        )
                    }
                }
            }

            currentCoroutineContext().ensureActive()

            // Verify shell binary exists in extracted rootfs
            val hasShell = File(stagingDir, "bin/sh").exists() ||
                File(stagingDir, "usr/bin/bash").exists() ||
                File(stagingDir, "bin/bash").exists() ||
                File(stagingDir, "usr/bin/sh").exists()
            if (!hasShell) {
                throw IllegalStateException("El archivo extraído no contiene /bin/sh ni /bin/bash.")
            }

            // Ensure DNS works inside proot even if image ships a dangling systemd-resolved symlink
            ensureResolvConf(stagingDir)

            // Save installed metadata
            val metaJson = JSONObject()
                .put("label", item.label)
                .put("distro", item.distro)
                .put("release", item.release)
                .put("arch", item.arch)
                .put("version", item.version)
                .put("sha256", actualSha)
                .put("installedAtMs", System.currentTimeMillis())
            File(stagingDir, META_FILE).writeText(metaJson.toString())

            // Swap staging -> targetDir safely
            if (backupDir.exists()) backupDir.deleteRecursively()
            if (targetDir.exists()) {
                if (!targetDir.renameTo(backupDir)) {
                    targetDir.deleteRecursively()
                }
            }
            if (!stagingDir.renameTo(targetDir)) {
                if (backupDir.exists()) backupDir.renameTo(targetDir)
                throw IllegalStateException("No se pudo activar el directorio rootfs final.")
            }
            if (backupDir.exists()) backupDir.deleteRecursively()
            archiveFile.delete()

            val msg = "${item.label} listo ($extractedCount entradas, SHA-256 verificado)"
            onState(
                DistroInstallState(
                    stage = DistroInstallStage.DONE,
                    selectedId = item.id,
                    progress = 1f,
                    extractedEntries = extractedCount,
                    message = msg
                )
            )
            true to msg
        } catch (e: kotlinx.coroutines.CancellationException) {
            runCatching { archiveFile.delete() }
            runCatching { stagingDir.deleteRecursively() }
            onState(
                DistroInstallState(
                    stage = DistroInstallStage.CANCELLED,
                    selectedId = item.id,
                    message = "Descarga/extracción cancelada."
                )
            )
            throw e
        } catch (t: Throwable) {
            runCatching { archiveFile.delete() }
            runCatching { stagingDir.deleteRecursively() }
            val msg = t.message ?: t.javaClass.simpleName
            onState(
                DistroInstallState(
                    stage = DistroInstallStage.ERROR,
                    selectedId = item.id,
                    error = msg,
                    message = "Error: $msg"
                )
            )
            false to msg
        }
    }

    suspend fun extractLocalUri(
        context: Context,
        uri: Uri,
        onState: (DistroInstallState) -> Unit
    ): Pair<Boolean, String> {
        val targetDir = BrowKnowNative.rootfsDir(context)
        val stagingDir = File(context.noBackupFilesDir, "${targetDir.name}.staging")
        val backupDir = File(context.noBackupFilesDir, "${targetDir.name}.bak")
        return try {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            onState(DistroInstallState(DistroInstallStage.EXTRACTING, message = "Extrayendo archivo local..."))
            var lastEmit = 0L
            val count = context.contentResolver.openInputStream(uri)?.use { raw ->
                extractArchiveStream(raw, stagingDir) { entries, _ ->
                    val now = System.currentTimeMillis()
                    if (now - lastEmit >= 160L) {
                        lastEmit = now
                        onState(
                            DistroInstallState(
                                stage = DistroInstallStage.EXTRACTING,
                                extractedEntries = entries,
                                message = "Extrayendo local… $entries entradas"
                            )
                        )
                    }
                }
            } ?: return false to "No se pudo abrir el archivo seleccionado."

            currentCoroutineContext().ensureActive()
            ensureResolvConf(stagingDir)

            val metaJson = JSONObject()
                .put("label", "Rootfs importado local")
                .put("distro", "custom")
                .put("release", "local")
                .put("arch", detectLinuxArch())
                .put("version", "SAF")
                .put("sha256", "local")
                .put("installedAtMs", System.currentTimeMillis())
            File(stagingDir, META_FILE).writeText(metaJson.toString())

            if (backupDir.exists()) backupDir.deleteRecursively()
            if (targetDir.exists() && !targetDir.renameTo(backupDir)) targetDir.deleteRecursively()
            if (!stagingDir.renameTo(targetDir)) {
                if (backupDir.exists()) backupDir.renameTo(targetDir)
                throw IllegalStateException("No se pudo mover el rootfs importado.")
            }
            if (backupDir.exists()) backupDir.deleteRecursively()

            val msg = "Rootfs local extraído ($count entradas)."
            onState(DistroInstallState(DistroInstallStage.DONE, progress = 1f, extractedEntries = count, message = msg))
            true to msg
        } catch (e: kotlinx.coroutines.CancellationException) {
            runCatching { stagingDir.deleteRecursively() }
            onState(DistroInstallState(DistroInstallStage.CANCELLED, message = "Importación cancelada."))
            throw e
        } catch (t: Throwable) {
            runCatching { stagingDir.deleteRecursively() }
            val msg = t.message ?: t.javaClass.simpleName
            onState(DistroInstallState(DistroInstallStage.ERROR, error = msg, message = "Error: $msg"))
            false to msg
        }
    }

    fun readInstalledMeta(context: Context): InstalledDistroMeta? {
        val dir = BrowKnowNative.rootfsDir(context)
        if (!dir.exists()) return null
        val hasShell = File(dir, "bin/sh").exists() || File(dir, "bin/bash").exists() || File(dir, "usr/bin/bash").exists()
        if (!hasShell) return null
        val metaFile = File(dir, META_FILE)
        val sizeBytes = runCatching { computeDirSizeCapped(dir) }.getOrDefault(0L)
        return runCatching {
            if (metaFile.exists()) {
                val j = JSONObject(metaFile.readText())
                InstalledDistroMeta(
                    label = j.optString("label", "Linux rootfs"),
                    distro = j.optString("distro", "linux"),
                    release = j.optString("release", ""),
                    arch = j.optString("arch", detectLinuxArch()),
                    version = j.optString("version", ""),
                    sha256 = j.optString("sha256", ""),
                    installedAtMs = j.optLong("installedAtMs", 0L),
                    diskSizeBytes = sizeBytes
                )
            } else {
                InstalledDistroMeta("Linux rootfs", "linux", "", detectLinuxArch(), "previo", "", 0L, sizeBytes)
            }
        }.getOrNull()
    }

    fun deleteInstalledRootfs(context: Context): Boolean {
        val dir = BrowKnowNative.rootfsDir(context)
        return runCatching {
            if (!dir.exists()) return true
            dir.deleteRecursively()
        }.getOrDefault(false)
    }

    private fun computeDirSizeCapped(root: File, maxEntries: Int = 25_000): Long {
        var total = 0L
        var visited = 0
        val stack = ArrayDeque<File>()
        stack.addLast(root)
        while (stack.isNotEmpty() && visited < maxEntries) {
            val cur = stack.removeLast()
            visited++
            val children = cur.listFiles() ?: continue
            for (c in children) {
                val isSym = runCatching {
                    (Os.lstat(c.absolutePath).st_mode and 0xF000) == 0xA000
                }.getOrDefault(false)
                if (isSym) continue
                if (c.isDirectory) stack.addLast(c) else total += c.length()
            }
        }
        return total
    }

    private fun ensureResolvConf(rootfs: File) {
        val etc = File(rootfs, "etc").apply { mkdirs() }
        val resolv = File(etc, "resolv.conf")
        val isBrokenOrMissing = runCatching {
            !resolv.exists() || Os.lstat(resolv.absolutePath).let { (it.st_mode and 0xF000) == 0xA000 }
        }.getOrDefault(true)
        if (isBrokenOrMissing) {
            runCatching { Os.remove(resolv.absolutePath) }
            runCatching {
                resolv.writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
            }
        }
    }

    /**
     * Auto-detects XZ, GZIP, or plain TAR via magic bytes and extracts POSIX/USTAR/GNU/PAX tar entries.
     * Protects against path traversal, preserves symlinks & chmod bits, and safely falls back to copy for hardlinks
     * when Android SELinux blocks link(2).
     */
    private suspend fun extractArchiveStream(
        rawStream: InputStream,
        targetDir: File,
        onProgress: (entries: Int, uncompressedBytes: Long) -> Unit
    ): Int {
        val buffered = BufferedInputStream(rawStream, 64 * 1024)
        buffered.mark(8)
        val magic = ByteArray(6)
        val magicRead = readUpTo(buffered, magic)
        buffered.reset()

        val tarStream: InputStream = when {
            magicRead >= 6 &&
                magic[0] == 0xFD.toByte() && magic[1] == 0x37.toByte() &&
                magic[2] == 0x7A.toByte() && magic[3] == 0x58.toByte() &&
                magic[4] == 0x5A.toByte() && magic[5] == 0x00.toByte() -> XZInputStream(buffered)
            magicRead >= 2 &&
                magic[0] == 0x1F.toByte() && magic[1] == 0x8B.toByte() -> GZIPInputStream(buffered, 64 * 1024)
            else -> buffered
        }

        val canonicalRoot = targetDir.canonicalPath
        val header = ByteArray(512)
        val copyBuf = ByteArray(64 * 1024)
        val hardlinks = mutableListOf<Pair<File, String>>()
        val deferredDirModes = mutableListOf<Pair<File, Int>>()
        var pendingGnuName: String? = null
        var pendingGnuLink: String? = null
        var pendingPax: Map<String, String>? = null
        var entries = 0
        var totalBytesRead = 0L

        tarStream.use { input ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = readFullyOrEof(input, header)
                if (read == 0 || isAllZero(header)) break
                if (read < 512) throw EOFException("Cabecera tar truncada ($read bytes)")

                val rawType = header[156].toInt().toChar()
                val rawSize = parseTarNumber(header, 124, 12)
                val paxSize = pendingPax?.get("size")?.toLongOrNull()
                val entrySize = paxSize ?: rawSize

                when (rawType) {
                    'L' -> {
                        val data = readExactBytes(input, entrySize)
                        skipPadding(input, entrySize)
                        pendingGnuName = data.toString(Charsets.UTF_8).trimEnd('\u0000', '\n')
                        continue
                    }
                    'K' -> {
                        val data = readExactBytes(input, entrySize)
                        skipPadding(input, entrySize)
                        pendingGnuLink = data.toString(Charsets.UTF_8).trimEnd('\u0000', '\n')
                        continue
                    }
                    'x' -> {
                        val data = readExactBytes(input, entrySize)
                        skipPadding(input, entrySize)
                        pendingPax = parsePaxHeaders(data.toString(Charsets.UTF_8))
                        continue
                    }
                    'g' -> {
                        skipBytesExact(input, entrySize)
                        skipPadding(input, entrySize)
                        continue
                    }
                }

                val ustarMagic = String(header, 257, 6, Charsets.US_ASCII)
                val prefix = if (ustarMagic.startsWith("ustar")) readCString(header, 345, 155) else ""
                val shortName = readCString(header, 0, 100)
                val defaultName = if (prefix.isNotEmpty()) "$prefix/$shortName" else shortName
                val entryName = pendingPax?.get("path") ?: pendingGnuName ?: defaultName
                val linkTarget = pendingPax?.get("linkpath") ?: pendingGnuLink ?: readCString(header, 157, 100)
                val mode = parseTarNumber(header, 100, 8).toInt() and 0x1FF

                pendingGnuName = null
                pendingGnuLink = null
                pendingPax = null

                val rel = sanitizeTarPath(entryName)
                if (rel.isEmpty()) {
                    skipBytesExact(input, entrySize)
                    skipPadding(input, entrySize)
                    continue
                }

                val outFile = File(targetDir, rel)
                // Guard against path traversal outside rootfs
                val parentCanon = outFile.parentFile?.canonicalPath ?: canonicalRoot
                if (parentCanon != canonicalRoot && !parentCanon.startsWith("$canonicalRoot/")) {
                    skipBytesExact(input, entrySize)
                    skipPadding(input, entrySize)
                    continue
                }

                when (rawType) {
                    '5' -> {
                        outFile.mkdirs()
                        // Keep writable while extracting children; apply restricted modes at the end
                        if ((mode and 0x1C0) == 0x1C0) {
                            runCatching { Os.chmod(outFile.absolutePath, mode) }
                        } else {
                            deferredDirModes.add(outFile to mode)
                        }
                        skipBytesExact(input, entrySize)
                        skipPadding(input, entrySize)
                    }
                    '0', '\u0000' -> {
                        outFile.parentFile?.mkdirs()
                        removeExistingNode(outFile)
                        FileOutputStream(outFile).use { fos ->
                            var rem = entrySize
                            while (rem > 0L) {
                                val toRead = minOf(rem, copyBuf.size.toLong()).toInt()
                                val n = input.read(copyBuf, 0, toRead)
                                if (n < 0) throw EOFException("Archivo tar truncado: $rel")
                                fos.write(copyBuf, 0, n)
                                rem -= n
                            }
                        }
                        skipPadding(input, entrySize)
                        runCatching { Os.chmod(outFile.absolutePath, mode) }
                    }
                    '2' -> {
                        outFile.parentFile?.mkdirs()
                        removeExistingNode(outFile)
                        runCatching { Os.symlink(linkTarget, outFile.absolutePath) }
                        skipBytesExact(input, entrySize)
                        skipPadding(input, entrySize)
                    }
                    '1' -> {
                        val relTarget = sanitizeTarPath(linkTarget)
                        if (relTarget.isNotEmpty()) {
                            hardlinks.add(outFile to relTarget)
                        }
                        skipBytesExact(input, entrySize)
                        skipPadding(input, entrySize)
                    }
                    else -> {
                        // Device nodes ('3', '4'), FIFOs ('6'), etc. cannot be created without root
                        skipBytesExact(input, entrySize)
                        skipPadding(input, entrySize)
                    }
                }

                entries++
                totalBytesRead += entrySize + 512L
                onProgress(entries, totalBytesRead)
            }
        }

        // Resolve hardlinks (try Os.link, fall back to copying file bytes if SELinux blocks link(2))
        for ((dest, relTarget) in hardlinks) {
            val src = File(targetDir, relTarget)
            val srcCanon = runCatching { src.canonicalPath }.getOrNull() ?: continue
            if (srcCanon != canonicalRoot && !srcCanon.startsWith("$canonicalRoot/")) continue
            if (!src.exists()) continue
            dest.parentFile?.mkdirs()
            removeExistingNode(dest)
            val linked = runCatching {
                Os.link(src.absolutePath, dest.absolutePath)
                true
            }.getOrDefault(false)
            if (!linked && src.isFile) {
                runCatching {
                    src.copyTo(dest, overwrite = true)
                    val st = Os.lstat(src.absolutePath)
                    Os.chmod(dest.absolutePath, st.st_mode and 0x1FF)
                }
            }
        }

        // Apply read-only directory permissions bottom-up after all files are written
        deferredDirModes.sortByDescending { it.first.absolutePath.length }
        for ((dir, mode) in deferredDirModes) {
            runCatching { Os.chmod(dir.absolutePath, mode) }
        }

        return entries
    }

    private fun removeExistingNode(f: File) {
        val existsOrLink = runCatching { Os.lstat(f.absolutePath); true }.getOrDefault(false)
        if (!existsOrLink) return
        val isDir = runCatching { (Os.lstat(f.absolutePath).st_mode and 0xF000) == 0x4000 }.getOrDefault(false)
        if (isDir) f.deleteRecursively() else runCatching { Os.remove(f.absolutePath) }
    }

    private fun sanitizeTarPath(raw: String): String {
        var s = raw.replace('\\', '/')
        while (s.startsWith("./")) s = s.removePrefix("./")
        s = s.trimStart('/')
        if (s.isEmpty() || s == ".") return ""
        val cleanParts = mutableListOf<String>()
        for (part in s.split('/')) {
            when {
                part.isEmpty() || part == "." -> continue
                part == ".." -> return "" // Reject traversal entries outright
                else -> cleanParts.add(part)
            }
        }
        return cleanParts.joinToString("/")
    }

    private fun parsePaxHeaders(content: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        var idx = 0
        while (idx < content.length) {
            val sp = content.indexOf(' ', idx)
            if (sp <= idx) break
            val eq = content.indexOf('=', sp + 1)
            val nl = content.indexOf('\n', sp + 1)
            if (eq <= sp || nl <= eq) break
            val key = content.substring(sp + 1, eq)
            val value = content.substring(eq + 1, nl)
            map[key] = value
            idx = nl + 1
        }
        return map
    }

    private fun readCString(buf: ByteArray, offset: Int, len: Int): String {
        var end = offset
        val limit = (offset + len).coerceAtMost(buf.size)
        while (end < limit && buf[end] != 0.toByte()) end++
        return String(buf, offset, end - offset, Charsets.UTF_8)
    }

    private fun parseTarNumber(buf: ByteArray, offset: Int, len: Int): Long {
        val first = buf[offset].toInt() and 0xFF
        if ((first and 0x80) != 0) {
            // GNU base-256 binary encoding
            var value = (first and 0x7F).toLong()
            for (i in 1 until len) {
                value = (value shl 8) or (buf[offset + i].toLong() and 0xFFL)
            }
            return value
        }
        var value = 0L
        val limit = offset + len
        for (i in offset until limit) {
            val b = buf[i].toInt() and 0xFF
            if (b == 0 || b == ' '.code) {
                if (value > 0L) break else continue
            }
            if (b in '0'.code..'7'.code) {
                value = (value shl 3) + (b - '0'.code)
            }
        }
        return value
    }

    private fun isAllZero(buf: ByteArray): Boolean {
        for (b in buf) if (b != 0.toByte()) return false
        return true
    }

    private fun readUpTo(input: InputStream, dst: ByteArray): Int {
        var off = 0
        while (off < dst.size) {
            val n = input.read(dst, off, dst.size - off)
            if (n <= 0) break
            off += n
        }
        return off
    }

    private fun readFullyOrEof(input: InputStream, dst: ByteArray): Int {
        var off = 0
        while (off < dst.size) {
            val n = input.read(dst, off, dst.size - off)
            if (n < 0) return off
            off += n
        }
        return off
    }

    private fun readExactBytes(input: InputStream, len: Long): ByteArray {
        val arr = ByteArray(len.coerceAtMost(4L * 1024L * 1024L).toInt())
        readFullyOrEof(input, arr)
        return arr
    }

    private fun skipBytesExact(input: InputStream, len: Long) {
        var rem = len
        val discard = ByteArray(8192)
        while (rem > 0L) {
            val n = input.read(discard, 0, minOf(rem, discard.size.toLong()).toInt())
            if (n < 0) break
            rem -= n
        }
    }

    private fun skipPadding(input: InputStream, entrySize: Long) {
        val rem = (512L - (entrySize % 512L)) % 512L
        if (rem > 0L) skipBytesExact(input, rem)
    }
}
