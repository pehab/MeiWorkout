package de.pehab.meiworkout

import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test

class StarterEquipmentTest {
    @Test fun ocrRigOnlyOutdoor() {
        val rig=StarterEquipment.create().filter { it.type==EquipmentType.OBSTACLE }
        assertEquals(9,rig.size)
        assertTrue(rig.all { it.location==TrainingLocation.OUTDOOR })
    }
    @Test fun fiveGripperLevels() {
        assertEquals(listOf(100,150,200,250,300),
            StarterEquipment.create().filter { it.type==EquipmentType.GRIP }.map { it.resistanceLbs })
    }
    @Test fun fixedVestAndCuffs() {
        val all=StarterEquipment.create()
        assertEquals(10.0,all.single { it.name.startsWith("Gewichtsweste") }.weightKg!!,0.0)
        assertEquals(4,all.single { it.name.startsWith("Gewichtsmanschette") }.quantity)
    }
}
