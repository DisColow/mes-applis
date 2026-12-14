package fr.mesapplis.relance

import android.content.Context
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * « Planifier » : pose une tâche dans le prochain moment libre de l'agenda, sous forme d'un événement
 * du même nom. À la fin du créneau, Relance demande « C'est fait ? » comme pour tout événement ;
 * « C'est fait » coche alors la tâche dans Google Tasks (lien gardé entre la tâche et l'événement).
 */
object Planner {

    class PlanException(msg: String) : Exception(msg)

    /** À appeler hors du fil principal. Renvoie l'événement créé (clé, titre, début, fin). */
    fun plan(ctx: Context, listId: String, taskId: String, title: String, now: Long = System.currentTimeMillis()): Question {
        val prefs = Prefs(ctx)
        if (!CalendarRepo.hasPermission(ctx) || !CalendarRepo.canWrite(ctx))
            throw PlanException("Relance n'a pas accès à ton agenda.")
        val calendar = CalendarRepo.targetCalendar(ctx, prefs)
            ?: throw PlanException("Aucun agenda modifiable parmi ceux que Relance surveille.")
        // Déjà calée ? On garde le créneau existant.
        prefs.plannedSlot(taskId, now)?.let { return it }

        val zone = ZoneId.systemDefault()
        fun millis(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
        val busy = CalendarRepo.busySpans(ctx, now, now + 9 * 86_400_000L,
            CalendarRepo.watchedIds(ctx, prefs) + calendar)
        val start = Logic.freeSlot(
            busy,
            from = LocalDateTime.now(zone).plusMinutes(10),
            dayStart = Logic.parseTime(prefs.dayStart, LocalTime.of(8, 0)),
            dayEnd = Logic.parseTime(prefs.dayEnd, LocalTime.of(21, 0)),
            minutes = prefs.slotMinutes.toLong(),
        ) ?: throw PlanException("Pas de moment libre dans les 7 prochains jours.")
        val end = start.plusMinutes(prefs.slotMinutes.toLong())
        val desc = "Créneau posé par Relance pour la tâche « $title ».\n" +
            "À la fin, Relance te demandera si c'est fait (et cochera la tâche)."
        val eventId = CalendarRepo.insertEvent(ctx, calendar, title, desc, millis(start), millis(end))
            ?: throw PlanException("L'agenda a refusé le créneau.")

        val q = Question("$eventId@${millis(start)}", title, "", millis(start), millis(end))
        prefs.linkTask(taskId, q)
        // L'échéance suit le créneau ; ça ne compte pas comme un report.
        prefs.patchCachedDue(taskId, start.toLocalDate())
        prefs.resetPostpones(taskId)
        if (prefs.tasksConnected) ActionReceiver.work(ctx, ActionReceiver.TASK_SET_DUE, mapOf(
            "listId" to listId, "taskId" to taskId, "title" to title, "due" to start.toLocalDate().toString()))
        runCatching { Scheduler.schedule(ctx) }
        return q
    }

    /** Annule un créneau posé par erreur. */
    fun unplan(ctx: Context, taskId: String, key: String) {
        key.substringBefore("@").toLongOrNull()?.let { CalendarRepo.deleteEvent(ctx, it) }
        Prefs(ctx).unlinkTask(taskId)
    }

    /** « mar. 16 déc. à 14h30 · 30 min » */
    fun describe(q: Question): String {
        val zone = ZoneId.systemDefault()
        val start = java.time.Instant.ofEpochMilli(q.begin).atZone(zone).toLocalDateTime()
        val today = java.time.LocalDate.now(zone)
        val day = when (start.toLocalDate()) {
            today -> "aujourd'hui"
            today.plusDays(1) -> "demain"
            else -> Logic.day(start.toLocalDate())
        }
        return "$day à ${Logic.formatTime(start.toLocalTime())} · ${Logic.duration((q.end - q.begin) / 60_000)}"
    }
}
