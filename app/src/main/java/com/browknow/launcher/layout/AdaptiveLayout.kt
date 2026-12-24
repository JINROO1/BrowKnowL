package com.browknow.launcher.layout

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.min

enum class BkSizeClass { COMPACT, MEDIUM, EXPANDED, LARGE, XLARGE }
enum class BkPosture { PORTRAIT, SQUARE, LANDSCAPE }

/**
 * Exact adaptive algorithm from §3.2 derived purely from the measured container bounds.
 * Zero hardcoded device resolutions or user-agent checks.
 */
@Immutable
data class AdaptiveMetrics(
    val widthDp: Float,
    val heightDp: Float,
    val sizeClass: BkSizeClass,
    val posture: BkPosture,
    val ultraCompact: Boolean,
    val shortHeight: Boolean,
    val iconTarget: Dp,
    val cols: Int,
    val pad: Dp,
    val gap: Dp,
    val cornerRadius: Dp,
    val railWidth: Dp,
    val dockRail: Boolean,
    val widgetColumn: Boolean,
    val listDetail: Boolean,
    val paneColumns: Int
)

fun computeAdaptiveMetrics(
    widthDp: Float,
    heightDp: Float,
    userIconScale: Float = 1f,
    compactDensity: Boolean = false
): AdaptiveMetrics {
    val w = widthDp.coerceAtLeast(1f)
    val h = heightDp.coerceAtLeast(1f)

    val sizeClass = when {
        w < 600f -> BkSizeClass.COMPACT
        w < 840f -> BkSizeClass.MEDIUM
        w < 1200f -> BkSizeClass.EXPANDED
        w < 1600f -> BkSizeClass.LARGE
        else -> BkSizeClass.XLARGE
    }

    val aspect = w / h
    val posture = when {
        aspect > 1.15f -> BkPosture.LANDSCAPE
        aspect < 0.87f -> BkPosture.PORTRAIT
        else -> BkPosture.SQUARE
    }

    val shortSide = min(w, h)
    val ultraCompact = shortSide < 360f
    val shortHeight = h < 460f

    val densityFactor = if (compactDensity) 0.82f else 1f
    val padVal = (w * 0.028f * densityFactor).coerceIn(10f, 22f)
    val gapVal = (w * 0.018f * densityFactor).coerceIn(6f, 16f)
    val baseIcon = (w * 0.13f * userIconScale).coerceIn(46f, 76f)
    val dockRail = (posture == BkPosture.LANDSCAPE && w >= 600f) || w >= 840f
    val widgetColumn = w >= 840f || (posture != BkPosture.PORTRAIT && w >= 600f)
    val listDetail = w >= 1200f
    val railVal = if (dockRail) (w * 0.09f).coerceIn(66f, 90f) else 0f

    val availForGrid = if (widgetColumn) {
        (w - railVal) * 0.66f - padVal * 2f
    } else {
        w - railVal - padVal * 2f
    }
    val rawCols = floor((availForGrid / (baseIcon + gapVal * 1.4f)).toDouble()).toInt()
    val cols = rawCols.coerceIn(3, 10)
    val paneColumns = when {
        sizeClass == BkSizeClass.LARGE || sizeClass == BkSizeClass.XLARGE -> 3
        sizeClass == BkSizeClass.MEDIUM || sizeClass == BkSizeClass.EXPANDED -> 2
        else -> 1
    }

    return AdaptiveMetrics(
        widthDp = w,
        heightDp = h,
        sizeClass = sizeClass,
        posture = posture,
        ultraCompact = ultraCompact,
        shortHeight = shortHeight,
        iconTarget = baseIcon.dp,
        cols = cols,
        pad = padVal.dp,
        gap = gapVal.dp,
        cornerRadius = (w * 0.032f).coerceIn(14f, 26f).dp,
        railWidth = railVal.dp,
        dockRail = dockRail,
        widgetColumn = widgetColumn,
        listDetail = listDetail,
        paneColumns = paneColumns
    )
}

val LocalAdaptiveMetrics = staticCompositionLocalOf {
    computeAdaptiveMetrics(412f, 915f)
}
