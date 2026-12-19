package com.opentune.tv

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class EchoTvAppearance(
    val glass:String="Minimal",val reduceMotion:Boolean=false,val night:Boolean=false,
    val nightView:String="Lyrics",val dim:Int=75,val scheduled:Boolean=false,
    val nightBrightness:Int=25,val gradient:Int=50,
)
internal object EchoTvPreferences {
    private var prefs:SharedPreferences?=null
    private val mutable=MutableStateFlow(EchoTvAppearance())
    val state=mutable.asStateFlow()
    fun init(context:Context) {
        val p=context.getSharedPreferences("echo_tv_design",Context.MODE_PRIVATE);prefs=p
        val view=when(p.getString("night_view","Lyrics")) {"Dim player"->"Artwork";"Dark screen"->"Black screen";"Artwork"->"Artwork";"Black screen"->"Black screen";else->"Lyrics"}
        val brightness=p.getInt("night_brightness",100-p.getInt("dim",75)).coerceIn(5,100)
        mutable.value=EchoTvAppearance(p.getString("glass","Minimal")?:"Minimal",p.getBoolean("motion",false),false,view,100-brightness,p.getBoolean("scheduled",false),brightness,p.getInt("gradient",50).coerceIn(0,100))
    }
    fun update(block:(EchoTvAppearance)->EchoTvAppearance) {
        val raw=block(mutable.value)
        val next=raw.copy(nightBrightness=raw.nightBrightness.coerceIn(5,100),gradient=raw.gradient.coerceIn(0,100))
        mutable.value=next
        prefs?.edit()?.putString("glass",next.glass)?.putBoolean("motion",next.reduceMotion)?.putString("night_view",next.nightView)
            ?.putInt("dim",100-next.nightBrightness)?.putBoolean("scheduled",next.scheduled)?.putInt("night_brightness",next.nightBrightness)?.putInt("gradient",next.gradient)?.apply()
    }
}
