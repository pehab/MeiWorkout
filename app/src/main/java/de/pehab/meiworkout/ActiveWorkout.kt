package de.pehab.meiworkout

import android.content.Context
import android.util.AtomicFile
import de.pehab.meiworkout.data.*
import org.json.JSONObject
import org.json.JSONArray
import java.io.File

data class ActiveWorkout(
    val plan:WorkoutPlan,val started:Long,val index:Int=0,
    val remaining:Int=plan.steps.first().seconds,val elapsed:Int=0,
    val reps:String=plan.steps.first().reps?.toString().orEmpty(),
    val weight:String=plan.steps.first().exercise.weight?.toString().orEmpty(),
    val exertion:Int?=null,val results:List<ExerciseResult> = emptyList(),
    val sound:Boolean=true,val autoAdvance:Boolean=true,val respectRecovery:Boolean=true
)
object ActiveWorkoutCodec {
    fun encode(s:ActiveWorkout):String{
        val steps=JSONArray()
        s.plan.steps.forEach{step->
            steps.put(JSONObject().put("key",step.exercise.key).put("seconds",step.seconds)
                .put("reps",step.reps ?: JSONObject.NULL).put("weight",step.exercise.weight ?: JSONObject.NULL).put("rest",step.rest))
        }
        val results=JSONArray()
        s.results.forEach{r->results.put(JSONObject().put("key",r.exerciseKey).put("set",r.setNumber)
            .put("reps",r.repetitions ?: JSONObject.NULL).put("duration",r.durationSeconds ?: JSONObject.NULL)
            .put("weight",r.weightKg ?: JSONObject.NULL).put("rpe",r.exertion ?: JSONObject.NULL))}
        return JSONObject().put("version",1).put("focus",s.plan.focus.name).put("area",s.plan.area.name)
            .put("minutes",s.plan.minutes).put("location",s.plan.location.name).put("effort",s.plan.effort.name)
            .put("steps",steps).put("started",s.started).put("index",s.index).put("remaining",s.remaining)
            .put("elapsed",s.elapsed).put("reps",s.reps).put("weight",s.weight).put("rpe",s.exertion ?: JSONObject.NULL)
            .put("results",results).put("sound",s.sound).put("auto",s.autoAdvance).put("recovery",s.respectRecovery).toString()
    }
    private fun JSONObject.intOrNull(key:String)=if(isNull(key))null else getInt(key)
    fun decode(raw:String):ActiveWorkout{
        val o=JSONObject(raw)
        require(o.getInt("version")==1)
        val focus=Focus.valueOf(o.getString("focus"))
        val known=Catalog.exercises.associateBy{it.key}
        val special=listOf(
            Exercise("warm","Aufwärmen: lockere Bewegung und Mobilisation",Area.FULL,setOf(focus)),
            Exercise("cool","Cooldown: locker bewegen",Area.FULL,setOf(focus)),
            Exercise("rest","Pause",Area.FULL,emptySet()),
            Exercise("transition","Lockere Bewegung / Erholung",Area.FULL,emptySet())
        ).associateBy{it.key}
        val arr=o.getJSONArray("steps")
        require(arr.length() in 1..1000)
        val steps=List(arr.length()){i->
            val row=arr.getJSONObject(i)
            val key=row.getString("key")
            val exercise=known[key] ?: special.getValue(key)
            val restored=if(row.has("weight"))exercise.copy(weight=if(row.isNull("weight"))null else row.getDouble("weight"))else exercise
            WorkoutStep(restored,row.getInt("seconds").also{require(it in 1..3600)},row.intOrNull("reps"),row.getBoolean("rest"))
        }
        val plan=WorkoutPlan(focus,Area.valueOf(o.getString("area")),o.getInt("minutes"),TrainingLocation.valueOf(o.getString("location")),Effort.valueOf(o.getString("effort")),steps)
        val idx=o.getInt("index").also{require(it in 0..steps.size)}
        val results=o.getJSONArray("results")
        require(results.length()<=1000)
        return ActiveWorkout(plan,o.getLong("started"),idx,o.getInt("remaining").coerceIn(0,3600),o.getInt("elapsed").coerceAtLeast(0),
            o.getString("reps"),o.getString("weight"),o.intOrNull("rpe"),
            List(results.length()){i->val r=results.getJSONObject(i);ExerciseResult(sessionId=0,exerciseKey=r.getString("key"),setNumber=r.getInt("set"),repetitions=r.intOrNull("reps"),durationSeconds=r.intOrNull("duration"),weightKg=if(r.isNull("weight"))null else r.getDouble("weight"),exertion=r.intOrNull("rpe"))},
            o.getBoolean("sound"),o.getBoolean("auto"),o.getBoolean("recovery"))
    }
}
class ActiveWorkoutStore(context:Context){
    private val file=AtomicFile(File(context.filesDir,"active-workout.json"))
    fun exists()=file.baseFile.exists() || File(file.baseFile.path+".bak").exists()
    fun read():ActiveWorkout?=if(!exists())null else runCatching{ActiveWorkoutCodec.decode(String(file.readFully(),Charsets.UTF_8))}.getOrNull()
    fun save(state:ActiveWorkout):Boolean{
        return runCatching{
            val stream=file.startWrite()
            try{stream.write(ActiveWorkoutCodec.encode(state).toByteArray(Charsets.UTF_8));file.finishWrite(stream)}
            catch(e:Exception){file.failWrite(stream);throw e}
        }.isSuccess
    }
    fun clear(){file.delete()}
}
object LiveWorkoutEdits{
    fun extendRest(state:ActiveWorkout,seconds:Int):ActiveWorkout{
        val step=state.plan.steps.getOrNull(state.index) ?: return state
        if(!step.rest || seconds !in 1..120 || step.seconds+seconds>3600)return state
        val steps=state.plan.steps.toMutableList()
        steps[state.index]=step.copy(seconds=step.seconds+seconds)
        return state.copy(plan=state.plan.copy(steps=steps),remaining=state.remaining+seconds)
    }
    fun appendSet(state:ActiveWorkout):ActiveWorkout{
        val step=state.plan.steps.getOrNull(state.index) ?: return state
        if(step.rest || step.exercise.key in setOf("warm","cool") || state.plan.steps.size>995)return state
        val steps=state.plan.steps.toMutableList()
        val rest=steps.getOrNull(state.index+1)?.takeIf{it.rest && it.exercise.key=="rest"} ?: WorkoutStep(Exercise("rest","Pause",Area.FULL,emptySet()),60,rest=true)
        val insertion=state.index+1
        if(steps.getOrNull(insertion)?.exercise?.key=="rest"){
            steps.add(insertion+1,step)
            steps.add(insertion+2,rest)
        }else{
            steps.add(insertion,rest);steps.add(insertion+1,step);steps.add(insertion+2,rest)
        }
        return state.copy(plan=state.plan.copy(steps=steps))
    }
}
