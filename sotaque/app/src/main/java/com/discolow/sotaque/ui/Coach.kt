package com.discolow.sotaque.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.discolow.sotaque.coeur.*

@Composable fun EcranCoach(m: Modele) {
    val e by m.etat.collectAsState()
    val k = LocalTeintes.current
    var souci by remember { mutableStateOf<Souci?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp, 0.dp, 20.dp, 26.dp), Arrangement.spacedBy(12.dp)) {
        EnTetePage("Zé, ton coach", "Comment bien apprendre, et pourquoi ça marche")
        BulleZe(Parole("Ton plan : après ${e.reglages.moment}, ${e.reglages.minutes} minutes de portugais. Dis-le-toi comme une phrase : c'est elle qui déclenche le geste.", Humeur.JOIE), onPourquoi = { m.aller(Ecran.LireFiche("habitude")) })
        Titre("Qu'est-ce qui coince ?")
        Methode.soucis.forEach { s -> Carton(onClick = { souci = s }, marge = 15.dp) { Text(s.plainte, style = MaterialTheme.typography.titleMedium) } }
        Titre("La méthode")
        Discret("${Methode.fiches.size} conseils à lire en une minute chacun. Un par jour suffit.")
        Methode.fiches.forEach { f ->
            val lu = f.id in e.lus
            Ligne(f.titre, f.enBref, if (lu) Icons.Filled.Check else Icones.Idee, if (lu) k.vertClair else k.ocreClair, if (lu) k.vert else MaterialTheme.colorScheme.secondary) { m.aller(Ecran.LireFiche(f.id)) }
        }
        Titre("Pour aller plus loin")
        Ligne("Vrai ou faux ?", "Les idées reçues sur les langues", Icones.Bulles, k.rougeClair, k.rouge) { m.aller(Ecran.Idees) }
        Ligne("Du vrai portugais", "Radio, télé et sites publics, gratuits", Icones.Son, k.vertClair, k.vert) { m.aller(Ecran.Ressources) }
        Ligne("Les études", "${Methode.sources.size} publications, à ouvrir toi-même", Icones.Livre, k.bleuClair, MaterialTheme.colorScheme.primary) { m.aller(Ecran.Etudes) }
    }
    souci?.let { s ->
        Popup(s.plainte, s.reponse, "Compris", { souci = null }, { souci = null }, humeur = Humeur.JOIE) {
            Gestes(s.gestes)
            s.fiche?.let { f -> TextButton({ souci = null; m.aller(Ecran.LireFiche(f)) }) { Text("Lire « ${Methode.fiche(f).titre} »") } }
        }
    }
}

@Composable fun Gestes(gestes: List<String>) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    gestes.forEach { g -> Row { Icon(Icons.Filled.Check, null, Modifier.padding(top = 2.dp).size(20.dp), LocalTeintes.current.vert); Text(g, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyLarge) } }
}

@Composable fun EcranFiche(m: Modele, id: String) {
    val f = Methode.fiche(id)
    val k = LocalTeintes.current
    LaunchedEffect(id) { m.lire(id) }
    Page(f.titre, m::retour) {
        BulleZe(Parole(f.enBref, Humeur.JOIE))
        val (fond, encre) = when (f.preuve) { Preuve.FORTE -> k.vertClair to k.vert; Preuve.MOYENNE -> k.ocreClair to MaterialTheme.colorScheme.secondary; Preuve.AVIS -> k.bleuClair to MaterialTheme.colorScheme.primary }
        Puce(f.preuve.libelle, fond, encre)
        Titre("Pourquoi")
        Text(f.pourquoi, style = MaterialTheme.typography.bodyLarge)
        Titre("Comment faire")
        Gestes(f.comment)
        Titre("À nuancer")
        Text(f.limites, style = MaterialTheme.typography.bodyLarge)
        Titre(if (f.sources.size > 1) "Les études" else "L'étude")
        f.sources.forEach { CarteEtude(it) }
    }
}

@Composable private fun CarteEtude(s: Source) {
    val c = LocalContext.current
    Carton(onClick = { ouvrirLien(c, s.lien) }, marge = 14.dp) {
        Text("${s.auteurs}, ${s.annee}", style = MaterialTheme.typography.titleSmall)
        Text(s.titre, style = MaterialTheme.typography.bodyMedium)
        Discret(s.revue)
        Text("Ouvrir la publication", Modifier.padding(top = 6.dp), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable fun EcranEtudes(m: Modele) = Page("Les études", m::retour) {
    BulleZe(Parole("Ne me crois pas sur parole : tout est là. Presque tout est en anglais, et certains articles sont payants, mais le résumé est toujours gratuit.", Humeur.PENSE))
    Carton(fond = LocalTeintes.current.ocreClair, bord = null) {
        Text("Comment elles ont été choisies", style = MaterialTheme.typography.titleMedium)
        Text("Des travaux de chercheurs publiés dans des revues scientifiques, en préférant les synthèses qui réunissent des dizaines d'études. Aucune étude commandée par une appli ou une école de langue, et aucun youtubeur.", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
        Text("Ce qu'il faut savoir : les chiffres viennent surtout des résumés, et les liens d'intérêt de chaque auteur n'ont pas été vérifiés un par un. La plupart des études portent sur l'anglais et des étudiants, pas sur le portugais.", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
    }
    Methode.sources.forEach { CarteEtude(it) }
}

@Composable fun EcranIdees(m: Modele) = Page("Vrai ou faux ?", m::retour) {
    BulleZe(Parole("Réponds avant de regarder. Se tromper ici aide à retenir.", Humeur.PENSE))
    Methode.idees.forEach { x ->
        var choix by remember { mutableStateOf<Boolean?>(null) }
        val k = LocalTeintes.current
        val fond by animateColorAsState(when (choix) { null -> MaterialTheme.colorScheme.surfaceContainer; x.vraie -> k.vertClair; else -> k.rougeClair }, label = "idée")
        Carton(fond = fond) {
            Text(x.affirmation, style = MaterialTheme.typography.titleMedium)
            if (choix == null) Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
                Bouton("Vrai", Modifier.weight(1f), Genre.DOUX) { choix = true }
                Bouton("Faux", Modifier.weight(1f), Genre.DOUX) { choix = false }
            }
            Depliant(choix != null) {
                Text((if (choix == x.vraie) "Bien vu. " else "Eh non. ") + (if (x.vraie) "C'est vrai." else "C'est faux."), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
                Text(x.explication, style = MaterialTheme.typography.bodyLarge)
                x.fiche?.let { f -> TextButton({ m.aller(Ecran.LireFiche(f)) }, contentPadding = PaddingValues(0.dp)) { Text("En savoir plus") } }
            }
        }
    }
}

@Composable fun EcranRessources(m: Modele) {
    val c = LocalContext.current
    Page("Du vrai portugais", m::retour) {
        BulleZe(Parole("Mes voix sont fabriquées par ton téléphone. Pour t'habituer aux vrais gens, il te faut de vraies voix, tous les jours si possible.", Humeur.JOIE), onPourquoi = { m.aller(Ecran.LireFiche("ecoute")) })
        Methode.ressources.forEach { r -> Ligne(r.nom, r.quoi, Icons.Filled.PlayArrow, LocalTeintes.current.vertClair, LocalTeintes.current.vert) { ouvrirLien(c, r.lien) } }
        Discret("Des services publics et des universités. L'appli ne touche rien et ne leur envoie rien.")
        Titre("Trouver quelqu'un à qui parler")
        Text("C'est ce qui manque à toutes les applis. Cherche une association franco-portugaise près de chez toi, un échange de langues (tu aides en français, on t'aide en portugais), ou parle à l'épicier portugais du quartier.", style = MaterialTheme.typography.bodyLarge)
    }
}
