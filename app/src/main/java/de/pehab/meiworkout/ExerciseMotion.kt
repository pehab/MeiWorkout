package de.pehab.meiworkout

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import kotlinx.coroutines.delay
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object MotionLibrary {
    private val direct=setOf("curlpress","squat","goblet","pushup","slowpush","kneepush","bridge","plank","deadbug","calf","curl","pike","pullup","chin","hang","dip","split","reverse_lunge","row","barrow","rdl","dbrdl","thruster","dbpress","rower","suitcase","dbfarmer","bandpull","mountain","kbswing","kbswingone","kbdead","kbsumo","kbgoblet","kbrow","floorpress","side_plank","bird_dog","wall_sit","jack","march","knee_raise","monkey","rings","cargo","gripper","dbfront","dblateral")
    // Only aliases with comparable movement mechanics; no generic fallback.
    private val aliases=mapOf("negpull" to "pullup","dipnegative" to "dip","activehang" to "hang","dbsplit" to "split","dblunge" to "reverse_lunge","dbcalf" to "calf","rowsteady" to "rower","rowtech" to "rower","dbsuitmarch" to "suitcase")
    fun resolve(key:String):String? {
        val base=key.substringBefore("_tech_")
        // Technique variants can differ in timing/limb sequence; only render explicitly supported versions.
        if(key!=base) return null
        return if(base in direct) base else aliases[base]
    }
}

/** Schematic offline demonstrations, not motion-captured instruction. */
@Composable fun ExerciseMotion(exerciseKey:String,controls:Boolean=false){
    val key=MotionLibrary.resolve(exerciseKey) ?: return
    var phase by remember(exerciseKey){mutableFloatStateOf(0f)}
    var playing by remember(exerciseKey){mutableStateOf(true)}
    var slow by remember(exerciseKey){mutableStateOf(false)}
    LaunchedEffect(exerciseKey,playing,slow){
        if(playing) while(true){delay(40);phase=(phase+if(slow) .005f else .01f)%1f}
    }
    MotionFrame(key,phase,Modifier.fillMaxWidth().height(160.dp))
    Text("Schematische Bewegungsansicht",style=MaterialTheme.typography.labelSmall)
    if(controls){
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            FilterChip(selected=!playing,onClick={playing=!playing},label={Text(if(playing)"Anhalten" else "Abspielen")})
            FilterChip(selected=slow,onClick={slow=!slow},label={Text("Zeitlupe")})
        }
        Slider(value=phase,onValueChange={playing=false;phase=it.coerceIn(0f,.999f)})
    }
}
@Composable private fun MotionFrame(key:String,phase:Float,modifier:Modifier){
    val ink=MaterialTheme.colorScheme.onSurface
    val accent=MaterialTheme.colorScheme.primary
    Canvas(modifier){
        val unit=minOf(size.width/240f,size.height/150f)
        val origin=Offset(size.width/2f-120f*unit,(size.height-150f*unit)/2f)
        fun point(x:Float,y:Float)=origin+Offset(x*unit,y*unit)
        fun limb(a:Offset,b:Offset){drawLine(ink,a,b,5f*unit,StrokeCap.Round)}
        fun weight(p:Offset){drawLine(accent,p-Offset(8f*unit,0f),p+Offset(8f*unit,0f),6f*unit,StrokeCap.Round)}
        fun head(p:Offset){drawCircle(ink,8f*unit,p)}
        drawLine(ink.copy(alpha=.25f),point(25f,142f),point(215f,142f),unit)
        val cycle=((1-cos(phase*2*PI))/2).toFloat()
        when(key){
            "curlpress"->{
                val shoulder=point(120f,45f);val hip=point(120f,91f)
                head(point(120f,30f));limb(shoulder,hip)
                for(sign in listOf(-1f,1f)){
                    limb(hip,point(120f+sign*13f,116f));limb(point(120f+sign*13f,116f),point(120f+sign*17f,140f))
                    val s=point(120f+sign*13f,45f)
                    val press=((cycle-.5f)*2f).coerceIn(0f,1f)
                    val curl=(cycle*2f).coerceIn(0f,1f)
                    val upper=PI/2-press*PI
                    val lower=upper-curl*PI*(1-press)
                    val e=s+Offset(sign*(cos(upper)*23).toFloat()*unit,(sin(upper)*23).toFloat()*unit)
                    val h=e+Offset(sign*(cos(lower)*22).toFloat()*unit,(sin(lower)*22).toFloat()*unit)
                    limb(s,e);limb(e,h);weight(h)
                }
            }
            "squat","goblet"->{
                val hip=point(116f-24f*cycle,78f+30f*cycle)
                val knee=point(117f+18f*cycle,110f+7f*cycle)
                val ankle=point(120f,139f)
                val shoulder=point(116f-4f*cycle,45f+25f*cycle)
                limb(hip,knee);limb(knee,ankle);limb(hip,shoulder)
                head(shoulder+Offset(2f*unit,-12f*unit))
                val hand=shoulder+Offset(18f*unit,if(key=="goblet") 10f*unit else -1f*unit)
                limb(shoulder,shoulder+Offset(10f*unit,12f*unit));limb(shoulder+Offset(10f*unit,12f*unit),hand)
                if(key=="goblet")weight(hand)
            }
            "bridge"->{
                val shoulder=point(65f,132f);val hip=point(112f,130f-32f*cycle);val knee=point(154f,100f);val ankle=point(178f,139f)
                head(point(48f,132f));limb(shoulder,hip);limb(hip,knee);limb(knee,ankle)
                limb(shoulder,point(96f,139f))
            }
            "plank"->{
                val shoulder=point(155f,85f);val hip=point(98f,107f);val foot=point(43f,139f)
                head(point(169f,80f));limb(shoulder,hip);limb(hip,foot)
                limb(shoulder,point(153f,139f));limb(point(153f,139f),point(183f,139f))
            }
            "calf"->{
                val ankle=point(120f,139f-10f*cycle);val hip=point(120f,88f-10f*cycle);val shoulder=point(120f,45f-10f*cycle)
                head(shoulder+Offset(0f,-13f*unit));limb(shoulder,hip);limb(hip,ankle);limb(ankle,point(139f,140f))
                limb(shoulder,shoulder+Offset(0f,37f*unit))
            }
            "curl"->{
                val shoulder=point(120f,45f);val hip=point(120f,91f)
                head(point(120f,30f));limb(shoulder,hip)
                for(sign in listOf(-1f,1f)){
                    limb(hip,point(120f+sign*17f,140f))
                    val s=point(120f+sign*13f,45f);val elbow=s+Offset(0f,23f*unit)
                    val angle=PI/2-cycle*PI
                    val hand=elbow+Offset(sign*(cos(angle)*22).toFloat()*unit,(sin(angle)*22).toFloat()*unit)
                    limb(s,elbow);limb(elbow,hand);weight(hand)
                }
            }
            "deadbug"->{
                val shoulder=point(85f,131f);val hip=point(130f,131f)
                head(point(68f,131f));limb(shoulder,hip)
                limb(shoulder,point(85f-37f*cycle,90f+24f*cycle))
                limb(shoulder,point(88f,90f))
                limb(hip,point(130f,99f));limb(point(130f,99f),point(162f,99f))
                val knee=point(130f+22f*cycle,99f+21f*cycle)
                limb(hip,knee);limb(knee,point(162f+30f*cycle,99f+25f*cycle))
            }
            "pike"->{
                val hip=point(95f,53f);val feet=point(42f,139f);val shoulder=point(148f,88f+28f*cycle)
                limb(hip,feet);limb(hip,shoulder);head(shoulder+Offset(10f*unit,9f*unit))
                val elbow=point(156f-15f*cycle,114f);limb(shoulder,elbow);limb(elbow,point(170f,140f))
            }
            "pullup","chin","hang"->{
                val lift=if(key=="hang")0f else 23f*cycle
                drawLine(accent,point(65f,13f),point(175f,13f),4f*unit)
                val shoulder=point(120f,57f-lift);val hip=point(120f,99f-lift)
                head(point(120f,42f-lift));limb(shoulder,hip)
                for(sign in listOf(-1f,1f)){
                    val s=point(120f+sign*13f,57f-lift)
                    val h=point(120f+sign*(if(key=="chin")17f else 26f),13f)
                    val e=point(120f+sign*(25f+cycle*15f),35f+lift*.3f)
                    limb(s,e);limb(e,h)
                    val k=point(120f+sign*9f,119f-lift)
                    limb(hip,k);limb(k,point(120f+sign*10f,139f-lift))
                }
            }
            "dip"->{
                val y=20f*cycle
                val s=point(120f,43f+y);val hip=point(120f,85f+y)
                head(point(120f,28f+y));limb(s,hip)
                for(sign in listOf(-1f,1f)){
                    val hand=point(120f+sign*24f,90f)
                    drawLine(accent,hand,point(120f+sign*24f,140f),3f*unit)
                    val shoulder=point(120f+sign*12f,43f+y)
                    val elbow=point(120f+sign*(22f+12f*cycle),66f+y)
                    limb(shoulder,elbow);limb(elbow,hand)
                    val knee=point(120f+sign*9f,109f+y)
                    limb(hip,knee);limb(knee,point(120f+sign*12f,127f+y*.4f))
                }
            }
            "split","reverse_lunge"->{
                val hip=point(120f,76f+22f*cycle);val shoulder=point(120f,36f+22f*cycle)
                val rearX=if(key=="reverse_lunge")116f-38f*cycle else 78f
                head(shoulder+Offset(0f,-13f*unit));limb(shoulder,hip)
                val k1=point(137f+7f*cycle,109f+6f*cycle)
                val k2=point(99f,108f+20f*cycle)
                limb(hip,k1);limb(k1,point(145f,140f));limb(hip,k2);limb(k2,point(rearX,140f))
                limb(shoulder,point(124f,65f+22f*cycle))
            }
            "row","barrow","rdl","dbrdl"->{
                val hinge=if(key=="rdl" || key=="dbrdl")cycle else 1f
                val hip=point(105f-14f*hinge,79f+4f*hinge)
                val shoulder=point(105f+40f*hinge,39f+38f*hinge)
                limb(hip,shoulder);head(shoulder+Offset(8f*hinge*unit,-12f*unit))
                val knee=point(112f,112f);limb(hip,knee);limb(knee,point(110f,140f))
                val pull=if(key=="row" || key=="barrow")cycle else 0f
                val elbow=shoulder+Offset(-24f*pull*unit,(21f-12f*pull)*unit)
                val hand=elbow+Offset(4f*unit,21f*unit)
                limb(shoulder,elbow);limb(elbow,hand);weight(hand)
            }
            "thruster","dbpress"->{
                val squat=if(key=="thruster")(1f-cycle*2f).coerceAtLeast(0f) else 0f
                val press=if(key=="thruster")((cycle-.5f)*2f).coerceAtLeast(0f) else cycle
                val hip=point(120f,85f+25f*squat);val shoulder=point(120f,42f+25f*squat)
                head(shoulder+Offset(0f,-13f*unit));limb(hip,shoulder)
                for(sign in listOf(-1f,1f)){
                    val k=point(120f+sign*(15f+7f*squat),114f+5f*squat)
                    limb(hip,k);limb(k,point(120f+sign*18f,140f))
                    val s=point(120f+sign*12f,42f+25f*squat)
                    val e=s+Offset(sign*(20f-12f*press)*unit,(15f-38f*press)*unit)
                    val h=e+Offset(0f,-21f*unit);limb(s,e);limb(e,h);weight(h)
                }
            }
            "rower"->{
                drawLine(accent,point(38f,130f),point(200f,130f),4f*unit)
                drawLine(accent,point(182f,130f),point(197f,98f),5f*unit)
                val hip=point(142f-55f*cycle,113f)
                val shoulder=point(hip.x/unit-origin.x/unit+17f-26f*cycle,70f)
                head(shoulder+Offset(2f*unit,-13f*unit));limb(shoulder,hip)
                val k=point(169f-30f*cycle,86f+28f*cycle)
                limb(hip,k);limb(k,point(186f,124f))
                val elbow=shoulder+Offset((21f-38f*cycle)*unit,14f*unit)
                val hand=elbow+Offset(21f*unit,7f*unit)
                limb(shoulder,elbow);limb(elbow,hand)
                drawLine(accent,hand,point(197f,98f),unit)
            }
            "suitcase","dbfarmer","bandpull"->{
                val hip=point(120f,87f);val shoulder=point(120f,43f)
                head(point(120f,28f));limb(shoulder,hip)
                for(sign in listOf(-1f,1f)){
                    val k=point(120f+sign*12f,115f);limb(hip,k);limb(k,point(120f+sign*16f,140f))
                    val s=point(120f+sign*12f,43f)
                    val e=if(key=="bandpull")point(120f+sign*(18f+19f*cycle),54f) else point(120f+sign*20f,67f)
                    val h=if(key=="bandpull")point(120f+sign*(23f+38f*cycle),54f) else point(120f+sign*20f,90f)
                    limb(s,e);limb(e,h)
                    if(key=="dbfarmer" || (key=="suitcase" && sign==1f))weight(h)
                }
                if(key=="bandpull")drawLine(accent,point(97f-38f*cycle,54f),point(143f+38f*cycle,54f),2f*unit)
            }
            "mountain"->{
                val shoulder=point(155f,75f);val hip=point(95f,96f)
                head(point(169f,70f));limb(shoulder,hip);limb(shoulder,point(165f,140f))
                limb(hip,point(66f,116f));limb(point(66f,116f),point(42f,140f))
                val k=point(67f+66f*cycle,115f-9f*cycle)
                limb(hip,k);limb(k,point(45f+60f*cycle,140f))
            }
            "kbswing","kbswingone","kbdead","kbsumo"->{
                val swing=key.startsWith("kbswing")
                val bend=1f-cycle
                val hip=point(110f-18f*bend,79f+10f*bend)
                val shoulder=point(110f+35f*bend,40f+38f*bend)
                head(shoulder+Offset(5f*unit,-13f*unit));limb(hip,shoulder)
                val knee=point(125f,112f+5f*bend);limb(hip,knee);limb(knee,point(123f,140f))
                val hand=if(swing)point(133f+37f*cycle,115f-72f*cycle)else point(125f+15f*bend,85f+40f*bend)
                limb(shoulder,hand);drawCircle(accent,8f*unit,hand+Offset(0f,9f*unit));drawLine(accent,hand,hand+Offset(0f,9f*unit),3f*unit)
            }
            "kbgoblet","wall_sit"->{
                val c=if(key=="wall_sit")1f else cycle
                val hip=point(105f-10f*c,79f+30f*c);val shoulder=point(105f,40f+30f*c)
                head(shoulder+Offset(0f,-13f*unit));limb(hip,shoulder)
                val knee=point(125f+20f*c,110f);limb(hip,knee);limb(knee,point(145f,140f))
                val hand=shoulder+Offset(20f*unit,12f*unit);limb(shoulder,hand)
                if(key=="kbgoblet")drawCircle(accent,9f*unit,hand)else drawLine(accent,point(91f,20f),point(91f,142f),3f*unit)
            }
            "kbrow","dbfront","dblateral"->{
                val shoulder=point(120f,42f);val hip=point(120f,87f)
                if(key=="kbrow"){
                    val h=point(100f,82f);val s=point(150f,72f)
                    head(point(165f,62f));limb(h,s);limb(h,point(118f,111f));limb(point(118f,111f),point(116f,140f))
                    val elbow=point(148f-24f*cycle,96f-10f*cycle);val hand=elbow+Offset(0f,20f*unit);limb(s,elbow);limb(elbow,hand);drawCircle(accent,7f*unit,hand)
                }else{
                    head(point(120f,28f));limb(shoulder,hip)
                    for(sign in listOf(-1f,1f)){limb(hip,point(120f+sign*15f,140f));val s=point(120f+sign*12f,42f);val hand=if(key=="dblateral")point(120f+sign*(16f+40f*cycle),90f-48f*cycle)else point(132f+sign*5f+35f*cycle,90f-48f*cycle);limb(s,hand);weight(hand)}
                }
            }
            "floorpress"->{
                head(point(48f,130f));limb(point(65f,130f),point(125f,130f));limb(point(125f,130f),point(154f,100f));limb(point(154f,100f),point(180f,140f))
                val shoulder=point(75f,128f);val elbow=point(75f+18f*(1-cycle),109f-18f*cycle);val hand=point(75f,88f-19f*cycle);limb(shoulder,elbow);limb(elbow,hand);weight(hand)
            }
            "side_plank"->{
                head(point(165f,69f));limb(point(150f,82f),point(95f,108f));limb(point(95f,108f),point(43f,139f));limb(point(150f,82f),point(150f,139f));limb(point(150f,139f),point(180f,139f));limb(point(150f,82f),point(150f,30f))
            }
            "bird_dog"->{
                val s=point(155f,83f);val h=point(95f,83f);head(point(170f,76f));limb(s,h);limb(s,point(156f,139f));limb(h,point(94f,139f));limb(point(94f,139f),point(70f,139f))
                limb(s,point(156f+42f*cycle,139f-56f*cycle));limb(h,point(95f-55f*cycle,139f-56f*cycle))
            }
            "jack","march"->{
                val s=point(120f,43f);val h=point(120f,88f);head(point(120f,28f));limb(s,h)
                for(sign in listOf(-1f,1f)){
                    if(key=="jack"){limb(point(120f+sign*10f,43f),point(120f+sign*(20f+20f*cycle),85f-65f*cycle));limb(h,point(120f+sign*(12f+30f*cycle),140f))}
                    else{val c=if(sign>0)cycle else 1f-cycle;val k=point(120f+30f*c,112f-25f*c);limb(h,k);limb(k,point(120f+15f*c,140f-20f*c));limb(s,point(120f-20f*c,76f))}
                }
            }
            "knee_raise","monkey","rings","cargo"->{
                if(key=="cargo"){for(i in 0..5){drawLine(accent.copy(alpha=.5f),point(60f+i*24f,10f),point(60f+i*24f,140f),unit);drawLine(accent.copy(alpha=.5f),point(60f,10f+i*24f),point(180f,10f+i*24f),unit)}}
                else drawLine(accent,point(50f,10f),point(190f,10f),3f*unit)
                val shift=if(key=="monkey" || key=="rings")25f*cycle else 0f
                val s=point(110f+shift,58f);val h=point(110f+shift,98f);head(point(110f+shift,44f));limb(s,h)
                for(sign in listOf(-1f,1f)){
                    val hand=point(110f+shift+sign*27f,if(key=="rings")29f else 15f)
                    if(key=="rings"){drawLine(accent,point(110f+shift+sign*27f,10f),hand,unit);drawCircle(accent,7f*unit,hand,style=androidx.compose.ui.graphics.drawscope.Stroke(2f*unit))}
                    limb(s,hand)
                    val k=point(110f+shift+sign*10f+(if(key=="knee_raise")30f*cycle else 0f),118f-(if(key=="knee_raise")25f*cycle else 0f))
                    limb(h,k);limb(k,point(k.x/unit-origin.x/unit,139f-(if(key=="knee_raise")20f*cycle else 0f)))
                }
            }
            "gripper"->{
                val center=point(120f,70f)
                drawCircle(ink,22f*unit,center)
                drawLine(accent,point(100f,65f),point(80f+20f*cycle,125f),9f*unit,StrokeCap.Round)
                drawLine(accent,point(140f,65f),point(160f-20f*cycle,125f),9f*unit,StrokeCap.Round)
                drawCircle(accent,18f*unit,point(120f,50f),style=androidx.compose.ui.graphics.drawscope.Stroke(4f*unit))
            }
            else->{
                val shoulder=point(155f,65f+35f*cycle);val hip=point(95f,92f+23f*cycle)
                val feet=point(42f,139f);val hand=point(165f,140f)
                head(shoulder+Offset(13f*unit,-5f*unit));limb(shoulder,hip)
                val knee=if(key=="kneepush")point(76f,140f) else hip+(feet-hip)*.5f
                limb(hip,knee);limb(knee,feet)
                val elbow=point(160f-22f*cycle,103f+12f*cycle)
                limb(shoulder,elbow);limb(elbow,hand)
            }
        }
    }
}

/** Static two-pose illustration. The existing motion renderer is reused without a timer.
 * Only movements with comparable verified mechanics are mapped. */
object IllustrationLibrary {
    private val stillAliases=mapOf(
        "squatpulse" to "squat",
        "bandbridge" to "bridge","vestbridge" to "bridge",
        "dbfrontsquat" to "goblet","kbgoblet" to "goblet","kbsplit" to "split",
        "kbrdl" to "rdl","kbrow" to "row","kbhold" to "suitcase",
        "dbreversecurl" to "curl","barcurl" to "curl","dbzottman" to "curl",
        "bandpullhigh" to "bandpull","rowlegs" to "rower",
        "monkeyhold" to "hang"
    )
    fun resolve(key:String):String? {
        val base=key.substringBefore("_tech_")
        // A static basic pose may explain a tempo variant, but not every altered movement.
        return MotionLibrary.resolve(key) ?: MotionLibrary.resolve(base) ?: stillAliases[base]
    }
    fun isReference(key:String)=MotionLibrary.resolve(key)==null && resolve(key)!=null
}

@Composable fun ExerciseIllustration(exercise:Exercise,thumbnail:Boolean=false){
    ArtworkOrFallback(exercise,thumbnail){
        if(PoseCoverage.hasFrames(exercise.key)) PoseGuide(exercise,thumbnail)
        else SchematicIllustration(exercise,thumbnail)
    }
}
@Composable private fun SchematicIllustration(exercise:Exercise,thumbnail:Boolean){
    val key=IllustrationLibrary.resolve(exercise.key) ?: return
    val surface=MaterialTheme.colorScheme.surfaceVariant
    if(thumbnail){
        MotionFrame(key,0f,Modifier.size(width=88.dp,height=66.dp).background(surface,RoundedCornerShape(8.dp)).semantics{contentDescription="Schematische Vorschau: "+exercise.name})
    }else{
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Column(Modifier.weight(1f)){
                    MotionFrame(key,0f,Modifier.fillMaxWidth().height(112.dp).background(surface,RoundedCornerShape(10.dp)))
                    Text("Position 1",style=MaterialTheme.typography.labelSmall)
                }
                Column(Modifier.weight(1f)){
                    MotionFrame(key,.5f,Modifier.fillMaxWidth().height(112.dp).background(surface,RoundedCornerShape(10.dp)))
                    Text("Position 2",style=MaterialTheme.typography.labelSmall)
                }
            }
            Text(if(IllustrationLibrary.isReference(exercise.key))"Referenzbewegung – Equipment und Variante siehe Hinweise." else "Schematische Bewegungsbilder",style=MaterialTheme.typography.labelSmall)
        }
    }
}
