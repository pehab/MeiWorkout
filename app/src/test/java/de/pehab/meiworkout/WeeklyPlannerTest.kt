package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test
class WeeklyPlannerTest {
    private val zone=ZoneId.of("Europe/Berlin")
    private val today=LocalDate.of(2026,11,29)
    private val now=today.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun session(day:LocalDate,focus:Focus=Focus.OCR)=TrainingSession(createdAtEpochMs=day.atStartOfDay(zone).toInstant().toEpochMilli(),durationMinutes=30,focus=focus.label,targetArea=Area.FULL.label,location=TrainingLocation.INDOOR,finishedAtEpochMs=day.atStartOfDay(zone).toInstant().toEpochMilli())
    @Test fun countsCalendarWeek(){
        assertEquals(2,WeeklyPlanner.completedThisWeek(listOf(session(today),session(today.minusDays(6)),session(today.minusDays(7)),session(today,Focus.RECOVERY)),today,zone).size)
    }
    @Test fun goalReachedSuggestsRecovery(){
        val s=WeeklyPlanner.suggest(listOf(session(today)),today,zone,1,RecoveryEngine.evaluate(emptyList(),now),45)
        assertEquals(Focus.RECOVERY,s.focus)
        assertEquals(Effort.EASY,s.effort)
    }
    @Test fun progressionRequiresTwoSessions(){
        val ex=Catalog.exercises.first{it.key=="pushup"}
        val rows=List(3){CompletedSet(ex.key,10,40,null,5,now-(it%2)*86400000L,Focus.STRENGTH.label)}
        assertEquals(11,Progression.repetitions(ex,Effort.MEDIUM,rows))
        assertEquals(10,Progression.repetitions(ex,Effort.MEDIUM,rows.map{it.copy(finishedAtEpochMs=now)}))
        assertEquals(9,Progression.repetitions(ex,Effort.MEDIUM,listOf(rows.first().copy(exertion=9))))
    }
}
