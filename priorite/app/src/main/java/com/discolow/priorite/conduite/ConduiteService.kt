package com.discolow.priorite.conduite

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.discolow.priorite.App
import com.discolow.priorite.R
import com.discolow.priorite.coeur.Lecture
import com.discolow.priorite.coeur.Morceau
import com.discolow.priorite.coeur.Position
import com.discolow.priorite.coeur.Reseau
import com.discolow.priorite.coeur.Suivi
import com.discolow.priorite.donnees.Carre
import com.discolow.priorite.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.roundToInt

/** Suit la voiture au GPS, même écran éteint ou avec une autre appli devant. */
class ConduiteService : Service(), LocationListener {
    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val positions = Channel<Position>(Channel.CONFLATED)
    private val app get() = application as App
    private lateinit var alertes: Alertes
    private lateinit var bulle: Bulle
    private var demarre = false

    // Tout ce qui suit n'est touché que par le fil principal.
    private val morceaux = HashMap<Carre, Morceau>()
    private var reseau: Reseau? = null
    private var chargement: Job? = null
    private var autour: List<Carre> = emptyList()
    private var echec = false
    private var carteSignalee = false
    private var metres = 0f
    private var derniere: Location? = null
    private var dernierMouvement = 0L
    private var finAlerte = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ARRETER) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (demarre) return START_NOT_STICKY
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return START_NOT_STICKY
        }
        demarre = true
        creerCanaux()
        val n = notification("Recherche du GPS…")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(ID, n)
        }
        alertes = Alertes(this)
        bulle = Bulle(this)
        app.memoire.commencer()
        dernierMouvement = SystemClock.elapsedRealtime()
        Conduite.etat.value = Etat(Phase.RECHERCHE_GPS)
        ecouterGps()
        portee.launch { suivre() }
        portee.launch { surveiller() }
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission") // vérifiée dans onStartCommand
    private fun ecouterGps() {
        val lm = getSystemService(LocationManager::class.java)
        if (LocationManager.GPS_PROVIDER !in lm.allProviders) {
            phase(Phase.GPS_COUPE)
            return
        }
        lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, mainLooper)
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) phase(Phase.GPS_COUPE)
    }

    override fun onLocationChanged(l: Location) {
        derniere?.let { if (l.hasSpeed() && l.speed > 1) metres += it.distanceTo(l).coerceAtMost(200f) }
        val vitesse = if (l.hasSpeed()) l.speed.toDouble() else {
            derniere?.let { a ->
                val s = (l.elapsedRealtimeNanos - a.elapsedRealtimeNanos) / 1e9
                if (s > 0) a.distanceTo(l) / s else 0.0
            } ?: 0.0
        }
        derniere = l
        if (vitesse > 2) dernierMouvement = SystemClock.elapsedRealtime()
        positions.trySend(
            Position(
                l.latitude, l.longitude, vitesse, if (l.hasBearing()) l.bearing.toDouble() else null, l.time,
                if (l.hasAccuracy()) l.accuracy.toDouble() else 20.0,
            ),
        )
    }

    override fun onProviderDisabled(provider: String) = phase(Phase.GPS_COUPE)
    override fun onProviderEnabled(provider: String) = phase(Phase.RECHERCHE_GPS)

    @Deprecated("Encore appelé par Android 9 et moins")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    private fun phase(p: Phase) {
        Conduite.etat.update { it.copy(phase = p, prochain = null, alerte = null) }
        bulle.cacher()
        actualiser()
    }

    private suspend fun suivre() {
        val suivi = Suivi()
        for (p in positions) {
            preparerCarte(p)
            val r = reseau
            val ici = Carre.de(p.lat, p.lon)
            if (r == null || ici !in morceaux) {
                val absente = echec
                phase(if (absente) Phase.CARTE_ABSENTE else Phase.CARTE_EN_COURS)
                // Le silence ne doit jamais passer pour « pas de priorité à droite ».
                if (absente && !carteSignalee) {
                    carteSignalee = true
                    alertes.annoncer(app.memoire.reglages.value, "Carte indisponible, pas d'alerte pour l'instant")
                }
                continue
            }
            carteSignalee = false
            val options = app.memoire.options()
            appliquer(p, withContext(Dispatchers.Default) { suivi.lire(r, p, options) })
        }
    }

    private fun appliquer(p: Position, l: Lecture) {
        val reglages = app.memoire.reglages.value
        val avant = Conduite.etat.value
        val v = l.prochain?.verdict
        if (l.alerter && v != null) {
            Log.i("Priorite", "ALERTE ${v.cle} ${v.niveau} a ${l.prochain.distance.roundToInt()} m")
            alertes.prevenir(reglages, v.velo)
            app.memoire.noter(v)
            finAlerte = SystemClock.elapsedRealtime() + 2_500
        }
        val alerte = when {
            l.alerter -> v
            avant.alerte == null -> null
            v?.noeud == avant.alerte.noeud -> v
            SystemClock.elapsedRealtime() < finAlerte -> avant.alerte
            else -> null
        }
        Conduite.etat.value = Etat(
            phase = when {
                p.precision > 50 -> Phase.RECHERCHE_GPS
                l.rue == null && p.vitesse > 1.5 -> Phase.HORS_ROUTE
                else -> Phase.PRET
            },
            rue = l.rue ?: "",
            vitesse = (p.vitesse * 3.6).roundToInt(),
            prochain = l.prochain,
            alerte = alerte,
            signales = avant.signales + if (l.alerter) 1 else 0,
        )
        if (alerte != null && reglages.bulle && !Conduite.visible) {
            bulle.montrer(alerte.velo, if (v?.noeud == alerte.noeud) l.prochain.distance.roundToInt() else 0)
        } else {
            bulle.cacher()
        }
        if (l.alerter && !Conduite.visible && !(reglages.bulle && Settings.canDrawOverlays(this))) {
            surgir(v!!.velo, l.prochain.distance.roundToInt())
        }
        if (alerte == null && avant.alerte != null) getSystemService(NotificationManager::class.java).cancel(ID_ALERTE)
        actualiser()
    }

    /** Garde en mémoire le carré où l'on roule et ses voisins, en téléchargeant ceux qui manquent. */
    private fun preparerCarte(p: Position) {
        val voulus = Carre.autour(p.lat, p.lon)
        if (voulus.toSet() == autour.toSet() && chargement?.isActive == true) return
        if (voulus.all { it in morceaux } && voulus.toSet() == autour.toSet()) return
        autour = voulus
        chargement?.cancel()
        chargement = portee.launch {
            morceaux.keys.retainAll(voulus.toSet())
            val anciennes = ArrayList<Carre>()
            for (c in voulus) if (c !in morceaux) {
                val m = withContext(Dispatchers.IO) { app.cartes.lire(c) } ?: continue
                morceaux[c] = m
                if (app.cartes.perimee(c)) anciennes += c
            }
            assembler()
            var attente = 3_000L
            while (isActive) {
                val manquants = voulus.filter { it !in morceaux }
                if (manquants.isEmpty()) break
                try {
                    morceaux[manquants.first()] = app.cartes.telecharger(manquants.first())
                    echec = false
                    attente = 3_000L
                    assembler()
                } catch (_: IOException) {
                    echec = true
                    delay(attente)
                    attente = (attente * 2).coerceAtMost(60_000)
                }
            }
            for (c in anciennes) try {
                morceaux[c] = app.cartes.telecharger(c)
                assembler()
            } catch (_: IOException) {
                break // l'ancienne carte fait encore l'affaire
            }
        }
    }

    private suspend fun assembler() {
        val copie = morceaux.values.toList()
        reseau = withContext(Dispatchers.Default) { Reseau(copie) }
    }

    /** Coupe tout seul après une demi-heure sans rouler, pour ménager la batterie. */
    private suspend fun surveiller() {
        while (true) {
            delay(60_000)
            if (SystemClock.elapsedRealtime() - dernierMouvement > 30 * 60_000L) stopSelf()
        }
    }

    override fun onDestroy() {
        portee.cancel()
        if (demarre) {
            getSystemService(LocationManager::class.java).removeUpdates(this)
            alertes.fermer()
            bulle.fermer()
            app.memoire.terminer(metres.roundToInt())
            getSystemService(NotificationManager::class.java).cancel(ID_ALERTE)
        }
        Conduite.etat.value = Etat()
        super.onDestroy()
    }

    private var affiche = ""

    private fun actualiser() {
        val texte = resume(Conduite.etat.value)
        if (texte == affiche) return
        affiche = texte
        getSystemService(NotificationManager::class.java).notify(ID, notification(texte))
    }

    private fun creerCanaux() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Conduite en cours", NotificationManager.IMPORTANCE_LOW),
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_ALERTE, "Priorité à droite", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null) // la voix ou le carillon de l'appli suffit
                enableVibration(false)
            },
        )
    }

    private fun ouvrir() = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notification(texte: String): Notification = notificationConduite(this, texte, ouvrir())

    private fun surgir(velo: Boolean, distance: Int) {
        getSystemService(NotificationManager::class.java)
            .notify(ID_ALERTE, notificationAlerte(this, velo, distance, ouvrir()))
    }

    companion object {
        const val CANAL = "conduite"
        const val CANAL_ALERTE = "alerte"
        private const val ARRETER = "arreter"
        private const val ID = 1
        private const val ID_ALERTE = 2

        fun demarrer(c: Context) {
            c.startForegroundService(Intent(c, ConduiteService::class.java))
        }

        fun arreter(c: Context) {
            c.stopService(Intent(c, ConduiteService::class.java))
        }

        fun resume(e: Etat) = when (e.phase) {
            Phase.ARRET -> ""
            Phase.RECHERCHE_GPS -> "Recherche du GPS…"
            Phase.GPS_COUPE -> "La localisation est coupée : pas d'alerte"
            Phase.CARTE_EN_COURS -> "Téléchargement de la carte…"
            Phase.CARTE_ABSENTE -> "Carte indisponible ici : pas d'alerte"
            Phase.HORS_ROUTE -> "Route inconnue de la carte : pas d'alerte"
            Phase.PRET -> if (e.alerte != null) "Priorité à droite !" else "Je surveille les carrefours"
        }

        fun notificationConduite(c: Context, texte: String, ouvrir: PendingIntent?): Notification {
            val stop = PendingIntent.getService(
                c, 1, Intent(c, ConduiteService::class.java).setAction(ARRETER), PendingIntent.FLAG_IMMUTABLE,
            )
            return Notification.Builder(c, CANAL).setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFFE2232A.toInt())
                .setContentTitle("Conduite en cours").setContentText(texte).setOngoing(true)
                .setOnlyAlertOnce(true).setContentIntent(ouvrir)
                .addAction(Notification.Action.Builder(null, "Arrêter", stop).build())
                .apply { if (Build.VERSION.SDK_INT >= 31) setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE) }
                .build()
        }

        fun notificationAlerte(c: Context, velo: Boolean, distance: Int, ouvrir: PendingIntent?): Notification =
            Notification.Builder(c, CANAL_ALERTE).setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFFE2232A.toInt()).setCategory(Notification.CATEGORY_NAVIGATION)
                .setContentTitle(if (velo) "Vélos à droite" else "Priorité à droite")
                .setContentText(proximite(distance).replaceFirstChar { it.uppercase() })
                .setContentIntent(ouvrir).setAutoCancel(true).setTimeoutAfter(8_000).build()
    }
}
