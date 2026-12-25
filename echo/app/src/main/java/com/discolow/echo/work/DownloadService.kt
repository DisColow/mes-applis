package com.discolow.echo.work

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import com.discolow.echo.App
import com.discolow.echo.R
import com.discolow.echo.ui.MainActivity
import kotlinx.coroutines.*
import java.io.File
import java.io.IOException

internal fun Context.openApp(): PendingIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
internal fun Context.note(channel: String, title: String, text: String) = Notification.Builder(this, channel).setSmallIcon(R.drawable.ic_notif).setColor(0xFF6B3A7A.toInt()).setContentTitle(title).setContentText(text).setContentIntent(openApp())
internal fun Context.awake(name: String, hours: Int): PowerManager.WakeLock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "echo:$name").apply { setReferenceCounted(false); acquire(hours * 3600_000L) }

/** Télécharge le moteur au premier plan, avec sa progression en notification, et reprend après une coupure. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var lock: PowerManager.WakeLock? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            START -> {
                startForeground(ID, progress(0, "Préparation…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                if (job?.isActive != true) job = scope.launch { run(); withContext(Dispatchers.Main) { end() } }
            }
            else -> { job?.cancel(); end() }
        }
        return START_NOT_STICKY
    }

    private suspend fun run() {
        lock = awake("moteur", 4)
        val nm = getSystemService(NotificationManager::class.java); val dir = Pack.dir(this); var fails = 0
        Pack.progress.value = Pack.Progress(Pack.done(this))
        while (true) try {
            var before = 0L; var last = 0L
            val ctx = currentCoroutineContext()
            for (f in Pack.FILES) {
                Downloader.fetch(f.url, File(dir, f.name), f.size, { n ->
                    val now = System.currentTimeMillis()
                    if (now - last > 500) { last = now; fails = 0; Pack.progress.value = Pack.Progress(before + n); nm.notify(ID, progress(before + n, null)) }
                }, { ctx.ensureActive() })
                before += f.size
            }
            Pack.check(this)
            nm.notify(ID + 1, note(App.CH_DONE, "Écho est prêt", "Tu peux cloner ta voix.").setAutoCancel(true).build())
            return
        } catch (e: CancellationException) { throw e
        } catch (e: Exception) {
            if (e is Downloader.Fatal || e !is IOException || ++fails > 8) { Pack.error.value = e.message ?: "$e"; return }
            Pack.progress.value = Pack.Progress(Pack.done(this), "Réseau coupé, nouvel essai…")
            delay(minOf(30_000L, 3000L * fails))
        }
    }

    private fun progress(done: Long, text: String?) = note(App.CH_WORK, "Téléchargement du moteur de voix", text ?: "${done * 100 / Pack.SIZE} % · ${Pack.size(done)} sur ${Pack.size(Pack.SIZE)}")
        .setProgress(1000, (done * 1000 / Pack.SIZE).toInt(), text != null).setOngoing(true).setOnlyAlertOnce(true)
        .addAction(Notification.Action.Builder(null, "Mettre en pause", PendingIntent.getService(this, 1, Intent(this, DownloadService::class.java).setAction(PAUSE), PendingIntent.FLAG_IMMUTABLE)).build()).build()

    private fun end() { runCatching { lock?.release() }; lock = null; Pack.progress.value = null; stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
    override fun onDestroy() { scope.cancel(); runCatching { lock?.release() }; Pack.progress.value = null; super.onDestroy() }

    companion object { const val START = "start"; const val PAUSE = "pause"; private const val ID = 41 }
}
