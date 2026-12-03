package de.pehab.meiworkout

import de.pehab.meiworkout.data.*
import java.time.LocalDate
import java.time.ZoneId

enum class Benchmark(val title:String,val unit:String,val protocol:String,val equipment:String?,val max:Double,val integral:Boolean){
    PUSH("Liegestütze in 60 Sekunden","Wdh.","Nach Aufwärmen saubere Wiederholungen in 60 Sekunden zählen. Bei Technikverlust stoppen.",null,150.0,true),
    PULL("Klimmzüge","Wdh.","Ein kontrollierter Satz ohne Schwung, vor Technikverlust beenden.","Klimmzugstange",100.0,true),
    HANG("Dead Hang","s","Sicher erreichbare Stange, kontrolliertes Halten, rechtzeitig absteigen.","Klimmzugstange",300.0,true),
    PLANK("Unterarmstütz","s","Stabile Rumpfposition halten; bei Technikverlust beenden.",null,300.0,true),
    SQUAT("Kniebeugen in 60 Sekunden","Wdh.","Nach Aufwärmen kontrollierte Kniebeugen in 60 Sekunden zählen.",null,150.0,true),
    ROW("Rudern in 6 Minuten","m","Nach Aufwärmen sechs Minuten bei gleichmäßigem, gut verträglichem Tempo rudern. Distanz am Gerät ablesen.","Rudergerät",3000.0,false),
    RUN("Laufband in 6 Minuten","m","Nach Aufwärmen sechs Minuten bei gleichmäßigem, gut verträglichem Tempo laufen oder gehen; Sicherheitsclip nutzen.","Laufband",3000.0,false);
    val exercise: Exercise
        get() {
            val key = when (this) {
                PUSH -> "pushup"
                PULL -> "pullup"
                HANG -> "hang"
                PLANK -> "plank"
                SQUAT -> "squat"
                ROW -> "rower"
                RUN -> "treadmill"
            }
            return Catalog.exercises.first { it.key == key }
        }

    val measurementRule: String
        get() = when (this) {
            PUSH -> "Zähle vollständige Wiederholungen in 60 Sekunden. Aus dem hohen Stütz die Brust knapp über den Boden absenken und die Arme wieder strecken."
            PULL -> "Zähle vollständige Wiederholungen. Aus dem ruhigen Hang ohne Beinschwung ziehen, bis das Kinn über der Stange ist, dann kontrolliert in den Hang zurück."
            HANG -> "Miss die Haltedauer in Sekunden ab dem Abheben beider Füße. Stoppe vor dem Abrutschen und setze die Füße kontrolliert ab."
            PLANK -> "Miss die Haltedauer in Sekunden ab Erreichen der geraden Körperlinie. Stoppe, sobald du die Position nicht mehr halten kannst."
            SQUAT -> "Zähle vollständige Wiederholungen in 60 Sekunden. In eine kontrollierbare Tiefe beugen und jedes Mal ganz aufrichten. Nutze bei Folgetests dieselbe Tiefe."
            ROW -> "Lies nach sechs Minuten die geruderte Distanz in Metern am Gerät ab."
            RUN -> "Lies nach sechs Minuten die Distanz in Metern am Gerät ab. Multipliziere eine Anzeige in Kilometern mit 1.000."
        }

    fun valid(value:Double)=value.isFinite() && value>=0 && value<=max && (!integral || value%1.0==0.0)
}
object Performance {
    fun available(equipment:List<Equipment>)=Benchmark.entries.filter{b->b.equipment==null || equipment.any{it.name==b.equipment && it.quantity>0}}
    fun due(test:Benchmark,history:List<PerformanceResult>,today:LocalDate,zone:ZoneId):Boolean{
        val last=history.filter{it.testKey==test.name}.maxOfOrNull{it.measuredAt} ?: return true
        val date=java.time.Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
        return !today.isBefore(date.plusDays(28))
    }
    fun change(test:Benchmark,history:List<PerformanceResult>):Double?{
        val values=history.filter{it.testKey==test.name}.sortedWith(compareBy<PerformanceResult>{it.measuredAt}.thenBy{it.id})
        if(values.size<2 || values.first().value<=0)return null
        return (values.last().value/values.first().value-1)*100
    }
}
enum class RacePhase(val label:String){ BASE("Grundlagen"), BUILD("Aufbau"), SPECIFIC("OCR-spezifisch"), TAPER("Entlastung"), RACE("Wettkampftag"), AFTER("Nach dem Wettkampf") }
object RacePlanning {
    fun phase(today:LocalDate,race:LocalDate):RacePhase=when(val days=java.time.temporal.ChronoUnit.DAYS.between(today,race)){
        in Long.MIN_VALUE..-1L->RacePhase.AFTER
        0L->RacePhase.RACE
        in 1L..7L->RacePhase.TAPER
        in 8L..21L->RacePhase.SPECIFIC
        in 22L..56L->RacePhase.BUILD
        else->RacePhase.BASE
    }
    fun adjust(original:TrainingSuggestion,phase:RacePhase,readiness:RecoverySnapshot):TrainingSuggestion{
        if(phase==RacePhase.RACE || phase==RacePhase.AFTER)return TrainingSuggestion(Focus.RECOVERY,Area.FULL,Effort.EASY,15,phase.label+": Erholung bzw. Wettkampf statt Zusatztraining")
        if(phase==RacePhase.TAPER)return original.copy(effort=Effort.EASY,minutes=if(original.minutes>=30)30 else 15,reason="Entlastungsphase: kürzer und leichter")
        if(original.focus==Focus.RECOVERY)return original
        if(phase==RacePhase.SPECIFIC && readiness.states.all{it.readiness>=70})return original.copy(focus=Focus.OCR,area=Area.FULL,effort=Effort.MEDIUM,reason="OCR-spezifische Vorbereitung")
        return original.copy(reason=original.reason+" · "+phase.label)
    }
}
