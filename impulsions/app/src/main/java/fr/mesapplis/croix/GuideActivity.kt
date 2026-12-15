package fr.mesapplis.croix

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

/** Ce qu'il reste à faire pour bien démarrer, et les actions qui le font à ta place. */
object Setup {
    data class Item(val id: String, val label: String, val done: Boolean, val topic: String)

    fun hasWidget(ctx: Context) = runCatching {
        AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, CroixWidget::class.java)).isNotEmpty()
    }.getOrDefault(false)

    fun ignoresBattery(ctx: Context) =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    fun items(ctx: Context): List<Item> {
        val s = Store(ctx)
        return buildList {
            add(Item("notif", "Autoriser les notifications", Reminders.canNotify(ctx), Guide.AUTORISATIONS))
            if (s.interruptMode != Interrupt.MODE_NOTIF)
                add(Item("overlay", "Autoriser le plein écran", Interrupt.canOverlay(ctx), Guide.AUTORISATIONS))
            add(Item("battery", "Empêcher le téléphone d'endormir Impulsions", ignoresBattery(ctx), Guide.AUTORISATIONS))
            add(Item("widget", "Poser le widget sur l'écran d'accueil", hasWidget(ctx), Guide.WIDGET))
            add(Item("tile", "Ajouter la tuile « Pause »", s.tileAdded, Guide.TUILE))
            add(Item("bracelet", "Mettre un bracelet au poignet", s.bracelet, Guide.BRACELET))
            add(Item("tdah", "Lire : pourquoi c'est si dur de se retenir", s.seen(Guide.TDAH), Guide.TDAH))
        }
    }

    /** Propose de poser le widget (fenêtre d'Android « Ajouter à l'écran d'accueil »). */
    fun pinWidget(ctx: Context): Boolean {
        val mgr = AppWidgetManager.getInstance(ctx)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        return mgr.requestPinAppWidget(ComponentName(ctx, CroixWidget::class.java), null, null)
    }

    /** Propose d'ajouter la tuile (Android 13 et plus). */
    fun canAddTileDirectly() = Build.VERSION.SDK_INT >= 33

    fun addTile(a: Activity) {
        if (Build.VERSION.SDK_INT < 33) return
        a.getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(a, PauseTile::class.java), "Pause",
            Icon.createWithResource(a, R.drawable.ic_notif), a.mainExecutor,
        ) { result ->
            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) Store(a).tileAdded = true
        }
    }

    fun openOverlaySettings(a: Activity) = runCatching {
        a.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${a.packageName}")))
    }

    @android.annotation.SuppressLint("BatteryLife")
    fun openBatterySettings(a: Activity) = runCatching {
        a.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${a.packageName}")))
    }

    fun openNotificationSettings(a: Activity) {
        if (Build.VERSION.SDK_INT >= 33 && a.getSharedPreferences("croix", Context.MODE_PRIVATE).getInt("notifAsks", 0) == 0) {
            a.getSharedPreferences("croix", Context.MODE_PRIVATE).edit().putInt("notifAsks", 1).apply()
            a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else runCatching {
            a.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName))
        }
    }
}

/**
 * Le guide : la liste des sujets, ou un sujet expliqué en trois temps
 * (c'est quoi ? pourquoi ça aide ? comment faire ?), avec les boutons qui font les choses pour toi.
 */
class GuideActivity : Activity() {
    private lateinit var ui: Ui
    private lateinit var store: Store
    private lateinit var col: LinearLayout
    private lateinit var scroll: ScrollView
    private var topicId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        store = Store(this)
        topicId = intent.getStringExtra("topic")
        val root = FrameLayout(this).apply { setBackgroundColor(ui.bg) }
        scroll = ScrollView(this)
        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ui.px(16f), ui.px(8f), ui.px(16f), ui.px(32f))
        }
        scroll.addView(col)
        root.addView(scroll)
        ui.keepClearOfBars(root)
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        render()   // au retour d'un réglage d'Android, les ✓ se mettent à jour
    }

    private fun render() {
        col.removeAllViews()
        val t = Guide.topic(topicId)
        if (t == null) list() else topic(t)
    }

    private fun topBar(title: String) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
        row.addView(ui.text("‹", 34f).apply {
            gravity = Gravity.CENTER
            minWidth = ui.px(44f)
            contentDescription = "Retour"
            setOnClickListener { finish() }
        })
        row.addView(ui.text(title, 14f, ui.muted, bold = true))
        col.addView(row)
    }

    // ------------------------------------------------------------ Liste des sujets

    private fun list() {
        topBar("GUIDE")
        col.addView(ui.text("Comment marche Impulsions", 28f, bold = true), ui.lp(top = 4f))
        col.addView(ui.text("Chaque outil est expliqué simplement : ce que c'est, pourquoi ça aide et comment faire, étape par étape.",
            16f, ui.muted), ui.lp(top = 6f, bottom = 8f))
        Guide.TOPICS.forEach { t ->
            val card = ui.card(14f).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setOnClickListener { open(t.id) }
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(ui.text(t.title, 16f, bold = true))
            texts.addView(ui.text(t.summary, 14f, ui.muted), ui.lp(top = 2f))
            card.addView(texts, ui.lp(w = 0, weight = 1f))
            card.addView(ui.text(if (store.seen(t.id)) "✓" else "›", 22f, if (store.seen(t.id)) Ui.HELD else ui.muted).apply {
                setPadding(ui.px(10f), 0, 0, 0)
            })
            col.addView(card, ui.lp(top = 10f))
        }
    }

    private fun open(id: String) = startActivity(Intent(this, GuideActivity::class.java).putExtra("topic", id))

    // ------------------------------------------------------------ Un sujet

    private fun heading(s: String, color: Int) = ui.text(s, 18f, color, bold = true)

    private fun topic(t: Topic) {
        store.markSeen(t.id)
        topBar("GUIDE")
        col.addView(ui.text(t.title, 28f, bold = true), ui.lp(top = 4f))

        col.addView(heading("C'est quoi ?", Ui.INK), ui.lp(top = 20f))
        col.addView(ui.text(t.what, 16f), ui.lp(top = 4f))

        col.addView(heading("Pourquoi ça aide ?", Ui.HELD), ui.lp(top = 20f))
        col.addView(ui.text(t.why, 16f), ui.lp(top = 4f))

        if (t.id == Guide.AUTORISATIONS) permissions()

        col.addView(heading("Comment faire ?", Ui.REPAIR), ui.lp(top = 20f))
        actions(t)
        t.steps.forEachIndexed { i, s ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
            row.addView(ui.text("${i + 1}", 14f, Color.WHITE, bold = true).apply {
                gravity = Gravity.CENTER
                background = ui.rounded(Ui.REPAIR, 100f)
            }, LinearLayout.LayoutParams(ui.px(26f), ui.px(26f)).apply { topMargin = ui.px(1f) })
            row.addView(ui.text(s, 16f).apply { setPadding(ui.px(12f), 0, 0, 0) }, ui.lp(w = 0, weight = 1f))
            col.addView(row, ui.lp(top = 10f))
        }

        t.tip?.let {
            val tip = ui.card()
            tip.background = ui.rounded(ui.inkSoft, 16f)
            tip.elevation = 0f
            tip.addView(ui.text("BON À SAVOIR", 12f, Ui.INK, bold = true).apply { letterSpacing = 0.08f })
            tip.addView(ui.text(it, 15f), ui.lp(top = 4f))
            col.addView(tip, ui.lp(top = 20f))
        }

        if (t.related.isNotEmpty()) {
            col.addView(ui.sectionTitle("Voir aussi"))
            col.addView(ui.flow(t.related.mapNotNull { Guide.topic(it) }.map { r ->
                ui.text(r.title, 14f, Ui.INK).apply {
                    background = ui.rounded(ui.inkSoft, 100f)
                    setPadding(ui.px(14f), ui.px(8f), ui.px(14f), ui.px(8f))
                    setOnClickListener { open(r.id) }
                }
            }))
        }
    }

    /** Les boutons « fais-le pour moi » propres à chaque sujet. */
    private fun actions(t: Topic) {
        fun add(v: View) = col.addView(v, ui.lp(top = 8f, bottom = 4f))
        when (t.id) {
            Guide.TUILE -> if (Setup.canAddTileDirectly()) add(
                if (store.tileAdded) doneLine("La tuile est ajoutée.")
                else ui.button("Ajouter la tuile pour moi", Ui.INK) { Setup.addTile(this) })
            Guide.WIDGET -> add(
                if (Setup.hasWidget(this)) doneLine("Le widget est posé.")
                else ui.button("Poser le widget pour moi", Ui.INK) {
                    if (!Setup.pinWidget(this)) Toast.makeText(this,
                        "Ton téléphone ne permet pas de le faire automatiquement : suis les étapes ci-dessous.", Toast.LENGTH_LONG).show()
                })
            Guide.BRACELET -> add(ui.button(if (store.bracelet) "✓ J'ai mon bracelet" else "C'est fait, j'ai un bracelet",
                Ui.HELD, filled = !store.bracelet) { store.bracelet = !store.bracelet; render() })
            Guide.PAUSE -> add(ui.button("Essayer la Pause", Ui.INK) {
                startActivity(Intent(this, PauseActivity::class.java))
            })
            Guide.RAPPELS -> add(ui.button("Essayer un rappel plein écran", Ui.INK) {
                startActivity(Interrupt.intent(this, Reminders.pickMessage(this, false), 0).putExtra("sound", true))
            })
            Guide.CROIX -> add(ui.button("Voir mes impulsions", Ui.INK) { openTab(1) })
            Guide.CARNET -> add(ui.button("Ouvrir le carnet", Ui.INK) { openTab(2) })
            Guide.SITUATIONS -> add(ui.button("Voir mes situations", Ui.INK) { openTab(1) })
        }
    }

    private fun openTab(tab: Int) = startActivity(Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("tab", tab))

    private fun doneLine(s: String) = ui.text("✓  $s", 16f, Ui.HELD, bold = true)

    /** L'état de chaque autorisation, avec ce qu'elle permet et un bouton. */
    private fun permissions() {
        col.addView(heading("Où en es-tu ?", Ui.INK), ui.lp(top = 20f))
        data class P(val name: String, val why: String, val ok: Boolean, val optional: Boolean, val go: () -> Unit)
        val list = buildList {
            add(P("Notifications", "Elles permettent à Impulsions de t'envoyer des rappels. Cette autorisation est indispensable.",
                Reminders.canNotify(this@GuideActivity), false) { Setup.openNotificationSettings(this@GuideActivity) })
            add(P("Afficher par-dessus les autres applis",
                "Elle permet au rappel de prendre tout l'écran, même quand tu utilises une autre appli (messages, vidéos…). " +
                    "Sans elle, il ne s'affiche en grand que lorsque le téléphone est verrouillé. Le nom exact change selon les téléphones : " +
                    "« superposition », « apparaître au-dessus »…",
                Interrupt.canOverlay(this@GuideActivity), false) { Setup.openOverlaySettings(this@GuideActivity) })
            add(P("Ne pas endormir Impulsions",
                "Pour économiser la batterie, certains téléphones (Samsung, Xiaomi, Huawei…) mettent les applis en veille, " +
                    "et les rappels arrivent en retard ou plus du tout. Impulsions n'utilise presque pas de batterie.",
                Setup.ignoresBattery(this@GuideActivity), false) { Setup.openBatterySettings(this@GuideActivity) })
            if (Build.VERSION.SDK_INT >= 34) add(P("Notifications plein écran",
                "Elle permet d'allumer l'écran quand le téléphone est en veille. Elle est normalement déjà accordée.",
                Interrupt.canFullScreenIntent(this@GuideActivity), false) {
                runCatching { startActivity(Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:$packageName"))) }
            })
            add(P("Agenda (facultatif)",
                "Elle ne sert que si tu actives « Avant mes rendez-vous » dans les réglages. Impulsions lit alors l'heure et le titre des événements, rien d'autre.",
                Reminders.canReadCalendar(this@GuideActivity), true) { openTab(3) })
        }
        list.forEach { p ->
            val card = ui.card(14f)
            val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; gravity = Gravity.CENTER_VERTICAL }
            head.addView(ui.text(if (p.ok) "✓" else if (p.optional) "–" else "✗", 20f,
                if (p.ok) Ui.HELD else if (p.optional) ui.muted else Ui.SLIP, bold = true), LinearLayout.LayoutParams(ui.px(28f), -2))
            head.addView(ui.text(p.name, 16f, bold = true), ui.lp(w = 0, weight = 1f))
            card.addView(head)
            card.addView(ui.text(p.why, 14f, ui.muted), ui.lp(top = 4f))
            if (!p.ok) card.addView(ui.button(if (p.optional) "Voir le réglage" else "Accorder", if (p.optional) Ui.INK else Ui.SLIP,
                filled = !p.optional, sp = 14f) { p.go() }, ui.lp(top = 8f))
            col.addView(card, ui.lp(top = 10f))
        }
    }
}
