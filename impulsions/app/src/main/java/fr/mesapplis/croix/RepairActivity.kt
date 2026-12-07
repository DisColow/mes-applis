package fr.mesapplis.croix

import android.app.Activity
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import java.time.LocalDate
import java.time.ZoneId

/**
 * « J'ai dérapé » : on le note en dix secondes (sans se flageller), puis on prépare la réparation.
 * Réparer vite et sincèrement compte plus, pour les autres, que de ne jamais déraper.
 */
class RepairActivity : Activity() {
    companion object {
        /** Pour les captures : 0 = noter, 1 = réparer. */
        var testStep: Int? = null
    }

    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var col: LinearLayout
    private var entry: Entry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        intent.getIntExtra("notif", 0).takeIf { it != 0 }?.let {
            getSystemService(NotificationManager::class.java).cancel(it)
        }
        val root = FrameLayout(this).apply { setBackgroundColor(ui.bg) }
        val scroll = ScrollView(this)
        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(16f), ui.px(16f), ui.px(16f), ui.px(32f))
        }
        scroll.addView(col)
        root.addView(scroll)
        ui.keepClearOfBars(root, withKeyboard = true)
        setContentView(root)

        val existing = intent.getLongExtra("entry", -1L)
        entry = store.entries.firstOrNull { it.id == existing }
        if (testStep == 1 && entry == null) entry = store.entries.lastOrNull { it.kind == Kind.SLIP }
        if (entry != null) repair() else note()
    }

    private fun edit(hint: String, lines: Int = 1) = EditText(this).apply {
        this.hint = hint
        setTextColor(ui.textC)
        setHintTextColor(ui.muted)
        textSize = 16f
        background = ui.rounded(ui.card, 14f, ui.line)
        setPadding(ui.px(14f), ui.px(12f), ui.px(14f), ui.px(12f))
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            (if (lines > 1) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)
        minLines = lines
        gravity = Gravity.TOP or Gravity.START
    }

    // ------------------------------------------------------------ 1. Noter

    private fun note() {
        col.removeAllViews()
        col.addView(ui.text("Ça arrive.", 30f, bold = true), ui.lp(top = 8f))
        col.addView(ui.text("Un dérapage ne fait pas de toi quelqu'un de mauvais. La honte fait plus déraper " +
            "que l'erreur : on note, on répare, on continue.", 16f, ui.muted), ui.lp(top = 6f))

        var croixId: Long? = intent.getLongExtra("croix", -1L).takeIf { it >= 0 }
        val all = store.croix
        if (all.isNotEmpty()) {
            col.addView(ui.sectionTitle("Quelle impulsion ?"))
            val chips = mutableListOf<android.widget.TextView>()
            fun refresh() = all.forEachIndexed { i, c ->
                val on = c.id == croixId
                chips[i].background = if (on) ui.rounded(Ui.SLIP, 100f) else ui.rounded(0, 100f, ui.line)
                chips[i].setTextColor(if (on) android.graphics.Color.WHITE else ui.textC)
            }
            all.forEach { c ->
                chips += ui.text(c.avoid, 14f).apply {
                    setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
                    setOnClickListener { croixId = if (croixId == c.id) null else c.id; refresh() }
                }
            }
            refresh()
            col.addView(ui.flow(chips))
        }

        col.addView(ui.sectionTitle("Qu'est-ce qui a joué ?"))
        val trig = mutableSetOf<String>()
        col.addView(ui.flow(Content.TRIGGERS.map { t -> ui.chip(t, false, Ui.SLIP) { if (it) trig += t else trig -= t } }))

        col.addView(ui.sectionTitle("En deux mots (pour toi seulement)"))
        val note = edit("Ce qui s'est passé…", 2)
        col.addView(note)

        fun save(): Entry {
            val e = Entry(store.newId(), Reminders.now(), Kind.SLIP, croixId, trig.toList(), note.text.toString().trim())
            store.addEntry(e)
            CroixWidget.updateAll(this)
            return e
        }
        col.addView(ui.button("Noter et préparer la réparation", Ui.REPAIR) {
            entry = save(); repair()
        }, ui.lp(top = 24f))
        col.addView(ui.button("Noter seulement", Ui.REPAIR, filled = false) {
            save(); Toast.makeText(this, "Noté.", Toast.LENGTH_SHORT).show(); finish()
        }, ui.lp(top = 8f))
    }

    // ------------------------------------------------------------ 2. Réparer

    private fun repair() {
        val e = entry ?: return
        col.removeAllViews()
        col.addView(ui.text("Réparer", 30f, bold = true), ui.lp(top = 8f))
        col.addView(ui.text("Réparer, c'est retourner voir la personne que tu as blessée pour t'excuser. Une phrase " +
            "blessante s'oublie vite ; ce dont les gens se souviennent, c'est que tu as pris la peine d'en reparler.",
            16f, ui.muted), ui.lp(top = 6f))

        val tips = ui.card()
        tips.addView(ui.label("Comment bien s'excuser", Ui.REPAIR))
        Content.REPAIR_TIPS.forEachIndexed { i, (title, body) ->
            tips.addView(ui.text("${i + 1}. $title", 16f, bold = true), ui.lp(top = if (i == 0) 10f else 14f))
            tips.addView(ui.text(body, 15f, ui.muted), ui.lp(top = 3f))
        }
        tips.addView(ui.text("ⓘ  En savoir plus dans le guide", 14f, Ui.INK, bold = true).apply {
            setPadding(0, ui.px(14f), 0, ui.px(2f))
            setOnClickListener { startActivity(Intent(this@RepairActivity, GuideActivity::class.java).putExtra("topic", Guide.REPARER)) }
        })
        col.addView(tips, ui.lp(top = 16f))

        col.addView(ui.sectionTitle("Ton message d'excuse"))
        col.addView(ui.text("Remplis les deux cases : Impulsions écrit un message d'excuse, que tu pourras ensuite modifier.",
            14f, ui.muted), ui.lp(bottom = 8f))
        val who = edit("À qui t'excuses-tu ? (prénom)")
        val what = edit("Ce que tu as dit ou fait (ex. : ma blague sur ta coupe)")
        val msg = edit("", 4)
        var touched = false
        fun regen() { if (!touched) msg.setText(Content.apology(who.text.toString(), what.text.toString())) }
        regen()
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = regen()
        }
        who.addTextChangedListener(watcher)
        what.addTextChangedListener(watcher)
        msg.setOnFocusChangeListener { _, f -> if (f) touched = true }
        col.addView(who)
        col.addView(what, ui.lp(top = 8f))
        col.addView(ui.text("Voici le message proposé. Change-le avec tes mots, pour qu'il sonne comme toi.", 13f, ui.muted), ui.lp(top = 12f, bottom = 4f))
        col.addView(msg)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
        row.addView(ui.button("Envoyer…", Ui.REPAIR) {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, msg.text.toString()), "Envoyer le message"))
        }, ui.lp(w = 0, weight = 1f))
        row.addView(ui.button("Copier", Ui.REPAIR, filled = false) {
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Excuses", msg.text))
            Toast.makeText(this, "Copié.", Toast.LENGTH_SHORT).show()
        }, ui.lp(w = 0, weight = 1f).apply { leftMargin = ui.px(8f) })
        col.addView(row, ui.lp(top = 12f))
        col.addView(ui.text("C'est encore mieux de le dire en face : le message peut alors te servir d'antisèche.", 13f, ui.muted),
            ui.lp(top = 8f))

        col.addView(ui.sectionTitle("Pas le bon moment ? Impulsions te le rappellera"))
        val zone = ZoneId.systemDefault()
        val now = Reminders.now()
        val tonight = Planner.nextAt(now, store.endMin - 60, zone)
        val tomorrow = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).plusMinutes(store.startMin + 60L).toInstant().toEpochMilli()
        fun later(at: Long, label: String) = ui.chip(label, false, Ui.REPAIR) {
            Reminders.scheduleRepair(this, e.id, at, who.text.toString().trim())
            Toast.makeText(this, "C'est noté : Impulsions te le rappellera (${label.lowercase()}).", Toast.LENGTH_SHORT).show()
            finish()
        }
        col.addView(ui.flow(listOf(
            later(now + 3_600_000L, "Dans 1 h"),
            later(tonight, "Ce soir (${Planner.hhmm(Math.floorMod(store.endMin - 60, 1440))})"),
            later(tomorrow, "Demain matin"),
        )))

        col.addView(ui.button(if (e.repaired) "Déjà réparé ✓" else "C'est réparé", Ui.HELD) {
            store.updateEntry(e.copy(repaired = true))
            CroixWidget.updateAll(this)
            Toast.makeText(this, "C'est réparé, et c'est ça qui compte.", Toast.LENGTH_SHORT).show()
            finish()
        }, ui.lp(top = 28f))
    }
}
