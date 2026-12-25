package com.browknow.launcher.platform

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.File
import java.util.concurrent.TimeUnit

data class NativeCoreProbe(
    val loaded: Boolean,
    val pageSize: Int,
    val uid: Int,
    val usernsCode: Int,
    val json: String,
    val error: String? = null
)

data class PtyProcessHandle(
    val masterFd: Int,
    val pid: Int
)

object BrowKnowNative {
    private val loadedSuccessfully: Boolean = try {
        System.loadLibrary("browknow_core")
        true
    } catch (_: Throwable) {
        false
    }

    private var lastLoadError: String? = null

    init {
        if (!loadedSuccessfully) {
            lastLoadError = try {
                System.loadLibrary("browknow_core")
                null
            } catch (t: Throwable) {
                t.message ?: t.javaClass.simpleName
            }
        }
    }

    private external fun nativePageSize(): Int
    private external fun nativeUid(): Int
    private external fun nativeProbeUserNs(): Int
    private external fun nativeProbeJson(): String

    private external fun nativePtySpawn(
        cmdArgs: Array<String>,
        cwd: String,
        envPairs: Array<String>,
        rows: Int,
        cols: Int
    ): IntArray

    private external fun nativePtyRead(masterFd: Int, maxBytes: Int): ByteArray?
    private external fun nativePtyWrite(masterFd: Int, data: ByteArray): Int
    private external fun nativePtyResize(masterFd: Int, rows: Int, cols: Int): Int
    private external fun nativePtyKill(pid: Int, sig: Int): Int
    private external fun nativePtyClose(masterFd: Int, pid: Int): Int

    fun isLoaded(): Boolean = loadedSuccessfully

    fun probe(): NativeCoreProbe {
        if (!loadedSuccessfully) {
            return NativeCoreProbe(
                loaded = false,
                pageSize = -1,
                uid = -1,
                usernsCode = -1,
                json = "{}",
                error = lastLoadError ?: "No se pudo cargar libbrowknow_core.so"
            )
        }
        return runCatching {
            NativeCoreProbe(
                loaded = true,
                pageSize = nativePageSize(),
                uid = nativeUid(),
                usernsCode = nativeProbeUserNs(),
                json = nativeProbeJson()
            )
        }.getOrElse { ex ->
            NativeCoreProbe(false, -1, -1, -1, "{}", ex.message)
        }
    }

    fun ptySpawn(
        cmdArgs: List<String>,
        cwd: String,
        env: Map<String, String>,
        rows: Int = 36,
        cols: Int = 88
    ): PtyProcessHandle? {
        if (!loadedSuccessfully || cmdArgs.isEmpty()) return null
        val pairs = env.entries.map { "${it.key}=${it.value}" }.toTypedArray()
        return runCatching {
            val res = nativePtySpawn(cmdArgs.toTypedArray(), cwd, pairs, rows, cols)
            if (res.size >= 2 && res[0] >= 0 && res[1] > 0) {
                PtyProcessHandle(res[0], res[1])
            } else {
                null
            }
        }.getOrNull()
    }

    /** Returns null on EOF/error, empty ByteArray on poll timeout/EAGAIN, or bytes read. */
    fun ptyRead(masterFd: Int, maxBytes: Int = 8192): ByteArray? {
        if (!loadedSuccessfully || masterFd < 0) return null
        return runCatching { nativePtyRead(masterFd, maxBytes) }.getOrNull()
    }

    fun ptyWrite(masterFd: Int, data: ByteArray): Int {
        if (!loadedSuccessfully || masterFd < 0) return -1
        return runCatching { nativePtyWrite(masterFd, data) }.getOrDefault(-1)
    }

    fun ptyResize(masterFd: Int, rows: Int, cols: Int): Int {
        if (!loadedSuccessfully || masterFd < 0) return -1
        return runCatching { nativePtyResize(masterFd, rows, cols) }.getOrDefault(-1)
    }

    fun ptyKill(pid: Int, signal: Int = 2): Int {
        if (!loadedSuccessfully || pid <= 0) return -1
        return runCatching { nativePtyKill(pid, signal) }.getOrDefault(-1)
    }

    fun ptyClose(handle: PtyProcessHandle) {
        if (!loadedSuccessfully) return
        runCatching { nativePtyClose(handle.masterFd, handle.pid) }
    }

    fun prootBinary(context: Context): File = File(context.applicationInfo.nativeLibraryDir, "libproot.so")
    fun prootLoaderBinary(context: Context): File = File(context.applicationInfo.nativeLibraryDir, "libproot-loader.so")
    fun rootfsDir(context: Context): File = File(context.noBackupFilesDir, "debian-13-arm64")

    fun buildProotEnv(context: Context, env: MutableMap<String, String>) {
        val nativeDir = context.applicationInfo.nativeLibraryDir ?: ""
        val tmpDir = File(context.cacheDir, "proot-tmp").apply { mkdirs() }
        val loader = prootLoaderBinary(context)
        env["PROOT_TMP_DIR"] = tmpDir.absolutePath
        env["LD_LIBRARY_PATH"] = if (env["LD_LIBRARY_PATH"].isNullOrBlank()) nativeDir else "$nativeDir:${env["LD_LIBRARY_PATH"]}"
        if (loader.exists()) {
            env["PROOT_LOADER"] = loader.absolutePath
        }
    }

    fun detectShellInRootfs(rootfs: File): String? = when {
        File(rootfs, "bin/bash").exists() -> "/bin/bash"
        File(rootfs, "usr/bin/bash").exists() -> "/usr/bin/bash"
        File(rootfs, "bin/sh").exists() -> "/bin/sh"
        File(rootfs, "usr/bin/sh").exists() -> "/usr/bin/sh"
        else -> null
    }

    fun prepareRootfsMountPoints(rootfs: File) {
        runCatching {
            File(rootfs, "dev/pts").mkdirs()
            File(rootfs, "proc").mkdirs()
            File(rootfs, "sys").mkdirs()
            File(rootfs, "tmp").mkdirs()
            File(rootfs, "storage/emulated/0").mkdirs()
            File(rootfs, "sdcard").mkdirs()
            File(rootfs, "mnt/sdcard").mkdirs()
            File(rootfs, "app_files").mkdirs()
        }
    }

    fun buildProotCommand(
        context: Context,
        innerCommand: String? = null,
        fakeRoot: Boolean = true,
        interactiveLoginShell: Boolean = false,
        cwd: String? = null
    ): List<String>? {
        val proot = prootBinary(context)
        val rootfs = rootfsDir(context)
        if (!proot.exists()) return null
        val shellBin = detectShellInRootfs(rootfs) ?: return null
        prepareRootfsMountPoints(rootfs)

        val args = mutableListOf(
            proot.absolutePath,
            "--link2symlink",
            "-r", rootfs.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys"
        )

        // Bind Android storage filesystems so /sdcard, /storage and /storage/emulated/0 exist inside proot
        val storage = File("/storage")
        if (storage.exists()) {
            args += listOf("-b", "/storage:/storage")
        }
        val emulated0 = File("/storage/emulated/0")
        if (emulated0.exists()) {
            args += listOf("-b", "${emulated0.absolutePath}:/storage/emulated/0")
            args += listOf("-b", "${emulated0.absolutePath}:/sdcard")
            args += listOf("-b", "${emulated0.absolutePath}:/mnt/sdcard")
        } else {
            val sdcard = File("/sdcard")
            if (sdcard.exists()) {
                args += listOf("-b", "${sdcard.absolutePath}:/sdcard")
                args += listOf("-b", "${sdcard.absolutePath}:/mnt/sdcard")
            }
        }

        // Bind internal app storage files for easy script staging
        val appFiles = context.filesDir
        if (appFiles.exists()) {
            args += listOf("-b", "${appFiles.absolutePath}:/app_files")
        }

        // Set working directory
        val targetCwd = if (!cwd.isNullOrBlank() && File(cwd).exists()) cwd else "/root"
        args += listOf("-w", targetCwd)

        if (fakeRoot) args += "-0"
        if (innerCommand != null) {
            args += listOf(shellBin, "-c", innerCommand)
        } else if (interactiveLoginShell) {
            args += listOf(shellBin, "-i")
        } else {
            args += shellBin
        }
        return args
    }

    fun buildChrootCommand(
        context: Context,
        innerCommand: String? = null,
        interactiveLoginShell: Boolean = false,
        cwd: String? = null
    ): List<String>? {
        val rootfs = rootfsDir(context)
        val shellBin = detectShellInRootfs(rootfs) ?: return null
        prepareRootfsMountPoints(rootfs)

        val rootfsPath = rootfs.absolutePath
        val targetCwd = if (!cwd.isNullOrBlank() && File(cwd).exists()) cwd else "/root"

        // Build mount binds for native chroot container with storage binds and python3/pip stubs
        val mountScript = """
            mkdir -p '$rootfsPath/dev/pts' '$rootfsPath/proc' '$rootfsPath/sys' '$rootfsPath/storage/emulated/0' '$rootfsPath/sdcard' '$rootfsPath/tmp' '$rootfsPath/etc' 2>/dev/null
            mountpoint -q '$rootfsPath/dev' || mount --bind /dev '$rootfsPath/dev' 2>/dev/null
            mountpoint -q '$rootfsPath/dev/pts' || mount -t devpts devpts '$rootfsPath/dev/pts' 2>/dev/null
            mountpoint -q '$rootfsPath/proc' || mount -t proc proc '$rootfsPath/proc' 2>/dev/null
            mountpoint -q '$rootfsPath/sys' || mount -t sysfs sysfs '$rootfsPath/sys' 2>/dev/null
            mountpoint -q '$rootfsPath/storage' || mount --bind /storage '$rootfsPath/storage' 2>/dev/null
            mountpoint -q '$rootfsPath/sdcard' || mount --bind /sdcard '$rootfsPath/sdcard' 2>/dev/null || mount --bind /storage/emulated/0 '$rootfsPath/sdcard' 2>/dev/null
            mountpoint -q '$rootfsPath/storage/emulated/0' || mount --bind /storage/emulated/0 '$rootfsPath/storage/emulated/0' 2>/dev/null
            [ -f '$rootfsPath/etc/resolv.conf' ] || echo -e "nameserver 1.1.1.1\nnameserver 8.8.8.8" > '$rootfsPath/etc/resolv.conf'
            [ -x '$rootfsPath/usr/bin/python3' ] && [ ! -x '$rootfsPath/usr/bin/python' ] && ln -s python3 '$rootfsPath/usr/bin/python' 2>/dev/null || true
            export HOME=/root
            export TERM=xterm-256color
            export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
        """.trimIndent().replace('\n', ';')

        val execCmd = if (innerCommand != null) {
            val safeInner = innerCommand.replace("'", "'\"'\"'")
            "$mountScript; chroot '$rootfsPath' $shellBin -c 'cd \"$targetCwd\" 2>/dev/null || cd /; $safeInner'"
        } else if (interactiveLoginShell) {
            "$mountScript; cd '$targetCwd' 2>/dev/null; exec chroot '$rootfsPath' $shellBin -i"
        } else {
            "$mountScript; exec chroot '$rootfsPath' $shellBin"
        }

        return listOf("su", "-c", execCmd)
    }

    fun testProotVersion(context: Context, timeoutMs: Long = 4000L): Pair<Int, String> {
        val proot = prootBinary(context)
        if (!proot.exists()) {
            return 127 to "libproot.so no encontrado en ${proot.absolutePath}"
        }
        return runCatching {
            val pb = ProcessBuilder(proot.absolutePath, "--version").redirectErrorStream(true)
            buildProotEnv(context, pb.environment())
            val proc = pb.start()
            if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly()
                return 124 to "Timeout ejecutando libproot.so --version"
            }
            val out = proc.inputStream.bufferedReader().use(BufferedReader::readText).trim()
            proc.exitValue() to out.ifEmpty { "(sin salida)" }
        }.getOrElse { ex ->
            126 to "Error invocando libproot.so: ${ex.message ?: ex.javaClass.simpleName}"
        }
    }

    fun execInDebianRootfs(
        context: Context,
        command: String,
        fakeRoot: Boolean = true,
        timeoutMs: Long = 10_000L
    ): Pair<Int, String> {
        val proot = prootBinary(context)
        val rootfs = rootfsDir(context)
        if (!proot.exists()) return 127 to "libproot.so no encontrado en nativeLibraryDir."
        if (detectShellInRootfs(rootfs) == null) {
            return 2 to "No hay rootfs Linux instalado en ${rootfs.absolutePath}. Descárgalo o impórtalo en Sesión."
        }
        val args = buildProotCommand(context, innerCommand = command, fakeRoot = fakeRoot)
            ?: return 2 to "No se pudo construir comando proot."
        return runCatching {
            val pb = ProcessBuilder(args).redirectErrorStream(true)
            buildProotEnv(context, pb.environment())
            pb.environment()["HOME"] = "/root"
            pb.environment()["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
            pb.environment()["TERM"] = "xterm-256color"
            pb.environment()["DEBIAN_FRONTEND"] = "noninteractive"
            val proc = pb.start()
            if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly()
                return 124 to "Timeout ejecutando dentro de proot (${timeoutMs}ms)."
            }
            val out = proc.inputStream.bufferedReader().use(BufferedReader::readText).trimEnd()
            proc.exitValue() to out.ifEmpty { "(sin salida)" }
        }.getOrElse { ex ->
            126 to "Error ejecutando proot: ${ex.message ?: ex.javaClass.simpleName}"
        }
    }

    fun execInChroot(
        context: Context,
        command: String,
        cwd: String? = null,
        timeoutMs: Long = 12_000L
    ): Pair<Int, String> {
        val rootfs = rootfsDir(context)
        if (detectShellInRootfs(rootfs) == null) {
            return 2 to "No hay rootfs Linux instalado en ${rootfs.absolutePath}."
        }
        val cmdArgs = buildChrootCommand(context, innerCommand = command, cwd = cwd)
            ?: return 2 to "No se pudo construir comando chroot."
        return runCatching {
            val pb = ProcessBuilder(cmdArgs).redirectErrorStream(true)
            val proc = pb.start()
            if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly()
                return 124 to "Timeout ejecutando en chroot (${timeoutMs}ms)."
            }
            val out = proc.inputStream.bufferedReader().use(BufferedReader::readText).trimEnd()
            proc.exitValue() to out.ifEmpty { "(sin salida)" }
        }.getOrElse { ex ->
            126 to "Error ejecutando chroot (verifica root su): ${ex.message ?: ex.javaClass.simpleName}"
        }
    }

    suspend fun importRootfsArchive(
        context: Context,
        uri: Uri,
        onState: (DistroInstallState) -> Unit = {}
    ): Pair<Boolean, String> = LinuxDistroManager.extractLocalUri(context, uri, onState)
}
