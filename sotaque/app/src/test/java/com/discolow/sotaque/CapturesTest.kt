package com.discolow.sotaque

import android.app.Application
import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.discolow.sotaque.coeur.*
import com.discolow.sotaque.donnees.Coffre
import com.discolow.sotaque.rappel.Rappel
import com.discolow.sotaque.ui.*
import com.discolow.sotaque.voix.EtatVoix
import com.discolow.sotaque.voix.InfoVoix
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

/** Affiche chaque écran et l'enregistre dans app/build/captures : c'est de là que viennent les images du README. */
@RunWith(RobolectricTestRunner::class)
class CapturesTest {
    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Before fun horloge() {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
    }

    /** Quelqu'un qui pratique depuis trois semaines. */
    private fun habitue(j: Long): Etat {
        var e = Etat(reglages = Reglages(true, "Léa", Raison.PROCHES, 20, "le café du matin", true))
        for (d in 0..20) if (d % 6 != 4) {
            val jour = j - 21 + d
            contenu.phrases.drop(d * 3).take(3).forEach { p -> Sens.entries.forEach { e = e.noter(Carte(p.id, it), Note.BIEN, jour) } }
            Seance(contenu).dues(e, jour).forEachIndexed { i, c -> e = e.noter(c, if (i % 9 == 8) Note.RATE else Note.BIEN, jour) }
            e = e.changerJour(jour) { it.copy(secondes = 500 + d * 41, nouvelles = 3, etapes = Etape.entries.filterIndexed { i, _ -> (i + d) % 3 != 0 }.toSet()) }
        }
        return e.copy(oreille = mapOf("nez" to Oreille(40, 33), "ouvert" to Oreille(24, 15), "avale" to Oreille(24, 19)), lus = setOf("rappel", "espacer"), dialogues = mapOf(0 to j - 15, 1 to j - 9))
    }

    private fun modele(e: Etat? = null, voix: EtatVoix = EtatVoix.PRETE): Modele {
        val m = Modele(app)
        Coffre.de(app).changer { e ?: habitue(m.aujourdhui) }
        m.voix.info.value = InfoVoix(voix, if (voix == EtatVoix.PRETE) listOf("a", "b", "c", "d") else emptyList())
        return m
    }

    private fun enregistrer(nom: String, vue: View) {
        val image = Bitmap.createBitmap(vue.width, vue.height, Bitmap.Config.ARGB_8888)
        vue.draw(Canvas(image))
        val f = File("build/captures/$nom.png").apply { parentFile!!.mkdirs() }
        f.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val couleurs = buildSet { for (y in 0 until image.height step 7) for (x in 0 until image.width step 7) add(image.getPixel(x, y)) }
        assertTrue("écran vide : $nom", couleurs.size > 20)
    }

    private fun afficher(nom: String, sombre: Boolean = false, attente: Long = 2500, contenu: @Composable () -> Unit) {
        val pilote = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        pilote.get().setContent { CompositionLocalProvider(LocalInspectionMode provides true) { Theme(sombre) { androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = contenu) } } }
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(attente))
        enregistrer(nom, pilote.get().window.decorView)
        pilote.pause().stop().destroy()
    }
    private fun ecran(nom: String, x: Ecran, m: Modele = modele(), sombre: Boolean = false, attente: Long = 2500) {
        m.aller(x); afficher(nom, sombre, attente) { Appli(m) }
    }

    @Test fun bienvenue() { val m = modele(Etat()); for (p in 0..4) afficher("bienvenue$p") { Bienvenue(m, p) } }
    @Test fun voixAbsente() { val m = modele(Etat(), EtatVoix.ABSENTE); afficher("voix_absente") { Bienvenue(m, 4) } }
    @Test fun accueil() { val m = modele(); afficher("accueil") { EcranJour(m, 9) } }
    @Test fun accueilSombre() { val m = modele(); afficher("accueil_sombre", true) { EcranJour(m, 20) } }
    @Test fun accueilDebutant() = ecran("accueil_debutant", Ecran.Onglet.JOUR, modele(Etat(reglages = Reglages(true))))
    @Test fun confettis() { val m = modele(); m.fete = true; ecran("confettis", Ecran.Onglet.JOUR, m, attente = 1500) }
    @Test fun lecons() = ecran("lecons", Ecran.Onglet.LECONS)
    @Test fun lecon() = ecran("lecon", Ecran.DetailLecon(3))
    @Test fun coach() = ecran("coach", Ecran.Onglet.COACH)
    @Test fun progres() = ecran("progres", Ecran.Onglet.PROGRES)
    @Test fun progresLong() { RuntimeEnvironment.setQualifiers("+h2000dp"); ecran("progres_long", Ecran.Onglet.PROGRES) }
    @Test fun fiche() { RuntimeEnvironment.setQualifiers("+h1500dp"); ecran("fiche", Ecran.LireFiche("oreille")) }
    @Test fun idees() = ecran("idees", Ecran.Idees)
    @Test fun ressources() = ecran("ressources", Ecran.Ressources)
    @Test fun etudes() = ecran("etudes", Ecran.Etudes)
    @Test fun reperes() = ecran("reperes", Ecran.Reperes)
    @Test fun bresil() = ecran("bresil", Ecran.Bresil)
    @Test fun reglages() { RuntimeEnvironment.setQualifiers("+h2200dp"); ecran("reglages", Ecran.Reglages) }
    @Test fun oreille() = ecran("oreille", Ecran.Sons("ouvert"))
    @Test fun scene() { val m = modele(); afficher("scene0") { EcranScene(m, contenu.lecons[3], null) }; afficher("scene1") { EcranScene(m, contenu.lecons[3], null, 1) }; afficher("scene2") { EcranScene(m, contenu.lecons[3], null, 2) } }
    @Test fun ateliers() {
        for (x in Etape.entries) { val m = modele(); afficher("etape_${x.name.lowercase()}_0") { EcranAtelier(m, x) }; afficher("etape_${x.name.lowercase()}") { EcranAtelier(m, x, true) } }
    }
    @Test fun sombres() { val m = modele(); afficher("nouveau_sombre", true) { EcranAtelier(m, Etape.NOUVEAU, true) } }
    @Test fun petitEcranGrosseLettre() {
        RuntimeEnvironment.setQualifiers("w320dp-h568dp-xhdpi"); RuntimeEnvironment.setFontScale(1.3f)
        ecran("petit_accueil", Ecran.Onglet.JOUR); val m = modele(); afficher("petit_rappel") { EcranAtelier(m, Etape.RAPPEL, true) }
        ecran("petit_reglages", Ecran.Reglages)
    }
    // Robolectric ne dessine pas les fenêtres surgissantes : on affiche leur contenu seul.
    @Test fun popup() = afficher("popup") {
        val s = Methode.soucis[0]
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF4A505E)), Alignment.Center) {
            ContenuPopup(s.plainte, s.reponse, "Compris", {}, {}, null, Humeur.JOIE) { Gestes(s.gestes) }
        }
    }
}
