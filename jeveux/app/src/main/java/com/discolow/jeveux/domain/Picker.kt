package com.discolow.jeveux.domain

import com.discolow.jeveux.data.Challenge
import com.discolow.jeveux.data.DayRecord
import com.discolow.jeveux.data.DayStatus
import kotlin.random.Random

/** Choisit le défi du jour selon la semaine du programme et ce qui a déjà été fait. */
object Picker {

    /**
     * En mode libre : niveau visé selon les 14 derniers jours. Plus de défis faits que de défis laissés,
     * on monte d'un cran ; l'inverse, on redescend. Jamais de « tu as échoué », juste un réglage.
     */
    fun freeLevel(history: List<DayRecord>, all: Map<String, Challenge>, today: Long): Int {
        val recent = history.filter { it.day in (today - 14) until today }
        val done = recent.filter { it.status == DayStatus.FAIT }
        val left = recent.count { it.status == DayStatus.PAS_AUJOURDHUI || it.status == DayStatus.PROPOSE }
        val base = done.mapNotNull { all[it.challengeId]?.niveau }.maxOrNull() ?: 2
        return when {
            done.size >= 4 && done.size >= left * 2 -> base + 1
            left > done.size * 2 && left >= 4 -> base - 1
            else -> base
        }.coerceIn(1, 5)
    }

    /** Les défis possibles pour la semaine donnée (du plus ciblé au plus large si rien ne reste). */
    fun pool(challenges: List<Challenge>, week: Int, freeLevel: Int): List<List<Challenge>> {
        if (week == 0 || week > Program.WEEKS) {
            val near = setOf(freeLevel - 1, freeLevel, freeLevel + 1)
            return listOf(
                challenges.filter { it.niveau == freeLevel },
                challenges.filter { it.niveau in near },
                challenges,
            )
        }
        val sheet = Program.sheet(week)
        val byLevel = challenges.filter { it.niveau in sheet.levels }
        val targeted = if (sheet.categories.isEmpty()) byLevel else byLevel.filter { it.categorie in sheet.categories }
        return listOf(targeted, byLevel, challenges.filter { it.niveau <= sheet.levels.max() })
    }

    /**
     * Tire un défi pour [day]. Le tirage est le même toute la journée (graine = jour + nombre de « Un autre »),
     * et évite les défis vus ces 45 derniers jours et [exclude].
     */
    fun pick(
        challenges: List<Challenge>,
        history: List<DayRecord>,
        week: Int,
        day: Long,
        swaps: Int = 0,
        exclude: Set<String> = emptySet(),
    ): Challenge {
        val all = challenges.associateBy { it.id }
        val seen = history.filter { it.day >= day - 45 }.map { it.challengeId }.toSet() + exclude
        val level = freeLevel(history, all, day)
        val rnd = Random(day * 7919 + swaps * 104729)
        for (candidates in pool(challenges, week, level)) {
            val fresh = candidates.filter { it.id !in seen }
            if (fresh.isNotEmpty()) return fresh.random(rnd)
        }
        return (challenges.filter { it.id !in exclude }.ifEmpty { challenges }).random(rnd)
    }
}
