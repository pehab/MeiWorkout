package de.pehab.meiworkout

import de.pehab.meiworkout.data.CompletedSet

/** Conservative rep progression from recent same-exercise sets; never increases fixed equipment weight. */
object Progression {
    fun repetitions(exercise:Exercise,effort:Effort,history:List<CompletedSet>):Int?{
        val base=exercise.reps ?: return null
        val initial=if(effort==Effort.EASY)maxOf(1,base*2/3) else base
        if(exercise.advanced || effort==Effort.EASY)return initial
        val recent=history.filter{it.exerciseKey==exercise.key && it.repetitions!=null && it.exertion!=null}
            .sortedByDescending{it.finishedAtEpochMs}.take(4)
        if(recent.isEmpty())return initial
        val last=recent.first()
        val lastReps=last.repetitions!!
        if(last.exertion!!>=9)return minOf(initial,maxOf(1,lastReps-1))
        if(recent.size>=3 && recent.map{it.finishedAtEpochMs}.distinct().size>=2 &&
            recent.all{it.exertion!!<=6 && it.repetitions!!>=base}){
            return minOf(base+2,lastReps+1)
        }
        return minOf(base,maxOf(1,lastReps))
    }
}
