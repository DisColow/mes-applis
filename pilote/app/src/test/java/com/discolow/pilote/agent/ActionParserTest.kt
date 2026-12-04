package com.discolow.pilote.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionParserTest {

    @Test fun toucherParNumero() {
        assertEquals(Action.Tap(12, null, null, "ouvrir"), ActionParser.parse("""{"action":"toucher","element":12,"raison":"ouvrir"}"""))
    }

    @Test fun texteAutourEtBlocDeCode() {
        val a = ActionParser.parse("Voici l'action :\n```json\n{\"action\": \"ecrire\", \"element\": \"5\", \"texte\": \"Salut {toi}\", \"valider\": \"oui\"}\n```\nVoilà.")
        assertEquals(Action.Type(5, "Salut {toi}", true, ""), a)
    }

    @Test fun nomsAnglais() {
        assertEquals(Action.Tap(null, 100, 200, ""), ActionParser.parse("""{"action":"tap","x":100,"y":200}"""))
        assertEquals(Action.Scroll(Action.Direction.UP, null, ""), ActionParser.parse("""{"action":"scroll","direction":"up"}"""))
        assertEquals(Action.OpenApp("WhatsApp", ""), ActionParser.parse("""{"action":"open_app","app":"WhatsApp"}"""))
    }

    @Test fun finEtAbandon() {
        val ok = ActionParser.parse("""{"action":"termine","message":"Message envoyé à Marie."}""") as Action.Done
        assertTrue(ok.success); assertEquals("Message envoyé à Marie.", ok.message)
        val ko = ActionParser.parse("""{"action":"abandon","message":"Pas de réseau."}""") as Action.Done
        assertFalse(ko.success)
    }

    @Test fun attenteBornee() {
        assertEquals(Action.Wait(15, ""), ActionParser.parse("""{"action":"attendre","secondes":120}"""))
    }

    @Test(expected = ActionParser.ParseError::class) fun sansCible() { ActionParser.parse("""{"action":"toucher"}""") }

    @Test(expected = ActionParser.ParseError::class) fun pasDeJson() { ActionParser.parse("Je vais toucher le bouton.") }

    @Test(expected = ActionParser.ParseError::class) fun actionInconnue() { ActionParser.parse("""{"action":"voler"}""") }

    @Test fun jsonCasseePuisBonne() {
        val a = ActionParser.parse("""{"action": "toucher", "element": } puis {"action":"retour"}""")
        assertEquals(Action.Back(""), a)
    }
}
