package fr.mesapplis.cadran

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Intent
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : Activity(), ClockView.Listener {

    companion object {
        private const val REQ_CALENDAR = 1

        /** Pour les aperçus (tests) : événements fictifs et heure fixe, à la place du téléphone. */
        var testSource: ((LocalDate) -> List<Event>)? = null
        var testNow: (() -> Long)? = null
    }

    private lateinit var prefs: Prefs
    private lateinit var clock: ClockView
    private lateinit var titleView: TextView
    private lateinit var relView: TextView
    private lateinit var todayBtn: TextView
    private lateinit var allDayBox: LinearLayout
    private lateinit var listBox: LinearLayout
    private lateinit var permissionBox: LinearLayout
    private lateinit var scroll: ScrollView

    private var day: LocalDate = LocalDate.now()
    private var followToday = true
    private var placed: List<Placed> = emptyList()
    private var rows = mutableMapOf<Placed, View>()

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            tick()
            val now = now()
            handler.postDelayed(this, 60_000L - now % 60_000L + 50)
        }
    }
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) = reload()
    }

    private val dp get() = resources.displayMetrics.density
    private val night get() =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val cBg get() = if (night) 0xFF121418.toInt() else 0xFFF4F5F9.toInt()
    private val cCard get() = if (night) 0xFF1E2128.toInt() else Color.WHITE
    private val cText get() = if (night) 0xFFE8EAF0.toInt() else 0xFF20232B.toInt()
    private val cMuted get() = if (night) 0xFF9AA0AE.toInt() else 0xFF6B7280.toInt()
    private val cAccent = 0xFF3F51B5.toInt()

    private fun now() = testNow?.invoke() ?: System.currentTimeMillis()
    private fun zone(): ZoneId = ZoneId.systemDefault()
    private fun today(): LocalDate = Instant.ofEpochMilli(now()).atZone(zone()).toLocalDate()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        day = savedInstanceState?.getLong("day")?.let { LocalDate.ofEpochDay(it) } ?: today()
        followToday = day == today()
        setContentView(buildUi())
        if (testSource == null && !CalendarSource.hasPermission(this)) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), REQ_CALENDAR)
        }
        reload()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("day", day.toEpochDay())
    }

    override fun onResume() {
        super.onResume()
        if (CalendarSource.hasPermission(this)) {
            contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        }
        if (followToday) day = today()
        reload()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
        runCatching { contentResolver.unregisterContentObserver(observer) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Refus sans possibilité de redemander : le bouton ouvrira les réglages d'Android.
        val blocked = !CalendarSource.hasPermission(this) &&
            !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)
        getSharedPreferences("cadran", MODE_PRIVATE).edit().putBoolean("permissionBlocked", blocked).apply()
        if (CalendarSource.hasPermission(this)) {
            contentResolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        }
        reload()
    }

    // ---------------------------------------------------------------- Interface

    private fun buildUi(): View {
        val root = FrameLayout(this).apply { setBackgroundColor(cBg) }
        scroll = ScrollView(this).apply { isFillViewport = true }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt(), (24 * dp).toInt())
        }

        // En-tête : ‹  Lundi 30 novembre  ›  ⚙
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(iconButton("‹", "Jour précédent") { goTo(day.minusDays(1)) })
        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setOnClickListener { pickDate() }
            contentDescription = "Choisir un jour"
        }
        relView = text("", 13f, cAccent, bold = true).apply { gravity = Gravity.CENTER }
        titleView = text("", 20f, cText, bold = true).apply { gravity = Gravity.CENTER }
        titles.addView(relView)
        titles.addView(titleView)
        header.addView(titles, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(iconButton("›", "Jour suivant") { goTo(day.plusDays(1)) })
        header.addView(iconButton("⚙", "Réglages") { showSettings() }.apply { textSize = 20f })
        col.addView(header, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        todayBtn = text("Revenir à aujourd'hui", 14f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = pill(cAccent)
            setPadding((16 * dp).toInt(), (6 * dp).toInt(), (16 * dp).toInt(), (6 * dp).toInt())
            setOnClickListener { goTo(today()) }
        }
        col.addView(todayBtn, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = (4 * dp).toInt()
        })

        clock = ClockView(this).apply { listener = this@MainActivity }
        col.addView(clock, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = (8 * dp).toInt()
        })

        permissionBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, (8 * dp).toInt(), 0, (8 * dp).toInt())
            addView(text("Cadran a besoin de lire votre agenda pour afficher vos événements.", 15f, cText)
                .apply { gravity = Gravity.CENTER })
            addView(Button(this@MainActivity).apply {
                text = "Autoriser l'accès à l'agenda"
                setOnClickListener { askPermission() }
            })
        }
        col.addView(permissionBox)

        allDayBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(allDayBox, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = (8 * dp).toInt()
        })
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(listBox, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        scroll.addView(col)
        root.addView(scroll)
        // Android 15 affiche l'appli sous les barres système : on garde une marge pour elles.
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        return root
    }

    private fun text(s: String, sp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun iconButton(label: String, desc: String, onClick: () -> Unit) =
        text(label, 30f, cText).apply {
            gravity = Gravity.CENTER
            contentDescription = desc
            minWidth = (48 * dp).toInt()
            minHeight = (48 * dp).toInt()
            val tv = TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)
            setBackgroundResource(tv.resourceId)
            setOnClickListener { onClick() }
        }

    private fun pill(color: Int, radius: Float = 100f) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius * dp
    }

    // ---------------------------------------------------------------- Données

    private fun goTo(d: LocalDate) {
        day = d
        followToday = d == today()
        clock.selected = null
        reload()
        scroll.smoothScrollTo(0, 0)
    }

    private fun reload() {
        val source = testSource
        val allowed = source != null || CalendarSource.hasPermission(this)
        permissionBox.visibility = if (allowed) View.GONE else View.VISIBLE
        val events = when {
            source != null -> source(day)
            allowed -> CalendarSource.eventsOf(this, day, prefs.calendars)
            else -> emptyList()
        }
        placed = DayLogic.place(events, day, zone())
        clock.noonTop = prefs.noonTop
        clock.placed = placed
        fillAllDay(DayLogic.allDay(events, day))
        fillList()
        tick()
    }

    /** Met à jour ce qui dépend de l'heure : aiguille, titre, texte du centre. */
    private fun tick() {
        val today = today()
        if (followToday && day != today) {
            goTo(today)
            return
        }
        titleView.text = DayLogic.dayTitle(day, today)
        val rel = DayLogic.relativeLabel(day, today)
        relView.text = rel
        relView.visibility = if (rel.isEmpty()) View.GONE else View.VISIBLE
        todayBtn.visibility = if (day == today) View.GONE else View.VISIBLE

        val nowMs = now()
        val isToday = day == today
        clock.nowMinutes = if (isToday) {
            val t = Instant.ofEpochMilli(nowMs).atZone(zone()).toLocalTime()
            t.hour * 60 + t.minute + t.second / 60f
        } else null

        val n = placed.size
        val busy = DayLogic.busyMinutes(placed)
        val count = when (n) {
            0 -> "Aucun événement"
            1 -> "1 événement"
            else -> "$n événements"
        }
        if (isToday) {
            clock.centerTitle = DayLogic.hhmm(DayLogic.wallMinutes(nowMs, zone()))
            val m = DayLogic.wallMinutes(nowMs, zone())
            val current = placed.firstOrNull { m >= it.startMin && m < it.endMin }
            val next = placed.filter { it.startMin > m }.minByOrNull { it.startMin }
            clock.centerSubtitle = when {
                current != null -> "En cours : ${current.event.title}"
                next != null -> "Ensuite à ${DayLogic.hhmm(next.startMin)} : ${next.event.title}"
                n == 0 -> "Journée libre"
                else -> "Plus rien aujourd'hui"
            }
        } else {
            clock.centerTitle = if (n == 0) "Libre" else n.toString()
            clock.centerSubtitle = when (n) {
                0 -> "Aucun événement"
                else -> "${count.substringAfter(" ")}\n${DayLogic.durationLabel(busy)} occupées"
            }
        }
        clock.contentDescription = "Cadran de 24 heures. " + if (n == 0) "Aucun événement." else
            placed.joinToString(". ") { "${DayLogic.rangeLabel(it)}, ${it.event.title}" }
        highlightRow()
    }

    private fun fillAllDay(list: List<Event>) {
        allDayBox.removeAllViews()
        for (e in list) {
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = pill(e.color, 10f)
                setPadding((12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt(), (8 * dp).toInt())
                setOnClickListener { openEvent(e) }
            }
            val fg = if (lum(e.color) > 0.6f) 0xFF1A1A1A.toInt() else Color.WHITE
            chip.addView(text("Toute la journée", 12f, fg).apply { alpha = 0.85f })
            chip.addView(text(e.title, 15f, fg, bold = true).apply {
                setPadding((10 * dp).toInt(), 0, 0, 0)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            allDayBox.addView(chip, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                bottomMargin = (6 * dp).toInt()
            })
        }
    }

    private fun fillList() {
        listBox.removeAllViews()
        rows.clear()
        if (placed.isEmpty()) {
            if (permissionBox.visibility != View.VISIBLE) {
                listBox.addView(text("Rien de prévu ce jour-là.", 15f, cMuted).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, (16 * dp).toInt(), 0, 0)
                })
            }
            return
        }
        for (p in placed.sortedWith(compareBy({ it.startMin }, { it.endMin }))) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = pill(cCard, 12f)
                setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
                setOnClickListener {
                    if (clock.selected == p) openEvent(p.event) else {
                        clock.selected = p
                        highlightRow()
                        scroll.smoothScrollTo(0, 0)
                    }
                }
                setOnLongClickListener { openEvent(p.event); true }
            }
            row.addView(View(this).apply { background = pill(p.event.color, 3f) },
                LinearLayout.LayoutParams((6 * dp).toInt(), (40 * dp).toInt()))
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((12 * dp).toInt(), 0, 0, 0)
            }
            texts.addView(text(p.event.title, 16f, cText, bold = true).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
            val sub = listOf(DayLogic.rangeLabel(p), p.event.location).filter { it.isNotBlank() }.joinToString("  ·  ")
            texts.addView(text(sub, 13f, cMuted).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            row.addView(texts, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            row.addView(text(DayLogic.durationLabel(p.endMin - p.startMin), 13f, cMuted))
            listBox.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                bottomMargin = (6 * dp).toInt()
            })
            rows[p] = row
        }
    }

    private fun highlightRow() {
        val sel = clock.selected
        for ((p, v) in rows) {
            v.background = if (p == sel) GradientDrawable().apply {
                setColor(cCard)
                cornerRadius = 12 * dp
                setStroke((2 * dp).toInt(), p.event.color)
            } else pill(cCard, 12f)
        }
    }

    private fun lum(c: Int) = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f

    // ---------------------------------------------------------------- Actions

    override fun onEventTapped(p: Placed?) {
        highlightRow()
    }

    override fun onCenterTapped(p: Placed?) {
        if (p != null) openEvent(p.event) else if (day != today()) goTo(today())
    }

    override fun onSwipe(direction: Int) = goTo(day.plusDays(direction.toLong()))

    /** Ouvre l'événement dans l'appli Agenda (Google Agenda) pour le voir ou le modifier. */
    private fun openEvent(e: Event) {
        val intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.end)
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Aucune appli Agenda pour ouvrir l'événement", Toast.LENGTH_SHORT).show()
        }
    }

    private fun pickDate() {
        DatePickerDialog(this, { _, y, m, d -> goTo(LocalDate.of(y, m + 1, d)) },
            day.year, day.monthValue - 1, day.dayOfMonth).show()
    }

    private fun askPermission() {
        if (getSharedPreferences("cadran", MODE_PRIVATE).getBoolean("permissionBlocked", false)) {
            // Refusé définitivement : il faut passer par les réglages d'Android.
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR), REQ_CALENDAR)
        }
    }

    private fun showSettings() {
        val items = arrayOf(
            "Agendas affichés…",
            if (prefs.noonTop) "Mettre minuit en haut du cadran" else "Mettre midi en haut du cadran",
        )
        AlertDialog.Builder(this)
            .setTitle("Réglages")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> chooseCalendars()
                    1 -> { prefs.noonTop = !prefs.noonTop; reload() }
                }
            }
            .show()
    }

    private fun chooseCalendars() {
        val cals = CalendarSource.calendars(this)
        if (cals.isEmpty()) {
            Toast.makeText(this, "Aucun agenda trouvé sur le téléphone", Toast.LENGTH_SHORT).show()
            return
        }
        val chosen = prefs.calendars
        val checked = BooleanArray(cals.size) { chosen == null || cals[it].id in chosen }
        val labels = cals.map { c -> if (c.account.isNotBlank() && c.account != c.name) "${c.name}\n${c.account}" else c.name }
            .toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Agendas affichés")
            .setMultiChoiceItems(labels, checked) { _, i, v -> checked[i] = v }
            .setPositiveButton("OK") { _, _ ->
                val ids = cals.filterIndexed { i, _ -> checked[i] }.map { it.id }.toSet()
                prefs.calendars = if (ids.size == cals.size) null else ids
                reload()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }
}
