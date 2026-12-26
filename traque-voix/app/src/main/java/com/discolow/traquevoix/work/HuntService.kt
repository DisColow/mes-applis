package com.discolow.traquevoix.work

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.discolow.traquevoix.App
import com.discolow.traquevoix.R
import com.discolow.traquevoix.audio.Sound
import com.discolow.traquevoix.data.*
import com.discolow.traquevoix.ui.MainActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

/** Écoute les fichiers des traques l'un après l'autre, au premier plan, avec l'avancement en notification. */
class HuntService : Service() {
    class Now(val hunt: String, val media: String, val part: Float, /** Secondes restantes pour ce fichier, si on peut l'estimer. */ val left: Int?)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main); private var work: Job? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { work?.cancel(); end(); return START_NOT_STICKY }
        startForeground(ID, progress("Préparation", 0f, null), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        if (work?.isActive != true) work = scope.launch { loop() }
        return START_NOT_STICKY
    }

    private suspend fun loop() {
        val nm = getSystemService(NotificationManager::class.java); val seen = LinkedHashSet<String>()
        val lock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "traquevoix:ecoute").apply { acquire(6 * 3600_000L) }
        try {
            while (true) {
                val (h, m) = queue.value.firstNotNullOfOrNull { id -> Store.hunt(id)?.let { h -> h.medias.firstOrNull { !it.done && it.error == null }?.let { h to it } } } ?: break
                seen += h.id; val start = System.currentTimeMillis(); var last = 0L; now.value = Now(h.id, m.id, 0f, null)
                try {
                    val file = Store.vocals(h.id, m.id)
                    val heard = Engine.listen(this, Uri.parse(m.uri), file) { p ->
                        val t = System.currentTimeMillis()
                        if (t - last > 500) { last = t; val left = if (p > 0.03f && t - start > 8000) ((t - start) * (1 - p) / p / 1000).toInt() else null; now.value = Now(h.id, m.id, p, left); nm.notify(ID, progress(m.name, p, left)) }
                    }
                    withContext(Dispatchers.IO) { Store.edit(h.id, m.id) { it.copy(done = true, seconds = file.length() / 2f / Sound.RATE, shape = Sound.shape(heard.volume, 160),
                        voices = heard.voices.map { v -> Group(v.print, v.seconds) }, turns = heard.passages.map { t -> Turn(t.start, t.end, t.voice, t.print, t.shared) }) } }
                    if (Store.hunt(h.id) == null) Store.folder(h.id).deleteRecursively()
                } catch (e: CancellationException) { throw e
                } catch (e: Throwable) {
                    Log.w("TraqueVoix", "écoute", e); Store.vocals(h.id, m.id).delete()
                    Store.edit(h.id, m.id) { it.copy(error = if (e is OutOfMemoryError) "pas assez de mémoire libre, ferme d'autres applis" else e.message ?: "$e") }
                }
            }
            if (!MainActivity.visible) for (id in seen) Store.hunt(id)?.let { h ->
                val p = Store.person(h.person); val all = h.medias.flatMap { Judge.judge(h, it, p) }; val yes = all.count { it.level == Level.YES }; val ask = all.count { it.level == Level.MAYBE }
                nm.notify(ID + 1 + id.hashCode() % 1000, note(this, App.CH_DONE, "${h.name} : analyse terminée", "$yes passage${s(yes)} de ${p?.name ?: "la voix"}" + if (ask > 0) ", $ask à vérifier" else "", h.id).setAutoCancel(true).build())
            }
        } finally { runCatching { lock.release() } }
        end()
    }

    private fun progress(what: String, p: Float, left: Int?) = note(this, App.CH_WORK, "Écoute en cours", what + " · ${(p * 100).toInt()} %" + (left?.let { " · encore ${span(it)}" } ?: "")).setProgress(100, (p * 100).toInt(), p == 0f).setOngoing(true).setOnlyAlertOnce(true)
        .addAction(Notification.Action.Builder(null, "Mettre en pause", PendingIntent.getService(this, 2, Intent(this, HuntService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)).build()).build()

    private fun end() { now.value = null; queue.value = emptyList(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
    /** Android limite ce travail à 6 heures par jour : le fichier en cours reprendra à la demande. */
    override fun onTimeout(startId: Int, fgsType: Int) { work?.cancel(); end() }
    override fun onDestroy() { scope.cancel(); now.value = null; super.onDestroy() }

    companion object {
        const val STOP = "stop"; private const val ID = 71
        val now = MutableStateFlow<Now?>(null); val queue = MutableStateFlow<List<String>>(emptyList())
        fun start(c: Context, hunt: String) { if (hunt !in queue.value) queue.value += hunt; c.startForegroundService(Intent(c, HuntService::class.java)) }
        fun stop(c: Context) { if (now.value != null) c.startService(Intent(c, HuntService::class.java).setAction(STOP)) }
        fun s(n: Int) = if (n > 1) "s" else ""
        fun span(s: Int) = if (s < 60) "moins d'une minute" else if (s < 3600) "${(s + 30) / 60} min" else "${s / 3600} h ${(s % 3600 / 60).toString().padStart(2, '0')}"
        fun note(c: Context, channel: String, title: String, text: String, hunt: String? = null) = Notification.Builder(c, channel).setSmallIcon(R.drawable.ic_notif).setColor(0xFFFFC93C.toInt()).setContentTitle(title).setContentText(text)
            .setContentIntent(PendingIntent.getActivity(c, hunt.hashCode(), Intent(c, MainActivity::class.java).putExtra("traque", hunt).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    }
}
