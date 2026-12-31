package fr.mesapplis.relance

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Le point du matin : au premier déverrouillage du téléphone dans la plage du matin,
 * la liste de la journée en plein écran (BriefActivity).
 *
 * Android ne prévient pas les applis endormies quand on déverrouille : pendant la plage du matin,
 * et seulement tant que le point n'a pas été lu, un petit service (MorningService, avec une
 * notification discrète) attend le déverrouillage.
 *
 * Bon voisinage avec Impulsions (et toute autre appli qui ouvre un écran par elle-même) :
 *  - le point s'ouvre avec FLAG_ACTIVITY_NO_USER_ACTION, comme les rappels d'Impulsions ;
 *  - il ne repasse devant que si TU l'as quitté (bouton Accueil), jamais quand une autre appli
 *    s'ouvre par-dessus (Android ne le signale alors pas comme un départ de l'utilisateur) ;
 *  - le temps de lecture ne s'écoule que quand le point est visible ;
 *  - jamais pendant un appel, aucun son, et aucune autre notification de Relance tant qu'il est affiché.
 */
object Morning {
    const val CH_WAIT = "matin_attente"
    const val CH_BRIEF = "matin"
    const val ID_WAIT = 20
    const val ID_BRIEF = 21

    fun from(prefs: Prefs): LocalTime = Logic.parseTime(prefs.morningFrom, LocalTime.of(5, 0))
    fun until(prefs: Prefs): LocalTime = Logic.parseTime(prefs.morningUntil, LocalTime.of(12, 0))

    fun pending(ctx: Context, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val prefs = Prefs(ctx)
        return prefs.morningEnabled && Logic.morningPending(now, from(prefs), until(prefs), prefs.morningDoneDay)
    }

    /** Prochain début de plage du matin (pour le réveil programmé), si le point est activé. */
    fun nextStart(ctx: Context, now: Long): Long? {
        val prefs = Prefs(ctx)
        if (!prefs.morningEnabled) return null
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val t = today.atTime(from(prefs)).atZone(zone).toInstant().toEpochMilli()
        return if (t > now) t else today.plusDays(1).atTime(from(prefs)).atZone(zone).toInstant().toEpochMilli()
    }

    /** Le service attend un déverrouillage : point du matin à lire ou bilan du soir à faire. */
    fun waiting(ctx: Context) = pending(ctx) || Rituals.eveningPending(ctx) || Rituals.weeklyPending(ctx)

    fun canOverlay(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun inCall(ctx: Context): Boolean {
        val am = ctx.getSystemService(AudioManager::class.java)
        return am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION
    }

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_WAIT, "Point du matin, bilan et revue (en attente)",
            NotificationManager.IMPORTANCE_MIN).apply {
            description = "Discrète : visible jusqu'à ce que tu aies lu ton point du matin, ou fait ton bilan du soir ou ta revue"
            setShowBadge(false)
        })
        nm.createNotificationChannel(NotificationChannel(CH_BRIEF, "Point du matin",
            NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Ouvre le point du matin quand l'appli ne peut pas l'afficher seule"
            setSound(null, null)
        })
    }

    /** Démarre l'attente du déverrouillage si on est dans la plage du matin et que le point n'est pas lu. */
    fun ensure(ctx: Context) {
        if (!waiting(ctx)) return
        runCatching { ctx.startForegroundService(Intent(ctx, MorningService::class.java)) }
    }

    fun briefIntent(ctx: Context) = Intent(ctx, BriefActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION or
            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)

    /**
     * Affiche le point. Avec l'autorisation « par-dessus les autres applis », il s'ouvre directement ;
     * sinon Android n'autorise qu'une notification (en haut de l'écran) qui l'ouvre quand on la touche.
     */
    fun show(ctx: Context) {
        if (!pending(ctx) || inCall(ctx)) return
        if (canOverlay(ctx) && runCatching { ctx.startActivity(briefIntent(ctx)) }.isSuccess) return
        val pi = PendingIntent.getActivity(ctx, 21, briefIntent(ctx),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        ctx.getSystemService(NotificationManager::class.java).notify(ID_BRIEF, Notification.Builder(ctx, CH_BRIEF)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("☀️ Ton point du matin")
            .setContentText("Touche pour voir ta journée")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build())
    }

    /** Point lu jusqu'au bout : plus rien jusqu'à demain. */
    fun done(ctx: Context) {
        val prefs = Prefs(ctx)
        prefs.morningDoneDay = LocalDate.now().toEpochDay()
        prefs.briefShownUntil = 0
        ctx.getSystemService(NotificationManager::class.java).cancel(ID_BRIEF)
        if (!waiting(ctx)) ctx.stopService(Intent(ctx, MorningService::class.java))
        runCatching { Scheduler.schedule(ctx) }
    }
}

/** Attend le premier déverrouillage du matin. S'arrête tout seul à la fin de la plage ou une fois le point lu. */
class MorningService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (!Morning.waiting(ctx)) { stopSelf(); return }
            // Petit délai : laisse l'écran d'accueil (ou un rappel d'une autre appli) s'afficher d'abord.
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({
                val app = applicationContext
                if (Morning.pending(app)) Morning.show(app) else Rituals.showPending(app)
            }, 1200)
            scheduleStop()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Morning.createChannels(this)
        val open = PendingIntent.getActivity(this, 22, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val morning = Morning.pending(this)
        val n = Notification.Builder(this, Morning.CH_WAIT)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(when {
                morning -> "Point du matin prêt"
                Rituals.weeklyPending(this) -> "Revue du dimanche à faire"
                else -> "Bilan du soir à faire"
            })
            .setContentText("Il s'affichera quand tu déverrouilleras ton téléphone")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(Morning.ID_WAIT, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(Morning.ID_WAIT, n)
        registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_PRESENT))
        registered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Morning.waiting(this)) { stopSelf(); return START_NOT_STICKY }
        scheduleStop()
        return START_STICKY
    }

    /** Arrêt automatique à la fin de la plage du matin, ou à minuit pour le bilan du soir. */
    private fun scheduleStop() {
        val prefs = Prefs(this)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val end = (if (Morning.pending(this)) today.atTime(Morning.until(prefs)) else today.plusDays(1).atStartOfDay())
            .atZone(zone).toInstant().toEpochMilli()
        val delay = (end - System.currentTimeMillis()).coerceAtLeast(1000)
        handler.postDelayed({ if (!Morning.waiting(this)) stopSelf() }, delay)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (registered) unregisterReceiver(receiver)
        super.onDestroy()
    }
}
