package com.discolow.jeveux.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Doux : encourage. Coach : bouscule (gentiment). */
@kotlinx.serialization.Serializable
enum class Tone(val label: String, val pitch: String) {
    DOUX("Doux", "Des propositions, jamais d'ordres. On y va à ton rythme."),
    COACH("Coach", "On te bouscule un peu. Avec le sourire, mais on bouscule."),
}

/** Express : 5 minutes par jour. Approfondi : 20 à 30 minutes, avec fiche, journal et démontage. */
@kotlinx.serialization.Serializable
enum class Mode(val label: String, val pitch: String) {
    EXPRESS("Express", "5 minutes : le défi du jour et un bilan d'une ligne."),
    APPROFONDI("Approfondi", "20 à 30 minutes : en plus, la fiche de la semaine, le journal et le démontage d'un « il faut »."),
}

/** Choisit la formulation selon le ton. */
fun Tone.pick(doux: String, coach: String) = if (this == Tone.DOUX) doux else coach

@kotlinx.serialization.Serializable
data class Settings(
    val onboarded: Boolean = false,
    val tone: Tone = Tone.DOUX,
    val mode: Mode = Mode.EXPRESS,
    /** Minutes depuis minuit. */
    val morningMinutes: Int = 8 * 60,
    val eveningMinutes: Int = 20 * 60 + 30,
    val morningOn: Boolean = true,
    val eveningOn: Boolean = true,
    val nudgeOn: Boolean = true,
    val lockOn: Boolean = false,
    /** Journal de peur (avant / après un défi), proposé ou non. */
    val journalOn: Boolean = true,
    /** Premier jour du programme de 8 semaines (jour « epoch »), 0 si pas commencé. */
    val programStart: Long = 0,
    val lastOpenDay: Long = 0,
    val lastNudgeDay: Long = 0,
    /** Dernière semaine dont la fiche a été ouverte. */
    val lastSheetWeek: Int = 0,
)

private val Context.store: DataStore<Preferences> by preferencesDataStore(name = "reglages")

class SettingsRepository(private val context: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val tone = stringPreferencesKey("tone")
        val mode = stringPreferencesKey("mode")
        val morning = intPreferencesKey("morning")
        val evening = intPreferencesKey("evening")
        val morningOn = booleanPreferencesKey("morning_on")
        val eveningOn = booleanPreferencesKey("evening_on")
        val nudgeOn = booleanPreferencesKey("nudge_on")
        val lockOn = booleanPreferencesKey("lock_on")
        val journalOn = booleanPreferencesKey("journal_on")
        val programStart = longPreferencesKey("program_start")
        val lastOpen = longPreferencesKey("last_open")
        val lastNudge = longPreferencesKey("last_nudge")
        val lastSheet = intPreferencesKey("last_sheet")
        val pinHash = stringPreferencesKey("pin_hash")
    }

    val settings: Flow<Settings> = context.store.data.map { read(it) }

    private fun read(p: Preferences): Settings {
        val d = Settings()
        return Settings(
            onboarded = p[K.onboarded] ?: d.onboarded,
            tone = p[K.tone]?.let { runCatching { Tone.valueOf(it) }.getOrNull() } ?: d.tone,
            mode = p[K.mode]?.let { runCatching { Mode.valueOf(it) }.getOrNull() } ?: d.mode,
            morningMinutes = p[K.morning] ?: d.morningMinutes,
            eveningMinutes = p[K.evening] ?: d.eveningMinutes,
            morningOn = p[K.morningOn] ?: d.morningOn,
            eveningOn = p[K.eveningOn] ?: d.eveningOn,
            nudgeOn = p[K.nudgeOn] ?: d.nudgeOn,
            lockOn = p[K.lockOn] ?: d.lockOn,
            journalOn = p[K.journalOn] ?: d.journalOn,
            programStart = p[K.programStart] ?: d.programStart,
            lastOpenDay = p[K.lastOpen] ?: d.lastOpenDay,
            lastNudgeDay = p[K.lastNudge] ?: d.lastNudgeDay,
            lastSheetWeek = p[K.lastSheet] ?: d.lastSheetWeek,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun update(block: (Settings) -> Settings) {
        context.store.edit { p ->
            val s = block(read(p))
            p[K.onboarded] = s.onboarded
            p[K.tone] = s.tone.name
            p[K.mode] = s.mode.name
            p[K.morning] = s.morningMinutes
            p[K.evening] = s.eveningMinutes
            p[K.morningOn] = s.morningOn
            p[K.eveningOn] = s.eveningOn
            p[K.nudgeOn] = s.nudgeOn
            p[K.lockOn] = s.lockOn
            p[K.journalOn] = s.journalOn
            p[K.programStart] = s.programStart
            p[K.lastOpen] = s.lastOpenDay
            p[K.lastNudge] = s.lastNudgeDay
            p[K.lastSheet] = s.lastSheetWeek
        }
    }

    /** Empreinte du code de secours (jamais le code lui-même). */
    suspend fun pinHash(): String? = context.store.data.first()[K.pinHash]

    suspend fun setPinHash(hash: String?) {
        context.store.edit { if (hash == null) it.remove(K.pinHash) else it[K.pinHash] = hash }
    }
}
