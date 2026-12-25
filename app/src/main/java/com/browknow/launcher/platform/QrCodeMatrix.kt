package com.browknow.launcher.platform

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure-Kotlin QR Code Model 2 encoder (Byte mode, Error Correction Level L, Versions 1–6).
 * Zero external dependencies — ideal for Wi-Fi HTTP share URLs inside the launcher.
 */
object QrCodeMatrix {
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenters: IntArray
    )

    private val SPECS = listOf(
        VersionSpec(1, 21, 19, 7, intArrayOf()),
        VersionSpec(2, 25, 34, 10, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, intArrayOf(6, 26)),
        VersionSpec(5, 37, 108, 26, intArrayOf(6, 30)),
        VersionSpec(6, 41, 136, 18, intArrayOf(6, 34)) // Note: V6 EC-L uses 2 blocks of (68 data, 18 ec)
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) GF_EXP[i] = GF_EXP[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else GF_EXP[GF_LOG[a] + GF_LOG[b]]

    private fun rsGenerator(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsRemainder(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGenerator(ecLen)
        val res = IntArray(ecLen)
        for (b in data) {
            val factor = b xor res[0]
            System.arraycopy(res, 1, res, 0, ecLen - 1)
            res[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                res[i] = res[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return res
    }

    /** Encodes [text] as a square boolean matrix (`true` = dark module). */
    fun encode(text: String): Array<BooleanArray>? {
        val payload = text.toByteArray(Charsets.UTF_8)
        val spec = SPECS.firstOrNull { payload.size + 2 <= it.dataCodewords } ?: return null

        val bits = StringBuilder()
        bits.append("0100") // Byte mode indicator
        val countBits = 8 // Versions 1..9 use 8-bit length in Byte mode
        bits.append(payload.size.toString(2).padStart(countBits, '0'))
        for (b in payload) {
            bits.append((b.toInt() and 0xFF).toString(2).padStart(8, '0'))
        }
        val totalDataBits = spec.dataCodewords * 8
        val termLen = minOf(4, totalDataBits - bits.length)
        repeat(termLen) { bits.append('0') }
        while (bits.length % 8 != 0) bits.append('0')

        val data = IntArray(spec.dataCodewords)
        var byteIdx = 0
        while (byteIdx * 8 < bits.length && byteIdx < data.size) {
            data[byteIdx] = bits.substring(byteIdx * 8, byteIdx * 8 + 8).toInt(2)
            byteIdx++
        }
        val pads = intArrayOf(0xEC, 0x11)
        var p = 0
        while (byteIdx < data.size) {
            data[byteIdx++] = pads[p % 2]
            p++
        }

        // Build final interleaved codewords (V6 EC-L has 2 blocks of 68 data + 18 EC)
        val finalStream: IntArray = if (spec.version == 6) {
            val b1 = data.copyOfRange(0, 68)
            val b2 = data.copyOfRange(68, 136)
            val e1 = rsRemainder(b1, spec.ecCodewords)
            val e2 = rsRemainder(b2, spec.ecCodewords)
            val out = IntArray(136 + spec.ecCodewords * 2)
            var idx = 0
            for (i in 0 until 68) {
                out[idx++] = b1[i]
                out[idx++] = b2[i]
            }
            for (i in 0 until spec.ecCodewords) {
                out[idx++] = e1[i]
                out[idx++] = e2[i]
            }
            out
        } else {
            val ec = rsRemainder(data, spec.ecCodewords)
            data + ec
        }

        val size = spec.size
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y][x] = dark
                isFunc[y][x] = true
            }
        }

        fun drawFinder(ox: Int, oy: Int) {
            for (dy in -1..7) {
                for (dx in -1..7) {
                    val x = ox + dx
                    val y = oy + dy
                    if (x !in 0 until size || y !in 0 until size) continue
                    val inBox = dx in 0..6 && dy in 0..6
                    val dark = inBox && (
                        dx == 0 || dx == 6 || dy == 0 || dy == 6 ||
                            (dx in 2..4 && dy in 2..4)
                        )
                    setFunc(x, y, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(size - 7, 0)
        drawFinder(0, size - 7)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setFunc(i, 6, dark)
            setFunc(6, i, dark)
        }

        // Alignment patterns
        for (cy in spec.alignmentCenters) {
            for (cx in spec.alignmentCenters) {
                if (isFunc[cy][cx]) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunc(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Reserve format info + dark module
        for (i in 0..8) {
            if (!isFunc[8][i]) setFunc(i, 8, false)
            if (!isFunc[i][8]) setFunc(8, i, false)
        }
        for (i in 0..7) {
            setFunc(size - 1 - i, 8, false)
            setFunc(8, size - 1 - i, false)
        }
        setFunc(8, size - 8, true)

        // Place data bits in zig-zag columns
        val totalBits = finalStream.size * 8
        var bitPtr = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until size) {
                val upward = ((right + 1) / 2) % 2 == 0
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (isFunc[y][x]) continue
                    val dark = if (bitPtr < totalBits) {
                        val cw = finalStream[bitPtr / 8]
                        ((cw ushr (7 - (bitPtr % 8))) and 1) == 1
                    } else false
                    modules[y][x] = dark
                    bitPtr++
                }
            }
            right -= 2
        }

        // Apply mask 0 ((x + y) % 2 == 0) + format info for EC-L (01) + mask 0 (000) -> 0x77C4
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFunc[y][x] && ((x + y) % 2 == 0)) {
                    modules[y][x] = !modules[y][x]
                }
            }
        }
        drawFormatBits(modules, size, 0x77C4)
        return modules
    }

    private fun drawFormatBits(modules: Array<BooleanArray>, size: Int, formatBits: Int) {
        fun bit(i: Int): Boolean = ((formatBits ushr i) and 1) == 1
        for (i in 0..5) modules[i][8] = bit(i)
        modules[7][8] = bit(6)
        modules[8][8] = bit(7)
        modules[8][7] = bit(8)
        for (i in 9..14) modules[8][14 - i] = bit(i)

        for (i in 0..7) modules[8][size - 1 - i] = bit(i)
        for (i in 8..14) modules[size - 15 + i][8] = bit(i)
    }
}

@Composable
fun QrCodeView(
    content: String,
    size: Dp = 156.dp,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) { QrCodeMatrix.encode(content) } ?: return
    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(10.dp)
            .semantics { contentDescription = "Código QR para $content" }
    ) {
        val count = matrix.size
        val cell = this.size.minDimension / count.toFloat()
        for (y in 0 until count) {
            for (x in 0 until count) {
                if (matrix[y][x]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell + 0.4f, cell + 0.4f)
                    )
                }
            }
        }
    }
}
