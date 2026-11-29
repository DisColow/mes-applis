package fr.mesapplis.cadran

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import java.time.LocalDate

data class CalendarInfo(val id: Long, val name: String, val account: String, val color: Int)

/**
 * Lecture de l'agenda du téléphone, qui est synchronisé avec Google Agenda par Android :
 * aucune connexion internet ni compte à configurer dans l'appli.
 */
object CalendarSource {

    fun hasPermission(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Agendas affichés dans l'appli Agenda du téléphone. */
    fun calendars(ctx: Context): List<CalendarInfo> {
        if (!hasPermission(ctx)) return emptyList()
        val out = mutableListOf<CalendarInfo>()
        ctx.contentResolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME, Calendars.CALENDAR_COLOR),
            "${Calendars.VISIBLE} = 1", null, "${Calendars.ACCOUNT_NAME}, ${Calendars.CALENDAR_DISPLAY_NAME}",
        )?.use { c ->
            while (c.moveToNext()) {
                out += CalendarInfo(c.getLong(0), c.getString(1) ?: "?", c.getString(2) ?: "", c.getInt(3))
            }
        }
        return out
    }

    /**
     * Événements qui touchent le jour [day] (dans le fuseau du téléphone), dans les agendas
     * [calendarIds] (null = tous les agendas visibles). Les événements refusés et annulés
     * sont écartés.
     */
    fun eventsOf(ctx: Context, day: LocalDate, calendarIds: Set<Long>?): List<Event> {
        if (!hasPermission(ctx)) return emptyList()
        val names = calendars(ctx).associate { it.id to it.name }
        val jd = DayLogic.julianDay(day)
        val uri = Instances.CONTENT_BY_DAY_URI.buildUpon().also {
            ContentUris.appendId(it, jd.toLong())
            ContentUris.appendId(it, jd.toLong())
        }.build()
        val out = mutableListOf<Event>()
        ctx.contentResolver.query(
            uri,
            arrayOf(Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY,
                Instances.DISPLAY_COLOR, Instances.EVENT_LOCATION, Instances.CALENDAR_ID,
                Instances.SELF_ATTENDEE_STATUS, Instances.STATUS, Instances.VISIBLE),
            null, null, "${Instances.BEGIN}, ${Instances.END}",
        )?.use { c ->
            while (c.moveToNext()) {
                val cal = c.getLong(7)
                if (calendarIds != null && cal !in calendarIds) continue
                if (c.getInt(10) == 0) continue
                if (c.getInt(8) == Attendees.ATTENDEE_STATUS_DECLINED) continue
                if (!c.isNull(9) && c.getInt(9) == Events.STATUS_CANCELED) continue
                out += Event(
                    id = c.getLong(0),
                    title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(Sans titre)",
                    begin = c.getLong(2),
                    end = c.getLong(3),
                    color = c.getInt(5),
                    allDay = c.getInt(4) == 1,
                    location = c.getString(6)?.trim() ?: "",
                    calendar = names[cal] ?: "",
                )
            }
        }
        return out
    }
}
