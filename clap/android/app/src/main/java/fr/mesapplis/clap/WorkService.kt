package fr.mesapplis.clap

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log

/**
 * Travaux longs de Clap (sous-titres, mode fun, export, visages, détourage) en arrière-plan.
 *
 * Tant qu'un travail tourne, ce service de premier plan affiche sa progression dans une
 * notification : Android garde alors Clap en vie et le processeur allumé, même si l'on passe à
 * une autre appli ou que l'écran s'éteint. À la fin, une notification « terminé » s'affiche si
 * Clap n'est pas à l'écran ; la toucher rouvre Clap, qui applique le résultat.
 */
class WorkService : Service() {
    private class Job(val title: String, val text: String, val frac: Double)

    companion object {
        private const val TAG = "ClapTravaux"
        private const val CH_RUN = "travaux"
        private const val CH_DONE = "termines"
        private const val ID_RUN = 1
        private val lock = Any()
        private val jobs = LinkedHashMap<String, Job>()

        @Volatile
        private var running: WorkService? = null

        /** Un travail avance (frac de 0 à 1, ou négatif si on ne sait pas). */
        fun progress(ctx: Context, kind: String, title: String, text: String, frac: Double) {
            val first = synchronized(lock) { val f = kind !in jobs; jobs[kind] = Job(title, text, frac); f }
            if (first) mark(ctx)
            val s = running
            if (s != null) {
                s.refresh()
                return
            }
            channels(ctx)
            try {
                ctx.startForegroundService(Intent(ctx, WorkService::class.java))
            } catch (e: Exception) {
                // Démarrage refusé (Clap déjà en arrière-plan) : le travail continue sans service.
                Log.w(TAG, "service refusé", e)
            }
        }

        /** Retour dans Clap : si un travail tourne sans son service (démarrage refusé), on le relance. */
        fun resume(ctx: Context) {
            if (running != null || synchronized(lock) { jobs.isEmpty() }) return
            channels(ctx)
            try {
                ctx.startForegroundService(Intent(ctx, WorkService::class.java))
            } catch (e: Exception) {
                Log.w(TAG, "service refusé au retour", e)
            }
        }

        /** Le service tourne (pour l'auto-test). */
        fun active(): Boolean = running != null

        /** Un travail est fini (ok), a échoué ou a été annulé (texte vide : rien à dire). */
        fun done(ctx: Context, kind: String, title: String, text: String, ok: Boolean) {
            val empty = synchronized(lock) { jobs.remove(kind); jobs.isEmpty() }
            mark(ctx)
            if (text.isNotEmpty() && !Host.visible) notifyDone(ctx, kind, title, text, ok)
            val s = running ?: return
            if (empty) s.finish() else s.refresh()
        }

        /**
         * Note les travaux en cours (fichier de préférences) : si le processus est tué pendant un
         * travail, Clap le voit au lancement suivant et explique pourquoi (Host.backgroundStatus).
         */
        private fun mark(ctx: Context) {
            val titles = synchronized(lock) { jobs.values.joinToString(", ") { it.title } }
            ctx.getSharedPreferences("travaux", Context.MODE_PRIVATE).edit()
                .putString("en_cours", titles).putLong("depuis", System.currentTimeMillis()).commit()
        }

        private fun channels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH_RUN, "Travaux en cours",
                NotificationManager.IMPORTANCE_LOW).apply {
                description = "Progression des sous-titres, du mode fun et des exports"
                setShowBadge(false)
            })
            nm.createNotificationChannel(NotificationChannel(CH_DONE, "Travaux terminés",
                NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Prévient quand des sous-titres, un mode fun ou un export sont prêts"
            })
        }

        private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        private fun notifyDone(ctx: Context, kind: String, title: String, text: String, ok: Boolean) {
            channels(ctx)
            val n = Notification.Builder(ctx, CH_DONE)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(if (ok) "$title : terminé" else title)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(openApp(ctx))
                .setAutoCancel(true)
                .build()
            try {
                ctx.getSystemService(NotificationManager::class.java).notify(100 + (kind.hashCode() and 0xff), n)
            } catch (e: SecurityException) {
                Log.w(TAG, "notifications refusées", e)
            }
        }
    }

    private var wake: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        channels(this)
        val type = if (Build.VERSION.SDK_INT >= 35) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
        else ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        startForeground(ID_RUN, build(), type)
        running = this
        // Processeur allumé même écran éteint (6 h au plus, sécurité).
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Clap:travaux").apply {
                setReferenceCounted(false)
                acquire(6 * 3600 * 1000L)
            }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (synchronized(lock) { jobs.isEmpty() }) finish() else refresh()
        return START_NOT_STICKY
    }

    // Android 15 : limite de durée des services de traitement atteinte.
    override fun onTimeout(startId: Int, fgsType: Int) = finish()

    override fun onDestroy() {
        running = null
        wake?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    fun refresh() {
        try {
            getSystemService(NotificationManager::class.java).notify(ID_RUN, build())
        } catch (e: SecurityException) {
            Log.w(TAG, "notifications refusées", e)
        }
    }

    fun finish() {
        running = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun build(): Notification {
        val list = synchronized(lock) { jobs.values.toList() }
        val b = Notification.Builder(this, CH_RUN)
            .setSmallIcon(R.drawable.ic_notif)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setContentIntent(openApp(this))
            // Sinon Android attend jusqu'à 10 s avant d'afficher la notification du service.
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        if (list.size <= 1) {
            val j = list.firstOrNull()
            b.setContentTitle(j?.title ?: "Clap").setContentText(j?.text ?: "En cours…")
            when {
                j == null || j.frac < 0 -> b.setProgress(0, 0, true)
                else -> b.setProgress(1000, (j.frac * 1000).toInt(), false)
            }
        } else {
            val style = Notification.InboxStyle()
            list.forEach { style.addLine("${it.title} : ${it.text}") }
            b.setContentTitle("${list.size} travaux en cours")
                .setContentText(list.joinToString(" · ") { it.title })
                .setStyle(style)
                .setProgress(0, 0, true)
        }
        return b.build()
    }
}
