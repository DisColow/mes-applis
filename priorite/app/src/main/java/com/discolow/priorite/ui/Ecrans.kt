package com.discolow.priorite.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discolow.priorite.coeur.Branche
import com.discolow.priorite.conduite.Etat
import com.discolow.priorite.conduite.Phase
import com.discolow.priorite.conduite.proximite
import com.discolow.priorite.donnees.Passage
import com.discolow.priorite.donnees.Preparation
import com.discolow.priorite.donnees.Reglages
import com.discolow.priorite.donnees.Sensibilite
import com.discolow.priorite.donnees.Son
import com.discolow.priorite.donnees.Trajet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class Ecran { ACCUEIL, CONDUITE, ESSAI, TRAJET, REGLAGES, AIDE }

data class Vue(
    val ecran: Ecran = Ecran.ACCUEIL,
    val etat: Etat = Etat(),
    val reglages: Reglages = Reglages(accueilli = true),
    val trajet: Trajet? = null,
    val corrections: Int = 0,
    val bulleAutorisee: Boolean = true,
    val cartes: Pair<Int, Long> = 0 to 0L,
    val preparation: Preparation.Avance? = null,
    val message: Message? = null,
)

enum class Message { AVERTISSEMENT, POSITION, POSITION_REFUSEE, SANS_POSITION, EFFACER_CARTES }

interface Actions {
    fun aller(e: Ecran)
    fun demarrer()
    fun arreter()
    fun regler(changer: (Reglages) -> Reglages)
    fun juger(p: Passage, avis: Boolean?)
    fun oublierCorrections()
    fun autoriserBulle()
    fun ouvrirReglagesGps()
    fun preparerZone()
    fun arreterPreparation()
    fun montrer(m: Message?)
    fun accepter(m: Message)
}

const val TITRE_AVERTISSEMENT = "Garde toujours l'œil sur la route"
const val AVERTISSEMENT = "Priorité devine les priorités à droite à partir d'une carte. Elle peut en oublier, ou se " +
    "tromper si un panneau n'est pas sur la carte.\n\nPas d'alerte ne veut donc jamais dire « je peux passer ». " +
    "Les panneaux, les feux et ce que tu vois passent avant l'appli."

@Composable
fun Appli(v: Vue, a: Actions) = Theme {
    Box(Modifier.fillMaxSize().background(Fond)) {
        AnimatedContent(
            v.ecran, label = "pages",
            transitionSpec = {
                val sens = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(320)) { sens * it / 4 } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(320)) { -sens * it / 4 } + fadeOut(tween(200)))
            },
        ) { e ->
            when (e) {
                Ecran.ACCUEIL -> Accueil(v, a)
                Ecran.CONDUITE, Ecran.ESSAI -> EcranConduite(v.etat, e == Ecran.ESSAI, a)
                Ecran.TRAJET -> EcranTrajet(v.trajet, a)
                Ecran.REGLAGES -> EcranReglages(v, a)
                Ecran.AIDE -> Aide(a)
            }
        }
        when (val m = v.message) {
            null -> {}
            Message.AVERTISSEMENT -> Popup(
                TITRE_AVERTISSEMENT, AVERTISSEMENT, "J'ai compris", { a.accepter(m) }, { a.montrer(null) }, panneau = true,
            )
            Message.POSITION -> Popup(
                "Ta position précise",
                "L'appli en a besoin pour savoir dans quelle rue tu roules. Elle ne la suit que pendant la conduite, " +
                    "et ton trajet reste dans ton téléphone.",
                "Continuer", { a.accepter(m) }, { a.montrer(null) }, "Plus tard",
            )
            Message.POSITION_REFUSEE -> Popup(
                "Position précise refusée",
                "Sans la position « exacte », impossible de reconnaître la rue. Dans la page qui s'ouvre, choisis " +
                    "Autorisations, Position, puis active « Utiliser la position exacte ».",
                "Ouvrir les autorisations", { a.accepter(m) }, { a.montrer(null) }, "Plus tard",
            )
            Message.SANS_POSITION -> Popup(
                "Je ne sais pas où tu es",
                "Active la localisation, puis lance une conduite quelques instants dehors avant de réessayer.",
                "D'accord", { a.montrer(null) }, { a.montrer(null) },
            )
            Message.EFFACER_CARTES -> Popup(
                "Effacer les cartes ?",
                "Elles seront téléchargées à nouveau quand tu rouleras avec du réseau.",
                "Effacer", { a.accepter(m) }, { a.montrer(null) }, "Garder",
            )
        }
    }
}

private val CROIX = listOf(Branche(0f, false), Branche(90f, true), Branche(-90f, false))

@Composable
private fun Accueil(v: Vue, a: Actions) =
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Priorité", color = Creme, fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                IconButton({ a.aller(Ecran.REGLAGES) }) { Icon(Icons.Default.Settings, "Réglages", tint = Creme) }
            }
            Box(Modifier.fillMaxWidth().height(290.dp).clip(RoundedCornerShape(30.dp)).background(Carte)) {
                Schema(CROIX, 25.0, false, Modifier.fillMaxSize().clearAndSetSemantics {}, Carte)
                PanneauAB1(Modifier.align(Alignment.TopStart).padding(18.dp), 76.dp)
            }
            val enRoute = v.etat.phase != Phase.ARRET
            Bouton(if (enRoute) "Revenir à la conduite" else "Démarrer la conduite", Modifier.fillMaxWidth(), grand = true) {
                if (enRoute) a.aller(Ecran.CONDUITE) else a.demarrer()
            }
            Bouton("Voir et entendre un exemple", Modifier.fillMaxWidth(), Style.DOUX) { a.aller(Ecran.ESSAI) }
            AnimatedVisibility(!v.bulleAutorisee && v.reglages.bulle) {
                Bloc {
                    Titre("Tu roules avec Waze ou Maps ?")
                    Corps("Autorise l'affichage par-dessus les autres applis : le panneau s'y posera à chaque alerte.")
                    Bouton("Autoriser", style = Style.DOUX) { a.autoriserBulle() }
                }
            }
            v.trajet?.takeIf { it.passages.isNotEmpty() }?.let { t ->
                Bloc(action = { a.aller(Ecran.TRAJET) }) {
                    Titre("Dernier trajet")
                    val n = t.passages.size
                    Corps("${date(t.debut)}, ${kilometres(t.metres)}, ${if (n > 1) "$n alertes" else "1 alerte"}")
                    val reste = t.passages.count { it.avis == null }
                    if (reste > 0) Corps("Dis-moi si elles étaient justes : je m'en souviendrai.", Ambre)
                }
            }
            Bloc(action = { a.aller(Ecran.AIDE) }) {
                Titre("Comment ça marche")
                Corps("Ce que l'appli reconnaît, et ce qu'elle peut rater.")
            }
            Spacer(Modifier.height(20.dp))
        }
    }

@Composable
fun EcranConduite(e: Etat, essai: Boolean, a: Actions) {
    val alerte = e.alerte != null
    val fond by animateColorAsState(if (alerte) Color(0xFF4A0D14) else Fond, tween(350), label = "fond")
    BoxWithConstraints(Modifier.fillMaxSize().background(fond).safeDrawingPadding()) {
        val branches = (e.alerte ?: e.prochain?.verdict)?.branches.orEmpty()
        val distance = e.prochain?.takeIf { e.alerte == null || it.verdict.noeud == e.alerte.noeud }?.distance ?: 0.0
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Schema(branches, distance, alerte, Modifier.weight(1f).fillMaxHeight(), fond)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Entete(e)
                    Annonce(e, distance, Modifier.weight(1f))
                    Bouton(if (essai) "Fermer l'exemple" else "Arrêter", Modifier.fillMaxWidth(), Style.DOUX) { a.arreter() }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Entete(e, Modifier.padding(horizontal = 20.dp))
                Schema(branches, distance, alerte, Modifier.weight(1f).fillMaxWidth(), fond)
                Annonce(e, distance, Modifier.fillMaxWidth().height(250.dp).padding(horizontal = 20.dp))
                if (e.phase == Phase.GPS_COUPE) {
                    Bouton("Activer la localisation", Modifier.fillMaxWidth().padding(horizontal = 20.dp)) { a.ouvrirReglagesGps() }
                }
                Bouton(
                    if (essai) "Fermer l'exemple" else "Arrêter", Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    Style.DOUX, grand = true,
                ) { a.arreter() }
            }
        }
    }
}

@Composable
private fun Entete(e: Etat, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(
        e.rue, color = Creme, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    if (e.phase == Phase.PRET) {
        Text("${e.vitesse}", color = Creme, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Text(" km/h", color = Gris, fontSize = 15.sp)
    }
}

@Composable
private fun Annonce(e: Etat, distance: Double, modifier: Modifier) = AnimatedContent(
    e.phase to e.alerte?.velo, modifier, label = "annonce", contentAlignment = Alignment.Center,
    transitionSpec = { (fadeIn(tween(250)) + scaleIn(tween(250), 0.85f)) togetherWith fadeOut(tween(150)) },
) { (phase, velo) ->
    Column(
        Modifier.fillMaxSize().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (velo != null) {
            val boucle = rememberInfiniteTransition(label = "panneau")
            val pouls by boucle.animateFloat(
                0.9f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "pouls",
            )
            PanneauAB1(taille = 124.dp) { pouls }
            Text(
                if (velo) "Vélos à droite" else "Priorité à droite",
                color = Creme, fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
            )
            Text(proximite(distance.roundToInt()), color = Ambre, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        } else {
            val (titre, detail) = when (phase) {
                Phase.RECHERCHE_GPS, Phase.ARRET -> "Recherche du GPS…" to "Pas encore d'alerte. Ça va plus vite à ciel ouvert."
                Phase.GPS_COUPE -> "Localisation coupée" to "Sans elle, je ne peux pas te prévenir."
                Phase.CARTE_EN_COURS -> "Je télécharge la carte…" to "Pas encore d'alerte dans ce quartier."
                Phase.CARTE_ABSENTE -> "Carte indisponible ici" to "Pas d'alerte pour l'instant. Je réessaie dès qu'il y a du réseau."
                Phase.HORS_ROUTE -> "Route inconnue" to "Tu n'es pas sur une rue de la carte : pas d'alerte ici."
                Phase.PRET -> "Je surveille" to if (e.prochain != null) "Prochaine à droite ${proximite(distance.roundToInt())}" else
                    "Reste attentif, je peux en rater."
            }
            Text(titre, color = Creme, fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                detail, color = if (phase == Phase.PRET || phase == Phase.RECHERCHE_GPS) Gris else Ambre,
                fontSize = 18.sp, lineHeight = 24.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EcranTrajet(t: Trajet?, a: Actions) = Page("Dernier trajet", { a.aller(Ecran.ACCUEIL) }) {
    if (t == null || t.passages.isEmpty()) {
        Corps("Aucune alerte pendant ce trajet.")
        return@Page
    }
    Corps("Fallait-il vraiment céder à droite ? Si tu réponds non, je ne t'alerterai plus à ce carrefour dans ce sens.")
    t.passages.distinctBy { it.cle }.forEach { p ->
        Bloc {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Titre(p.rueDroite.ifEmpty { "Rue sans nom" })
                    Corps("Tu roulais ici : ${p.rue.ifEmpty { "rue sans nom" }}${if (p.velo) ". Vélos seulement." else ""}")
                }
                Text(heure(p.heure), color = Gris, fontSize = 15.sp)
            }
            Choix(listOf(true to "Oui", false to "Non"), p.avis) { a.juger(p, if (p.avis == it) null else it) }
        }
    }
}

@Composable
private fun Ligne(titre: String, detail: String, actif: Boolean, changer: (Boolean) -> Unit) =
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Titre(titre)
            Corps(detail)
        }
        Switch(
            actif, changer,
            colors = SwitchDefaults.colors(checkedTrackColor = Rouge, checkedThumbColor = Creme, uncheckedTrackColor = Fond),
        )
    }

@Composable
private fun EcranReglages(v: Vue, a: Actions) = Page("Réglages", { a.aller(Ecran.ACCUEIL) }) {
    val r = v.reglages
    Bloc {
        Titre("Quand prévenir")
        Choix(
            listOf(Sensibilite.ESSENTIEL to "Presque sûr", Sensibilite.EQUILIBRE to "Équilibré", Sensibilite.TOUT to "Au moindre doute"),
            r.sensibilite,
        ) { s -> a.regler { it.copy(sensibilite = s) } }
        AnimatedContent(r.sensibilite, label = "explication") { s ->
            Corps(
                when (s) {
                    Sensibilite.ESSENTIEL -> "Seulement entre rues de même importance, sans feu ni panneau connu. Moins d'alertes, mais plus d'oublis."
                    Sensibilite.EQUILIBRE -> "Aussi quand une petite rue croise une rue un peu plus grande."
                    Sensibilite.TOUT -> "Dès qu'aucun feu ni panneau connu ne règle le carrefour. Beaucoup d'alertes inutiles sur les grands axes."
                },
            )
        }
    }
    Bloc {
        Titre("Combien de temps avant")
        Choix(listOf(4 to "4 s", 6 to "6 s", 9 to "9 s"), r.avance) { s -> a.regler { it.copy(avance = s) } }
        Corps("À 50 km/h, ${r.avance} secondes font environ ${(r.avance * 13.9 / 10).roundToInt() * 10} mètres.")
    }
    Bloc {
        Titre("Son")
        Choix(listOf(Son.VOIX to "Voix", Son.CARILLON to "Carillon", Son.MUET to "Aucun"), r.son) { s -> a.regler { it.copy(son = s) } }
        Ligne("Vibration", "Trois coups brefs à chaque alerte", r.vibreur) { b -> a.regler { it.copy(vibreur = b) } }
    }
    Bloc {
        Ligne("Vélos à contresens", "Prévenir quand seuls des vélos peuvent venir de droite", r.velos) { b ->
            a.regler { it.copy(velos = b) }
        }
        Ligne("Par-dessus les autres applis", "Affiche le panneau sur Waze, Maps…", r.bulle && v.bulleAutorisee) { b ->
            a.regler { it.copy(bulle = b) }
            if (b && !v.bulleAutorisee) a.autoriserBulle()
        }
    }
    Bloc {
        Titre("Cartes")
        val (n, octets) = v.cartes
        Corps(
            if (n == 0) "Elles se téléchargent toutes seules en roulant. Tu peux aussi préparer ton quartier, pour rouler sans réseau."
            else "$n ${if (n > 1) "carrés" else "carré"} dans le téléphone (${String.format(Locale.FRANCE, "%.1f", octets / 1e6)} Mo). Chacun couvre environ 2 km.",
        )
        val p = v.preparation
        if (p != null && p.enCours) {
            LinearProgressIndicator(
                { p.faits / p.total.toFloat() }, Modifier.fillMaxWidth(), color = Ambre, trackColor = Fond,
            )
            Corps("${p.faits} sur ${p.total}")
            Bouton("Arrêter", style = Style.DOUX) { a.arreterPreparation() }
        } else {
            if (p != null) {
                Corps(
                    if (p.rates == 0) "Ta zone est prête." else "${p.rates} sur ${p.total} n'ont pas pu être téléchargés. Réessaie plus tard.",
                    if (p.rates == 0) Vert else Ambre,
                )
            }
            Bouton("Préparer 5 km autour de moi", Modifier.fillMaxWidth(), Style.DOUX) { a.preparerZone() }
            if (n > 0) Bouton("Effacer les cartes", Modifier.fillMaxWidth(), Style.DISCRET) { a.montrer(Message.EFFACER_CARTES) }
        }
    }
    if (v.corrections > 0) Bloc {
        Titre("Tes corrections")
        Corps(if (v.corrections > 1) "${v.corrections} carrefours où je ne t'alerte plus." else "1 carrefour où je ne t'alerte plus.")
        Bouton("Tout réactiver", style = Style.DOUX) { a.oublierCorrections() }
    }
}

@Composable
private fun Aide(a: Actions) = Page("Comment ça marche", { a.aller(Ecran.ACCUEIL) }) {
    Bloc {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PanneauAB1(taille = 76.dp)
            Column(Modifier.weight(1f)) {
                Titre("La règle")
                Corps("Sans feu ni panneau, tu cèdes le passage à tout véhicule qui arrive de droite, vélos compris.")
            }
        }
    }
    Bloc {
        Titre("Ce que fait l'appli")
        Corps(
            "Le GPS trouve ta rue sur la carte OpenStreetMap. L'appli regarde les prochains carrefours, écarte ceux qui " +
                "ont un feu, un stop, un cédez-le-passage ou un rond-point, et te prévient quand une rue arrive de droite.",
        )
    }
    Bloc {
        Titre("Ce qu'elle peut rater")
        Corps(
            "• Un panneau absent de la carte : alerte en trop.\n" +
                "• Une rue ou un sens de circulation mal dessinés, des travaux : alerte oubliée.\n" +
                "• Juste après un virage à une intersection : l'appli suppose que tu vas tout droit.\n" +
                "• Un GPS imprécis, en tunnel ou entre de hauts immeubles.",
        )
        Corps("Le silence ne veut jamais dire que tu as la priorité.", Ambre)
    }
    Bloc {
        Titre("Elle apprend de toi")
        Corps("Après le trajet, à l'arrêt, dis si chaque alerte était juste. Un « non » fait taire ce carrefour.")
    }
    Bloc {
        Titre("Ta vie privée")
        Corps(
            "Trajets et corrections restent dans ton téléphone. Pour obtenir la carte, l'appli demande à un serveur " +
                "OpenStreetMap public des carrés d'environ 2 km : il voit donc le quartier demandé, pas ta position exacte.",
        )
        Corps("Données de carte © les contributeurs d'OpenStreetMap, licence ODbL.")
    }
}

private fun date(t: Long) = SimpleDateFormat("EEEE d MMMM", Locale.FRANCE).format(Date(t)).replaceFirstChar { it.uppercase() }
private fun heure(t: Long) = SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(t))
private fun kilometres(m: Int) = if (m < 1000) "$m m" else String.format(Locale.FRANCE, "%.1f km", m / 1000f)
