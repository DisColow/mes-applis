package com.discolow.neant

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import com.discolow.neant.son.Erreur
import com.discolow.neant.son.EtatShizuku
import com.discolow.neant.son.Mode
import com.discolow.neant.son.Phase
import com.discolow.neant.son.Probleme
import com.discolow.neant.son.Situation
import com.discolow.neant.ui.Actions
import com.discolow.neant.ui.Appli
import com.discolow.neant.ui.Page
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Duration

/** Affiche chaque écran et l'enregistre dans app/build/apercus. */
@RunWith(RobolectricTestRunner::class)
class InterfaceTest {
    private object Rien : Actions {
        override fun basculer() {}
        override fun choisir(mode: Mode) {}
        override fun aller(page: Page) {}
        override fun sonEssai() {}
        override fun fermerErreur() {}
        override fun obtenirShizuku() {}
        override fun ouvrirShizuku() {}
        override fun autoriserShizuku() {}
    }

    private fun montrer(nom: String, page: Page, s: Situation, mode: Mode, shizuku: EtatShizuku) {
        val activite = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activite.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                Appli(page, s, mode, shizuku, false, Rien)
            }
        }
        ShadowLooper.idleMainLooper()
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofSeconds(2))
        val vue = (if (s.erreur != null) ShadowDialog.getLatestDialog().window!! else activite.window).decorView
        val image = Bitmap.createBitmap(vue.width, vue.height, Bitmap.Config.ARGB_8888)
        vue.draw(Canvas(image))
        val fichier = File("build/apercus/$nom.png").apply { parentFile!!.mkdirs() }
        fichier.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val couleurs = buildSet {
            for (y in 0 until image.height step 23) for (x in 0 until image.width step 23) add(image.getPixel(x, y))
        }
        assertTrue("écran vide : $nom", couleurs.size > 100)
    }

    @Test fun accueilEteint() =
        montrer("accueil", Page.ACCUEIL, Situation(), Mode.SIMPLE, EtatShizuku.ABSENT)

    @Test fun accueilActif() =
        montrer("actif", Page.ACCUEIL, Situation(Phase.ACTIF), Mode.NEANT, EtatShizuku.PRET)

    @Test fun aide() = montrer("aide", Page.AIDE, Situation(Phase.ACTIF), Mode.SIMPLE, EtatShizuku.ABSENT)

    @Test fun shizuku() = montrer("shizuku", Page.SHIZUKU, Situation(), Mode.NEANT, EtatShizuku.ARRETE)

    @Test fun erreur() = montrer(
        "erreur", Page.ACCUEIL, Situation(erreur = Erreur(Probleme.SHIZUKU_ARRETE)), Mode.NEANT, EtatShizuku.ARRETE,
    )
}
