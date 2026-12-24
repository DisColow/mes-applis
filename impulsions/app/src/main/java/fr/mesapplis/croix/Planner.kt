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
 * plus souvent pendant une situation (soirée, réunion…), et jamais à moins de 15 minutes d'écart.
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
        val situations: List<Situation> = emptyList(),
        /** Fin du mode intensif lancé à la main (0 : pas de mode intensif). */
        val boostUntil: Long = 0L,
        /** Situation lancée à la main (0 : aucune), jusqu'à manualUntil. */
        val manualId: Long = 0L,
        val manualUntil: Long = 0L,
        /** Les situations programmées sont mises de côté jusqu'à cet instant (« Arrêter » pendant une plage). */
        val scheduledOffUntil: Long = 0L,
        /** Rappels imprévisibles activés. Sinon, seuls le mode intensif et une situation lancée à la main en envoient. */
        val enabled: Boolean = true,
        /**
         * Au début d'une plage, Impulsions demande avant d'activer la situation : sans réponse au bout de ce délai,
         * elle s'active. 0 : elle s'active tout de suite.
         */
        val askDelayMs: Long = 0L,
        /** Plage déjà acceptée par la personne (« id@début »), active sans attendre le délai. */
        val confirmed: String = "",
        /** Plages annulées à l'avance (« id@début ») : elles ne s'activent pas et ne demandent rien. */
        val skipped: Set<String> = emptySet(),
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

    fun inSlot(t: Long, r: RiskSlot, zone: ZoneId): Boolean {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        val m = z.hour * 60 + z.minute
        // Pour une plage qui passe minuit, la partie après minuit appartient au jour d'avant.
        val day = if (r.startMin > r.endMin && m < r.endMin) z.minusDays(1).dayOfWeek.value else z.dayOfWeek.value
        return r.hasDay(day) && inRange(m, r.startMin, r.endMin)
    }

    fun isManual(t: Long, s: Settings) =
        s.manualId != 0L && t < s.manualUntil && s.situations.any { it.id == s.manualId }

    /**
     * La situation en cours à l'instant t : celle lancée à la main d'abord, sinon la première
     * dont une plage horaire contient t. Une seule situation à la fois.
     */
    fun activeSituation(t: Long, s: Settings, zone: ZoneId): Situation? {
        if (isManual(t, s)) return s.situations.first { it.id == s.manualId }
        if (!s.enabled || t < s.scheduledOffUntil) return null
        return s.situations.firstOrNull { sit ->
            sit.slots.any { r ->
                inSlot(t, r, zone) && slotStart(t, r, zone).let { st ->
                    key(sit, st) !in s.skipped && (t >= st + s.askDelayMs || s.confirmed == key(sit, st))
                }
            }
        }
    }

    /** Clé d'une plage précise d'une situation (pour retenir la réponse « Activer »). */
    fun key(sit: Situation, start: Long) = "${sit.id}@$start"

    /** Début de la plage horaire qui contient t. */
    fun slotStart(t: Long, r: RiskSlot, zone: ZoneId): Long {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        val m = z.hour * 60 + z.minute
        val day = if (m >= r.startMin) z.toLocalDate() else z.toLocalDate().minusDays(1)
        return day.atStartOfDay(zone).plusMinutes(r.startMin.toLong()).toInstant().toEpochMilli()
    }

    /** Une situation programmée qui vient de commencer et attend la réponse : (situation, début de sa plage). */
    fun pendingSituation(t: Long, s: Settings, zone: ZoneId): Pair<Situation, Long>? {
        if (isManual(t, s) || !s.enabled || t < s.scheduledOffUntil) return null
        if (activeSituation(t, s, zone) != null) return null
        for (sit in s.situations) for (r in sit.slots) {
            if (!inSlot(t, r, zone)) continue
            val st = slotStart(t, r, zone)
            if (key(sit, st) in s.skipped) continue
            if (t < st + s.askDelayMs) return sit to st
        }
        return null
    }

    /** Prochain début d'une des plages de cette situation, strictement après t. */
    fun nextOccurrence(t: Long, sit: Situation, zone: ZoneId): Long? =
        sit.slots.mapNotNull { nextSlotStart(t, it, zone) }.minOrNull()

    /** Prochaine plage qui commence strictement après t, toutes situations confondues : (situation, début). */
    fun nextScheduled(t: Long, s: Settings, zone: ZoneId): Pair<Situation, Long>? =
        s.situations.flatMap { sit -> sit.slots.mapNotNull { r -> nextSlotStart(t, r, zone)?.let { sit to it } } }
            .minByOrNull { it.second }

    /** Une situation est en cours : les rappels sont plus fréquents (et, si on l'a choisi, en plein écran). */
    fun isRisky(t: Long, s: Settings, zone: ZoneId) = activeSituation(t, s, zone) != null

    /** Fin de la plage horaire qui contient t (pour « Arrêter » une situation programmée, et l'afficher). */
    fun slotEnd(t: Long, r: RiskSlot, zone: ZoneId): Long {
        val z = Instant.ofEpochMilli(t).atZone(zone)
        val m = z.hour * 60 + z.minute
        val day = z.toLocalDate()
        val endDay = when {
            r.startMin == r.endMin -> day.plusDays(1)
            r.startMin < r.endMin -> day
            m >= r.startMin -> day.plusDays(1)
            else -> day
        }
        return endDay.atStartOfDay(zone).plusMinutes(r.endMin.toLong()).toInstant().toEpochMilli()
    }

    /** Jusqu'à quand dure la situation en cours (Long.MAX_VALUE : jusqu'à ce qu'on l'arrête), ou null. */
    fun activeUntil(t: Long, s: Settings, zone: ZoneId): Long? {
        if (isManual(t, s)) return s.manualUntil
        val sit = activeSituation(t, s, zone) ?: return null
        return sit.slots.filter { inSlot(t, it, zone) }.maxOf { slotEnd(t, it, zone) }
    }

    /** Prochain début d'une plage horaire, strictement après t (dans les 8 jours), ou null. */
    fun nextSlotStart(t: Long, r: RiskSlot, zone: ZoneId): Long? {
        val d0 = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
        for (k in 0..7) {
            val d = d0.plusDays(k.toLong())
            if (!r.hasDay(d.dayOfWeek.value)) continue
            val c = d.atStartOfDay(zone).plusMinutes(r.startMin.toLong()).toInstant().toEpochMilli()
            if (c > t) return c
        }
        return null
    }

    /** Rythme de rappels voulu à l'instant t, par milliseconde. */
    fun rate(t: Long, s: Settings, zone: ZoneId): Double {
        val perMs = s.perDay.coerceAtLeast(1) / (windowMinutes(s) * 60_000.0)
        val boostMs = BOOST_PER_HOUR / 3_600_000.0
        var r = if (s.enabled && inWindow(t, s, zone)) perMs else 0.0
        activeSituation(t, s, zone)?.let { r = maxOf(r, if (it.intense) boostMs else perMs * RISK_FACTOR) }
        if (isBoosted(t, s)) r = maxOf(r, boostMs)
        return r
    }

    /** Prochain instant, après t, où le rythme peut changer de zéro à quelque chose. */
    private fun nextChange(t: Long, s: Settings, zone: ZoneId): Long {
        val c = mutableListOf<Long>()
        if (s.enabled) {
            c += nextWindowStart(t, s, zone)
            s.situations.forEach { sit ->
                sit.slots.forEach { r ->
                    nextSlotStart(t, r, zone)?.let { c += it }
                    // Une plage en attente de réponse s'active à la fin du délai.
                    if (inSlot(t, r, zone)) (slotStart(t, r, zone) + s.askDelayMs).let { if (it > t) c += it }
                }
            }
            if (s.scheduledOffUntil > t) c += s.scheduledOffUntil
        }
        return c.minOrNull() ?: Long.MAX_VALUE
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
     * proportionnelle au rythme voulu à cet instant (normal, situation ou mode intensif).
     * Une situation ne rend donc pas les rappels prévisibles : elle change seulement leur fréquence.
     */
    fun next(now: Long, last: Long, s: Settings, zone: ZoneId, rnd: Random = Random.Default): Long {
        val perMs = s.perDay.coerceAtLeast(1) / (windowMinutes(s) * 60_000.0)
        val boostMs = BOOST_PER_HOUR / 3_600_000.0
        val anyIntense = s.boostUntil > now || s.situations.any { it.intense }
        val maxRate = maxOf(perMs * RISK_FACTOR, if (anyIntense) boostMs else 0.0)
        var t = maxOf(now, last + MIN_GAP)
        repeat(200_000) {
            if (rate(t, s, zone) == 0.0) {
                val n = nextChange(t, s, zone)
                if (n == Long.MAX_VALUE) return nextWindowStart(now, s, zone)
                t = n
            }
            t += (-ln(1.0 - rnd.nextDouble()) / maxRate).toLong().coerceAtLeast(1L)
            val r = rate(t, s, zone)
            if (r > 0 && rnd.nextDouble() < r / maxRate) return t
        }
        return nextWindowStart(now, s, zone)
    }

    fun hhmm(min: Int) = "%02d:%02d".format(min / 60, min % 60)

    fun daysLabel(days: Int): String {
        val names = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
        return when (days) {
            RiskSlot.EVERY_DAY -> "Tous les jours"
            RiskSlot.WEEKDAYS -> "En semaine"
            0b1100000 -> "Le week-end"
            else -> {
                val l = names.filterIndexed { i, _ -> days and (1 shl i) != 0 }.map { "le $it" }
                when (l.size) {
                    0 -> "Aucun jour"
                    1 -> l[0].replaceFirstChar { it.uppercase() }
                    else -> (l.dropLast(1).joinToString(", ") + " et " + l.last()).replaceFirstChar { it.uppercase() }
                }
            }
        }
    }
}
