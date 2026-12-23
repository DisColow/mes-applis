package com.discolow.conteur.tts

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import android.os.PowerManager
import com.discolow.conteur.App
import com.discolow.conteur.R
import com.discolow.conteur.data.Library
import com.discolow.conteur.ui.MainActivity

/** Garde la lecture en vie écran éteint, avec les commandes sur l'écran verrouillé et sur le casque. */
class PlayerService : Service() {
    private var session: MediaSession? = null
    private var lock: PowerManager.WakeLock? = null
    private val unplugged = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { Player.pause() } }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        Player.init(this)
        session = MediaSession(this, "Conteur").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = Player.play()
                override fun onPause() = Player.pause()
                override fun onStop() = Player.pause()
                override fun onSkipToNext() = Player.step(1)
                override fun onSkipToPrevious() = Player.step(-1)
            })
            isActive = true
        }
        lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "conteur:voix").apply { setReferenceCounted(false) }
        registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(ID, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        when (intent?.action) { "toggle" -> Player.toggle(); "next" -> Player.step(1); "prev" -> Player.step(-1); "close" -> { Player.close(); return START_NOT_STICKY } }
        update()
        return START_NOT_STICKY
    }

    private fun update() {
        val s = Player.state.value
        if (s.book == null) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return }
        if (s.playing) lock?.acquire(3 * 3600_000L) else runCatching { lock?.release() }
        val book = Library.get(s.book)
        session?.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, book?.title ?: "Conteur").putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle()).build())
        session?.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if (s.playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build())
        getSystemService(NotificationManager::class.java).notify(ID, note())
        // En pause, la notification reste mais peut être balayée.
        if (!s.playing) stopForeground(STOP_FOREGROUND_DETACH)
    }

    private fun subtitle(): String {
        val s = Player.state.value; val c = s.chunk ?: return ""
        val b = Library.get(s.book) ?: return ""
        val page = b.pages.firstOrNull { it.id == c.page }?.number?.let { "Page $it" }
        return listOfNotNull(page, if (c.dialogue) b.character(c.who)?.name else null).joinToString(" · ")
    }

    private fun note(): Notification {
        val s = Player.state.value
        fun act(a: String, icon: Int, label: String) = Notification.Action.Builder(Icon.createWithResource(this, icon), label,
            PendingIntent.getForegroundService(this, a.hashCode(), Intent(this, PlayerService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE)).build()
        return Notification.Builder(this, App.CH_PLAY).setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(Library.get(s.book)?.title ?: "Conteur").setContentText(subtitle())
            .setContentIntent(PendingIntent.getActivity(this, 7, Intent(this, MainActivity::class.java).putExtra("read", s.book).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setDeleteIntent(PendingIntent.getForegroundService(this, 8, Intent(this, PlayerService::class.java).setAction("close"), PendingIntent.FLAG_IMMUTABLE))
            .addAction(act("prev", R.drawable.ic_prev, "Phrase précédente"))
            .addAction(if (s.playing) act("toggle", R.drawable.ic_pause, "Pause") else act("toggle", R.drawable.ic_play, "Lire"))
            .addAction(act("next", R.drawable.ic_next, "Phrase suivante"))
            .setStyle(Notification.MediaStyle().setMediaSession(session?.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .setOngoing(s.playing).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PUBLIC).build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) { if (!Player.state.value.playing) Player.close() }
    override fun onDestroy() { instance = null; unregisterReceiver(unplugged); runCatching { lock?.release() }; session?.release(); super.onDestroy() }

    companion object {
        private const val ID = 51
        @Volatile private var instance: PlayerService? = null
        fun start(c: Context) { runCatching { c.startForegroundService(Intent(c, PlayerService::class.java)) } }
        fun refresh(c: Context) { instance?.let { s -> s.mainExecutor.execute { if (instance === s) s.update() } } }
        fun stop(c: Context) { instance?.let { s -> s.mainExecutor.execute { s.stopForeground(STOP_FOREGROUND_REMOVE); s.stopSelf() } } }
    }
}
