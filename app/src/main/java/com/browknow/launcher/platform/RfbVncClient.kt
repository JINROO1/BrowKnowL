package com.browknow.launcher.platform

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.DESKeySpec

data class VncSessionStats(
    val desktopName: String = "",
    val protocolVersion: String = "RFB 3.8",
    val width: Int = 0,
    val height: Int = 0,
    val fps: Int = 0,
    val lastEncoding: String = "—"
)

/**
 * Pure-Kotlin RFB 3.3 / 3.7 / 3.8 VNC TCP client.
 * - Security: None (1), VNC DES Auth (2)
 * - Encodings: Raw (0), CopyRect (1), RRE (2), Hextile (5), Zlib (6)
 * - Pseudo-encodings: DesktopSize (-223), LastRect (-224), Cursor (-239)
 * - Serialized FIFO writer channel (prevents out-of-order key/pointer events and thread churn)
 * - Double-buffered ARGB_8888 Bitmaps and bidirectional CutText clipboard sync
 */
class RfbVncClient {
    @Volatile private var socket: Socket? = null
    @Volatile private var outStream: DataOutputStream? = null
    @Volatile private var readerJob: Job? = null
    @Volatile private var writerJob: Job? = null
    private var writeChannel: Channel<() -> Unit>? = null

    @Volatile var connected: Boolean = false
        private set
    @Volatile var fbWidth: Int = 0
        private set
    @Volatile var fbHeight: Int = 0
        private set
    @Volatile var supportsExtendedResize: Boolean = false
        private set
    @Volatile private var primaryScreenId: Int = 0
    @Volatile private var primaryScreenFlags: Int = 0

    private val bitmapLock = Any()
    @Volatile private var latestBitmap: Bitmap? = null
    private val writeLock = Any()

    fun connect(
        scope: CoroutineScope,
        host: String,
        port: Int,
        password: String,
        onStatus: (String) -> Unit,
        onFrame: (ImageBitmap, VncSessionStats) -> Unit,
        onClipboardText: (String) -> Unit = {},
        onDisconnected: (String) -> Unit
    ) {
        disconnect()
        val trimmedHost = host.trim().ifEmpty { "127.0.0.1" }
        if (!isValidHostAndPort(trimmedHost, port)) {
            onDisconnected("Host o puerto VNC inválido ($trimmedHost:$port)")
            return
        }

        val ch = Channel<() -> Unit>(capacity = 256)
        writeChannel = ch
        writerJob = scope.launch(Dispatchers.IO) {
            for (task in ch) {
                runCatching { task() }
            }
        }

        readerJob = scope.launch(Dispatchers.IO) {
            var disconnectReason = "Desconectado"
            val inflater = Inflater()
            var bmpA: Bitmap? = null
            var bmpB: Bitmap? = null
            try {
                withContext(Dispatchers.Main) { onStatus("Conectando a $trimmedHost:$port...") }
                val sock = Socket()
                sock.connect(InetSocketAddress(trimmedHost, port), 6000)
                sock.tcpNoDelay = true
                sock.soTimeout = 0
                socket = sock

                val inp = DataInputStream(BufferedInputStream(sock.getInputStream(), 131072))
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 16384))
                outStream = out

                // 1. ProtocolVersion handshake (support RFB 3.3, 3.7, 3.8)
                val verBytes = ByteArray(12)
                inp.readFully(verBytes)
                val serverVer = String(verBytes, Charsets.US_ASCII)
                if (!serverVer.startsWith("RFB ")) {
                    throw IllegalStateException("Handshake RFB inválido: ${serverVer.trim()}")
                }
                val serverMinor = serverVer.substring(8, 11).toIntOrNull() ?: 8
                val negotiatedMinor = when {
                    serverMinor >= 8 -> 8
                    serverMinor >= 7 -> 7
                    else -> 3
                }
                val clientVer = "RFB 003.00$negotiatedMinor\n"
                val protoLabel = "RFB 3.$negotiatedMinor"
                out.write(clientVer.toByteArray(Charsets.US_ASCII))
                out.flush()

                // 2. Security handshake
                val chosenSec: Int
                if (negotiatedMinor == 3) {
                    val secType = inp.readInt()
                    if (secType == 0) {
                        val reason = readReasonString(inp)
                        throw IllegalStateException("VNC rechazó conexión: $reason")
                    }
                    chosenSec = secType
                    if (chosenSec != 1 && chosenSec != 2) {
                        throw IllegalStateException("Seguridad RFB 3.3 no soportada: $chosenSec")
                    }
                } else {
                    val secCount = inp.readUnsignedByte()
                    if (secCount == 0) {
                        val reason = readReasonString(inp)
                        throw IllegalStateException("VNC rechazó conexión: $reason")
                    }
                    val secTypes = ByteArray(secCount).also { inp.readFully(it) }
                    val hasNone = secTypes.any { (it.toInt() and 0xFF) == 1 }
                    val hasVncAuth = secTypes.any { (it.toInt() and 0xFF) == 2 }
                    chosenSec = when {
                        password.isNotEmpty() && hasVncAuth -> 2
                        hasNone -> 1
                        hasVncAuth -> 2
                        else -> throw IllegalStateException(
                            "Sin autenticación compatible (${secTypes.joinToString { (it.toInt() and 0xFF).toString() }})"
                        )
                    }
                    out.writeByte(chosenSec)
                    out.flush()
                }

                if (chosenSec == 2) {
                    val challenge = ByteArray(16).also { inp.readFully(it) }
                    val encrypted = encryptVncChallengeBytes(challenge, password)
                    out.write(encrypted)
                    out.flush()
                }

                val needSecResult = negotiatedMinor >= 8 || chosenSec == 2
                if (needSecResult) {
                    val secResult = inp.readInt()
                    if (secResult != 0) {
                        val detail = if (negotiatedMinor >= 8) {
                            runCatching { ": ${readReasonString(inp)}" }.getOrDefault("")
                        } else ""
                        throw IllegalStateException("Autenticación VNC fallida (código $secResult)$detail")
                    }
                }

                // 3. ClientInit (shared = 1)
                out.writeByte(1)
                out.flush()

                // 4. ServerInit
                var width = inp.readUnsignedShort().coerceIn(64, 4096)
                var height = inp.readUnsignedShort().coerceIn(64, 4096)
                fbWidth = width
                fbHeight = height
                inp.skipBytes(16) // server PixelFormat
                val nameLen = inp.readInt().coerceIn(0, 1024)
                val nameBytes = ByteArray(nameLen).also { inp.readFully(it) }
                val desktopName = String(nameBytes, Charsets.UTF_8).ifBlank { "Linux X11" }

                // 5. SetPixelFormat: 32bpp little-endian true-color (B, G, R, pad)
                synchronized(writeLock) {
                    out.writeByte(0)
                    out.writeByte(0); out.writeByte(0); out.writeByte(0)
                    out.writeByte(32) // bpp
                    out.writeByte(24) // depth
                    out.writeByte(0)  // little-endian
                    out.writeByte(1)  // true-color
                    out.writeShort(255)
                    out.writeShort(255)
                    out.writeShort(255)
                    out.writeByte(16) // red-shift
                    out.writeByte(8)  // green-shift
                    out.writeByte(0)  // blue-shift
                    out.writeByte(0); out.writeByte(0); out.writeByte(0)

                    // 6. SetEncodings: CopyRect(1), Hextile(5), Zlib(6), RRE(2), Raw(0),
                    //    ExtendedDesktopSize(-308), DesktopSize(-223), LastRect(-224), Cursor(-239)
                    val encodings = intArrayOf(1, 5, 6, 2, 0, -308, -223, -224, -239)
                    out.writeByte(2)
                    out.writeByte(0)
                    out.writeShort(encodings.size)
                    for (enc in encodings) out.writeInt(enc)
                    out.flush()
                }

                connected = true
                withContext(Dispatchers.Main) {
                    onStatus("Conectado a '$desktopName' (${width}x${height} · $protoLabel)")
                }

                var pixels = IntArray(width * height) { 0xFF0B1218.toInt() }
                bmpA = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bmpB = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                var useA = true

                var firstFrame = true
                var frameCount = 0
                var lastFpsMs = System.currentTimeMillis()
                var currentFps = 0
                var lastEncName = "Raw"
                var lastPublishMs = 0L

                while (isActive && connected) {
                    sendFramebufferUpdateRequest(if (firstFrame) 0 else 1, 0, 0, width, height)
                    firstFrame = false

                    val msgType = inp.readUnsignedByte()
                    when (msgType) {
                        0 -> { // FramebufferUpdate
                            inp.readUnsignedByte() // padding
                            val numRects = inp.readUnsignedShort()
                            var resized = false
                            for (r in 0 until numRects) {
                                val rx = inp.readUnsignedShort()
                                val ry = inp.readUnsignedShort()
                                val rw = inp.readUnsignedShort()
                                val rh = inp.readUnsignedShort()
                                val enc = inp.readInt()
                                if (enc == -224) break // LastRect
                                when (enc) {
                                    -308 -> { // ExtendedDesktopSize pseudo-encoding
                                        val numScreens = inp.readUnsignedByte()
                                        inp.readUnsignedByte(); inp.readUnsignedByte(); inp.readUnsignedByte()
                                        for (s in 0 until numScreens) {
                                            val scrId = inp.readInt()
                                            val sx = inp.readUnsignedShort()
                                            val sy = inp.readUnsignedShort()
                                            val sw = inp.readUnsignedShort()
                                            val sh = inp.readUnsignedShort()
                                            val sFlags = inp.readInt()
                                            if (s == 0 && sx >= 0 && sy >= 0 && sw > 0 && sh > 0) {
                                                primaryScreenId = scrId
                                                primaryScreenFlags = sFlags
                                            }
                                        }
                                        supportsExtendedResize = true
                                        val nw = rw.coerceIn(64, 4096)
                                        val nh = rh.coerceIn(64, 4096)
                                        if (nw != width || nh != height) {
                                            width = nw
                                            height = nh
                                            fbWidth = width
                                            fbHeight = height
                                            pixels = IntArray(width * height) { 0xFF0B1218.toInt() }
                                            synchronized(bitmapLock) {
                                                bmpA = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                                bmpB = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                            }
                                            resized = true
                                            firstFrame = true
                                        }
                                        lastEncName = "Resize+"
                                    }
                                    -223 -> { // DesktopSize pseudo-encoding
                                        val nw = rw.coerceIn(64, 4096)
                                        val nh = rh.coerceIn(64, 4096)
                                        if (nw != width || nh != height) {
                                            width = nw
                                            height = nh
                                            fbWidth = width
                                            fbHeight = height
                                            pixels = IntArray(width * height) { 0xFF0B1218.toInt() }
                                            synchronized(bitmapLock) {
                                                bmpA = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                                bmpB = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                            }
                                            resized = true
                                            firstFrame = true
                                        }
                                        lastEncName = "Resize"
                                    }
                                    -239 -> { // Cursor pseudo-encoding: safely discard pixel + bitmask bytes
                                        val pixelBytes = rw.toLong() * rh.toLong() * 4L
                                        val maskBytes = ((rw + 7) / 8).toLong() * rh.toLong()
                                        skipFully(inp, pixelBytes + maskBytes)
                                    }
                                    0 -> { // Raw
                                        if (rw > 0 && rh > 0) {
                                            val rowBytes = ByteArray(rw * 4)
                                            for (row in 0 until rh) {
                                                inp.readFully(rowBytes)
                                                val dy = ry + row
                                                if (dy in 0 until height && rx in 0 until width) {
                                                    val count = rw.coerceAtMost(width - rx)
                                                    writeBgraRow(rowBytes, pixels, dy * width + rx, count)
                                                }
                                            }
                                        }
                                        lastEncName = "Raw"
                                    }
                                    1 -> { // CopyRect
                                        val sx = inp.readUnsignedShort()
                                        val sy = inp.readUnsignedShort()
                                        val area = rw.toLong() * rh.toLong()
                                        if (area > 0 && area <= pixels.size.toLong()) {
                                            val temp = IntArray(area.toInt())
                                            for (row in 0 until rh) {
                                                val sRow = sy + row
                                                if (sRow in 0 until height && sx in 0 until width) {
                                                    val len = rw.coerceAtMost(width - sx)
                                                    System.arraycopy(pixels, sRow * width + sx, temp, row * rw, len)
                                                }
                                            }
                                            for (row in 0 until rh) {
                                                val dRow = ry + row
                                                if (dRow in 0 until height && rx in 0 until width) {
                                                    val len = rw.coerceAtMost(width - rx)
                                                    System.arraycopy(temp, row * rw, pixels, dRow * width + rx, len)
                                                }
                                            }
                                        }
                                        lastEncName = "CopyRect"
                                    }
                                    2 -> { // RRE
                                        val numSub = inp.readInt().coerceIn(0, 1_000_000)
                                        val bg = readPixelBgra(inp)
                                        fillRect(pixels, width, height, rx, ry, rw, rh, bg)
                                        for (s in 0 until numSub) {
                                            val color = readPixelBgra(inp)
                                            val sx = inp.readUnsignedShort()
                                            val sy = inp.readUnsignedShort()
                                            val sw = inp.readUnsignedShort()
                                            val sh = inp.readUnsignedShort()
                                            fillRect(pixels, width, height, rx + sx, ry + sy, sw, sh, color)
                                        }
                                        lastEncName = "RRE"
                                    }
                                    5 -> { // Hextile
                                        decodeHextile(inp, pixels, width, height, rx, ry, rw, rh)
                                        lastEncName = "Hextile"
                                    }
                                    6 -> { // Zlib
                                        val zLen = inp.readInt()
                                        if (zLen < 0 || zLen > 64 * 1024 * 1024) {
                                            throw IllegalStateException("Longitud Zlib inválida: $zLen")
                                        }
                                        val comp = ByteArray(zLen).also { inp.readFully(it) }
                                        val totalExpectedLong = rw.toLong() * rh.toLong() * 4L
                                        if (totalExpectedLong in 1L..(64L * 1024L * 1024L)) {
                                            val rawOut = ByteArray(totalExpectedLong.toInt())
                                            inflater.setInput(comp)
                                            var inflated = 0
                                            while (inflated < rawOut.size) {
                                                val n = inflater.inflate(rawOut, inflated, rawOut.size - inflated)
                                                if (n <= 0) {
                                                    if (inflater.needsInput() || inflater.finished() || inflater.needsDictionary()) break
                                                } else {
                                                    inflated += n
                                                }
                                            }
                                            for (row in 0 until rh) {
                                                val dy = ry + row
                                                if (dy in 0 until height && rx in 0 until width) {
                                                    val srcRowStart = row * rw * 4
                                                    val count = rw.coerceAtMost(width - rx)
                                                    for (col in 0 until count) {
                                                        val pOff = srcRowStart + col * 4
                                                        if (pOff + 3 < inflated) {
                                                            val b = rawOut[pOff].toInt() and 0xFF
                                                            val g = rawOut[pOff + 1].toInt() and 0xFF
                                                            val rd = rawOut[pOff + 2].toInt() and 0xFF
                                                            pixels[dy * width + rx + col] = (0xFF shl 24) or (rd shl 16) or (g shl 8) or b
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        lastEncName = "Zlib"
                                    }
                                    else -> {
                                        throw IllegalStateException("Codificación VNC no soportada: $enc")
                                    }
                                }
                            }

                            frameCount++
                            val now = System.currentTimeMillis()
                            if (now - lastFpsMs >= 1000L) {
                                currentFps = ((frameCount * 1000L) / (now - lastFpsMs).coerceAtLeast(1L)).toInt()
                                frameCount = 0
                                lastFpsMs = now
                            }

                            // Throttle UI publishes slightly (~60fps cap) and double-buffer Bitmap A/B
                            if (resized || now - lastPublishMs >= 16L) {
                                lastPublishMs = now
                                val target = synchronized(bitmapLock) {
                                    val b = (if (useA) bmpA else bmpB) ?: return@synchronized null
                                    useA = !useA
                                    if (b.width == width && b.height == height) {
                                        b.setPixels(pixels, 0, width, 0, 0, width, height)
                                        latestBitmap = b
                                        b
                                    } else null
                                }
                                if (target != null) {
                                    val snapshot = target.asImageBitmap()
                                    val stats = VncSessionStats(
                                        desktopName = desktopName,
                                        protocolVersion = protoLabel,
                                        width = width,
                                        height = height,
                                        fps = currentFps,
                                        lastEncoding = lastEncName
                                    )
                                    withContext(Dispatchers.Main) {
                                        onFrame(snapshot, stats)
                                    }
                                }
                            }
                        }
                        1 -> { // SetColorMapEntries
                            inp.readUnsignedByte()
                            inp.readUnsignedShort()
                            val nColors = inp.readUnsignedShort()
                            skipFully(inp, nColors.toLong() * 6L)
                        }
                        2 -> Unit // Bell
                        3 -> { // ServerCutText
                            inp.readByte(); inp.readByte(); inp.readByte()
                            val len = inp.readInt().coerceIn(0, 1024 * 1024)
                            val bytes = ByteArray(len).also { inp.readFully(it) }
                            val text = String(bytes, Charsets.ISO_8859_1)
                            if (text.isNotEmpty()) {
                                withContext(Dispatchers.Main) { onClipboardText(text) }
                            }
                        }
                    }
                }
            } catch (ex: Exception) {
                if (connected || readerJob?.isActive == true) {
                    disconnectReason = ex.message ?: "Conexión VNC finalizada"
                }
            } finally {
                connected = false
                runCatching { inflater.end() }
                runCatching { socket?.close() }
                socket = null
                outStream = null
                ch.close()
                withContext(Dispatchers.Main) {
                    onDisconnected(disconnectReason)
                }
            }
        }
    }

    private fun decodeHextile(
        inp: DataInputStream,
        pixels: IntArray,
        fbW: Int,
        fbH: Int,
        rx: Int,
        ry: Int,
        rw: Int,
        rh: Int
    ) {
        var bg = 0xFF000000.toInt()
        var fg = 0xFFFFFFFF.toInt()
        val rawBuf = ByteArray(16 * 16 * 4)
        var ty = ry
        while (ty < ry + rh) {
            val th = (ry + rh - ty).coerceAtMost(16)
            var tx = rx
            while (tx < rx + rw) {
                val tw = (rx + rw - tx).coerceAtMost(16)
                val sub = inp.readUnsignedByte()
                if ((sub and 0x01) != 0) { // Raw tile
                    val byteCount = tw * th * 4
                    inp.readFully(rawBuf, 0, byteCount)
                    for (row in 0 until th) {
                        val dy = ty + row
                        if (dy in 0 until fbH && tx in 0 until fbW) {
                            val srcOff = row * tw * 4
                            val count = tw.coerceAtMost(fbW - tx)
                            for (col in 0 until count) {
                                val i = srcOff + col * 4
                                val b = rawBuf[i].toInt() and 0xFF
                                val g = rawBuf[i + 1].toInt() and 0xFF
                                val rd = rawBuf[i + 2].toInt() and 0xFF
                                pixels[dy * fbW + tx + col] = (0xFF shl 24) or (rd shl 16) or (g shl 8) or b
                            }
                        }
                    }
                } else {
                    if ((sub and 0x02) != 0) bg = readPixelBgra(inp)
                    fillRect(pixels, fbW, fbH, tx, ty, tw, th, bg)
                    if ((sub and 0x04) != 0) fg = readPixelBgra(inp)
                    if ((sub and 0x08) != 0) { // AnySubrects
                        val nSub = inp.readUnsignedByte()
                        val colored = (sub and 0x10) != 0
                        for (i in 0 until nSub) {
                            val color = if (colored) readPixelBgra(inp) else fg
                            val xy = inp.readUnsignedByte()
                            val wh = inp.readUnsignedByte()
                            val sx = (xy ushr 4) and 0x0F
                            val sy = xy and 0x0F
                            val sw = ((wh ushr 4) and 0x0F) + 1
                            val sh = (wh and 0x0F) + 1
                            fillRect(pixels, fbW, fbH, tx + sx, ty + sy, sw, sh, color)
                        }
                    }
                }
                tx += 16
            }
            ty += 16
        }
    }

    private fun readPixelBgra(inp: DataInputStream): Int {
        val b = inp.readUnsignedByte()
        val g = inp.readUnsignedByte()
        val r = inp.readUnsignedByte()
        inp.readUnsignedByte() // pad
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun writeBgraRow(rowBytes: ByteArray, pixels: IntArray, dstOffset: Int, count: Int) {
        for (col in 0 until count) {
            val i = col * 4
            val b = rowBytes[i].toInt() and 0xFF
            val g = rowBytes[i + 1].toInt() and 0xFF
            val r = rowBytes[i + 2].toInt() and 0xFF
            pixels[dstOffset + col] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun fillRect(pixels: IntArray, fbW: Int, fbH: Int, x: Int, y: Int, w: Int, h: Int, color: Int) {
        val x0 = x.coerceIn(0, fbW)
        val y0 = y.coerceIn(0, fbH)
        val x1 = (x + w).coerceIn(0, fbW)
        val y1 = (y + h).coerceIn(0, fbH)
        if (x0 >= x1 || y0 >= y1) return
        for (row in y0 until y1) {
            val base = row * fbW
            pixels.fill(color, base + x0, base + x1)
        }
    }

    private fun readReasonString(inp: DataInputStream): String {
        val msgLen = inp.readInt().coerceIn(0, 4096)
        val err = ByteArray(msgLen).also { inp.readFully(it) }
        return String(err, Charsets.UTF_8).ifBlank { "Error desconocido" }
    }

    private fun skipFully(inp: DataInputStream, count: Long) {
        var rem = count.coerceAtLeast(0L)
        while (rem > 0L) {
            val skipped = inp.skipBytes(rem.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            if (skipped <= 0) {
                inp.readByte()
                rem--
            } else {
                rem -= skipped
            }
        }
    }

    private fun enqueueWrite(block: (DataOutputStream) -> Unit) {
        val out = outStream ?: return
        val ch = writeChannel ?: return
        ch.trySend {
            synchronized(writeLock) {
                block(out)
                out.flush()
            }
        }
    }

    private fun sendFramebufferUpdateRequest(inc: Int, x: Int, y: Int, w: Int, h: Int) {
        val out = outStream ?: return
        synchronized(writeLock) {
            out.writeByte(3)
            out.writeByte(inc)
            out.writeShort(x)
            out.writeShort(y)
            out.writeShort(w)
            out.writeShort(h)
            out.flush()
        }
    }

    fun requestFullRefresh() {
        val w = fbWidth
        val h = fbHeight
        if (w <= 0 || h <= 0) return
        enqueueWrite { out ->
            out.writeByte(3)
            out.writeByte(0)
            out.writeShort(0)
            out.writeShort(0)
            out.writeShort(w)
            out.writeShort(h)
        }
    }

    fun sendPointerEvent(buttonMask: Int, x: Int, y: Int) {
        val cx = x.coerceIn(0, (fbWidth - 1).coerceAtLeast(0))
        val cy = y.coerceIn(0, (fbHeight - 1).coerceAtLeast(0))
        enqueueWrite { out ->
            out.writeByte(5)
            out.writeByte(buttonMask)
            out.writeShort(cx)
            out.writeShort(cy)
        }
    }

    fun sendMouseClick(buttonMask: Int, x: Int, y: Int) {
        val cx = x.coerceIn(0, (fbWidth - 1).coerceAtLeast(0))
        val cy = y.coerceIn(0, (fbHeight - 1).coerceAtLeast(0))
        enqueueWrite { out ->
            out.writeByte(5); out.writeByte(buttonMask); out.writeShort(cx); out.writeShort(cy)
            out.writeByte(5); out.writeByte(0); out.writeShort(cx); out.writeShort(cy)
        }
    }

    fun sendMouseWheel(up: Boolean, x: Int, y: Int) {
        sendMouseClick(if (up) 8 else 16, x, y)
    }

    fun sendKeyEvent(down: Boolean, keySym: Int) {
        enqueueWrite { out ->
            out.writeByte(4)
            out.writeByte(if (down) 1 else 0)
            out.writeShort(0)
            out.writeInt(keySym)
        }
    }

    fun sendKeyTap(keySym: Int) {
        enqueueWrite { out ->
            out.writeByte(4); out.writeByte(1); out.writeShort(0); out.writeInt(keySym)
            out.writeByte(4); out.writeByte(0); out.writeShort(0); out.writeInt(keySym)
        }
    }

    fun sendKeyCombo(modifiers: List<Int>, keySym: Int) {
        enqueueWrite { out ->
            for (mod in modifiers) {
                out.writeByte(4); out.writeByte(1); out.writeShort(0); out.writeInt(mod)
            }
            out.writeByte(4); out.writeByte(1); out.writeShort(0); out.writeInt(keySym)
            out.writeByte(4); out.writeByte(0); out.writeShort(0); out.writeInt(keySym)
            for (mod in modifiers.asReversed()) {
                out.writeByte(4); out.writeByte(0); out.writeShort(0); out.writeInt(mod)
            }
        }
    }

    fun sendText(text: String) {
        enqueueWrite { out ->
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                val sym = codePointToKeySym(cp)
                if (sym != 0) {
                    out.writeByte(4); out.writeByte(1); out.writeShort(0); out.writeInt(sym)
                    out.writeByte(4); out.writeByte(0); out.writeShort(0); out.writeInt(sym)
                }
                i += Character.charCount(cp)
            }
        }
    }

    fun sendClientCutText(text: String) {
        val bytes = text.toByteArray(Charsets.ISO_8859_1)
        enqueueWrite { out ->
            out.writeByte(6)
            out.writeByte(0); out.writeByte(0); out.writeByte(0)
            out.writeInt(bytes.size)
            out.write(bytes)
        }
    }

    /**
     * Requests a live framebuffer resize via RFB SetDesktopSize (msg 251).
     * Returns true if the request was queued (server advertised ExtendedDesktopSize).
     */
    fun sendSetDesktopSize(width: Int, height: Int): Boolean {
        if (!connected || !supportsExtendedResize) return false
        val safeW = width.coerceIn(64, 4096)
        val safeH = height.coerceIn(64, 4096)
        val scrId = primaryScreenId
        val scrFlags = primaryScreenFlags
        enqueueWrite { out ->
            out.writeByte(251) // SetDesktopSize
            out.writeByte(0)   // padding
            out.writeShort(safeW)
            out.writeShort(safeH)
            out.writeByte(1)   // number-of-screens
            out.writeByte(0)   // padding
            out.writeInt(scrId)
            out.writeShort(0)  // x-position
            out.writeShort(0)  // y-position
            out.writeShort(safeW)
            out.writeShort(safeH)
            out.writeInt(scrFlags)
        }
        return true
    }

    fun getLatestBitmapCopy(): Bitmap? = synchronized(bitmapLock) {
        val src = latestBitmap ?: return null
        if (src.isRecycled) return null
        runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
    }

    fun disconnect() {
        connected = false
        supportsExtendedResize = false
        writeChannel?.close()
        writeChannel = null
        writerJob?.cancel()
        writerJob = null
        readerJob?.cancel()
        readerJob = null
        runCatching { socket?.close() }
        socket = null
        outStream = null
    }

    companion object {
        const val KEY_BACKSPACE = 0xFF08
        const val KEY_TAB = 0xFF09
        const val KEY_RETURN = 0xFF0D
        const val KEY_ESCAPE = 0xFF1B
        const val KEY_HOME = 0xFF50
        const val KEY_LEFT = 0xFF51
        const val KEY_UP = 0xFF52
        const val KEY_RIGHT = 0xFF53
        const val KEY_DOWN = 0xFF54
        const val KEY_END = 0xFF57
        const val KEY_DELETE = 0xFFFF
        const val KEY_SHIFT_L = 0xFFE1
        const val KEY_CTRL_L = 0xFFE3
        const val KEY_ALT_L = 0xFFE9
        const val KEY_SUPER_L = 0xFFEB

        fun fKeySym(num: Int): Int = 0xFFBE + (num.coerceIn(1, 12) - 1)

        fun codePointToKeySym(cp: Int): Int = when (cp) {
            '\n'.code, '\r'.code -> KEY_RETURN
            '\t'.code -> KEY_TAB
            '\b'.code -> KEY_BACKSPACE
            in 0x20..0x7E -> cp
            in 0xA0..0xFF -> cp // Latin-1 maps directly to X11 keysyms (áéíóúñ¿¡ etc.)
            in 0x100..0x10FFFF -> 0x01000000 or cp // Standard X11 Unicode keysym
            else -> 0
        }

        fun isValidHostAndPort(host: String, port: Int): Boolean {
            if (host.isBlank() || host.length > 253) return false
            if (host.any { it.isWhitespace() || it == ';' || it == '/' }) return false
            return port in 1..65535
        }

        fun reverseBits(raw: Int): Byte {
            var rev = 0
            val v = raw and 0xFF
            for (bit in 0 until 8) {
                if ((v and (1 shl bit)) != 0) rev = rev or (1 shl (7 - bit))
            }
            return rev.toByte()
        }

        fun encryptVncChallengeBytes(challenge: ByteArray, password: String): ByteArray {
            val keyBytes = ByteArray(8)
            val pwBytes = password.toByteArray(Charsets.ISO_8859_1)
            for (i in 0 until 8) {
                val raw = if (i < pwBytes.size) pwBytes[i].toInt() and 0xFF else 0
                keyBytes[i] = reverseBits(raw)
            }
            val key = SecretKeyFactory.getInstance("DES").generateSecret(DESKeySpec(keyBytes))
            val cipher = Cipher.getInstance("DES/ECB/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            return cipher.doFinal(challenge)
        }

        fun probeTcpPort(host: String, port: Int, timeoutMs: Int = 500): Boolean = runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }
}
