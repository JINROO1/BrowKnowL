package com.browknow.launcher.state

import androidx.compose.runtime.Immutable
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.DebianPkg
import com.browknow.launcher.bridge.DeviceCaps
import com.browknow.launcher.bridge.DiagProbe
import com.browknow.launcher.bridge.DiagnosticsEngine
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.EnginePhase
import com.browknow.launcher.bridge.FsNode
import com.browknow.launcher.bridge.LauncherConfig
import com.browknow.launcher.bridge.MessageThread
import com.browknow.launcher.bridge.MigrateStep
import com.browknow.launcher.bridge.MusicTrack
import com.browknow.launcher.bridge.NoteItem
import com.browknow.launcher.bridge.NotificationItem
import com.browknow.launcher.bridge.PhoneState
import com.browknow.launcher.bridge.PhotoItem
import com.browknow.launcher.bridge.PrivilegeState
import com.browknow.launcher.bridge.SavedPkgView
import com.browknow.launcher.bridge.SeedData
import com.browknow.launcher.bridge.SysProcess
import com.browknow.launcher.bridge.SysService
import com.browknow.launcher.bridge.TelemetrySample
import com.browknow.launcher.bridge.TerminalLine
import com.browknow.launcher.bridge.TerminalSession
import com.browknow.launcher.bridge.TerminalSessionMode
import com.browknow.launcher.bridge.ToastItem
import com.browknow.launcher.bridge.computePrivilegeState

@Immutable
data class LauncherUiState(
    val config: LauncherConfig = LauncherConfig(),
    val caps: DeviceCaps = DeviceCaps(),
    val engine: Engine = Engine.PROOT,
    val engineRunning: Boolean = true,
    val enginePhase: EnginePhase = EnginePhase.RUNNING,
    val migrationSteps: List<MigrateStep> = emptyList(),
    val migrationLog: List<String> = emptyList(),
    val uptimeSec: Long = 1482,
    val clockTime: String = "09:41",
    val clockDate: String = "Jue, 24 dic",
    val phone: PhoneState = PhoneState(),
    val packages: List<DebianPkg> = SeedData.packages,
    val savedPkgViews: List<SavedPkgView> = listOf(
        SavedPkgView("v1", "Requieren root", "", "Todas", 2),
        SavedPkgView("v2", "Actualizables", "", "Actualizar", -1)
    ),
    val fsNodes: List<FsNode> = SeedData.fsNodes,
    val currentPath: String = "/home/browknow",
    val processes: List<SysProcess> = SeedData.processes,
    val services: List<SysService> = SeedData.services,
    val telemetryHistory: List<TelemetrySample> = List(24) { idx ->
        TelemetrySample(
            cpuCores = listOf(18f + (idx % 7) * 2f, 24f + (idx % 5) * 3f, 12f + (idx % 4) * 2f, 15f + (idx % 6) * 2f),
            ramUsedMb = 3120f + (idx % 6) * 80f,
            ramCacheMb = 940f + (idx % 4) * 40f,
            netDownKbps = 420f + (idx % 5) * 140f,
            netUpKbps = 110f + (idx % 3) * 65f,
            tempC = 36.2f + (idx % 4) * 0.4f
        )
    },
    val telemetryPaused: Boolean = false,
    val telemetryIntervalMs: Long = 1000L,
    val probes: List<DiagProbe> = DiagnosticsEngine.initialProbes(),
    val notifications: List<NotificationItem> = SeedData.notifications,
    val dockApps: List<AppId> = SeedData.initialDock,
    val homeApps: List<AppId> = SeedData.initialHomeApps,
    val recentApps: List<AppId> = listOf(AppId.ENGINE, AppId.TERMINAL, AppId.PACKAGES, AppId.SETTINGS),
    val activeApp: AppId? = null,
    val splitSecondaryApp: AppId? = null,
    val splitRatio: Float = 0.5f,
    val locked: Boolean = false,
    val shadeOpen: Boolean = false,
    val drawerOpen: Boolean = false,
    val recentsOpen: Boolean = false,
    val paletteOpen: Boolean = false,
    val studioOpen: Boolean = false,
    val contextMenuApp: AppId? = null,
    val elevationModalPkg: DebianPkg? = null,
    val showShizukuPermDialog: Boolean = false,
    val showRootDialog: Boolean = false,
    val shizukuBusy: Boolean = false,
    val shizukuStatusMsg: String = "",
    val pendingInstallPkg: String? = null,
    val toasts: List<ToastItem> = emptyList(),
    val terminalLines: List<TerminalLine> = listOf(
        TerminalLine(1L, "BrowKnow Terminal · Shell real", "info"),
        TerminalLine(2L, "Usa + para abrir sesiones (sh / root / linux) o 'help'.", "out")
    ),
    val terminalHistory: List<String> = listOf("ls", "uname -a", "id", "df -h", "help"),
    val terminalCwd: String = "/",
    val terminalSessions: List<TerminalSession> = listOf(
        TerminalSession(
            id = "sess_1",
            title = "sh 1",
            mode = TerminalSessionMode.ANDROID,
            cwd = "/storage/emulated/0",
            lines = listOf(
                TerminalLine(1L, "BrowKnow Terminal · Shell real", "info"),
                TerminalLine(2L, "Usa + para más sesiones (sh / root / linux) o 'help'.", "out")
            ),
            history = listOf("ls", "uname -a", "id", "df -h", "help"),
            ptyAlive = true
        )
    ),
    val activeTerminalSessionId: String = "sess_1",
    val fsClipboard: Pair<String, Boolean>? = null, // path to isCut
    val fsShowHidden: Boolean = false,
    val notes: List<NoteItem> = SeedData.notes,
    val photos: List<PhotoItem> = SeedData.photos,
    val tracks: List<MusicTrack> = SeedData.tracks,
    val currentTrackIndex: Int = 0,
    val musicPlaying: Boolean = false,
    val musicProgressSec: Float = 38f,
    val threads: List<MessageThread> = SeedData.threads,
    val browserIndex: Int = 0,
    val calcHistory: List<String> = listOf("16384 / 4096 = 4", "84 + 16 = 100"),
    val stopwatchRunning: Boolean = false,
    val stopwatchMs: Long = 0L,
    val stopwatchLaps: List<Long> = emptyList(),
    val settingsTab: Int = 0,
    val engineTab: Int = 0,
    val exportedJsonPreview: String? = null,
    val predictiveBackHint: Float = 0f,
    val realDevice: com.browknow.launcher.platform.RealDeviceSnapshot? = null,
    val installedApps: List<com.browknow.launcher.platform.InstalledAndroidApp> = emptyList(),
    val realRecentApps: List<com.browknow.launcher.platform.RecentDeviceUsageApp> = emptyList(),
    val realFsPath: String = "",
    val realFsNodes: List<FsNode> = emptyList(),
    val realFsRoots: List<Pair<String, String>> = emptyList(),
    val realFsReadable: Boolean = true,
    val widgets: List<com.browknow.launcher.bridge.HomeWidgetConfig> = com.browknow.launcher.bridge.DefaultWidgets.list(),
    val widgetConfigOpen: Boolean = false,
    val customWallpaperBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    val realNotifications: List<com.browknow.launcher.platform.RealDeviceNotification> = emptyList(),
    val notifListenerConnected: Boolean = false,
    val fgsRunning: Boolean = false,
    val permissions: List<com.browknow.launcher.platform.PermissionStatusItem> = emptyList(),
    val distroCatalog: List<com.browknow.launcher.platform.DistroCatalogItem> = emptyList(),
    val distroInstall: com.browknow.launcher.platform.DistroInstallState = com.browknow.launcher.platform.DistroInstallState(),
    val installedDistroMeta: com.browknow.launcher.platform.InstalledDistroMeta? = null,
    val onboardingVisible: Boolean = true,
    val onboardingStep: Int = 0,
    val aptBusy: Boolean = false,
    val aptLog: List<String> = emptyList(),
    val thermalZones: List<com.browknow.launcher.platform.ThermalReading> = emptyList(),
    val pinnedDeviceApps: List<String> = emptyList(),
    val hiddenInternalApps: Set<AppId> = emptySet(),
    val hiddenDeviceApps: Set<String> = emptySet(),
    val folders: List<com.browknow.launcher.bridge.HomeFolder> = emptyList(),
    val openFolderId: String? = null,
    val biometricLockedApps: Set<AppId> = emptySet(),
    val biometricUnlockEnabled: Boolean = false
) {
    val activeTerminalSession: TerminalSession
        get() = terminalSessions.firstOrNull { it.id == activeTerminalSessionId } ?: terminalSessions.first()

    val privilege: PrivilegeState
        get() = computePrivilegeState(caps, engine)

    val unreadMessagesCount: Int
        get() = threads.sumOf { it.unread }

    val availableUpdatesCount: Int
        get() = packages.count { it.installed && it.newVer != null }

    val usedStorageGb: Float
        get() = realDevice?.storageUsedGb
            ?: (4.2f + packages.filter { it.installed }.sumOf { it.sizeMb.toDouble() }.toFloat() / 1024f)

    val totalStorageGb: Float
        get() = realDevice?.storageTotalGb ?: 32f
}
