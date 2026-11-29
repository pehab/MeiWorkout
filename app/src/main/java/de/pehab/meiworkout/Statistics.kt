package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import java.time.*
data class ExerciseRecord(val key:String,val sets:Int,val reps:Int?,val seconds:Int?,val weight:Double?,val history:List<CompletedSet>)
object Statistics {
    fun records(sets:List<CompletedSet>):List<ExerciseRecord> = sets.groupBy{it.exerciseKey}.map{(key,rows)->
        ExerciseRecord(key,rows.size,rows.mapNotNull{it.repetitions}.maxOrNull(),rows.mapNotNull{it.durationSeconds}.maxOrNull(),rows.mapNotNull{it.weightKg}.maxOrNull(),rows.sortedByDescending{it.finishedAtEpochMs})
    }.sortedByDescending{it.history.first().finishedAtEpochMs}
    fun muscleMinutes(sets:List<CompletedSet>):Map<Muscle,Double>{
        val catalog=Catalog.exercises.associateBy{it.key}
        val totals=Muscle.entries.associateWith{0.0}.toMutableMap()
        sets.forEach{set->catalog[set.exerciseKey]?.let{ex->
            val seconds=maxOf(set.durationSeconds ?: 0,(set.repetitions ?: 0)*3)
            MuscleMap.loadWeights(ex).forEach{(m,w)->totals[m]=totals.getValue(m)+seconds*w/60.0}
        }}
        return totals
    }
    fun date(timestamp:Long,zone:ZoneId)=Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
}
