package de.pehab.meiworkout

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import de.pehab.meiworkout.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class BackupData(val equipment:List<Equipment>,val sessions:List<TrainingSession>,val results:List<ExerciseResult>,val tests:List<PerformanceResult>,val weeklyGoal:Int,val raceDate:String)
object BackupCodec {
    private fun arr(rows:List<JSONObject>)=JSONArray().apply{rows.forEach{put(it)}}
    private fun obj(vararg fields:Pair<String,Any?>)=JSONObject().apply{fields.forEach{(k,v)->put(k,v ?: JSONObject.NULL)}}
    fun encode(b:BackupData):String=obj("format" to "MeiWorkout","version" to 1,"weeklyGoal" to b.weeklyGoal,"raceDate" to b.raceDate,
        "equipment" to arr(b.equipment.map{obj("id" to it.id,"name" to it.name,"type" to it.type.name,"location" to it.location.name,"quantity" to it.quantity,"weight" to it.weightKg,"resistance" to it.resistanceLbs)}),
        "sessions" to arr(b.sessions.map{obj("id" to it.id,"start" to it.createdAtEpochMs,"minutes" to it.durationMinutes,"focus" to it.focus,"area" to it.targetArea,"location" to it.location.name,"end" to it.finishedAtEpochMs)}),
        "results" to arr(b.results.map{obj("id" to it.id,"session" to it.sessionId,"key" to it.exerciseKey,"set" to it.setNumber,"reps" to it.repetitions,"seconds" to it.durationSeconds,"weight" to it.weightKg,"rpe" to it.exertion)}),
        "tests" to arr(b.tests.map{obj("id" to it.id,"key" to it.testKey,"date" to it.measuredAt,"value" to it.value)})).toString()
    private fun JSONObject.ni(k:String)=if(isNull(k))null else getInt(k)
    private fun JSONObject.nd(k:String)=if(isNull(k))null else getDouble(k)
    private fun JSONObject.nl(k:String)=if(isNull(k))null else getLong(k)
    private fun <T> JSONObject.rows(k:String,parse:(JSONObject)->T):List<T>{
        val a=getJSONArray(k);require(a.length()<=200000)
        return List(a.length()){parse(a.getJSONObject(it))}
    }
    fun decode(raw:String):BackupData{
        require(raw.length<=20_000_000)
        val o=JSONObject(raw);require(o.getString("format")=="MeiWorkout" && o.getInt("version")==1)
        val eq=o.rows("equipment"){r->Equipment(r.getLong("id"),r.getString("name"),EquipmentType.valueOf(r.getString("type")),TrainingLocation.valueOf(r.getString("location")),r.getInt("quantity"),r.nd("weight"),r.ni("resistance"))}
        val sessions=o.rows("sessions"){r->TrainingSession(r.getLong("id"),r.getLong("start"),r.getInt("minutes"),r.getString("focus"),r.getString("area"),TrainingLocation.valueOf(r.getString("location")),r.nl("end"))}
        val results=o.rows("results"){r->ExerciseResult(r.getLong("id"),r.getLong("session"),r.getString("key"),r.getInt("set"),r.ni("reps"),r.ni("seconds"),r.nd("weight"),r.ni("rpe"))}
        val tests=o.rows("tests"){r->PerformanceResult(r.getLong("id"),r.getString("key"),r.getLong("date"),r.getDouble("value"))}
        fun ids(ids:List<Long>)=ids.all{it>0} && ids.distinct().size==ids.size
        require(ids(eq.map{it.id}) && ids(sessions.map{it.id}) && ids(results.map{it.id}) && ids(tests.map{it.id}))
        val sessionIds=sessions.map{it.id}.toSet()
        require(eq.all{it.name.isNotBlank() && it.quantity in 1..100 && (it.weightKg?.let{v->v.isFinite() && v>0} ?: true) && (it.resistanceLbs?.let{v->v>0} ?: true)})
        require(sessions.all{it.durationMinutes>0 && it.createdAtEpochMs>0 && (it.finishedAtEpochMs?.let{e->e>=it.createdAtEpochMs} ?: true)})
        require(results.all{it.sessionId in sessionIds && it.setNumber>0 && it.exerciseKey.isNotBlank() && (it.repetitions ?: 0)>=0 && (it.durationSeconds ?: 0)>=0 && (it.weightKg?.let{v->v.isFinite() && v>=0} ?: true) && (it.exertion?.let{v->v in 1..10} ?: true)})
        require(tests.all{r->Benchmark.entries.any{it.name==r.testKey && it.valid(r.value)} && r.measuredAt>0})
        val goal=o.getInt("weeklyGoal");require(goal in 1..6)
        val date=o.getString("raceDate");if(date.isNotBlank())LocalDate.parse(date)
        return BackupData(eq,sessions,results,tests,goal,date)
    }
}
object BackupService {
    suspend fun export(db:WorkoutDatabase,context:Context,uri:Uri)=withContext(Dispatchers.IO){
        val prefs=context.getSharedPreferences("training_preferences",0)
        val data=db.withTransaction{BackupData(db.equipment().snapshot(),db.sessions().snapshot(),db.sessions().resultSnapshot(),db.performance().snapshot(),prefs.getInt("weekly_goal",3),prefs.getString("race_date","").orEmpty())}
        checkNotNull(context.contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use{it.write(BackupCodec.encode(data))}
    }
    suspend fun restore(db:WorkoutDatabase,context:Context,uri:Uri)=withContext(Dispatchers.IO){
        check(!ActiveWorkoutStore(context).exists()){"Active workout"}
        val raw=checkNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use{reader->
            val text=StringBuilder();val buf=CharArray(8192)
            while(true){val n=reader.read(buf);if(n<0)break;require(text.length+n<=20_000_000);text.append(buf,0,n)}
            text.toString()
        }
        val data=BackupCodec.decode(raw)
        db.withTransaction{
            db.sessions().clearResults();db.sessions().clearSessions();db.equipment().clear();db.performance().clear()
            db.equipment().insertAll(data.equipment);data.sessions.forEach{db.sessions().insert(it)};data.results.forEach{db.sessions().insertResult(it)};data.tests.forEach{db.performance().insert(it)}
        }
        context.getSharedPreferences("training_preferences",0).edit().putInt("weekly_goal",data.weeklyGoal).putString("race_date",data.raceDate).apply()
    }
}
