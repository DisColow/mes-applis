package com.discolow.pilote.brain

import com.anthropic.core.jsonMapper
import com.anthropic.models.beta.messages.BetaMessage
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.ScreenState
import com.discolow.pilote.agent.UiElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La demande envoyée à Claude et la lecture de sa réponse, sans réseau. */
class CloudBrainTest {

    private val screen = ScreenState("Test", "test", 1080, 2400, listOf(
        UiElement(1, "Envoyer", UiElement.Kind.BUTTON, 0, 0, 100, 100, clickable = true)))

    private fun body(model: String, image: ByteArray? = null): String {
        val p = CloudBrain.buildParams(model, StepInput("Écris à Marie", listOf("Ouvrir l'appli WhatsApp"), screen, image, 540, 1200))
        return jsonMapper().writeValueAsString(p._body())
    }

    @Test fun demandeComplete() {
        val b = body("claude-opus-5-5", byteArrayOf(1, 2, 3))
        assertTrue(b, b.contains("\"model\":\"claude-opus-5-5\""))
        assertTrue(b, b.contains("\"name\":\"toucher\""))
        assertTrue(b, b.contains("\"name\":\"ouvrir_appli\""))
        assertTrue(b, b.contains("\"fallbacks\":\"default\""))
        assertTrue(b, b.contains("\"effort\":\"low\""))
        assertTrue(b, b.contains("\"cache_control\""))
        assertTrue(b, b.contains("\"media_type\":\"image/jpeg\""))
        assertTrue(b, b.contains("OBJECTIF : Écris à Marie"))
        assertTrue(b, b.contains("[1] bouton « Envoyer »"))
        assertFalse(b, b.contains("\"thinking\""))
    }

    @Test fun haikuSansFallback() {
        assertFalse(body("claude-haiku-5-5").contains("fallbacks"))
    }

    /** Une réponse telle que l'API la renvoie (JSON), lue par le SDK. */
    private fun message(content: String, stop: String = "tool_use"): BetaMessage = jsonMapper().readValue("""
        {"id":"msg_1","type":"message","role":"assistant","model":"claude-opus-5-5","content":[$content],
         "stop_reason":"$stop","stop_sequence":null,"usage":{"input_tokens":10,"output_tokens":5}}
    """, BetaMessage::class.java)

    @Test fun outilDevientAction() {
        val m = message("""{"type":"thinking","thinking":"","signature":"x"},
            {"type":"text","text":"Je réponds."},
            {"type":"tool_use","id":"t1","name":"ecrire","input":{"element":1,"texte":"J'arrive","valider":true,"raison":"répondre"}}""")
        val d = CloudBrain.toDecision(m, "Claude")
        assertEquals(Action.Type(1, "J'arrive", true, "répondre"), d.action)
        assertEquals("Je réponds.", d.note)
    }

    @Test fun texteSeulDevientFin() {
        val m = message("""{"type":"text","text":"C'est déjà fait."}""", stop = "end_turn")
        val a = CloudBrain.toDecision(m, "Claude").action as Action.Done
        assertEquals("C'est déjà fait.", a.message)
    }

    @Test(expected = BrainException::class) fun refus() {
        CloudBrain.toDecision(message("", stop = "refusal"), "Claude")
    }
}
