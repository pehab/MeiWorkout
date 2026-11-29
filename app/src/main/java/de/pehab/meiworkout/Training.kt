package de.pehab.meiworkout

import de.pehab.meiworkout.data.*
import kotlin.random.Random

enum class Focus(val label:String) { OCR("OCR-Mix"), STRENGTH("Kraft"), ENDURANCE("Kraftausdauer"), CARDIO("Cardio"), POWER("Explosivkraft"), GRIP("Griffkraft"), RECOVERY("Regeneration") }
enum class Area(val label:String) { FULL("Ganzkörper"), UPPER("Oberkörper"), LOWER("Beine"), CORE("Core") }
enum class Effort(val label:String) { EASY("Leicht"), MEDIUM("Mittel"), HARD("Hart") }
data class Exercise(val key:String,val name:String,val area:Area,val focuses:Set<Focus>,val equipment:String?=null,val count:Int=1,val outdoor:Boolean=false,val reps:Int?=null,val weight:Double?=null,val cue:String="")
data class WorkoutStep(val exercise:Exercise,val seconds:Int,val reps:Int?=null,val rest:Boolean=false)
data class WorkoutPlan(val focus:Focus,val area:Area,val minutes:Int,val location:TrainingLocation,val effort:Effort,val steps:List<WorkoutStep>)
object Catalog {
    private fun e(key:String,name:String,area:Area,focus:Set<Focus>,equipment:String?=null,count:Int=1,outdoor:Boolean=false,reps:Int?=null,weight:Double?=null,cue:String="Kontrolliert ausführen; bei Schmerzen stoppen.")=Exercise(key,name,area,focus,equipment,count,outdoor,reps,weight,cue)
    private val s=setOf(Focus.STRENGTH,Focus.ENDURANCE,Focus.OCR)
    private val c=setOf(Focus.CARDIO,Focus.ENDURANCE,Focus.OCR)
    private val g=setOf(Focus.GRIP,Focus.OCR,Focus.ENDURANCE)
    private val p=setOf(Focus.POWER,Focus.OCR)
    private val r=setOf(Focus.RECOVERY)
    val exercises=listOf(
        e("pushup","Liegestütz",Area.UPPER,s,reps=10,cue="Körper gerade, Ellbogen kontrolliert beugen."),
        e("diamond","Enge Liegestütze",Area.UPPER,s,reps=6),
        e("pike","Pike Push-up",Area.UPPER,s,reps=6),
        e("scapula","Scapula Push-up",Area.UPPER,s+r,reps=10),
        e("squat","Kniebeuge",Area.LOWER,s,reps=12),
        e("split","Split Squat",Area.LOWER,s,reps=10),
        e("reverse_lunge","Reverse Lunge",Area.LOWER,s,reps=12),
        e("side_lunge","Seitlicher Ausfallschritt",Area.LOWER,s,reps=10),
        e("bridge","Glute Bridge",Area.LOWER,s+r,reps=12),
        e("single_bridge","Einbeinige Glute Bridge",Area.LOWER,s,reps=10),
        e("calf","Wadenheben",Area.LOWER,s,reps=15),
        e("wall_sit","Wandsitz",Area.LOWER,s),
        e("plank","Unterarmstütz",Area.CORE,s),
        e("side_plank","Seitstütz",Area.CORE,s),
        e("deadbug","Dead Bug",Area.CORE,s+r,reps=10),
        e("bird_dog","Bird Dog",Area.CORE,s+r,reps=10),
        e("hollow","Hollow Hold",Area.CORE,s),
        e("reverse_crunch","Reverse Crunch",Area.CORE,s,reps=10),
        e("mountain","Mountain Climbers",Area.CORE,c),
        e("shoulder_tap","Plank Shoulder Taps",Area.CORE,s,reps=12),
        e("burpee","Burpees",Area.FULL,c,reps=8),
        e("march","Zügiges Marschieren",Area.FULL,c+r),
        e("shadow","Shadow Boxing",Area.UPPER,c),
        e("high_knee","Kniehebelauf am Platz",Area.LOWER,c),
        e("squat_jump","Squat Jump",Area.LOWER,p,reps=5),
        e("skater","Skater Jumps",Area.LOWER,p,outdoor=true,reps=6),
        e("broad","Standweitsprung",Area.LOWER,p,outdoor=true,reps=4),
        e("fast_push","Schnelle Liegestütze (ohne Abheben)",Area.UPPER,p,reps=5),
        e("bear","Bear Crawl",Area.FULL,c,outdoor=true),
        e("crab","Crab Walk",Area.FULL,c,outdoor=true),
        e("run","Laufen",Area.LOWER,c,outdoor=true),
        e("rower","Rudern",Area.FULL,c,"Rudergerät"),
        e("treadmill","Laufband",Area.LOWER,c,"Laufband"),
        e("rope","Springseil",Area.FULL,c,"Springseil",outdoor=true),
        e("pullup","Klimmzüge",Area.UPPER,s+g,"Klimmzugstange",reps=5),
        e("hang","Dead Hang",Area.UPPER,g,"Klimmzugstange"),
        e("scap_pull","Scapular Pull-up",Area.UPPER,s+g,"Klimmzugstange",reps=6),
        e("knee_raise","Hanging Knee Raise",Area.CORE,s,"Klimmzugstange",reps=8),
        e("dip","Dips",Area.UPPER,s,"Dip-Stange",reps=6),
        e("support","Stützhalten",Area.UPPER,s,"Dip-Stange"),
        e("curlpress","Curl to Press",Area.UPPER,s,"Kurzhantel 4 kg",2,reps=10,weight=4.0,cue="Curl kontrolliert, dann ohne Hohlkreuz über Kopf drücken."),
        e("thruster","Dumbbell Thruster",Area.FULL,s+c,"Kurzhantel 4 kg",2,reps=10,weight=4.0),
        e("curl","Hammer Curl",Area.UPPER,s,"Kurzhantel 4 kg",2,reps=10,weight=4.0),
        e("floorpress","Floor Press",Area.UPPER,s,"Kurzhantel 4 kg",2,reps=10,weight=4.0),
        e("manmaker","Man Maker (Rudern ohne Stütz auf Hanteln)",Area.FULL,s+c,"Kurzhantel 4 kg",2,reps=5,weight=4.0,cue="Liegestütz am Boden, aufstehen, Hanteln aufnehmen, rudern, Kniebeuge und drücken."),
        e("goblet","Goblet Squat",Area.LOWER,s,"Kurzhantel 13 kg",reps=8,weight=13.0),
        e("row","Einarmiges Rudern",Area.UPPER,s,"Kurzhantel 13 kg",reps=10,weight=13.0),
        e("suitcase","Suitcase Hold",Area.CORE,g+s,"Kurzhantel 13 kg",weight=13.0),
        e("rdl","Rumänisches Kreuzheben",Area.LOWER,s,"Langhantel 10 kg",reps=10,weight=10.0),
        e("barrow","Langhantelrudern",Area.UPPER,s,"Langhantel 10 kg",reps=10,weight=10.0),
        e("bandpull","Band Pull-apart",Area.UPPER,s+r,"Geschlossenes Resistance-Band",reps=12),
        e("bandwalk","Seitliche Band-Schritte",Area.LOWER,s,"Geschlossenes Resistance-Band",reps=12),
        e("gripper","Griffkrafttrainer 100 lbs",Area.UPPER,g,"Griffkrafttrainer 100 lbs",reps=5),
        e("vestsquat","Kniebeuge mit Gewichtsweste",Area.LOWER,s,"Gewichtsweste 10 kg (fest)",reps=8,weight=10.0),
        e("rings","Ninja Rings – kontrollierte Traverse",Area.UPPER,g,"Ninja Rings",outdoor=true),
        e("wheels","Ninja Wheels – kontrollierter Griffwechsel",Area.UPPER,g,"Ninja Wheels",outdoor=true),
        e("monkey","Monkeybars – kontrollierte Traverse",Area.UPPER,g,"Monkeybars",outdoor=true),
        e("ascending","Ascending Monkeybar – kontrollierte Traverse",Area.UPPER,g,"Ascending Monkeybar",outdoor=true),
        e("rotate","Rotierende Stange – unterstütztes Halten",Area.UPPER,g,"Rotierende Stange",outdoor=true),
        e("infinite","Unendliche Monkeybar – kurze Traverse",Area.UPPER,g,"Unendliche Monkeybar",outdoor=true),
        e("cargo","Cargo Net – kontrolliertes Klettern",Area.FULL,g,"Cargo Net",outdoor=true),
        e("mobshoulder","Schultermobilisation",Area.UPPER,r),
        e("mobhip","Hüftmobilisation",Area.LOWER,r),
        e("mobankle","Sprunggelenkmobilisation",Area.LOWER,r),
        e("mobspine","Brustwirbelsäulenrotation",Area.CORE,r)
    )
}
object Generator {
    fun create(focus:Focus,area:Area,minutes:Int,location:TrainingLocation,effort:Effort,equipment:List<Equipment>,random:Random=Random.Default):WorkoutPlan? {
        require(minutes in 15..90 && location!=TrainingLocation.BOTH)
        val available=equipment.filter { it.location==location || it.location==TrainingLocation.BOTH }
        val pool=Catalog.exercises.filter { ex ->
            focus in ex.focuses && (area==Area.FULL || ex.area==area) &&
            (!ex.outdoor || location==TrainingLocation.OUTDOOR) &&
            (ex.equipment==null || available.filter { it.name==ex.equipment }.sumOf { it.quantity }>=ex.count)
        }
        if(pool.isEmpty()) return null
        val warm=if(minutes<=15) 120 else 300
        val cool=if(minutes<=15) 120 else 180
        val steps=mutableListOf(WorkoutStep(Exercise("warm","Aufwärmen: lockere Bewegung und Mobilisation",Area.FULL,setOf(focus)),warm))
        var remaining=minutes*60-warm-cool
        val work=when(focus){Focus.POWER->20;Focus.STRENGTH->40;else->45}
        val pause=when(focus){Focus.POWER->100;Focus.STRENGTH->80;else->when(effort){Effort.EASY->45;Effort.MEDIUM->30;Effort.HARD->20}}
        val chosen=pool.shuffled(random).take(8)
        var i=0
        while(remaining>=work+pause){
            val ex=chosen[i++%chosen.size]
            val reps=ex.reps?.let { when(effort){Effort.EASY->maxOf(1,it*2/3);Effort.MEDIUM->it;Effort.HARD->it} }
            steps.add(WorkoutStep(ex,work,reps))
            steps.add(WorkoutStep(Exercise("rest","Pause",Area.FULL,emptySet()),pause,rest=true))
            remaining-=work+pause
        }
        if(remaining>0) steps.add(WorkoutStep(Exercise("transition","Lockere Bewegung / Erholung",Area.FULL,emptySet()),remaining,rest=true))
        steps.add(WorkoutStep(Exercise("cool","Cooldown: locker bewegen",Area.FULL,setOf(focus)),cool))
        return WorkoutPlan(focus,area,minutes,location,effort,steps)
    }
}
