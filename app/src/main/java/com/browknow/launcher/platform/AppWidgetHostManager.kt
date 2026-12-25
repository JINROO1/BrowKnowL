package com.browknow.launcher.platform

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

@Immutable
data class AvailableWidgetProvider(
    val info: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val packageName: String,
    val providerClass: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val icon: ImageBitmap?
)

/**
 * Manages Android's real AppWidgetHost so the user can place interactive widgets
 * from ALL installed apps on any Home screen page.
 */
class AppWidgetHostManager(private val context: Context) {
    val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(context.applicationContext)
    }.getOrNull()

    val appWidgetHost: AppWidgetHost? = runCatching {
        AppWidgetHost(context.applicationContext, HOST_ID)
    }.getOrNull()

    @Volatile private var listening = false

    fun startListening() {
        if (listening) return
        runCatching {
            appWidgetHost?.startListening()
            listening = true
        }
    }

    fun stopListening() {
        if (!listening) return
        runCatching {
            appWidgetHost?.stopListening()
            listening = false
        }
    }

    fun allocateWidgetId(): Int = runCatching {
        appWidgetHost?.allocateAppWidgetId() ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId <= 0) return
        runCatching { appWidgetHost?.deleteAppWidgetId(appWidgetId) }
    }

    fun bindIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean = runCatching {
        appWidgetManager?.bindAppWidgetIdIfAllowed(appWidgetId, provider) ?: false
    }.getOrDefault(false)

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }

    fun createConfigureIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent? {
        val cfg = info.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = cfg
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun findProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? = runCatching {
        appWidgetManager?.getAppWidgetInfo(appWidgetId)
    }.getOrNull()

    fun createHostView(hostContext: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? =
        runCatching {
            appWidgetHost?.createView(hostContext, appWidgetId, info)?.apply {
                setAppWidget(appWidgetId, info)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            }
        }.getOrNull()

    fun listInstalledProviders(): List<AvailableWidgetProvider> {
        val mgr = appWidgetManager ?: return emptyList()
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val raw = runCatching { mgr.installedProviders }.getOrDefault(emptyList())
        return raw.mapNotNull { info ->
            val provider = info.provider ?: return@mapNotNull null
            val appLabel = runCatching {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(provider.packageName, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(provider.packageName, 0)
                }
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(provider.packageName.substringAfterLast('.'))
            val widgetLabel = runCatching { info.loadLabel(pm).orEmpty() }
                .getOrDefault("")
                .ifBlank { appLabel }
            val icon = runCatching {
                val drawable = info.loadIcon(context, context.resources.displayMetrics.densityDpi)
                    ?: pm.getApplicationIcon(provider.packageName)
                drawable.toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
            val minW = (info.minWidth / density).toInt().coerceAtLeast(40)
            val minH = (info.minHeight / density).toInt().coerceAtLeast(40)
            AvailableWidgetProvider(
                info = info,
                appLabel = appLabel,
                widgetLabel = widgetLabel,
                packageName = provider.packageName,
                providerClass = provider.className,
                minWidthDp = minW,
                minHeightDp = minH,
                icon = icon
            )
        }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
    }

    companion object {
        const val HOST_ID = 2048
    }
}
