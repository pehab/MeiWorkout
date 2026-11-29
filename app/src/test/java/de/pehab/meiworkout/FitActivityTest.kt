package de.pehab.meiworkout
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
class FitActivityTest {
    private fun fixture():ByteArray{
        val data=ByteBuffer.allocate(128).order(ByteOrder.LITTLE_ENDIAN)
        data.put(64.toByte()).put(0.toByte()).put(0.toByte()).putShort(0).put(1.toByte()).put(0.toByte()).put(1.toByte()).put(0.toByte())
        data.put(0.toByte()).put(4.toByte())
        data.put(65.toByte()).put(0.toByte()).put(0.toByte()).putShort(18).put(4.toByte())
        for(id in listOf(2,8,9)){data.put(id.toByte()).put(4.toByte()).put(0x86.toByte())}
        data.put(5.toByte()).put(1.toByte()).put(0.toByte())
        data.put(1.toByte()).putInt(1100000000).putInt(1800000).putInt(500000).put(1.toByte())
        val payload=data.array().copyOf(data.position())
        val b=ByteBuffer.allocate(14+payload.size+2).order(ByteOrder.LITTLE_ENDIAN)
        b.put(14.toByte()).put(16.toByte()).putShort(100).putInt(payload.size).put(".FIT".toByteArray())
        b.putShort(FitWorkout.crc(b.array().copyOf(12)).toShort())
        b.put(payload);b.putShort(FitWorkout.crc(b.array().copyOf(b.position())).toShort())
        return b.array()
    }
    @Test fun importSession(){
        val a=FitActivity.decode(fixture()).single()
        assertEquals(1800,a.seconds)
        assertEquals(5000.0,a.distanceMeters!!,0.001)
        assertEquals("external_run",a.key)
        assertEquals(30,a.session().durationMinutes)
    }
    @Test fun corruptFileRejected(){
        val b=fixture();b[20]=(b[20].toInt() xor 1).toByte()
        assertTrue(runCatching{FitActivity.decode(b)}.isFailure)
    }
}
