package de.pehab.meiworkout
import org.junit.Assert.*
import org.junit.Test
class MotionLibraryTest {
    @Test fun motionCoverage(){
        assertTrue(Catalog.exercises.count{MotionLibrary.resolve(it.key)!=null}>=30)
        assertEquals("pullup",MotionLibrary.resolve("pullup"))
        assertEquals("rower",MotionLibrary.resolve("rowsteady"))
        assertNull(MotionLibrary.resolve("heaven"))
        assertNull(MotionLibrary.resolve("unknown"))
        assertNull(MotionLibrary.resolve("curlpress_tech_43"))
    }
}
