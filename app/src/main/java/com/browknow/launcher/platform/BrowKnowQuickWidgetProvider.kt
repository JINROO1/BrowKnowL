package com.browknow.launcher.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.browknow.launcher.MainActivity
import com.browknow.launcher.R
import com.browknow.launcher.bridge.AppId

/**
 * Native Android AppWidget provided by BrowKnow Launcher for quick access to
 * Terminal, VNC Desktop, and Settings from any launcher (including BrowKnow's own pages).
 */
class BrowKnowQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            val views = buildViews(context)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val EXTRA_OPEN_APP = "com.browknow.launcher.EXTRA_OPEN_APP"

        fun refreshAll(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, BrowKnowQuickWidgetProvider::class.java))
                ids.forEach { id -> mgr.updateAppWidget(id, buildViews(context)) }
            }
        }

        fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.browknow_quick_widget)
            val httpUrl = LocalHttpFileServer.activeUrl.value
            val statusRaw = if (httpUrl != null) "HTTP activo · $httpUrl" else "Linux · VNC · Terminal listos"
            views.setTextViewText(R.id.bk_widget_status, AppI18n.tr(context, statusRaw))
            views.setTextViewText(R.id.bk_widget_btn_terminal, AppI18n.tr(context, "Terminal"))
            views.setTextViewText(R.id.bk_widget_btn_desktop, "VNC")
            views.setTextViewText(R.id.bk_widget_btn_settings, AppI18n.tr(context, "Ajustes"))

            views.setOnClickPendingIntent(R.id.bk_widget_btn_terminal, pendingOpen(context, AppId.TERMINAL, 101))
            views.setOnClickPendingIntent(R.id.bk_widget_btn_desktop, pendingOpen(context, AppId.DESKTOP, 102))
            views.setOnClickPendingIntent(R.id.bk_widget_btn_settings, pendingOpen(context, AppId.SETTINGS, 103))
            return views
        }

        private fun pendingOpen(context: Context, app: AppId, reqCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_APP, app.name)
            }
            return PendingIntent.getActivity(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
