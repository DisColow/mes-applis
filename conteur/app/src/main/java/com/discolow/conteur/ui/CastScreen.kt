package com.discolow.conteur.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.discolow.conteur.data.*
import com.discolow.conteur.text.Casting
import com.discolow.conteur.tts.Player

private fun change(book: String, c: String, f: (Character) -> Character) { Library.update(book) { b -> b.copy(characters = b.characters.map { if (it.id == c) f(it).copy(manual = true) else it }) }; Library.get(book)?.let { Player.refresh(it) } }

@Composable fun CastScreen(id: String, nav: Nav) {
    val books by Library.books.collectAsState()
    val b = books.firstOrNull { it.id == id } ?: return
    var open by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val lines = remember(b) { b.pages.flatMap { it.paras }.flatMap { p -> p.segs.filter { it.dialogue }.map { it.who }.distinct() }.groupingBy { it }.eachCount() }
    val quote = remember(b) { b.pages.flatMap { it.paras }.flatMap { it.segs }.filter { it.dialogue && it.who != null }.groupBy { it.who!! }.mapValues { (_, v) -> v.map { it.text }.filter { it.length in 12..140 }.maxByOrNull { it.length } ?: v.first().text } }
    fun hear(v: Voice, text: String) { error = null; Player.preview(v, b.lang, text) { error = it } }
    val sample = if (b.lang == "en") "Listen closely, for the story is about to begin." else "Écoute bien, car l'histoire va commencer."

    Scaffold(topBar = { Bar("Personnages", nav) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            error?.let { item { Text("Voix indisponible : $it.", color = MaterialTheme.colorScheme.error) } }
            item {
                val v = b.narrator ?: Casting.NARRATOR
                Row_("Narrateur", Casting.info(v).label, -1, { hear(v, sample) }) { open = "" }
            }
            items(b.characters.sortedByDescending { lines[it.id] ?: 0 }, key = { it.id }) { c ->
                val who = listOfNotNull(when (c.gender) { Gender.F -> if (c.age == Age.CHILD) "fille" else "femme"; Gender.M -> if (c.age == Age.CHILD) "garçon" else "homme"; else -> null }, c.age.fr.takeIf { c.age != Age.ADULT && c.age != Age.CHILD }?.let { if (it == "âgé" && c.gender == Gender.F) "âgée" else it }, c.trait.ifBlank { null }).joinToString(", ")
                Row_(c.name, listOf(who, plural(lines[c.id] ?: 0, "réplique")).filter { it.isNotBlank() }.joinToString(" · "), b.characters.indexOf(c), { hear(c.voice ?: Casting.NARRATOR, quote[c.id] ?: sample) }) { open = c.id }
            }
            lines[null]?.let { n -> item { Muted("${plural(n, "réplique")} sans auteur connu. Elles sont lues par le narrateur, d'un ton un peu plus haut. Appui long sur la réplique, dans le texte, pour dire qui parle.", Modifier.padding(8.dp)) } }
            if (b.characters.isEmpty()) item { Muted("Personne n'a encore parlé dans ce livre.", Modifier.padding(8.dp)) }
        }
    }
    open?.let { CharacterSheet(b, b.character(it), { v -> hear(v, quote[it] ?: sample) }) { open = null } }
}

@Composable private fun Row_(name: String, sub: String, index: Int, onHear: () -> Unit, onOpen: () -> Unit) = Surface(onOpen, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(Modifier.fillMaxWidth().padding(16.dp, 10.dp, 8.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(name, style = MaterialTheme.typography.titleMedium, color = if (index < 0) MaterialTheme.colorScheme.onSurface else speakerColor(index)); Muted(sub) }
        IconButton(onHear, Modifier.size(48.dp)) { Icon(Icons.Rounded.VolumeUp, "Écouter la voix de $name", tint = MaterialTheme.colorScheme.primary) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable private fun CharacterSheet(b: Book, c: Character?, hear: (Voice) -> Unit, onClose: () -> Unit) {
    var renaming by remember { mutableStateOf(false) }
    var merging by remember { mutableStateOf(false) }
    val voice = (if (c == null) b.narrator else c.voice) ?: Casting.NARRATOR
    fun set(v: Voice) {
        if (c == null) { Library.update(b.id) { it.copy(narrator = v) }; Library.get(b.id)?.let { Player.refresh(it) } } else change(b.id, c.id) { it.copy(voice = v) }
        hear(v)
    }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c?.name ?: "Narrateur", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (c != null) TextButton({ renaming = true }) { Text("Renommer") }
            }
            if (c != null) {
                if (c.aliases.isNotEmpty()) Muted("Aussi appelé : ${c.aliases.joinToString(", ")}")
                Chips(listOf(Gender.F to "Femme", Gender.M to "Homme"), c.gender) { g -> change(b.id, c.id) { x -> x.copy(gender = g, voice = null).let { it.copy(voice = Casting.choose(it, others(b, c))) } } }
                Chips(Age.entries.map { it to it.fr.replaceFirstChar { x -> x.uppercase() } }, c.age) { a -> change(b.id, c.id) { x -> x.copy(age = a, voice = null).let { it.copy(voice = Casting.choose(it, others(b, c))) } } }
            }
            Text("Hauteur", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
            var pitch by remember(voice) { mutableFloatStateOf(voice.pitch) }
            Slider(pitch, { pitch = it }, valueRange = 0.8f..1.3f, onValueChangeFinished = { set(voice.copy(pitch = pitch)) })
            Text("Débit", style = MaterialTheme.typography.titleMedium)
            var speed by remember(voice) { mutableFloatStateOf(voice.speed) }
            Slider(speed, { speed = it }, valueRange = 0.7f..1.3f, onValueChangeFinished = { set(voice.copy(speed = speed)) })
            Text("Voix", style = MaterialTheme.typography.titleMedium)
            Muted("Touche une voix pour l'entendre et la choisir.")
            val used = (b.characters.filter { it.id != c?.id }.mapNotNull { it.voice?.id } + listOfNotNull(b.narrator?.id.takeIf { c != null })).toSet()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (v in Casting.VOICES.sortedBy { (if ((it.gender == Gender.F) == (Casting.info(voice).gender == Gender.F)) 0 else 1) }) FilterChip(v.id == voice.id, { set(voice.copy(id = v.id)) }, { Text(v.label + if (v.id in used) " (prise)" else "") })
            }
            if (c != null && b.characters.size > 1) TextButton({ merging = true }, Modifier.padding(top = 8.dp)) { Text("C'est la même personne que…") }
        }
    }
    if (c != null && renaming) NameDialog("Renommer", c.name, { renaming = false }) { n -> change(b.id, c.id) { it.copy(name = n, aliases = (it.aliases + it.name - n).distinct()) } }
    if (c != null && merging) AlertDialog({ merging = false }, confirmButton = { TextButton({ merging = false }) { Text("Annuler") } }, title = { Text("${c.name} est en fait…") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) { for (o in b.characters) if (o.id != c.id) TextButton({ merge(b.id, c, o); merging = false; onClose() }) { Text(o.name) } }
    })
}

private fun others(b: Book, c: Character) = b.characters.filter { it.id != c.id }.mapNotNull { it.voice } + (b.narrator ?: Casting.NARRATOR)

/** Réunit deux fiches : les répliques de [from] passent à [to]. */
private fun merge(book: String, from: Character, to: Character) {
    Library.update(book) { b ->
        b.copy(characters = b.characters.filter { it.id != from.id }.map { if (it.id == to.id) it.copy(aliases = (it.aliases + from.name + from.aliases).distinct(), manual = true) else it },
            sessions = b.sessions.map { s -> s.copy(pages = s.pages.map { p -> p.copy(paras = p.paras.map { x -> x.copy(segs = x.segs.map { y -> if (y.who == from.id) y.copy(who = to.id) else y }) }) }) })
    }
    Library.get(book)?.let { Player.refresh(it) }
}
