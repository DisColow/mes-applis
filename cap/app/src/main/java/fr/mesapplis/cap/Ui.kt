package fr.mesapplis.cap

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons.Filled as M
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Green = Color(0xFF0B6E4F)

@Composable
fun CapTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) darkColorScheme(
        primary = Color(0xFF6FDBB2), onPrimary = Color(0xFF00382A), primaryContainer = Color(0xFF0E5A43), onPrimaryContainer = Color(0xFFC6F7E2),
        secondaryContainer = Color(0xFF26433A), onSecondaryContainer = Color(0xFFD0EADF),
        background = Color(0xFF12181B), surface = Color(0xFF171E22), surfaceVariant = Color(0xFF253036), onSurface = Color(0xFFE5EAEC),
        onSurfaceVariant = Color(0xFFB4C0C6), surfaceContainer = Color(0xFF1B2429), surfaceContainerHigh = Color(0xFF222C32), outlineVariant = Color(0xFF37444B))
    else lightColorScheme(
        primary = Green, onPrimary = Color.White, primaryContainer = Color(0xFFD3F0E4), onPrimaryContainer = Color(0xFF053D2B),
        secondaryContainer = Color(0xFFDCEBE5), onSecondaryContainer = Color(0xFF16352A),
        background = Color.White, surface = Color.White, surfaceVariant = Color(0xFFEFF3F1), onSurface = Color(0xFF161C1A),
        onSurfaceVariant = Color(0xFF55625D), surfaceContainer = Color(0xFFF6F8F7), surfaceContainerHigh = Color(0xFFEDF1EF), outlineVariant = Color(0xFFD9E0DD))
    MaterialTheme(colorScheme = c, content = content)
}

@Composable
fun SignImage(k: Kind, v: String?, size: Dp) =
    Image(SignArt.bitmap(k, v).asImageBitmap(), Alert(k, 0.0, "", LatLon(0.0, 0.0), v).label, Modifier.size(size))

@Composable
fun Round(icon: ImageVector, label: String, tint: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) =
    Surface(onClick, Modifier.size(52.dp), shape = CircleShape, shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, tint = tint) }
    }

// --- Exploration ---

@Composable
fun SearchBar(text: String, onOpen: () -> Unit, onClear: (() -> Unit)?, onSettings: () -> Unit) =
    Surface(onOpen, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp), shadowElevation = 5.dp) {
        Row(Modifier.padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(M.Search, null, tint = MaterialTheme.colorScheme.primary)
            Text(text, Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (onClear == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
            if (onClear != null) IconButton(onClear) { Icon(M.Close, "Effacer la recherche") }
            IconButton(onSettings) { Icon(M.Settings, "Réglages") }
        }
    }

@Composable
fun CategoryChips(selected: Cat?, onPick: (Cat) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in Cat.entries.filter { it.quick }) {
            val on = c == selected
            Surface({ onPick(c) }, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp,
                color = if (on) Color(c.color) else MaterialTheme.colorScheme.surface) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.of(c), null, Modifier.size(18.dp), tint = if (on) Color.White else Color(c.color))
                    Text(c.label, Modifier.padding(start = 7.dp), fontSize = 14.sp, color = if (on) Color.White else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }

// --- Conduite ---

/** Vitesse actuelle et limitation. */
@Composable
fun SpeedBox(s: State) {
    val f = s.fix ?: return
    Row(verticalAlignment = Alignment.Bottom) {
        Surface(shape = RoundedCornerShape(18.dp), shadowElevation = 4.dp,
            color = if (s.speeding) Color(0xFFC8102E) else MaterialTheme.colorScheme.surface) {
            Column(Modifier.widthIn(min = 70.dp).padding(horizontal = 12.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val c = if (s.speeding) Color.White else MaterialTheme.colorScheme.onSurface
                Text("${Math.round(f.speed * 3.6)}", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c, lineHeight = 32.sp)
                Text("km/h", fontSize = 12.sp, color = c.copy(alpha = 0.75f), lineHeight = 14.sp)
            }
        }
        if (s.limit != null) Box(Modifier.padding(start = 6.dp)) { SignImage(Kind.SPEED, s.limit.toString(), 60.dp) }
    }
}

/** Les prochains panneaux, du plus proche au plus lointain. */
@Composable
fun UpcomingSigns(s: State) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    s.dangerZone?.let {
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFC8102E), shadowElevation = 4.dp) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SignImage(Kind.DANGER_ZONE, null, 34.dp)
                Column(Modifier.padding(start = 8.dp)) {
                    Text("Zone de danger", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("encore ${formatDistance(it)}", color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
    s.upcoming.take(3).forEachIndexed { i, u ->
        Surface(shape = RoundedCornerShape(16.dp), shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SignImage(u.alert.kind, u.alert.value, if (i == 0) 46.dp else 32.dp)
                Column(Modifier.padding(start = 9.dp)) {
                    Text(formatDistance(u.distance), fontWeight = FontWeight.Bold, fontSize = if (i == 0) 19.sp else 15.sp)
                    if (i == 0) Text(u.alert.label + if (!u.alert.certain) " probable" else "", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun NavBanner(s: State) {
    val n = s.nav
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Green, contentColor = Color.White, shadowElevation = 6.dp) {
        Column {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (s.rerouting || n == null) {
                    CircularProgressIndicator(Modifier.size(36.dp), color = Color.White)
                    Text(if (s.rerouting) "Nouvel itinéraire…" else "Attente du GPS…", Modifier.padding(start = 16.dp), fontSize = 20.sp)
                } else {
                    ManeuverIcon(n.maneuver, Color.White, Modifier.size(60.dp))
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        if (!n.arrived) Text(formatDistance(n.toNext), fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
                        n.maneuver.exit?.let { Text("Sortie $it", fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                        Text(n.maneuver.toward ?: n.maneuver.text, fontSize = if (n.arrived) 22.sp else 18.sp, lineHeight = 22.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            n?.then?.takeIf { !s.rerouting }?.let { t ->
                Row(Modifier.fillMaxWidth().background(Color(0xFF085740)).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Puis", fontSize = 15.sp); ManeuverIcon(t, Color.White, Modifier.padding(horizontal = 10.dp).size(26.dp))
                    Text(t.street ?: t.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun NavBar(s: State, voice: Boolean, onVoice: () -> Unit, onOverview: () -> Unit, onStop: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), shadowElevation = 10.dp) {
        Row(Modifier.navigationBarsPadding().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val n = s.nav
                if (n == null) Text("En route", fontSize = 20.sp)
                else {
                    val eta = java.time.LocalTime.now().plusSeconds(n.seconds.toLong())
                    Text("Arrivée ${"%d:%02d".format(eta.hour, eta.minute)}", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("${formatDuration(n.seconds)} · ${formatDistance(n.remaining)}" + (if (s.simulating) " · simulation" else ""),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
                    s.via?.let { Text("Étape : ${it.name}", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            IconButton(onVoice) { Icon(if (voice) androidx.compose.material.icons.Icons.AutoMirrored.Filled.VolumeUp else androidx.compose.material.icons.Icons.AutoMirrored.Filled.VolumeOff, if (voice) "Couper la voix" else "Activer la voix") }
            IconButton(onOverview) { Icon(M.Route, "Voir tout le trajet") }
            Button(onStop, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC8102E), contentColor = Color.White)) { Text("Arrêter") }
        }
    }
}

// --- Panneaux du bas ---

@Composable
fun Sheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), shadowElevation = 14.dp) {
        Box {
            Column(Modifier.navigationBarsPadding().padding(20.dp).heightIn(max = 430.dp).verticalScroll(rememberScrollState()), content = content)
            IconButton(onClose, Modifier.align(Alignment.TopEnd).padding(8.dp)) { Icon(M.Close, "Fermer") }
        }
    }

@Composable
fun InfoRow(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 9.dp)) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, Modifier.padding(start = 14.dp), fontSize = 15.sp, lineHeight = 21.sp)
    }

@Composable
fun PlaceSheet(place: Place, poi: Poi?, from: LatLon?, navigating: Boolean, busy: Boolean, prefs: Prefs, onGo: () -> Unit,
               onSave: (String) -> Unit, onOpen: (String) -> Unit, onClose: () -> Unit) = Sheet(onClose) {
    Text(place.name, Modifier.padding(end = 40.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp)
    val sub = listOfNotNull(poi?.type?.takeIf { it != place.name }, from?.let { formatDistance(dist(it, place.pos)) }).joinToString(" · ")
    if (sub.isNotEmpty()) Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
    poi?.hours?.let { h ->
        Hours.status(h, java.time.LocalDateTime.now())?.let { (open, t) ->
            Text(t, Modifier.padding(top = 4.dp), color = if (open) MaterialTheme.colorScheme.primary else Color(0xFFD6293E), fontWeight = FontWeight.Medium) }
    }
    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onGo, Modifier.weight(1f).height(50.dp), enabled = !busy) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(if (navigating) M.AddLocationAlt else M.Directions, null)
            Text(if (navigating) "Ajouter en étape" else "Itinéraire", Modifier.padding(start = 8.dp), fontSize = 16.sp)
        }
    }
    val address = poi?.address ?: place.detail.ifEmpty { null }
    if (address != null) InfoRow(M.Place, address)
    if (poi != null) {
        poi.hours?.let { InfoRow(M.Schedule, Hours.french(it)) }
        poi.phone?.let { InfoRow(M.Phone, it) { onOpen("tel:" + it.substringBefore(';').replace(" ", "")) } }
        poi.website?.let { InfoRow(M.Language, it.removePrefix("https://").removePrefix("http://").trimEnd('/')) { onOpen(if (it.startsWith("http")) it else "https://$it") } }
        for ((k, l, yes) in DETAILS) poi.tags[k]?.let { v ->
            val t = when (v) { "yes" -> yes; "no" -> "$l : non"; "limited" -> "$l : partiel"; else -> "$l : ${v.replace(';', ',').replace('_', ' ')}" }
            InfoRow(M.Info, t) }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip({ onSave("home") }, { Text(if (prefs.home?.pos == place.pos) "C'est la maison ✓" else "Définir comme maison") }, leadingIcon = { Icon(M.Home, null, Modifier.size(18.dp)) })
        AssistChip({ onSave("work") }, { Text(if (prefs.work?.pos == place.pos) "C'est le travail ✓" else "Définir comme travail") }, leadingIcon = { Icon(M.Work, null, Modifier.size(18.dp)) })
        val fav = prefs.favorites.any { it.pos == place.pos }
        AssistChip({ onSave("fav") }, { Text(if (fav) "Favori ✓" else "Favori") }, leadingIcon = { Icon(if (fav) M.Star else M.StarBorder, null, Modifier.size(18.dp)) })
    }
    if (poi != null) TagTable(poi.tags, "https://www.openstreetmap.org/${poi.id}", onOpen)
}

private val DETAILS = listOf(
    Triple("cuisine", "Cuisine", "Cuisine"), Triple("fee", "Payant", "Payant"), Triple("capacity", "Places", "Places"),
    Triple("wheelchair", "Accès fauteuil roulant", "Accessible en fauteuil roulant"), Triple("takeaway", "Vente à emporter", "Vente à emporter"),
    Triple("outdoor_seating", "Terrasse", "Terrasse"), Triple("internet_access", "Wi-Fi", "Wi-Fi"),
    Triple("socket:type2", "Prises type 2", "Prise type 2"), Triple("socket:type2_combo", "Prises CCS", "Prise CCS"),
    Triple("description", "Description", "Description"))

/** Tout ce qu'OpenStreetMap sait de cet objet. */
@Composable
fun TagTable(tags: Tags, url: String, onOpen: (String) -> Unit) {
    var open by remember(url) { mutableStateOf(false) }
    TextButton({ open = !open }) { Text(if (open) "Masquer les données OpenStreetMap" else "Toutes les données OpenStreetMap (${tags.size})") }
    if (open) {
        for ((k, v) in tags.toSortedMap()) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            Text(k, Modifier.weight(0.45f), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(v, Modifier.weight(0.55f), fontSize = 13.sp) }
        TextButton({ onOpen(url) }) { Text("Voir ou corriger sur openstreetmap.org") }
    }
}

@Composable
fun SignSheet(node: Node, kind: Kind, value: String?, certain: Boolean, onOpen: (String) -> Unit, onClose: () -> Unit) = Sheet(onClose) {
    Row(Modifier.padding(end = 40.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        SignImage(kind, value, 64.dp)
        Column(Modifier.padding(start = 16.dp)) {
            Text(Alert(kind, 0.0, "", node.pos, value).label, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(kind.group, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (!certain) Text("Priorité déduite, pas relevée sur place : une rue arrive de la droite et OpenStreetMap n'indique ni stop, " +
        "ni cédez-le-passage, ni feu. Fiez-vous toujours aux panneaux et aux marquages réels.", fontSize = 15.sp, lineHeight = 21.sp)
    TagTable(node.tags, "https://www.openstreetmap.org/node/${node.id}", onOpen)
}

@Composable
fun RouteSheet(to: Place, routes: List<Route>, selected: Int, busy: Boolean, error: String?, prefs: Prefs, onTravel: (Travel) -> Unit,
               onPrefs: ((Prefs) -> Prefs) -> Unit, onSelect: (Int) -> Unit, onStart: () -> Unit, onSimulate: () -> Unit, onRetry: () -> Unit, onClose: () -> Unit) = Sheet(onClose) {
    Text(to.name, Modifier.padding(end = 40.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2)
    Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (t in Travel.entries) FilterChip(t == prefs.travel, { onTravel(t) }, { Icon(when (t) { Travel.CAR -> M.DirectionsCar; Travel.MOTO -> M.TwoWheeler
            Travel.BIKE -> M.DirectionsBike; Travel.WALK -> M.DirectionsWalk }, t.label) }, Modifier.weight(1f))
    }
    if (prefs.travel.motor) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(prefs.noTolls, { onPrefs { it.copy(noTolls = !it.noTolls) } }, { Text("Sans péage") })
        FilterChip(prefs.noHighways, { onPrefs { it.copy(noHighways = !it.noHighways) } }, { Text("Sans autoroute") })
        FilterChip(prefs.noFerries, { onPrefs { it.copy(noFerries = !it.noFerries) } }, { Text("Sans ferry") })
    }
    when {
        busy -> Row(Modifier.padding(vertical = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(28.dp)); Text("Calcul de l'itinéraire…", Modifier.padding(start = 14.dp)) }
        error != null -> { Text(error, Modifier.padding(vertical = 12.dp)); OutlinedButton(onRetry) { Text("Réessayer") } }
        else -> {
            routes.forEachIndexed { i, r ->
                val on = i == selected
                Surface({ onSelect(i) }, Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(16.dp),
                    color = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(formatDuration(r.seconds), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(listOfNotNull(r.via?.let { "par $it" }, "péage".takeIf { r.toll }, "ferry".takeIf { r.ferry }).joinToString(" · "),
                                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatDistance(r.line.length), fontSize = 16.sp)
                    }
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onSimulate, Modifier.height(52.dp)) { Text("Simuler") }
                Button(onStart, Modifier.weight(1f).height(52.dp)) { Icon(M.Navigation, null); Text("Démarrer", Modifier.padding(start = 8.dp), fontSize = 17.sp) }
            }
        }
    }
}

// --- Recherche ---

@Composable
fun SearchScreen(prefs: Prefs, results: List<Place>, busy: Boolean, error: String?, near: LatLon?, onQuery: (String) -> Unit,
                 onCat: (Cat) -> Unit, onPick: (Place) -> Unit, onClose: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding().imePadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClose) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                TextField(q, { q = it; onQuery(it) }, Modifier.weight(1f).focusRequester(focus), placeholder = { Text("Adresse, ville, commerce…") }, singleLine = true,
                    shape = RoundedCornerShape(24.dp), colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                    trailingIcon = { if (q.isNotEmpty()) IconButton({ q = ""; onQuery("") }) { Icon(M.Close, "Effacer") } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onQuery(q) }))
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                if (error != null) item { Text(error, Modifier.padding(20.dp)) }
                if (q.isBlank()) {
                    prefs.home?.let { p -> item { PlaceRow(M.Home, "Maison", p.name, null) { onPick(p) } } }
                    prefs.work?.let { p -> item { PlaceRow(M.Work, "Travail", p.name, null) { onPick(p) } } }
                    items(prefs.favorites) { p -> PlaceRow(M.Star, p.name, p.detail, near?.let { dist(it, p.pos) }) { onPick(p) } }
                    items(prefs.recent) { p -> PlaceRow(M.History, p.name, p.detail, near?.let { dist(it, p.pos) }) { onPick(p) } }
                } else {
                    val cats = Cat.entries.filter { it.quick && fold(it.label).startsWith(fold(q.trim())) }
                    items(cats) { c -> PlaceRow(Icons.of(c), c.label, "Chercher aux alentours", null) { onCat(c) } }
                    items(results) { p -> PlaceRow(M.Place, p.name, p.detail, near?.let { dist(it, p.pos) }) { onPick(p) } }
                    if (results.isEmpty() && cats.isEmpty() && !busy && error == null && q.trim().length >= 3)
                        item { Text("Aucun résultat pour « ${q.trim()} ».", Modifier.padding(20.dp)) }
                }
            }
        }
    }
}

fun fold(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")

@Composable
private fun PlaceRow(icon: ImageVector, title: String, sub: String, d: Double?, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(title, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (d != null) Text(formatDistance(d), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

// --- Réglages ---

@Composable
fun SettingsScreen(prefs: Prefs, cache: Long, onPrefs: ((Prefs) -> Prefs) -> Unit, onClear: () -> Unit, onTest: () -> Unit, onOpen: (String) -> Unit, onClose: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.statusBarsPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClose) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                Text("Réglages", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 48.dp)) {
                item { Title("Carte") }
                item { Toggle("Panneaux et dangers sur la carte", null, prefs.showSigns) { v -> onPrefs { it.copy(showSigns = v) } } }
                item { Toggle("Lieux sur la carte", null, prefs.showPois) { v -> onPrefs { it.copy(showPois = v) } } }
                item { Choice(Theme.entries, prefs.theme, { it.label }) { v -> onPrefs { it.copy(theme = v) } } }
                item { Title("Voix et vitesse") }
                item { Toggle("Annonces vocales", null, prefs.voice) { v -> onPrefs { it.copy(voice = v) } } }
                item { TextButton(onTest, contentPadding = PaddingValues(0.dp)) { Text("Écouter un exemple") } }
                item { Toggle("Bip en cas d'excès de vitesse", null, prefs.beepSpeeding) { v -> onPrefs { it.copy(beepSpeeding = v) } } }
                item { Text("Tolérance avant l'alerte", Modifier.padding(top = 6.dp)) }
                item { Choice(listOf(0, 3, 5, 10), prefs.margin, { "+$it km/h" }) { v -> onPrefs { it.copy(margin = v) } } }
                item { Title("Signalisation annoncée en roulant") }
                for ((g, kinds) in Kind.entries.groupBy { it.group }) {
                    item { Text(g, Modifier.padding(top = 14.dp, bottom = 2.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                    if (g == "Priorités") item {
                        Toggle("Priorités à droite incertaines aussi", "Quand on roule sur un axe plus important que la rue de droite, souvent prioritaire en réalité.",
                            prefs.possibleRight) { v -> onPrefs { it.copy(possibleRight = v) } } }
                    items(kinds) { k -> KindRow(k, prefs.mode(k)) { m -> onPrefs { it.copy(modes = it.modes + (k to m)) } } }
                }
                item { Title("Données") }
                item { Text("Signalisation et lieux gardés sur le téléphone : %.1f Mo. Ils sont relus sur OpenStreetMap au bout de 30 jours.".format(java.util.Locale.FRANCE, cache / 1e6), fontSize = 15.sp, lineHeight = 21.sp) }
                item { TextButton(onClear, contentPadding = PaddingValues(0.dp)) { Text("Vider et retélécharger") } }
                item { Text("Données © contributeurs OpenStreetMap (licence ODbL). Fond de carte : OpenFreeMap et OpenMapTiles. Itinéraires : Valhalla, serveur FOSSGIS. " +
                    "Recherche : Photon, komoot. Signalisation et lieux : Overpass.", Modifier.padding(top = 8.dp), fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                item { TextButton({ onOpen("https://www.openstreetmap.org/copyright") }, contentPadding = PaddingValues(0.dp)) { Text("À propos d'OpenStreetMap") } }
            }
        }
    }
}

@Composable private fun Title(t: String) = Text(t, Modifier.padding(top = 24.dp, bottom = 6.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)

@Composable
private fun Toggle(t: String, sub: String?, v: Boolean, on: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().clickable { on(!v) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(t, fontSize = 16.sp)
            if (sub != null) Text(sub, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Switch(v, on)
    }

@Composable
private fun <T> Choice(all: List<T>, v: T, label: (T) -> String, on: (T) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (x in all) FilterChip(x == v, { on(x) }, { Text(label(x)) }) }

@Composable
private fun KindRow(k: Kind, m: Mode, on: (Mode) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    SignImage(k, if (k == Kind.SPEED) "50" else if (k == Kind.HEIGHT) "3.5 m" else if (k == Kind.WIDTH) "2 m" else if (k == Kind.WEIGHT) "3.5 t" else null, 36.dp)
    Text(k.label, Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 15.sp, lineHeight = 19.sp)
    for ((mode, icon, label) in listOf(Triple(Mode.OFF, M.VisibilityOff, "Masqué"), Triple(Mode.SHOW, M.Visibility, "Affiché"), Triple(Mode.SPEAK, M.VolumeUp, "Affiché et annoncé")))
        Box(Modifier.size(42.dp).clip(CircleShape).background(if (m == mode) MaterialTheme.colorScheme.primary else Color.Transparent).clickable { on(mode) }, Alignment.Center) {
            Icon(icon, "${k.label} : $label", Modifier.size(20.dp), tint = if (m == mode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) }
}
