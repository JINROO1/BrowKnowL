package com.browknow.launcher.shell

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.drawToBitmap
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.browknow.launcher.apps.AppWindowFrame
import com.browknow.launcher.apps.BrowserApp
import com.browknow.launcher.apps.CalcApp
import com.browknow.launcher.apps.CameraApp
import com.browknow.launcher.apps.ClockApp
import com.browknow.launcher.apps.EngineApp
import com.browknow.launcher.apps.FilesApp
import com.browknow.launcher.apps.GalleryApp
import com.browknow.launcher.apps.LinuxDesktopApp
import com.browknow.launcher.apps.MessagesApp
import com.browknow.launcher.apps.MonitorApp
import com.browknow.launcher.apps.MusicApp
import com.browknow.launcher.apps.NotesApp
import com.browknow.launcher.apps.PackagesApp
import com.browknow.launcher.apps.SessionApp
import com.browknow.launcher.apps.SettingsApp
import com.browknow.launcher.apps.ShizukuApp
import com.browknow.launcher.apps.TerminalApp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.design.BrowKnowWallpaper
import com.browknow.launcher.design.ToastHost
import com.browknow.launcher.design.accentColorFor
import com.browknow.launcher.layout.BkPosture
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.layout.computeAdaptiveMetrics
import com.browknow.launcher.platform.AndroidSystemBridge
import com.browknow.launcher.platform.AppI18n
import com.browknow.launcher.platform.BiometricHelper
import com.browknow.launcher.platform.LauncherExpansionStore
import com.browknow.launcher.platform.LocalResolvedLanguage
import com.browknow.launcher.platform.PermissionAudit
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.state.LauncherViewModel
import com.browknow.launcher.state.addCalcHistory
import com.browknow.launcher.state.applyCustomWallpaperToSystem
import com.browknow.launcher.state.cancelDistroDownload
import com.browknow.launcher.state.capturePhoto
import com.browknow.launcher.state.chmodRealFsNode
import com.browknow.launcher.state.clearCustomWallpaper
import com.browknow.launcher.state.clearFsClipboard
import com.browknow.launcher.state.clearTerminalSession
import com.browknow.launcher.state.closeTerminalSession
import com.browknow.launcher.state.completeOnboarding
import com.browknow.launcher.state.createHomeFolder
import com.browknow.launcher.state.createRealFileNode
import com.browknow.launcher.state.createRealFolder
import com.browknow.launcher.state.deleteHomeFolder
import com.browknow.launcher.state.deleteNote
import com.browknow.launcher.state.deletePhoto
import com.browknow.launcher.state.deletePkgView
import com.browknow.launcher.state.deleteRealFsNode
import com.browknow.launcher.state.dismissElevationModal
import com.browknow.launcher.state.downloadAndInstallDistro
import com.browknow.launcher.state.duplicateTerminalSession
import com.browknow.launcher.state.execTerminalInSession
import com.browknow.launcher.state.exportDeviceAppApk
import com.browknow.launcher.state.importRootfsFromUri
import com.browknow.launcher.state.installCustomAptPackage
import com.browknow.launcher.state.killProcess
import com.browknow.launcher.state.lapStopwatch
import com.browknow.launcher.state.launchDeviceApp
import com.browknow.launcher.state.markThreadRead
import com.browknow.launcher.state.moveWidget
import com.browknow.launcher.state.moveWidgetToPage
import com.browknow.launcher.state.reorderWidgets
import com.browknow.launcher.state.navigateRealFs
import com.browknow.launcher.state.newTerminalSession
import com.browknow.launcher.state.openDeviceAppInfo
import com.browknow.launcher.state.openHomeFolder
import com.browknow.launcher.state.openOnboardingWizard
import com.browknow.launcher.state.openWebSearch
import com.browknow.launcher.state.pasteFsClipboard
import com.browknow.launcher.state.pickCustomWallpaper
import com.browknow.launcher.state.refreshDistroCatalog
import com.browknow.launcher.state.refreshPermissionsAudit
import com.browknow.launcher.state.refreshRealDevice
import com.browknow.launcher.state.refreshRealMonitorData
import com.browknow.launcher.state.refreshRealPackages
import com.browknow.launcher.state.removeInstalledRootfs
import com.browknow.launcher.state.removePackage
import com.browknow.launcher.state.renameHomeFolder
import com.browknow.launcher.state.renameRealFsNode
import com.browknow.launcher.state.renameTerminalSession
import com.browknow.launcher.state.requestInstallPackage
import com.browknow.launcher.state.resetStopwatch
import com.browknow.launcher.state.resetWidgets
import com.browknow.launcher.state.saveNote
import com.browknow.launcher.state.savePkgView
import com.browknow.launcher.state.saveRealScreenshotBitmap
import com.browknow.launcher.state.saveRealTextFile
import com.browknow.launcher.state.seekMusic
import com.browknow.launcher.state.selectBrowserPage
import com.browknow.launcher.state.selectTerminalSession
import com.browknow.launcher.state.selectTrack
import com.browknow.launcher.state.sendMessage
import com.browknow.launcher.state.sendPtyCtrl
import com.browknow.launcher.state.sendPtyRaw
import com.browknow.launcher.state.setFsClipboard
import com.browknow.launcher.state.setOnboardingStep
import com.browknow.launcher.state.setTelemetryInterval
import com.browknow.launcher.state.setTelemetryPaused
import com.browknow.launcher.state.setTerminalSessionCwd
import com.browknow.launcher.state.setTerminalSessionMode
import com.browknow.launcher.state.setWidgetConfigOpen
import com.browknow.launcher.state.skipTrack
import com.browknow.launcher.state.startPtyInSession
import com.browknow.launcher.state.stopPtyInSession
import com.browknow.launcher.state.submitTerminalCommand
import com.browknow.launcher.state.testProotReal
import com.browknow.launcher.state.toggleBiometricLockedApp
import com.browknow.launcher.state.toggleBiometricUnlock
import com.browknow.launcher.state.toggleDeviceAppInFolder
import com.browknow.launcher.state.toggleForegroundService
import com.browknow.launcher.state.toggleFsShowHidden
import com.browknow.launcher.state.toggleHideDeviceApp
import com.browknow.launcher.state.toggleHideInternalApp
import com.browknow.launcher.state.toggleInternalAppInFolder
import com.browknow.launcher.state.toggleMusic
import com.browknow.launcher.state.togglePinDeviceApp
import com.browknow.launcher.state.toggleService
import com.browknow.launcher.state.toggleStopwatch
import com.browknow.launcher.state.toggleWidgetEnabled
import com.browknow.launcher.state.toggleWidgetSpan
import com.browknow.launcher.state.tryRealRootCheck
import com.browknow.launcher.state.uninstallDeviceApp
import com.browknow.launcher.state.unzipRealFsNode
import com.browknow.launcher.state.updateAllPackages
import com.browknow.launcher.state.zipRealFsNode
import com.browknow.launcher.studio.StudioControlPanel
import com.browknow.launcher.ui.theme.BrowKnowTheme

@Composable
fun BrowKnowRoot(vm: LauncherViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val accent = accentColorFor(state.config.accent)
    val ctx = LocalContext.current
    val activity = ctx as? FragmentActivity
    val rootView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(ctx) { AppI18n.init(ctx) }
    val langMode by AppI18n.languageMode.collectAsStateWithLifecycle()
    val resolvedLanguage = remember(langMode, ctx.resources.configuration) {
        AppI18n.resolveLanguage(langMode, AppI18n.systemLocale(ctx))
    }

    fun openWithBiometricCheck(app: AppId) {
        if (app in state.biometricLockedApps && BiometricHelper.isAvailable(ctx)) {
            BiometricHelper.authenticate(
                activity = activity,
                title = AppI18n.tr("Desbloquear ${app.title}", resolvedLanguage),
                subtitle = AppI18n.tr("Autentícate para abrir ${app.shortTitle}", resolvedLanguage),
                onSuccess = { vm.openApp(app) },
                onError = { msg -> vm.showToast(msg, "warn") }
            )
        } else {
            vm.openApp(app)
        }
    }

    var runtimeRequestedOnStart by rememberSaveable { mutableStateOf(false) }
    var startupPermDismissed by rememberSaveable { mutableStateOf(false) }
    var runtimeFlowDone by remember { mutableStateOf(false) }
    val globalSearchOpen by com.browknow.launcher.platform.LauncherExpansionStore.requestedGlobalSearch.collectAsStateWithLifecycle()
    val requestedOpenApp by com.browknow.launcher.platform.LauncherExpansionStore.requestedOpenApp.collectAsStateWithLifecycle()
    val httpRunning by com.browknow.launcher.platform.LocalHttpFileServer.running.collectAsStateWithLifecycle()
    val httpUrl by com.browknow.launcher.platform.LocalHttpFileServer.activeUrl.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var linuxAudioOn by remember { mutableStateOf(com.browknow.launcher.platform.LauncherExpansionStore.loadLinuxAudioEnabled(ctx)) }

    LaunchedEffect(requestedOpenApp) {
        val target = requestedOpenApp ?: return@LaunchedEffect
        com.browknow.launcher.platform.LauncherExpansionStore.consumeRequestedOpenApp()
        openWithBiometricCheck(target)
    }

    LaunchedEffect(state.shadeOpen) {
        if (state.shadeOpen) {
            linuxAudioOn = com.browknow.launcher.platform.LauncherExpansionStore.loadLinuxAudioEnabled(ctx)
        }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        runtimeFlowDone = true
        vm.refreshPermissionsAudit()
    }

    LaunchedEffect(state.onboardingVisible) {
        if (!state.onboardingVisible) {
            kotlinx.coroutines.delay(250L)
            if (!runtimeRequestedOnStart) {
                runtimeRequestedOnStart = true
                val missing = runCatching { PermissionAudit.runtimePermissionsToRequest(ctx) }.getOrDefault(emptyArray())
                if (missing.isNotEmpty()) {
                    runCatching { runtimePermLauncher.launch(missing) }
                        .onFailure {
                            runtimeFlowDone = true
                            vm.refreshPermissionsAudit()
                        }
                } else {
                    runtimeFlowDone = true
                }
            } else {
                runtimeFlowDone = true
            }
            vm.refreshPermissionsAudit()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissionsAudit()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasMissingSpecialPerms = state.permissions.any { it.settingsIntent != null && !it.granted }
    val showStartupPermOverlay = !state.onboardingVisible && runtimeFlowDone && !startupPermDismissed && hasMissingSpecialPerms

    BackHandler(
        enabled = globalSearchOpen || state.onboardingVisible || showStartupPermOverlay || state.openFolderId != null ||
            state.activeApp != null || state.drawerOpen || state.shadeOpen ||
            state.recentsOpen || state.paletteOpen || state.studioOpen ||
            state.widgetConfigOpen || state.contextMenuApp != null ||
            state.elevationModalPkg != null || state.showShizukuPermDialog ||
            state.showRootDialog || state.exportedJsonPreview != null
    ) {
        when {
            globalSearchOpen -> com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false)
            state.onboardingVisible && state.onboardingStep > 0 -> vm.setOnboardingStep(state.onboardingStep - 1)
            state.onboardingVisible -> vm.completeOnboarding()
            showStartupPermOverlay -> startupPermDismissed = true
            else -> vm.closeOverlaysOrBack()
        }
    }

    CompositionLocalProvider(LocalResolvedLanguage provides resolvedLanguage) {
        BrowKnowTheme(
            darkTheme = state.config.darkTheme,
            accent = accent,
            glassOpacity = state.config.glassOpacity
        ) {
        val ratio = state.config.previewPreset.ratio
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (ratio != null) Color(0xFF030608) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            val shellModifier = if (ratio != null) {
                Modifier.padding(10.dp).aspectRatio(ratio, matchHeightConstraintsFirst = ratio < 1f)
            } else Modifier.fillMaxSize()

            Surface(
                modifier = shellModifier,
                shape = if (ratio != null) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp),
                border = if (ratio != null) BorderStroke(1.5.dp, Color.White.copy(alpha = 0.2f)) else null,
                color = Color.Transparent
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val metrics = computeAdaptiveMetrics(
                        widthDp = maxWidth.value,
                        heightDp = maxHeight.value,
                        userIconScale = state.config.iconScale,
                        compactDensity = state.config.compactDensity
                    )
                    CompositionLocalProvider(LocalAdaptiveMetrics provides metrics) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BrowKnowWallpaper(
                                preset = state.config.wallpaper,
                                darkTheme = state.config.darkTheme,
                                particlesEnabled = state.config.particlesEnabled,
                                animationsEnabled = state.config.animationsEnabled,
                                customBitmap = state.customWallpaperBitmap,
                                useCustomWallpaper = state.config.useCustomWallpaper,
                                wallpaperDim = state.config.wallpaperDim
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                            ) {
                                StatusBar(
                                    state = state,
                                    onOpenShade = { vm.setShadeOpen(true) },
                                    onToggleSound = { vm.updateConfig { it.copy(soundEnabled = !it.soundEnabled) } },
                                    onOpenStudio = { vm.setStudioOpen(true) }
                                )

                                if (metrics.dockRail) {
                                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        AdaptiveDock(
                                            apps = state.dockApps,
                                            isRail = true,
                                            unreadMessages = state.unreadMessagesCount,
                                            updatesCount = state.availableUpdatesCount,
                                            onOpenApp = ::openWithBiometricCheck,
                                            onOpenDrawer = { vm.setDrawerOpen(true) }
                                        )
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            WorkspaceContent(state, vm, ::openWithBiometricCheck)
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        WorkspaceContent(state, vm, ::openWithBiometricCheck)
                                    }
                                    if (state.activeApp == null) {
                                        AdaptiveDock(
                                            apps = state.dockApps,
                                            isRail = false,
                                            unreadMessages = state.unreadMessagesCount,
                                            updatesCount = state.availableUpdatesCount,
                                            onOpenApp = ::openWithBiometricCheck,
                                            onOpenDrawer = { vm.setDrawerOpen(true) }
                                        )
                                    }
                                }

                                BottomNavBar(
                                    threeButtons = state.config.navThreeButtons,
                                    onBack = { vm.closeOverlaysOrBack() },
                                    onHome = vm::goHome,
                                    onRecents = { vm.setRecentsOpen(true) }
                                )
                            }

                            AnimatedVisibility(visible = state.drawerOpen, enter = fadeIn(), exit = fadeOut()) {
                                AppDrawerOverlay(
                                    state = state,
                                    onOpenApp = ::openWithBiometricCheck,
                                    onLongPressApp = vm::setContextMenuApp,
                                    onLaunchDeviceApp = vm::launchDeviceApp,
                                    onOpenDeviceAppInfo = vm::openDeviceAppInfo,
                                    onTogglePinDeviceApp = vm::togglePinDeviceApp,
                                    onToggleHideDeviceApp = vm::toggleHideDeviceApp,
                                    onExportDeviceApk = vm::exportDeviceAppApk,
                                    onUninstallDeviceApp = vm::uninstallDeviceApp,
                                    onToggleDeviceInFolder = vm::toggleDeviceAppInFolder,
                                    onClose = { vm.setDrawerOpen(false) }
                                )
                            }
                            AnimatedVisibility(visible = state.widgetConfigOpen, enter = fadeIn(), exit = fadeOut()) {
                                val pages = remember(state.widgetConfigOpen) { LauncherExpansionStore.loadPages(ctx) }
                                WidgetConfiguratorOverlay(
                                    widgets = state.widgets,
                                    pages = pages,
                                    onToggleEnabled = vm::toggleWidgetEnabled,
                                    onToggleSpan = vm::toggleWidgetSpan,
                                    onMove = vm::moveWidget,
                                    onMoveToPage = vm::moveWidgetToPage,
                                    onReset = vm::resetWidgets,
                                    onClose = { vm.setWidgetConfigOpen(false) }
                                )
                            }
                            AnimatedVisibility(visible = state.shadeOpen, enter = fadeIn(), exit = fadeOut()) {
                                QuickSettingsShade(
                                    state = state,
                                    onClose = { vm.setShadeOpen(false) },
                                    onToggle = vm::togglePhoneControl,
                                    onBrightness = vm::setBrightness,
                                    onVolume = vm::setVolume,
                                    onRotateCycle = {
                                        val next = when (state.phone.rotationMode) {
                                            "auto" -> "portrait"
                                            "portrait" -> "landscape"
                                            else -> "auto"
                                        }
                                        vm.setRotationMode(next)
                                    },
                                    onScreenshot = {
                                        vm.setShadeOpen(false)
                                        runCatching {
                                            val bmp = rootView.drawToBitmap()
                                            vm.saveRealScreenshotBitmap(bmp)
                                        }.onFailure {
                                            vm.showToast("No se pudo capturar la pantalla", "err")
                                        }
                                    },
                                    onOpenEngine = { openWithBiometricCheck(AppId.ENGINE) },
                                    onDismissNotif = vm::dismissNotification,
                                    onClearNotifs = vm::clearNotifications,
                                    onOpenDesktop = {
                                        vm.setShadeOpen(false)
                                        openWithBiometricCheck(AppId.DESKTOP)
                                    },
                                    onOpenTerminal = {
                                        vm.setShadeOpen(false)
                                        openWithBiometricCheck(AppId.TERMINAL)
                                    },
                                    onOpenProPanel = {
                                        vm.setShadeOpen(false)
                                        vm.setSettingsTab(7)
                                        openWithBiometricCheck(AppId.SETTINGS)
                                    },
                                    linuxAudioEnabled = linuxAudioOn,
                                    onToggleLinuxAudio = {
                                        val next = !linuxAudioOn
                                        linuxAudioOn = next
                                        com.browknow.launcher.platform.LauncherExpansionStore.saveLinuxAudioEnabled(ctx, next)
                                        vm.showToast(if (next) "Audio Linux activado" else "Audio Linux desactivado", "ok")
                                    },
                                    httpServerRunning = httpRunning,
                                    httpServerUrl = httpUrl,
                                    onToggleHttpServer = {
                                        if (httpRunning) {
                                            com.browknow.launcher.platform.LocalHttpFileServer.stop()
                                            com.browknow.launcher.platform.BrowKnowQuickWidgetProvider.refreshAll(ctx)
                                            vm.showToast("Servidor HTTP Wi-Fi detenido", "ok")
                                        } else {
                                            val dir = android.os.Environment.getExternalStoragePublicDirectory(
                                                android.os.Environment.DIRECTORY_DOWNLOADS
                                            ).apply { mkdirs() }
                                            com.browknow.launcher.platform.LocalHttpFileServer.start(scope, dir, 8888)
                                                .onSuccess { url ->
                                                    com.browknow.launcher.platform.BrowKnowQuickWidgetProvider.refreshAll(ctx)
                                                    vm.showToast("Compartiendo Descargas: $url", "ok")
                                                }
                                                .onFailure { err ->
                                                    vm.showToast("HTTP error: ${err.message}", "err")
                                                }
                                        }
                                    }
                                )
                            }
                            AnimatedVisibility(visible = state.recentsOpen, enter = fadeIn(), exit = fadeOut()) {
                                RecentsOverlay(
                                    state = state,
                                    onOpenApp = ::openWithBiometricCheck,
                                    onSplitApp = vm::setSplitApp,
                                    onLaunchDeviceApp = vm::launchDeviceApp,
                                    onClose = { vm.setRecentsOpen(false) }
                                )
                            }
                            AnimatedVisibility(visible = globalSearchOpen, enter = fadeIn(), exit = fadeOut()) {
                                GlobalSearchOverlay(
                                    state = state,
                                    pages = remember(globalSearchOpen) { com.browknow.launcher.platform.LauncherExpansionStore.loadPages(ctx) },
                                    onOpenInternalApp = { app ->
                                        com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false)
                                        openWithBiometricCheck(app)
                                    },
                                    onLaunchDeviceApp = { pkg ->
                                        com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false)
                                        vm.launchDeviceApp(pkg)
                                    },
                                    onOpenVncProfile = { profId ->
                                        com.browknow.launcher.platform.LauncherExpansionStore.requestOpenVncProfile(profId)
                                        com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false)
                                        openWithBiometricCheck(AppId.DESKTOP)
                                    },
                                    onRunTerminalCmd = { cmd ->
                                        com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false)
                                        openWithBiometricCheck(AppId.TERMINAL)
                                        vm.submitTerminalCommand(cmd)
                                    },
                                    onSelectHomePage = { pageId ->
                                        com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false)
                                        vm.goHome()
                                        com.browknow.launcher.platform.LauncherExpansionStore.requestSelectHomePage(pageId)
                                    },
                                    onClose = { com.browknow.launcher.platform.LauncherExpansionStore.setGlobalSearchOpen(false) }
                                )
                            }
                            AnimatedVisibility(visible = state.paletteOpen, enter = fadeIn(), exit = fadeOut()) {
                                CommandPaletteOverlay(
                                    state = state,
                                    onOpenApp = ::openWithBiometricCheck,
                                    onLaunchDeviceApp = { pkg ->
                                        vm.setPaletteOpen(false)
                                        vm.launchDeviceApp(pkg)
                                    },
                                    onOpenFileInFiles = { dir ->
                                        vm.setPaletteOpen(false)
                                        vm.navigateRealFs(dir)
                                        openWithBiometricCheck(AppId.FILES)
                                    },
                                    onRunTerminalCommand = { cmd ->
                                        vm.setPaletteOpen(false)
                                        openWithBiometricCheck(AppId.TERMINAL)
                                        vm.submitTerminalCommand(cmd)
                                    },
                                    onWebSearch = { q ->
                                        vm.setPaletteOpen(false)
                                        vm.openWebSearch(q)
                                    },
                                    onRunAction = { id ->
                                        vm.setPaletteOpen(false)
                                        when (id) {
                                            "engine_chroot" -> vm.migrateEngine(Engine.CHROOT)
                                            "engine_proot" -> vm.migrateEngine(Engine.PROOT)
                                            "shizuku_adb" -> vm.shizukuStart(ShizukuMode.ADB)
                                            "request_root" -> vm.requestRootDialog()
                                            "run_probes" -> { vm.setEngineTab(3); openWithBiometricCheck(AppId.ENGINE); vm.runAllProbes() }
                                            "open_compat" -> { vm.setSettingsTab(3); openWithBiometricCheck(AppId.SETTINGS) }
                                            "open_studio" -> vm.setStudioOpen(true)
                                            "lock" -> vm.setLocked(true)
                                        }
                                    },
                                    onClose = { vm.setPaletteOpen(false) }
                                )
                            }
                            AnimatedVisibility(visible = state.studioOpen, enter = fadeIn(), exit = fadeOut()) {
                                StudioControlPanel(
                                    state = state,
                                    onClose = { vm.setStudioOpen(false) },
                                    onUpdateCaps = vm::updateCaps,
                                    onUpdateConfig = vm::updateConfig,
                                    onExportJson = vm::exportComplianceReport,
                                    onRandomize = vm::randomizeAppearance,
                                    onReset = vm::resetAll,
                                    onLock = { vm.setStudioOpen(false); vm.setLocked(true) }
                                )
                            }
                            AnimatedVisibility(visible = state.locked, enter = fadeIn(), exit = fadeOut()) {
                                LockScreenOverlay(
                                    state = state,
                                    onUnlock = { vm.setLocked(false) },
                                    onBiometricUnlock = {
                                        BiometricHelper.authenticate(
                                            activity = activity,
                                            title = AppI18n.tr("Desbloquear BrowKnow", resolvedLanguage),
                                            subtitle = AppI18n.tr("Usa biometría o PIN del dispositivo", resolvedLanguage),
                                            onSuccess = { vm.setLocked(false) },
                                            onError = { msg -> vm.showToast(msg, "warn") }
                                        )
                                    }
                                )
                            }

                            ElevationDialogs(
                                state = state,
                                onDismissElevation = vm::dismissElevationModal,
                                onShizukuStart = vm::shizukuStart,
                                onShizukuBind = vm::shizukuRequestPermission,
                                onRequestRoot = vm::requestRootDialog,
                                onMigrateChroot = { pkg -> vm.migrateEngine(Engine.CHROOT, autoInstallPending = pkg) },
                                onResolveShizukuPerm = vm::resolveShizukuPermission,
                                onResolveRoot = vm::resolveRootDialog,
                                onDismissExport = vm::dismissExportPreview,
                                onDismissContext = { vm.setContextMenuApp(null) },
                                onContextOpen = ::openWithBiometricCheck,
                                onContextSplit = vm::setSplitApp,
                                onContextPin = vm::togglePinToDock,
                                onContextHide = vm::toggleHideInternalApp,
                                onContextAddToFolder = vm::toggleInternalAppInFolder,
                                onContextCreateFolderWithApp = { name, app ->
                                    vm.setContextMenuApp(null)
                                    vm.createHomeFolder(name, listOf(app))
                                }
                            )

                            AnimatedVisibility(visible = showStartupPermOverlay, enter = fadeIn(), exit = fadeOut()) {
                                StartupPermissionsOverlay(
                                    permissions = state.permissions,
                                    onRequestRuntimeAgain = {
                                        val missing = runCatching { PermissionAudit.runtimePermissionsToRequest(ctx) }.getOrDefault(emptyArray())
                                        if (missing.isNotEmpty()) {
                                            runCatching { runtimePermLauncher.launch(missing) }
                                                .onFailure {
                                                    runtimeFlowDone = true
                                                    vm.refreshPermissionsAudit()
                                                }
                                        }
                                    },
                                    onRefresh = vm::refreshPermissionsAudit,
                                    onDismiss = { startupPermDismissed = true }
                                )
                            }

                            AnimatedVisibility(visible = state.onboardingVisible, enter = fadeIn(), exit = fadeOut()) {
                                OnboardingWelcomeOverlay(
                                    state = state,
                                    onStepChange = vm::setOnboardingStep,
                                    onRequestRuntimePerms = {
                                        val missing = runCatching { PermissionAudit.runtimePermissionsToRequest(ctx) }.getOrDefault(emptyArray())
                                        if (missing.isNotEmpty()) {
                                            runtimeRequestedOnStart = true
                                            runCatching { runtimePermLauncher.launch(missing) }
                                                .onFailure {
                                                    runtimeFlowDone = true
                                                    vm.refreshPermissionsAudit()
                                                }
                                        }
                                    },
                                    onRefreshPerms = vm::refreshPermissionsAudit,
                                    onSelectEngine = { target -> vm.migrateEngine(target) },
                                    onTryRealRoot = vm::tryRealRootCheck,
                                    onRevokeRoot = vm::revokeRoot,
                                    onShizukuStart = vm::shizukuStart,
                                    onShizukuBind = vm::shizukuRequestPermission,
                                    onShizukuStop = vm::shizukuStop,
                                    onOpenShizukuApp = {
                                        if (!AndroidSystemBridge(vm.getApplication()).openShizukuApp()) {
                                            vm.showToast("Shizuku no está instalado en este dispositivo.", "warn")
                                        }
                                    },
                                    onRefreshDevice = vm::refreshRealDevice,
                                    onRefreshCatalog = vm::refreshDistroCatalog,
                                    onDownloadDistro = vm::downloadAndInstallDistro,
                                    onCancelDistro = vm::cancelDistroDownload,
                                    onImportRootfs = vm::importRootfsFromUri,
                                    onRemoveRootfs = vm::removeInstalledRootfs,
                                    onTestProot = vm::testProotReal,
                                    onToggleDark = { d -> vm.updateConfig { it.copy(darkTheme = d) } },
                                    onSetWallpaper = { w -> vm.updateConfig { it.copy(wallpaper = w, useCustomWallpaper = false) } },
                                    onPickCustomWallpaper = vm::pickCustomWallpaper,
                                    onClearCustomWallpaper = vm::clearCustomWallpaper,
                                    onSetAccent = { a -> vm.updateConfig { it.copy(accent = a) } },
                                    onToggleNavThreeButtons = { v -> vm.updateConfig { it.copy(navThreeButtons = v) } },
                                    onToggleWidgetEnabled = vm::toggleWidgetEnabled,
                                    onFinish = {
                                        startupPermDismissed = true
                                        vm.completeOnboarding()
                                    }
                                )
                            }

                            ToastHost(
                                toasts = state.toasts,
                                onDismiss = vm::dismissToast,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .displayCutoutPadding()
                                    .padding(top = 52.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WorkspaceContent(
    state: LauncherUiState,
    vm: LauncherViewModel,
    onOpenProtectedApp: (AppId) -> Unit
) {
    val m = LocalAdaptiveMetrics.current
    val density = LocalDensity.current
    val primary = state.activeApp
    val secondary = state.splitSecondaryApp

    when {
        primary == null -> HomeSurface(
            state = state,
            onOpenApp = onOpenProtectedApp,
            onLongPressApp = vm::setContextMenuApp,
            onOpenDrawer = { vm.setDrawerOpen(true) },
            onOpenShade = { vm.setShadeOpen(true) },
            onOpenPalette = { vm.setPaletteOpen(true) },
            onToggleEngineRunning = { vm.toggleEngineRunning(!state.engineRunning) },
            onToggleRadio = vm::togglePhoneControl,
            onOpenWidgetConfig = { vm.setWidgetConfigOpen(true) },
            onOpenWallpaperSettings = { vm.setSettingsTab(1); onOpenProtectedApp(AppId.SETTINGS) },
            onOpenPermissions = { vm.setSettingsTab(2); onOpenProtectedApp(AppId.SETTINGS) },
            onOpenStudio = { vm.setStudioOpen(true) },
            onLock = { vm.setLocked(true) },
            onLaunchDeviceApp = vm::launchDeviceApp,
            onUnpinDeviceApp = vm::togglePinDeviceApp,
            onOpenFolder = vm::openHomeFolder,
            onCreateFolder = { vm.createHomeFolder(it) },
            onRenameFolder = vm::renameHomeFolder,
            onDeleteFolder = vm::deleteHomeFolder,
            onToggleInternalInFolder = vm::toggleInternalAppInFolder,
            onToggleDeviceInFolder = vm::toggleDeviceAppInFolder,
            onMoveWidgetToPage = vm::moveWidgetToPage,
            onReorderWidget = vm::reorderWidgets,
            onToggleWidgetSpan = vm::toggleWidgetSpan,
            onDisableWidget = { wid -> vm.toggleWidgetEnabled(wid, false) },
            onToast = { msg -> vm.showToast(msg, "info") }
        )
        secondary != null -> {
            val isVertical = m.posture == BkPosture.PORTRAIT
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val totalPx = with(density) { (if (isVertical) maxHeight else maxWidth).toPx() }.coerceAtLeast(1f)
                if (isVertical) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(state.splitRatio).fillMaxWidth()) {
                            RenderAppWindow(primary, state, vm, onClose = { vm.closeSplit() })
                        }
                        SplitDivider(isVerticalSplit = true, onDragDelta = { vm.updateSplitRatio(state.splitRatio + it / totalPx) })
                        Box(modifier = Modifier.weight(1f - state.splitRatio).fillMaxWidth()) {
                            RenderAppWindow(secondary, state, vm, onClose = { vm.closeSplit() })
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(state.splitRatio).fillMaxHeight()) {
                            RenderAppWindow(primary, state, vm, onClose = { vm.closeSplit() })
                        }
                        SplitDivider(isVerticalSplit = false, onDragDelta = { vm.updateSplitRatio(state.splitRatio + it / totalPx) })
                        Box(modifier = Modifier.weight(1f - state.splitRatio).fillMaxHeight()) {
                            RenderAppWindow(secondary, state, vm, onClose = { vm.closeSplit() })
                        }
                    }
                }
            }
        }
        else -> RenderAppWindow(
            app = primary,
            state = state,
            vm = vm,
            onClose = vm::goHome,
            onRequestSplit = {
                val companion = if (primary == AppId.TERMINAL) AppId.ENGINE else AppId.TERMINAL
                vm.setSplitApp(companion)
            }
        )
    }
}

@Composable
private fun RenderAppWindow(
    app: AppId,
    state: LauncherUiState,
    vm: LauncherViewModel,
    onClose: () -> Unit,
    onRequestSplit: (() -> Unit)? = null
) {
    val sub = when (app) {
        AppId.ENGINE, AppId.SESSION -> "${state.privilege.engineLabel.text} · uid=${state.privilege.uid}"
        AppId.SETTINGS -> "API ${state.realDevice?.sdkInt ?: state.caps.api.code} · ${state.caps.api.androidName}"
        AppId.SHIZUKU -> "API ${state.caps.shizukuApi} · ${state.caps.shizukuMode.label}"
        else -> app.world.label
    }
    AppWindowFrame(app = app, subtitle = sub, onBack = { vm.closeOverlaysOrBack() }, onClose = onClose, onRequestSplit = onRequestSplit) {
        when (app) {
            AppId.ENGINE -> EngineApp(
                state = state,
                onSelectTab = vm::setEngineTab,
                onMigrate = { vm.migrateEngine(it) },
                onRequestRoot = vm::requestRootDialog,
                onRevokeRoot = vm::revokeRoot,
                onShizukuInstall = vm::shizukuInstall,
                onShizukuStart = vm::shizukuStart,
                onShizukuBind = vm::shizukuRequestPermission,
                onShizukuUnbind = vm::shizukuUnbind,
                onShizukuStop = vm::shizukuStop,
                onRunProbe = vm::runProbe,
                onRunAllProbes = vm::runAllProbes,
                onTestProot = vm::testProotReal
            )
            AppId.TERMINAL -> TerminalApp(
                state = state,
                onSubmitSession = { sid, cmd -> vm.execTerminalInSession(sid, cmd) },
                onClearSession = { sid -> vm.clearTerminalSession(sid) },
                onNewSession = { mode -> vm.newTerminalSession(mode) },
                onSelectSession = { sid -> vm.selectTerminalSession(sid) },
                onRenameSession = { sid, title -> vm.renameTerminalSession(sid, title) },
                onSetSessionMode = { sid, mode -> vm.setTerminalSessionMode(sid, mode) },
                onDuplicateSession = { sid -> vm.duplicateTerminalSession(sid) },
                onCloseSession = { sid -> vm.closeTerminalSession(sid) },
                onSetSessionCwd = { sid, cwd -> vm.setTerminalSessionCwd(sid, cwd) },
                onStartPty = vm::startPtyInSession,
                onStopPty = vm::stopPtyInSession,
                onSendPtyCtrl = vm::sendPtyCtrl,
                onSendPtyRaw = vm::sendPtyRaw
            )
            AppId.DESKTOP -> LinuxDesktopApp(
                state = state,
                onOpenSession = { vm.openApp(AppId.SESSION) },
                onToast = { m, k -> vm.showToast(m, k) }
            )
            AppId.PACKAGES -> PackagesApp(
                state = state,
                onInstall = vm::requestInstallPackage,
                onRemove = vm::removePackage,
                onUpdateAll = vm::updateAllPackages,
                onSaveView = vm::savePkgView,
                onDeleteView = vm::deletePkgView,
                onInstallCustom = vm::installCustomAptPackage,
                onRefreshApt = vm::refreshRealPackages,
                onOpenSession = { vm.openApp(AppId.SESSION) }
            )
            AppId.FILES -> FilesApp(
                state = state,
                onNavigate = vm::navigateRealFs,
                onCreateFolder = vm::createRealFolder,
                onCreateFile = vm::createRealFileNode,
                onSaveTextFile = vm::saveRealTextFile,
                onRename = vm::renameRealFsNode,
                onCopy = { path -> vm.setFsClipboard(path, isCut = false) },
                onCut = { path -> vm.setFsClipboard(path, isCut = true) },
                onPaste = vm::pasteFsClipboard,
                onClearClipboard = vm::clearFsClipboard,
                onToggleHidden = vm::toggleFsShowHidden,
                onChmod = vm::chmodRealFsNode,
                onZip = vm::zipRealFsNode,
                onUnzip = vm::unzipRealFsNode,
                onDelete = vm::deleteRealFsNode,
                onOpenInTerminal = { dir ->
                    vm.setTerminalSessionCwd(state.activeTerminalSessionId, dir)
                    vm.openApp(AppId.TERMINAL)
                }
            )
            AppId.MONITOR -> MonitorApp(
                state = state,
                onTogglePause = { vm.setTelemetryPaused(!state.telemetryPaused) },
                onSetInterval = vm::setTelemetryInterval,
                onKillProcess = vm::killProcess,
                onToggleService = vm::toggleService,
                onRefreshMonitor = { vm.refreshRealMonitorData(silent = false) }
            )
            AppId.SESSION -> SessionApp(
                state = state,
                onToggleRunning = vm::toggleEngineRunning,
                onToggleService = vm::toggleService,
                onOpenEngine = { vm.openApp(AppId.ENGINE) },
                onSetMirror = { m -> vm.updateConfig { it.copy(aptMirror = m) } },
                onTestProot = vm::testProotReal,
                onImportRootfs = vm::importRootfsFromUri,
                onRefreshCatalog = vm::refreshDistroCatalog,
                onDownloadDistro = vm::downloadAndInstallDistro,
                onCancelDistro = vm::cancelDistroDownload,
                onRemoveRootfs = vm::removeInstalledRootfs
            )
            AppId.SETTINGS -> SettingsApp(
                state = state,
                onSelectTab = vm::setSettingsTab,
                onSetApi = { api -> vm.updateCaps { it.copy(api = api) } },
                onToggleDark = { d -> vm.updateConfig { it.copy(darkTheme = d) } },
                onSetWallpaper = { w -> vm.updateConfig { it.copy(wallpaper = w, useCustomWallpaper = false) } },
                onPickCustomWallpaper = vm::pickCustomWallpaper,
                onApplyWallpaperToSystem = vm::applyCustomWallpaperToSystem,
                onClearCustomWallpaper = vm::clearCustomWallpaper,
                onSetWallpaperDim = { dim -> vm.updateConfig { it.copy(wallpaperDim = dim) } },
                onOpenWidgetConfig = { vm.setWidgetConfigOpen(true) },
                onRefreshRealDevice = vm::refreshRealDevice,
                onRefreshPermissions = vm::refreshPermissionsAudit,
                onToggleFgs = vm::toggleForegroundService,
                onTryRealRoot = vm::tryRealRootCheck,
                onBrightness = vm::setBrightness,
                onVolume = vm::setVolume,
                onToggleRadio = vm::togglePhoneControl,
                onToggleNavThreeButtons = { v -> vm.updateConfig { it.copy(navThreeButtons = v) } },
                onToggleRealShellMode = { v -> vm.updateConfig { it.copy(realShellMode = v) } },
                onExportCompliance = vm::exportComplianceReport,
                onResetAll = vm::resetAll,
                onOpenOnboarding = vm::openOnboardingWizard,
                onSystemUiFeedback = { msg, ok -> vm.showToast(msg, if (ok) "ok" else "warn") },
                onToggleBiometricUnlock = vm::toggleBiometricUnlock,
                onToggleBiometricLockedApp = vm::toggleBiometricLockedApp,
                onCreateSmartFolders = {
                    val existing = state.folders.map { it.name.lowercase() }.toSet()
                    if ("herramientas" !in existing) {
                        vm.createHomeFolder("Herramientas", listOf(AppId.TERMINAL, AppId.FILES, AppId.CALC, AppId.NOTES))
                    }
                    if ("sistema" !in existing) {
                        vm.createHomeFolder("Sistema", listOf(AppId.ENGINE, AppId.SESSION, AppId.MONITOR, AppId.SHIZUKU, AppId.SETTINGS))
                    }
                    if ("red y web" !in existing) {
                        vm.createHomeFolder("Red y Web", listOf(AppId.BROWSER, AppId.MESSAGES, AppId.PACKAGES, AppId.DESKTOP))
                    }
                },
                onOpenTerminalWithCmd = { cmd ->
                    com.browknow.launcher.platform.LauncherExpansionStore.requestRunTerminalCmd(cmd)
                    vm.openApp(AppId.TERMINAL)
                }
            )
            AppId.SHIZUKU -> ShizukuApp(
                state = state,
                onInstall = vm::shizukuInstall,
                onStart = vm::shizukuStart,
                onBind = vm::shizukuRequestPermission,
                onUnbind = vm::shizukuUnbind,
                onStop = vm::shizukuStop,
                onOpenShizukuApp = {
                    if (!AndroidSystemBridge(vm.getApplication()).openShizukuApp()) {
                        vm.showToast("Shizuku no está instalado en este dispositivo.", "warn")
                    }
                }
            )
            AppId.CALC -> CalcApp(state, vm::addCalcHistory)
            AppId.NOTES -> NotesApp(state, vm::saveNote, vm::deleteNote)
            AppId.CAMERA -> CameraApp(vm::capturePhoto)
            AppId.GALLERY -> GalleryApp(state, vm::deletePhoto)
            AppId.MUSIC -> MusicApp(state, vm::toggleMusic, vm::skipTrack, vm::seekMusic, vm::selectTrack)
            AppId.MESSAGES -> MessagesApp(state, vm::markThreadRead, vm::sendMessage)
            AppId.BROWSER -> BrowserApp(state, vm::selectBrowserPage)
            AppId.CLOCK -> ClockApp(state, vm::toggleStopwatch, vm::lapStopwatch, vm::resetStopwatch)
        }
    }
}
