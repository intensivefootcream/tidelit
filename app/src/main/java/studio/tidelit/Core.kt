package studio.tidelit

import kotlin.math.*

const val RATE = 32000
val colours = listOf("Brown", "Pink", "White", "Blue", "Violet")
val sources = listOf("Waves", "Rain", "Birds", "Wind", "Stream", "Fire", "Crickets", "Thunder", "Noise", "Music")
data class Mix(val title:String, val scene:Int, val colour:Int, val levels:List<Int>)
val presets = listOf(
    Mix("Golden hour",0,1,listOf(64,0,18,14,0,0,0,0,0,0)),
    Mix("Rain shelter",1,0,listOf(0,55,0,0,0,27,0,12,0,0)),
    Mix("Polar night",2,0,listOf(0,0,0,17,0,0,23,0,41,0)),
    Mix("Open fields",3,2,listOf(0,0,32,21,42,0,0,0,0,0)),
    Mix("Afterglow",4,1,listOf(26,0,0,0,0,0,22,0,22,0)),
    Mix("Snowbound",5,0,listOf(0,0,0,24,0,52,0,0,17,0))
)
data class Plan(val name:String, val work:Int, val rest:Int=0, val rounds:Int=1)
val plans = listOf(Plan("Pomodoro",25,5,4),Plan("Deep work",50,10,2),Plan("Countdown",20),Plan("Open ended",0))
data class Clock(val plan:Plan=plans.first(), val index:Int=0, val elapsed:Long=0, val done:Boolean=false) {
    val resting get() = index%2==1
    val round get() = index/2+1
    val length get() = (if(resting) plan.rest else plan.work)*60000L
    val display get() = if (length==0L) elapsed/1000 else ((length-elapsed+999)/1000).coerceAtLeast(0)
    val ratio get() = if(length==0L) (elapsed%3600000)/3600000f else (elapsed.toFloat()/length).coerceIn(0f,1f)
    val label get() = when {
        done -> "Session complete"
        resting -> "Break  ·  $round of ${plan.rounds-1}"
        plan.rounds>1 -> "${plan.name}  ·  $round of ${plan.rounds}"
        else -> plan.name
    }
    fun advance(delta:Long):Clock {
        if (done) return this
        var state=copy(elapsed=elapsed+delta.coerceAtLeast(0))
        while (state.length>0 && state.elapsed>=state.length) {
            if (!state.resting && (state.round>=plan.rounds || plan.rest==0))
                return state.copy(elapsed=state.length,done=true)
            state=state.copy(index=state.index+1,elapsed=state.elapsed-state.length)
        }
        return state
    }
}
fun stamp(sec:Long):String {
    fun pad(n:Long)=n.toString().padStart(2,'0')
    return (if(sec>=3600) "${sec/3600}:" else "")+pad(sec/60%60)+":"+pad(sec%60)
}

// One reader per recording. Latch the overlap at the join so changing its
// duration mid-fade cannot move either read head.
class Loop(private val samples:ShortArray) {
    private var pos=0
    private var overlap=0
    fun sample(request:Int):Float {
        val left=samples.size-pos
        if(overlap==0 && left<=min(request,samples.size/3)) overlap=left
        var v=samples[pos].toFloat()
        if(overlap>0) {
            val head=overlap-left
            val a=head.toDouble() * (PI/2) / overlap
            v=(v*cos(a)+samples[head]*sin(a)).toFloat()
        }
        if(++pos>=samples.size) { pos=overlap; overlap=0 }
        return v/32768f
    }
}

// Pink uses a parallel bank of first-order filters. Blue and violet are
// first differences of pink and white. Brown has a leak to reject DC.
class Spectrum {
    private var seed=93847
    private var brown=0f
    private var a=0f; private var b=0f; private var c=0f; private var d=0f; private var e=0f
    private var lastPink=0f; private var lastWhite=0f
    fun next(kind:Int):Float {
        seed=seed*1664525+1013904223
        val w=seed/2147483648f
        brown=.996f*brown+.08935f*w
        a=.99886f*a+.05552f*w
        b=.99332f*b+.07508f*w
        c=.969f*c+.15385f*w
        d=.8665f*d+.31049f*w
        e=.55f*e+.53295f*w
        val pink=(a+b+c+d+e+.54f*w)*.314f
        val value=when(kind) {
            0 -> brown*.19f
            1 -> pink*.135f
            2 -> w*.085f
            3 -> (pink-lastPink)*.109f
            else -> (w-lastWhite)*.045f
        }
        lastWhite=w; lastPink=pink
        return value
    }
}

class Mixer {
    private val loops=arrayOfNulls<Loop>(8)
    private val gains=FloatArray(9)
    private val noise=Spectrum()
    private var colour=0
    fun install(i:Int,pcm:ShortArray) { loops[i]=Loop(pcm) }
    fun render(mix:Mix,fadeSec:Int,master:Float,out:ShortArray,buffer:FloatArray) {
        buffer.fill(0f)
        for(i in gains.indices) {
            val changing=i==8 && colour!=mix.colour
            val target=if(changing) 0f else mix.levels[i]*.01f*master
            var gain=gains[i]
            val loop=loops.getOrNull(i)
            if((target>0 || gain>0) && (i==8 || loop!=null)) {
                val step=(target-gain)/out.size
                for(j in out.indices) {
                    gain+=step
                    buffer[j]+=gain*(loop?.sample(fadeSec*RATE) ?: noise.next(colour))
                }
                gains[i]=target
            }
            if(changing) colour=mix.colour
        }
        for(j in out.indices) {
            val x=buffer[j]
            out[j]=(x/(1f+abs(x))*32767f).toInt().toShort()
        }
    }
}
