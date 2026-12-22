package fr.mesapplis.cap

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Garde le guidage et la voix actifs quand l'écran est éteint ou qu'une autre appli est ouverte. */
class NavService : Service() {
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var watching = false
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        if (i?.action == "stop") { App.engine.stop(); stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("nav", "Guidage", NotificationManager.IMPORTANCE_LOW))
        val n = notification(App.engine.state.value)
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) else startForeground(1, n)
        } catch (e: Exception) { stopSelf(); return START_NOT_STICKY }   // position refusée : pas de guidage en arrière-plan
        if (!watching) {
            watching = true
            scope.launch {
                App.engine.state.map { s -> title(s) to text(s) }.distinctUntilChanged().collect {
                    if (App.engine.state.value.route != null) nm.notify(1, notification(App.engine.state.value))
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun title(s: State): String {
        val n = s.nav ?: return "Guidage en cours"
        return if (n.arrived) "Vous êtes arrivé" else "${formatDistance(n.toNext)} · ${n.maneuver.text}"
    }
    private fun text(s: State): String {
        val n = s.nav ?: return s.destination?.name.orEmpty()
        val a = s.upcoming.firstOrNull()?.let { " · ${it.alert.label}" }.orEmpty()
        return "${formatDuration(n.seconds)} · ${formatDistance(n.remaining)}$a"
    }

    private fun notification(s: State): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, NavService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "nav").setSmallIcon(R.drawable.ic_notif).setContentTitle(title(s)).setContentText(text(s))
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_NAVIGATION)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setColor(0xFF0B6E4F.toInt())
            .addAction(Notification.Action.Builder(null, "Arrêter", stop).build()).build()
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
