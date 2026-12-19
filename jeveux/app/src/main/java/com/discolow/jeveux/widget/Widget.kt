package com.discolow.jeveux.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.discolow.jeveux.data.DayStatus
import com.discolow.jeveux.notif.Notifs
import com.discolow.jeveux.repo
import com.discolow.jeveux.ui.MainActivity

/** Widget d'écran d'accueil : le défi du jour et un bouton « Il faut… ». */
class JeVeuxWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.repo
        val s = repo.currentSettings()
        val d = if (s.onboarded) repo.ensureDay() else null
        val c = d?.let { repo.content.challenge(it.challengeId) }
        val title = when (d?.status) {
            DayStatus.FAIT -> "Défi du jour · fait ✔"
            DayStatus.PAS_AUJOURDHUI -> "Défi du jour · pas aujourd'hui"
            else -> "Défi du jour"
        }
        val text = c?.text(s.tone) ?: "Ouvre l'appli pour commencer."
        provideContent { WidgetContent(context, title, text) }
    }

    companion object {
        /** Rafraîchit les widgets posés (après un changement du défi du jour). */
        suspend fun refresh(context: Context) = runCatching { JeVeuxWidget().updateAll(context) }
    }
}

@androidx.compose.runtime.Composable
internal fun WidgetContent(context: Context, title: String, text: String) {
        fun open(route: String) = actionStartActivity(
            Intent(context, MainActivity::class.java)
                .putExtra(Notifs.EXTRA_ROUTE, route)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
        Column(
            GlanceModifier.fillMaxSize().background(ColorProvider(Color(0xFFFFFAF3))).cornerRadius(24.dp).padding(14.dp),
        ) {
            Text(title, style = TextStyle(color = ColorProvider(Color(0xFFFF6B5B)), fontWeight = FontWeight.Bold, fontSize = 13.sp))
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text, GlanceModifier.defaultWeight().fillMaxWidth().clickable(open("home")),
                style = TextStyle(color = ColorProvider(Color(0xFF2B2233)), fontWeight = FontWeight.Medium, fontSize = 15.sp), maxLines = 4,
            )
            Spacer(GlanceModifier.height(8.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    GlanceModifier.background(ColorProvider(Color(0xFF8E7CF0))).cornerRadius(18.dp).padding(horizontal = 14.dp, vertical = 8.dp)
                        .clickable(open("capture")),
                ) {
                    Text("Il faut…", style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 14.sp))
                }
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    GlanceModifier.background(ColorProvider(Color(0xFFFFE1DC))).cornerRadius(18.dp).padding(horizontal = 14.dp, vertical = 8.dp)
                        .clickable(open("home")),
                ) {
                    Text("Ouvrir", style = TextStyle(color = ColorProvider(Color(0xFFD9473A)), fontWeight = FontWeight.Bold, fontSize = 14.sp))
                }
            }
        }
}

class JeVeuxWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = JeVeuxWidget()
}
