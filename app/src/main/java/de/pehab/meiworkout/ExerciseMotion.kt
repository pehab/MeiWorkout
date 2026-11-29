package de.pehab.meiworkout

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Native offline demonstration for exercises with individually defined poses. */
@Composable fun ExerciseMotion(key:String){
    if(key !in setOf("curlpress","squat","goblet","pushup","slowpush","kneepush","bridge","plank","deadbug","calf","curl","pike")) return
    val transition=rememberInfiniteTransition(label="movement")
    val phase by transition.animateFloat(0f,1f,infiniteRepeatable(tween(4200,easing=LinearEasing),RepeatMode.Restart),label="phase")
    val ink=MaterialTheme.colorScheme.onSurface
    val accent=MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(160.dp)){
        val unit=minOf(size.width/240f,size.height/150f)
        val origin=Offset(size.width/2f-120f*unit,0f)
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
    Text("Schematische Bewegungsansicht",style=MaterialTheme.typography.labelSmall)
}
