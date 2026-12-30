package studio.tidelit

import android.media.*
import android.content.Context
import android.os.Process
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread
import kotlin.math.*

val mediaAttrs:AudioAttributes=AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()

private fun decode(context:Context,id:Int):ShortArray {
    val ex=MediaExtractor()
    try {
        context.resources.openRawResourceFd(id).use { ex.setDataSource(it.fileDescriptor,it.startOffset,it.length) }
        ex.selectTrack(0)
        val fmt=ex.getTrackFormat(0)
        check(fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)==RATE && fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)==1)
        val data=ShortArray((fmt.getLong(MediaFormat.KEY_DURATION)*RATE/1000000).toInt()+RATE*2)
        val codec=MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
        var size=0
        try {
            codec.configure(fmt,null,null,0)
            codec.start()
            val info=MediaCodec.BufferInfo()
            var end=false
            var idle=0
            while(!Thread.interrupted()) {
                if(!end) {
                    val i=codec.dequeueInputBuffer(5000)
                    if(i>=0) {
                        val input=codec.getInputBuffer(i)!!
                        input.clear()
                        val n=ex.readSampleData(input,0)
                        if(n<0) {
                            codec.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            end=true
                        } else {
                            codec.queueInputBuffer(i,0,n,ex.sampleTime,0)
                            ex.advance()
                        }
                    }
                }
                val j=codec.dequeueOutputBuffer(info,5000)
                if(j>=0) {
                    idle=0
                    if(info.size>0) {
                        val bytes=codec.getOutputBuffer(j)!!
                        bytes.position(info.offset)
                        bytes.limit(info.offset+info.size)
                        val count=min(info.size/2,data.size-size)
                        bytes.order(ByteOrder.nativeOrder()).asShortBuffer().get(data,size,count)
                        size+=count
                    }
                    codec.releaseOutputBuffer(j,false)
                    if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0) break
                } else check(++idle<1200)
            }
        } finally {codec.release()}
        check(size>RATE)
        return data.copyOf(size)
    } finally {ex.release()}
}

class Audio(private val studio:Studio) {
    private val pool=Executors.newFixedThreadPool(2)
    private val loaded=BooleanArray(8)
    private val pending=ConcurrentLinkedQueue<Pair<Int,ShortArray>>()
    private val mixer=Mixer()
    @Volatile private var current=studio.mix
    @Volatile private var overlap=studio.fade
    @Volatile private var alive=true
    @Volatile var master=1f
    private var jobs=0
    fun update() {
        current=studio.mix
        overlap=studio.fade
        for(i in sounds.indices) if(current.levels[i]>0 && !loaded[i]) {
            loaded[i]=true
            studio.loading=true
            jobs++
            pool.execute {
                val result=runCatching {decode(studio,sounds[i])}
                result.getOrNull()?.let {pending.add(i to it)}
                studio.main.post {
                    if(alive) {
                        if(result.isFailure) {
                            studio.message("Couldn’t load ${sources[i]}. Try again.")
                            loaded[i]=false
                            studio.level(i,0)
                        }
                        studio.loading= --jobs>0
                    }
                }
            }
        }
    }
    fun play(onError:()->Unit) {
        update()
        thread(name="Tidelit playback") {
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                val format=AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                val track=AudioTrack.Builder().setAudioAttributes(mediaAttrs).setAudioFormat(format)
                    .setBufferSizeInBytes(max(6144,AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT)))
                    .setTransferMode(AudioTrack.MODE_STREAM).build()
                try {
                    val out=ShortArray(640)
                    val temp=FloatArray(out.size)
                    track.play()
                    while(alive) {
                        while(true) {
                            val p=pending.poll() ?: break
                            mixer.install(p.first,p.second)
                        }
                        mixer.render(current,overlap,master,out,temp)
                        check(track.write(out,0,out.size)==out.size)
                    }
                    mixer.render(current,overlap,0f,out,temp)
                    track.write(out,0,out.size)
                    track.stop()
                } finally {track.release()}
            } catch(_:Exception){ studio.main.post{if(alive)onError()} }
        }
    }
    fun close(){ alive=false; studio.loading=false; pool.shutdownNow() }
}
