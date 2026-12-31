package com.discolow.sotaque.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.discolow.sotaque.coeur.Humeur
import com.discolow.sotaque.coeur.Parole
import com.discolow.sotaque.coeur.Raison
import com.discolow.sotaque.voix.EtatVoix

val DUREES = listOf(5 to "Le minimum qui compte", 10 to "Conseillé pour commencer", 20 to "Toutes les étapes, chaque jour", 30 to "Pour avancer vite")
val MOMENTS = listOf("le café du matin", "le trajet", "la pause de midi", "le repas du soir", "le brossage de dents")

/** Demande l'autorisation des notifications, puis allume le rappel. */
@Composable fun rememberRappel(m: Modele): (Boolean) -> Unit {
    val demande = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> m.regler { it.copy(rappel = ok) } }
    return { oui -> if (oui && Build.VERSION.SDK_INT >= 33) demande.launch(Manifest.permission.POST_NOTIFICATIONS) else m.regler { it.copy(rappel = oui) } }
}

@Composable fun Bienvenue(m: Modele, debut: Int = 0) {
    var page by remember { mutableIntStateOf(debut) }
    val e by m.etat.collectAsState()
    val r = e.reglages
    BackHandler(page > 0) { page-- }
    Column(Modifier.fillMaxSize()) {
        EnTete(if (page == 0) 230.dp else 118.dp)
        AnimatedContent(page, Modifier.weight(1f), transitionSpec = {
            val s = if (targetState > initialState) 1 else -1
            (slideInHorizontally(tween(320)) { s * it / 3 } + fadeIn(tween(260))) togetherWith (slideOutHorizontally(tween(320)) { -s * it / 5 } + fadeOut(tween(150)))
        }, label = "page") { p ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp, 18.dp), Arrangement.spacedBy(14.dp)) {
                when (p) {
                    0 -> {
                        BulleZe(Parole("Olá ! Moi, c'est Zé, le coq de Barcelos. Je vais t'apprendre le portugais du Portugal, et surtout t'apprendre à l'apprendre.", Humeur.JOIE), taille = 104.dp)
                        Text("À chaque étape, je te dis quoi faire et pourquoi.", style = MaterialTheme.typography.titleMedium)
                        Discret("Ma méthode vient d'études publiées par des chercheurs. Tu peux toutes les ouvrir dans l'appli, avec leurs limites. Rien n'est sponsorisé.")
                        OutlinedTextField(r.prenom, { t -> m.regler { it.copy(prenom = t.take(20)) } }, Modifier.fillMaxWidth(), label = { Text("Ton prénom (si tu veux)") },
                            singleLine = true, shape = MaterialTheme.shapes.medium, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words))
                    }
                    1 -> {
                        BulleZe(Parole("Pourquoi le portugais ? Garde cette image en tête : je te la rappellerai les jours sans.", Humeur.PENSE))
                        Raison.entries.forEach { x -> Choix(x.libelle, r.raison == x, Modifier.fillMaxWidth()) { m.regler { it.copy(raison = x) } } }
                    }
                    2 -> {
                        BulleZe(Parole("Combien de temps par jour ? Vise petit : ce que tu tiendras même un mauvais jour. Tu pourras changer."))
                        DUREES.forEach { (n, t) -> Choix("$n minutes  ·  $t", r.minutes == n, Modifier.fillMaxWidth()) { m.regler { it.copy(minutes = n) } } }
                    }
                    3 -> {
                        BulleZe(Parole("Accroche ta séance à un geste que tu fais déjà. Décider d'avance quand et où aide vraiment à tenir.", Humeur.JOIE))
                        MOMENTS.forEach { x -> Choix(x.replaceFirstChar(Char::uppercase), r.moment == x, Modifier.fillMaxWidth()) { m.regler { it.copy(moment = x) } } }
                        LigneRappel(m)
                    }
                    else -> {
                        val info by m.voix.info.collectAsState()
                        if (info.etat == EtatVoix.ABSENTE) {
                            BulleZe(Parole("Il manque une voix du Portugal sur ton téléphone. Je ne la remplace pas par une voix brésilienne : l'accent est trop différent.", Humeur.PENSE))
                            AideVoix(m)
                        } else {
                            BulleZe(Parole("Écoute : c'est le portugais du Portugal. Les voyelles s'effacent, et c'est tout son charme. Ton oreille va s'y faire.", Humeur.JOIE))
                            val dit by m.voix.enCours.collectAsState()
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                BoutonSon(dit != null) { m.dire("Bem-vindo! Vamos aprender português juntos.") }
                                Text("Bem-vindo! Vamos aprender português juntos.", style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Discret("Bienvenue ! Apprenons le portugais ensemble.")
                            }
                        }
                        Discret("Débutant ? Commence au début. Si tu as des bases, ouvre l'onglet Leçons et marque ce que tu connais déjà.")
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(22.dp, 10.dp, 22.dp, 18.dp), Arrangement.spacedBy(10.dp)) {
            if (page > 0) Bouton("Retour", genre = Genre.SIMPLE) { page-- }
            Bouton(if (page == 4) "Vamos!" else "Continuer", Modifier.weight(1f)) { if (page < 4) page++ else { m.taire(); m.regler { it.copy(accueilli = true) } } }
        }
    }
}

/** Bandeau d'azulejos. */
@Composable fun EnTete(hauteur: androidx.compose.ui.unit.Dp, contenu: @Composable BoxScope.() -> Unit = {}) {
    val k = LocalTeintes.current
    Box(Modifier.fillMaxWidth().animateContentSize(tween(350)).height(hauteur).background(k.azulejoFonce).clipToBounds()) {
        Canvas(Modifier.matchParentSize().background(k.azulejo)) { azulejos(66.dp.toPx(), Color.White.copy(alpha = .17f)) }
        contenu()
    }
}

@Composable fun LigneRappel(m: Modele) {
    val r = m.etat.collectAsState().value.reglages
    val allumer = rememberRappel(m)
    var heure by remember { mutableStateOf(false) }
    Carton {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Un rappel par jour", style = MaterialTheme.typography.titleMedium)
                Discret("Seulement si tu n'as rien fait. Jamais deux.")
            }
            Switch(r.rappel, allumer)
        }
        Depliant(r.rappel) { Bouton("À %d h %02d".format(r.heure / 60, r.heure % 60), Modifier.padding(top = 12.dp).fillMaxWidth(), Genre.DOUX) { heure = true } }
    }
    if (heure) ChoixHeure(r.heure, { heure = false }) { h -> m.regler { it.copy(heure = h) }; heure = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ChoixHeure(heure: Int, onFermer: () -> Unit, onChoix: (Int) -> Unit) {
    val t = rememberTimePickerState(heure / 60, heure % 60, true)
    Popup("À quelle heure ?", "Juste après ton moment habituel, c'est l'idéal.", "Valider", { onChoix(t.hour * 60 + t.minute) }, onFermer, "Annuler") {
        Box(Modifier.fillMaxWidth(), Alignment.Center) { TimeInput(t) }
    }
}

/** Comment ajouter la voix du Portugal, pas à pas. */
@Composable fun AideVoix(m: Modele) {
    val c = androidx.compose.ui.platform.LocalContext.current
    Carton(fond = LocalTeintes.current.ocreClair, bord = null) {
        Text("Ajouter la voix du Portugal", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        listOf("Touche « Ouvrir les réglages » : la liste des voix s'ouvre.", "Choisis « Portugais (Portugal) », pas « (Brésil) », et télécharge-la.", "Reviens ici, puis touche « J'ai fini ».")
            .forEachIndexed { i, t -> Text("${i + 1}. $t", Modifier.padding(vertical = 3.dp), style = MaterialTheme.typography.bodyMedium) }
        Discret("Rien ne s'ouvre ? Installe « Services vocaux de Google » depuis le Play Store.", Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bouton("Ouvrir les réglages", Modifier.weight(1.4f)) { ouvrirReglagesVoix(c) }
            Bouton("J'ai fini", Modifier.weight(1f), Genre.DOUX) { m.voix.ouvrir() }
        }
    }
}
