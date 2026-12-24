package com.browknow.launcher.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.SquircleAppIcon
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun HomeSurface(
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onLongPressApp: (AppId) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenShade: () -> Unit,
    onOpenPalette: () -> Unit,
    onToggleEngineRunning: () -> Unit,
    onToggleRadio: (String, Boolean) -> Unit,
    onOpenWidgetConfig: () -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenStudio: () -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val gestureModifier = Modifier.pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (total < -75f) onOpenDrawer()
                else if (total > 75f) onOpenShade()
            },
            onVerticalDrag = { _, dragAmount -> total += dragAmount }
        )
    }

    if (m.widgetColumn) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .then(gestureModifier)
                .padding(horizontal = m.pad, vertical = m.gap),
            horizontalArrangement = Arrangement.spacedBy(m.gap * 1.4f)
        ) {
            LazyColumn(
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(m.gap),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    ConfiguredWidgetFeed(
                        state = state,
                        onOpenApp = onOpenApp,
                        onOpenPalette = onOpenPalette,
                        onToggleEngineRunning = onToggleEngineRunning,
                        onToggleRadio = onToggleRadio,
                        onOpenWallpaperSettings = onOpenWallpaperSettings,
                        onOpenPermissions = onOpenPermissions,
                        onLock = onLock
                    )
                }
                item { HomeQuickActionsRow(onOpenWidgetConfig, onOpenWallpaperSettings, onOpenStudio) }
            }
            LazyColumn(
                modifier = Modifier.weight(0.62f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(m.gap),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    AppGridSection(
                        apps = state.homeApps,
                        cols = m.cols.coerceIn(3, 8),
                        state = state,
                        onOpenApp = onOpenApp,
                        onLongPressApp = onLongPressApp
                    )
                }
                item { DrawerHintRow(onOpenDrawer) }
            }
        }
    } else if (m.shortHeight) {
        LazyColumn(
            modifier = modifier.fillMaxSize().then(gestureModifier),
            contentPadding = PaddingValues(horizontal = m.pad, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                HomeQuickActionsRow(onOpenWidgetConfig, onOpenWallpaperSettings, onOpenStudio)
            }
            item {
                AppGridSection(
                    apps = state.homeApps,
                    cols = m.cols.coerceIn(4, 8),
                    state = state,
                    onOpenApp = onOpenApp,
                    onLongPressApp = onLongPressApp
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize().then(gestureModifier),
            contentPadding = PaddingValues(horizontal = m.pad, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(m.gap * 1.05f)
        ) {
            item {
                ConfiguredWidgetFeed(
                    state = state,
                    onOpenApp = onOpenApp,
                    onOpenPalette = onOpenPalette,
                    onToggleEngineRunning = onToggleEngineRunning,
                    onToggleRadio = onToggleRadio,
                    onOpenWallpaperSettings = onOpenWallpaperSettings,
                    onOpenPermissions = onOpenPermissions,
                    onLock = onLock
                )
            }
            item { HomeQuickActionsRow(onOpenWidgetConfig, onOpenWallpaperSettings, onOpenStudio) }
            item {
                AppGridSection(
                    apps = state.homeApps,
                    cols = m.cols.coerceIn(3, 6),
                    state = state,
                    onOpenApp = onOpenApp,
                    onLongPressApp = onLongPressApp
                )
            }
            item { DrawerHintRow(onOpenDrawer) }
        }
    }
}

@Composable
private fun HomeQuickActionsRow(
    onOpenWidgetConfig: () -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onOpenWidgetConfig).testTag("home_edit_widgets_button")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Widgets", color = c.tx, style = MaterialTheme.typography.labelMedium)
            }
        }
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onOpenWallpaperSettings).testTag("home_wallpaper_button")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = BkAndroid, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Fondo", color = c.tx, style = MaterialTheme.typography.labelMedium)
            }
        }
        Surface(
            shape = CircleShape,
            color = c.glassPanel,
            modifier = Modifier.clickable(onClick = onOpenStudio)
        ) {
            Text("Estudio →", color = c.tx2, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun AppGridSection(
    apps: List<AppId>,
    cols: Int,
    state: LauncherUiState,
    onOpenApp: (AppId) -> Unit,
    onLongPressApp: (AppId) -> Unit
) {
    val m = LocalAdaptiveMetrics.current
    val rows = apps.chunked(cols)
    Column(verticalArrangement = Arrangement.spacedBy(m.gap * 1.1f)) {
        rows.forEach { rowApps ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                rowApps.forEach { app ->
                    val badge = when (app) {
                        AppId.MESSAGES -> state.unreadMessagesCount
                        AppId.PACKAGES -> state.availableUpdatesCount
                        else -> 0
                    }
                    SquircleAppIcon(
                        app = app,
                        iconSize = m.iconTarget,
                        badgeCount = badge,
                        onClick = { onOpenApp(app) },
                        onLongClick = { onLongPressApp(app) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(cols - rowApps.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DrawerHintRow(onOpenDrawer: () -> Unit) {
    val c = LocalBrowKnowColors.current
    Box(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDrawer).padding(vertical = 8.dp).testTag("home_drawer_hint"),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = c.tx3, modifier = Modifier.size(16.dp))
            Text("Desliza arriba para apps del dispositivo y Linux", color = c.tx3, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun AdaptiveDock(
    apps: List<AppId>,
    isRail: Boolean,
    unreadMessages: Int,
    updatesCount: Int,
    onOpenApp: (AppId) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    if (isRail) {
        GlassCard(modifier = modifier.fillMaxHeight().width(m.railWidth).padding(vertical = m.gap, horizontal = 6.dp), cornerRadius = 26.dp) {
            Column(modifier = Modifier.fillMaxSize().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("dock_drawer_button")) {
                    Icon(Icons.Rounded.Apps, contentDescription = "Todas las apps", tint = c.accent)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    apps.take(4).forEach { app ->
                        val badge = when (app) {
                            AppId.MESSAGES -> unreadMessages
                            AppId.PACKAGES -> updatesCount
                            else -> 0
                        }
                        SquircleAppIcon(app = app, iconSize = 48.dp, showLabel = false, badgeCount = badge, onClick = { onOpenApp(app) })
                    }
                }
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(BkAndroid))
            }
        }
    } else {
        GlassCard(modifier = modifier.fillMaxWidth().padding(horizontal = m.pad, vertical = 4.dp), cornerRadius = 26.dp) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("dock_drawer_button")) {
                    Icon(Icons.Rounded.Apps, contentDescription = "Todas las apps", tint = c.accent)
                }
                apps.take(4).forEach { app ->
                    val badge = when (app) {
                        AppId.MESSAGES -> unreadMessages
                        AppId.PACKAGES -> updatesCount
                        else -> 0
                    }
                    SquircleAppIcon(app = app, iconSize = 48.dp, showLabel = false, badgeCount = badge, onClick = { onOpenApp(app) })
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    threeButtons: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    if (threeButtons) {
        Row(modifier = modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("nav_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás", tint = c.tx2, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onHome, modifier = Modifier.testTag("nav_home_button")) {
                Icon(Icons.Rounded.Circle, contentDescription = "Inicio", tint = c.tx, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onRecents, modifier = Modifier.testTag("nav_recents_button")) {
                Icon(Icons.Rounded.CropSquare, contentDescription = "Recientes", tint = c.tx2, modifier = Modifier.size(18.dp))
            }
        }
    } else {
        Box(modifier = modifier.fillMaxWidth().height(22.dp).clickable(onClick = onHome).testTag("nav_gesture_pill"), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.width(108.dp).height(4.dp).clip(CircleShape).background(c.tx.copy(alpha = 0.42f)))
        }
    }
}
