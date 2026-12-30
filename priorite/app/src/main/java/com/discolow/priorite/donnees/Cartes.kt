package com.discolow.priorite.donnees

import com.discolow.priorite.coeur.Morceau
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot

/** Un carré de carte de 0,02° de côté (environ 2,2 km sur 1,5 km en France). */
data class Carre(val i: Int, val j: Int) {
    val lat get() = i * COTE
    val lon get() = j * COTE

    fun distance(la: Double, lo: Double): Double {
        val k = cos(Math.toRadians(la))
        return hypot((lat + COTE / 2 - la) * 111.2, (lon + COTE / 2 - lo) * 111.2 * k)
    }

    companion object {
        const val COTE = 0.02
        fun de(lat: Double, lon: Double) = Carre(floor(lat / COTE).toInt(), floor(lon / COTE).toInt())

        /** Le carré de cette position et ses huit voisins, du plus proche au plus lointain. */
        fun autour(lat: Double, lon: Double, rayon: Int = 1): List<Carre> {
            val c = de(lat, lon)
            return (-rayon..rayon).flatMap { a -> (-rayon..rayon).map { b -> Carre(c.i + a, c.j + b) } }
                .sortedBy { it.distance(lat, lon) }
        }
    }
}

/** Télécharge les rues depuis OpenStreetMap et les garde dans le téléphone. */
class Cartes(
    private val dossier: File,
    private val serveurs: List<String> = SERVEURS,
) {
    private val verrou = Mutex()
    private var serveur = 0

    private fun fichier(c: Carre) = File(dossier, "${c.i}_${c.j}.json.gz")

    fun present(c: Carre) = fichier(c).exists()
    fun taille(): Long = dossier.listFiles().orEmpty().sumOf { it.length() }
    fun nombre(): Int = dossier.listFiles().orEmpty().count { it.name.endsWith(".gz") }
    fun effacer() = dossier.listFiles().orEmpty().forEach { it.delete() }

    /** La carte gardée dans le téléphone, ou null si elle manque ou est abîmée. */
    fun lire(c: Carre): Morceau? {
        val f = fichier(c)
        if (!f.exists()) return null
        return try {
            f.inputStream().use { LecteurOsm.lire(GZIPInputStream(it).reader()) }
        } catch (_: IOException) {
            f.delete()
            null
        }
    }

    fun perimee(c: Carre) = System.currentTimeMillis() - fichier(c).lastModified() > 90L * 24 * 3600 * 1000

    /** Un seul téléchargement à la fois : les serveurs sont gratuits et partagés par tout le monde. */
    suspend fun telecharger(c: Carre): Morceau = verrou.withLock {
        withContext(Dispatchers.IO) {
            // Un téléchargement interrompu a pu se terminer entre-temps.
            if (present(c) && !perimee(c)) lire(c)?.let { return@withContext it }
            var erreur: IOException? = null
            repeat(serveurs.size) {
                currentCoroutineContext().ensureActive()
                try {
                    return@withContext essayer(serveurs[serveur], c)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    erreur = e
                    serveur = (serveur + 1) % serveurs.size
                }
            }
            throw erreur ?: IOException("Aucun serveur")
        }
    }

    private fun essayer(adresse: String, c: Carre): Morceau {
        dossier.mkdirs()
        val brouillon = File(dossier, "${c.i}_${c.j}.tmp")
        val connexion = URL(adresse).openConnection() as HttpURLConnection
        try {
            connexion.connectTimeout = 8_000
            connexion.readTimeout = 30_000
            connexion.requestMethod = "POST"
            connexion.doOutput = true
            connexion.setRequestProperty("User-Agent", "Priorite-Android/1.0")
            connexion.outputStream.use { it.write("data=${URLEncoder.encode(requete(c), "UTF-8")}".toByteArray()) }
            if (connexion.responseCode != 200) throw IOException("Le serveur répond ${connexion.responseCode}")
            GZIPOutputStream(brouillon.outputStream()).use { sortie -> connexion.inputStream.use { it.copyTo(sortie) } }
            // On relit avant de garder : une réponse tronquée ferait croire qu'il n'y a pas de carrefour.
            val morceau = brouillon.inputStream().use { LecteurOsm.lire(GZIPInputStream(it).reader()) }
            if (!brouillon.renameTo(fichier(c))) throw IOException("Écriture impossible")
            return morceau
        } finally {
            connexion.disconnect()
            brouillon.delete()
        }
    }

    companion object {
        val SERVEURS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
        )

        fun requete(c: Carre): String {
            val zone = String.format(
                Locale.ROOT, "%.4f,%.4f,%.4f,%.4f", c.lat, c.lon, c.lat + Carre.COTE, c.lon + Carre.COTE,
            )
            val base = "motorway|trunk|primary|secondary|tertiary"
            return "[out:json][timeout:25][bbox:$zone];" +
                "way[highway~\"^(($base)(_link)?|unclassified|residential|living_street|service|road|busway)$\"]" +
                "[area!=yes];out body qt;>;out body qt;"
        }
    }
}
