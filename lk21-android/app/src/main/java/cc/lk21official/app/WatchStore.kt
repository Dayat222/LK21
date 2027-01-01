package cc.lk21official.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

data class MediaRecord(
    val path: String,
    val isDrama: Boolean,
    val title: String,
    val posterUrl: String,
    val meta: String,
    val updatedAt: Long,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("path", path)
        put("isDrama", isDrama)
        put("title", title)
        put("posterUrl", posterUrl)
        put("meta", meta)
        put("updatedAt", updatedAt)
        put("positionMs", positionMs)
        put("durationMs", durationMs)
    }

    companion object {
        fun fromJson(obj: JSONObject): MediaRecord? {
            val path = obj.optString("path", "").trim()
            if (path.isEmpty()) return null
            return MediaRecord(
                path = path,
                isDrama = obj.optBoolean("isDrama", false),
                title = obj.optString("title", "LK21").ifBlank { "LK21" },
                posterUrl = obj.optString("posterUrl", ""),
                meta = obj.optString("meta", ""),
                updatedAt = obj.optLong("updatedAt", 0L),
                positionMs = obj.optLong("positionMs", 0L),
                durationMs = obj.optLong("durationMs", 0L)
            )
        }
    }
}

object WatchStore {

    private const val FILE_NAME = "watch_library.json"
    private const val MAX_HISTORY = 40
    private const val MAX_WATCHLIST = 100
    private val lock = Any()

    fun normalizePath(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val clean = trimmed.substringBefore('#').substringBefore('?')
        return if (clean.startsWith("/")) clean else "/$clean"
    }

    fun recordHistory(
        context: Context,
        path: String,
        isDrama: Boolean,
        title: String,
        posterUrl: String,
        meta: String
    ) {
        val normPath = normalizePath(path)
        if (normPath.isEmpty() || normPath == "/") return
        synchronized(lock) {
            val root = loadRoot(context)
            val list = parseList(root.optJSONArray("history")).toMutableList()
            val prev = list.firstOrNull { it.path == normPath }
            list.removeAll { it.path == normPath }
            val record = MediaRecord(
                path = normPath,
                isDrama = isDrama,
                title = title.ifBlank { prev?.title ?: "LK21" },
                posterUrl = posterUrl.ifBlank { prev?.posterUrl.orEmpty() },
                meta = meta.ifBlank { prev?.meta.orEmpty() },
                updatedAt = System.currentTimeMillis(),
                positionMs = prev?.positionMs ?: 0L,
                durationMs = prev?.durationMs ?: 0L
            )
            list.add(0, record)
            while (list.size > MAX_HISTORY) list.removeAt(list.lastIndex)
            root.put("history", toArray(list))
            saveRoot(context, root)
        }
    }

    fun updateProgress(
        context: Context,
        path: String,
        isDrama: Boolean,
        title: String,
        posterUrl: String,
        meta: String,
        positionMs: Long,
        durationMs: Long
    ) {
        val normPath = normalizePath(path)
        if (normPath.isEmpty() || normPath == "/" || durationMs <= 0L) return
        val clampedPos = positionMs.coerceIn(0L, durationMs)
        synchronized(lock) {
            val root = loadRoot(context)
            val list = parseList(root.optJSONArray("history")).toMutableList()
            val prev = list.firstOrNull { it.path == normPath }
            list.removeAll { it.path == normPath }
            val record = MediaRecord(
                path = normPath,
                isDrama = isDrama,
                title = title.ifBlank { prev?.title ?: "LK21" },
                posterUrl = posterUrl.ifBlank { prev?.posterUrl.orEmpty() },
                meta = meta.ifBlank { prev?.meta.orEmpty() },
                updatedAt = System.currentTimeMillis(),
                positionMs = clampedPos,
                durationMs = durationMs
            )
            list.add(0, record)
            while (list.size > MAX_HISTORY) list.removeAt(list.lastIndex)
            root.put("history", toArray(list))
            saveRoot(context, root)
        }
    }

    fun getHistory(context: Context): List<MediaRecord> = synchronized(lock) {
        parseList(loadRoot(context).optJSONArray("history"))
    }

    fun getHistoryItem(context: Context, path: String): MediaRecord? {
        val normPath = normalizePath(path)
        if (normPath.isEmpty()) return null
        return synchronized(lock) {
            parseList(loadRoot(context).optJSONArray("history")).firstOrNull { it.path == normPath }
        }
    }

    fun removeHistory(context: Context, path: String) {
        val normPath = normalizePath(path)
        synchronized(lock) {
            val root = loadRoot(context)
            val list = parseList(root.optJSONArray("history")).filterNot { it.path == normPath }
            root.put("history", toArray(list))
            saveRoot(context, root)
        }
    }

    fun clearHistory(context: Context) {
        synchronized(lock) {
            val root = loadRoot(context)
            root.put("history", JSONArray())
            saveRoot(context, root)
        }
    }

    fun isInWatchlist(context: Context, path: String): Boolean {
        val normPath = normalizePath(path)
        if (normPath.isEmpty()) return false
        return synchronized(lock) {
            parseList(loadRoot(context).optJSONArray("watchlist")).any { it.path == normPath }
        }
    }

    fun toggleWatchlist(
        context: Context,
        path: String,
        isDrama: Boolean,
        title: String,
        posterUrl: String,
        meta: String
    ): Boolean {
        val normPath = normalizePath(path)
        if (normPath.isEmpty() || normPath == "/") return false
        return synchronized(lock) {
            val root = loadRoot(context)
            val list = parseList(root.optJSONArray("watchlist")).toMutableList()
            val existed = list.any { it.path == normPath }
            if (existed) {
                list.removeAll { it.path == normPath }
            } else {
                list.add(
                    0,
                    MediaRecord(
                        path = normPath,
                        isDrama = isDrama,
                        title = title.ifBlank { "LK21" },
                        posterUrl = posterUrl,
                        meta = meta,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                while (list.size > MAX_WATCHLIST) list.removeAt(list.lastIndex)
            }
            root.put("watchlist", toArray(list))
            saveRoot(context, root)
            !existed
        }
    }

    fun getWatchlist(context: Context): List<MediaRecord> = synchronized(lock) {
        parseList(loadRoot(context).optJSONArray("watchlist"))
    }

    fun removeWatchlist(context: Context, path: String) {
        val normPath = normalizePath(path)
        synchronized(lock) {
            val root = loadRoot(context)
            val list = parseList(root.optJSONArray("watchlist")).filterNot { it.path == normPath }
            root.put("watchlist", toArray(list))
            saveRoot(context, root)
        }
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSec = ms / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    private fun storeFile(context: Context): File =
        File(context.applicationContext.filesDir, FILE_NAME)

    private fun loadRoot(context: Context): JSONObject {
        val file = storeFile(context)
        if (!file.exists()) return JSONObject()
        return try {
            JSONObject(file.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun saveRoot(context: Context, root: JSONObject) {
        val file = storeFile(context)
        val tmp = File(file.parentFile, "$FILE_NAME.tmp")
        try {
            tmp.writeText(root.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(root.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Exception) {
            try {
                tmp.delete()
            } catch (_: Exception) {
            }
        }
    }

    private fun parseList(arr: JSONArray?): List<MediaRecord> {
        if (arr == null) return emptyList()
        val out = ArrayList<MediaRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            MediaRecord.fromJson(obj)?.let { out.add(it) }
        }
        return out
    }

    private fun toArray(list: List<MediaRecord>): JSONArray {
        val arr = JSONArray()
        for (item in list) arr.put(item.toJson())
        return arr
    }

    object PosterLoader {
        private val cache = object : LruCache<String, Bitmap>(48) {}
        private val executor = Executors.newFixedThreadPool(2)
        private val mainHandler = Handler(Looper.getMainLooper())

        fun load(url: String, target: ImageView) {
            target.tag = url
            if (url.isBlank() || (!url.startsWith("https://", true) && !url.startsWith("http://", true))) {
                target.setImageDrawable(null)
                return
            }
            cache.get(url)?.let {
                target.setImageBitmap(it)
                return
            }
            target.setImageDrawable(null)
            executor.execute {
                val bmp = fetchScaled(url)
                if (bmp != null) {
                    cache.put(url, bmp)
                    mainHandler.post {
                        if (target.tag == url) {
                            target.setImageBitmap(bmp)
                        }
                    }
                }
            }
        }

        private fun fetchScaled(urlStr: String): Bitmap? {
            var conn: HttpURLConnection? = null
            return try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15)")
                }
                if (conn.responseCode !in 200..299) return null
                val bytes = conn.inputStream.use { it.readBytes() }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 240 && bounds.outHeight / sample > 360) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } catch (_: Exception) {
                null
            } finally {
                conn?.disconnect()
            }
        }
    }
}
