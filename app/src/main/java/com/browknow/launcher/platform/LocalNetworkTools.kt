package com.browknow.launcher.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class ListeningPortInfo(
    val port: Int,
    val protocol: String,
    val label: String,
    val address: String
)

object LocalNetworkTools {
    private val KNOWN_PORTS = mapOf(
        22 to "SSH",
        80 to "HTTP",
        443 to "HTTPS",
        4713 to "PulseAudio",
        4714 to "Audio PCM",
        5900 to "VNC :0",
        5901 to "VNC :1",
        5902 to "VNC :2",
        5903 to "VNC :3",
        6000 to "X11 :0",
        6001 to "X11 :1",
        8000 to "HTTP Dev",
        8080 to "HTTP Alt",
        8888 to "Share HTTP",
        3000 to "Web Dev",
        5000 to "API Local"
    )

    fun serviceLabelForPort(port: Int): String = KNOWN_PORTS[port] ?: "TCP/$port"

    fun getLocalIpAddresses(): List<String> = runCatching {
        val out = mutableListOf<String>()
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching emptyList()
        while (ifaces.hasMoreElements()) {
            val ni = ifaces.nextElement()
            if (!ni.isUp || ni.isLoopback) continue
            val addrs = ni.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    addr.hostAddress?.let { out.add(it) }
                }
            }
        }
        out.distinct()
    }.getOrDefault(emptyList())

    /** Parses Linux `/proc/net/tcp` hex lines for state `0A` (TCP_LISTEN). Pure for unit tests. */
    fun parseProcNetTcp(content: String, protocol: String = "TCP"): List<ListeningPortInfo> {
        val result = LinkedHashMap<Int, ListeningPortInfo>()
        content.lineSequence().drop(1).forEach { line ->
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size < 4) return@forEach
            val state = cols[3]
            if (state != "0A") return@forEach
            val localParts = cols[1].split(":")
            if (localParts.size != 2) return@forEach
            val port = localParts[1].toIntOrNull(16) ?: return@forEach
            if (port <= 0) return@forEach
            val ipHex = localParts[0]
            val addr = if (ipHex.length == 8) {
                val b0 = ipHex.substring(6, 8).toIntOrNull(16) ?: 0
                val b1 = ipHex.substring(4, 6).toIntOrNull(16) ?: 0
                val b2 = ipHex.substring(2, 4).toIntOrNull(16) ?: 0
                val b3 = ipHex.substring(0, 2).toIntOrNull(16) ?: 0
                "$b0.$b1.$b2.$b3"
            } else {
                "::"
            }
            result.putIfAbsent(port, ListeningPortInfo(port, protocol, serviceLabelForPort(port), addr))
        }
        return result.values.sortedBy { it.port }
    }

    suspend fun scanListeningPorts(): List<ListeningPortInfo> = withContext(Dispatchers.IO) {
        val found = LinkedHashMap<Int, ListeningPortInfo>()
        val procFiles = listOf("/proc/net/tcp" to "TCP", "/proc/net/tcp6" to "TCP6")
        procFiles.forEach { (path, proto) ->
            val f = File(path)
            if (f.canRead()) {
                runCatching {
                    parseProcNetTcp(f.readText(), proto).forEach { info ->
                        found.putIfAbsent(info.port, info)
                    }
                }
            }
        }
        // Fallback/supplement: quick loopback probe on known ports (Android 10+ may restrict /proc/net/tcp)
        KNOWN_PORTS.keys.forEach { port ->
            if (!found.containsKey(port)) {
                val open = runCatching {
                    Socket().use { s ->
                        s.connect(InetSocketAddress("127.0.0.1", port), 60)
                        true
                    }
                }.getOrDefault(false)
                if (open) {
                    found[port] = ListeningPortInfo(port, "TCP", serviceLabelForPort(port), "127.0.0.1")
                }
            }
        }
        found.values.sortedBy { it.port }
    }

    fun htmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    fun mimeTypeFor(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "html", "htm" -> "text/html; charset=utf-8"
            "txt", "log", "md", "sh", "conf", "ini", "json", "xml", "csv" -> "text/plain; charset=utf-8"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "svg" -> "image/svg+xml"
            "pdf" -> "application/pdf"
            "zip", "gz", "tar" -> "application/octet-stream"
            "mp3" -> "audio/mpeg"
            "mp4" -> "video/mp4"
            else -> "application/octet-stream"
        }
    }

    /** Safely resolves a requested URL path inside [rootDir], blocking path traversal. */
    fun resolveSafePath(rootDir: File, requestPath: String): File? {
        val decoded = runCatching { URLDecoder.decode(requestPath.substringBefore('?'), "UTF-8") }.getOrNull()
            ?: return null
        val cleaned = decoded.replace('\\', '/').trimStart('/')
        if (cleaned.contains('\u0000')) return null
        val rootCanonical = runCatching { rootDir.canonicalFile }.getOrNull() ?: return null
        val candidate = runCatching { File(rootCanonical, cleaned).canonicalFile }.getOrNull() ?: return null
        return if (candidate.path == rootCanonical.path || candidate.path.startsWith(rootCanonical.path + File.separator)) {
            candidate
        } else {
            null
        }
    }
}

/**
 * Lightweight local Wi-Fi HTTP file server allowing download/browsing of a chosen directory.
 * Strictly guards against directory traversal outside the shared root directory.
 */
object LocalHttpFileServer {
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _status = MutableStateFlow("Detenido")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _activeUrl = MutableStateFlow<String?>(null)
    val activeUrl: StateFlow<String?> = _activeUrl.asStateFlow()

    fun start(scope: CoroutineScope, rootDir: File, port: Int = 8888): Result<String> {
        stop()
        val safePort = port.coerceIn(1024, 65535)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            val msg = "Carpeta inválida: ${rootDir.absolutePath}"
            _status.value = msg
            return Result.failure(IllegalArgumentException(msg))
        }
        return runCatching {
            val ss = ServerSocket()
            ss.reuseAddress = true
            ss.bind(InetSocketAddress("0.0.0.0", safePort))
            serverSocket = ss
            _running.value = true
            val ip = LocalNetworkTools.getLocalIpAddresses().firstOrNull() ?: "127.0.0.1"
            val url = "http://$ip:$safePort/"
            _activeUrl.value = url
            _status.value = "Sirviendo ${rootDir.name} en $url"

            serverJob = scope.launch(Dispatchers.IO) {
                while (isActive && !ss.isClosed) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        handleClient(client, rootDir)
                    }
                }
            }
            url
        }.onFailure { err ->
            _running.value = false
            _activeUrl.value = null
            _status.value = "Error iniciando HTTP: ${err.message}"
        }
    }

    fun stop() {
        _running.value = false
        _activeUrl.value = null
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _status.value = "Detenido"
    }

    private fun handleClient(socket: Socket, rootDir: File) {
        socket.use { s ->
            runCatching {
                s.soTimeout = 10_000
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2 || (parts[0] != "GET" && parts[0] != "HEAD")) {
                    writeSimpleResponse(s, 405, "Method Not Allowed", "Solo GET/HEAD permitido.")
                    return
                }
                val isHead = parts[0] == "HEAD"
                // Drain remaining request headers
                while (true) {
                    val h = reader.readLine() ?: break
                    if (h.isEmpty()) break
                }
                val target = LocalNetworkTools.resolveSafePath(rootDir, parts[1])
                if (target == null || !target.exists()) {
                    writeSimpleResponse(s, 404, "Not Found", "Archivo no encontrado.")
                    return
                }
                if (target.isDirectory) {
                    val html = renderDirectoryHtml(rootDir, target)
                    val bytes = html.toByteArray(Charsets.UTF_8)
                    val out = BufferedOutputStream(s.getOutputStream())
                    out.write(
                        ("HTTP/1.0 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n")
                            .toByteArray(Charsets.UTF_8)
                    )
                    if (!isHead) out.write(bytes)
                    out.flush()
                } else {
                    val out = BufferedOutputStream(s.getOutputStream(), 32768)
                    val mime = LocalNetworkTools.mimeTypeFor(target.name)
                    val header = "HTTP/1.0 200 OK\r\nContent-Type: $mime\r\nContent-Length: ${target.length()}\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.UTF_8))
                    if (!isHead) {
                        BufferedInputStream(FileInputStream(target), 32768).use { it.copyTo(out) }
                    }
                    out.flush()
                }
            }
        }
    }

    private fun renderDirectoryHtml(rootDir: File, currentDir: File): String {
        val rel = currentDir.canonicalPath.removePrefix(rootDir.canonicalPath).trimStart(File.separatorChar)
        val displayPath = if (rel.isEmpty()) "/" else "/${rel.replace(File.separatorChar, '/')}"
        val items = currentDir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase(Locale.ROOT) })).orEmpty()
        return buildString {
            append("<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>")
            append("<title>BrowKnow Share · ${LocalNetworkTools.htmlEscape(displayPath)}</title>")
            append("<style>body{font-family:system-ui,sans-serif;background:#071318;color:#eaf4f2;padding:16px}a{color:#3fd0ff;text-decoration:none}li{padding:8px 0;border-bottom:1px solid #16303b}</style></head><body>")
            append("<h2>BrowKnow Share</h2><p>${LocalNetworkTools.htmlEscape(displayPath)}</p><ul>")
            if (rel.isNotEmpty()) {
                val parentRel = rel.substringBeforeLast(File.separatorChar, "")
                val href = if (parentRel.isEmpty()) "/" else "/${URLEncoder.encode(parentRel, "UTF-8").replace("%2F", "/")}/"
                append("<li><a href='$href'>.. (Subir)</a></li>")
            }
            items.forEach { f ->
                val itemRel = if (rel.isEmpty()) f.name else "$rel/${f.name}"
                val encoded = itemRel.split(File.separatorChar).joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                val suffix = if (f.isDirectory) "/" else ""
                val sizeText = if (f.isDirectory) "carpeta" else "${(f.length() / 1024L).coerceAtLeast(1)} KB"
                append("<li><a href='/$encoded$suffix'>${LocalNetworkTools.htmlEscape(f.name)}$suffix</a> <small style='color:#8fb0b8'>($sizeText)</small></li>")
            }
            append("</ul></body></html>")
        }
    }

    private fun writeSimpleResponse(socket: Socket, code: Int, reason: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val out = BufferedOutputStream(socket.getOutputStream())
        out.write(
            ("HTTP/1.0 $code $reason\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n")
                .toByteArray(Charsets.UTF_8)
        )
        out.write(bytes)
        out.flush()
    }
}
