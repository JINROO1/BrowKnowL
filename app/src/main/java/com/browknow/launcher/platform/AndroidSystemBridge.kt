package com.browknow.launcher.platform

import android.app.ActivityManager
import android.app.NotificationManager
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.system.Os
import android.system.OsConstants
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Process
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.browknow.launcher.bridge.ApiLevel
import com.browknow.launcher.bridge.SelinuxMode
import com.browknow.launcher.bridge.UserNsProbe
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

@Immutable
data class InstalledAndroidApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val sourceApkPath: String = ""
)

@Immutable
data class RecentDeviceUsageApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val lastTimeUsedMs: Long
)

@Immutable
data class LiveRadioSnapshot(
    val wifiConnected: Boolean,
    val cellularConnected: Boolean,
    val btEnabled: Boolean,
    val airplaneMode: Boolean,
    val batteryLevel: Int,
    val batteryCharging: Boolean,
    val batteryTempC: Float
)

@Immutable
data class RealDeviceSnapshot(
    val sdkInt: Int,
    val mappedApi: ApiLevel,
    val deviceModel: String,
    val abi: String,
    val cpuCores: Int,
    val pageSize: Int,
    val rootSuPath: String?,
    val shizukuInstalled: Boolean,
    val usernsProbe: UserNsProbe,
    val selinux: SelinuxMode,
    val nativeLibDir: String,
    val bundledSoLibs: List<String>,
    val hasLibProot: Boolean,
    val hasLibLoader: Boolean,
    val hasLibTalloc: Boolean,
    val hasLibCore: Boolean,
    val nativeCoreLoaded: Boolean,
    val nativeCoreJson: String,
    val rootfsPath: String,
    val rootfsInstalled: Boolean,
    val ramUsedMb: Float,
    val ramTotalMb: Float,
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val batteryLevel: Int,
    val batteryCharging: Boolean,
    val batteryTempC: Float,
    val wifiConnected: Boolean,
    val cellularConnected: Boolean,
    val btEnabled: Boolean,
    val airplaneMode: Boolean,
    val uid: Int
)

class AndroidSystemBridge(private val context: Context) {

    fun probeDevice(): RealDeviceSnapshot {
        val sdk = Build.VERSION.SDK_INT
        val mapped = when {
            sdk >= 36 -> ApiLevel.API_36
            sdk == 35 -> ApiLevel.API_35
            else -> ApiLevel.API_34
        }
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val nativeProbe = BrowKnowNative.probe()
        val pageSize = if (nativeProbe.loaded && nativeProbe.pageSize > 0) {
            nativeProbe.pageSize
        } else {
            runCatching { Os.sysconf(OsConstants._SC_PAGESIZE).toInt() }.getOrDefault(4096)
        }

        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/local/su",
            "/data/local/xbin/su",
            "/data/local/bin/su"
        )
        val rootPath = suPaths.firstOrNull { runCatching { File(it).exists() && File(it).canExecute() }.getOrDefault(false) }

        val shizukuInst = runCatching {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        }.getOrDefault(false)

        val usernsProbe = if (nativeProbe.loaded) {
            when (nativeProbe.usernsCode) {
                1 -> UserNsProbe.PRESENT
                0 -> UserNsProbe.ABSENT
                else -> UserNsProbe.DENIED
            }
        } else {
            val usernsFile = File("/proc/sys/kernel/unprivileged_userns_clone")
            runCatching {
                when {
                    !usernsFile.exists() -> UserNsProbe.ABSENT
                    usernsFile.canRead() && usernsFile.readText().trim() == "1" -> UserNsProbe.PRESENT
                    usernsFile.canRead() -> UserNsProbe.ABSENT
                    else -> UserNsProbe.DENIED
                }
            }.getOrDefault(UserNsProbe.DENIED)
        }

        val selinux = runCatching {
            val out = runProcessQuick(listOf("getenforce"), 800L).trim().lowercase()
            when {
                out.contains("enforcing") -> SelinuxMode.ENFORCING
                out.contains("permissive") -> SelinuxMode.PERMISSIVE
                else -> SelinuxMode.UNKNOWN
            }
        }.getOrDefault(SelinuxMode.UNKNOWN)

        val nativeDir = context.applicationInfo.nativeLibraryDir ?: ""
        val soLibs = runCatching {
            File(nativeDir).listFiles()?.filter { it.name.endsWith(".so") }?.map { it.name }?.sorted() ?: emptyList()
        }.getOrDefault(emptyList())

        val rootfsDir = BrowKnowNative.rootfsDir(context)
        val rootfsInstalled = File(rootfsDir, "bin/sh").exists() || File(rootfsDir, "usr/bin/bash").exists() || File(rootfsDir, "bin/bash").exists()

        val memInfo = ActivityManager.MemoryInfo()
        val am = runCatching { context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager }.getOrNull()
        val gotMem = runCatching { am?.getMemoryInfo(memInfo); memInfo.totalMem > 0L }.getOrDefault(false)
        val ramTotalMb = if (gotMem) (memInfo.totalMem / (1024f * 1024f)).coerceAtLeast(1024f) else 4096f
        val ramUsedMb = if (gotMem) ((memInfo.totalMem - memInfo.availMem) / (1024f * 1024f)).coerceAtLeast(0f) else 1536f

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val stTotalGb = stat?.let { (it.totalBytes / (1024f * 1024f * 1024f)) } ?: 64f
        val stUsedGb = stat?.let { ((it.totalBytes - it.availableBytes) / (1024f * 1024f * 1024f)) } ?: 12f

        val radios = readLiveRadios()

        return RealDeviceSnapshot(
            sdkInt = sdk,
            mappedApi = mapped,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            abi = abi,
            cpuCores = cores,
            pageSize = pageSize,
            rootSuPath = rootPath,
            shizukuInstalled = shizukuInst,
            usernsProbe = usernsProbe,
            selinux = selinux,
            nativeLibDir = nativeDir,
            bundledSoLibs = soLibs,
            hasLibProot = soLibs.contains("libproot.so"),
            hasLibLoader = soLibs.contains("libproot-loader.so"),
            hasLibTalloc = soLibs.contains("libtalloc.so"),
            hasLibCore = soLibs.contains("libbrowknow_core.so"),
            nativeCoreLoaded = nativeProbe.loaded,
            nativeCoreJson = if (nativeProbe.loaded) nativeProbe.json else (nativeProbe.error ?: "no cargado"),
            rootfsPath = rootfsDir.absolutePath,
            rootfsInstalled = rootfsInstalled,
            ramUsedMb = ramUsedMb,
            ramTotalMb = ramTotalMb,
            storageUsedGb = stUsedGb,
            storageTotalGb = stTotalGb,
            batteryLevel = radios.batteryLevel,
            batteryCharging = radios.batteryCharging,
            batteryTempC = radios.batteryTempC,
            wifiConnected = radios.wifiConnected,
            cellularConnected = radios.cellularConnected,
            btEnabled = radios.btEnabled,
            airplaneMode = radios.airplaneMode,
            uid = if (nativeProbe.loaded && nativeProbe.uid >= 0) nativeProbe.uid else Process.myUid()
        )
    }

    fun readLiveRadios(): LiveRadioSnapshot {
        val (wifiConnected, cellularConnected) = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = cm?.activeNetwork
            val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
            val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val cell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            wifi to cell
        }.getOrDefault(false to false)

        val btEnabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val airplaneMode = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val batIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batIntent?.let {
            val raw = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            if (raw >= 0) (raw * 100 / scale) else 80
        } ?: 80
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempC = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300)?.let { it / 10f } ?: 30f

        return LiveRadioSnapshot(
            wifiConnected = wifiConnected,
            cellularConnected = cellularConnected,
            btEnabled = btEnabled,
            airplaneMode = airplaneMode,
            batteryLevel = level,
            batteryCharging = charging,
            batteryTempC = tempC
        )
    }

    fun readMemoryMb(): Triple<Float, Float, Float> {
        val memInfo = ActivityManager.MemoryInfo()
        val gotMem = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.getMemoryInfo(memInfo)
            memInfo.totalMem > 0L
        }.getOrDefault(false)
        val totalMb = if (gotMem) (memInfo.totalMem / (1024f * 1024f)).coerceAtLeast(1f) else 4096f
        val usedMb = if (gotMem) ((memInfo.totalMem - memInfo.availMem) / (1024f * 1024f)).coerceAtLeast(0f) else 1536f
        val rt = Runtime.getRuntime()
        val appHeapMb = ((rt.totalMemory() - rt.freeMemory()) / (1024f * 1024f)).coerceAtLeast(0f)
        return Triple(usedMb, appHeapMb, totalMb)
    }

    fun readTrafficBytes(): Pair<Long, Long> = runCatching {
        val rx = TrafficStats.getTotalRxBytes().let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
        val tx = TrafficStats.getTotalTxBytes().let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
        rx to tx
    }.getOrDefault(0L to 0L)

    fun readAppCpuLoadPct(): Float {
        return runCatching {
            val f = File("/proc/loadavg")
            if (f.exists() && f.canRead()) {
                val load1 = f.readText().trim().split(" ").firstOrNull()?.toFloatOrNull() ?: 0f
                val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
                (load1 / cores * 100f).coerceIn(1f, 100f)
            } else {
                val rt = Runtime.getRuntime()
                val heapFrac = (rt.totalMemory() - rt.freeMemory()).toFloat() / rt.maxMemory().coerceAtLeast(1L).toFloat()
                (heapFrac * 100f).coerceIn(2f, 95f)
            }
        }.getOrDefault(5f)
    }

    fun readRecentUsageApps(installedApps: List<InstalledAndroidApp>, limit: Int = 12): List<RecentDeviceUsageApp> {
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
            val end = System.currentTimeMillis()
            val start = end - 1000L * 60L * 60L * 24L
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) ?: return emptyList()
            val byPkg = installedApps.associateBy { it.packageName }
            stats
                .filter { it.lastTimeUsed > 0L && it.packageName != context.packageName && it.packageName in byPkg }
                .groupBy { it.packageName }
                .mapNotNull { (pkg, list) ->
                    val latest = list.maxOfOrNull { it.lastTimeUsed } ?: return@mapNotNull null
                    val app = byPkg[pkg] ?: return@mapNotNull null
                    RecentDeviceUsageApp(pkg, app.label, app.icon, latest)
                }
                .sortedByDescending { it.lastTimeUsedMs }
                .take(limit)
        }.getOrDefault(emptyList())
    }

    fun checkRootAccess(): Boolean {
        return runCatching {
            val proc = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val finished = proc.waitFor(3000L, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return false
            }
            val out = proc.inputStream.bufferedReader().use(BufferedReader::readText)
            proc.exitValue() == 0 && out.contains("uid=0")
        }.getOrDefault(false)
    }

    // ---- Real Filesystem Browsing & Full File Operations ----
    fun defaultRealRoots(includeSystemRoot: Boolean = false): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        runCatching {
            val sdcard = Environment.getExternalStorageDirectory()
            if (sdcard.exists() && sdcard.canRead()) {
                list.add("Interno" to sdcard.absolutePath)
                listOf(
                    "Download" to Environment.DIRECTORY_DOWNLOADS,
                    "DCIM" to Environment.DIRECTORY_DCIM,
                    "Pictures" to Environment.DIRECTORY_PICTURES,
                    "Movies" to Environment.DIRECTORY_MOVIES,
                    "Documents" to Environment.DIRECTORY_DOCUMENTS,
                    "Music" to Environment.DIRECTORY_MUSIC
                ).forEach { (label, dirName) ->
                    runCatching {
                        val dir = Environment.getExternalStoragePublicDirectory(dirName)
                        if (dir.exists() && dir.canRead()) list.add(label to dir.absolutePath)
                    }
                }
            }
        }
        list.add("App" to context.filesDir.absolutePath)
        list.add("Rootfs" to context.noBackupFilesDir.absolutePath)
        runCatching { context.getExternalFilesDir(null)?.let { list.add("Ext app" to it.absolutePath) } }
        if (includeSystemRoot) list.add("/" to "/")
        return list
    }

    fun listRealDirectory(path: String, showHidden: Boolean = false, useRootFallback: Boolean = false): Pair<Boolean, List<com.browknow.launcher.bridge.FsNode>> {
        val normal = runCatching {
            val dir = File(path)
            if (!dir.exists() || !dir.isDirectory) return@runCatching null
            val files = dir.listFiles() ?: return@runCatching null
            val nodes = files
                .filter { showHidden || !it.name.startsWith(".") }
                .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
                .map { f ->
                    val perm = buildString {
                        append(if (f.isDirectory) 'd' else '-')
                        append(if (f.canRead()) 'r' else '-')
                        append(if (f.canWrite()) 'w' else '-')
                        append(if (f.canExecute()) 'x' else '-')
                        append("------")
                    }
                    val sizeLabel = if (f.isDirectory) {
                        val c = runCatching { f.list()?.size }.getOrNull()
                        if (c != null) "$c ítems" else "-"
                    } else formatBytes(f.length())
                    com.browknow.launcher.bridge.FsNode(
                        path = f.absolutePath,
                        name = f.name,
                        isDir = f.isDirectory,
                        sizeLabel = sizeLabel,
                        perm = perm,
                        content = ""
                    )
                }
            true to nodes
        }.getOrNull()

        if (normal != null) return normal
        if (!useRootFallback) return false to emptyList()

        val flag = if (showHidden) "-la" else "-l"
        val (code, out) = execRealShell("ls $flag '${path.replace("'", "'\\''")}' 2>/dev/null", useRoot = true, timeoutMs = 4000L)
        if (code != 0) return false to emptyList()
        val parsed = out.lineSequence()
            .dropWhile { it.startsWith("total ") }
            .mapNotNull { line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 8) return@mapNotNull null
                val perm = parts[0]
                if (perm.length < 10) return@mapNotNull null
                val name = parts.last().substringBefore(" ->")
                if (name == "." || name == "..") return@mapNotNull null
                val isDir = perm.startsWith('d')
                val sizeVal = parts.getOrNull(4)?.toLongOrNull() ?: 0L
                com.browknow.launcher.bridge.FsNode(
                    path = (if (path == "/") "/$name" else "${path.trimEnd('/')}/$name"),
                    name = name,
                    isDir = isDir,
                    sizeLabel = if (isDir) "-" else formatBytes(sizeVal),
                    perm = perm,
                    content = ""
                )
            }
            .sortedWith(compareByDescending<com.browknow.launcher.bridge.FsNode> { it.isDir }.thenBy { it.name.lowercase() })
            .toList()
        return true to parsed
    }

    fun readRealFilePreview(path: String, maxBytes: Int = 32_000, useRoot: Boolean = false): String {
        return runCatching {
            val f = File(path)
            if (!f.exists() || !f.canRead()) {
                if (useRoot) {
                    val (_, out) = execRealShell("head -c $maxBytes '${path.replace("'", "'\\''")}'", useRoot = true, timeoutMs = 4000L)
                    return out
                }
                return "Sin permiso de lectura: $path"
            }
            if (f.length() > maxBytes * 4L) {
                f.inputStream().use { ins ->
                    val buf = ByteArray(maxBytes)
                    val read = ins.read(buf)
                    if (read <= 0) "(archivo vacío)"
                    else String(buf, 0, read, Charsets.UTF_8) + "\n\n[... truncado a $maxBytes bytes ...]"
                }
            } else {
                f.readText(Charsets.UTF_8).ifEmpty { "(archivo vacío)" }
            }
        }.getOrElse { "No se pudo leer: ${it.message ?: "error"}" }
    }

    fun writeRealTextFile(path: String, content: String, useRoot: Boolean = false): Boolean {
        val ok = runCatching {
            File(path).writeText(content, Charsets.UTF_8)
            PublicMediaStore.scanFile(context, File(path))
            true
        }.getOrDefault(false)
        if (ok || !useRoot) return ok
        val tmp = File(context.cacheDir, "bk_edit_${System.currentTimeMillis()}.tmp")
        return runCatching {
            tmp.writeText(content, Charsets.UTF_8)
            val (code, _) = execRealShell("cat '${tmp.absolutePath}' > '${path.replace("'", "'\\''")}'", useRoot = true)
            tmp.delete()
            code == 0
        }.getOrDefault(false)
    }

    fun createRealDirectory(parentPath: String, name: String, useRoot: Boolean = false): Boolean {
        val clean = name.trim().replace("/", "").replace("..", "")
        if (clean.isEmpty()) return false
        val ok = runCatching { File(parentPath, clean).mkdirs() }.getOrDefault(false)
        if (ok || !useRoot) return ok
        val target = "${parentPath.trimEnd('/')}/$clean".replace("'", "'\\''")
        return execRealShell("mkdir -p '$target'", useRoot = true).first == 0
    }

    fun createRealFile(parentPath: String, name: String, initialText: String = "", useRoot: Boolean = false): Boolean {
        val clean = name.trim().replace("/", "").replace("..", "")
        if (clean.isEmpty()) return false
        val target = File(parentPath, clean)
        val ok = runCatching {
            if (target.exists()) return false
            target.writeText(initialText, Charsets.UTF_8)
            PublicMediaStore.scanFile(context, target)
            true
        }.getOrDefault(false)
        if (ok || !useRoot) return ok
        return writeRealTextFile(target.absolutePath, initialText, useRoot = true)
    }

    fun renameRealPath(path: String, newName: String, useRoot: Boolean = false): Boolean {
        val clean = newName.trim().replace("/", "").replace("..", "")
        if (clean.isEmpty()) return false
        val src = File(path)
        val dest = File(src.parentFile ?: return false, clean)
        val ok = runCatching { src.renameTo(dest) }.getOrDefault(false)
        if (ok) {
            PublicMediaStore.scanFile(context, dest)
            return true
        }
        if (!useRoot) return false
        return execRealShell("mv '${src.absolutePath.replace("'", "'\\''")}' '${dest.absolutePath.replace("'", "'\\''")}'", useRoot = true).first == 0
    }

    fun copyRealPath(srcPath: String, destDir: String, useRoot: Boolean = false): Boolean {
        val src = File(srcPath)
        val dest = File(destDir, src.name)
        if (src.absolutePath == dest.absolutePath) return false
        val ok = runCatching {
            if (src.isDirectory) src.copyRecursively(dest, overwrite = true)
            else src.copyTo(dest, overwrite = true)
            PublicMediaStore.scanFile(context, dest)
            true
        }.getOrDefault(false)
        if (ok || !useRoot) return ok
        return execRealShell("cp -rf '${srcPath.replace("'", "'\\''")}' '${dest.absolutePath.replace("'", "'\\''")}'", useRoot = true).first == 0
    }

    fun moveRealPath(srcPath: String, destDir: String, useRoot: Boolean = false): Boolean {
        val src = File(srcPath)
        val dest = File(destDir, src.name)
        if (src.absolutePath == dest.absolutePath) return false
        val ok = runCatching {
            if (src.renameTo(dest)) {
                PublicMediaStore.scanFile(context, dest)
                true
            } else {
                val copied = if (src.isDirectory) src.copyRecursively(dest, overwrite = true) else { src.copyTo(dest, overwrite = true); true }
                if (copied) {
                    if (src.isDirectory) src.deleteRecursively() else src.delete()
                    PublicMediaStore.scanFile(context, dest)
                }
                copied
            }
        }.getOrDefault(false)
        if (ok || !useRoot) return ok
        return execRealShell("mv '${srcPath.replace("'", "'\\''")}' '${dest.absolutePath.replace("'", "'\\''")}'", useRoot = true).first == 0
    }

    fun chmodRealPath(path: String, octalMode: String, useRoot: Boolean = false): Boolean {
        val mode = octalMode.trim().filter { it in '0'..'7' }
        if (mode.length !in 3..4) return false
        return execRealShell("chmod $mode '${path.replace("'", "'\\''")}'", useRoot = useRoot).first == 0
    }

    fun compressToZip(srcPath: String): Pair<Boolean, String> = runCatching {
        val src = File(srcPath)
        val zipFile = File(src.parentFile ?: return false to "Ruta inválida", "${src.name}.zip")
        java.util.zip.ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            fun addEntry(f: File, base: String) {
                val entryName = if (base.isEmpty()) f.name else "$base/${f.name}"
                if (f.isDirectory) {
                    val children = f.listFiles().orEmpty()
                    if (children.isEmpty()) {
                        zos.putNextEntry(java.util.zip.ZipEntry("$entryName/"))
                        zos.closeEntry()
                    } else {
                        children.forEach { addEntry(it, entryName) }
                    }
                } else {
                    zos.putNextEntry(java.util.zip.ZipEntry(entryName))
                    f.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            addEntry(src, "")
        }
        PublicMediaStore.scanFile(context, zipFile)
        true to zipFile.absolutePath
    }.getOrElse { false to (it.message ?: "Error creando ZIP") }

    fun extractZip(zipPath: String): Pair<Boolean, String> = runCatching {
        val zipFile = File(zipPath)
        val outDir = File(zipFile.parentFile ?: return false to "Ruta inválida", zipFile.nameWithoutExtension).apply { mkdirs() }
        val baseCanon = outDir.canonicalPath + File.separator
        java.util.zip.ZipInputStream(zipFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val target = File(outDir, entry.name)
                if (!target.canonicalPath.startsWith(baseCanon) && target.canonicalPath != outDir.canonicalPath) {
                    throw SecurityException("Ruta inválida en ZIP: ${entry.name}")
                }
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    FileOutputStream(target).use { zis.copyTo(it) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        PublicMediaStore.scanFile(context, outDir)
        true to outDir.absolutePath
    }.getOrElse { false to (it.message ?: "Error extrayendo ZIP") }

    fun searchRealFiles(rootPath: String, query: String, maxResults: Int = 80): List<com.browknow.launcher.bridge.FsNode> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val out = mutableListOf<com.browknow.launcher.bridge.FsNode>()
        fun walk(dir: File, depth: Int) {
            if (depth > 4 || out.size >= maxResults) return
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (out.size >= maxResults) return
                if (f.name.lowercase().contains(q)) {
                    out.add(
                        com.browknow.launcher.bridge.FsNode(
                            path = f.absolutePath,
                            name = f.name,
                            isDir = f.isDirectory,
                            sizeLabel = if (f.isDirectory) "-" else formatBytes(f.length()),
                            perm = buildString {
                                append(if (f.isDirectory) 'd' else '-')
                                append(if (f.canRead()) 'r' else '-')
                                append(if (f.canWrite()) 'w' else '-')
                                append(if (f.canExecute()) 'x' else '-')
                                append("------")
                            },
                            content = ""
                        )
                    )
                }
                if (f.isDirectory && !f.name.startsWith(".")) walk(f, depth + 1)
            }
        }
        runCatching { walk(File(rootPath), 0) }
        return out
    }

    fun deleteRealPath(path: String, useRoot: Boolean = false): Boolean {
        val ok = runCatching {
            val f = File(path)
            if (f.isDirectory) f.deleteRecursively() else f.delete()
        }.getOrDefault(false)
        if (ok || !useRoot) return ok
        return execRealShell("rm -rf '${path.replace("'", "'\\''")}'", useRoot = true).first == 0
    }

    private fun formatBytes(bytes: Long): String = PublicMediaStore.formatSize(bytes)

    fun execRealShell(command: String, useRoot: Boolean = false, timeoutMs: Long = 4000L): Pair<Int, String> {
        return runCatching {
            val cmd = if (useRoot) listOf("su", "-c", command) else listOf("sh", "-c", command)
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val done = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!done) {
                proc.destroyForcibly()
                return 124 to "Tiempo de espera agotado (${timeoutMs}ms)."
            }
            val output = proc.inputStream.bufferedReader().use(BufferedReader::readText).trimEnd()
            proc.exitValue() to output.ifEmpty { "(sin salida)" }
        }.getOrElse { ex ->
            127 to "Error ejecutando shell local: ${ex.message ?: "no disponible"}"
        }
    }

    private fun runProcessQuick(cmd: List<String>, timeoutMs: Long): String {
        val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
        val done = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        if (!done) {
            proc.destroyForcibly()
            return ""
        }
        return BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
    }

    fun loadInstalledApps(): List<InstalledAndroidApp> {
        return runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolveInfos
                .mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = ri.loadLabel(pm)?.toString() ?: pkg
                    val bmp = runCatching {
                        ri.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                    }.getOrNull()
                    val apkPath = ri.activityInfo?.applicationInfo?.sourceDir ?: ""
                    InstalledAndroidApp(pkg, label, bmp, apkPath)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun launchInstalledApp(packageName: String): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun uninstallApp(packageName: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun exportAppApkToDownloads(packageName: String, label: String): SavedMediaResult {
        val apkFile = runCatching {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            File(appInfo.sourceDir)
        }.getOrNull()
        if (apkFile == null || !apkFile.exists() || !apkFile.canRead()) {
            return SavedMediaResult(null, "", false, "No se pudo leer el APK de $packageName")
        }
        val cleanLabel = label.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32)
        val fileName = "${cleanLabel}_${packageName}.apk"
        return PublicMediaStore.saveDownloadFromFile(context, fileName, apkFile, "application/vnd.android.package-archive")
    }

    fun openWebUrl(queryOrUrl: String): Boolean = runCatching {
        val trimmed = queryOrUrl.trim()
        val url = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://duckduckgo.com/?q=" + Uri.encode(trimmed)
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openShizukuApp(): Boolean {
        return launchInstalledApp("moe.shizuku.privileged.api")
    }

    // ---- Real system controls ----
    fun setSystemBrightness(fraction: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val val255 = (fraction.coerceIn(0.05f, 1f) * 255).toInt()
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, val255)
            true
        }.getOrDefault(false)
    }

    fun setSystemVolume(fraction: Float): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (fraction.coerceIn(0f, 1f) * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            true
        }.getOrDefault(false)
    }

    fun readSystemVolumeFraction(): Float {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()
        }.getOrDefault(0.65f)
    }

    fun setSystemRotation(mode: String): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            when (mode) {
                "auto" -> Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
                "portrait" -> {
                    Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
                    Settings.System.putInt(context.contentResolver, Settings.System.USER_ROTATION, 0)
                }
                "landscape" -> {
                    Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
                    Settings.System.putInt(context.contentResolver, Settings.System.USER_ROTATION, 1)
                }
            }
            true
        }.getOrDefault(false)
    }

    fun setTorch(on: Boolean): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(camId, on)
            true
        }.getOrDefault(false)
    }

    fun setDnd(on: Boolean): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return false
        return runCatching {
            nm.setInterruptionFilter(
                if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        }.getOrDefault(false)
    }

    fun openSystemPanelForRadio(key: String, useRoot: Boolean, useShizuku: Boolean = false, on: Boolean): String {
        if ((useRoot || useShizuku) && key in listOf("wifi", "data", "bt", "airplane")) {
            val cmd = when (key) {
                "wifi" -> "svc wifi ${if (on) "enable" else "disable"}"
                "data" -> "svc data ${if (on) "enable" else "disable"}"
                "bt" -> "svc bluetooth ${if (on) "enable" else "disable"}"
                "airplane" -> "settings put global airplane_mode_on ${if (on) 1 else 0} && am broadcast -a android.intent.action.AIRPLANE_MODE --ez state $on"
                else -> ""
            }
            if (cmd.isNotEmpty()) {
                val (code, out) = if (useRoot) {
                    execRealShell(cmd, useRoot = true)
                } else {
                    ShizukuBridge.execCommand(cmd)
                }
                if (code == 0) return "Aplicado (${if (useRoot) "root" else "Shizuku"}): $key → ${if (on) "ON" else "OFF"}"
                return "${if (useRoot) "root" else "Shizuku"} falló ($code): $out"
            }
        }
        val intent = when (key) {
            "wifi", "data" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_WIFI_SETTINGS)
            "bt" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "hotspot" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
            "location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "saver" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching {
            context.startActivity(intent)
            "Panel del sistema abierto para $key"
        }.getOrElse { "No se pudo abrir panel de $key" }
    }

    // ---- Real Default Launcher Role ----
    fun requestHomeRoleIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else {
                Intent(Settings.ACTION_HOME_SETTINGS)
            }
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
    }

    // ---- Custom Wallpaper Storage & System WallpaperManager ----
    private val wallpaperFile: File
        get() = File(context.filesDir, "custom_wallpaper.jpg")

    fun saveCustomWallpaperFromUri(uri: Uri): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxDim = 1600
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            FileOutputStream(wallpaperFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            bmp
        }.getOrNull()
    }

    fun loadCustomWallpaperBitmap(): Bitmap? {
        if (!wallpaperFile.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(wallpaperFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val maxDim = 1600
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(wallpaperFile.absolutePath, opts)
        }.getOrNull()
    }

    fun clearCustomWallpaper() {
        runCatching { if (wallpaperFile.exists()) wallpaperFile.delete() }
    }

    fun applyBitmapToSystemWallpaper(bitmap: Bitmap): Boolean {
        return runCatching {
            val wm = WallpaperManager.getInstance(context)
            wm.setBitmap(bitmap)
            true
        }.getOrDefault(false)
    }

    fun openSystemWallpaperPicker(): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(Intent.createChooser(intent, "Elegir fondo del sistema").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
}
