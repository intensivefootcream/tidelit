package studio.tidelit

import android.app.Application
import android.content.*
import android.os.*
import android.widget.Toast
import androidx.compose.runtime.*
import org.json.*
import java.net.URL
import kotlin.concurrent.thread

val art=intArrayOf(R.drawable.beacon,R.drawable.grove,R.drawable.orbit,R.drawable.meadow,R.drawable.blossom,R.drawable.snow)
val sounds=intArrayOf(R.raw.waves,R.raw.rain,R.raw.birds,R.raw.wind,R.raw.stream,R.raw.fireplace,R.raw.summernight,R.raw.storm)
const val REPO="https://github.com/intensivefootcream/tidelit"
const val TOGGLE="studio.tidelit.TOGGLE"

fun Mix.json()=JSONObject().put("title",title).put("scene",scene).put("colour",colour).put("levels",JSONArray(levels))
fun JSONObject.mix()=Mix(getString("title"),getInt("scene"),getInt("colour"),List(sources.size){getJSONArray("levels").getInt(it)})

class Studio:Application() {
    val prefs by lazy { getSharedPreferences("studio",0) }
    var mix by mutableStateOf(presets.first())
    var saved by mutableStateOf(listOf<Mix>())
    var clock by mutableStateOf(Clock())
    var playing by mutableStateOf(false)
    var themeChoice by mutableIntStateOf(0)
    var fade by mutableIntStateOf(5)
    var movement by mutableStateOf(true)
    var auto by mutableStateOf(false)
    var update by mutableStateOf("")
    var uri by mutableStateOf("")
    var musicName by mutableStateOf("")
    var loading by mutableStateOf(false)
    val main=Handler(Looper.getMainLooper())
    private val last=IntArray(10){35}
    private var service:Playback?=null
    override fun onCreate() {
        super.onCreate()
        with(prefs) {
            themeChoice=getInt("themeChoice",0); fade=getInt("fade",5)
            movement=getBoolean("motion",true);auto=getBoolean("auto",false)
            uri=getString("uri","")!!;musicName=getString("track","")!!
            runCatching {
                val list=JSONArray(getString("saved","[]"))
                saved=List(list.length()){list.getJSONObject(it).mix()}
                mix=JSONObject(getString("mix","")).mix()
                val plan=Plan(getString("plan","Pomodoro")!!,getInt("work",25),getInt("rest",5),getInt("rounds",4))
                clock=Clock(plan,getInt("index",0),getLong("elapsed",0),getBoolean("done",false))
            }
        }
    }
    fun store() {
        prefs.edit().putString("mix",mix.json().toString()).putInt("themeChoice",themeChoice).putInt("fade",fade)
            .putBoolean("motion",movement).putBoolean("auto",auto).putString("uri",uri)
            .putString("track",musicName).putString("saved",JSONArray(saved.map{it.json()}).toString()).apply()
        storeClock()
    }
    fun storeClock() {
        with(clock.plan) {
            prefs.edit().putString("plan",name).putInt("work",work).putInt("rest",rest).putInt("rounds",rounds)
                .putInt("index",clock.index).putLong("elapsed",clock.elapsed).putBoolean("done",clock.done).apply()
        }
    }
    fun link(s:Playback?) { service=s }
    fun select(m:Mix) {
        mix=m
        service?.refresh()
        store()
    }
    fun level(i:Int,v:Int) {
        val n=v.coerceIn(0,100)
        if(n==mix.levels[i]) return
        if(mix.levels[i]>0) last[i]=mix.levels[i]
        mix=mix.copy(levels=mix.levels.toMutableList().apply{set(i,n)})
        service?.refresh()
        prefs.edit().putString("mix",mix.json().toString()).apply()
    }
    fun mute(i:Int) = level(i,if(mix.levels[i]>0)0 else last[i])
    fun message(t:String) { main.post {Toast.makeText(this,t,Toast.LENGTH_SHORT).show()} }
    fun start() {
        if(playing)return
        runCatching { startForegroundService(Intent(this,Playback::class.java)) }
            .onFailure { message("Open Tidelit to start audio.") }
    }
    fun toggle() { if(playing) pause() else start() }
    fun pause(){ service?.pause() }
    fun reset(plan:Plan=clock.plan) {
        pause()
        clock=Clock(plan)
        storeClock()
    }
    fun check(manual:Boolean=false) {
        val now=System.currentTimeMillis()
        if(!manual && (!auto || now-prefs.getLong("checked",0)<86400000))return
        thread {
            runCatching {
                val link=URL("https://api.github.com/repos/intensivefootcream/tidelit/releases/latest").openConnection()
                link.connectTimeout=6000;link.readTimeout=6000
                val release=JSONObject(link.getInputStream().bufferedReader().use{it.readText()})
                val tag=release.getString("tag_name")
                val version=packageManager.getPackageInfo(packageName,0).versionName
                if(release.getJSONArray("assets").length()>0 && tag.removePrefix("v")!=version)
                    main.post{update=tag}
                else if(manual)message("No newer release found.")
                prefs.edit().putLong("checked",now).apply()
            }.onFailure { if(manual) message("Couldn’t check GitHub for a release.") }
        }
    }
}
