package com.discolow.bouclier.ui

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.discolow.bouclier.Reminder
import com.discolow.bouclier.data.Memory
import com.discolow.bouclier.data.QuizBank
import com.discolow.bouclier.data.Store
import com.discolow.bouclier.data.agree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class MemoryUiTest {
    private fun texts(v: View?): List<TextView> = when (v) {
        is TextView -> listOf(v)
        is ViewGroup -> (0 until v.childCount).flatMap { texts(v.getChildAt(it)) }
        else -> emptyList()
    }

    private fun click(a: MainActivity, text: String) {
        val t = agree(text, a.store.gender)
        val v = texts(a.shownView).firstOrNull { it.text.toString() == t }
        assertNotNull("Introuvable : $text", v)
        // Le clic peut être sur la vue ou sur la carte qui la contient.
        var target: View? = v
        while (target != null && !target.hasOnClickListeners()) target = target.parent as? View
        target!!.performClick()
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun uneSeanceDeRevision() {
        val s = Store(RuntimeEnvironment.getApplication()).apply { accepted = true; cards = emptyMap() }
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().visible().get()
        a.go(MemoryScreen())
        a.go(StepScreen("moquerie"))
        click(a, "Commencer l'étape")
        val review = a.top as ReviewScreen
        val q = QuizBank.byId(Memory.fresh(Memory.step("moquerie")!!, emptySet(), Memory.FIRST_TEST).first())!!
        // D'abord chercher sa réponse, puis voir les choix.
        click(a, "J'ai ma réponse : voir les choix")
        click(a, q.options[q.correct])
        assertEquals(1, s.cards.getValue(q.id).box)
        assertEquals(Reminder.today() + 1, s.cards.getValue(q.id).due)
        assertTrue(review === a.top)
        // Tout ce qui est construit pour l'étape et le parcours s'affiche sans erreur.
        for (st in Memory.steps) { a.go(StepScreen(st.id)); a.back() }
        a.back(); a.back()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(a.top is MemoryScreen)
        assertTrue(texts(a.shownView).any { it.text.contains("Où j'en suis") })
    }

    @Test
    fun garderUnPlan() {
        val s = Store(RuntimeEnvironment.getApplication()).apply { accepted = true; cards = emptyMap() }
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().visible().get()
        a.go(StepScreen("limite"))
        click(a, "Je le garde")
        val plan = Memory.step("limite")!!.plans.first()
        assertTrue(plan.id in s.cards)
        // Le plan est à revoir dès aujourd'hui.
        assertTrue(plan.id in dailyCards(a))
        a.go(ReviewScreen(listOf(plan.id), "Test"))
        click(a, "Voir mon plan")
        click(a, "À peu près")
        assertEquals(Reminder.today() + 1, s.cards.getValue(plan.id).due)
    }
}
