package com.discolow.sotaque.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.discolow.sotaque.coeur.*
import com.discolow.sotaque.voix.EtatVoix
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

fun icone(e: Etape) = when (e) {
    Etape.RAPPEL -> Icones.Rejouer; Etape.NOUVEAU -> Icones.Livre; Etape.OREILLE -> Icones.Oreille
    Etape.HISTOIRE -> Icones.Bulles; Etape.PAROLE -> Icones.Micro; Etape.VITESSE -> Icones.Eclair
}

@Composable fun couleurs(e: Etape): Pair<Color, Color> {
    val k = LocalTeintes.current
    return when (e) {
        Etape.RAPPEL, Etape.VITESSE -> k.ocreClair to MaterialTheme.colorScheme.secondary
        Etape.NOUVEAU, Etape.HISTOIRE -> k.bleuClair to MaterialTheme.colorScheme.primary
        Etape.OREILLE -> k.vertClair to k.vert
        Etape.PAROLE -> k.rougeClair to k.rouge
    }
}

@Composable fun EcranJour(m: Modele, heure: Int = LocalTime.now().hour) {
    val e by m.etat.collectAsState()
    val info by m.voix.info.collectAsState()
    val jour = m.aujourdhui
    val plan = remember(e, jour) { m.seance.plan(e, jour) }
    val faites = e.jour(jour).etapes
    val suivante = plan.firstOrNull { it.etape !in faites }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            EnTete(166.dp) {
                Column(Modifier.statusBarsPadding().padding(22.dp, 14.dp, 8.dp, 0.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Ze.salut(heure) + (if (e.reglages.prenom.isBlank()) "" else ", ${e.reglages.prenom.trim()}") + " !", Modifier.weight(1f).semantics { heading() },
                            Color.White, style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                        IconButton({ m.aller(Ecran.Reglages) }) { Icon(Icons.Filled.Settings, "Réglages", tint = Color.White) }
                    }
                    Semaine(e, jour)
                }
            }
            Column(Modifier.padding(20.dp, 16.dp, 20.dp, 26.dp), Arrangement.spacedBy(12.dp)) {
                val p = remember(e.reglages, faites, jour) { Ze.accueil(e, jour, plan) }
                BulleZe(p, onPourquoi = p.fiche?.let { f -> { m.aller(Ecran.LireFiche(f)) } })
                if (info.etat == EtatVoix.ABSENTE) AideVoix(m)
                val reste = plan.filter { it.etape !in faites }.sumOf { it.minutes }
                if (suivante != null) Bouton((if (faites.isEmpty()) "Commencer" else "Continuer") + "  ·  environ $reste min", Modifier.fillMaxWidth()) { m.aller(Ecran.Atelier(suivante.etape)) }
                Titre(if (suivante == null) "Ta séance est faite" else "Ta séance")
                plan.forEach { x -> LigneEtape(x, x.etape in faites, x == suivante) { m.aller(Ecran.Atelier(x.etape)) } }
                Titre("Dans la vraie vie")
                Carton(fond = LocalTeintes.current.ocreClair, bord = null) {
                    Text(Ze.mission(jour), style = MaterialTheme.typography.titleMedium)
                    Discret("Une petite mission facultative. Le portugais s'apprend surtout hors de l'appli.", Modifier.padding(top = 4.dp))
                }
            }
        }
        if (m.fete) { Confettis(); LaunchedEffect(Unit) { kotlinx.coroutines.delay(2700); m.fete = false } }
    }
}

/** Les sept derniers jours. Un jour vide reste neutre : ni rouge, ni série « cassée ». */
@Composable private fun Semaine(e: Etat, jour: Long) {
    val k = LocalTeintes.current
    val n = e.joursActifs(jour - 6, jour)
    Row(Modifier.fillMaxWidth().padding(end = 14.dp, top = 4.dp).semantics(true) { contentDescription = "$n jours sur les 7 derniers" }, Arrangement.SpaceBetween) {
        for (j in jour - 6..jour) {
            val fait = e.jour(j).etapes.isNotEmpty()
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(LocalDate.ofEpochDay(j).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.FRENCH), color = Color.White.copy(alpha = if (j == jour) 1f else .8f), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.size(30.dp).clip(CircleShape).background(if (fait) k.ocre else Color.White.copy(alpha = if (j == jour) .38f else .2f)), Alignment.Center) {
                    if (fait) Icon(Icons.Filled.Check, null, Modifier.size(18.dp), Color(0xFF3A2700))
                }
            }
        }
    }
}

@Composable private fun LigneEtape(x: EtapePrevue, faite: Boolean, courante: Boolean, onClick: () -> Unit) {
    val (fond, encre) = couleurs(x.etape)
    val k = LocalTeintes.current
    val bord by animateColorAsState(if (courante) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "bord")
    Carton(bord = bord, onClick = onClick, marge = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (faite) Pastille(Icons.Filled.Check, k.vertClair, k.vert) else Pastille(icone(x.etape), fond, encre)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(x.etape.titre, style = MaterialTheme.typography.titleMedium)
                Discret(if (faite && x.detail == "Fait") x.etape.sousTitre else x.detail)
            }
            Text(if (faite) "Fait" else "${x.minutes.coerceAtLeast(1)} min", color = if (faite) k.vert else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
    }
}
