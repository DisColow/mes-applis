package fr.mesapplis.cadran

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Un événement de l'agenda, tel que lu dans le téléphone. Heures en millisecondes (epoch). */
data class Event(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val color: Int,
    val allDay: Boolean = false,
    val location: String = "",
    val calendar: String = "",
)

/**
 * Un événement placé sur le cadran du jour : minutes depuis minuit (0..1440), coupées aux bords
 * du jour s'il commence la veille ou finit le lendemain, et la piste (anneau) où il est dessiné.
 */
data class Placed(
    val event: Event,
    val startMin: Int,
    val endMin: Int,
    val lane: Int,
    val startsBefore: Boolean,
    val endsAfter: Boolean,
)

/** Calculs du cadran, sans dépendance à Android (testés sur PC). */
object DayLogic {

    const val DAY_MIN = 24 * 60

    /** Début et fin (exclue) du jour [day] dans le fuseau [zone], en millisecondes. */
    fun dayBounds(day: LocalDate, zone: ZoneId): Pair<Long, Long> =
        day.atStartOfDay(zone).toInstant().toEpochMilli() to
            day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    /** Minutes « à l'horloge » depuis minuit pour l'instant [ms] (indépendant des changements d'heure). */
    fun wallMinutes(ms: Long, zone: ZoneId): Int {
        val t = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
        return t.hour * 60 + t.minute
    }

    /**
     * Place les événements (hors journée entière) du jour [day] sur le cadran :
     * coupe ceux qui débordent sur la veille ou le lendemain, puis répartit ceux qui se
     * chevauchent sur des pistes différentes (la piste 0 est l'anneau extérieur).
     */
    fun place(events: List<Event>, day: LocalDate, zone: ZoneId): List<Placed> {
        val (dayStart, dayEnd) = dayBounds(day, zone)
        val clipped = events
            .filter { !it.allDay && it.end > dayStart && it.begin < dayEnd }
            .map { e ->
                val before = e.begin < dayStart
                val after = e.end > dayEnd
                val s = if (before) 0 else wallMinutes(e.begin, zone)
                var en = if (e.end >= dayEnd) DAY_MIN else wallMinutes(e.end, zone)
                // Événement de durée nulle (rappel ponctuel) : on lui donne 5 minutes pour qu'il se voie.
                if (en <= s) en = minOf(DAY_MIN, s + 5)
                Triple(e, s to en, before to after)
            }
            .sortedWith(compareBy({ it.second.first }, { -it.second.second }))

        val laneEnds = mutableListOf<Int>()
        return clipped.map { (e, range, flags) ->
            val (s, en) = range
            var lane = laneEnds.indexOfFirst { it <= s }
            if (lane < 0) {
                laneEnds += en
                lane = laneEnds.lastIndex
            } else {
                laneEnds[lane] = en
            }
            Placed(e, s, en, lane, flags.first, flags.second)
        }
    }

    /** Événements « toute la journée » qui couvrent le jour [day]. */
    fun allDay(events: List<Event>, day: LocalDate): List<Event> {
        // Les journées entières sont stockées en UTC, de minuit à minuit.
        val (s, e) = dayBounds(day, ZoneId.of("UTC"))
        return events.filter { it.allDay && it.end > s && it.begin < e }
    }

    /**
     * Angle sur le cadran, en degrés dans le sens des aiguilles d'une montre depuis le haut,
     * pour [minutes] depuis minuit. Minuit en haut par défaut, ou midi en haut si [noonTop].
     */
    fun angleOf(minutes: Float, noonTop: Boolean): Float {
        val a = minutes / DAY_MIN * 360f + if (noonTop) 180f else 0f
        return ((a % 360f) + 360f) % 360f
    }

    /** Inverse de [angleOf] : minutes depuis minuit (0 ≤ m < 1440) pour un angle donné. */
    fun minutesAt(angleDeg: Float, noonTop: Boolean): Float {
        val a = angleDeg - if (noonTop) 180f else 0f
        val norm = ((a % 360f) + 360f) % 360f
        return norm / 360f * DAY_MIN
    }

    /** L'événement placé sur la piste [lane] qui couvre la minute [minute], s'il y en a un. */
    fun hit(placed: List<Placed>, lane: Int, minute: Float): Placed? =
        placed.firstOrNull { it.lane == lane && minute >= it.startMin && minute < it.endMin }

    fun hhmm(min: Int): String = "%02d:%02d".format(min / 60 % 24, min % 60).let {
        if (min >= DAY_MIN) "24:00" else it
    }

    /** « 09:00 – 10:30 », avec une flèche si l'événement vient de la veille ou continue le lendemain. */
    fun rangeLabel(p: Placed): String =
        (if (p.startsBefore) "← " else "") + hhmm(p.startMin) + " – " + hhmm(p.endMin) +
            (if (p.endsAfter) " →" else "")

    fun durationLabel(min: Int): String = when {
        min < 60 -> "$min min"
        min % 60 == 0 -> "${min / 60} h"
        else -> "${min / 60} h ${"%02d".format(min % 60)}"
    }

    /** Minutes occupées dans la journée (les chevauchements ne comptent qu'une fois). */
    fun busyMinutes(placed: List<Placed>): Int {
        var total = 0
        var curS = -1
        var curE = -1
        for (p in placed.sortedBy { it.startMin }) {
            if (p.startMin > curE) {
                if (curE > curS) total += curE - curS
                curS = p.startMin
                curE = p.endMin
            } else if (p.endMin > curE) {
                curE = p.endMin
            }
        }
        if (curE > curS) total += curE - curS
        return total
    }

    private val FR = Locale.FRANCE
    private val SHORT_FMT = DateTimeFormatter.ofPattern("EEE d", FR)
    private val TITLE_FMT = DateTimeFormatter.ofPattern("EEEE d MMMM", FR)
    private val YEAR_FMT = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FR)

    /** « Lundi 30 novembre » (avec l'année si ce n'est pas l'année en cours). */
    fun dayTitle(day: LocalDate, today: LocalDate): String =
        (if (day.year == today.year) TITLE_FMT else YEAR_FMT).format(day)
            .replaceFirstChar { it.titlecase(FR) }

    /** « Lun. 30 » : la date courte écrite au centre du widget. */
    fun shortDay(day: LocalDate): String = SHORT_FMT.format(day).replaceFirstChar { it.titlecase(FR) }

    /** « Aujourd'hui », « Demain », « Hier », ou rien. */
    fun relativeLabel(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "Aujourd'hui"
        today.plusDays(1) -> "Demain"
        today.minusDays(1) -> "Hier"
        else -> ""
    }

    /** Ce qui se passe à la minute [m] : l'événement en cours, sinon le suivant. */
    fun nowSummary(placed: List<Placed>, m: Int): String {
        val current = placed.filter { m >= it.startMin && m < it.endMin }.maxByOrNull { it.startMin }
        val next = placed.filter { it.startMin > m }.minByOrNull { it.startMin }
        return when {
            current != null -> "En cours : ${current.event.title}"
            next != null -> "Ensuite à ${hhmm(next.startMin)} : ${next.event.title}"
            placed.isEmpty() -> "Journée libre"
            else -> "Plus rien aujourd'hui"
        }
    }

    /** Numéro de jour julien utilisé par l'agenda Android (CalendarContract). */
    fun julianDay(day: LocalDate): Int = (day.toEpochDay() + 2440588L).toInt()
}
