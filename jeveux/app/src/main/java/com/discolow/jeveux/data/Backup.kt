package com.discolow.jeveux.data

import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Tout ce que contient l'appli, pour la sauvegarde (sans le code de secours). */
@Serializable
data class BackupData(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val settings: Settings,
    val ilFauts: List<IlFaut>,
    val days: List<DayRecord>,
    val firsts: List<FirstTime>,
    val wishes: List<Wish>,
    val steps: List<Step>,
    val rights: List<CustomRight>,
)

class WrongPassword : Exception("Mot de passe incorrect, ou fichier abîmé.")
class NotABackup : Exception("Ce fichier n'est pas une sauvegarde de Je veux.")

/**
 * Sauvegarde chiffrée : JSON chiffré en AES-256-GCM avec une clé tirée du mot de passe
 * (PBKDF2-HMAC-SHA256, sel aléatoire). Format : « JVX1 » + sel (16) + IV (12) + données.
 */
object Backup {
    private val MAGIC = "JVX1".toByteArray()
    private const val ITER = 150_000
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    const val MIN_PASSWORD = 6

    fun encrypt(data: BackupData, password: CharArray): ByteArray {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also(rnd::nextBytes)
        val iv = ByteArray(12).also(rnd::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        c.updateAAD(MAGIC)
        val body = c.doFinal(json.encodeToString(BackupData.serializer(), data).toByteArray())
        return MAGIC + salt + iv + body
    }

    fun decrypt(bytes: ByteArray, password: CharArray): BackupData {
        if (bytes.size < 4 + 16 + 12 + 16 || !bytes.copyOfRange(0, 4).contentEquals(MAGIC)) throw NotABackup()
        val salt = bytes.copyOfRange(4, 20)
        val iv = bytes.copyOfRange(20, 32)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        c.updateAAD(MAGIC)
        val plain = try { c.doFinal(bytes, 32, bytes.size - 32) } catch (e: AEADBadTagException) { throw WrongPassword() }
        return json.decodeFromString(BackupData.serializer(), plain.decodeToString())
    }

    private fun key(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITER, 256)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(raw, "AES")
    }

    suspend fun collect(db: AppDatabase, settings: Settings) = BackupData(
        settings = settings,
        ilFauts = db.ilFaut().list(),
        days = db.days().list(),
        firsts = db.firsts().list(),
        wishes = db.wishes().listWishes(),
        steps = db.wishes().listSteps(),
        rights = db.rights().list(),
    )

    /** Remplace tout le contenu de la base par celui de la sauvegarde. */
    suspend fun restore(db: AppDatabase, d: BackupData) = db.withTransaction {
        val b = db.backup()
        b.clearSteps(); b.clearWishes(); b.clearIlFaut(); b.clearDays(); b.clearFirsts(); b.clearRights()
        b.putIlFaut(d.ilFauts); b.putDays(d.days); b.putFirsts(d.firsts)
        b.putWishes(d.wishes); b.putSteps(d.steps); b.putRights(d.rights)
    }
}
