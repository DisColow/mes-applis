package fr.mesapplis.croix

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.ZoneId

/**
 * Les réveils de l'appli : rappel imprévisible, juste avant un rendez-vous, bilan du soir,
 * et « penser à réparer ». Chaque réveil reprogramme le suivant.
 */
object Reminders {
    const val ACTION_REMIND = "fr.mesapplis.croix.REMIND"
    const val ACTION_BEFORE = "fr.mesapplis.croix.BEFORE"
    const val ACTION_EVENING = "fr.mesapplis.croix.EVENING"
    const val ACTION_REPAIR = "fr.mesapplis.croix.REPAIR"
    const val ACTION_ASK = "fr.mesapplis.croix.ASK"

    const val CH_REMIND = "rappels"
    const val CH_BEFORE = "avant"
    const val CH_EVENING = "bilan"
    const val CH_REPAIR = "reparer"
    const val CH_INTERRUPT = "plein-ecran"
    const val CH_SITUATION = "situation"

    const val ID_REMIND = 1
    const val ID_BEFORE = 2
    const val ID_EVENING = 3
    const val ID_ASK = 4
    private const val ID_REPAIR_BASE = 1000

    /** Pour les tests : heure fixe. */
    var testNow: (() -> Long)? = null
    fun now() = testNow?.invoke() ?: System.currentTimeMillis()
    fun today(): LocalDate = java.time.Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault()).toLocalDate()
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun canExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canReadCalendar(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun isPaused(store: Store, now: Long = now()) = store.pausedUntil > now

    fun isBoosted(store: Store, now: Long = now()) = store.boostUntil > now

    /** Lance le mode intensif pour [minutes] : lève une éventuelle pause et retire le prochain rappel. */
    fun startBoost(ctx: Context, minutes: Int) {
        val store = Store(ctx)
        store.boostUntil = now() + minutes * 60_000L
        store.pausedUntil = 0
        reschedule(ctx, newDraw = true)
    }

    fun stopBoost(ctx: Context) {
        Store(ctx).boostUntil = 0
        reschedule(ctx, newDraw = true)
    }

    /** La situation en cours (lancée à la main ou programmée), ou null. */
    fun situation(store: Store, now: Long = now()) = Planner.activeSituation(now, store.plannerSettings(), zone)

    /** Jusqu'à quand dure la situation en cours (Long.MAX_VALUE : jusqu'à ce qu'on l'arrête). */
    fun situationUntil(store: Store, now: Long = now()) = Planner.activeUntil(now, store.plannerSettings(), zone)

    /** Lance une situation à la main, pour [minutes] (null : jusqu'à ce qu'on l'arrête). Lève une éventuelle pause. */
    fun startSituation(ctx: Context, id: Long, minutes: Int?) {
        val store = Store(ctx)
        store.manualSituation = id
        store.manualUntil = if (minutes == null) Long.MAX_VALUE else now() + minutes * 60_000L
        store.pausedUntil = 0
        reschedule(ctx, newDraw = true)
    }

    /** Une situation programmée attend la réponse (début de sa plage, délai pas encore écoulé). */
    fun pending(store: Store, now: Long = now()) = Planner.pendingSituation(now, store.plannerSettings(), zone)

    /** Annule (ou rétablit) à l'avance une plage précise d'une situation programmée. */
    fun skipOccurrence(ctx: Context, sit: Situation, start: Long, skip: Boolean) {
        val store = Store(ctx)
        val k = Planner.key(sit, start)
        store.skippedSituations = if (skip) store.skippedSituations + k else store.skippedSituations - k
        reschedule(ctx, newDraw = true)
    }

    /** Prochaine plage de cette situation (début), ou null si elle n'a pas de plage horaire. */
    fun nextOccurrence(sit: Situation, now: Long = now()) = Planner.nextOccurrence(now, sit, zone)

    /**
     * Réponse à la question posée au début d'une plage : « Activer » l'active tout de suite,
     * « Pas cette fois » la met de côté jusqu'à la fin de cette plage.
     */
    fun answerSituation(ctx: Context, id: Long, start: Long, yes: Boolean) {
        val store = Store(ctx)
        val sit = store.situationById(id) ?: return
        if (yes) store.confirmedSituation = Planner.key(sit, start)
        else {
            val now = now()
            val end = sit.slots.filter { Planner.inSlot(now, it, zone) && Planner.slotStart(now, it, zone) == start }
                .maxOfOrNull { Planner.slotEnd(now, it, zone) }
            if (end != null) store.scheduledOffUntil = end
        }
        ctx.getSystemService(NotificationManager::class.java).cancel(ID_ASK)
        reschedule(ctx, newDraw = true)
    }

    /**
     * Arrête la situation en cours. Lancée à la main : elle s'arrête. Programmée : elle est mise de côté
     * jusqu'à la fin de sa plage horaire, et reviendra à la prochaine.
     */
    fun stopSituation(ctx: Context) {
        val store = Store(ctx)
        val now = now()
        val s = store.plannerSettings()
        if (Planner.isManual(now, s)) {
            store.manualSituation = 0
            store.manualUntil = 0
        }
        val after = store.plannerSettings()
        Planner.activeUntil(now, after, zone)?.let { store.scheduledOffUntil = it }
        reschedule(ctx, newDraw = true)
    }

    // ------------------------------------------------------------ Programmation

    private fun pending(ctx: Context, action: String, req: Int, extras: Intent.() -> Unit = {}): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, req, Intent(ctx, AlarmReceiver::class.java).setAction(action).apply(extras),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun setAlarm(ctx: Context, at: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    private fun cancel(ctx: Context, pi: PendingIntent) = ctx.getSystemService(AlarmManager::class.java).cancel(pi)

    /** Reprogramme tous les réveils d'après les réglages. Appelé après chaque changement. */
    fun reschedule(ctx: Context, newDraw: Boolean = false) {
        val store = Store(ctx)
        val now = now()

        // 1. Rappel imprévisible. On garde l'instant déjà tiré (sinon ouvrir l'appli le repousserait sans cesse).
        val remind = pending(ctx, ACTION_REMIND, ID_REMIND)
        if (store.enabled || isBoosted(store, now) || Planner.isManual(now, store.plannerSettings())) {
            val from = maxOf(now, store.pausedUntil)
            var at = store.nextReminder
            if (newDraw || at <= now || at < store.pausedUntil) {
                at = Planner.next(from, store.lastReminder, store.plannerSettings(), zone)
                store.nextReminder = at
            }
            setAlarm(ctx, at, remind)
        } else {
            cancel(ctx, remind)
            store.nextReminder = 0
        }

        // 2. Début de la prochaine situation programmée : on demande avant de l'activer.
        val ask = pending(ctx, ACTION_ASK, ID_ASK)
        val nextSit = if (store.enabled) Planner.nextScheduled(now, store.plannerSettings(), zone) else null
        if (nextSit != null) setAlarm(ctx, nextSit.second, pending(ctx, ACTION_ASK, ID_ASK) {
            putExtra("situation", nextSit.first.id)
            putExtra("start", nextSit.second)
        }) else cancel(ctx, ask)

        // 3. Juste avant le prochain rendez-vous de l'agenda.
        val before = pending(ctx, ACTION_BEFORE, ID_BEFORE)
        val ev = if (store.enabled && store.beforeEvents && canReadCalendar(ctx))
            nextEvent(ctx, now + store.beforeMinutes * 60_000L, store.lastPrimed) else null
        if (ev != null) {
            setAlarm(ctx, ev.begin - store.beforeMinutes * 60_000L, pending(ctx, ACTION_BEFORE, ID_BEFORE) {
                putExtra("title", ev.title)
                putExtra("key", ev.key)
                putExtra("begin", ev.begin)
            })
        } else cancel(ctx, before)

        // 4. Bilan du soir, à la fin de la plage horaire.
        val evening = pending(ctx, ACTION_EVENING, ID_EVENING)
        if (store.enabled && store.evening) setAlarm(ctx, Planner.nextAt(now, store.endMin, zone), evening)
        else cancel(ctx, evening)

        CroixWidget.updateAll(ctx)
    }

    /** « Me rappeler de réparer » : une notification plus tard pour ce dérapage. */
    fun scheduleRepair(ctx: Context, entryId: Long, at: Long, who: String) {
        setAlarm(ctx, at, pending(ctx, ACTION_REPAIR, repairNotifId(entryId)) {
            putExtra("entry", entryId)
            putExtra("who", who)
        })
    }

    fun repairNotifId(entryId: Long) = ID_REPAIR_BASE + Math.floorMod(entryId, 100_000L).toInt()

    // ------------------------------------------------------------ Agenda

    data class Ev(val key: String, val title: String, val begin: Long)

    /** Prochain événement (avec une heure) qui commence après t, sauf celui déjà annoncé. */
    fun nextEvent(ctx: Context, after: Long, skipKey: String): Ev? = runCatching {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, after)
            android.content.ContentUris.appendId(it, after + 2 * 86_400_000L)
        }.build()
        ctx.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.SELF_ATTENDEE_STATUS),
            "${CalendarContract.Instances.VISIBLE} = 1", null, "${CalendarContract.Instances.BEGIN} ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                val begin = c.getLong(2)
                if (c.getInt(3) == 1 || begin < after) continue
                if (c.getInt(4) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue
                val key = "${c.getLong(0)}-$begin"
                if (key == skipKey) continue
                return@runCatching Ev(key, c.getString(1) ?: "Rendez-vous", begin)
            }
            null
        }
    }.getOrNull()

    // ------------------------------------------------------------ Notifications

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        fun ch(id: String, name: String, desc: String, imp: Int, vib: LongArray?) =
            NotificationChannel(id, name, imp).apply {
                description = desc
                if (vib != null) { enableVibration(true); vibrationPattern = vib }
            }
        nm.createNotificationChannels(listOf(
            // Deux petites vibrations courtes : la « tape sur l'épaule ».
            ch(CH_REMIND, "Rappels imprévisibles", "Ce que tu veux arrêter et ce que tu feras à la place, à des moments imprévisibles.",
                NotificationManager.IMPORTANCE_DEFAULT, longArrayOf(0, 60, 120, 60)),
            ch(CH_BEFORE, "Avant un rendez-vous", "Un rappel juste avant de voir du monde.",
                NotificationManager.IMPORTANCE_HIGH, longArrayOf(0, 60, 120, 60, 120, 60)),
            ch(CH_EVENING, "Bilan du soir", "Une notification par jour, pour noter ta journée.",
                NotificationManager.IMPORTANCE_DEFAULT, null),
            ch(CH_SITUATION, "Début d'une situation", "La question posée avant d'activer une situation programmée.",
                NotificationManager.IMPORTANCE_HIGH, longArrayOf(0, 60, 120, 60)),
            ch(CH_REPAIR, "Penser à réparer", "Les excuses que tu as prévu de présenter.",
                NotificationManager.IMPORTANCE_DEFAULT, null),
            // Importance haute obligatoire pour ouvrir l'écran. Silencieux : Impulsions joue son propre carillon.
            ch(CH_INTERRUPT, "Rappels en plein écran", "Le rappel qui prend tout l'écran.",
                NotificationManager.IMPORTANCE_HIGH, null).apply { setSound(null, null); enableVibration(false) },
        ))
    }

    private fun openApp(ctx: Context, req: Int, cls: Class<*> = MainActivity::class.java, extras: Intent.() -> Unit = {}) =
        PendingIntent.getActivity(
            ctx, req, Intent(ctx, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).apply(extras),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun actionPi(ctx: Context, action: String, req: Int, extras: Intent.() -> Unit = {}) =
        PendingIntent.getBroadcast(
            ctx, req, Intent(ctx, ActionReceiver::class.java).setAction(action).apply(extras),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun action(ctx: Context, label: String, pi: PendingIntent) =
        Notification.Action.Builder(Icon.createWithResource(ctx, R.drawable.ic_notif), label, pi).build()

    /** Les boutons communs : « J'ai tenu bon », « J'ai dérapé », et éventuellement « Pause 1 h ». */
    private fun outcomeActions(ctx: Context, notifId: Int, croixId: Long?, withPause: Boolean) = buildList {
        add(action(ctx, "J'ai tenu bon", actionPi(ctx, ActionReceiver.HELD, notifId * 10 + 1) {
            putExtra("notif", notifId); putExtra("croix", croixId ?: -1L)
        }))
        add(action(ctx, "J'ai dérapé", openApp(ctx, notifId * 10 + 2, RepairActivity::class.java) {
            putExtra("notif", notifId); putExtra("croix", croixId ?: -1L)
        }))
        if (withPause) add(action(ctx, "Pause 1 h", actionPi(ctx, ActionReceiver.PAUSE_1H, notifId * 10 + 3) {
            putExtra("notif", notifId)
        }))
    }

    /** Construit la notification (séparé de l'envoi pour pouvoir la dessiner dans les captures). */
    fun build(ctx: Context, channel: String, id: Int, title: String, body: String, actions: List<Notification.Action>,
              tapIntent: PendingIntent? = null, situation: String? = null): Notification {
        val store = Store(ctx)
        val b = Notification.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(Ui.INK)
            .setContentTitle(Ui.fr(title))
            .setContentText(Ui.fr(body))
            .setStyle(Notification.BigTextStyle().bigText(Ui.fr(body)))
            .setAutoCancel(true)
            .setContentIntent(tapIntent ?: openApp(ctx, id * 10))
            .setCategory(Notification.CATEGORY_REMINDER)
        actions.forEach { b.addAction(it) }
        // La situation en cours, en petit à côté du nom de l'appli.
        if (situation != null) b.setSubText(Ui.fr("Situation : $situation"))
        if (store.discreet) {
            b.setVisibility(Notification.VISIBILITY_PRIVATE)
            b.setPublicVersion(Notification.Builder(ctx, channel).setSmallIcon(R.drawable.ic_notif)
                .setColor(Ui.INK).setContentTitle("Impulsions").setContentText("Petit rappel").build())
        } else b.setVisibility(Notification.VISIBILITY_PUBLIC)
        return b.build()
    }

    fun postRaw(ctx: Context, id: Int, n: Notification) = post(ctx, id, n)

    /**
     * Envoie un rappel : en plein écran si le réglage le demande (et jamais pendant un appel ni en
     * « Ne pas déranger »), sinon en notification.
     */
    private fun deliver(ctx: Context, id: Int, msg: Msg, notif: Notification) {
        val store = Store(ctx)
        val risky = situation(store) != null || isBoosted(store)
        if (Interrupt.wantsFullScreen(store.interruptMode, risky) && Interrupt.blocker(ctx) == null) {
            Interrupt.show(ctx, msg, id, notif)
        } else post(ctx, id, notif)
    }

    private fun post(ctx: Context, id: Int, n: Notification) {
        if (!canNotify(ctx)) return
        createChannels(ctx)
        ctx.getSystemService(NotificationManager::class.java).notify(id, n)
    }

    /** Le rappel imprévisible. */
    fun reminderFor(ctx: Context, msg: Msg): Notification =
        build(ctx, CH_REMIND, ID_REMIND, msg.title, msg.body, outcomeActions(ctx, ID_REMIND, msg.croixId, true),
            situation = msg.situation)

    fun pickMessage(ctx: Context, remember: Boolean): Msg {
        val store = Store(ctx)
        val today = today()
        val msg = Content.pick(
            store.croix, store.recent,
            heldWeek = Stats.week(store.entries, today, zone).held,
            repairedMonth = Stats.month(store.entries, today, zone).repaired,
            situation = situation(store),
        )
        if (remember) store.recent = store.recent + msg.key
        return msg
    }

    fun fireReminder(ctx: Context, force: Boolean = false) {
        val store = Store(ctx)
        val now = now()
        val ok = !isPaused(store, now) && Planner.rate(now, store.plannerSettings(), zone) > 0
        if (!ok && !force) return
        val msg = pickMessage(ctx, true)
        deliver(ctx, ID_REMIND, msg, reminderFor(ctx, msg))
        store.lastReminder = now
    }

    fun beforeEventNotif(ctx: Context, title: String, begin: Long): Notification {
        val m = beforeEventMsg(ctx, title, begin)
        return build(ctx, CH_BEFORE, ID_BEFORE, m.title, m.body, outcomeActions(ctx, ID_BEFORE, m.croixId, false))
    }

    fun beforeEventMsg(ctx: Context, title: String, begin: Long): Msg {
        val store = Store(ctx)
        val mins = ((begin - now()) / 60_000L).coerceAtLeast(0)
        val c = Content.croixOfDay(store.croix, today().toEpochDay())
        val body = buildString {
            append(if (mins <= 1) "Ça commence maintenant. " else "Ça commence dans $mins min. ")
            append(c?.let { "Attention à « ${Content.lowerFirst(it.avoid)} ». À la place, ${Content.lowerFirst(it.instead)}" }
                ?: "Sois du côté des gens que tu vas voir.")
        }
        return Msg("before", "Avant : $title", body, c?.id)
    }

    fun eveningNotif(ctx: Context): Notification {
        val store = Store(ctx)
        val today = today()
        val c = Stats.today(store.entries, today, zone)
        val body = if (c.held == 0 && c.slips == 0)
            "Tu n'as rien noté aujourd'hui. Repense à un moment où tu as tenu ta langue : il compte aussi."
        else buildString {
            append("Aujourd'hui, ${Content.daySummary(c.held, c.slips)}.")
            if (c.slips > c.repaired) append(" As-tu quelque chose à réparer ?") else append(" Bien joué !")
        }
        return build(ctx, CH_EVENING, ID_EVENING, "Bilan de la journée", body,
            outcomeActions(ctx, ID_EVENING, null, false))
    }

    fun repairNotif(ctx: Context, entryId: Long, who: String): Notification {
        val id = repairNotifId(entryId)
        val title = if (who.isBlank()) "Penser à réparer" else "Penser à réparer avec $who"
        return build(ctx, CH_REPAIR, id, title, "Tu avais préparé ton message. Reste court et sincère, sans « mais ».",
            listOf(action(ctx, "C'est fait", actionPi(ctx, ActionReceiver.REPAIRED, id * 10 + 1) {
                putExtra("notif", id); putExtra("entry", entryId)
            })),
            tapIntent = openApp(ctx, id * 10, RepairActivity::class.java) { putExtra("entry", entryId) },
        )
    }

    /** La question posée au début d'une situation programmée. */
    fun askNotif(ctx: Context, sit: Situation, start: Long): Notification {
        val store = Store(ctx)
        val delay = store.askDelayMin * 60_000L
        val at = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.Instant.ofEpochMilli(start + delay).atZone(zone))
        val body = "Rappels surtout sur : ${Content.situationTargets(sit, store.croix)}. " +
            "Si tu ne réponds pas, elle s'activera à $at."
        val n = build(ctx, CH_SITUATION, ID_ASK, "Activer « ${sit.name} » ?", body, listOf(
            action(ctx, "Activer", actionPi(ctx, ActionReceiver.SIT_YES, ID_ASK * 10 + 1) {
                putExtra("notif", ID_ASK); putExtra("situation", sit.id); putExtra("start", start)
            }),
            action(ctx, "Pas cette fois", actionPi(ctx, ActionReceiver.SIT_NO, ID_ASK * 10 + 2) {
                putExtra("notif", ID_ASK); putExtra("situation", sit.id); putExtra("start", start)
            }),
        ))
        // La question disparaît quand la situation s'active toute seule.
        return Notification.Builder.recoverBuilder(ctx, n).setTimeoutAfter(delay).build()
    }

    fun handle(ctx: Context, intent: Intent) {
        val store = Store(ctx)
        when (intent.action) {
            ACTION_ASK -> {
                val sit = store.situationById(intent.getLongExtra("situation", -1L))
                val start = intent.getLongExtra("start", 0L)
                val key = sit?.let { Planner.key(it, start) } ?: ""
                // Pas de question pendant une pause, une situation lancée à la main, ou une plage mise de côté.
                if (sit != null && key != store.lastAsked && store.enabled && !isPaused(store) &&
                    Planner.pendingSituation(now(), store.plannerSettings(), zone)?.first?.id == sit.id) {
                    post(ctx, ID_ASK, askNotif(ctx, sit, start))
                }
                if (key.isNotEmpty()) store.lastAsked = key
            }
            ACTION_REMIND -> { fireReminder(ctx); store.nextReminder = 0 }
            ACTION_BEFORE -> {
                val key = intent.getStringExtra("key") ?: ""
                if (key.isNotEmpty() && key != store.lastPrimed && !isPaused(store)) {
                    val t = intent.getStringExtra("title") ?: "Rendez-vous"
                    val b = intent.getLongExtra("begin", now())
                    deliver(ctx, ID_BEFORE, beforeEventMsg(ctx, t, b), beforeEventNotif(ctx, t, b))
                }
                if (key.isNotEmpty()) store.lastPrimed = key
            }
            ACTION_EVENING -> if (store.evening) post(ctx, ID_EVENING, eveningNotif(ctx))
            ACTION_REPAIR -> {
                val entry = intent.getLongExtra("entry", -1L)
                val e = store.entries.firstOrNull { it.id == entry }
                if (e != null && !e.repaired) post(ctx, repairNotifId(entry), repairNotif(ctx, entry, intent.getStringExtra("who") ?: ""))
            }
        }
    }
}

/** Réveils programmés, redémarrage du téléphone, mise à jour de l'appli, changement d'heure. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val app = ctx.applicationContext
        runCatching { Reminders.handle(app, intent) }
        // Après un redémarrage, les rappels « réparer » sont perdus : tant pis, le carnet les montre encore.
        runCatching { Reminders.reschedule(app) }
    }
}

/** Les boutons des notifications. */
class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val HELD = "fr.mesapplis.croix.HELD"
        const val PAUSE_1H = "fr.mesapplis.croix.PAUSE_1H"
        const val REPAIRED = "fr.mesapplis.croix.REPAIRED"
        const val SIT_YES = "fr.mesapplis.croix.SIT_YES"
        const val SIT_NO = "fr.mesapplis.croix.SIT_NO"
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        val store = Store(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.cancel(intent.getIntExtra("notif", 0))
        when (intent.action) {
            HELD -> {
                store.addEntry(Entry(store.newId(), Reminders.now(), Kind.HELD,
                    intent.getLongExtra("croix", -1L).takeIf { it >= 0 }))
                android.widget.Toast.makeText(ctx, "C'est noté. Bien joué !", android.widget.Toast.LENGTH_SHORT).show()
            }
            PAUSE_1H -> {
                store.pausedUntil = Reminders.now() + 3_600_000L
                Reminders.reschedule(ctx, newDraw = true)
                android.widget.Toast.makeText(ctx, "Tu n'auras pas de rappel pendant une heure.", android.widget.Toast.LENGTH_SHORT).show()
            }
            SIT_YES, SIT_NO -> {
                val yes = intent.action == SIT_YES
                val name = store.situationById(intent.getLongExtra("situation", -1L))?.name ?: ""
                Reminders.answerSituation(ctx, intent.getLongExtra("situation", -1L), intent.getLongExtra("start", 0L), yes)
                android.widget.Toast.makeText(ctx, if (yes) "La situation « $name » est activée." else "D'accord : « $name » ne s'activera pas cette fois.",
                    android.widget.Toast.LENGTH_SHORT).show()
            }
            REPAIRED -> {
                val id = intent.getLongExtra("entry", -1L)
                store.entries.firstOrNull { it.id == id }?.let { store.updateEntry(it.copy(repaired = true)) }
                android.widget.Toast.makeText(ctx, "C'est réparé, et c'est ça qui compte.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        CroixWidget.updateAll(ctx)
    }
}
