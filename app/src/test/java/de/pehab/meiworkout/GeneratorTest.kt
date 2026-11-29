package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
class GeneratorTest {
 @Test fun timingAndLocation(){
  for(f in Focus.entries)for(a in Area.entries)for(l in listOf(TrainingLocation.INDOOR,TrainingLocation.OUTDOOR))for(m in listOf(15,30,45,60,90)){
   val plan=Generator.create(f,a,m,l,Effort.MEDIUM,StarterEquipment.create(),Random(1))?:continue
   assertEquals(m*60,plan.steps.sumOf{it.seconds})
   assertTrue(plan.steps.none{it.exercise.outdoor && l==TrainingLocation.INDOOR})
   assertTrue(plan.steps.filter{it.exercise.equipment!=null}.all{step->StarterEquipment.create().filter{it.name==step.exercise.equipment&&(it.location==l||it.location==TrainingLocation.BOTH)}.sumOf{it.quantity}>=step.exercise.count})
  }
 }
 @Test fun noEquipment(){val p=Generator.create(Focus.OCR,Area.FULL,30,TrainingLocation.INDOOR,Effort.MEDIUM,emptyList())!!;assertTrue(p.steps.all{it.exercise.equipment==null})}
 @Test fun versionComparison(){assertTrue(Updates.newer("v0.10.0","0.2.0"));assertFalse(Updates.newer("v0.2.0","0.2.0"));assertFalse(Updates.newer("v0.2.1-rc","0.2.0"))}
}
