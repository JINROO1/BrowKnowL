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

object BrowKnowNative {
    private val loadedSuccessfully: Boolean = try {
        System.loadLibrary("browknow_core")
        true
    } catch (t: Throwable) {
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

    fun execInDebianRootfs(context: Context, command: String, fakeRoot: Boolean = true, timeoutMs: Long = 10_000L): Pair<Int, String> {
        val proot = prootBinary(context)
        val rootfs = rootfsDir(context)
        if (!proot.exists()) return 127 to "libproot.so no encontrado en nativeLibraryDir."
        val shellBin = when {
            File(rootfs, "bin/bash").exists() -> "/bin/bash"
            File(rootfs, "usr/bin/bash").exists() -> "/usr/bin/bash"
            File(rootfs, "bin/sh").exists() -> "/bin/sh"
            File(rootfs, "usr/bin/sh").exists() -> "/usr/bin/sh"
            else -> return 2 to "No hay rootfs Linux instalado en ${rootfs.absolutePath}. Descárgalo o impórtalo en Sesión."
        }
        return runCatching {
            val args = mutableListOf(
                proot.absolutePath,
                "--link2symlink",
                "-r", rootfs.absolutePath,
                "-b", "/dev",
                "-b", "/proc",
                "-b", "/sys",
                "-w", "/root"
            )
            if (fakeRoot) args += "-0"
            args += listOf(shellBin, "-c", command)
            val pb = ProcessBuilder(args).redirectErrorStream(true)
            buildProotEnv(context, pb.environment())
            pb.environment()["HOME"] = "/root"
            pb.environment()["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
            pb.environment()["TERM"] = "xterm-256color"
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

    /**
     * Extracts a user-selected rootfs archive (.tar / .tar.gz / .tgz / .tar.xz) via SAF
     * using pure-JVM XZ/GZIP decompression + POSIX tar extraction with symlink & traversal protection.
     */
    suspend fun importRootfsArchive(
        context: Context,
        uri: Uri,
        onState: (DistroInstallState) -> Unit = {}
    ): Pair<Boolean, String> = LinuxDistroManager.extractLocalUri(context, uri, onState)
}
