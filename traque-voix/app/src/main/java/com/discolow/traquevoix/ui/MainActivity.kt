package com.discolow.traquevoix.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.discolow.traquevoix.audio.Player
import com.discolow.traquevoix.data.Store
import kotlinx.coroutines.launch

/** Les écrans ouverts, du premier au dernier. */
class Nav(start: List<String>) {
    var stack by mutableStateOf(start); private set
    val now get() = stack.last()
    val deep get() = stack.size > 1
    fun tab(t: String) { stack = listOf(t) }
    fun open(r: String) { if (now != r) stack = stack + r }
    fun back() { if (deep) stack = stack.dropLast(1) }
    /** Remplace l'écran ouvert, pour ne pas y revenir. */
    fun swap(r: String) { stack = stack.dropLast(1).filter { it != r } + r }
    companion object { val TABS = listOf("traques", "voix") }
}

class MainActivity : ComponentActivity() {
    private val shared = mutableStateOf<List<Uri>>(emptyList()); private val asked = mutableStateOf<String?>(null)

    override fun onCreate(state: Bundle?) { super.onCreate(state); enableEdgeToEdge(); if (state == null) take(intent); setContent { TraqueTheme { Root(shared = shared, asked = asked) } } }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); take(i) }
    override fun onStart() { super.onStart(); visible = true }
    override fun onStop() { super.onStop(); visible = false }
    override fun onDestroy() { if (isFinishing) Player.stop(); super.onDestroy() }

    @Suppress("DEPRECATION") private fun take(i: Intent?) {
        i?.getStringExtra("traque")?.let { asked.value = it }
        shared.value = when (i?.action) {
            Intent.ACTION_SEND -> listOfNotNull(if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableExtra(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> (if (Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableArrayListExtra(Intent.EXTRA_STREAM)).orEmpty()
            else -> return
        }
    }
    companion object { @Volatile var visible = false }
}

@Composable fun Root(start: List<String> = listOf("traques"), shared: MutableState<List<Uri>> = remember { mutableStateOf(emptyList()) }, asked: MutableState<String?> = remember { mutableStateOf(null) }) {
    val nav = remember { Nav(start) }; val c = LocalContext.current
    val bar = remember { SnackbarHostState() }; val scope = rememberCoroutineScope()
    LaunchedEffect(asked.value) { asked.value?.let { if (Store.hunt(it) != null) { nav.tab("traques"); nav.open("traque:$it") }; asked.value = null } }
    BackHandler(nav.deep) { nav.back() }
    BackHandler(!nav.deep && nav.now != "traques") { nav.tab("traques") }
    CompositionLocalProvider(LocalSay provides { m -> scope.launch { bar.currentSnackbarData?.dismiss(); bar.showSnackbar(m) } }) {
        Scaffold(snackbarHost = { SnackbarHost(bar) }, containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0),
            bottomBar = {
                AnimatedVisibility(!nav.deep, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        for ((r, icon, name) in listOf(Triple("traques", Icons.Rounded.TravelExplore, "Traques"), Triple("voix", Icons.Rounded.RecordVoiceOver, "Voix")))
                            NavigationBarItem(nav.now == r, { nav.tab(r) }, { Icon(icon, null) }, label = { Text(name) })
                    }
                }
            }) { pad ->
            AnimatedContent(nav.stack, Modifier.padding(pad).consumeWindowInsets(pad).navigationBarsPadding(), contentKey = { it.last() }, label = "écran", transitionSpec = {
                val a = initialState; val b = targetState; val ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)
                when {
                    // Un écran qui s'ouvre glisse par-dessus ; le précédent recule un peu.
                    b.size > a.size -> (slideInHorizontally(tween(340, easing = ease)) { it / 3 } + fadeIn(tween(220))) togetherWith (scaleOut(tween(340, easing = ease), 0.95f) + fadeOut(tween(160)))
                    b.size < a.size -> (scaleIn(tween(340, easing = ease), 0.95f) + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(300, easing = ease)) { it / 3 } + fadeOut(tween(160)))
                    else -> { val way = if (Nav.TABS.indexOf(b.last()) >= Nav.TABS.indexOf(a.last())) 1 else -1
                        (slideInHorizontally(tween(300, easing = ease)) { way * it / 6 } + fadeIn(tween(220, 60))) togetherWith (slideOutHorizontally(tween(300, easing = ease)) { -way * it / 6 } + fadeOut(tween(120))) }
                }
            }) { stack ->
                val r = stack.last(); val id = r.substringAfter(':', "")
                when (r.substringBefore(':')) {
                    "traques" -> HuntsScreen(nav)
                    "voix" -> PeopleScreen(nav)
                    "personne" -> PersonScreen(nav, id)
                    "extrait" -> ExtractScreen(nav, id.ifEmpty { null })
                    "nouvelle" -> NewHuntScreen(nav, id.ifEmpty { null })
                    "traque" -> HuntScreen(nav, id)
                    "piste" -> TrackScreen(nav, id.substringBefore('/'), id.substringAfter('/'))
                    "infos" -> InfoScreen(nav)
                }
            }
        }
        // Un fichier partagé peut servir à deux choses : on demande.
        if (shared.value.isNotEmpty()) {
            fun hunt() { Draft.add(c, shared.value); shared.value = emptyList(); if (!nav.now.startsWith("nouvelle")) nav.open("nouvelle") }
            if (shared.value.size > 1) LaunchedEffect(shared.value) { hunt() }
            else Dialog({ shared.value = emptyList() }) { Rise { Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) { Column(Modifier.padding(24.dp)) {
                Text("Que faire de ce fichier ?", Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center); Spacer(Modifier.height(18.dp))
                MainButton("Y chercher une voix", Icons.Rounded.TravelExplore, Modifier.fillMaxWidth()) { hunt() }; Spacer(Modifier.height(10.dp))
                SoftButton("Extrait d'une voix à suivre", Icons.Rounded.RecordVoiceOver, Modifier.fillMaxWidth()) { Extract.load(c, shared.value.first()); shared.value = emptyList(); if (!nav.now.startsWith("extrait")) nav.open("extrait") }
            } } } }
        }
    }
}

/** Fait grandir une fenêtre à son arrivée. */
@Composable fun Rise(content: @Composable () -> Unit) {
    val grow = remember { Animatable(0f) }; LaunchedEffect(Unit) { grow.animateTo(1f, spring(0.68f, Spring.StiffnessMediumLow)) }
    Box(Modifier.graphicsLayer { val k = 0.86f + 0.14f * grow.value; scaleX = k; scaleY = k; alpha = grow.value.coerceIn(0f, 1f) }) { content() }
}
