package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
class CatalogCoverageTest {
    @Test fun catalogCoverage(){
        val all=Catalog.exercises
        assertTrue(all.size>=300)
        assertEquals(all.size,all.map{it.key}.distinct().size)
        assertTrue(all.all{it.cue.isNotBlank()})
        val names=StarterEquipment.create().map{it.name}.toSet()
        assertTrue(all.all{it.equipment==null || it.equipment in names})
    }
    @Test fun noNearDuplicateFamiliesInFirstRound(){
        val plan=Generator.create(Focus.OCR,Area.FULL,60,TrainingLocation.INDOOR,Effort.MEDIUM,StarterEquipment.create(),Random(17))!!
        val first=plan.steps.filter{!it.rest && it.exercise.key !in setOf("warm","cool")}.take(8)
        assertEquals(first.size,first.map{it.exercise.key.substringBefore("_tech_")}.distinct().size)
    }
}
