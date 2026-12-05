package fr.mesapplis.croix

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek

/** Les chiffres du carnet. Volontairement pas de « série de jours sans dérapage » :
 *  un seul faux pas la remettrait à zéro, et le découragement fait plus déraper. */
object Stats {
    data class Counts(val held: Int, val slips: Int, val repaired: Int)
    data class Day(val date: LocalDate, val held: Int, val slips: Int)

    fun dateOf(t: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()

    fun counts(entries: List<Entry>, from: LocalDate, to: LocalDate, zone: ZoneId): Counts {
        val l = entries.filter { val d = dateOf(it.time, zone); !d.isBefore(from) && !d.isAfter(to) }
        return Counts(
            l.count { it.kind == Kind.HELD },
            l.count { it.kind == Kind.SLIP },
            l.count { it.kind == Kind.SLIP && it.repaired },
        )
    }

    fun today(entries: List<Entry>, today: LocalDate, zone: ZoneId) = counts(entries, today, today, zone)

    /** Depuis lundi. */
    fun week(entries: List<Entry>, today: LocalDate, zone: ZoneId) =
        counts(entries, today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)), today, zone)

    fun month(entries: List<Entry>, today: LocalDate, zone: ZoneId) =
        counts(entries, today.withDayOfMonth(1), today, zone)

    fun lastDays(entries: List<Entry>, today: LocalDate, zone: ZoneId, n: Int = 7): List<Day> =
        (n - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            val c = counts(entries, d, d, zone)
            Day(d, c.held, c.slips)
        }

    /** Dérapages par heure de la journée (les heures à risque). */
    fun slipHours(entries: List<Entry>, zone: ZoneId): IntArray {
        val h = IntArray(24)
        entries.filter { it.kind == Kind.SLIP }.forEach { h[Instant.ofEpochMilli(it.time).atZone(zone).hour]++ }
        return h
    }

    /** Déclencheurs des dérapages, du plus fréquent au moins fréquent. */
    fun topTriggers(entries: List<Entry>): List<Pair<String, Int>> =
        entries.filter { it.kind == Kind.SLIP }.flatMap { it.triggers }
            .groupingBy { it }.eachCount().toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

    /** Part des moments difficiles où tu as tenu bon (null si rien de noté). */
    fun holdRate(c: Counts): Int? = (c.held + c.slips).takeIf { it > 0 }?.let { Math.round(100f * c.held / it) }
}
