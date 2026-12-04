package com.discolow.pilote.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenAndSafetyTest {

    private val screen = ScreenState(
        "WhatsApp", "com.whatsapp", 1080, 2400,
        listOf(
            UiElement(1, "Rechercher", UiElement.Kind.BUTTON, 900, 100, 1000, 200, clickable = true),
            UiElement(2, "", UiElement.Kind.FIELD, 50, 2200, 900, 2300, editable = true, focused = true, hint = "Message"),
            UiElement(3, "Envoyer", UiElement.Kind.BUTTON, 950, 2200, 1050, 2300, clickable = true),
            UiElement(4, "Mode avion", UiElement.Kind.SWITCH, 0, 400, 1080, 500, clickable = true, checked = false),
        ),
        keyboardOpen = true,
    )

    @Test fun descriptionLisible() {
        val d = screen.describe()
        assertTrue(d, d.contains("Appli au premier plan : WhatsApp"))
        assertTrue(d, d.contains("[1] bouton « Rechercher » (950,150)"))
        assertTrue(d, d.contains("[2] champ (vide, indication « Message ») (curseur ici)"))
        assertTrue(d, d.contains("[4] interrupteur « Mode avion » ☐non coché"))
        assertTrue(d, d.contains("clavier ouvert"))
    }

    @Test fun descriptionAction() {
        val label: (Int) -> String? = { screen.element(it)?.label?.takeIf { l -> l.isNotBlank() } }
        assertEquals("Toucher « Envoyer »", Action.Tap(3, null, null).describe(label))
        assertEquals("Écrire « coucou » dans l'élément 2 et valider", Action.Type(2, "coucou", true).describe(label))
    }

    @Test fun actionsSensibles() {
        assertNotNull(Safety.reason(Action.Tap(3, null, null), screen))
        assertNull(Safety.reason(Action.Tap(1, null, null), screen))
        assertNull(Safety.reason(Action.Tap(4, null, null), screen))
        val pay = screen.copy(elements = listOf(UiElement(1, "Payer 49,90 €", UiElement.Kind.BUTTON, 0, 0, 10, 10, clickable = true)))
        assertNotNull(Safety.reason(Action.Tap(1, null, null), pay))
        val del = screen.copy(elements = listOf(UiElement(1, "Supprimer définitivement", UiElement.Kind.BUTTON, 0, 0, 10, 10, clickable = true)))
        assertNotNull(Safety.reason(Action.LongPress(1, null, null), del))
        // « Envoyé » (déjà fait) ou « Commentaires » ne doivent pas déclencher de faux positifs sur des mots plus longs.
        val calm = screen.copy(elements = listOf(UiElement(1, "Applications récentes", UiElement.Kind.BUTTON, 0, 0, 10, 10, clickable = true)))
        assertNull(Safety.reason(Action.Tap(1, null, null), calm))
    }

    @Test fun promptContientTout() {
        val p = Prompts.step("Écris à Marie", List(20) { "action $it" }, screen, hasImage = true, imageScale = 0.5f)
        assertTrue(p.contains("OBJECTIF : Écris à Marie"))
        assertTrue(p.contains("(… 5 actions plus anciennes)"))
        assertTrue(p.contains("6. action 5"))
        assertTrue(p.contains("écran réel (1080×2400)"))
    }

    @Test fun signatureChangeAvecLEcran() {
        val other = screen.copy(elements = screen.elements.drop(1))
        assertTrue(screen.signature() != other.signature())
        assertEquals(screen.signature(), screen.copy().signature())
    }
}
