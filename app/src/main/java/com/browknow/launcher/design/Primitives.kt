package com.browknow.launcher.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.browknow.launcher.bridge.AccentPreset
import com.browknow.launcher.bridge.AppId
import com.browknow.launcher.bridge.AppWorld
import com.browknow.launcher.bridge.Engine
import com.browknow.launcher.bridge.PrivTier
import com.browknow.launcher.bridge.PrivilegeState
import com.browknow.launcher.bridge.ToastItem
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkRed
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.BkViolet
import com.browknow.launcher.ui.theme.JetBrainsMonoFontFamily
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlin.math.cos
import kotlin.math.sin

fun accentColorFor(preset: AccentPreset): Color = when (preset) {
    AccentPreset.CYAN -> BkCyan
    AccentPreset.ANDROID -> BkAndroid
    AccentPreset.DEBIAN -> BkDebian
    AccentPreset.SHIZUKU -> BkShizuku
    AccentPreset.AMBER -> BkAmber
    AccentPreset.VIOLET -> BkViolet
}

fun appIconVector(app: AppId): ImageVector = when (app) {
    AppId.ENGINE -> Icons.Rounded.Memory
    AppId.TERMINAL -> Icons.Rounded.Terminal
    AppId.DESKTOP -> Icons.Rounded.DesktopWindows
    AppId.PACKAGES -> Icons.Rounded.Inventory2
    AppId.FILES -> Icons.Rounded.Folder
    AppId.MONITOR -> Icons.Rounded.DeveloperBoard
    AppId.SESSION -> Icons.Rounded.ViewInAr
    AppId.SETTINGS -> Icons.Rounded.Settings
    AppId.SHIZUKU -> Icons.Rounded.Security
    AppId.CALC -> Icons.Rounded.Calculate
    AppId.NOTES -> Icons.Rounded.Description
    AppId.CAMERA -> Icons.Rounded.CameraAlt
    AppId.GALLERY -> Icons.Rounded.PhotoLibrary
    AppId.MUSIC -> Icons.Rounded.MusicNote
    AppId.MESSAGES -> Icons.Rounded.ChatBubble
    AppId.BROWSER -> Icons.Rounded.Public
    AppId.CLOCK -> Icons.Rounded.Schedule
}

fun appWorldColor(app: AppId): Color = when (app) {
    AppId.SHIZUKU -> BkShizuku
    AppId.ENGINE -> BkViolet
    else -> when (app.world) {
        AppWorld.ANDROID -> BkAndroid
        AppWorld.LINUX -> BkDebian
        AppWorld.SYSTEM -> BkShizuku
    }
}

fun appIconGradient(app: AppId): List<Color> = when (app) {
    AppId.ENGINE -> listOf(Color(0xFF4F46E5), Color(0xFF0EA5E9))
    AppId.TERMINAL -> listOf(Color(0xFF1F2937), Color(0xFFBE123C))
    AppId.DESKTOP -> listOf(Color(0xFF9333EA), Color(0xFFE11D48))
    AppId.PACKAGES -> listOf(Color(0xFFFF2D6F), Color(0xFF9333EA))
    AppId.FILES -> listOf(Color(0xFF0284C7), Color(0xFF0F766E))
    AppId.MONITOR -> listOf(Color(0xFF0891B2), Color(0xFF3DDC84))
    AppId.SESSION -> listOf(Color(0xFFBE185D), Color(0xFF4C1D95))
    AppId.SETTINGS -> listOf(Color(0xFF334155), Color(0xFF475569))
    AppId.SHIZUKU -> listOf(Color(0xFF4F46E5), Color(0xFF6E8BFF))
    AppId.CALC -> listOf(Color(0xFFD97706), Color(0xFFF59E0B))
    AppId.NOTES -> listOf(Color(0xFFCA8A04), Color(0xFFEAB308))
    AppId.CAMERA -> listOf(Color(0xFF0F766E), Color(0xFF3DDC84))
    AppId.GALLERY -> listOf(Color(0xFF7C3AED), Color(0xFFFF2D6F))
    AppId.MUSIC -> listOf(Color(0xFF059669), Color(0xFF06B6D4))
    AppId.MESSAGES -> listOf(Color(0xFF16A34A), Color(0xFF3DDC84))
    AppId.BROWSER -> listOf(Color(0xFF2563EB), Color(0xFF35D6FF))
    AppId.CLOCK -> listOf(Color(0xFF0D9488), Color(0xFF38BDF8))
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    solid: Boolean = false,
    content: @Composable () -> Unit
) {
    val c = LocalBrowKnowColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = if (solid) c.glassCard else c.glassPanel,
        border = BorderStroke(1.dp, c.line),
        tonalElevation = if (solid) 2.dp else 0.dp
    ) {
        content()
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.36f), CircleShape)
            .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 2.dp else 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = color,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SquircleAppIcon(
    app: AppId,
    iconSize: Dp,
    showLabel: Boolean = true,
    badgeCount: Int = 0,
    shapeStyle: com.browknow.launcher.platform.IconShapeStyle = com.browknow.launcher.platform.IconShapeStyle.SQUIRCLE,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val grad = appIconGradient(app)
    val worldDot = appWorldColor(app)
    val shape = when (shapeStyle) {
        com.browknow.launcher.platform.IconShapeStyle.SQUIRCLE -> RoundedCornerShape((iconSize.value * 0.28f).dp)
        com.browknow.launcher.platform.IconShapeStyle.CIRCLE -> CircleShape
        com.browknow.launcher.platform.IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape((iconSize.value * 0.14f).dp)
        com.browknow.launcher.platform.IconShapeStyle.TEARDROP -> RoundedCornerShape(
            topStart = (iconSize.value * 0.5f).dp,
            topEnd = (iconSize.value * 0.5f).dp,
            bottomStart = (iconSize.value * 0.5f).dp,
            bottomEnd = (iconSize.value * 0.12f).dp
        )
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("app_icon_${app.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(iconSize.coerceAtLeast(48.dp))) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(Brush.linearGradient(grad))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)),
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Subtle specular sheen top arc
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.minDimension <= 1f) return@Canvas
                    drawOval(
                        color = Color.White.copy(alpha = 0.14f),
                        topLeft = Offset(-size.width * 0.15f, -size.height * 0.35f),
                        size = Size(size.width * 1.3f, size.height * 0.7f)
                    )
                }
                Icon(
                    imageVector = appIconVector(app),
                    contentDescription = app.title,
                    tint = Color.White,
                    modifier = Modifier.size((iconSize.value * 0.50f).dp.coerceIn(22.dp, 36.dp))
                )
            }

            // World insignia dot (Android green / Debian pink / Shizuku indigo)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(worldDot)
                    .border(1.5.dp, c.s0, CircleShape)
            )

            // Notification / updates badge
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .clip(CircleShape)
                        .background(BkDebian)
                        .border(1.5.dp, c.s0, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.shortTitle,
                color = c.tx,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Signature «núcleo dual» SVG-style Canvas ring (§12):
 * Arc fill reflects privilege tier (none 18%, adb 55%, root 100%) with orbiting node.
 */
@Composable
fun CoreGauge(
    privilege: PrivilegeState,
    engine: Engine,
    animationsEnabled: Boolean,
    sizeDp: Dp = 116.dp,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    val sweepFraction = when (privilege.tier) {
        PrivTier.NONE -> 0.18f
        PrivTier.SHIZUKU_ADB -> 0.55f
        PrivTier.SHIZUKU_ROOT, PrivTier.ROOT -> 1.0f
    }
    val ringColor = when (privilege.tier) {
        PrivTier.NONE -> BkDebian
        PrivTier.SHIZUKU_ADB -> BkShizuku
        PrivTier.SHIZUKU_ROOT -> BkCyan
        PrivTier.ROOT -> BkAmber
    }

    val orbitAngle = if (animationsEnabled) {
        val t = rememberInfiniteTransition(label = "core_orbit")
        val a by t.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
            label = "orbit"
        )
        a
    } else 40f

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 1f) return@Canvas
            val strokeW = size.minDimension * 0.085f
            val inset = strokeW * 0.9f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            if (arcSize.minDimension <= 1f) return@Canvas

            // Outer track
            drawArc(
                color = c.line,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW)
            )
            // Secondary subtle Android inner ring
            drawCircle(
                color = BkAndroid.copy(alpha = 0.22f),
                radius = size.minDimension * 0.36f,
                style = Stroke(width = 2.dp.toPx())
            )
            // Active privilege arc
            drawArc(
                brush = Brush.sweepGradient(listOf(BkAndroid, ringColor, BkDebian, ringColor)),
                startAngle = -90f,
                sweepAngle = 360f * sweepFraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            // Orbiting node dot
            val rad = Math.toRadians((orbitAngle - 90f).toDouble())
            val orbitR = arcSize.width / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val dotPos = Offset(
                center.x + (cos(rad) * orbitR).toFloat(),
                center.y + (sin(rad) * orbitR).toFloat()
            )
            drawCircle(color = ringColor.copy(alpha = 0.35f), radius = strokeW * 0.95f, center = dotPos)
            drawCircle(color = Color.White, radius = strokeW * 0.42f, center = dotPos)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (engine == Engine.CHROOT) "CHROOT" else "PROOT",
                color = c.tx,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "uid ${privilege.uid}",
                color = ringColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ToastHost(
    toasts: List<ToastItem>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalBrowKnowColors.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        toasts.forEach { toast ->
            val accent = when (toast.kind) {
                "ok" -> BkAndroid
                "warn" -> BkAmber
                "err" -> BkRed
                else -> BkCyan
            }
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.s2.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = toast.message,
                            color = c.tx,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (toast.undoLabel != null && toast.onUndo != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            TextButton(
                                onClick = {
                                    toast.onUndo.invoke()
                                    onDismiss(toast.id)
                                },
                                modifier = Modifier.testTag("toast_undo_button")
                            ) {
                                Text(toast.undoLabel, color = accent, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                }
            }
        }
    }
}
