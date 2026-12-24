package com.browknow.launcher.platform

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

/**
 * Pure-Kotlin RFB 3.8 VNC TCP client supporting None (1) and VNC DES (2) auth,
 * Raw (0), CopyRect (1), and Zlib (6) encodings into ARGB_8888 ImageBitmap.
 */
class RfbVncClient {
    @Volatile private var socket: Socket? = null
    @Volatile private var outStream: DataOutputStream? = null
    @Volatile private var readerJob: Job? = null
    @Volatile var connected: Boolean = false
        private set
    @Volatile var fbWidth: Int = 0
        private set
    @Volatile var fbHeight: Int = 0
        private set

    private val writeLock = Any()

    fun connect(
        scope: CoroutineScope,
        host: String,
        port: Int,
        password: String,
        onStatus: (String) -> Unit,
        onFrame: (ImageBitmap, Int, Int) -> Unit,
        onDisconnected: (String) -> Unit
    ) {
        disconnect()
        readerJob = scope.launch(Dispatchers.IO) {
            var disconnectReason = "Desconectado"
            try {
                withContext(Dispatchers.Main) { onStatus("Conectando a $host:$port...") }
                val sock = Socket()
                sock.connect(InetSocketAddress(host, port), 5000)
                sock.tcpNoDelay = true
                sock.soTimeout = 0
                socket = sock

                val inp = DataInputStream(BufferedInputStream(sock.getInputStream(), 65536))
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), 8192))
                outStream = out

                // 1. ProtocolVersion handshake
                val verBytes = ByteArray(12)
                inp.readFully(verBytes)
                val serverVer = String(verBytes, Charsets.US_ASCII)
                if (!serverVer.startsWith("RFB ")) {
                    throw IllegalStateException("Handshake RFB inválido: $serverVer")
                }
                out.write("RFB 003.008\n".toByteArray(Charsets.US_ASCII))
                out.flush()

                // 2. Security handshake
                val secCount = inp.readUnsignedByte()
                if (secCount == 0) {
                    val msgLen = inp.readInt().coerceIn(0, 4096)
                    val err = ByteArray(msgLen).also { inp.readFully(it) }
                    throw IllegalStateException("VNC rechazó conexión: ${String(err)}")
                }
                val secTypes = ByteArray(secCount).also { inp.readFully(it) }
                val chosenSec = when {
                    secTypes.any { it.toInt() == 1 } -> 1 // None
                    secTypes.any { it.toInt() == 2 } -> 2 // VNC Auth
                    else -> throw IllegalStateException("Sin autenticación compatible (${secTypes.joinToString()})")
                }
                out.writeByte(chosenSec)
                out.flush()

                if (chosenSec == 2) {
                    val challenge = ByteArray(16).also { inp.readFully(it) }
                    val encrypted = encryptVncChallenge(challenge, password)
                    out.write(encrypted)
                    out.flush()
                }

                val secResult = inp.readInt()
                if (secResult != 0) {
                    throw IllegalStateException("Autenticación VNC fallida (código $secResult)")
                }

                // 3. ClientInit (shared = 1)
                out.writeByte(1)
                out.flush()

                // 4. ServerInit
                val width = inp.readUnsignedShort().coerceIn(64, 4096)
                val height = inp.readUnsignedShort().coerceIn(64, 4096)
                fbWidth = width
                fbHeight = height
                val serverPf = ByteArray(16).also { inp.readFully(it) }
                val nameLen = inp.readInt().coerceIn(0, 1024)
                val nameBytes = ByteArray(nameLen).also { inp.readFully(it) }
                val desktopName = String(nameBytes, Charsets.UTF_8).ifBlank { "Linux X11" }

                // 5. SetPixelFormat: 32bpp BGRA -> little-endian ARGB_8888 (R<<16 | G<<8 | B)
                synchronized(writeLock) {
                    out.writeByte(0) // message-type SetPixelFormat
                    out.writeByte(0); out.writeByte(0); out.writeByte(0)
                    out.writeByte(32) // bits-per-pixel
                    out.writeByte(24) // depth
                    out.writeByte(0)  // big-endian-flag = 0 (little-endian)
                    out.writeByte(1)  // true-color-flag = 1
                    out.writeShort(255) // red-max
                    out.writeShort(255) // green-max
                    out.writeShort(255) // blue-max
                    out.writeByte(16) // red-shift
                    out.writeByte(8)  // green-shift
                    out.writeByte(0)  // blue-shift
                    out.writeByte(0); out.writeByte(0); out.writeByte(0)

                    // 6. SetEncodings: CopyRect (1), Zlib (6), Raw (0)
                    out.writeByte(2)
                    out.writeByte(0)
                    out.writeShort(3)
                    out.writeInt(1)
                    out.writeInt(6)
                    out.writeInt(0)
                    out.flush()
                }

                connected = true
                withContext(Dispatchers.Main) {
                    onStatus("Conectado a '$desktopName' (${width}x${height})")
                }

                val pixels = IntArray(width * height) { 0xFF101820.toInt() }
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val inflater = Inflater()
                var firstFrame = true

                while (isActive && connected) {
                    sendFramebufferUpdateRequest(if (firstFrame) 0 else 1, 0, 0, width, height)
                    firstFrame = false

                    val msgType = inp.readUnsignedByte()
                    when (msgType) {
                        0 -> { // FramebufferUpdate
                            inp.readUnsignedByte() // padding
                            val numRects = inp.readUnsignedShort()
                            for (r in 0 until numRects) {
                                val rx = inp.readUnsignedShort()
                                val ry = inp.readUnsignedShort()
                                val rw = inp.readUnsignedShort()
                                val rh = inp.readUnsignedShort()
                                val enc = inp.readInt()
                                when (enc) {
                                    0 -> { // Raw
                                        val rowBytes = ByteArray(rw * 4)
                                        for (row in 0 until rh) {
                                            inp.readFully(rowBytes)
                                            val dy = ry + row
                                            if (dy < height) {
                                                writeBgraRow(rowBytes, pixels, dy * width + rx, rw.coerceAtMost(width - rx))
                                            }
                                        }
                                    }
                                    1 -> { // CopyRect
                                        val sx = inp.readUnsignedShort()
                                        val sy = inp.readUnsignedShort()
                                        val temp = IntArray(rw * rh)
                                        for (row in 0 until rh) {
                                            if (sy + row < height) {
                                                val srcOff = (sy + row) * width + sx
                                                val len = rw.coerceAtMost(width - sx)
                                                if (srcOff >= 0 && srcOff + len <= pixels.size) {
                                                    System.arraycopy(pixels, srcOff, temp, row * rw, len)
                                                }
                                            }
                                        }
                                        for (row in 0 until rh) {
                                            if (ry + row < height) {
                                                val dstOff = (ry + row) * width + rx
                                                val len = rw.coerceAtMost(width - rx)
                                                if (dstOff >= 0 && dstOff + len <= pixels.size) {
                                                    System.arraycopy(temp, row * rw, pixels, dstOff, len)
                                                }
                                            }
                                        }
                                    }
                                    6 -> { // Zlib
                                        val zLen = inp.readInt().coerceIn(0, 64 * 1024 * 1024)
                                        val comp = ByteArray(zLen).also { inp.readFully(it) }
                                        val rawOut = ByteArray(rw * rh * 4)
                                        inflater.setInput(comp)
                                        var inflated = 0
                                        while (inflated < rawOut.size && !inflater.needsInput()) {
                                            val n = inflater.inflate(rawOut, inflated, rawOut.size - inflated)
                                            if (n <= 0) break
                                            inflated += n
                                        }
                                        for (row in 0 until rh) {
                                            val dy = ry + row
                                            if (dy < height) {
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
                                    else -> {
                                        // Unknown encoding — bail cleanly
                                        throw IllegalStateException("Codificación VNC no soportada: $enc")
                                    }
                                }
                            }
                            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
                            val snapshot = Bitmap.createBitmap(bitmap).asImageBitmap()
                            withContext(Dispatchers.Main) {
                                onFrame(snapshot, width, height)
                            }
                        }
                        1 -> { // SetColorMapEntries
                            inp.readUnsignedByte()
                            inp.readUnsignedShort()
                            val nColors = inp.readUnsignedShort()
                            inp.skipBytes(nColors * 6)
                        }
                        2 -> Unit // Bell
                        3 -> { // ServerCutText
                            inp.readByte(); inp.readByte(); inp.readByte()
                            val len = inp.readInt().coerceIn(0, 1024 * 1024)
                            inp.skipBytes(len)
                        }
                    }
                }
            } catch (ex: Exception) {
                disconnectReason = ex.message ?: "Conexión VNC finalizada"
            } finally {
                connected = false
                runCatching { socket?.close() }
                socket = null
                outStream = null
                withContext(Dispatchers.Main) {
                    onDisconnected(disconnectReason)
                }
            }
        }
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

    fun sendPointerEvent(buttonMask: Int, x: Int, y: Int) {
        val out = outStream ?: return
        val cx = x.coerceIn(0, (fbWidth - 1).coerceAtLeast(0))
        val cy = y.coerceIn(0, (fbHeight - 1).coerceAtLeast(0))
        Thread {
            runCatching {
                synchronized(writeLock) {
                    out.writeByte(5)
                    out.writeByte(buttonMask)
                    out.writeShort(cx)
                    out.writeShort(cy)
                    out.flush()
                }
            }
        }.start()
    }

    fun sendKeyEvent(down: Boolean, keySym: Int) {
        val out = outStream ?: return
        Thread {
            runCatching {
                synchronized(writeLock) {
                    out.writeByte(4)
                    out.writeByte(if (down) 1 else 0)
                    out.writeShort(0)
                    out.writeInt(keySym)
                    out.flush()
                }
            }
        }.start()
    }

    fun sendText(text: String) {
        val out = outStream ?: return
        Thread {
            runCatching {
                synchronized(writeLock) {
                    for (ch in text) {
                        val sym = ch.code
                        out.writeByte(4); out.writeByte(1); out.writeShort(0); out.writeInt(sym)
                        out.writeByte(4); out.writeByte(0); out.writeShort(0); out.writeInt(sym)
                    }
                    out.flush()
                }
            }
        }.start()
    }

    fun disconnect() {
        connected = false
        readerJob?.cancel()
        readerJob = null
        runCatching { socket?.close() }
        socket = null
        outStream = null
    }

    private fun encryptVncChallenge(challenge: ByteArray, password: String): ByteArray {
        val keyBytes = ByteArray(8)
        val pwBytes = password.toByteArray(Charsets.US_ASCII)
        for (i in 0 until 8) {
            val raw = if (i < pwBytes.size) pwBytes[i].toInt() and 0xFF else 0
            // RFB reverses bit order in each DES key byte
            var rev = 0
            for (bit in 0 until 8) {
                if ((raw and (1 shl bit)) != 0) rev = rev or (1 shl (7 - bit))
            }
            keyBytes[i] = rev.toByte()
        }
        val key = SecretKeyFactory.getInstance("DES").generateSecret(DESKeySpec(keyBytes))
        val cipher = Cipher.getInstance("DES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return cipher.doFinal(challenge)
    }
}
