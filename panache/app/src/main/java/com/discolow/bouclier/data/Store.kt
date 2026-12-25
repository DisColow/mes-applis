package com.discolow.bouclier.data

import android.content.Context
import org.json.JSONArray

/** Tout ce que l'appli garde dans le téléphone (rien ne sort sans que tu l'envoies toi-même). */
class Store(ctx: Context) {
    companion object {
        /** Combien de questions vues on retient pour éviter de les reposer trop vite. */
        const val RECENT = 250
    }

    private val p = ctx.applicationContext.getSharedPreferences("bouclier", Context.MODE_PRIVATE)

    var accepted: Boolean
        get() = p.getBoolean("accepted", false)
        set(v) = p.edit().putBoolean("accepted", v).apply()

    /** Accords : 0 = « prêt(e) », 1 = « prêt », 2 = « prête ». */
    var gender: Int
        get() = p.getInt("gender", 0)
        set(v) = p.edit().putInt("gender", v).apply()

    /** Thème : 0 = comme le téléphone, 1 = clair, 2 = sombre. */
    var theme: Int
        get() = p.getInt("theme", 0)
        set(v) = p.edit().putInt("theme", v).apply()

    /** Animations entre les écrans : 0 = glissement, 1 = fondu seul (plus doux), 2 = aucune. */
    var motion: Int
        get() = p.getInt("motion", 0)
        set(v) = p.edit().putInt("motion", v).apply()

    // ——— Cartes ———
    fun drawCard(situation: String): Card {
        val ids = Cards.of(situation).map { it.id }
        val (id, rest) = Deck.draw(ids, p.getString("deck_$situation", "") ?: "", p.getString("last_$situation", null))
        p.edit().putString("deck_$situation", rest).putString("last_$situation", id).apply()
        return Cards.byId(id)!!
    }

    var favorites: Set<String>
        get() = p.getStringSet("favorites", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("favorites", v).apply()

    fun toggleFavorite(id: String): Boolean {
        val f = favorites.toMutableSet()
        val on = if (id in f) { f.remove(id); false } else { f.add(id); true }
        favorites = f
        return on
    }

    /** Phrases écrites à la main (« Mes phrases »). */
    var phrases: List<String>
        get() = try { JSONArray(p.getString("phrases", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { emptyList() }
        set(v) = p.edit().putString("phrases", JSONArray(v).toString()).apply()

    // ——— Entraînement ———
    /** Scénarios réussis (bonne réponse trouvée). */
    var trained: Set<String>
        get() = p.getStringSet("trained", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("trained", v).apply()

    // ——— Coaching guidé ———
    /** Leçons terminées. */
    var lessonsDone: Set<String>
        get() = p.getStringSet("lessonsDone", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("lessonsDone", v).apply()

    /** Phrase préparée pour une leçon (utilisée pendant la répétition). */
    fun lessonPhrase(id: String): String = p.getString("phrase_$id", "") ?: ""
    fun setLessonPhrase(id: String, v: String) = p.edit().putString("phrase_$id", v).apply()

    /** Défis : leçon → 1 = accepté (en cours), 2 = réussi. */
    fun challenge(id: String): Int = p.getInt("challenge_$id", 0)
    fun setChallenge(id: String, v: Int) = p.edit().putInt("challenge_$id", v).apply()

    // ——— Atelier repartie ———
    /** Les jokers choisis (phrases passe-partout à apprendre par cœur). */
    var jokers: List<String>
        get() = try { JSONArray(p.getString("jokers", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { emptyList() }
        set(v) = p.edit().putString("jokers", JSONArray(v).toString()).apply()

    /** Meilleur score (sur une série) pour chaque niveau d'entraînement. */
    fun repartieBest(level: Int): Int = p.getInt("repartieBest_$level", -1)
    fun setRepartieBest(level: Int, v: Int) = p.edit().putInt("repartieBest_$level", v).apply()

    // ——— Quiz ———
    /** Meilleur score (sur 10) pour un thème, -1 si jamais joué. */
    fun quizBest(theme: String): Int = p.getInt("quizBest_$theme", -1)
    fun setQuizBest(theme: String, v: Int) = p.edit().putInt("quizBest_$theme", v).apply()

    /** Quiz chronométré : le niveau choisi (-1 = sans chrono). */
    var quizLevel: Int
        get() = p.getInt("quizLevel", -1)
        set(v) = p.edit().putInt("quizLevel", v).apply()

    /** Les questions ratées, pour les revoir. */
    var quizMissed: Set<String>
        get() = p.getStringSet("quizMissed", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("quizMissed", v).apply()

    /** Les dernières questions vues (les plus récentes à la fin), pour ne pas tourner en rond. */
    var quizRecent: List<String>
        get() = (p.getString("quizRecent", "") ?: "").split(",").filter { it.isNotBlank() }
        set(v) = p.edit().putString("quizRecent", v.takeLast(RECENT).joinToString(",")).apply()

    fun sawQuestions(ids: List<String>) { quizRecent = (quizRecent - ids.toSet()) + ids }

    // ——— Parcours mémoire ———

    /** L'état de chaque carte révisée (boîte, jour de retour). */
    var cards: Map<String, CardState>
        get() = (p.getString("memCards", "") ?: "").split(";").mapNotNull { e ->
            val i = e.indexOf('=')
            if (i <= 0) null else CardState.parse(e.substring(i + 1))?.let { e.substring(0, i) to it }
        }.toMap()
        set(v) = p.edit().putString("memCards", v.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()

    fun setCard(id: String, st: CardState) { cards = cards + (id to st) }

    /** Nombre de cartes au plus par révision du jour (5, 15 ou 30). */
    var memLimit: Int
        get() = p.getInt("memLimit", 15)
        set(v) = p.edit().putInt("memLimit", v).apply()

    /** Heure du rappel quotidien (-1 = pas de rappel). */
    var reminderHour: Int
        get() = p.getInt("reminderHour", -1)
        set(v) = p.edit().putInt("reminderHour", v).apply()

    /** Mes propres plans « si… alors… », rangés dans une étape du parcours. */
    var userPlans: List<Pair<String, Plan>>
        get() = try {
            val arr = JSONArray(p.getString("userPlans", "[]"))
            (0 until arr.length()).map { arr.getJSONArray(it) }.map { it.getString(0) to Plan(it.getString(1), it.getString(2), it.getString(3)) }
        } catch (e: Exception) { emptyList() }
        set(v) = p.edit().putString("userPlans", JSONArray(v.map { (step, pl) -> JSONArray(listOf(step, pl.id, pl.ifText, pl.thenText)) }).toString()).apply()

    // ——— Applis de rencontre ———
    /** Un texte libre gardé dans le téléphone (brouillons du profil, du message à relire…). */
    fun note(key: String): String = p.getString("note_$key", "") ?: ""
    fun setNote(key: String, v: String) = p.edit().putString("note_$key", v).apply()

    // ——— Carnet ———
    var entries: List<Entry>
        get() = Entry.parse(p.getString("journal", "[]") ?: "[]")
        set(v) = p.edit().putString("journal", Entry.serialize(v)).apply()

    fun save(e: Entry) { entries = entries.filter { it.id != e.id } + e }
    fun delete(id: Long) { entries = entries.filter { it.id != id } }
}

/** Remplace « {e} » selon l'accord choisi : « prêt{e} » → « prêt(e) », « prêt » ou « prête ». */
fun agree(text: String, gender: Int): String =
    (if (!text.contains('{')) text else text.replace("{e}", when (gender) { 1 -> ""; 2 -> "e"; else -> "(e)" }))
        // Espaces insécables dans les guillemets, pour que « et » ne restent jamais seuls en bout de ligne.
        .replace("« ", "«\u00A0").replace(" »", "\u00A0»")
