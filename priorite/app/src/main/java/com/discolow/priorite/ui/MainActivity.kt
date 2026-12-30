package com.discolow.priorite.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.discolow.priorite.App
import com.discolow.priorite.coeur.Branche
import com.discolow.priorite.coeur.Niveau
import com.discolow.priorite.coeur.Prochain
import com.discolow.priorite.coeur.Verdict
import com.discolow.priorite.conduite.Alertes
import com.discolow.priorite.conduite.Conduite
import com.discolow.priorite.conduite.ConduiteService
import com.discolow.priorite.conduite.Etat
import com.discolow.priorite.conduite.Phase
import com.discolow.priorite.donnees.Passage
import com.discolow.priorite.donnees.Reglages
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity(), Actions {
    private val app get() = application as App
    private var ecran by mutableStateOf(Ecran.ACCUEIL)
    private var message by mutableStateOf<Message?>(null)
    private var bulleAutorisee by mutableStateOf(true)
    private var cartes by mutableStateOf(0 to 0L)
    private var devant = false
    private var exemple by mutableStateOf(Etat())

    private val demande = registerForActivityResult(RequestMultiplePermissions()) {
        if (positionPermise()) lancer() else message = Message.POSITION_REFUSEE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        ecran = savedInstanceState?.getString("ecran")?.let(Ecran::valueOf) ?: Ecran.ACCUEIL
        setContent {
            val etat by Conduite.etat.collectAsState()
            val reglages by app.memoire.reglages.collectAsState()
            val trajet by app.memoire.trajet.collectAsState()
            val fausses by app.memoire.fausses.collectAsState()
            val preparation by app.preparation.avance.collectAsState()
            LaunchedEffect(etat.phase == Phase.ARRET) {
                // Arrêt depuis la notification, ou automatique après une longue pause.
                if (etat.phase == Phase.ARRET && ecran == Ecran.CONDUITE) {
                    delay(600) // le service met un instant à démarrer
                    if (Conduite.etat.value.phase == Phase.ARRET) ecran = Ecran.ACCUEIL
                }
            }
            LaunchedEffect(ecran, preparation?.faits) { compterCartes() }
            LaunchedEffect(ecran) {
                signalerVisible()
                val actif = ecran == Ecran.CONDUITE || ecran == Ecran.ESSAI
                if (actif) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (ecran == Ecran.ESSAI) jouerExemple()
            }
            BackHandler(ecran != Ecran.ACCUEIL) { ecran = Ecran.ACCUEIL }
            Appli(
                Vue(
                    ecran, if (ecran == Ecran.ESSAI) exemple else etat, reglages, trajet, fausses.size,
                    bulleAutorisee, cartes, preparation, message,
                ),
                this,
            )
        }
    }

    /** Une fausse approche de 100 m, pour découvrir l'alerte à l'arrêt. */
    private suspend fun jouerExemple() {
        val v = Verdict(
            1, 0.0, 0.0, Niveau.PROBABLE, false, "Rue des Tilleuls", "Rue du Moulin",
            listOf(Branche(0f, false), Branche(90f, true), Branche(-90f, false)), "exemple",
        )
        exemple = Etat(Phase.PRET, v.rue, 40)
        val alertes = Alertes(this)
        try {
            delay(1_000)
            for (d in 110 downTo 0 step 11) {
                val pres = d <= 66
                exemple = Etat(Phase.PRET, v.rue, 40, Prochain(v, d.toDouble()), if (pres) v else null)
                if (d == 66) alertes.prevenir(app.memoire.reglages.value, false)
                delay(1_000)
            }
            delay(700)
            ecran = Ecran.ACCUEIL
        } finally {
            alertes.fermer()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (Conduite.etat.value.phase != Phase.ARRET) ecran = Ecran.CONDUITE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("ecran", ecran.name)
    }

    override fun onResume() {
        super.onResume()
        devant = true
        bulleAutorisee = Settings.canDrawOverlays(this)
        if (Conduite.etat.value.phase != Phase.ARRET && ecran == Ecran.ACCUEIL) ecran = Ecran.CONDUITE
        signalerVisible()
    }

    /** Sur une autre page que la conduite, c'est la bulle qui montre l'alerte. */
    private fun signalerVisible() {
        Conduite.visible = devant && ecran == Ecran.CONDUITE
    }

    override fun onPause() {
        devant = false
        signalerVisible()
        super.onPause()
    }

    private fun compterCartes() {
        cartes = app.cartes.nombre() to app.cartes.taille()
    }

    private fun positionPermise() =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun lancer() {
        message = null
        ConduiteService.demarrer(this)
        ecran = Ecran.CONDUITE
    }

    override fun aller(e: Ecran) {
        ecran = e
    }

    override fun demarrer() = when {
        !app.memoire.reglages.value.accueilli -> message = Message.AVERTISSEMENT
        !positionPermise() -> message = Message.POSITION
        else -> lancer()
    }

    override fun arreter() {
        if (ecran == Ecran.CONDUITE) ConduiteService.arreter(this)
        ecran = Ecran.ACCUEIL
    }

    override fun regler(changer: (Reglages) -> Reglages) = app.memoire.regler(changer)
    override fun juger(p: Passage, avis: Boolean?) = app.memoire.juger(p.cle, avis)
    override fun oublierCorrections() = app.memoire.oublierCorrections()
    override fun autoriserBulle() = ouvrir(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, paquet()))
    override fun ouvrirReglagesGps() = ouvrir(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    override fun arreterPreparation() = app.preparation.arreter()

    private fun paquet() = Uri.parse("package:$packageName")

    private fun ouvrir(i: Intent) {
        try {
            startActivity(i)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun preparerZone() {
        if (!positionPermise()) {
            message = Message.SANS_POSITION
            return
        }
        val lm = getSystemService(LocationManager::class.java)
        val ici: Location? = try {
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
        } catch (_: SecurityException) {
            null
        }
        if (ici == null) message = Message.SANS_POSITION else app.preparation.lancer(ici.latitude, ici.longitude)
    }

    override fun montrer(m: Message?) {
        message = m
    }

    override fun accepter(m: Message) {
        message = null
        when (m) {
            Message.AVERTISSEMENT -> {
                regler { it.copy(accueilli = true) }
                demarrer()
            }
            Message.POSITION -> demande.launch(
                listOfNotNull(
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION,
                    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null,
                ).toTypedArray(),
            )
            Message.POSITION_REFUSEE -> ouvrir(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, paquet()))
            Message.EFFACER_CARTES -> {
                app.cartes.effacer()
                compterCartes()
            }
            Message.SANS_POSITION -> {}
        }
    }
}
