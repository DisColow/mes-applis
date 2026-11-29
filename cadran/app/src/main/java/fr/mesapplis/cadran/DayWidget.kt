package fr.mesapplis.cadran

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Widget de l'écran d'accueil : le cadran de 24 heures du jour, avec l'aiguille de l'heure,
 * la date et l'événement en cours (ou le suivant) au centre. Toucher le widget ouvre l'appli.
 *
 * Il se redessine toutes les 5 minutes tant que le téléphone est allumé (l'aiguille ne bouge que
 * d'un degré en 5 minutes), quand on quitte l'appli, quand l'agenda change pendant que l'appli
 * est ouverte, au démarrage du téléphone et au changement d'heure ou de fuseau.
 */
class DayWidget : AppWidgetProvider() {

    companion object {
        private const val ACTION_REFRESH = "fr.mesapplis.cadran.WIDGET_REFRESH"
        private const val REFRESH_MS = 5 * 60_000L

        /** Pour les aperçus (tests) : événements et heure fictifs. */
        var testSource: ((LocalDate) -> List<Event>)? = null
        var testNow: (() -> Long)? = null

        /** Redessine tous les widgets Cadran posés sur l'écran d'accueil. */
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, DayWidget::class.java))
            if (ids.isEmpty()) return
            for (id in ids) update(ctx, mgr, id)
            scheduleNext(ctx)
        }

        private fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val sizePx = sizeOf(ctx, mgr.getAppWidgetOptions(id))
            val views = RemoteViews(ctx.packageName, R.layout.widget_day)
            runCatching { render(ctx, sizePx) }.onSuccess { bmp ->
                views.setImageViewBitmap(R.id.widget_dial, bmp)
                views.setContentDescription(R.id.widget_dial, "Cadran de la journée")
            }
            val open = PendingIntent.getActivity(
                ctx, 0,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            mgr.updateAppWidget(id, views)
        }

        /** Côté du carré dessiné, en pixels : la plus petite dimension du widget (limitée pour la mémoire). */
        private fun sizeOf(ctx: Context, options: Bundle?): Int {
            val d = ctx.resources.displayMetrics.density
            val wDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val hDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
            val sideDp = listOf(wDp, hDp).filter { it > 0 }.minOrNull() ?: 220
            return (sideDp * d).toInt().coerceIn((120 * d).toInt(), 900)
        }

        /** Dessine le cadran du jour (le même que dans l'appli) dans une image carrée de [sizePx] pixels. */
        fun render(ctx: Context, sizePx: Int): Bitmap {
            val zone = ZoneId.systemDefault()
            val now = testNow?.invoke() ?: System.currentTimeMillis()
            val day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val prefs = Prefs(ctx)
            val source = testSource
            val events = when {
                source != null -> source(day)
                CalendarSource.hasPermission(ctx) -> CalendarSource.eventsOf(ctx, day, prefs.calendars)
                else -> emptyList()
            }
            val placed = DayLogic.place(events, day, zone)
            val minutes = DayLogic.wallMinutes(now, zone)

            val view = ClockView(ctx).apply {
                compact = true
                noonTop = prefs.noonTop
                this.placed = placed
                nowMinutes = minutes.toFloat()
                centerTitle = DayLogic.shortDay(day)
                centerSubtitle = when {
                    source == null && !CalendarSource.hasPermission(ctx) -> "Ouvrez Cadran pour autoriser l'agenda"
                    else -> DayLogic.nowSummary(placed, minutes)
                }
            }
            val spec = View.MeasureSpec.makeMeasureSpec(sizePx, View.MeasureSpec.EXACTLY)
            view.measure(spec, spec)
            view.layout(0, 0, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            return bmp
        }

        /** Prochain rafraîchissement, sans réveiller le téléphone s'il est en veille. */
        private fun scheduleNext(ctx: Context) {
            val am = ctx.getSystemService(AlarmManager::class.java) ?: return
            val now = System.currentTimeMillis()
            val at = now - now % REFRESH_MS + REFRESH_MS + 1_000L
            am.set(AlarmManager.RTC, at, refreshIntent(ctx))
        }

        private fun refreshIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
            ctx, 1, Intent(ctx, DayWidget::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_LOCALE_CHANGED,
            -> updateAll(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) update(context, appWidgetManager, id)
        scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle) {
        update(context, mgr, id)
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(context))
    }
}
