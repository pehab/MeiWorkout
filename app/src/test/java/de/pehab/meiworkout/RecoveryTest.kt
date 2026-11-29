package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
class RecoveryTest {
    val now=1700000000000L
    fun sets(key:String, hours:Long, n:Int=6)=List(n){CompletedSet(key,12,40,null,8,now-hours*3600000,Focus.STRENGTH.label)}
    @Test fun localLoadAndDecay(){
        val fresh=RecoveryEngine.evaluate(sets("pushup",2),now)
        val rested=RecoveryEngine.evaluate(sets("pushup",49),now)
        assertTrue(fresh.states.first{it.muscle==Muscle.CHEST}.readiness<60)
        assertEquals(100,fresh.states.first{it.muscle==Muscle.QUADS}.readiness)
        assertTrue(rested.states.all{it.readiness==100})
    }
    @Test fun excludesRecentlyLoadedMuscles(){
        val fresh=RecoveryEngine.evaluate(sets("pushup",2),now)
        val plan=Generator.create(Focus.OCR,Area.FULL,30,TrainingLocation.INDOOR,Effort.MEDIUM,StarterEquipment.create(),Random(5),recovery=fresh)!!
        assertTrue(plan.steps.filter{!it.rest && it.exercise.key !in setOf("warm","cool")}.all{fresh.score(it.exercise)>=60})
        assertEquals(1800,plan.steps.sumOf{it.seconds})
    }
    @Test fun recoverySessionsDoNotAddLoad(){
        val fresh=RecoveryEngine.evaluate(sets("pushup",0).map{it.copy(focus=Focus.RECOVERY.label)},now)
        assertTrue(fresh.states.all{it.readiness==100})
    }
    @Test fun muscleMapCoversCatalog(){
        assertTrue(Catalog.exercises.all{MuscleMap.forExercise(it).isNotEmpty()})
    }
}
