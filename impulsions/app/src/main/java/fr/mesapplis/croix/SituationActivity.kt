package fr.mesapplis.croix

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

/**
 * Créer ou modifier une situation : son nom, les impulsions qu'elle cible, son rythme,
 * et les plages horaires où elle s'active toute seule.
 */
class SituationActivity : Activity() {
    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var col: LinearLayout
    private lateinit var nameField: EditText
    private lateinit var body: LinearLayout

    private var existing: Situation? = null
    private val chosen = mutableSetOf<Long>()
    private var intense = false
    private val slots = mutableListOf<RiskSlot>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        existing = store.situationById(intent.getLongExtra("id", -1L).takeIf { it >= 0 })
        existing?.let { s ->
            chosen += s.croixIds
            intense = s.intense
            slots += s.slots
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

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(ui.logo(), LinearLayout.LayoutParams(ui.px(34f), ui.px(34f)))
        head.addView(ui.text(if (existing == null) "Nouvelle situation" else "Modifier la situation", 26f, bold = true).apply {
            setPadding(ui.px(10f), 0, 0, 0)
        }, ui.lp(w = 0, weight = 1f))
        col.addView(head, ui.lp(top = 4f))
        col.addView(ui.text("Une situation, c'est un moment où certaines impulsions reviennent plus souvent. Pendant ce moment, " +
            "Impulsions te les rappelle davantage.", 15f, ui.muted), ui.lp(top = 6f))

        col.addView(ui.label("Nom de la situation", ui.situC), ui.lp(top = 20f))
        nameField = EditText(this).apply {
            hint = "Ex. : soirée entre amis"
            setText(existing?.name ?: intent.getStringExtra("name") ?: "")
            setTextColor(ui.textC)
            setHintTextColor(ui.muted)
            textSize = 17f
            background = ui.rounded(ui.card, 14f, ui.line)
            setPadding(ui.px(14f), ui.px(12f), ui.px(14f), ui.px(12f))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        col.addView(nameField, ui.lp(top = 6f))

        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(body)
        renderBody()
    }

    /** Une option à cocher dans une carte (impulsion, rythme). */
    private fun option(title: String, sub: String?, on: Boolean, round: Boolean, onClick: () -> Unit): View {
        val card = ui.card(14f).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = ui.rounded(ui.card, 18f, if (on) ui.situC else ui.line)
            setOnClickListener { onClick() }
        }
        card.addView(ui.text(if (on) "✓" else "", 15f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = if (on) ui.rounded(ui.situC, if (round) 100f else 7f) else ui.rounded(0, if (round) 100f else 7f, ui.muted)
        }, LinearLayout.LayoutParams(ui.px(26f), ui.px(26f)))
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(ui.px(12f), 0, 0, 0) }
        t.addView(ui.text(title, 16f, bold = true))
        if (sub != null) t.addView(ui.text(sub, 13f, ui.muted), ui.lp(top = 2f))
        card.addView(t, ui.lp(w = 0, weight = 1f))
        return card
    }

    private fun renderBody() {
        body.removeAllViews()

        // 1. Les impulsions ciblées.
        body.addView(ui.label("Impulsions ciblées", ui.impulseC), ui.lp(top = 24f))
        body.addView(ui.text("Coche celles qui reviennent dans cette situation. Pendant la situation, huit rappels sur dix porteront sur elles ; " +
            "tes autres impulsions pourront encore apparaître, plus rarement, pour ne pas créer d'angle mort.", 14f, ui.muted), ui.lp(top = 4f))
        val croix = store.croix
        croix.forEach { c ->
            val sub = if (c.active) null else "Désactivée en temps normal : elle sera rappelée seulement pendant cette situation."
            body.addView(option(c.avoid, sub, c.id in chosen, round = false) {
                if (!chosen.remove(c.id)) chosen += c.id
                renderBody()
            }, ui.lp(top = 8f))
        }
        if (croix.isEmpty()) body.addView(ui.text("Tu n'as pas encore d'impulsion. Ajoute-en dans l'onglet « Impulsions ».", 14f, Ui.SLIP),
            ui.lp(top = 8f))
        else if (chosen.none { id -> croix.any { it.id == id } }) body.addView(ui.text("Aucune case cochée : la situation portera sur toutes tes impulsions actives.",
            13f, ui.situC, bold = true), ui.lp(top = 8f))

        // 2. Le rythme.
        body.addView(ui.label("Rythme des rappels", ui.boostC), ui.lp(top = 24f))
        body.addView(option("Renforcé", "Deux fois plus de rappels que d'habitude, pendant ta plage horaire et pendant celles de la situation.",
            !intense, round = true) { intense = false; renderBody() }, ui.lp(top = 8f))
        body.addView(option("Intensif", "Deux à trois rappels par heure, même en dehors de ta plage horaire. Pour les moments vraiment difficiles.",
            intense, round = true) { intense = true; renderBody() }, ui.lp(top = 8f))
        body.addView(ui.text("Dans les deux cas, les rappels arrivent toujours à des moments imprévisibles.", 13f, ui.muted), ui.lp(top = 8f))

        // 3. Quand.
        body.addView(ui.label("Quand s'active-t-elle ?", ui.situC), ui.lp(top = 24f))
        body.addView(ui.text("Tu peux toujours l'activer à la main, depuis l'accueil. Si elle revient à heures fixes (le midi au travail, " +
            "le vendredi soir…), ajoute une plage horaire. Au début de la plage, Impulsions te demande si tu veux l'activer ; " +
            "sans réponse au bout de ${store.askDelayMin} minutes, elle s'active toute seule.", 14f, ui.muted), ui.lp(top = 4f))
        slots.forEachIndexed { i, r ->
            val row = ui.card(14f).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(ui.text(Content.slotLabel(r), 15f), ui.lp(w = 0, weight = 1f))
            row.addView(ui.text("✕", 18f, ui.muted, bold = true).apply {
                gravity = Gravity.CENTER
                contentDescription = "Retirer cette plage"
                setOnClickListener { slots.removeAt(i); renderBody() }
            }, LinearLayout.LayoutParams(ui.px(40f), ui.px(40f)))
            body.addView(row, ui.lp(top = 8f))
        }
        if (slots.isEmpty()) body.addView(ui.text("Pas de plage horaire : seulement à la main.", 14f, ui.textC), ui.lp(top = 8f))
        body.addView(ui.button("+ Ajouter une plage horaire", ui.situC, filled = false, sp = 14f) { addSlot() }, ui.lp(top = 10f))

        // 4. Enregistrer.
        body.addView(ui.button("Enregistrer", ui.situC) { save() }, ui.lp(top = 28f))
        existing?.let { s ->
            body.addView(ui.button("Supprimer cette situation", Ui.SLIP, filled = false, sp = 14f) {
                AlertDialog.Builder(this).setTitle("Supprimer cette situation ?")
                    .setMessage(s.name + "\n\nTes impulsions et le carnet ne changent pas.")
                    .setPositiveButton("Supprimer") { _, _ ->
                        store.deleteSituation(s.id)
                        Reminders.reschedule(this, newDraw = true)
                        finish()
                    }
                    .setNegativeButton("Annuler", null).show()
            }, ui.lp(top = 10f))
        }
    }

    private fun pickTime(min: Int, onPick: (Int) -> Unit) =
        TimePickerDialog(this, { _, h, m -> onPick(h * 60 + m) }, min / 60, min % 60, true).show()

    /** Jours (préréglages ou au choix), puis heure de début, puis heure de fin. */
    private fun addSlot() {
        val presets = arrayOf("Tous les jours", "En semaine", "Le week-end", "Choisir les jours…")
        val masks = intArrayOf(RiskSlot.EVERY_DAY, RiskSlot.WEEKDAYS, 0b1100000)
        AlertDialog.Builder(this).setTitle("Quels jours ?").setItems(presets) { _, which ->
            if (which < 3) pickHours(masks[which]) else pickDays()
        }.show()
    }

    private fun pickDays() {
        val names = arrayOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")
        val checked = BooleanArray(7)
        AlertDialog.Builder(this).setTitle("Quels jours ?")
            .setMultiChoiceItems(names, checked) { _, i, on -> checked[i] = on }
            .setPositiveButton("Suivant") { _, _ ->
                val mask = checked.indices.filter { checked[it] }.sumOf { 1 shl it }
                if (mask == 0) Toast.makeText(this, "Choisis au moins un jour.", Toast.LENGTH_SHORT).show() else pickHours(mask)
            }
            .setNegativeButton("Annuler", null).show()
    }

    private fun pickHours(mask: Int) {
        Toast.makeText(this, "Choisis l'heure de début.", Toast.LENGTH_SHORT).show()
        pickTime(19 * 60) { start ->
            Toast.makeText(this, "Choisis l'heure de fin.", Toast.LENGTH_SHORT).show()
            pickTime((start + 180) % 1440) { end ->
                slots += RiskSlot(mask, start, end)
                renderBody()
            }
        }
    }

    private fun save() {
        val name = nameField.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "Donne un nom à ta situation.", Toast.LENGTH_SHORT).show()
            nameField.requestFocus()
            return
        }
        val ids = store.croix.map { it.id }.filter { it in chosen }
        store.saveSituation(Situation(existing?.id ?: store.newId(), name, ids, intense, slots.toList()))
        Reminders.reschedule(this, newDraw = true)
        Toast.makeText(this, "La situation « $name » est enregistrée.", Toast.LENGTH_SHORT).show()
        finish()
    }
}
