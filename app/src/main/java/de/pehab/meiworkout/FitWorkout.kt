package de.pehab.meiworkout

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/** Minimal FIT workout encoder: generic timed cardio steps, no proprietary exercise IDs.
 * Garmin FIT protocol 1.0, little endian, 14-byte header and trailing CRC.
 */
object FitWorkout {
    private class Writer {
        val out=ByteArrayOutputStream()
        fun u8(v:Int){out.write(v and 255)}
        fun u16(v:Int){u8(v);u8(v shr 8)}
        fun u32(v:Long){repeat(4){u8((v ushr (8*it)).toInt())}}
        fun bytes(v:ByteArray){out.write(v)}
        fun string(v:String,n:Int){
            val clean=v.replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("Ä","Ae").replace("Ö","Oe").replace("Ü","Ue").replace("ß","ss")
            val data=clean.toByteArray(StandardCharsets.US_ASCII).take(n-1).toByteArray()
            bytes(data);repeat(n-data.size){u8(0)}
        }
        fun definition(local:Int,global:Int,vararg fields:Triple<Int,Int,Int>){
            u8(0x40 or local);u8(0);u8(0);u16(global);u8(fields.size)
            fields.forEach{(id,size,type)->u8(id);u8(size);u8(type)}
        }
        fun array()=out.toByteArray()
    }
    internal fun crc(bytes:ByteArray):Int {
        var crc=0
        for(b in bytes){
            crc=crc xor (b.toInt() and 255)
            repeat(8){crc=if(crc and 1!=0)(crc ushr 1) xor 0xA001 else crc ushr 1}
        }
        return crc
    }
    fun encode(plan:WorkoutPlan,nowMillis:Long=System.currentTimeMillis()):ByteArray{
        require(plan.steps.isNotEmpty() && plan.steps.size<65535 && plan.steps.all{it.seconds>0})
        val d=Writer()
        // File ID (0), workout type 5, manufacturer development 255.
        d.definition(0,0,Triple(0,1,0),Triple(1,2,0x84),Triple(2,2,0x84),Triple(3,4,0x8c),Triple(4,4,0x86))
        val timestamp=(nowMillis/1000-631065600).coerceIn(1,0xfffffffeL)
        val serial=(nowMillis and 0xffffffffL).let{if(it==0L)1L else it}
        d.u8(0);d.u8(5);d.u16(255);d.u16(0);d.u32(serial);d.u32(timestamp)
        // Workout (26), sport training (10), number of steps, name, cardio training sub-sport (26).
        d.definition(1,26,Triple(4,1,0),Triple(6,2,0x84),Triple(8,32,7),Triple(11,1,0))
        d.u8(1);d.u8(10);d.u16(plan.steps.size);d.string("MeiWorkout ${plan.minutes} min",32);d.u8(if(plan.focus==Focus.STRENGTH)20 else 26)
        // Workout step (27). Duration time 0, open target 2; intensity: active 0, rest 1, warmup 2, cooldown 3.
        d.definition(2,27,Triple(254,2,0x84),Triple(0,48,7),Triple(1,1,0),Triple(2,4,0x86),Triple(3,1,0),Triple(4,4,0x86),Triple(7,1,0),Triple(8,96,7))
        plan.steps.forEachIndexed{index,step->
            d.u8(2);d.u16(index);d.string(step.exercise.name,48)
            d.u8(0);d.u32(step.seconds*1000L);d.u8(2);d.u32(0)
            d.u8(when{step.exercise.key=="warm"->2;step.exercise.key=="cool"->3;step.rest->1;else->0})
            d.string(listOfNotNull(step.reps?.let{"$it Wdh."},step.exercise.weight?.let{"$it kg"},step.exercise.cue.takeIf{it.isNotBlank()}).joinToString(" / "),96)
        }
        val header=Writer()
        header.u8(14);header.u8(0x10);header.u16(100);header.u32(d.array().size.toLong());header.bytes(".FIT".toByteArray(StandardCharsets.US_ASCII))
        header.u16(crc(header.array()))
        val all=Writer();all.bytes(header.array());all.bytes(d.array());all.u16(crc(all.array()))
        return all.array()
    }
}
