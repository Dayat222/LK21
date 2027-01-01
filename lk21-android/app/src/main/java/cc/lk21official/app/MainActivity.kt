package cc.lk21official.app

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.Rational
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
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
    private lateinit var loadingVeil: FrameLayout
    private lateinit var errorOverlay: LinearLayout
    private lateinit var tvErrorMessage: TextView
    private lateinit var appHeader: View
    private lateinit var headerDivider: View
    private lateinit var bottomDivider: View
    private lateinit var btnBack: ImageButton
    private lateinit var brandGroup: LinearLayout
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    private lateinit var btnLibrary: ImageButton
    private lateinit var btnBrowse: ImageButton
    private lateinit var btnCast: ImageButton
    private lateinit var btnNativePlayer: MaterialButton

    private val mainHandler = Handler(Looper.getMainLooper())
    private var veilFallbackRunnable: Runnable? = null
    private var hideVeilRunnable: Runnable? = null
    private val tvCastServer = TvCastServer()

    @Volatile
    private var activeStream: StreamCandidate? = null

    @Volatile
    private var activeSubtitle: SubtitleCandidate? = null

    @Volatile
    private var currentDetailMeta: PageDetailMeta? = null

    @Volatile
    private var currentPageTitle: String = "LK21"

    @Volatile
    private var currentUrlSnapshot: String = ""

    private data class PageDetailMeta(
        val path: String,
        val isDrama: Boolean,
        val title: String,
        val posterUrl: String,
        val meta: String
    )

    @Volatile
    private var isWebPageAtTop: Boolean = true

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var pendingInstallApk: java.io.File? = null
    private var lastBackPressMs: Long = 0L
    private var lastBlockedToastMs: Long = 0L
    private var suppressNavSelection: Boolean = false

    private val installPermLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = pendingInstallApk
        if (apk != null && apk.exists() && AppUpdater.canInstallPackages(this)) {
            pendingInstallApk = null
            AppUpdater.launchInstaller(this, apk)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        prefs = AppPrefs(this)
        bindViews()
        applyEdgeToEdgeInsets()
        setupAppHeader()
        setupBottomNav()
        setupWebView()
        setupBackNavigation()

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            loadUrl(prefs.getMovieBaseUrl())
        }
        syncBottomNavTab(webView.url ?: prefs.getMovieBaseUrl())
        syncHeaderNavState(webView.url ?: prefs.getMovieBaseUrl())

        AppUpdater.cleanupOldApks(this)
        AppUpdater.checkForUpdate(this) { result ->
            if (isFinishing || isDestroyed) return@checkForUpdate
            when (result) {
                is CheckResult.Available -> {
                    applySyncedMirrors(result.mirrors, reloadIfChanged = true)
                    showUpdateSheet(result.info, result.currentVersionName)
                }
                is CheckResult.UpToDate -> {
                    applySyncedMirrors(result.mirrors, reloadIfChanged = true)
                }
                is CheckResult.Error -> Unit
            }
        }
    }

    private fun applySyncedMirrors(mirrors: RemoteMirrors?, reloadIfChanged: Boolean): Boolean {
        if (mirrors == null) return false
        val changed = prefs.applyRemoteMirrors(mirrors.movieUrl, mirrors.dramaUrl)
        if (changed) {
            Toast.makeText(this, R.string.toast_mirrors_synced, Toast.LENGTH_SHORT).show()
            if (reloadIfChanged) {
                loadUrl(if (isCurrentlyOnDrama()) prefs.getDramaBaseUrl() else prefs.getMovieBaseUrl())
            }
        }
        return changed
    }

    private fun bindViews() {
        mainContainer = findViewById(R.id.mainContainer)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        bottomNav = findViewById(R.id.bottomNav)
        loadingVeil = findViewById(R.id.loadingVeil)
        errorOverlay = findViewById(R.id.errorOverlay)
        tvErrorMessage = findViewById(R.id.tvErrorMessage)
        appHeader = findViewById(R.id.appHeader)
        headerDivider = findViewById(R.id.headerDivider)
        bottomDivider = findViewById(R.id.bottomDivider)
        btnBack = findViewById(R.id.btnBack)
        brandGroup = findViewById(R.id.brandGroup)
        etSearch = findViewById(R.id.etSearch)
        btnClearSearch = findViewById(R.id.btnClearSearch)
        btnLibrary = findViewById(R.id.btnLibrary)
        btnBrowse = findViewById(R.id.btnBrowse)
        btnCast = findViewById(R.id.btnCast)
        btnNativePlayer = findViewById(R.id.btnNativePlayer)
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

    private fun setupAppHeader() {
        btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        brandGroup.setOnClickListener {
            loadUrl(prefs.getMovieBaseUrl())
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                btnClearSearch.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch(etSearch.text?.toString().orEmpty())
                true
            } else {
                false
            }
        }

        btnClearSearch.setOnClickListener {
            etSearch.text?.clear()
            etSearch.requestFocus()
        }

        btnLibrary.setOnClickListener {
            hideKeyboard()
            showLibrarySheet()
        }

        btnBrowse.setOnClickListener {
            hideKeyboard()
            showBrowseSheet()
        }

        btnCast.setOnClickListener {
            hideKeyboard()
            showCastSheet()
        }

        btnNativePlayer.setOnClickListener {
            val stream = activeStream ?: return@setOnClickListener
            val meta = currentDetailMeta
            val fallbackPath = webView.url?.let { Uri.parse(it).encodedPath } ?: ""
            webView.onPause()
            startActivity(
                PlayerActivity.createIntent(
                    context = this,
                    stream = stream,
                    subtitle = activeSubtitle,
                    pagePath = meta?.path ?: fallbackPath,
                    posterUrl = meta?.posterUrl.orEmpty(),
                    metaText = meta?.meta.orEmpty(),
                    isDrama = meta?.isDrama ?: isCurrentlyOnDrama()
                )
            )
        }
        updateCastIconState()
    }

    private fun submitSearch(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return
        hideKeyboard()
        etSearch.clearFocus()
        val encoded = Uri.encode(query)
        loadUrl("${activeSectionBaseUrl()}search?s=$encoded")
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(etSearch.windowToken, 0)
    }

    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            if (suppressNavSelection) return@setOnItemSelectedListener true
            handleBottomNavAction(item.itemId, false)
        }
        bottomNav.setOnItemReselectedListener { item ->
            if (suppressNavSelection) return@setOnItemReselectedListener
            handleBottomNavAction(item.itemId, true)
        }

        findViewById<MaterialButton>(R.id.btnRetry).setOnClickListener {
            hideError()
            val current = webView.url
            if (current.isNullOrBlank() || current == "about:blank") {
                loadUrl(prefs.getMovieBaseUrl())
            } else {
                reloadCurrentPage()
            }
            AppUpdater.checkForUpdate(this) { result ->
                if (isFinishing || isDestroyed) return@checkForUpdate
                when (result) {
                    is CheckResult.Available -> {
                        applySyncedMirrors(result.mirrors, reloadIfChanged = true)
                    }
                    is CheckResult.UpToDate -> {
                        applySyncedMirrors(result.mirrors, reloadIfChanged = true)
                    }
                    is CheckResult.Error -> Unit
                }
            }
        }

        swipeRefresh.setColorSchemeResources(R.color.lk_accent)
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.lk_bg_card)
        swipeRefresh.setDistanceToTriggerSync((110 * resources.displayMetrics.density).toInt())
        swipeRefresh.setOnChildScrollUpCallback { _, _ ->
            customView != null ||
                webView.scrollY > 0 ||
                webView.canScrollVertically(-1) ||
                !isWebPageAtTop
        }
        swipeRefresh.setOnRefreshListener {
            reloadCurrentPage()
        }
    }

    private fun normalizeComparableUrl(url: String?): String =
        url?.trim()?.trimEnd('/')?.lowercase(Locale.ROOT).orEmpty()

    private fun handleBottomNavAction(itemId: Int, isReselected: Boolean): Boolean {
        hideKeyboard()
        val targetUrl = when (itemId) {
            R.id.nav_home -> prefs.getMovieBaseUrl()
            R.id.nav_movie -> "${prefs.getMovieBaseUrl()}latest"
            R.id.nav_drama -> prefs.getDramaBaseUrl()
            R.id.nav_popular -> "${activeSectionBaseUrl()}populer"
            R.id.nav_settings -> {
                showSettingsSheet()
                return false
            }
            else -> return false
        }
        if (isReselected && normalizeComparableUrl(webView.url) == normalizeComparableUrl(targetUrl)) {
            webView.evaluateJavascript("window.scrollTo({top: 0, behavior: 'smooth'});", null)
        } else {
            loadUrl(targetUrl)
        }
        return true
    }

    private fun reloadCurrentPage() {
        hideError()
        swipeRefresh.isRefreshing = false
        showLoadingVeil()
        webView.reload()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.setBackgroundColor(Color.parseColor("#141415"))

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
        }

        webView.webViewClient = Lk21WebViewClient()
        webView.webChromeClient = Lk21WebChromeClient()
        webView.addJavascriptInterface(ScrollBridge(), "Lk21Scroll")
        webView.addJavascriptInterface(PlayerBridge(), "Lk21Player")
        webView.addJavascriptInterface(LibraryBridge(), "Lk21Library")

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
                if (etSearch.hasFocus()) {
                    etSearch.clearFocus()
                    hideKeyboard()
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
        currentUrlSnapshot = url
        hideError()
        showLoadingVeil()
        syncBottomNavTab(url)
        syncHeaderNavState(url)
        webView.loadUrl(url)
    }

    private fun showLoadingVeil() {
        veilFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        hideVeilRunnable?.let { mainHandler.removeCallbacks(it) }
        hideVeilRunnable = null
        loadingVeil.animate().cancel()
        loadingVeil.alpha = 1f
        loadingVeil.visibility = View.VISIBLE
        val fallback = Runnable {
            webView.evaluateJavascript(CinemaTheme.UNSLOP_THEME_JS, null)
            hideLoadingVeil()
        }
        veilFallbackRunnable = fallback
        mainHandler.postDelayed(fallback, 4500L)
    }

    private fun scheduleHideLoadingVeil(delayMs: Long = 120L) {
        hideVeilRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            hideVeilRunnable = null
            hideLoadingVeil()
        }
        hideVeilRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun hideLoadingVeil() {
        veilFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        veilFallbackRunnable = null
        hideVeilRunnable?.let { mainHandler.removeCallbacks(it) }
        hideVeilRunnable = null
        if (loadingVeil.visibility == View.VISIBLE) {
            loadingVeil.animate().cancel()
            loadingVeil.animate()
                .alpha(0f)
                .setDuration(150L)
                .withEndAction {
                    loadingVeil.visibility = View.GONE
                    loadingVeil.alpha = 1f
                }
                .start()
        }
    }

    private fun isSameDocumentAnchor(currentUrl: String?, nextUrl: String): Boolean {
        if (currentUrl.isNullOrBlank()) return false
        val a = Uri.parse(currentUrl)
        val b = Uri.parse(nextUrl)
        return a.scheme == b.scheme &&
            a.host == b.host &&
            a.encodedPath == b.encodedPath &&
            a.encodedQuery == b.encodedQuery &&
            !b.encodedFragment.isNullOrEmpty()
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

    private fun activeSectionBaseUrl(): String {
        return if (isCurrentlyOnDrama()) prefs.getDramaBaseUrl() else prefs.getMovieBaseUrl()
    }

    private fun isTopLevelDestination(url: String?): Boolean {
        if (url.isNullOrBlank()) return true
        val uri = Uri.parse(url)
        if (!uri.encodedQuery.isNullOrEmpty()) return false
        val path = (uri.encodedPath ?: "").trimEnd('/').lowercase(Locale.ROOT)
        return path.isEmpty() || path == "/latest" || path == "/populer"
    }

    private fun syncHeaderNavState(url: String? = webView.url) {
        val showBack = webView.canGoBack() && !isTopLevelDestination(url)
        btnBack.visibility = if (showBack) View.VISIBLE else View.GONE
        brandGroup.visibility = if (showBack) View.GONE else View.VISIBLE
    }

    private fun syncBottomNavTab(url: String?) {
        if (url.isNullOrBlank()) return
        val uri = Uri.parse(url)
        val path = (uri.encodedPath ?: "").lowercase(Locale.ROOT)
        val targetId = when {
            path.startsWith("/populer") -> R.id.nav_popular
            AdBlocker.isDramaHost(uri.host, dramaMirrorHost()) -> R.id.nav_drama
            path.startsWith("/latest") -> R.id.nav_movie
            else -> R.id.nav_home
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
        hideLoadingVeil()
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

    private fun injectThemeAndAdblock(view: WebView?) {
        if (view == null) return
        view.evaluateJavascript(CinemaTheme.UNSLOP_THEME_JS, null)
        if (prefs.isAdblockEnabled()) {
            view.evaluateJavascript(AdBlocker.ADBLOCK_INJECT_JS, null)
        }
    }

    private fun updateCastIconState() {
        val colorRes = when {
            tvCastServer.isRunning() -> R.color.lk_positive
            activeStream != null -> R.color.lk_accent
            else -> R.color.lk_text_secondary
        }
        btnCast.imageTintList = ColorStateList.valueOf(getColor(colorRes))
    }

    private fun openSystemCastSettings() {
        val castIntent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(castIntent)
            return
        } catch (_: Exception) {
        }
        val displayIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(displayIntent)
        } catch (_: Exception) {
            Toast.makeText(this, R.string.cast_toast_no_settings, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openStreamInExternalPlayer(stream: StreamCandidate) {
        val mime = if (stream.isHls) "application/x-mpegURL" else "video/*"
        val headerList = ArrayList<String>()
        for ((k, v) in stream.headers) {
            headerList.add(k)
            headerList.add(v)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(stream.url), mime)
            putExtra("title", stream.title)
            if (headerList.isNotEmpty()) {
                putExtra("headers", headerList.toTypedArray())
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(Intent.createChooser(intent, getString(R.string.cast_external_action)))
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak ada aplikasi Cast atau pemutar video", Toast.LENGTH_SHORT)
                .show()
        }
    }

    private fun showCastSheet() {
        val sheet = BottomSheetDialog(this, R.style.Theme_LK21_BottomSheet)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_cast, null)

        val btnCastScreen = view.findViewById<MaterialButton>(R.id.btnCastScreen)
        val tvStreamStatus = view.findViewById<TextView>(R.id.tvStreamStatus)
        val swTvServer = view.findViewById<SwitchMaterial>(R.id.swTvServer)
        val tvServerPanel = view.findViewById<LinearLayout>(R.id.tvServerPanel)
        val tvServerUrl = view.findViewById<TextView>(R.id.tvServerUrl)
        val ivTvQr = view.findViewById<ImageView>(R.id.ivTvQr)
        val btnCopyTvUrl = view.findViewById<MaterialButton>(R.id.btnCopyTvUrl)
        val btnRemoteBack = view.findViewById<ImageButton>(R.id.btnRemoteBack)
        val btnRemotePlayPause = view.findViewById<ImageButton>(R.id.btnRemotePlayPause)
        val btnRemoteForward = view.findViewById<ImageButton>(R.id.btnRemoteForward)
        val btnRemoteMute = view.findViewById<ImageButton>(R.id.btnRemoteMute)
        val btnCastExternal = view.findViewById<MaterialButton>(R.id.btnCastExternal)

        val stream = activeStream
        if (stream != null) {
            val baseLabel = getString(
                if (stream.isHls) R.string.cast_stream_ready_hls else R.string.cast_stream_ready_mp4
            )
            val subSuffix = if (activeSubtitle != null) getString(R.string.cast_sub_badge) else ""
            tvStreamStatus.text = "$baseLabel$subSuffix · ${stream.title}"
            tvStreamStatus.setTextColor(getColor(R.color.lk_positive))
        } else {
            tvStreamStatus.text = getString(R.string.cast_stream_waiting)
            tvStreamStatus.setTextColor(getColor(R.color.lk_text_muted))
        }

        val positive = getColor(R.color.lk_positive)
        swTvServer.thumbTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(positive, Color.parseColor("#A1A1A6"))
        )
        swTvServer.trackTintList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#524CC38A"), Color.parseColor("#2E2E35"))
        )

        fun renderServerBox() {
            val ip = TvCastServer.getLocalIpAddress()
            if (tvCastServer.isRunning() && ip != null) {
                val url = "http://$ip:${tvCastServer.port}"
                tvServerUrl.text = url
                val qrSize = (164 * resources.displayMetrics.density).toInt()
                ivTvQr.setImageBitmap(TvCastServer.generateQrBitmap(url, qrSize))
                tvServerPanel.visibility = View.VISIBLE
            } else {
                tvServerPanel.visibility = View.GONE
            }
        }

        swTvServer.isChecked = tvCastServer.isRunning()
        renderServerBox()

        swTvServer.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                val ip = TvCastServer.getLocalIpAddress()
                if (ip == null) {
                    swTvServer.isChecked = false
                    Toast.makeText(this, R.string.cast_toast_no_wifi, Toast.LENGTH_SHORT).show()
                    return@setOnCheckedChangeListener
                }
                tvCastServer.currentStream = activeStream
                tvCastServer.currentSubtitle = activeSubtitle
                if (!tvCastServer.start()) {
                    swTvServer.isChecked = false
                    Toast.makeText(this, "Gagal menjalankan server TV", Toast.LENGTH_SHORT).show()
                    return@setOnCheckedChangeListener
                }
            } else {
                tvCastServer.stop()
            }
            renderServerBox()
            updateCastIconState()
        }

        btnRemoteBack.setOnClickListener { tvCastServer.sendRemoteCommand("rewind") }
        btnRemotePlayPause.setOnClickListener { tvCastServer.sendRemoteCommand("toggle_play") }
        btnRemoteForward.setOnClickListener { tvCastServer.sendRemoteCommand("forward") }
        btnRemoteMute.setOnClickListener { tvCastServer.sendRemoteCommand("toggle_mute") }

        btnCopyTvUrl.setOnClickListener {
            val urlText = tvServerUrl.text?.toString().orEmpty()
            if (urlText.isNotEmpty()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("LK21 TV URL", urlText))
                Toast.makeText(this, R.string.cast_toast_copied, Toast.LENGTH_SHORT).show()
            }
        }

        btnCastScreen.setOnClickListener {
            sheet.dismiss()
            openSystemCastSettings()
        }

        btnCastExternal.setOnClickListener {
            val current = activeStream
            if (current == null) {
                Toast.makeText(this, R.string.cast_toast_no_stream, Toast.LENGTH_SHORT).show()
            } else {
                sheet.dismiss()
                openStreamInExternalPlayer(current)
            }
        }

        sheet.setContentView(view)
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true
        sheet.show()
    }

    private fun showLibrarySheet() {
        val sheet = BottomSheetDialog(this, R.style.Theme_LK21_BottomSheet)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_library, null)

        val btnTabHistory = view.findViewById<MaterialButton>(R.id.btnTabHistory)
        val btnTabWatchlist = view.findViewById<MaterialButton>(R.id.btnTabWatchlist)
        val btnClear = view.findViewById<TextView>(R.id.btnLibraryClear)
        val listContainer = view.findViewById<LinearLayout>(R.id.libraryListContainer)
        val tvEmpty = view.findViewById<TextView>(R.id.tvLibraryEmpty)

        var showingHistory = true

        fun styleTabs() {
            val accentBg = Color.parseColor("#24E11D48")
            val accentStroke = getColor(R.color.lk_accent)
            val quietBg = getColor(R.color.lk_bg_raised)
            val quietStroke = getColor(R.color.lk_hairline)
            val primaryText = getColor(R.color.lk_text_primary)
            val secondaryText = getColor(R.color.lk_text_secondary)

            btnTabHistory.backgroundTintList = ColorStateList.valueOf(if (showingHistory) accentBg else quietBg)
            btnTabHistory.strokeColor = ColorStateList.valueOf(if (showingHistory) accentStroke else quietStroke)
            btnTabHistory.setTextColor(if (showingHistory) primaryText else secondaryText)

            btnTabWatchlist.backgroundTintList = ColorStateList.valueOf(if (!showingHistory) accentBg else quietBg)
            btnTabWatchlist.strokeColor = ColorStateList.valueOf(if (!showingHistory) accentStroke else quietStroke)
            btnTabWatchlist.setTextColor(if (!showingHistory) primaryText else secondaryText)

            btnClear.visibility = if (showingHistory) View.VISIBLE else View.GONE
        }

        fun renderList() {
            styleTabs()
            listContainer.removeAllViews()
            val items = if (showingHistory) {
                WatchStore.getHistory(this)
            } else {
                WatchStore.getWatchlist(this)
            }
            if (items.isEmpty()) {
                tvEmpty.text = getString(
                    if (showingHistory) R.string.library_empty_history else R.string.library_empty_watchlist
                )
                tvEmpty.visibility = View.VISIBLE
                return
            }
            tvEmpty.visibility = View.GONE
            val inflater = LayoutInflater.from(this)
            for (item in items) {
                val row = inflater.inflate(R.layout.item_library_media, listContainer, false)
                val ivPoster = row.findViewById<ImageView>(R.id.ivPoster)
                val tvTitle = row.findViewById<TextView>(R.id.tvItemTitle)
                val tvMeta = row.findViewById<TextView>(R.id.tvItemMeta)
                val pb = row.findViewById<ProgressBar>(R.id.pbItemProgress)
                val btnRemove = row.findViewById<ImageButton>(R.id.btnRemoveItem)

                tvTitle.text = item.title
                val sectionTag = if (item.isDrama) "Drama" else "Movie"
                val progressText = if (item.durationMs > 0L && item.positionMs > 5_000L) {
                    "${WatchStore.formatDuration(item.positionMs)} / ${WatchStore.formatDuration(item.durationMs)}"
                } else {
                    ""
                }
                tvMeta.text = listOf(sectionTag, item.meta, progressText)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")

                if (item.durationMs > 0L && item.positionMs > 0L) {
                    pb.visibility = View.VISIBLE
                    pb.progress = ((item.positionMs * 100L) / item.durationMs).toInt().coerceIn(0, 100)
                } else {
                    pb.visibility = View.GONE
                }

                WatchStore.PosterLoader.load(item.posterUrl, ivPoster)

                row.setOnClickListener {
                    val base = if (item.isDrama) prefs.getDramaBaseUrl() else prefs.getMovieBaseUrl()
                    val fullUrl = base.trimEnd('/') + WatchStore.normalizePath(item.path)
                    sheet.dismiss()
                    loadUrl(fullUrl)
                }
                btnRemove.setOnClickListener {
                    if (showingHistory) {
                        WatchStore.removeHistory(this, item.path)
                    } else {
                        WatchStore.removeWatchlist(this, item.path)
                    }
                    renderList()
                }
                listContainer.addView(row)
            }
        }

        btnTabHistory.setOnClickListener {
            showingHistory = true
            renderList()
        }
        btnTabWatchlist.setOnClickListener {
            showingHistory = false
            renderList()
        }
        btnClear.setOnClickListener {
            WatchStore.clearHistory(this)
            renderList()
        }

        renderList()
        sheet.setContentView(view)
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true
        sheet.show()
    }

    private fun showBrowseSheet() {
        val sheet = BottomSheetDialog(this, R.style.Theme_LK21_BottomSheet)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_browse, null)
        val base = activeSectionBaseUrl()

        val categories = listOf(
            "Terbaru" to "latest",
            "Top rating" to "rating",
            "Rekomendasi" to "rekomendasi-film-pintar",
            "Terpopuler" to "populer"
        )
        val genres = listOf(
            "Action" to "genre/action",
            "Drama" to "genre/drama",
            "Comedy" to "genre/comedy",
            "Horror" to "genre/horror",
            "Sci-Fi" to "genre/sci-fi",
            "Romance" to "genre/romance",
            "Thriller" to "genre/thriller",
            "Animation" to "genre/animation",
            "Mystery" to "genre/mystery",
            "Fantasy" to "genre/fantasy"
        )
        val countries = listOf(
            "Korea" to "country/south-korea",
            "Jepang" to "country/japan",
            "Cina" to "country/china",
            "Barat" to "country/usa",
            "India" to "country/india",
            "Thailand" to "country/thailand"
        )
        val years = listOf(
            "2026" to "year/2026",
            "2025" to "year/2025",
            "2024" to "year/2024",
            "2023" to "year/2023"
        )

        populateChipGroup(view.findViewById(R.id.chipGroupCategory), categories) { path ->
            sheet.dismiss()
            loadUrl("$base$path")
        }
        populateChipGroup(view.findViewById(R.id.chipGroupGenre), genres) { path ->
            sheet.dismiss()
            loadUrl("$base$path")
        }
        populateChipGroup(view.findViewById(R.id.chipGroupCountry), countries) { path ->
            sheet.dismiss()
            loadUrl("$base$path")
        }
        populateChipGroup(view.findViewById(R.id.chipGroupYear), years) { path ->
            sheet.dismiss()
            loadUrl("$base$path")
        }

        sheet.setContentView(view)
        sheet.show()
    }

    private fun populateChipGroup(
        group: ChipGroup,
        items: List<Pair<String, String>>,
        onSelect: (String) -> Unit
    ) {
        val bg = getColor(R.color.lk_bg_raised)
        val stroke = getColor(R.color.lk_hairline)
        val textCol = getColor(R.color.lk_text_primary)
        val density = resources.displayMetrics.density

        for ((label, path) in items) {
            val chip = Chip(this).apply {
                text = label
                isCheckable = false
                setChipBackgroundColorResource(R.color.lk_bg_raised)
                setChipStrokeColorResource(R.color.lk_hairline)
                chipStrokeWidth = 1f * density
                chipCornerRadius = 8f * density
                chipMinHeight = 36f * density
                setEnsureMinTouchTargetSize(false)
                setTextColor(textCol)
                textSize = 13f
                setOnClickListener { onSelect(path) }
            }
            chip.chipBackgroundColor = android.content.res.ColorStateList.valueOf(bg)
            chip.chipStrokeColor = android.content.res.ColorStateList.valueOf(stroke)
            group.addView(chip)
        }
    }

    private fun showSettingsSheet() {
        val sheet = BottomSheetDialog(this, R.style.Theme_LK21_BottomSheet)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_settings, null)

        val tvAppVersion = view.findViewById<TextView>(R.id.tvAppVersion)
        val btnCheckUpdate = view.findViewById<MaterialButton>(R.id.btnSheetCheckUpdate)
        val adblockSwitch = view.findViewById<SwitchMaterial>(R.id.swAdblock)
        val btnReload = view.findViewById<MaterialButton>(R.id.btnSheetReload)
        val btnClear = view.findViewById<MaterialButton>(R.id.btnSheetClearCache)

        adblockSwitch.isChecked = prefs.isAdblockEnabled()
        adblockSwitch.setOnCheckedChangeListener { _, isChecked ->
            prefs.setAdblockEnabled(isChecked)
        }

        val (curCode, curName) = AppUpdater.getInstalledVersion(this)
        tvAppVersion.text = "v$curName ($curCode)"

        btnCheckUpdate.setOnClickListener {
            btnCheckUpdate.isEnabled = false
            btnCheckUpdate.text = getString(R.string.settings_checking_update)
            AppUpdater.checkForUpdate(this) { result ->
                btnCheckUpdate.isEnabled = true
                btnCheckUpdate.text = getString(R.string.settings_check_update)
                when (result) {
                    is CheckResult.Available -> {
                        applySyncedMirrors(result.mirrors, reloadIfChanged = true)
                        sheet.dismiss()
                        showUpdateSheet(result.info, result.currentVersionName)
                    }
                    is CheckResult.UpToDate -> {
                        applySyncedMirrors(result.mirrors, reloadIfChanged = true)
                        Toast.makeText(
                            this,
                            "${getString(R.string.update_up_to_date)} (v${result.currentVersionName})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is CheckResult.Error -> {
                        Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        val rose = getColor(R.color.lk_accent)
        adblockSwitch.thumbTintList = android.content.res.ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(rose, Color.parseColor("#A1A1A6"))
        )
        adblockSwitch.trackTintList = android.content.res.ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#52E11D48"), Color.parseColor("#2E2E35"))
        )

        btnReload.setOnClickListener {
            sheet.dismiss()
            reloadCurrentPage()
        }

        btnClear.setOnClickListener {
            webView.clearCache(true)
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            Toast.makeText(this, R.string.toast_cache_cleared, Toast.LENGTH_SHORT).show()
        }

        sheet.setContentView(view)
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheet.behavior.skipCollapsed = true
        sheet.show()
    }

    private fun showUpdateSheet(info: UpdateInfo, currentVersionName: String) {
        val sheet = BottomSheetDialog(this, R.style.Theme_LK21_BottomSheet)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_update, null)

        val tvMeta = view.findViewById<TextView>(R.id.tvUpdateMeta)
        val tvNotes = view.findViewById<TextView>(R.id.tvUpdateNotes)
        val progressBox = view.findViewById<LinearLayout>(R.id.updateProgressBox)
        val pb = view.findViewById<ProgressBar>(R.id.pbUpdateDownload)
        val tvProgress = view.findViewById<TextView>(R.id.tvUpdateProgress)
        val btnLater = view.findViewById<MaterialButton>(R.id.btnUpdateLater)
        val btnInstall = view.findViewById<MaterialButton>(R.id.btnUpdateInstall)

        val sizeLabel = if (info.sizeBytes > 0) " · ${AppUpdater.formatMb(info.sizeBytes)}" else ""
        tvMeta.text = "v$currentVersionName → v${info.versionName}$sizeLabel"
        tvNotes.text = info.notes.ifBlank { "Pembaruan aplikasi LK21" }

        btnLater.setOnClickListener { sheet.dismiss() }

        btnInstall.setOnClickListener {
            btnInstall.isEnabled = false
            btnLater.isEnabled = false
            sheet.setCancelable(false)
            progressBox.visibility = View.VISIBLE
            pb.isIndeterminate = true
            tvProgress.text = getString(R.string.update_downloading)

            AppUpdater.downloadApk(
                context = this,
                info = info,
                onProgress = { pct, downloaded, total ->
                    if (pct >= 0) {
                        pb.isIndeterminate = false
                        pb.progress = pct
                        tvProgress.text = if (total > 0) {
                            "${AppUpdater.formatMb(downloaded)} / ${AppUpdater.formatMb(total)} · $pct%"
                        } else {
                            "$pct%"
                        }
                    }
                    if (pct >= 100) {
                        tvProgress.text = getString(R.string.update_verifying)
                    }
                },
                onComplete = { res ->
                    sheet.setCancelable(true)
                    res.onSuccess { apkFile ->
                        if (AppUpdater.canInstallPackages(this)) {
                            sheet.dismiss()
                            AppUpdater.launchInstaller(this, apkFile)
                        } else {
                            pendingInstallApk = apkFile
                            sheet.dismiss()
                            Toast.makeText(this, R.string.update_grant_install, Toast.LENGTH_LONG)
                                .show()
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                val permIntent = Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:$packageName")
                                )
                                installPermLauncher.launch(permIntent)
                            }
                        }
                    }.onFailure { err ->
                        btnInstall.isEnabled = true
                        btnLater.isEnabled = true
                        progressBox.visibility = View.GONE
                        Toast.makeText(
                            this,
                            err.message ?: "Gagal mengunduh pembaruan",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }

        sheet.setContentView(view)
        sheet.show()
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
        if (!isCurrentlyInPip()) {
            webView.onPause()
        }
        super.onPause()
    }

    override fun onStop() {
        if (!isChangingConfigurations && !isCurrentlyInPip()) {
            webView.onPause()
        }
        super.onStop()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (customView != null) {
            enterVideoPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        applyPipUiState(isInPictureInPictureMode)
    }

    private fun isCurrentlyInPip(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode

    private fun applyPipUiState(inPip: Boolean) {
        val chromeVisibility = if (inPip) View.GONE else View.VISIBLE
        appHeader.visibility = chromeVisibility
        headerDivider.visibility = chromeVisibility
        bottomDivider.visibility = chromeVisibility
        bottomNav.visibility = chromeVisibility
        if (inPip) {
            progressBar.visibility = View.GONE
            if (customView == null) {
                webView.evaluateJavascript("document.documentElement.classList.add('lk21-pip-mode');", null)
            }
        } else {
            webView.evaluateJavascript("document.documentElement.classList.remove('lk21-pip-mode');", null)
        }
    }

    private fun enterVideoPipMode() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            Toast.makeText(this, R.string.toast_pip_unsupported, Toast.LENGTH_SHORT).show()
            return
        }
        hideKeyboard()
        applyPipUiState(true)
        try {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        } catch (_: Exception) {
            applyPipUiState(false)
            Toast.makeText(this, R.string.toast_pip_permission, Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        tvCastServer.stop()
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
            if (request == null) return null
            if (!request.isForMainFrame) {
                if (prefs.isAdblockEnabled() &&
                    AdBlocker.shouldBlockSubresource(
                        request.url,
                        movieMirrorHost(),
                        dramaMirrorHost()
                    )
                ) {
                    return AdBlocker.emptyResponse()
                }
                if (prefs.isAdblockEnabled()) {
                    AdBlocker.interceptPlaycdnCss(
                        request.url,
                        request.requestHeaders ?: emptyMap()
                    )?.let { return it }
                }
                val candidate = TvCastServer.detectStream(
                    request.url,
                    request.requestHeaders ?: emptyMap(),
                    currentPageTitle
                )
                if (candidate != null && candidate.url != activeStream?.url) {
                    activeStream = candidate
                    tvCastServer.currentStream = candidate
                    runOnUiThread {
                        updateCastIconState()
                        if (!isTopLevelDestination(webView.url)) {
                            btnNativePlayer.visibility = View.VISIBLE
                        }
                    }
                }
                val subCandidate = TvCastServer.detectSubtitle(
                    request.url,
                    request.requestHeaders ?: emptyMap()
                )
                if (subCandidate != null && subCandidate.url != activeSubtitle?.url) {
                    activeSubtitle = subCandidate
                    tvCastServer.currentSubtitle = subCandidate
                }
            }
            return null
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
                showLoadingVeil()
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
                NavAction.ALLOW_IN_WEBVIEW -> {
                    if (!isSameDocumentAnchor(view?.url, request.url.toString())) {
                        showLoadingVeil()
                    }
                    false
                }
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
            isWebPageAtTop = true
            if (!url.isNullOrBlank()) {
                currentUrlSnapshot = url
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
            if (!url.isNullOrBlank() && !isSameDocumentAnchor(view?.url, url)) {
                activeStream = null
                activeSubtitle = null
                currentDetailMeta = null
                tvCastServer.currentStream = null
                tvCastServer.currentSubtitle = null
                btnNativePlayer.visibility = View.GONE
                updateCastIconState()
                showLoadingVeil()
            }
            syncBottomNavTab(url)
            syncHeaderNavState(url)
            progressBar.visibility = View.VISIBLE
        }

        override fun onPageCommitVisible(view: WebView?, url: String?) {
            super.onPageCommitVisible(view, url)
            injectThemeAndAdblock(view)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            swipeRefresh.isRefreshing = false
            progressBar.visibility = View.GONE
            if (!url.isNullOrBlank()) currentUrlSnapshot = url
            view?.title?.takeIf { it.isNotBlank() }?.let { currentPageTitle = it }
            syncBottomNavTab(url)
            syncHeaderNavState(url)
            if (view != null) {
                view.evaluateJavascript(CinemaTheme.UNSLOP_THEME_JS) {
                    if (prefs.isAdblockEnabled()) {
                        view.evaluateJavascript(AdBlocker.ADBLOCK_INJECT_JS, null)
                    }
                    scheduleHideLoadingVeil(120L)
                }
            } else {
                hideLoadingVeil()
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

        override fun onReceivedTitle(view: WebView?, title: String?) {
            super.onReceivedTitle(view, title)
            if (!title.isNullOrBlank()) {
                currentPageTitle = title
            }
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

    private inner class ScrollBridge {
        @JavascriptInterface
        fun setAtTop(atTop: Boolean) {
            isWebPageAtTop = atTop
        }
    }

    private inner class PlayerBridge {
        @JavascriptInterface
        fun enterPip() {
            runOnUiThread { enterVideoPipMode() }
        }
    }

    private inner class LibraryBridge {
        private fun isDramaFromSnapshot(): Boolean {
            val host = currentUrlSnapshot.takeIf { it.isNotBlank() }?.let { Uri.parse(it).host }
                ?: return false
            return AdBlocker.isDramaHost(host, dramaMirrorHost())
        }

        @JavascriptInterface
        fun onDetailPage(path: String, title: String, posterUrl: String, meta: String) {
            val isDrama = isDramaFromSnapshot()
            val normPath = WatchStore.normalizePath(path)
            if (normPath.isEmpty() || normPath == "/") return
            currentDetailMeta = PageDetailMeta(normPath, isDrama, title, posterUrl, meta)
            WatchStore.recordHistory(this@MainActivity, normPath, isDrama, title, posterUrl, meta)
        }

        @JavascriptInterface
        fun isSaved(path: String): Boolean {
            return WatchStore.isInWatchlist(this@MainActivity, path)
        }

        @JavascriptInterface
        fun toggleSave(path: String, title: String, posterUrl: String, meta: String): Boolean {
            val isDrama = isDramaFromSnapshot()
            val nowSaved = WatchStore.toggleWatchlist(
                this@MainActivity, path, isDrama, title, posterUrl, meta
            )
            runOnUiThread {
                Toast.makeText(
                    this@MainActivity,
                    if (nowSaved) R.string.toast_saved_watchlist else R.string.toast_removed_watchlist,
                    Toast.LENGTH_SHORT
                ).show()
            }
            return nowSaved
        }
    }
}
