package cc.lk21official.app

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.webkit.CookieManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class StreamCandidate(
    val url: String,
    val title: String,
    val headers: Map<String, String>,
    val isHls: Boolean,
    val id: String = UUID.randomUUID().toString()
)

data class SubtitleCandidate(
    val url: String,
    val headers: Map<String, String>,
    val label: String = "Indonesia",
    val id: String = UUID.randomUUID().toString()
)

class TvCastServer(val port: Int = DEFAULT_PORT) {

    @Volatile
    var currentStream: StreamCandidate? = null

    @Volatile
    var currentSubtitle: SubtitleCandidate? = null

    @Volatile
    private var cmdSeq: Long = 0L

    @Volatile
    private var cmdAction: String = ""

    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var pool: ExecutorService? = null

    @Volatile
    private var running: Boolean = false

    fun isRunning(): Boolean = running

    @Synchronized
    fun sendRemoteCommand(action: String) {
        cmdAction = action
        cmdSeq++
    }

    @Synchronized
    fun start(): Boolean {
        if (running) return true
        return try {
            val socket = ServerSocket(port).apply {
                reuseAddress = true
            }
            val executor = Executors.newFixedThreadPool(8)
            serverSocket = socket
            pool = executor
            running = true

            acceptThread = Thread({
                while (running) {
                    try {
                        val client = socket.accept()
                        executor.submit { handleClient(client) }
                    } catch (_: Exception) {
                        if (!running) break
                    }
                }
            }, "lk21-tv-cast").apply {
                isDaemon = true
                start()
            }
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    @Synchronized
    fun stop() {
        running = false
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        acceptThread = null
        pool?.shutdownNow()
        pool = null
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 15000
            val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.ROOT)
            val target = parts[1]

            val clientHeaders = HashMap<String, String>()
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    clientHeaders[line.substring(0, colon).trim().lowercase(Locale.ROOT)] =
                        line.substring(colon + 1).trim()
                }
            }

            val out = s.getOutputStream()
            if (method == "OPTIONS") {
                writeHeaders(out, "204 No Content", "text/plain", 0, emptyMap())
                return
            }

            val parsedPath = target.substringBefore('?')
            val rawQuery = target.substringAfter('?', "")

            when (parsedPath) {
                "/" -> {
                    val body = RECEIVER_HTML.toByteArray(Charsets.UTF_8)
                    writeHeaders(out, "200 OK", "text/html; charset=utf-8", body.size.toLong(), emptyMap())
                    if (method != "HEAD") out.write(body)
                    out.flush()
                }
                "/api/state" -> {
                    val stream = currentStream
                    val sub = currentSubtitle
                    val json = JSONObject().apply {
                        if (stream != null) {
                            put("ready", true)
                            put("id", stream.id)
                            put("title", stream.title)
                            put("isHls", stream.isHls)
                            put("streamUrl", "/proxy?u=" + URLEncoder.encode(stream.url, "UTF-8"))
                        } else {
                            put("ready", false)
                        }
                        if (sub != null) {
                            put("subtitleId", sub.id)
                            put("subtitleLabel", sub.label)
                            put("subtitleUrl", "/subtitle?id=" + URLEncoder.encode(sub.id, "UTF-8"))
                        } else {
                            put("subtitleId", "")
                            put("subtitleUrl", "")
                        }
                        put("cmdSeq", cmdSeq)
                        put("cmdAction", cmdAction)
                    }.toString().toByteArray(Charsets.UTF_8)
                    writeHeaders(
                        out,
                        "200 OK",
                        "application/json; charset=utf-8",
                        json.size.toLong(),
                        mapOf("Cache-Control" to "no-store")
                    )
                    if (method != "HEAD") out.write(json)
                    out.flush()
                }
                "/subtitle" -> handleSubtitle(out, method == "HEAD")
                "/proxy" -> handleProxy(rawQuery, clientHeaders, out, method == "HEAD")
                else -> {
                    val body = "Not Found".toByteArray(Charsets.UTF_8)
                    writeHeaders(out, "404 Not Found", "text/plain", body.size.toLong(), emptyMap())
                    out.write(body)
                    out.flush()
                }
            }
        }
    }

    private fun handleSubtitle(out: OutputStream, headOnly: Boolean) {
        val sub = currentSubtitle
        if (sub == null) {
            writeSimpleError(out, "404 Not Found", "No subtitle")
            return
        }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(sub.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 15000
                instanceFollowRedirects = true
                requestMethod = "GET"
                for ((k, v) in sub.headers) {
                    setRequestProperty(k, v)
                }
                if (!sub.headers.keys.any { it.equals("User-Agent", true) }) {
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    )
                }
            }
            if (conn.responseCode !in 200..299) {
                writeSimpleError(out, "502 Bad Gateway", "Subtitle fetch failed")
                return
            }
            val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val vtt = convertToWebVtt(raw).toByteArray(Charsets.UTF_8)
            writeHeaders(
                out,
                "200 OK",
                "text/vtt; charset=utf-8",
                vtt.size.toLong(),
                mapOf("Cache-Control" to "no-store")
            )
            if (!headOnly) out.write(vtt)
            out.flush()
        } catch (e: Exception) {
            try {
                writeSimpleError(out, "502 Bad Gateway", e.message ?: "Subtitle error")
            } catch (_: Exception) {
            }
        } finally {
            conn?.disconnect()
        }
    }

    private fun convertToWebVtt(raw: String): String {
        val cleaned = raw.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n").trim()
        if (cleaned.startsWith("WEBVTT", ignoreCase = true)) return cleaned + "\n"
        val tsRegex = Regex("""(\d{2}:\d{2}:\d{2}),(\d{3})""")
        return "WEBVTT\n\n" + tsRegex.replace(cleaned, "$1.$2") + "\n"
    }

    private fun handleProxy(
        rawQuery: String,
        clientHeaders: Map<String, String>,
        out: OutputStream,
        headOnly: Boolean
    ) {
        val targetUrl = extractQueryParam(rawQuery, "u")
        if (targetUrl.isNullOrBlank() ||
            (!targetUrl.startsWith("https://", true) && !targetUrl.startsWith("http://", true))
        ) {
            writeSimpleError(out, "400 Bad Request", "Invalid URL")
            return
        }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 20000
                instanceFollowRedirects = true
                requestMethod = "GET"

                val savedHeaders = currentStream?.headers.orEmpty()
                for ((k, v) in savedHeaders) {
                    setRequestProperty(k, v)
                }
                if (!savedHeaders.keys.any { it.equals("User-Agent", true) }) {
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                    )
                }
                if (!savedHeaders.keys.any { it.equals("Cookie", true) }) {
                    val cookie = try {
                        CookieManager.getInstance().getCookie(targetUrl)
                    } catch (_: Exception) {
                        null
                    }
                    if (!cookie.isNullOrBlank()) {
                        setRequestProperty("Cookie", cookie)
                    }
                }
                clientHeaders["range"]?.let { setRequestProperty("Range", it) }
            }

            val code = conn.responseCode
            val statusMsg = conn.responseMessage ?: "OK"
            val contentType = (conn.contentType ?: "application/octet-stream")
            val isPlaylist = targetUrl.lowercase(Locale.ROOT).contains(".m3u8") ||
                contentType.lowercase(Locale.ROOT).contains("mpegurl")

            val input = if (code in 200..399) conn.inputStream else conn.errorStream
            if (input == null) {
                writeSimpleError(out, "$code $statusMsg", "Upstream empty")
                return
            }

            if (isPlaylist && code in 200..299) {
                val rawText = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val rewritten = rewriteHlsPlaylist(targetUrl, rawText).toByteArray(Charsets.UTF_8)
                writeHeaders(
                    out,
                    "200 OK",
                    "application/vnd.apple.mpegurl",
                    rewritten.size.toLong(),
                    mapOf("Cache-Control" to "no-store")
                )
                if (!headOnly) out.write(rewritten)
                out.flush()
                return
            }

            val extra = HashMap<String, String>()
            conn.getHeaderField("Content-Range")?.let { extra["Content-Range"] = it }
            conn.getHeaderField("Accept-Ranges")?.let { extra["Accept-Ranges"] = it }
            val len = conn.contentLengthLong
            writeHeaders(out, "$code $statusMsg", contentType, len, extra)

            if (!headOnly) {
                input.use { stream ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                    }
                    out.flush()
                }
            }
        } catch (e: Exception) {
            try {
                writeSimpleError(out, "502 Bad Gateway", e.message ?: "Proxy error")
            } catch (_: Exception) {
            }
        } finally {
            conn?.disconnect()
        }
    }

    private fun rewriteHlsPlaylist(baseUrl: String, playlist: String): String {
        val baseUri = try {
            URI(baseUrl)
        } catch (_: Exception) {
            return playlist
        }
        val uriAttrRegex = Regex("""URI="([^"]+)"""")

        return playlist.lineSequence().joinToString("\n") { line ->
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> line
                trimmed.startsWith("#") -> {
                    uriAttrRegex.replace(line) { match ->
                        val resolved = resolveUrl(baseUri, match.groupValues[1])
                        """URI="/proxy?u=${URLEncoder.encode(resolved, "UTF-8")}""""
                    }
                }
                else -> {
                    val resolved = resolveUrl(baseUri, trimmed)
                    "/proxy?u=" + URLEncoder.encode(resolved, "UTF-8")
                }
            }
        }
    }

    private fun resolveUrl(baseUri: URI, ref: String): String {
        return try {
            baseUri.resolve(ref).toString()
        } catch (_: Exception) {
            ref
        }
    }

    private fun extractQueryParam(rawQuery: String, key: String): String? {
        if (rawQuery.isEmpty()) return null
        for (pair in rawQuery.split('&')) {
            val eq = pair.indexOf('=')
            if (eq > 0 && pair.substring(0, eq) == key) {
                return URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
            }
        }
        return null
    }

    private fun writeHeaders(
        out: OutputStream,
        status: String,
        contentType: String,
        contentLength: Long,
        extra: Map<String, String>
    ) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(status).append("\r\n")
        sb.append("Content-Type: ").append(contentType).append("\r\n")
        sb.append("Access-Control-Allow-Origin: *\r\n")
        sb.append("Connection: close\r\n")
        if (contentLength >= 0) {
            sb.append("Content-Length: ").append(contentLength).append("\r\n")
        }
        for ((k, v) in extra) {
            sb.append(k).append(": ").append(v).append("\r\n")
        }
        sb.append("\r\n")
        out.write(sb.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeSimpleError(out: OutputStream, status: String, message: String) {
        val body = message.toByteArray(Charsets.UTF_8)
        writeHeaders(out, status, "text/plain; charset=utf-8", body.size.toLong(), emptyMap())
        out.write(body)
        out.flush()
    }

    companion object {
        const val DEFAULT_PORT = 8765

        private val SAFE_HEADERS = setOf("user-agent", "referer", "origin", "accept", "cookie")
        private val IGNORED_TOKENS = listOf(
            "donasi.assetsy.de",
            "stopjudi",
            "histats",
            "cloudflareinsights",
            ".ts",
            ".m4s",
            ".vtt",
            ".srt",
            ".jpg",
            ".jpeg",
            ".webp",
            ".png",
            ".js",
            ".css"
        )

        fun detectStream(
            uri: Uri,
            requestHeaders: Map<String, String>,
            pageTitle: String
        ): StreamCandidate? {
            val fullUrl = uri.toString()
            val lower = fullUrl.lowercase(Locale.ROOT)
            val pathLower = (uri.encodedPath ?: "").lowercase(Locale.ROOT)

            if (IGNORED_TOKENS.any { pathLower.endsWith(it) || (it.length > 5 && lower.contains(it)) }) {
                return null
            }

            val isHls = pathLower.contains(".m3u8") || lower.contains(".m3u8?")
            val isMp4 = pathLower.endsWith(".mp4") || lower.contains(".mp4?")
            if (!isHls && !isMp4) return null

            val filtered = filterHeaders(requestHeaders)

            val cleanTitle = pageTitle
                .replace("Lk21", "", ignoreCase = true)
                .replace("Layarkaca21", "", ignoreCase = true)
                .trim(' ', '-', '·', '|')
                .ifEmpty { "LK21 Stream" }

            return StreamCandidate(
                url = fullUrl,
                title = cleanTitle,
                headers = filtered,
                isHls = isHls
            )
        }

        fun detectSubtitle(
            uri: Uri,
            requestHeaders: Map<String, String>
        ): SubtitleCandidate? {
            val fullUrl = uri.toString()
            val lower = fullUrl.lowercase(Locale.ROOT)
            val pathLower = (uri.encodedPath ?: "").lowercase(Locale.ROOT)
            if (lower.contains("donasi.assetsy.de") || lower.contains("stopjudi")) return null

            val isSub = pathLower.endsWith(".vtt") || lower.contains(".vtt?") ||
                pathLower.endsWith(".srt") || lower.contains(".srt?")
            if (!isSub) return null

            val label = when {
                lower.contains("eng") || lower.contains("_en") || lower.contains(".en.") -> "English"
                else -> "Indonesia"
            }

            return SubtitleCandidate(
                url = fullUrl,
                headers = filterHeaders(requestHeaders),
                label = label
            )
        }

        private fun filterHeaders(requestHeaders: Map<String, String>): Map<String, String> {
            val filtered = HashMap<String, String>()
            for ((k, v) in requestHeaders) {
                if (SAFE_HEADERS.contains(k.lowercase(Locale.ROOT)) && v.isNotBlank()) {
                    filtered[k] = v
                }
            }
            return filtered
        }

        fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
            return try {
                val hints = mapOf(EncodeHintType.MARGIN to 1)
                val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val fg = Color.parseColor("#0F0F10")
                val bg = Color.WHITE
                for (y in 0 until sizePx) {
                    for (x in 0 until sizePx) {
                        bmp.setPixel(x, y, if (matrix.get(x, y)) fg else bg)
                    }
                }
                bmp
            } catch (_: Exception) {
                null
            }
        }

        fun getLocalIpAddress(): String? {
            return try {
                var fallback: String? = null
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                for (iface in interfaces) {
                    if (!iface.isUp || iface.isLoopback) continue
                    val isWlan = iface.name.lowercase(Locale.ROOT).startsWith("wlan")
                    for (addr in iface.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (isWlan) return ip
                            if (fallback == null) fallback = ip
                        }
                    }
                }
                fallback
            } catch (_: Exception) {
                null
            }
        }

        private val RECEIVER_HTML = """
            <!DOCTYPE html>
            <html lang="id">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>LK21 TV</title>
              <script src="https://cdnjs.cloudflare.com/ajax/libs/hls.js/1.5.15/hls.min.js"></script>
              <style>
                * { box-sizing: border-box; margin: 0; padding: 0; }
                html, body { width: 100%; height: 100%; background: #0F0F10; color: #EDEDED; overflow: hidden; font-family: -apple-system, Roboto, sans-serif; }
                video { width: 100%; height: 100%; object-fit: contain; background: #000; display: none; }
                video::cue { background: rgba(15,15,16,0.72); color: #FFFFFF; font-size: 1.05em; line-height: 1.4; }
                #waiting { width: 100%; height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px; padding: 32px; text-align: center; }
                #brand { font-size: 28px; font-weight: 500; letter-spacing: 0.02em; display: inline-flex; align-items: center; gap: 8px; }
                #dot { width: 8px; height: 8px; border-radius: 99px; background: #E11D48; display: inline-block; }
                #hint { font-size: 16px; color: #A1A1A6; }
                #titleBar { position: fixed; top: 0; left: 0; right: 0; padding: 20px 28px; background: linear-gradient(to bottom, rgba(15,15,16,0.88), transparent); font-size: 20px; font-weight: 500; opacity: 0; transition: opacity 0.35s ease; pointer-events: none; }
                #titleBar.show { opacity: 1; }
                #hud { position: fixed; bottom: 72px; left: 50%; transform: translateX(-50%); background: rgba(25,25,27,0.88); color: #EDEDED; border: 1px solid rgba(237,237,237,0.16); border-radius: 999px; padding: 8px 18px; font-size: 15px; font-weight: 500; opacity: 0; transition: opacity 0.2s ease; pointer-events: none; }
                #hud.show { opacity: 1; }
              </style>
            </head>
            <body>
              <div id="waiting">
                <div id="brand">LK21 <span id="dot"></span> TV</div>
                <div id="hint">Putar film di HP untuk mulai menonton</div>
              </div>
              <video id="v" controls autoplay playsinline crossorigin="anonymous"></video>
              <div id="titleBar"></div>
              <div id="hud"></div>
              <script>
                var video = document.getElementById('v');
                var waiting = document.getElementById('waiting');
                var titleBar = document.getElementById('titleBar');
                var hud = document.getElementById('hud');
                var currentId = null;
                var currentSubId = '';
                var lastCmdSeq = null;
                var hls = null;
                var titleTimer = null;
                var hudTimer = null;

                function showTitle(text) {
                  titleBar.textContent = text || 'LK21';
                  titleBar.classList.add('show');
                  clearTimeout(titleTimer);
                  titleTimer = setTimeout(function() { titleBar.classList.remove('show'); }, 5000);
                }

                function showHud(text) {
                  hud.textContent = text;
                  hud.classList.add('show');
                  clearTimeout(hudTimer);
                  hudTimer = setTimeout(function() { hud.classList.remove('show'); }, 1400);
                }

                function syncSubtitle(state) {
                  var nextSubId = (state && state.subtitleId) ? state.subtitleId : '';
                  if (nextSubId === currentSubId) return;
                  currentSubId = nextSubId;
                  var oldTracks = video.querySelectorAll('track');
                  for (var i = 0; i < oldTracks.length; i++) oldTracks[i].parentNode.removeChild(oldTracks[i]);
                  if (!state.subtitleUrl) return;
                  var tr = document.createElement('track');
                  tr.kind = 'subtitles';
                  tr.srclang = 'id';
                  tr.label = state.subtitleLabel || 'Indonesia';
                  tr.src = state.subtitleUrl;
                  tr.default = true;
                  tr.addEventListener('load', function() {
                    if (tr.track) tr.track.mode = 'showing';
                  });
                  video.appendChild(tr);
                  setTimeout(function() {
                    if (video.textTracks && video.textTracks[0]) {
                      video.textTracks[0].mode = 'showing';
                    }
                  }, 300);
                }

                function runCommand(action) {
                  if (action === 'toggle_play') {
                    if (video.paused) {
                      video.play().catch(function() {});
                      showHud('Putar');
                    } else {
                      video.pause();
                      showHud('Jeda');
                    }
                  } else if (action === 'rewind') {
                    video.currentTime = Math.max(0, (video.currentTime || 0) - 10);
                    showHud('-10 dtk');
                  } else if (action === 'forward') {
                    var dur = video.duration || 0;
                    var next = (video.currentTime || 0) + 10;
                    video.currentTime = dur > 0 ? Math.min(dur, next) : next;
                    showHud('+10 dtk');
                  } else if (action === 'toggle_mute') {
                    video.muted = !video.muted;
                    showHud(video.muted ? 'Mute' : 'Suara aktif');
                  }
                }

                function loadStream(state) {
                  waiting.style.display = 'none';
                  video.style.display = 'block';
                  currentSubId = '';
                  if (hls) { hls.destroy(); hls = null; }
                  if (state.isHls && window.Hls && Hls.isSupported()) {
                    hls = new Hls({ enableWorker: true });
                    hls.loadSource(state.streamUrl);
                    hls.attachMedia(video);
                    hls.on(Hls.Events.MANIFEST_PARSED, function() {
                      video.play().catch(function() {});
                    });
                  } else {
                    video.src = state.streamUrl;
                    video.play().catch(function() {});
                  }
                  showTitle(state.title);
                  syncSubtitle(state);
                }

                function poll() {
                  fetch('/api/state', { cache: 'no-store' })
                    .then(function(r) { return r.json(); })
                    .then(function(state) {
                      if (!state) return;
                      if (state.ready && state.id !== currentId) {
                        currentId = state.id;
                        loadStream(state);
                      } else if (state.ready) {
                        syncSubtitle(state);
                      }
                      if (typeof state.cmdSeq === 'number') {
                        if (lastCmdSeq === null) {
                          lastCmdSeq = state.cmdSeq;
                        } else if (state.cmdSeq > lastCmdSeq) {
                          lastCmdSeq = state.cmdSeq;
                          runCommand(state.cmdAction);
                        }
                      }
                    })
                    .catch(function() {});
                }

                document.addEventListener('keydown', function(e) {
                  if (e.key === 'Enter' || e.key === ' ') {
                    runCommand('toggle_play');
                  } else if (e.key === 'ArrowLeft') {
                    runCommand('rewind');
                  } else if (e.key === 'ArrowRight') {
                    runCommand('forward');
                  } else if (e.key === 'm' || e.key === 'M') {
                    runCommand('toggle_mute');
                  } else if (e.key === 'f' || e.key === 'F') {
                    if (!document.fullscreenElement) document.documentElement.requestFullscreen().catch(function() {});
                    else document.exitFullscreen().catch(function() {});
                  }
                });

                poll();
                setInterval(poll, 1000);
              </script>
            </body>
            </html>
        """.trimIndent()
    }
}
