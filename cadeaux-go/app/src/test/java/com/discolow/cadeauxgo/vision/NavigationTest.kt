package com.discolow.cadeauxgo.vision

import com.discolow.cadeauxgo.bot.Role
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Repères de la navigation automatique carte → ton profil → onglet AMIS (vraies captures). */
class NavigationTest {
    private val threshold = 0.82

    private fun hits(screen: String, role: Role): List<Match> {
        val f = RealScreens.frame(screen)
        return RealScreens.builtins.filter { it.def.role == role }
            .flatMap { Matcher.findAll(f, it.pattern, threshold, it.def.colorTol) }
    }

    private fun seen(role: Role, vararg s: String) = s.forEach { assertTrue("$role sur $it", hits(it, role).isNotEmpty()) }
    private fun notSeen(role: Role, vararg s: String) = s.forEach { assertTrue("$role PAS sur $it", hits(it, role).isEmpty()) }

    private val others = arrayOf(
        "o_010", "shot_list", "shot_notch", "o_020", "o_042", "o_050", "s_008", "s_012", "s_019",
        "p3_couleur", "p3_gris", "t_005", "t_030", "t_073", "b_008", "b_025", "b_045",
    )

    @Test
    fun carte() {
        seen(Role.NAV_MAP, "o_001", "o_003")
        notSeen(Role.NAV_MAP, "o_004", "o_006", *others)
    }

    @Test
    fun tonProfil() {
        seen(Role.NAV_OWN_PROFILE, "o_004", "o_006", "o_007")
        // Ni la liste d'amis, ni le profil d'un ami (même fond, même « ACTIVITÉS TOTALES »).
        notSeen(Role.NAV_OWN_PROFILE, "o_001", *others)
        seen(Role.NAV_FRIENDS_TAB, "o_004", "o_006")
    }

    @Test
    fun tonProfilNestPasLaListe() {
        // Ton profil affiche aussi les onglets MOI / AMIS / SOCIAL : c'est le repère JOURNAL qui l'exclut.
        assertTrue(hits("o_004", Role.LIST).isNotEmpty())
        assertTrue(hits("o_004", Role.NAV_OWN_PROFILE).isNotEmpty())
        for (n in listOf("o_010", "shot_list", "shot_notch", "b_008")) assertTrue(hits(n, Role.NAV_OWN_PROFILE).isEmpty())
    }

    @Test
    fun clicSurLAvatar() {
        // Avatar en bas à gauche de la carte (vidéo de 590 px) : x 20-130, y 1130-1240.
        val f = RealScreens.frame("o_001")
        val b = RealScreens.builtins.first { it.def.role == Role.NAV_MAP }
        val m = Matcher.find(f, b.pattern, threshold, b.def.colorTol)
        assertNotNull(m)
        val s = f.srcW.toFloat() / b.def.screenW
        val x = m!!.x / f.factor + b.def.tapX!! * s
        val y = m.y / f.factor + b.def.tapY!! * s
        assertTrue("x=$x", x in 20f..130f)
        assertTrue("y=$y", y in 1130f..1240f)
    }
}
