package com.discolow.priorite.donnees

import android.content.Context
import com.discolow.priorite.coeur.Niveau
import com.discolow.priorite.coeur.Options
import com.discolow.priorite.coeur.Verdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException

enum class Sensibilite(val mini: Niveau) {
    ESSENTIEL(Niveau.PROBABLE), EQUILIBRE(Niveau.POSSIBLE), TOUT(Niveau.PEU_PROBABLE)
}

enum class Son { VOIX, CARILLON, MUET }

data class Reglages(
    val sensibilite: Sensibilite = Sensibilite.EQUILIBRE,
    val son: Son = Son.VOIX,
    val vibreur: Boolean = true,
    val velos: Boolean = true,
    val avance: Int = 6,
    val bulle: Boolean = true,
    val accueilli: Boolean = false,
)

/** Un carrefour signalé pendant un trajet. [avis] : null = pas répondu, sinon « c'était bien une priorité à droite ». */
data class Passage(
    val cle: String,
    val rue: String,
    val rueDroite: String,
    val velo: Boolean,
    val niveau: Niveau,
    val heure: Long,
    val avis: Boolean? = null,
)

data class Trajet(val debut: Long, val fin: Long, val metres: Int, val passages: List<Passage>)

/** Réglages, dernier trajet et corrections : tout reste dans le téléphone. */
class Memoire(contexte: Context) {
    private val prefs = contexte.getSharedPreferences("reglages", Context.MODE_PRIVATE)
    private val fichier = File(contexte.filesDir, "trajet.json")

    private val _reglages = MutableStateFlow(
        Reglages(
            sensibilite = choix("sensibilite", Sensibilite.EQUILIBRE),
            son = choix("son", Son.VOIX),
            vibreur = prefs.getBoolean("vibreur", true),
            velos = prefs.getBoolean("velos", true),
            avance = prefs.getInt("avance", 6),
            bulle = prefs.getBoolean("bulle", true),
            accueilli = prefs.getBoolean("accueilli", false),
        ),
    )
    val reglages: StateFlow<Reglages> = _reglages

    private val _fausses = MutableStateFlow(prefs.getStringSet("fausses", null).orEmpty().toSet())
    val fausses: StateFlow<Set<String>> = _fausses

    private val _trajet = MutableStateFlow(relire())
    val trajet: StateFlow<Trajet?> = _trajet

    private inline fun <reified T : Enum<T>> choix(nom: String, defaut: T): T =
        enumValues<T>().firstOrNull { it.name == prefs.getString(nom, null) } ?: defaut

    fun regler(changer: (Reglages) -> Reglages) {
        _reglages.update(changer)
        val r = _reglages.value
        prefs.edit().putString("sensibilite", r.sensibilite.name).putString("son", r.son.name)
            .putBoolean("vibreur", r.vibreur).putBoolean("velos", r.velos).putInt("avance", r.avance)
            .putBoolean("bulle", r.bulle).putBoolean("accueilli", r.accueilli).apply()
    }

    fun options() = _reglages.value.let {
        Options(it.sensibilite.mini, it.velos, it.avance.toDouble(), _fausses.value)
    }

    fun commencer() = garder(Trajet(System.currentTimeMillis(), System.currentTimeMillis(), 0, emptyList()))

    fun noter(v: Verdict) = _trajet.value?.let {
        val p = Passage(v.cle, v.rue, v.rueDroite, v.velo, v.niveau, System.currentTimeMillis())
        garder(it.copy(passages = (it.passages + p).takeLast(300)))
    }

    fun terminer(metres: Int) = _trajet.value?.let { garder(it.copy(fin = System.currentTimeMillis(), metres = metres)) }

    /** « Non » fait taire ce carrefour ; retoucher la même réponse l'annule. */
    fun juger(cle: String, avis: Boolean?) {
        _fausses.update { if (avis == false) it + cle else it - cle }
        prefs.edit().putStringSet("fausses", _fausses.value).apply()
        _trajet.value?.let { t -> garder(t.copy(passages = t.passages.map { if (it.cle == cle) it.copy(avis = avis) else it })) }
    }

    fun oublierCorrections() {
        _fausses.value = emptySet()
        prefs.edit().remove("fausses").apply()
        _trajet.value?.let { t -> garder(t.copy(passages = t.passages.map { it.copy(avis = null) })) }
    }

    @Synchronized
    private fun garder(t: Trajet) {
        _trajet.value = t
        val liste = JSONArray()
        t.passages.forEach {
            liste.put(
                JSONObject().put("cle", it.cle).put("rue", it.rue).put("droite", it.rueDroite).put("velo", it.velo)
                    .put("niveau", it.niveau.name).put("heure", it.heure).putOpt("avis", it.avis),
            )
        }
        val texte = JSONObject().put("debut", t.debut).put("fin", t.fin).put("metres", t.metres).put("passages", liste)
        try {
            val brouillon = File(fichier.path + ".tmp")
            brouillon.writeText(texte.toString())
            brouillon.renameTo(fichier)
        } catch (_: IOException) {
            // Téléphone plein : le trajet reste affiché, il ne sera simplement pas retrouvé plus tard.
        }
    }

    private fun relire(): Trajet? = try {
        val o = JSONObject(fichier.readText())
        val l = o.getJSONArray("passages")
        Trajet(
            o.getLong("debut"), o.getLong("fin"), o.getInt("metres"),
            (0 until l.length()).map { l.getJSONObject(it) }.map {
                Passage(
                    it.getString("cle"), it.getString("rue"), it.getString("droite"), it.getBoolean("velo"),
                    Niveau.valueOf(it.getString("niveau")), it.getLong("heure"),
                    if (it.has("avis")) it.getBoolean("avis") else null,
                )
            },
        )
    } catch (_: IOException) {
        null
    } catch (_: JSONException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
