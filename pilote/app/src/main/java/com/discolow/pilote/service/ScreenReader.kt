package com.discolow.pilote.service

import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.discolow.pilote.agent.ScreenState
import com.discolow.pilote.agent.UiElement
import com.discolow.pilote.agent.WindowPicker

/** Résultat d'une lecture : l'état décrit pour l'IA, et les nœuds Android pour agir dessus. */
class Snapshot(val state: ScreenState, val nodes: Map<Int, AccessibilityNodeInfo>)

/** Transforme l'arbre d'accessibilité de l'appli au premier plan en liste d'éléments numérotés. */
class ScreenReader(private val service: AccessibilityService) {

    fun read(): Snapshot {
        val metrics = service.resources.displayMetrics
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        val windows = runCatching { service.windows }.getOrDefault(emptyList())
        // Fenêtres à lire : l'appli au premier plan, plus les fenêtres système (boîtes de dialogue, volet des
        // notifications). Jamais celles de Pilote ni le clavier.
        val own = service.packageName
        val summary = windows.map { win ->
            val type = when (win.type) {
                AccessibilityWindowInfo.TYPE_APPLICATION -> WindowPicker.Type.APP
                AccessibilityWindowInfo.TYPE_SYSTEM -> WindowPicker.Type.SYSTEM
                AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY -> WindowPicker.Type.OVERLAY
                AccessibilityWindowInfo.TYPE_INPUT_METHOD -> WindowPicker.Type.KEYBOARD
                else -> WindowPicker.Type.OTHER
            }
            WindowPicker.Win(type, win.root?.packageName?.toString() ?: "", win.isActive, win.isFocused)
        }
        val choice = WindowPicker.pick(summary, own)
        val keyboard = choice.keyboardOpen
        val roots = choice.indices.mapNotNull { windows[it].root }.ifEmpty {
            // Liste des fenêtres indisponible : repli sur la fenêtre active, si ce n'est pas Pilote.
            listOfNotNull(service.rootInActiveWindow?.takeIf { it.packageName != own })
        }
        val pkg = roots.firstOrNull()?.packageName?.toString() ?: ""
        val elements = ArrayList<UiElement>()
        val nodes = HashMap<Int, AccessibilityNodeInfo>()
        var truncated = false
        val screen = Rect(0, 0, w, h)
        fun visit(n: AccessibilityNodeInfo, depth: Int) {
            if (depth > 60) return
            if (!n.isVisibleToUser) return
            val r = Rect(); n.getBoundsInScreen(r)
            if (!r.intersect(screen) || r.width() < 2 || r.height() < 2) return
            val el = toElement(n, r, elements.size + 1)
            if (el != null) {
                if (elements.size >= MAX_ELEMENTS) { truncated = true; return }
                elements.add(el); nodes[el.id] = n
                // Le texte des enfants est déjà dans l'étiquette d'un bouton : inutile de les lister aussi.
                if (el.clickable && !el.scrollable && el.kind != UiElement.Kind.LIST) return
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { visit(it, depth + 1) }
        }
        roots.forEach { visit(it, 0) }
        return Snapshot(ScreenState(appLabel(pkg), pkg, w, h, elements, keyboard, truncated), nodes)
    }

    private fun toElement(n: AccessibilityNodeInfo, r: Rect, id: Int): UiElement? {
        val cls = n.className?.toString() ?: ""
        val clickable = n.isClickable || n.isLongClickable
        val editable = n.isEditable
        val scrollable = n.isScrollable
        val checkable = n.isCheckable
        var label = ownText(n)
        if (label.isBlank() && (clickable || checkable)) label = childText(n, 0)
        val hint = n.hintText?.toString()?.takeIf { it.isNotBlank() }
        val interesting = clickable || editable || scrollable || checkable || label.isNotBlank()
        if (!interesting) return null
        val kind = when {
            editable -> UiElement.Kind.FIELD
            cls.endsWith("Switch") || cls.endsWith("ToggleButton") -> UiElement.Kind.SWITCH
            cls.endsWith("CheckBox") || cls.endsWith("RadioButton") -> UiElement.Kind.CHECKBOX
            scrollable && (cls.contains("List") || cls.contains("Recycler") || cls.contains("ScrollView") || cls.contains("Pager")) -> UiElement.Kind.LIST
            cls.contains("Tab") -> UiElement.Kind.TAB
            clickable && cls.endsWith("ImageView") -> UiElement.Kind.BUTTON
            clickable -> UiElement.Kind.BUTTON
            cls.endsWith("ImageView") -> UiElement.Kind.IMAGE
            scrollable -> UiElement.Kind.LIST
            else -> UiElement.Kind.TEXT
        }
        if (kind == UiElement.Kind.IMAGE && label.isBlank()) return null
        val shownLabel = if (editable && n.isPassword) "••••" else label
        return UiElement(
            id = id, label = shownLabel, kind = kind,
            left = r.left, top = r.top, right = r.right, bottom = r.bottom,
            clickable = clickable, editable = editable, scrollable = scrollable,
            checked = if (checkable) n.isChecked else null, selected = n.isSelected,
            focused = n.isFocused, enabled = n.isEnabled, hint = hint,
        )
    }

    private fun ownText(n: AccessibilityNodeInfo): String {
        val t = n.text?.toString()?.trim().orEmpty()
        val d = n.contentDescription?.toString()?.trim().orEmpty()
        val s = n.stateDescription?.toString()?.trim().orEmpty()
        return listOf(t, d.takeIf { it != t }.orEmpty(), s).filter { it.isNotEmpty() }.joinToString(" — ")
    }

    private fun childText(n: AccessibilityNodeInfo, depth: Int): String {
        if (depth > 4) return ""
        val parts = ArrayList<String>()
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            if (!c.isVisibleToUser) continue
            val own = ownText(c)
            if (own.isNotBlank()) parts.add(own) else childText(c, depth + 1).takeIf { it.isNotBlank() }?.let { parts.add(it) }
            if (parts.joinToString(" ").length > 120) break
        }
        return parts.joinToString(" · ")
    }

    private val labels = HashMap<String, String>()
    private fun appLabel(pkg: String): String = labels.getOrPut(pkg) {
        if (pkg.isBlank()) "" else runCatching {
            val pm = service.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))).toString()
        }.getOrDefault(pkg)
    }

    companion object { const val MAX_ELEMENTS = 120 }
}
