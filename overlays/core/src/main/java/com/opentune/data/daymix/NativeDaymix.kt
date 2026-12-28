package com.opentune.data.daymix

import com.opentune.data.MusicRepository
import com.opentune.data.history.PlayRecord
import com.opentune.data.library.LocalPlaylist
import com.opentune.data.library.SongRef
import com.opentune.data.model.BrowseType
import com.opentune.data.model.SearchFilter
import com.opentune.data.model.SearchResult
import com.opentune.data.model.Song
import com.opentune.data.model.durationMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

data class NativeMix(val mix:Daymix,val songs:List<Song>)
data class NativeDiscovery(val songs:List<Song> = emptyList(),val context:String="")
object NativeDaymix {
 // One themed playlist per account/period, kept in memory. Do not page the
 // provider, write discovered songs to the library or interrupt playback.
 private val cache=LinkedHashMap<String,NativeDiscovery>()
 suspend fun discover(owner:String,period:DayPeriod):NativeDiscovery {
  val key="$owner:${period.stamp}"
  synchronized(cache){cache[key]}?.let{return it}
  val result=try {
   withTimeoutOrNull(12_000L) {
    val playlist=MusicRepository.search(DaymixEngine.discoveryQuery(period.key),SearchFilter.PLAYLISTS)
      .mapNotNull{(it as? SearchResult.Browse)?.item}
      .firstOrNull{it.type==BrowseType.PLAYLIST && DaymixEngine.matchesMood(period.key,it.title)}
      ?:return@withTimeoutOrNull NativeDiscovery()
    NativeDiscovery(MusicRepository.daymixSongs(playlist.browseId).take(40),playlist.title)
   } ?: NativeDiscovery()
  } catch(e:CancellationException){throw e}catch(_:Exception){NativeDiscovery()}
  if(result.songs.isNotEmpty()) synchronized(cache){
   cache[key]=result
   while(cache.size>5)cache.remove(cache.keys.first())
  }
  return result
 }
 fun build(liked:List<SongRef>,lists:List<LocalPlaylist>,records:List<PlayRecord>,extras:List<Song>,owner:String,now:Long,extraContext:String="",discovery:NativeDiscovery=NativeDiscovery()):NativeMix {
  val contexts=lists.take(40).flatMap{p->p.songs.take(80).map{it.videoId to p.name}}.groupBy({it.first},{it.second}).mapValues{it.value.joinToString(" ")}
  val local=(liked.take(300).map{it.toSong()}+lists.take(12).flatMap{it.songs.take(25)}.map{it.toSong()}+records.take(300).map{it.toSong()}+extras).distinctBy{it.videoId}
  val localIds=local.map{it.videoId}.toSet()
  val discoveryIds=discovery.songs.map{it.videoId}.toSet()-localIds
  val extraIds=extras.map{it.videoId}.toSet()
  val songs=(local+discovery.songs).distinctBy{it.videoId}
  val byId=songs.associateBy{it.videoId}
  val mix=DaymixEngine.build(songs.map{
   val discovered=it.videoId in discoveryIds
   MixSong(it.videoId,it.title,it.artist,it.thumbnailUrl,contexts[it.videoId] ?: (if(discovered)discovery.context else if(it.videoId in extraIds)extraContext else ""),it.durationMillis(),discovered)
  },records.take(1500).map{MixListen(it.videoId,it.artist,it.playedAt,it.listenedMs,it.durationText.durationMillis())},liked.map{it.videoId}.toSet(),owner,now)
  return NativeMix(mix,mix.songs.mapNotNull{byId[it.id]})
 }
}
