package com.discolow.sotaque.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.Context
import android.content.ActivityNotFoundException
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.discolow.sotaque.voix.Voix

class MainActivity : ComponentActivity() {
    private val modele: Modele by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { Theme { Appli(modele) } }
    }
    override fun onStart() { super.onStart(); modele.revenir() }
    override fun onStop() { modele.partir(); super.onStop() }
}

fun ouvrirLien(c: Context, lien: String) = ouvrirPremier(c, listOf(Intent(Intent.ACTION_VIEW, Uri.parse(lien))))
fun ouvrirReglagesVoix(c: Context) = ouvrirPremier(c, Voix.reglages())
private fun ouvrirPremier(c: Context, ecrans: List<Intent>) {
    for (i in ecrans) try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: ActivityNotFoundException) {} catch (_: SecurityException) {}
}

@Composable fun Appli(m: Modele) {
    val e by m.etat.collectAsState()
    // Heure et batterie en blanc sur le bandeau bleu, sinon selon le thème.
    val clair = !(LocalTeintes.current.sombre || !e.reglages.accueilli || m.pile.last() == Ecran.Onglet.JOUR)
    val vue = LocalView.current
    LaunchedEffect(clair) { (vue.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, vue).isAppearanceLightStatusBars = clair } }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        AnimatedContent(e.reglages.accueilli, transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(250)) }, label = "accueil") { pret ->
            if (!pret) Bienvenue(m) else Navigation(m)
        }
    }
}

@Composable private fun Navigation(m: Modele) {
    BackHandler(m.pile.size > 1) { m.retour() }
    val haut = m.pile.last()
    val onglet = m.pile.filterIsInstance<Ecran.Onglet>().last()
    var avant by remember { mutableIntStateOf(m.pile.size) }
    Column(Modifier.fillMaxSize()) {
        AnimatedContent(haut, Modifier.weight(1f), transitionSpec = {
            val de = initialState; val vers = targetState
            val d = tween<androidx.compose.ui.unit.IntOffset>(330, easing = FastOutSlowInEasing)
            val sens = if (de is Ecran.Onglet && vers is Ecran.Onglet) vers.ordinal.compareTo(de.ordinal) else if (m.pile.size >= avant) 1 else -1
            // Entre onglets, un léger glissement ; vers une page, elle arrive du côté où l'on va.
            val part = if (de is Ecran.Onglet && vers is Ecran.Onglet) 6 else 3
            avant = m.pile.size
            (slideInHorizontally(d) { sens * it / part } + fadeIn(tween(260, 50))) togetherWith (slideOutHorizontally(d) { -sens * it / (part * 2) } + fadeOut(tween(150)))
        }, label = "écran") { x -> Montrer(m, x) }
        AnimatedVisibility(haut is Ecran.Onglet, enter = expandVertically(tween(260)) + fadeIn(), exit = shrinkVertically(tween(200)) + fadeOut()) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                Ecran.Onglet.entries.forEach { o ->
                    val icone = when (o) { Ecran.Onglet.JOUR -> Icons.Filled.Home; Ecran.Onglet.LECONS -> Icones.Livre; Ecran.Onglet.COACH -> Icones.Bulles; Ecran.Onglet.PROGRES -> Icones.Barres }
                    NavigationBarItem(o == onglet, { m.aller(o) }, { Icon(icone, null) }, label = { Text(o.titre, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer))
                }
            }
        }
    }
}

@Composable fun Montrer(m: Modele, x: Ecran) = when (x) {
    Ecran.Onglet.JOUR -> EcranJour(m)
    Ecran.Onglet.LECONS -> EcranLecons(m)
    Ecran.Onglet.COACH -> EcranCoach(m)
    Ecran.Onglet.PROGRES -> EcranProgres(m)
    is Ecran.Atelier -> EcranAtelier(m, x.etape)
    is Ecran.DetailLecon -> EcranLecon(m, m.contenu.lecons[x.numero])
    is Ecran.Scene -> EcranScene(m, m.contenu.lecons[x.lecon], null)
    is Ecran.Sons -> EcranOreille(m, m.contenu.sons.first { it.id == x.id }, null)
    is Ecran.LireFiche -> EcranFiche(m, x.id)
    Ecran.Reperes -> EcranReperes(m)
    Ecran.Bresil -> EcranBresil(m)
    Ecran.Idees -> EcranIdees(m)
    Ecran.Ressources -> EcranRessources(m)
    Ecran.Etudes -> EcranEtudes(m)
    Ecran.Reglages -> EcranReglages(m)
}
