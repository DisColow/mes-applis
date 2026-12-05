package com.discolow.pilote.agent

/** Repère quand l'agent tourne en rond : même action sur le même écran, ou un petit cycle qui se répète. */
object Loops {
    /** [keys] : une clé par action faite (action + écran), dans l'ordre. */
    fun detect(keys: List<String>): Boolean {
        val n = keys.size
        // Trois fois la même chose d'affilée.
        if (n >= 3 && keys[n - 1] == keys[n - 2] && keys[n - 2] == keys[n - 3]) return true
        // Un cycle de 2 ou 3 actions répété deux fois (A B A B, A B C A B C).
        for (p in 2..3) {
            if (n < 2 * p) continue
            val last = keys.subList(n - p, n)
            if (last.toSet().size > 1 && last == keys.subList(n - 2 * p, n - p)) return true
        }
        return false
    }
}
