package fr.mesapplis.croix

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

/**
 * Le widget « Impulsion du jour » : l'impulsion du jour, vue à chaque déverrouillage.
 * Le toucher ouvre directement la Pause.
 */
class CroixWidget : AppWidgetProvider() {
    companion object {
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = runCatching { mgr.getAppWidgetIds(ComponentName(ctx, CroixWidget::class.java)) }.getOrNull() ?: return
            if (ids.isEmpty()) return
            val views = build(ctx)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        fun build(ctx: Context): RemoteViews {
            val store = Store(ctx)
            val zone = ZoneId.systemDefault()
            val today = java.time.Instant.ofEpochMilli(Reminders.now()).atZone(zone).toLocalDate()
            val c = Content.croixOfDay(store.croix, today.toEpochDay())
            val wk = Stats.week(store.entries, today, zone)
            val v = RemoteViews(ctx.packageName, R.layout.widget_croix)
            val size = (56 * ctx.resources.displayMetrics.density).toInt()
            v.setImageViewBitmap(R.id.w_cross, InkCross.bitmap(size, Ui.INK, 0xFFE6ECFD.toInt()))
            v.setTextViewText(R.id.w_avoid, c?.avoid ?: "Choisis tes impulsions")
            v.setTextViewText(R.id.w_instead, c?.let { "À la place, ${Content.lowerFirst(it.instead)}" } ?: "Touche ici pour ouvrir Impulsions.")
            v.setTextViewText(R.id.w_stats, "Cette semaine : ${wk.held} ✓  ·  ${wk.slips} ✕")
            val pause = PendingIntent.getActivity(ctx, 50,
                Intent(ctx, PauseActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val main = PendingIntent.getActivity(ctx, 51,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.w_root, main)
            v.setOnClickPendingIntent(R.id.w_pause, pause)
            v.setOnClickPendingIntent(R.id.w_cross, pause)
            return v
        }
    }

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val views = build(ctx)
        ids.forEach { mgr.updateAppWidget(it, views) }
    }
}
