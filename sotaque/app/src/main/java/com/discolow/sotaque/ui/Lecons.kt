package com.discolow.sotaque.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.discolow.sotaque.coeur.*

@Composable fun EnTetePage(titre: String, sousTitre: String) {
    Column(Modifier.statusBarsPadding().padding(top = 18.dp, bottom = 4.dp)) {
        Text(titre, style = MaterialTheme.typography.headlineMedium)
        Discret(sousTitre)
    }
}

@Composable fun Ligne(titre: String, detail: String, icone: androidx.compose.ui.graphics.vector.ImageVector, fond: androidx.compose.ui.graphics.Color, encre: androidx.compose.ui.graphics.Color, fin: String? = null, onClick: () -> Unit) =
    Carton(onClick = onClick, marge = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pastille(icone, fond, encre)
            Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(titre, style = MaterialTheme.typography.titleMedium); Discret(detail) }
            if (fin != null) Text(fin, Modifier.padding(start = 8.dp), color = encre, style = MaterialTheme.typography.labelLarge)
        }
    }

@Composable fun EcranLecons(m: Modele) {
    val e by m.etat.collectAsState()
    val k = LocalTeintes.current
    LazyColumn(contentPadding = PaddingValues(20.dp, 0.dp, 20.dp, 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { EnTetePage("Leçons", "${m.contenu.phrases.size} phrases utiles, dans l'ordre. Ta séance avance toute seule.") }
        itemsIndexed(m.contenu.lecons) { n, l ->
            val vues = l.phrases.count(e::connait)
            Carton(onClick = { m.aller(Ecran.DetailLecon(n)) }, marge = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Anneau(vues / l.phrases.size.toFloat(), 52.dp, if (vues == l.phrases.size) k.vert else MaterialTheme.colorScheme.primary) {
                        if (vues == l.phrases.size) Icon(Icons.Filled.Check, "Vue", Modifier.size(24.dp), k.vert) else Text("${n + 1}", style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(l.titre, style = MaterialTheme.typography.titleLarge); Discret(l.but) }
                }
            }
        }
        item { Titre("Entraîner l'oreille") }
        itemsIndexed(m.contenu.sons) { _, s ->
            val o = e.oreille[s.id]
            Ligne(s.titre, s.paires.first().let { "${it.a.pt} ou ${it.b.pt} ?" }, Icones.Oreille, k.vertClair, k.vert, if (o != null && o.essais >= 8) "${o.justes * 100 / o.essais} %" else null) { m.aller(Ecran.Sons(s.id)) }
        }
        item { Titre("Repères") }
        item { Ligne("Les sons du Portugal", "Comment ça se prononce, avec des exemples", Icones.Son, k.bleuClair, MaterialTheme.colorScheme.primary) { m.aller(Ecran.Reperes) } }
        item { Ligne("Portugal ou Brésil ?", "Les mots et tournures qui changent", Icones.Bulles, k.ocreClair, MaterialTheme.colorScheme.secondary) { m.aller(Ecran.Bresil) } }
    }
}

@Composable fun EcranLecon(m: Modele, l: Lecon) {
    val e by m.etat.collectAsState()
    var sur by remember { mutableStateOf(false) }
    val nouvelles = l.phrases.count { !e.connait(it) }
    Page("${l.numero + 1}. ${l.titre}", m::retour) {
        Discret(l.but)
        Ligne("Le dialogue : ${l.dialogue.titre}", "Écouter, lire, comprendre", Icons.Filled.PlayArrow, LocalTeintes.current.bleuClair, MaterialTheme.colorScheme.primary) { m.aller(Ecran.Scene(l.numero)) }
        l.phrases.forEach { p ->
            val s = e.cartes[Carte(p.id, Sens.DIRE).cle]
            Carton(onClick = { m.dire(p.pt) }, marge = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(p.pt, style = MaterialTheme.typography.titleLarge); Discret(p.fr) }
                    // Quatre points : solidité du souvenir, de « nouveau » à « installé ».
                    val niveau = when { s == null -> 0; s.solidite < 4 -> 1; s.solidite < 10 -> 2; s.solidite < Memoire.INSTALLE -> 3; else -> 4 }
                    val nom = listOf("pas encore vue", "toute fraîche", "en route", "presque installée", "installée")[niveau]
                    val plein = LocalTeintes.current.vert; val vide = MaterialTheme.colorScheme.outlineVariant
                    androidx.compose.foundation.Canvas(Modifier.padding(start = 10.dp).size(34.dp, 8.dp).semantics { contentDescription = nom }) {
                        for (i in 0..3) drawCircle(if (i < niveau) plein else vide, size.height / 2, androidx.compose.ui.geometry.Offset(size.height / 2 + i * (size.width - size.height) / 3, size.height / 2))
                    }
                }
                if (p.astuce.isNotEmpty()) Text(p.astuce, Modifier.padding(top = 6.dp), MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (nouvelles > 0) Bouton("Je connais déjà cette leçon", Modifier.fillMaxWidth(), Genre.SIMPLE) { sur = true }
    }
    if (sur) Popup("Tu connais tout ça ?", "Je ne te présenterai pas ces ${Seance.pluriel(nouvelles, "phrase")}. Je te les demanderai quand même dans une quinzaine de jours, pour vérifier.", "Oui, je connais",
        { m.connaitDeja(l); sur = false }, { sur = false }, "Annuler", Humeur.PENSE)
}

@Composable fun EcranReperes(m: Modele) = Page("Les sons du Portugal", m::retour) {
    BulleZe(Parole("Pas besoin de tout retenir. Lis, écoute, et reviens-y quand un son te résiste."))
    m.contenu.reperes.forEach { r ->
        Carton {
            Text(r.titre, style = MaterialTheme.typography.titleLarge)
            Text(r.explication, Modifier.padding(vertical = 6.dp), style = MaterialTheme.typography.bodyMedium)
            r.exemples.forEach { x ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ m.dire(x.pt) }) { Icon(Icones.Son, "Écouter ${x.pt}", tint = MaterialTheme.colorScheme.primary) }
                    Text(x.pt, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge); Discret(x.fr)
                }
            }
        }
    }
}

@Composable fun EcranBresil(m: Modele) = Page("Portugal ou Brésil ?", m::retour) {
    BulleZe(Parole("Beaucoup de cours en ligne enseignent le portugais du Brésil. Voici ce qui change. Touche une ligne pour entendre la version du Portugal."))
    Carton(marge = 8.dp) {
        Row(Modifier.padding(10.dp, 6.dp)) { listOf("Portugal", "Brésil").forEach { Text(it, Modifier.weight(1f), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge) } }
        m.contenu.variantes.forEach { v ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface({ m.dire(v.portugal) }, Modifier.fillMaxWidth(), color = androidx.compose.ui.graphics.Color.Transparent) {
                Column(Modifier.padding(10.dp, 10.dp)) {
                    Row { Text(v.portugal, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge); Text(v.bresil, Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge) }
                    Discret(v.fr)
                }
            }
        }
    }
    Discret("Un Brésilien et un Portugais se comprennent. Mais si tu vas au Portugal, entraîne ton oreille avec des voix du Portugal.")
}
