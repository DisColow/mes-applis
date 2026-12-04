package com.discolow.pilote.agent

import com.discolow.pilote.brain.Brain
import com.discolow.pilote.brain.BrainException
import com.discolow.pilote.brain.Decision
import com.discolow.pilote.brain.StepInput
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La boucle de l'agent, avec un faux téléphone et de faux cerveaux. */
class AgentTest {

    private class Phone {
        var page = 0
        val done = ArrayList<Action>()
        fun screen() = ScreenState("Test", "test", 1000, 2000, listOf(
            UiElement(1, "Page $page", UiElement.Kind.TEXT, 0, 0, 100, 100),
            UiElement(2, "Suivant", UiElement.Kind.BUTTON, 0, 200, 100, 300, clickable = true),
            UiElement(3, "Payer", UiElement.Kind.BUTTON, 0, 400, 100, 500, clickable = true),
        ))
        val eyes = object : Agent.Eyes {
            override suspend fun look(withImage: Boolean) = Agent.View(screen(), null, 0, 0, null)
        }
        val hands = object : Agent.Hands {
            override suspend fun act(action: Action, view: Agent.View): Pair<Boolean, String> {
                done.add(action)
                if (action is Action.Tap && action.target == 2) page++
                return true to ""
            }
        }
    }

    private class Script(override val name: String, vararg steps: Any) : Brain {
        val queue = ArrayDeque(steps.toList())
        var calls = 0
        val inputs = ArrayList<StepInput>()
        override val wantsImage = false
        override suspend fun decide(input: StepInput): Decision {
            calls++; inputs.add(input)
            return when (val s = queue.removeFirstOrNull() ?: Action.Done("fin", true)) {
                is Action -> Decision(s)
                is Exception -> throw s
                else -> error("étape inconnue")
            }
        }
    }

    private class Ui(val choices: ArrayDeque<Agent.Choice> = ArrayDeque(), val answers: ArrayDeque<String?> = ArrayDeque()) : Agent.AgentUi {
        val logs = ArrayList<String>()
        val confirmed = ArrayList<String>()
        var result: Pair<String, Boolean>? = null
        override fun status(text: String, thinking: Boolean) {}
        override fun log(line: String) { logs.add(line) }
        override fun highlight(element: UiElement?) {}
        override suspend fun confirm(action: Action, description: String, reason: String?): Agent.Choice {
            confirmed.add(description); return choices.removeFirstOrNull() ?: Agent.Choice.DO
        }
        override suspend fun ask(question: String) = answers.removeFirstOrNull()
        override fun finished(message: String, success: Boolean) { result = message to success }
    }

    private fun run(brain: Brain, backup: Brain? = null, ui: Ui = Ui(), stepByStep: Boolean = false, phone: Phone = Phone()): Triple<Ui, Phone, Agent> {
        val agent = Agent(phone.eyes, phone.hands, ui, Agent.BrainChain(brain, backup), Agent.Options(stepByStep, 10, true))
        runBlocking { agent.run("aller page 2") }
        return Triple(ui, phone, agent)
    }

    @Test fun autonomeJusquAuBout() {
        val (ui, phone, agent) = run(Script("A", Action.Tap(2, null, null), Action.Tap(2, null, null), Action.Done("page 2", true)))
        assertEquals(2, phone.page)
        assertEquals("page 2" to true, ui.result)
        assertTrue(ui.confirmed.isEmpty())
        assertEquals(listOf("Toucher « Suivant »", "Toucher « Suivant »"), agent.history)
    }

    @Test fun pasAPasDemandeAvantChaqueAction() {
        val ui = Ui(ArrayDeque(listOf(Agent.Choice.DO, Agent.Choice.SKIP)))
        val (_, phone, agent) = run(Script("A", Action.Tap(2, null, null), Action.Tap(2, null, null), Action.Done("ok", true)), ui = ui, stepByStep = true)
        assertEquals(2, ui.confirmed.size)
        assertEquals(1, phone.page)
        assertTrue(agent.history.last().contains("refusé par l'utilisateur"))
    }

    @Test fun toutSeulPasseEnAutonome() {
        val ui = Ui(ArrayDeque(listOf(Agent.Choice.AUTO)))
        val (_, phone, _) = run(Script("A", Action.Tap(2, null, null), Action.Tap(2, null, null), Action.Done("ok", true)), ui = ui, stepByStep = true)
        assertEquals(1, ui.confirmed.size)
        assertEquals(2, phone.page)
    }

    @Test fun paiementToujoursConfirmeMemeEnAutonome() {
        val ui = Ui(ArrayDeque(listOf(Agent.Choice.STOP)))
        val (_, phone, _) = run(Script("A", Action.Tap(3, null, null)), ui = ui)
        assertEquals(listOf("Toucher « Payer »"), ui.confirmed)
        assertTrue(phone.done.isEmpty())
        assertEquals("Arrêté." to false, ui.result)
    }

    @Test fun questionEtReponseDansLHistorique() {
        val ui = Ui(answers = ArrayDeque(listOf("Marie")))
        val brain = Script("A", Action.Ask("À qui ?"), Action.Done("ok", true))
        run(brain, ui = ui)
        assertTrue(brain.inputs[1].history.single().contains("« Marie »"))
    }

    @Test fun hybridePasseAuSecoursSiLocalEchoue() {
        val local = Script("local", BrainException("réponse illisible"))
        val cloud = Script("cloud", Action.Tap(2, null, null), Action.Done("fait", true))
        val (ui, phone, _) = run(local, cloud)
        assertEquals(1, phone.page)
        assertEquals("fait" to true, ui.result)
        assertTrue(ui.logs.any { it.contains("cloud") })
    }

    @Test fun hybrideReessaieEnLigneApresAbandonLocal() {
        val local = Script("local", Action.Done("je ne trouve pas", false))
        val cloud = Script("cloud", Action.Done("trouvé", true))
        val (ui, _, _) = run(local, cloud)
        assertEquals("trouvé" to true, ui.result)
        assertTrue(cloud.inputs.single().history.single().contains("abandonné"))
    }

    @Test fun ecranBloqueDeclencheLeSecours() {
        // « Payer » ne change pas l'écran : après deux essais sans effet, le cerveau de secours prend la main.
        val ui = Ui(ArrayDeque(List(5) { Agent.Choice.DO }))
        val local = Script("local", Action.Tap(1, null, null), Action.Tap(1, null, null), Action.Tap(1, null, null))
        val cloud = Script("cloud", Action.Done("ok", true))
        val (_, _, agent) = run(local, cloud, ui)
        assertEquals(2, local.calls)
        assertEquals(1, cloud.calls)
        assertTrue(agent.history.all { it.contains("l'écran n'a pas changé") })
    }

    @Test fun sansSecoursOnSArreteApresTroisErreurs() {
        val brain = Script("A", BrainException("x"), BrainException("x"), BrainException("x"))
        val (ui, _, _) = run(brain)
        assertFalse(ui.result!!.second)
        assertEquals(3, brain.calls)
    }
}

/** Ouvrir une appli déjà ouverte (ou qui reprend sur son dernier écran) n'est pas un échec. */
class AgentOpenAppTest {
    @Test fun appliDejaOuverteNEstPasUnEchec() {
        val screen = ScreenState("Google Play Store", "com.android.vending", 1000, 2000,
            listOf(UiElement(1, "Play Protect", UiElement.Kind.TEXT, 0, 0, 100, 100)))
        val eyes = object : Agent.Eyes { override suspend fun look(withImage: Boolean) = Agent.View(screen, null, 0, 0, null) }
        val hands = object : Agent.Hands {
            override suspend fun act(action: Action, view: Agent.View) = true to "Google Play Store était déjà ouverte, sur l'écran affiché"
        }
        val opens = ArrayList<StepInput>()
        val local = object : Brain {
            override val name = "local"; override val wantsImage = false
            override suspend fun decide(input: StepInput): Decision {
                opens.add(input)
                return Decision(if (opens.size <= 2) Action.OpenApp("Play Store") else Action.Done("ok", true))
            }
        }
        val cloud = object : Brain {
            override val name = "cloud"; override val wantsImage = false
            override suspend fun decide(input: StepInput): Decision = error("ne doit pas être appelé")
        }
        var result: Boolean? = null
        val ui = object : Agent.AgentUi {
            override fun status(text: String, thinking: Boolean) {}
            override fun log(line: String) {}
            override fun highlight(element: UiElement?) {}
            override suspend fun confirm(action: Action, description: String, reason: String?) = Agent.Choice.DO
            override suspend fun ask(question: String): String? = null
            override fun finished(message: String, success: Boolean) { result = success }
        }
        val agent = Agent(eyes, hands, ui, Agent.BrainChain(local, cloud), Agent.Options(false, 10, true))
        runBlocking { agent.run("ouvre le Play Store") }
        assertEquals(true, result)
        assertTrue(agent.history.none { it.contains("n'a pas changé") })
        assertTrue(agent.history[0], agent.history[0].contains("déjà ouverte") && agent.history[0].contains("au premier plan : Google Play Store"))
    }
}
