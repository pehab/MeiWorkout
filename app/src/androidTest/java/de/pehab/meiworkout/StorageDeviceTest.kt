package de.pehab.meiworkout

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import de.pehab.meiworkout.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageDeviceTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun offlineArtworkDecodes() = runBlocking {
        for (key in ExerciseArtwork.imageKeys) {
            assertNotNull(key, ExerciseArtwork.bitmap(context, key))
        }
    }

    @Test fun checkpointAndBackupRoundTrip(){
        val plan=Generator.create(Focus.STRENGTH,Area.UPPER,15,TrainingLocation.INDOOR,Effort.MEDIUM,StarterEquipment.create())!!
        val s=ActiveWorkout(plan,1234L,index=1,remaining=12,elapsed=3)
        assertEquals(s,ActiveWorkoutCodec.decode(ActiveWorkoutCodec.encode(s)))
        val backup=BackupData(listOf(StarterEquipment.kettlebell().copy(id=1)),emptyList(),emptyList(),emptyList(),3,"")
        assertEquals(backup,BackupCodec.decode(BackupCodec.encode(backup)))
    }
    @Test fun roomCompletionIsIdempotent()=runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,WorkoutDatabase::class.java).build()
        try{
            val s=TrainingSession(createdAtEpochMs=1234,durationMinutes=15,focus=Focus.STRENGTH.label,targetArea=Area.UPPER.label,location=TrainingLocation.INDOOR,finishedAtEpochMs=2345)
            val row=ExerciseResult(sessionId=0,exerciseKey="pushup",setNumber=1,repetitions=8,durationSeconds=30,weightKg=null,exertion=5)
            db.sessions().saveCompleted(s,listOf(row));db.sessions().saveCompleted(s,listOf(row))
            assertEquals(1,db.sessions().snapshot().size)
            assertEquals(1,db.sessions().resultSnapshot().size)
        }finally{db.close()}
    }
    @Test fun migrateVersionOneToThree(){
        val name="migration-test.db";context.deleteDatabase(name)
        val helper=FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object:SupportSQLiteOpenHelper.Callback(1){
            override fun onCreate(db:androidx.sqlite.db.SupportSQLiteDatabase){
                db.execSQL("CREATE TABLE equipment (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, location TEXT NOT NULL, quantity INTEGER NOT NULL, weightKg REAL, resistanceLbs INTEGER)")
                db.execSQL("CREATE TABLE sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, createdAtEpochMs INTEGER NOT NULL, durationMinutes INTEGER NOT NULL, focus TEXT NOT NULL, targetArea TEXT NOT NULL, location TEXT NOT NULL, finishedAtEpochMs INTEGER)")
                db.execSQL("CREATE TABLE exercise_results (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId INTEGER NOT NULL, exerciseKey TEXT NOT NULL, setNumber INTEGER NOT NULL, repetitions INTEGER, durationSeconds INTEGER, weightKg REAL, exertion INTEGER)")
                db.execSQL("INSERT INTO equipment (name,type,location,quantity) VALUES ('Testgerät','OTHER','INDOOR',1)")
            }
            override fun onUpgrade(db:androidx.sqlite.db.SupportSQLiteDatabase,oldVersion:Int,newVersion:Int){}
        }).build())
        helper.writableDatabase;helper.close()
        val db=Room.databaseBuilder(context,WorkoutDatabase::class.java,name).addMigrations(WorkoutDatabase.MIGRATION_1_2,WorkoutDatabase.MIGRATION_2_3).build()
        try{runBlocking{
            val equipment=db.equipment().snapshot()
            assertTrue(equipment.any{it.name=="Testgerät"})
            assertTrue(equipment.any{it.name==StarterEquipment.KETTLEBELL_NAME})
            assertTrue(db.performance().snapshot().isEmpty())
        }}finally{db.close();context.deleteDatabase(name)}
    }
}
