package com.discolow.jeveux.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.discolow.jeveux.data.Settings
import com.discolow.jeveux.notif.Notifs
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.components.GlobalActions
import com.discolow.jeveux.ui.components.LocalActions
import com.discolow.jeveux.ui.screens.CaptureSheet
import com.discolow.jeveux.ui.screens.LockScreen
import com.discolow.jeveux.ui.screens.OnboardingScreen
import kotlinx.coroutines.launch

/** Racine : verrou, puis premier lancement, puis l'appli. */
@Composable
fun AppRoot(activity: MainActivity) {
    val context = LocalContext.current
    val repo = context.repo
    val settings by repo.settings.collectAsStateWithLifecycle(initialValue = null)
    val s = settings
    if (s == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    // À chaque retour dans l'appli : on retient le jour (pour la relance douce).
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) scope.launch { repo.markOpened() } }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(s.onboarded, s.morningOn, s.morningMinutes, s.eveningOn, s.eveningMinutes, s.nudgeOn) {
        Notifs.schedule(context, s)
    }

    when {
        s.lockOn && !LockState.unlocked -> LockScreen(onUnlock = { LockState.unlocked = true })
        !s.onboarded -> OnboardingScreen()
        else -> Main(activity, s)
    }
}

@Composable
private fun Main(activity: MainActivity, s: Settings) {
    val nav = rememberNavController()
    var capturing by remember { mutableStateOf(false) }
    val actions = remember(nav) {
        GlobalActions(
            capture = { capturing = true },
            talk = { nav.go(Routes.TALK) },
            navigate = { if (it == Routes.HOME) nav.popBackStack(Routes.HOME, inclusive = false) else nav.go(it) },
            back = { if (!nav.popBackStack()) activity.finish() },
        )
    }
    val pending by activity.pendingRoute
    LaunchedEffect(pending) {
        val r = pending ?: return@LaunchedEffect
        activity.pendingRoute.value = null
        when (r) {
            Routes.CAPTURE -> capturing = true
            Routes.HOME -> nav.popBackStack(Routes.HOME, inclusive = false)
            else -> nav.go(r)
        }
    }
    CompositionLocalProvider(LocalActions provides actions) {
        JvNavHost(nav, s)
        if (capturing) CaptureSheet(s, onDismiss = { capturing = false }, onDismantle = { id -> capturing = false; nav.go(Routes.dismantle(id)) })
    }
}

fun NavHostController.go(route: String) = navigate(route) { launchSingleTop = true }
