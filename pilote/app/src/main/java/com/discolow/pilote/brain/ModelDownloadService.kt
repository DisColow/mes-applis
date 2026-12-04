package com.discolow.pilote.brain

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.discolow.pilote.R
import com.discolow.pilote.Settings
import com.discolow.pilote.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.util.Locale

/**
 * Télécharge un modèle au premier plan (notification avec la progression), en reprenant là où il s'était
 * arrêté après une coupure de réseau. Le fichier est écrit en « .part », puis renommé une fois complet.
 */
class ModelDownloadService : Service() {

    class State(val modelId: String, @Volatile var done: Long, @Volatile var total: Long)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val model = Settings.LOCAL_MODELS.firstOrNull { it.id == intent?.getStringExtra(EXTRA_MODEL) }
        when (intent?.action) {
            ACTION_CANCEL -> { job?.cancel(); state = null; stopEverything(); return START_NOT_STICKY }
            ACTION_START -> {
                if (model == null) { stopSelf(); return START_NOT_STICKY }
                startForeground(NOTIF_ID, notification(model, 0, model.sizeBytes, "Préparation…"), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                if (job?.isActive == true) return START_NOT_STICKY
                state = State(model.id, ModelStore.partFile(this, model).length(), model.sizeBytes)
                acquireLocks()
                job = scope.launch { run(model) }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun run(m: Settings.LocalModel) {
        val part = ModelStore.partFile(this, m)
        val final = ModelStore.file(this, m)
        var attempts = 0
        try {
            while (true) {
                try {
                    downloadOnce(m, part)
                    if (!part.renameTo(final)) throw IOException("impossible de finaliser le fichier")
                    ModelStore.setError(this, m, null)
                    notifyDone(m, null)
                    return
                } catch (e: IOException) {
                    attempts++
                    Log.w(TAG, "téléchargement interrompu (essai $attempts)", e)
                    // Coupure de réseau : on réessaie plusieurs fois, en reprenant où on en était.
                    if (attempts >= 8 || e is Downloader.Fatal) throw e
                    updateNotification(m, part.length(), state?.total ?: m.sizeBytes, "Réseau coupé, nouvel essai…")
                    delay(minOf(60_000L, 3_000L * attempts))
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message ?: e.toString()
            ModelStore.setError(this, m, msg)
            notifyDone(m, msg)
        } finally {
            state = null
            stopEverything()
        }
    }

    private suspend fun downloadOnce(m: Settings.LocalModel, part: File) {
        val ctx = kotlin.coroutines.coroutineContext
        var lastNotif = 0L
        Downloader.download(m.url, part, m.sizeBytes, onProgress = { done, total ->
            state?.done = done; state?.total = total
            val now = System.currentTimeMillis()
            if (now - lastNotif > 1000) { lastNotif = now; updateNotification(m, done, total, null) }
        }, checkActive = { ctx.ensureActive() })
    }

    // ---------- Notification ----------

    private fun channel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Téléchargement des modèles", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(m: Settings.LocalModel, done: Long, total: Long, text: String?, finished: Boolean = false): Notification {
        channel()
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_pilote)
            .setContentTitle(if (finished) m.name else "Téléchargement de ${m.name}")
            .setContentText(text ?: "${done * 100 / maxOf(1, total)} % — ${go(done)} / ${go(total)}")
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
        if (!finished) {
            b.setOngoing(true).setProgress(1000, (done * 1000 / maxOf(1, total)).toInt(), done == 0L && text != null)
            val cancel = PendingIntent.getService(this, 1, Intent(this, ModelDownloadService::class.java)
                .setAction(ACTION_CANCEL).putExtra(EXTRA_MODEL, m.id), PendingIntent.FLAG_IMMUTABLE)
            b.addAction(Notification.Action.Builder(null, "Pause", cancel).build())
        } else b.setAutoCancel(true)
        return b.build()
    }

    private fun updateNotification(m: Settings.LocalModel, done: Long, total: Long, text: String?) =
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification(m, done, total, text))

    private fun notifyDone(m: Settings.LocalModel, error: String?) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).notify(NOTIF_DONE_ID,
            notification(m, 0, 0, if (error == null) "✓ Prêt : Pilote peut l'utiliser." else "✗ Échec : $error", finished = true))
    }

    // ---------- Fin ----------

    @Suppress("WakelockTimeout")
    private fun acquireLocks() {
        wakeLock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pilote:download").apply { acquire(3 * 60 * 60 * 1000L) }
        @Suppress("DEPRECATION")
        wifiLock = getSystemService(WifiManager::class.java).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "pilote:download").apply { acquire() }
    }

    private fun stopEverything() {
        runCatching { wakeLock?.release() }; wakeLock = null
        runCatching { wifiLock?.release() }; wifiLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { scope.cancel(); state = null; stopEverything(); super.onDestroy() }

    companion object {
        private const val TAG = "PiloteDownload"
        const val ACTION_START = "start"
        const val ACTION_CANCEL = "cancel"
        const val EXTRA_MODEL = "model"
        private const val CHANNEL = "download"
        private const val NOTIF_ID = 41
        private const val NOTIF_DONE_ID = 42

        @Volatile private var state: State? = null

        /** Le téléchargement en cours pour ce modèle, s'il y en a un. */
        fun current(modelId: String): State? = state?.takeIf { it.modelId == modelId }

        fun go(b: Long) = String.format(Locale.FRANCE, "%.1f Go", b / 1e9)
    }
}
