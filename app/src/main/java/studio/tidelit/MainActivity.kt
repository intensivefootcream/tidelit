package studio.tidelit

import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.OpenableColumns
import android.view.KeyEvent
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.*

class MainActivity:ComponentActivity() {
    val app get()=application as Studio
    var overlay by mutableStateOf("")
    var full by mutableStateOf(false)
    var mixer by mutableStateOf(false)
    val choose=registerForActivityResult(ActivityResultContracts.OpenDocument()){file->
        if(file!=null)runCatching {
            contentResolver.takePersistableUriPermission(file,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val name=contentResolver.query(file,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{
                if(it.moveToFirst())it.getString(0) else null
            }
            forgetSong()
            app.uri=file.toString();app.musicName=name?:"Local file"
            app.level(9,24);app.store()
        }.onFailure {app.message("Choose a local file that allows persistent access.")}
    }
    private val notifications=registerForActivityResult(ActivityResultContracts.RequestPermission()){}
    fun forgetSong() {
        val old=app.uri
        app.uri="";app.musicName="";app.level(9,0);app.select(app.mix)
        if(old.isNotEmpty())runCatching {
            contentResolver.releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    fun play() {
        if(!app.playing && Build.VERSION.SDK_INT>=33 && !app.prefs.getBoolean("asked",false)
            && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) {
            app.prefs.edit().putBoolean("asked",true).apply()
            notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        app.toggle()
    }
    fun browse(url:String) {
        runCatching {startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}
            .onFailure{app.message("No browser available.")}
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        app.check()
        setContent {
            val dark=app.themeChoice>=2 || (app.themeChoice==0 && isSystemInDarkTheme())
            val base=if(app.themeChoice==3)Color.Black else if(dark)Color(0xFF0D1D1D) else Color(0xFFF7F6EF)
            val palette=if(dark) darkColorScheme(primary=mint,onPrimary=deep,background=base,onBackground=cream,
                surface=if(app.themeChoice==3)Color(0xFF0D1111) else Color(0xFF172D2C),onSurface=cream,
                surfaceVariant=Color(0xFF254240),onSurfaceVariant=Color(0xFFB4C7C4),surfaceContainerHigh=Color(0xFF142827))
            else lightColorScheme(primary=Color(0xFF14695C),onPrimary=Color.White,background=base,onBackground=Color(0xFF163630),
                surface=Color(0xFFFFFEFA),onSurface=deep,surfaceVariant=Color(0xFFE0EEE7),onSurfaceVariant=Color(0xFF526D65),
                surfaceContainerHigh=Color(0xFFFFFEFA))
            SideEffect {
                window.insetsControllerCompat().apply {
                    isAppearanceLightStatusBars=!dark
                    isAppearanceLightNavigationBars=!dark
                }
            }
            MaterialTheme(colorScheme=palette) {
                BackHandler(enabled=full || mixer) {if(full)full=false else mixer=false}
                Surface(Modifier.fillMaxSize(),color=base){Home()}
                if(overlay!="") key(overlay){Panels()}
            }
        }
    }
    private fun android.view.Window.insetsControllerCompat()=androidx.core.view.WindowCompat.getInsetsController(this,decorView)
    override fun dispatchKeyEvent(e:KeyEvent):Boolean {
        if(e.action==KeyEvent.ACTION_DOWN && e.repeatCount==0 && overlay==""){
            when(e.keyCode) {
                KeyEvent.KEYCODE_SPACE -> play()
                KeyEvent.KEYCODE_F -> full=!full
                KeyEvent.KEYCODE_T -> overlay="Timer"
                KeyEvent.KEYCODE_M -> {mixer=!mixer;full=false}
                KeyEvent.KEYCODE_S -> overlay="Settings"
                KeyEvent.KEYCODE_H -> overlay="Help"
                KeyEvent.KEYCODE_ESCAPE -> if(full)full=false else if(mixer)mixer=false else return super.dispatchKeyEvent(e)
                in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_6 -> app.select(presets[e.keyCode-KeyEvent.KEYCODE_1])
                else -> return super.dispatchKeyEvent(e)
            }
            return true
        }
        return super.dispatchKeyEvent(e)
    }

    @Composable fun Home() {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()){
            val wide=maxWidth>=840.dp && LocalDensity.current.fontScale<1.45f
            val pad=if(wide)28.dp else 16.dp
            val height=maxHeight
            val narrow=maxWidth<390.dp
            if(full) {
                Hero(Modifier.fillMaxSize(),maxWidth<600.dp)
                return@BoxWithConstraints
            }
            Column(Modifier.fillMaxSize().padding(horizontal=pad)){
                Row(Modifier.fillMaxWidth().height(if(wide)80.dp else 66.dp),verticalAlignment=Alignment.CenterVertically){
                    Image(painterResource(R.drawable.icon),null,Modifier.size(38.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Tidelit",fontFamily=FontFamily.Serif,fontSize=27.sp,fontWeight=FontWeight.Bold,color=ink)
                    Spacer(Modifier.weight(1f))
                    if(app.update!="" && !narrow)TextButton({browse("$REPO/releases/latest")}){Text("Update")}
                    if(wide)TextButton({overlay="Help"}){Text("How to use",color=sub)}
                    else RoundIcon("Help"){overlay="Help"}
                    RoundIcon("Settings",bg=panel){overlay="Settings"}
                }
                Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(24.dp)){
                    val h=if(wide)(height*.435f).coerceIn(310.dp,550.dp) else (height*.36f).coerceIn(282.dp,390.dp)
                    val scale=LocalDensity.current.fontScale.coerceAtLeast(1f)
                    Column(Modifier.weight(if(wide)1.75f else 1f).verticalScroll(rememberScrollState()).padding(bottom=26.dp)){
                        Hero(Modifier.fillMaxWidth().height(h*scale),!wide)
                        if(!wide) {
                            Row(Modifier.padding(top=14.dp).fillMaxWidth().background(wash,CircleShape).padding(4.dp)) {
                                listOf("Soundscapes","Mixer").forEachIndexed{i,s->
                                    val active=(i==1)==mixer
                                    Box(Modifier.weight(1f).clip(CircleShape).background(if(active)panel else Color.Transparent)
                                        .semantics{selected=active}.clickable{mixer=i==1}.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                                        Text(s,color=if(active)ink else sub,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        if(wide || !mixer)Library(wide,(height-h-188.dp)/2)
                        else Box(Modifier.padding(top=14.dp)){Deck(false)}
                    }
                    if(wide)Box(Modifier.weight(1f).widthIn(min=312.dp).padding(bottom=26.dp)){Deck(true)}
                }
            }
        }
    }

    @Composable fun Hero(mod:Modifier,compact:Boolean) {
        val c=app.clock
        BoxWithConstraints(mod.clip(RoundedCornerShape(if(full)0.dp else 26.dp))){
            val small=maxWidth<475.dp
            val inset=if(small)20.dp else if(full)56.dp else 32.dp
            val title=app.mix.title
            Image(painterResource(art[app.mix.scene]),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,alignment=BiasAlignment(.56f,0f))
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xD0072424),Color(0x82092224),Color.Transparent),endX=with(LocalDensity.current){maxWidth.toPx()*.82f})))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0x6B00272B)),startY=with(LocalDensity.current){maxHeight.toPx()*.67f})))
            Water(app.mix.scene,c.ratio,app.playing,app.movement)
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp)){
                RoundIcon(if(full)"Close" else "Expand",if(full)"Leave focus view" else "Focus view",cream,Color(0x75062524)){full=!full}
            }
            Column(Modifier.align(Alignment.CenterStart).padding(start=inset,end=12.dp,bottom=28.dp)) {
                Text(title,color=cream,fontSize=if(small)22.sp else 28.sp,fontFamily=FontFamily.Serif,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(end=48.dp))
                Row(Modifier.clip(CircleShape).clickable{overlay="Timer"}.heightIn(min=48.dp).semantics{contentDescription="Change timer, ${c.label}"},verticalAlignment=Alignment.CenterVertically) {
                    Mark("Timer",cream,17)
                    Text(c.label,color=cream,fontWeight=FontWeight.Medium,fontSize=14.sp,modifier=Modifier.padding(horizontal=7.dp))
                    Mark("Down",cream,16)
                }
                val time=stamp(c.display)
                val size=when {full&&!compact->112;small->60;compact->72;else->82}
                Text(time,style=TextStyle(fontSize=((if(time.length>5)size*.72 else size.toDouble())/LocalDensity.current.fontScale.coerceAtLeast(1f)).sp,
                    fontWeight=FontWeight.Medium,letterSpacing=(-2).sp,fontFeatureSettings="tnum",color=cream),maxLines=1)
                Spacer(Modifier.height(if(small)10.dp else 16.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Button(::play,colors=ButtonDefaults.buttonColors(containerColor=cream,contentColor=deep),
                        contentPadding=PaddingValues(horizontal=18.dp,vertical=12.dp),modifier=Modifier.heightIn(min=50.dp)) {
                        Mark(if(app.playing)"Pause" else "Play",deep,20)
                        Spacer(Modifier.width(8.dp))
                        Text(when{app.playing->"Pause";c.done->"Start again";c.elapsed>0->"Resume";else->"Start focus"},fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(8.dp))
                    RoundIcon("Reset","Reset session",cream,Color(0x61041F1D)){if(c.elapsed>0&&!c.done)overlay="Reset" else app.reset()}
                    if(app.loading)CircularProgressIndicator(Modifier.padding(start=8.dp).size(18.dp),color=cream,strokeWidth=2.dp)
                }
            }
        }
    }

    @Composable fun Library(wide:Boolean,available:Dp) {
        var mine by rememberSaveable {mutableStateOf(false)}
        Row(Modifier.fillMaxWidth().heightIn(min=if(wide)72.dp else 54.dp),verticalAlignment=Alignment.CenterVertically){
            Text(if(mine)"Saved mixes" else if(wide)"Soundscapes" else "Explore",color=ink,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,fontSize=22.sp,modifier=Modifier.weight(1f))
            TextButton({mine=!mine}) {Text(if(mine)"All scenes" else "Saved  (${app.saved.size})")}
        }
        val list=if(mine)app.saved else presets
        if(list.isEmpty())Text("Adjust the mixer, then choose Save mix to keep your own soundscape.",color=sub)
        val count=if(wide)3 else 2
        list.chunked(count).forEach{ chunk->
            Row(Modifier.fillMaxWidth().padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                repeat(count){j->
                    val m=chunk.getOrNull(j)
                    if(m==null)Spacer(Modifier.weight(1f)) else {
                        val active=m.title==app.mix.title && m.scene==app.mix.scene
                        val shape=RoundedCornerShape(18.dp)
                        Box(Modifier.weight(1f).height(if(wide)available.coerceIn(116.dp,194.dp) else 120.dp)
                            .clip(shape).background(panel).then(if(active)Modifier.border(3.dp,accent,shape) else Modifier)
                            .semantics{selected=active}.clickable{app.select(m)}.padding(if(active)5.dp else 0.dp).clip(RoundedCornerShape(13.dp))){
                            Image(painterResource(art[m.scene]),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,alignment=BiasAlignment(.56f,0f))
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent,.38f to Color.Transparent,1f to Color(0xDF021D20))))
                            if(active)Box(Modifier.padding(9.dp).size(24.dp).background(cream,CircleShape),contentAlignment=Alignment.Center){Mark("Check",deep,16)}
                            Text(m.title,Modifier.align(Alignment.BottomStart).padding(13.dp,10.dp),fontWeight=FontWeight.SemiBold,color=Color.White,fontSize=15.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                            if(mine) Box(Modifier.align(Alignment.TopEnd)){
                                RoundIcon("Close","Remove ${m.title}",cream,Color(0x99072020)){overlay="Delete ${m.title}"}
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable fun Deck(wide:Boolean) {
        val scroll=if(wide)Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(panel).then(scroll).padding(horizontal=16.dp,vertical=14.dp)){
            Row(Modifier.fillMaxWidth().padding(start=6.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Mixer",fontFamily=FontFamily.Serif,fontSize=24.sp,fontWeight=FontWeight.Bold,color=ink,modifier=Modifier.weight(1f))
                TextButton({overlay="Save mix"}){Mark("Save",accent,19);Text("  Save mix")}
            }
            Text(if(app.mix.levels.any{it>0})"Tap an icon to mute or restore" else "All layers muted  ·  Timer only",color=sub,fontSize=13.sp,modifier=Modifier.padding(start=6.dp,bottom=10.dp))
            listOf(0,1,2,3,4,5,6,7,8,9).forEach {i->
                if(i==8 || i==9)HorizontalDivider(Modifier.padding(vertical=6.dp),color=ink.copy(.1f))
                val v=app.mix.levels[i]
                val title=sources[i]
                val col=if(v>0)accent else sub
                Row(Modifier.fillMaxWidth().heightIn(min=if(wide)52.dp else 56.dp),verticalAlignment=Alignment.CenterVertically) {
                    val empty=i==9 && app.uri==""
                    IconButton(onClick={if(empty) choose.launch(arrayOf("audio/*")) else app.mute(i)},
                        modifier=Modifier.semantics{contentDescription=if(empty)"Add music" else if(v>0)"Mute $title" else "Restore $title"}){
                        Box(Modifier.size(38.dp).background(if(v>0)wash else Color.Transparent,CircleShape),contentAlignment=Alignment.Center){Mark(title,col,21)}
                    }
                    if(empty)TextButton({choose.launch(arrayOf("audio/*"))}){Text("Add your music")}
                    else {
                        Text(title,fontSize=14.sp,fontWeight=if(v>0)FontWeight.SemiBold else FontWeight.Normal,color=if(v>0)ink else sub,modifier=Modifier.widthIn(min=68.dp))
                        val rail=ink.copy(.12f)
                        Slider(value=v.toFloat(),onValueChange={app.level(i,it.roundToInt())},valueRange=0f..100f,
                            modifier=Modifier.weight(1f).semantics{contentDescription="$title volume"}.drawBehind {
                                val r=9.dp.toPx()
                                val end=(size.width-r).coerceAtLeast(r)
                                val x=r+(end-r)*v/100f
                                drawLine(rail,Offset(r,center.y),Offset(end,center.y),5.dp.toPx(),StrokeCap.Round)
                                drawLine(col,Offset(r,center.y),Offset(x,center.y),5.dp.toPx(),StrokeCap.Round)
                                drawCircle(col,if(v>0)7.5.dp.toPx() else 5.dp.toPx(),Offset(x,center.y))
                            },colors=SliderDefaults.colors(thumbColor=Color.Transparent,activeTrackColor=Color.Transparent,inactiveTrackColor=Color.Transparent))
                        Text("$v",fontSize=13.sp,color=col,textAlign=TextAlign.End,modifier=Modifier.width(32.dp))
                    }
                }
                if(i==8)Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    colours.forEachIndexed {j,name->
                        val active=j==app.mix.colour
                        Box(Modifier.heightIn(min=48.dp).clip(CircleShape).semantics{selected=active}
                            .clickable{app.select(app.mix.copy(colour=j));if(v==0)app.mute(8)},contentAlignment=Alignment.Center) {
                            Text(name,color=if(active)MaterialTheme.colorScheme.onPrimary else sub,fontSize=13.sp,modifier=Modifier.background(if(active)accent else wash,CircleShape).padding(9.dp,8.dp))
                        }
                    }
                }
                if(i==9 && app.uri!="") Row(verticalAlignment=Alignment.CenterVertically) {
                    TextButton({choose.launch(arrayOf("audio/*"))},Modifier.weight(1f)){Text(app.musicName,maxLines=1,overflow=TextOverflow.Ellipsis)}
                    RoundIcon("Close","Remove music"){forgetSong()}
                }
            }
        }
    }
}
