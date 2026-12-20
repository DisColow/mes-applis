package fr.mesapplis.depart

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Un événement de l'agenda qui a un lieu : on peut planifier le trajet pour y aller. */
data class AgendaEvent(val id: Long, val title: String, val begin: Long, val location: String)

object Places {

    var testGeocoder: ((String) -> List<Place>)? = null
    var testLocation: LatLng? = null

    fun hasLocation(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Recherche d'adresse : géocodeur du téléphone, puis Photon (OpenStreetMap) en secours. */
    fun search(ctx: Context, text: String): List<Place> {
        testGeocoder?.let { return it(text) }
        val out = ArrayList<Place>()
        if (Geocoder.isPresent()) runCatching {
            @Suppress("DEPRECATION")
            Geocoder(ctx, Locale.FRANCE).getFromLocationName(text, 5)?.forEach { a ->
                val name = (0..a.maxAddressLineIndex).joinToString(", ") { a.getAddressLine(it) }.ifBlank { text }
                out += Place(name, a.latitude, a.longitude)
            }
        }
        if (out.isEmpty()) runCatching { out += photon(text) }
        return out
    }

    private fun photon(text: String): List<Place> {
        val c = URL("https://photon.komoot.io/api/?limit=5&lang=fr&q=" + URLEncoder.encode(text, "UTF-8"))
            .openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "Depart/1.0 (appli Android)")
        try {
            val feats = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optJSONArray("features") ?: return emptyList()
            return (0 until feats.length()).map { i ->
                val f = feats.getJSONObject(i)
                val co = f.getJSONObject("geometry").getJSONArray("coordinates")
                val p = f.getJSONObject("properties")
                val name = listOf(p.optString("name"),
                    listOf(p.optString("housenumber"), p.optString("street")).filter { it.isNotBlank() }.joinToString(" "),
                    listOf(p.optString("postcode"), p.optString("city")).filter { it.isNotBlank() }.joinToString(" "))
                    .filter { it.isNotBlank() }.distinct().joinToString(", ")
                Place(name.ifBlank { text }, co.getDouble(1), co.getDouble(0))
            }
        } finally {
            c.disconnect()
        }
    }

    /** Nom de l'adresse d'un point (pour « Ma position », la voiture garée…). */
    fun nameOf(ctx: Context, p: LatLng): String? = runCatching {
        @Suppress("DEPRECATION")
        Geocoder(ctx, Locale.FRANCE).getFromLocation(p.lat, p.lng, 1)?.firstOrNull()?.getAddressLine(0)
    }.getOrNull()

    /** Position actuelle (attend au plus [timeoutS] secondes). À appeler hors du fil principal. */
    @SuppressLint("MissingPermission")
    fun current(ctx: Context, timeoutS: Long = 12): LatLng? {
        testLocation?.let { return it }
        if (!hasLocation(ctx)) return null
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
        val providers = lm.getProviders(true)
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 2 * 60_000) return LatLng(last.latitude, last.longitude)
        val provider = when {
            LocationManager.GPS_PROVIDER in providers -> LocationManager.GPS_PROVIDER
            LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
            else -> providers.firstOrNull()
        } ?: return last?.let { LatLng(it.latitude, it.longitude) }
        var found: Location? = null
        val latch = CountDownLatch(1)
        if (Build.VERSION.SDK_INT >= 30) {
            lm.getCurrentLocation(provider, CancellationSignal(), ctx.mainExecutor) { found = it; latch.countDown() }
        } else {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(provider, { found = it; latch.countDown() }, Looper.getMainLooper())
        }
        latch.await(timeoutS, TimeUnit.SECONDS)
        val l = found ?: last ?: return null
        return LatLng(l.latitude, l.longitude)
    }

    fun hasCalendar(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Prochains événements de l'agenda qui ont un lieu (7 jours). */
    fun upcomingEvents(ctx: Context, now: Long = System.currentTimeMillis()): List<AgendaEvent> {
        if (!hasCalendar(ctx)) return emptyList()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, now)
            android.content.ContentUris.appendId(it, now + 7 * 86_400_000L)
        }.build()
        val out = ArrayList<AgendaEvent>()
        runCatching {
            ctx.contentResolver.query(uri, arrayOf(
                CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN, CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.ORGANIZER,
            ), null, null, CalendarContract.Instances.BEGIN)?.use { c ->
                while (c.moveToNext()) {
                    val loc = c.getString(3)?.trim().orEmpty()
                    if (loc.isBlank() || c.getInt(4) == 1) continue
                    val title = c.getString(1).orEmpty()
                    if (title.startsWith(CalendarSync.PREFIX)) continue // nos propres créneaux
                    out += AgendaEvent(c.getLong(0), title.ifBlank { "(Sans titre)" }, c.getLong(2), loc)
                }
            }
        }
        return out
    }

    fun main(block: () -> Unit) = Handler(Looper.getMainLooper()).post(block)
}
