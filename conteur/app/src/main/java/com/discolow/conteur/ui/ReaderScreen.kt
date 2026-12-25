package com.discolow.conteur.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.discolow.conteur.App
import com.discolow.conteur.data.*
import com.discolow.conteur.text.Cast
import com.discolow.conteur.text.Corrector
import com.discolow.conteur.tts.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Item(val page: Page, val index: Int, val first: Boolean)

@Composable fun ReaderScreen(id: String, nav: Nav) {
    val books by Library.books.collectAsState()
    val b = books.firstOrNull { it.id == id } ?: return
    val s by Player.state.collectAsState()
    val mine = s.book == id
    val notif = rememberNotificationAsk()
    LaunchedEffect(b) { if (!mine) Player.open(b) else Player.refresh(b) }
    val items = remember(b) { b.pages.flatMap { p -> p.paras.indices.map { Item(p, it, it == 0) } } }
    val list = rememberLazyListState(remember { App.settings.position(id)?.let { pos -> items.indexOfFirst { it.page.id == pos.first && it.index == pos.second } }?.coerceAtLeast(0) ?: 0 })
    val now = if (mine) s.chunk else null
    val nowAt = if (now == null) -1 else items.indexOfFirst { it.page.id == now.page && it.index == now.para }
    // Le texte suit la voix, sauf si on est en train de le parcourir du doigt.
    LaunchedEffect(nowAt, s.playing) {
        if (nowAt >= 0 && s.playing && !list.isScrollInProgress) {
            val seen = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == nowAt }
            val h = list.layoutInfo.viewportEndOffset
            if (seen == null || seen.offset < 0 || seen.offset + seen.size > h * 0.8f) list.animateScrollToItem(nowAt, -h / 4)
        }
    }
    var edit by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var photo by remember { mutableStateOf<Page?>(null) }
    var options by rememberSaveable { mutableStateOf(false) }

    Scaffold(topBar = { Bar(b.title, nav) {
        IconButton({ nav.open("cast:$id") }) { Icon(Icons.Rounded.Groups, "Personnages") }
        IconButton({ options = true }) { Icon(Icons.Rounded.Tune, "Options de lecture") }
    } }, bottomBar = { PlayerBar(b, mine, s, notif) }) { pad ->
        LazyColumn(Modifier.padding(pad), list, contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 40.dp)) {
            itemsIndexed(items, key = { _, it -> it.page.id + it.index }) { i, it ->
                if (it.first) Row(Modifier.fillMaxWidth().padding(top = if (i == 0) 0.dp else 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Muted(it.page.number?.let { n -> "Page $n" } ?: "Page sans numéro")
                    HorizontalDivider(Modifier.weight(1f).padding(horizontal = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    if (it.page.image != null) IconButton({ photo = it.page }) { Icon(Icons.Rounded.Image, "Voir la photo de la page", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    if (it.page.image != null) IconButton({ nav.open("decode:$id|${it.page.id}") }) { Icon(Icons.Rounded.ManageSearch, "Voir le décodage de la page", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                ParaView(b, it.page.paras[it.index], now?.takeIf { _ -> i == nowAt }?.let { c -> c.from until c.to }, { at -> notif(); if (!mine) Player.open(b); Player.playAt(it.page.id, it.index, at) }) { edit = it.page.id to it.index }
            }
        }
    }
    edit?.let { (p, i) -> EditSheet(b, p, i, { photo = it }, { edit = null; nav.open("decode:$id|$p") }) { edit = null } }
    photo?.let { p -> Library.image(b.id, p)?.let { PhotoDialog(it) { photo = null } } }
    if (options) OptionsSheet { options = false }
}

@Composable private fun ParaView(b: Book, p: Para, now: IntRange?, onTap: (Int) -> Unit, onLong: () -> Unit) {
    val names = p.segs.filter { it.dialogue }.map { it.who }.distinct()
    val size = App.settings.textSize
    val doubt = MaterialTheme.colorScheme.error
    Column(Modifier.padding(vertical = if (p.title) 14.dp else 5.dp)) {
        if (names.isNotEmpty() && p.segs.none { it.cue }) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (n in names) { val i = b.characters.indexOfFirst { it.id == n }; Text(b.characters.getOrNull(i)?.name ?: "Qui parle ?", color = speakerColor(i), style = MaterialTheme.typography.labelLarge) }
        }
        val text = buildAnnotatedString {
            for ((k, s) in p.segs.withIndex()) {
                // « LINA, bas. — » : le nom prend la couleur du personnage.
                if (s.cue && !s.dialogue) { val i = b.characters.indexOfFirst { it.id == p.segs.getOrNull(k + 1)?.who }; withStyle(SpanStyle(color = if (i >= 0) speakerColor(i) else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)) { append(s.text) }; continue }
                val c = if (s.dialogue) speakerColor(b.characters.indexOfFirst { it.id == s.who }) else Color.Unspecified
                // Seule une réplique dont on ne connaît pas l'auteur reste en gris.
                if (s.dialogue && s.who == null) withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(s.text) } else if (names.size > 1 && s.dialogue) withStyle(SpanStyle(color = c)) { append(s.text) } else append(s.text)
            }
            for (d in p.doubts) if (!d.solved) { val at = p.text.indexOf(d.word); if (at >= 0) addStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = doubt), at, at + d.word.length) }
            now?.let { addStyle(SpanStyle(background = Lamp, color = OnLamp), it.first.coerceIn(0, p.text.length), (it.last + 1).coerceIn(0, p.text.length)) }
        }
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        Text(text, Modifier.fillMaxWidth().pointerInput(p) { detectTapGestures(onLongPress = { onLong() }, onTap = { o -> layout?.let { onTap(it.getOffsetForPosition(o)) } }) },
            fontFamily = Serif, fontSize = (if (p.title) size * 1.25f else size).sp, lineHeight = (size * (if (p.title) 1.5f else 1.55f)).sp, fontWeight = if (p.title) FontWeight.Bold else null,
            textAlign = if (p.title) TextAlign.Center else TextAlign.Start, style = TextStyle(textIndent = if (p.title || p.cont || names.isNotEmpty()) null else TextIndent(18.sp)), onTextLayout = { layout = it })
    }
}

@Composable private fun PlayerBar(b: Book, mine: Boolean, s: Player.State, notif: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
        Column(Modifier.navigationBarsPadding()) {
            if (mine && s.count > 0) Progress({ s.index / s.count.toFloat() }, Modifier.fillMaxWidth().height(3.dp), color = Lamp, trackColor = MaterialTheme.colorScheme.surfaceVariant)
            val who = s.chunk?.takeIf { mine }?.let { c -> if (!c.dialogue) "Narrateur" else b.character(c.who)?.name ?: "Voix inconnue" }
            val info = when { mine && s.error != null -> s.error; mine && s.playing && s.waiting -> "Préparation de la voix…"; mine && s.sleepAt < 0 -> "Arrêt à la fin de la page"; mine && s.sleepAt > 0 -> "Arrêt dans ${((s.sleepAt - System.currentTimeMillis()) / 60_000 + 1).coerceAtLeast(1)} min"; else -> who }
            info?.let { Text(it, Modifier.fillMaxWidth().padding(top = 10.dp, start = 16.dp, end = 16.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = if (mine && s.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                IconButton({ Player.page(-1) }) { Icon(Icons.Rounded.KeyboardDoubleArrowLeft, "Page précédente") }
                IconButton({ Player.step(-1) }) { Icon(Icons.Rounded.SkipPrevious, "Phrase précédente", Modifier.size(30.dp)) }
                FilledIconButton({ notif(); if (!mine) Player.open(b); Player.toggle() }, Modifier.size(64.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = Lamp, contentColor = OnLamp)) {
                    Icon(if (mine && s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (mine && s.playing) "Pause" else "Lire", Modifier.size(36.dp))
                }
                IconButton({ Player.step(1) }) { Icon(Icons.Rounded.SkipNext, "Phrase suivante", Modifier.size(30.dp)) }
                IconButton({ Player.page(1) }) { Icon(Icons.Rounded.KeyboardDoubleArrowRight, "Page suivante") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun OptionsSheet(onClose: () -> Unit) {
    val set = App.settings
    val s by Player.state.collectAsState()
    ModalBottomSheet(onClose) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text("Vitesse", style = MaterialTheme.typography.titleMedium)
            Chips(listOf(0.8f to "0,8×", 1f to "1×", 1.15f to "1,15×", 1.3f to "1,3×", 1.5f to "1,5×"), set.speed) { set.speed = it; if (Player.state.value.playing) Player.step(0) }
            Text("Minuterie", Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleMedium)
            var chosen by remember { mutableIntStateOf(if (s.sleepAt < 0) -1 else 0) }
            Chips(listOf(0 to "Aucune", -1 to "Fin de la page", 15 to "15 min", 30 to "30 min", 60 to "1 h"), chosen) { chosen = it; Player.sleep(it) }
            Text("Taille du texte", Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleMedium)
            Slider(set.textSize, { set.textSize = it }, valueRange = 15f..30f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Une seule voix", style = MaterialTheme.typography.titleMedium); Muted("Tout est lu par le narrateur.") }
                Switch(set.oneVoice, { set.oneVoice = it; if (Player.state.value.playing) Player.step(0); Library.get(Player.state.value.book)?.let(Player::refresh) })
            }
        }
    }
}

/** Corriger un paragraphe : le texte, les mots douteux, et qui parle. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable private fun EditSheet(b: Book, pageId: String, index: Int, onPhoto: (Page) -> Unit, onDecode: () -> Unit, onClose: () -> Unit) {
    val page = b.pages.firstOrNull { it.id == pageId } ?: return
    val p = page.paras.getOrNull(index) ?: return
    fun save(f: (Para) -> Para) = Library.update(b.id) { x -> x.copy(sessions = x.sessions.map { s -> s.copy(pages = s.pages.map { q -> if (q.id == pageId) q.copy(paras = q.paras.mapIndexed { i, y -> if (i == index) f(y) else y }) else q }) }) }
    var texts by remember(p) { mutableStateOf(p.segs.map { it.text }) }
    var naming by remember { mutableStateOf<Int?>(null) }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Corriger ce passage", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            }
            if (page.image != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ onPhoto(page) }) { Text("Voir la page") }
                OutlinedButton(onDecode) { Text("Voir le décodage") }
            }
            p.doubts.forEachIndexed { k, d ->
                if (!d.solved) Column {
                    Muted("Mot mal lu : « ${d.raw} »")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (w in (listOf(d.word) + d.choices + d.raw).distinct()) SuggestionChip({ save { q -> Corrector.replace(q, d.word, w).let { r -> r.copy(doubts = r.doubts.mapIndexed { i, y -> if (i == k) y.copy(word = w, solved = true) else y }) } } }, { Text(w) })
                    }
                } else if (d.ai && d.word != d.raw && Regex("(?<![\\p{L}\\d])" + Regex.escape(d.word) + "(?![\\p{L}\\d])").containsMatchIn(p.text)) Column {
                    Muted("Corrigé par l'IA : « ${d.word} », lu « ${d.raw} »")
                    SuggestionChip({ save { q -> Corrector.replace(q, d.word, d.raw).let { r -> r.copy(manual = true, doubts = r.doubts.filterIndexed { i, _ -> i != k }) } } }, { Text("Remettre « ${d.raw} »") })
                }
            }
            p.segs.forEachIndexed { k, s ->
                if (s.dialogue) Who(b, s) { who -> if (who == NEW) naming = k else save { q -> setSpeaker(q, k, who) } } else Muted("Narrateur")
                OutlinedTextField(texts.getOrElse(k) { "" }, { t -> texts = texts.toMutableList().also { it[k] = t } }, Modifier.fillMaxWidth())
                TextButton({ save { q -> q.copy(segs = q.segs.mapIndexed { i, y -> if (i == k) (if (y.dialogue) y.copy(dialogue = false, who = null, by = Seg.UNKNOWN) else y.copy(dialogue = true, by = Seg.MANUAL)) else y }) } }, contentPadding = PaddingValues(0.dp)) { Text(if (s.dialogue) "Ce n'est pas une réplique" else "C'est une réplique") }
            }
            Button({ save { q -> q.copy(manual = true, segs = q.segs.mapIndexed { i, y -> y.copy(text = texts.getOrElse(i) { y.text }) }.filter { it.text.isNotEmpty() }.ifEmpty { listOf(Seg("")) }, doubts = q.doubts.map { d -> if (texts.joinToString("").contains(d.word)) d else d.copy(solved = true) }) }; onClose() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Enregistrer le texte") }
        }
    }
    naming?.let { k -> NameDialog("Nouveau personnage", "", { naming = null }) { name ->
        val before = Library.get(b.id) ?: return@NameDialog
        val cast = Cast(before.characters); val c = cast.getOrAdd(name)
        Library.update(b.id) { com.discolow.conteur.text.Casting.assign(it.copy(characters = cast.list)) }
        save { q -> setSpeaker(q, k, c.id) }
    } }
}

private const val NEW = "+"
/** Le même personnage pour tous les morceaux d'une réplique coupée par une incise. */
private fun setSpeaker(p: Para, k: Int, who: String?): Para {
    val old = p.segs[k].who
    return p.copy(segs = p.segs.mapIndexed { i, y -> if (i == k || y.dialogue && y.who == old) y.copy(who = who, by = Seg.MANUAL) else y })
}

@Composable private fun Who(b: Book, s: Seg, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        val i = b.characters.indexOfFirst { it.id == s.who }
        OutlinedButton({ open = true }) { Text(b.characters.getOrNull(i)?.name ?: "Qui parle ?", color = speakerColor(i)); Icon(Icons.Rounded.ArrowDropDown, null) }
        DropdownMenu(open, { open = false }) {
            b.characters.forEachIndexed { k, c -> DropdownMenuItem({ Text(c.name, color = speakerColor(k)) }, { open = false; onPick(c.id) }) }
            DropdownMenuItem({ Text("Nouveau personnage…") }, { open = false; onPick(NEW) })
            DropdownMenuItem({ Text("Je ne sais pas") }, { open = false; onPick(null) })
        }
    }
}

@Composable fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(onDismiss, confirmButton = { TextButton({ onOk(t.trim()); onDismiss() }, enabled = t.isNotBlank()) { Text("Valider") } }, dismissButton = { TextButton(onDismiss) { Text("Annuler") } },
        title = { Text(title) }, text = { OutlinedTextField(t, { t = it }, label = { Text("Nom") }, singleLine = true) })
}

@Composable fun PhotoDialog(file: java.io.File, onClose: () -> Unit) {
    val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, file) { value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(file.path)?.asImageBitmap() } }
    var zoom by remember { mutableFloatStateOf(1f) }; var x by remember { mutableFloatStateOf(0f) }; var y by remember { mutableFloatStateOf(0f) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Box(Modifier.fillMaxSize().clipToBounds().transformable(rememberTransformableState { z, pan, _ -> zoom = (zoom * z).coerceIn(1f, 6f); x += pan.x; y += pan.y; if (zoom == 1f) { x = 0f; y = 0f } })) {
                img?.let { Image(it, "Photo de la page", Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = x; translationY = y }, contentScale = ContentScale.Fit) }
                IconButton(onClose, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) { Icon(Icons.Rounded.Close, "Fermer", tint = Color.White) }
            }
        }
    }
}
