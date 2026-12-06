package fr.mesapplis.croix

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.ln
import kotlin.random.Random

/**
 * Quand envoyer le prochain rappel.
 *
 * Pas d'intervalle régulier : un rappel toutes les 30 minutes pile devient invisible en quelques jours
 * (le cerveau apprend à l'ignorer, surtout avec un TDAH). On tire donc des instants au hasard
 * (processus de Poisson), en moyenne N par jour, seulement dans la plage horaire choisie,
 * deux fois plus souvent pendant les « moments à risque », et jamais à moins de 15 minutes d'écart.
 */
object Planner {
    /** Nombre moyen de rappels par jour selon l'intensité choisie. */
    val PER_DAY = intArrayOf(4, 8, 14, 22)
    val INTENSITY_LABELS = arrayOf("Discret", "Normal", "Soutenu", "Très soutenu")

    const val MIN_GAP = 15 * 60_000L
    const val RISK_FACTOR = 2.0

    data class Settings(
        val startMin: Int = 8 * 60,
        val endMin: Int = 22 * 60,
        val perDay: Int = 8,
        val risky: List<RiskSlot> = emptyList(),
        /** Fin du mode intensif lancé à la main (0 : pas de mode intensif). */
        val boostUntil: Long = 0L,
    )

    /**
     * Mode intensif : rythme de tirage de 6 par heure. Avec l'écart minimal de 15 minutes,
     * cela donne en moyenne un rappel toutes les 25 minutes (deux à trois par heure),
     * même en dehors de la plage horaire.
     */
    const val BOOST_PER_HOUR = 6.0

    fun isBoosted(t: Long, s: Settings) = t < s.boostUntil

    /** Durée de la plage horaire, en minutes (gère une plage qui passe minuit). */
    fun windowMinutes(s: Settings): Int {
        val d = Math.floorMod(s.endMin - s.startMin, 1440)
        return if (d == 0) 1440 else d
    }

    fun minuteOfDay(t: Long, zone: ZoneId): Int {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        return z.hour * 60 + z.minute
    }

    private fun inRange(m: Int, start: Int, end: Int): Boolean =
        if (start == end) true
        else if (start < end) m in start until end
        else m >= start || m < end

    fun inWindow(t: Long, s: Settings, zone: ZoneId) = inRange(minuteOfDay(t, zone), s.startMin, s.endMin)

    fun isRisky(t: Long, s: Settings, zone: ZoneId): Boolean {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        val m = z.hour * 60 + z.minute
        return s.risky.any { r ->
            // Pour une plage qui passe minuit, la partie après minuit appartient au jour d'avant.
            val day = if (r.startMin > r.endMin && m < r.endMin) z.minusDays(1).dayOfWeek.value else z.dayOfWeek.value
            r.hasDay(day) && inRange(m, r.startMin, r.endMin)
        }
    }

    /** Prochain début de la plage horaire, à partir de t (strictement après si on y est pile). */
    fun nextWindowStart(t: Long, s: Settings, zone: ZoneId): Long {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        var c: ZonedDateTime = z.toLocalDate().atStartOfDay(zone).plusMinutes(s.startMin.toLong())
        if (!c.toInstant().isAfter(z.toInstant())) {
            c = z.toLocalDate().plusDays(1).atStartOfDay(zone).plusMinutes(s.startMin.toLong())
        }
        return c.toInstant().toEpochMilli()
    }

    /** Prochaine fin de la plage horaire (heure du bilan du soir). */
    fun nextAt(t: Long, minuteOfDay: Int, zone: ZoneId): Long {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        val today: LocalDate = z.toLocalDate()
        var c = today.atStartOfDay(zone).plusMinutes(minuteOfDay.toLong())
        if (!c.toInstant().isAfter(z.toInstant())) c = today.plusDays(1).atStartOfDay(zone).plusMinutes(minuteOfDay.toLong())
        return c.toInstant().toEpochMilli()
    }

    /**
     * Instant du prochain rappel, après now et au moins MIN_GAP après le dernier.
     * Méthode : on tire des instants au rythme maximal, et on garde chacun avec une probabilité
     * proportionnelle au rythme voulu à cet instant (normal ou « à risque »).
     */
    fun next(now: Long, last: Long, s: Settings, zone: ZoneId, rnd: Random = Random.Default): Long {
        val perMs = s.perDay.coerceAtLeast(1) / (windowMinutes(s) * 60_000.0)
        val boostMs = BOOST_PER_HOUR / 3_600_000.0
        val maxRate = maxOf(perMs * RISK_FACTOR, if (s.boostUntil > now) boostMs else 0.0)
        var t = maxOf(now, last + MIN_GAP)
        repeat(100_000) {
            if (!inWindow(t, s, zone) && !isBoosted(t, s)) t = nextWindowStart(t, s, zone)
            t += (-ln(1.0 - rnd.nextDouble()) / maxRate).toLong().coerceAtLeast(1L)
            val rate = when {
                isBoosted(t, s) -> maxOf(boostMs, if (inWindow(t, s, zone)) perMs * RISK_FACTOR else 0.0)
                !inWindow(t, s, zone) -> 0.0
                isRisky(t, s, zone) -> perMs * RISK_FACTOR
                else -> perMs
            }
            if (rate > 0 && rnd.nextDouble() < rate / maxRate) return t
        }
        return nextWindowStart(now, s, zone)
    }

    fun hhmm(min: Int) = "%02d:%02d".format(min / 60, min % 60)

    fun daysLabel(days: Int): String {
        val names = listOf("lun", "mar", "mer", "jeu", "ven", "sam", "dim")
        return when (days) {
            RiskSlot.EVERY_DAY -> "Tous les jours"
            RiskSlot.WEEKDAYS -> "En semaine"
            0b1100000 -> "Le week-end"
            else -> names.filterIndexed { i, _ -> days and (1 shl i) != 0 }.joinToString(", ").ifEmpty { "Aucun jour" }
        }
    }
}
