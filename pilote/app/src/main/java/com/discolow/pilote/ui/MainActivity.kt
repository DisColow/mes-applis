package com.discolow.pilote.ui

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings as AndroidSettings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.discolow.pilote.R
import com.discolow.pilote.Settings
import com.discolow.pilote.brain.CloudBrain
import com.discolow.pilote.brain.Pricing
import com.discolow.pilote.brain.Usage
import com.discolow.pilote.brain.ModelStore
import com.discolow.pilote.overlay.GlowView
import com.discolow.pilote.service.PiloteService
import com.discolow.pilote.service.PiloteTile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Écran de réglages : accès à accorder, choix du cerveau (local / en ligne / hybride), modèles, comportement. */
@Suppress("SetTextI18n")
class MainActivity : Activity() {

    private lateinit var settings: Settings
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())
    private val d by lazy { resources.displayMetrics.density }
    private fun dp(v: Int) = (v * d).toInt()
    private val dark by lazy { (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES }
    private val fg get() = if (dark) 0xFFECECF4.toInt() else 0xFF1B1B2A.toInt()
    private val muted get() = if (dark) 0xFFA0A0B8.toInt() else 0xFF5C5F73.toInt()
    private val cardBg get() = if (dark) 0xFF24243A.toInt() else Color.WHITE
    private val pageBg get() = if (dark) 0xFF14141F.toInt() else 0xFFF3F1FA.toInt()

    private lateinit var a11yRow: StatusRow
    private lateinit var micRow: StatusRow
    private lateinit var talkBtn: TextView
    private val modelRows = LinkedHashMap<String, ModelRow>()
    private lateinit var importedText: TextView
    private lateinit var usageText: TextView
    private lateinit var lessonsBox: LinearLayout
    private val memory by lazy { PiloteService.instance?.memory ?: com.discolow.pilote.agent.Memory(File(filesDir, "lecons.json")) }
    private lateinit var keyStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)
        window.statusBarColor = pageBg
        window.navigationBarColor = pageBg
        if (!dark) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(build())
    }

    override fun onResume() { super.onResume(); refresh() }
    override fun onPause() { super.onPause(); handler.removeCallbacksAndMessages(null) }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    // ---------------------------------------------------------------- Interface

    private fun build(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(20), dp(16), dp(32)) }

        // En-tête
        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(FrameLayout(this@MainActivity).apply {
                background = gradient(GradientDrawable.OVAL)
                addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.ic_pilote) }, FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER))
            }, LinearLayout.LayoutParams(dp(52), dp(52)))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0)
                addView(text("Pilote", 26f, fg, bold = true))
                addView(text("Ton téléphone fait ce que tu lui demandes.", 14f, muted))
            })
        })

        // Bouton principal
        talkBtn = TextView(this).apply {
            text = "🎙  Parler à Pilote"; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradient(GradientDrawable.RECTANGLE).apply { cornerRadius = dp(30).toFloat() }
            setPadding(0, dp(16), 0, dp(16)); elevation = dp(4).toFloat()
            setOnClickListener {
                val svc = PiloteService.instance
                if (svc == null) openAccessibility()
                else { svc.summon(listen = true); moveTaskToBack(true) }
            }
        }
        col.addView(talkBtn, lp(top = 22))
        col.addView(text("Astuce : la bulle flottante, le bouton d'accessibilité ou la tuile des réglages rapides ouvrent aussi Pilote, par-dessus n'importe quelle appli.", 13f, muted).apply { setPadding(dp(6), dp(8), dp(6), 0) })

        // Accès
        col.addView(card("Accès") {
            a11yRow = StatusRow("Contrôle de l'écran", "Pilote lit l'écran et touche à ta place (service d'accessibilité).", "Activer") { openAccessibility() }
            addView(a11yRow.view)
            addView(text("Si Android affiche « Paramètre restreint » : Infos de l'appli → ⋮ (en haut à droite) → Autoriser les paramètres restreints, puis réessaie.", 12f, muted).apply { setPadding(0, dp(4), 0, dp(4)) })
            addView(smallButton("Infos de l'appli") {
                startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
            })
            micRow = StatusRow("Micro", "Pour la commande vocale.", "Autoriser") { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1) }
            addView(micRow.view, lp(top = 12))
        }, lp(top = 18))

        // Cerveau
        col.addView(card("Cerveau") {
            addView(text("Qui décide des actions ?", 14f, muted))
            val group = RadioGroup(this@MainActivity)
            val labels = mapOf(
                Settings.BrainMode.HYBRID to "Hybride — l'IA du téléphone d'abord, Claude en renfort si elle bloque",
                Settings.BrainMode.LOCAL to "Sur le téléphone uniquement — gratuit, rien ne sort du téléphone",
                Settings.BrainMode.CLOUD to "En ligne uniquement (Claude) — le plus fiable, payant",
            )
            for ((mode, label) in labels) {
                group.addView(radio(label).apply {
                    id = View.generateViewId(); isChecked = settings.brainMode == mode
                    setOnCheckedChangeListener { _, on -> if (on) settings.brainMode = mode }
                })
            }
            addView(group)
        }, lp(top = 14))

        // IA locale
        col.addView(card("IA sur le téléphone") {
            addView(text("Modèles Gemma 4 de Google, exécutés sur le GPU du téléphone. À télécharger une fois (en Wi-Fi de préférence).", 13f, muted))
            for (m in Settings.LOCAL_MODELS) {
                val row = ModelRow(m)
                modelRows[m.id] = row
                addView(row.view, lp(top = 10))
            }
            importedText = text("", 13f, muted)
            addView(importedText, lp(top = 10))
            addView(LinearLayout(this@MainActivity).apply {
                addView(smallButton("Importer un fichier .litertlm") {
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2)
                })
                addView(smallButton("Oublier") { settings.importedModelPath.takeIf { it.isNotBlank() }?.let { File(it).delete() }; settings.importedModelPath = ""; refresh() }.apply { tag = "forget" })
            })
            addView(switch("Lui montrer aussi la capture de l'écran (plus lent)", settings.localVision) { settings.localVision = it })
            val testResult = text("", 13f, muted)
            addView(smallButton("Tester l'IA locale") {
                val file = ModelStore.activeModel(this@MainActivity, settings)
                if (file == null) { testResult.text = "Aucun modèle téléchargé ou importé."; return@smallButton }
                testResult.text = "Chargement de ${file.name}… (jusqu'à une minute la première fois)"
                scope.launch { testResult.text = com.discolow.pilote.brain.LocalBrain.selfTest(this@MainActivity, file, settings.localVision) }
            })
            addView(testResult)
        }, lp(top = 14))

        // IA en ligne
        col.addView(card("IA en ligne (Claude)") {
            addView(text("Avec ta clé API Anthropic (console.anthropic.com → API Keys). Chaque action coûte une fraction de centime ; l'écran est envoyé à Claude.", 13f, muted))
            val key = EditText(this@MainActivity).apply {
                hint = "sk-ant-…"; setText(settings.apiKey); setSingleLine()
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                setTextColor(fg); setHintTextColor(muted)
            }
            addView(key, lp(top = 6))
            keyStatus = text("", 13f, muted)
            addView(LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(smallButton("Enregistrer") { settings.apiKey = key.text.toString(); refresh(); toast("Clé enregistrée") })
                addView(smallButton("Tester") {
                    settings.apiKey = key.text.toString()
                    if (!settings.hasApiKey) { keyStatus.text = "Aucune clé."; return@smallButton }
                    keyStatus.text = "Test en cours…"
                    scope.launch {
                        val brain = CloudBrain(settings.apiKey, settings.cloudModel, false)
                        val problem = brain.check(); brain.close()
                        keyStatus.text = if (problem == null) "✓ La clé fonctionne." else "✗ $problem"
                    }
                })
            })
            addView(keyStatus)
            val group = RadioGroup(this@MainActivity)
            for (m in Settings.CLOUD_MODELS) group.addView(radio("${m.name} — ${m.note}").apply {
                id = View.generateViewId(); isChecked = settings.cloudModel == m.id
                setOnCheckedChangeListener { _, on -> if (on) settings.cloudModel = m.id }
            })
            addView(group, lp(top = 6))
            addView(switch("Lui montrer aussi la capture de l'écran", settings.cloudVision) { settings.cloudVision = it })
        }, lp(top = 14))

        // Comportement
        col.addView(card("Comportement") {
            addView(switch("Pas à pas : valider chaque action avant qu'elle soit faite", settings.stepByStep) { settings.stepByStep = it; PiloteService.instance?.refreshSettings() })
            addView(switch("Annoncer son plan avant de commencer", settings.makePlan) { settings.makePlan = it })
            addView(switch("En autonome : annoncer chaque action 2 s avant de la faire (pour pouvoir la refuser)", settings.announceMs > 0) { settings.announceMs = if (it) 2000 else 0 })
            addView(switch("Dire à voix haute chaque action prévue", settings.speakActions) { settings.speakActions = it })
            addView(switch("Toujours demander avant de payer, envoyer, supprimer…", settings.confirmSensitive) { settings.confirmSensitive = it })
            addView(switch("Lire les questions et les réponses à voix haute", settings.speak) { settings.speak = it })
            addView(switch("Lancer la tâche dès la fin de la dictée", settings.autoSendVoice) { settings.autoSendVoice = it })
            addView(switch("Bulle flottante", settings.bubble) { settings.bubble = it; PiloteService.instance?.refreshSettings() })
            addView(text("Nombre maximum d'actions par tâche", 14f, fg), lp(top = 8))
            val group = RadioGroup(this@MainActivity).apply { orientation = RadioGroup.HORIZONTAL }
            for (n in listOf(10, 20, 40)) group.addView(radio("$n").apply {
                id = View.generateViewId(); isChecked = settings.maxSteps == n
                setOnCheckedChangeListener { _, on -> if (on) settings.maxSteps = n }
            })
            addView(group)
        }, lp(top = 14))

        // Mémoire des erreurs
        col.addView(card("Mémoire") {
            addView(text("Après une tâche où il s'est trompé, Pilote note en une phrase ce qu'il doit faire autrement, " +
                "et s'en souvient les fois suivantes. Tu peux aussi lui dire « Retiens que … ».", 13f, muted), lp(top = 2))
            addView(switch("Apprendre de ses erreurs", settings.learn) { settings.learn = it })
            lessonsBox = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            addView(lessonsBox, lp(top = 4))
            addView(smallButton("Tout oublier") { memory.clear(); refresh() }.apply { tag = "forgetAll" })
        }, lp(top = 14))

        // Consommation et debug
        col.addView(card("Consommation et debug") {
            usageText = text("", 14f, fg)
            addView(usageText, lp(top = 4))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(smallButton("Remettre à zéro") { settings.resetUsage(); refresh() })
            })
            addView(switch("Mode debug : tout noter (écran lu, demandes envoyées aux IA, réponses brutes, durées, tokens)", settings.debug) { settings.debug = it })
            addView(text("Le journal reste sur le téléphone. Il contient le texte des écrans lus : attention avant de le partager.", 13f, muted), lp(top = 2))
            addView(smallButton("Voir les journaux") { startActivity(Intent(this@MainActivity, JournalActivity::class.java)) }, lp(top = 4))
        }, lp(top = 14))

        // Ouvrir Pilote
        col.addView(card("Ouvrir Pilote n'importe où") {
            addView(text("• Toucher la bulle flottante.\n• Le bouton d'accessibilité (barre de navigation ou geste à deux doigts), réglable dans Accessibilité → Pilote → Raccourci.\n• La tuile « Pilote » des réglages rapides.", 14f, fg))
            if (android.os.Build.VERSION.SDK_INT >= 33) addView(smallButton("Ajouter la tuile aux réglages rapides") {
                getSystemService(StatusBarManager::class.java).requestAddTileService(
                    ComponentName(this@MainActivity, PiloteTile::class.java), "Pilote",
                    android.graphics.drawable.Icon.createWithResource(this@MainActivity, R.drawable.ic_pilote), mainExecutor) {}
            }, lp(top = 6))
        }, lp(top = 14))

        return ScrollView(this).apply { setBackgroundColor(pageBg); addView(col); isFillViewport = true }
    }

    // ---------------------------------------------------------------- État

    private fun refresh() {
        if (::usageText.isInitialized) usageText.text = usageSummary()
        if (::lessonsBox.isInitialized) showLessons()
        if (!::a11yRow.isInitialized) return
        val svcOn = PiloteService.instance != null
        a11yRow.set(svcOn)
        micRow.set(checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        talkBtn.alpha = if (svcOn) 1f else 0.6f
        talkBtn.text = if (svcOn) "🎙  Parler à Pilote" else "Activer Pilote"
        var downloading = false
        for (row in modelRows.values) downloading = row.refresh() || downloading
        val imported = settings.importedModelPath
        importedText.text = if (imported.isNotBlank() && File(imported).exists()) "✓ Modèle importé utilisé : ${File(imported).name}" else ""
        importedText.visibility = if (importedText.text.isEmpty()) View.GONE else View.VISIBLE
        keyStatus.text = when {
            keyStatus.text.startsWith("✓") || keyStatus.text.startsWith("✗") || keyStatus.text.startsWith("Test") -> keyStatus.text
            settings.hasApiKey -> "Clé enregistrée."
            else -> "Pas de clé : l'IA en ligne est désactivée."
        }
        handler.removeCallbacksAndMessages(null)
        if (downloading) handler.postDelayed({ refresh() }, 1000)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode != 2 || resultCode != RESULT_OK || uri == null) return
        importedText.visibility = View.VISIBLE
        importedText.text = "Copie du modèle…"
        scope.launch {
            val dest = File(ModelStore.dir(this@MainActivity), "importe.litertlm")
            val ok = withContext(Dispatchers.IO) {
                runCatching { contentResolver.openInputStream(uri)!!.use { i -> dest.outputStream().use { o -> i.copyTo(o, 1 shl 20) } } }.isSuccess
            }
            if (ok) { settings.importedModelPath = dest.absolutePath; com.discolow.pilote.brain.LocalBrain.release() }
            else toast("Impossible de copier ce fichier.")
            refresh()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults); refresh()
    }

    private fun openAccessibility() {
        toast("Choisis « Pilote » puis active-le.")
        startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    // ---------------------------------------------------------------- Petits composants

    private inner class StatusRow(title: String, sub: String, action: String, onAction: () -> Unit) {
        private val mark = text("", 18f, fg, bold = true)
        private val button = smallButton(action) { onAction() }
        val view = LinearLayout(this@MainActivity).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(mark, LinearLayout.LayoutParams(dp(30), -2))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(text(title, 15f, fg, bold = true)); addView(text(sub, 13f, muted))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(button)
        }
        fun set(ok: Boolean) {
            mark.text = if (ok) "✓" else "○"; mark.setTextColor(if (ok) 0xFF2F9E44.toInt() else muted)
            button.visibility = if (ok) View.GONE else View.VISIBLE
        }
    }

    private inner class ModelRow(val m: Settings.LocalModel) {
        private val choose = radio("${m.name} — ${m.note}").apply {
            id = View.generateViewId(); isChecked = settings.localModel == m.id
            setOnCheckedChangeListener { _, on -> if (on) { settings.localModel = m.id; com.discolow.pilote.brain.LocalBrain.release() } }
        }
        private val status = text("", 13f, muted)
        private val bar = ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal).apply { max = 1000 }
        private val get = smallButton("Télécharger") {
            if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3)
            }
            ModelStore.download(this@MainActivity, m)
            handler.postDelayed({ refresh() }, 300)
        }
        private val pause = smallButton("Pause") { ModelStore.cancel(this@MainActivity, m); handler.postDelayed({ refresh() }, 300) }
        private val del = smallButton("Supprimer") { ModelStore.delete(this@MainActivity, m); handler.postDelayed({ refresh() }, 300) }
        val view = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            // Les boutons radio doivent être enfants directs d'un même RadioGroup pour s'exclure : on gère l'exclusion à la main.
            addView(choose)
            addView(status)
            addView(bar)
            addView(LinearLayout(this@MainActivity).apply { addView(get); addView(pause); addView(del) })
        }
        init {
            choose.setOnClickListener { modelRows.values.forEach { it.uncheckUnless(m.id) } }
        }
        fun uncheckUnless(id: String) { if (m.id != id) choose.isChecked = false }

        /** Met à jour l'affichage ; renvoie vrai si un téléchargement est en cours. */
        fun refresh(): Boolean {
            val p = ModelStore.progress(this@MainActivity, m)
            fun go(b: Long) = String.format(Locale.FRANCE, "%.1f Go", b / 1e9)
            val pct = p.done * 100 / maxOf(1, p.total)
            status.text = when (p.status) {
                ModelStore.Status.READY -> "✓ Téléchargé (${go(p.total)})"
                ModelStore.Status.DOWNLOADING -> "Téléchargement… $pct % (${go(p.done)} / ${go(p.total)})"
                ModelStore.Status.PAUSED -> "En pause à $pct % (${go(p.done)} / ${go(p.total)})"
                ModelStore.Status.FAILED -> "✗ Échec : ${p.error}" + if (p.done > 0) " — reprise possible à $pct %" else ""
                ModelStore.Status.ABSENT -> "Pas encore téléchargé."
            }
            status.setTextColor(if (p.status == ModelStore.Status.FAILED) 0xFFE03131.toInt() else muted)
            val partial = p.status == ModelStore.Status.PAUSED || p.status == ModelStore.Status.FAILED
            bar.visibility = if (p.status == ModelStore.Status.DOWNLOADING || partial && p.done > 0) View.VISIBLE else View.GONE
            bar.progress = (p.done * 1000 / maxOf(1, p.total)).toInt()
            get.visibility = if (p.status != ModelStore.Status.READY && p.status != ModelStore.Status.DOWNLOADING) View.VISIBLE else View.GONE
            get.text = if (p.done > 0) "Reprendre" else "Télécharger"
            pause.visibility = if (p.status == ModelStore.Status.DOWNLOADING) View.VISIBLE else View.GONE
            del.visibility = if (p.status == ModelStore.Status.READY || partial) View.VISIBLE else View.GONE
            return p.status == ModelStore.Status.DOWNLOADING
        }
    }

    /** Les leçons apprises, chacune avec un bouton pour l'oublier. */
    private fun showLessons() {
        lessonsBox.removeAllViews()
        val all = memory.all().sortedWith(compareBy<com.discolow.pilote.agent.Memory.Lesson> { it.app.ifBlank { "\uffff" }.lowercase() }.thenByDescending { it.created })
        if (all.isEmpty()) {
            lessonsBox.addView(text("Rien retenu pour l'instant.", 14f, fg))
            return
        }
        lessonsBox.addView(text("${all.size} leçon${if (all.size > 1) "s" else ""} retenue${if (all.size > 1) "s" else ""} :", 14f, fg, bold = true))
        for (l in all) lessonsBox.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(text((if (l.app.isBlank()) "Partout" else l.app) + (if (l.fromUser) " (de toi)" else "") + " — " + l.text +
                if (l.uses > 0) "  ·  servie ${l.uses} fois" else "", 14f, fg), LinearLayout.LayoutParams(0, -2, 1f))
            addView(smallButton("Oublier") { memory.remove(l); refresh() })
        }, lp(top = 2))
    }

    /** Les tokens de Claude : dernière tâche, ce mois-ci, depuis le début, avec le coût estimé. */
    private fun usageSummary(): String {
        fun line(label: String, t: Settings.Totals) =
            "$label : ${Usage.fmt(t.input + t.cacheRead)} tokens envoyés (dont ${Usage.fmt(t.cacheRead)} en cache), " +
                "${Usage.fmt(t.output)} reçus · ${t.tasks} tâche${if (t.tasks > 1) "s" else ""} · ≈ ${Pricing.money(t.costUsd)}"
        val all = settings.totalAll
        return buildString {
            appendLine("Claude (payant, selon les prix publics de l'API) :")
            appendLine("• " + line("Ce mois-ci", settings.totalMonth))
            appendLine("• " + line("Depuis " + all.since.ifBlank { "le début" }, all))
            append("Dernière tâche (IA locale comprise, gratuite) : " + settings.lastTaskUsage.ifBlank { "—" })
        }
    }

    private fun card(title: String, content: LinearLayout.() -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply { setColor(cardBg); cornerRadius = dp(20).toFloat() }
        elevation = dp(1).toFloat()
        setPadding(dp(18), dp(16), dp(18), dp(16))
        addView(text(title, 18f, fg, bold = true), lp(bottom = 6))
        content()
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD
        setLineSpacing(0f, 1.1f)
    }

    private fun radio(label: String) = RadioButton(this).apply { text = label; setTextColor(fg); textSize = 15f; buttonTintList = android.content.res.ColorStateList.valueOf(GlowView.VIOLET) }

    private fun switch(label: String, value: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
        text = label; isChecked = value; setTextColor(fg); textSize = 15f
        setPadding(0, dp(8), 0, dp(8))
        setOnCheckedChangeListener { _: CompoundButton, on: Boolean -> onChange(on) }
    }

    private fun smallButton(label: String, onClick: () -> Unit) = Button(this, null, android.R.attr.borderlessButtonStyle).apply {
        text = label; isAllCaps = false; setTextColor(GlowView.VIOLET); textSize = 14f
        setOnClickListener { onClick() }
    }

    private fun gradient(shape: Int) = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(GlowView.BLUE, GlowView.VIOLET, GlowView.PINK)).apply { this.shape = shape }

    private fun lp(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(top); bottomMargin = dp(bottom)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
