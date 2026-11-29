package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
class LiveWorkoutEditsTest {
    private val ex=Catalog.exercises.first{it.key=="pushup"}
    private val rest=WorkoutStep(Exercise("rest","Pause",Area.FULL,emptySet()),30,rest=true)
    private val plan=WorkoutPlan(Focus.STRENGTH,Area.UPPER,15,TrainingLocation.INDOOR,Effort.MEDIUM,listOf(WorkoutStep(ex,40,10),rest))
    @Test fun addsSetWithoutChangingCompletedSteps(){
        val state=ActiveWorkout(plan,1000)
        val next=LiveWorkoutEdits.appendSet(state)
        assertEquals(listOf("pushup","rest","pushup","rest"),next.plan.steps.map{it.exercise.key})
        assertEquals(40,next.remaining)
        assertEquals(state,LiveWorkoutEdits.extendRest(state,15))
    }
    @Test fun restExtensionKeepsElapsed(){
        val state=ActiveWorkout(plan,1000,index=1,remaining=12,elapsed=18)
        val next=LiveWorkoutEdits.extendRest(state,30)
        assertEquals(42,next.remaining)
        assertEquals(60,next.plan.steps[1].seconds)
        assertEquals(18,next.elapsed)
        assertEquals(state,LiveWorkoutEdits.appendSet(state))
    }
}
