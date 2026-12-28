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
 @Test fun periodChangesMembershipAndReservesThemedDiscovery(){
  val themes=listOf(6 to "Uplifting morning",13 to "Upbeat dance",17 to "Golden hour mellow",21 to "Chill night",2 to "Midnight ambient")
  val local=(0..79).map{MixSong("local-$it","Track $it","Artist ${it%8}")}
  val discovered=themes.flatMapIndexed {i,(_,theme)->(0..13).map{j->MixSong("$i-new-$j","Track $j","New ${j%4}",context=theme,discovery=true)}}
  val bad=MixSong("bad","Party dance","Wrong",context="Midnight ambient",discovery=true)
  val sets=themes.mapIndexed {i,(hour,_)->
   val mix=DaymixEngine.build(local+discovered+bad,emptyList(),emptySet(),"owner",at(hour),zone)
   assertEquals(30,mix.songs.size);assertEquals(30,mix.songs.map{it.id}.toSet().size)
   assertEquals(10,mix.songs.count{it.discovery});assertTrue(mix.songs.filter{it.discovery}.all{it.id.startsWith("$i-new-")})
   assertTrue(mix.subtitle.contains("10 new to you"))
   mix.songs.map{it.id}.toSet()
  }
  for(i in sets.indices)for(j in i+1 until sets.size)assertTrue(sets[i].intersect(sets[j]).size<25)
 }
 @Test fun discoveryOnlyAndOfflineFallbackAreSafe(){
  val only=MixSong("new","Neutral title","Artist",context="Morning coffee",discovery=true)
  assertEquals(listOf("new"),DaymixEngine.build(listOf(only),emptyList(),emptySet(),"owner",at(6),zone).songs.map{it.id})
  assertTrue(DaymixEngine.build(listOf(only),emptyList(),emptySet(),"owner",at(21),zone).songs.isEmpty())
  assertEquals(5,listOf("morning","noon","evening","night","midnight").map(DaymixEngine::discoveryQuery).toSet().size)
 }
 @Test fun distinctKnownMoodsChangeMembershipOffline(){
  val pool=listOf("morning","noon","evening","night","midnight").flatMap {theme->(0..11).map{MixSong("$theme-$it","Song $it","Artist $it",context=theme)}}
  val am=DaymixEngine.build(pool,emptyList(),emptySet(),"owner",at(6),zone).songs
  val late=DaymixEngine.build(pool,emptyList(),emptySet(),"owner",at(2),zone).songs
  assertEquals(12,am.size);assertEquals(12,late.size);assertTrue(am.none{a->late.any{it.id==a.id}})
 }
}
