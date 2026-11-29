package fr.mesapplis.cadran

import android.content.Context

/** Réglages de l'appli. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("cadran", Context.MODE_PRIVATE)

    /** Agendas affichés ; null = tous les agendas visibles du téléphone. */
    var calendars: Set<Long>?
        get() = sp.getStringSet("calendars", null)?.mapNotNull { it.toLongOrNull() }?.toSet()
        set(v) = sp.edit().apply {
            if (v == null) remove("calendars") else putStringSet("calendars", v.map { it.toString() }.toSet())
        }.apply()

    /** Midi en haut du cadran (sinon minuit en haut). */
    var noonTop: Boolean
        get() = sp.getBoolean("noonTop", false)
        set(v) = sp.edit().putBoolean("noonTop", v).apply()
}
