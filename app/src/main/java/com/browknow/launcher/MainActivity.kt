package com.browknow.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.platform.BrowKnowQuickWidgetProvider
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.shell.BrowKnowRoot

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installCrashRecorder()
        super.onCreate(savedInstanceState)
        handleWidgetDeepLink(intent)
        enableEdgeToEdge()
        setContent {
            BrowKnowRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetDeepLink(intent)
    }

    private fun handleWidgetDeepLink(intent: Intent?) {
        val raw = intent?.getStringExtra(BrowKnowQuickWidgetProvider.EXTRA_OPEN_APP) ?: return
        runCatching { AppId.valueOf(raw) }.getOrNull()?.let { app ->
            LauncherExpansionStore.requestOpenApp(app)
            intent.removeExtra(BrowKnowQuickWidgetProvider.EXTRA_OPEN_APP)
        }
    }

    private fun installCrashRecorder() {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is CrashRecorderHandler) return
        Thread.setDefaultUncaughtExceptionHandler(CrashRecorderHandler(applicationContext.filesDir, current))
    }

    private class CrashRecorderHandler(
        private val filesDir: java.io.File,
        private val previous: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            runCatching {
                java.io.File(filesDir, "last_crash.txt").writeText(
                    "Thread: ${t.name}\n${android.util.Log.getStackTraceString(e)}"
                )
            }
            previous?.uncaughtException(t, e)
        }
    }
}
