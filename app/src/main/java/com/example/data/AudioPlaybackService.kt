package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Lightweight bridge allowing AudioPlaybackService to observe and control the active
 * AudioPlayerManager without introducing memory leaks across configuration changes.
 */
object AudioPlayerRegistry {
    @Volatile
    var activeManager: AudioPlayerManager? = null
}

/**
 * Foreground mediaPlayback service providing background Audio Bible playback and
 * native Android lock-screen / shade MediaSession controls (Prev, Play/Pause, Next, Stop).
 * Requires zero CAMERA or MICROPHONE permissions.
 */
class AudioPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        mediaSession = MediaSession(this, "BibleAiAudioSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    AudioPlayerRegistry.activeManager?.resumeOrToggleFromService(wantPlay = true)
                }

                override fun onPause() {
                    AudioPlayerRegistry.activeManager?.resumeOrToggleFromService(wantPlay = false)
                }

                override fun onStop() {
                    AudioPlayerRegistry.activeManager?.stop()
                    stopForegroundAndSelf()
                }

                override fun onSkipToNext() {
                    AudioPlayerRegistry.activeManager?.skipChapterFromService(1)
                }

                override fun onSkipToPrevious() {
                    AudioPlayerRegistry.activeManager?.skipChapterFromService(-1)
                }
            })
            isActive = true
        }

        val manager = AudioPlayerRegistry.activeManager
        if (manager != null) {
            serviceScope.launch {
                manager.state.collectLatest { st ->
                    updateMediaSessionAndNotification(st)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> AudioPlayerRegistry.activeManager?.togglePauseStop()
            ACTION_PREV -> AudioPlayerRegistry.activeManager?.skipChapterFromService(-1)
            ACTION_NEXT -> AudioPlayerRegistry.activeManager?.skipChapterFromService(1)
            ACTION_STOP -> {
                AudioPlayerRegistry.activeManager?.stop()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                val st = AudioPlayerRegistry.activeManager?.state?.value ?: AudioPlayerState()
                updateMediaSessionAndNotification(st)
            }
        }
        return START_NOT_STICKY
    }

    private fun updateMediaSessionAndNotification(st: AudioPlayerState) {
        val session = mediaSession ?: return
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS

        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(
                if (st.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                st.currentVerseIndex.toLong(),
                st.speed
            )
            .build()
        session.setPlaybackState(playbackState)

        val subtitle = buildString {
            append(LanguageCatalog.byCode(st.primaryLanguageCode).englishName)
            if (st.subLanguageCode != "none") {
                append(" + ")
                append(LanguageCatalog.byCode(st.subLanguageCode).englishName)
            }
            if (st.totalVerses > 0) {
                append(" • Verse ${st.currentVerseIndex + 1}/${st.totalVerses}")
            }
        }

        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, st.currentTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "BIBLE AI • Audio Bible")
            .putString(MediaMetadata.METADATA_KEY_ALBUM, subtitle)
            .build()
        session.setMetadata(metadata)

        val notification = buildNotification(st, subtitle, session.sessionToken)
        try {
            if (st.isPlaying) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIFICATION_ID, notification)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Foreground notification update skipped: ${e.message}")
        }
    }

    private fun buildNotification(
        st: AudioPlayerState,
        subtitle: String,
        token: MediaSession.Token
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(ACTION_PREV, 1)
        val toggleIntent = servicePendingIntent(ACTION_TOGGLE, 2)
        val nextIntent = servicePendingIntent(ACTION_NEXT, 3)
        val stopIntent = servicePendingIntent(ACTION_STOP, 4)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(token)
            .setShowActionsInCompactView(0, 1, 2)

        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(st.currentTitle)
            .setContentText(subtitle)
            .setContentIntent(openAppIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(st.isPlaying)
            .setOnlyAlertOnce(true)
            .setStyle(mediaStyle)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Previous",
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    if (st.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (st.isPlaying) "Pause" else "Play",
                    toggleIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Next",
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Stop",
                    stopIntent
                ).build()
            )
            .build()
    }

    private fun servicePendingIntent(action: String, reqCode: Int): PendingIntent =
        PendingIntent.getService(
            this,
            reqCode,
            Intent(this, AudioPlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Audio Bible Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background Audio Bible narration and lock-screen media controls."
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun stopForegroundAndSelf() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "AudioPlaybackService"
        private const val CHANNEL_ID = "bible_ai_audio_playback"
        private const val NOTIFICATION_ID = 2301

        const val ACTION_START = "com.example.audio.ACTION_START"
        const val ACTION_TOGGLE = "com.example.audio.ACTION_TOGGLE"
        const val ACTION_PREV = "com.example.audio.ACTION_PREV"
        const val ACTION_NEXT = "com.example.audio.ACTION_NEXT"
        const val ACTION_STOP = "com.example.audio.ACTION_STOP"

        fun startOrSync(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, AudioPlaybackService::class.java).setAction(ACTION_START)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start background playback service: ${e.message}")
            }
        }

        fun stopService(context: Context) {
            val appCtx = context.applicationContext
            try {
                appCtx.stopService(Intent(appCtx, AudioPlaybackService::class.java))
            } catch (e: Exception) {
                Log.w(TAG, "Unable to stop playback service: ${e.message}")
            }
        }
    }
}
