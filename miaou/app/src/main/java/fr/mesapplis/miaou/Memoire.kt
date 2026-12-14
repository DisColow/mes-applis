package fr.mesapplis.miaou

import android.content.Context

/** Ce que Miaou retient d'une fois sur l'autre : la voix du chat et les dernières phrases. */
class Memoire(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("miaou", Context.MODE_PRIVATE)

    var voix: Voix
        get() = Voix.values().firstOrNull { it.name == prefs.getString("voix", null) } ?: Voix.CHAT
        set(v) = prefs.edit().putString("voix", v.name).apply()

    /** Les dernières phrases traduites, la plus récente en premier. */
    var historique: List<String>
        get() = prefs.getString("historique", "")!!.split('\n').filter { it.isNotBlank() }
        set(v) = prefs.edit().putString("historique", v.take(MAX).joinToString("\n")).apply()

    fun retenir(phrase: String) {
        val p = phrase.replace('\n', ' ').trim()
        if (p.isEmpty()) return
        historique = listOf(p) + historique.filter { !it.equals(p, ignoreCase = true) }
    }

    companion object { const val MAX = 8 }
}
