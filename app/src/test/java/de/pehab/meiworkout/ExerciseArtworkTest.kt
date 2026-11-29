package de.pehab.meiworkout
import org.junit.Assert.*
import org.junit.Test
class ExerciseArtworkTest {
    @Test fun mapsOriginalsAndReferenceVariants(){
        assertEquals("pushup",ExerciseArtwork.resolve("pushup"))
        assertEquals("gripper",ExerciseArtwork.resolve("gripper_250"))
        assertEquals("pushup",ExerciseArtwork.resolve("pushup_tech_1"))
        assertEquals("kbgoblet",ExerciseArtwork.resolve("goblet"))
        assertTrue(ExerciseArtwork.isReference("goblet"))
        assertTrue(ExerciseArtwork.isReference("pushup_tech_1"))
        assertFalse(ExerciseArtwork.isReference("pushup"))
        assertNull(ExerciseArtwork.resolve("manmaker"))
        assertNull(ExerciseArtwork.resolve("unknown"))
    }
    @Test fun meaningfulCoverage(){
        assertTrue(Catalog.exercises.count{ExerciseArtwork.resolve(it.key)!=null}>100)
    }
}
