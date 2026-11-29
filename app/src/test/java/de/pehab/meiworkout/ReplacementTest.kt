package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ReplacementTest {
    @Test fun replacementsPreserveTimeAndEquipment(){
        val equipment=StarterEquipment.create()
        val plan=Generator.create(Focus.OCR,Area.FULL,45,TrainingLocation.INDOOR,Effort.MEDIUM,equipment,Random(42))!!
        for(i in plan.steps.indices){
            for(ex in Generator.alternatives(plan,i,equipment)){
                val updated=Generator.replace(plan,i,ex,equipment)
                assertEquals(plan.steps.sumOf{it.seconds},updated.steps.sumOf{it.seconds})
                assertEquals(ex,updated.steps[i].exercise)
                assertEquals(plan.steps[i].exercise.area,ex.area)
                assertFalse(ex.outdoor)
                assertFalse(ex.advanced)
            }
        }
        assertTrue(Generator.alternatives(plan,0,equipment).isEmpty())
        assertTrue(Catalog.exercises.map{it.key}.distinct().size==Catalog.exercises.size)
    }
}
