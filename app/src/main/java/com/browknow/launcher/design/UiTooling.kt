package com.browknow.launcher.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ChipBorder
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.browknow.launcher.platform.ActionTooltipRegistry
import com.browknow.launcher.platform.AppI18n
import com.browknow.launcher.platform.LocalResolvedLanguage
import com.browknow.launcher.platform.ResolvedLanguage
import com.browknow.launcher.ui.theme.LocalBrowKnowColors
import kotlinx.coroutines.delay

/**
 * Collects the first readable text or icon contentDescription rendered inside an interactive
 * button/chip/tab so that any component automatically gets a descriptive long-press tooltip
 * without boilerplate changes across hundreds of callsites.
 */
class TooltipLabelHolder {
    var primaryText: String = ""
    var fallbackIconDescription: String = ""

    fun reset() {
        primaryText = ""
        fallbackIconDescription = ""
    }

    fun recordText(text: String) {
        if (primaryText.isBlank() && text.isNotBlank()) {
            primaryText = text
        }
    }

    fun recordIcon(desc: String?) {
        if (fallbackIconDescription.isBlank() && !desc.isNullOrBlank()) {
            fallbackIconDescription = desc
        }
    }

    fun resolve(): String = primaryText.ifBlank { fallbackIconDescription }
}

val LocalTooltipLabelHolder = compositionLocalOf<TooltipLabelHolder?> { null }

@Composable
fun rememberTooltipLabelHolder(): TooltipLabelHolder = remember { TooltipLabelHolder() }

/**
 * Attaches a non-intrusive long-press info detector onto any interactive control's [Modifier].
 * - Short taps pass through untouched (preserving ripple and click behavior).
 * - Dragging past touchSlop passes through untouched (preserving scroll containers).
 * - Holding longer than [longPressTimeoutMillis] shows the tooltip and consumes the release event
 *   so destructive or primary clicks do NOT fire accidentally when releasing the long-press.
 */
@Composable
fun Modifier.longPressTooltipGesture(
    holder: TooltipLabelHolder?,
    explicitLabel: String? = null,
    customTooltip: String? = null,
    onShowTooltip: (label: String, custom: String?) -> Unit
): Modifier {
    val haptic = LocalHapticFeedback.current
    val currentExplicit by rememberUpdatedState(explicitLabel)
    val currentCustom by rememberUpdatedState(customTooltip)
    val currentOnShow by rememberUpdatedState(onShowTooltip)

    return this.pointerInput(holder) {
        awaitPointerEventScope {
            while (true) {
                val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                val down = downEvent.changes.firstOrNull() ?: continue
                if (!down.pressed || down.previousPressed) continue
                val downPos = down.position
                val downId = down.id
                val timeoutMs = viewConfiguration.longPressTimeoutMillis
                val touchSlop = viewConfiguration.touchSlop
                var cancelled = false

                withTimeoutOrNull(timeoutMs) {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == downId } ?: ev.changes.firstOrNull()
                        if (ch == null || !ch.pressed) {
                            cancelled = true
                            break
                        }
                        if ((ch.position - downPos).getDistance() > touchSlop) {
                            cancelled = true
                            break
                        }
                    }
                }
                if (cancelled) continue

                val label = currentExplicit?.takeIf { it.isNotBlank() } ?: holder?.resolve().orEmpty()
                if (label.isNotBlank() || !currentCustom.isNullOrBlank()) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnShow(label, currentCustom)
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        ev.changes.forEach { it.consume() }
                        if (ev.changes.none { it.pressed }) break
                    }
                }
            }
        }
    }
}

@Composable
fun ActionInfoTooltipPopup(
    visible: Boolean,
    label: String,
    customTooltip: String? = null,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val lang = LocalResolvedLanguage.current
    val info = remember(label, customTooltip, lang) {
        ActionTooltipRegistry.describe(label, customTooltip, lang)
    }
    LaunchedEffect(visible, label, customTooltip) {
        delay(4500L)
        onDismiss()
    }
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val positionProvider = remember(gapPx, marginPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val desiredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                val clampedX = desiredX.coerceIn(
                    marginPx,
                    (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
                )
                val aboveY = anchorBounds.top - popupContentSize.height - gapPx
                val belowY = anchorBounds.bottom + gapPx
                val finalY = if (aboveY >= marginPx) {
                    aboveY
                } else {
                    belowY.coerceAtMost(
                        (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
                    )
                }
                return IntOffset(clampedX, finalY)
            }
        }
    }

    val c = LocalBrowKnowColors.current
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = c.s2.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, c.accent.copy(alpha = 0.55f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(min = 160.dp, max = 290.dp)
                .clickable(onClick = onDismiss)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.Top
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(18.dp).padding(top = 1.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    androidx.compose.material3.Text(
                        text = info.title,
                        color = c.tx,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    androidx.compose.material3.Text(
                        text = info.description,
                        color = c.tx2,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Convenience container for non-Material clickable controls (e.g., QuickTile, StatusBar pills,
 * custom gesture bar, ToggleSettingRow). Preserves caller [modifier] directly on the outer Box.
 */
@Composable
fun ActionTooltipBox(
    label: String,
    customTooltip: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var showTooltip by remember { mutableStateOf(false) }
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    holder.recordText(label)

    Box(
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            explicitLabel = label,
            customTooltip = customTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        )
    ) {
        content()
        ActionInfoTooltipPopup(
            visible = showTooltip,
            label = holder.resolve(),
            customTooltip = customTooltip,
            onDismiss = { showTooltip = false }
        )
    }
}

@Composable
fun Modifier.longPressInfoCard(
    label: String,
    customTooltip: String? = null
): Modifier {
    var showTooltip by remember { mutableStateOf(false) }
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    holder.recordText(label)

    BoxAnchorPopupTrigger(
        visible = showTooltip,
        label = label,
        customTooltip = customTooltip,
        onDismiss = { showTooltip = false }
    )
    return this.longPressTooltipGesture(
        holder = holder,
        explicitLabel = label,
        customTooltip = customTooltip,
        onShowTooltip = { _, _ -> showTooltip = true }
    )
}

@Composable
private fun BoxAnchorPopupTrigger(
    visible: Boolean,
    label: String,
    customTooltip: String?,
    onDismiss: () -> Unit
) {
    if (visible) {
        ActionInfoTooltipPopup(
            visible = true,
            label = label,
            customTooltip = customTooltip,
            onDismiss = onDismiss
        )
    }
}

// ============================================================================================
// Drop-in localized & tooltip-aware Material 3 component wrappers
// ============================================================================================

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current
) {
    val lang = LocalResolvedLanguage.current
    val translated = AppI18n.tr(text, lang)
    LocalTooltipLabelHolder.current?.recordText(text)
    androidx.compose.material3.Text(
        text = translated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val lang = LocalResolvedLanguage.current
    val raw = text.text
    LocalTooltipLabelHolder.current?.recordText(raw)
    val displayText = if (lang == ResolvedLanguage.EN && raw.isNotEmpty()) {
        val translated = AppI18n.tr(raw, lang)
        if (translated != raw) buildAnnotatedString { append(translated) } else text
    } else text
    androidx.compose.material3.Text(
        text = displayText,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val lang = LocalResolvedLanguage.current
    LocalTooltipLabelHolder.current?.recordIcon(contentDescription)
    androidx.compose.material3.Icon(
        imageVector = imageVector,
        contentDescription = contentDescription?.let { AppI18n.tr(it, lang) },
        modifier = modifier,
        tint = tint
    )
}

@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val lang = LocalResolvedLanguage.current
    LocalTooltipLabelHolder.current?.recordIcon(contentDescription)
    androidx.compose.material3.Icon(
        painter = painter,
        contentDescription = contentDescription?.let { AppI18n.tr(it, lang) },
        modifier = modifier,
        tint = tint
    )
}

@Composable
fun Icon(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val lang = LocalResolvedLanguage.current
    LocalTooltipLabelHolder.current?.recordIcon(contentDescription)
    androidx.compose.material3.Icon(
        bitmap = bitmap,
        contentDescription = contentDescription?.let { AppI18n.tr(it, lang) },
        modifier = modifier,
        tint = tint
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    infoTooltip: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    var showTooltip by remember { mutableStateOf(false) }

    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            customTooltip = infoTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        ),
        enabled = enabled,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource
    ) {
        CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
            content()
        }
        ActionInfoTooltipPopup(
            visible = showTooltip,
            label = holder.resolve(),
            customTooltip = infoTooltip,
            onDismiss = { showTooltip = false }
        )
    }
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    infoTooltip: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    var showTooltip by remember { mutableStateOf(false) }

    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            customTooltip = infoTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        ),
        enabled = enabled,
        shape = shape,
        colors = colors,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource
    ) {
        CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
            content()
        }
        ActionInfoTooltipPopup(
            visible = showTooltip,
            label = holder.resolve(),
            customTooltip = infoTooltip,
            onDismiss = { showTooltip = false }
        )
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.textShape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    infoTooltip: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    var showTooltip by remember { mutableStateOf(false) }

    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            customTooltip = infoTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        ),
        enabled = enabled,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource
    ) {
        CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
            content()
        }
        ActionInfoTooltipPopup(
            visible = showTooltip,
            label = holder.resolve(),
            customTooltip = infoTooltip,
            onDismiss = { showTooltip = false }
        )
    }
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    infoTooltip: String? = null,
    content: @Composable () -> Unit
) {
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    var showTooltip by remember { mutableStateOf(false) }

    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            customTooltip = infoTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        ),
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource
    ) {
        CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
            content()
        }
        ActionInfoTooltipPopup(
            visible = showTooltip,
            label = holder.resolve(),
            customTooltip = infoTooltip,
            onDismiss = { showTooltip = false }
        )
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = FilterChipDefaults.shape,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled, selected),
    interactionSource: MutableInteractionSource? = null,
    infoTooltip: String? = null
) {
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    var showTooltip by remember { mutableStateOf(false) }

    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
                label()
            }
            ActionInfoTooltipPopup(
                visible = showTooltip,
                label = holder.resolve(),
                customTooltip = infoTooltip,
                onDismiss = { showTooltip = false }
            )
        },
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            customTooltip = infoTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        ),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        border = border,
        interactionSource = interactionSource
    )
}

@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    selectedContentColor: Color = LocalContentColor.current,
    unselectedContentColor: Color = selectedContentColor,
    interactionSource: MutableInteractionSource? = null,
    infoTooltip: String? = null
) {
    val holder = rememberTooltipLabelHolder()
    holder.reset()
    var showTooltip by remember { mutableStateOf(false) }

    androidx.compose.material3.Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier.longPressTooltipGesture(
            holder = holder,
            customTooltip = infoTooltip,
            onShowTooltip = { _, _ -> showTooltip = true }
        ),
        enabled = enabled,
        text = text?.let { t ->
            {
                CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
                    t()
                }
                ActionInfoTooltipPopup(
                    visible = showTooltip,
                    label = holder.resolve(),
                    customTooltip = infoTooltip,
                    onDismiss = { showTooltip = false }
                )
            }
        },
        icon = icon?.let { ic ->
            {
                CompositionLocalProvider(LocalTooltipLabelHolder provides holder) {
                    ic()
                }
                if (text == null) {
                    ActionInfoTooltipPopup(
                        visible = showTooltip,
                        label = holder.resolve(),
                        customTooltip = infoTooltip,
                        onDismiss = { showTooltip = false }
                    )
                }
            }
        },
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        interactionSource = interactionSource
    )
}
