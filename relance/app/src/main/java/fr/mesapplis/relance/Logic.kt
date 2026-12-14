package fr.mesapplis.relance

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Logique pure (sans Android) : horaires de relance, classement des tâches, dates. */
object Logic {

    /** Lit « 9h, 13h30, 18:00 » → [09:00, 13:30, 18:00]. Vide ou illisible → 9h. */
    fun parseTimes(text: String): List<LocalTime> {
        val regex = Regex("""(\d{1,2})\s*(?:[hH:]\s*(\d{2})?)?""")
        val times = regex.findAll(text).mapNotNull { m ->
            val h = m.groupValues[1].toInt()
            val min = m.groupValues[2].ifEmpty { "0" }.toInt()
            if (h in 0..23 && min in 0..59) LocalTime.of(h, min) else null
        }.distinct().sorted().toList()
        return times.ifEmpty { listOf(LocalTime.of(9, 0)) }
    }

    fun formatTimes(times: List<LocalTime>): String =
        times.joinToString(", ") { if (it.minute == 0) "${it.hour}h" else "${it.hour}h%02d".format(it.minute) }

    /** Coche ajoutée au titre d'un événement fait. */
    const val DONE_MARK = "✅"

    fun isMarkedDone(title: String) = title.trimStart().startsWith(DONE_MARK)

    fun markDone(title: String) = if (isMarkedDone(title)) title else "$DONE_MARK $title"

    /**
     * Forme comparable d'un titre (pour retrouver la tâche d'un événement) :
     * sans coche, accents, ponctuation ni majuscules. « ✅ Appeler l'école ! » → « appeler l ecole ».
     */
    fun normalizeTitle(title: String): String =
        java.text.Normalizer.normalize(title.replace(DONE_MARK, ""), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    /** Lit une seule heure (« 8h », « 21h30 »), ou [default] si illisible. */
    fun parseTime(text: String, default: LocalTime): LocalTime =
        if (Regex("""\d""").containsMatchIn(text)) parseTimes(text).first() else default

    fun formatTime(t: LocalTime): String = formatTimes(listOf(t))

    /** Vrai si [t] est dans la journée [start, end[ (une plage qui passe minuit est acceptée). */
    fun inDay(t: LocalTime, start: LocalTime, end: LocalTime): Boolean =
        if (start <= end) t >= start && t < end else t >= start || t < end

    /** Le dernier créneau de relance passé (aujourd'hui ou hier), au plus tard [now]. */
    fun lastSlot(now: LocalDateTime, times: List<LocalTime>): LocalDateTime {
        val today = now.toLocalDate()
        val passedToday = times.filter { !it.isAfter(now.toLocalTime()) }
        return if (passedToday.isNotEmpty()) today.atTime(passedToday.max())
        else today.minusDays(1).atTime(times.max())
    }

    enum class Bucket { OVERDUE, TODAY, UPCOMING, LATER, UNDATED }

    fun bucket(due: LocalDate?, today: LocalDate, horizonDays: Int): Bucket = when {
        due == null -> Bucket.UNDATED
        due.isBefore(today) -> Bucket.OVERDUE
        due == today -> Bucket.TODAY
        !due.isAfter(today.plusDays(horizonDays.toLong())) -> Bucket.UPCOMING
        else -> Bucket.LATER
    }

    /** Google Tasks renvoie l'échéance sous la forme « 2026-11-24T00:00:00.000Z » (seule la date compte). */
    fun parseDue(s: String?): LocalDate? =
        if (s.isNullOrBlank() || s.length < 10) null
        else runCatching { LocalDate.parse(s.substring(0, 10)) }.getOrNull()

    fun formatDue(d: LocalDate): String = "${d}T00:00:00.000Z"

    private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)
    private val dayTimeFmt = DateTimeFormatter.ofPattern("EEE d MMM 'à' HH'h'mm", Locale.FRENCH)

    fun day(d: LocalDate): String = d.format(dayFmt)
    fun dayTime(d: LocalDateTime): String = d.format(dayTimeFmt)

    /** « aujourd'hui », « demain », « dans 3 jours », « hier », « il y a 5 jours ». */
    fun relative(due: LocalDate, today: LocalDate): String {
        val n = java.time.temporal.ChronoUnit.DAYS.between(today, due)
        return when {
            n == 0L -> "aujourd'hui"
            n == 1L -> "demain"
            n == -1L -> "hier"
            n > 1 -> "dans $n jours"
            else -> "il y a ${-n} jours"
        }
    }

    /** Le point du matin est-il à montrer maintenant ? (dans la plage du matin, pas encore lu aujourd'hui) */
    fun morningPending(now: LocalDateTime, from: LocalTime, until: LocalTime, doneDay: Long): Boolean =
        now.toLocalDate().toEpochDay() != doneDay && inDay(now.toLocalTime(), from, until)

    /** Temps minimum de lecture du point du matin : 10 s + 2 s par élément, entre 15 et 90 s. */
    fun readingSeconds(items: Int): Int = (10 + 2 * items).coerceIn(15, 90)

    /** Plafond de notifications de tâches affichées en même temps (Android en accepte ~50 par appli). */
    const val MAX_TASK_NOTIFS = 40

    /**
     * Tâches à rappeler, une notification chacune : les tâches datées de la plus ancienne échéance
     * à la plus lointaine (donc en retard d'abord), puis les tâches sans date.
     * Au-delà de [cap], les tâches sans date passent à tour de rôle d'une relance à l'autre.
     */
    fun <T> pickForReminder(items: List<T>, due: (T) -> LocalDate?, rotation: Int, cap: Int = MAX_TASK_NOTIFS): List<T> {
        val dated = items.filter { due(it) != null }.sortedBy { due(it) }
        val undated = items.filter { due(it) == null }
        if (dated.size >= cap) return dated.take(cap)
        val room = cap - dated.size
        return dated + if (undated.size <= room) undated else rotate(undated, rotation, room)
    }

    /** Choisit [count] tâches sans date à rappeler, en tournant à chaque relance. */
    fun <T> rotate(items: List<T>, offset: Int, count: Int): List<T> {
        if (items.isEmpty()) return emptyList()
        val start = Math.floorMod(offset * count, items.size)
        return (0 until minOf(count, items.size)).map { items[(start + it) % items.size] }
    }

    // ---------------------------------------------------------------- Créneaux

    /** Une plage occupée de l'agenda. */
    data class Span(val start: LocalDateTime, val end: LocalDateTime)

    /** Arrondit au quart d'heure suivant (14h07 → 14h15 ; 14h15 reste 14h15). */
    fun roundUp(t: LocalDateTime, step: Long = 15): LocalDateTime {
        val base = t.withSecond(0).withNano(0)
        val extra = (step - base.minute % step) % step
        val r = base.plusMinutes(extra)
        return if (r.isBefore(t)) r.plusMinutes(step) else r
    }

    /**
     * Premier créneau libre de [minutes] à partir de [from] (arrondi au quart d'heure), dans la journée
     * [dayStart, dayEnd[, sans chevaucher l'agenda (avec [margin] minutes d'air autour), sur [days] jours.
     */
    fun freeSlot(
        busy: List<Span>, from: LocalDateTime, dayStart: LocalTime, dayEnd: LocalTime,
        minutes: Long, days: Int = 7, margin: Long = 5,
    ): LocalDateTime? {
        val sorted = busy.sortedBy { it.start }
        val limit = from.toLocalDate().plusDays(days.toLong())
        var t = roundUp(from)
        repeat(4000) {
            if (t.toLocalDate().isAfter(limit)) return null
            val end = t.plusMinutes(minutes)
            val fits = inDay(t.toLocalTime(), dayStart, dayEnd) &&
                inDay(end.minusMinutes(1).toLocalTime(), dayStart, dayEnd) &&
                (dayStart > dayEnd || end.toLocalDate() == t.toLocalDate()) &&
                (dayStart > dayEnd || !end.toLocalTime().isAfter(dayEnd) || end.toLocalTime() == LocalTime.MIDNIGHT)
            if (!fits) {
                // Hors de la journée : on saute au prochain début de journée.
                val startToday = t.toLocalDate().atTime(dayStart)
                t = if (dayStart <= dayEnd && t.isBefore(startToday)) startToday
                else if (dayStart <= dayEnd) t.toLocalDate().plusDays(1).atTime(dayStart)
                else t.plusMinutes(15)
                return@repeat
            }
            val clash = sorted.firstOrNull {
                it.start.isBefore(end.plusMinutes(margin)) && it.end.isAfter(t.minusMinutes(margin))
            } ?: return t
            t = roundUp(maxOf(clash.end.plusMinutes(margin), t.plusMinutes(15)))
        }
        return null
    }

    /** « 45 min », « 1 h », « 2 h 30 ». */
    fun duration(minutes: Long): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0L -> "${minutes / 60} h"
        else -> "${minutes / 60} h %02d".format(minutes % 60)
    }

    // ---------------------------------------------------------------- Reports et tâches zombies

    /** Au-delà de ce nombre de reports, Relance demande de trancher. */
    const val ZOMBIE_AFTER = 3

    /** L'échéance a reculé (« Demain », « Dans 1 semaine », ou changée dans Google Tasks). */
    fun isPostponed(old: LocalDate?, new: LocalDate?) = old != null && new != null && new.isAfter(old)

    fun daysLate(due: LocalDate, today: LocalDate) = java.time.temporal.ChronoUnit.DAYS.between(due, today)

    // ---------------------------------------------------------------- Rituels

    /** Le bilan du soir est-il à faire ? (l'heure est passée et il n'est pas fait aujourd'hui) */
    fun eveningDue(now: LocalDateTime, at: LocalTime, doneDay: Long): Boolean =
        now.toLocalDate().toEpochDay() != doneDay && !now.toLocalTime().isBefore(at)

    /** Identifiant de la semaine (lundi → dimanche), ex. « 2026-W50 ». */
    fun weekKey(d: LocalDate): String =
        "%d-W%02d".format(d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR),
            d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR))

    /** La revue de la semaine est-elle à faire ? (le bon jour, après l'heure, pas encore faite cette semaine) */
    fun weeklyDue(now: LocalDateTime, dayOfWeek: Int, at: LocalTime, doneWeek: String): Boolean =
        now.dayOfWeek.value == dayOfWeek && !now.toLocalTime().isBefore(at) && weekKey(now.toLocalDate()) != doneWeek
}
