package com.opentune.data.daymix

import com.opentune.data.history.PlayRecord
import com.opentune.data.library.LocalPlaylist
import com.opentune.data.library.SongRef
import com.opentune.data.model.Song
import com.opentune.data.model.durationMillis

data class NativeMix(val mix:Daymix,val songs:List<Song>)
object NativeDaymix {
 fun build(liked:List<SongRef>,lists:List<LocalPlaylist>,records:List<PlayRecord>,extras:List<Song>,owner:String,now:Long,extraContext:String=""):NativeMix {
  val contexts=lists.take(40).flatMap{p->p.songs.take(80).map{it.videoId to p.name}}.groupBy({it.first},{it.second}).mapValues{it.value.joinToString(" ")}
  val songs=(liked.take(300).map{it.toSong()}+lists.take(12).flatMap{it.songs.take(25)}.map{it.toSong()}+records.take(300).map{it.toSong()}+extras).distinctBy{it.videoId}
  val byId=songs.associateBy{it.videoId}
  val mix=DaymixEngine.build(songs.map{MixSong(it.videoId,it.title,it.artist,it.thumbnailUrl,contexts[it.videoId] ?: extraContext,it.durationMillis())},records.take(1500).map{MixListen(it.videoId,it.artist,it.playedAt,it.listenedMs,it.durationText.durationMillis())},liked.map{it.videoId}.toSet(),owner,now)
  return NativeMix(mix,mix.songs.mapNotNull{byId[it.id]})
 }
}
