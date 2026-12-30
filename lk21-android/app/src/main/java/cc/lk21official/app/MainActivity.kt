package cc.lk21official.app

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: AppPrefs
    private lateinit var mainContainer: LinearLayout
    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var errorOverlay: LinearLayout
    private lateinit var tvErrorMessage: TextView

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var lastBackPressMs: Long = 0L
    private var lastBlockedToastMs: Long = 0L
    private var suppressNavSelection: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        prefs = AppPrefs(this)
        bindViews()
        applyEdgeToEdgeInsets()
        setupControls()
        setupWebView()
        setupBackNavigation()

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            loadUrl(prefs.getMovieBaseUrl())
        }
        syncBottomNavTab(webView.url ?: prefs.getMovieBaseUrl())
    }

    private fun bindViews() {
        mainContainer = findViewById(R.id.mainContainer)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        bottomNav = findViewById(R.id.bottomNav)
        errorOverlay = findViewById(R.id.errorOverlay)
        tvErrorMessage = findViewById(R.id.tvErrorMessage)
    }

    private fun applyEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(mainContainer) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, 0)
            bottomNav.setPadding(0, 0, 0, bars.bottom)
            insets
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    private fun setupControls() {
        bottomNav.setOnItemSelectedListener { item ->
            if (suppressNavSelection) return@setOnItemSelectedListener true
            when (item.itemId) {
                R.id.nav_movie -> {
                    loadUrl(prefs.getMovieBaseUrl())
                    true
                }
                R.id.nav_drama -> {
                    loadUrl(prefs.getDramaBaseUrl())
                    true
                }
                R.id.nav_popular -> {
                    val base = if (isCurrentlyOnDrama()) {
                        prefs.getDramaBaseUrl()
                    } else {
                        prefs.getMovieBaseUrl()
                    }
                    loadUrl("${base}populer")
                    true
                }
                R.id.nav_settings -> {
                    showSettingsDialog()
                    false
                }
                else -> false
            }
        }

        findViewById<MaterialButton>(R.id.btnRetry).setOnClickListener {
            hideError()
            val current = webView.url
            if (current.isNullOrBlank() || current == "about:blank") {
                loadUrl(prefs.getMovieBaseUrl())
            } else {
                webView.reload()
            }
        }

        findViewById<MaterialButton>(R.id.btnChangeMirror).setOnClickListener {
            showSettingsDialog()
        }

        swipeRefresh.setColorSchemeResources(R.color.lk_accent_rose)
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.lk_dialog_bg)
        swipeRefresh.setOnChildScrollUpCallback { _, _ ->
            webView.scrollY > 0 || customView != null
        }
        swipeRefresh.setOnRefreshListener {
            hideError()
            webView.reload()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = userAgentString.replace("; wv", "")
        }

        webView.webViewClient = Lk21WebViewClient()
        webView.webChromeClient = Lk21WebChromeClient()

        webView.setDownloadListener { url, _, _, _, _ ->
            val uri = Uri.parse(url)
            if (prefs.isAdblockEnabled() &&
                AdBlocker.shouldBlockSubresource(uri, movieMirrorHost(), dramaMirrorHost())
            ) {
                showBlockedToast()
                return@setDownloadListener
            }
            openExternal(uri)
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    hideCustomView()
                    return
                }
                if (webView.canGoBack()) {
                    hideError()
                    webView.goBack()
                    return
                }
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(
                        this@MainActivity,
                        R.string.toast_press_back_again,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })
    }

    private fun loadUrl(url: String) {
        hideError()
        syncBottomNavTab(url)
        webView.loadUrl(url)
    }

    private fun movieMirrorHost(): String {
        return Uri.parse(prefs.getMovieBaseUrl()).host?.lowercase(Locale.ROOT)
            ?: "tv14.lk21official.cc"
    }

    private fun dramaMirrorHost(): String {
        return Uri.parse(prefs.getDramaBaseUrl()).host?.lowercase(Locale.ROOT)
            ?: "tv1.nontondrama.vip"
    }

    private fun isCurrentlyOnDrama(): Boolean {
        val currentHost = webView.url?.let { Uri.parse(it).host } ?: return false
        return AdBlocker.isDramaHost(currentHost, dramaMirrorHost())
    }

    private fun syncBottomNavTab(url: String?) {
        if (url.isNullOrBlank()) return
        val uri = Uri.parse(url)
        val path = (uri.encodedPath ?: "").lowercase(Locale.ROOT)
        val targetId = when {
            path.startsWith("/populer") -> R.id.nav_popular
            AdBlocker.isDramaHost(uri.host, dramaMirrorHost()) -> R.id.nav_drama
            else -> R.id.nav_movie
        }
        if (bottomNav.selectedItemId != targetId) {
            suppressNavSelection = true
            bottomNav.selectedItemId = targetId
            suppressNavSelection = false
        }
    }

    private fun showError(description: String?) {
        swipeRefresh.isRefreshing = false
        progressBar.visibility = View.GONE
        tvErrorMessage.text = if (!description.isNullOrBlank()) {
            "${getString(R.string.error_default)}\n($description)"
        } else {
            getString(R.string.error_default)
        }
        errorOverlay.visibility = View.VISIBLE
    }

    private fun hideError() {
        if (errorOverlay.visibility == View.VISIBLE) {
            errorOverlay.visibility = View.GONE
        }
    }

    private fun showBlockedToast() {
        val now = System.currentTimeMillis()
        if (now - lastBlockedToastMs > 1800L) {
            lastBlockedToastMs = now
            Toast.makeText(this, R.string.toast_redirect_blocked, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openExternal(uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka tautan", Toast.LENGTH_SHORT)
                .show()
        }
    }

    private fun showCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customViewCallback = callback

        mainContainer.visibility = View.GONE
        fullscreenContainer.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        fullscreenContainer.visibility = View.VISIBLE

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun hideCustomView() {
        val view = customView ?: return
        fullscreenContainer.removeView(view)
        fullscreenContainer.visibility = View.GONE
        mainContainer.visibility = View.VISIBLE

        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowInsetsControllerCompat(window, window.decorView).show(
            WindowInsetsCompat.Type.systemBars()
        )
    }

    private fun showSettingsDialog() {
        val density = resources.displayMetrics.density
        val padH = (22 * density).toInt()
        val padTop = (12 * density).toInt()
        val gap = (10 * density).toInt()
        val roseColor = getColor(R.color.lk_accent_rose)
        val lightText = getColor(R.color.lk_text_primary)
        val secondaryText = getColor(R.color.lk_text_secondary)
        val borderColor = getColor(R.color.lk_border)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padTop, padH, gap / 2)
        }

        val movieLabel = TextView(this).apply {
            text = getString(R.string.settings_movie_label)
            textSize = 12f
            setTextColor(secondaryText)
        }
        container.addView(movieLabel)

        val movieInput = EditText(this).apply {
            hint = getString(R.string.settings_movie_hint)
            setText(prefs.getMovieBaseUrl())
            setSingleLine(true)
            textSize = 14f
            setTextColor(lightText)
            setHintTextColor(getColor(R.color.lk_accent_muted))
            backgroundTintList = ColorStateList.valueOf(roseColor)
        }
        container.addView(movieInput)

        val dramaLabel = TextView(this).apply {
            text = getString(R.string.settings_drama_label)
            textSize = 12f
            setTextColor(secondaryText)
            setPadding(0, gap, 0, 0)
        }
        container.addView(dramaLabel)

        val dramaInput = EditText(this).apply {
            hint = getString(R.string.settings_drama_hint)
            setText(prefs.getDramaBaseUrl())
            setSingleLine(true)
            textSize = 14f
            setTextColor(lightText)
            setHintTextColor(getColor(R.color.lk_accent_muted))
            backgroundTintList = ColorStateList.valueOf(roseColor)
        }
        container.addView(dramaInput)

        val adblockSwitch = SwitchMaterial(this).apply {
            text = getString(R.string.settings_adblock_label)
            isChecked = prefs.isAdblockEnabled()
            setTextColor(lightText)
            textSize = 14f
            setPadding(0, gap, 0, gap)
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(roseColor, Color.parseColor("#B4B4C2"))
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.parseColor("#66F43F6E"), Color.parseColor("#3A3A47"))
            )
        }
        container.addView(adblockSwitch)

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val reloadBtn = MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = getString(R.string.settings_reload)
            setTextColor(lightText)
            strokeColor = ColorStateList.valueOf(borderColor)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (6 * density).toInt()
            }
        }

        val clearBtn = MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = getString(R.string.settings_clear_cache)
            setTextColor(lightText)
            strokeColor = ColorStateList.valueOf(borderColor)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (6 * density).toInt()
            }
            setOnClickListener {
                webView.clearCache(true)
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                Toast.makeText(this@MainActivity, R.string.toast_cache_cleared, Toast.LENGTH_SHORT)
                    .show()
            }
        }

        actionRow.addView(reloadBtn)
        actionRow.addView(clearBtn)
        container.addView(actionRow)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_title)
            .setView(container)
            .setNeutralButton(R.string.settings_reset_default) { _, _ ->
                prefs.setMovieBaseUrl(AppPrefs.DEFAULT_MOVIE_URL)
                prefs.setDramaBaseUrl(AppPrefs.DEFAULT_DRAMA_URL)
                prefs.setAdblockEnabled(true)
                loadUrl(AppPrefs.DEFAULT_MOVIE_URL)
            }
            .setNegativeButton(R.string.settings_cancel, null)
            .setPositiveButton(R.string.settings_save) { _, _ ->
                val rawMovie = movieInput.text?.toString().orEmpty()
                val rawDrama = dramaInput.text?.toString().orEmpty()
                if (!prefs.isValidMirrorUrl(rawMovie) || !prefs.isValidMirrorUrl(rawDrama)) {
                    Toast.makeText(this, R.string.toast_invalid_url, Toast.LENGTH_SHORT).show()
                }
                val savedMovie = prefs.setMovieBaseUrl(rawMovie)
                val savedDrama = prefs.setDramaBaseUrl(rawDrama)
                prefs.setAdblockEnabled(adblockSwitch.isChecked)
                loadUrl(if (isCurrentlyOnDrama()) savedDrama else savedMovie)
            }
            .create()

        reloadBtn.setOnClickListener {
            dialog.dismiss()
            hideError()
            webView.reload()
        }

        dialog.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.setTextColor(roseColor)
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.setTextColor(Color.parseColor("#D4D4DD"))
        dialog.getButton(DialogInterface.BUTTON_NEUTRAL)?.setTextColor(Color.parseColor("#D4D4DD"))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onPause() {
        webView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        if (customView != null) {
            hideCustomView()
        }
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    private inner class Lk21WebViewClient : WebViewClient() {

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            if (request == null || !prefs.isAdblockEnabled()) return null
            if (request.isForMainFrame) return null
            return if (AdBlocker.shouldBlockSubresource(
                    request.url,
                    movieMirrorHost(),
                    dramaMirrorHost()
                )
            ) {
                AdBlocker.emptyResponse()
            } else {
                null
            }
        }

        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            if (request == null) return false

            val rewritten = AdBlocker.rewriteUnifiedUrl(
                uri = request.url,
                movieBaseUrl = prefs.getMovieBaseUrl(),
                dramaBaseUrl = prefs.getDramaBaseUrl()
            )
            if (rewritten != null) {
                hideError()
                syncBottomNavTab(rewritten)
                view?.loadUrl(rewritten)
                return true
            }

            val action = AdBlocker.classifyMainFrameNavigation(
                uri = request.url,
                movieMirrorHost = movieMirrorHost(),
                dramaMirrorHost = dramaMirrorHost(),
                adblockEnabled = prefs.isAdblockEnabled()
            )
            return when (action) {
                NavAction.ALLOW_IN_WEBVIEW -> false
                NavAction.OPEN_EXTERNAL -> {
                    openExternal(request.url)
                    true
                }
                NavAction.BLOCK_REDIRECT -> {
                    showBlockedToast()
                    true
                }
            }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            if (!url.isNullOrBlank()) {
                val rewritten = AdBlocker.rewriteUnifiedUrl(
                    uri = Uri.parse(url),
                    movieBaseUrl = prefs.getMovieBaseUrl(),
                    dramaBaseUrl = prefs.getDramaBaseUrl()
                )
                if (rewritten != null && rewritten != url) {
                    view?.stopLoading()
                    view?.loadUrl(rewritten)
                    return
                }
            }
            hideError()
            syncBottomNavTab(url)
            progressBar.visibility = View.VISIBLE
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            swipeRefresh.isRefreshing = false
            progressBar.visibility = View.GONE
            syncBottomNavTab(url)
            view?.evaluateJavascript(AdBlocker.UNIFIED_APP_CSS_JS, null)
            if (prefs.isAdblockEnabled()) {
                view?.evaluateJavascript(AdBlocker.ADBLOCK_INJECT_JS, null)
            }
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            super.onReceivedError(view, request, error)
            if (request?.isForMainFrame != true) return
            val code = error?.errorCode ?: return
            if (code == ERROR_UNSUPPORTED_SCHEME) return
            showError(error.description?.toString())
        }
    }

    private inner class Lk21WebChromeClient : WebChromeClient() {

        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            progressBar.progress = newProgress
            progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?
        ): Boolean {
            return false
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (view != null && callback != null) {
                showCustomView(view, callback)
            }
        }

        override fun onHideCustomView() {
            hideCustomView()
        }
    }
}
