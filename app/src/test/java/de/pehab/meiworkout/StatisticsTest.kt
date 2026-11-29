package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
class StatisticsTest {
    @Test fun personalBests(){
        val rows=listOf(CompletedSet("pushup",8,30,null,5,1,Focus.STRENGTH.label),CompletedSet("pushup",12,40,null,7,2,Focus.STRENGTH.label))
        val best=Statistics.records(rows).single()
        assertEquals(12,best.reps)
        assertEquals(40,best.seconds)
        assertEquals(2,best.sets)
        assertTrue(Statistics.muscleMinutes(rows).getValue(Muscle.CHEST)>Statistics.muscleMinutes(rows).getValue(Muscle.TRICEPS))
    }
    @Test fun digestChecks(){
        assertTrue(Updates.digestMatches("a".repeat(64),"A".repeat(64)))
        assertFalse(Updates.digestMatches("a".repeat(64),"b".repeat(64)))
        assertFalse(Updates.digestMatches("bad","bad"))
    }
}
