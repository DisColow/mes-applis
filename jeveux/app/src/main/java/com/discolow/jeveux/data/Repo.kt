package com.discolow.jeveux.data

import android.content.Context
import com.discolow.jeveux.domain.Days
import com.discolow.jeveux.domain.Picker
import com.discolow.jeveux.domain.Program
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Point d'accès unique aux données (base chiffrée, réglages, contenus). */
class Repo(context: Context, val db: AppDatabase, val prefs: SettingsRepository, val content: Content) {

    private val app = context.applicationContext
    private val dayLock = Mutex()

    val settings: Flow<Settings> get() = prefs.settings

    // ---------- Défi du jour ----------

    fun observeDay(day: Long): Flow<DayRecord?> = db.days().observe(day)

    suspend fun week(today: Long = Days.today()): Int = Program.week(prefs.current().programStart, today)

    /** Crée le défi du jour s'il n'existe pas encore. Un défi gardé « pour demain » revient le lendemain. */
    suspend fun ensureDay(day: Long = Days.today()): DayRecord = dayLock.withLock {
        db.days().get(day)?.let { return it }
        val history = db.days().list()
        val yesterday = history.firstOrNull { it.day == day - 1 }
        val challengeId = if (yesterday != null && yesterday.postponed && yesterday.status != DayStatus.FAIT) {
            yesterday.challengeId
        } else {
            Picker.pick(content.challenges, history, week(day), day).id
        }
        DayRecord(day = day, challengeId = challengeId).also { db.days().upsert(it) }
    }

    /** « Un autre » : sans pénalité, on tire simplement un autre défi. */
    suspend fun swap(day: Long) {
        val d = ensureDay(day)
        val history = db.days().list().filter { it.day != day }
        val next = Picker.pick(content.challenges, history, week(day), day, d.swaps + 1, exclude = setOf(d.challengeId))
        db.days().upsert(d.copy(challengeId = next.id, swaps = d.swaps + 1, status = DayStatus.PROPOSE, postponed = false, fearBefore = null))
    }

    /** Choisir soi-même un défi (depuis la liste). */
    suspend fun choose(day: Long, challengeId: String) {
        val d = ensureDay(day)
        db.days().upsert(d.copy(challengeId = challengeId, status = DayStatus.PROPOSE, postponed = false, fearBefore = null))
    }

    suspend fun accept(day: Long, fearBefore: Int?) {
        val d = ensureDay(day)
        db.days().upsert(d.copy(status = DayStatus.ACCEPTE, fearBefore = fearBefore, postponed = false))
    }

    suspend fun done(day: Long, fearAfter: Int?, feeling: String?) {
        val d = ensureDay(day)
        db.days().upsert(d.copy(status = DayStatus.FAIT, fearAfter = fearAfter, feeling = feeling?.trim()?.ifEmpty { null }, doneAt = System.currentTimeMillis(), postponed = false))
        val c = content.challenge(d.challengeId)
        if (c?.categorie == Category.PREMIERE_FOIS && d.status != DayStatus.FAIT) {
            db.firsts().insert(FirstTime(text = c.doux, kind = "defi", day = day))
        }
    }

    /** « Pas aujourd'hui » : sans pénalité. [postpone] le garde pour demain. */
    suspend fun notToday(day: Long, postpone: Boolean) {
        val d = ensureDay(day)
        db.days().upsert(d.copy(status = DayStatus.PAS_AUJOURDHUI, postponed = postpone))
    }

    /** Revenir sur « Pas aujourd'hui ». */
    suspend fun reopen(day: Long) {
        val d = ensureDay(day)
        db.days().upsert(d.copy(status = DayStatus.PROPOSE, postponed = false))
    }

    suspend fun saveNote(day: Long, note: String) {
        val d = ensureDay(day)
        db.days().upsert(d.copy(note = note.trim().ifEmpty { null }))
    }

    suspend fun saveJournal(day: Long, fearBefore: Int?, fearAfter: Int?, feeling: String?) {
        val d = db.days().get(day) ?: return
        db.days().upsert(d.copy(fearBefore = fearBefore, fearAfter = fearAfter, feeling = feeling?.trim()?.ifEmpty { null }))
    }

    fun history(): Flow<List<DayRecord>> = db.days().all()

    // ---------- « Il faut » ----------

    fun ilFauts(): Flow<List<IlFaut>> = db.ilFaut().all()
    suspend fun ilFaut(id: Long) = db.ilFaut().get(id)
    suspend fun capture(text: String): Long = db.ilFaut().insert(IlFaut(text = text.trim()))
    suspend fun saveIlFaut(i: IlFaut) = db.ilFaut().update(i)
    suspend fun deleteIlFaut(id: Long) = db.ilFaut().delete(id)

    // ---------- Premières fois ----------

    fun firsts(): Flow<List<FirstTime>> = db.firsts().all()
    suspend fun addFirst(text: String, kind: String, day: Long = Days.today()) =
        db.firsts().insert(FirstTime(text = text.trim(), kind = kind, day = day))
    suspend fun deleteFirst(id: Long) = db.firsts().delete(id)

    // ---------- Grandes envies ----------

    fun wishes(): Flow<List<Wish>> = db.wishes().wishes()
    fun steps(): Flow<List<Step>> = db.wishes().steps()
    suspend fun addWish(title: String): Long = db.wishes().insert(Wish(title = title.trim()))
    suspend fun renameWish(w: Wish, title: String) = db.wishes().update(w.copy(title = title.trim()))
    suspend fun deleteWish(id: Long) { db.wishes().deleteSteps(id); db.wishes().deleteWish(id) }
    suspend fun saveStep(s: Step) = db.wishes().upsertStep(s)
    suspend fun deleteStep(id: Long) = db.wishes().deleteStep(id)
    suspend fun reorder(steps: List<Step>) = db.wishes().updateSteps(steps.mapIndexed { i, s -> s.copy(position = i) })

    // ---------- Cartes « J'ai le droit » ----------

    fun customRights(): Flow<List<CustomRight>> = db.rights().all()
    suspend fun addRight(text: String) = db.rights().insert(CustomRight(text = text.trim()))
    suspend fun deleteRight(id: Long) = db.rights().delete(id)

    // ---------- Réglages ----------

    suspend fun updateSettings(block: (Settings) -> Settings) = prefs.update(block)

    /** À chaque ouverture : retient le jour (pour la relance après 3 jours sans ouverture). */
    suspend fun markOpened() {
        val today = Days.today()
        if (prefs.current().lastOpenDay != today) prefs.update { it.copy(lastOpenDay = today) }
    }

    suspend fun currentSettings() = prefs.settings.first()

    /** Écrit une sauvegarde chiffrée dans le fichier choisi par l'utilisateur. */
    suspend fun exportBackup(uri: android.net.Uri, password: CharArray) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val bytes = Backup.encrypt(Backup.collect(db, currentSettings()), password)
        (app.contentResolver.openOutputStream(uri, "wt") ?: error("Fichier inaccessible")).use { it.write(bytes) }
    }

    /** Lit une sauvegarde et remplace tout. Le verrou et le code de secours actuels sont gardés. */
    suspend fun importBackup(uri: android.net.Uri, password: CharArray) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val bytes = (app.contentResolver.openInputStream(uri) ?: error("Fichier inaccessible")).use { it.readBytes() }
        val d = Backup.decrypt(bytes, password)
        Backup.restore(db, d)
        val now = currentSettings()
        prefs.update {
            d.settings.copy(onboarded = true, lockOn = now.lockOn, lastOpenDay = now.lastOpenDay, lastNudgeDay = now.lastNudgeDay)
        }
        refreshWidget()
        d
    }

    /** Met à jour le widget d'écran d'accueil (défi du jour). */
    suspend fun refreshWidget() { com.discolow.jeveux.widget.JeVeuxWidget.refresh(app) }
}
