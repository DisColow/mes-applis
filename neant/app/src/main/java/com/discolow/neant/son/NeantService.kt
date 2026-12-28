package com.discolow.neant.son

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import com.discolow.neant.R
import com.discolow.neant.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Garde la sortie coupée tant qu'il tourne ; rend le son en s'arrêtant. */
class NeantService : Service() {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var travail: Job? = null
    private var volume: VolumeCoupe? = null
    private var shizuku: LienShizuku? = null
    private var erreur: Erreur? = null

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ARRETER) {
            stopSelf()
            return START_NOT_STICKY
        }
        val mode = Reglages(this).mode
        startForeground(1, notification(mode), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        rendreLeSon()
        erreur = null
        Etat.situation.value = Situation(Phase.DEMARRAGE)
        travail = portee.launch {
            val echec = when (mode) {
                Mode.SIMPLE -> {
                    val v = VolumeCoupe(this@NeantService).also { volume = it }
                    if (v.couper()) null else Erreur(Probleme.VOLUME_BLOQUE)
                }
                Mode.NEANT -> {
                    val l = LienShizuku(this@NeantService) { echouer(Erreur(Probleme.SHIZUKU_PERDU)) }
                    shizuku = l
                    l.ouvrir(this@NeantService)
                }
            }
            if (echec != null) echouer(echec) else Etat.situation.value = Situation(Phase.ACTIF)
        }
        // Si Android tue l'appli faute de mémoire, il relance le service et on recoupe.
        return START_STICKY
    }

    private fun echouer(e: Erreur) {
        erreur = e
        stopSelf()
    }

    private fun rendreLeSon() {
        travail?.cancel()
        // Même sans « volume » : l'appli a pu être tuée après avoir coupé le son.
        (volume ?: VolumeCoupe(this)).rendre()
        volume = null
        shizuku?.fermer()
        shizuku = null
    }

    override fun onDestroy() {
        rendreLeSon()
        portee.cancel()
        Etat.situation.value = Situation(Phase.ETEINT, erreur)
    }

    private fun notification(mode: Mode): Notification {
        val canal = NotificationChannel("actif", "Son coupé", NotificationManager.IMPORTANCE_LOW)
        canal.description = "Affichée tant que le son part dans le néant."
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        val ouvrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val arreter = PendingIntent.getService(
            this, 1, Intent(this, NeantService::class.java).setAction(ARRETER), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, canal.id)
            .setSmallIcon(R.drawable.ic_neant)
            .setColor(0xFFFF9A5C.toInt())
            .setContentTitle("Le son part dans le néant")
            .setContentText(
                if (mode == Mode.NEANT) "Mode Néant · l'enregistreur l'entend toujours"
                else "Mode Simple · l'enregistreur l'entend toujours",
            )
            .setContentIntent(ouvrir)
            .setOngoing(true)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_neant), "Rétablir le son", arreter,
                ).build(),
            )
            .build()
    }

    companion object {
        private const val ARRETER = "arreter"

        fun allumer(c: Context) {
            c.startForegroundService(Intent(c, NeantService::class.java))
        }

        fun eteindre(c: Context) {
            c.stopService(Intent(c, NeantService::class.java))
        }

        fun basculer(c: Context) =
            if (Etat.situation.value.phase == Phase.ETEINT) allumer(c) else eteindre(c)
    }
}
