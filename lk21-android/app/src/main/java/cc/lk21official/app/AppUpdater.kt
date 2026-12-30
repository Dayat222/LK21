package cc.lk21official.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.Executors

data class RemoteMirrors(
    val movieUrl: String?,
    val dramaUrl: String?
)

data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val sha256: String,
    val sizeBytes: Long,
    val notes: String,
    val apkDownloadUrl: String
)

sealed class CheckResult {
    data class Available(
        val info: UpdateInfo,
        val currentVersionName: String,
        val currentVersionCode: Long,
        val mirrors: RemoteMirrors? = null
    ) : CheckResult()

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Long,
        val mirrors: RemoteMirrors? = null
    ) : CheckResult()

    data class Error(val message: String) : CheckResult()
}

object AppUpdater {

    private const val REPO_OWNER = "Dayat222"
    private const val REPO_NAME = "LK21"
    private const val RELEASE_TAG = "latest"
    private const val UPDATE_JSON_NAME = "update.json"
    private const val APK_ASSET_NAME = "LK21-release.apk"

    private const val UPDATE_JSON_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$RELEASE_TAG/$UPDATE_JSON_NAME"
    private const val APK_DOWNLOAD_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$RELEASE_TAG/$APK_ASSET_NAME"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun getInstalledVersion(context: Context): Pair<Long, String> {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = PackageInfoCompat.getLongVersionCode(info)
        val name = info.versionName ?: "1.0.0"
        return code to name
    }

    fun cleanupOldApks(context: Context) {
        executor.execute {
            try {
                val dir = File(context.cacheDir, "updates")
                if (dir.exists()) {
                    dir.listFiles()?.forEach { file ->
                        if (file.isFile && file.name.endsWith(".apk")) {
                            file.delete()
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun checkForUpdate(
        context: Context,
        onResult: (CheckResult) -> Unit
    ) {
        val appContext = context.applicationContext
        val (currentCode, currentName) = getInstalledVersion(appContext)

        executor.execute {
            val result = try {
                val conn = openFollowingRedirects(
                    urlStr = UPDATE_JSON_URL,
                    accept = "application/json"
                )
                val code = conn.responseCode
                if (code == 404) {
                    conn.disconnect()
                    CheckResult.Error("Metadata rilis belum tersedia")
                } else if (code !in 200..299) {
                    conn.disconnect()
                    CheckResult.Error("HTTP $code dari GitHub")
                } else {
                    val metaBody =
                        conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    conn.disconnect()
                    val meta = JSONObject(metaBody)
                    val remoteCode = meta.optLong("versionCode", 0L)
                    val remoteName = meta.optString("versionName", "0.0.0")
                    val sha256 = meta.optString("sha256", "").lowercase(Locale.ROOT)
                    val sizeBytes = meta.optLong("sizeBytes", 0L)
                    val notes = meta.optString("notes", "Pembaruan aplikasi LK21")
                    val remoteMovie = meta.optString("movieUrl", "").trim().takeIf { it.isNotEmpty() }
                    val remoteDrama = meta.optString("dramaUrl", "").trim().takeIf { it.isNotEmpty() }
                    val mirrors = if (remoteMovie != null || remoteDrama != null) {
                        RemoteMirrors(movieUrl = remoteMovie, dramaUrl = remoteDrama)
                    } else {
                        null
                    }

                    if (remoteCode > currentCode) {
                        CheckResult.Available(
                            info = UpdateInfo(
                                versionCode = remoteCode,
                                versionName = remoteName,
                                sha256 = sha256,
                                sizeBytes = sizeBytes,
                                notes = notes,
                                apkDownloadUrl = APK_DOWNLOAD_URL
                            ),
                            currentVersionName = currentName,
                            currentVersionCode = currentCode,
                            mirrors = mirrors
                        )
                    } else {
                        CheckResult.UpToDate(currentName, currentCode, mirrors = mirrors)
                    }
                }
            } catch (e: Exception) {
                CheckResult.Error(e.message ?: "Gagal memeriksa pembaruan")
            }

            post(onResult, result)
        }
    }

    fun downloadApk(
        context: Context,
        info: UpdateInfo,
        onProgress: (percent: Int, downloaded: Long, total: Long) -> Unit,
        onComplete: (Result<File>) -> Unit
    ) {
        val appContext = context.applicationContext

        executor.execute {
            val dir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val safeVer = info.versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(dir, "LK21-$safeVer.apk")
            if (destFile.exists()) destFile.delete()

            var conn: HttpURLConnection? = null
            try {
                conn = openFollowingRedirects(
                    urlStr = info.apkDownloadUrl,
                    accept = "application/octet-stream"
                )
                if (conn.responseCode !in 200..299) {
                    val code = conn.responseCode
                    throw IllegalStateException("Gagal mengunduh APK (HTTP $code)")
                }

                val total = if (conn.contentLengthLong > 0) conn.contentLengthLong else info.sizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastEmitMs = 0L

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 100L || (total > 0 && downloaded >= total)) {
                                lastEmitMs = now
                                val pct = if (total > 0) {
                                    ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                } else {
                                    -1
                                }
                                mainHandler.post { onProgress(pct, downloaded, total) }
                            }
                        }
                        output.flush()
                    }
                }

                if (info.sha256.isNotBlank()) {
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actual.equals(info.sha256, ignoreCase = true)) {
                        destFile.delete()
                        throw IllegalStateException("Checksum SHA-256 tidak cocok")
                    }
                }

                mainHandler.post { onComplete(Result.success(destFile)) }
            } catch (e: Exception) {
                if (destFile.exists()) destFile.delete()
                mainHandler.post { onComplete(Result.failure(e)) }
            } finally {
                conn?.disconnect()
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun launchInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun openFollowingRedirects(
        urlStr: String,
        accept: String
    ): HttpURLConnection {
        var currentUrl = urlStr
        var redirects = 0
        while (redirects < 6) {
            val url = URL(currentUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("User-Agent", "LK21-Android-Updater")
            }
            val code = conn.responseCode
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect tanpa header Location")
                }
                currentUrl = URL(url, location).toString()
                redirects++
                continue
            }
            return conn
        }
        throw IllegalStateException("Terlalu banyak redirect")
    }

    private fun post(cb: (CheckResult) -> Unit, value: CheckResult) {
        mainHandler.post { cb(value) }
    }
}
