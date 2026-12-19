package com.discolow.jeveux.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.data.pick
import com.discolow.jeveux.ui.components.BigButton
import com.discolow.jeveux.ui.components.Hint
import com.discolow.jeveux.ui.components.JvCard
import com.discolow.jeveux.ui.components.JvScaffold
import com.discolow.jeveux.ui.components.SectionTitle
import com.discolow.jeveux.ui.theme.Jv
import com.discolow.jeveux.ui.vm.RightsViewModel
import com.discolow.jeveux.ui.vm.repoViewModel

/** Cartes « J'ai le droit » : une permission tirée au hasard, pour retourner le cerveau en 10 secondes. */
@Composable
fun RightsScreen(s: Settings) {
    val vm = repoViewModel { RightsViewModel(it) }
    val card by vm.card.collectAsStateWithLifecycle()
    val custom by vm.custom.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    val flip = remember { Animatable(0f) }
    LaunchedEffect(card) {
        if (card != null) { flip.snapTo(90f); flip.animateTo(0f, tween(350)) }
    }
    LaunchedEffect(Unit) { if (card == null) vm.draw() }

    JvScaffold("J'ai le droit") {
        Hint(s.tone.pick("Tire une carte, lis-la à voix haute si tu peux. C'est tout.", "Une carte. À voix haute. Dix secondes. Go."))
        Box(
            Modifier.fillMaxWidth().height(260.dp)
                .graphicsLayer { rotationY = flip.value; cameraDistance = 16 * density }
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.linearGradient(listOf(Jv.Coral, Jv.Sun)))
                .clickable { vm.draw() }
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(card ?: "", style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
        }
        BigButton("Une autre carte", color = Jv.Coral, icon = Icons.Rounded.Style) { vm.draw() }

        SectionTitle("Mes cartes")
        Hint("Écris tes propres permissions. Elles rejoignent le paquet.")
        OutlinedTextField(
            text, { text = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("J'ai le droit de…") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.medium,
        )
        BigButton("Ajouter au paquet", color = Jv.Sun, enabled = text.isNotBlank()) { vm.add(text); text = "" }
        for (r in custom) JvCard(padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                IconButton(onClick = { vm.delete(r.id) }) { Icon(Icons.Rounded.DeleteOutline, "Effacer", tint = Jv.InkSoft) }
            }
        }
    }
}
