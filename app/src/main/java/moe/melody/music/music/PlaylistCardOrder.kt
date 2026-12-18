package moe.melody.music.music

/** The favorites entry participates in presentation order, never in playlist storage. */
internal object PlaylistCardOrder {
    fun orderedIds(saved: List<String>, playlistIds: List<String>): List<String> {
        val available = listOf(MusicLibrary.FAVORITES_PLAYLIST_ID) + playlistIds
        val valid = saved.filter { it in available }.distinct()
        return if (MusicLibrary.FAVORITES_PLAYLIST_ID in valid) {
            valid + available.filterNot { it in valid }
        } else {
            listOf(MusicLibrary.FAVORITES_PLAYLIST_ID) + valid + playlistIds.filterNot { it in valid }
        }
    }

    fun arrange(playlists: List<Playlist>, favorites: Playlist, saved: List<String>): List<Playlist> {
        val entries = (playlists + favorites).associateBy { it.id }
        return orderedIds(saved, playlists.map { it.id }).mapNotNull(entries::get)
    }
}
