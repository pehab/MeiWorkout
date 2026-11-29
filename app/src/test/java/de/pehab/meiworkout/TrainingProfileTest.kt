package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
class TrainingProfileTest {
    @Test fun approvalIsIndividualAndDisabledWhenTired(){
        val swing=Catalog.exercises.first{it.key=="kbswing"}
        assertFalse(TrainingProfile.eligible(swing,emptySet(),DailyForm.NORMAL))
        assertTrue(TrainingProfile.eligible(swing,setOf(swing.key),DailyForm.NORMAL))
        assertFalse(TrainingProfile.eligible(swing,setOf(swing.key),DailyForm.TIRED))
        assertEquals(Effort.EASY,TrainingProfile.effort(Effort.HARD,DailyForm.TIRED))
    }
    @Test fun testsCapReps(){
        val push=Catalog.exercises.first{it.key=="pushup"}
        val test=PerformanceResult(testKey=Benchmark.PUSH.name,measuredAt=1,value=6.0)
        assertEquals(3,TrainingProfile.benchmarkCap(push,10,listOf(test)))
    }
    @Test fun primaryAndSecondary(){
        val push=Catalog.exercises.first{it.key=="pushup"}
        assertEquals(1.0,MuscleMap.loadWeights(push).getValue(Muscle.CHEST),0.001)
        assertEquals(.55,MuscleMap.loadWeights(push).getValue(Muscle.TRICEPS),0.001)
    }
}
