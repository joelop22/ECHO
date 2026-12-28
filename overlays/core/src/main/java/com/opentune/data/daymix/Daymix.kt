package com.opentune.data.daymix

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.exp

/** Metadata only: generating a mix never reads or changes the player. */
data class MixSong(val id:String,val title:String,val artist:String,val art:String?=null,val context:String="",val durationMs:Long=0,val discovery:Boolean=false)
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
    // Keep mood detection independent from language/genre labels. These are metadata
    // signals, not audio analysis. Each period has a distinctly different source query.
    private val moods=mapOf(
        "morning" to "\\b(morning|sunrise|coffee|breakfast|uplifting|feel.good|happy|devotional|worship)\\b",
        "noon" to "\\b(afternoon|noon|upbeat|dance|party|workout|energy|energetic|edm|rock)\\b",
        "evening" to "\\b(evening|sunset|golden.hour|indie|mellow|soulful|unwind|acoustic)\\b",
        "night" to "\\b(night|chill|smooth|jazz|relax|slow|lo.fi)\\b",
        "midnight" to "\\b(midnight|after.hours|sleep|ambient|instrumental|quiet|piano|deep.focus|lo.fi)\\b"
    ).mapValues { Regex(it.value,RegexOption.IGNORE_CASE) }
    fun matchesMood(key:String,text:String)=moods[key]?.containsMatchIn(text)==true
    fun discoveryQuery(key:String)=when(key) {
        "morning"->"uplifting morning acoustic music playlist"
        "noon"->"upbeat energy dance music playlist"
        "evening"->"golden hour mellow indie music playlist"
        "night"->"chill night jazz music playlist"
        else->"midnight ambient instrumental quiet music playlist"
    }
    private fun noise(key:String):Double {
        // FNV-1a plus an avalanche; neighbouring IDs/periods must not rank together.
        var h=0x811c9dc5.toInt()
        for(c in key)h=(h xor c.code)*16777619
        h=(h xor (h ushr 16))*0x7feb352d
        h=(h xor (h ushr 15))*0x846ca68b.toInt()
        return ((h xor (h ushr 16)).toLong() and 0xffffffffL)/4294967296.0
    }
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
                score+=weight*(if(skipped)-7.0 else if(e.heardMs>=30_000)2.0 else .25)
                if(!skipped && period(e.at,zone).key==p.key)score+=weight*1.2
            }
            val text=s.title+" "+s.context
            if(matchesMood(p.key,text))score+=12
            else if(moods.keys.any{matchesMood(it,text)})score-=3
            s to (score+noise("$owner:${p.stamp}:${s.id}")*3)
        }.sortedByDescending{it.second}.map{it.first}
        // Reserve up to one third for context-matched tracks not yet heard or liked.
        // Never promote an unthemed discovery simply because it is new.
        val fresh=ranked.filter{it.discovery && it.id !in byId && it.id !in likes &&
            matchesMood(p.key,it.context) && (!moods.keys.any{k->matchesMood(k,it.title)} || matchesMood(p.key,it.title))}
        val freshIds=fresh.map{it.id}.toSet()
        val known=ranked.filter{!it.discovery || it.id in byId || it.id in likes}
        val compatible=known.filter{val text=it.title+" "+it.context;matchesMood(p.key,text)||moods.keys.none{k->matchesMood(k,text)}}
        // If there are enough plausible songs, omit explicitly different moods instead of
        // filling the 30 slots with the same entire library at every boundary.
        val familiar=(if(compatible.size+fresh.size>=12)compatible else known).toMutableList()
        val discoveries=fresh.toMutableList()
        val freshLimit=minOf(discoveries.size,maxOf(10,30-familiar.size))
        val familiarLimit=30-freshLimit
        var newUsed=0
        var familiarUsed=0
        val songs=mutableListOf<MixSong>()
        while(songs.size<30){
            val canNew=discoveries.isNotEmpty()&&newUsed<freshLimit
            val canFamiliar=familiar.isNotEmpty()&&familiarUsed<familiarLimit
            if(!canNew&&!canFamiliar)break
            val wantsNew=canNew&&(!canFamiliar||songs.size%3==2)
            val primary=if(wantsNew)discoveries else familiar
            val secondary=if(wantsNew)familiar else discoveries
            val previous=songs.lastOrNull()?.artist?.lowercase()
            val preferred=primary.indexOfFirst{it.artist.lowercase()!=previous}
            val other=if(if(wantsNew)canFamiliar else canNew)secondary.indexOfFirst{it.artist.lowercase()!=previous} else -1
            val useNew=if(preferred>=0||other<0)wantsNew else !wantsNew
            songs+=if(preferred>=0||other<0)primary.removeAt(preferred.coerceAtLeast(0)) else secondary.removeAt(other)
            if(useNew)newUsed++ else familiarUsed++
        }
        val dominant=songs.take(12).mapNotNull(::tag).groupingBy{it}.eachCount().maxByOrNull{it.value}?.key
        val lead=dominant ?: songs.firstOrNull()?.artist?.substringBefore(',')?.take(30)
        val title=when(p.key){"morning"->if(lead==null)"First Light" else "First Light, $lead";"noon"->if(lead==null)"Afternoon Current" else "$lead Afternoon";"evening"->if(lead==null)"Golden Hour" else "Golden Hour, $lead";"night"->if(lead==null)"After Dark" else "$lead After Dark";else->if(lead==null)"Quiet Hours" else "$lead, After Hours"}
        val newCount=songs.count{it.id in freshIds}
        val hint=if(songs.isEmpty())"Play or like a few songs to make this mix yours" else "${songs.size} songs · ${dominant ?: "For your ${p.label.lowercase()}"}" + (if(newCount>0)" · $newCount new to you" else "")
        return Daymix(title,"${p.label} · $hint",songs,p)
    }
}
