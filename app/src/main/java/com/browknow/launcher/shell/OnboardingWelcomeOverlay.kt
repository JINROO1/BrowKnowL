package com.browknow.launcher.shell

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import com.browknow.launcher.design.Button
import com.browknow.launcher.design.Icon
import com.browknow.launcher.design.OutlinedButton
import com.browknow.launcher.design.Text
import com.browknow.launcher.design.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.browknow.launcher.R
import com.browknow.launcher.bridge.AccentPreset
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.ShizukuMode
import com.browknow.launcher.bridge.WallpaperPreset
import com.browknow.launcher.design.GlassCard
import com.browknow.launcher.design.StatusPill
import com.browknow.launcher.platform.DistroCatalogItem
import com.browknow.launcher.platform.LinuxDistroManager
import com.browknow.launcher.state.LauncherUiState
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkInk
import com.browknow.launcher.ui.theme.BkS0
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlin.math.cos
import kotlin.math.sin

private val ONBOARDING_STEPS = listOf(
    "Bienvenida",
    "Permisos",
    "Motor",
    "Linux",
    "Estilo",
    "Listo"
)

@Composable
fun OnboardingWelcomeOverlay(
    state: LauncherUiState,
    onStepChange: (Int) -> Unit,
    onRequestRuntimePerms: () -> Unit,
    onRefreshPerms: () -> Unit,
    onSelectEngine: (Engine) -> Unit,
    onTryRealRoot: () -> Unit,
    onRevokeRoot: () -> Unit,
    onShizukuStart: (ShizukuMode) -> Unit,
    onShizukuBind: () -> Unit,
    onShizukuStop: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRefreshDevice: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onDownloadDistro: (DistroCatalogItem) -> Unit,
    onCancelDistro: () -> Unit,
    onImportRootfs: (Uri) -> Unit,
    onRemoveRootfs: () -> Unit,
    onTestProot: () -> Unit,
    onToggleDark: (Boolean) -> Unit,
    onSetWallpaper: (WallpaperPreset) -> Unit,
    onPickCustomWallpaper: (Uri) -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onSetAccent: (AccentPreset) -> Unit,
    onToggleNavThreeButtons: (Boolean) -> Unit,
    onToggleWidgetEnabled: (String, Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val c = LocalBrowKnowColors.current
    val ctx = LocalContext.current
    val step = state.onboardingStep.coerceIn(0, ONBOARDING_STEPS.lastIndex)
    var rroStatusMsg by remember { mutableStateOf("") }

    val permIntentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onRefreshPerms() }

    val rroExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            rroStatusMsg = runCatching {
                com.browknow.launcher.platform.RroModuleInstaller.exportModuleToUri(ctx, uri).second
            }.getOrElse { it.message ?: "Error exportando ZIP RRO" }
        }
    }

    val tarPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportRootfs(uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomWallpaper(uri)
    }

    fun launchPermissionIntentSafe(intent: Intent) {
        runCatching { permIntentLauncher.launch(intent) }.onFailure {
            runCatching { ctx.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    val inf = rememberInfiniteTransition(label = "splash_glow")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BkInk)
    ) {
        // Atmospheric animated backdrop matching BrowKnow petrol/cyan/emerald/debian palette
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 1f) return@Canvas
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF040D12), BkS0, Color(0xFF06151B))
                )
            )
            val cx1 = size.width * (0.2f + 0.12f * sin(phase))
            val cy1 = size.height * (0.18f + 0.05f * cos(phase))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BkCyan.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx1, cy1),
                    radius = size.minDimension * 0.85f
                ),
                radius = size.minDimension * 0.85f,
                center = Offset(cx1, cy1)
            )
            val cx2 = size.width * (0.85f - 0.1f * cos(phase))
            val cy2 = size.height * (0.78f - 0.06f * sin(phase))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BkAndroid.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(cx2, cy2),
                    radius = size.minDimension * 0.78f
                ),
                radius = size.minDimension * 0.78f,
                center = Offset(cx2, cy2)
            )
            val cx3 = size.width * (0.78f + 0.08f * sin(phase * 1.2f))
            val cy3 = size.height * 0.22f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BkDebian.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(cx3, cy3),
                    radius = size.minDimension * 0.55f
                ),
                radius = size.minDimension * 0.55f,
                center = Offset(cx3, cy3)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top progress header (hidden on hero splash step 0 for clean first impression)
            if (step > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = "PASO ${step}/${ONBOARDING_STEPS.lastIndex} · ${ONBOARDING_STEPS[step].uppercase()}",
                            color = BkCyan,
                            compact = true
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("onboarding_skip_top")
                        ) {
                            Text("Omitir guía", color = c.tx2)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { step.toFloat() / ONBOARDING_STEPS.lastIndex.toFloat() },
                        color = BkCyan,
                        trackColor = c.line,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Step content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { if (forward) it / 6 else -it / 6 }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { if (forward) -it / 6 else it / 6 })
                    },
                    label = "onboarding_step"
                ) { s ->
                    when (s) {
                        0 -> WelcomeSplashHeroStep(state = state, phase = phase)
                        1 -> OnboardingPermissionsStep(
                            permissions = state.permissions,
                            onRequestRuntimePerms = onRequestRuntimePerms,
                            onRefreshPerms = onRefreshPerms,
                            onOpenPermissionIntent = ::launchPermissionIntentSafe
                        )
                        2 -> OnboardingEngineStep(
                            state = state,
                            rroStatusMsg = rroStatusMsg,
                            onSetRroStatusMsg = { rroStatusMsg = it },
                            onExportRroZip = {
                                runCatching {
                                    rroExportLauncher.launch(com.browknow.launcher.platform.RroModuleInstaller.MODULE_FILENAME)
                                }
                            },
                            onSelectEngine = onSelectEngine,
                            onTryRealRoot = onTryRealRoot,
                            onRevokeRoot = onRevokeRoot,
                            onShizukuStart = onShizukuStart,
                            onShizukuBind = onShizukuBind,
                            onShizukuStop = onShizukuStop,
                            onOpenShizukuApp = onOpenShizukuApp,
                            onRefreshDevice = onRefreshDevice,
                            onTestProot = onTestProot
                        )
                        3 -> OnboardingLinuxStep(
                            state = state,
                            onRefreshCatalog = onRefreshCatalog,
                            onDownloadDistro = onDownloadDistro,
                            onCancelDistro = onCancelDistro,
                            onPickRootfsArchive = { runCatching { tarPickerLauncher.launch(arrayOf("*/*")) } },
                            onRemoveRootfs = onRemoveRootfs,
                            onTestProot = onTestProot
                        )
                        4 -> OnboardingStyleStep(
                            state = state,
                            onToggleDark = onToggleDark,
                            onSetWallpaper = onSetWallpaper,
                            onPickCustomPhoto = {
                                runCatching {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            },
                            onClearCustomWallpaper = onClearCustomWallpaper,
                            onSetAccent = onSetAccent,
                            onToggleNavThreeButtons = onToggleNavThreeButtons,
                            onToggleWidgetEnabled = onToggleWidgetEnabled
                        )
                        else -> OnboardingSummaryStep(state = state)
                    }
                }
            }

            // Bottom action bar
            Surface(
                color = Color(0xCC071318),
                border = BorderStroke(1.dp, c.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (step == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                onClick = { onStepChange(1) },
                                colors = ButtonDefaults.buttonColors(containerColor = BkAndroid, contentColor = BkInk),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("onboarding_start_btn")
                            ) {
                                Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Comenzar configuración", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = onFinish,
                                modifier = Modifier.testTag("onboarding_skip_splash")
                            ) {
                                Text("Entrar directamente (configurar después)", color = c.tx2)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onStepChange(step - 1) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("onboarding_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atrás", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = {
                                    if (step < ONBOARDING_STEPS.lastIndex) onStepChange(step + 1) else onFinish()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (step == ONBOARDING_STEPS.lastIndex) BkAndroid else BkCyan,
                                    contentColor = BkInk
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag(if (step == ONBOARDING_STEPS.lastIndex) "onboarding_finish_btn" else "onboarding_next_btn")
                            ) {
                                Text(
                                    if (step == ONBOARDING_STEPS.lastIndex) "Entrar a BrowKnow" else "Siguiente",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    if (step == ONBOARDING_STEPS.lastIndex) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null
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
private fun WelcomeSplashHeroStep(state: LauncherUiState, phase: Float) {
    val c = LocalBrowKnowColors.current
    val dev = state.realDevice
    val bundledCount = dev?.let {
        listOf(it.hasLibProot, it.hasLibLoader, it.hasLibTalloc, it.hasLibCore).count { ok -> ok }
    } ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(152.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.48f
                    drawCircle(
                        color = BkCyan.copy(alpha = 0.25f + 0.08f * sin(phase)),
                        radius = r,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = BkAndroid.copy(alpha = 0.2f),
                        radius = r * 0.84f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                Image(
                    painter = painterResource(R.drawable.ic_browknow_fg_1798116390712),
                    contentDescription = "Emblema BrowKnow Launcher",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                )
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                    text = "ANDROID + LINUX · ${LinuxDistroManager.detectLinuxArch().uppercase()}",
                    color = BkCyan,
                    compact = true
                )
                Text(
                    "BrowKnow Launcher",
                    color = c.tx,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Tu launcher nativo con consola real, librerías W^X de 16 KB precompiladas y entorno Linux con proot.",
                    color = c.tx2,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Estado real detectado", color = c.tx, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        HeroMetricTile("SDK", "${dev?.sdkInt ?: state.caps.api.code}", BkCyan, Modifier.weight(1f))
                        HeroMetricTile("W^X 16K", "$bundledCount/4 libs", if (bundledCount == 4) BkAndroid else BkAmber, Modifier.weight(1f))
                        HeroMetricTile("Rust JNI", if (dev?.nativeCoreLoaded == true) "OK" else "…", if (dev?.nativeCoreLoaded == true) BkAndroid else BkAmber, Modifier.weight(1f))
                    }
                    Text(
                        dev?.let { "${it.deviceModel} · pageSize ${it.pageSize / 1024} KB · uid=${it.uid}" }
                            ?: "Sondeando hardware y librerías nativas...",
                        color = c.tx3,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GuideFeatureRow(Icons.Rounded.Security, BkAmber, "1. Permisos guiados", "Launcher predeterminado, notificaciones, brillo y acceso a uso.")
                GuideFeatureRow(Icons.Rounded.Memory, BkShizuku, "2. Motor y privilegios", "Elige Estándar, Root (su) o Shizuku y selecciona proot o chroot.")
                GuideFeatureRow(Icons.Rounded.Terminal, BkAndroid, "3. Entorno Linux", "Descarga Debian 13, Debian 12, Ubuntu 24.04 o Alpine con SHA-256.")
                GuideFeatureRow(Icons.Rounded.Palette, BkCyan, "4. Estilo y widgets", "Elige fondo, color de acento, tema y widgets antes de entrar.")
            }
        }
    }
}

@Composable
private fun OnboardingSummaryStep(state: LauncherUiState) {
    val c = LocalBrowKnowColors.current
    val actionable = state.permissions.filter { it.settingsIntent != null }
    val permsOk = actionable.count { it.granted }
    val dev = state.realDevice
    val bundledCount = dev?.let {
        listOf(it.hasLibProot, it.hasLibLoader, it.hasLibTalloc, it.hasLibCore).count { ok -> ok }
    } ?: 0
    val enabledWidgets = state.widgets.count { it.enabled }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("¡Todo listo para entrar!", color = c.tx, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Revisa el resumen de tu configuración inicial y las guías rápidas de uso.", color = c.tx2, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), solid = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryCheckRow("Permisos concedidos", "$permsOk / ${actionable.size}", permsOk == actionable.size && actionable.isNotEmpty())
                    SummaryCheckRow(
                        "Motor y privilegio",
                        "${state.privilege.engineLabel.text} · uid=${state.privilege.uid}",
                        true
                    )
                    SummaryCheckRow("Binarios nativos W^X (16 KB)", "$bundledCount / 4 (.so)", bundledCount == 4)
                    SummaryCheckRow("Rootfs Linux (proot)", state.installedDistroMeta?.label ?: "Omitido (disponible en Sesión)", dev?.rootfsInstalled == true)
                    SummaryCheckRow(
                        "Fondo y widgets",
                        "${if (state.config.useCustomWallpaper) "Imagen propia" else state.config.wallpaper.title} · $enabledWidgets widgets",
                        true
                    )
                }
            }
        }
        item {
            Text("Guía rápida", color = c.tx, style = MaterialTheme.typography.titleMedium)
        }
        item {
            GuideFeatureRow(
                Icons.Rounded.Terminal,
                BkCyan,
                "Terminal híbrida",
                "Escribe comandos Android directos o usa el prefijo proot: (ej. proot:uname -a) para ejecutar dentro de Linux."
            )
        }
        item {
            GuideFeatureRow(
                Icons.Rounded.Memory,
                BkAndroid,
                "App Sesión y Motor",
                "Descarga, cambia o elimina distros Linux, importa archivos .tar/.tar.xz y prueba libproot.so cuando quieras."
            )
        }
        item {
            GuideFeatureRow(
                Icons.Rounded.Palette,
                BkDebian,
                "Reabrir esta guía",
                "Puedes volver a abrir este asistente, ajustar permisos o personalizar widgets desde Ajustes → General."
            )
        }
    }
}

@Composable
private fun HeroMetricTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val c = LocalBrowKnowColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = c.s1,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = c.tx3, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
            Text(value, color = color, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GuideFeatureRow(icon: ImageVector, color: Color, title: String, subtitle: String) {
    val c = LocalBrowKnowColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.s1.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, c.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = c.tx, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, color = c.tx2, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SummaryCheckRow(title: String, detail: String, ok: Boolean) {
    val c = LocalBrowKnowColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (ok) BkAndroid else BkAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = c.tx, style = MaterialTheme.typography.bodyMedium)
            Text(detail, color = c.tx2, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
        }
        StatusPill(if (ok) "OK" else "OPCIONAL", if (ok) BkAndroid else BkAmber, compact = true)
    }
}
