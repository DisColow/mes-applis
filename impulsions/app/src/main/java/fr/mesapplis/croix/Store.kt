package fr.mesapplis.croix

import android.content.Context
import org.json.JSONArray

/** Tout ce que l'appli garde, uniquement sur le téléphone (aucun accès à Internet). */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("croix", Context.MODE_PRIVATE)

    // ------------------------------------------------------------ Impulsions

    var croix: List<Croix>
        get() = parse(sp.getString("croix", null)) { Croix.fromJson(it) }
            .map { c -> Content.REWORDED[c.instead]?.let { c.copy(instead = it) } ?: c }
        set(v) = sp.edit().putString("croix", JSONArray(v.map { it.toJson() }).toString()).apply()

    fun saveCroix(c: Croix) {
        val l = croix.toMutableList()
        val i = l.indexOfFirst { it.id == c.id }
        if (i >= 0) l[i] = c else l += c
        croix = l
    }

    fun deleteCroix(id: Long) { croix = croix.filter { it.id != id } }

    fun croixById(id: Long?) = id?.let { i -> croix.firstOrNull { it.id == i } }

    fun newId(): Long {
        val n = maxOf(sp.getLong("lastId", 0L) + 1, System.currentTimeMillis())
        sp.edit().putLong("lastId", n).apply()
        return n
    }

    // ------------------------------------------------------------ Carnet

    var entries: List<Entry>
        get() = parse(sp.getString("entries", null)) { Entry.fromJson(it) }
        set(v) = sp.edit().putString("entries", JSONArray(v.takeLast(5000).map { it.toJson() }).toString()).apply()

    /** Ajoute une note au carnet, en retenant la situation en cours à ce moment-là. */
    fun addEntry(e: Entry) {
        val sit = e.situationId ?: Planner.activeSituation(e.time, plannerSettings(), java.time.ZoneId.systemDefault())?.id
        entries = entries + e.copy(situationId = sit)
    }

    fun updateEntry(e: Entry) { entries = entries.map { if (it.id == e.id) e else it } }

    fun deleteEntry(id: Long) { entries = entries.filter { it.id != id } }

    // ------------------------------------------------------------ Réglages

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    var enabled: Boolean
        get() = sp.getBoolean("enabled", true)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    var startMin: Int
        get() = sp.getInt("startMin", 8 * 60)
        set(v) = sp.edit().putInt("startMin", v).apply()

    var endMin: Int
        get() = sp.getInt("endMin", 22 * 60)
        set(v) = sp.edit().putInt("endMin", v).apply()

    /** 0 = discret … 3 = intensif (voir Planner.PER_DAY). */
    var intensity: Int
        get() = sp.getInt("intensity", 1).coerceIn(0, Planner.PER_DAY.size - 1)
        set(v) = sp.edit().putInt("intensity", v).apply()

    // ------------------------------------------------------------ Situations

    /**
     * Les situations. Les « moments à risque » des versions d'avant (simples plages horaires)
     * deviennent, une seule fois, une situation qui cible toutes les impulsions.
     */
    var situations: List<Situation>
        get() {
            if (!sp.contains("situations")) {
                val old = sp.getString("risky", "")!!.split("|").mapNotNull { RiskSlot.decode(it) }
                val migrated = if (old.isEmpty()) emptyList() else listOf(Situation(newId(), "Mes moments à risque", slots = old))
                situations = migrated
                sp.edit().remove("risky").apply()
                return migrated
            }
            return parse(sp.getString("situations", null)) { Situation.fromJson(it) }
        }
        set(v) = sp.edit().putString("situations", JSONArray(v.map { it.toJson() }).toString()).apply()

    fun saveSituation(s: Situation) {
        val l = situations.toMutableList()
        val i = l.indexOfFirst { it.id == s.id }
        if (i >= 0) l[i] = s else l += s
        situations = l
    }

    fun deleteSituation(id: Long) {
        situations = situations.filter { it.id != id }
        if (manualSituation == id) { manualSituation = 0; manualUntil = 0 }
    }

    fun situationById(id: Long?) = id?.let { i -> situations.firstOrNull { it.id == i } }

    /** Situation lancée à la main (0 : aucune), jusqu'à manualUntil (Long.MAX_VALUE : jusqu'à ce qu'on l'arrête). */
    var manualSituation: Long
        get() = sp.getLong("manualSituation", 0L)
        set(v) = sp.edit().putLong("manualSituation", v).apply()

    var manualUntil: Long
        get() = sp.getLong("manualUntil", 0L)
        set(v) = sp.edit().putLong("manualUntil", v).apply()

    /** Délai, en minutes, entre la question « on active ? » et l'activation automatique d'une situation programmée. */
    var askDelayMin: Int
        get() = sp.getInt("askDelayMin", 10)
        set(v) = sp.edit().putInt("askDelayMin", v).apply()

    /** Dernière plage acceptée (« id@début ») : active sans attendre le délai. */
    var confirmedSituation: String
        get() = sp.getString("confirmedSituation", "")!!
        set(v) = sp.edit().putString("confirmedSituation", v).apply()

    /** Dernière plage pour laquelle la question a été posée (pour ne pas la poser deux fois). */
    var lastAsked: String
        get() = sp.getString("lastAsked", "")!!
        set(v) = sp.edit().putString("lastAsked", v).apply()

    /** Plages annulées à l'avance (« id@début »). Les plus vieilles sont oubliées. */
    var skippedSituations: Set<String>
        get() = sp.getStringSet("skippedSituations", emptySet())!!.toSet()
        set(v) {
            val old = Reminders.now() - 3 * 86_400_000L
            sp.edit().putStringSet("skippedSituations",
                v.filter { (it.substringAfter('@').toLongOrNull() ?: 0L) > old }.toSet()).apply()
        }

    /** Les situations programmées sont mises de côté jusqu'à cet instant. */
    var scheduledOffUntil: Long
        get() = sp.getLong("scheduledOffUntil", 0L)
        set(v) = sp.edit().putLong("scheduledOffUntil", v).apply()

    /** Rappel juste avant les rendez-vous de l'agenda. */
    var beforeEvents: Boolean
        get() = sp.getBoolean("beforeEvents", false)
        set(v) = sp.edit().putBoolean("beforeEvents", v).apply()

    var beforeMinutes: Int
        get() = sp.getInt("beforeMinutes", 10)
        set(v) = sp.edit().putInt("beforeMinutes", v).apply()

    var evening: Boolean
        get() = sp.getBoolean("evening", true)
        set(v) = sp.edit().putBoolean("evening", v).apply()

    /** Écran verrouillé : n'affiche pas le texte du rappel. */
    var discreet: Boolean
        get() = sp.getBoolean("discreet", false)
        set(v) = sp.edit().putBoolean("discreet", v).apply()

    /** Fin du mode intensif (0 : désactivé). */
    var boostUntil: Long
        get() = sp.getLong("boostUntil", 0L)
        set(v) = sp.edit().putLong("boostUntil", v).apply()

    var pausedUntil: Long
        get() = sp.getLong("pausedUntil", 0L)
        set(v) = sp.edit().putLong("pausedUntil", v).apply()

    var lastReminder: Long
        get() = sp.getLong("lastReminder", 0L)
        set(v) = sp.edit().putLong("lastReminder", v).apply()

    var nextReminder: Long
        get() = sp.getLong("nextReminder", 0L)
        set(v) = sp.edit().putLong("nextReminder", v).apply()

    /** Dernier rendez-vous annoncé (pour ne pas l'annoncer deux fois). */
    var lastPrimed: String
        get() = sp.getString("lastPrimed", "")!!
        set(v) = sp.edit().putString("lastPrimed", v).apply()

    /** Les derniers rappels envoyés, pour varier. */
    var recent: List<String>
        get() = sp.getString("recent", "")!!.split(",").filter { it.isNotBlank() }
        set(v) = sp.edit().putString("recent", v.takeLast(12).joinToString(",")).apply()

    /** Comment afficher les rappels : voir Interrupt.MODE_*. Plein écran par défaut. */
    var interruptMode: Int
        get() = sp.getInt("interruptMode", Interrupt.MODE_ALWAYS)
        set(v) = sp.edit().putInt("interruptMode", v).apply()

    /** Secondes pendant lesquelles le plein écran ne peut pas être fermé. */
    var lockSeconds: Int
        get() = sp.getInt("lockSeconds", 10)
        set(v) = sp.edit().putInt("lockSeconds", v).apply()

    /** Carillon avec les rappels plein écran (le mode silencieux du téléphone est toujours respecté). */
    var sound: Boolean
        get() = sp.getBoolean("sound", true)
        set(v) = sp.edit().putBoolean("sound", v).apply()

    /** La tuile « Pause » est dans les réglages rapides (Android nous le dit quand on l'ajoute). */
    var tileAdded: Boolean
        get() = sp.getBoolean("tileAdded", false)
        set(v) = sp.edit().putBoolean("tileAdded", v).apply()

    /** « J'ai un bracelet » (coché à la main dans le guide). */
    var bracelet: Boolean
        get() = sp.getBoolean("bracelet", false)
        set(v) = sp.edit().putBoolean("bracelet", v).apply()

    /** La liste « Bien démarrer » a été masquée. */
    var checklistHidden: Boolean
        get() = sp.getBoolean("checklistHidden", false)
        set(v) = sp.edit().putBoolean("checklistHidden", v).apply()

    /** Sujets du guide déjà lus. */
    fun seen(topic: String) = sp.getBoolean("seen_$topic", false)
    fun markSeen(topic: String) = sp.edit().putBoolean("seen_$topic", true).apply()

    fun plannerSettings() = Planner.Settings(
        startMin, endMin, Planner.PER_DAY[intensity], situations, boostUntil,
        manualSituation, manualUntil, scheduledOffUntil, enabled,
        askDelayMin * 60_000L, confirmedSituation, skippedSituations,
    )

    private fun <T> parse(s: String?, f: (org.json.JSONObject) -> T): List<T> {
        if (s.isNullOrEmpty()) return emptyList()
        return runCatching {
            val a = JSONArray(s)
            (0 until a.length()).mapNotNull { runCatching { f(a.getJSONObject(it)) }.getOrNull() }
        }.getOrDefault(emptyList())
    }
}
