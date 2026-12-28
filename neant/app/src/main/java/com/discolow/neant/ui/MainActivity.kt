package com.discolow.neant.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.discolow.neant.son.Etat
import com.discolow.neant.son.EtatShizuku
import com.discolow.neant.son.LienShizuku
import com.discolow.neant.son.Mode
import com.discolow.neant.son.NeantService
import com.discolow.neant.son.Phase
import com.discolow.neant.son.Reglages
import com.discolow.neant.son.SonEssai
import com.discolow.neant.son.VolumeCoupe
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity(), Actions {
    private val reglages by lazy { Reglages(this) }
    private var page by mutableStateOf(Page.ACCUEIL)
    private var mode by mutableStateOf(Mode.SIMPLE)
    private var shizuku by mutableStateOf(EtatShizuku.ABSENT)
    private var essai by mutableStateOf(false)

    private val present = Shizuku.OnBinderReceivedListener { relireShizuku() }
    private val parti = Shizuku.OnBinderDeadListener { relireShizuku() }
    private val reponse = Shizuku.OnRequestPermissionResultListener { _, _ -> relireShizuku() }

    // Refusée ou non, l'appli marche : sans elle, il manque juste la notification.
    private val demandeNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        NeantService.allumer(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(transparent, transparent)
        mode = reglages.mode
        savedInstanceState?.getString("page")?.let { page = Page.valueOf(it) }
        // L'appli a été tuée avec le volume coupé : on le rend.
        if (Etat.situation.value.phase == Phase.ETEINT) VolumeCoupe(this).rendre()

        Shizuku.addBinderReceivedListenerSticky(present)
        Shizuku.addBinderDeadListener(parti)
        Shizuku.addRequestPermissionResultListener(reponse)

        setContent {
            val situation by Etat.situation.collectAsState()
            BackHandler(page != Page.ACCUEIL) { page = Page.ACCUEIL }
            Appli(page, situation, mode, shizuku, essai, this)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("page", page.name)
    }

    override fun onResume() {
        super.onResume()
        relireShizuku()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(present)
        Shizuku.removeBinderDeadListener(parti)
        Shizuku.removeRequestPermissionResultListener(reponse)
        super.onDestroy()
    }

    private fun relireShizuku() = runOnUiThread { shizuku = LienShizuku.etat(this) }

    override fun basculer() {
        val eteint = Etat.situation.value.phase == Phase.ETEINT
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (eteint && manque(permission)) demandeNotif.launch(permission)
        else NeantService.basculer(this)
    }

    private fun manque(permission: String) =
        checkSelfPermission(permission) != android.content.pm.PackageManager.PERMISSION_GRANTED

    override fun choisir(mode: Mode) {
        if (mode == this.mode) return
        this.mode = mode
        reglages.mode = mode
        // Déjà actif : on passe d'un mode à l'autre sans repasser par l'accueil.
        if (Etat.situation.value.phase != Phase.ETEINT) NeantService.allumer(this)
    }

    override fun aller(page: Page) {
        this.page = page
    }

    override fun sonEssai() {
        if (essai) return
        essai = true
        lifecycleScope.launch {
            try {
                SonEssai.jouer()
            } finally {
                essai = false
            }
        }
    }

    override fun fermerErreur() {
        Etat.situation.value = Etat.situation.value.copy(erreur = null)
    }

    override fun obtenirShizuku() {
        try {
            ouvrir("market://details?id=${LienShizuku.PAQUET}")
        } catch (e: ActivityNotFoundException) {
            runCatching { ouvrir("https://shizuku.rikka.app/download/") }
        }
    }

    private fun ouvrir(lien: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lien)))

    override fun ouvrirShizuku() {
        packageManager.getLaunchIntentForPackage(LienShizuku.PAQUET)?.let(::startActivity)
    }

    override fun autoriserShizuku() {
        if (!Shizuku.pingBinder()) return relireShizuku()
        // Refusé définitivement : Shizuku ne repose plus la question, il faut passer par son écran.
        if (Shizuku.shouldShowRequestPermissionRationale()) ouvrirShizuku() else Shizuku.requestPermission(1)
    }
}
