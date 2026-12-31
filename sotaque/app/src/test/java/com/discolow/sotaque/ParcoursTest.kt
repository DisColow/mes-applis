package com.discolow.sotaque

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import android.app.NotificationManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.discolow.sotaque.coeur.*
import com.discolow.sotaque.donnees.Coffre
import com.discolow.sotaque.rappel.Rappel
import com.discolow.sotaque.ui.*
import com.discolow.sotaque.voix.EtatVoix
import com.discolow.sotaque.voix.InfoVoix
import com.discolow.sotaque.voix.estDuPortugal
import com.discolow.sotaque.voix.moteurCroyable
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

/** Touche les vrais boutons, du premier lancement à la fin d'une étape. */
@RunWith(RobolectricTestRunner::class)
class ParcoursTest {
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun ouvrir(e: Etat): Modele {
        Coffre.de(app).changer { e }
        val m = Modele(app)
        m.voix.info.value = InfoVoix(EtatVoix.ABSENTE)
        r.setContent { Theme { Appli(m) } }
        return m
    }
    private fun toucher(t: String) { r.onNode(hasText(t, substring = true) and hasClickAction()).performClick(); r.waitForIdle() }

    @Test fun `du premier lancement aux premieres phrases`() {
        val m = ouvrir(Etat())
        repeat(4) { toucher("Continuer") }
        toucher("Vamos!")
        toucher("Commencer")
        toucher("C'est parti")
        var tours = 0
        // Cinq phrases à découvrir, puis à retrouver dans les deux sens, dont une ratée.
        while (m.etat.value.jour(m.aujourdhui).etapes.isEmpty() && tours++ < 60) {
            val decouvre = r.onAllNodesWithText("Je l'ai répétée à voix haute").fetchSemanticsNodes().isNotEmpty()
            if (decouvre) toucher("Je l'ai répétée") else {
                if (r.onAllNodesWithText("Montrer la réponse").fetchSemanticsNodes().isNotEmpty()) toucher("Montrer la réponse") else toucher("Je l'ai dit à voix haute")
                toucher(if (tours == 8) "Raté" else "Bien")
            }
        }
        val e = m.etat.value
        assertEquals(setOf(Etape.NOUVEAU), e.jour(m.aujourdhui).etapes)
        assertEquals(5, e.jour(m.aujourdhui).nouvelles)
        assertEquals(10, e.cartes.size)
        toucher("M'arrêter là")
        r.onNodeWithText("Ta séance").assertExists()
        assertEquals(e, Etat.lire(e.ecrire()))
    }

    @Test fun `ecrire la reponse la fait corriger`() {
        val p = contenu.phrases[0]
        val j = LocalDate.now().toEpochDay()
        var e = Etat(reglages = Reglages(true))
        e = e.noter(Carte(p.id, Sens.COMPRENDRE), Note.FACILE, j - 5).noter(Carte(p.id, Sens.DIRE), Note.BIEN, j - 5)
        val m = ouvrir(e)
        m.aller(Ecran.Atelier(Etape.RAPPEL)); r.waitForIdle()
        toucher("C'est parti")
        r.onNode(hasSetTextAction()).performTextInput("ola")
        toucher("Vérifier")
        r.onNodeWithText("Juste, aux accents près").assertExists()
        toucher("Bien")
        assertEquals(1, m.etat.value.jour(j).reussies)
    }

    @Test fun `sans voix du Portugal, le dialogue se lit et ses questions comptent`() {
        val m = ouvrir(Etat(reglages = Reglages(true)))
        m.aller(Ecran.Scene(0)); r.waitForIdle()
        toucher("Voir si j'ai compris")
        contenu.lecons[0].dialogue.questions.forEach { q -> r.onNodeWithText(q.bonne).performScrollTo().performClick() }
        toucher("Terminer")
        assertTrue(0 in m.etat.value.dialogues)
    }

    @Test fun `la voix bresilienne est refusee`() {
        assertTrue(estDuPortugal(Locale.forLanguageTag("pt-PT")))
        assertTrue(estDuPortugal(Locale("por", "PRT")))
        assertFalse(estDuPortugal(Locale.forLanguageTag("pt-BR")))
        assertFalse(estDuPortugal(Locale("pt")))
        assertFalse(estDuPortugal(null))
        // Le moteur dit « disponible » alors que la voix n'est pas installée, ou qu'il n'a que la brésilienne.
        assertFalse(moteurCroyable(listOf(Locale.forLanguageTag("pt-PT")), 1))
        assertFalse(moteurCroyable(listOf(Locale.forLanguageTag("pt-BR"), Locale.FRANCE), 1))
        assertFalse(moteurCroyable(emptyList(), 0))
        assertTrue(moteurCroyable(emptyList(), 1))
    }

    @Test fun `le rappel sonne une fois et se tait si la seance est faite`() {
        val j = LocalDate.now().toEpochDay()
        val nm = shadowOf(app.getSystemService(NotificationManager::class.java))
        val am = shadowOf(app.getSystemService(AlarmManager::class.java))
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val sonner = Intent(app, Rappel::class.java).setAction("com.discolow.sotaque.RAPPEL")
        Coffre.de(app).changer { Etat(reglages = Reglages(true, rappel = true)).changerJour(j) { it.copy(etapes = setOf(Etape.RAPPEL)) } }
        Rappel().onReceive(app, sonner)
        assertEquals(0, nm.size())
        assertEquals(1, am.scheduledAlarms.size)
        Coffre.de(app).changer { Etat(reglages = Reglages(true, rappel = true)) }
        Rappel().onReceive(app, sonner)
        assertEquals(1, nm.size())
        Coffre.de(app).changer { Etat(reglages = Reglages(true)) }
        Rappel.programmer(app, Coffre.de(app).etat.value)
        assertEquals(0, am.scheduledAlarms.size)
        val t = LocalDateTime.of(2027, 1, 5, 8, 30)
        assertEquals(t.plusDays(1), Rappel.prochain(t, 8 * 60 + 30))
        assertEquals(t, Rappel.prochain(t.minusMinutes(1), 8 * 60 + 30))
    }
}
