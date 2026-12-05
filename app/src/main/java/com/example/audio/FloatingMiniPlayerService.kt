package com.example.audio

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.RetumberoApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FloatingMiniPlayerService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var artView: ImageView? = null
    private var playPauseBtn: ImageButton? = null
    private var eqBadgeView: TextView? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null
    private var lastArtTrackId: Long? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (rootView == null) {
            attachFloatingWindow()
            observePlayback()
        }
        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachFloatingWindow() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(Color.parseColor("#EE18181D"))
            setStroke(dp(1), Color.parseColor("#AAFF4D1A"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBg
            setPadding(dp(10), dp(8), dp(8), dp(8))
            elevation = dp(10).toFloat()
        }

        val cover = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(android.R.drawable.ic_media_play)
            setBackgroundColor(Color.parseColor("#2A1812"))
        }
        artView = cover
        container.addView(cover)

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(dp(140), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(10)
                marginEnd = dp(6)
            }
        }
        val titleTv = TextView(this).apply {
            text = "RETUMBERO RD"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val artistTv = TextView(this).apply {
            text = "Música local"
            setTextColor(Color.parseColor("#9C9CA8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val eqTv = TextView(this).apply {
            text = "▁▃▆▄▇▂ EQ"
            setTextColor(Color.parseColor("#FF6E38"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
        }
        titleView = titleTv
        artistView = artistTv
        eqBadgeView = eqTv
        textCol.addView(titleTv)
        textCol.addView(artistTv)
        textCol.addView(eqTv)
        container.addView(textCol)

        val app = applicationContext as? RetumberoApp
        val controller = app?.container?.playbackController

        val ppBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setBackgroundColor(Color.TRANSPARENT)
            setImageResource(android.R.drawable.ic_media_pause)
            setColorFilter(Color.parseColor("#FF4D1A"))
            contentDescription = "Reproducir o pausar"
            setOnClickListener { controller?.togglePlayPause() }
        }
        playPauseBtn = ppBtn
        container.addView(ppBtn)

        val nextBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            setBackgroundColor(Color.TRANSPARENT)
            setImageResource(android.R.drawable.ic_media_next)
            setColorFilter(Color.parseColor("#FF6E38"))
            contentDescription = "Siguiente"
            setOnClickListener { controller?.next() }
        }
        container.addView(nextBtn)

        val closeBtn = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                marginStart = dp(2)
            }
            setBackgroundColor(Color.TRANSPARENT)
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(Color.parseColor("#9C9CA8"))
            contentDescription = "Cerrar mini reproductor"
            setOnClickListener {
                scope.launch {
                    val repo = app?.container?.preferencesRepository
                    if (repo != null) {
                        val current = runCatching { repo.settingsFlow.first() }.getOrNull()
                        if (current != null) {
                            repo.saveSettings(current.copy(floatingPlayerEnabled = false))
                        }
                    }
                    stopSelf()
                }
            }
        }
        container.addView(closeBtn)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(20)
            y = dp(120)
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        rootView = container
        runCatching { wm.addView(container, params) }
    }

    private fun observePlayback() {
        val app = applicationContext as? RetumberoApp ?: return
        val container = app.container
        collectJob?.cancel()
        collectJob = scope.launch {
            container.playbackController.state.collectLatest { st ->
                val tr = st.currentTrack
                titleView?.text = tr?.title ?: "Sin canción activa"
                artistView?.text = tr?.artist ?: "Retumbero RD"
                playPauseBtn?.setImageResource(
                    if (st.isPlaying) android.R.drawable.ic_media_pause
                    else android.R.drawable.ic_media_play
                )
                eqBadgeView?.text = if (st.isPlaying) "▄▇▅█▃▆ SONANDO" else "▁▁▁▁▁▁ PAUSA"
                if (tr != null && tr.id != lastArtTrackId) {
                    lastArtTrackId = tr.id
                    val bytes = container.mediaStoreRepository.extractArtworkBytes(tr)
                    val bmp: Bitmap? = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                    if (bmp != null) {
                        artView?.setImageBitmap(bmp)
                    } else {
                        artView?.setImageResource(android.R.drawable.ic_media_play)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        collectJob?.cancel()
        rootView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        rootView = null
        scope.cancel()
        super.onDestroy()
    }
}


