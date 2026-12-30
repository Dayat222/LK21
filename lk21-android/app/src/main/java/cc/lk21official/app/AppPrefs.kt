package cc.lk21official.app

import android.content.Context
import android.net.Uri

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getMovieBaseUrl(): String =
        normalizeBaseUrl(prefs.getString(KEY_REMOTE_MOVIE_URL, null)) ?: DEFAULT_MOVIE_URL

    fun getDramaBaseUrl(): String =
        normalizeBaseUrl(prefs.getString(KEY_REMOTE_DRAMA_URL, null)) ?: DEFAULT_DRAMA_URL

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

        return getMovieBaseUrl() != prevMovie || getDramaBaseUrl() != prevDrama
    }

    fun isAdblockEnabled(): Boolean = prefs.getBoolean(KEY_ADBLOCK_ENABLED, true)

    fun setAdblockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADBLOCK_ENABLED, enabled).apply()
    }

    companion object {
        val DEFAULT_MOVIE_URL: String = BuildConfig.DEFAULT_MOVIE_URL
        val DEFAULT_DRAMA_URL: String = BuildConfig.DEFAULT_DRAMA_URL
        private const val PREFS_NAME = "lk21_prefs"
        private const val KEY_REMOTE_MOVIE_URL = "remote_movie_url"
        private const val KEY_REMOTE_DRAMA_URL = "remote_drama_url"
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
