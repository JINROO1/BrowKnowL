package com.browknow.launcher.shell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.longPressInfoCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.PrivTier
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.layout.LocalAdaptiveMetrics
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun StatusBar(
    state: LauncherUiState,
    onOpenShade: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val m = LocalAdaptiveMetrics.current
    val priv = state.privilege
    val uidColor = when (priv.tier) {
        PrivTier.NONE -> c.tx3
        PrivTier.SHIZUKU_ADB -> BkShizuku
        PrivTier.SHIZUKU_ROOT -> BkCyan
        PrivTier.ROOT -> BkAmber
    }
    val engineColor = if (state.engine == Engine.CHROOT) BkAndroid else BkDebian

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .longPressInfoCard(label = "Abrir panel rápido")
            .clickable(onClick = onOpenShade)
            .padding(horizontal = m.pad, vertical = 4.dp)
            .testTag("status_bar"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.clockTime,
                color = c.tx,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(6.dp))
            StatusPill(
                text = priv.engineLabel.text.uppercase(),
                color = engineColor,
                compact = true
            )
            if (!m.ultraCompact) {
                Spacer(modifier = Modifier.width(4.dp))
                StatusPill(
                    text = "u:${priv.uid}",
                    color = uidColor,
                    compact = true
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            StatusPill(
                text = if (state.realDevice != null) "REAL" else "LOCAL",
                color = if (state.realDevice != null) BkAndroid else BkAmber,
                compact = true
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!m.ultraCompact && state.notifications.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "${state.notifications.size} avisos",
                    tint = c.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (!m.ultraCompact && state.phone.wifi) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Wi-Fi activo",
                    tint = c.tx,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (!m.ultraCompact && state.phone.bt) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = "Bluetooth activo",
                    tint = c.tx2,
                    modifier = Modifier.size(13.dp)
                )
            }
            if (state.phone.data && !m.ultraCompact) {
                Icon(
                    imageVector = Icons.Rounded.SignalCellularAlt,
                    contentDescription = "Datos móviles",
                    tint = c.tx2,
                    modifier = Modifier.size(13.dp)
                )
            }
            Icon(
                imageVector = if (state.phone.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Battery5Bar,
                contentDescription = "Batería ${state.phone.batteryLevel}%",
                tint = if (state.phone.charging) BkAndroid else c.tx,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${state.phone.batteryLevel}%",
                color = c.tx,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                maxLines = 1,
                softWrap = false
            )
        }

        // Mute toggle (48dp touch target)
        IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("status_sound_toggle")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (state.config.soundEnabled && !state.phone.dnd) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = "Alternar sonido",
                    tint = if (state.config.soundEnabled && !state.phone.dnd) c.tx else c.tx3,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        // Studio toggle (48dp touch target)
        IconButton(
            onClick = onOpenStudio,
            modifier = Modifier.testTag("status_studio_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Abrir panel de estudio",
                tint = c.accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
