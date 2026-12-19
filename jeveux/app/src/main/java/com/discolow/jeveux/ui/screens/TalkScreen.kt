package com.discolow.jeveux.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.components.SoftButton
import com.discolow.jeveux.ui.theme.Jv

/** « Besoin d'en parler ? » : l'appli n'est pas un soin. Accessible depuis chaque écran (icône en haut à droite). */
@Composable
fun TalkScreen() {
    JvScaffold("Besoin d'en parler ?", fab = false) { TalkContent() }
}

/**
 * Version autonome (premier lancement, écran verrouillé) : même contenu, avec un bouton Fermer.
 * Les numéros ne révèlent rien de ce qui est dans l'appli.
 */
@Composable
fun TalkOverlay(onClose: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    androidx.compose.foundation.layout.Column(
        androidx.compose.ui.Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onClose) { Text("← Fermer") }
        TalkContent()
    }
}

@Composable
fun ColumnScope.TalkContent() {
    val context = LocalContext.current
    fun dial(n: String) = context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n")))
    run {
        Text("Cette appli n'est pas un soin.", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Elle aide à bousculer des habitudes, pas à traverser un moment dur. Si ça ne va pas, " +
                "parler à quelqu'un dont c'est le métier change vraiment les choses, et ce n'est pas réservé aux « cas graves ».",
            style = MaterialTheme.typography.bodyLarge,
        )

        JvCard(color = Jv.CoralLight, border = null) {
            Text("Des idées noires, envie d'en finir ?", style = MaterialTheme.typography.titleLarge)
            Text(
                "Appelle le 3114, le numéro national de prévention du suicide. Gratuit, 24 h/24, 7 j/7, " +
                    "avec des professionnels du soin. Tu peux aussi appeler pour un proche.",
                style = MaterialTheme.typography.bodyMedium,
            )
            BigButton("Appeler le 3114", color = Jv.Coral, icon = Icons.Rounded.Call) { dial("3114") }
            Text("Danger immédiat : 15 (Samu) ou 112.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            SoftButton("Appeler le 15", icon = Icons.Rounded.Call) { dial("15") }
        }

        SectionTitle("Pour aller mieux, sur la durée")
        JvCard {
            Text("Consulter un psy", style = MaterialTheme.typography.titleMedium)
            Text(
                "Psychologue, psychiatre ou psychothérapeute : un premier rendez-vous sert déjà à y voir plus clair. " +
                    "Les thérapies comportementales et cognitives (TCC) et l'ACT, dont s'inspire cette appli, se pratiquent avec un professionnel.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Ton médecin traitant", style = MaterialTheme.typography.titleMedium)
            Text(
                "Il peut t'orienter, et avec le dispositif « Mon soutien psy », des séances chez un psychologue partenaire sont remboursées.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Juste parler, anonymement", style = MaterialTheme.typography.titleMedium)
            Text("SOS Amitié écoute, jour et nuit : 09 72 39 40 50.", style = MaterialTheme.typography.bodyMedium)
            SoftButton("Appeler SOS Amitié", icon = Icons.Rounded.Call) { dial("0972394050") }
        }
        Hint("Les appels se lancent depuis ton téléphone : l'appli ne voit rien et ne garde aucune trace.")
    }
}
