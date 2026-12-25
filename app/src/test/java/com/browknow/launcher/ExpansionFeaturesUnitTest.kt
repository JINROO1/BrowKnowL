package com.browknow.launcher

import android.content.Context
import android.os.PowerManager
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.DebianPkg
import com.browknow.launcher.platform.DesktopEnvironment
import com.browknow.launcher.platform.GlobalSearchEngine
import com.browknow.launcher.platform.GlobalSearchKind
import com.browknow.launcher.platform.HomeGestureAction
import com.browknow.launcher.platform.HomeGestureConfig
import com.browknow.launcher.platform.HomeGridConfig
import com.browknow.launcher.platform.HomePage
import com.browknow.launcher.platform.HostedAppWidget
import com.browknow.launcher.platform.InstalledAndroidApp
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LinuxAudioBridge
import com.browknow.launcher.platform.LinuxShortcut
import com.browknow.launcher.platform.LinuxShortcutKind
import com.browknow.launcher.platform.PerformanceProfile
import com.browknow.launcher.platform.PerformanceTuner
import com.browknow.launcher.platform.PowerTelemetry
import com.browknow.launcher.platform.RfbVncClient
import com.browknow.launcher.platform.RootfsMaintenance
import com.browknow.launcher.platform.TerminalSnippet
import com.browknow.launcher.platform.VncHardwareInput
import com.browknow.launcher.platform.VncLaunchScriptBuilder
import com.browknow.launcher.platform.VncProfile
import com.browknow.launcher.platform.VncProfilesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExpansionFeaturesUnitTest {

    @Test
    fun expansionStoreRoundTripsAllEntitiesAndExcludesPasswords() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val pages = listOf(HomePage("page_0", "Principal"), HomePage("page_1", "Widgets"))
        val widgets = listOf(HostedAppWidget(42, "page_1", "com.android.deskclock", "ClockWidget", "Reloj", 220))
        val shortcuts = listOf(
            LinuxShortcut("sc_1", "XFCE", LinuxShortcutKind.VNC_PROFILE, "prof_local", "page_1"),
            LinuxShortcut("sc_2", "Update", LinuxShortcutKind.LINUX_CMD, "apt-get update", "page_0")
        )
        val gestures = HomeGestureConfig(
            swipeUp = HomeGestureAction.GLOBAL_SEARCH,
            swipeDown = HomeGestureAction.SHADE,
            doubleTap = HomeGestureAction.TERMINAL
        )
        val grid = HomeGridConfig(columns = 5, iconSizeDp = 46, showLabels = false)
        val snippets = listOf(TerminalSnippet("custom_1", "HT", "htop"))
        val vncProfiles = listOf(
            VncProfile(
                id = "prof_test",
                label = "Debian Lab",
                host = "127.0.0.1",
                port = 5901,
                resolution = "1280x720",
                isLocal = true
            )
        )

        LauncherExpansionStore.savePages(ctx, pages)
        LauncherExpansionStore.saveHostedWidgets(ctx, widgets)
        LauncherExpansionStore.saveShortcuts(ctx, shortcuts)
        LauncherExpansionStore.saveGestures(ctx, gestures)
        LauncherExpansionStore.saveGrid(ctx, grid)
        LauncherExpansionStore.saveSnippets(ctx, snippets)
        LauncherExpansionStore.savePerformanceProfile(ctx, PerformanceProfile.BALANCED)
        LauncherExpansionStore.saveLinuxAudioEnabled(ctx, true)
        LauncherExpansionStore.saveVncFgsEnabled(ctx, false)
        VncProfilesStore.save(ctx, vncProfiles)

        assertEquals(pages, LauncherExpansionStore.loadPages(ctx))
        assertEquals(widgets, LauncherExpansionStore.loadHostedWidgets(ctx))
        assertEquals(shortcuts, LauncherExpansionStore.loadShortcuts(ctx))
        assertEquals(gestures, LauncherExpansionStore.loadGestures(ctx))
        assertEquals(grid, LauncherExpansionStore.loadGrid(ctx))
        assertEquals(snippets, LauncherExpansionStore.loadSnippets(ctx))
        assertEquals(PerformanceProfile.BALANCED, LauncherExpansionStore.loadPerformanceProfile(ctx))
        assertTrue(LauncherExpansionStore.loadLinuxAudioEnabled(ctx))
        assertFalse(LauncherExpansionStore.loadVncFgsEnabled(ctx))

        val exported = LauncherExpansionStore.exportAllToJson(ctx)
        assertFalse("JSON backup must never contain password fields", exported.contains("\"password\""))
        assertTrue(exported.contains("Debian Lab"))
        assertTrue(exported.contains("Widgets"))

        // Clear and re-import
        LauncherExpansionStore.savePages(ctx, listOf(HomePage("page_0", "Reset")))
        LauncherExpansionStore.saveGrid(ctx, HomeGridConfig())
        val imported = LauncherExpansionStore.importAllFromJson(ctx, exported)
        assertTrue(imported.isSuccess)
        assertEquals(pages, LauncherExpansionStore.loadPages(ctx))
        assertEquals(grid, LauncherExpansionStore.loadGrid(ctx))
        assertEquals(PerformanceProfile.BALANCED, LauncherExpansionStore.loadPerformanceProfile(ctx))
    }

    @Test
    fun performanceTunerAdaptsToThermalAndBatteryState() {
        val eco = PerformanceTuner.recommendVncTuning(PerformanceProfile.ECO, PowerTelemetry(100, true, 0))
        assertEquals(0.5f, eco.scaleFactor, 0.001f)
        assertEquals(20, eco.targetFps)

        val perf = PerformanceTuner.recommendVncTuning(PerformanceProfile.PERFORMANCE, PowerTelemetry(10, false, 0))
        assertEquals(1.0f, perf.scaleFactor, 0.001f)
        assertEquals(60, perf.targetFps)

        val autoHot = PerformanceTuner.recommendVncTuning(
            PerformanceProfile.AUTO,
            PowerTelemetry(80, false, PowerManager.THERMAL_STATUS_SEVERE)
        )
        assertEquals(0.5f, autoHot.scaleFactor, 0.001f)

        val autoLow = PerformanceTuner.recommendVncTuning(PerformanceProfile.AUTO, PowerTelemetry(12, false, 0))
        assertEquals(0.5f, autoLow.scaleFactor, 0.001f)

        val autoModerate = PerformanceTuner.recommendVncTuning(PerformanceProfile.AUTO, PowerTelemetry(25, false, 0))
        assertEquals(0.75f, autoModerate.scaleFactor, 0.001f)

        val autoChargingLow = PerformanceTuner.recommendVncTuning(PerformanceProfile.AUTO, PowerTelemetry(10, true, 0))
        assertEquals(1.0f, autoChargingLow.scaleFactor, 0.001f)
    }

    @Test
    fun globalSearchRanksExactMatchesAndFiltersHiddenApps() {
        val deviceApps = listOf(
            InstalledAndroidApp("org.mozilla.firefox", "Firefox", null),
            InstalledAndroidApp("com.secret.app", "SecretApp", null)
        )
        val pkgs = listOf(DebianPkg("firefox-esr", "128", 45f, "Red", "Web browser", deps = 4, installed = false))
        val vnc = listOf(VncProfile("v1", "Firefox VNC", "127.0.0.1", 5901, "1280x720", isLocal = true))
        val shortcuts = listOf(LinuxShortcut("s1", "Run Firefox", LinuxShortcutKind.LINUX_CMD, "firefox"))
        val snippets = listOf(TerminalSnippet("sn1", "Open Firefox", "firefox &"))
        val pages = listOf(HomePage("p1", "Principal"), HomePage("p2", "Navegación Firefox"))

        val results = GlobalSearchEngine.search(
            query = "firefox",
            deviceApps = deviceApps,
            hiddenDeviceApps = setOf("com.secret.app"),
            hiddenInternalApps = setOf(AppId.CALC),
            packages = pkgs,
            vncProfiles = vnc,
            shortcuts = shortcuts,
            snippets = snippets,
            pages = pages
        )
        assertTrue(results.isNotEmpty())
        assertEquals(GlobalSearchKind.ANDROID_APP, results.first().kind)
        assertEquals("Firefox", results.first().title)
        assertTrue(results.any { it.kind == GlobalSearchKind.LINUX_PKG })
        assertTrue(results.any { it.kind == GlobalSearchKind.VNC_PROFILE })
        assertTrue(results.any { it.kind == GlobalSearchKind.SHORTCUT })
        assertTrue(results.any { it.kind == GlobalSearchKind.SNIPPET })
        assertTrue(results.any { it.kind == GlobalSearchKind.HOME_PAGE })

        val hidden = GlobalSearchEngine.search(
            query = "secret",
            deviceApps = deviceApps,
            hiddenDeviceApps = setOf("com.secret.app"),
            hiddenInternalApps = emptySet(),
            packages = emptyList(),
            vncProfiles = emptyList(),
            shortcuts = emptyList(),
            snippets = emptyList(),
            pages = emptyList()
        )
        assertTrue(hidden.isEmpty())
    }

    @Test
    fun hardwareKeyboardMapsSpecialKeysAndCharacters() {
        assertEquals(RfbVncClient.KEY_RETURN, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_ENTER))
        assertEquals(RfbVncClient.KEY_ESCAPE, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_ESCAPE))
        assertEquals(RfbVncClient.KEY_BACKSPACE, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_DEL))
        assertEquals(RfbVncClient.KEY_DELETE, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_FORWARD_DEL))
        assertEquals(RfbVncClient.KEY_TAB, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_TAB))
        assertEquals(RfbVncClient.KEY_UP, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(RfbVncClient.KEY_CTRL_L, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_CTRL_LEFT))
        assertEquals(RfbVncClient.fKeySym(5), VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_F5))
        assertEquals('a'.code, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_A))
        assertEquals('7'.code, VncHardwareInput.androidKeyCodeToKeySym(KeyEvent.KEYCODE_7))
        assertEquals('€'.code + 0x01000000, VncHardwareInput.androidKeyCodeToKeySym(0, '€'.code))
    }

    @Test
    fun audioSnippetAndVncStartScriptExposePulsePorts() {
        val snippet = LinuxAudioBridge.buildPulseAudioStartSnippet()
        assertTrue(snippet.contains("4713"))
        assertTrue(snippet.contains("4714"))
        assertTrue(snippet.contains("PULSE_SERVER"))

        val scriptWithAudio = VncLaunchScriptBuilder.buildStartScript(
            env = DesktopEnvironment.XFCE4,
            resolution = "1080x2400",
            enableAudio = true
        )
        assertTrue(scriptWithAudio.contains("PULSE_SERVER=127.0.0.1:4713"))
        assertTrue(scriptWithAudio.contains("module-simple-protocol-tcp"))

        val scriptWithoutAudio = VncLaunchScriptBuilder.buildStartScript(
            env = DesktopEnvironment.XFCE4,
            resolution = "1080x2400",
            enableAudio = false
        )
        assertFalse(scriptWithoutAudio.contains("module-simple-protocol-tcp"))
    }

    @Test
    fun gzipCompressionRoundTripsCleanly() {
        val original = "browknow-rootfs-snapshot-check-12345".toByteArray(Charsets.UTF_8)
        val compressed = RootfsMaintenance.compressTextToGzip(original)
        val restored = GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
        assertEquals(String(original, Charsets.UTF_8), String(restored, Charsets.UTF_8))
    }

    @Test
    fun homeWidgetPageIdPersistenceRoundTripsAndPreservesDefaults() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val persistence = com.browknow.launcher.state.LauncherPersistence(ctx)
        val widgets = listOf(
            com.browknow.launcher.bridge.HomeWidgetConfig(
                id = "w1",
                type = com.browknow.launcher.bridge.HomeWidgetType.CLOCK_SEARCH,
                enabled = true,
                halfWidth = false,
                pageId = "page_0"
            ),
            com.browknow.launcher.bridge.HomeWidgetConfig(
                id = "w2",
                type = com.browknow.launcher.bridge.HomeWidgetType.CORE_ENGINE,
                enabled = true,
                halfWidth = true,
                pageId = "page_widgets"
            )
        )
        persistence.saveWidgets(widgets)
        val loaded = persistence.loadWidgets()
        assertEquals(2, loaded?.size ?: 0)
        assertEquals("page_0", loaded?.get(0)?.pageId ?: "")
        assertEquals("page_widgets", loaded?.get(1)?.pageId ?: "")
        assertTrue(loaded?.get(1)?.halfWidth == true)
    }

    @Test
    fun terminalSessionModeEnumIncludesChrootAndStorageBinds() {
        val chrootMode = com.browknow.launcher.bridge.TerminalSessionMode.valueOf("CHROOT")
        assertEquals("Linux chroot", chrootMode.label)
        assertEquals("chroot", chrootMode.badge)
        assertEquals("#λ", chrootMode.symbol)

        val snippets = com.browknow.launcher.platform.defaultTerminalSnippets()
        assertTrue(snippets.any { it.label == "bash script" })
        assertTrue(snippets.any { it.label == "cd /sdcard" })

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dummyRootfs = com.browknow.launcher.platform.BrowKnowNative.rootfsDir(ctx)
        com.browknow.launcher.platform.BrowKnowNative.prepareRootfsMountPoints(dummyRootfs)
        assertTrue(java.io.File(dummyRootfs, "sdcard").exists())
        assertTrue(java.io.File(dummyRootfs, "storage/emulated/0").exists())

        // Create fake bash inside dummyRootfs to test command builder
        val fakeBash = java.io.File(dummyRootfs, "bin/bash").apply {
            parentFile?.mkdirs()
            writeText("#!/bin/sh\nexit 0\n")
        }
        val chrootCmd = com.browknow.launcher.platform.BrowKnowNative.buildChrootCommand(
            context = ctx,
            innerCommand = "ls -la",
            cwd = "/sdcard"
        )
        assertTrue(chrootCmd != null)
        assertEquals("su", chrootCmd?.get(0))
        assertEquals("-c", chrootCmd?.get(1))
        assertTrue(chrootCmd?.get(2)?.contains("chroot") == true)
        assertTrue(chrootCmd?.get(2)?.contains("/sdcard") == true)
        assertTrue(chrootCmd?.get(2)?.contains("/storage") == true)
    }
}
