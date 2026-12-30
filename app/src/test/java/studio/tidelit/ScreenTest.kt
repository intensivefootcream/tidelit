package studio.tidelit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import java.io.File
import java.time.Duration
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35], qualifiers="w1280dp-h840dp-land-mdpi")
class ScreenTest {
    @Test fun tablet() = render("tablet",1280,840,1,0)
    @Test @Config(qualifiers="w412dp-h915dp-port-mdpi")
    fun phone() = render("phone",412,915,3,2)
    @Test @Config(qualifiers="w960dp-h650dp-land-mdpi")
    fun window() = render("window",960,650,2,1)
    private fun render(name:String,w:Int,h:Int,themeChoice:Int,scene:Int) {
        val studio=org.robolectric.RuntimeEnvironment.getApplication() as Studio
        studio.themeChoice=themeChoice
        studio.select(presets[scene])
        val ctl=Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity=ctl.get()
        val root=activity.window.decorView
        fun capture(suffix:String) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY))
            root.layout(0,0,w,h)
            val bmp=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bmp))
            val dest=File("build/screens/$name$suffix.png")
            dest.parentFile!!.mkdirs()
            dest.outputStream().use {bmp.compress(Bitmap.CompressFormat.PNG,100,it)}
            check(dest.length()>10000)
        }
        capture("")
        if(name=="phone"){activity.mixer=true;androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications();capture("-mixer")}
        if(name=="tablet"){activity.full=true;androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications();capture("-full")}
        ctl.pause().stop().destroy()
    }
}
