package com.discolow.priorite.donnees

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/** Télécharge d'avance les cartes autour d'un lieu, pour rouler sans réseau. */
class Preparation(private val cartes: Cartes, private val portee: CoroutineScope) {
    data class Avance(val faits: Int, val total: Int, val rates: Int = 0, val enCours: Boolean = true)

    private val _avance = MutableStateFlow<Avance?>(null)
    val avance: StateFlow<Avance?> = _avance
    private var travail: Job? = null

    fun lancer(lat: Double, lon: Double) {
        if (travail?.isActive == true) return
        val liste = Carre.autour(lat, lon, 2)
        travail = portee.launch {
            var rates = 0
            _avance.value = Avance(0, liste.size)
            liste.forEachIndexed { n, c ->
                if (!cartes.present(c)) {
                    try {
                        cartes.telecharger(c)
                        delay(1_000) // on ménage les serveurs publics
                    } catch (_: IOException) {
                        rates++
                    }
                }
                _avance.value = Avance(n + 1, liste.size, rates)
            }
            _avance.value = Avance(liste.size, liste.size, rates, false)
        }
    }

    fun arreter() {
        travail?.cancel()
        _avance.value = null
    }
}
