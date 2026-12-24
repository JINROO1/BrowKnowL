package com.browknow.launcher.platform

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat

@Immutable
data class PermissionStatusItem(
    val id: String,
    val title: String,
    val permissionName: String,
    val granted: Boolean,
    val description: String,
    val settingsIntent: Intent?
)

object PermissionAudit {
    fun runtimePermissionsToRequest(context: Context): Array<String> {
        val required = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.READ_MEDIA_VIDEO)
                add(Manifest.permission.READ_MEDIA_AUDIO)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            add(Manifest.permission.CAMERA)
        }
        return required.filter { perm ->
            runCatching {
                ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        }.toTypedArray()
    }

    fun evaluateAll(context: Context): List<PermissionStatusItem> {
        val pkg = context.packageName
        val pkgUri = Uri.parse("package:$pkg")

        val isHome = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
            } else {
                val res = context.packageManager.resolveActivity(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                    PackageManager.MATCH_DEFAULT_ONLY
                )
                res?.activityInfo?.packageName == pkg
            }
        }.getOrDefault(false)

        val writeSettings = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        val overlay = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        val dndAccess = runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.isNotificationPolicyAccessGranted == true
        }.getOrDefault(false)
        val installUnknown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else true

        val usageStats = runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return@runCatching false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), pkg)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), pkg)
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)

        val notifListener = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?.contains(pkg) == true
        }.getOrDefault(false)

        val postNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else true

        val location = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        val btConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else true

        val camera = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        val allFilesAccess = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Environment.isExternalStorageManager()
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        }.getOrDefault(false)

        val mediaReadGranted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        }.getOrDefault(false)

        val allFilesIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkgUri)
            }.getOrElse { Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION) }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
        }

        val homeRoleIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.getSystemService(RoleManager::class.java)?.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }.getOrNull() ?: Intent(Settings.ACTION_HOME_SETTINGS)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }

        val fgsRunning = RealNotificationBus.serviceRunning.value

        return listOf(
            PermissionStatusItem(
                id = "all_files",
                title = "Acceso a todos los archivos",
                permissionName = "MANAGE_EXTERNAL_STORAGE",
                granted = allFilesAccess,
                description = "Permite al gestor de archivos, terminal, descargas y capturas leer y guardar directamente en /sdcard, DCIM, Pictures, Movies y Download.",
                settingsIntent = allFilesIntent
            ),
            PermissionStatusItem(
                id = "media_access",
                title = "Fotos, videos y música",
                permissionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "READ_MEDIA_*" else "READ_EXTERNAL_STORAGE",
                granted = mediaReadGranted || allFilesAccess,
                description = "Muestra tus fotos, capturas, videos y audio reales en Galería y Música.",
                settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
            ),
            PermissionStatusItem(
                id = "role_home",
                title = "Launcher predeterminado",
                permissionName = "RoleManager.ROLE_HOME",
                granted = isHome,
                description = "Permite que BrowKnow sea tu pantalla de inicio real al pulsar Home.",
                settingsIntent = homeRoleIntent
            ),
            PermissionStatusItem(
                id = "write_settings",
                title = "Modificar ajustes del sistema",
                permissionName = "WRITE_SETTINGS",
                granted = writeSettings,
                description = "Control real de brillo, rotación automática y tiempo de espera.",
                settingsIntent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkgUri)
            ),
            PermissionStatusItem(
                id = "notif_listener",
                title = "Acceso a notificaciones reales",
                permissionName = "BIND_NOTIFICATION_LISTENER_SERVICE",
                granted = notifListener,
                description = "Muestra avisos reales del teléfono en el panel rápido y widget.",
                settingsIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            ),
            PermissionStatusItem(
                id = "dnd_policy",
                title = "Política No molestar",
                permissionName = "ACCESS_NOTIFICATION_POLICY",
                granted = dndAccess,
                description = "Alterna el modo No molestar del sistema.",
                settingsIntent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            ),
            PermissionStatusItem(
                id = "usage_stats",
                title = "Estadísticas de uso (Recientes)",
                permissionName = "PACKAGE_USAGE_STATS",
                granted = usageStats,
                description = "Necesario en Android para consultar apps recientes reales.",
                settingsIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            ),
            PermissionStatusItem(
                id = "install_packages",
                title = "Instalar paquetes externos",
                permissionName = "REQUEST_INSTALL_PACKAGES",
                granted = installUnknown,
                description = "Requerido para instalar Shizuku u otros APKs desde sideload.",
                settingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pkgUri)
                } else Intent(Settings.ACTION_SECURITY_SETTINGS)
            ),
            PermissionStatusItem(
                id = "overlay",
                title = "Mostrar sobre otras apps",
                permissionName = "SYSTEM_ALERT_WINDOW",
                granted = overlay,
                description = "Permite HUD flotantes y ventanas auxiliares sobre otras apps.",
                settingsIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri)
            ),
            PermissionStatusItem(
                id = "post_notif",
                title = "Publicar notificaciones",
                permissionName = "POST_NOTIFICATIONS",
                granted = postNotif,
                description = "Requerido en Android 13–16 para progreso y servicio en primer plano.",
                settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
            ),
            PermissionStatusItem(
                id = "location",
                title = "Ubicación",
                permissionName = "ACCESS_FINE_LOCATION",
                granted = location,
                description = "Lectura de estado Wi-Fi/SSID y controles de conectividad.",
                settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
            ),
            PermissionStatusItem(
                id = "bt_connect",
                title = "Bluetooth cercano",
                permissionName = "BLUETOOTH_CONNECT",
                granted = btConnect,
                description = "Acceso a radios Bluetooth en Android 12–16.",
                settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
            ),
            PermissionStatusItem(
                id = "camera",
                title = "Cámara",
                permissionName = "CAMERA",
                granted = camera,
                description = "Opcional para visor; la linterna funciona sin este permiso.",
                settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
            ),
            PermissionStatusItem(
                id = "fgs_service",
                title = "Servicio en primer plano (specialUse)",
                permissionName = "FOREGROUND_SERVICE_SPECIAL_USE",
                granted = fgsRunning,
                description = "Mantiene vivo el puente del contenedor Debian / Shizuku.",
                settingsIntent = null
            )
        )
    }
}
