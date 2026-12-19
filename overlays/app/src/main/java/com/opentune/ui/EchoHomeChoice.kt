package com.opentune.ui

import com.opentune.data.model.ShelfItem
import com.opentune.data.model.Song

/** The hero retains its shape and behaviour; only the source of its playlist changes. */
internal data class EchoHomeChoice(val id:String,val title:String,val subtitle:String,val art:String?,val daily:Boolean=false,val songs:List<Song> = emptyList(),val item:ShelfItem?=null)
internal object EchoHomeChoices {
    fun daily(name:String):Boolean = Regex("\\bdaily\\s+(mix|playlist)\\b",RegexOption.IGNORE_CASE).containsMatchIn(name)
    fun pick(candidates:List<EchoHomeChoice>,previous:String?,seed:Long):EchoHomeChoice? {
        val unique=candidates.distinctBy {it.id}
        unique.firstOrNull {it.id==previous}?.let {return it}
        val pool=unique.filter {it.daily}.ifEmpty {unique}
        if(pool.isEmpty()) return null
        return pool[kotlin.random.Random(seed).nextInt(pool.size)]
    }
}
