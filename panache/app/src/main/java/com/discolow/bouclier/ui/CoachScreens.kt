package com.discolow.bouclier.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import com.discolow.bouclier.data.Coaching
import com.discolow.bouclier.data.FlirtTraining
import com.discolow.bouclier.data.SeductionCoaching
import com.discolow.bouclier.data.Lesson
import com.discolow.bouclier.data.Step
import com.discolow.bouclier.data.Training
import java.io.File

/** Les deux parcours : se défendre, et séduire. */
enum class Track(val title: String, val colors: IntArray) {
    DEFENSE("Coaching guidé", Palette.TRAIN),
    SEDUCTION("Coaching séduction", Palette.LOVE);

    val lessons: List<Lesson> get() = if (this == DEFENSE) Coaching.all else SeductionCoaching.all

    companion object {
        fun of(lessonId: String) = if (SeductionCoaching.byId(lessonId) != null) SEDUCTION else DEFENSE
    }
}

/** Un parcours de coaching guidé : la liste des leçons, dans l'ordre. */
class CoachListScreen(private val track: Track = Track.DEFENSE) : Screen() {
    private val tc get() = track.colors

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val lessons = track.lessons
        val done = a.store.lessonsDone.filter { id -> lessons.any { it.id == id } }
        val next = lessons.firstOrNull { it.id !in done }
        return ui.page(track.title, kicker = if (track == Track.SEDUCTION) "Séduction" else "S'entraîner", onBack = { a.back() }) {
            addView(ui.muted("Un parcours en ${lessons.size} leçons, à suivre dans l'ordre. Chaque leçon : une explication, un exemple, une question, puis tu prépares ta phrase, tu la dis à voix haute (tu peux t'enregistrer et te réécouter), et tu repars avec un défi pour la vraie vie.", 14.5f), ui.lp(top = 4))

            val prog = ui.card(this)
            val head = ui.horizontal()
            head.addView(ui.text("Progression", 15.5f, bold = true), ui.lp(0, weight = 1f))
            head.addView(ui.text("${done.size} / ${lessons.size} leçons", 15.5f, ui.c.green, heavy = true))
            prog.addView(head)
            prog.addView(progressBar(a, done.size.toFloat() / lessons.size, tc), ui.lp(top = 10))
            if (next != null) ui.addButton(prog, ui.primaryButton(if (done.isEmpty()) "Commencer : ${next.title}" else "Continuer : ${next.title}", tc) { a.go(LessonScreen(next.id)) }, top = 14)

            // Défis en cours.
            val open = lessons.filter { a.store.challenge(it.id) == 1 }
            if (open.isNotEmpty()) {
                ui.section(this, "Défis en cours")
                for (l in open) addView(challengeCard(a, l), ui.lp(top = 10))
            }

            ui.section(this, "Les leçons")
            lessons.forEachIndexed { i, l ->
                val ok = l.id in done
                val badge: View = if (ok) IconView(a, Glyph.CHECK, intArrayOf(0xFF10B981.toInt(), 0xFF059669.toInt()))
                else ui.text("${i + 1}", 16f, Color.WHITE, heavy = true).apply {
                    gravity = Gravity.CENTER
                    background = ui.gradient(tc, 14).apply { if (l != next) alpha = 140 }
                }
                val sub = when (a.store.challenge(l.id)) { 1 -> "Défi en cours · ${l.goal}"; 2 -> "Défi réussi · ${l.goal}"; else -> l.goal }
                addView(ui.row(badge, l.title, sub) { a.go(LessonScreen(l.id)) }, ui.lp(top = 10))
            }

            ui.section(this, "Pourquoi ça marche")
            addView(ui.muted(if (track == Track.DEFENSE) "S'entraîner à s'affirmer (dire non, poser des limites) a des effets démontrés sur l'anxiété et l'estime de soi. Et se réécouter réussir aide à apprendre et à retenir." else "Les étapes viennent des programmes d'entraînement évalués pour les jeunes adultes autistes : montrer son intérêt, proposer un rendez-vous, accepter un refus. Et se réécouter réussir aide à apprendre.", 14f), ui.lp(top = 6))
            addView(sourcesBox(a, if (track == Track.DEFENSE) listOf("assertivite", "video") else listOf("peers", "video")), ui.lp(top = 10))

            ui.section(this, "Pour aller plus loin")
            if (track == Track.DEFENSE) {
                addView(ui.row(IconView(a, Glyph.BUBBLE, Palette.REPLY), "Atelier repartie", "Apprendre à répondre du tac au tac, avec un chrono") { a.go(RepartieScreen()) }, ui.lp(top = 10))
                addView(ui.row(IconView(a, Glyph.TARGET, tc), "Mises en situation", "${Training.all.count { it.id in a.store.trained }} / ${Training.all.size} réussies · choisir la bonne réponse") { a.go(TrainingScreen()) }, ui.lp(top = 10))
            } else {
                addView(ui.row(IconView(a, Glyph.TARGET, tc), "Mises en situation", "${FlirtTraining.all.count { it.id in a.store.trained }} / ${FlirtTraining.all.size} réussies · ni trop en retrait, ni trop insistant{e}") { a.go(TrainingScreen(flirt = true)) }, ui.lp(top = 10))
                addView(ui.row(IconView(a, Glyph.HANDS, Palette.APPROACH), "Les approches", "Une femme à qui tu plais, une inconnue dans la rue…") { a.go(ArticleListScreen(Kind.APPROACH)) }, ui.lp(top = 10))
            }
        }
    }

    private fun challengeCard(a: MainActivity, l: Lesson): View {
        val ui = a.ui
        val ch = l.steps.filterIsInstance<Step.Challenge>().first()
        val box = ui.vertical {
            background = ui.rounded((ui.c.green and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000), 22, (ui.c.green and 0x00FFFFFF) or 0x55000000)
            setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
        }
        box.addView(ui.overline(l.title, ui.c.green))
        box.addView(ui.text(ch.text, 15f), ui.lp(top = 4))
        val row = ui.horizontal()
        row.addView(ui.primaryButton("Je l'ai fait", tc) {
            a.store.setChallenge(l.id, 2)
            Toast.makeText(a, "Bravo ! Pense à le noter dans le carnet si c'était une vraie situation.", Toast.LENGTH_LONG).show()
            a.render()
        }.apply { textSize = 14f; setPadding(ui.dp(10), ui.dp(11), ui.dp(10), ui.dp(11)) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = ui.dp(8) })
        row.addView(ui.secondaryButton("Pas encore") { Toast.makeText(a, "Pas de souci : prends ton temps, le défi reste là.", Toast.LENGTH_SHORT).show() }
            .apply { textSize = 14f; setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10)) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(row, ui.lp(top = 12))
        return box
    }
}

/** Une leçon, étape par étape. */
class LessonScreen(private val lessonId: String) : Screen() {
    private val track = Track.of(lessonId)
    private val tc get() = track.colors
    var step = 0
    private var quizAnswer = -1
    private val checked = HashSet<Int>()
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var hasRecording = false
    private var saidCount = 0

    private val lesson get() = track.lessons.first { it.id == lessonId }
    private val finished get() = step >= lesson.steps.size

    override fun build(a: MainActivity): View {
        val ui = a.ui
        val l = lesson
        val index = track.lessons.indexOf(l)
        return ui.page(l.title, kicker = "Leçon ${index + 1} sur ${track.lessons.size}", onBack = { a.back() }) {
            addView(stepDots(a, l), ui.lp(top = 6))
            if (finished) { summary(a, this, l); return@page }
            when (val s = l.steps[step]) {
                is Step.Explain -> explain(a, this, s)
                is Step.Example -> example(a, this, s)
                is Step.Quiz -> quiz(a, this, s)
                is Step.Prepare -> prepare(a, this, s)
                is Step.Rehearse -> rehearse(a, this, s)
                is Step.Challenge -> challenge(a, this, s)
            }
            navigation(a, this)
        }
    }

    // ——— Navigation ———

    private fun canGoOn(a: MainActivity): Boolean = when (val s = lesson.steps[step]) {
        is Step.Quiz -> quizAnswer == s.correct
        is Step.Prepare -> a.store.lessonPhrase(lessonId).isNotBlank()
        else -> true
    }

    private fun move(a: MainActivity, delta: Int) {
        stopAudio()
        step = (step + delta).coerceIn(0, lesson.steps.size)
        quizAnswer = -1; checked.clear(); saidCount = 0
        if (finished) a.store.lessonsDone = a.store.lessonsDone + lessonId
        a.render()
    }

    private fun navigation(a: MainActivity, parent: LinearLayout) {
        val ui = a.ui
        val s = lesson.steps[step]
        val nextLabel = when {
            s is Step.Challenge -> "Terminer la leçon"
            s is Step.Quiz && quizAnswer != s.correct -> "Choisis la bonne réponse"
            s is Step.Prepare && !canGoOn(a) -> "Choisis ou écris ta phrase"
            else -> "Suivant"
        }
        val next = ui.primaryButton(nextLabel, tc) {
            if (canGoOn(a)) move(a, 1) else Toast.makeText(a, nextLabel, Toast.LENGTH_SHORT).show()
        }
        if (!canGoOn(a)) next.alpha = 0.5f
        ui.addButton(parent, next, top = 26)
        if (step > 0) ui.addButton(parent, ui.secondaryButton("Étape précédente") { move(a, -1) })
    }

    private fun stepDots(a: MainActivity, l: Lesson): View {
        val ui = a.ui
        val row = ui.horizontal()
        l.steps.forEachIndexed { i, _ ->
            val on = i <= step
            row.addView(View(a).apply {
                background = if (on) ui.gradient(tc, 4, GradientDrawable.Orientation.LEFT_RIGHT) else ui.rounded(ui.c.soft, 4, ui.c.outline)
            }, LinearLayout.LayoutParams(0, ui.dp(7), 1f).apply { if (i > 0) leftMargin = ui.dp(5) })
        }
        val box = ui.vertical()
        box.addView(row)
        if (!finished) box.addView(ui.muted("Étape ${step + 1} sur ${l.steps.size} · ${stepName(l.steps[step])}", 12.5f), ui.lp(top = 6))
        return box
    }

    private fun stepName(s: Step) = when (s) {
        is Step.Explain -> "Comprendre"; is Step.Example -> "Exemple"; is Step.Quiz -> "Question"
        is Step.Prepare -> "Ta phrase"; is Step.Rehearse -> "À voix haute"; is Step.Challenge -> "Défi"
    }

    // ——— Étapes ———

    private fun heading(a: MainActivity, parent: LinearLayout, glyph: Glyph, title: String) {
        val ui = a.ui
        val r = ui.horizontal()
        r.addView(IconView(a, glyph, tc), LinearLayout.LayoutParams(ui.dp(40), ui.dp(40)).apply { rightMargin = ui.dp(12) })
        r.addView(ui.text(title, 21f, heavy = true), ui.lp(0, weight = 1f))
        parent.addView(r, ui.lp(top = 20))
    }

    private fun explain(a: MainActivity, p: LinearLayout, s: Step.Explain) {
        val ui = a.ui
        heading(a, p, Glyph.EYE, s.title)
        ui.para(p, s.text, top = 14, size = 16f)
        if (s.points.isNotEmpty()) {
            val card = ui.card(p, "À retenir")
            for (pt in s.points) {
                val r = ui.horizontal { gravity = Gravity.TOP; setPadding(0, ui.dp(4), 0, ui.dp(4)) }
                r.addView(ui.text("•", 20f, tc[0], heavy = true).apply { setPadding(0, 0, ui.dp(10), 0); setLineSpacing(0f, 1f) })
                r.addView(ui.text(pt, 15.5f), ui.lp(0, weight = 1f))
                card.addView(r)
            }
        }
    }

    private fun example(a: MainActivity, p: LinearLayout, s: Step.Example) {
        val ui = a.ui
        heading(a, p, Glyph.BUBBLE, s.title)
        for (line in s.lines) {
            when {
                line.startsWith("(") -> p.addView(ui.muted(line.removePrefix("(").removeSuffix(")"), 13.5f).apply {
                    gravity = Gravity.CENTER; setTypeface(typeface, Typeface.ITALIC)
                }, ui.lp(top = 10))
                else -> p.addView(dialogBubble(a, line), ui.lp(top = 10))
            }
        }
        ui.notice(p, s.comment, top = 18)
    }

    private fun dialogBubble(a: MainActivity, line: String): View {
        val ui = a.ui
        val other = line.startsWith("— ")
        val wrap = ui.vertical { gravity = if (other) Gravity.START else Gravity.END }
        wrap.addView(ui.overline(if (other) "L'autre" else "Toi", if (other) ui.c.muted else tc[0]).apply { setPadding(ui.dp(6), 0, ui.dp(6), ui.dp(3)) })
        val tv = ui.text(if (other) line.removePrefix("— ") else line, 15.5f, if (other) ui.c.text else Color.WHITE, bold = !other)
        val r = ui.dpf(18f); val small = ui.dpf(5f)
        tv.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, if (other) intArrayOf(ui.c.soft, ui.c.soft) else tc).apply {
            cornerRadii = if (other) floatArrayOf(small, small, r, r, r, r, r, r) else floatArrayOf(r, r, small, small, r, r, r, r)
        }
        tv.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(10))
        wrap.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            if (other) rightMargin = ui.dp(40) else leftMargin = ui.dp(40)
        })
        return wrap
    }

    private fun quiz(a: MainActivity, p: LinearLayout, s: Step.Quiz) {
        val ui = a.ui
        heading(a, p, Glyph.TARGET, "Question")
        ui.para(p, s.question, top = 14, size = 16.5f)
        s.options.forEachIndexed { i, opt ->
            val picked = quizAnswer == i
            val good = i == s.correct
            val color = if (good) ui.c.green else ui.c.coral
            val item = ui.vertical {
                background = ui.ripple(ui.rounded(
                    if (picked) (color and 0x00FFFFFF) or (if (ui.c.dark) 0x22000000 else 0x14000000) else ui.c.surface, 20,
                    if (picked) color else ui.c.outline,
                ))
                setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
                setOnClickListener { quizAnswer = i; a.render() }
            }
            item.addView(ui.text(opt, 15.5f, bold = true))
            if (picked) item.addView(ui.overline(if (good) "Bonne réponse" else "Pas tout à fait, essaie encore", color), ui.lp(top = 8))
            p.addView(item, ui.lp(top = 10))
        }
        if (quizAnswer == s.correct) ui.notice(p, s.explanation, top = 16)
    }

    private fun prepare(a: MainActivity, p: LinearLayout, s: Step.Prepare) {
        val ui = a.ui
        heading(a, p, Glyph.STAR, "Ta phrase")
        ui.para(p, s.prompt, top = 14, size = 16f)
        val current = a.store.lessonPhrase(lessonId)
        for (sug in s.suggestions) {
            val text = ui.g(sug)
            val on = current == text
            val item = ui.text(text, 15.5f, if (on) Color.WHITE else ui.c.text, bold = true).apply {
                background = ui.ripple(if (on) ui.gradient(tc, 18) else ui.rounded(ui.c.surface, 18, ui.c.outline), light = on)
                setPadding(ui.dp(16), ui.dp(13), ui.dp(16), ui.dp(13))
                setOnClickListener { a.store.setLessonPhrase(lessonId, text); a.render() }
            }
            p.addView(item, ui.lp(top = 10))
        }
        p.addView(ui.text("Ou écris la tienne, avec tes mots :", 14.5f, bold = true), ui.lp(top = 18))
        val custom = if (s.suggestions.any { ui.g(it) == current }) "" else current
        p.addView(ui.field("Ma phrase…", custom, lines = 2) { a.store.setLessonPhrase(lessonId, it.trim()) }, ui.lp(top = 8))
        ui.notice(p, "Des crochets comme [date] ou [responsable] sont à remplacer par tes vrais mots. Tu pourras retrouver ta phrase dans « Mes phrases ».", top = 14)
    }

    private fun rehearse(a: MainActivity, p: LinearLayout, s: Step.Rehearse) {
        val ui = a.ui
        heading(a, p, Glyph.MIC, "À voix haute")
        ui.para(p, "Imagine la scène : ${ui.g(s.situation).replaceFirstChar { it.lowercase() }} Lève-toi, pieds bien au sol, et dis ta phrase à voix haute, comme si la personne était devant toi.", top = 14, size = 16f)

        val phrase = a.store.lessonPhrase(lessonId).ifBlank { "Je ne trouve pas ça drôle." }
        val card = ui.vertical {
            background = CardBackground(tc, ui.dpf(26f))
            setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
        }
        card.addView(ui.overline("Dis", 0xCCFFFFFF.toInt()))
        card.addView(ui.text("« $phrase »", 23f, Color.WHITE, heavy = true), ui.lp(top = 6))
        p.addView(card, ui.lp(top = 16))

        // Compteur de répétitions.
        val count = ui.horizontal()
        count.addView(ui.text("Répétitions : $saidCount / 3", 15f, bold = true), ui.lp(0, weight = 1f))
        count.addView(ui.text("+ Je l'ai dite", 14.5f, ui.c.primary, bold = true).apply {
            setPadding(ui.dp(12), ui.dp(8), ui.dp(4), ui.dp(8))
            setOnClickListener { saidCount++; a.render() }
        })
        p.addView(count, ui.lp(top = 14))
        if (saidCount >= 3) p.addView(ui.text("Bien ! Trois fois, c'est ce qu'il faut pour que la phrase commence à venir toute seule.", 14f, ui.c.green), ui.lp(top = 2))

        // Enregistrement.
        val rec = ui.card(p, "T'enregistrer (facultatif)", "Le meilleur moyen d'entendre ton ton de voix. L'enregistrement reste dans le téléphone et est effacé quand tu quittes la leçon.")
        val row = ui.horizontal()
        val recording = recorder != null
        row.addView(ui.primaryButton(if (recording) "Arrêter" else "Enregistrer", if (recording) Palette.URGENT else tc) {
            if (recording) stopRecording() else startRecording(a)
            a.render()
        }.apply { textSize = 14.5f }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = ui.dp(8) })
        val listen = ui.secondaryButton("Réécouter") { play(a) }.apply { textSize = 14.5f; if (!hasRecording || recording) alpha = 0.45f }
        row.addView(listen, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rec.addView(row, ui.lp(top = 4))
        if (recording) rec.addView(ui.text("● Enregistrement en cours… dis ta phrase.", 14f, ui.c.coral, bold = true), ui.lp(top = 10))

        // Vérifications.
        val chk = ui.card(p, "En te réécoutant, coche ce qui est vrai")
        s.checks.forEachIndexed { i, c ->
            val on = i in checked
            val r = ui.horizontal {
                setPadding(0, ui.dp(7), 0, ui.dp(7))
                setOnClickListener { if (on) checked.remove(i) else checked.add(i); a.render() }
            }
            val box = if (on) IconView(a, Glyph.CHECK, tc) else View(a).apply { background = ui.rounded(ui.c.soft, 8, ui.c.outline) }
            r.addView(box, LinearLayout.LayoutParams(ui.dp(26), ui.dp(26)).apply { rightMargin = ui.dp(12) })
            r.addView(ui.text(c, 15f), ui.lp(0, weight = 1f))
            chk.addView(r)
        }
        if (checked.size == s.checks.size) chk.addView(ui.text("Parfait : ta phrase sonne sûre et posée.", 14.5f, ui.c.green, bold = true), ui.lp(top = 8))
        else if (checked.isNotEmpty()) chk.addView(ui.muted("Recommence en te concentrant sur ce qui n'est pas coché. C'est normal d'avoir besoin de plusieurs essais.", 13.5f), ui.lp(top = 8))
    }

    private fun challenge(a: MainActivity, p: LinearLayout, s: Step.Challenge) {
        val ui = a.ui
        heading(a, p, Glyph.BOLT, "Ton défi")
        val box = ui.vertical {
            background = ui.gradient(tc, 26)
            setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(20))
        }
        box.addView(ui.overline("Dans la vraie vie", 0xCCFFFFFF.toInt()))
        box.addView(ui.text(s.text, 17.5f, Color.WHITE, bold = true), ui.lp(top = 6))
        p.addView(box, ui.lp(top = 16))
        ui.notice(p, s.tip, top = 14)
        val state = a.store.challenge(lessonId)
        if (state == 0) {
            ui.addButton(p, ui.secondaryButton("J'accepte le défi", ui.c.green) {
                a.store.setChallenge(lessonId, 1)
                Toast.makeText(a, "Défi accepté : il t'attend dans ${track.title}.", Toast.LENGTH_SHORT).show()
                a.render()
            }, top = 14)
        } else {
            p.addView(ui.text(if (state == 1) "Défi accepté. Tu pourras dire quand tu l'as réussi dans la liste des leçons." else "Défi déjà réussi. Bravo !", 14.5f, ui.c.green, bold = true), ui.lp(top = 14))
        }
    }

    private fun summary(a: MainActivity, p: LinearLayout, l: Lesson) {
        val ui = a.ui
        val logo = android.widget.FrameLayout(a).apply { background = ui.gradient(tc, 40) }
        logo.addView(GlyphView(a, Glyph.CHECK, 0, 0.26f), android.widget.FrameLayout.LayoutParams(ui.dp(80), ui.dp(80), Gravity.CENTER))
        p.addView(logo, LinearLayout.LayoutParams(ui.dp(80), ui.dp(80)).apply { topMargin = ui.dp(28); gravity = Gravity.CENTER_HORIZONTAL })
        p.addView(ui.text("Leçon terminée !", 26f, heavy = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 16))
        p.addView(ui.muted(l.goal, 15f).apply { gravity = Gravity.CENTER }, ui.lp(top = 4))

        val phrase = a.store.lessonPhrase(lessonId)
        if (phrase.isNotBlank()) {
            val card = ui.card(p, "Ta phrase")
            card.addView(ui.text("« $phrase »", 17f, bold = true))
            val saved = phrase in a.store.phrases
            card.addView(ui.text(if (saved) "Gardée dans Mes phrases" else "+ Garder dans Mes phrases", 14.5f, if (saved) ui.c.green else ui.c.primary, bold = true).apply {
                setPadding(0, ui.dp(10), 0, 0)
                if (!saved) setOnClickListener { a.store.phrases = a.store.phrases + phrase; a.render() }
            })
        }
        if (l.id == "repartie") {
            ui.notice(p, "Pour que la repartie devienne un réflexe, entraîne-toi dans l'Atelier repartie : recettes, jokers et piques chronométrées.", top = 18)
            ui.addButton(p, ui.secondaryButton("Ouvrir l'Atelier repartie", Palette.REPLY[0]) { a.go(RepartieScreen()) })
        }
        val i = track.lessons.indexOf(l)
        if (i + 1 < track.lessons.size) {
            val n = track.lessons[i + 1]
            ui.addButton(p, ui.primaryButton("Leçon suivante : ${n.title}", tc) { a.replace(LessonScreen(n.id)) }, top = 24)
        } else {
            ui.notice(p, "Tu as terminé tout le parcours. Refais les leçons de temps en temps, et surtout les défis : c'est dans la vraie vie que l'assurance se construit.", top = 20)
        }
        ui.addButton(p, ui.secondaryButton("Retour au parcours") { a.back() })
    }

    // ——— Son ———

    private fun file(a: MainActivity) = File(a.cacheDir, "repetition.m4a")

    @Suppress("DEPRECATION")
    private fun startRecording(a: MainActivity) {
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), MainActivity.REQUEST_MIC)
            return
        }
        stopAudio()
        try {
            recorder = (if (Build.VERSION.SDK_INT >= 31) MediaRecorder(a) else MediaRecorder()).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(file(a).absolutePath)
                prepare()
                start()
            }
        } catch (_: Exception) {
            recorder = null
            Toast.makeText(a, "Impossible d'utiliser le micro.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording() {
        recorder?.let {
            try { it.stop(); hasRecording = true } catch (_: Exception) { hasRecording = false }
            it.release()
        }
        recorder = null
    }

    private fun play(a: MainActivity) {
        if (!hasRecording || recorder != null) return
        player?.release()
        player = try {
            MediaPlayer().apply { setDataSource(file(a).absolutePath); prepare(); start() }
        } catch (_: Exception) { null }
    }

    private fun stopAudio() {
        stopRecording()
        player?.release(); player = null
    }

    override fun onLeave(a: MainActivity) {
        stopAudio()
        file(a).delete()
    }
}
