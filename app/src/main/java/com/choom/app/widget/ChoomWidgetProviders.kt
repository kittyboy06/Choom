package com.choom.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.choom.app.MainActivity
import com.choom.app.R
import com.choom.app.core.database.dao.TrackDao
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.datastore.AppPreferencesState
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.playback.PlaybackController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

object ChoomWidgetActions {
    const val ACTION_PLAY_PAUSE = "com.choom.app.widget.ACTION_PLAY_PAUSE"
    const val ACTION_NEXT = "com.choom.app.widget.ACTION_NEXT"
    const val ACTION_PREVIOUS = "com.choom.app.widget.ACTION_PREVIOUS"
}

@AndroidEntryPoint
class ChoomCompactWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var playbackController: PlaybackController

    @Inject
    lateinit var appPreferences: AppPreferences

    @Inject
    lateinit var trackDao: TrackDao

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = runBlocking {
            runCatching { appPreferences.state.first() }.getOrDefault(AppPreferencesState())
        }
        val state = playbackController.state.value
        val track = runBlocking {
            state.currentTrackId.takeIf { it.isNotEmpty() }?.let { runCatching { trackDao.getTrackById(it) }.getOrNull() }
        }
        val views = ChoomWidgetUpdater.buildWidgetViews(
            context = context,
            layoutResId = R.layout.choom_widget_compact,
            receiverClass = ChoomCompactWidgetProvider::class.java,
            themeId = prefs.themeId,
            title = track?.title ?: "CHOOM",
            artist = track?.artist ?: if (state.currentTrackId.isEmpty()) "Tap to open library" else state.outputRouteLabel,
            isPlaying = state.isPlaying
        )
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ChoomWidgetActions.ACTION_PLAY_PAUSE -> playbackController.togglePlayPause()
            ChoomWidgetActions.ACTION_NEXT -> playbackController.skipNext()
            ChoomWidgetActions.ACTION_PREVIOUS -> playbackController.skipPrevious()
        }
    }
}

@AndroidEntryPoint
class ChoomExpandedWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var playbackController: PlaybackController

    @Inject
    lateinit var appPreferences: AppPreferences

    @Inject
    lateinit var trackDao: TrackDao

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = runBlocking {
            runCatching { appPreferences.state.first() }.getOrDefault(AppPreferencesState())
        }
        val state = playbackController.state.value
        val track = runBlocking {
            state.currentTrackId.takeIf { it.isNotEmpty() }?.let { runCatching { trackDao.getTrackById(it) }.getOrNull() }
        }
        val views = ChoomWidgetUpdater.buildWidgetViews(
            context = context,
            layoutResId = R.layout.choom_widget_expanded,
            receiverClass = ChoomExpandedWidgetProvider::class.java,
            themeId = prefs.themeId,
            title = track?.title ?: "CHOOM",
            artist = track?.artist ?: if (state.currentTrackId.isEmpty()) "Tap to open library" else state.outputRouteLabel,
            isPlaying = state.isPlaying
        )
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ChoomWidgetActions.ACTION_PLAY_PAUSE -> playbackController.togglePlayPause()
            ChoomWidgetActions.ACTION_NEXT -> playbackController.skipNext()
            ChoomWidgetActions.ACTION_PREVIOUS -> playbackController.skipPrevious()
        }
    }
}

object ChoomWidgetUpdater {

    fun updateAllWidgets(
        context: Context,
        themeId: ThemeId,
        title: String,
        artist: String,
        isPlaying: Boolean
    ) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val compactIds = manager.getAppWidgetIds(
                ComponentName(context, ChoomCompactWidgetProvider::class.java)
            )
            if (compactIds.isNotEmpty()) {
                val compactViews = buildWidgetViews(
                    context,
                    R.layout.choom_widget_compact,
                    ChoomCompactWidgetProvider::class.java,
                    themeId,
                    title,
                    artist,
                    isPlaying
                )
                for (id in compactIds) manager.updateAppWidget(id, compactViews)
            }

            val expandedIds = manager.getAppWidgetIds(
                ComponentName(context, ChoomExpandedWidgetProvider::class.java)
            )
            if (expandedIds.isNotEmpty()) {
                val expandedViews = buildWidgetViews(
                    context,
                    R.layout.choom_widget_expanded,
                    ChoomExpandedWidgetProvider::class.java,
                    themeId,
                    title,
                    artist,
                    isPlaying
                )
                for (id in expandedIds) manager.updateAppWidget(id, expandedViews)
            }
        }
    }

    internal fun buildWidgetViews(
        context: Context,
        layoutResId: Int,
        receiverClass: Class<*>,
        themeId: ThemeId,
        title: String,
        artist: String,
        isPlaying: Boolean
    ): RemoteViews {
        val isNeo = themeId == ThemeId.NEO_BRUTALISM
        val bgColor = if (isNeo) Color.parseColor("#FFFDF7") else Color.parseColor("#111A27")
        val titleColor = if (isNeo) Color.parseColor("#171717") else Color.parseColor("#F1F5F9")
        val mutedColor = if (isNeo) Color.parseColor("#55514B") else Color.parseColor("#A3B0C0")
        val accentColor = if (isNeo) Color.parseColor("#FFE347") else Color.parseColor("#00E5FF")
        val accentFg = if (isNeo) Color.parseColor("#171717") else Color.parseColor("#07090F")
        val brandColor = if (isNeo) Color.parseColor("#171717") else Color.parseColor("#00E5FF")

        val views = RemoteViews(context.packageName, layoutResId)
        views.setInt(R.id.widget_root, "setBackgroundColor", bgColor)
        views.setTextColor(R.id.widget_brand, brandColor)
        views.setTextViewText(R.id.widget_title, title)
        views.setTextColor(R.id.widget_title, titleColor)
        views.setTextViewText(R.id.widget_artist, artist)
        views.setTextColor(R.id.widget_artist, mutedColor)

        views.setInt(R.id.widget_play_pause, "setBackgroundColor", accentColor)
        views.setInt(R.id.widget_play_pause, "setColorFilter", accentFg)
        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
        views.setInt(R.id.widget_prev, "setColorFilter", titleColor)
        views.setInt(R.id.widget_next, "setColorFilter", titleColor)

        val launchIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_info_container, launchIntent)

        views.setOnClickPendingIntent(
            R.id.widget_play_pause,
            broadcastIntent(context, receiverClass, 1, ChoomWidgetActions.ACTION_PLAY_PAUSE)
        )
        views.setOnClickPendingIntent(
            R.id.widget_next,
            broadcastIntent(context, receiverClass, 2, ChoomWidgetActions.ACTION_NEXT)
        )
        views.setOnClickPendingIntent(
            R.id.widget_prev,
            broadcastIntent(context, receiverClass, 3, ChoomWidgetActions.ACTION_PREVIOUS)
        )
        return views
    }

    private fun broadcastIntent(
        context: Context,
        receiverClass: Class<*>,
        requestCode: Int,
        action: String
    ): PendingIntent {
        val intent = Intent(context, receiverClass).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
