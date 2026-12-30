package com.discolow.priorite.conduite

import com.discolow.priorite.coeur.Prochain
import com.discolow.priorite.coeur.Verdict
import kotlinx.coroutines.flow.MutableStateFlow

enum class Phase { ARRET, RECHERCHE_GPS, GPS_COUPE, CARTE_EN_COURS, CARTE_ABSENTE, HORS_ROUTE, PRET }

data class Etat(
    val phase: Phase = Phase.ARRET,
    val rue: String = "",
    val vitesse: Int = 0,
    val prochain: Prochain? = null,
    /** L'alerte affichée en ce moment, tant que le carrefour n'est pas passé. */
    val alerte: Verdict? = null,
    val signales: Int = 0,
)

/** L'état de la conduite, partagé entre le service et les écrans. */
object Conduite {
    val etat = MutableStateFlow(Etat())

    /** L'appli est-elle sous les yeux du conducteur ? Sinon la bulle prend le relais. */
    @Volatile
    var visible = false
}
