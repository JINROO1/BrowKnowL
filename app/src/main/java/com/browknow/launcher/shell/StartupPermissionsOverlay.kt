package com.browknow.launcher.shell

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Security
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.PermissionStatusItem
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors

@Composable
fun StartupPermissionsOverlay(
    permissions: List<PermissionStatusItem>,
    onRequestRuntimeAgain: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val intentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onRefresh() }

    val actionable = permissions.filter { it.settingsIntent != null }
    val grantedCount = actionable.count { it.granted }
    val nextMissing = actionable.firstOrNull { !it.granted }

    fun launchPermissionIntent(item: PermissionStatusItem) {
        val intent = item.settingsIntent ?: return
        runCatching {
            intentLauncher.launch(intent)
        }.onFailure {
            runCatching { ctx.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            solid = true
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        if (nextMissing == null) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (nextMissing == null) BkAndroid else BkAmber
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Permisos del sistema",
                            color = c.tx,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "$grantedCount de ${actionable.size} concedidos",
                            color = c.tx2,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    StatusPill(
                        text = if (nextMissing == null) "LISTO" else "PENDIENTE",
                        color = if (nextMissing == null) BkAndroid else BkAmber,
                        compact = true
                    )
                }

                Text(
                    "Los permisos estándar se solicitan automáticamente. Los permisos especiales de Android requieren confirmación manual en sus pantallas del sistema.",
                    color = c.tx2,
                    style = MaterialTheme.typography.bodySmall
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(actionable, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.s1,
                            border = BorderStroke(
                                1.dp,
                                (if (p.granted) BkAndroid else BkAmber).copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            p.title,
                                            color = c.tx,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StatusPill(
                                            if (p.granted) "OK" else "FALTA",
                                            if (p.granted) BkAndroid else BkAmber,
                                            compact = true
                                        )
                                    }
                                    Text(
                                        p.permissionName,
                                        color = BkCyan,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (!p.granted) {
                                    OutlinedButton(
                                        onClick = { launchPermissionIntent(p) },
                                        modifier = Modifier.testTag("startup_perm_${p.id}")
                                    ) {
                                        Text("Conceder", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }

                if (nextMissing != null) {
                    Button(
                        onClick = {
                            onRequestRuntimeAgain()
                            launchPermissionIntent(nextMissing)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BkAndroid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("startup_perm_next")
                    ) {
                        Text(
                            "Conceder siguiente: ${nextMissing.title}",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onRequestRuntimeAgain()
                            onRefresh()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Verificar", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (nextMissing == null) BkAndroid else c.s2
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("startup_perm_continue")
                    ) {
                        Text(
                            if (nextMissing == null) "Entrar" else "Continuar",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
