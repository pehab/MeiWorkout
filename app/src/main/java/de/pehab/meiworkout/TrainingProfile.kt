package de.pehab.meiworkout
import android.content.Context
import de.pehab.meiworkout.data.*

enum class DailyForm(val label:String){ TIRED("Müde / wenig erholt"), NORMAL("Normal"), FRESH("Sehr fit") }
object TrainingProfile {
    private val excluded=setOf("vestpush","vestsquat","vestlunge","tuck","lungejump","bargood","barfront","negpull","dipnegative")
    fun requiresApproval(ex:Exercise)=ex.advanced || ex.key.substringBefore("_tech_") in excluded
    fun approvals(context:Context):Set<String> = context.getSharedPreferences("training_profile",0).getStringSet("approved",emptySet())?.toSet() ?: emptySet()
    fun approve(context:Context,key:String,value:Boolean){
        val next=approvals(context).toMutableSet()
        if(value)next.add(key)else next.remove(key)
        context.getSharedPreferences("training_profile",0).edit().putStringSet("approved",next).apply()
    }
    fun eligible(ex:Exercise,approved:Set<String>,form:DailyForm)=!requiresApproval(ex) || (form!=DailyForm.TIRED && ex.key in approved)
    fun effort(effort:Effort,form:DailyForm)=if(form==DailyForm.TIRED)Effort.EASY else effort
    fun suggestion(s:TrainingSuggestion,form:DailyForm)=if(form==DailyForm.TIRED)s.copy(effort=Effort.EASY,minutes=minOf(s.minutes,30),reason=s.reason+" · reduzierte Tagesform")else s
    fun benchmarkCap(ex:Exercise,reps:Int?,tests:List<PerformanceResult>):Int?{
        if(reps==null)return null
        val key=when(ex.key.substringBefore("_tech_")){"pushup"->Benchmark.PUSH;"pullup","chin"->Benchmark.PULL;"squat"->Benchmark.SQUAT;else->return reps}
        val result=tests.filter{it.testKey==key.name}.maxByOrNull{it.measuredAt} ?: return reps
        if(result.value<1)return 0
        return minOf(reps,maxOf(1,(result.value*.65).toInt()))
    }
}
