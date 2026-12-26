package com.opentune.data.daymix
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
class EchoDaymixTest {
 private val zone=TimeZone.getTimeZone("Asia/Kolkata")
 private fun at(hour:Int)=Calendar.getInstance(zone).apply {set(2026,11,26,hour,0,0);set(Calendar.MILLISECOND,0)}.timeInMillis
 @Test fun allBoundaries(){listOf(0 to "midnight",4 to "midnight",5 to "morning",10 to "morning",11 to "noon",15 to "noon",16 to "evening",19 to "evening",20 to "night",23 to "night").forEach{(h,p)->assertEquals(p,DaymixEngine.period(at(h),zone).key)};assertEquals(at(5),DaymixEngine.period(at(0),zone).nextAt);assertTrue(DaymixEngine.period(at(23),zone).nextAt>at(23))}
 @Test fun deterministicDiverseAndLikes(){val pool=(0..35).map{MixSong("$it","Track $it",if(it%2==0)"A" else "B")};val one=DaymixEngine.build(pool,emptyList(),setOf("34"),"owner",at(14),zone);assertEquals(one,DaymixEngine.build(pool,emptyList(),setOf("34"),"owner",at(14),zone));assertEquals("34",one.songs.first().id);assertEquals(30,one.songs.size);assertTrue(one.songs.zipWithNext().all{it.first.artist!=it.second.artist})}
 @Test fun skipsPenalizedEmptySafeAndNameUsesMetadata(){val pool=listOf(MixSong("a","Rock radio","Artist"),MixSong("b","Rock favourites","Other"));val mix=DaymixEngine.build(pool,listOf(MixListen("a","Artist",at(12),5000,180000)),emptySet(),"x",at(13),zone);assertEquals("b",mix.songs.first().id);assertTrue(mix.title.contains("Rock"));assertTrue(DaymixEngine.build(emptyList(),emptyList(),emptySet(),"x",at(13),zone).songs.isEmpty())}
 @Test fun timezoneAndDateArePartOfRefreshKey(){assertNotEquals(DaymixEngine.period(at(6),zone).stamp,DaymixEngine.period(at(6),TimeZone.getTimeZone("UTC")).stamp);assertNotEquals(DaymixEngine.period(at(6),zone).stamp,DaymixEngine.period(at(6)+86400000,zone).stamp)}
}
