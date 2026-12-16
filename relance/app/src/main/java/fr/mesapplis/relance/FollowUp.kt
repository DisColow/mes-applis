package fr.mesapplis.relance

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import java.time.LocalDate

/**
 * « Et ensuite ? » : après avoir terminé une tâche ou un événement, on peut taper la prochaine étape,
 * qui devient une tâche Google Tasks (dans la même liste pour une tâche, dans la liste par défaut pour un événement).
 */
object FollowUp {
    /** Faut-il proposer une suite ? */
    fun wanted(ctx: Context): Boolean {
        val p = Prefs(ctx)
        return p.askFollowUp && p.tasksConnected
    }

    fun notes(sourceTitle: String) = "Suite de « $sourceTitle » (Relance)."

    /** Crée la tâche suivante en arrière-plan (réessayé sans réseau). */
    fun create(ctx: Context, title: String, sourceTitle: String, listId: String, today: Boolean) {
        val t = title.trim()
        if (t.isEmpty()) return
        ActionReceiver.work(ctx, ActionReceiver.TASK_CREATE, mapOf(
            "title" to t,
            "notes" to notes(sourceTitle),
            "listId" to listId.ifEmpty { "@default" },
            "due" to if (today) LocalDate.now().toString() else "",
        ))
    }

    /**
     * Petite fenêtre dans l'appli. [onCreated] est appelé quand une suite a été ajoutée.
     * [force] l'affiche même hors connexion (captures d'écran).
     */
    fun ask(act: Activity, sourceTitle: String, listId: String, force: Boolean = false, onCreated: () -> Unit = {}) {
        if (!force && !wanted(act)) return
        if (act.isFinishing || act.isDestroyed) return
        val ui = Ui(act)
        val d = Dialog(act)
        val box = ui.vbox().apply {
            background = ui.rounded(Color.WHITE, 28f)
            setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(14))
        }
        box.addView(ui.text("✅ C'est fait ! Et ensuite ?", 19f, Pal.INK, ui.bold))
        box.addView(ui.text("« $sourceTitle »", 13.5f, Pal.MUTED, lines = 2).apply {
            setPadding(0, ui.dp(6), 0, 0)
        })
        box.addView(ui.text("Une prochaine étape ? Écris-la, elle devient une tâche.", 14f, Pal.INK).apply {
            setPadding(0, ui.dp(14), 0, ui.dp(10))
        })
        val input = EditText(act).apply {
            hint = "Ex. envoyer le compte rendu"
            textSize = 16f
            setTextColor(Pal.INK)
            setHintTextColor(Pal.MUTED)
            background = ui.rounded(Pal.ACCENT_SOFT, 16f)
            setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_DONE
            isSingleLine = true
        }
        box.addView(input, ui.lp())

        fun add(today: Boolean) {
            val text = input.text.toString().trim()
            if (text.isEmpty()) {
                input.error = "Écris la prochaine étape"
                return
            }
            if (!force) create(act.applicationContext, text, sourceTitle, listId, today)
            Toast.makeText(act, if (today) "Ajoutée pour aujourd'hui : $text" else "Ajoutée : $text", Toast.LENGTH_SHORT).show()
            d.dismiss()
            onCreated()
        }
        input.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_DONE) { add(true); true } else false }

        val buttons = ui.hbox().apply { setPadding(0, ui.dp(16), 0, 0) }
        buttons.addView(ui.pill("Pour aujourd'hui", Pal.ACCENT, Ui.Style.FILLED) { add(true) },
            ui.lp(0, -2, 1f).apply { marginEnd = ui.dp(8) })
        buttons.addView(ui.pill("Sans date", Pal.ACCENT, Ui.Style.TONAL) { add(false) }, ui.lp(0, -2, 1f))
        box.addView(buttons)
        box.addView(ui.pill("Rien, merci", Pal.MUTED, Ui.Style.TEXT) { d.dismiss() }, ui.lp(-2, -2).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = ui.dp(6)
        })

        d.setContentView(box)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout((act.resources.displayMetrics.widthPixels * 0.9f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        }
        d.show()
        input.requestFocus()
    }
}
