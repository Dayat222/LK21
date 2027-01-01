package cc.lk21official.app

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Rational
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.webkit.CookieManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.util.Locale
import kotlin.math.abs

class PlayerActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private lateinit var pbBuffering: ProgressBar
    private lateinit var tvGestureHud: TextView
    private lateinit var controlsOverlay: View
    private lateinit var btnUnlockPill: LinearLayout
    private lateinit var tvTitle: TextView
    private lateinit var btnSpeed: TextView
    private lateinit var btnSubtitle: ImageButton
    private lateinit var btnPlayPause: ImageButton
    private lateinit var tvPosition: TextView
    private lateinit var tvDuration: TextView
    private lateinit var seekBar: SeekBar

    private var player: ExoPlayer? = null
    private lateinit var audioManager: AudioManager
    private val handler = Handler(Looper.getMainLooper())

    private var streamUrl: String = ""
    private var isHls: Boolean = true
    private var subtitleUrl: String = ""
    private var videoTitle: String = "LK21"
    private var pagePath: String = ""
    private var posterUrl: String = ""
    private var metaText: String = ""
    private var isDrama: Boolean = false
    private var headerMap: HashMap<String, String> = HashMap()

    private var controlsVisible = true
    private var isLocked = false
    private var isSeeking = false
    private var subtitlesEnabled = true
    private var speedIdx = 1
    private val speeds = floatArrayOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    private var resizeIdx = 0
    private val resizeModes = intArrayOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        AspectRatioFrameLayout.RESIZE_MODE_FILL
    )
    private var lastSaveMs = 0L

    private val hideControlsRunnable = Runnable { setControlsVisible(false) }
    private val hideHudRunnable = Runnable { tvGestureHud.visibility = View.GONE }
    private val hideUnlockRunnable = Runnable { btnUnlockPill.visibility = View.GONE }

    private val progressRunnable = object : Runnable {
        override fun run() {
            val p = player
            if (p != null) {
                val dur = p.duration.coerceAtLeast(0L)
                val pos = p.currentPosition.coerceAtLeast(0L)
                if (!isSeeking && dur > 0L) {
                    seekBar.progress = ((pos * 1000L) / dur).toInt().coerceIn(0, 1000)
                    tvPosition.text = WatchStore.formatDuration(pos)
                    tvDuration.text = WatchStore.formatDuration(dur)
                }
                val now = System.currentTimeMillis()
                if (dur > 0L && now - lastSaveMs >= 10_000L && pagePath.isNotBlank()) {
                    lastSaveMs = now
                    WatchStore.updateProgress(
                        this@PlayerActivity, pagePath, isDrama, videoTitle, posterUrl, metaText, pos, dur
                    )
                }
            }
            handler.postDelayed(this, 500L)
        }
    }

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val p = player ?: return
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> {
                    if (p.isPlaying) p.pause() else p.play()
                    updatePipParamsIfNeeded()
                }
                ACTION_PIP_REWIND -> {
                    p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
                }
                ACTION_PIP_FORWARD -> {
                    val dur = p.duration.coerceAtLeast(0L)
                    val target = p.currentPosition + 10_000L
                    p.seekTo(if (dur > 0L) target.coerceAtMost(dur) else target)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_player)
        enterImmersiveMode()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        readExtras()
        bindViews()
        setupControls()
        setupGestures()

        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY_PAUSE)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        ContextCompat.registerReceiver(this, pipReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        initPlayer()
        scheduleHideControls()
        handler.post(progressRunnable)
    }

    private fun readExtras() {
        streamUrl = intent.getStringExtra(EXTRA_STREAM_URL).orEmpty()
        isHls = intent.getBooleanExtra(EXTRA_IS_HLS, true)
        subtitleUrl = intent.getStringExtra(EXTRA_SUBTITLE_URL).orEmpty()
        videoTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "LK21" }
        pagePath = intent.getStringExtra(EXTRA_PAGE_PATH).orEmpty()
        posterUrl = intent.getStringExtra(EXTRA_POSTER_URL).orEmpty()
        metaText = intent.getStringExtra(EXTRA_META).orEmpty()
        isDrama = intent.getBooleanExtra(EXTRA_IS_DRAMA, false)

        val keys = intent.getStringArrayListExtra(EXTRA_HEADER_KEYS)
        val vals = intent.getStringArrayListExtra(EXTRA_HEADER_VALS)
        if (keys != null && vals != null) {
            for (i in 0 until minOf(keys.size, vals.size)) {
                headerMap[keys[i]] = vals[i]
            }
        }
    }

    private fun bindViews() {
        playerView = findViewById(R.id.exoPlayerView)
        pbBuffering = findViewById(R.id.pbPlayerBuffering)
        tvGestureHud = findViewById(R.id.tvGestureHud)
        controlsOverlay = findViewById(R.id.controlsOverlay)
        btnUnlockPill = findViewById(R.id.btnUnlockPill)
        tvTitle = findViewById(R.id.tvPlayerTitle)
        btnSpeed = findViewById(R.id.btnSpeed)
        btnSubtitle = findViewById(R.id.btnSubtitle)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        tvPosition = findViewById(R.id.tvPosition)
        tvDuration = findViewById(R.id.tvDuration)
        seekBar = findViewById(R.id.seekBar)
        tvTitle.text = videoTitle
        updateSubtitleTint()
    }

    private fun setupControls() {
        findViewById<ImageButton>(R.id.btnPlayerBack).setOnClickListener {
            saveProgressNow()
            finish()
        }

        btnPlayPause.setOnClickListener {
            val p = player ?: return@setOnClickListener
            if (p.isPlaying) p.pause() else p.play()
            scheduleHideControls()
        }

        findViewById<ImageButton>(R.id.btnRewind).setOnClickListener {
            seekRelative(-10_000L)
            scheduleHideControls()
        }

        findViewById<ImageButton>(R.id.btnForward).setOnClickListener {
            seekRelative(10_000L)
            scheduleHideControls()
        }

        btnSpeed.setOnClickListener {
            speedIdx = (speedIdx + 1) % speeds.size
            val spd = speeds[speedIdx]
            player?.setPlaybackSpeed(spd)
            btnSpeed.text = when (spd) {
                0.75f -> "0.75x"
                1.0f -> "1.0x"
                1.25f -> "1.25x"
                1.5f -> "1.5x"
                else -> "2.0x"
            }
            showHud("Kecepatan ${btnSpeed.text}")
            scheduleHideControls()
        }

        btnSubtitle.setOnClickListener {
            subtitlesEnabled = !subtitlesEnabled
            player?.let { p ->
                p.trackSelectionParameters = p.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
                    .build()
            }
            updateSubtitleTint()
            showHud(if (subtitlesEnabled) "Subtitle aktif" else "Subtitle mati")
            scheduleHideControls()
        }

        findViewById<ImageButton>(R.id.btnPip).setOnClickListener {
            enterVideoPipMode()
        }

        findViewById<ImageButton>(R.id.btnLock).setOnClickListener {
            isLocked = true
            setControlsVisible(false)
            showUnlockPill()
        }

        btnUnlockPill.setOnClickListener {
            isLocked = false
            btnUnlockPill.visibility = View.GONE
            setControlsVisible(true)
        }

        findViewById<ImageButton>(R.id.btnResize).setOnClickListener {
            resizeIdx = (resizeIdx + 1) % resizeModes.size
            playerView.resizeMode = resizeModes[resizeIdx]
            val label = when (resizeModes[resizeIdx]) {
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Penuh"
                else -> "Pas"
            }
            showHud("Layar: $label")
            scheduleHideControls()
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val dur = player?.duration?.coerceAtLeast(0L) ?: 0L
                if (dur > 0L) {
                    tvPosition.text = WatchStore.formatDuration((dur * progress) / 1000L)
                }
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {
                isSeeking = true
                handler.removeCallbacks(hideControlsRunnable)
            }

            override fun onStopTrackingTouch(sb: SeekBar?) {
                isSeeking = false
                val dur = player?.duration?.coerceAtLeast(0L) ?: 0L
                if (dur > 0L && sb != null) {
                    player?.seekTo((dur * sb.progress) / 1000L)
                }
                scheduleHideControls()
            }
        })
    }

    private fun setupGestures() {
        var draggingVertical = false
        var adjustBrightness = false
        var startY = 0f
        var startBrightness = 0.5f
        var startVolume = 0
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (isLocked) {
                    showUnlockPill()
                } else {
                    setControlsVisible(!controlsVisible)
                }
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (isLocked) return false
                val delta = if (e.x < playerView.width / 2f) -10_000L else 10_000L
                seekRelative(delta)
                return true
            }
        })

        playerView.setOnTouchListener { _, event ->
            if (isCurrentlyInPip()) return@setOnTouchListener false
            detector.onTouchEvent(event)
            if (isLocked) return@setOnTouchListener true

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    draggingVertical = false
                    startY = event.y
                    adjustBrightness = event.x < playerView.width / 2f
                    val currentLp = window.attributes.screenBrightness
                    startBrightness = if (currentLp in 0f..1f) currentLp else 0.5f
                    startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = startY - event.y
                    if (!draggingVertical && abs(dy) > 28f) {
                        draggingVertical = true
                    }
                    if (draggingVertical && playerView.height > 0) {
                        val deltaRatio = dy / (playerView.height * 0.7f)
                        if (adjustBrightness) {
                            val next = (startBrightness + deltaRatio).coerceIn(0.05f, 1f)
                            window.attributes = window.attributes.apply { screenBrightness = next }
                            showHud("Kecerahan ${(next * 100).toInt()}%")
                        } else {
                            val nextVol = (startVolume + deltaRatio * maxVol).toInt().coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                            val pct = (nextVol * 100) / maxVol
                            showHud("Volume $pct%")
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    draggingVertical = false
                }
            }
            true
        }
    }

    private fun initPlayer() {
        if (streamUrl.isBlank()) {
            Toast.makeText(this, "Stream tidak tersedia", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val requestHeaders = HashMap(headerMap)
        if (!requestHeaders.keys.any { it.equals("User-Agent", true) }) {
            requestHeaders["User-Agent"] =
                "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
        if (!requestHeaders.keys.any { it.equals("Cookie", true) }) {
            val cookie = try {
                CookieManager.getInstance().getCookie(streamUrl)
            } catch (_: Exception) {
                null
            }
            if (!cookie.isNullOrBlank()) requestHeaders["Cookie"] = cookie
        }

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(20_000)
            .setDefaultRequestProperties(requestHeaders)

        val exo = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()

        val mediaItemBuilder = MediaItem.Builder()
            .setUri(streamUrl)
            .setMimeType(if (isHls) MimeTypes.APPLICATION_M3U8 else MimeTypes.VIDEO_MP4)

        if (subtitleUrl.isNotBlank()) {
            val subMime = if (subtitleUrl.lowercase(Locale.ROOT).contains(".srt")) {
                MimeTypes.APPLICATION_SUBRIP
            } else {
                MimeTypes.TEXT_VTT
            }
            val subCfg = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
                .setMimeType(subMime)
                .setLanguage("id")
                .setLabel("Indonesia")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            mediaItemBuilder.setSubtitleConfigurations(listOf(subCfg))
        }

        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                pbBuffering.visibility =
                    if (playbackState == Player.STATE_BUFFERING && !isCurrentlyInPip()) View.VISIBLE else View.GONE
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                btnPlayPause.setImageResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
                updatePipParamsIfNeeded()
            }

            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(
                    this@PlayerActivity,
                    "Gagal memutar stream di Player Native (${error.errorCodeName})",
                    Toast.LENGTH_LONG
                ).show()
            }
        })

        exo.setMediaItem(mediaItemBuilder.build())
        val saved = if (pagePath.isNotBlank()) WatchStore.getHistoryItem(this, pagePath) else null
        if (saved != null && saved.positionMs > 5_000L &&
            (saved.durationMs <= 0L || saved.positionMs < saved.durationMs - 15_000L)
        ) {
            exo.seekTo(saved.positionMs)
            Toast.makeText(
                this,
                "Melanjutkan dari ${WatchStore.formatDuration(saved.positionMs)}",
                Toast.LENGTH_SHORT
            ).show()
        }
        exo.prepare()
        exo.playWhenReady = true
        player = exo
        playerView.player = exo
    }

    private fun seekRelative(deltaMs: Long) {
        val p = player ?: return
        val dur = p.duration.coerceAtLeast(0L)
        val target = (p.currentPosition + deltaMs).coerceAtLeast(0L)
        p.seekTo(if (dur > 0L) target.coerceAtMost(dur) else target)
        showHud(if (deltaMs < 0) "-10 dtk" else "+10 dtk")
    }

    private fun setControlsVisible(visible: Boolean) {
        controlsVisible = visible
        controlsOverlay.visibility = if (visible && !isCurrentlyInPip()) View.VISIBLE else View.GONE
        if (visible && !isCurrentlyInPip()) {
            scheduleHideControls()
        } else {
            handler.removeCallbacks(hideControlsRunnable)
        }
    }

    private fun scheduleHideControls() {
        handler.removeCallbacks(hideControlsRunnable)
        handler.postDelayed(hideControlsRunnable, 3500L)
    }

    private fun showHud(text: String) {
        tvGestureHud.text = text
        tvGestureHud.visibility = View.VISIBLE
        handler.removeCallbacks(hideHudRunnable)
        handler.postDelayed(hideHudRunnable, 1100L)
    }

    private fun showUnlockPill() {
        btnUnlockPill.visibility = View.VISIBLE
        handler.removeCallbacks(hideUnlockRunnable)
        handler.postDelayed(hideUnlockRunnable, 2600L)
    }

    private fun updateSubtitleTint() {
        val colorRes = when {
            subtitleUrl.isBlank() -> R.color.lk_text_muted
            subtitlesEnabled -> R.color.lk_accent
            else -> R.color.lk_text_secondary
        }
        btnSubtitle.imageTintList = ColorStateList.valueOf(getColor(colorRes))
    }

    private fun isCurrentlyInPip(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode

    private fun enterVideoPipMode() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            Toast.makeText(this, R.string.toast_pip_unsupported, Toast.LENGTH_SHORT).show()
            return
        }
        setControlsVisible(false)
        btnUnlockPill.visibility = View.GONE
        try {
            enterPictureInPictureMode(buildPipParams())
        } catch (_: Exception) {
            setControlsVisible(true)
            Toast.makeText(this, R.string.toast_pip_permission, Toast.LENGTH_LONG).show()
        }
    }

    private fun updatePipParamsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isCurrentlyInPip()) {
            try {
                setPictureInPictureParams(buildPipParams())
            } catch (_: Exception) {
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(): PictureInPictureParams {
        val isPlaying = player?.isPlaying == true
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val rewindIntent = PendingIntent.getBroadcast(
            this, 1, Intent(ACTION_PIP_REWIND).setPackage(packageName), flags
        )
        val playPauseIntent = PendingIntent.getBroadcast(
            this, 2, Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName), flags
        )
        val forwardIntent = PendingIntent.getBroadcast(
            this, 3, Intent(ACTION_PIP_FORWARD).setPackage(packageName), flags
        )

        val actions = listOf(
            RemoteAction(
                Icon.createWithResource(this, R.drawable.ic_rewind),
                "-10s",
                "Mundur 10 detik",
                rewindIntent
            ),
            RemoteAction(
                Icon.createWithResource(
                    this,
                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                ),
                if (isPlaying) "Jeda" else "Putar",
                if (isPlaying) "Jeda video" else "Putar video",
                playPauseIntent
            ),
            RemoteAction(
                Icon.createWithResource(this, R.drawable.ic_forward),
                "+10s",
                "Maju 10 detik",
                forwardIntent
            )
        )

        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(actions)
            .build()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (player?.isPlaying == true && !isCurrentlyInPip()) {
            enterVideoPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            controlsOverlay.visibility = View.GONE
            pbBuffering.visibility = View.GONE
            btnUnlockPill.visibility = View.GONE
        } else {
            enterImmersiveMode()
            setControlsVisible(true)
        }
    }

    private fun enterImmersiveMode() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun saveProgressNow() {
        val p = player ?: return
        val dur = p.duration.coerceAtLeast(0L)
        if (dur > 0L && pagePath.isNotBlank()) {
            WatchStore.updateProgress(
                this, pagePath, isDrama, videoTitle, posterUrl, metaText,
                p.currentPosition.coerceAtLeast(0L), dur
            )
        }
    }

    override fun onPause() {
        saveProgressNow()
        if (!isCurrentlyInPip()) {
            player?.pause()
        }
        super.onPause()
    }

    override fun onStop() {
        saveProgressNow()
        if (!isChangingConfigurations && !isCurrentlyInPip()) {
            player?.pause()
        }
        super.onStop()
    }

    override fun onDestroy() {
        saveProgressNow()
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(pipReceiver)
        } catch (_: Exception) {
        }
        playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_STREAM_URL = "extra_stream_url"
        const val EXTRA_IS_HLS = "extra_is_hls"
        const val EXTRA_SUBTITLE_URL = "extra_subtitle_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PAGE_PATH = "extra_page_path"
        const val EXTRA_POSTER_URL = "extra_poster_url"
        const val EXTRA_META = "extra_meta"
        const val EXTRA_IS_DRAMA = "extra_is_drama"
        const val EXTRA_HEADER_KEYS = "extra_header_keys"
        const val EXTRA_HEADER_VALS = "extra_header_vals"

        private const val ACTION_PIP_PLAY_PAUSE = "cc.lk21official.app.PIP_PLAY_PAUSE"
        private const val ACTION_PIP_REWIND = "cc.lk21official.app.PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "cc.lk21official.app.PIP_FORWARD"

        fun createIntent(
            context: Context,
            stream: StreamCandidate,
            subtitle: SubtitleCandidate?,
            pagePath: String,
            posterUrl: String,
            metaText: String,
            isDrama: Boolean
        ): Intent {
            val keys = ArrayList<String>(stream.headers.size)
            val vals = ArrayList<String>(stream.headers.size)
            for ((k, v) in stream.headers) {
                keys.add(k)
                vals.add(v)
            }
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_STREAM_URL, stream.url)
                putExtra(EXTRA_IS_HLS, stream.isHls)
                putExtra(EXTRA_SUBTITLE_URL, subtitle?.url.orEmpty())
                putExtra(EXTRA_TITLE, stream.title)
                putExtra(EXTRA_PAGE_PATH, pagePath)
                putExtra(EXTRA_POSTER_URL, posterUrl)
                putExtra(EXTRA_META, metaText)
                putExtra(EXTRA_IS_DRAMA, isDrama)
                putStringArrayListExtra(EXTRA_HEADER_KEYS, keys)
                putStringArrayListExtra(EXTRA_HEADER_VALS, vals)
            }
        }
    }
}
