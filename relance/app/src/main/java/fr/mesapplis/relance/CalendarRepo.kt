package fr.mesapplis.relance

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances

data class CalendarInfo(val id: Long, val name: String, val account: String, val writable: Boolean)

/** Lecture de l'agenda du téléphone (synchronisé avec Google Agenda), sans connexion internet. */
object CalendarRepo {

    fun hasPermission(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun canWrite(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /**
     * Ajoute la coche ✅ au titre de l'événement (seulement cette occurrence s'il se répète).
     * Possible seulement si l'agenda est modifiable et que je peux modifier l'événement
     * (j'en suis l'organisateur, ou les invités ont le droit de le modifier).
     * Renvoie vrai si l'événement porte la coche à la fin.
     */
    fun markDone(ctx: Context, q: Question): Boolean {
        if (!canWrite(ctx)) return false
        val eventId = q.key.substringBefore("@").toLongOrNull() ?: return false
        return runCatching {
            ctx.contentResolver.query(
                ContentUris.withAppendedId(Events.CONTENT_URI, eventId),
                arrayOf(Events.TITLE, Events.RRULE, Events.RDATE, Events.CALENDAR_ACCESS_LEVEL,
                    Events.IS_ORGANIZER, Events.GUESTS_CAN_MODIFY),
                null, null, null,
            )?.use { c ->
                if (!c.moveToFirst()) return@use false
                val title = c.getString(0) ?: ""
                if (Logic.isMarkedDone(title)) return@use true
                if (c.getInt(3) < Calendars.CAL_ACCESS_CONTRIBUTOR) return@use false
                val organizer = c.getString(4).let { it == null || it == "1" }
                if (!organizer && c.getInt(5) != 1) return@use false
                val values = android.content.ContentValues().apply { put(Events.TITLE, Logic.markDone(title)) }
                val recurring = !c.getString(1).isNullOrEmpty() || !c.getString(2).isNullOrEmpty()
                if (recurring) {
                    // Exception pour cette seule occurrence : les autres gardent leur titre.
                    values.put(Events.ORIGINAL_INSTANCE_TIME, q.begin)
                    ctx.contentResolver.insert(
                        ContentUris.withAppendedId(Events.CONTENT_EXCEPTION_URI, eventId), values) != null
                } else {
                    ctx.contentResolver.update(
                        ContentUris.withAppendedId(Events.CONTENT_URI, eventId), values, null, null) > 0
                }
            } ?: false
        }.getOrDefault(false)
    }

    fun calendars(ctx: Context): List<CalendarInfo> {
        if (!hasPermission(ctx)) return emptyList()
        val out = mutableListOf<CalendarInfo>()
        ctx.contentResolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME,
                Calendars.CALENDAR_ACCESS_LEVEL),
            "${Calendars.VISIBLE} = 1", null, Calendars.CALENDAR_DISPLAY_NAME,
        )?.use { c ->
            while (c.moveToNext()) {
                out += CalendarInfo(
                    c.getLong(0), c.getString(1) ?: "?", c.getString(2) ?: "",
                    c.getInt(3) >= Calendars.CAL_ACCESS_CONTRIBUTOR,
                )
            }
        }
        return out
    }

    /**
     * Agendas surveillés : le choix de l'utilisateur, sinon ceux qu'il peut modifier
     * (on écarte ainsi les jours fériés, anniversaires et agendas partagés en lecture seule).
     */
    fun watchedIds(ctx: Context, prefs: Prefs): Set<Long> =
        prefs.chosenCalendars?.mapNotNull { it.toLongOrNull() }?.toSet()
            ?: calendars(ctx).filter { it.writable }.map { it.id }.toSet()

    /**
     * L'événement qui m'occupe en ce moment (ou qui commence dans moins de [marginMin] minutes),
     * hors journée entière, refusé, annulé ou marqué « disponible ». null = agenda libre.
     */
    fun busyWith(ctx: Context, now: Long, calendarIds: Set<Long>, marginMin: Int = 5): Question? {
        if (!hasPermission(ctx) || calendarIds.isEmpty()) return null
        val soon = now + marginMin * 60_000L
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now - 24 * 3600_000L)
            ContentUris.appendId(it, soon)
        }.build()
        ctx.contentResolver.query(
            uri,
            arrayOf(Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.END, Instances.CALENDAR_ID,
                Instances.SELF_ATTENDEE_STATUS, Instances.STATUS, Instances.AVAILABILITY),
            "${Instances.BEGIN} < ? AND ${Instances.END} > ? AND ${Instances.ALL_DAY} = 0",
            arrayOf(soon.toString(), now.toString()),
            "${Instances.END} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getLong(4) !in calendarIds) continue
                if (c.getInt(5) == Attendees.ATTENDEE_STATUS_DECLINED) continue
                if (!c.isNull(6) && c.getInt(6) == Events.STATUS_CANCELED) continue
                if (c.getInt(7) == Events.AVAILABILITY_FREE) continue
                return Question("${c.getLong(0)}@${c.getLong(2)}", c.getString(1) ?: "(Sans titre)", "",
                    c.getLong(2), c.getLong(3))
            }
        }
        return null
    }

    /** Un rendez-vous de la journée, pour le point du matin. */
    data class DayEvent(val title: String, val begin: Long, val end: Long, val allDay: Boolean)

    /** Les rendez-vous d'aujourd'hui (agendas surveillés), y compris ceux sur toute la journée. */
    fun todayEvents(ctx: Context, prefs: Prefs, day: java.time.LocalDate = java.time.LocalDate.now()): List<DayEvent> {
        if (!hasPermission(ctx)) return emptyList()
        val ids = watchedIds(ctx, prefs)
        val zone = java.time.ZoneId.systemDefault()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start - 24 * 3600_000L)
            ContentUris.appendId(it, end + 24 * 3600_000L)
        }.build()
        val out = mutableListOf<DayEvent>()
        ctx.contentResolver.query(
            uri,
            arrayOf(Instances.TITLE, Instances.BEGIN, Instances.END, Instances.ALL_DAY, Instances.CALENDAR_ID,
                Instances.SELF_ATTENDEE_STATUS, Instances.STATUS),
            null, null, Instances.BEGIN,
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getLong(4) !in ids) continue
                if (c.getInt(5) == Attendees.ATTENDEE_STATUS_DECLINED) continue
                if (!c.isNull(6) && c.getInt(6) == Events.STATUS_CANCELED) continue
                val allDay = c.getInt(3) == 1
                val b = c.getLong(1)
                val e = c.getLong(2)
                val inDay = if (allDay) {
                    // Les événements « journée entière » sont rangés en heure UTC.
                    val first = java.time.Instant.ofEpochMilli(b).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    val last = java.time.Instant.ofEpochMilli(e - 1).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    !day.isBefore(first) && !day.isAfter(last)
                } else b < end && e > start
                if (inDay) out += DayEvent(c.getString(0)?.takeIf { it.isNotBlank() } ?: "(Sans titre)", b, e, allDay)
            }
        }
        return out.sortedWith(compareBy({ !it.allDay }, { it.begin }))
    }

    /** Heure de fin du prochain événement qui se termine après [now] (dans les 24 h), ou null. */
    fun nextEnd(ctx: Context, now: Long, calendarIds: Set<Long>): Long? {
        if (!hasPermission(ctx) || calendarIds.isEmpty()) return null
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now - 24 * 3600_000L)
            ContentUris.appendId(it, now + 24 * 3600_000L)
        }.build()
        ctx.contentResolver.query(
            uri, arrayOf(Instances.END, Instances.CALENDAR_ID),
            "${Instances.END} > ? AND ${Instances.ALL_DAY} = 0", arrayOf(now.toString()), Instances.END,
        )?.use { c ->
            while (c.moveToNext()) if (c.getLong(1) in calendarIds) return c.getLong(0)
        }
        return null
    }

    /**
     * Événements terminés depuis [hours] heures, auxquels on n'a pas encore répondu :
     * affichés dans l'appli (« À faire le point »).
     */
    fun unanswered(ctx: Context, prefs: Prefs, hours: Int = 72): List<Question> {
        val now = System.currentTimeMillis()
        val answered = prefs.history().map { it.key }.toSet()
        return endedBetween(ctx, now - hours * 3600_000L, now, watchedIds(ctx, prefs), prefs.ignoredTitles().keys)
            .filter { it.key !in answered }.sortedByDescending { it.end }
    }

    /** Événements (hors journée entière, refusés ou annulés) terminés dans ]from, to]. */
    fun endedBetween(ctx: Context, from: Long, to: Long, calendarIds: Set<Long>,
                     ignored: Set<String> = emptySet()): List<Question> {
        if (!hasPermission(ctx) || calendarIds.isEmpty()) return emptyList()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from - 3 * 24 * 3600_000L)
            ContentUris.appendId(it, to)
        }.build()
        val out = mutableListOf<Question>()
        ctx.contentResolver.query(
            uri,
            arrayOf(Instances.EVENT_ID, Instances.TITLE, Instances.DESCRIPTION, Instances.BEGIN,
                Instances.END, Instances.CALENDAR_ID, Instances.SELF_ATTENDEE_STATUS, Instances.STATUS),
            "${Instances.END} > ? AND ${Instances.END} <= ? AND ${Instances.ALL_DAY} = 0",
            arrayOf(from.toString(), to.toString()),
            Instances.END,
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getLong(5) !in calendarIds) continue
                if (c.getInt(6) == Attendees.ATTENDEE_STATUS_DECLINED) continue
                if (!c.isNull(7) && c.getInt(7) == Events.STATUS_CANCELED) continue
                // Déjà coché (dans l'appli ou à la main) : pas besoin de demander.
                if (Logic.isMarkedDone(c.getString(1) ?: "")) continue
                // Événement qu'on a demandé à ne plus suivre (déjeuner, sport…).
                if (ignored.isNotEmpty() && Logic.normalizeTitle(c.getString(1) ?: "") in ignored) continue
                val begin = c.getLong(3)
                out += Question(
                    key = "${c.getLong(0)}@$begin",
                    title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(Sans titre)",
                    description = c.getString(2)?.trim() ?: "",
                    begin = begin,
                    end = c.getLong(4),
                )
            }
        }
        return out
    }

    /** Plages occupées entre [from] et [to] (hors journée entière, refusé, annulé, « disponible »). */
    fun busySpans(ctx: Context, from: Long, to: Long, calendarIds: Set<Long>): List<Logic.Span> {
        if (!hasPermission(ctx) || calendarIds.isEmpty()) return emptyList()
        val zone = java.time.ZoneId.systemDefault()
        fun local(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, from - 24 * 3600_000L)
            ContentUris.appendId(it, to)
        }.build()
        val out = mutableListOf<Logic.Span>()
        ctx.contentResolver.query(
            uri,
            arrayOf(Instances.BEGIN, Instances.END, Instances.CALENDAR_ID, Instances.SELF_ATTENDEE_STATUS,
                Instances.STATUS, Instances.AVAILABILITY),
            "${Instances.END} > ? AND ${Instances.BEGIN} < ? AND ${Instances.ALL_DAY} = 0",
            arrayOf(from.toString(), to.toString()), Instances.BEGIN,
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getLong(2) !in calendarIds) continue
                if (c.getInt(3) == Attendees.ATTENDEE_STATUS_DECLINED) continue
                if (!c.isNull(4) && c.getInt(4) == Events.STATUS_CANCELED) continue
                if (c.getInt(5) == Events.AVAILABILITY_FREE) continue
                out += Logic.Span(local(c.getLong(0)), local(c.getLong(1)))
            }
        }
        return out
    }

    /**
     * Agenda où poser les créneaux : un agenda surveillé et modifiable, de préférence l'agenda principal
     * du compte Google (pour que la question « C'est fait ? » arrive bien à la fin).
     */
    fun targetCalendar(ctx: Context, prefs: Prefs): Long? {
        if (!hasPermission(ctx) || !canWrite(ctx)) return null
        val watched = watchedIds(ctx, prefs)
        var fallback: Long? = null
        ctx.contentResolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.IS_PRIMARY, Calendars.CALENDAR_ACCESS_LEVEL, Calendars.ACCOUNT_NAME,
                Calendars.OWNER_ACCOUNT),
            "${Calendars.VISIBLE} = 1", null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                if (id !in watched || c.getInt(2) < Calendars.CAL_ACCESS_CONTRIBUTOR) continue
                val primary = c.getInt(1) == 1 || (c.getString(3) != null && c.getString(3) == c.getString(4))
                if (primary) return id
                if (fallback == null) fallback = id
            }
        }
        return fallback
    }

    /** Crée un événement et renvoie son identifiant. */
    fun insertEvent(ctx: Context, calendarId: Long, title: String, description: String, begin: Long, end: Long): Long? =
        runCatching {
            val values = android.content.ContentValues().apply {
                put(Events.CALENDAR_ID, calendarId)
                put(Events.TITLE, title)
                put(Events.DESCRIPTION, description)
                put(Events.DTSTART, begin)
                put(Events.DTEND, end)
                put(Events.EVENT_TIMEZONE, java.util.TimeZone.getDefault().id)
                put(Events.AVAILABILITY, Events.AVAILABILITY_BUSY)
            }
            ctx.contentResolver.insert(Events.CONTENT_URI, values)?.lastPathSegment?.toLongOrNull()
        }.getOrNull()

    fun deleteEvent(ctx: Context, eventId: Long): Boolean = runCatching {
        ctx.contentResolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, eventId), null, null) > 0
    }.getOrDefault(false)
}
