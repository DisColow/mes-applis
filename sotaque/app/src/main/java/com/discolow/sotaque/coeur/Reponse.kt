package com.discolow.sotaque.coeur

import java.text.Normalizer

enum class Verdict { JUSTE, ACCENTS, PRESQUE, FAUX }

/** Corrige une réponse écrite. Ponctuation et majuscules ne comptent pas ; les accents oubliés sont signalés, pas punis. */
object Reponse {
    fun normaliser(s: String): String = s.lowercase()
        .replace('’', '\'').replace(Regex("[^\\p{L}\\p{N}' ]"), " ").trim().replace(Regex("\\s+"), " ")

    fun sansAccents(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    fun juger(ecrit: String, attendu: String, autres: List<String> = emptyList()): Verdict {
        val e = normaliser(ecrit)
        if (e.isEmpty()) return Verdict.FAUX
        val bonnes = (listOf(attendu) + autres).map(::normaliser)
        if (e in bonnes) return Verdict.JUSTE
        val nu = sansAccents(e)
        val nues = bonnes.map(::sansAccents)
        if (nu in nues) return Verdict.ACCENTS
        // Une faute de frappe passe pour « presque » ; sur un mot très court, elle change le mot.
        return if (nues.any { distance(nu, it) <= it.length / 7 }) Verdict.PRESQUE else Verdict.FAUX
    }

    /** Part des mots attendus que le téléphone a reconnus, dans l'ordre. */
    fun ressemblance(entendu: String, attendu: String): Float {
        val a = sansAccents(normaliser(attendu)).split(" ").filter { it.isNotEmpty() }
        val b = sansAccents(normaliser(entendu)).split(" ").filter { it.isNotEmpty() }
        if (a.isEmpty()) return 0f
        val t = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices) for (j in b.indices)
            t[i + 1][j + 1] = if (a[i] == b[j]) t[i][j] + 1 else maxOf(t[i][j + 1], t[i + 1][j])
        return t[a.size][b.size].toFloat() / a.size
    }

    fun distance(a: String, b: String): Int {
        var avant = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val ligne = IntArray(b.length + 1)
            ligne[0] = i + 1
            for (j in b.indices) ligne[j + 1] = minOf(avant[j + 1] + 1, ligne[j] + 1, avant[j] + if (a[i] == b[j]) 0 else 1)
            avant = ligne
        }
        return avant[b.length]
    }
}
