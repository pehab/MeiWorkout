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
    fun duration(exercise:Exercise,base:Int,effort:Effort,history:List<CompletedSet>):Int{
        if(exercise.reps!=null || exercise.advanced)return base
        val recent=history.filter{it.exerciseKey==exercise.key && it.durationSeconds!=null && it.exertion!=null}.sortedByDescending{it.finishedAtEpochMs}.take(4)
        if(effort==Effort.EASY)return maxOf(10,base*3/4)
        if(recent.firstOrNull()?.exertion?.let{it>=9}==true)return maxOf(10,base-5)
        if(recent.size>=3 && recent.map{it.finishedAtEpochMs}.distinct().size>=2 && recent.all{it.exertion!!<=6 && it.durationSeconds!!>=base})return base+5
        return base
    }
    fun weight(exercise:Exercise,available:List<Double>,effort:Effort,history:List<CompletedSet>):Double?{
        val nominal=exercise.weight ?: return null
        val options=available.filter{it.isFinite() && it>0}.distinct().sorted()
        if(options.isEmpty())return nominal
        val current=options.lastOrNull{it<=nominal} ?: options.first()
        if(exercise.advanced || effort==Effort.EASY)return current
        val recent=history.filter{it.exerciseKey==exercise.key && it.weightKg==current && it.exertion!=null && (it.repetitions ?: 0)>=(exercise.reps ?: Int.MAX_VALUE)}.sortedByDescending{it.finishedAtEpochMs}.take(4)
        if(recent.firstOrNull()?.exertion?.let{it>=9}==true)return options.lastOrNull{it<current} ?: current
        if(recent.size>=3 && recent.map{it.finishedAtEpochMs}.distinct().size>=2 && recent.all{it.exertion!!<=6})return options.firstOrNull{it>current && it<=current*1.10} ?: current
        return current
    }
}
