package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
class KettlebellTest {
    @Test fun starterEquipmentAndCatalog(){
        val kb=StarterEquipment.create().single{it.name==StarterEquipment.KETTLEBELL_NAME}
        assertEquals(TrainingLocation.BOTH,kb.location)
        assertEquals(EquipmentType.KETTLEBELL,kb.type)
        assertEquals(20.0,kb.weightKg!!,0.0)
        assertEquals(1,kb.quantity)
        val exercises=Catalog.exercises.filter{it.equipment==kb.name}
        assertEquals(21,exercises.size)
        assertTrue(exercises.all{it.count==1 && it.weight==20.0 && MuscleMap.isExplicit(it)})
        assertTrue(exercises.filter{it.key in setOf("kbswing","kbsnatch","kbtgu","kbcleanpress")}.all{it.advanced})
    }
    @Test fun generatorHonorsEquipmentAndTechnique(){
        val kb=StarterEquipment.kettlebell()
        for(loc in listOf(TrainingLocation.INDOOR,TrainingLocation.OUTDOOR)){
            val plans=(0..49).mapNotNull{Generator.create(Focus.STRENGTH,Area.LOWER,45,loc,Effort.MEDIUM,listOf(kb),Random(it))}
            val exercises=plans.flatMap{it.steps}.map{it.exercise}.filter{it.equipment==kb.name}
            assertTrue(exercises.isNotEmpty())
            assertTrue(exercises.none{it.advanced})
            val empty=Generator.create(Focus.STRENGTH,Area.LOWER,45,loc,Effort.MEDIUM,emptyList(),Random(1))!!
            assertTrue(empty.steps.none{it.exercise.equipment==kb.name})
        }
    }
}
