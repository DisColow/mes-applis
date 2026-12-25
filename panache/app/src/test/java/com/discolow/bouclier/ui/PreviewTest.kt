package com.discolow.bouclier.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import com.discolow.bouclier.data.Cards
import com.discolow.bouclier.data.Entry
import com.discolow.bouclier.data.Store
import com.discolow.bouclier.data.Training
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Rend les écrans en images PNG dans build/preview (pour le README). Lancer avec PREVIEW=1. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xxhdpi")
class PreviewTest {

    @Before
    fun only() = assumeTrue(System.getenv("PREVIEW") == "1")

    private fun store(accepted: Boolean = true, theme: Int = 1) = Store(RuntimeEnvironment.getApplication()).apply {
        this.accepted = accepted
        this.theme = theme
        gender = 0
    }

    private fun activity(): MainActivity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

    private fun save(bmp: Bitmap, name: String) {
        val out = File("build/preview").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Rend tout le contenu (même ce qui dépasse de l'écran) d'une page qui défile. */
    private fun render(a: MainActivity, name: String, maxHeight: Int = 5200) {
        val root = (a.shownView as ViewGroup).getChildAt(0)
        val w = 1200
        val target: View = if (root is ScrollView) root.getChildAt(0) else root
        target.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val h = target.measuredHeight.coerceAtMost(maxHeight)
        target.layout(0, 0, w, target.measuredHeight)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(a.ui.c.bg)
        target.draw(canvas)
        save(bmp, name)
    }

    private fun screen(name: String, maxHeight: Int = 5200, setup: (MainActivity) -> Unit) {
        val a = activity()
        setup(a)
        render(a, name, maxHeight)
    }

    private fun sampleJournal(s: Store) {
        val day = 86_400_000L
        val now = 1_765_800_000_000L
        s.save(Entry(id = 1, date = now - 6 * day, situation = "moquerie", place = "Open space", who = "Kevin (service compta)",
            words = "Il a imité ma voix et dit « allô, ici le robot » devant l'équipe.", witnesses = "Sarah, Mehdi", reaction = "Je n'ai rien dit, je suis parti{e}.", feeling = 6))
        s.save(Entry(id = 2, date = now - 2 * day, situation = "public", place = "Réunion d'équipe", who = "Kevin",
            words = "« De toute façon il comprend jamais rien » quand j'ai présenté mon tableau.", witnesses = "Toute l'équipe, dont Sarah", reaction = "« Je ne trouve pas ça drôle. »", feeling = 8))
        s.save(Entry(id = 3, date = now - 3600_000L, situation = "enligne", place = "Groupe WhatsApp de l'équipe", who = "Kevin",
            words = "Photo de moi avec la légende « le roi des tableurs lol »", proof = "Captures d'écran (3)", feeling = 7))
    }

    @Test fun bienvenue() { store(accepted = false); screen("bienvenue") { } }

    @Test fun accueil() { store(); screen("accueil") { } }

    @Test fun accueilSombre() { store(theme = 2); screen("accueil-sombre") { } }

    @Test fun urgence() { store(); screen("urgence") { a -> a.go(EmergencyScreen()) } }

    @Test fun carte() {
        store()
        screen("carte") { a -> a.go(CardScreen("insulte", Cards.byId("insulte-repeter"))) }
    }

    @Test fun carteMoquerie() {
        store(theme = 2).toggleFavorite("moquerie-brouillard")
        screen("carte-sombre") { a -> a.go(CardScreen("moquerie", Cards.byId("moquerie-brouillard"))) }
    }

    @Test fun carteDanger() {
        store()
        screen("carte-danger") { a -> a.go(CardScreen("menace", Cards.byId("menace-calmer"))) }
    }

    @Test fun comprendre() { store(); screen("comprendre") { a -> a.go(ArticleListScreen(Kind.LEARN)) } }

    @Test fun ficheTaquinerie() { store(); screen("fiche-taquinerie") { a -> a.go(ArticleScreen(Kind.LEARN, "taquinerie")) } }

    @Test fun ficheDisque() { store(); screen("fiche-disque-raye") { a -> a.go(ArticleScreen(Kind.REPLY, "disque")) } }

    @Test fun repliquer() { store(); screen("repliquer") { a -> a.go(ArticleListScreen(Kind.REPLY)) } }

    @Test fun droits() { store(); screen("droits") { a -> a.go(ArticleListScreen(Kind.RIGHTS)) } }

    @Test fun ficheLegitimeDefense() { store(); screen("fiche-legitime-defense") { a -> a.go(ArticleScreen(Kind.RIGHTS, "violences")) } }

    @Test fun entrainement() {
        store().trained = setOf(Training.all[0].id, Training.all[1].id, Training.all[3].id)
        screen("entrainement") { a -> a.go(TrainingScreen()) }
    }

    @Test fun situation() {
        store()
        screen("situation") { a ->
            val s = ScenarioScreen(0)
            a.go(s)
            // Simule le choix de la réponse affirmée.
            val sc = Training.all[0]
            val answers = sc.answers.shuffled(kotlin.random.Random(sc.id.hashCode()))
            val f = ScenarioScreen::class.java.getDeclaredField("chosen"); f.isAccessible = true
            f.setInt(s, answers.indexOfFirst { it.style == com.discolow.bouclier.data.Style.ASSERTIVE })
            a.render()
        }
    }

    @Test fun carnet() {
        val s = store(); sampleJournal(s)
        screen("carnet") { a -> a.go(JournalScreen()) }
    }

    @Test fun fait() {
        val s = store(); sampleJournal(s)
        screen("fait") { a -> a.go(EntryScreen(s.entries.first { it.id == 2L })) }
    }

    @Test fun phrases() {
        store().apply {
            favorites = setOf("insulte-stop", "profite-disque", "moquerie-brouillard")
            phrases = listOf("Hier, tu as dit que j'étais un robot. Je ne l'accepte pas. Ne recommence pas.", "Je n'ai pas fini.")
        }
        screen("mes-phrases") { a -> a.go(PhrasesScreen()) }
    }

    @Test fun mesDroits() { store(); screen("mes-droits") { a -> a.go(ArticleListScreen(Kind.SOCIAL)) } }

    @Test fun ficheRepartie() { store(); screen("fiche-repartie") { a -> a.go(ArticleScreen(Kind.SOCIAL, "repartie")) } }

    @Test fun ficheDistance() { store(); screen("fiche-distance") { a -> a.go(ArticleScreen(Kind.SOCIAL, "distance")) } }

    @Test fun coaching() {
        store().apply {
            lessonsDone = setOf("non", "neutre")
            setChallenge("non", 2); setChallenge("neutre", 1)
        }
        screen("coaching") { a -> a.go(CoachListScreen()) }
    }

    /** Ouvre la leçon [id] à l'étape [step], avec les champs privés réglés par [tweak]. */
    private fun lesson(name: String, id: String, step: Int, tweak: (LessonScreen) -> Unit = {}) {
        screen(name) { a ->
            val l = LessonScreen(id)
            l.step = step
            tweak(l)
            a.go(l)
        }
    }

    private fun set(l: LessonScreen, field: String, v: Any) {
        val f = LessonScreen::class.java.getDeclaredField(field); f.isAccessible = true; f.set(l, v)
    }

    @Test fun leconExplication() { store(); lesson("lecon-1-explication", "repartie", 0) }

    @Test fun leconExemple() { store(); lesson("lecon-2-exemple", "apres", 1) }

    @Test fun leconQuestion() { store(); lesson("lecon-3-question", "repartie", 2) { set(it, "quizAnswer", 1) } }

    @Test fun leconPhrase() {
        store().setLessonPhrase("non", "Je comprends. Ma réponse reste non.")
        lesson("lecon-4-phrase", "non", 3)
    }

    @Test fun leconVoixHaute() {
        store().setLessonPhrase("non", "Je comprends. Ma réponse reste non.")
        lesson("lecon-5-voix-haute", "non", 4) {
            set(it, "saidCount", 3); set(it, "hasRecording", true)
            @Suppress("UNCHECKED_CAST") (LessonScreen::class.java.getDeclaredField("checked").apply { isAccessible = true }.get(it) as HashSet<Int>).addAll(listOf(0, 1, 3))
        }
    }

    @Test fun leconDefi() { store(); lesson("lecon-6-defi", "non", 5) }

    @Test fun leconTerminee() {
        store().setLessonPhrase("non", "Je comprends. Ma réponse reste non.")
        lesson("lecon-terminee", "non", 6)
    }

    @Test fun atelier() {
        store().jokers = listOf("C'est tout ce que tu as trouvé ?", "Merci, ça me touche.", "Pas mal. Six sur dix.")
        screen("atelier-repartie") { a -> a.go(RepartieScreen()) }
    }

    @Test fun recette() { store(); screen("recette-surenchere") { a -> a.go(RecipeScreen("surenchere")) } }

    private fun drill(name: String, level: DrillLevel, setup: (DrillScreen) -> Unit = {}) {
        store().jokers = listOf("C'est tout ce que tu as trouvé ?", "Merci, ça me touche.", "Pas mal. Six sur dix.")
        screen(name) { a ->
            val d = DrillScreen(level, random = kotlin.random.Random(3))
            d.index = 2; d.score = 2
            setup(d)
            a.go(d)
        }
    }

    @Test fun drillDecouverte() = drill("repartie-1-decouverte", DrillLevel.DISCOVERY)

    @Test fun drillReponse() = drill("repartie-reponse", DrillLevel.DISCOVERY) { d ->
        d.chosen = d.series[2].answers.first { it.kind == com.discolow.bouclier.data.Riposte.Kind.FLAT }
        d.phase = DrillScreen.Phase.ANSWERED
    }

    @Test fun drillReflexe() = drill("repartie-2-reflexe", DrillLevel.REFLEX) { d -> d.deadline = System.currentTimeMillis() + 4_800 }

    @Test fun drillTempsEcoule() = drill("repartie-temps-ecoule", DrillLevel.REFLEX) { d -> d.phase = DrillScreen.Phase.TIMEOUT }

    @Test fun drillVoixHaute() = drill("repartie-3-voix-haute", DrillLevel.REAL) { d -> d.deadline = System.currentTimeMillis() + 3_400 }

    @Test fun drillRevelation() = drill("repartie-3-revelation", DrillLevel.REAL) { d -> d.phase = DrillScreen.Phase.REVEAL }

    @Test fun drillBilan() = drill("repartie-bilan", DrillLevel.DISCOVERY) { d -> d.index = 8; d.score = 7 }

    @Test fun carteRue() { store(); screen("carte-rue") { a -> a.go(CardScreen("rue", Cards.byId("rue-phrase"))) } }

    @Test fun carteFamille() { store(); screen("carte-famille") { a -> a.go(CardScreen("famille", Cards.byId("famille-sujet"))) } }

    @Test fun ficheFamille() { store(); screen("fiche-famille", 7000) { a -> a.go(ArticleScreen(Kind.SOCIAL, "famille")) } }

    @Test fun ficheRue() { store(); screen("fiche-rue", 7000) { a -> a.go(ArticleScreen(Kind.SOCIAL, "rue")) } }

    // ——— Sources scientifiques ———

    @Test fun sources() { store(); screen("sources", 9000) { a -> a.go(SourcesScreen()) } }

    @Test fun respirer() { store(); screen("respirer") { a -> a.go(BreathScreen()) } }

    @Test fun ficheOutils() { store(); screen("fiche-outils-pas-masque", 7000) { a -> a.go(ArticleScreen(Kind.LEARN, "outils")) } }

    @Test fun ficheFauxAmis() { store(); screen("fiche-faux-amis", 7000) { a -> a.go(ArticleScreen(Kind.LEARN, "fauxamis")) } }

    @Test fun ficheProteger() { store(); screen("fiche-te-proteger", 7000) { a -> a.go(ArticleScreen(Kind.FLIRT, "proteger")) } }

    @Test fun recetteBlase() { store(); screen("recette-blase") { a -> a.go(RecipeScreen("blase")) } }

    // ——— Séduction ———

    @Test fun seduction() {
        store().apply { lessonsDone = setOf("s-signes", "s-engager"); setChallenge("s-engager", 1) }
        screen("seduction") { a -> a.go(SeductionScreen()) }
    }

    @Test fun coupDePouce() { store(); screen("coup-de-pouce") { a -> a.go(FlirtHelpScreen()) } }

    @Test fun carteAborder() { store(); screen("carte-aborder") { a -> a.go(CardScreen("aborder", Cards.byId("aborder-direct"))) } }

    @Test fun carteRefus() { store(); screen("carte-refus") { a -> a.go(CardScreen("refus", Cards.byId("refus-implicite"))) } }

    @Test fun carteProche() { store(theme = 2); screen("carte-proche-sombre") { a -> a.go(CardScreen("proche", Cards.byId("proche-demander"))) } }

    @Test fun approches() { store(); screen("approches") { a -> a.go(ArticleListScreen(Kind.APPROACH)) } }

    @Test fun approcheRue() { store(); screen("approche-inconnue-rue", 7000) { a -> a.go(ArticleScreen(Kind.APPROACH, "rue")) } }

    @Test fun approchePlait() { store(); screen("approche-elle-te-plait", 7000) { a -> a.go(ArticleScreen(Kind.APPROACH, "plait")) } }

    @Test fun comprendreSeduction() { store(); screen("comprendre-seduction") { a -> a.go(ArticleListScreen(Kind.FLIRT)) } }

    @Test fun ficheSignes() { store(); screen("fiche-signes", 7000) { a -> a.go(ArticleScreen(Kind.FLIRT, "interet")) } }

    @Test fun ficheConsentement() { store(); screen("fiche-consentement", 7000) { a -> a.go(ArticleScreen(Kind.FLIRT, "consentement")) } }

    @Test fun coachingSeduction() {
        store().apply { lessonsDone = setOf("s-signes", "s-engager"); setChallenge("s-signes", 2); setChallenge("s-engager", 1) }
        screen("coaching-seduction") { a -> a.go(CoachListScreen(Track.SEDUCTION)) }
    }

    @Test fun leconSeduction() { store(); lesson("lecon-seduction-exemple", "s-inconnue", 1) }

    @Test fun leconSeductionQuestion() { store(); lesson("lecon-seduction-question", "s-proposer", 2) { set(it, "quizAnswer", 1) } }

    @Test fun situationSeduction() {
        store()
        screen("situation-seduction") { a ->
            val s = ScenarioScreen(2, flirt = true)
            a.go(s)
            val sc = com.discolow.bouclier.data.FlirtTraining.all[2]
            val answers = sc.answers.shuffled(kotlin.random.Random(sc.id.hashCode()))
            val f = ScenarioScreen::class.java.getDeclaredField("chosen"); f.isAccessible = true
            f.setInt(s, answers.indexOfFirst { it.style == com.discolow.bouclier.data.Style.AGGRESSIVE })
            a.render()
        }
    }

    // ——— Quiz ———

    @Test fun quiz() { store().quizMissed = setOf("q-loi-delai", "q-sed-rue", "q-att-bonjour"); screen("quiz") { a -> a.go(QuizHomeScreen()) } }

    private fun quizAt(name: String, id: String, theme: com.discolow.bouclier.data.QuizTheme, answer: ((com.discolow.bouclier.data.Question) -> Int)?) {
        store()
        screen(name, 7000) { a ->
            val s = QuizScreen(theme)
            fun f(n: String) = QuizScreen::class.java.getDeclaredField(n).apply { isAccessible = true }
            f("ids").set(s, listOf(id) + com.discolow.bouclier.data.QuizBank.of(theme).map { it.id }.filter { it != id }.take(9))
            val q = com.discolow.bouclier.data.QuizBank.byId(id)!!
            answer?.let { f("chosen").setInt(s, it(q)) }
            a.go(s)
        }
    }

    @Test fun quizQuestion() = quizAt("quiz-question", "q-belle-mere", com.discolow.bouclier.data.QuizTheme.DEFENSE, null)

    @Test fun quizBonneReponse() = quizAt("quiz-bonne-reponse", "q-voisin-bruit", com.discolow.bouclier.data.QuizTheme.DEFENSE) { it.correct }

    @Test fun quizErreur() = quizAt("quiz-erreur", "s-a-alcool", com.discolow.bouclier.data.QuizTheme.ATTITUDES) { q -> q.options.indices.first { it != q.correct } }

    @Test fun quizVerdict() = quizAt("quiz-accepte-ou-mal-vu", com.discolow.bouclier.data.QuizBank.all.first { it.ordered && it.id.startsWith("v-ATTITUDE-groupe") }.id, com.discolow.bouclier.data.QuizTheme.ATTITUDES) { 2 }

    @Test fun quizResultat() {
        store()
        screen("quiz-resultat", 7000) { a ->
            val s = QuizScreen(com.discolow.bouclier.data.QuizTheme.LOI)
            fun f(n: String) = QuizScreen::class.java.getDeclaredField(n).apply { isAccessible = true }
            val ids = com.discolow.bouclier.data.QuizBank.of(com.discolow.bouclier.data.QuizTheme.LOI).take(10).map { it.id }
            f("ids").set(s, ids); f("index").setInt(s, 10); f("score").setInt(s, 7)
            @Suppress("UNCHECKED_CAST") (f("missedNow").get(s) as ArrayList<String>).addAll(listOf("q-loi-delai", "q-loi-legitime", "q-loi-plainte-refus"))
            a.go(s)
        }
    }

    // ——— Quiz chronométré ———

    @Test fun quizChrono() { store().quizLevel = 1; screen("quiz-chrono") { a -> a.go(QuizHomeScreen()) } }

    private fun chronoAt(name: String, id: String, theme: com.discolow.bouclier.data.QuizTheme, timeout: Boolean) {
        store()
        screen(name, 7000) { a ->
            val level = com.discolow.bouclier.data.QuizLevel.NORMAL
            val s = QuizScreen(theme, level = level)
            fun f(n: String) = QuizScreen::class.java.getDeclaredField(n).apply { isAccessible = true }
            f("ids").set(s, listOf(id) + com.discolow.bouclier.data.QuizBank.of(theme).map { it.id }.filter { it != id }.take(9))
            f("index").setInt(s, 0)
            val q = com.discolow.bouclier.data.QuizBank.byId(id)!!
            if (timeout) f("chosen").setInt(s, -2)
            else s.deadline = android.os.SystemClock.elapsedRealtime() + (level.seconds(q) * 1000L * 0.55).toLong()
            a.go(s)
        }
    }

    @Test fun quizChronoQuestion() = chronoAt("quiz-chrono-question", "q-voisin-bruit", com.discolow.bouclier.data.QuizTheme.DEFENSE, false)

    @Test fun quizChronoTempsEcoule() = chronoAt("quiz-chrono-temps-ecoule", "q-belle-mere", com.discolow.bouclier.data.QuizTheme.DEFENSE, true)

    @Test fun quizChronoResultat() {
        store()
        screen("quiz-chrono-resultat", 7000) { a ->
            val s = QuizScreen(com.discolow.bouclier.data.QuizTheme.ATTITUDES, level = com.discolow.bouclier.data.QuizLevel.FAST)
            fun f(n: String) = QuizScreen::class.java.getDeclaredField(n).apply { isAccessible = true }
            val ids = com.discolow.bouclier.data.QuizBank.of(com.discolow.bouclier.data.QuizTheme.ATTITUDES).take(10).map { it.id }
            f("ids").set(s, ids); f("index").setInt(s, 10); f("score").setInt(s, 9); f("points").setInt(s, 163)
            a.go(s)
        }
    }

    // ——— Parcours mémoire ———

    /** Un parcours commencé depuis deux semaines. */
    private fun memoryStore(): Store {
        val s = store()
        val today = com.discolow.bouclier.Reminder.today()
        val st = HashMap<String, com.discolow.bouclier.data.CardState>()
        val steps = com.discolow.bouclier.data.Memory.steps
        val known = HashSet<String>()
        listOf(0 to 22, 1 to 16, 2 to 8, 3 to 6).forEach { (i, n) ->
            com.discolow.bouclier.data.Memory.fresh(steps[i], known, n).forEachIndexed { k, id ->
                known += id
                val box = when { i == 0 && k < 18 -> 3 + k % 3; i == 1 && k < 6 -> 3; else -> 1 + k % 2 }
                st[id] = com.discolow.bouclier.data.CardState(box, today + (k % 7) - 1, today - 1)
            }
        }
        st[steps[0].plans[0].id] = com.discolow.bouclier.data.CardState(2, today, today - 3)
        st[steps[1].plans[1].id] = com.discolow.bouclier.data.CardState(1, today + 1, today - 1)
        s.cards = st
        s.reminderHour = 18
        return s
    }

    @Test fun memoire() { memoryStore(); screen("memoire", 7000) { a -> a.go(MemoryScreen()) } }

    @Test fun memoireDebut() { store().cards = emptyMap(); screen("memoire-debut", 2400) { a -> a.go(MemoryScreen()) } }

    @Test fun memoireEtape() { memoryStore(); screen("memoire-etape", 7000) { a -> a.go(StepScreen("limite")) } }

    private fun reviewAt(name: String, id: String, setup: (ReviewScreen) -> Unit = {}) {
        memoryStore()
        screen(name, 7000) { a ->
            val r = ReviewScreen(listOf(id) + com.discolow.bouclier.data.Memory.daily(a.store.cards, com.discolow.bouclier.Reminder.today(), 11).filter { it != id }, "Révision du jour")
            setup(r)
            a.go(r)
        }
    }

    private fun phase(r: ReviewScreen, name: String, chosen: Int = -1) {
        fun f(n: String) = ReviewScreen::class.java.getDeclaredField(n).apply { isAccessible = true }
        val ph = f("phase").type.enumConstants.first { (it as Enum<*>).name == name }
        f("phase").set(r, ph)
        f("chosen").setInt(r, chosen)
    }

    @Test fun memoireReflechir() = reviewAt("memoire-reflechir", "q-m-ironie-bravo")

    @Test fun memoireChoix() = reviewAt("memoire-choix", "q-m-ironie-bravo") { phase(it, "CHOOSE") }

    @Test fun memoireReponse() = reviewAt("memoire-reponse", "q-l-nommer") { r ->
        val q = com.discolow.bouclier.data.QuizBank.byId("q-l-nommer")!!
        phase(r, "ANSWERED", q.options.indices.first { it != q.correct })
    }

    @Test fun memoirePlan() = reviewAt("memoire-plan", "p-non") { phase(it, "PLAN_SHOWN") }

    @Test fun memoireFin() {
        memoryStore()
        screen("memoire-fin", 7000) { a ->
            val r = ReviewScreen(listOf("q-l-nommer"), "Révision du jour")
            fun f(n: String) = ReviewScreen::class.java.getDeclaredField(n).apply { isAccessible = true }
            f("index").setInt(r, 1); f("good").setInt(r, 11); f("almost").setInt(r, 1); f("missed").setInt(r, 3)
            a.go(r)
        }
    }

    /** La notification de rappel, dessinée comme sur un téléphone (Robolectric n'affiche pas le volet). */
    @Test fun notification() {
        store()
        val a = activity()
        val ui = a.ui
        val w = 1200
        val root = ui.vertical {
            setBackgroundColor(0xFF1F2937.toInt())
            setPadding(ui.dp(14), ui.dp(18), ui.dp(14), ui.dp(18))
        }
        val card = ui.vertical {
            background = ui.rounded(0xFFF3F4F6.toInt(), 22)
            setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(16))
        }
        val head = ui.horizontal { gravity = android.view.Gravity.CENTER_VERTICAL }
        head.addView(android.widget.ImageView(a).apply {
            setImageResource(com.discolow.bouclier.R.drawable.ic_notification)
            setColorFilter(0xFF4338CA.toInt())
        }, android.widget.LinearLayout.LayoutParams(ui.dp(18), ui.dp(18)).apply { rightMargin = ui.dp(8) })
        head.addView(ui.text("Panache · 18:00", 12.5f, 0xFF4B5563.toInt()))
        card.addView(head)
        card.addView(ui.text("Révision du jour", 15.5f, 0xFF111827.toInt(), bold = true), ui.lp(top = 8))
        card.addView(ui.text(com.discolow.bouclier.Reminder.text(12), 14.5f, 0xFF374151.toInt()), ui.lp(top = 2))
        root.addView(card)
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        root.layout(0, 0, w, root.measuredHeight)
        val bmp = Bitmap.createBitmap(w, root.measuredHeight, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        save(bmp, "notification-revision")
    }

    // ——— Arrêter l'escalade ———

    @Test fun escalade() { store(); screen("escalade") { a -> a.go(EscalationScreen()) } }

    @Test fun escaladePique() { store(); screen("escalade-1-pique", 7000) { a -> a.go(EscalationStepScreen("pique")) } }

    @Test fun escaladeContinue() { store(); screen("escalade-2-continue", 7000) { a -> a.go(EscalationStepScreen("continue")) } }

    @Test fun escaladeGroupe() { store(); screen("escalade-3-groupe", 7000) { a -> a.go(EscalationStepScreen("groupe")) } }

    @Test fun escaladeEmpire() { store(); screen("escalade-4-empire", 7000) { a -> a.go(EscalationStepScreen("empire")) } }

    @Test fun escaladeDanger() { store(); screen("escalade-6-danger", 7000) { a -> a.go(EscalationStepScreen("danger")) } }

    @Test fun escaladeCalme() {
        store()
        screen("escalade-calmee", 7000) { a ->
            val s = EscalationStepScreen("continue")
            EscalationStepScreen::class.java.getDeclaredField("calmed").apply { isAccessible = true }.setBoolean(s, true)
            a.go(s)
        }
    }

    @Test fun ficheSpirale() { store(); screen("fiche-moquerie-qui-s-emballe", 7000) { a -> a.go(ArticleScreen(Kind.LEARN, "spirale")) } }

    // ——— Mes attitudes ———

    @Test fun attitudes() { store(); screen("mes-attitudes") { a -> a.go(ArticleListScreen(Kind.ATTITUDE)) } }

    @Test fun ficheManiere() { store(); screen("attitude-la-maniere", 7000) { a -> a.go(ArticleScreen(Kind.ATTITUDE, "maniere")) } }

    @Test fun ficheGroupe() { store(); screen("attitude-en-groupe", 9000) { a -> a.go(ArticleScreen(Kind.ATTITUDE, "groupe")) } }

    @Test fun ficheCorps() { store(); screen("attitude-corps-distance", 9000) { a -> a.go(ArticleScreen(Kind.ATTITUDE, "corps")) } }

    @Test fun rechercheVide() { store(); screen("ai-je-le-droit") { a -> a.go(AttitudeSearchScreen()) } }

    @Test fun recherche() {
        store()
        screen("ai-je-le-droit-partir", 7000) { a ->
            val s = AttitudeSearchScreen()
            AttitudeSearchScreen::class.java.getDeclaredField("query").apply { isAccessible = true }.set(s, "partir")
            a.go(s)
        }
    }

    @Test fun situationAttitude() {
        store()
        screen("situation-attitude") { a ->
            val list = com.discolow.bouclier.data.Training.all
            val i = list.indexOfFirst { it.id == "a-bise" }
            val s = ScenarioScreen(i)
            a.go(s)
            val sc = list[i]
            val answers = sc.answers.shuffled(kotlin.random.Random(sc.id.hashCode()))
            val f = ScenarioScreen::class.java.getDeclaredField("chosen"); f.isAccessible = true
            f.setInt(s, answers.indexOfFirst { it.style == com.discolow.bouclier.data.Style.ASSERTIVE })
            a.render()
        }
    }

    // ——— Applis de rencontre ———

    @Test fun applis() { store(); screen("applis") { a -> a.go(DatingScreen()) } }

    @Test fun applisFiches() { store(); screen("applis-fiches") { a -> a.go(ArticleListScreen(Kind.DATING)) } }

    @Test fun fichePremierMessage() { store(); screen("fiche-premier-message", 7000) { a -> a.go(ArticleScreen(Kind.DATING, "premier")) } }

    @Test fun ficheArnaques() { store(); screen("fiche-arnaques", 7000) { a -> a.go(ArticleScreen(Kind.DATING, "arnaques")) } }

    private fun check(name: String, msg: String, mode: com.discolow.bouclier.data.MessageCheck.Mode) {
        store().setNote("check", msg)
        screen(name) { a ->
            val s = MessageCheckScreen()
            for ((f, v) in listOf("mode" to mode, "shown" to true)) MessageCheckScreen::class.java.getDeclaredField(f).apply { isAccessible = true }.set(s, v)
            a.go(s)
        }
    }

    @Test fun relireMauvais() = check("relire-message-a-revoir", "Salut ça va ? T'es vraiment canon !!!", com.discolow.bouclier.data.MessageCheck.Mode.FIRST)

    @Test fun relireBon() = check("relire-message-pret", "Bonjour Léa ! Ta photo au sommet de la montagne m'intrigue : c'était où ?", com.discolow.bouclier.data.MessageCheck.Mode.FIRST)

    @Test fun relireRdv() = check("relire-proposer-rdv", "J'aime bien parler avec toi. Ça te dirait un café samedi après-midi ? Si tu préfères attendre, aucun souci.", com.discolow.bouclier.data.MessageCheck.Mode.DATE)

    @Test fun profil() {
        val s = store()
        s.setNote("bio_aime", "Je passe mes dimanches à randonner ou à tester des recettes de ramen")
        s.setNote("bio_trait", "Je suis direct : je préfère les messages clairs aux sous-entendus")
        s.setNote("bio_cherche", "Je cherche une relation sérieuse")
        screen("ecrire-mon-profil", 7000) { a -> a.go(BioScreen()) }
    }

    @Test fun situationAppli() {
        store()
        screen("situation-appli") { a ->
            val s = ScenarioScreen(5, dating = true)
            a.go(s)
            val sc = com.discolow.bouclier.data.DatingTraining.all[5]
            val answers = sc.answers.shuffled(kotlin.random.Random(sc.id.hashCode()))
            val f = ScenarioScreen::class.java.getDeclaredField("chosen"); f.isAccessible = true
            f.setInt(s, answers.indexOfFirst { it.style == com.discolow.bouclier.data.Style.ASSERTIVE })
            a.render()
        }
    }

    @Test fun reglages() { store(); screen("reglages") { a -> a.go(SettingsScreen()) } }

    @Test
    fun logo() {
        val ctx = RuntimeEnvironment.getApplication()
        val size = 432
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val d = ctx.getDrawable(com.discolow.bouclier.R.mipmap.ic_launcher)!!
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(bmp))
        save(bmp, "logo")
    }
}
