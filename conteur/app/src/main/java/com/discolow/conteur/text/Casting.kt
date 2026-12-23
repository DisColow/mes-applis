package com.discolow.conteur.text

import com.discolow.conteur.data.Age
import com.discolow.conteur.data.Book
import com.discolow.conteur.data.Character
import com.discolow.conteur.data.Gender
import com.discolow.conteur.data.Voice
import kotlin.math.abs

/** Une voix disponible. [parts] : les voix de base dont elle est faite. [f0] : hauteur mesurée, en hertz. */
class VoiceInfo(val id: Int, val gender: Gender, val f0: Int, val parts: List<Int>, val label: String)

/** Donne à chaque personnage une voix à lui, qui colle à son genre et à son âge. */
object Casting {
    /** Hauteurs mesurées sur la même phrase française, voix 0 à 4 (femmes) et 5 à 9 (hommes), puis leurs mélanges deux à deux. */
    private val PITCH = intArrayOf(190, 202, 169, 193, 165, 150, 96, 99, 115, 84, 194, 185, 200, 183, 206, 210, 173, 193, 175, 187, 121, 118, 129, 111, 100, 105, 92, 114, 96, 110)
    val PAIRS: List<Pair<Int, Int>> = listOf(0, 5).flatMap { o -> (0..4).flatMap { a -> (a + 1..4).map { b -> o + a to o + b } } }

    val VOICES: List<VoiceInfo> = PITCH.indices.map { i ->
        val parts = if (i < 10) listOf(i) else PAIRS[i - 10].toList()
        val g = if (parts[0] < 5) Gender.F else Gender.M
        val n = PITCH.indices.count { j -> j <= i && (if (j < 10) j else PAIRS[j - 10].first) / 5 == parts[0] / 5 }
        val height = when { g == Gender.F && PITCH[i] >= 193 || g == Gender.M && PITCH[i] >= 114 -> "claire"; g == Gender.F && PITCH[i] <= 176 || g == Gender.M && PITCH[i] <= 97 -> "grave"; else -> "posée" }
        VoiceInfo(i, g, PITCH[i], parts, (if (g == Gender.F) "Femme $n" else "Homme $n") + " · " + height)
    }

    val NARRATOR = Voice(8)
    /** Répliques dont on ne connaît pas l'auteur : la voix du narrateur, un peu plus haute, pour entendre que ça parle. */
    fun stranger(narrator: Voice) = narrator.copy(pitch = narrator.pitch * 1.06f)

    fun info(v: Voice) = VOICES.getOrElse(v.id) { VOICES[0] }

    /** Attribue une voix à ceux qui n'en ont pas. Celles déjà données ne changent jamais : on s'y attache. */
    fun assign(book: Book): Book {
        val narrator = book.narrator ?: NARRATOR
        val lines = book.pages.flatMap { it.paras }.flatMap { it.segs }.filter { it.who != null }.groupingBy { it.who!! }.eachCount()
        val taken = mutableListOf(narrator)
        book.characters.mapNotNullTo(taken) { it.voice }
        val given = HashMap<String, Voice>()
        for (c in book.characters.filter { it.voice == null }.sortedByDescending { lines[it.id] ?: 0 }) {
            val v = choose(c, taken); given[c.id] = v; taken += v
        }
        return book.copy(narrator = narrator, characters = book.characters.map { c -> given[c.id]?.let { c.copy(voice = it) } ?: c })
    }

    fun choose(c: Character, taken: List<Voice>): Voice {
        // Un enfant, garçon ou fille, a une voix de femme rendue plus aiguë.
        val female = c.gender == Gender.F || c.age == Age.CHILD || c.gender == Gender.UNKNOWN && c.id.hashCode() % 2 == 0
        val target = if (female) when (c.age) { Age.CHILD -> 208; Age.YOUNG -> 200; Age.ADULT -> 185; Age.OLD -> 166 }
            else when (c.age) { Age.CHILD -> 208; Age.YOUNG -> 125; Age.ADULT -> 105; Age.OLD -> 88 }
        val pitch = when (c.age) { Age.CHILD -> 1.14f; Age.YOUNG -> 1.03f; Age.ADULT -> 1f; Age.OLD -> 0.95f }
        val speed = when (c.age) { Age.CHILD -> 1.05f; Age.YOUNG -> 1.03f; Age.ADULT -> 1f; Age.OLD -> 0.9f }
        val unit = if (female) 40f else 30f
        fun cost(v: VoiceInfo): Float {
            var s = abs(v.f0 - target) / unit
            for (t in taken) {
                val o = info(t)
                s += when {
                    o.id == v.id -> 5f
                    // Un mélange ressemble un peu aux voix dont il est fait.
                    else -> 0.35f * o.parts.count { it in v.parts } / maxOf(1, minOf(o.parts.size, v.parts.size))
                }
            }
            return s + if (v.parts.size > 1) 0.1f else 0f
        }
        val v = VOICES.filter { (it.gender == Gender.F) == female }.minBy { cost(it) }
        // Plus de personnages que de voix : la même, décalée.
        val again = taken.count { it.id == v.id }
        val shift = if (again == 0) 1f else 1f + (if (again % 2 == 1) 0.07f else -0.07f) * ((again + 1) / 2)
        return Voice(v.id, pitch * shift, speed)
    }
}
