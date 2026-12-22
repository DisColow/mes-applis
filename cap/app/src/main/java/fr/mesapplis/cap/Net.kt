package fr.mesapplis.cap

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

object Net {
    class HttpError(val code: Int, val body: String) : IOException("HTTP $code")

    fun get(url: String) = call(url, null, null)
    fun post(url: String, body: String, type: String) = call(url, body, type)

    private fun call(url: String, body: String?, type: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000; c.readTimeout = 40_000
            c.setRequestProperty("User-Agent", "Cap/1.0 (application Android de navigation)")
            c.setRequestProperty("Accept-Encoding", "gzip")
            if (body != null) {
                c.requestMethod = "POST"; c.doOutput = true
                c.setRequestProperty("Content-Type", type)
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val raw = if (code < 400) c.inputStream else c.errorStream
            val text = raw?.let { if (c.contentEncoding == "gzip") GZIPInputStream(it) else it }
                ?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            if (code >= 400) throw HttpError(code, text)
            return text
        } finally { c.disconnect() }
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}

/**
 * Overpass : l'accès aux données brutes d'OpenStreetMap. Les serveurs sont tenus par des bénévoles et
 * tombent parfois ; on essaie donc le suivant, en laissant de côté pendant 5 minutes celui qui échoue.
 */
class Overpass(private val servers: List<String> = SERVERS, private val http: (String, String) -> String = { u, q ->
    Net.post(u, "data=" + Net.enc(q), "application/x-www-form-urlencoded")
}) {
    private val badUntil = ConcurrentHashMap<String, Long>()

    fun query(q: String): String {
        val now = System.currentTimeMillis()
        val (ok, bad) = servers.partition { (badUntil[it] ?: 0) < now }
        var last: Exception = IOException("Aucun serveur Overpass ne répond")
        for (s in ok.ifEmpty { bad }) {
            try {
                val r = http(s, q)
                check(r)
                badUntil.remove(s)
                return r
            } catch (e: Exception) {
                last = e
                badUntil[s] = System.currentTimeMillis() + if (e is Net.HttpError && e.code == 429) 30_000 else 300_000
            }
        }
        throw last
    }

    companion object {
        val SERVERS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
        )

        /** Un serveur en panne peut répondre « 200 » avec une page d'erreur, ou un résultat tronqué. */
        fun check(r: String) {
            if (!r.trimStart().startsWith("{")) throw IOException("Réponse d'erreur du serveur Overpass")
            if (Regex("\"remark\"\\s*:\\s*\"[^\"]*(error|timed out)").containsMatchIn(r.takeLast(600)))
                throw IOException("Réponse incomplète du serveur Overpass")
        }

        private fun bbox(t: Tile) = "[bbox:%.6f,%.6f,%.6f,%.6f]".format(java.util.Locale.US, t.south, t.west, t.north, t.east)

        fun roads(t: Tile) = "[out:json][timeout:30]${bbox(t)};" +
            "way[highway~\"^(${ROADS.joinToString("|")})$\"];out body;node(w);out body;" +
            "(node[~\"^(traffic_sign|hazard|traffic_calming|enforcement)$\"~\".\"];node[highway=speed_camera];);out body;"

        fun pois(t: Tile) = "[out:json][timeout:30]${bbox(t)};(" +
            "nwr[~\"^(amenity|shop|tourism|leisure|historic|office|healthcare|craft|emergency|aeroway)$\"~\".\"];" +
            "nwr[natural~\"^(peak|spring|cave_entrance|beach|waterfall)$\"];" +
            "nwr[railway~\"^(station|halt|tram_stop|subway_entrance)$\"];node[highway~\"^(bus_stop|rest_area|services)$\"];" +
            "nwr[man_made~\"^(lighthouse|water_tap|observatory|windmill)$\"];);out center tags;"
    }
}

/** Tuiles gardées sur le téléphone : on ne redemande rien qui ait moins d'un mois, et ça marche hors connexion. */
class TileStore(private val dir: File, private val overpass: Overpass) {
    init { dir.mkdirs() }
    private fun file(kind: String, t: Tile) = File(dir, "$kind-${t.z}-${t.x}-${t.y}.json.gz")

    private fun read(f: File): String? = try {
        if (f.exists()) GZIPInputStream(f.inputStream()).use { it.readBytes().toString(Charsets.UTF_8) } else null
    } catch (e: IOException) { f.delete(); null }

    /** Bloquant. Lève une exception si la tuile n'est ni en cache ni téléchargeable. */
    fun load(kind: String, t: Tile): String {
        val f = file(kind, t)
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < MAX_AGE
        if (fresh) read(f)?.let { return it }
        return try {
            val r = overpass.query(if (kind == "routes") Overpass.roads(t) else Overpass.pois(t))
            val tmp = File(dir, f.name + ".${Thread.currentThread().id}.tmp")
            val b = ByteArrayOutputStream()
            GZIPOutputStream(b).use { it.write(r.toByteArray()) }
            tmp.writeBytes(b.toByteArray()); tmp.renameTo(f)
            r
        } catch (e: Exception) { read(f) ?: throw e }
    }

    fun size(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0
    fun clear() { dir.listFiles()?.forEach { it.delete() } }

    /** Au-delà de 150 Mo, on retire les plus anciennes. */
    fun trim(max: Long = 150_000_000) {
        var total = size()
        dir.listFiles()?.sortedBy { it.lastModified() }?.forEach { if (total > max) { total -= it.length(); it.delete() } }
    }

    companion object { const val MAX_AGE = 30L * 86_400_000 }
}
