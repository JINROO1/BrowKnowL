package com.browknow.launcher.platform

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class RootManagerKind(val label: String, val installCmdPrefix: String) {
    MAGISK("Magisk", "magisk --install-module"),
    KERNELSU("KernelSU", "ksud module install"),
    APATCH("APatch", "apd module install"),
    NONE("No detectado", "")
}

object RroModuleInstaller {
    const val ASSET_ZIP_PATH = "modules/browknow-systemui-rro.zip"
    const val MODULE_FILENAME = "browknow-systemui-rro.zip"
    const val BOOT_CONF_PATH = "/data/adb/browknow/systemui.conf"

    fun extractAssetModule(context: Context): File {
        val dir = File(context.filesDir, "modules").apply { mkdirs() }
        val out = File(dir, MODULE_FILENAME)
        context.assets.open(ASSET_ZIP_PATH).use { input ->
            FileOutputStream(out).use { output -> input.copyTo(output) }
        }
        return out
    }

    fun exportModuleToUri(context: Context, uri: Uri): Pair<Boolean, String> = runCatching {
        val local = extractAssetModule(context)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            local.inputStream().use { inp -> inp.copyTo(out) }
        } ?: return false to "No se pudo abrir el destino para guardar el ZIP."
        true to "Módulo exportado (${local.length() / 1024} KB). Flashéalo en Magisk, KernelSU o APatch."
    }.getOrElse { ex ->
        false to "Error exportando módulo: ${ex.message ?: ex.javaClass.simpleName}"
    }

    fun detectRootManager(rootGranted: Boolean): RootManagerKind {
        if (!rootGranted) return RootManagerKind.NONE
        val probe = runSu(
            "if command -v magisk >/dev/null 2>&1; then echo MAGISK; " +
                "elif command -v ksud >/dev/null 2>&1 || [ -x /data/adb/ksud ]; then echo KSU; " +
                "elif command -v apd >/dev/null 2>&1 || [ -x /data/adb/apd ]; then echo APATCH; " +
                "else echo NONE; fi"
        ).second.trim()
        return when (probe) {
            "MAGISK" -> RootManagerKind.MAGISK
            "KSU" -> RootManagerKind.KERNELSU
            "APATCH" -> RootManagerKind.APATCH
            else -> RootManagerKind.NONE
        }
    }

    fun installModule(context: Context, rootGranted: Boolean): Pair<Boolean, String> {
        if (!rootGranted) {
            return false to "Root (su) requerido para instalar el módulo automáticamente. Puedes exportar el ZIP para flashearlo manualmente."
        }
        val zipFile = runCatching { extractAssetModule(context) }.getOrElse {
            return false to "No se pudo extraer $ASSET_ZIP_PATH: ${it.message}"
        }
        val tmpZip = "/data/local/tmp/$MODULE_FILENAME"
        val mgr = detectRootManager(true)
        if (mgr == RootManagerKind.NONE) {
            return false to "No se detectó Magisk, KernelSU ni APatch. Exporta el ZIP para instalarlo manualmente."
        }

        val installCmd = when (mgr) {
            RootManagerKind.MAGISK -> "cp '${zipFile.absolutePath}' '$tmpZip' && magisk --install-module '$tmpZip' && rm -f '$tmpZip'"
            RootManagerKind.KERNELSU -> "cp '${zipFile.absolutePath}' '$tmpZip' && (command -v ksud >/dev/null && ksud module install '$tmpZip' || /data/adb/ksud module install '$tmpZip') && rm -f '$tmpZip'"
            RootManagerKind.APATCH -> "cp '${zipFile.absolutePath}' '$tmpZip' && (command -v apd >/dev/null && apd module install '$tmpZip' || /data/adb/apd module install '$tmpZip') && rm -f '$tmpZip'"
            RootManagerKind.NONE -> return false to "Sin gestor root."
        }

        val (code, out) = runSu(installCmd, timeoutMs = 45_000L)
        return if (code == 0) {
            true to "Instalado en ${mgr.label}. Reinicia el dispositivo para activar el overlay RRO de SystemUI."
        } else {
            false to "Instalación en ${mgr.label} falló ($code): ${out.take(260)}"
        }
    }

    fun isModuleInstalled(rootGranted: Boolean): Boolean {
        if (!rootGranted) return false
        val (code, out) = runSu("test -d /data/adb/modules/browknow_systemui_rro && echo YES || echo NO")
        return code == 0 && out.trim() == "YES"
    }

    fun persistBootVar(rootGranted: Boolean, key: String, value: String) {
        if (!rootGranted) return
        val safeVal = value.replace("'", "'\\''")
        runSu(
            "mkdir -p /data/adb/browknow && touch '$BOOT_CONF_PATH' && " +
                "sed -i '/^${key}=/d' '$BOOT_CONF_PATH' && " +
                "printf '%s=%s\\n' '$key' \"'$safeVal'\" >> '$BOOT_CONF_PATH'"
        )
    }

    private fun runSu(command: String, timeoutMs: Long = 5000L): Pair<Int, String> = runCatching {
        val proc = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
            proc.destroyForcibly()
            return 124 to "Timeout ejecutando su"
        }
        val out = proc.inputStream.bufferedReader().use(BufferedReader::readText).trim()
        proc.exitValue() to out
    }.getOrElse { ex ->
        127 to (ex.message ?: ex.javaClass.simpleName)
    }
}
