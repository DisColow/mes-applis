package com.discolow.sotaque.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.discolow.sotaque.coeur.*
import com.discolow.sotaque.voix.EtatVoix
import java.time.LocalDate

fun duree(secondes: Int): String { val min = secondes / 60; return if (min < 60) "$min min" else "%d h %02d".format(min / 60, min % 60) }

@Composable fun EcranProgres(m: Modele) {
    val e by m.etat.collectAsState()
    val k = LocalTeintes.current
    val j = m.aujourdhui
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp, 0.dp, 20.dp, 26.dp), Arrangement.spacedBy(12.dp)) {
        EnTetePage("Progrès", "Ce qui avance, même quand on ne le sent pas")
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            Chiffre("${e.phrasesVues()}", "phrases rencontrées", Modifier.weight(1f)); Chiffre(duree(e.secondes()), "de pratique ici", Modifier.weight(1f))
        }
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            Chiffre("${e.installees()}", "souvenirs installés, qui tiennent trois semaines", Modifier.weight(1f))
            Chiffre(e.retention(j)?.let { "${(it * 100).toInt()} %" } ?: "…", "retrouvées du premier coup en 30 jours", Modifier.weight(1f))
        }
        BulleZe(e.retention(j).let { r -> when {
            r == null -> Parole("Il me faut une vingtaine de révisions pour mesurer ta mémoire. En attendant, reviens demain : c'est le meilleur indicateur.")
            r > .95f -> Parole("Tu retrouves presque tout. C'est confortable, mais tu peux monter le temps par jour pour voir plus de nouveau.", Humeur.FIERTE)
            r >= .8f -> Parole("Pile dans la bonne zone : assez facile pour avancer, assez dur pour retenir.", Humeur.FIERTE)
            else -> Parole("Tu oublies un peu trop entre deux révisions. Moins de nouveau pendant quelques jours, et ça remontera.", Humeur.PENSE)
        } }, onPourquoi = { m.aller(Ecran.LireFiche("espacer")) })
        Titre("Tes cinq dernières semaines")
        Carton {
            // Colonnes du lundi au dimanche ; la dernière ligne est la semaine en cours.
            val lundi = j - (LocalDate.ofEpochDay(j).dayOfWeek.value - 1)
            Row { "LMMJVSD".forEach { Text("$it", Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium) } }
            for (s in 4 downTo 0) Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(6.dp)) {
                for (d in 0..6) {
                    val x = lundi - 7L * s + d
                    val sec = e.jour(x).secondes
                    val vide = MaterialTheme.colorScheme.surfaceVariant
                    val part = if (e.jour(x).etapes.isEmpty() && sec == 0) 0f else (.35f + .65f * sec / (e.reglages.minutes * 60f)).coerceAtMost(1f)
                    Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp)).background(if (x > j) androidx.compose.ui.graphics.Color.Transparent else lerp(vide, k.azulejo, part))
                        .semantics { if (x <= j) contentDescription = "${LocalDate.ofEpochDay(x).dayOfMonth} : ${duree(sec)}" })
                }
            }
            Discret("${Seance.pluriel(e.joursActifs(j - 34, j), "jour")} sur 35. Plus c'est foncé, plus tu as pratiqué.".let { if (k.sombre) it.replace("foncé", "vif") else it }, Modifier.padding(top = 10.dp))
        }
        Titre("L'équilibre sur 7 jours")
        Carton {
            Etape.entries.forEach { x ->
                val n = (j - 6..j).count { x in e.jour(it).etapes }
                LigneBarre(x.titre, n / 7f, "$n fois", couleurs(x).second)
            }
        }
        if (e.oreille.isNotEmpty()) {
            Titre("Ton oreille")
            Carton {
                m.contenu.sons.forEach { s -> e.oreille[s.id]?.let { o -> LigneBarre(s.titre, o.justes / o.essais.toFloat(), "${o.justes * 100 / o.essais} %", k.vert) } }
                Discret("En devinant, on obtient 50 %.", Modifier.padding(top = 6.dp))
            }
        }
        Titre("Combien de temps faut-il ?")
        Text("Le service des langues du gouvernement américain compte 600 à 750 heures de cours pour qu'un anglophone atteigne un niveau professionnel en portugais. Un francophone part avec beaucoup de mots en commun. Tenir une petite conversation demande bien moins.", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable private fun Chiffre(n: String, quoi: String, modifier: Modifier) = Carton(modifier.fillMaxHeight()) { Text(n, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary); Discret(quoi) }

@Composable private fun LigneBarre(nom: String, part: Float, valeur: String, couleur: androidx.compose.ui.graphics.Color) =
    Column(Modifier.padding(vertical = 6.dp)) {
        Row { Text(nom, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); Text(valeur, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.height(5.dp)); Barre(part, couleur = couleur)
    }

@Composable fun EcranReglages(m: Modele) {
    val e by m.etat.collectAsState()
    val r = e.reglages
    val info by m.voix.info.collectAsState()
    var effacer by remember { mutableStateOf(false) }
    Page("Réglages", m::retour) {
        Titre("Minutes par jour")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { DUREES.forEach { (n, _) -> Choix("$n", r.minutes == n, Modifier.weight(1f)) { m.regler { it.copy(minutes = n) } } } }
        Discret("${m.seance.rythme(r.minutes)} phrases nouvelles par jour au plus.")
        Titre("Ton moment")
        MOMENTS.forEach { x -> Choix("Après $x", r.moment == x, Modifier.fillMaxWidth()) { m.regler { it.copy(moment = x) } } }
        LigneRappel(m)
        Titre("Ta raison")
        Raison.entries.forEach { x -> Choix(x.libelle, r.raison == x, Modifier.fillMaxWidth()) { m.regler { it.copy(raison = x) } } }
        Titre("Exercices")
        Carton {
            Interrupteur("Écrire les réponses", "Sinon, tu réponds seulement à voix haute.", r.ecrire) { v -> m.regler { it.copy(ecrire = v) } }
            Interrupteur("Voix un peu ralentie", "Pour débuter. Reviens vite à la vitesse normale : c'est elle que tu entendras.", r.lent) { v -> m.regler { it.copy(lent = v) } }
        }
        Titre("Les voix")
        when (info.etat) {
            EtatVoix.CHARGE -> Discret("Je cherche les voix…")
            EtatVoix.ABSENTE -> AideVoix(m)
            EtatVoix.PRETE -> {
                Discret("Plusieurs voix, c'est mieux pour ton oreille. Coupe celles qui te gênent.")
                Carton {
                    info.noms.forEachIndexed { i, nom ->
                        val active = nom !in r.voixCoupees
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ m.dire("Olá! Eu falo português de Portugal.", nom = nom) }) { Icon(Icones.Son, "Écouter la voix ${i + 1}", tint = MaterialTheme.colorScheme.primary) }
                            Text("Voix ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            // La dernière voix active ne se coupe pas.
                            Switch(active, { v -> m.regler { it.copy(voixCoupees = if (v) it.voixCoupees - nom else it.voixCoupees + nom) } }, enabled = !active || info.noms.count { it !in r.voixCoupees } > 1)
                        }
                    }
                    if (info.noms.isEmpty()) Discret("Ton téléphone gère la voix du Portugal tout seul.")
                }
                val c = androidx.compose.ui.platform.LocalContext.current
                Bouton("Ajouter des voix", Modifier.fillMaxWidth(), Genre.DOUX) { ouvrirReglagesVoix(c) }
            }
        }
        Titre("Tes données")
        Discret("Tout reste dans ton téléphone, et dans sa sauvegarde Google si tu l'as activée. L'appli n'a pas accès à internet.")
        Bouton("Effacer mes progrès", Modifier.fillMaxWidth(), Genre.SIMPLE) { effacer = true }
    }
    if (effacer) Popup("Tout effacer ?", "Tes ${Seance.pluriel(e.phrasesVues(), "phrase")} et ton historique seront perdus. Tes réglages restent. On ne peut pas revenir en arrière.", "Effacer", { effacer = false; m.effacer() }, { effacer = false }, "Garder", Humeur.PENSE)
}

@Composable private fun Interrupteur(titre: String, detail: String, oui: Boolean, onChange: (Boolean) -> Unit) = Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(end = 10.dp)) { Text(titre, style = MaterialTheme.typography.titleMedium); Discret(detail) }
    Switch(oui, onChange)
}
