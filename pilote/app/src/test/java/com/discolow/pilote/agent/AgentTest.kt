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
        val plans = ArrayList<Pair<String, Boolean>>()
        val announced = ArrayList<String>()
        val announceChoices = ArrayDeque<Agent.Choice>()
        val thoughts = ArrayList<Pair<String, String>>()
        override fun thought(seen: String, intention: String) { thoughts.add(seen to intention) }
        override suspend fun announce(description: String, intention: String, millis: Long): Agent.Choice {
            announced.add(description); return announceChoices.removeFirstOrNull() ?: Agent.Choice.DO
        }
        override suspend fun showPlan(plan: String, needApproval: Boolean): Agent.Choice { plans.add(plan to needApproval); return Agent.Choice.DO }
    }

    private class Planner(val planText: String?, vararg steps: Action) : Brain {
        val queue = ArrayDeque(steps.toList())
        val inputs = ArrayList<StepInput>()
        override val name = "P"
        override val wantsImage = false
        override suspend fun plan(goal: String, screen: ScreenState, lessons: List<String>) = planText
        override suspend fun decide(input: StepInput): Decision {
            inputs.add(input)
            return Decision(queue.removeFirstOrNull() ?: Action.Done("fin", true), seen = "Une page de test")
        }
    }

    @Test fun journalDeLaTache() {
        val events = ArrayList<String>()
        val tracer = object : Tracer { override fun event(title: String, detail: String) { events.add(title + "|" + detail) } }
        val phone = Phone()
        val agent = Agent(phone.eyes, phone.hands, Ui(), Agent.BrainChain(Script("A", Action.Tap(2, null, null, "suivant"), Action.Done("ok", true)), null),
            Agent.Options(false, 10, true), tracer)
        runBlocking { agent.run("aller page 2") }
        assertTrue(events.any { it.startsWith("Étape 1/10 — écran lu : Test") && it.contains("Suivant") })
        assertTrue(events.any { it.startsWith("Décision") && it.contains("intention : suivant") })
        assertTrue(events.any { it.startsWith("Résultat : fait") })
    }

    /** Un cerveau qui, à la fin, tire une leçon de ce qui s'est passé. */
    private class Learner(vararg steps: Action, val lesson: String) : Brain {
        val queue = ArrayDeque(steps.toList())
        val inputs = ArrayList<StepInput>()
        val prompts = ArrayList<String>()
        override val name = "L"
        override val wantsImage = false
        override suspend fun decide(input: StepInput): Decision { inputs.add(input); return Decision(queue.removeFirstOrNull() ?: Action.Done("fin", true)) }
        override suspend fun complete(purpose: String, prompt: String, maxTokens: Int): String { prompts.add(prompt); return lesson }
    }

    @Test fun retientSesErreursEtSEnSouvient() {
        val mem = Memory(java.io.File(java.nio.file.Files.createTempDirectory("mem").toFile(), "lecons.json"))
        // 1re fois : toucher le texte [1] ne fait rien, puis le bon bouton.
        val first = Learner(Action.Tap(1, null, null), Action.Tap(1, null, null), Action.Tap(2, null, null), Action.Done("page 2", true),
            lesson = "Test | Pour passer à la page suivante, toucher « Suivant », pas le titre")
        val ui1 = Ui()
        val p1 = Phone()
        runBlocking { Agent(p1.eyes, p1.hands, ui1, Agent.BrainChain(first, null), Agent.Options(false, 10, true, plan = false), memory = mem).run("aller page 2") }
        assertTrue(first.prompts.toString(), first.prompts.single().contains("n'a rien changé"))
        assertEquals(listOf("Test : Pour passer à la page suivante, toucher « Suivant », pas le titre"), mem.all().map { it.line() })
        assertTrue(ui1.logs.any { it.startsWith("🧠 Retenu") })
        // 2e fois : la leçon est rappelée à l'IA, et rien de nouveau n'est appris si tout va bien.
        val second = Learner(Action.Tap(2, null, null), Action.Done("page 2", true), lesson = "Test | autre leçon inutile ici")
        val ui2 = Ui()
        val p2 = Phone()
        runBlocking { Agent(p2.eyes, p2.hands, ui2, Agent.BrainChain(second, null), Agent.Options(false, 10, true, plan = false), memory = mem).run("aller page 2") }
        assertEquals(listOf("Test : Pour passer à la page suivante, toucher « Suivant », pas le titre"), second.inputs[0].lessons)
        assertTrue(ui2.logs.any { it.startsWith("📚 Je me souviens") })
        assertTrue(second.prompts.isEmpty())
        assertEquals(1, mem.all().single().uses)
    }

    @Test fun tourneEnRondPuisSArrete() {
        val brain = Script("A", *Array(20) { Action.Tap(1, null, null, "lire la page") })
        val (ui, phone, _) = run(brain)
        assertEquals(false, ui.result?.second)
        assertTrue(ui.result!!.first.contains("tourne en rond"))
        assertEquals(4, phone.done.size)
        assertTrue(ui.logs.any { it.startsWith("🔁") })
    }

    @Test fun planMontreEtTransmisALIA() {
        val ui = Ui()
        val brain = Planner("1. Toucher Suivant\n2. Vérifier", Action.Tap(2, null, null, "passer à la page 2"), Action.Done("ok", true))
        val phone = Phone()
        val agent = Agent(phone.eyes, phone.hands, ui, Agent.BrainChain(brain, null), Agent.Options(true, 10, true))
        runBlocking { agent.run("aller page 2") }
        assertEquals(listOf("1. Toucher Suivant\n2. Vérifier" to true), ui.plans)
        assertEquals("1. Toucher Suivant\n2. Vérifier", brain.inputs[0].plan)
        assertEquals("Une page de test" to "passer à la page 2", ui.thoughts[0])
    }

    @Test fun autonomeAnnonceAvantDAgirEtOnPeutRefuser() {
        val ui = Ui().apply { announceChoices.add(Agent.Choice.SKIP) }
        val phone = Phone()
        val agent = Agent(phone.eyes, phone.hands, ui, Agent.BrainChain(Script("A", Action.Tap(2, null, null), Action.Tap(2, null, null), Action.Done("ok", true)), null),
            Agent.Options(false, 10, true, announceMs = 2000))
        runBlocking { agent.run("aller page 2") }
        assertEquals(2, ui.announced.size)
        assertEquals(1, phone.page)
        assertTrue(agent.history[0].contains("refusé"))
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
