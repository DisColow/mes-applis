package com.discolow.jeveux.data

import android.content.Context
import android.os.Build
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

// ---------- Tables ----------

/** Un « il faut » capté, puis éventuellement démonté (3 questions et réécriture). */
@kotlinx.serialization.Serializable
@Entity(tableName = "il_faut")
data class IlFaut(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** Qui a dit ça ? Nom d'un [Source], null tant que pas démonté. */
    val source: String? = null,
    val consequence: String? = null,
    val want: String? = null,
    val rewrite: String? = null,
    val dismantledAt: Long? = null,
) {
    val dismantled get() = dismantledAt != null
}

enum class Source(val label: String) {
    MOI("Moi"),
    FAMILLE("Ma famille"),
    REGARD("Le regard des autres"),
    SOCIETE("La société"),
    INCONNU("Je ne sais pas"),
}

@kotlinx.serialization.Serializable
enum class DayStatus { PROPOSE, ACCEPTE, FAIT, PAS_AUJOURDHUI }

/** Le défi d'un jour donné, et ce qu'on en a fait. Une ligne par jour (jour « epoch »). */
@kotlinx.serialization.Serializable
@Entity(tableName = "jour")
data class DayRecord(
    @PrimaryKey val day: Long,
    val challengeId: String,
    val status: DayStatus = DayStatus.PROPOSE,
    /** Nombre de fois où l'on a demandé « Un autre ». Pas une pénalité, juste pour varier. */
    val swaps: Int = 0,
    /** Défi gardé pour le lendemain (« Pas aujourd'hui », puis « Demain »). */
    val postponed: Boolean = false,
    val fearBefore: Int? = null,
    val fearAfter: Int? = null,
    val feeling: String? = null,
    /** Le bilan d'une ligne du soir : « Qu'as-tu osé aujourd'hui ? ». */
    val note: String? = null,
    val doneAt: Long? = null,
)

/** Une première fois vécue (lieu, activité, plat, trajet ou autre). */
@kotlinx.serialization.Serializable
@Entity(tableName = "premiere_fois")
data class FirstTime(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val kind: String,
    val day: Long,
)

/** Une grande envie, posée en privé, découpée en marches. */
@kotlinx.serialization.Serializable
@Entity(tableName = "envie")
data class Wish(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@kotlinx.serialization.Serializable
@Entity(tableName = "marche")
data class Step(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wishId: Long,
    val position: Int,
    val text: String,
    val doneAt: Long? = null,
)

/** Une carte « J'ai le droit » écrite par l'utilisateur. */
@kotlinx.serialization.Serializable
@Entity(tableName = "droit")
data class CustomRight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
)

// ---------- Accès ----------

@Dao
interface IlFautDao {
    @Query("SELECT * FROM il_faut ORDER BY createdAt DESC") fun all(): Flow<List<IlFaut>>
    @Query("SELECT * FROM il_faut WHERE id = :id") suspend fun get(id: Long): IlFaut?
    @Insert suspend fun insert(i: IlFaut): Long
    @Update suspend fun update(i: IlFaut)
    @Query("DELETE FROM il_faut WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM il_faut") suspend fun list(): List<IlFaut>
}

@Dao
interface DayDao {
    @Query("SELECT * FROM jour WHERE day = :day") fun observe(day: Long): Flow<DayRecord?>
    @Query("SELECT * FROM jour WHERE day = :day") suspend fun get(day: Long): DayRecord?
    @Upsert suspend fun upsert(d: DayRecord)
    @Query("SELECT * FROM jour ORDER BY day DESC") fun all(): Flow<List<DayRecord>>
    @Query("SELECT * FROM jour ORDER BY day DESC") suspend fun list(): List<DayRecord>
}

@Dao
interface FirstTimeDao {
    @Query("SELECT * FROM premiere_fois ORDER BY day DESC, id DESC") fun all(): Flow<List<FirstTime>>
    @Insert suspend fun insert(f: FirstTime): Long
    @Query("DELETE FROM premiere_fois WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM premiere_fois") suspend fun list(): List<FirstTime>
}

@Dao
interface WishDao {
    @Query("SELECT * FROM envie ORDER BY createdAt DESC") fun wishes(): Flow<List<Wish>>
    @Query("SELECT * FROM marche ORDER BY wishId, position") fun steps(): Flow<List<Step>>
    @Insert suspend fun insert(w: Wish): Long
    @Update suspend fun update(w: Wish)
    @Query("DELETE FROM envie WHERE id = :id") suspend fun deleteWish(id: Long)
    @Query("DELETE FROM marche WHERE wishId = :id") suspend fun deleteSteps(id: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertStep(s: Step): Long
    @Update suspend fun updateSteps(s: List<Step>)
    @Query("DELETE FROM marche WHERE id = :id") suspend fun deleteStep(id: Long)
    @Query("SELECT * FROM envie") suspend fun listWishes(): List<Wish>
    @Query("SELECT * FROM marche") suspend fun listSteps(): List<Step>
}

/** Pour la sauvegarde : tout lire, tout remplacer. */
@Dao
interface BackupDao {
    @Query("DELETE FROM il_faut") suspend fun clearIlFaut()
    @Query("DELETE FROM jour") suspend fun clearDays()
    @Query("DELETE FROM premiere_fois") suspend fun clearFirsts()
    @Query("DELETE FROM envie") suspend fun clearWishes()
    @Query("DELETE FROM marche") suspend fun clearSteps()
    @Query("DELETE FROM droit") suspend fun clearRights()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putIlFaut(l: List<IlFaut>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putDays(l: List<DayRecord>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putFirsts(l: List<FirstTime>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putWishes(l: List<Wish>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSteps(l: List<Step>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putRights(l: List<CustomRight>)
}

@Dao
interface RightDao {
    @Query("SELECT * FROM droit ORDER BY id DESC") fun all(): Flow<List<CustomRight>>
    @Insert suspend fun insert(r: CustomRight): Long
    @Query("DELETE FROM droit WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM droit") suspend fun list(): List<CustomRight>
}

@Database(
    entities = [IlFaut::class, DayRecord::class, FirstTime::class, Wish::class, Step::class, CustomRight::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ilFaut(): IlFautDao
    abstract fun days(): DayDao
    abstract fun firsts(): FirstTimeDao
    abstract fun wishes(): WishDao
    abstract fun rights(): RightDao
    abstract fun backup(): BackupDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: build(context.applicationContext).also { instance = it }
        }

        /** Dans les tests sur PC (Robolectric), SQLCipher n'a pas sa bibliothèque native : base en clair, en mémoire. */
        private val underTest get() = Build.FINGERPRINT == "robolectric"

        private fun build(context: Context): AppDatabase {
            if (underTest) {
                return Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
            }
            System.loadLibrary("sqlcipher")
            val factory = SupportOpenHelperFactory(DbKey.passphrase(context))
            return Room.databaseBuilder(context, AppDatabase::class.java, "jeveux.db")
                .openHelperFactory(factory)
                .build()
        }
    }
}
