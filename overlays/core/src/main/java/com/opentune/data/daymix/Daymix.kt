package com.opentune.data.daymix

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.exp

/** Metadata only: generating a mix never reads or changes the player. */
data class MixSong(val id:String,val title:String,val artist:String,val art:String?=null,val context:String="",val durationMs:Long=0)
data class MixListen(val id:String,val artist:String,val at:Long,val heardMs:Long,val durationMs:Long=0)
data class DayPeriod(val key:String,val label:String,val nextAt:Long,val stamp:String)
data class Daymix(val title:String,val subtitle:String,val songs:List<MixSong>,val period:DayPeriod)

object DaymixEngine {
    fun period(now:Long=System.currentTimeMillis(),zone:TimeZone=TimeZone.getDefault()):DayPeriod {
        val c=Calendar.getInstance(zone).apply {timeInMillis=now}
        val hour=c.get(Calendar.HOUR_OF_DAY)
        val (key,end)=when(hour) {in 0..4->"midnight" to 5;in 5..10->"morning" to 11;in 11..15->"noon" to 16;in 16..19->"evening" to 20;else->"night" to 24}
        val stamp="${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}:$key:${zone.id}"
        c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0)
        if(end==24){c.add(Calendar.DAY_OF_MONTH,1);c.set(Calendar.HOUR_OF_DAY,0)}else c.set(Calendar.HOUR_OF_DAY,end)
        return DayPeriod(key,key.replaceFirstChar {it.uppercase()},c.timeInMillis,stamp)
    }
    private val tags=listOf("Malayalam" to "malayalam|മലയാള|[\\u0D00-\\u0D7F]", "Tamil" to "tamil|[\\u0B80-\\u0BFF]", "Hindi" to "hindi", "Rock" to "\\brock\\b|guitar|metal", "Acoustic" to "acoustic|unplugged", "Jazz" to "\\bjazz\\b", "Chill" to "chill|ambient|lo.fi|relax", "Devotional" to "devotional|worship|christian", "Dance" to "dance|party|edm").map{it.first to Regex(it.second,RegexOption.IGNORE_CASE)}
    private fun tag(s:MixSong)=tags.firstOrNull{it.second.containsMatchIn(s.title+" "+s.context)}?.first
    private fun noise(key:String):Double=(key.hashCode().toLong().and(0x7fffffff)%10000)/10000.0
    fun build(pool:List<MixSong>,history:List<MixListen>,likes:Set<String>,owner:String,now:Long=System.currentTimeMillis(),zone:TimeZone=TimeZone.getDefault()):Daymix {
        val p=period(now,zone)
        val byId=history.take(1500).groupBy{it.id}
        val affinity=history.take(1500).filter{it.heardMs>=30_000 || it.heardMs==0L}.groupingBy{it.artist.lowercase()}.eachCount()
        val unique=pool.filter{it.id.isNotBlank()&&it.title.isNotBlank()}.distinctBy{it.id}.take(1500)
        val ranked=unique.map {s->
            val events=byId[s.id].orEmpty()
            var score=if(s.id in likes) 5.0 else 0.0
            score+=(affinity[s.artist.lowercase()]?:0).coerceAtMost(8)*.3
            for(e in events.take(12)) {
                val age=(now-e.at).coerceAtLeast(0)/86_400_000.0
                val weight=exp(-age/21)
                val skipped=e.heardMs in 1..14_999 && (e.durationMs<=0 || e.durationMs>45_000)
                score+=weight*(if(skipped)-4.0 else if(e.heardMs>=30_000)2.0 else .25)
                if(!skipped && period(e.at,zone).key==p.key)score+=weight*1.2
            }
            val t=tag(s)
            if((p.key=="morning"&&t in listOf("Acoustic","Devotional"))||(p.key=="noon"&&t in listOf("Rock","Dance"))||(p.key in listOf("night","midnight")&&t in listOf("Chill","Jazz","Acoustic")))score+=2
            s to (score+noise("$owner:${p.stamp}:${s.id}")*2)
        }.sortedByDescending{it.second}.map{it.first}.toMutableList()
        val songs=mutableListOf<MixSong>()
        while(ranked.isNotEmpty()&&songs.size<30){val i=ranked.indexOfFirst{songs.lastOrNull()?.artist?.lowercase()!=it.artist.lowercase()}.coerceAtLeast(0);songs+=ranked.removeAt(i)}
        val dominant=songs.take(12).mapNotNull(::tag).groupingBy{it}.eachCount().maxByOrNull{it.value}?.key
        val lead=dominant ?: songs.firstOrNull()?.artist?.substringBefore(',')?.take(30)
        val title=when(p.key){"morning"->if(lead==null)"First Light" else "First Light, $lead";"noon"->if(lead==null)"Afternoon Current" else "$lead Afternoon";"evening"->if(lead==null)"Golden Hour" else "Golden Hour, $lead";"night"->if(lead==null)"After Dark" else "$lead After Dark";else->if(lead==null)"Quiet Hours" else "$lead, After Hours"}
        val hint=if(songs.isEmpty())"Play or like a few songs to make this mix yours" else "${songs.size} songs · ${dominant ?: "From your listening"}"
        return Daymix(title,"${p.label} · $hint",songs,p)
    }
}
