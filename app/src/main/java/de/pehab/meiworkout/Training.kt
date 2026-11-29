package de.pehab.meiworkout

import de.pehab.meiworkout.data.*
import kotlin.random.Random

enum class Focus(val label:String) { OCR("OCR-Mix"), STRENGTH("Kraft"), ENDURANCE("Kraftausdauer"), CARDIO("Cardio"), POWER("Explosivkraft"), GRIP("Griffkraft"), RECOVERY("Regeneration") }
enum class Area(val label:String) { FULL("Ganzkörper"), UPPER("Oberkörper"), LOWER("Beine"), CORE("Core") }
enum class Effort(val label:String) { EASY("Leicht"), MEDIUM("Mittel"), HARD("Hart") }
data class Exercise(val key:String,val name:String,val area:Area,val focuses:Set<Focus>,val equipment:String?=null,val count:Int=1,val outdoor:Boolean=false,val reps:Int?=null,val weight:Double?=null,val cue:String="",val advanced:Boolean=false)
data class WorkoutStep(val exercise:Exercise,val seconds:Int,val reps:Int?=null,val rest:Boolean=false)
data class WorkoutPlan(val focus:Focus,val area:Area,val minutes:Int,val location:TrainingLocation,val effort:Effort,val steps:List<WorkoutStep>)
object Catalog {
    private fun e(key:String,name:String,area:Area,focus:Set<Focus>,equipment:String?=null,count:Int=1,outdoor:Boolean=false,reps:Int?=null,weight:Double?=null,cue:String="Kontrolliert ausführen; bei Schmerzen stoppen.",advanced:Boolean=false)=Exercise(key,name,area,focus,equipment,count,outdoor,reps,weight,cue,advanced)
    private val s=setOf(Focus.STRENGTH,Focus.ENDURANCE,Focus.OCR)
    private val c=setOf(Focus.CARDIO,Focus.ENDURANCE,Focus.OCR)
    private val g=setOf(Focus.GRIP,Focus.OCR,Focus.ENDURANCE)
    private val p=setOf(Focus.POWER,Focus.OCR)
    private val r=setOf(Focus.RECOVERY)
    private val baseExercises=listOf(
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
        e("mobspine","Brustwirbelsäulenrotation",Area.CORE,r),
        e("archer","Archer Push-up",Area.UPPER,s,count=1,outdoor=false,reps=6,weight=null,cue="Breiter Stütz; Gewicht zur gebeugten Seite verlagern."),
        e("hindu","Hindu Push-up",Area.UPPER,s,count=1,outdoor=false,reps=8,weight=null,cue="Hüfte hoch, Brust bodennah nach vorne führen und zurück."),
        e("slowpush","Tempo-Liegestütz",Area.UPPER,s,count=1,outdoor=false,reps=6,weight=null,cue="Drei Sekunden absenken, kontrolliert hochdrücken."),
        e("kneepush","Knie-Liegestütz",Area.UPPER,s,count=1,outdoor=false,reps=10,weight=null,cue="Knie auflegen, Rumpf gerade halten."),
        e("commando","Commando Plank",Area.CORE,s,count=1,outdoor=false,reps=8,weight=null,cue="Abwechselnd vom Unterarmstütz in den Handstütz wechseln."),
        e("plankreach","Plank Reach",Area.CORE,s,count=1,outdoor=false,reps=8,weight=null,cue="Abwechselnd einen Arm nach vorn strecken, Becken stabil."),
        e("heel","Heel Taps",Area.CORE,s,count=1,outdoor=false,reps=16,weight=null,cue="Rückenlage, Schulterblätter leicht anheben, seitlich zur Ferse greifen."),
        e("bicycle","Bicycle Crunch",Area.CORE,s,count=1,outdoor=false,reps=12,weight=null,cue="Diagonal Schulter und Knie annähern, nicht am Kopf ziehen."),
        e("vup","V-up",Area.CORE,s,count=1,outdoor=false,reps=8,weight=null,cue="Arme und Beine kontrolliert zur Körpermitte führen."),
        e("bearhold","Bear Hold",Area.CORE,s,count=1,outdoor=false,reps=null,weight=null,cue="Vierfüßlerstand, Knie wenige Zentimeter anheben."),
        e("cossack","Cossack Squat",Area.LOWER,s,count=1,outdoor=false,reps=8,weight=null,cue="Breiter Stand, eine Seite beugen, andere strecken."),
        e("squatpulse","Squat Pulses",Area.LOWER,s,count=1,outdoor=false,reps=12,weight=null,cue="In moderater Kniebeugetiefe kurze kontrollierte Bewegungen."),
        e("stepback","Reverse Lunge to Knee Drive",Area.LOWER,s,count=1,outdoor=false,reps=8,weight=null,cue="Rückwärtiger Ausfallschritt, beim Aufrichten Knie anheben."),
        e("goodmorning","Bodyweight Good Morning",Area.LOWER,s,count=1,outdoor=false,reps=12,weight=null,cue="Hüfte nach hinten schieben, Rücken neutral."),
        e("singlehinge","Einbeiniger Hip Hinge",Area.LOWER,s,count=1,outdoor=false,reps=8,weight=null,cue="Auf einem Bein Hüfte beugen, Becken gerade halten."),
        e("walkout","Inchworm",Area.FULL,c,count=1,outdoor=false,reps=6,weight=null,cue="Hände vorwärts in den Stütz laufen lassen und zurück."),
        e("jack","Jumping Jacks",Area.FULL,c,count=1,outdoor=false,reps=null,weight=null,cue="Weich landen, Arme und Beine gleichmäßig bewegen."),
        e("stepjack","Step Jacks",Area.FULL,c+r,count=1,outdoor=false,reps=null,weight=null,cue="Seitlich aussteigen statt springen."),
        e("sprintmarch","Power March",Area.LOWER,c,count=1,outdoor=false,reps=null,weight=null,cue="Knie zügig anheben, Arme aktiv mitführen."),
        e("anklehops","Pogo Hops",Area.LOWER,p,count=1,outdoor=false,reps=6,weight=null,cue="Kleine federnde Sprünge mit weicher Landung."),
        e("lungejump","Split Jumps",Area.LOWER,p,count=1,outdoor=false,reps=4,weight=null,cue="Kontrolliert abspringen und stabil landen."),
        e("tuck","Tuck Jump",Area.LOWER,p,count=1,outdoor=false,reps=3,weight=null,cue="Einzelsprünge mit vollständiger Stabilisierung dazwischen."),
        e("dbclean","Dumbbell Clean to Press",Area.FULL,s+c,"Kurzhantel 4 kg",count=2,outdoor=false,reps=6,weight=4.0,cue="Aus der Hüfte umsetzen, Hanteln kontrolliert über Kopf drücken."),
        e("dbsquatcurl","Squat to Curl",Area.FULL,s+c,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Kniebeuge, aufrichten und beide Hanteln curlen."),
        e("dbreversepress","Reverse Lunge to Press",Area.FULL,s+c,"Kurzhantel 4 kg",count=2,outdoor=false,reps=6,weight=4.0,cue="Rückwärts ausfallen; im stabilen Stand drücken."),
        e("dbfront","Frontheben",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Arme kontrolliert bis Schulterhöhe heben."),
        e("dblateral","Seitheben",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Ellbogen leicht beugen, ohne Schwung heben."),
        e("dbtriceps","Trizepsstrecken liegend",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Oberarme stabil, Unterarme kontrolliert beugen."),
        e("dbpress","Schulterdrücken",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Rippen unten halten, Hanteln über Kopf drücken."),
        e("dbgorilla","Gorilla Rows",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=10,weight=4.0,cue="Hüfte beugen, Hanteln abwechselnd zum Rumpf ziehen."),
        e("dbwood","Dumbbell Wood Chop",Area.CORE,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Eine Hantel diagonal führen, Hüfte kontrolliert mitdrehen."),
        e("dbhalo","Dumbbell Halo",Area.CORE,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Eine Hantel kontrolliert um den Kopf führen."),
        e("dbdrag","Plank Dumbbell Drag",Area.CORE,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Im Handstütz Hantel unter dem Körper zur Gegenseite ziehen."),
        e("dbsuitmarch","Suitcase March",Area.CORE,s+g,"Kurzhantel 13 kg",count=1,outdoor=false,reps=null,weight=13.0,cue="Hantel seitlich halten, am Platz marschieren; Seite wechseln."),
        e("dbdead","Suitcase Deadlift",Area.LOWER,s,"Kurzhantel 13 kg",count=1,outdoor=false,reps=8,weight=13.0,cue="Hantel seitlich anheben, Rumpf nicht verdrehen."),
        e("dbsplit","Goblet Split Squat",Area.LOWER,s,"Kurzhantel 13 kg",count=1,outdoor=false,reps=6,weight=13.0,cue="Hantel vor Brust halten, beide Seiten gleich trainieren."),
        e("dbfloorone","Einarmiger Floor Press",Area.UPPER,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Rückenlage, einarmig drücken, Rumpf stabil."),
        e("barcurl","Langhantelcurl",Area.UPPER,s,"Langhantel 10 kg",count=1,outdoor=false,reps=8,weight=10.0,cue="Ellbogen am Körper halten, ohne Schwung curlen."),
        e("bargood","Langhantel Good Morning",Area.LOWER,s,"Langhantel 10 kg",count=1,outdoor=false,reps=6,weight=10.0,cue="Nur bei sicherer Ablage und beherrschter Technik, Hüfte beugen."),
        e("barfront","Langhantel Front Squat",Area.LOWER,s,"Langhantel 10 kg",count=1,outdoor=false,reps=6,weight=10.0,cue="Nur bei sicherer Aufnahme der Hantel; Ellbogen anheben."),
        e("barpress","Langhantel Strict Press",Area.UPPER,s,"Langhantel 10 kg",count=1,outdoor=false,reps=6,weight=10.0,cue="Aus stabiler Schulterposition ohne Beinschwung drücken."),
        e("bandcurl","Band Bizepscurl",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Auf dem Band stehen, Ellbogen am Körper halten."),
        e("bandrow","Band Rudern sitzend",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Band sicher um Füße führen; auf Abrutschen achten."),
        e("banddead","Band Deadlift",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Auf dem Band stehen, über Hüftstreckung aufrichten."),
        e("bandabduct","Band Hüftabduktion",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop oberhalb der Knie, kontrolliert seitlich öffnen."),
        e("bandbridge","Glute Bridge mit Band",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop über Knien, Hüfte heben und Knie stabil halten."),
        e("bandexternal","Band Außenrotation",Area.UPPER,s+r,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Ellbogen am Körper, Unterarme gegen Band öffnen."),
        e("chin","Chin-up",Area.UPPER,s+g,"Klimmzugstange",count=1,outdoor=false,reps=4,weight=null,cue="Untergriff, ohne Schwung hochziehen."),
        e("negpull","Negativ-Klimmzug",Area.UPPER,s+g,"Klimmzugstange",count=1,outdoor=false,reps=3,weight=null,cue="Sicher in obere Position gelangen, langsam absenken."),
        e("activehang","Active Hang",Area.UPPER,g,"Klimmzugstange",count=1,outdoor=false,reps=null,weight=null,cue="Schulterblätter sanft nach unten ziehen; nicht verkrampfen."),
        e("hangswitch","Hang mit Gewichtsverlagerung",Area.UPPER,g,"Klimmzugstange",count=1,outdoor=false,reps=null,weight=null,cue="Beide Hände behalten Kontakt; Last vorsichtig verlagern."),
        e("dipnegative","Negative Dips",Area.UPPER,s,"Dip-Stange",count=1,outdoor=false,reps=4,weight=null,cue="Aus sicherem Stütz langsam in schmerzfreie Tiefe absenken."),
        e("dipknees","Knieheben im Stütz",Area.CORE,s,"Dip-Stange",count=1,outdoor=false,reps=8,weight=null,cue="Schultern stabil, Knie ohne Schwung anheben."),
        e("vestpush","Liegestütz mit Gewichtsweste",Area.UPPER,s,"Gewichtsweste 10 kg (fest)",count=1,outdoor=false,reps=5,weight=10.0,cue="Weste fest schließen; nur bei sicher beherrschten normalen Liegestützen."),
        e("vestlunge","Reverse Lunge mit Gewichtsweste",Area.LOWER,s,"Gewichtsweste 10 kg (fest)",count=1,outdoor=false,reps=6,weight=10.0,cue="Stabiler Schritt, beide Seiten gleich trainieren."),
        e("rowsteady","Rudern gleichmäßig",Area.FULL,c,"Rudergerät",count=1,outdoor=false,reps=null,weight=null,cue="Gleichmäßiger Rhythmus: Beine, Rumpf, Arme; umgekehrt zurück."),
        e("rowtech","Rudertechnik locker",Area.FULL,c+r,"Rudergerät",count=1,outdoor=false,reps=null,weight=null,cue="Niedrige Schlagfrequenz, saubere Reihenfolge."),
        e("treadwalk","Laufband – zügiges Gehen",Area.LOWER,c+r,"Laufband",count=1,outdoor=false,reps=null,weight=null,cue="Tempo kontrolliert wählen, Sicherheitsclip nutzen."),
        e("ropecadence","Springseil – Grundschritt",Area.FULL,c,"Springseil",count=1,outdoor=true,reps=null,weight=null,cue="Kleine Sprünge aus Handgelenken, weich landen."),
        e("ropealternate","Springseil – Wechselschritt",Area.FULL,c,"Springseil",count=1,outdoor=true,reps=null,weight=null,cue="Abwechselnd links und rechts landen."),
        e("crawlside","Seitlicher Bear Crawl",Area.FULL,c,count=1,outdoor=true,reps=null,weight=null,cue="Knie bodennah, seitlich in kleinen Schritten bewegen."),
        e("walkoutdoor","Zügiges Gehen draußen",Area.LOWER,c+r,count=1,outdoor=true,reps=null,weight=null,cue="Gleichmäßiges Tempo auf sicherem Untergrund."),
        e("thoracic","Open Book",Area.CORE,r,count=1,outdoor=false,reps=null,weight=null,cue="Seitenlage, oberen Arm und Brustwirbelsäule aufdrehen."),
        e("catcow","Cat-Cow",Area.CORE,r,count=1,outdoor=false,reps=null,weight=null,cue="Im Vierfüßlerstand Rücken sanft runden und strecken."),
        e("wrist","Handgelenkmobilisation",Area.UPPER,r,count=1,outdoor=false,reps=null,weight=null,cue="Kleine schmerzfreie Kreise und sanfte Beugung."),
        e("hip90","90/90 Hüftwechsel",Area.LOWER,r,count=1,outdoor=false,reps=null,weight=null,cue="Sitzend beide Knie kontrolliert zur Gegenseite führen."),
        e("calfmob","Wadenmobilisation",Area.LOWER,r,count=1,outdoor=false,reps=null,weight=null,cue="Ferse am Boden, Knie langsam nach vorn bewegen."),
        e("heaven","Himmelsleiter – Technikversuch",Area.UPPER,g+p,"Himmelsleiter",outdoor=true,cue="Nur bei beherrschtem Hindernis, geeigneter Fallsicherung und voller Erholung; einzelne kontrollierte Versuche.",advanced=true),
        e("flying","Flying Monkeybar – Technikversuch",Area.UPPER,g+p,"Flying Monkeybar",outdoor=true,cue="Nur bei beherrschtem Hindernis und geeigneter Fallsicherung; kein Versuch unter Ermüdung.",advanced=true)
,
        e("prone_y","Prone Y Raise",Area.UPPER,s+r,count=1,outdoor=false,reps=8,weight=null,cue="Bauchlage, Arme in Y-Form leicht anheben, Nacken neutral.",advanced=false),
        e("prone_t","Prone T Raise",Area.UPPER,s+r,count=1,outdoor=false,reps=8,weight=null,cue="Bauchlage, Arme seitlich anheben, Schulterblätter zusammenführen.",advanced=false),
        e("prone_w","Prone W Raise",Area.UPPER,s+r,count=1,outdoor=false,reps=8,weight=null,cue="Bauchlage, Ellbogen beugen, Schulterblätter kontrolliert zurückziehen.",advanced=false),
        e("snowangel","Reverse Snow Angel",Area.UPPER,s,count=1,outdoor=false,reps=8,weight=null,cue="Bauchlage, Arme knapp über dem Boden von Hüfte nach vorn führen.",advanced=false),
        e("wallslide","Wall Slide",Area.UPPER,r,count=1,outdoor=false,reps=10,weight=null,cue="Rücken an Wand, Arme schmerzfrei nach oben gleiten lassen.",advanced=false),
        e("wallpush","Wall Push-up",Area.UPPER,s,count=1,outdoor=false,reps=12,weight=null,cue="Hände an stabiler Wand, Körper gerade zur Wand und zurück bewegen.",advanced=false),
        e("sphinxpush","Sphinx Push-up",Area.UPPER,s,count=1,outdoor=false,reps=6,weight=null,cue="Aus Unterarmstütz Ellbogen kontrolliert strecken, bei Bedarf Knie ablegen.",advanced=false),
        e("pushrotate","Liegestütz mit Rotation",Area.FULL,s,count=1,outdoor=false,reps=6,weight=null,cue="Nach Liegestütz zur Seite öffnen, Füße stabil positionieren.",advanced=false),
        e("plankjack","Plank Step Jack",Area.CORE,c,count=1,outdoor=false,reps=12,weight=null,cue="Im Stütz Füße abwechselnd seitlich ausstellen.",advanced=false),
        e("plankknee","Plank Knee Tap",Area.CORE,s,count=1,outdoor=false,reps=10,weight=null,cue="Knie abwechselnd kurz zum Boden führen, Becken stabil.",advanced=false),
        e("sidehip","Seitstütz Hüftheben",Area.CORE,s,count=1,outdoor=false,reps=8,weight=null,cue="Hüfte kontrolliert senken und heben, beide Seiten.",advanced=false),
        e("sideknee","Seitstütz Kniezug",Area.CORE,s,count=1,outdoor=false,reps=6,weight=null,cue="Im stabilen Seitstütz oberes Knie kontrolliert zum Ellbogen führen.",advanced=false),
        e("quadruped","Vierfüßler Schulterheben",Area.CORE,s+r,count=1,outdoor=false,reps=10,weight=null,cue="Im Vierfüßlerstand Schulterblätter kontrolliert auseinander und zusammen bewegen.",advanced=false),
        e("superman","Alternierender Superman",Area.CORE,s,count=1,outdoor=false,reps=10,weight=null,cue="Bauchlage, gegenüberliegenden Arm und Bein leicht anheben.",advanced=false),
        e("swimmer","Prone Swimmer",Area.CORE,s,count=1,outdoor=false,reps=8,weight=null,cue="Bauchlage, Arme langsam von vorn zur Hüfte führen.",advanced=false),
        e("leglower","Beinabsenken gebeugt",Area.CORE,s,count=1,outdoor=false,reps=8,weight=null,cue="Rückenlage, Knie gebeugt langsam absenken, Rücken am Boden.",advanced=false),
        e("heelwalk","Bridge Heel Walkout",Area.LOWER,s,count=1,outdoor=false,reps=6,weight=null,cue="Aus Brücke Fersen in kleinen Schritten vor und zurück setzen.",advanced=false),
        e("frogpump","Frog Pumps",Area.LOWER,s,count=1,outdoor=false,reps=12,weight=null,cue="Rückenlage, Fußsohlen zusammen, Hüfte kontrolliert anheben.",advanced=false),
        e("clamshell","Clamshell",Area.LOWER,s,count=1,outdoor=false,reps=12,weight=null,cue="Seitenlage, Knie beugen, oberes Knie ohne Beckendrehung öffnen.",advanced=false),
        e("sideleg","Seitliches Beinheben",Area.LOWER,s,count=1,outdoor=false,reps=10,weight=null,cue="Seitenlage, oberes Bein langsam anheben, Fuß nach vorn.",advanced=false),
        e("donkey","Donkey Kick",Area.LOWER,s,count=1,outdoor=false,reps=10,weight=null,cue="Vierfüßlerstand, gebeugtes Bein nach hinten oben führen.",advanced=false),
        e("hydrant","Fire Hydrant",Area.LOWER,s,count=1,outdoor=false,reps=10,weight=null,cue="Vierfüßlerstand, gebeugtes Knie seitlich anheben.",advanced=false),
        e("adduct","Adduktorenheben",Area.LOWER,s,count=1,outdoor=false,reps=10,weight=null,cue="Seitenlage, oberes Bein vor dem Körper abstellen, unteres anheben.",advanced=false),
        e("tibialis","Tibialis Raise",Area.LOWER,s,count=1,outdoor=false,reps=12,weight=null,cue="An stabiler Wand anlehnen und Zehen anheben.",advanced=false),
        e("squatcalf","Squat to Calf Raise",Area.LOWER,s,count=1,outdoor=false,reps=10,weight=null,cue="Kniebeuge, aufrichten und kontrolliert auf Zehenspitzen steigen.",advanced=false),
        e("curtsy","Curtsy Lunge",Area.LOWER,s,count=1,outdoor=false,reps=8,weight=null,cue="Kleinen diagonalen Rückwärtsschritt machen, Knie stabil halten.",advanced=false),
        e("clocklunge","Clock Lunge",Area.LOWER,s,count=1,outdoor=false,reps=9,weight=null,cue="Ausfallschritte nach vorn, seitlich und hinten abwechseln.",advanced=false),
        e("balance","Einbeinstand mit Armbewegung",Area.LOWER,r+s,count=1,outdoor=false,reps=null,weight=null,cue="Auf einem Bein stehen, Arme langsam bewegen; bei Bedarf abstützen.",advanced=false),
        e("fastfeet","Fast Feet",Area.LOWER,c,count=1,outdoor=false,reps=null,weight=null,cue="Kurze schnelle Schritte am Platz, Knie leicht gebeugt.",advanced=false),
        e("stepburpee","Half Burpee ohne Sprung",Area.FULL,c,count=1,outdoor=false,reps=8,weight=null,cue="Aus Stand in Stütz steigen und ohne Sprung zurück.",advanced=false),
        e("kneebox","Kniehub mit Boxbewegung",Area.FULL,c,count=1,outdoor=false,reps=null,weight=null,cue="Abwechselnd Knie anheben und diagonal locker boxen.",advanced=false),
        e("lateralstep","Seitliche Schritte mit Armzug",Area.FULL,c+r,count=1,outdoor=false,reps=null,weight=null,cue="Seitlich aussteigen und Arme kontrolliert mitführen.",advanced=false),
        e("shuttle","Shuttle Walk",Area.LOWER,c,count=1,outdoor=true,reps=null,weight=null,cue="Zwischen zwei freien Markierungen zügig gehen, kontrolliert wenden.",advanced=false),
        e("shuttlerun","Shuttle Run",Area.LOWER,c,count=1,outdoor=true,reps=null,weight=null,cue="Zwischen freien Markierungen laufen, vor Wendepunkt abbremsen.",advanced=true),
        e("skip","Skipping",Area.LOWER,c+p,count=1,outdoor=true,reps=null,weight=null,cue="Locker mit wechselndem Kniehub vorwärts federn.",advanced=false),
        e("crabreach","Crab Reach",Area.FULL,s,count=1,outdoor=false,reps=6,weight=null,cue="Aus sicherem Rückstütz Hüfte anheben und einen Arm öffnen.",advanced=true),
        e("beaststep","Beast Step",Area.FULL,c,count=1,outdoor=true,reps=null,weight=null,cue="Im niedrigen Vierfüßlerstand kleine Schritte nach vorn und zurück.",advanced=false),
        e("standingcross","Standing Cross Crunch",Area.CORE,s+c,count=1,outdoor=false,reps=12,weight=null,cue="Im Stand Knie zur gegenüberliegenden Hand führen.",advanced=false),
        e("dbzottman","Zottman Curl",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Mit Untergriff curlen, oben drehen und im Obergriff absenken.",advanced=false),
        e("dbreversecurl","Reverse Curl",Area.UPPER,s+g,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Handrücken oben, Handgelenke neutral halten.",advanced=false),
        e("dbsqueeze","Squeeze Floor Press",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Hanteln in Rückenlage nahe zusammen kontrolliert drücken.",advanced=false),
        e("dbpullover","Floor Pullover",Area.UPPER,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Eine Hantel beidhändig kontrolliert hinter den Kopf führen, schmerzfreie Tiefe.",advanced=false),
        e("dbkickback","Triceps Kickback",Area.UPPER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Oberkörper leicht vorbeugen, Ellbogen am Rumpf halten und strecken.",advanced=false),
        e("dbwrist","Handgelenkcurl",Area.UPPER,g,"Kurzhantel 4 kg",count=1,outdoor=true,reps=8,weight=4.0,cue="Unterarm stabil ablegen, nur schmerzfreie leichte Bewegung.",advanced=true),
        e("dbfrontsquat","Dumbbell Front Squat",Area.LOWER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=10,weight=4.0,cue="Hanteln auf Schulterhöhe halten und kontrolliert beugen.",advanced=false),
        e("dbrdl","Dumbbell Romanian Deadlift",Area.LOWER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=10,weight=4.0,cue="Hüfte nach hinten, Hanteln nah an den Beinen führen.",advanced=false),
        e("dblunge","Dumbbell Reverse Lunge",Area.LOWER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=8,weight=4.0,cue="Hanteln seitlich, kontrolliert rückwärts ausfallen.",advanced=false),
        e("dbcalf","Dumbbell Calf Raise",Area.LOWER,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=12,weight=4.0,cue="Hanteln seitlich halten, Fersen ohne Schwung heben.",advanced=false),
        e("dbfarmer","Farmer Hold",Area.UPPER,g+s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=null,weight=4.0,cue="Beide Hanteln seitlich halten, aufrecht bleiben.",advanced=false),
        e("dbrack","Front Rack Hold",Area.CORE,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=null,weight=4.0,cue="Hanteln stabil vor Schultern halten, ruhig atmen.",advanced=false),
        e("dbmarch","Front Rack March",Area.CORE,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=null,weight=4.0,cue="Hanteln vor Schultern, abwechselnd Knie anheben.",advanced=false),
        e("dbdeadbug","Dead Bug mit Hantel",Area.CORE,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Eine Hantel beidhändig über Brust halten, Beine abwechselnd strecken.",advanced=false),
        e("dbchoplow","Low to High Chop",Area.CORE,s,"Kurzhantel 4 kg",count=1,outdoor=false,reps=8,weight=4.0,cue="Hantel diagonal von Hüfte zur gegenüberliegenden Schulter führen.",advanced=false),
        e("dbcleanonly","Dumbbell Hang Clean",Area.FULL,s,"Kurzhantel 4 kg",count=2,outdoor=false,reps=6,weight=4.0,cue="Aus leichter Hüftbeuge kontrolliert zur Schulter umsetzen.",advanced=true),
        e("dbsnatch","Einarmiger Dumbbell Snatch",Area.FULL,p,"Kurzhantel 4 kg",count=1,outdoor=false,reps=4,weight=4.0,cue="Nur mit erlernter Technik, Hantel körpernah nach oben führen.",advanced=true),
        e("dbdevil","Devil Press – Standvariante",Area.FULL,s+c,"Kurzhantel 4 kg",count=2,outdoor=false,reps=5,weight=4.0,cue="Stütz am Boden ohne Hanteln, aufstehen und Hanteln kontrolliert umsetzen und drücken.",advanced=true),
        e("dbswing","Dumbbell Swing",Area.FULL,p,"Kurzhantel 13 kg",count=1,outdoor=false,reps=6,weight=13.0,cue="Nur bei sicherem Griff und erlernter Hüftstrecktechnik.",advanced=true),
        e("dbsumo","Sumo Deadlift mit Kurzhantel",Area.LOWER,s,"Kurzhantel 13 kg",count=1,outdoor=false,reps=8,weight=13.0,cue="Breiter Stand, Hantel sicher beidhändig zwischen den Beinen anheben.",advanced=false),
        e("dbsuitstep","Suitcase Step-back",Area.LOWER,s,"Kurzhantel 13 kg",count=1,outdoor=false,reps=6,weight=13.0,cue="Einseitig Hantel halten, rückwärts ausfallen; Seiten wechseln.",advanced=false),
        e("dbrowhold","Ruder-Halteposition",Area.UPPER,s+g,"Kurzhantel 13 kg",count=1,outdoor=false,reps=null,weight=13.0,cue="Hantel in stabiler Ruderposition kurz halten, Seite wechseln.",advanced=false),
        e("dbfrontcarry","Goblet Hold",Area.CORE,s,"Kurzhantel 13 kg",count=1,outdoor=false,reps=null,weight=13.0,cue="Hantel beidhändig vor Brust halten, ruhig atmen.",advanced=false),
        e("barfloor","Langhantel Floor Press",Area.UPPER,s,"Langhantel 10 kg",count=1,outdoor=false,reps=6,weight=10.0,cue="Nur wenn sichere Aufnahme und Ablage am Boden möglich sind.",advanced=true),
        e("barsumo","Langhantel Sumo Deadlift",Area.LOWER,s,"Langhantel 10 kg",count=1,outdoor=false,reps=8,weight=10.0,cue="Breiter Stand, Hüfte und Knie kontrolliert strecken.",advanced=false),
        e("barreverse","Langhantel Reverse Curl",Area.UPPER,s+g,"Langhantel 10 kg",count=1,outdoor=false,reps=6,weight=10.0,cue="Obergriff, Ellbogen ruhig, nur bei geeignetem Widerstand.",advanced=false),
        e("barhold","Langhantel Halten",Area.UPPER,g,"Langhantel 10 kg",count=1,outdoor=false,reps=null,weight=10.0,cue="Aufrecht mit Stange vor Oberschenkeln stehen.",advanced=false),
        e("barshrug","Langhantel Shrugs",Area.UPPER,s+g,"Langhantel 10 kg",count=1,outdoor=false,reps=10,weight=10.0,cue="Schultern kontrolliert nach oben ziehen und senken.",advanced=false),
        e("bandpress","Band Chest Press",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop um oberen Rücken, Enden nach vorn drücken; Band prüfen.",advanced=false),
        e("bandtriceps","Band Triceps Press",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Band mit Gegenhand sicher fixieren, arbeitenden Ellbogen strecken.",advanced=false),
        e("bandfront","Band Front Raise",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Auf Loop stehen und Arme bis Schulterhöhe führen.",advanced=false),
        e("bandlat","Band Lateral Raise",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=8,weight=null,cue="Auf Loop stehen, Arme seitlich kontrolliert anheben.",advanced=false),
        e("bandgood","Band Good Morning",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop unter Füßen und sicher über Schultern, Hüfte beugen.",advanced=true),
        e("bandsquat","Band Squat",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop oberhalb der Knie, Knie kontrolliert ausrichten.",advanced=false),
        e("bandclam","Band Clamshell",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop oberhalb der Knie, oberes Knie seitlich öffnen.",advanced=false),
        e("bandkick","Band Donkey Kick",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=8,weight=null,cue="Loop oberhalb der Knie, gebeugtes Bein nach hinten führen.",advanced=false),
        e("bandmarch","Band March",Area.LOWER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=10,weight=null,cue="Loop um Oberschenkel, abwechselnd Knie kontrolliert anheben.",advanced=false),
        e("bandpullhigh","Band Diagonal Pull-apart",Area.UPPER,s,"Geschlossenes Resistance-Band",count=1,outdoor=false,reps=8,weight=null,cue="Band diagonal öffnen, Richtung wechseln.",advanced=false),
        e("hangingmarch","Hanging March",Area.CORE,s+g,"Klimmzugstange",count=1,outdoor=false,reps=8,weight=null,cue="Im stabilen Hang Knie abwechselnd anheben.",advanced=false),
        e("hangleg","Hanging Leg Raise",Area.CORE,s,"Klimmzugstange",count=1,outdoor=false,reps=5,weight=null,cue="Beine ohne Schwung anheben, nur bei sicherer Hangtechnik.",advanced=true),
        e("dipshrug","Scapular Dip",Area.UPPER,s,"Dip-Stange",count=1,outdoor=false,reps=8,weight=null,cue="Im Stütz Schulterblätter kontrolliert heben und senken.",advanced=false),
        e("dipleg","Stütz Beinheben",Area.CORE,s,"Dip-Stange",count=1,outdoor=false,reps=6,weight=null,cue="Beine im sicheren Stütz kontrolliert anheben.",advanced=true),
        e("vestmarch","Marschieren mit Gewichtsweste",Area.LOWER,c,"Gewichtsweste 10 kg (fest)",count=1,outdoor=false,reps=null,weight=10.0,cue="Nur bei verträglicher Zusatzlast, ohne Sprünge.",advanced=true),
        e("vestbridge","Glute Bridge mit Gewichtsweste",Area.LOWER,s,"Gewichtsweste 10 kg (fest)",count=1,outdoor=false,reps=8,weight=10.0,cue="Weste sicher schließen, kontrolliert Hüfte heben.",advanced=true),
        e("cuffleg","Beinstrecken mit Manschette",Area.LOWER,s,"Gewichtsmanschette 3 kg",count=1,outdoor=false,reps=8,weight=3.0,cue="Sitzend Bein langsam strecken; nur bei verträglicher Last.",advanced=true),
        e("cuffside","Seitliches Beinheben mit Manschette",Area.LOWER,s,"Gewichtsmanschette 3 kg",count=1,outdoor=false,reps=8,weight=3.0,cue="Seitenlage, Bein langsam heben; nur bei verträglicher Last.",advanced=true),
        e("cuffcurl","Beinbeugen mit Manschette",Area.LOWER,s,"Gewichtsmanschette 3 kg",count=1,outdoor=false,reps=8,weight=3.0,cue="Bauchlage, Knie langsam beugen; nur bei verträglicher Last.",advanced=true),
        e("ropeboxer","Springseil Boxer Step",Area.FULL,c,"Springseil",count=1,outdoor=true,reps=null,weight=null,cue="Gewicht abwechselnd auf beide Füße verlagern.",advanced=false),
        e("ropefront","Springseil Vor-Rück-Sprünge",Area.LOWER,c,"Springseil",count=1,outdoor=true,reps=null,weight=null,cue="Kleine Vor-Rück-Sprünge, ausreichend freie Fläche.",advanced=true),
        e("rowlegs","Rudern – Beinbetonte Technik",Area.FULL,c+r,"Rudergerät",count=1,outdoor=false,reps=null,weight=null,cue="Arme zunächst gestreckt, Beinantrieb kontrolliert üben.",advanced=false),
        e("treadincline","Laufband – Steigungsgehen",Area.LOWER,c,"Laufband",count=1,outdoor=false,reps=null,weight=null,cue="Nur bei vorhandener Steigungsfunktion, moderates Tempo.",advanced=true),
        e("ringhold","Ninja Rings – unterstütztes Halten",Area.UPPER,g,"Ninja Rings",count=1,outdoor=true,reps=null,weight=null,cue="Füße bei Bedarf sicher abstützen; Ringe stabil greifen.",advanced=false),
        e("wheelhold","Ninja Wheels – unterstütztes Halten",Area.UPPER,g,"Ninja Wheels",count=1,outdoor=true,reps=null,weight=null,cue="Nur bei sicherem Stand oder geeigneter Fallsicherung greifen.",advanced=false),
        e("monkeyhold","Monkeybars – kurzer Hang",Area.UPPER,g,"Monkeybars",count=1,outdoor=true,reps=null,weight=null,cue="Sicher erreichbar greifen, kontrolliert absteigen.",advanced=false),
        e("cargofoot","Cargo Net – Fußtechnik",Area.FULL,g,"Cargo Net",count=1,outdoor=true,reps=null,weight=null,cue="In Bodennähe kontrollierte Fußpositionen üben.",advanced=false),
        e("rotatehold","Rotierende Stange – Griffposition",Area.UPPER,g,"Rotierende Stange",count=1,outdoor=true,reps=null,weight=null,cue="Mit sicherer Fußunterstützung Griffposition kontrollieren.",advanced=false),
        e("anklecircles","Sprunggelenkkreise",Area.LOWER,r,count=1,outdoor=false,reps=null,weight=null,cue="Fuß langsam in beide Richtungen kreisen.",advanced=false),
        e("neckturn","Sanfte Halsrotation",Area.UPPER,r,count=1,outdoor=false,reps=null,weight=null,cue="Kopf langsam schmerzfrei nach links und rechts drehen.",advanced=false),
        e("wallchest","Brustmobilisation an Wand",Area.UPPER,r,count=1,outdoor=false,reps=null,weight=null,cue="Unterarm an Wand, Rumpf sanft wegdrehen.",advanced=false),
        e("hipflex","Hüftbeugermobilisation",Area.LOWER,r,count=1,outdoor=false,reps=null,weight=null,cue="Halbkniestand, Becken leicht nach hinten kippen.",advanced=false),
        e("hamstring","Dynamische Beinrückseitenmobilisation",Area.LOWER,r,count=1,outdoor=false,reps=null,weight=null,cue="Ferse vorn aufsetzen, Hüfte leicht nach hinten bewegen.",advanced=false),
        e("childpose","Child Pose",Area.CORE,r,count=1,outdoor=false,reps=null,weight=null,cue="Aus Kniestand Hüfte Richtung Fersen, ruhig atmen.",advanced=false),
        e("threadneedle","Thread the Needle",Area.CORE,r,count=1,outdoor=false,reps=null,weight=null,cue="Im Vierfüßlerstand Arm unter dem Körper hindurchführen.",advanced=false)
,
        e("kbdead","Kettlebell Deadlift",Area.LOWER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=8,weight=20.0,cue="Kettlebell zwischen den Füßen, Hüfte nach hinten, Rücken neutral, über Beine und Hüfte aufrichten.",advanced=false),
        e("kbsumo","Kettlebell Sumo Deadlift",Area.LOWER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=8,weight=20.0,cue="Breiter Stand, Kettlebell beidhändig zwischen den Beinen heben, Knie folgen Fußrichtung.",advanced=false),
        e("kbgoblet","Kettlebell Goblet Squat",Area.LOWER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=6,weight=20.0,cue="Kettlebell sicher an den Hörnern vor Brust halten, kontrolliert beugen und aufrichten.",advanced=true),
        e("kbrow","Einarmiges Kettlebell-Rudern",Area.UPPER,s+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=6,weight=20.0,cue="Stabiler Stand, freie Hand am Oberschenkel abstützen, Gewicht zum Rumpf ziehen; Seite wechseln.",advanced=true),
        e("kbswing","Kettlebell Swing beidhändig",Area.FULL,p+c,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=8,weight=20.0,cue="Nur mit beherrschter Hüftstrecktechnik und ausreichender freier Fläche; nicht mit den Armen heben.",advanced=true),
        e("kbswingone","Kettlebell Swing einarmig",Area.FULL,p+c+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=5,weight=20.0,cue="Nur bei sicher beherrschtem beidhändigem Swing und geeignetem Gewicht; Seiten getrennt trainieren.",advanced=true),
        e("kbclean","Kettlebell Clean",Area.FULL,s+p,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=4,weight=20.0,cue="Nur mit erlernter Technik; Kettlebell kontrolliert in Rackposition führen, nicht auf Unterarm schlagen lassen.",advanced=true),
        e("kbcleanpress","Kettlebell Clean to Press",Area.FULL,s+p,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=4,weight=20.0,cue="Nur bei sicher beherrschtem Clean und Überkopfdrücken mit dieser Last; jede Seite einzeln.",advanced=true),
        e("kbsnatch","Kettlebell Snatch",Area.FULL,p+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=4,weight=20.0,cue="Nur bei erlernter Snatch-Technik und sicherem Überkopfhalt mit dieser Last.",advanced=true),
        e("kbtgu","Turkish Get-up",Area.FULL,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=1,weight=20.0,cue="Bewegungsfolge zuerst ohne Gewicht lernen; 20 kg nur bei sicher beherrschter Technik und geeignetem Kraftniveau.",advanced=true),
        e("kbcarry","Kettlebell Suitcase Carry",Area.CORE,s+g,StarterEquipment.KETTLEBELL_NAME,outdoor=true,reps=null,weight=20.0,cue="Kettlebell seitlich tragen, aufrecht bleiben, freie Strecke und kontrollierten Seitenwechsel sicherstellen.",advanced=true),
        e("kbhold","Kettlebell Suitcase Hold",Area.CORE,s+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=null,weight=20.0,cue="Einseitig neben dem Körper halten, nicht zur Seite neigen, nach kurzer Zeit Seite wechseln.",advanced=true),
        e("kbrack","Kettlebell Front Rack Hold",Area.CORE,s+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=null,weight=20.0,cue="Nur bei sicherer Aufnahme der Kettlebell; Unterarm und Rumpf stabil, Seiten wechseln.",advanced=true),
        e("kbhalo","Kettlebell Halo",Area.UPPER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=5,weight=20.0,cue="20 kg nur bei sicherer Technik und verträglicher Last; Gewicht kontrolliert nahe am Kopf führen.",advanced=true),
        e("kbpress","Einarmiges Kettlebell-Schulterdrücken",Area.UPPER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=4,weight=20.0,cue="Nur bei sicher beherrschter Rackposition und Überkopfbewegung mit dieser Last.",advanced=true),
        e("kbrdl","Kettlebell Romanian Deadlift",Area.LOWER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=8,weight=20.0,cue="Kettlebell beidhändig körpernah halten, Hüfte nach hinten schieben und kontrolliert strecken.",advanced=false),
        e("kbgobhold","Kettlebell Goblet Hold",Area.CORE,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=null,weight=20.0,cue="Kettlebell sicher vor der Brust halten und ruhig atmen; nur bei verträglicher Last.",advanced=true),
        e("kbsplit","Kettlebell Goblet Split Squat",Area.LOWER,s,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=5,weight=20.0,cue="Kettlebell vor der Brust halten; stabiler versetzter Stand, Seiten getrennt trainieren.",advanced=true),
        e("kbmarch","Kettlebell Suitcase March",Area.CORE,s+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=null,weight=20.0,cue="Einseitig halten, langsam am Platz marschieren, Becken stabil; Seiten wechseln.",advanced=true),
        e("kboffsetdead","Kettlebell Suitcase Deadlift",Area.LOWER,s+g,StarterEquipment.KETTLEBELL_NAME,outdoor=false,reps=6,weight=20.0,cue="Kettlebell neben dem Körper anheben, Rumpf gegen seitliches Kippen stabilisieren.",advanced=true),
        e("kbfarmer","Kettlebell Farmer Carry – einseitig",Area.UPPER,g,StarterEquipment.KETTLEBELL_NAME,outdoor=true,reps=null,weight=20.0,cue="Mit einer Kettlebell auf freier Strecke gehen, aufrecht bleiben, Seite wechseln.",advanced=true)
    ) + (150..300 step 50).map { lbs ->
        e("gripper_$lbs","Griffkrafttrainer $lbs lbs",Area.UPPER,g,"Griffkrafttrainer $lbs lbs",reps=3,cue="Nur einen bereits sicher beherrschten Widerstand verwenden; beide Hände getrennt trainieren.",advanced=true)
    }
    // Explicitly described technique variants inherit equipment and location constraints.
    private val techniques=listOf(
        Triple("pushup","Tempo 3-1-1","Drei Sekunden absenken, eine Sekunde halten, kontrolliert hochdrücken."),
        Triple("pushup","Pause unten","Kurz knapp über dem Boden halten, dann hochdrücken."),
        Triple("pushup","Breiter Handstand","Hände etwas breiter als Schulterbreite setzen; Ellbogen nicht extrem ausstellen."),
        Triple("pushup","Halbe Wiederholung zusätzlich","Absenken, halb hoch, wieder absenken, vollständig hochdrücken."),
        Triple("squat","Tempo 3-1-1","Drei Sekunden absenken, kurz halten, aufrichten."),
        Triple("squat","Pause unten","In schmerzfreier Tiefe kurz stabil halten."),
        Triple("squat","1,5 Wiederholungen","Tief, halb aufrichten, erneut tief, vollständig aufrichten."),
        Triple("split","Tempo","Langsam absenken, beide Seiten gleichmäßig trainieren."),
        Triple("split","Pause unten","In stabiler unterer Position kurz halten."),
        Triple("reverse_lunge","Tempo","Rückwärtigen Schritt langsam und kontrolliert ausführen."),
        Triple("side_lunge","Pause","In der seitlichen Position kurz halten."),
        Triple("bridge","Pause oben","Oben Gesäß anspannen und zwei Sekunden halten."),
        Triple("bridge","Langsames Absenken","Becken über drei Sekunden absenken."),
        Triple("single_bridge","Pause oben","Pro Seite oben zwei Sekunden halten."),
        Triple("calf","Tempo","Langsam absenken und ohne Schwung anheben."),
        Triple("calf","Einbeinig","Mit leichter Abstützung auf einem Bein anheben."),
        Triple("plank","Schulterbreite Füße","Füße etwas breiter für stabilen Rumpf."),
        Triple("plank","Enger Fußstand","Füße zusammen, Rumpf kontrolliert stabilisieren."),
        Triple("side_plank","Knie abgestützt","Unteres Knie ablegen, Hüfte gestreckt halten."),
        Triple("side_plank","Oberer Arm nach oben","Oberen Arm senkrecht strecken; Schulter stabil halten."),
        Triple("deadbug","Nur Beine","Arme ruhig halten, Beine abwechselnd strecken."),
        Triple("deadbug","Diagonal mit Pause","Gegenüberliegenden Arm und Bein strecken, kurz halten."),
        Triple("bird_dog","Pause","Diagonal strecken und zwei Sekunden halten."),
        Triple("hollow","Knie gebeugt","Knie anwinkeln und unteren Rücken am Boden halten."),
        Triple("reverse_crunch","Tempo","Becken langsam anheben und absenken."),
        Triple("mountain","Cross-body","Knie abwechselnd zur gegenüberliegenden Seite führen."),
        Triple("mountain","Kontrolliert","Knie langsam nach vorn ziehen, kein Springen."),
        Triple("shoulder_tap","Pause","Hand kurz von Schulter lösen, Becken stabil halten."),
        Triple("burpee","Step-back ohne Sprung","Einzeln in den Stütz steigen und kontrolliert aufrichten."),
        Triple("march","Armzug","Arme bewusst gegengleich führen."),
        Triple("shadow","Jab-Cross","Gerade Schläge locker abwechseln, Ellbogen nicht durchschlagen."),
        Triple("shadow","Ausweichschritte","Kleine kontrollierte Seitenschritte mit lockeren Schlägen."),
        Triple("bear","Rückwärts","Langsam rückwärts krabbeln, ausreichend Platz prüfen."),
        Triple("crab","Seitwärts","Seitlich krabbeln, Schultern nur schmerzfrei belasten."),
        Triple("run","Lockerer Dauerlauf","Gleichmäßiges, gesprächsfähiges Tempo."),
        Triple("rower","Technikfokus","Bein-Rumpf-Arm-Sequenz bewusst kontrollieren."),
        Triple("treadmill","Gleichmäßiger Lauf","Individuell vertrautes Tempo, Sicherheitsclip verwenden."),
        Triple("pullup","Tempo","Langsam absenken, ohne Schwung ziehen."),
        Triple("pullup","Pause oben","Obere Position kurz kontrolliert halten."),
        Triple("hang","Untergriff","Nur schmerzfreie Griffposition; Füße bei Bedarf abstützen."),
        Triple("hang","Schulteraktivierung","Schultern sanft aktivieren, nicht bis zum Griffversagen."),
        Triple("knee_raise","Seitlich","Knie abwechselnd leicht seitlich anheben."),
        Triple("dip","Tempo","Langsam in individuell schmerzfreie Tiefe absenken."),
        Triple("curlpress","Alternierend","Jeweils eine Seite curlen und drücken, Rumpf stabil."),
        Triple("curl","Alternierend","Hanteln abwechselnd curlen, Ellbogen ruhig."),
        Triple("floorpress","Pause unten","Oberarme kurz am Boden absetzen, kontrolliert drücken."),
        Triple("thruster","Pause in Kniebeuge","Kniebeuge kurz halten, dann kontrolliert aufrichten und drücken."),
        Triple("goblet","Tempo","Drei Sekunden absenken, ohne Schwung aufrichten."),
        Triple("goblet","Pause unten","Hantel nah an der Brust; unten kurz halten."),
        Triple("row","Pause oben","Hantel zum Rumpf ziehen, Schulterblatt kurz halten."),
        Triple("row","Tempo","Hantel langsam absenken, Rumpf neutral halten."),
        Triple("suitcase","Seitenwechsel","Nach halber Zeit die Seite wechseln."),
        Triple("rdl","Tempo","Hüfte langsam nach hinten führen, Hantel körpernah."),
        Triple("barrow","Pause oben","Stange zum Rumpf ziehen und kurz halten."),
        Triple("bandpull","Pause","Band auf Brusthöhe auseinanderziehen, kurz halten."),
        Triple("bandwalk","Vorwärts-diagonal","Kleine diagonale Schritte, Knie stabil halten."),
        Triple("bandcurl","Tempo","Band kontrolliert ablassen, Spannung halten."),
        Triple("bandbridge","Pause oben","Oben Hüfte und Knie stabil halten."),
        Triple("chin","Tempo","Untergriff, langsam absenken."),
        Triple("rings","Einzelner Griffwechsel","Nur einen kontrollierten Griffwechsel ausführen und sicher absteigen."),
        Triple("wheels","Einzelner Wechsel","Ein Rad kontrolliert greifen, sicher absteigen."),
        Triple("monkey","Kurzer Teilabschnitt","Wenige bekannte Griffe mit sicherem Abstieg."),
        Triple("ascending","Kurzer Teilabschnitt","Wenige vertraute Griffe bergauf, nicht bis zur Ermüdung."),
        Triple("cargo","Kurzer Aufstieg","Nur in vertrauter Höhe mit sicherem Abstieg."),
        Triple("mobshoulder","Schulterkreise","Langsam vorwärts und rückwärts kreisen."),
        Triple("mobhip","Hüftkreise","Kleine kontrollierte Kreise in beide Richtungen."),
        Triple("mobankle","Knie nach vorn","Ferse am Boden, Knie sanft über Fuß führen."),
        Triple("mobspine","Rotation im Sitzen","Brustwirbelsäule sanft drehen, Becken stabil.")
    )
    val exercises=baseExercises+techniques.mapIndexed{index,(key,name,cue)->
        val base=baseExercises.first{it.key==key}
        base.copy(key="${key}_tech_${index}",name="${base.name} – $name",cue=cue,
            reps=base.reps?.let{maxOf(1,it*2/3)},
            advanced=base.advanced || key in setOf("pullup","chin","dip","rings","wheels","monkey","ascending","cargo"))
    }

}
object Generator {
    /** A replacement must preserve the requested focus, movement area and equipment constraints. */
    fun alternatives(plan:WorkoutPlan, index:Int, equipment:List<Equipment>):List<Exercise> {
        val step=plan.steps.getOrNull(index) ?: return emptyList()
        if(step.rest || step.exercise.key in setOf("warm","cool")) return emptyList()
        val available=equipment.filter { it.location==plan.location || it.location==TrainingLocation.BOTH }
        val used=plan.steps.map { it.exercise.key }.toSet()
        return Catalog.exercises.filter { ex ->
            ex.key!=step.exercise.key && ex.area==step.exercise.area &&
            plan.focus in ex.focuses && (ex.reps==null)==(step.reps==null) &&
            !TrainingProfile.requiresApproval(ex) &&
            (!ex.outdoor || plan.location==TrainingLocation.OUTDOOR) &&
            (ex.equipment==null || available.filter { it.name==ex.equipment }.sumOf { it.quantity }>=ex.count)
        }.sortedWith(compareBy<Exercise> { it.key in used }.thenBy { it.name })
    }
    fun replace(plan:WorkoutPlan,index:Int,replacement:Exercise,equipment:List<Equipment>):WorkoutPlan {
        if(replacement !in alternatives(plan,index,equipment)) return plan
        val old=plan.steps[index]
        val reps=replacement.reps?.let { if(plan.effort==Effort.EASY) maxOf(1,it*2/3) else it }
        return plan.copy(steps=plan.steps.mapIndexed { i,step ->
            if(i==index) old.copy(exercise=replacement,reps=reps) else step
        })
    }

    fun create(focus:Focus,area:Area,minutes:Int,location:TrainingLocation,effort:Effort,equipment:List<Equipment>,random:Random=Random.Default,allowAdvanced:Boolean=false,recovery:RecoverySnapshot?=null,history:List<CompletedSet> = emptyList(),approved:Set<String> = emptySet(),form:DailyForm=DailyForm.NORMAL,benchmarks:List<PerformanceResult> = emptyList()):WorkoutPlan? {
        require(minutes in 15..90 && location!=TrainingLocation.BOTH)
        val available=equipment.filter { it.location==location || it.location==TrainingLocation.BOTH }
        val pool=Catalog.exercises.filter { ex ->
            (allowAdvanced || TrainingProfile.eligible(ex,approved,form)) && focus in ex.focuses && (area==Area.FULL || ex.area==area) &&
            (!ex.outdoor || location==TrainingLocation.OUTDOOR) &&
            (ex.equipment==null || available.filter { it.name==ex.equipment }.sumOf { it.quantity }>=ex.count)
        }
        if(pool.isEmpty()) return null
        val warm=if(minutes<=15) 120 else 300
        val cool=if(minutes<=15) 120 else 180
        val steps=mutableListOf(WorkoutStep(Exercise("warm","Aufwärmen: lockere Bewegung und Mobilisation",Area.FULL,setOf(focus)),warm))
        var remaining=minutes*60-warm-cool
        val work=when(focus){Focus.POWER->20;Focus.STRENGTH->40;Focus.CARDIO->120;else->45}
        val pause=when(focus){Focus.POWER->100;Focus.STRENGTH->110;Focus.CARDIO->30;else->when(effort){Effort.EASY->45;Effort.MEDIUM->30;Effort.HARD->20}}
        val eligible=pool.filter{(allowAdvanced || TrainingProfile.eligible(it,approved,form)) && TrainingProfile.benchmarkCap(it,it.reps,benchmarks)!=0}
        val candidates=if(recovery!=null && focus!=Focus.RECOVERY) eligible.filter{recovery.score(it)>=60} else eligible
        if(candidates.isEmpty()) return null
        val distinctFamilies=candidates.shuffled(random).sortedByDescending{if(focus==Focus.RECOVERY) 0 else (recovery?.score(it) ?: 100)/10}.distinctBy { it.key.substringBefore("_tech_") }
        val chosen=if(area==Area.FULL) {
            val groups=distinctFamilies.groupBy { it.area }.values.map { it.toMutableList() }.toMutableList()
            buildList { while(size<8 && groups.any { it.isNotEmpty() }) groups.forEach { if(size<8 && it.isNotEmpty()) add(it.removeAt(0)) } }
        } else distinctFamilies.take(8)
        var i=0
        while(remaining>=work+pause){
            val ex=chosen[i++%chosen.size]
            val reps=TrainingProfile.benchmarkCap(ex,Progression.repetitions(ex,effort,history),benchmarks)
            val duration=Progression.duration(ex,work,effort,history)
            if(remaining<duration+pause)break
            val availableWeights=available.filter{it.name==ex.equipment && it.quantity>=ex.count}.mapNotNull{it.weightKg}
            val adjusted=ex.copy(weight=Progression.weight(ex,availableWeights,effort,history))
            steps.add(WorkoutStep(adjusted,duration,reps))
            steps.add(WorkoutStep(Exercise("rest","Pause",Area.FULL,emptySet()),pause,rest=true))
            remaining-=duration+pause
        }
        if(remaining>0) steps.add(WorkoutStep(Exercise("transition","Lockere Bewegung / Erholung",Area.FULL,emptySet()),remaining,rest=true))
        steps.add(WorkoutStep(Exercise("cool","Cooldown: locker bewegen",Area.FULL,setOf(focus)),cool))
        return WorkoutPlan(focus,area,minutes,location,effort,steps)
    }
}
