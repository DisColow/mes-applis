package com.discolow.pilote.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import com.discolow.pilote.agent.Action
import com.discolow.pilote.agent.AppMatcher
import com.discolow.pilote.agent.Safety
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** Fait réellement les actions sur le téléphone. Renvoie un compte rendu court pour l'historique de l'IA. */
class Executor(private val service: AccessibilityService) {

    class Result(val ok: Boolean, val note: String = "")

    /** Appelé juste avant un geste à la position (x, y), pour l'animation à l'écran. */
    var onGesture: (x: Int, y: Int) -> Unit = { _, _ -> }

    suspend fun run(action: Action, snap: Snapshot): Result = withContext(Dispatchers.Main) {
        val state = snap.state
        fun node(id: Int?) = id?.let { snap.nodes[it] }
        fun point(id: Int?, x: Int?, y: Int?): Pair<Int, Int>? =
            id?.let { state.element(it) }?.let { it.centerX to it.centerY } ?: if (x != null && y != null) x to y else null

        when (action) {
            is Action.Tap -> {
                if (action.target != null && state.element(action.target) == null) return@withContext Result(false, "l'élément ${action.target} n'existe pas")
                val p = point(action.target, action.x, action.y) ?: return@withContext Result(false, "rien à toucher")
                onGesture(p.first, p.second)
                val n = node(action.target)
                // Un vrai clic d'accessibilité est plus sûr qu'un toucher simulé, quand l'élément le permet.
                if (n != null && clickNode(n, AccessibilityNodeInfo.ACTION_CLICK)) Result(true)
                else Result(tap(p.first, p.second, 60))
            }
            is Action.LongPress -> {
                val p = point(action.target, action.x, action.y) ?: return@withContext Result(false, "rien à toucher")
                onGesture(p.first, p.second)
                val n = node(action.target)
                if (n != null && clickNode(n, AccessibilityNodeInfo.ACTION_LONG_CLICK)) Result(true)
                else Result(tap(p.first, p.second, 800))
            }
            is Action.Type -> type(action, snap)
            is Action.Scroll -> {
                val el = action.target?.let { state.element(it) }
                val l = el?.left ?: 0; val t = el?.top ?: 0
                val r = el?.right ?: state.width; val b = el?.bottom ?: state.height
                val cx = (l + r) / 2; val cy = (t + b) / 2
                val dx = (r - l) * 0.3f; val dy = (b - t) * 0.3f
                val (x1, y1, x2, y2) = when (action.direction) {
                    Action.Direction.DOWN -> listOf(cx.toFloat(), cy + dy, cx.toFloat(), cy - dy)
                    Action.Direction.UP -> listOf(cx.toFloat(), cy - dy, cx.toFloat(), cy + dy)
                    Action.Direction.RIGHT -> listOf(cx + dx, cy.toFloat(), cx - dx, cy.toFloat())
                    Action.Direction.LEFT -> listOf(cx - dx, cy.toFloat(), cx + dx, cy.toFloat())
                }
                onGesture(x1.toInt(), y1.toInt())
                Result(swipe(x1, y1, x2, y2, 350))
            }
            is Action.Swipe -> { onGesture(action.x1, action.y1); Result(swipe(action.x1.toFloat(), action.y1.toFloat(), action.x2.toFloat(), action.y2.toFloat(), 400)) }
            is Action.Back -> Result(service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
            is Action.Home -> Result(service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME))
            is Action.Recents -> Result(service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS))
            is Action.Notifications -> Result(service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS))
            is Action.OpenApp -> openApp(action.name, state.packageName)
            is Action.Wait -> { delay(action.seconds * 1000L); Result(true) }
            is Action.Ask, is Action.Done -> Result(true)
        }
    }

    private fun clickNode(start: AccessibilityNodeInfo, action: Int): Boolean {
        var n: AccessibilityNodeInfo? = start
        var depth = 0
        while (n != null && depth < 5) {
            val can = if (action == AccessibilityNodeInfo.ACTION_CLICK) n.isClickable else n.isLongClickable
            if (can && n.isEnabled) return n.performAction(action)
            n = n.parent; depth++
        }
        return false
    }

    private suspend fun type(action: Action.Type, snap: Snapshot): Result {
        var field = action.target?.let { snap.nodes[it] }
        if (field != null && !field.isEditable) {
            // L'IA a désigné un bouton « Rechercher » ou un conteneur : on le touche, puis on cherche le champ actif.
            clickNode(field, AccessibilityNodeInfo.ACTION_CLICK); delay(500)
            field = null
        }
        if (field == null) field = focusedField()
        if (field == null) return Result(false, "aucun champ de saisie trouvé : toucher d'abord le champ")
        if (!field.isFocused) { field.performAction(AccessibilityNodeInfo.ACTION_FOCUS); field.performAction(AccessibilityNodeInfo.ACTION_CLICK); delay(250) }
        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, action.text) }
        val ok = field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (!ok) return Result(false, "le champ refuse le texte")
        if (action.enter) {
            delay(200)
            val f = focusedField() ?: field
            if (!f.performAction(AccessibilityAction.ACTION_IME_ENTER.id)) return Result(true, "texte écrit, mais la touche Entrée n'a pas marché")
        }
        return Result(true)
    }

    private fun focusedField(): AccessibilityNodeInfo? =
        service.rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable }
            ?: service.rootInActiveWindow?.let { findEditable(it, 0) }

    private fun findEditable(n: AccessibilityNodeInfo, depth: Int): AccessibilityNodeInfo? {
        if (n.isEditable && n.isVisibleToUser) return n
        if (depth > 40) return null
        for (i in 0 until n.childCount) n.getChild(i)?.let { c -> findEditable(c, depth + 1)?.let { return it } }
        return null
    }

    private fun installedApps(): List<AppMatcher.App> {
        val pm = service.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).map {
            AppMatcher.App(it.loadLabel(pm).toString(), it.activityInfo.packageName)
        }.distinctBy { it.packageName }
    }

    /** [foreground] : appli au premier plan avant l'action. */
    private fun openApp(name: String, foreground: String): Result {
        val apps = installedApps()
        val app = AppMatcher.ranked(name, apps).firstOrNull()
            ?: return Result(false, "aucune appli « $name » installée")
        // Déjà au premier plan : rien à faire, et surtout ce n'est pas un échec si l'écran ne change pas.
        if (app.packageName == foreground) return Result(true, "${app.label} était déjà ouverte, sur l'écran affiché")
        val launch = service.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: return Result(false, "impossible d'ouvrir ${app.label}")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            service.startActivity(launch)
            Result(true, "${app.label} ouverte ; elle a pu reprendre là où elle était restée, pas forcément sur son accueil")
        } catch (e: Exception) {
            Result(false, "impossible d'ouvrir ${app.label} : ${e.message}")
        }
    }

    private suspend fun tap(x: Int, y: Int, durationMs: Long): Boolean {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        return gesture(GestureDescription.StrokeDescription(path, 0, durationMs))
    }

    private suspend fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long): Boolean {
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        return gesture(GestureDescription.StrokeDescription(path, 0, durationMs))
    }

    private suspend fun gesture(stroke: GestureDescription.StrokeDescription): Boolean = suspendCancellableCoroutine { cont ->
        val ok = service.dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) { if (cont.isActive) cont.resume(true) }
            override fun onCancelled(g: GestureDescription?) { if (cont.isActive) cont.resume(false) }
        }, null)
        if (!ok && cont.isActive) cont.resume(false)
    }
}
