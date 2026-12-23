package com.discolow.conteur.ai

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import com.discolow.conteur.App
import com.discolow.conteur.R
import com.discolow.conteur.ui.MainActivity
import kotlinx.coroutines.*
import java.io.File
import java.io.IOException

/** Télécharge un paquet au premier plan, avec sa progression en notification, et reprend après une coupure. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var lock: PowerManager.WakeLock? = null
    private val queue = ArrayDeque<Pack>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PAUSE -> { queue.clear(); job?.cancel(); end() }
            START -> {
                val p = Packs.byId(intent.getStringExtra("pack"))
                startForeground(ID, note(p?.name ?: "", 0, 1, "Préparation…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                if (p == null) { end(); return START_NOT_STICKY }
                if (p.id != Packs.progress.value?.pack && queue.none { it.id == p.id }) queue += p
                if (job?.isActive != true) job = scope.launch { while (queue.isNotEmpty()) run(queue.removeFirst()); withContext(Dispatchers.Main) { end() } }
            }
            else -> if (job?.isActive != true) end()
        }
        return START_NOT_STICKY
    }

    private suspend fun run(p: Pack) {
        lock = lock ?: getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "conteur:download").apply { setReferenceCounted(false); acquire(4 * 3600_000L) }
        val dir = Packs.dir(this, p)
        var fails = 0
        val nm = getSystemService(NotificationManager::class.java)
        Packs.progress.value = Packs.Progress(p.id, Packs.done(this, p), p.size)
        while (true) {
            try {
                var before = 0L; var last = 0L
                for (f in p.files) {
                    val ctx = currentCoroutineContext()
                    Downloader.fetch(f.url, File(dir, f.name), f.size, { n ->
                        val now = System.currentTimeMillis()
                        if (now - last > 700) {
                            last = now; fails = 0
                            Packs.progress.value = Packs.Progress(p.id, before + n, p.size)
                            nm.notify(ID, note(p.name, before + n, p.size, null))
                        }
                    }, { ctx.ensureActive() })
                    before += f.size
                }
                Packs.finish(this, p)
                nm.notify(ID + 1, Notification.Builder(this, App.CH_DOWNLOAD).setSmallIcon(R.drawable.ic_notif).setContentTitle(p.name).setContentText("Prêt à l'emploi").setAutoCancel(true).setContentIntent(open()).build())
                break
            } catch (e: CancellationException) { Packs.progress.value = null; throw e
            } catch (e: Exception) {
                if (e is Downloader.Fatal || e !is IOException || ++fails > 8) { Packs.error.value = p.id to (e.message ?: "$e"); break }
                Packs.progress.value = Packs.Progress(p.id, Packs.done(this, p), p.size, "Réseau coupé, nouvel essai…")
                delay(minOf(30_000L, 3000L * fails))
            }
        }
        Packs.progress.value = null
        Packs.version.value++
    }

    private fun open() = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    private fun note(name: String, done: Long, total: Long, text: String?): Notification = Notification.Builder(this, App.CH_DOWNLOAD)
        .setSmallIcon(R.drawable.ic_notif).setContentTitle("Téléchargement : $name")
        .setContentText(text ?: "${done * 100 / maxOf(1, total)} % · ${mo(done)} sur ${mo(total)}")
        .setProgress(1000, (done * 1000 / maxOf(1, total)).toInt(), text != null).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open())
        .addAction(Notification.Action.Builder(null, "Mettre en pause", PendingIntent.getService(this, 1, Intent(this, DownloadService::class.java).setAction(PAUSE), PendingIntent.FLAG_IMMUTABLE)).build())
        .build()

    private fun end() { runCatching { lock?.release() }; lock = null; Packs.progress.value = null; stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
    override fun onDestroy() { scope.cancel(); runCatching { lock?.release() }; Packs.progress.value = null; super.onDestroy() }

    companion object {
        const val START = "start"; const val PAUSE = "pause"
        private const val ID = 41
        fun mo(b: Long) = if (b >= 1_000_000_000) "%.1f Go".format(java.util.Locale.FRANCE, b / 1e9) else "${b / 1_000_000} Mo"
    }
}
