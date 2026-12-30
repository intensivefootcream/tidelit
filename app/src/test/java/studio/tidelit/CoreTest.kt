package studio.tidelit

import org.junit.Test
import org.junit.Assert.*
import kotlin.math.*

class CoreTest {
    @Test fun clock() {
        assertTrue(Clock().advance(1500000).resting)
        assertEquals(2,Clock().advance(1800000).round)
        assertTrue(Clock().advance(115*60000).done)
        assertFalse(Clock().advance(114*60000).done)
        assertEquals(88888888L,Clock(plans[3]).advance(88888888).elapsed)
        assertEquals("00:01",stamp(Clock(plans[2]).advance(1199999).display))
        assertEquals("1:00:00",stamp(3600))
    }
    @Test fun silenceAfterMute() {
        val mixer=Mixer()
        val out=ShortArray(640)
        val buffer=FloatArray(out.size)
        val results=mutableSetOf<Int>()
        for(i in 0..4) {
            val mix=Mix("Test",0,i,List(10){if(it==8)100 else 0})
            repeat(2){mixer.render(mix,5,1f,out,buffer)}
            assertTrue(out.any{it.toInt()!=0})
            results.add(out.contentHashCode())
            repeat(2){mixer.render(mix.copy(levels=List(10){0}),5,1f,out,buffer)}
            assertTrue(out.all{it.toInt()==0})
        }
        assertEquals(5,results.size)
    }
    @Test fun changingCrossfadePreservesContinuity() {
        val data=ShortArray(32000){(sin(it*.006)*12000).toInt().toShort()}
        val loop=Loop(data)
        var prev=0f
        repeat(150000){ i->
            val v=loop.sample(if(i%8000<4000)5000 else 3000)
            assertTrue(abs(prev-v)<.008f)
            prev=v
        }
    }
    @Test fun mutingNoiseLeavesTheRecording() {
        val m=Mixer()
        m.install(0,ShortArray(16000){4000})
        val out=ShortArray(640)
        val buffer=FloatArray(out.size)
        val waves=presets[0]
        m.render(waves.copy(levels=listOf(64,0,0,0,0,0,0,0,60,0)),5,1f,out,buffer)
        repeat(2){m.render(waves,5,1f,out,buffer)}
        assertTrue(out.all{it>0 && it==out[0]})
    }
}
