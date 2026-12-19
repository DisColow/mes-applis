package com.discolow.jeveux.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Test

class BackupTest {
    private val data = BackupData(
        settings = Settings(onboarded = true, tone = Tone.COACH, programStart = 20_000),
        ilFauts = listOf(IlFaut(id = 1, text = "Il faut finir son assiette", source = "FAMILLE", rewrite = "Je mange à ma faim.", dismantledAt = 5)),
        days = listOf(DayRecord(day = 20_001, challengeId = "pf01", status = DayStatus.FAIT, fearBefore = 7, fearAfter = 3)),
        firsts = listOf(FirstTime(id = 1, text = "Le musée du coin", kind = "lieu", day = 20_001)),
        wishes = listOf(Wish(id = 1, title = "Partir seul·e en voyage")),
        steps = listOf(Step(id = 1, wishId = 1, position = 0, text = "Un week-end à 1 h de chez moi")),
        rights = listOf(CustomRight(id = 1, text = "J'ai le droit de dire non.")),
    )

    @Test fun roundTrip() {
        val bytes = Backup.encrypt(data, "secret123".toCharArray())
        assertEquals(data, Backup.decrypt(bytes, "secret123".toCharArray()))
    }

    @Test fun nothingReadableInFile() {
        val bytes = Backup.encrypt(data, "secret123".toCharArray())
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("assiette"))
    }

    @Test fun wrongPassword() {
        val bytes = Backup.encrypt(data, "secret123".toCharArray())
        assertThrows(WrongPassword::class.java) { Backup.decrypt(bytes, "secret124".toCharArray()) }
    }

    @Test fun notABackup() {
        assertThrows(NotABackup::class.java) { Backup.decrypt("bonjour, je suis un fichier texte".toByteArray(), "x".toCharArray()) }
    }
}
