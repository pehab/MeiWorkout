package de.pehab.meiworkout.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

    @Query("SELECT * FROM equipment") suspend fun snapshot():List<Equipment>
    @Query("DELETE FROM equipment") suspend fun clear()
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
    @Query("SELECT * FROM sessions") suspend fun snapshot():List<TrainingSession>
    @Query("SELECT * FROM exercise_results") suspend fun resultSnapshot():List<ExerciseResult>
    @Query("DELETE FROM exercise_results") suspend fun clearResults()
    @Query("DELETE FROM sessions") suspend fun clearSessions()
    @Query("SELECT r.exerciseKey, r.repetitions, r.durationSeconds, r.weightKg, r.exertion, s.finishedAtEpochMs, s.focus FROM exercise_results r JOIN sessions s ON s.id=r.sessionId WHERE s.finishedAtEpochMs IS NOT NULL AND s.finishedAtEpochMs >= :since")
    suspend fun completedSetsSince(since:Long):List<CompletedSet>

    @Query("SELECT r.exerciseKey, r.repetitions, r.durationSeconds, r.weightKg, r.exertion, s.finishedAtEpochMs, s.focus FROM exercise_results r JOIN sessions s ON s.id=r.sessionId WHERE s.finishedAtEpochMs IS NOT NULL ORDER BY s.finishedAtEpochMs DESC")
    fun observeCompletedSets():Flow<List<CompletedSet>>
    @Insert suspend fun insert(session: TrainingSession): Long
    @Insert suspend fun insertResult(result: ExerciseResult)
    @Query("SELECT id FROM sessions WHERE createdAtEpochMs=:started LIMIT 1")
    suspend fun findStarted(started:Long):Long?
    @Transaction suspend fun saveCompleted(session: TrainingSession, results: List<ExerciseResult>) {
        if(findStarted(session.createdAtEpochMs)!=null)return
        val id = insert(session)
        results.forEach { insertResult(it.copy(sessionId=id)) }
    }
    @Query("SELECT * FROM sessions ORDER BY createdAtEpochMs DESC")
    fun observeSessions(): Flow<List<TrainingSession>>
}

@Entity(tableName="performance_tests")
data class PerformanceResult(@PrimaryKey(autoGenerate=true) val id:Long=0,val testKey:String,val measuredAt:Long,val value:Double)

@Dao interface PerformanceDao {
    @Query("SELECT * FROM performance_tests") suspend fun snapshot():List<PerformanceResult>
    @Query("DELETE FROM performance_tests") suspend fun clear()
    @Query("SELECT * FROM performance_tests ORDER BY measuredAt DESC, id DESC")
    fun observeAll():Flow<List<PerformanceResult>>
    @Insert suspend fun insert(result:PerformanceResult)
}

@Database(entities=[Equipment::class,TrainingSession::class,ExerciseResult::class,PerformanceResult::class],version=3,exportSchema=false)
@TypeConverters(EquipmentConverters::class)
abstract class WorkoutDatabase : RoomDatabase() {
    abstract fun equipment(): EquipmentDao
    abstract fun sessions(): SessionDao
    abstract fun performance(): PerformanceDao
    companion object {
        private fun insertEquipment(db:SupportSQLiteDatabase,item:Equipment){
            db.execSQL("INSERT INTO equipment (name,type,location,quantity,weightKg,resistanceLbs) VALUES (?,?,?,?,?,?)",
                arrayOf<Any?>(item.name,item.type.name,item.location.name,item.quantity,item.weightKg,item.resistanceLbs))
        }
        val MIGRATION_1_2 = object:Migration(1,2){
            override fun migrate(db:SupportSQLiteDatabase){
                // Preserve a manually added kettlebell, including its chosen location.
                db.query("SELECT 1 FROM equipment WHERE LOWER(REPLACE(name,' ','')) IN ('kettlebell20kg','20kgkettlebell') LIMIT 1").use { cursor ->
                    if(!cursor.moveToFirst()) insertEquipment(db,StarterEquipment.kettlebell())
                }
            }
        }
        val MIGRATION_2_3=object:Migration(2,3){
            override fun migrate(db:SupportSQLiteDatabase){
                db.execSQL("CREATE TABLE IF NOT EXISTS performance_tests (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, testKey TEXT NOT NULL, measuredAt INTEGER NOT NULL, value REAL NOT NULL)")
            }
        }
        @Volatile private var instance: WorkoutDatabase? = null
        fun get(context: Context): WorkoutDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext,WorkoutDatabase::class.java,"meiworkout.db")
                .addMigrations(MIGRATION_1_2,MIGRATION_2_3)
                .addCallback(object:RoomDatabase.Callback(){
                    override fun onCreate(db:SupportSQLiteDatabase){
                        super.onCreate(db)
                        StarterEquipment.create().forEach{insertEquipment(db,it)}
                    }
                })
                .build().also { instance = it }
        }
    }
}
