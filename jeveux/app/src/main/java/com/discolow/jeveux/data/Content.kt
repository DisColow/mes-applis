package com.discolow.jeveux.data

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Les cinq familles de défis. */
@Serializable
enum class Category(val label: String, val short: String) {
    @SerialName("premiere_fois") PREMIERE_FOIS("Première fois", "Nouveau"),
    @SerialName("envie_spontanee") ENVIE_SPONTANEE("Envie spontanée", "Envie"),
    @SerialName("droit_imparfait") DROIT_IMPARFAIT("Droit d'être imparfait", "Imparfait"),
    @SerialName("oser_autres") OSER_AUTRES("Oser vers les autres", "Oser"),
    @SerialName("plaisir") PLAISIR("Plaisir", "Plaisir"),
}

/** Un défi : un acte concret, du niveau 1 (minuscule) au niveau 5 (ça fait peur), en version douce et coach. */
@Serializable
data class Challenge(
    val id: String,
    val niveau: Int,
    val categorie: Category,
    val doux: String,
    val coach: String,
) {
    fun text(tone: Tone) = tone.pick(doux, coach)
}

/** Une idée de première fois : nouveau lieu, nouvelle activité, nouveau plat, nouveau trajet. */
@Serializable
data class FirstIdea(val type: String, val texte: String)

@Serializable
private data class ChallengeFile(val defis: List<Challenge>)

@Serializable
private data class FirstFile(val types: List<FirstKind>, val idees: List<FirstIdea>)

@Serializable
data class FirstKind(val id: String, val label: String)

@Serializable
private data class RightsFile(val droits: List<String>)

val ContentJson = Json { ignoreUnknownKeys = true }

/** Les contenus fournis avec l'appli (dossier assets), lus une fois. */
class Content(
    val challenges: List<Challenge>,
    val firstKinds: List<FirstKind>,
    val firstIdeas: List<FirstIdea>,
    val rights: List<String>,
) {
    private val byId = challenges.associateBy { it.id }
    fun challenge(id: String?) = id?.let { byId[it] }

    companion object {
        fun parseChallenges(json: String): List<Challenge> = ContentJson.decodeFromString<ChallengeFile>(json).defis

        fun load(context: Context): Content {
            fun read(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
            val firsts = ContentJson.decodeFromString<FirstFile>(read("premieres_fois.json"))
            return Content(
                challenges = parseChallenges(read("defis.json")),
                firstKinds = firsts.types,
                firstIdeas = firsts.idees,
                rights = ContentJson.decodeFromString<RightsFile>(read("droits.json")).droits,
            )
        }
    }
}
