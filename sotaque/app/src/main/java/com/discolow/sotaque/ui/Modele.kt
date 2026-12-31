package com.discolow.sotaque.ui

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.discolow.sotaque.coeur.*
import com.discolow.sotaque.donnees.Coffre
import com.discolow.sotaque.rappel.Rappel
import com.discolow.sotaque.voix.Micro
import com.discolow.sotaque.voix.Voix
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface Ecran {
    enum class Onglet(val titre: String) : Ecran { JOUR("Séance"), LECONS("Leçons"), COACH("Coach"), PROGRES("Progrès") }
    data class Atelier(val etape: Etape) : Ecran
    data class DetailLecon(val numero: Int) : Ecran
    data class Scene(val lecon: Int) : Ecran
    data class Sons(val id: String) : Ecran
    data class LireFiche(val id: String) : Ecran
    data object Reperes : Ecran
    data object Bresil : Ecran
    data object Idees : Ecran
    data object Ressources : Ecran
    data object Etudes : Ecran
    data object Reglages : Ecran
}

class Modele(app: Application) : AndroidViewModel(app) {
    private val coffre = Coffre.de(app)
    val etat = coffre.etat
    val contenu = Coffre.contenu(app)
    val seance = Seance(contenu)
    val voix = Voix(app)
    val micro = Micro(app)

    val pile = mutableStateListOf<Ecran>(Ecran.Onglet.JOUR)
    var aujourdhui by mutableLongStateOf(LocalDate.now().toEpochDay()); private set
    /** Vrai juste après la dernière étape du jour : l'accueil lance les confettis. */
    var fete by mutableStateOf(false)
    private var parole: Job? = null
    private var dernier = 0L

    init { voix.coupees = etat.value.reglages.voixCoupees }

    fun revenir() { // l'appli repasse au premier plan
        aujourdhui = LocalDate.now().toEpochDay()
        dernier = 0L
        if (voix.info.value.etat != com.discolow.sotaque.voix.EtatVoix.PRETE) voix.ouvrir()
        Rappel.effacer(getApplication())
    }
    fun partir() { voix.taire(); micro.oublier(); dernier = 0L }

    fun aller(e: Ecran) {
        taire()
        if (e is Ecran.Onglet) { pile.clear(); pile += Ecran.Onglet.JOUR; if (e != Ecran.Onglet.JOUR) pile += e } else if (pile.last() != e) pile += e
        dernier = SystemClock.elapsedRealtime()
    }
    fun retour() { taire(); micro.oublier(); if (pile.size > 1) pile.removeAt(pile.lastIndex) }
    fun remplacer(e: Ecran) { taire(); micro.oublier(); if (pile.size > 1) pile.removeAt(pile.lastIndex); aller(e) }

    fun dire(texte: String, qui: Int = 0, lent: Boolean = false, nom: String? = null) {
        parole?.cancel()
        parole = viewModelScope.launch { voix.dire(texte, qui, vitesse(lent), nom) }
    }
    fun vitesse(lent: Boolean = false) = if (lent) .6f else if (etat.value.reglages.lent) .82f else 1f
    fun taire() { parole?.cancel(); parole = null; voix.taire() }

    /** Compte le temps d'étude : l'écart entre deux gestes, plafonné pour ne pas compter les pauses. */
    fun toucher() {
        val t = SystemClock.elapsedRealtime()
        val s = if (dernier == 0L) 0 else ((t - dernier) / 1000).coerceAtMost(60).toInt()
        dernier = t
        if (s > 0) coffre.changer { e -> e.changerJour(aujourdhui) { it.copy(secondes = it.secondes + s) } }
    }

    fun noter(c: Carte, n: Note) {
        toucher()
        coffre.changer { e ->
            val neuve = c.cle !in e.cartes && c.sens == Sens.COMPRENDRE
            e.noter(c, n, aujourdhui).let { if (neuve) it.changerJour(aujourdhui) { j -> j.copy(nouvelles = j.nouvelles + 1) } else it }
        }
    }
    fun noterSon(s: Son, juste: Boolean) {
        toucher()
        coffre.changer { e -> val o = e.oreille[s.id] ?: Oreille(); e.copy(oreille = e.oreille + (s.id to Oreille(o.essais + 1, o.justes + if (juste) 1 else 0))) }
    }
    fun finirDialogue(lecon: Int) { toucher(); coffre.changer { it.copy(dialogues = it.dialogues + (lecon to aujourdhui)) } }

    fun finir(x: Etape) {
        toucher()
        val avant = seance.plan(etat.value, aujourdhui).all { it.etape in etat.value.jour(aujourdhui).etapes }
        coffre.changer { e -> e.changerJour(aujourdhui) { it.copy(etapes = it.etapes + x) } }
        if (!avant && suivante() == null) fete = true
    }
    fun suivante(): Etape? = seance.plan(etat.value, aujourdhui).map { it.etape }.firstOrNull { it !in etat.value.jour(aujourdhui).etapes }

    fun connaitDeja(l: Lecon) = coffre.changer { e ->
        l.phrases.filterNot(e::connait).fold(e) { a, p -> Sens.entries.fold(a) { b, s -> b.noter(Carte(p.id, s), Note.FACILE, aujourdhui) } }
    }
    fun lire(fiche: String) = coffre.changer { it.copy(lus = it.lus + fiche) }

    fun regler(f: (Reglages) -> Reglages) {
        coffre.changer { it.copy(reglages = f(it.reglages)) }
        voix.coupees = etat.value.reglages.voixCoupees
        Rappel.programmer(getApplication(), etat.value)
    }
    fun effacer() { coffre.changer { Etat(reglages = it.reglages) }; aller(Ecran.Onglet.JOUR) }

    override fun onCleared() { voix.fermer(); micro.oublier() }
}
