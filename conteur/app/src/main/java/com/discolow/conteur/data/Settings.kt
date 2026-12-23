package com.discolow.conteur.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Réglages, observables par l'interface. */
class Settings(context: Context) {
    private val p = context.getSharedPreferences("conteur", Context.MODE_PRIVATE)

    private var _useAi by mutableStateOf(p.getBoolean("useAi", true))
    var useAi: Boolean get() = _useAi; set(v) { _useAi = v; p.edit().putBoolean("useAi", v).apply() }

    private var _model by mutableStateOf(p.getString("model", "e2b")!!)
    var model: String get() = _model; set(v) { _model = v; p.edit().putString("model", v).apply() }

    private var _aiEyes by mutableStateOf(p.getBoolean("aiEyes", false))
    /** L'IA lit elle-même les photos des pages. */
    var aiEyes: Boolean get() = _aiEyes; set(v) { _aiEyes = v; p.edit().putBoolean("aiEyes", v).apply() }

    private var _speed by mutableFloatStateOf(p.getFloat("speed", 1f))
    var speed: Float get() = _speed; set(v) { _speed = v; p.edit().putFloat("speed", v).apply() }

    private var _fine by mutableStateOf(p.getBoolean("fine", true))
    /** Voix plus soignée, plus longue à préparer. */
    var fine: Boolean get() = _fine; set(v) { _fine = v; p.edit().putBoolean("fine", v).apply() }

    private var _natural by mutableStateOf(p.getBoolean("natural", true))
    /** Les voix naturelles plutôt que les légères, si elles sont téléchargées. */
    var natural: Boolean get() = _natural; set(v) { _natural = v; p.edit().putBoolean("natural", v).apply() }

    private var _act by mutableStateOf(p.getBoolean("act", true))
    /** Jouer le ton que donne le texte (« soupira Taylor »). */
    var act: Boolean get() = _act; set(v) { _act = v; p.edit().putBoolean("act", v).apply() }

    private var _oneVoice by mutableStateOf(p.getBoolean("oneVoice", false))
    /** Tout lire avec la voix du narrateur. */
    var oneVoice: Boolean get() = _oneVoice; set(v) { _oneVoice = v; p.edit().putBoolean("oneVoice", v).apply() }

    private var _textSize by mutableFloatStateOf(p.getFloat("textSize", 19f))
    var textSize: Float get() = _textSize; set(v) { _textSize = v; p.edit().putFloat("textSize", v).apply() }

    /** Où on en est dans chaque livre : page, paragraphe et position dans le paragraphe. */
    fun position(book: String): Triple<String, Int, Int>? = p.getString("pos_$book", null)?.split('|')?.takeIf { it.size == 3 }?.let { Triple(it[0], it[1].toInt(), it[2].toInt()) }
    fun position(book: String, page: String, para: Int, at: Int) = p.edit().putString("pos_$book", "$page|$para|$at").apply()
    fun forget(book: String) = p.edit().remove("pos_$book").apply()
}
