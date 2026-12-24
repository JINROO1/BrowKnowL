package com.browknow.launcher.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.browknow.launcher.bridge.WallpaperPreset
import com.browknow.launcher.ui.theme.BkAmber
import com.browknow.launcher.ui.theme.BkAndroid
import com.browknow.launcher.ui.theme.BkCyan
import com.browknow.launcher.ui.theme.BkDebian
import com.browknow.launcher.ui.theme.BkShizuku
import com.browknow.launcher.ui.theme.BkViolet
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BrowKnowWallpaper(
    preset: WallpaperPreset,
    darkTheme: Boolean,
    particlesEnabled: Boolean,
    animationsEnabled: Boolean,
    customBitmap: ImageBitmap? = null,
    useCustomWallpaper: Boolean = false,
    wallpaperDim: Float = 0.28f,
    modifier: Modifier = Modifier
) {
    if (useCustomWallpaper && customBitmap != null) {
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Fondo de pantalla personalizado",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = wallpaperDim.coerceIn(0f, 0.8f)))
            )
        }
        return
    }

    val drift = if (animationsEnabled && particlesEnabled) {
        val transition = rememberInfiniteTransition(label = "wall_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        )
        value
    } else 0.7f

    val palette = when (preset) {
        WallpaperPreset.OCASO -> if (darkTheme) {
            listOf(Color(0xFF04090C), Color(0xFF091B24), Color(0xFF142D35), BkAndroid.copy(alpha = 0.24f), BkDebian.copy(alpha = 0.22f))
        } else {
            listOf(Color(0xFFE7F2F0), Color(0xFFD5E9E6), Color(0xFFCFE0EA), BkAndroid.copy(alpha = 0.20f), BkDebian.copy(alpha = 0.14f))
        }
        WallpaperPreset.CINTAS -> if (darkTheme) {
            listOf(Color(0xFF050B11), Color(0xFF0C1826), Color(0xFF1A1024), BkCyan.copy(alpha = 0.24f), BkDebian.copy(alpha = 0.28f))
        } else {
            listOf(Color(0xFFEAF2F8), Color(0xFFDCEBF5), Color(0xFFF2E2EC), BkCyan.copy(alpha = 0.20f), BkDebian.copy(alpha = 0.16f))
        }
        WallpaperPreset.CIRCUITO -> if (darkTheme) {
            listOf(Color(0xFF09060B), Color(0xFF190C18), Color(0xFF0E1B22), BkDebian.copy(alpha = 0.30f), BkViolet.copy(alpha = 0.20f))
        } else {
            listOf(Color(0xFFF6ECF2), Color(0xFFEDDCE6), Color(0xFFE2E9F2), BkDebian.copy(alpha = 0.18f), BkViolet.copy(alpha = 0.14f))
        }
        WallpaperPreset.AMBAR -> if (darkTheme) {
            listOf(Color(0xFF0D0906), Color(0xFF21150D), Color(0xFF0F1E22), BkAmber.copy(alpha = 0.28f), BkDebian.copy(alpha = 0.16f))
        } else {
            listOf(Color(0xFFF8F0E6), Color(0xFFF2E1CE), Color(0xFFE4ECEC), BkAmber.copy(alpha = 0.22f), BkDebian.copy(alpha = 0.12f))
        }
        WallpaperPreset.INDIGO -> if (darkTheme) {
            listOf(Color(0xFF060914), Color(0xFF101936), Color(0xFF0C2228), BkShizuku.copy(alpha = 0.30f), BkCyan.copy(alpha = 0.20f))
        } else {
            listOf(Color(0xFFEAEEF9), Color(0xFFDCE4F5), Color(0xFFE1EEF0), BkShizuku.copy(alpha = 0.20f), BkCyan.copy(alpha = 0.14f))
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(palette[0], palette[1], palette[2]),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        val orb1Center = Offset(w * (0.22f + sin(drift) * 0.04f), h * (0.24f + cos(drift) * 0.03f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette[3], Color.Transparent),
                center = orb1Center,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = orb1Center
        )

        val orb2Center = Offset(w * (0.82f + cos(drift) * 0.05f), h * (0.76f + sin(drift) * 0.04f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette[4], Color.Transparent),
                center = orb2Center,
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = orb2Center
        )

        val ribbonColor = if (darkTheme) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.035f)
        for (i in 0..2) {
            val yBase = h * (0.28f + i * 0.22f)
            val path = Path().apply {
                moveTo(0f, yBase)
                cubicTo(
                    w * 0.28f, yBase - h * 0.09f + sin(drift + i) * 18f,
                    w * 0.72f, yBase + h * 0.11f + cos(drift + i) * 18f,
                    w, yBase - h * 0.04f
                )
            }
            drawPath(path, color = ribbonColor, style = Stroke(width = 2.2f))
        }

        if (preset == WallpaperPreset.CIRCUITO) {
            val step = (w / 10f).coerceAtLeast(36f)
            val lineCol = BkDebian.copy(alpha = if (darkTheme) 0.08f else 0.06f)
            var x = 0f
            while (x < w) {
                drawLine(lineCol, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(lineCol, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }
        } else {
            val ringCol = if (darkTheme) Color.White.copy(alpha = 0.028f) else Color.Black.copy(alpha = 0.02f)
            val cx = w * 0.78f
            val cy = h * 0.20f
            for (r in 1..4) {
                drawCircle(
                    color = ringCol,
                    radius = w * (0.14f * r),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        if (particlesEnabled) {
            val dotBase = if (darkTheme) Color.White else palette[3]
            for (i in 0 until 14) {
                val fx = ((i * 73) % 100) / 100f
                val fy = ((i * 41 + 17) % 100) / 100f
                val px = w * fx + sin(drift + i * 0.9f) * 14f
                val py = h * fy + cos(drift * 0.8f + i * 1.1f) * 18f
                val radius = (1.6f + (i % 3) * 0.9f)
                drawCircle(
                    color = dotBase.copy(alpha = 0.14f + (i % 3) * 0.06f),
                    radius = radius,
                    center = Offset(px, py)
                )
            }
        }

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (darkTheme) 0.34f else 0.06f)),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.78f
            )
        )
    }
}
