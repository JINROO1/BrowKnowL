package com.browknow.launcher.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.util.concurrent.TimeUnit

data class ShizukuLiveState(
    val installed: Boolean = false,
    val binderAlive: Boolean = false,
    val permissionGranted: Boolean = false,
    val apiVersion: Int = 13,
    val uid: Int = -1
)

/**
 * Real Shizuku SDK (dev.rikka.shizuku:api:13.1.5) bridge with binder lifecycle listeners,
 * runtime permission requests, and elevated process execution.
 */
object ShizukuBridge {
    private const val REQ_CODE_SHIZUKU = 9104
    private var initialized = false

    private val _state = MutableStateFlow(ShizukuLiveState())
    val state: StateFlow<ShizukuLiveState> = _state.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _state.update { it.copy(binderAlive = false, permissionGranted = false, uid = -1) }
    }

    private val permListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQ_CODE_SHIZUKU) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            _state.update { it.copy(permissionGranted = granted) }
            refreshStatus()
        }
    }

    fun init(context: Context) {
        if (!initialized) {
            initialized = true
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permListener)
            }
        }
        val pkgInstalled = runCatching {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        }.getOrDefault(false)
        _state.update { it.copy(installed = pkgInstalled) }
        refreshStatus()
    }

    fun refreshStatus(context: Context? = null): ShizukuLiveState {
        val pkgInstalled = context?.let { ctx ->
            runCatching {
                ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
                true
            }.getOrDefault(false)
        } ?: _state.value.installed

        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = if (alive) {
            runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        } else false
        val ver = if (alive) runCatching { Shizuku.getVersion() }.getOrDefault(13) else 13
        val uid = if (alive) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1

        val next = ShizukuLiveState(
            installed = pkgInstalled || alive,
            binderAlive = alive,
            permissionGranted = granted,
            apiVersion = ver,
            uid = uid
        )
        _state.value = next
        return next
    }

    fun requestPermission(): Pair<Boolean, String> {
        val st = refreshStatus()
        if (!st.binderAlive) {
            return false to "El servicio Shizuku no está en ejecución en este dispositivo."
        }
        if (st.permissionGranted) {
            return true to "Permiso Shizuku ya concedido (uid=${st.uid})."
        }
        return runCatching {
            Shizuku.requestPermission(REQ_CODE_SHIZUKU)
            true to "Diálogo oficial de Shizuku lanzado."
        }.getOrElse { ex ->
            false to "No se pudo solicitar permiso Shizuku: ${ex.message ?: "error"}"
        }
    }

    fun openInstallPage(context: Context): Boolean {
        return runCatching {
            val market = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/RikkaApps/Shizuku/releases")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(market)
            true
        }.getOrDefault(false)
    }

    fun execCommand(command: String, timeoutMs: Long = 10_000L): Pair<Int, String> {
        val st = refreshStatus()
        if (!st.binderAlive || !st.permissionGranted) {
            return 13 to "Shizuku no vinculado o sin permiso."
        }
        return runCatching {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            val proc = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return 124 to "Timeout ejecutando comando Shizuku (${timeoutMs}ms)"
            }
            val stdout = proc.inputStream.bufferedReader().use(BufferedReader::readText)
            val stderr = proc.errorStream.bufferedReader().use(BufferedReader::readText)
            val combined = buildString {
                if (stdout.isNotBlank()) append(stdout.trimEnd())
                if (stderr.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(stderr.trimEnd())
                }
            }.ifEmpty { "(sin salida)" }
            proc.exitValue() to combined
        }.getOrElse { ex ->
            127 to "Error ejecutando vía Shizuku binder: ${ex.message ?: ex.javaClass.simpleName}"
        }
    }
}
