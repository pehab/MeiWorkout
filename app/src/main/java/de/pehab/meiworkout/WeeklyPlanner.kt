package de.pehab.meiworkout

import de.pehab.meiworkout.data.*
import java.time.LocalDate
import java.time.ZoneId

data class TrainingSuggestion(val focus:Focus,val area:Area,val effort:Effort,val minutes:Int,val reason:String)
object WeeklyPlanner {
    fun completedThisWeek(sessions:List<TrainingSession>,today:LocalDate,zone:ZoneId):List<TrainingSession>{
        val monday=today.minusDays((today.dayOfWeek.value-1).toLong())
        val start=monday.atStartOfDay(zone).toInstant().toEpochMilli()
        val end=monday.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        return sessions.filter{it.finishedAtEpochMs?.let{t->t in start until end}==true && it.focus!=Focus.RECOVERY.label}
    }
    fun suggest(sessions:List<TrainingSession>,today:LocalDate,zone:ZoneId,goal:Int,readiness:RecoverySnapshot,minutes:Int):TrainingSuggestion{
        val week=completedThisWeek(sessions,today,zone)
        val upper=setOf(Muscle.CHEST,Muscle.BACK,Muscle.SHOULDERS,Muscle.BICEPS,Muscle.TRICEPS,Muscle.GRIP)
        val lower=setOf(Muscle.QUADS,Muscle.HAMSTRINGS,Muscle.GLUTES,Muscle.CALVES)
        fun score(m:Set<Muscle>)=readiness.states.filter{it.muscle in m}.map{it.readiness}.average()
        val up=score(upper);val low=score(lower)
        val cardio=readiness.states.first{it.muscle==Muscle.CARDIO}.readiness
        if(week.size>=goal || (up<60 && low<60))
            return TrainingSuggestion(Focus.RECOVERY,Area.FULL,Effort.EASY,minOf(minutes,30),if(week.size>=goal)"Wochenziel erreicht" else "Mehrere Muskelgruppen sind noch belastet")
        val count={focus:Focus->week.count{it.focus==focus.label}}
        return when{
            cardio>=70 && low>=65 && count(Focus.CARDIO)==0 && week.isNotEmpty()->TrainingSuggestion(Focus.CARDIO,Area.FULL,Effort.MEDIUM,minutes,"Ausdaueranteil der Woche ergänzen")
            up>=70 && low>=70 && week.isEmpty()->TrainingSuggestion(Focus.OCR,Area.FULL,Effort.MEDIUM,minutes,"Ausgewogener Wochenstart")
            up>=60 && (up>=low || low<60)->TrainingSuggestion(Focus.STRENGTH,Area.UPPER,if(up<80)Effort.EASY else Effort.MEDIUM,minutes,"Oberkörper besser regeneriert")
            low>=60->TrainingSuggestion(Focus.STRENGTH,Area.LOWER,if(low<80)Effort.EASY else Effort.MEDIUM,minutes,"Beine besser regeneriert")
            else->TrainingSuggestion(Focus.RECOVERY,Area.FULL,Effort.EASY,minOf(minutes,30),"Erholung bevorzugen")
        }
    }
}
