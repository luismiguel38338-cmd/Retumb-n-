package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.RetumberoApp
import com.example.audio.RetumberoPlaybackService
import com.example.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Actualizador central y proveedores de Widgets para la pantalla de inicio del teléfono:
 * - Widget grande (4x2) con portada, canción, anterior/pausa/siguiente y botón RETUMBE
 * - Widget compacto (4x1) con portada y controles directos
 */
object RetumberoWidgetUpdater {

    const val ACTION_PLAY_PAUSE = "com.lmproduce.retumberord.WIDGET_PLAY_PAUSE"
    const val ACTION_PREV = "com.lmproduce.retumberord.WIDGET_PREV"
    const val ACTION_NEXT = "com.lmproduce.retumberord.WIDGET_NEXT"
    const val ACTION_TOGGLE_RETUMBE = "com.lmproduce.retumberord.WIDGET_RETUMBE"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAll(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        retumbeActive: Boolean,
    ) {
        scope.launch {
            val app = context.applicationContext as? RetumberoApp
            val coverBmp = if (track != null && app != null) {
                runCatching {
                    val bytes = app.container.mediaStoreRepository.extractArtworkBytes(track)
                    bytes?.let { decodeSmallBitmap(it, 160) }
                }.getOrNull()
            } else null

            val manager = AppWidgetManager.getInstance(context)
            val largeIds = manager.getAppWidgetIds(
                ComponentName(context, RetumberoLargeWidgetProvider::class.java)
            )
            if (largeIds.isNotEmpty()) {
                val views = buildLargeViews(context, track, isPlaying, retumbeActive, coverBmp)
                manager.updateAppWidget(largeIds, views)
            }

            val compactIds = manager.getAppWidgetIds(
                ComponentName(context, RetumberoCompactWidgetProvider::class.java)
            )
            if (compactIds.isNotEmpty()) {
                val views = buildCompactViews(context, track, isPlaying, coverBmp)
                manager.updateAppWidget(compactIds, views)
            }
        }
    }

    fun buildLargeViews(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        retumbeActive: Boolean,
        coverBitmap: Bitmap?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_retumbero_large)
        views.setTextViewText(R.id.widget_title, track?.title ?: "RETUMBERO RD")
        views.setTextViewText(R.id.widget_artist, track?.artist ?: "Música en tu teléfono")
        views.setTextViewText(
            R.id.widget_btn_retumbe,
            if (retumbeActive) "RETUMBE ON" else "RETUMBE",
        )
        views.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        if (coverBitmap != null) {
            views.setImageViewBitmap(R.id.widget_cover, coverBitmap)
        } else {
            views.setImageViewResource(R.id.widget_cover, R.drawable.img_retumbero_emblem)
        }

        views.setOnClickPendingIntent(R.id.widget_root_large, openAppPendingIntent(context))
        views.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(context, ACTION_PLAY_PAUSE, 11))
        views.setOnClickPendingIntent(R.id.widget_btn_prev, actionPendingIntent(context, ACTION_PREV, 12))
        views.setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(context, ACTION_NEXT, 13))
        views.setOnClickPendingIntent(R.id.widget_btn_retumbe, actionPendingIntent(context, ACTION_TOGGLE_RETUMBE, 14))
        return views
    }

    fun buildCompactViews(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        coverBitmap: Bitmap?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_retumbero_compact)
        views.setTextViewText(R.id.widget_title, track?.title ?: "RETUMBERO RD")
        views.setTextViewText(R.id.widget_artist, track?.artist ?: "Música en tu teléfono")
        views.setImageViewResource(
            R.id.widget_btn_play_pause,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        if (coverBitmap != null) {
            views.setImageViewBitmap(R.id.widget_cover, coverBitmap)
        } else {
            views.setImageViewResource(R.id.widget_cover, R.drawable.img_retumbero_emblem)
        }

        views.setOnClickPendingIntent(R.id.widget_root_compact, openAppPendingIntent(context))
        views.setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(context, ACTION_PLAY_PAUSE, 21))
        views.setOnClickPendingIntent(R.id.widget_btn_prev, actionPendingIntent(context, ACTION_PREV, 22))
        views.setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(context, ACTION_NEXT, 23))
        return views
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, RetumberoLargeWidgetProvider::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun decodeSmallBitmap(bytes: ByteArray, maxSizePx: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (opts.outWidth / sample > maxSizePx * 2 || opts.outHeight / sample > maxSizePx * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    fun handleActionBroadcast(context: Context, action: String) {
        val app = context.applicationContext as? RetumberoApp ?: return
        runCatching {
            context.startService(Intent(context, RetumberoPlaybackService::class.java))
        }
        val controller = app.container.playbackController
        controller.connect()

        when (action) {
            ACTION_PLAY_PAUSE -> controller.togglePlayPause()
            ACTION_PREV -> controller.previous()
            ACTION_NEXT -> controller.next()
            ACTION_TOGGLE_RETUMBE -> {
                CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
                    val prefs = app.container.preferencesRepository
                    val eq = prefs.equalizerStateFlow.first()
                    val fx = prefs.soundEffectsFlow.first()
                    val settings = prefs.settingsFlow.first()
                    val updated = fx.copy(retumbeMode = !fx.retumbeMode)
                    prefs.saveSoundEffects(updated)
                    app.container.audioEffectsManager.applyStates(eq, updated, settings)
                    val pb = controller.state.value
                    updateAll(context, pb.currentTrack, pb.isPlaying, updated.retumbeMode)
                }
            }
        }
    }
}

class RetumberoLargeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val app = context.applicationContext as? RetumberoApp
        val pb = app?.container?.playbackController?.state?.value
        RetumberoWidgetUpdater.updateAll(
            context = context,
            track = pb?.currentTrack,
            isPlaying = pb?.isPlaying == true,
            retumbeActive = false,
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val act = intent.action ?: return
        if (act.startsWith("com.lmproduce.retumberord.WIDGET_")) {
            RetumberoWidgetUpdater.handleActionBroadcast(context, act)
        }
    }
}

class RetumberoCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val app = context.applicationContext as? RetumberoApp
        val pb = app?.container?.playbackController?.state?.value
        RetumberoWidgetUpdater.updateAll(
            context = context,
            track = pb?.currentTrack,
            isPlaying = pb?.isPlaying == true,
            retumbeActive = false,
        )
    }
}
