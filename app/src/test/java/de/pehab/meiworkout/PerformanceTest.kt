package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test
class PerformanceTest {
    val zone=ZoneId.of("Europe/Berlin")
    val today=LocalDate.of(2026,11,29)
    fun ts(date:LocalDate)=date.atStartOfDay(zone).toInstant().toEpochMilli()
    @Test fun dueAndChange(){
        val b=Benchmark.PUSH
        val first=PerformanceResult(testKey=b.name,measuredAt=ts(today.minusDays(28)),value=10.0)
        assertTrue(Performance.due(b,listOf(first),today,zone))
        assertFalse(Performance.due(b,listOf(first),today.minusDays(1),zone))
        val second=first.copy(measuredAt=ts(today),value=15.0)
        assertEquals(50.0,Performance.change(b,listOf(second,first))!!,0.001)
        assertFalse(b.valid(Double.NaN))
        assertFalse(b.valid(2.5))
        assertFalse(Benchmark.PULL in Performance.available(emptyList()))
    }
    @Test fun phasesAndTaper(){
        assertEquals(RacePhase.BASE,RacePlanning.phase(today,today.plusDays(60)))
        assertEquals(RacePhase.BUILD,RacePlanning.phase(today,today.plusDays(40)))
        assertEquals(RacePhase.SPECIFIC,RacePlanning.phase(today,today.plusDays(14)))
        assertEquals(RacePhase.TAPER,RacePlanning.phase(today,today.plusDays(7)))
        assertEquals(RacePhase.RACE,RacePlanning.phase(today,today))
        val original=TrainingSuggestion(Focus.OCR,Area.FULL,Effort.HARD,60,"test")
        val adjusted=RacePlanning.adjust(original,RacePhase.TAPER,RecoveryEngine.evaluate(emptyList(),ts(today)))
        assertEquals(Effort.EASY,adjusted.effort)
        assertEquals(30,adjusted.minutes)
    }
}
