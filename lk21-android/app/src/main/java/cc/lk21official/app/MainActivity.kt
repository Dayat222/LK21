package cc.lk21official.app

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.LayoutInflater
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
import android.widget.ImageButton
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
    private lateinit var tvHost: TextView
    private lateinit var btnAdblock: ImageButton
    private lateinit var errorOverlay: LinearLayout
    private lateinit var tvErrorMessage: TextView

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var lastBackPressMs: Long = 0L
    private var lastBlockedToastMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        prefs = AppPrefs(this)
        bindViews()
        applyEdgeToEdgeInsets()
        setupTopBar()
        setupWebView()
        setupBackNavigation()

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            loadUrl(prefs.getBaseUrl())
        }
        updateHostBadge(webView.url ?: prefs.getBaseUrl())
        updateAdblockIcon()
    }

    private fun bindViews() {
        mainContainer = findViewById(R.id.mainContainer)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        tvHost = findViewById(R.id.tvHost)
        btnAdblock = findViewById(R.id.btnAdblock)
        errorOverlay = findViewById(R.id.errorOverlay)
        tvErrorMessage = findViewById(R.id.tvErrorMessage)
    }

    private fun applyEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(mainContainer) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    private fun setupTopBar() {
        findViewById<ImageButton>(R.id.btnHome).setOnClickListener {
            hideError()
            loadUrl(prefs.getBaseUrl())
        }

        tvHost.setOnClickListener {
            showSettingsDialog()
        }

        btnAdblock.setOnClickListener {
            val next = !prefs.isAdblockEnabled()
            prefs.setAdblockEnabled(next)
            updateAdblockIcon()
            val msgRes = if (next) R.string.toast_adblock_on else R.string.toast_adblock_off
            Toast.makeText(this, msgRes, Toast.LENGTH_SHORT).show()
            if (next) {
                webView.evaluateJavascript(AdBlocker.COSMETIC_INJECT_JS, null)
            }
        }

        findViewById<ImageButton>(R.id.btnReload).setOnClickListener {
            hideError()
            webView.reload()
        }

        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            showSettingsDialog()
        }

        findViewById<MaterialButton>(R.id.btnRetry).setOnClickListener {
            hideError()
            val current = webView.url
            if (current.isNullOrBlank() || current == "about:blank") {
                loadUrl(prefs.getBaseUrl())
            } else {
                webView.reload()
            }
        }

        findViewById<MaterialButton>(R.id.btnChangeMirror).setOnClickListener {
            showSettingsDialog()
        }

        swipeRefresh.setColorSchemeResources(R.color.lk_primary)
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.lk_toolbar)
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
            val mirrorHost = currentMirrorHost()
            if (prefs.isAdblockEnabled() && AdBlocker.shouldBlockSubresource(uri, mirrorHost)) {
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
        updateHostBadge(url)
        webView.loadUrl(url)
    }

    private fun currentMirrorHost(): String {
        return Uri.parse(prefs.getBaseUrl()).host?.lowercase(Locale.ROOT)
            ?: "tv14.lk21official.cc"
    }

    private fun updateHostBadge(url: String?) {
        val host = url?.let { Uri.parse(it).host } ?: currentMirrorHost()
        tvHost.text = host
    }

    private fun updateAdblockIcon() {
        val iconRes = if (prefs.isAdblockEnabled()) {
            R.drawable.ic_shield_on
        } else {
            R.drawable.ic_shield_off
        }
        btnAdblock.setImageResource(iconRes)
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
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padH = (20 * resources.displayMetrics.density).toInt()
            val padV = (14 * resources.displayMetrics.density).toInt()
            setPadding(padH, padV, padH, padV / 2)
        }

        val label = TextView(this).apply {
            text = getString(R.string.settings_mirror_label)
            textSize = 13f
            setTextColor(getColor(R.color.lk_text_secondary))
        }
        container.addView(label)

        val input = EditText(this).apply {
            hint = getString(R.string.settings_mirror_hint)
            setText(prefs.getBaseUrl())
            setSingleLine(true)
            setTextColor(getColor(R.color.lk_text_primary))
            setHintTextColor(getColor(R.color.lk_accent_muted))
        }
        container.addView(input)

        val adblockSwitch = SwitchMaterial(this).apply {
            text = getString(R.string.settings_adblock_label)
            isChecked = prefs.isAdblockEnabled()
            setTextColor(getColor(R.color.lk_text_primary))
            val top = (14 * resources.displayMetrics.density).toInt()
            setPadding(0, top, 0, top / 2)
        }
        container.addView(adblockSwitch)

        val clearButton = MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = getString(R.string.settings_clear_cache)
            setOnClickListener {
                webView.clearCache(true)
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                Toast.makeText(this@MainActivity, R.string.toast_cache_cleared, Toast.LENGTH_SHORT)
                    .show()
            }
        }
        container.addView(clearButton)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_title)
            .setView(container)
            .setNeutralButton(R.string.settings_reset_default) { _, _ ->
                prefs.setBaseUrl(AppPrefs.DEFAULT_BASE_URL)
                prefs.setAdblockEnabled(adblockSwitch.isChecked)
                updateAdblockIcon()
                loadUrl(AppPrefs.DEFAULT_BASE_URL)
            }
            .setNegativeButton(R.string.settings_cancel, null)
            .setPositiveButton(R.string.settings_save) { _, _ ->
                val raw = input.text?.toString().orEmpty()
                if (!prefs.isValidMirrorUrl(raw)) {
                    Toast.makeText(this, R.string.toast_invalid_url, Toast.LENGTH_SHORT).show()
                }
                val savedUrl = prefs.setBaseUrl(raw)
                prefs.setAdblockEnabled(adblockSwitch.isChecked)
                updateAdblockIcon()
                loadUrl(savedUrl)
            }
            .show()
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
            return if (AdBlocker.shouldBlockSubresource(request.url, currentMirrorHost())) {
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
            val action = AdBlocker.classifyMainFrameNavigation(
                uri = request.url,
                currentMirrorHost = currentMirrorHost(),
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
            hideError()
            updateHostBadge(url)
            progressBar.visibility = View.VISIBLE
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            swipeRefresh.isRefreshing = false
            progressBar.visibility = View.GONE
            updateHostBadge(url)
            if (prefs.isAdblockEnabled()) {
                view?.evaluateJavascript(AdBlocker.COSMETIC_INJECT_JS, null)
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
            // Block all popup / new-tab attempts.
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
