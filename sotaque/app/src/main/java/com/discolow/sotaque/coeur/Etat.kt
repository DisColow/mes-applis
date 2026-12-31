package com.discolow.sotaque.coeur

import org.json.JSONArray
import org.json.JSONObject

/** Les deux sens d'une phrase, révisés séparément : comprendre ce qu'on entend, puis savoir le dire. */
enum class Sens(val code: String) { COMPRENDRE("c"), DIRE("d") }

data class Carte(val phrase: String, val sens: Sens) {
    val cle get() = "$phrase/${sens.code}"
    companion object {
        fun lire(cle: String) = Carte(cle.substringBeforeLast("/"), if (cle.endsWith("/d")) Sens.DIRE else Sens.COMPRENDRE)
    }
}

enum class Raison(val libelle: String, val rappel: String) {
    PROCHES("Parler avec des proches", "tes proches"),
    VOYAGE("Voyager au Portugal", "ton voyage"),
    VIVRE("Y vivre", "ta vie au Portugal"),
    TRAVAIL("Le travail", "ton travail"),
    PLAISIR("Le plaisir", "le plaisir d'apprendre"),
}

data class Reglages(
    val accueilli: Boolean = false,
    val prenom: String = "",
    val raison: Raison = Raison.VOYAGE,
    val minutes: Int = 10,
    val moment: String = "le café du matin",
    val rappel: Boolean = false,
    val heure: Int = 8 * 60 + 30,
    val voixCoupees: Set<String> = emptySet(),
    val lent: Boolean = false,
    val ecrire: Boolean = true,
)

/** Ce qui a été fait un jour donné. [etapes] : étapes de la séance terminées. */
data class Jour(val secondes: Int = 0, val revues: Int = 0, val reussies: Int = 0, val nouvelles: Int = 0, val etapes: Set<Etape> = emptySet())

/** Réussite par famille de sons. */
data class Oreille(val essais: Int = 0, val justes: Int = 0)

data class Etat(
    val cartes: Map<String, Souvenir> = emptyMap(),
    val jours: Map<Long, Jour> = emptyMap(),
    val oreille: Map<String, Oreille> = emptyMap(),
    val dialogues: Map<Int, Long> = emptyMap(),
    val lus: Set<String> = emptySet(),
    val reglages: Reglages = Reglages(),
) {
    fun jour(j: Long) = jours[j] ?: Jour()
    fun connait(p: Phrase) = Carte(p.id, Sens.COMPRENDRE).cle in cartes
    fun installees() = cartes.count { it.value.solidite >= Memoire.INSTALLE }
    fun phrasesVues() = cartes.keys.count { it.endsWith("/c") }
    fun secondes() = jours.values.sumOf { it.secondes }
    fun joursActifs(depuis: Long, jusque: Long) = (depuis..jusque).count { jours[it].let { j -> j != null && j.etapes.isNotEmpty() } }

    /** Réussite aux révisions sur les 30 derniers jours, ou null s'il y en a trop peu pour en parler. */
    fun retention(aujourdhui: Long): Float? {
        val r = jours.filterKeys { it > aujourdhui - 30 }.values
        val n = r.sumOf { it.revues }
        return if (n < 20) null else r.sumOf { it.reussies }.toFloat() / n
    }

    fun changerJour(j: Long, f: (Jour) -> Jour) = copy(jours = jours + (j to f(jour(j))))

    fun noter(carte: Carte, note: Note, j: Long): Etat {
        val avant = cartes[carte.cle]
        val e = copy(cartes = cartes + (carte.cle to Memoire.noter(avant, note, j)))
        // Seule la première réponse du jour mesure la mémoire ; les reprises de la même séance la gonfleraient.
        if (avant == null || avant.vu >= j) return e
        return e.changerJour(j) { it.copy(revues = it.revues + 1, reussies = it.reussies + if (note == Note.RATE) 0 else 1) }
    }

    fun ecrire(): String = JSONObject().apply {
        put("version", 1)
        put("cartes", JSONObject().apply {
            cartes.forEach { (k, s) -> put(k, JSONArray(listOf<Any>(s.solidite, s.difficulte, s.vu, s.du, s.fois, s.oublis))) }
        })
        put("jours", JSONObject().apply {
            jours.forEach { (k, d) -> put(k.toString(), JSONArray(listOf<Any>(d.secondes, d.revues, d.reussies, d.nouvelles, d.etapes.joinToString(",") { it.name }))) }
        })
        put("oreille", JSONObject().apply { oreille.forEach { (k, o) -> put(k, JSONArray(listOf(o.essais, o.justes))) } })
        put("dialogues", JSONObject().apply { dialogues.forEach { (k, v) -> put(k.toString(), v) } })
        put("lus", JSONArray(lus.toList()))
        put("reglages", with(reglages) {
            JSONObject().put("accueilli", accueilli).put("prenom", prenom).put("raison", raison.name).put("minutes", minutes)
                .put("moment", moment).put("rappel", rappel).put("heure", heure).put("voixCoupees", JSONArray(voixCoupees.toList()))
                .put("lent", lent).put("ecrire", ecrire)
        })
    }.toString()

    companion object {
        private fun <T> JSONObject?.lire(f: JSONObject.(String) -> T): Map<String, T> =
            if (this == null) emptyMap() else keys().asSequence().toList().associateWith { f(it) }
        private fun JSONArray?.textes() = if (this == null) emptySet() else (0 until length()).map { getString(it) }.toSet()

        fun lire(texte: String): Etat {
            val o = JSONObject(texte)
            val base = Reglages()
            return Etat(
                o.optJSONObject("cartes").lire { k ->
                    getJSONArray(k).let { Souvenir(it.getDouble(0), it.getDouble(1), it.getLong(2), it.getLong(3), it.getInt(4), it.getInt(5)) }
                },
                o.optJSONObject("jours").lire { k ->
                    getJSONArray(k).let { a ->
                        Jour(a.getInt(0), a.getInt(1), a.getInt(2), a.getInt(3),
                            a.getString(4).split(",").mapNotNull { n -> Etape.entries.find { it.name == n } }.toSet())
                    }
                }.mapKeys { it.key.toLong() },
                o.optJSONObject("oreille").lire { k -> getJSONArray(k).let { Oreille(it.getInt(0), it.getInt(1)) } },
                o.optJSONObject("dialogues").lire { getLong(it) }.mapKeys { it.key.toInt() },
                o.optJSONArray("lus").textes(),
                o.optJSONObject("reglages")?.run {
                    Reglages(
                        optBoolean("accueilli"), optString("prenom"), Raison.entries.find { it.name == optString("raison") } ?: base.raison,
                        optInt("minutes", base.minutes), optString("moment", base.moment), optBoolean("rappel"), optInt("heure", base.heure),
                        optJSONArray("voixCoupees").textes(), optBoolean("lent"), optBoolean("ecrire", true),
                    )
                } ?: base,
            )
        }
    }
}
