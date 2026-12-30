package studio.tidelit

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog

@Composable private fun Step(name:String,value:Int,range:IntRange,update:(Int)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(name,Modifier.weight(1f),fontSize=14.sp)
        RoundIcon("Minus","Reduce $name",bg=wash){update((value-1).coerceIn(range))}
        Text(value.toString(),Modifier.padding(horizontal=7.dp),fontWeight=FontWeight.Bold)
        RoundIcon("Add","Increase $name",bg=wash){update((value+1).coerceIn(range))}
    }
}

@Composable fun MainActivity.Panels() {
    val title=overlay
    val close={overlay=""}
    val deleting=title.startsWith("Delete ")
    Dialog(onDismissRequest=close) {
        Surface(color=panel,shape=RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(when{deleting->"Delete mix?";title=="Help"->"A quick tour";else->title},Modifier.weight(1f),
                        color=ink,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,fontSize=24.sp)
                    RoundIcon("Close",click=close)
                }
                when(title) {
                    "Timer" -> {
                        var plan by remember{mutableStateOf(app.clock.plan)}
                        (plans+Plan("Custom",30,5,3)).forEach{item->
                            val active=plan.name==item.name
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if(active)wash else Color.Transparent)
                                .semantics{selected=active}.clickable{plan=item}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f)){
                                    Text(item.name,color=ink,fontWeight=FontWeight.SemiBold)
                                    Text(when{
                                        item.name=="Custom"->"Choose your own intervals"
                                        item.work==0->"Count up until you stop"
                                        item.rest==0->"One session · ${plan.takeIf{active}?.work?:item.work} min"
                                        else->"${item.rounds} × ${item.work} min  ·  ${item.rest} min breaks"
                                    },color=sub,fontSize=13.sp)
                                }
                                if(active)Mark("Check",accent)
                            }
                        }
                        if(plan.name=="Custom" || plan.name=="Countdown")
                            Step("Focus (min)",plan.work,1..180){plan=plan.copy(work=it)}
                        if(plan.name=="Custom"){
                            Step("Break (min)",plan.rest,1..45){plan=plan.copy(rest=it)}
                            Step("Rounds",plan.rounds,1..12){plan=plan.copy(rounds=it)}
                        }
                        if(app.clock.elapsed>0 && !app.clock.done)Text("Applying a timer resets this session.",color=sub,fontSize=14.sp)
                        Button({app.reset(plan);close()},Modifier.fillMaxWidth()){Text("Set timer")}
                    }
                    "Settings" -> {
                        Text("Appearance",fontWeight=FontWeight.Bold)
                        listOf("System","Light","Dark","AMOLED").chunked(2).forEachIndexed{row,options->
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                options.forEachIndexed{col,name->
                                    val j=row*2+col
                                    FilterChip(app.themeChoice==j,{app.themeChoice=j;app.store()},{Text(name)},Modifier.weight(1f),
                                        colors=FilterChipDefaults.filterChipColors(selectedContainerColor=wash,selectedLabelColor=ink))
                                }
                            }
                        }
                        ToggleLine("Animate landscapes",app.movement){app.movement=it;app.store()}
                        Text("Recording crossfade",fontWeight=FontWeight.Bold)
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            listOf(2,5,8,12).forEach{n->
                                FilterChip(app.fade==n,{app.fade=n;app.store();app.select(app.mix)},{Text("${n}s")},
                                    colors=FilterChipDefaults.filterChipColors(selectedContainerColor=wash,selectedLabelColor=ink))
                            }
                        }
                        Text("Longer overlaps soften repeat points. Capped at a third of each recording.",color=sub,fontSize=13.sp)
                        if(Build.VERSION.SDK_INT>=33)OutlinedButton({
                            runCatching {
                                getSystemService(StatusBarManager::class.java).requestAddTileService(
                                    ComponentName(this@Panels,QuickTile::class.java),"Tidelit",AndroidIcon.createWithResource(this@Panels,R.drawable.sail),
                                    mainExecutor){if(it==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)app.message("The tile is already available.")}
                            }.onFailure {app.message("Use Edit in Quick Settings to add Tidelit.")}
                        }){Text("Add Quick Settings tile")}
                        else Text("In Quick Settings, tap Edit to add Tidelit.",color=sub)
                        HorizontalDivider(color=wash)
                        ToggleLine("Check for updates daily",app.auto){app.auto=it;app.store();if(it)app.check()}
                        Text("Optional. On launch, check GitHub for a new APK. Installation stays manual. Audio stays on your device.",color=sub,fontSize=13.sp)
                        TextButton({if(app.update!="")browse("$REPO/releases/latest") else app.check(true)}){
                            Text(if(app.update!="")"Get ${app.update}" else "Check for updates")
                        }
                        TextButton({browse("$REPO/blob/main/RECORDINGS.md")}){Text("Recording credits ↗")}
                        Text("Tidelit 1.0  ·  intensivefootcream",color=sub,fontSize=12.sp)
                    }
                    "Help" -> {
                        listOf(
                            "1   Choose a place" to "Select a soundscape and tap Start focus. You can change scenes without restarting the timer.",
                            "2   Set your pace" to "Tap the timer name to choose intervals or count up. The boat follows each interval, or each hour in open mode. Breaks begin automatically at lower volume.",
                            "3   Make it yours" to "Drag a level or tap its icon to mute. Select a noise colour, add a local song, then save your mix. Recording overlaps are adjustable in Settings.",
                            "4   Keep it close" to "Add the Quick Settings tile, or long-press Tidelit for Play or pause. Launchers that support links can open tidelit://toggle.",
                            "Keyboard" to "Space · Play or pause\n1–6 · Soundscapes\nF · Focus view     T · Timer\nM · Mixer on compact screens\nH · Help     S · Settings     Esc · Back"
                        ).forEach{(n,v)->Text(n,fontWeight=FontWeight.Bold);Text(v,fontSize=14.sp,color=sub)}
                        Button(close,Modifier.fillMaxWidth()){Text("Got it")}
                    }
                    "Save mix" -> {
                        var name by remember{mutableStateOf("")}
                        OutlinedTextField(name,{name=it.take(28)},label={Text("Name your mix")},singleLine=true)
                        val exists=(presets+app.saved).any{it.title.equals(name.trim(),true)}
                        if(exists)Text("Choose a different name.",color=sub)
                        Text("Stores the landscape, noise colour and levels. Music uses the current local file.",color=sub,fontSize=14.sp)
                        Button({
                            val m=app.mix.copy(title=name.trim())
                            app.saved=listOf(m)+app.saved
                            app.select(m)
                            app.message("Added to Saved")
                            close()
                        },Modifier.fillMaxWidth(),enabled=name.isNotBlank()&&!exists){Text("Save mix")}
                    }
                    else -> {
                        Text(if(deleting)"Remove “${title.removePrefix("Delete ")}” from Saved?" else "End this session and reset the clock? Your mix will stay as it is.")
                        Button({
                            if(deleting){app.saved=app.saved.filterNot{it.title==title.removePrefix("Delete ")};app.store()}
                            else app.reset()
                            close()
                        },Modifier.fillMaxWidth()){Text(if(deleting)"Delete" else "Reset session")}
                    }
                }
            }
        }
    }
}

@Composable fun ToggleLine(title:String,on:Boolean,change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(title,Modifier.weight(1f),fontSize=14.sp)
        Switch(on,change,Modifier.semantics{contentDescription=title})
    }
}
