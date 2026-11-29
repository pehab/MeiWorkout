package de.pehab.meiworkout

import de.pehab.meiworkout.data.*
import kotlin.math.roundToInt

enum class Muscle(val label:String,val recoveryHours:Int){
    CHEST("Brust",48), BACK("Rücken",48), SHOULDERS("Schultern",48),
    BICEPS("Bizeps",48), TRICEPS("Trizeps",48), GRIP("Unterarme / Griffkraft",48),
    CORE("Rumpf",36), QUADS("Oberschenkel vorn",48), HAMSTRINGS("Oberschenkel hinten",48),
    GLUTES("Gesäß",48), CALVES("Waden",36), CARDIO("Herz-Kreislauf",24)
}

/** Relative training-load estimates, not a physiological recovery measurement. */
object MuscleMap {
    private val groups=listOf(
        setOf(Muscle.HAMSTRINGS,Muscle.GLUTES,Muscle.BACK,Muscle.GRIP) to "kbdead kbsumo kbrdl kboffsetdead kbswing kbswingone",
        setOf(Muscle.QUADS,Muscle.GLUTES,Muscle.CORE) to "kbgoblet kbsplit",
        setOf(Muscle.BACK,Muscle.BICEPS,Muscle.GRIP) to "kbrow",
        setOf(Muscle.GLUTES,Muscle.HAMSTRINGS,Muscle.SHOULDERS,Muscle.CORE,Muscle.GRIP) to "kbclean kbcleanpress kbsnatch kbtgu",
        setOf(Muscle.CORE,Muscle.GRIP) to "kbcarry kbhold kbrack kbgobhold kbmarch kbfarmer",
        setOf(Muscle.SHOULDERS,Muscle.TRICEPS,Muscle.CORE) to "kbpress kbhalo kbcleanpress",
        setOf(Muscle.CHEST,Muscle.TRICEPS,Muscle.SHOULDERS) to "pushup diamond slowpush kneepush archer hindu wallpush sphinxpush pushrotate fast_push dip dipnegative dipshrug floorpress dbfloorone dbsqueeze bandpress barfloor",
        setOf(Muscle.BACK,Muscle.BICEPS,Muscle.GRIP) to "pullup chin negpull scap_pull row barrow dbgorilla dbrowhold bandrow rings wheels monkey ascending infinite heaven flying cargo ringhold wheelhold monkeyhold cargofoot",
        setOf(Muscle.GRIP,Muscle.SHOULDERS) to "hang activehang hangswitch rotate rotatehold support ringhold wheelhold barhold dbfarmer gripper gripper_150 gripper_200 gripper_250 gripper_300",
        setOf(Muscle.BICEPS,Muscle.GRIP) to "curl barcurl dbzottman dbreversecurl barreverse bandcurl dbwrist",
        setOf(Muscle.SHOULDERS,Muscle.TRICEPS) to "pike dbpress barpress dbfront dblateral bandfront bandlat dbhalo",
        setOf(Muscle.TRICEPS) to "dbtriceps dbkickback bandtriceps",
        setOf(Muscle.BACK,Muscle.SHOULDERS) to "bandpull bandpullhigh bandexternal prone_y prone_t prone_w snowangel swimmer barshrug dbpullover",
        setOf(Muscle.QUADS,Muscle.GLUTES) to "squat split reverse_lunge side_lunge cossack squatpulse stepback goblet dbsplit dbfrontsquat dblunge dbsuitstep barfront vestsquat vestlunge bandsquat curtsy clocklunge wall_sit",
        setOf(Muscle.HAMSTRINGS,Muscle.GLUTES,Muscle.BACK) to "rdl dbrdl goodmorning bargood bandgood singlehinge dbdead dbsumo barsumo banddead",
        setOf(Muscle.GLUTES,Muscle.HAMSTRINGS) to "bridge single_bridge bandbridge heelwalk frogpump vestbridge",
        setOf(Muscle.GLUTES) to "bandwalk bandabduct clamshell bandclam sideleg donkey hydrant bandkick cuffside",
        setOf(Muscle.QUADS) to "cuffleg bandmarch",
        setOf(Muscle.HAMSTRINGS) to "cuffcurl",
        setOf(Muscle.CALVES) to "calf dbcalf tibialis",
        setOf(Muscle.CORE,Muscle.SHOULDERS) to "plank side_plank commando plankreach shoulder_tap bearhold plankjack plankknee sidehip sideknee dbdrag",
        setOf(Muscle.CORE) to "deadbug bird_dog hollow reverse_crunch heel bicycle vup leglower dbdeadbug dbwood dbchoplow standingcross",
        setOf(Muscle.CORE,Muscle.GRIP) to "suitcase dbsuitmarch dbrack dbmarch dbfrontcarry knee_raise hangingmarch hangleg dipknees dipleg",
        setOf(Muscle.CARDIO,Muscle.QUADS,Muscle.CALVES) to "run treadwalk treadmill treadincline march high_knee sprintmarch fastfeet rope ropecadence ropealternate ropeboxer ropefront walkoutdoor shuttle shuttlerun skip vestmarch",
        setOf(Muscle.CARDIO,Muscle.BACK,Muscle.QUADS) to "rower rowsteady rowtech rowlegs",
        setOf(Muscle.BICEPS,Muscle.SHOULDERS,Muscle.TRICEPS) to "curlpress",
        setOf(Muscle.QUADS,Muscle.GLUTES,Muscle.SHOULDERS,Muscle.TRICEPS) to "thruster dbreversepress dbsquatcurl",
        setOf(Muscle.CHEST,Muscle.BACK,Muscle.CORE,Muscle.QUADS,Muscle.SHOULDERS) to "manmaker dbdevil",
        setOf(Muscle.CARDIO,Muscle.CORE,Muscle.SHOULDERS) to "mountain bear crab crawlside beaststep walkout",
        setOf(Muscle.QUADS,Muscle.GLUTES,Muscle.CALVES) to "squat_jump skater broad anklehops lungejump tuck squatcalf"
    )
    fun forExercise(exercise:Exercise):Set<Muscle>{
        val key=exercise.key.substringBefore("_tech_")
        val explicit=groups.filter{key in it.second.split(' ')}.flatMap{it.first}.toSet()
        if(explicit.isNotEmpty())return explicit
        return when(exercise.area){
            Area.UPPER->setOf(Muscle.CHEST,Muscle.BACK,Muscle.SHOULDERS,Muscle.BICEPS,Muscle.TRICEPS)
            Area.LOWER->setOf(Muscle.QUADS,Muscle.HAMSTRINGS,Muscle.GLUTES,Muscle.CALVES)
            Area.CORE->setOf(Muscle.CORE)
            Area.FULL->setOf(Muscle.CORE,Muscle.QUADS,Muscle.BACK,Muscle.SHOULDERS)
        }
    }
    fun loadWeights(exercise:Exercise):Map<Muscle,Double>{
        val all=forExercise(exercise)
        val key=exercise.key.substringBefore("_tech_")
        val primary=when{
            key in setOf("pushup","diamond","slowpush","kneepush","floorpress","dbfloorone")->setOf(Muscle.CHEST)
            key in setOf("pullup","chin","row","barrow","kbrow","bandrow")->setOf(Muscle.BACK)
            key in setOf("hang","activehang","gripper","kbhold","kbcarry","kbfarmer")->setOf(Muscle.GRIP)
            key in setOf("squat","goblet","kbgoblet","split","reverse_lunge")->setOf(Muscle.QUADS,Muscle.GLUTES)
            key in setOf("rdl","kbrdl","kbdead","dbrdl","bridge")->setOf(Muscle.HAMSTRINGS,Muscle.GLUTES)
            key in setOf("plank","deadbug","side_plank")->setOf(Muscle.CORE)
            key in setOf("rower","run","treadmill","rope","rowsteady")->setOf(Muscle.CARDIO)
            else->all
        }
        return all.associateWith{if(it in primary)1.0 else .55}
    }
    fun isExplicit(exercise:Exercise)=groups.any{exercise.key.substringBefore("_tech_") in it.second.split(' ')}
}

data class MuscleReadiness(val muscle:Muscle,val load:Double){
    val readiness:Int get()=((1-load.coerceIn(0.0,1.0))*100).roundToInt()
}
data class RecoverySnapshot(val states:List<MuscleReadiness>){
    fun score(exercise:Exercise):Int {
        val affected=MuscleMap.forExercise(exercise)
        return states.filter{it.muscle in affected}.minOfOrNull{it.readiness} ?: 100
    }
    val mostLoaded get()=states.sortedBy{it.readiness}
}
object RecoveryEngine {
    fun evaluate(history:List<CompletedSet>,now:Long):RecoverySnapshot{
        val loads=Muscle.entries.associateWith{0.0}.toMutableMap()
        val byKey=Catalog.exercises.associateBy{it.key}
        for(set in history){
            if(set.exerciseKey.startsWith("external_")){
                if(set.finishedAtEpochMs<=now){
                    val hours=(now-set.finishedAtEpochMs)/3600000.0
                    val muscles=when(set.exerciseKey){"external_run","external_cycle"->setOf(Muscle.CARDIO,Muscle.QUADS,Muscle.GLUTES,Muscle.CALVES);"external_row"->setOf(Muscle.CARDIO,Muscle.BACK,Muscle.QUADS,Muscle.GRIP);"external_swim"->setOf(Muscle.CARDIO,Muscle.BACK,Muscle.SHOULDERS);else->setOf(Muscle.CARDIO,Muscle.CORE,Muscle.QUADS,Muscle.BACK)}
                    val dose=((set.durationSeconds ?: 0)/3600.0).coerceIn(0.0,1.5)*.65
                    muscles.forEach{m->loads[m]=loads.getValue(m)+dose*(1-hours/m.recoveryHours).coerceIn(0.0,1.0)}
                };continue
            }
            val ex=byKey[set.exerciseKey] ?: continue
            if(set.focus==Focus.RECOVERY.label)continue
            if((set.repetitions?:0)<=0 && (set.durationSeconds?:0)<=0)continue
            if(set.finishedAtEpochMs>now)continue
            val hours=(now-set.finishedAtEpochMs)/3600000.0
            val rpe=set.exertion?.coerceIn(1,10) ?: 6
            val work=maxOf((set.repetitions?:0)*3,(set.durationSeconds?:0)).coerceIn(0,180)
            val dose=(work/40.0)*(.06+.02*rpe)
            for((m,factor) in MuscleMap.loadWeights(ex)){
                val recoveryHours=m.recoveryHours*(if(rpe>=9)1.2 else if(rpe<=4).85 else 1.0)
                val decay=(1-hours/recoveryHours).coerceIn(0.0,1.0)
                loads[m]=loads.getValue(m)+dose*decay*factor
            }
        }
        return RecoverySnapshot(Muscle.entries.map{MuscleReadiness(it,loads.getValue(it))})
    }
}
