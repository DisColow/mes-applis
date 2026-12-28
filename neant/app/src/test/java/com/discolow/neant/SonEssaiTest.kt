package com.discolow.neant

import com.discolow.neant.son.SonEssai
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SonEssaiTest {
    @Test fun audibleSansSaturer() {
        val sons = SonEssai.echantillons()
        val max = sons.maxOf { abs(it.toInt()) }
        assertTrue("trop faible : $max", max > 8000)
        assertTrue("sature : $max", max < 32767)
        assertTrue("fin brutale", abs(sons.last().toInt()) < 400)
    }
}
