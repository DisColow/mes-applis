package com.discolow.sotaque.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.discolow.sotaque.coeur.*
import com.discolow.sotaque.voix.EtatVoix
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Une étape de la séance : Zé explique, on travaille, Zé conclut et propose la suite. */
@Composable fun EcranAtelier(m: Modele, etape: Etape, departDirect: Boolean = false) {
    var phase by remember { mutableIntStateOf(if (departDirect) 1 else 0) }
    var bilan by remember { mutableStateOf(0 to 0) }
    val fin: (Int, Int) -> Unit = { justes, total -> bilan = justes to total; m.finir(etape); phase = 2 }
    AnimatedContent(phase, transitionSpec = { (fadeIn(tween(300)) + scaleIn(tween(300), .96f)) togetherWith fadeOut(tween(150)) }, label = "phase") { p ->
        when (p) {
            0 -> Page(etape.titre, m::retour, true, bas = { Bouton("C'est parti", Modifier.fillMaxWidth()) { m.toucher(); phase = 1 } }) {
                BulleZe(Ze.avant(etape), taille = 112.dp, onPourquoi = { m.aller(Ecran.LireFiche(etape.fiche)) })
                Carton {
                    Text(Methode.fiche(etape.fiche).enBref, style = MaterialTheme.typography.titleMedium)
                    Discret(Methode.fiche(etape.fiche).comment.first(), Modifier.padding(top = 6.dp))
                }
            }
            1 -> when (etape) {
                Etape.RAPPEL -> { val file = remember { m.seance.revisions(m.etat.value, m.aujourdhui).map { Pas(it, false) } }; Cartes(m, etape.titre, file, fin) }
                Etape.NOUVEAU -> { val file = remember { decouverte(m.seance.nouvelles(m.etat.value, m.aujourdhui)) }; Cartes(m, etape.titre, file) { j, _ -> fin(j, file.count { it.montrer }) } }
                Etape.OREILLE -> { val son = remember { m.seance.sonDuJour(m.etat.value) }; EcranOreille(m, son, fin) }
                Etape.HISTOIRE -> { val l = remember { m.seance.dialogueDuJour(m.etat.value) }; EcranScene(m, l, fin) }
                Etape.PAROLE -> Paroles(m, fin)
                Etape.VITESSE -> Vitesse(m, fin)
            }
            else -> {
                val suite = remember { m.suivante() }
                Page(etape.titre, m::retour, true, bas = {
                    if (suite != null) Bouton("Suite : ${suite.titre}", Modifier.fillMaxWidth()) { m.remplacer(Ecran.Atelier(suite)) }
                    Bouton(if (suite == null) "Terminer" else "M'arrêter là", Modifier.fillMaxWidth(), if (suite == null) Genre.PLEIN else Genre.SIMPLE) { m.aller(Ecran.Onglet.JOUR) }
                }) {
                    BulleZe(Ze.apres(etape, bilan.first, bilan.second), taille = 112.dp)
                    if (etape != Etape.NOUVEAU && etape != Etape.PAROLE && etape != Etape.VITESSE && bilan.second > 0) Carton {
                        Text("${bilan.first} sur ${bilan.second}", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(8.dp))
                        Barre(bilan.first.toFloat() / bilan.second, couleur = LocalTeintes.current.vert)
                    }
                }
            }
        }
    }
}

/** Un pas de l'exercice : découvrir une phrase ([montrer]) ou la retrouver. */
data class Pas(val carte: Carte, val montrer: Boolean, val reprise: Boolean = false)

/** Par petits groupes : on découvre quatre phrases, puis on les cherche dans les deux sens. */
fun decouverte(phrases: List<Phrase>): List<Pas> = phrases.chunked(4).flatMap { g ->
    g.map { Pas(Carte(it.id, Sens.COMPRENDRE), true) } +
        g.shuffled().map { Pas(Carte(it.id, Sens.COMPRENDRE), false) } +
        g.shuffled().map { Pas(Carte(it.id, Sens.DIRE), false) }
}

@Composable private fun Cartes(m: Modele, titre: String, depart: List<Pas>, onFin: (Int, Int) -> Unit) {
    val file = remember { mutableStateListOf<Pas>().apply { addAll(depart) } }
    var i by remember { mutableIntStateOf(0) }
    var justes by remember { mutableIntStateOf(0) }
    if (depart.isEmpty()) return Page(titre, m::retour, true, bas = { Bouton("Terminer l'étape", Modifier.fillMaxWidth()) { onFin(0, 0) } }) {
        BulleZe(Parole("Rien à faire ici pour l'instant : tout est encore bien frais. Reviens demain.", Humeur.FIERTE))
    }
    val total = depart.count { !it.montrer }
    val suivant = { m.taire(); if (i < file.lastIndex) i++ else onFin(justes, total) }
    Column(Modifier.fillMaxSize()) {
        AnimatedContent(i, Modifier.weight(1f), transitionSpec = {
            (slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(240))) togetherWith (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(140)))
        }, label = "carte") { n ->
            val pas = file[n]
            val phrase = m.contenu.phrase(pas.carte.phrase)!!
            val avance = n / file.size.toFloat()
            if (pas.montrer) CarteDecouverte(m, titre, phrase, avance) { m.toucher(); suivant() }
            else CarteQuestion(m, titre, phrase, pas, avance) { note ->
                m.noter(pas.carte, note)
                // Ratée : elle revient en fin de séance, jusqu'à ce qu'elle sorte.
                if (note == Note.RATE) file += pas.copy(reprise = true) else if (!pas.reprise) justes++
                suivant()
            }
        }
    }
}

@Composable private fun Sonore(m: Modele, texte: String, qui: Int = 0, auto: Boolean = true) {
    val info by m.voix.info.collectAsState()
    val dit by m.voix.enCours.collectAsState()
    if (info.etat != EtatVoix.PRETE) return
    LaunchedEffect(texte) { if (auto) { delay(350); m.dire(texte, qui) } }
    Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
        BoutonSon(dit == texte) { m.dire(texte, qui) }
        TextButton({ m.dire(texte, qui, true) }) { Text("Lentement", style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable private fun CarteDecouverte(m: Modele, titre: String, p: Phrase, avance: Float, onSuite: () -> Unit) =
    Page(titre, m::retour, true, bas = { Bouton("Je l'ai répétée à voix haute", Modifier.fillMaxWidth(), onClick = onSuite) }) {
        Barre(avance)
        Puce("Nouvelle phrase")
        Carton {
            Sonore(m, p.pt)
            Text(p.pt, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Discret(p.fr, Modifier.fillMaxWidth(), TextAlign.Center)
        }
        if (p.astuce.isNotEmpty()) Astuce(p.astuce)
    }

@Composable fun Astuce(texte: String) = Carton(fond = LocalTeintes.current.ocreClair, bord = null, marge = 14.dp) {
    Row { Icon(Icones.Idee, null, Modifier.size(22.dp), MaterialTheme.colorScheme.secondary); Text(texte, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium) }
}

@Composable private fun CarteQuestion(m: Modele, titre: String, p: Phrase, pas: Pas, avance: Float, onNote: (Note) -> Unit) {
    val e by m.etat.collectAsState()
    val info by m.voix.info.collectAsState()
    val comprendre = pas.carte.sens == Sens.COMPRENDRE
    val muet = info.etat != EtatVoix.PRETE
    var montre by remember { mutableStateOf(false) }
    var texteVu by remember { mutableStateOf(false) }
    var ecrit by remember { mutableStateOf("") }
    var verdict by remember { mutableStateOf<Verdict?>(null) }
    val clavier = LocalSoftwareKeyboardController.current
    // D'une révision à l'autre, une autre voix dit la phrase.
    val qui = remember { e.cartes[pas.carte.cle]?.fois ?: 0 }
    val montrer = { clavier?.hide(); montre = true; m.toucher(); if (!comprendre) m.dire(p.pt, qui) }
    Page(titre, m::retour, true, bas = {
        if (!montre) {
            if (!comprendre && e.reglages.ecrire) Bouton("Vérifier", Modifier.fillMaxWidth(), actif = ecrit.isNotBlank()) { verdict = Reponse.juger(ecrit, p.pt, p.autres); montrer() }
            Bouton(if (comprendre) "Montrer la réponse" else if (e.reglages.ecrire) "Je l'ai dit à voix haute" else "Montrer la réponse", Modifier.fillMaxWidth(),
                if (comprendre || !e.reglages.ecrire) Genre.PLEIN else Genre.SIMPLE) { montrer() }
        } else {
            val conseil = when (verdict) { Verdict.JUSTE, Verdict.ACCENTS -> Note.BIEN; Verdict.PRESQUE -> Note.DUR; Verdict.FAUX -> Note.RATE; null -> null }
            Discret(if (conseil == null) "Tu l'avais trouvée ?" else "Tu peux changer si je me trompe.", Modifier.fillMaxWidth(), TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Note.entries.forEach { n -> BoutonNote(n, conseil, Memoire.noter(e.cartes[pas.carte.cle], n, m.aujourdhui).let { it.du - it.vu }, Modifier.weight(1f)) { onNote(n) } }
            }
        }
    }) {
        Barre(avance)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Puce(if (comprendre) "Écoute et comprends" else "Dis-le en portugais")
            if (pas.reprise) Puce("On y revient", LocalTeintes.current.rougeClair, LocalTeintes.current.rouge)
        }
        Carton {
            if (comprendre) {
                Sonore(m, p.pt, qui)
                if (montre || texteVu || muet) Text(p.pt, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                else TextButton({ texteVu = true }, Modifier.align(Alignment.CenterHorizontally)) { Text("Voir le texte") }
                if (!montre) Discret("Que veut dire cette phrase ? Cherche avant de regarder.", Modifier.fillMaxWidth().padding(top = 6.dp), TextAlign.Center)
            } else {
                Text(p.fr, Modifier.fillMaxWidth().padding(vertical = 10.dp), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                if (!montre && e.reglages.ecrire) OutlinedTextField(ecrit, { ecrit = it }, Modifier.fillMaxWidth(), placeholder = { Text("Em português…") }, shape = MaterialTheme.shapes.medium,
                    singleLine = true, keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done, hintLocales = LocaleList("pt-PT")),
                    keyboardActions = KeyboardActions { if (ecrit.isNotBlank()) { verdict = Reponse.juger(ecrit, p.pt, p.autres); montrer() } })
            }
            Depliant(montre) {
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
                if (comprendre) Text(p.fr, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                else {
                    verdict?.let { v ->
                        val k = LocalTeintes.current
                        val (t, fond, encre) = when (v) {
                            Verdict.JUSTE -> Triple("C'est ça !", k.vertClair, k.vert)
                            Verdict.ACCENTS -> Triple("Juste, aux accents près", k.vertClair, k.vert)
                            Verdict.PRESQUE -> Triple("Presque !", k.ocreClair, MaterialTheme.colorScheme.secondary)
                            Verdict.FAUX -> Triple("Pas encore", k.rougeClair, k.rouge)
                        }
                        Puce(t, fond, encre)
                        if (v != Verdict.JUSTE) Discret("Toi : $ecrit")
                    }
                    Text(p.pt, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    if (p.autres.isNotEmpty()) Discret("Aussi : " + p.autres.joinToString("  ·  "), Modifier.fillMaxWidth(), TextAlign.Center)
                    Sonore(m, p.pt, qui, auto = false)
                }
            }
        }
        if (montre && p.astuce.isNotEmpty()) Astuce(p.astuce)
    }
}

@Composable private fun BoutonNote(n: Note, conseil: Note?, jours: Long, modifier: Modifier, onClick: () -> Unit) {
    val k = LocalTeintes.current
    val (fond, encre) = when (n) { Note.RATE -> k.rougeClair to k.rouge; Note.DUR -> k.ocreClair to MaterialTheme.colorScheme.secondary; Note.BIEN -> k.vertClair to k.vert; Note.FACILE -> k.bleuClair to MaterialTheme.colorScheme.primary }
    val nom = when (n) { Note.RATE -> "Raté"; Note.DUR -> "Dur"; Note.BIEN -> "Bien"; Note.FACILE -> "Facile" }
    val quand = when { jours < 30 -> "$jours j"; jours < 365 -> "${jours / 30} mois"; else -> "1 an" }
    Surface(onClick, modifier, shape = MaterialTheme.shapes.medium, color = fond, contentColor = encre, border = if (n == conseil) androidx.compose.foundation.BorderStroke(2.dp, encre) else null) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(nom, style = MaterialTheme.typography.labelLarge, maxLines = 1); Text(quand, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Deux mots presque pareils : lequel as-tu entendu ? */
@Composable fun EcranOreille(m: Modele, son: Son, onFin: ((Int, Int) -> Unit)?) {
    val info by m.voix.info.collectAsState()
    val dit by m.voix.enCours.collectAsState()
    val n = if (m.etat.value.reglages.minutes <= 10) 8 else 12
    var partie by remember { mutableIntStateOf(0) }
    val hasard = remember { Random(System.nanoTime()) }
    val questions = remember(partie) { m.seance.questionsSon(son, n, hasard) }
    var i by remember(partie) { mutableIntStateOf(0) }
    var justes by remember(partie) { mutableIntStateOf(0) }
    var choix by remember(partie, i) { mutableStateOf<Boolean?>(null) }
    var fini by remember(partie) { mutableStateOf(false) }
    if (info.etat != EtatVoix.PRETE) return Page(son.titre, m::retour, true) {
        if (info.etat == EtatVoix.CHARGE) Discret("Je prépare la voix…") else {
            BulleZe(Parole("Pour entraîner ton oreille, il me faut une voix du Portugal. Une fois ajoutée, elle marche sans internet.", Humeur.PENSE))
            AideVoix(m)
        }
    }
    if (fini) return Page(son.titre, m::retour, true, bas = { Bouton("Recommencer", Modifier.fillMaxWidth()) { partie++ }; Bouton("Terminer", Modifier.fillMaxWidth(), Genre.SIMPLE, onClick = m::retour) }) {
        BulleZe(Ze.apres(Etape.OREILLE, justes, n), taille = 112.dp)
        Carton { Text("$justes sur $n", style = MaterialTheme.typography.displaySmall); Spacer(Modifier.height(8.dp)); Barre(justes / n.toFloat(), couleur = LocalTeintes.current.vert) }
    }
    val q = questions[i]
    val k = LocalTeintes.current
    LaunchedEffect(partie, i) { delay(450); m.dire(q.juste.pt, i) }
    Page(son.titre, m::retour, true, bas = {
        if (choix != null) Bouton(if (i < n - 1) "Suivant" else "Voir le résultat", Modifier.fillMaxWidth()) {
            m.taire(); if (i < n - 1) i++ else if (onFin != null) onFin(justes, n) else fini = true
        }
    }) {
        Barre((i + if (choix != null) 1 else 0) / n.toFloat())
        Discret(son.explication)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoutonSon(dit == q.juste.pt, 104.dp) { m.dire(q.juste.pt, i) }
            Text(when (choix) { null -> "Lequel entends-tu ?"; q.premier -> "Oui, c'est ça !"; else -> "C'était « ${q.juste.pt} »" },
                style = MaterialTheme.typography.titleLarge, color = when (choix) { null -> MaterialTheme.colorScheme.onBackground; q.premier -> k.vert; else -> k.rouge })
        }
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            listOf(q.paire.a to true, q.paire.b to false).forEach { (mot, premier) ->
                val fond by animateColorAsState(when { choix == null -> MaterialTheme.colorScheme.surfaceContainer; premier == q.premier -> k.vertClair; premier == choix -> k.rougeClair; else -> MaterialTheme.colorScheme.surfaceContainer }, label = "mot")
                Carton(Modifier.weight(1f).fillMaxHeight(), fond, onClick = {
                    if (choix == null) { choix = premier; val ok = premier == q.premier; if (ok) justes++; m.noterSon(son, ok) } else m.dire(mot.pt, i)
                }) {
                    Text(mot.pt, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Discret(mot.fr, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.Center)
                    if (choix != null) Icon(Icones.Son, "Réécouter", Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).size(22.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (choix != null) Discret("Touche les deux mots pour les comparer.", Modifier.fillMaxWidth(), TextAlign.Center)
        if (info.noms.size == 1) Discret("Ton téléphone n'a qu'une voix du Portugal. Avec plusieurs, l'exercice est meilleur : tu peux en ajouter dans les réglages.")
    }
}

/** Le dialogue : écouter sans texte, réécouter en lisant, puis vérifier qu'on a compris. */
@Composable fun EcranScene(m: Modele, l: Lecon, onFin: ((Int, Int) -> Unit)?, phaseDepart: Int = 0) {
    val d = l.dialogue
    val info by m.voix.info.collectAsState()
    val dit by m.voix.enCours.collectAsState()
    val portee = rememberCoroutineScope()
    val noms = remember(d) { d.repliques.map { it.qui }.distinct() }
    var phase by remember { mutableIntStateOf(phaseDepart) }
    var ligne by remember { mutableIntStateOf(-1) }
    var toutTraduit by remember { mutableStateOf(false) }
    val traduites = remember { mutableStateListOf<Int>() }
    val reponses = remember { mutableStateMapOf<Int, String>() }
    var lecture by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val muet = info.etat == EtatVoix.ABSENTE
    val stop = { lecture?.cancel(); lecture = null; ligne = -1; m.taire() }
    val jouer = { stop(); lecture = portee.launch {
        d.repliques.forEachIndexed { i, r -> ligne = i; m.voix.dire(r.pt, noms.indexOf(r.qui), m.vitesse()); delay(280) }
        ligne = -1; lecture = null; m.toucher()
    } }
    LaunchedEffect(muet) { if (muet && phase == 0) phase = 1 }
    val justes = d.questions.indices.count { reponses[it] == d.questions[it].bonne }
    Page(d.titre, m::retour, true, bas = {
        when (phase) {
            0 -> Bouton("Lire en écoutant", Modifier.fillMaxWidth()) { stop(); phase = 1 }
            1 -> Bouton("Voir si j'ai compris", Modifier.fillMaxWidth()) { stop(); phase = 2 }
            else -> Bouton("Terminer", Modifier.fillMaxWidth(), actif = reponses.size == d.questions.size) { m.finirDialogue(l.numero); if (onFin != null) onFin(justes, d.questions.size) else m.retour() }
        }
    }) {
        Barre((phase + 1) / 3f)
        if (phase < 2) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!muet) BoutonSon(lecture != null, if (phase == 0) 120.dp else 72.dp, if (lecture != null) Icones.Arret else Icons.Filled.PlayArrow, if (lecture != null) "Arrêter" else "Écouter la scène") { if (lecture != null) stop() else jouer() }
            Text(if (phase == 0) "Écoute sans lire" else "Suis le texte", style = MaterialTheme.typography.titleLarge)
            Discret(if (phase == 0) "Deux personnes discutent. Cherche qui veut quoi, pas chaque mot. Tu peux écouter plusieurs fois." else "Touche une réplique pour l'entendre et la traduire.", align = TextAlign.Center)
        }
        if (phase == 1) {
            FilterChip(toutTraduit, { toutTraduit = !toutTraduit }, { Text("Toutes les traductions") })
            d.repliques.forEachIndexed { i, r ->
                val droite = noms.indexOf(r.qui) % 2 == 1
                val k = LocalTeintes.current
                val fond by animateColorAsState(if (i == ligne) k.ocreClair else if (droite) k.bleuClair else MaterialTheme.colorScheme.surfaceContainer, label = "réplique")
                Row(Modifier.fillMaxWidth(), if (droite) Arrangement.End else Arrangement.Start) {
                    Carton(Modifier.fillMaxWidth(.88f), fond, onClick = { stop(); m.dire(r.pt, noms.indexOf(r.qui)); if (i in traduites) traduites -= i else traduites += i }, marge = 13.dp) {
                        Text(r.qui, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(r.pt, style = MaterialTheme.typography.titleLarge)
                        if (toutTraduit || i in traduites) Discret(r.fr, Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
        if (phase == 2) d.questions.forEachIndexed { i, q ->
            val options = remember(i) { (q.fausses + q.bonne).shuffled() }
            val k = LocalTeintes.current
            Carton {
                Text(q.texte, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                options.forEach { o ->
                    val r = reponses[i]
                    val fond by animateColorAsState(when { r == null -> MaterialTheme.colorScheme.surfaceVariant; o == q.bonne -> k.vertClair; o == r -> k.rougeClair; else -> MaterialTheme.colorScheme.surfaceVariant }, label = "option")
                    Surface({ if (r == null) { reponses[i] = o; m.toucher() } }, Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(min = 48.dp), shape = MaterialTheme.shapes.small, color = fond) {
                        Box(Modifier.padding(14.dp, 12.dp), Alignment.CenterStart) { Text(o, style = MaterialTheme.typography.bodyLarge) }
                    }
                }
            }
        }
    }
}

/** Écouter, parler par-dessus, s'enregistrer, comparer. */
@Composable private fun Paroles(m: Modele, onFin: (Int, Int) -> Unit) {
    val c = LocalContext.current
    val phrases = remember { m.seance.aDire(m.etat.value, Random(System.nanoTime())) }
    var i by remember { mutableIntStateOf(0) }
    val p = phrases[i]
    var pret by remember(i) { mutableStateOf(false) }
    var entendu by remember(i) { mutableStateOf<String?>(null) }
    var essaye by remember(i) { mutableStateOf(false) }
    var refus by remember { mutableStateOf(false) }
    var ecoute by remember { mutableStateOf(false) }
    val enregistre by m.micro.enregistre.collectAsState()
    val portee = rememberCoroutineScope()
    var suite by remember { mutableStateOf<(() -> Unit)?>(null) }
    val demande = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) suite?.invoke() else refus = true; suite = null }
    val avecMicro: (() -> Unit) -> Unit = { f ->
        if (c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) f() else { suite = f; demande.launch(Manifest.permission.RECORD_AUDIO) }
    }
    val finirPrise = { if (m.micro.enregistre.value) pret = m.micro.finir() }
    LaunchedEffect(enregistre, ecoute) { if (enregistre && !ecoute) { delay(12_000); finirPrise() } }
    Page(Etape.PAROLE.titre, m::retour, true, bas = {
        Bouton(if (i < phrases.lastIndex) "Phrase suivante" else "Terminer", Modifier.fillMaxWidth(), actif = !enregistre && !ecoute) {
            m.toucher(); m.taire(); m.micro.oublier(); if (i < phrases.lastIndex) i++ else onFin(phrases.size, phrases.size)
        }
    }) {
        Barre(i / phrases.size.toFloat())
        AnimatedContent(p, transitionSpec = { (slideInHorizontally(tween(300)) { it / 3 } + fadeIn()) togetherWith fadeOut(tween(120)) }, label = "phrase") { x ->
            Carton {
                Sonore(m, x.pt, i)
                Text(x.pt, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Discret(x.fr, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.Center)
            }
        }
        Discret("1. Écoute.  2. Parle en même temps que la voix, deux ou trois fois.  3. Enregistre-toi et compare.")
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoutonSon(enregistre, 88.dp, if (enregistre) Icones.Arret else Icones.Micro, if (enregistre) "Arrêter" else "M'enregistrer", LocalTeintes.current.let { if (it.sombre) Color(0xFFC93B2B) else it.rouge }) {
                if (ecoute) return@BoutonSon
                if (enregistre) finirPrise() else avecMicro { m.taire(); refus = !m.micro.commencer() }
            }
            Text(if (ecoute) "Je t'écoute…" else if (enregistre) "Touche pour arrêter" else "M'enregistrer", style = MaterialTheme.typography.titleSmall)
        }
        if (refus) Discret("Le micro n'est pas disponible. Autorise-le dans les réglages du téléphone, ou contente-toi de parler avec la voix : c'est déjà l'essentiel.")
        Depliant(pret && !enregistre) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                Bouton("Toi", Modifier.weight(1f), Genre.DOUX, Icons.Filled.PlayArrow) { m.taire(); portee.launch { m.micro.reecouter() } }
                Bouton("Modèle", Modifier.weight(1f), Genre.DOUX, Icones.Son) { m.dire(p.pt, i) }
            }
            Discret("Ta voix est effacée dès que tu passes à la suite.")
        }
        if (remember { m.micro.peutComprendre() }) {
            Bouton("Est-ce qu'on me comprend ?", Modifier.fillMaxWidth(), Genre.SIMPLE, actif = !enregistre && !ecoute) {
                avecMicro { m.taire(); ecoute = true; pret = false; portee.launch { try { entendu = m.micro.comprendre(); essaye = true } finally { ecoute = false } } }
            }
            Depliant(essaye && !ecoute) {
                val r = entendu?.let { Reponse.ressemblance(it, p.pt) } ?: 0f
                Carton(fond = if (r >= .8f) LocalTeintes.current.vertClair else LocalTeintes.current.ocreClair, bord = null) {
                    Text(entendu?.let { "Le téléphone a compris : « $it »" } ?: "Le téléphone n'a rien saisi. Réessaie plus près du micro.", style = MaterialTheme.typography.titleMedium)
                    Discret("C'est un indice, pas une note : il se trompe parfois, et il devine beaucoup. Il peut faire passer ta voix par internet, selon ses réglages.", Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** Trois tours sur les mêmes phrases connues, contre la montre. */
@Composable private fun Vitesse(m: Modele, onFin: (Int, Int) -> Unit) {
    val base = remember { m.seance.aVite(m.etat.value, Random(System.nanoTime())) }
    val temps = remember { mutableStateListOf<Int>() }
    var i by remember { mutableIntStateOf(-1) }
    var debut by remember { mutableLongStateOf(0L) }
    val ordre = remember(temps.size) { base.shuffled() }
    if (base.isEmpty()) { LaunchedEffect(Unit) { onFin(0, 0) }; return }
    if (i < 0) return Page(Etape.VITESSE.titre, m::retour, true, bas = {
        if (temps.size < 3) Bouton("Tour ${temps.size + 1} sur 3", Modifier.fillMaxWidth()) { i = 0; debut = SystemClock.elapsedRealtime(); m.toucher() }
        else Bouton("Terminer", Modifier.fillMaxWidth()) { onFin(base.size, base.size) }
    }) {
        if (temps.isEmpty()) BulleZe(Parole("Je te montre le français, tu dis le portugais à voix haute, tu touches l'écran, et on enchaîne. Relis d'abord les phrases.", Humeur.JOIE))
        else {
            val pire = temps.max().toFloat()
            Carton { temps.forEachIndexed { n, t ->
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tour ${n + 1}", Modifier.width(66.dp), style = MaterialTheme.typography.titleSmall)
                    Barre(t / pire, Modifier.weight(1f), couleur = LocalTeintes.current.ocre, hauteur = 14.dp)
                    Text("$t s", Modifier.width(52.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.titleSmall)
                }
            } }
        }
        base.forEach { p -> Carton(onClick = { m.dire(p.pt) }, marge = 13.dp) { Text(p.pt, style = MaterialTheme.typography.titleLarge); Discret(p.fr) } }
    }
    val p = ordre[i]
    Page("Tour ${temps.size + 1} sur 3", m::retour, true, bas = {
        Bouton("C'est dit !", Modifier.fillMaxWidth().height(92.dp)) {
            if (i < ordre.lastIndex) i++ else { m.toucher(); temps += ((SystemClock.elapsedRealtime() - debut) / 1000).toInt().coerceAtLeast(1); i = -1 }
        }
    }) {
        Barre(i / ordre.size.toFloat(), couleur = LocalTeintes.current.ocre)
        Spacer(Modifier.height(60.dp))
        AnimatedContent(p, transitionSpec = { (slideInHorizontally(tween(180)) { it / 2 } + fadeIn(tween(150))) togetherWith (slideOutHorizontally(tween(150)) { -it / 2 } + fadeOut(tween(100))) }, label = "vite") {
            Text(it.fr, Modifier.fillMaxWidth(), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
        }
    }
}
