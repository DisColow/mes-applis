package com.discolow.pilote.debug

import com.discolow.pilote.agent.ModelCall
import com.discolow.pilote.agent.Tracer
import com.discolow.pilote.brain.Usage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Suit une tâche : additionne les tokens de chaque appel aux IA, et en mode debug écrit tout
 * (écran lu, demandes envoyées, réponses brutes, décisions, durées) dans un journal texte.
 *
 * [journal] : fichier du journal, ou null hors mode debug. [onCall] : prévenu après chaque appel (affichage).
 */
class TaskTrace(
    private val journal: File?,
    private val onCall: (ModelCall, Usage) -> Unit = { _, _ -> },
) : Tracer {

    var total = Usage.ZERO
        private set
    var calls = 0
        private set
    private val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.FRANCE)

    val debug get() = journal != null

    fun header(lines: List<String>) = write(buildString {
        appendLine("=== Pilote — journal de tâche ===")
        lines.forEach { appendLine(it) }
        appendLine()
    })

    override fun event(title: String, detail: String) {
        if (journal == null) return
        write(buildString {
            append('[').append(time.format(Date())).append("] ").appendLine(title)
            if (detail.isNotBlank()) appendLine(indent(detail))
        })
    }

    override fun call(call: ModelCall) {
        val sum = synchronized(this) { calls++; total += call.usage; total }
        if (journal != null) write(buildString {
            append('[').append(time.format(Date())).append("] ── Appel IA : ").append(call.brain).append(" · ").append(call.purpose)
                .append(" · ").append(seconds(call.millis)).append(" · ").appendLine(call.usage.short())
            if (call.usage.cacheWrite > 0) appendLine("    (dont ${Usage.fmt(call.usage.cacheWrite)} tokens mis en cache)")
            appendLine("  >>> ENVOYÉ" + if (call.withImage) " (+ capture d'écran annotée)" else "")
            appendLine(indent(call.prompt))
            if (call.error != null) appendLine("  !!! ERREUR : ${call.error}")
            else { appendLine("  <<< RÉPONSE"); appendLine(indent(call.response)) }
            append("  Σ tâche : ").append(calls).append(" appel(s), ").appendLine(sum.short())
        })
        onCall(call, sum)
    }

    /** « 12 appels · 45 120 → 980 tokens (40 000 en cache) · 4,20 ¢ » */
    fun summary(): String = "$calls appel${if (calls > 1) "s" else ""} aux IA · ${total.short()}"

    private fun write(text: String) {
        val f = journal ?: return
        synchronized(this) { runCatching { f.appendText(text) } }
    }

    companion object {
        fun seconds(ms: Long) = "%.1f s".format(Locale.FRANCE, ms / 1000.0)
        private fun indent(s: String) = s.trimEnd().lines().joinToString("\n") { "    $it" }

        /** Dossier des journaux ; on garde les [keep] plus récents. */
        fun newJournal(dir: File, keep: Int = 30): File {
            dir.mkdirs()
            dir.listFiles { f -> f.name.endsWith(".txt") }?.sortedByDescending { it.name }?.drop(keep - 1)?.forEach { it.delete() }
            return File(dir, SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.FRANCE).format(Date()) + ".txt")
        }

        fun journals(dir: File): List<File> =
            dir.listFiles { f -> f.name.endsWith(".txt") }?.sortedByDescending { it.name } ?: emptyList()
    }
}
