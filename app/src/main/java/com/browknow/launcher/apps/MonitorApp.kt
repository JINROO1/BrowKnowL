package com.browknow.launcher.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import com.browknow.launcher.design.FilterChip
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.IconButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun MonitorApp(
    state: LauncherUiState,
    onTogglePause: () -> Unit,
    onSetInterval: (Long) -> Unit,
    onKillProcess: (Int) -> Unit,
    onToggleService: (String, Boolean) -> Unit,
    onRefreshMonitor: () -> Unit = {}
) {
    val c = LocalBrowKnowColors.current
    val history = state.telemetryHistory
    val latest = history.lastOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill("Bat ${"%.1f".format(latest?.tempC ?: 36.2f)}°C", BkAmber, compact = true)
                    FilterChip(selected = state.telemetryIntervalMs == 500L, onClick = { onSetInterval(500L) }, label = { Text("0.5s", maxLines = 1, softWrap = false) })
                    FilterChip(selected = state.telemetryIntervalMs == 1000L, onClick = { onSetInterval(1000L) }, label = { Text("1s", maxLines = 1, softWrap = false) })
                }
                IconButton(onClick = onRefreshMonitor, modifier = Modifier.testTag("monitor_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar procesos y sensores", tint = BkCyan)
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.testTag("monitor_pause_button")) {
                    Icon(if (state.telemetryPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = "Pausar telemetría", tint = c.accent)
                }
            }
        }

        if (state.thermalZones.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.thermalZones.take(6).forEach { z ->
                        StatusPill("${z.zone}: ${"%.1f".format(z.tempC)}°C", BkCyan, compact = true)
                    }
                }
            }
        }

        // Chart 1: CPU / JVM load (real device metrics)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Carga · ${state.realDevice?.cpuCores ?: 4} núcleos (Android)", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${latest?.cpuCores?.firstOrNull()?.toInt() ?: 0}%", color = BkAndroid, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        if (history.size < 2) return@Canvas
                        val colors = listOf(BkAndroid, BkCyan, BkDebian, BkAmber)
                        val dashes = listOf(
                            null,
                            PathEffect.dashPathEffect(floatArrayOf(12f, 6f)),
                            PathEffect.dashPathEffect(floatArrayOf(4f, 6f)),
                            PathEffect.dashPathEffect(floatArrayOf(14f, 4f, 4f, 4f))
                        )
                        for (core in 0 until 4) {
                            val path = Path()
                            history.forEachIndexed { idx, s ->
                                val x = size.width * idx / (history.size - 1)
                                val y = size.height * (1f - (s.cpuCores.getOrElse(core) { 0f } / 100f))
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, colors[core], style = Stroke(width = 2.4f, pathEffect = dashes[core]))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Load" to BkAndroid, "T1" to BkCyan, "T2" to BkDebian, "T3" to BkAmber).forEach { (lbl, col) ->
                            Text(lbl, color = col, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Chart 2: Real RAM (ActivityManager.MemoryInfo)
        item {
            val totalGb = ((latest?.ramTotalMb ?: state.realDevice?.ramTotalMb ?: 8192f) / 1024f)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("RAM real (${"%.1f".format(totalGb)} GB)", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${latest?.ramUsedMb?.toInt() ?: 0} MB", color = BkShizuku, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                        if (history.size < 2) return@Canvas
                        val usedPath = Path().apply {
                            moveTo(0f, size.height)
                            history.forEachIndexed { i, s ->
                                val x = size.width * i / (history.size - 1)
                                val y = size.height * (1f - (s.ramUsedMb / s.ramTotalMb).coerceIn(0f, 1f))
                                lineTo(x, y)
                            }
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(usedPath, BkShizuku.copy(alpha = 0.28f))
                        val cachePath = Path().apply {
                            history.forEachIndexed { i, s ->
                                val x = size.width * i / (history.size - 1)
                                val y = size.height * (1f - ((s.ramUsedMb + s.ramCacheMb) / s.ramTotalMb).coerceIn(0f, 1f))
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                        }
                        drawPath(cachePath, BkCyan, style = Stroke(width = 2.2f))
                    }
                }
            }
        }

        // Chart 3: Real TrafficStats Network ↓ / ↑
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Red real (↓ / ↑ KB/s)", color = c.tx, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("↓${latest?.netDownKbps?.toInt() ?: 0}  ↑${latest?.netUpKbps?.toInt() ?: 0}", color = BkCyan, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                        if (history.size < 2) return@Canvas
                        val peak = history.maxOf { maxOf(it.netDownKbps, it.netUpKbps) }.coerceAtLeast(100f)
                        val downPath = Path()
                        val upPath = Path()
                        history.forEachIndexed { i, s ->
                            val x = size.width * i / (history.size - 1)
                            val yd = size.height * (1f - (s.netDownKbps / peak).coerceIn(0f, 1f))
                            val yu = size.height * (1f - (s.netUpKbps / peak).coerceIn(0f, 1f))
                            if (i == 0) { downPath.moveTo(x, yd); upPath.moveTo(x, yu) }
                            else { downPath.lineTo(x, yd); upPath.lineTo(x, yu) }
                        }
                        drawLine(c.line, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f))
                        drawPath(downPath, BkAndroid, style = Stroke(width = 2.4f))
                        drawPath(upPath, BkDebian, style = Stroke(width = 2.0f))
                    }
                }
            }
        }

        item { Text("Servicios del contenedor", color = c.tx, style = MaterialTheme.typography.titleMedium) }
        items(state.services, key = { it.id }) { svc ->
            Surface(shape = RoundedCornerShape(14.dp), color = c.s1, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${svc.name} (${svc.port})", color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Text(svc.description, color = c.tx3, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = svc.running, onCheckedChange = { onToggleService(svc.id, it) })
                }
            }
        }

        item { Text("Procesos (${state.processes.size})", color = c.tx, style = MaterialTheme.typography.titleMedium) }
        items(state.processes, key = { it.pid }) { proc ->
            Surface(shape = RoundedCornerShape(14.dp), color = c.s1, border = BorderStroke(1.dp, c.line), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(proc.pid.toString().padEnd(5), color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(proc.name, color = c.tx, style = MaterialTheme.typography.titleSmall)
                        Text("${proc.user} · ${proc.state} · CPU ${"%.1f".format(proc.cpu)}% · ${"%.0f".format(proc.memMb)} MB", color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onKillProcess(proc.pid) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Finalizar ${proc.name}", tint = Color(0xFFFF6B81), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
