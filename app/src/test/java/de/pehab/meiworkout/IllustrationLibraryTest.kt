package de.pehab.meiworkout
import org.junit.Assert.*
import org.junit.Test
class IllustrationLibraryTest {
    @Test fun knownMovementsHaveStillFrames(){
        assertTrue(Catalog.exercises.count{IllustrationLibrary.resolve(it.key)!=null}>=40)
        assertEquals("goblet",IllustrationLibrary.resolve("kbgoblet"))
        assertTrue(IllustrationLibrary.isReference("kbgoblet"))
        assertEquals("pushup",IllustrationLibrary.resolve("pushup"))
        assertFalse(IllustrationLibrary.isReference("pushup"))
        assertNull(IllustrationLibrary.resolve("unknown"))
        assertNull(IllustrationLibrary.resolve("kbtgu"))
    }
}
