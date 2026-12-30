package studio.tidelit

import android.app.*
import android.content.*
import android.media.*
import android.net.Uri
import android.os.*
import android.service.quicksettings.*

class Playback:Service() {
    private val app get()=application as Studio
    private val manager get()=getSystemService(NotificationManager::class.java)
    private val am get()=getSystemService(AudioManager::class.java)
    private var audio:Audio?=null
    private var track:MediaPlayer?=null
    private var ready=false
    private var currentUri=""
    private var lastTime=0L
    private var checkpoint=0L
    private var lastLabel=""
    private val focus by lazy { AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(mediaAttrs)
        .setOnAudioFocusChangeListener { change -> if(change<0) pause() }
        .build() }
    private val noisy=object:BroadcastReceiver(){
        override fun onReceive(context:Context,intent:Intent){ pause() }
    }
    override fun onBind(intent:Intent?)=null
    override fun onCreate() {
        super.onCreate()
        manager.createNotificationChannel(NotificationChannel("mix","Focus session",NotificationManager.IMPORTANCE_LOW))
        val filter=IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if(Build.VERSION.SDK_INT>=33) registerReceiver(noisy,filter,RECEIVER_NOT_EXPORTED) else registerReceiver(noisy,filter)
    }
    private fun notification():Notification {
        val c=app.clock
        val home=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        fun command(action:String)=PendingIntent.getService(this,0,Intent(this,Playback::class.java).setAction(action),PendingIntent.FLAG_IMMUTABLE)
        val t=if(c.length==0L) -c.elapsed else c.length-c.elapsed
        lastLabel=c.label+app.mix.title
        return Notification.Builder(this,"mix").setSmallIcon(R.drawable.sail)
            .setContentTitle(app.mix.title).setContentText(c.label).setContentIntent(home)
            .setShowWhen(true).setWhen(System.currentTimeMillis()+t).setUsesChronometer(true)
            .setChronometerCountDown(c.length!=0L).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null,"Pause",command("pause")).build())
            .addAction(Notification.Action.Builder(null,"End session",command("end")).build()).build()
    }
    override fun onStartCommand(intent:Intent?, flags:Int, id:Int):Int {
        if(intent?.action in listOf("pause","end")) {
            pause()
            if(intent?.action=="end")app.reset()
            stopSelf()
            return START_NOT_STICKY
        }
        if(app.playing)return START_NOT_STICKY
        if(app.clock.done)app.clock=Clock(app.clock.plan)
        startForeground(17,notification())
        if(am.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            app.message("Audio is busy. Try again after the call or other playback.")
            stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()
            return START_NOT_STICKY
        }
        app.link(this);app.playing=true
        lastTime=SystemClock.elapsedRealtime()
        audio=Audio(app).apply{play {app.message("Audio output unavailable.");pause()}}
        refresh()
        tick.run()
        TileService.requestListeningState(this,ComponentName(this,QuickTile::class.java))
        return START_NOT_STICKY
    }
    private fun releaseMusic() {
        track?.release();track=null;currentUri="";ready=false
    }
    private fun failed() {
        releaseMusic()
        app.level(9,0)
        app.message("Choose a playable local audio file in Mixer.")
    }
    private fun volume() {
        val gain=app.mix.levels[9]/100f*(audio?.master?:0f)
        if(ready)track?.setVolume(gain,gain)
    }
    fun refresh() {
        audio?.update()
        val path=app.uri
        if(currentUri!=path) releaseMusic()
        if(app.mix.levels[9]>0 && path.isNotBlank() && track==null) {
            runCatching {
                currentUri=path
                val p=MediaPlayer()
                track=p
                p.setAudioAttributes(mediaAttrs)
                p.setDataSource(this,Uri.parse(path))
                p.isLooping=true
                p.setOnPreparedListener { if(it===track){ready=true;volume();it.start()} }
                p.setOnErrorListener { player,_,_->if(player===track)failed();true }
                p.prepareAsync()
            }.onFailure {failed()}
        }
        volume()
    }
    private fun advance() {
        val time=SystemClock.elapsedRealtime()
        val next=app.clock.advance(time-lastTime)
        lastTime=time
        app.clock=next
        if(time-checkpoint>=5000) {app.storeClock();checkpoint=time}
    }
    private val tick=object:Runnable {
        override fun run() {
            if(!app.playing)return
            advance()
            val c=app.clock
            if(c.done) {pause();app.message("Focus session complete");return}
            val gain=if(c.resting) .28f else if(c.round==c.plan.rounds && c.length>0)
                ((c.length-c.elapsed)/4000f).coerceIn(0f,1f) else 1f
            audio?.master=gain
            volume()
            if(lastLabel!=c.label+app.mix.title) manager.notify(17,notification())
            app.main.postDelayed(this,250)
        }
    }
    fun pause() {
        if(!app.playing)return
        advance()
        app.main.removeCallbacks(tick)
        app.playing=false;app.link(null)
        audio?.close();audio=null;releaseMusic()
        am.abandonAudioFocusRequest(focus)
        app.storeClock()
        TileService.requestListeningState(this,ComponentName(this,QuickTile::class.java))
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf()
    }
    override fun onDestroy() {
        if(audio!=null)pause()
        unregisterReceiver(noisy)
        super.onDestroy()
    }
}

class QuickTile:TileService() {
    override fun onStartListening() {
        val app=application as Studio
        qsTile?.apply {
            state=if(app.playing)Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitle=if(app.playing)"Pause" else "Play"
            updateTile()
        }
    }
    override fun onClick() {
        val app=application as Studio
        if(app.playing) app.pause() else app.start()
        app.main.postDelayed({onStartListening()},500)
    }
}

class ToggleActivity:Activity() {
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(intent.action==TOGGLE || (intent.data?.scheme=="tidelit" && intent.data?.host=="toggle"))
            (application as Studio).toggle()
        finish()
    }
}
