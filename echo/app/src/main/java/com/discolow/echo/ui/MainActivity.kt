package com.discolow.echo.ui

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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.discolow.echo.App
import com.discolow.echo.audio.Player
import kotlinx.coroutines.launch

/** Les écrans ouverts, du premier au dernier. Les trois onglets, puis ce qu'on ouvre par-dessus. */
class Nav(start: List<String>) {
    var stack by mutableStateOf(start); private set
    val now get() = stack.last()
    val deep get() = stack.size > 1
    fun tab(t: String) { stack = listOf(t) }
    fun open(r: String) { if (now != r) stack = stack + r }
    fun back() { if (deep) stack = stack.dropLast(1) }
    /** Remplace l'écran ouvert, pour ne pas y revenir. */
    fun swap(r: String) { stack = stack.dropLast(1).filter { it != r } + r }
    companion object { val TABS = listOf("voix", "parler", "sons") }
}

class MainActivity : ComponentActivity() {
    private val shared = mutableStateOf<List<Uri>>(emptyList())

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        if (state == null) take(intent)
        setContent { EchoTheme { Root(shared = shared) } }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); take(i) }
    override fun onStart() { super.onStart(); visible = true }
    override fun onStop() { super.onStop(); visible = false }
    override fun onDestroy() { if (isFinishing) Player.stop(); super.onDestroy() }

    @Suppress("DEPRECATION") private fun take(i: Intent?) {
        shared.value = when (i?.action) {
            Intent.ACTION_SEND -> listOfNotNull(if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableExtra(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> (if (Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableArrayListExtra(Intent.EXTRA_STREAM)).orEmpty()
            else -> return
        }
    }
    companion object { @Volatile var visible = false }
}

@Composable fun Root(start: List<String> = listOf("voix"), shared: MutableState<List<Uri>> = remember { mutableStateOf(emptyList()) }) {
    val nav = remember { Nav(start) }
    val bar = remember { SnackbarHostState() }; val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(shared.value) { if (shared.value.isNotEmpty()) { Draft.add(context, shared.value); shared.value = emptyList(); if (!nav.now.startsWith("cloner")) nav.open("cloner") } }
    BackHandler(nav.deep) { nav.back() }
    BackHandler(!nav.deep && nav.now != "voix") { nav.tab("voix") }
    CompositionLocalProvider(LocalSay provides { m -> scope.launch { bar.currentSnackbarData?.dismiss(); bar.showSnackbar(m) } }) {
        Scaffold(snackbarHost = { SnackbarHost(bar) }, containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0),
            bottomBar = {
                AnimatedVisibility(!nav.deep, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        for ((r, icon, name) in listOf(Triple("voix", Icons.Rounded.GraphicEq, "Voix"), Triple("parler", Icons.Rounded.RecordVoiceOver, "Parler"), Triple("sons", Icons.Rounded.LibraryMusic, "Créations")))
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
                    // D'un onglet à l'autre, dans le sens de la barre.
                    else -> { val way = if (Nav.TABS.indexOf(b.last()) >= Nav.TABS.indexOf(a.last())) 1 else -1
                        (slideInHorizontally(tween(300, easing = ease)) { way * it / 6 } + fadeIn(tween(220, 60))) togetherWith (slideOutHorizontally(tween(300, easing = ease)) { -way * it / 6 } + fadeOut(tween(120))) }
                }
            }) { stack ->
                val r = stack.last(); val id = r.substringAfter(':', "")
                when (r.substringBefore(':')) {
                    "voix" -> VoicesScreen(nav)
                    "parler" -> SpeakScreen(nav)
                    "sons" -> ClipsScreen(nav)
                    "fiche" -> VoiceScreen(nav, id)
                    "cloner" -> CloneScreen(nav, id.ifEmpty { null })
                    "reglages" -> SettingsScreen(nav)
                }
            }
        }
    }
}
