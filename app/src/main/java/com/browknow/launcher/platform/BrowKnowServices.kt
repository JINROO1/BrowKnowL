package com.browknow.launcher.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.browknow.launcher.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RealDeviceNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val timeLabel: String
)

object RealNotificationBus {
    private val _notifications = MutableStateFlow<List<RealDeviceNotification>>(emptyList())
    val notifications: StateFlow<List<RealDeviceNotification>> = _notifications.asStateFlow()

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    private val _vncStopSignal = MutableStateFlow(0L)
    val vncStopSignal: StateFlow<Long> = _vncStopSignal.asStateFlow()

    fun setServiceRunning(running: Boolean) { _serviceRunning.value = running }
    fun setListenerConnected(connected: Boolean) { _listenerConnected.value = connected }
    fun updateNotifications(list: List<RealDeviceNotification>) { _notifications.value = list }
    fun emitVncStop() { _vncStopSignal.value = System.currentTimeMillis() }
}

class BrowKnowForegroundService : Service() {
    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            RealNotificationBus.setServiceRunning(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP_VNC) {
            RealNotificationBus.emitVncStop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            RealNotificationBus.setServiceRunning(false)
            return START_NOT_STICKY
        }
        val title = intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
            ?: AppI18n.tr(this, "BrowKnow Launcher activo")
        val body = intent?.getStringExtra(EXTRA_BODY)?.takeIf { it.isNotBlank() }
            ?: AppI18n.tr(this, "Puente de ejecución y servicios del contenedor en espera")
        val vncMode = intent?.getBooleanExtra(EXTRA_VNC_MODE, false) == true

        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, BrowKnowForegroundService::class.java).apply {
                action = if (vncMode) ACTION_STOP_VNC else ACTION_STOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                AppI18n.tr(this, if (vncMode) "Detener X11" else "Detener"),
                stopIntent
            )
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notification)
            }
            RealNotificationBus.setServiceRunning(true)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        RealNotificationBus.setServiceRunning(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "BrowKnow Runtime Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = AppI18n.tr(this@BrowKnowForegroundService, "Servicio persistente para puente Debian/Shizuku")
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    companion object {
        const val CHANNEL_ID = "browknow_runtime_channel"
        const val NOTIF_ID = 4201
        const val ACTION_STOP = "com.aistudio.browknow.ACTION_STOP_SERVICE"
        const val ACTION_STOP_VNC = "com.aistudio.browknow.ACTION_STOP_VNC"
        const val EXTRA_TITLE = "bk_title"
        const val EXTRA_BODY = "bk_body"
        const val EXTRA_VNC_MODE = "bk_vnc_mode"

        fun start(context: Context, title: String? = null, body: String? = null, vncMode: Boolean = false) {
            val intent = Intent(context, BrowKnowForegroundService::class.java).apply {
                if (title != null) putExtra(EXTRA_TITLE, title)
                if (body != null) putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_VNC_MODE, vncMode)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BrowKnowForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}

class BrowKnowNotificationListener : NotificationListenerService() {
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onListenerConnected() {
        super.onListenerConnected()
        RealNotificationBus.setListenerConnected(true)
        refreshActive()
    }

    override fun onListenerDisconnected() {
        RealNotificationBus.setListenerConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActive()
    }

    private fun refreshActive() {
        runCatching {
            val items = (activeNotifications ?: emptyArray())
                .filter { it.packageName != packageName && !it.isOngoing }
                .take(20)
                .map { sbn ->
                    val extras = sbn.notification.extras
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                        ?: sbn.packageName.substringAfterLast('.')
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                        ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
                        ?: ""
                    RealDeviceNotification(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        title = title,
                        text = text,
                        timeLabel = timeFmt.format(Date(sbn.postTime))
                    )
                }
            RealNotificationBus.updateNotifications(items)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            // Note: ADB-mode Shizuku dies on reboot; only notify/prepare safely without violating Android 15 boot FGS limits.
            RealNotificationBus.setServiceRunning(false)
        }
    }
}
