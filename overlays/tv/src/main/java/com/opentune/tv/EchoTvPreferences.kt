package com.opentune.tv

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class EchoTvAppearance(val glass:String="Liquid",val reduceMotion:Boolean=false,val night:Boolean=false,val nightView:String="Dim player",val dim:Int=50,val scheduled:Boolean=false)
internal object EchoTvPreferences {
    private var prefs:SharedPreferences?=null
    private val mutable=MutableStateFlow(EchoTvAppearance())
    val state=mutable.asStateFlow()
    fun init(context:Context) {
        val p=context.getSharedPreferences("echo_tv_design",Context.MODE_PRIVATE);prefs=p
        mutable.value=EchoTvAppearance(p.getString("glass","Liquid")?:"Liquid",p.getBoolean("motion",false),p.getBoolean("night",false),p.getString("night_view","Dim player")?:"Dim player",p.getInt("dim",50).coerceIn(20,80),p.getBoolean("scheduled",false))
    }
    fun update(block:(EchoTvAppearance)->EchoTvAppearance) {
        val next=block(mutable.value);mutable.value=next
        prefs?.edit()?.putString("glass",next.glass)?.putBoolean("motion",next.reduceMotion)?.putBoolean("night",next.night)?.putString("night_view",next.nightView)?.putInt("dim",next.dim)?.putBoolean("scheduled",next.scheduled)?.apply()
    }
}
