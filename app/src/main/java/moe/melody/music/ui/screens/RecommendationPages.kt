package moe.melody.music.ui.screens

import moe.melody.music.music.Song

/** A fixed list snapshot; old pager intervals can still request removed indices. */
internal class RecommendationPages(songs: List<Song>) {
    val songs: List<Song> = songs.toList()
    val size: Int get() = songs.size

    fun songAt(index: Int): Song? = songs.getOrNull(index)

    fun keyAt(index: Int): String = songAt(index)?.let {
        "recommendation:$index:${it.source}\u0000${it.id}"
    } ?: "recommendation:removed:$index"
}
