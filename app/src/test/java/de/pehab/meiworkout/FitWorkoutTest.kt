package de.pehab.meiworkout
import de.pehab.meiworkout.data.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random
class FitWorkoutTest {
    @Test fun fitHeaderAndMessageSequence(){
        val p=Generator.create(Focus.OCR,Area.FULL,30,TrainingLocation.INDOOR,Effort.MEDIUM,StarterEquipment.create(),Random(4))!!
        val bytes=FitWorkout.encode(p,1760000000000)
        val b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(14,b.get().toInt())
        assertEquals(16,b.get().toInt())
        b.short
        val size=b.int
        assertEquals(bytes.size-16,size)
        assertEquals(".FIT",String(bytes,8,4,Charsets.US_ASCII))
        assertEquals(0,FitWorkout.crc(bytes.copyOfRange(0,14)))
        assertEquals(0,FitWorkout.crc(bytes))
        b.position(14)
        val defs=mutableMapOf<Int,Pair<Int,Int>>()
        val messages=mutableListOf<Int>()
        while(b.position()<14+size){
            val h=b.get().toInt() and 255
            if(h and 64!=0){
                b.get();assertEquals(0,b.get().toInt())
                val global=b.short.toInt() and 65535
                val fields=b.get().toInt() and 255
                var length=0
                repeat(fields){b.get();length+=b.get().toInt() and 255;b.get()}
                defs[h and 15]=global to length
            }else{
                val (global,length)=defs.getValue(h and 15)
                messages.add(global);b.position(b.position()+length)
            }
        }
        assertEquals(listOf(0,26)+List(p.steps.size){27},messages)
    }
}
