package studio.tidelit

import android.animation.ValueAnimator
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.*

val cream=Color(0xFFFFF8E9)
val mint=Color(0xFFABEDDA)
val deep=Color(0xFF103D39)
val peach=Color(0xFFFFB379)
val ink @Composable get()=MaterialTheme.colorScheme.onBackground
val sub @Composable get()=MaterialTheme.colorScheme.onSurfaceVariant
val accent @Composable get()=MaterialTheme.colorScheme.primary
val panel @Composable get()=MaterialTheme.colorScheme.surface
val wash @Composable get()=MaterialTheme.colorScheme.surfaceVariant

val paths=mapOf(
    "Waves" to "M2 7Q5 4 9 7T16 7T22 7M2 12Q5 9 9 12T16 12T22 12M2 17Q5 14 9 17T16 17T22 17",
    "Rain" to "M6 14C0 13 1 5 7 6C11 -1 19 3 19 8C24 9 22 15 18 14M10 12L8 16M15 12L13 16M10 19L9 21M16 19L15 21",
    "Birds" to "M2 19Q7 15 10 8C12 3 18 3 19 8L22 10L18 11Q16 20 7 19ZM7 16Q12 16 13 11M15 8L15.3 8",
    "Wind" to "M2 8H12C19 8 15 0 11 4M4 12H19C24 12 22 6 19 7M2 16H13C18 16 16 23 12 20",
    "Stream" to "M12 2C10 6 5 10 5 15A7 7 0 0 0 19 15C19 10 14 6 12 2ZM9 15Q9 17 11 18",
    "Fire" to "M12 22Q1 20 6 9Q7 13 9 12Q13 8 11 2Q17 5 17 12L19 9Q24 19 12 22ZM11 21Q8 19 13 14Q17 20 13 21",
    "Crickets" to "M19 16A9 9 0 0 1 9 3A9 9 0 1 0 19 16ZM17 3V9M14 6H20M21 11V13M20 12H22",
    "Thunder" to "M14 2L4 14H11L10 22L20 9H13Z",
    "Noise" to "M2 10V14M6 6V18M10 3V21M14 8V16M18 5V19M22 10V14",
    "Music" to "M9 17V6L21 3V15M9 10L21 7M9 17A3.5 2.8 0 1 1 2 17A3.5 2.8 0 1 1 9 17M21 15A3.5 2.8 0 1 1 14 15A3.5 2.8 0 1 1 21 15",
    "Settings" to "M3 7H6M12 7H21M3 17H12M18 17H21M12 7A3 3 0 1 1 6 7A3 3 0 1 1 12 7M18 17A3 3 0 1 1 12 17A3 3 0 1 1 18 17",
    "Help" to "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12M9 9C10 4 18 8 14 11Q12 12 12 14M12 17L12 17.3",
    "Expand" to "M4 9V4H9M15 4H20V9M20 15V20H15M9 20H4V15",
    "Close" to "M5 5L19 19M19 5L5 19",
    "Reset" to "M4 10A8.5 8.5 0 1 1 5 17M4 4V10H10",
    "Timer" to "M21.5 12A9.5 9.5 0 1 1 2.5 12A9.5 9.5 0 1 1 21.5 12M12 6V12L16 14",
    "Down" to "M6 9L12 15L18 9",
    "Save" to "M5 21V5Q5 3 7 3H17Q19 3 19 5V21L12 16ZM9 9H15M12 6V12",
    "Check" to "M5 12L10 17L20 6",
    "Add" to "M4 12H20M12 4V20",
    "Minus" to "M4 12H20",
    "Play" to "M6 3L21 12L6 21Z",
    "Pause" to "M5 4H10V20H5ZM14 4H19V20H14Z"
)
@Composable fun Mark(name:String, tint:Color=ink, size:Int=22) {
    val path=remember(name){PathParser().parsePathString(paths.getValue(name)).toPath()}
    Canvas(Modifier.size(size.dp)){
        scale(this.size.width/24f,this.size.height/24f,Offset.Zero) {
            drawPath(path,tint,style=if(name=="Play"||name=="Pause")Fill else Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}
@Composable fun RoundIcon(name:String,label:String=name,color:Color=ink,bg:Color=Color.Transparent,click:()->Unit) {
    IconButton(onClick=click,modifier=Modifier.semantics{contentDescription=label}) {
        Box(Modifier.size(42.dp).background(bg,CircleShape),contentAlignment=Alignment.Center){ Mark(name,color) }
    }
}

@Composable fun Water(scene:Int,ratio:Float,running:Boolean,motion:Boolean) {
    val animate=motion && ValueAnimator.areAnimatorsEnabled()
    var t by remember{mutableFloatStateOf(0f)}
    LaunchedEffect(animate,running) {
        while(animate && running) {delay(60);t=(t+.06f)%3600f}
    }
    Canvas(Modifier.fillMaxSize()) {
        val w=size.width; val h=size.height; val unit=1.dp.toPx()
        val y=h-25*unit
        val x=30*unit+(w-60*unit)*ratio
        for(i in 0..15) {
            val a=(i*.382f+.012f*sin(t*.4f+i))%1f*w
            val b=h*(.81f+.12f*((i*7)%17)/17)+unit*1.7f*sin(t+i)
            drawLine(cream.copy(.27f),Offset(a,b),Offset(a+unit*(6+i%4*4),b),unit,StrokeCap.Round)
        }
        if(scene==2 || scene==4) {
            for(i in 1..16)drawCircle(cream.copy(.6f+.35f*sin(t*1.5f+i)),unit*(1+i%3*.25f),Offset(w*(.48f+i%7*.07f),h*(.06f+(i*11%17)*.021f)))
        } else if(scene==1 || scene==5) {
            for (i in 1..44) {
                val a=(i*.618f%1f)*w; val b=((i*.392f+t*(if(scene==1).25f else .04f))%1f)*h
                if(scene==5) drawCircle(cream.copy(.55f),unit*1.5f,Offset(a+unit*5*sin(i+t),b))
                else drawLine(cream.copy(.3f),Offset(a,b),Offset(a-unit*2,b+unit*9),unit)
            }
        } else {
            for(i in 0..2) {
                val bx=w*(.54f+.074f*sin(.19f*t)+.042f*i)
                val by=h*(.21f-.05f*(i%2)+.028f*sin(.54f*t+i))
                val span=unit*(if(i==1)9 else 6)
                val lift=span*(.38f+.25f*sin(2*t+i))
                drawPath(Path().apply{
                    moveTo(bx-span,by-lift)
                    quadraticBezierTo(bx-span*.35f,by-lift,bx,by)
                    quadraticBezierTo(bx+span*.4f,by-lift,bx+span,by-lift)
                },deep,style=Stroke(unit*1.7f,cap=StrokeCap.Round))
            }
        }
        drawLine(cream.copy(.42f),Offset(25*unit,y),Offset(w-25*unit,y),unit*1.7f,StrokeCap.Round)
        drawLine(mint,Offset(25*unit,y),Offset(x,y),unit*2.7f,StrokeCap.Round)
        drawCircle(cream,3*unit,Offset(w-25*unit,y))
        translate(x,y+sin(t*1.6f)*unit*1.4f) {
            scale(unit,unit,Offset.Zero) {
                rotate(3f*sin(t*1.7f),Offset.Zero) {
                    drawPath(Path().apply {moveTo(-1f,-25f);lineTo(-1f,-5f);lineTo(-12f,-5f);close()},cream)
                    drawPath(Path().apply {moveTo(1f,-20f);lineTo(11f,-5f);lineTo(1f,-5f);close()},peach)
                    drawPath(Path().apply {moveTo(-15f,-3f);lineTo(15f,-3f);lineTo(9f,3f);lineTo(-9f,3f);close()},cream)
                }
            }
        }
    }
}
