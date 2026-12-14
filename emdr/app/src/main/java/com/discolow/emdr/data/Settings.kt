package com.discolow.emdr.data

import android.content.Context
import com.discolow.emdr.bls.BlsConfig

/** Réglages de la stimulation, lieu sûr et préférences, rangés dans le téléphone. */
class Settings(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("emdr", Context.MODE_PRIVATE)

    var accepted: Boolean
        get() = p.getBoolean("accepted", false)
        set(v) = p.edit().putBoolean("accepted", v).apply()

    var period: Float
        get() = p.getFloat("period", 1.2f)
        set(v) = p.edit().putFloat("period", v).apply()
    var passes: Int
        get() = p.getInt("passes", 24)
        set(v) = p.edit().putInt("passes", v).apply()
    var visual: Int
        get() = p.getInt("visual", BlsConfig.VISUAL_BALL)
        set(v) = p.edit().putInt("visual", v).apply()
    var sound: Int
        get() = p.getInt("sound", 1)
        set(v) = p.edit().putInt("sound", v).apply()
    var vibrate: Boolean
        get() = p.getBoolean("vibrate", false)
        set(v) = p.edit().putBoolean("vibrate", v).apply()
    var color: Int
        get() = p.getInt("color", 0)
        set(v) = p.edit().putInt("color", v).apply()
    var size: Int
        get() = p.getInt("size", 1)
        set(v) = p.edit().putInt("size", v).apply()
    var smooth: Boolean
        get() = p.getBoolean("smooth", true)
        set(v) = p.edit().putBoolean("smooth", v).apply()
    var diagonal: Boolean
        get() = p.getBoolean("diagonal", false)
        set(v) = p.edit().putBoolean("diagonal", v).apply()
    var counter: Boolean
        get() = p.getBoolean("counter", true)
        set(v) = p.edit().putBoolean("counter", v).apply()

    // Lieu sûr (ressource de stabilisation).
    var safeName: String
        get() = p.getString("safeName", "") ?: ""
        set(v) = p.edit().putString("safeName", v).apply()
    var safeDescription: String
        get() = p.getString("safeDesc", "") ?: ""
        set(v) = p.edit().putString("safeDesc", v).apply()
    var safeSenses: String
        get() = p.getString("safeSenses", "") ?: ""
        set(v) = p.edit().putString("safeSenses", v).apply()
    var safeWord: String
        get() = p.getString("safeWord", "") ?: ""
        set(v) = p.edit().putString("safeWord", v).apply()

    val hasSafePlace get() = safeName.isNotBlank() || safeDescription.isNotBlank()

    /** La configuration à utiliser pour une série ; [passes] / [period] permettent de forcer une série courte et lente. */
    fun config(passes: Int = this.passes, period: Float = this.period) = BlsConfig(
        period = period.toDouble(), passes = passes, visual = visual, sound = sound, vibrate = vibrate,
        color = color, size = size, smooth = smooth, diagonal = diagonal, counter = counter,
    )

    // Carnet des séances (JSON).
    var journalJson: String
        get() = p.getString("journal", "[]") ?: "[]"
        set(v) = p.edit().putString("journal", v).apply()
}
