package com.discolow.neant.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.discolow.neant.son.Erreur
import com.discolow.neant.son.EtatShizuku
import com.discolow.neant.son.Mode
import com.discolow.neant.son.Phase
import com.discolow.neant.son.Probleme
import com.discolow.neant.son.Situation

object Couleurs {
    val fond = Color(0xFF0B0914)
    val carte = Color(0xFF181428)
    val bord = Color(0xFF2C2545)
    val texte = Color(0xFFF3EFFB)
    val doux = Color(0xFFB0A7C6)
    val violet = Color(0xFF7A4DDB)
    val violetClair = Color(0xFFC58BFF)
    val rose = Color(0xFFFF6F91)
    val orange = Color(0xFFFF9A5C)
    val or = Color(0xFFFFD9A0)
    val vert = Color(0xFF7BE0A8)
}

enum class Page { ACCUEIL, AIDE, SHIZUKU }

/** Tout ce que l'interface peut demander à l'appli. */
interface Actions {
    fun basculer()
    fun choisir(mode: Mode)
    fun aller(page: Page)
    fun sonEssai()
    fun fermerErreur()
    fun obtenirShizuku()
    fun ouvrirShizuku()
    fun autoriserShizuku()
}

@Composable
fun Appli(
    page: Page,
    situation: Situation,
    mode: Mode,
    shizuku: EtatShizuku,
    essaiEnCours: Boolean,
    actions: Actions,
) {
    MaterialTheme(darkColorScheme(primary = Couleurs.orange, background = Couleurs.fond, onBackground = Couleurs.texte)) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF1A1230), Couleurs.fond, Couleurs.fond)),
            ),
        ) {
            AnimatedContent(
                page,
                transitionSpec = {
                    val sens = if (targetState == Page.ACCUEIL) -1 else 1
                    (slideInHorizontally(tween(320)) { sens * it / 3 } + fadeIn(tween(320))) togetherWith
                        (slideOutHorizontally(tween(320)) { -sens * it / 3 } + fadeOut(tween(200)))
                },
                label = "page",
            ) { p ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .safeDrawingPadding()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (p) {
                        Page.ACCUEIL -> Accueil(situation, mode, shizuku, actions)
                        Page.AIDE -> Aide(situation, essaiEnCours, actions)
                        Page.SHIZUKU -> PageShizuku(shizuku, actions)
                    }
                }
            }
            situation.erreur?.let { PopupErreur(it, actions) }
        }
    }
}

@Composable
private fun Accueil(s: Situation, mode: Mode, shizuku: EtatShizuku, actions: Actions) {
    Text("Néant", color = Couleurs.texte, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Orbe(
        actif = s.phase == Phase.ACTIF,
        occupe = s.phase == Phase.DEMARRAGE,
        toucher = actions::basculer,
        modifier = Modifier.widthIn(max = 330.dp).fillMaxWidth(),
    )
    AnimatedContent(
        s.phase,
        transitionSpec = {
            (fadeIn(tween(300)) + slideInVertically { it / 2 }) togetherWith
                (fadeOut(tween(150)) + slideOutVertically { -it / 2 })
        },
        label = "statut",
    ) { phase ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (phase) {
                    Phase.ETEINT -> "Son normal"
                    Phase.DEMARRAGE -> "Ouverture du vide…"
                    Phase.ACTIF -> "Le son part dans le néant"
                },
                color = if (phase == Phase.ACTIF) Couleurs.or else Couleurs.texte,
                fontSize = 21.sp, fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                when (phase) {
                    Phase.ETEINT -> "Touche le cercle pour couper la sortie"
                    Phase.DEMARRAGE -> "Un instant"
                    Phase.ACTIF -> "Lance ton enregistrement, touche pour rétablir"
                },
                color = Couleurs.doux, fontSize = 14.sp,
            )
        }
    }
    Spacer(Modifier.height(22.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        CarteMode(
            "Simple", "Coupe le volume média. Rien à installer.",
            mode == Mode.SIMPLE, Modifier.weight(1f),
        ) { actions.choisir(Mode.SIMPLE) }
        CarteMode(
            "Néant",
            if (shizuku == EtatShizuku.PRET) "Vraie sortie vide. Shizuku est prêt." else "Vraie sortie vide. Demande Shizuku.",
            mode == Mode.NEANT, Modifier.weight(1f),
        ) { actions.choisir(Mode.NEANT) }
    }
    AnimatedVisibility(mode == Mode.NEANT && shizuku != EtatShizuku.PRET) {
        Column {
            Spacer(Modifier.height(12.dp))
            Bouton("Préparer Shizuku", plein = true) { actions.aller(Page.SHIZUKU) }
        }
    }
    Spacer(Modifier.height(12.dp))
    Bouton("Enregistrer avec le son", plein = false) { actions.aller(Page.AIDE) }
    Spacer(Modifier.height(14.dp))
    Text(
        "Alarmes, sonnerie, notifications et appels s'entendent toujours.",
        color = Couleurs.doux, fontSize = 12.5.sp, textAlign = TextAlign.Center,
    )
}

@Composable
private fun CarteMode(titre: String, texte: String, choisi: Boolean, modifier: Modifier, toucher: () -> Unit) {
    val bord by animateColorAsState(if (choisi) Couleurs.orange else Couleurs.bord, tween(250), label = "bord")
    val fond by animateColorAsState(if (choisi) Color(0xFF2A1D30) else Couleurs.carte, tween(250), label = "fond")
    val forme = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(forme).background(fond).border(1.5.dp, bord, forme)
            .selectable(choisi, role = Role.RadioButton, onClick = toucher)
            .padding(16.dp),
    ) {
        Text(titre, color = Couleurs.texte, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(texte, color = Couleurs.doux, fontSize = 13.sp, lineHeight = 18.sp, minLines = 3)
    }
}

@Composable
private fun Aide(s: Situation, essaiEnCours: Boolean, actions: Actions) {
    Entete("Enregistrer avec le son", actions)
    Carte {
        Etape(1, "Active Néant", "Avec le cercle de l'accueil, ou avec le bouton « Néant » des réglages rapides.")
        Etape(
            2, "Règle l'enregistreur d'écran",
            "Dans ses réglages, choisis le son du système (« Sons internes ») comme source, pas le micro : le micro n'entendrait rien.",
        )
        Etape(3, "Enregistre", "Le téléphone se tait, mais la vidéo garde le son.", dernier = true)
    }
    Spacer(Modifier.height(14.dp))
    Carte {
        Titre("Vérifier en 10 secondes")
        Texte("Lance un enregistrement, joue ce son, puis regarde la vidéo : tu dois entendre une petite mélodie.")
        Spacer(Modifier.height(12.dp))
        Bouton(if (essaiEnCours) "Mélodie en cours…" else "Jouer le son d'essai", plein = true, actif = !essaiEnCours, toucher = actions::sonEssai)
        if (s.phase != Phase.ACTIF) {
            Spacer(Modifier.height(8.dp))
            Texte("Néant est éteint : la mélodie s'entendra aussi sur le téléphone.")
        }
    }
    Spacer(Modifier.height(14.dp))
    Carte {
        Titre("La vidéo est muette ?")
        Texte(
            "Si c'est en mode Simple, passe en mode Néant : l'appli filmée ne voit plus un volume à zéro.\n\n" +
                "Certaines applis (musique, films protégés, appels) interdisent l'enregistrement de leur son. " +
                "Dans ce cas, il manque même sans Néant.",
        )
    }
}

@Composable
private fun PageShizuku(etat: EtatShizuku, actions: Actions) {
    Entete("Préparer Shizuku", actions)
    Texte("Shizuku est une appli gratuite qui donne à Néant le droit de détourner le son, sans root. À préparer une fois.")
    Spacer(Modifier.height(14.dp))
    Carte {
        Etape(1, "Installer Shizuku", "Depuis le Play Store.", fait = etat != EtatShizuku.ABSENT) {
            Bouton("Obtenir Shizuku", plein = true, toucher = actions::obtenirShizuku)
        }
        Etape(
            2, "Le démarrer",
            "1. Paramètres › À propos du téléphone : touche 7 fois « Version OS ».\n" +
                "2. Paramètres › Paramètres supplémentaires › Options pour les développeurs : active « Débogage USB », " +
                "« Débogage USB (paramètres de sécurité) » et « Débogage sans fil ».\n" +
                "3. Dans Shizuku : « Démarrer via le débogage sans fil », association, puis « Démarrer ».\n" +
                "À refaire après chaque redémarrage du téléphone.",
            fait = etat == EtatShizuku.PRET || etat == EtatShizuku.A_AUTORISER,
        ) {
            if (etat == EtatShizuku.ARRETE) Bouton("Ouvrir Shizuku", plein = true, toucher = actions::ouvrirShizuku)
        }
        Etape(3, "Autoriser Néant", "Une fenêtre de Shizuku te demande ton accord.", fait = etat == EtatShizuku.PRET, dernier = true) {
            if (etat == EtatShizuku.A_AUTORISER) Bouton("Autoriser", plein = true, toucher = actions::autoriserShizuku)
        }
    }
    AnimatedVisibility(etat == EtatShizuku.PRET, enter = fadeIn() + scaleIn(initialScale = 0.9f)) {
        Column {
            Spacer(Modifier.height(16.dp))
            Bouton("C'est prêt, retour à l'accueil", plein = true) { actions.aller(Page.ACCUEIL) }
        }
    }
}

@Composable
private fun PopupErreur(e: Erreur, actions: Actions) {
    val figee = LocalInspectionMode.current
    val visible = remember(e) { MutableTransitionState(figee).apply { targetState = true } }
    Dialog(onDismissRequest = actions::fermerErreur) {
        AnimatedVisibility(
            visible,
            enter = fadeIn() + scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), 0.8f),
            exit = fadeOut() + scaleOut(),
        ) {
            val forme = RoundedCornerShape(28.dp)
            Column(
                Modifier.fillMaxWidth().clip(forme)
                    .background(Brush.verticalGradient(listOf(Color(0xFF2B1D45), Couleurs.carte)))
                    .border(1.dp, Couleurs.bord, forme).padding(24.dp),
            ) {
                Titre(
                    when (e.probleme) {
                        Probleme.SHIZUKU_ARRETE -> "Shizuku n'est pas lancé"
                        Probleme.SHIZUKU_A_AUTORISER -> "Néant n'est pas autorisé"
                        Probleme.SHIZUKU_PERDU -> "Shizuku s'est arrêté"
                        Probleme.REDIRECTION_REFUSEE -> "Le vide ne s'est pas ouvert"
                        Probleme.VOLUME_BLOQUE -> "Le volume ne se coupe pas"
                    },
                )
                Texte(
                    when (e.probleme) {
                        Probleme.SHIZUKU_ARRETE -> "Le mode Néant en a besoin. Le son est resté normal."
                        Probleme.SHIZUKU_A_AUTORISER -> "Shizuku tourne, il ne manque que ton accord. Le son est resté normal."
                        Probleme.SHIZUKU_PERDU -> "Le son est revenu sur le téléphone. Redémarre Shizuku pour continuer."
                        Probleme.REDIRECTION_REFUSEE ->
                            "Le son est resté normal. Vérifie que « Débogage USB (paramètres de sécurité) » est activé, " +
                                "ou utilise le mode Simple."
                        Probleme.VOLUME_BLOQUE -> "Le téléphone a refusé de couper le volume média. Essaie le mode Néant."
                    } + (e.detail?.let { "\n\nDétail : $it" } ?: ""),
                )
                Spacer(Modifier.height(18.dp))
                if (e.probleme != Probleme.VOLUME_BLOQUE) {
                    Bouton("Préparer Shizuku", plein = true) {
                        actions.fermerErreur()
                        actions.aller(Page.SHIZUKU)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Bouton("Fermer", plein = false, toucher = actions::fermerErreur)
            }
        }
    }
}

@Composable
private fun Entete(titre: String, actions: Actions) {
    Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Couleurs.carte)
                .clickable(onClickLabel = "Retour") { actions.aller(Page.ACCUEIL) },
            Alignment.Center,
        ) { Text("←", color = Couleurs.texte, fontSize = 20.sp) }
        Text(
            titre, Modifier.padding(start = 14.dp),
            color = Couleurs.texte, fontSize = 22.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun Carte(contenu: @Composable ColumnScope.() -> Unit) {
    val forme = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth().clip(forme).background(Couleurs.carte).border(1.dp, Couleurs.bord, forme)
            .animateContentSize().padding(18.dp),
        content = contenu,
    )
}

@Composable
private fun Etape(
    numero: Int, titre: String, texte: String,
    fait: Boolean = false, dernier: Boolean = false,
    action: @Composable () -> Unit = {},
) {
    val teinte by animateColorAsState(if (fait) Couleurs.vert else Couleurs.orange, label = "étape")
    Row(Modifier.fillMaxWidth().padding(bottom = if (dernier) 0.dp else 18.dp)) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(teinte.copy(alpha = 0.2f)), Alignment.Center) {
            Text(if (fait) "✓" else "$numero", color = teinte, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Titre(titre)
            if (!fait) {
                Texte(texte)
                Spacer(Modifier.height(10.dp))
                action()
            }
        }
    }
}

@Composable
private fun Titre(texte: String) {
    Text(texte, Modifier.padding(bottom = 4.dp), color = Couleurs.texte, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Texte(texte: String) {
    Text(texte, color = Couleurs.doux, fontSize = 14.5.sp, lineHeight = 21.sp)
}

@Composable
private fun Bouton(texte: String, plein: Boolean, actif: Boolean = true, toucher: () -> Unit) {
    val forme = RoundedCornerShape(16.dp)
    val fond = when {
        !plein -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
        actif -> Brush.horizontalGradient(listOf(Couleurs.orange, Couleurs.rose))
        else -> Brush.horizontalGradient(listOf(Couleurs.bord, Couleurs.bord))
    }
    Box(
        Modifier.fillMaxWidth().clip(forme).background(fond)
            .then(if (plein) Modifier else Modifier.border(1.dp, Couleurs.bord, forme))
            .clickable(enabled = actif, role = Role.Button, onClick = toucher)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        Alignment.Center,
    ) {
        Text(
            texte, color = if (plein && actif) Color(0xFF23101A) else Couleurs.texte,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
    }
}
