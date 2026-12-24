package com.browknow.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BrowKnowColors(
    val isDark: Boolean,
    val accent: Color,
    val android: Color = BkAndroid,
    val debian: Color = BkDebian,
    val shizuku: Color = BkShizuku,
    val violet: Color = BkViolet,
    val cyan: Color = BkCyan,
    val amber: Color = BkAmber,
    val red: Color = BkRed,
    val lime: Color = BkLime,
    val ok: Color = BkAndroid,
    val warn: Color = BkAmber,
    val danger: Color = BkRed,
    val info: Color = BkCyan,
    val ink: Color,
    val s0: Color,
    val s1: Color,
    val s2: Color,
    val s3: Color,
    val glassPanel: Color,
    val glassCard: Color,
    val tx: Color,
    val tx2: Color,
    val tx3: Color,
    val line: Color,
    val line2: Color,
    val highlight: Color
)

val LocalBrowKnowColors = staticCompositionLocalOf {
    BrowKnowColors(
        isDark = true,
        accent = BkCyan,
        ink = BkInk,
        s0 = BkS0,
        s1 = BkS1,
        s2 = BkS2,
        s3 = BkS3,
        glassPanel = Color(0xB80C1A20),
        glassCard = Color(0xCC10222A),
        tx = BkTx,
        tx2 = BkTx2,
        tx3 = BkTx3,
        line = BkLine,
        line2 = BkLine2,
        highlight = BkHighlight
    )
}

private val BrowKnowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BrowKnowTheme(
    darkTheme: Boolean = true,
    accent: Color = BkCyan,
    glassOpacity: Float = 0.78f,
    content: @Composable () -> Unit
) {
    val bkColors = if (darkTheme) {
        BrowKnowColors(
            isDark = true,
            accent = accent,
            ink = BkInk,
            s0 = BkS0,
            s1 = BkS1,
            s2 = BkS2,
            s3 = BkS3,
            glassPanel = BkS1.copy(alpha = glassOpacity.coerceIn(0.4f, 0.96f)),
            glassCard = BkS2.copy(alpha = (glassOpacity + 0.08f).coerceIn(0.5f, 0.98f)),
            tx = BkTx,
            tx2 = BkTx2,
            tx3 = BkTx3,
            line = BkLine,
            line2 = BkLine2,
            highlight = BkHighlight
        )
    } else {
        BrowKnowColors(
            isDark = false,
            accent = accent,
            ok = Color(0xFF128E4F),
            warn = Color(0xFFB86B00),
            danger = Color(0xFFC81E42),
            info = Color(0xFF027EA3),
            ink = Color(0xFFE3ECEB),
            s0 = BkLightBg,
            s1 = BkLightS1,
            s2 = BkLightS2,
            s3 = BkLightS3,
            glassPanel = BkLightS1.copy(alpha = (glassOpacity + 0.12f).coerceIn(0.68f, 0.98f)),
            glassCard = BkLightS2.copy(alpha = (glassOpacity + 0.14f).coerceIn(0.72f, 0.99f)),
            tx = BkLightTx,
            tx2 = BkLightTx2,
            tx3 = BkLightTx3,
            line = BkLightLine,
            line2 = BkLightLine2,
            highlight = Color(0x33FFFFFF)
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = BkInk,
            secondary = BkAndroid,
            onSecondary = BkInk,
            tertiary = BkDebian,
            onTertiary = Color.White,
            background = BkS0,
            onBackground = BkTx,
            surface = BkS1,
            onSurface = BkTx,
            surfaceVariant = BkS2,
            onSurfaceVariant = BkTx2,
            outline = BkLine,
            outlineVariant = BkLine2,
            error = BkRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = Color(0xFF128E4F),
            onSecondary = Color.White,
            tertiary = Color(0xFFD61D59),
            onTertiary = Color.White,
            background = BkLightBg,
            onBackground = BkLightTx,
            surface = BkLightS1,
            onSurface = BkLightTx,
            surfaceVariant = BkLightS2,
            onSurfaceVariant = BkLightTx2,
            outline = BkLightLine,
            outlineVariant = BkLightLine2,
            error = Color(0xFFC81E42),
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalBrowKnowColors provides bkColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BrowKnowTypography,
            shapes = BrowKnowShapes,
            content = content
        )
    }
}
