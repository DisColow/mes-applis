package fr.mesapplis.relance

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import kotlin.concurrent.thread

/**
 * Le bouton « Autre… » d'une question d'après événement : une petite fenêtre avec
 * « Dans 1 h », « N'a pas eu lieu » et « Ne plus me demander pour cet événement ».
 */
class ChoiceActivity : Activity() {
    companion object {
        const val ACTION = "fr.mesapplis.relance.EVENT_MORE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui = Ui(this)
        val title = intent.getStringExtra("title").orEmpty()
        val notifId = intent.getIntExtra(ActionReceiver.EXTRA_NOTIF_ID, 0)

        val card = ui.vbox().apply {
            background = ui.rounded(Pal.CARD, 28f)
            setPadding(ui.dp(22), ui.dp(22), ui.dp(22), ui.dp(14))
        }
        card.addView(ui.text("« $title »", 18f, Pal.INK, ui.bold, lines = 2))
        card.addView(ui.text("Que veux-tu faire de cette question ?", 13.5f, Pal.MUTED).apply {
            setPadding(0, ui.dp(6), 0, ui.dp(12))
        })

        fun option(label: String, sub: String, color: Int, icon: IconView.Kind, action: String) {
            val row = ui.hbox().apply {
                setPadding(ui.dp(6), ui.dp(12), ui.dp(6), ui.dp(12))
                background = ui.ripple(null, 16f, Pal.alpha(color, 0x22))
                setOnClickListener { choose(action, notifId) }
            }
            row.addView(IconView(this, icon, color).apply { background = ui.rounded(Pal.alpha(color, 0x1F), 12f) },
                LinearLayout.LayoutParams(ui.dp(38), ui.dp(38)).apply { marginEnd = ui.dp(14) })
            val col = ui.vbox()
            col.addView(ui.text(label, 15.5f, Pal.INK, ui.medium))
            col.addView(ui.text(sub, 12.5f, Pal.MUTED).apply { setPadding(0, ui.dp(3), 0, 0) })
            row.addView(col, ui.lp(0, -2, 1f))
            card.addView(row)
        }
        option("Dans 1 h", "Je te reposerai la question dans une heure.", Pal.BLUE, IconView.Kind.CLOCK,
            ActionReceiver.EVENT_SNOOZE)
        option("N'a pas eu lieu", "Annulé ou reporté : ça ne compte ni fait ni pas fait.", Pal.AMBER,
            IconView.Kind.CALENDAR, ActionReceiver.EVENT_SKIPPED)
        option("Ne plus me demander", "Pour « $title » et les événements du même nom (réglable).", Pal.RED,
            IconView.Kind.BELL, ActionReceiver.EVENT_IGNORE)
        card.addView(ui.pill("Fermer", Pal.MUTED, Ui.Style.TEXT) { finish() },
            ui.lp(-2, -2).apply { gravity = Gravity.END; topMargin = ui.dp(4) })

        setContentView(card)
        window.setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        setFinishOnTouchOutside(true)
    }

    private fun choose(action: String, notifId: Int) {
        val i = Intent(intent).setAction(action).setComponent(null)
        val app = applicationContext
        thread {
            Notifier.cancel(app, notifId)
            ActionReceiver().handle(app, i)
            Notifier.tidyGroups(app, removedId = notifId)
            runCatching { Scheduler.schedule(app) }
        }
        finish()
    }
}
