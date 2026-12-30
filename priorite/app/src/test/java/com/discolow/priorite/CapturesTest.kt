package com.discolow.priorite

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.discolow.priorite.coeur.Branche
import com.discolow.priorite.coeur.Niveau
import com.discolow.priorite.coeur.Prochain
import com.discolow.priorite.coeur.Verdict
import com.discolow.priorite.conduite.Bulle
import com.discolow.priorite.conduite.ConduiteService
import com.discolow.priorite.conduite.Etat
import com.discolow.priorite.conduite.Phase
import com.discolow.priorite.donnees.Passage
import com.discolow.priorite.donnees.Preparation
import com.discolow.priorite.donnees.Reglages
import com.discolow.priorite.donnees.Trajet
import com.discolow.priorite.ui.AVERTISSEMENT
import com.discolow.priorite.ui.Actions
import com.discolow.priorite.ui.Appli
import com.discolow.priorite.ui.ContenuPopup
import com.discolow.priorite.ui.Ecran
import com.discolow.priorite.ui.Fond
import com.discolow.priorite.ui.Message
import com.discolow.priorite.ui.TITRE_AVERTISSEMENT
import com.discolow.priorite.ui.Theme
import com.discolow.priorite.ui.Vue
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Duration

/** Affiche chaque écran et l'enregistre dans app/build/captures. */
@RunWith(RobolectricTestRunner::class)
class CapturesTest {
    private object Rien : Actions {
        override fun aller(e: Ecran) {}
        override fun demarrer() {}
        override fun arreter() {}
        override fun regler(changer: (Reglages) -> Reglages) {}
        override fun juger(p: Passage, avis: Boolean?) {}
        override fun oublierCorrections() {}
        override fun autoriserBulle() {}
        override fun ouvrirReglagesGps() {}
        override fun preparerZone() {}
        override fun arreterPreparation() {}
        override fun montrer(m: Message?) {}
        override fun accepter(m: Message) {}
    }

    private val verdict = Verdict(
        1, 47.39, 0.69, Niveau.PROBABLE, false, "Rue Diderot", "Rue des Ursulines",
        listOf(Branche(-3f, false), Branche(84f, true), Branche(-90f, false)), "1/0",
    )
    private val passages = listOf(
        Passage("1/0", "Rue Diderot", "Rue des Ursulines", false, Niveau.PROBABLE, 1_790_000_000_000, true),
        Passage("2/0", "Rue Lavoisier", "Rue Albert Thomas", false, Niveau.PROBABLE, 1_790_000_090_000),
        Passage("3/0", "Rue de Boisdenier", "Rue des Prébendes", true, Niveau.POSSIBLE, 1_790_000_200_000, false),
    )
    private val trajet = Trajet(1_790_000_000_000, 1_790_000_900_000, 6_400, passages)

    /** Sans cela, le temps n'avance pas entre deux images et les animations infinies bloquent le test. */
    @Before fun horloge() {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
    }

    private fun enregistrer(nom: String, vue: View) {
        val image = Bitmap.createBitmap(vue.width, vue.height, Bitmap.Config.ARGB_8888)
        vue.draw(Canvas(image))
        val f = File("build/captures/$nom.png").apply { parentFile!!.mkdirs() }
        f.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val couleurs = buildSet {
            for (y in 0 until image.height step 7) for (x in 0 until image.width step 7) add(image.getPixel(x, y))
        }
        assertTrue("écran vide : $nom", couleurs.size > 20)
    }

    private fun montrer(nom: String, v: Vue) = afficher(nom) { Appli(v, Rien) }

    private fun afficher(nom: String, contenu: @Composable () -> Unit) {
        val pilote = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activite = pilote.get()
        activite.setContent(content = contenu)
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofSeconds(2))
        enregistrer(nom, activite.window.decorView)
        pilote.pause().stop().destroy() // sinon ses animations tournent encore pendant le test suivant
    }

    @Test fun accueil() = montrer("accueil", Vue(trajet = trajet, bulleAutorisee = false))
    @Test fun avertissement() = afficher("avertissement") {
        // Robolectric ne dessine pas les fenêtres surgissantes : on affiche leur contenu seul.
        CompositionLocalProvider(LocalInspectionMode provides true) {
            Theme {
                Box(Modifier.fillMaxSize().background(Fond).padding(24.dp), Alignment.Center) {
                    ContenuPopup(TITRE_AVERTISSEMENT, AVERTISSEMENT, "J'ai compris", {}, {}, null, true)
                }
            }
        }
    }
    @Test fun trajet() = montrer("trajet", Vue(Ecran.TRAJET, trajet = trajet))
    @Test fun aide() = montrer("aide", Vue(Ecran.AIDE))

    @Test fun reglages() {
        RuntimeEnvironment.setQualifiers("+h1500dp")
        montrer("reglages", Vue(Ecran.REGLAGES, cartes = 14 to 2_300_000L, corrections = 1, preparation = Preparation.Avance(9, 25)))
    }

    @Test fun surveille() = montrer(
        "surveille", Vue(Ecran.CONDUITE, Etat(Phase.PRET, "Rue Diderot", 42, Prochain(verdict, 118.0))),
    )

    @Test fun alerte() = montrer(
        "alerte", Vue(Ecran.CONDUITE, Etat(Phase.PRET, "Rue Diderot", 38, Prochain(verdict, 41.0), verdict)),
    )

    @Test fun carteAbsente() = montrer("carte_absente", Vue(Ecran.CONDUITE, Etat(Phase.CARTE_ABSENTE)))

    @Test fun paysage() {
        RuntimeEnvironment.setQualifiers("w915dp-h412dp-land")
        montrer("paysage", Vue(Ecran.CONDUITE, Etat(Phase.PRET, "Rue Diderot", 38, Prochain(verdict, 41.0), verdict)))
    }

    @Test fun bulle() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val v = Bulle.Vue(a).apply { changer(false, 52) }
        val d = a.resources.displayMetrics.density
        a.setContentView(FrameLayout(a).apply { addView(v, (300 * d).toInt(), (104 * d).toInt()) })
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(400))
        enregistrer("bulle", v)
    }

    @Test fun notification() {
        val a = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        dessiner(a, "notification", ConduiteService.notificationConduite(a, "Je surveille les carrefours", null))
        dessiner(a, "notification_alerte", ConduiteService.notificationAlerte(a, false, 52, null))
    }

    private fun dessiner(c: Context, nom: String, n: Notification) {
        val vue = Notification.Builder.recoverBuilder(c, n).createBigContentView().apply(c, FrameLayout(c))
        vue.setBackgroundColor(Color.WHITE)
        val l = (380 * c.resources.displayMetrics.density).toInt()
        vue.measure(View.MeasureSpec.makeMeasureSpec(l, View.MeasureSpec.EXACTLY), 0)
        vue.layout(0, 0, vue.measuredWidth, vue.measuredHeight)
        enregistrer(nom, vue)
    }
}
