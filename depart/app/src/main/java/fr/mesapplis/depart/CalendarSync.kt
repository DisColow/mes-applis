package fr.mesapplis.depart

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import java.util.TimeZone

data class WritableCalendar(val id: Long, val name: String, val account: String)

/**
 * Créneaux dans l'agenda du téléphone (synchronisé avec Google Agenda) : préparation,
 * marche jusqu'à la voiture et route, pour que le temps de trajet soit bloqué.
 */
object CalendarSync {
    const val PREFIX = "🚗 "

    fun canWrite(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
            ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun calendars(ctx: Context): List<WritableCalendar> {
        if (!canWrite(ctx)) return emptyList()
        val out = ArrayList<WritableCalendar>()
        runCatching {
            ctx.contentResolver.query(Calendars.CONTENT_URI,
                arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.CALENDAR_ACCESS_LEVEL),
                "${Calendars.VISIBLE} = 1", null, null)?.use { c ->
                while (c.moveToNext()) {
                    if (c.getInt(3) < Calendars.CAL_ACCESS_CONTRIBUTOR) continue
                    out += WritableCalendar(c.getLong(0), c.getString(1) ?: "?", c.getString(2) ?: "")
                }
            }
        }
        return out
    }

    /** Remplace les créneaux du trajet ; renvoie les identifiants des nouveaux événements. */
    fun sync(ctx: Context, trip: Trip, calendarId: Long, vehicle: Vehicle): List<Long> {
        remove(ctx, trip)
        val p = trip.plan ?: return emptyList()
        if (calendarId < 0 || !canWrite(ctx)) return emptyList()
        val dest = trip.dest.name.substringBefore(",")
        val details = buildString {
            append("Départ de la maison préparé par l'appli Départ.\n")
            append("Route : ${Planner.distance(p.distanceM)}, ${Planner.duration(p.driveS)}")
            if (p.trafficDelayS >= 60) append(" (dont ${Planner.duration(p.trafficDelayS)} de bouchons)")
            append(".\n")
            if (p.tollCost > 0) append("Péages : ${Planner.money(p.tollCost)}${if (p.tollExact) "" else " (estimation)"}.\n")
            append("${vehicle.energy.label} : ${Planner.qty(p.energyQty, vehicle.energy.unit)}, ${Planner.money(p.energyCost)}.\n")
            p.arrivalChargePct?.let { append("Batterie à l'arrivée : ${it.toInt()} %.\n") }
        }
        val slots = listOfNotNull(
            Triple("${PREFIX}Se préparer — $dest", p.prepStart, p.walkStart).takeIf { trip.prepMin > 0 },
            Triple("${PREFIX}Marcher jusqu'à la voiture", p.walkStart, p.driveStart).takeIf { trip.walkMin > 0 },
            Triple("${PREFIX}Route vers $dest", p.driveStart, p.arrival),
        )
        return slots.mapNotNull { (title, begin, end) ->
            val v = ContentValues().apply {
                put(Events.CALENDAR_ID, calendarId)
                put(Events.TITLE, title)
                put(Events.DTSTART, begin)
                put(Events.DTEND, end.coerceAtLeast(begin + 60_000))
                put(Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                put(Events.EVENT_LOCATION, trip.dest.name)
                put(Events.DESCRIPTION, details)
                put(Events.AVAILABILITY, Events.AVAILABILITY_BUSY)
                put(Events.HAS_ALARM, 0)
            }
            runCatching { ctx.contentResolver.insert(Events.CONTENT_URI, v)?.let { ContentUris.parseId(it) } }.getOrNull()
        }
    }

    fun remove(ctx: Context, trip: Trip) {
        if (!canWrite(ctx)) return
        for (id in trip.calendarIds) runCatching {
            ctx.contentResolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, id), null, null)
        }
    }
}
