package com.browknow.launcher.platform

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

/**
 * Parses ANSI CSI/SGR escape sequences into Compose AnnotatedString with real terminal colors
 * and strips non-color control sequences (cursor positioning, OSC titles, etc.).
 */
object AnsiTerminalParser {
    private val escRegex = Regex("\u001B(?:\\[[0-9;?]*[ -/]*[@-~]|\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)|[@-Z\\\\-_])")

    private val palette16 = listOf(
        Color(0xFF1E293B), // 0 black
        Color(0xFFFF5F7E), // 1 red
        Color(0xFF3DDC84), // 2 green
        Color(0xFFF5A524), // 3 yellow
        Color(0xFF5C9DFF), // 4 blue
        Color(0xFFD946EF), // 5 magenta
        Color(0xFF35D6FF), // 6 cyan
        Color(0xFFD5E6E3), // 7 white
        Color(0xFF64748B), // 8 bright black
        Color(0xFFFF859D), // 9 bright red
        Color(0xFF69F0AE), // 10 bright green
        Color(0xFFFFD54F), // 11 bright yellow
        Color(0xFF93C5FD), // 12 bright blue
        Color(0xFFF0ABFC), // 13 bright magenta
        Color(0xFF67E8F9), // 14 bright cyan
        Color(0xFFFFFFFF)  // 15 bright white
    )

    fun containsAnsi(text: String): Boolean = text.indexOf('\u001B') >= 0

    fun stripAnsi(text: String): String = escRegex.replace(text, "")

    fun parseToAnnotatedString(input: String, defaultColor: Color): AnnotatedString {
        if (!containsAnsi(input)) {
            return AnnotatedString(input, spanStyle = SpanStyle(color = defaultColor))
        }
        return buildAnnotatedString {
            var fg: Color? = defaultColor
            var bg: Color? = null
            var bold = false
            var italic = false
            var underline = false
            var strike = false
            var dim = false

            var cursor = 0
            for (match in escRegex.findAll(input)) {
                val start = match.range.first
                if (start > cursor) {
                    val chunk = input.substring(cursor, start)
                    pushStyle(buildStyle(fg, bg, defaultColor, bold, italic, underline, strike, dim))
                    append(chunk)
                    pop()
                }
                val seq = match.value
                if (seq.startsWith("\u001B[") && seq.endsWith("m")) {
                    val paramsRaw = seq.substring(2, seq.length - 1)
                    val codes = if (paramsRaw.isEmpty()) listOf(0)
                    else paramsRaw.split(';').mapNotNull { it.toIntOrNull() }
                    var idx = 0
                    while (idx < codes.size) {
                        when (val code = codes[idx]) {
                            0 -> {
                                fg = defaultColor
                                bg = null
                                bold = false
                                italic = false
                                underline = false
                                strike = false
                                dim = false
                            }
                            1 -> bold = true
                            2 -> dim = true
                            3 -> italic = true
                            4 -> underline = true
                            9 -> strike = true
                            22 -> { bold = false; dim = false }
                            23 -> italic = false
                            24 -> underline = false
                            29 -> strike = false
                            in 30..37 -> fg = palette16[code - 30]
                            38 -> {
                                if (idx + 2 < codes.size && codes[idx + 1] == 5) {
                                    fg = color256(codes[idx + 2])
                                    idx += 2
                                } else if (idx + 4 < codes.size && codes[idx + 1] == 2) {
                                    fg = Color(
                                        codes[idx + 2].coerceIn(0, 255),
                                        codes[idx + 3].coerceIn(0, 255),
                                        codes[idx + 4].coerceIn(0, 255)
                                    )
                                    idx += 4
                                }
                            }
                            39 -> fg = defaultColor
                            in 40..47 -> bg = palette16[code - 40].copy(alpha = 0.45f)
                            48 -> {
                                if (idx + 2 < codes.size && codes[idx + 1] == 5) {
                                    bg = color256(codes[idx + 2]).copy(alpha = 0.45f)
                                    idx += 2
                                } else if (idx + 4 < codes.size && codes[idx + 1] == 2) {
                                    bg = Color(
                                        codes[idx + 2].coerceIn(0, 255),
                                        codes[idx + 3].coerceIn(0, 255),
                                        codes[idx + 4].coerceIn(0, 255)
                                    ).copy(alpha = 0.45f)
                                    idx += 4
                                }
                            }
                            49 -> bg = null
                            in 90..97 -> fg = palette16[8 + (code - 90)]
                            in 100..107 -> bg = palette16[8 + (code - 100)].copy(alpha = 0.45f)
                        }
                        idx++
                    }
                }
                cursor = match.range.last + 1
            }
            if (cursor < input.length) {
                val tail = input.substring(cursor)
                pushStyle(buildStyle(fg, bg, defaultColor, bold, italic, underline, strike, dim))
                append(tail)
                pop()
            }
        }
    }

    private fun buildStyle(
        fg: Color?,
        bg: Color?,
        defaultColor: Color,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        strike: Boolean,
        dim: Boolean
    ): SpanStyle {
        val baseFg = fg ?: defaultColor
        val finalFg = if (dim) baseFg.copy(alpha = 0.65f) else baseFg
        val dec = when {
            underline && strike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
            underline -> TextDecoration.Underline
            strike -> TextDecoration.LineThrough
            else -> TextDecoration.None
        }
        return SpanStyle(
            color = finalFg,
            background = bg ?: Color.Unspecified,
            fontWeight = if (bold) FontWeight.Bold else null,
            fontStyle = if (italic) FontStyle.Italic else null,
            textDecoration = dec
        )
    }

    private fun color256(n: Int): Color = when {
        n in 0..15 -> palette16[n]
        n in 16..231 -> {
            val c = n - 16
            val r = (c / 36) * 51
            val g = ((c % 36) / 6) * 51
            val b = (c % 6) * 51
            Color(r, g, b)
        }
        n in 232..255 -> {
            val v = (n - 232) * 10 + 8
            Color(v, v, v)
        }
        else -> Color(0xFFD5E6E3)
    }
}
