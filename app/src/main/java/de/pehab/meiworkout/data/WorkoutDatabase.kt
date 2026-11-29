package de.pehab.meiworkout.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

class EquipmentConverters {
    @TypeConverter fun fromLocation(value: TrainingLocation): String = value.name
    @TypeConverter fun toLocation(value: String): TrainingLocation = TrainingLocation.valueOf(value)
    @TypeConverter fun fromType(value: EquipmentType): String = value.name
    @TypeConverter fun toType(value: String): EquipmentType = EquipmentType.valueOf(value)
}

@Dao
interface EquipmentDao {
    @Query("SELECT * FROM equipment ORDER BY name")
    fun observeAll(): Flow<List<Equipment>>

    @Query("SELECT COUNT(*) FROM equipment")
    suspend fun count(): Int

    @Insert suspend fun insert(item: Equipment): Long

    @Insert suspend fun insertAll(items: List<Equipment>)

    @Update suspend fun update(item: Equipment)

    @Delete suspend fun delete(item: Equipment)
}

@Entity(tableName="sessions")
data class TrainingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAtEpochMs: Long,
    val durationMinutes: Int,
    val focus: String,
    val targetArea: String,
    val location: TrainingLocation,
    val finishedAtEpochMs: Long? = null
)

@Entity(tableName="exercise_results")
data class ExerciseResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseKey: String,
    val setNumber: Int,
    val repetitions: Int?,
    val durationSeconds: Int?,
    val weightKg: Double?,
    val exertion: Int?
)

data class CompletedSet(
    val exerciseKey:String, val repetitions:Int?, val durationSeconds:Int?,
    val weightKg:Double?, val exertion:Int?, val finishedAtEpochMs:Long, val focus:String
)

@Dao interface SessionDao {
    @Query("SELECT r.exerciseKey, r.repetitions, r.durationSeconds, r.weightKg, r.exertion, s.finishedAtEpochMs, s.focus FROM exercise_results r JOIN sessions s ON s.id=r.sessionId WHERE s.finishedAtEpochMs IS NOT NULL AND s.finishedAtEpochMs >= :since")
    suspend fun completedSetsSince(since:Long):List<CompletedSet>

    @Insert suspend fun insert(session: TrainingSession): Long
    @Insert suspend fun insertResult(result: ExerciseResult)
    @Transaction suspend fun saveCompleted(session: TrainingSession, results: List<ExerciseResult>) {
        val id = insert(session)
        results.forEach { insertResult(it.copy(sessionId=id)) }
    }
    @Query("SELECT * FROM sessions ORDER BY createdAtEpochMs DESC")
    fun observeSessions(): Flow<List<TrainingSession>>
}

@Database(entities=[Equipment::class,TrainingSession::class,ExerciseResult::class],version=1,exportSchema=false)
@TypeConverters(EquipmentConverters::class)
abstract class WorkoutDatabase : RoomDatabase() {
    abstract fun equipment(): EquipmentDao
    abstract fun sessions(): SessionDao
    companion object {
        @Volatile private var instance: WorkoutDatabase? = null
        fun get(context: Context): WorkoutDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext,WorkoutDatabase::class.java,"meiworkout.db")
                .build().also { instance = it }
        }
    }
}
