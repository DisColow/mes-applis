package com.discolow.defile.service

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Applis gérées et comment y reconnaître l'écran Shorts / Reels. */
enum class Target(
    val label: String,
    val packages: List<String>,
    /** Morceaux d'identifiants de vue du lecteur plein écran (null = toute l'appli est un fil de vidéos). */
    val viewIdParts: List<String>?,
) {
    YOUTUBE("YouTube Shorts", listOf("com.google.android.youtube"), listOf("reel_", "shorts")),
    INSTAGRAM("Instagram Reels", listOf("com.instagram.android"), listOf("clips_")),
    TIKTOK("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"), null);

    val key get() = "app_" + name.lowercase()

    companion object {
        fun of(pkg: CharSequence?): Target? = entries.firstOrNull { pkg?.toString() in it.packages }
    }
}

/** Réglages de l'appli (partagés entre l'écran principal, le service et la tuile). */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("defile", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean("enabled", true)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    fun appOn(t: Target) = sp.getBoolean(t.key, true)
    fun setAppOn(t: Target, v: Boolean) = sp.edit().putBoolean(t.key, v).apply()

    /** Attente après la fin de la vidéo, avant de passer à la suivante (secondes). */
    var delaySec: Int
        get() = sp.getInt("delay", 0)
        set(v) = sp.edit().putInt("delay", v).apply()

    /** Passer quand même après cette durée si aucune fin n'est repérée (0 = jamais). */
    var maxSec: Int
        get() = sp.getInt("max", 0)
        set(v) = sp.edit().putInt("max", v).apply()

    private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

    val countToday: Int get() = if (sp.getString("countDay", "") == today()) sp.getInt("count", 0) else 0
    val countTotal: Int get() = sp.getInt("countTotal", 0)

    fun countOne() {
        sp.edit().putString("countDay", today()).putInt("count", countToday + 1)
            .putInt("countTotal", countTotal + 1).apply()
    }

    fun registerListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = sp.registerOnSharedPreferenceChangeListener(l)
    fun unregisterListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = sp.unregisterOnSharedPreferenceChangeListener(l)
}

/** Ce que fait le service, pour l'écran principal : état courant et derniers événements. */
object Journal {
    @Volatile var running = false
    @Volatile var status: String = "Service arrêté"
    private val lines = ArrayDeque<String>()

    @Synchronized
    fun log(msg: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        lines.addFirst("$t  $msg")
        while (lines.size > 40) lines.removeLast()
    }

    @Synchronized
    fun lines(): List<String> = lines.toList()
}
