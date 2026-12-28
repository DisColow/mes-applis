package com.discolow.neant.son

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

enum class Mode {
    /** Volume média coupé : rien à installer. */
    SIMPLE,

    /** Son réellement envoyé dans une sortie vide, grâce à Shizuku. */
    NEANT,
}

enum class Phase { ETEINT, DEMARRAGE, ACTIF }

enum class Probleme { SHIZUKU_ARRETE, SHIZUKU_A_AUTORISER, SHIZUKU_PERDU, REDIRECTION_REFUSEE, VOLUME_BLOQUE }

data class Erreur(val probleme: Probleme, val detail: String? = null)

data class Situation(val phase: Phase = Phase.ETEINT, val erreur: Erreur? = null)

/** Ce que fait l'appli en ce moment, partagé entre l'écran, le bouton rapide et le service. */
object Etat {
    val situation = MutableStateFlow(Situation())
}

class Reglages(contexte: Context) {
    private val prefs = contexte.getSharedPreferences("neant", Context.MODE_PRIVATE)

    var mode: Mode
        get() = runCatching { Mode.valueOf(prefs.getString("mode", null)!!) }.getOrDefault(Mode.SIMPLE)
        set(v) = prefs.edit().putString("mode", v.name).apply()

    /** Vrai tant que c'est nous qui avons coupé le volume média (pour le rendre quoi qu'il arrive). */
    var volumeCoupeParNous: Boolean
        get() = prefs.getBoolean("volumeCoupe", false)
        set(v) = prefs.edit().putBoolean("volumeCoupe", v).apply()
}
