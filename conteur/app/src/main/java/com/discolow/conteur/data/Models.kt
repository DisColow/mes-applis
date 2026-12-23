package com.discolow.conteur.data

import kotlinx.serialization.Serializable

/**
 * Un bout de paragraphe lu par une seule voix.
 * [who] : identifiant du personnage (null = le narrateur, ou une réplique dont on ignore l'auteur si [dialogue]).
 */
@Serializable
data class Seg(val text: String, val dialogue: Boolean = false, val who: String? = null, val by: Int = UNKNOWN) {
    companion object {
        const val UNKNOWN = 0  // personne ne sait
        const val GUESS = 1    // déduit de l'alternance ou d'un pronom
        const val AI = 2       // proposé par l'IA
        const val WRITTEN = 3  // écrit dans le texte (« dit Marie »)
        const val MANUAL = 4   // choisi à la main
    }
}

/** Un mot mal lu : [raw] tel que l'OCR l'a vu, [word] tel qu'il est affiché, [choices] les mots possibles. */
@Serializable
data class Doubt(val raw: String, val word: String, val choices: List<String> = emptyList(), val solved: Boolean = false, val ai: Boolean = false)

@Serializable
data class Para(
    val segs: List<Seg>,
    val title: Boolean = false,
    /** Suite d'un paragraphe commencé à la page précédente. */
    val cont: Boolean = false,
    val doubts: List<Doubt> = emptyList(),
    /** Texte corrigé à la main : l'IA n'y touche plus. */
    val manual: Boolean = false,
) {
    val text get() = segs.joinToString("") { it.text }
}

@Serializable
data class Page(val id: String, val number: Int? = null, val image: String? = null, val paras: List<Para> = emptyList(),
    /** Texte repris tel quel d'un PDF : rien à relire. */
    val exact: Boolean = false)

@Serializable
enum class Stage { WAITING, READING, LOOKING, CORRECTING, SPEAKERS, DONE, FAILED }

/** Une vidéo filmée ou un PDF importé : une partie du livre. */
@Serializable
data class Session(
    val id: String,
    val created: Long,
    val video: String? = null,
    val videoName: String? = null,
    val stage: Stage = Stage.WAITING,
    val error: String? = null,
    /** true si l'IA locale est passée sur ces pages. */
    val aiDone: Boolean = false,
    /** Pages déjà vues par l'IA : une longue lecture interrompue reprend là. */
    val aiPages: Int = 0,
    /** [video] est un PDF. */
    val pdf: Boolean = false,
    val pages: List<Page> = emptyList(),
)

@Serializable
enum class Gender { F, M, UNKNOWN }

@Serializable
enum class Age(val fr: String) { CHILD("enfant"), YOUNG("jeune"), ADULT("adulte"), OLD("âgé") }

@Serializable
data class Voice(val id: Int, val pitch: Float = 1f, val speed: Float = 1f)

@Serializable
data class Character(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val gender: Gender = Gender.UNKNOWN,
    val age: Age = Age.ADULT,
    val trait: String = "",
    val voice: Voice? = null,
    /** Réglé à la main : l'IA n'y touche plus. */
    val manual: Boolean = false,
)

@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String = "",
    val lang: String = "fr",
    val created: Long = 0,
    val narrator: Voice? = null,
    val sessions: List<Session> = emptyList(),
    val characters: List<Character> = emptyList(),
) {
    val pages get() = sessions.flatMap { it.pages }
    fun character(id: String?) = characters.firstOrNull { it.id == id }

    /** Les numéros de page qui manquent entre deux pages lues, pour savoir quoi refilmer. Celles d'un PDF ne manquent pas : elles sont blanches. */
    fun missing(): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var last: Int? = null; var blind = 0
        for (s in sessions) for ((i, p) in s.pages.withIndex()) {
            val n = p.number
            if (n == null) { blind++; continue }
            val l = last
            if (l != null && !(s.pdf && i > 0) && n - l - 1 > blind && n - l < 200) out += (l + 1 + blind)..(n - 1)
            last = n; blind = 0
        }
        return out
    }
}
