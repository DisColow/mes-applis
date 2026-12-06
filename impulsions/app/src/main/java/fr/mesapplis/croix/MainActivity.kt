package fr.mesapplis.croix

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    companion object {
        private const val REQ_NOTIF = 1
        private const val REQ_CAL = 2
        /** Pour les captures : onglet à ouvrir, étape de la présentation. */
        var testTab: Int? = null
        var testIntro: Int? = null
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var scroll: ScrollView
    private lateinit var page: LinearLayout
    private lateinit var tabs: LinearLayout
    private var tab = 0
    private var intro = 0

    private val zone: ZoneId get() = ZoneId.systemDefault()
    private fun now() = Reminders.now()
    private fun today(): LocalDate = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        tab = testTab ?: savedInstanceState?.getInt("tab") ?: intent.getIntExtra("tab", 0)
        intro = testIntro ?: savedInstanceState?.getInt("intro") ?: 0
        setContentView(buildUi())
        Reminders.createChannels(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
        outState.putInt("intro", intro)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasExtra("tab")) { tab = intent.getIntExtra("tab", 0); render() }
    }

    override fun onResume() {
        super.onResume()
        render()
        if (testTab == null && store.onboarded) Reminders.reschedule(this)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_CAL && !Reminders.canReadCalendar(this)) store.beforeEvents = false
        Reminders.reschedule(this)
        render()
    }

    // ------------------------------------------------------------ Squelette

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ui.bg)
        }
        scroll = ScrollView(this)
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(16f), ui.px(12f), ui.px(16f), ui.px(24f))
        }
        scroll.addView(page)
        root.addView(scroll, ui.lp(h = 0, weight = 1f))

        tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(ui.card)
            setPadding(ui.px(8f), ui.px(6f), ui.px(8f), ui.px(6f))
            elevation = 6 * ui.dp
        }
        root.addView(tabs, ui.lp())
        ui.keepClearOfBars(root)
        return FrameLayout(this).apply { setBackgroundColor(ui.card); addView(root) }
    }

    private fun renderTabs() {
        tabs.removeAllViews()
        listOf("Aujourd'hui", "Mes impulsions", "Carnet", "Réglages").forEachIndexed { i, label ->
            val on = i == tab
            tabs.addView(ui.text(label, 13f, if (on) Ui.INK else ui.muted, bold = on).apply {
                gravity = Gravity.CENTER
                setPadding(0, ui.px(10f), 0, ui.px(10f))
                background = if (on) ui.rounded(ui.inkSoft, 100f) else null
                setOnClickListener { tab = i; render(); scroll.scrollTo(0, 0) }
            }, ui.lp(w = 0, weight = 1f).apply { leftMargin = ui.px(2f); rightMargin = ui.px(2f) })
        }
    }

    private fun render() {
        renderTabs()
        tabs.visibility = if (store.onboarded) View.VISIBLE else View.GONE
        page.removeAllViews()
        if (!store.onboarded) { onboarding(); return }
        when (tab) {
            0 -> home()
            1 -> croixPage()
            2 -> journal()
            else -> settings()
        }
    }

    private fun guide(topic: String? = null) =
        startActivity(Intent(this, GuideActivity::class.java).apply { if (topic != null) putExtra("topic", topic) })

    /** Petit bouton rond « ? » qui ouvre le guide (sur un sujet, ou la liste). */
    private fun helpButton(topic: String?) = ui.text("?", 18f, Ui.INK, bold = true).apply {
        gravity = Gravity.CENTER
        background = ui.rounded(ui.inkSoft, 100f)
        contentDescription = "Explications"
        setOnClickListener { guide(topic) }
    }

    /** Lien « Comment ça marche ? » sous une section. */
    private fun helpLink(topic: String, label: String = "Comment ça marche ?") = ui.text("ⓘ  $label", 14f, Ui.INK, bold = true).apply {
        setPadding(ui.px(4f), ui.px(6f), ui.px(4f), ui.px(6f))
        setOnClickListener { guide(topic) }
    }

    private fun header(title: String, sub: String? = null, help: String? = "") {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
        row.addView(InkCrossView(this), LinearLayout.LayoutParams(ui.px(30f), ui.px(30f)))
        row.addView(ui.text(title, 26f, bold = true).apply { setPadding(ui.px(10f), 0, 0, 0) }, ui.lp(w = 0, weight = 1f))
        if (help != null) row.addView(helpButton(help.ifEmpty { null }), LinearLayout.LayoutParams(ui.px(40f), ui.px(40f)))
        page.addView(row, ui.lp(top = 4f))
        if (sub != null) page.addView(ui.text(sub, 15f, ui.muted), ui.lp(top = 4f, bottom = 4f))
    }

    // ------------------------------------------------------------ Premier lancement

    /**
     * Présentation en quatre écrans : l'idée, comment ça marche, ce qui va se passer, puis le choix des impulsions.
     * Volontairement simple : on explique avant de demander quoi que ce soit.
     */
    private fun onboarding() {
        fun dots(n: Int) = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            for (i in 0 until 4) addView(View(this@MainActivity).apply {
                background = ui.rounded(if (i == n) Ui.INK else ui.line, 100f)
            }, LinearLayout.LayoutParams(ui.px(if (i == n) 22f else 8f), ui.px(8f)).apply { leftMargin = ui.px(3f); rightMargin = ui.px(3f) })
        }
        fun next(label: String = "Suivant") {
            page.addView(View(this), ui.lp(h = ui.px(8f)))
            page.addView(ui.button(label, Ui.INK) { intro++; render(); scroll.scrollTo(0, 0) }, ui.lp(top = 20f))
            page.addView(dots(intro), ui.lp(top = 16f))
        }
        when (intro) {
            0 -> {
                page.addView(InkCrossView(this, Ui.INK, ui.inkSoft), LinearLayout.LayoutParams(ui.px(150f), ui.px(150f)).apply {
                    gravity = Gravity.CENTER_HORIZONTAL; topMargin = ui.px(36f)
                })
                page.addView(ui.text("Bienvenue dans Impulsions", 28f, bold = true).apply { gravity = Gravity.CENTER }, ui.lp(top = 28f))
                page.addView(ui.text("Tu connais l'astuce de la croix au stylo sur la main, pour ne pas oublier quelque chose ? " +
                    "Impulsions, c'est pareil, pour arrêter de dire les choses qu'on regrette : se moquer, blesser, s'emporter.",
                    17f).apply { gravity = Gravity.CENTER }, ui.lp(top = 12f))
                page.addView(ui.text("Ici, pas de jugement : être impulsif, ce n'est pas être méchant. C'est un frein qui marche mal, " +
                    "et un frein, ça s'entraîne.", 16f, ui.muted).apply { gravity = Gravity.CENTER }, ui.lp(top = 12f))
                next("Comment ça marche ?")
            }
            1 -> {
                page.addView(ui.text("Comment ça marche", 28f, bold = true), ui.lp(top = 24f))
                page.addView(ui.text("Quatre outils, qui marchent ensemble.", 16f, ui.muted), ui.lp(top = 4f))
                listOf(
                    Triple(Ui.INK, "Tu choisis tes impulsions", "Ce que tu veux arrêter, et surtout ce que tu fais à la place. Par exemple : « me moquer de quelqu'un » → « je fais rire avec les gens, pas contre eux »."),
                    Triple(Ui.INK, "Impulsions te les rappelle", "Plusieurs fois par jour, à des moments surprises, en plein écran pendant quelques secondes. Pas d'heure fixe : sinon, on ne les voit plus au bout de trois jours."),
                    Triple(Ui.HELD, "Quand l'envie monte : la Pause", "Un écran qui t'aide à laisser passer la vague : deux respirations, quatre questions."),
                    Triple(Ui.REPAIR, "Tu notes, et tu répares", "Un carnet montre tes progrès et les moments où ça dérape. Et si ça dérape, Impulsions t'aide à t'excuser."),
                ).forEachIndexed { i, (color, title, text) ->
                    val row = ui.card(14f).apply { orientation = LinearLayout.HORIZONTAL }
                    row.addView(ui.text("${i + 1}", 16f, Color.WHITE, bold = true).apply {
                        gravity = Gravity.CENTER
                        background = ui.rounded(color, 100f)
                    }, LinearLayout.LayoutParams(ui.px(30f), ui.px(30f)))
                    val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(ui.px(12f), 0, 0, 0) }
                    t.addView(ui.text(title, 16f, bold = true))
                    t.addView(ui.text(text, 14f, ui.muted), ui.lp(top = 2f))
                    row.addView(t, ui.lp(w = 0, weight = 1f))
                    page.addView(row, ui.lp(top = 10f))
                }
                next()
            }
            2 -> {
                page.addView(ui.text("Ce qui va se passer", 28f, bold = true), ui.lp(top = 24f))
                listOf(
                    "🔔" to "Impulsions va te demander d'autoriser les notifications : c'est ce qui permet les rappels.",
                    "✓" to "Ensuite, sur l'accueil, une liste « Bien démarrer » te guide pas à pas : plein écran, widget, tuile, bracelet… Chaque étape est expliquée, et souvent un bouton le fait pour toi.",
                    "?" to "Perdu ? Le bouton « ? » en haut de chaque écran explique tout, sans jargon.",
                    "🔒" to "Tout reste sur ton téléphone. Impulsions n'a même pas accès à Internet.",
                ).forEach { (icon, text) ->
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
                    row.addView(ui.text(icon, 18f, Ui.INK, bold = true).apply {
                        gravity = Gravity.CENTER
                        background = ui.rounded(ui.inkSoft, 100f)
                    }, LinearLayout.LayoutParams(ui.px(40f), ui.px(40f)))
                    row.addView(ui.text(text, 16f).apply { setPadding(ui.px(14f), ui.px(2f), 0, 0) }, ui.lp(w = 0, weight = 1f))
                    page.addView(row, ui.lp(top = 18f))
                }
                next("Choisir mes impulsions")
            }
            else -> chooseFirstCroix()
        }
    }

    private fun chooseFirstCroix() {
        page.addView(ui.text("Tes premières impulsions", 28f, bold = true), ui.lp(top = 24f))
        page.addView(ui.text("Coche ce que tu veux arrêter. Sous chacune, en bleu, ce que tu feras à la place. " +
            "Commence par une ou deux : tu pourras les modifier, ou écrire les tiennes, dans « Mes impulsions ».", 16f, ui.muted),
            ui.lp(top = 6f))
        val chosen = mutableSetOf(0, 1)
        Content.SUGGESTIONS.forEachIndexed { i, (avoid, instead) ->
            val card = ui.card(14f).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val check = ui.text("", 16f, Color.WHITE, bold = true).apply { gravity = Gravity.CENTER }
            fun paint() {
                val on = i in chosen
                card.background = ui.rounded(ui.card, 20f, if (on) Ui.INK else ui.line)
                check.text = if (on) "✓" else ""
                check.background = if (on) ui.rounded(Ui.INK, 100f) else ui.rounded(0, 100f, ui.line)
            }
            card.addView(check, LinearLayout.LayoutParams(ui.px(28f), ui.px(28f)))
            val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(ui.px(12f), 0, 0, 0) }
            t.addView(ui.text(avoid, 16f, bold = true))
            t.addView(ui.text("→ $instead", 14f, Ui.INK), ui.lp(top = 2f))
            card.addView(t, ui.lp(w = 0, weight = 1f))
            card.setOnClickListener { if (i in chosen) chosen -= i else chosen += i; paint() }
            paint()
            page.addView(card, ui.lp(top = 10f))
        }
        page.addView(ui.button("C'est parti", Ui.INK) {
            val base = store.newId()
            store.croix = chosen.sorted().mapIndexed { k, i ->
                Croix(base + k, Content.SUGGESTIONS[i].first, Content.SUGGESTIONS[i].second)
            }
            store.onboarded = true
            if (!Reminders.canNotify(this)) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
            Reminders.reschedule(this, newDraw = true)
            tab = 0
            render()
            scroll.scrollTo(0, 0)
        }, ui.lp(top = 24f))
    }

    /** « Bien démarrer » : ce qu'il reste à faire, chaque ligne ouvre son explication dans le guide. */
    private fun checklist() {
        val items = Setup.items(this)
        val done = items.count { it.done }
        if (store.checklistHidden || done == items.size) return
        val card = ui.card()
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
        head.addView(ui.text("Bien démarrer", 18f, bold = true), ui.lp(w = 0, weight = 1f))
        head.addView(ui.text("$done / ${items.size}", 14f, Ui.INK, bold = true))
        card.addView(head)
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; background = ui.rounded(ui.line, 100f) }
        bar.addView(View(this).apply { background = ui.rounded(Ui.HELD, 100f) },
            LinearLayout.LayoutParams(0, ui.px(6f), done.toFloat() + 0.0001f))
        bar.addView(View(this), LinearLayout.LayoutParams(0, ui.px(6f), (items.size - done).toFloat()))
        card.addView(bar, ui.lp(top = 8f, bottom = 4f))
        card.addView(ui.text("Touche une étape : elle est expliquée, et souvent un bouton la fait pour toi.", 13f, ui.muted),
            ui.lp(bottom = 4f))
        items.forEach { it ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, ui.px(8f), 0, ui.px(8f))
                setOnClickListener { _ -> guide(it.topic) }
            }
            row.addView(ui.text(if (it.done) "✓" else "", 14f, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                background = if (it.done) ui.rounded(Ui.HELD, 100f) else ui.rounded(0, 100f, ui.muted)
            }, LinearLayout.LayoutParams(ui.px(24f), ui.px(24f)))
            row.addView(ui.text(it.label, 15f, if (it.done) ui.muted else ui.textC, bold = !it.done).apply {
                setPadding(ui.px(12f), 0, 0, 0)
                if (it.done) paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            }, ui.lp(w = 0, weight = 1f))
            if (!it.done) row.addView(ui.text("›", 22f, ui.muted))
            card.addView(row)
        }
        card.addView(ui.text("Masquer cette liste", 13f, ui.muted).apply {
            gravity = Gravity.END
            setPadding(0, ui.px(6f), 0, 0)
            setOnClickListener { store.checklistHidden = true; render() }
        })
        page.addView(card, ui.lp(top = 12f))
    }

    // ------------------------------------------------------------ Aujourd'hui

    private fun home() {
        header("Impulsions", help = "")
        val c = Content.croixOfDay(store.croix, today().toEpochDay())

        // L'impulsion du jour.
        val day = ui.card(18f).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { tab = 1; render() }
        }
        day.addView(InkCrossView(this, Ui.INK, ui.inkSoft), LinearLayout.LayoutParams(ui.px(76f), ui.px(76f)))
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(ui.px(16f), 0, 0, 0) }
        t.addView(ui.text("À SURVEILLER AUJOURD'HUI", 12f, Ui.INK, bold = true).apply { letterSpacing = 0.08f })
        if (c != null) {
            t.addView(ui.text(c.avoid, 18f, bold = true), ui.lp(top = 2f))
            t.addView(ui.text("À la place : ${Content.lowerFirst(c.instead)}", 15f, ui.muted), ui.lp(top = 2f))
        } else t.addView(ui.text("Aucune impulsion active. Touche ici pour en choisir une.", 15f, ui.muted))
        day.addView(t, ui.lp(w = 0, weight = 1f))
        page.addView(day, ui.lp(top = 12f))
        checklist()

        // Le bouton du moment de l'impulsion.
        page.addView(ui.button("L'envie monte ?  Pause", Ui.INK, sp = 18f) {
            startActivity(Intent(this, PauseActivity::class.java))
        }.apply { minHeight = ui.px(64f) }, ui.lp(top = 16f))

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
        row.addView(ui.button("J'ai tenu bon", Ui.HELD) {
            store.addEntry(Entry(store.newId(), Reminders.now(), Kind.HELD, c?.id))
            CroixWidget.updateAll(this)
            Toast.makeText(this, "Noté. Bien joué.", Toast.LENGTH_SHORT).show()
            render()
        }, ui.lp(w = 0, weight = 1f))
        row.addView(ui.button("J'ai dérapé", Ui.SLIP, filled = false) {
            startActivity(Intent(this, RepairActivity::class.java).putExtra("croix", c?.id ?: -1L))
        }, ui.lp(w = 0, weight = 1f).apply { leftMargin = ui.px(10f) })
        page.addView(row, ui.lp(top = 10f))

        // Chiffres.
        val e = store.entries
        val td = Stats.today(e, today(), zone)
        val wk = Stats.week(e, today(), zone)
        val nums = ui.card()
        nums.addView(ui.text("CETTE SEMAINE", 12f, ui.muted, bold = true).apply { letterSpacing = 0.08f })
        val numRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
        fun num(v: Int, label: String, color: Int) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(ui.text(v.toString(), 30f, color, bold = true).apply { gravity = Gravity.CENTER })
            addView(ui.text(label, 13f, ui.muted).apply { gravity = Gravity.CENTER })
        }
        numRow.addView(num(wk.held, "tenu bon", Ui.HELD), ui.lp(w = 0, weight = 1f))
        numRow.addView(num(wk.slips, "dérapages", Ui.SLIP), ui.lp(w = 0, weight = 1f))
        numRow.addView(num(wk.repaired, "réparés", Ui.REPAIR), ui.lp(w = 0, weight = 1f))
        nums.addView(numRow, ui.lp(top = 8f))
        val todayLine = if (td.held + td.slips == 0) "Rien de noté aujourd'hui pour l'instant."
        else "Aujourd'hui : tenu bon ${Content.times(td.held)}" + (if (td.slips > 0) ", ${td.slips} dérapage${if (td.slips > 1) "s" else ""}" else "") + "."
        nums.addView(ui.text(todayLine, 14f, ui.muted).apply { gravity = Gravity.CENTER }, ui.lp(top = 10f))
        page.addView(nums, ui.lp(top = 16f))

        // État des rappels.
        page.addView(reminderStatus(), ui.lp(top = 12f))

        // Le conseil du jour.
        val tips = listOf(
            "Mets un bracelet ou un élastique au poignet. Chaque fois qu'Impulsions vibre, touche-le. Au bout de quelques semaines, toucher le bracelet suffit à déclencher la pause, même sans téléphone.",
            "Ajoute la tuile « Pause » dans les réglages rapides (glisse deux fois du haut de l'écran, puis ✎). Elle est à un geste, même téléphone verrouillé.",
            "Pose le widget Impulsions sur ton écran d'accueil : tu verras l'impulsion à surveiller aujourd'hui à chaque fois que tu déverrouilles.",
            "Fatigue, faim, alcool, traitement oublié : ces jours-là, passe l'intensité des rappels un cran au-dessus.",
            "Noter les fois où tu as tenu bon compte autant que noter les dérapages : c'est ce qui entraîne le réflexe.",
            "Faire rire, c'est une qualité. L'idée n'est pas de l'éteindre, mais de viser avec les gens plutôt que contre eux.",
        )
        val tip = ui.card()
        tip.addView(ui.text("LE CONSEIL DU JOUR", 12f, ui.muted, bold = true).apply { letterSpacing = 0.08f })
        tip.addView(ui.text(tips[Math.floorMod(today().toEpochDay(), tips.size.toLong()).toInt()], 15f), ui.lp(top = 6f))
        page.addView(tip, ui.lp(top = 12f))
        page.addView(ui.button("Comment marche Impulsions ? Le guide", Ui.INK, filled = false, sp = 15f) { guide() }, ui.lp(top = 12f))
    }

    private fun reminderStatus(): View {
        val card = ui.card()
        val s = store.plannerSettings()
        val now = now()
        val (title, body) = when {
            !store.enabled -> "Rappels désactivés" to "Active-les dans les réglages."
            Reminders.isPaused(store, now) -> "Rappels en pause" to
                "Jusqu'à ${DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(store.pausedUntil).atZone(zone))}."
            else -> "Rappels actifs" to
                "Environ ${s.perDay} par jour entre ${Planner.hhmm(s.startMin)} et ${Planner.hhmm(s.endMin)}, " +
                "à des moments imprévisibles" + (if (s.risky.isNotEmpty()) ", plus souvent aux moments à risque" else "") +
                when (store.interruptMode) {
                    Interrupt.MODE_ALWAYS -> ", en plein écran."
                    Interrupt.MODE_HALF -> ", un sur deux en plein écran."
                    Interrupt.MODE_RISKY -> ", en plein écran aux moments à risque."
                    else -> "."
                }
        }
        card.addView(ui.text(title, 16f, bold = true))
        card.addView(ui.text(body, 14f, ui.muted), ui.lp(top = 2f))
        if (Reminders.isPaused(store, now)) card.addView(ui.button("Reprendre", Ui.INK, filled = false) {
            store.pausedUntil = 0; Reminders.reschedule(this, newDraw = true); render()
        }, ui.lp(top = 10f))
        if (testTab == null && !Reminders.canNotify(this)) {
            card.addView(ui.text("Les notifications sont bloquées : aucun rappel ne peut s'afficher.", 14f, Ui.SLIP, bold = true),
                ui.lp(top = 8f))
            card.addView(ui.button("Autoriser les notifications", Ui.SLIP) { askNotifications() }, ui.lp(top = 8f))
        }
        if (testTab == null && store.enabled && store.interruptMode != Interrupt.MODE_NOTIF && !Interrupt.canOverlay(this)) {
            card.addView(ui.text("Le plein écran ne s'ouvrira que téléphone verrouillé : autorise « Afficher par-dessus les autres applis ».",
                14f, Ui.SLIP), ui.lp(top = 8f))
            card.addView(ui.button("Autoriser", Ui.SLIP) {
                runCatching { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
            }, ui.lp(top = 8f))
        }
        return card
    }

    private fun askNotifications() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) ||
            getSharedPreferences("croix", MODE_PRIVATE).getInt("notifAsks", 0) == 0) {
            getSharedPreferences("croix", MODE_PRIVATE).edit().putInt("notifAsks", 1).apply()
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        } else {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }

    // ------------------------------------------------------------ Mes impulsions

    private fun croixPage() {
        header("Mes impulsions", help = Guide.CROIX, sub = "Pour chaque impulsion : ce que tu veux arrêter, et ce que tu fais à la place. Le « à la place » compte le plus : " +
            "le cerveau suit mieux « fais ça » que « ne fais pas ça ».")
        val list = store.croix
        list.forEach { c ->
            val cardV = ui.card().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                alpha = if (c.active) 1f else 0.55f
                setOnClickListener { editCroix(c) }
                setOnLongClickListener { deleteCroix(c); true }
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(ui.text("✕ ${c.avoid}", 17f, bold = true))
            texts.addView(ui.text("→ ${c.instead}", 15f, ui.muted), ui.lp(top = 4f))
            cardV.addView(texts, ui.lp(w = 0, weight = 1f))
            cardV.addView(Switch(this).apply {
                isChecked = c.active
                contentDescription = "Active"
                setOnCheckedChangeListener { _, v -> store.saveCroix(c.copy(active = v)); Reminders.reschedule(this@MainActivity); render() }
            })
            page.addView(cardV, ui.lp(top = 12f))
        }
        if (list.none { it.active }) page.addView(ui.text("Aucune impulsion active : les rappels ne parleront que de façon générale.",
            14f, Ui.SLIP), ui.lp(top = 8f))
        page.addView(ui.button("+ Nouvelle impulsion", Ui.INK, filled = false) { editCroix(null) }, ui.lp(top = 16f))
        page.addView(ui.text("Touche une impulsion pour la modifier, appui long pour la supprimer.", 13f, ui.muted).apply {
            gravity = Gravity.CENTER
        }, ui.lp(top = 8f))

        val ideas = Content.SUGGESTIONS.filter { (a, _) -> list.none { it.avoid.equals(a, true) } }
        if (ideas.isNotEmpty()) {
            page.addView(ui.sectionTitle("Idées"))
            page.addView(ui.flow(ideas.map { (a, i) ->
                ui.text("+ $a", 14f, Ui.INK).apply {
                    background = ui.rounded(ui.inkSoft, 100f)
                    setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
                    setOnClickListener { store.saveCroix(Croix(store.newId(), a, i)); Reminders.reschedule(this@MainActivity); render() }
                }
            }))
        }
    }

    private fun field(hint: String, value: String) = EditText(this).apply {
        this.hint = hint
        setText(value)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }

    private fun editCroix(c: Croix?) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(20f), ui.px(8f), ui.px(20f), 0)
        }
        box.addView(ui.text("Ce que je veux éviter", 13f, ui.muted, bold = true))
        val avoid = field("Ex. : me moquer de quelqu'un", c?.avoid ?: "")
        box.addView(avoid)
        box.addView(ui.text("Ce que je fais à la place", 13f, ui.muted, bold = true), ui.lp(top = 12f))
        val instead = field("Ex. : je pose une question sincère", c?.instead ?: "")
        box.addView(instead)
        box.addView(ui.text("Concret et faisable en 3 secondes : « je me tais et je souris », « je dis : on en reparle ».",
            13f, ui.muted), ui.lp(top = 8f))
        AlertDialog.Builder(this)
            .setTitle(if (c == null) "Nouvelle impulsion" else "Modifier l'impulsion")
            .setView(box)
            .setPositiveButton("Enregistrer") { _, _ ->
                val a = avoid.text.toString().trim()
                val i = instead.text.toString().trim()
                if (a.isEmpty()) return@setPositiveButton
                store.saveCroix(Croix(c?.id ?: store.newId(), a, i.ifEmpty { "Je respire et je me tais trois secondes." }, c?.active ?: true))
                Reminders.reschedule(this)
                render()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun deleteCroix(c: Croix) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer cette impulsion ?")
            .setMessage(c.avoid + "\n\nLe carnet garde ce que tu as déjà noté.")
            .setPositiveButton("Supprimer") { _, _ -> store.deleteCroix(c.id); Reminders.reschedule(this); render() }
            .setNegativeButton("Annuler", null)
            .show()
    }

    // ------------------------------------------------------------ Carnet

    private fun journal() {
        header("Carnet", help = Guide.CARNET)
        val e = store.entries
        val wk = Stats.week(e, today(), zone)
        val sum = ui.card()
        val rate = Stats.holdRate(wk)
        sum.addView(ui.text(if (rate == null) "Rien de noté cette semaine." else "Cette semaine, tu as tenu bon $rate % des fois notées.",
            17f, bold = true))
        sum.addView(ui.text("Tenu bon ${Content.times(wk.held)} · ${wk.slips} dérapage${if (wk.slips > 1) "s" else ""} · " +
            "${wk.repaired} réparé${if (wk.repaired > 1) "s" else ""}", 14f, ui.muted), ui.lp(top = 4f))
        page.addView(sum, ui.lp(top = 12f))

        page.addView(ui.sectionTitle("Les 7 derniers jours"))
        val days = ui.card()
        days.addView(ChartView(this, ui).apply { this.days = Stats.lastDays(e, today(), zone) })
        val legend = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER }
        legend.addView(ui.text("●  tenu bon", 13f, Ui.HELD))
        legend.addView(ui.text("●  dérapé", 13f, Ui.SLIP).apply { setPadding(ui.px(20f), 0, 0, 0) })
        days.addView(legend, ui.lp(top = 6f))
        page.addView(days)

        val hours = Stats.slipHours(e, zone)
        if (hours.sum() >= 2) {
            page.addView(ui.sectionTitle("Les heures où ça dérape"))
            val hc = ui.card()
            hc.addView(ChartView(this, ui).apply { this.hours = hours })
            val peak = hours.indices.maxBy { hours[it] }
            hc.addView(ui.text("C'est autour de ${peak}h que ça arrive le plus.", 15f), ui.lp(top = 8f))
            val start = Math.floorMod(peak - 1, 24) * 60
            val end = Math.floorMod(peak + 2, 24) * 60
            if (store.risky.none { it.startMin == start && it.endMin == end }) {
                hc.addView(ui.button("Plus de rappels de ${Planner.hhmm(start)} à ${Planner.hhmm(end)}", Ui.INK, filled = false, sp = 14f) {
                    store.risky = store.risky + RiskSlot(RiskSlot.EVERY_DAY, start, end)
                    Reminders.reschedule(this, newDraw = true)
                    Toast.makeText(this, "Moment à risque ajouté.", Toast.LENGTH_SHORT).show()
                    render()
                }, ui.lp(top = 8f))
            }
            page.addView(hc)
        }

        val trig = Stats.topTriggers(e).take(5)
        if (trig.isNotEmpty()) {
            page.addView(ui.sectionTitle("Ce qui fait déraper"))
            val tc = ui.card()
            val max = trig.first().second
            trig.forEach { (name, n) ->
                val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
                r.addView(ui.text(name, 14f), LinearLayout.LayoutParams(ui.px(130f), WRAP_CONTENT))
                val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
                bar.addView(View(this).apply { background = ui.rounded(Ui.SLIP, 6f) },
                    LinearLayout.LayoutParams(0, ui.px(12f), n.toFloat()))
                bar.addView(View(this), LinearLayout.LayoutParams(0, ui.px(12f), (max - n).toFloat() + 0.001f))
                r.addView(bar, ui.lp(w = 0, weight = 1f))
                r.addView(ui.text(n.toString(), 14f, ui.muted, bold = true).apply { setPadding(ui.px(8f), 0, 0, 0) })
                tc.addView(r, ui.lp(top = 4f, bottom = 4f))
            }
            page.addView(tc)
        }

        page.addView(ui.sectionTitle("Historique"))
        if (e.isEmpty()) page.addView(ui.text("Le carnet se remplit avec les boutons « J'ai tenu bon » et « J'ai dérapé », ici ou dans les notifications.",
            15f, ui.muted))
        e.sortedByDescending { it.time }.take(60).forEach { page.addView(entryRow(it), ui.lp(bottom = 8f)) }
    }

    private fun whenLabel(t: Long): String {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        val d = z.toLocalDate()
        val day = when (d) {
            today() -> "Aujourd'hui"
            today().minusDays(1) -> "Hier"
            else -> DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH).format(d).replaceFirstChar { it.uppercase() }
        }
        return "$day, ${DateTimeFormatter.ofPattern("HH:mm").format(z)}"
    }

    private fun entryRow(en: Entry): View {
        val row = ui.card(14f).apply {
            orientation = LinearLayout.HORIZONTAL
            setOnLongClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("Effacer cette ligne du carnet ?")
                    .setPositiveButton("Effacer") { _, _ -> store.deleteEntry(en.id); CroixWidget.updateAll(this@MainActivity); render() }
                    .setNegativeButton("Annuler", null).show()
                true
            }
        }
        val color = when { en.kind == Kind.HELD -> Ui.HELD; en.repaired -> Ui.REPAIR; else -> Ui.SLIP }
        row.addView(View(this).apply { background = ui.rounded(color, 100f) },
            LinearLayout.LayoutParams(ui.px(10f), ui.px(10f)).apply { topMargin = ui.px(6f) })
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(ui.px(12f), 0, 0, 0) }
        val label = when { en.kind == Kind.HELD -> "Tenu bon"; en.repaired -> "Dérapage, réparé"; else -> "Dérapage" }
        val c = store.croixById(en.croixId)
        t.addView(ui.text(label + (c?.let { " · ${it.avoid}" } ?: ""), 15f, bold = true))
        t.addView(ui.text(whenLabel(en.time), 13f, ui.muted))
        if (en.triggers.isNotEmpty()) t.addView(ui.text(en.triggers.joinToString(" · "), 13f, Ui.SLIP), ui.lp(top = 2f))
        if (en.note.isNotBlank()) t.addView(ui.text("« ${en.note} »", 14f), ui.lp(top = 2f))
        row.addView(t, ui.lp(w = 0, weight = 1f))
        if (en.kind == Kind.SLIP && !en.repaired) {
            row.addView(ui.text("Réparer →", 14f, Ui.REPAIR, bold = true).apply {
                setPadding(ui.px(8f), ui.px(4f), 0, ui.px(4f))
                setOnClickListener { startActivity(Intent(this@MainActivity, RepairActivity::class.java).putExtra("entry", en.id)) }
            })
        }
        return row
    }

    // ------------------------------------------------------------ Réglages

    private fun switchRow(title: String, sub: String?, on: Boolean, onChange: (Boolean) -> Unit): View {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        t.addView(ui.text(title, 16f, bold = true))
        if (sub != null) t.addView(ui.text(sub, 13f, ui.muted))
        r.addView(t, ui.lp(w = 0, weight = 1f))
        r.addView(Switch(this).apply { isChecked = on; setOnCheckedChangeListener { _, v -> onChange(v) } })
        return r
    }

    private fun pickTime(min: Int, onPick: (Int) -> Unit) =
        TimePickerDialog(this, { _, h, m -> onPick(h * 60 + m) }, min / 60, min % 60, true).show()

    @SuppressLint("BatteryLife")
    private fun settings() {
        header("Réglages", help = "")
        val changed = { Reminders.reschedule(this, newDraw = true); render() }

        val main = ui.card()
        main.addView(switchRow("Rappels imprévisibles", "Tes impulsions et quoi faire à la place, à des moments surprises.", store.enabled) {
            store.enabled = it; changed()
        })
        main.addView(ui.text("Combien ?", 14f, ui.muted, bold = true), ui.lp(top = 16f, bottom = 6f))
        main.addView(ui.flow(Planner.INTENSITY_LABELS.mapIndexed { i, l ->
            ui.text("$l · ≈${Planner.PER_DAY[i]}/jour", 14f, if (i == store.intensity) Color.WHITE else ui.textC).apply {
                background = if (i == store.intensity) ui.rounded(Ui.INK, 100f) else ui.rounded(0, 100f, ui.line)
                setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
                setOnClickListener { store.intensity = i; changed() }
            }
        }))
        main.addView(ui.text("Quand ?", 14f, ui.muted, bold = true), ui.lp(top = 16f, bottom = 6f))
        val hours = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
        hours.addView(ui.text("De ", 16f))
        hours.addView(ui.button(Planner.hhmm(store.startMin), Ui.INK, filled = false, sp = 15f) {
            pickTime(store.startMin) { store.startMin = it; changed() }
        })
        hours.addView(ui.text("  à  ", 16f))
        hours.addView(ui.button(Planner.hhmm(store.endMin), Ui.INK, filled = false, sp = 15f) {
            pickTime(store.endMin) { store.endMin = it; changed() }
        })
        main.addView(hours)
        main.addView(ui.text("Jamais deux rappels à moins de 15 minutes. Le bilan du soir arrive à l'heure de fin.", 13f, ui.muted),
            ui.lp(top = 8f))
        main.addView(helpLink(Guide.RAPPELS, "Pourquoi des rappels surprises ?"), ui.lp(top = 4f))
        page.addView(main, ui.lp(top = 12f))

        // Plein écran.
        page.addView(ui.sectionTitle("Comment ?"))
        val how = ui.card()
        how.addView(ui.flow(Interrupt.MODE_LABELS.mapIndexed { i, l ->
            ui.text(l, 14f, if (i == store.interruptMode) Color.WHITE else ui.textC).apply {
                background = if (i == store.interruptMode) ui.rounded(Ui.INK, 100f) else ui.rounded(0, 100f, ui.line)
                setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
                setOnClickListener { store.interruptMode = i; render() }
            }
        }))
        how.addView(ui.text(when (store.interruptMode) {
            Interrupt.MODE_NOTIF -> "Une simple notification, qu'on peut balayer."
            Interrupt.MODE_ALWAYS -> "Chaque rappel prend tout l'écran."
            Interrupt.MODE_HALF -> "Au hasard, un rappel sur deux prend tout l'écran : encore moins prévisible."
            else -> "Plein écran pendant les moments à risque, notification le reste du temps."
        } + if (store.interruptMode != Interrupt.MODE_NOTIF)
            " Jamais pendant un appel, et « Ne pas déranger » est respecté : ces fois-là, c'est une notification." else "",
            13f, ui.muted), ui.lp(top = 8f))
        if (store.interruptMode != Interrupt.MODE_NOTIF) {
            how.addView(ui.text("Impossible de fermer pendant", 14f, ui.muted, bold = true), ui.lp(top = 16f, bottom = 6f))
            how.addView(ui.flow(Interrupt.LOCK_CHOICES.map { sec ->
                ui.text("$sec s", 14f, if (sec == store.lockSeconds) Color.WHITE else ui.textC).apply {
                    background = if (sec == store.lockSeconds) ui.rounded(Ui.INK, 100f) else ui.rounded(0, 100f, ui.line)
                    setPadding(ui.px(14f), ui.px(6f), ui.px(14f), ui.px(6f))
                    setOnClickListener { store.lockSeconds = sec; render() }
                }
            }))
            how.addView(View(this), ui.lp(h = ui.px(14f)))
            how.addView(switchRow("Son", "Un petit carillon. Le mode silencieux ou vibreur du téléphone est toujours respecté.",
                store.sound) { store.sound = it })
            if (testTab != null || !Interrupt.canOverlay(this)) {
                how.addView(ui.text("Pour prendre tout l'écran même pendant que tu utilises ton téléphone, Impulsions a besoin " +
                    "de l'autorisation « Afficher par-dessus les autres applis ». Sans elle, le plein écran ne s'ouvre que " +
                    "quand le téléphone est verrouillé.", 13f, Ui.SLIP), ui.lp(top = 14f))
                how.addView(ui.button("Autoriser", Ui.SLIP, sp = 14f) {
                    runCatching { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
                }, ui.lp(top = 8f))
            }
            if (testTab == null && !Interrupt.canFullScreenIntent(this)) {
                how.addView(ui.text("Android bloque les notifications plein écran d'Impulsions.", 13f, Ui.SLIP), ui.lp(top = 14f))
                how.addView(ui.button("Débloquer", Ui.SLIP, sp = 14f) {
                    runCatching { startActivity(Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:$packageName"))) }
                }, ui.lp(top = 8f))
            }
            how.addView(ui.button("Essayer le plein écran", Ui.INK, filled = false, sp = 14f) {
                startActivity(Interrupt.intent(this, Reminders.pickMessage(this, false), 0).putExtra("sound", true))
            }, ui.lp(top = 12f))
        }
        how.addView(helpLink(Guide.AUTORISATIONS, "Les autorisations, expliquées"), ui.lp(top = 6f))
        page.addView(how)

        // Moments à risque.
        page.addView(ui.sectionTitle("Moments à risque"))
        val risk = ui.card()
        risk.addView(ui.text("Deux fois plus de rappels pendant ces moments : repas avec les collègues, soirées, fin de journée fatigante…",
            14f, ui.muted))
        store.risky.forEachIndexed { idx, r ->
            risk.addView(ui.text("${Planner.daysLabel(r.days)}, de ${Planner.hhmm(r.startMin)} à ${Planner.hhmm(r.endMin)}   ✕", 16f).apply {
                setPadding(0, ui.px(10f), 0, ui.px(4f))
                setOnClickListener {
                    AlertDialog.Builder(this@MainActivity).setTitle("Retirer ce moment ?")
                        .setPositiveButton("Retirer") { _, _ -> store.risky = store.risky.filterIndexed { i, _ -> i != idx }; changed() }
                        .setNegativeButton("Annuler", null).show()
                }
            })
        }
        risk.addView(ui.button("+ Ajouter un moment", Ui.INK, filled = false, sp = 14f) { addRisk() }, ui.lp(top = 10f))
        risk.addView(helpLink(Guide.RISQUE), ui.lp(top = 4f))
        page.addView(risk)

        // Agenda, bilan, discrétion.
        page.addView(ui.sectionTitle("Autres rappels"))
        val other = ui.card()
        other.addView(switchRow("Avant mes rendez-vous",
            "${store.beforeMinutes} min avant chaque événement de l'agenda : quoi faire à la place, à garder en tête pour ce moment.",
            store.beforeEvents) {
            store.beforeEvents = it
            if (it && !Reminders.canReadCalendar(this)) requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), REQ_CAL)
            else changed()
        })
        if (store.beforeEvents) other.addView(ui.flow(listOf(5, 10, 15, 30).map { m ->
            ui.text("$m min", 14f, if (m == store.beforeMinutes) Color.WHITE else ui.textC).apply {
                background = if (m == store.beforeMinutes) ui.rounded(Ui.INK, 100f) else ui.rounded(0, 100f, ui.line)
                setPadding(ui.px(14f), ui.px(6f), ui.px(14f), ui.px(6f))
                setOnClickListener { store.beforeMinutes = m; store.lastPrimed = ""; changed() }
            }
        }).apply { setPadding(0, ui.px(8f), 0, 0) })
        other.addView(View(this), ui.lp(h = ui.px(14f)))
        other.addView(switchRow("Bilan du soir", "Une notification à ${Planner.hhmm(store.endMin)} pour noter la journée.", store.evening) {
            store.evening = it; changed()
        })
        other.addView(View(this), ui.lp(h = ui.px(14f)))
        other.addView(switchRow("Discret sur l'écran verrouillé", "Affiche seulement « Impulsions — petit rappel » quand le téléphone est verrouillé.",
            store.discreet) { store.discreet = it; render() })
        page.addView(other)

        // Pause.
        page.addView(ui.sectionTitle("Faire une pause"))
        val pause = ui.card()
        val pr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
        pr.addView(ui.button("1 heure", Ui.INK, filled = false, sp = 14f) {
            store.pausedUntil = now() + 3_600_000L; changed()
        }, ui.lp(w = 0, weight = 1f))
        pr.addView(ui.button("Jusqu'à demain", Ui.INK, filled = false, sp = 14f) {
            store.pausedUntil = Planner.nextWindowStart(now(), store.plannerSettings(), zone); changed()
        }, ui.lp(w = 0, weight = 1f).apply { leftMargin = ui.px(8f) })
        pause.addView(pr)
        if (Reminders.isPaused(store)) pause.addView(ui.button("Reprendre maintenant", Ui.INK, sp = 14f) {
            store.pausedUntil = 0; changed()
        }, ui.lp(top = 8f))
        pause.addView(ui.button("Envoyer un rappel maintenant (essai)", Ui.INK, filled = false, sp = 14f) {
            if (!Reminders.canNotify(this)) askNotifications() else Reminders.fireReminder(this, force = true)
        }, ui.lp(top = 8f))
        page.addView(pause)

        if (testTab == null && !getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)) {
            val bat = ui.card()
            bat.addView(ui.text("Des rappels n'arrivent pas ?", 16f, bold = true))
            bat.addView(ui.text("Certains téléphones endorment les applis pour économiser la batterie. Autorise Impulsions à fonctionner en arrière-plan.",
                14f, ui.muted), ui.lp(top = 2f))
            bat.addView(ui.button("Autoriser", Ui.INK, filled = false, sp = 14f) {
                runCatching {
                    startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
                }
            }, ui.lp(top = 8f))
            page.addView(bat, ui.lp(top = 12f))
        }

        page.addView(ui.sectionTitle("À savoir"))
        val about = ui.card()
        about.addView(ui.text("Tout reste sur ton téléphone : Impulsions n'a même pas accès à Internet.", 14f))
        about.addView(ui.text("Impulsions aide à créer un réflexe, mais ne remplace pas un suivi. Un psy formé aux TCC pour le TDAH, " +
            "ou ton médecin pour le traitement, peuvent t'aider à aller beaucoup plus loin.", 14f, ui.muted), ui.lp(top = 8f))
        about.addView(ui.text("Impulsions ${runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""}",
            12f, ui.muted), ui.lp(top = 8f))
        page.addView(about)
    }

    private fun addRisk() {
        val presets = arrayOf("Tous les jours", "En semaine", "Le week-end")
        val masks = intArrayOf(RiskSlot.EVERY_DAY, RiskSlot.WEEKDAYS, 0b1100000)
        AlertDialog.Builder(this).setTitle("Quels jours ?").setItems(presets) { _, which ->
            Toast.makeText(this, "Heure de début", Toast.LENGTH_SHORT).show()
            pickTime(12 * 60) { start ->
                Toast.makeText(this, "Heure de fin", Toast.LENGTH_SHORT).show()
                pickTime(minOf(start + 120, 23 * 60 + 59)) { end ->
                    store.risky = store.risky + RiskSlot(masks[which], start, end)
                    Reminders.reschedule(this, newDraw = true)
                    render()
                }
            }
        }.show()
    }
}
