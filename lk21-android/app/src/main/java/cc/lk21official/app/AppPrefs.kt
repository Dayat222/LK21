package cc.lk21official.app

import android.content.Context
import android.net.Uri

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getMovieBaseUrl(): String {
        val stored = prefs.getString(KEY_MOVIE_URL, null)
            ?: prefs.getString(KEY_LEGACY_BASE_URL, null)
        return normalizeBaseUrl(stored) ?: DEFAULT_MOVIE_URL
    }

    fun setMovieBaseUrl(raw: String): String {
        val normalized = normalizeBaseUrl(raw) ?: DEFAULT_MOVIE_URL
        prefs.edit().putString(KEY_MOVIE_URL, normalized).apply()
        return normalized
    }

    fun getDramaBaseUrl(): String {
        val stored = prefs.getString(KEY_DRAMA_URL, null)
        return normalizeBaseUrl(stored) ?: DEFAULT_DRAMA_URL
    }

    fun setDramaBaseUrl(raw: String): String {
        val normalized = normalizeBaseUrl(raw) ?: DEFAULT_DRAMA_URL
        prefs.edit().putString(KEY_DRAMA_URL, normalized).apply()
        return normalized
    }

    fun isValidMirrorUrl(raw: String): Boolean = normalizeBaseUrl(raw) != null

    fun isAdblockEnabled(): Boolean = prefs.getBoolean(KEY_ADBLOCK_ENABLED, true)

    fun setAdblockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADBLOCK_ENABLED, enabled).apply()
    }

    fun getGithubToken(): String = prefs.getString(KEY_GITHUB_TOKEN, "").orEmpty().trim()

    fun setGithubToken(raw: String) {
        prefs.edit().putString(KEY_GITHUB_TOKEN, raw.trim()).apply()
    }

    companion object {
        const val DEFAULT_MOVIE_URL = "https://tv14.lk21official.cc/"
        const val DEFAULT_DRAMA_URL = "https://tv1.nontondrama.vip/"
        private const val PREFS_NAME = "lk21_prefs"
        private const val KEY_LEGACY_BASE_URL = "base_url"
        private const val KEY_MOVIE_URL = "movie_base_url"
        private const val KEY_DRAMA_URL = "drama_base_url"
        private const val KEY_ADBLOCK_ENABLED = "adblock_enabled"
        private const val KEY_GITHUB_TOKEN = "github_token"

        fun normalizeBaseUrl(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            var candidate = raw.trim()
            if (!candidate.startsWith("http://", ignoreCase = true) &&
                !candidate.startsWith("https://", ignoreCase = true)
            ) {
                candidate = "https://$candidate"
            }
            if (candidate.startsWith("http://", ignoreCase = true)) {
                candidate = "https://" + candidate.substring(7)
            }
            val uri = Uri.parse(candidate)
            val host = uri.host?.lowercase() ?: return null
            if (!host.contains('.') || host.contains(' ')) return null
            val path = uri.encodedPath?.takeIf { it.isNotEmpty() } ?: "/"
            val normalizedPath = if (path.endsWith("/")) path else "$path/"
            return "https://$host$normalizedPath"
        }
    }
}
