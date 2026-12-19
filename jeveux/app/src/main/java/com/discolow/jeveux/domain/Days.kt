package com.discolow.jeveux.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Duration

/** Les jours sont des nombres (jours depuis le 1er janvier 1970), pratiques pour compter et comparer. */
object Days {
    fun today(): Long = LocalDate.now().toEpochDay()
    fun date(day: Long): LocalDate = LocalDate.ofEpochDay(day)

    private val jours = listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche")
    private val mois = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")

    /** « vendredi 19 décembre » */
    fun label(day: Long): String {
        val d = date(day)
        return "${jours[d.dayOfWeek.value - 1]} ${d.dayOfMonth}${if (d.dayOfMonth == 1) "er" else ""} ${mois[d.monthValue - 1]}"
    }

    private val moisCourts = listOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.")

    /** « 19 déc. » */
    fun shortLabel(day: Long): String = date(day).let { "${it.dayOfMonth}${if (it.dayOfMonth == 1) "er" else ""} ${moisCourts[it.monthValue - 1]}" }

    /** « 08:30 » */
    fun hhmm(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)

    /** Délai avant la prochaine occurrence de l'heure donnée (aujourd'hui si elle n'est pas passée, sinon demain). */
    fun delayUntil(minutes: Int, now: LocalDateTime = LocalDateTime.now()): Duration {
        var next = now.toLocalDate().atTime(LocalTime.of(minutes / 60, minutes % 60))
        if (!next.isAfter(now.plusSeconds(30))) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
