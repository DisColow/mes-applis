package com.discolow.sotaque.rappel

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.discolow.sotaque.R
import com.discolow.sotaque.coeur.Etat
import com.discolow.sotaque.coeur.Seance
import com.discolow.sotaque.coeur.Ze
import com.discolow.sotaque.donnees.Coffre
import com.discolow.sotaque.ui.MainActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Un rappel par jour, à l'heure choisie, et seulement si rien n'a été fait. Jamais de relance. */
class Rappel : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val e = Coffre.de(c).etat.value
        if (i.action == SONNER && e.reglages.rappel) {
            val jour = LocalDate.now().toEpochDay()
            if (e.jour(jour).etapes.isEmpty()) montrer(c, e, jour)
        }
        programmer(c, e) // aussi après un redémarrage, un changement d'heure ou une mise à jour
    }

    companion object {
        private const val SONNER = "com.discolow.sotaque.RAPPEL"
        private const val CANAL = "seance"
        private const val NUMERO = 1

        fun prochain(maintenant: LocalDateTime, heure: Int): LocalDateTime {
            val t = maintenant.toLocalDate().atTime(heure / 60, heure % 60)
            return if (t > maintenant) t else t.plusDays(1)
        }

        fun programmer(c: Context, e: Etat) {
            val alarmes = c.getSystemService(AlarmManager::class.java)
            val p = PendingIntent.getBroadcast(c, 0, Intent(c, Rappel::class.java).setAction(SONNER), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            alarmes.cancel(p)
            if (!e.reglages.rappel) return
            val t = prochain(LocalDateTime.now(), e.reglages.heure).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p)
        }

        fun notification(c: Context, e: Etat, jour: Long): Notification {
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CANAL, "Séance du jour", NotificationManager.IMPORTANCE_DEFAULT))
            val (titre, texte) = Ze.rappel(e, jour, Seance(Coffre.contenu(c)).revisions(e, jour).size)
            return Notification.Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_notif).setColor(0xFF1B4B9B.toInt())
                .setContentTitle(titre).setContentText(texte).setStyle(Notification.BigTextStyle().bigText(texte))
                .setContentIntent(PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true).build()
        }

        private fun montrer(c: Context, e: Etat, jour: Long) {
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            c.getSystemService(NotificationManager::class.java).notify(NUMERO, notification(c, e, jour))
        }

        fun effacer(c: Context) = c.getSystemService(NotificationManager::class.java).cancel(NUMERO)
    }
}
