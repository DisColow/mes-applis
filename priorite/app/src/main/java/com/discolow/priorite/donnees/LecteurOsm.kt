package com.discolow.priorite.donnees

import android.util.JsonReader
import android.util.JsonToken
import com.discolow.priorite.coeur.Morceau
import com.discolow.priorite.coeur.Noeud
import com.discolow.priorite.coeur.Signal
import com.discolow.priorite.coeur.Voie
import java.io.IOException
import java.io.Reader

/** Lit une réponse du service Overpass (données OpenStreetMap). */
object LecteurOsm {
    /** @throws IOException si la réponse est incomplète : Overpass répond « 200 OK » même quand il abandonne. */
    fun lire(source: Reader): Morceau {
        val noeuds = ArrayList<Noeud>()
        val voies = ArrayList<Voie>()
        var complet = false
        try {
            JsonReader(source).use { j ->
                j.beginObject()
                while (j.hasNext()) when (j.nextName()) {
                    "elements" -> {
                        j.beginArray()
                        while (j.hasNext()) element(j, noeuds, voies)
                        j.endArray()
                        complet = true
                    }
                    "remark" -> j.nextString().let { if ("error" in it) throw IOException(it) }
                    else -> j.skipValue()
                }
                j.endObject()
            }
        } catch (e: IllegalStateException) {
            throw IOException("Réponse illisible", e)
        }
        if (!complet) throw IOException("Réponse sans carte")
        return Morceau(noeuds, voies)
    }

    private fun element(j: JsonReader, noeuds: MutableList<Noeud>, voies: MutableList<Voie>) {
        var type = ""
        var id = 0L
        var lat = 0.0
        var lon = 0.0
        var points = LongArray(0)
        var tags: Map<String, String> = emptyMap()
        j.beginObject()
        while (j.hasNext()) when (j.nextName()) {
            "type" -> type = j.nextString()
            "id" -> id = j.nextLong()
            "lat" -> lat = j.nextDouble()
            "lon" -> lon = j.nextDouble()
            "nodes" -> {
                val l = ArrayList<Long>()
                j.beginArray()
                while (j.hasNext()) l += j.nextLong()
                j.endArray()
                points = l.toLongArray()
            }
            "tags" -> {
                val m = HashMap<String, String>()
                j.beginObject()
                while (j.hasNext()) {
                    val cle = j.nextName()
                    if (j.peek() == JsonToken.STRING) m[cle] = j.nextString() else j.skipValue()
                }
                j.endObject()
                tags = m
            }
            else -> j.skipValue()
        }
        j.endObject()
        if (type == "node") noeuds += noeud(id, lat, lon, tags)
        if (type == "way") voies += voie(id, points, tags)
    }

    fun noeud(id: Long, lat: Double, lon: Double, t: Map<String, String>): Noeud {
        val genre = t["highway"].orEmpty().split(';')
        val signal = when {
            "traffic_signals" in genre -> Signal.FEU
            "stop" in genre -> Signal.STOP
            "give_way" in genre -> Signal.CEDEZ
            "crossing" in genre && "traffic_signals" in t["crossing"].orEmpty() -> Signal.FEU_PIETON
            else -> Signal.AUCUN
        }
        val sens = when ((if (signal == Signal.FEU) t["traffic_signals:direction"] else null) ?: t["direction"]) {
            "forward" -> 1
            "backward" -> -1
            else -> 0
        }
        return Noeud(id, lat, lon, signal, sens, t["traffic_sign"].orEmpty(), "mini_roundabout" in genre)
    }

    fun voie(id: Long, points: LongArray, t: Map<String, String>): Voie {
        val type = t["highway"].orEmpty()
        val rondPoint = t["junction"] == "roundabout"
        val sens = when (t["oneway"]) {
            "yes", "true", "1" -> 1
            "-1", "reverse" -> -1
            "no" -> 0
            else -> if (rondPoint || t["junction"] == "circular" || type.startsWith("motorway")) 1 else 0
        }
        val velo = sens != 0 && (
            t["oneway:bicycle"] == "no" ||
                t.any { (k, v) -> k.startsWith("cycleway") && !k.endsWith("oneway") && v.startsWith("opposite") }
            )
        val ferme = setOf("no", "private", "customers", "delivery", "forestry", "agricultural", "permit")
        // Le tag le plus précis l'emporte : access=no + motor_vehicle=yes reste ouvert aux voitures.
        val acces = t["motorcar"] ?: t["motor_vehicle"] ?: t["vehicle"] ?: t["access"]
        return Voie(
            id = id,
            noeuds = points,
            rang = when (type.removeSuffix("_link")) {
                "motorway", "trunk" -> 5
                "primary" -> 4
                "secondary" -> 3
                "tertiary" -> 2
                "service" -> 0
                else -> 1
            },
            nom = t["name"] ?: t["ref"].orEmpty(),
            sensUnique = sens,
            veloContresens = velo,
            rondPoint = rondPoint,
            prioritaire = t["priority_road"].let { it != null && it != "no" && it != "end" },
            bretelle = type.endsWith("_link"),
            sansPriorite = acces in ferme || type == "busway" ||
                (type == "service" && t["service"].let { it != null && it != "alley" }),
            vitesse = t["maxspeed"]?.let(::vitesse) ?: 0,
        )
    }

    private fun vitesse(v: String) = v.toIntOrNull() ?: when {
        v.endsWith("zone30") || v.endsWith("zone:30") -> 30
        v.endsWith("urban") -> 50
        v.endsWith("rural") -> 80
        v == "walk" || v.endsWith("living_street") -> 20
        else -> 0
    }
}
