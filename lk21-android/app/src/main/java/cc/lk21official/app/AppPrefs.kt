package cc.lk21official.app

import android.content.Context
import android.net.Uri

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isUsingCustomMirrors(): Boolean = prefs.getBoolean(KEY_CUSTOM_MIRRORS, false)

    fun getCentralMovieUrl(): String =
        normalizeBaseUrl(prefs.getString(KEY_REMOTE_MOVIE_URL, null)) ?: DEFAULT_MOVIE_URL

    fun getCentralDramaUrl(): String =
        normalizeBaseUrl(prefs.getString(KEY_REMOTE_DRAMA_URL, null)) ?: DEFAULT_DRAMA_URL

    fun getMovieBaseUrl(): String {
        if (isUsingCustomMirrors()) {
            val custom = prefs.getString(KEY_MOVIE_URL, null)
                ?: prefs.getString(KEY_LEGACY_BASE_URL, null)
            normalizeBaseUrl(custom)?.let { return it }
        }
        return getCentralMovieUrl()
    }

    fun getDramaBaseUrl(): String {
        if (isUsingCustomMirrors()) {
            normalizeBaseUrl(prefs.getString(KEY_DRAMA_URL, null))?.let { return it }
        }
        return getCentralDramaUrl()
    }

    fun setCustomMirrors(rawMovie: String, rawDrama: String): Pair<String, String> {
        val centralMovie = getCentralMovieUrl()
        val centralDrama = getCentralDramaUrl()
        val movie = normalizeBaseUrl(rawMovie) ?: centralMovie
        val drama = normalizeBaseUrl(rawDrama) ?: centralDrama
        val editor = prefs.edit()
        if (movie == centralMovie && drama == centralDrama) {
            editor.remove(KEY_MOVIE_URL)
                .remove(KEY_DRAMA_URL)
                .remove(KEY_LEGACY_BASE_URL)
                .putBoolean(KEY_CUSTOM_MIRRORS, false)
        } else {
            editor.putString(KEY_MOVIE_URL, movie)
                .putString(KEY_DRAMA_URL, drama)
                .putBoolean(KEY_CUSTOM_MIRRORS, true)
        }
        editor.apply()
        return movie to drama
    }

    fun resetToCentralMirrors() {
        prefs.edit()
            .remove(KEY_MOVIE_URL)
            .remove(KEY_DRAMA_URL)
            .remove(KEY_LEGACY_BASE_URL)
            .putBoolean(KEY_CUSTOM_MIRRORS, false)
            .apply()
    }

    fun applyRemoteMirrors(rawMovie: String?, rawDrama: String?): Boolean {
        val prevMovie = getMovieBaseUrl()
        val prevDrama = getDramaBaseUrl()
        val normMovie = normalizeBaseUrl(rawMovie)
        val normDrama = normalizeBaseUrl(rawDrama)
        if (normMovie == null && normDrama == null) return false

        val editor = prefs.edit()
        if (normMovie != null) editor.putString(KEY_REMOTE_MOVIE_URL, normMovie)
        if (normDrama != null) editor.putString(KEY_REMOTE_DRAMA_URL, normDrama)
        editor.apply()

        return !isUsingCustomMirrors() &&
            (getMovieBaseUrl() != prevMovie || getDramaBaseUrl() != prevDrama)
    }

    fun isValidMirrorUrl(raw: String): Boolean = normalizeBaseUrl(raw) != null

    fun isAdblockEnabled(): Boolean = prefs.getBoolean(KEY_ADBLOCK_ENABLED, true)

    fun setAdblockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADBLOCK_ENABLED, enabled).apply()
    }

    companion object {
        val DEFAULT_MOVIE_URL: String = BuildConfig.DEFAULT_MOVIE_URL
        val DEFAULT_DRAMA_URL: String = BuildConfig.DEFAULT_DRAMA_URL
        private const val PREFS_NAME = "lk21_prefs"
        private const val KEY_LEGACY_BASE_URL = "base_url"
        private const val KEY_MOVIE_URL = "movie_base_url"
        private const val KEY_DRAMA_URL = "drama_base_url"
        private const val KEY_REMOTE_MOVIE_URL = "remote_movie_url"
        private const val KEY_REMOTE_DRAMA_URL = "remote_drama_url"
        private const val KEY_CUSTOM_MIRRORS = "custom_mirrors"
        private const val KEY_ADBLOCK_ENABLED = "adblock_enabled"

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
