package com.discolow.pilote.ui

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.discolow.pilote.debug.JournalProvider
import com.discolow.pilote.debug.TaskTrace
import com.discolow.pilote.overlay.GlowView
import java.io.File

/** Les journaux du mode debug : la liste des tâches, et pour chacune tout ce que Pilote a vu, envoyé, reçu et fait. */
@Suppress("SetTextI18n")
class JournalActivity : Activity() {

    private val d by lazy { resources.displayMetrics.density }
    private fun dp(v: Int) = (v * d).toInt()
    private val dark by lazy { (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES }
    private val fg get() = if (dark) 0xFFECECF4.toInt() else 0xFF1B1B2A.toInt()
    private val muted get() = if (dark) 0xFFA0A0B8.toInt() else 0xFF5C5F73.toInt()
    private val cardBg get() = if (dark) 0xFF24243A.toInt() else Color.WHITE
    private val pageBg get() = if (dark) 0xFF14141F.toInt() else 0xFFF3F1FA.toInt()
    private val dir by lazy { File(filesDir, JournalProvider.DIR) }
    private var shown: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = pageBg; window.navigationBarColor = pageBg
        val name = intent.getStringExtra(EXTRA_FILE)
        val f = if (name == LAST) TaskTrace.journals(dir).firstOrNull() else name?.let { File(dir, it) }
        if (f != null && f.exists()) showFile(f) else showList()
    }

    override fun onBackPressed() {
        if (shown != null && intent.getStringExtra(EXTRA_FILE) == null) showList() else super.onBackPressed()
    }

    private fun page(title: String, content: LinearLayout.() -> Unit): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(24), dp(16), dp(24))
            addView(TextView(this@JournalActivity).apply { text = title; textSize = 24f; typeface = Typeface.DEFAULT_BOLD; setTextColor(fg) })
            content()
        }
        return ScrollView(this).apply { setBackgroundColor(pageBg); addView(col); isFillViewport = true }
    }

    private fun showList() {
        shown = null
        val files = TaskTrace.journals(dir)
        setContentView(page("Journaux de debug") {
            addView(TextView(this@JournalActivity).apply {
                text = if (files.isEmpty()) "Aucun journal pour l'instant. Active le mode debug dans les réglages, puis lance une tâche."
                else "Les ${files.size} dernières tâches faites en mode debug (30 au plus). Touche une tâche pour tout voir."
                setTextColor(muted); textSize = 14f; setPadding(0, dp(6), 0, dp(10))
            })
            for (f in files) addView(TextView(this@JournalActivity).apply {
                val goal = runCatching { f.useLines { l -> l.firstOrNull { it.startsWith("Demande : ") } } }.getOrNull()?.removePrefix("Demande : ") ?: "?"
                val result = runCatching { f.useLines { l -> l.lastOrNull { it.contains("✓ ") || it.contains("✗ ") } } }.getOrNull()
                text = f.nameWithoutExtension.replace('_', ' ').replace('-', ':').replaceFirst(":", "-").replaceFirst(":", "-") +
                    "\n" + goal + (result?.let { "\n" + it.substringAfter("] ").trim() } ?: "")
                setTextColor(fg); textSize = 14f; setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply { setColor(cardBg); cornerRadius = dp(14).toFloat() }
                setOnClickListener { showFile(f) }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            if (files.isNotEmpty()) addView(button("Tout effacer") { files.forEach { it.delete() }; showList() }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) })
        })
    }

    private fun showFile(f: File) {
        shown = f
        // Au-delà de ~400 ko, on n'affiche que la fin : le fichier complet reste partageable.
        val max = 400_000
        val body = if (f.length() > max) "… (début coupé, partage le journal pour l'avoir en entier)\n" + f.readText().takeLast(max) else f.readText()
        setContentView(page("Journal") {
            addView(LinearLayout(this@JournalActivity).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(button("Partager") { share(f) })
                addView(button("Copier") {
                    getSystemService(android.content.ClipboardManager::class.java)
                        .setPrimaryClip(android.content.ClipData.newPlainText("Journal Pilote", body.takeLast(200_000)))
                })
                addView(button("Supprimer") { f.delete(); if (intent.getStringExtra(EXTRA_FILE) == null) showList() else finish() })
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            addView(TextView(this@JournalActivity).apply {
                text = body; typeface = Typeface.MONOSPACE; textSize = 11f; setTextColor(fg); setTextIsSelectable(true)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = GradientDrawable().apply { setColor(cardBg); cornerRadius = dp(14).toFloat() }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        })
    }

    private fun share(f: File) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, JournalProvider.uri(f))
            putExtra(Intent.EXTRA_SUBJECT, "Journal Pilote ${f.nameWithoutExtension}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Partager le journal"))
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this, null, android.R.attr.borderlessButtonStyle).apply {
        text = label; setTextColor(GlowView.VIOLET); isAllCaps = false; textSize = 14f; setOnClickListener { onClick() }
    }

    companion object {
        const val EXTRA_FILE = "file"
        /** Ouvre directement le journal le plus récent. */
        const val LAST = "<dernier>"
    }
}
