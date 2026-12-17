package fr.mesapplis.relance

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import java.time.LocalDate
import kotlin.concurrent.thread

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
     * La pop-up, aux couleurs de l'appli : bandeau dégradé avec une coche animée, puis le champ
     * « Et ensuite ? ». [close] ferme la fenêtre ; [created] est appelé quand une suite est ajoutée.
     * [dryRun] n'envoie rien à Google Tasks (captures d'écran).
     */
    fun view(act: Activity, sourceTitle: String, listId: String, dryRun: Boolean,
             close: () -> Unit, created: () -> Unit = {}): View {
        val ui = Ui(act)
        val r = ui.dpf(28f)
        val card = ui.vbox().apply {
            background = ui.rounded(Pal.CARD, 28f)
            clipToOutline = true
            elevation = ui.dpf(8f)
        }

        // Bandeau : coche animée, « Bravo, c'est fait ! » et le titre terminé.
        val head = ui.vbox().apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Pal.NIGHT, Pal.ACCENT, Pal.DAWN))
                .apply { cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) }
            setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(20))
        }
        val top = ui.hbox().apply { gravity = Gravity.CENTER_VERTICAL }
        val check = CheckCircle(act, Pal.GREEN)
        top.addView(FrameLayout(act).apply {
            background = ui.rounded(0x26FFFFFF, 100f)
            addView(check, FrameLayout.LayoutParams(ui.dp(40), ui.dp(40), Gravity.CENTER))
        }, LinearLayout.LayoutParams(ui.dp(54), ui.dp(54)).apply { marginEnd = ui.dp(14) })
        val titles = ui.vbox()
        titles.addView(ui.text("Bravo, c'est fait !", 20f, Color.WHITE, ui.bold))
        titles.addView(ui.text(sourceTitle, 13.5f, 0xD9FFFFFF.toInt(), lines = 2).apply {
            setPadding(0, ui.dp(5), 0, 0)
        })
        top.addView(titles, ui.lp(0, -2, 1f))
        head.addView(top)
        card.addView(head)

        // Corps : la question et le champ.
        val body = ui.vbox().apply { setPadding(ui.dp(22), ui.dp(18), ui.dp(22), ui.dp(12)) }
        body.addView(ui.text("Et ensuite ?", 18f, Pal.INK, ui.bold))
        body.addView(ui.text("Une prochaine étape ? Écris-la, elle devient une tâche.", 13.5f, Pal.MUTED).apply {
            setPadding(0, ui.dp(5), 0, ui.dp(14))
        })
        val input = EditText(act).apply {
            hint = "Ex. envoyer le compte rendu"
            textSize = 16f
            setTextColor(Pal.INK)
            setHintTextColor(Pal.alpha(Pal.MUTED, 0xAA))
            background = ui.rounded(Pal.ACCENT_SOFT, 16f, 1, Pal.alpha(Pal.ACCENT, 0x33))
            setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_DONE
            isSingleLine = true
        }
        body.addView(input, ui.lp())

        fun add(today: Boolean) {
            val text = input.text.toString().trim()
            if (text.isEmpty()) {
                input.error = "Écris la prochaine étape"
                return
            }
            if (!dryRun) create(act.applicationContext, text, sourceTitle, listId, today)
            Toast.makeText(act.applicationContext,
                if (today) "Ajoutée pour aujourd'hui : $text" else "Ajoutée : $text", Toast.LENGTH_SHORT).show()
            act.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(input.windowToken, 0)
            created()
            close()
        }
        input.setOnEditorActionListener { _, id, _ -> if (id == EditorInfo.IME_ACTION_DONE) { add(true); true } else false }

        val buttons = ui.hbox().apply { setPadding(0, ui.dp(16), 0, 0) }
        buttons.addView(ui.pill("Pour aujourd'hui", Pal.ACCENT, Ui.Style.FILLED, big = true) { add(true) },
            ui.lp(0, -2, 1f).apply { marginEnd = ui.dp(8) })
        buttons.addView(ui.pill("Sans date", Pal.ACCENT, Ui.Style.TONAL, big = true) { add(false) }, ui.lp(0, -2, 1f))
        body.addView(buttons)
        body.addView(ui.pill("Non, rien d'autre", Pal.MUTED, Ui.Style.TEXT) {
            act.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(input.windowToken, 0)
            close()
        }, ui.lp(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = ui.dp(6) })
        card.addView(body)

        // Arrivée en douceur, puis la coche se dessine.
        card.alpha = 0f; card.scaleX = 0.92f; card.scaleY = 0.92f
        card.post {
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).withEndAction { check.check {} }.start()
            input.requestFocus()
        }
        return card
    }

    /** Dans l'appli : la pop-up par-dessus l'écran en cours. */
    fun ask(act: Activity, sourceTitle: String, listId: String, force: Boolean = false, onClose: () -> Unit = {},
            onCreated: () -> Unit = {}) {
        if ((!force && !wanted(act)) || act.isFinishing || act.isDestroyed) { onClose(); return }
        val d = Dialog(act)
        d.setOnDismissListener { onClose() }
        d.setContentView(view(act, sourceTitle, listId, dryRun = force, close = { d.dismiss() }, created = onCreated))
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout((act.resources.displayMetrics.widthPixels * 0.9f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        d.show()
    }

    /**
     * Pour le bouton « C'est fait » d'une notification : ouvre [NextActivity], qui enregistre la réponse
     * puis montre la pop-up. [done] est l'intention habituelle (TASK_DONE ou EVENT_DONE).
     */
    fun activityIntent(ctx: Context, done: Intent, notifId: Int): Intent =
        Intent(ctx, NextActivity::class.java)
            .putExtras(done)
            .putExtra(NextActivity.EXTRA_DONE, done.action)
            .putExtra(ActionReceiver.EXTRA_NOTIF_ID, notifId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
}

/** Pop-up « Et ensuite ? » ouverte depuis le bouton « C'est fait » d'une notification. */
class NextActivity : Activity() {
    companion object {
        const val EXTRA_DONE = "doneAction"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val done = intent.getStringExtra(EXTRA_DONE)
        // La réponse « C'est fait » est enregistrée tout de suite, même si on ferme la pop-up sans rien écrire.
        if (savedInstanceState == null && done != null) {
            val app = applicationContext
            val notifId = intent.getIntExtra(ActionReceiver.EXTRA_NOTIF_ID, 0)
            val i = Intent(intent).setAction(done).setComponent(null)
            Notifier.cancel(app, notifId)
            thread {
                ActionReceiver().handle(app, i)
                Notifier.tidyGroups(app, removedId = notifId)
            }
        }
        val title = intent.getStringExtra("title").orEmpty()
        val listId = if (done == ActionReceiver.TASK_DONE) intent.getStringExtra("listId").orEmpty() else "@default"
        setContentView(FollowUp.view(this, title, listId, dryRun = false, close = { finish() }))
        window.setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        setFinishOnTouchOutside(true)
    }
}
