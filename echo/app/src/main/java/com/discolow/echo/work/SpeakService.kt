package com.discolow.echo.work

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import com.discolow.echo.App
import com.discolow.echo.audio.Player
import com.discolow.echo.data.Store
import com.discolow.echo.ui.MainActivity
import kotlinx.coroutines.*

/** Prépare une création au premier plan, avec sa progression en notification. */
class SpeakService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var work: Job? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val r = Studio.pending
        if (intent?.action == START) startForeground(ID, progress("", 0f), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (intent?.action != START || r == null) { work?.cancel(); end(); return START_NOT_STICKY }
        Studio.pending = null
        val before = work
        work = scope.launch {
            before?.cancelAndJoin()
            val lock = awake("parole", 1); val nm = getSystemService(NotificationManager::class.java); var last = 0L
            try {
                val clip = Studio.make(this@SpeakService, r) { p ->
                    val now = System.currentTimeMillis()
                    if (now - last > 120) { Studio.job.value = Studio.Job(r.lang.name, p); if (now - last > 600 || last == 0L) nm.notify(ID, progress(r.voice.name + if (r.song != null) " chante « ${r.song.name} »" else " en " + r.lang.name.lowercase(), p)); last = now }
                }
                Studio.last.value = clip.id
                if (MainActivity.visible) Player.play(clip.id, Store.sound(clip))
                else nm.notify(ID + 1, note(App.CH_DONE, if (r.song != null) "${clip.voiceName} a chanté « ${r.song.name} »" else "${clip.voiceName} a parlé en ${r.lang.name.lowercase()}", clip.text).setAutoCancel(true).build())
            } catch (e: CancellationException) { throw e
            } catch (e: Throwable) { Log.w("Echo", "parole", e); Studio.error.value = if (e is OutOfMemoryError) "pas assez de mémoire libre. Ferme d'autres applis et réessaie." else e.message ?: "$e"
            } finally { runCatching { lock.release() } }
            end()
        }
        return START_NOT_STICKY
    }

    private fun progress(what: String, p: Float) = note(App.CH_WORK, "Écho prépare la voix", "$what · ${(p * 100).toInt()} %").setProgress(100, (p * 100).toInt(), p == 0f).setOngoing(true).setOnlyAlertOnce(true)
        .addAction(Notification.Action.Builder(null, "Annuler", PendingIntent.getService(this, 2, Intent(this, SpeakService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)).build()).build()

    private fun end() { Studio.job.value = null; stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
    override fun onDestroy() { scope.cancel(); Studio.job.value = null; super.onDestroy() }

    companion object { const val START = "start"; const val STOP = "stop"; private const val ID = 51 }
}
