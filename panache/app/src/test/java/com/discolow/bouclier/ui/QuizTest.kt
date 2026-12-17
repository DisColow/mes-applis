package com.discolow.bouclier.ui

import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import com.discolow.bouclier.data.Escalation
import com.discolow.bouclier.data.QuizBank
import com.discolow.bouclier.data.QuizTheme
import com.discolow.bouclier.data.Store
import com.discolow.bouclier.data.agree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import android.os.Looper
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class QuizTest {
    @Test
    fun questionsBienFormees() {
        val all = QuizBank.all
        assertEquals(all.size, all.map { it.id }.toSet().size)
        for (q in all) {
            assertTrue(q.id, q.options.size >= 2 && q.correct in q.options.indices)
            assertEquals(q.id, q.options.size, q.options.toSet().size)
            assertTrue(q.id, q.text.isNotBlank() && q.explanation.isNotBlank() && q.context.isNotBlank())
            q.feedbacks?.let { assertEquals(q.id, q.options.size, it.size) }
            for (t in listOf(q.text, q.explanation, q.context) + q.options) assertFalse(t, agree(t, 1).contains('{') || agree(t, 1).contains('}'))
        }
    }

    @Test
    fun beaucoupDeSituations() {
        assertTrue(QuizBank.written.size >= 70)
        for (t in QuizTheme.entries) assertTrue(t.name, QuizBank.of(t).size >= 20)
        // Des lieux variés.
        val places = QuizBank.all.filter { !it.ordered }.map { it.context }.toSet()
        assertTrue(places.size >= 40)
    }

    @Test
    fun fichesLieesExistent() {
        for (q in QuizBank.all) q.ref?.let { ref ->
            val (kind, id) = ref.split("/", limit = 2)
            if (kind == "ESC") assertTrue(ref, Escalation.byId(id) != null)
            else assertTrue(ref, Kind.valueOf(kind).articles.any { it.id == id })
        }
    }

    @Test
    fun tirage() {
        for (t in QuizTheme.entries) {
            val s = QuizBank.draw(t, 10, emptySet(), Random(1))
            assertEquals(t.name, 10, s.size)
            assertEquals(t.name, 10, s.map { it.id }.toSet().size)
            assertTrue(t.name, s.count { it.ordered } <= 3)
        }
        // Les questions ratées reviennent.
        val missed = QuizBank.of(QuizTheme.LOI).take(3).map { it.id }.toSet()
        val s = QuizBank.draw(QuizTheme.LOI, 10, missed, Random(2))
        assertEquals(3, s.count { it.id in missed })
    }

    private fun scroll(v: View?): ScrollView? = when (v) {
        is ScrollView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { scroll(v.getChildAt(it)) }
        else -> null
    }

    @Test
    fun leScrollEstGardeAuRetour() {
        Store(RuntimeEnvironment.getApplication()).accepted = true
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().visible().get()
        a.go(ArticleListScreen(Kind.ATTITUDE))
        shadowOf(Looper.getMainLooper()).idle()
        val list = a.top
        scroll(a.window.decorView)!!.scrollTo(0, 400)
        val y = scroll(a.window.decorView)!!.scrollY
        assertTrue(y > 0)
        a.go(ArticleScreen(Kind.ATTITUDE, "groupe"))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, scroll(a.window.decorView)!!.scrollY)
        assertEquals(y, list.scrollY)
        a.back()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(y, scroll(a.window.decorView)!!.scrollY)
    }
}
