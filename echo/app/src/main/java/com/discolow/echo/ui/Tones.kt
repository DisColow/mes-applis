package com.discolow.echo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.discolow.echo.data.SUNG
import com.discolow.echo.data.Source
import com.discolow.echo.voice.Song
import com.discolow.echo.voice.Tone
import kotlin.math.roundToInt

class Look(val label: String, val icon: ImageVector, val color: Color)

/** L'image d'un ton : une icône et une couleur, les mêmes partout. */
fun look(tone: String?) = when (tone) {
    SUNG -> Look("Chant", Icons.Rounded.MusicNote, Color(0xFFB65FCF))
    else -> Tone[tone].let { t -> Look(t.label, when (t) {
        Tone.PLAIN -> Icons.Rounded.SentimentSatisfied; Tone.LIVELY -> Icons.Rounded.Bolt; Tone.JOY -> Icons.Rounded.SentimentVerySatisfied; Tone.CALM -> Icons.Rounded.SelfImprovement
        Tone.SAD -> Icons.Rounded.SentimentDissatisfied; Tone.ANGRY -> Icons.Rounded.Whatshot; Tone.SURPRISE -> Icons.Rounded.AutoAwesome; Tone.SOFT -> Icons.Rounded.Hearing
    }, when (t) {
        Tone.PLAIN -> Color(0xFF8A7391); Tone.LIVELY -> Color(0xFFDB7A2B); Tone.JOY -> Color(0xFFE0A100); Tone.CALM -> Color(0xFF3E9E8F)
        Tone.SAD -> Color(0xFF4F7FC4); Tone.ANGRY -> Color(0xFFD5483F); Tone.SURPRISE -> Color(0xFFD75A97); Tone.SOFT -> Color(0xFF7A6BC9)
    }) }
}

@Composable fun ToneBadge(tone: String?, size: androidx.compose.ui.unit.Dp = 40.dp, on: Boolean = true) { val l = look(tone)
    val bg by animateColorAsState(if (on) l.color else l.color.copy(alpha = 0.16f), label = "pastille"); val fg by animateColorAsState(if (on) Color.White else l.color, label = "icône")
    Box(Modifier.size(size).clip(CircleShape).background(bg), Alignment.Center) { Icon(l.icon, null, Modifier.size(size * 0.58f), tint = fg) }
}

/** Le choix d'une intonation. Un point signale celles que la personne a enregistrées elle-même. */
@Composable fun TonePicker(tone: Tone, force: Float, sources: List<Source>, onTone: (Tone) -> Unit, onForce: (Float) -> Unit) = Column {
    val list = rememberLazyListState(maxOf(0, tone.ordinal - 1))
    LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(Tone.entries, { it.id }) { t ->
        val on = t == tone; val k by animateFloatAsState(if (on) 1.12f else 1f, spring(0.5f, 500f), label = "ton")
        Column(Modifier.width(76.dp).clip(MaterialTheme.shapes.medium).clickable { onTone(t) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.scale(k)) { ToneBadge(t.id, 46.dp, on); if (t != Tone.PLAIN && sources.any { it.tone == t.id }) Box(Modifier.align(Alignment.TopEnd).size(13.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background).padding(2.dp).clip(CircleShape).background(Glow)) }
            Spacer(Modifier.height(6.dp)); Text(t.label, style = MaterialTheme.typography.labelMedium, color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    } }
    AnimatedVisibility(tone != Tone.PLAIN, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column(Modifier.padding(horizontal = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Muted("Léger"); Slider(force, { onForce((it * 10).roundToInt() / 10f) }, Modifier.weight(1f).padding(horizontal = 12.dp), valueRange = 0.6f..1.4f, steps = 7, colors = SliderDefaults.colors(thumbColor = look(tone.id).color, activeTrackColor = look(tone.id).color, activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent)); Muted("Fort")
        }
        if (READING.any { it.tone == tone.id }) Muted(if (sources.any { it.tone == tone.id }) "D'après ton propre enregistrement sur ce ton" else "Enregistre-toi sur ce ton pour qu'il te ressemble davantage", Modifier.padding(bottom = 4.dp))
    } }
}

/** Le choix d'une chanson. */
@Composable fun SongPicker(song: Song, onSong: (Song) -> Unit) = LazyRow(state = rememberLazyListState(maxOf(0, Song.all.indexOf(song))), horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(Song.all, { it.id }) { s ->
    val on = s.id == song.id; val source = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if (on) look(SUNG).color else MaterialTheme.colorScheme.surfaceContainer, label = "chanson"); val fg by animateColorAsState(if (on) Color.White else MaterialTheme.colorScheme.onSurface, label = "titre")
    Surface({ onSong(s) }, Modifier.size(132.dp, 96.dp).pressed(source), shape = MaterialTheme.shapes.medium, color = bg, contentColor = fg, interactionSource = source) {
        Column(Modifier.padding(12.dp)) { Icon(if (s.id == "marseillaise") Icons.Rounded.Flag else Icons.Rounded.MusicNote, null, Modifier.size(22.dp)); Spacer(Modifier.weight(1f)); Text(s.name, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }
} }

/** Les passages à lire : ce qui est déjà enregistré est coché. */
@Composable fun Passages(have: (String?) -> Boolean, onPick: (Passage) -> Unit) = Column { READING.forEachIndexed { i, p ->
    val done = have(p.tone)
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onPick(p) }.padding(vertical = 7.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        ToneBadge(p.tone, 40.dp, done); Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Text(p.title); Muted(if (done) "Enregistré" else if (i == 0) "${p.length}, l'essentiel" else p.length) }
        AnimatedContent(done, transitionSpec = { (scaleIn(initialScale = 0.4f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.4f) + fadeOut()) }, label = "fait") { if (it) Icon(Icons.Rounded.CheckCircle, "Fait", tint = MaterialTheme.colorScheme.primary) else Icon(Icons.Rounded.Mic, "Enregistrer ${p.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
} }
