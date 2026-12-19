package com.discolow.jeveux.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import com.discolow.jeveux.notif.Notifs
import com.discolow.jeveux.ui.theme.JeVeuxTheme

/** FragmentActivity (et pas seulement ComponentActivity) : BiometricPrompt en a besoin. */
class MainActivity : FragmentActivity() {

    /** Écran à ouvrir, demandé par une notification ou le widget. */
    val pendingRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LockState.install()
        if (savedInstanceState == null) pendingRoute.value = intent?.getStringExtra(Notifs.EXTRA_ROUTE)
        setContent { JeVeuxTheme { AppRoot(this) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Notifs.EXTRA_ROUTE)?.let { pendingRoute.value = it }
    }
}
