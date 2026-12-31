package moe.melody.music.ui.screens

import moe.melody.music.music.HiddenLibrary
import moe.melody.music.music.LibraryCollections
import moe.melody.music.music.LocalLibrary
import moe.melody.music.music.MusicFreePlatforms
import moe.melody.music.music.MusicFreePluginStore
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import moe.melody.music.music.WebDavApi
import moe.melody.music.music.trackKey
import moe.melody.music.ui.components.MusicContainerDestination

/** Keep the card's retained transition and its click route on the same album. */
internal fun recommendationAlbumDestination(song: Song, cover: String): MusicContainerDestination.Album {
    if (song.isLocal || song.isCloud) {
        val library = if (song.isCloud) {
            (WebDavApi.cachedSongs() + MusicLibrary.history.value + MusicLibrary.favorites.value +
                MusicLibrary.playlists.value.flatMap { it.songs })
                .filter(Song::isCloud).distinctBy(Song::trackKey)
        } else LocalLibrary.songs.value
        val visible = HiddenLibrary.visibleSongs(library, HiddenLibrary.songIds.value, HiddenLibrary.folders.value)
        val album = LibraryCollections.albumFor(song, visible)
        return MusicContainerDestination.Album(
            name = album.name, artist = album.artist, librarySongs = album.songs,
            pluginId = if (song.isCloud) "cloud" else "", localOnly = !song.isCloud, cover = cover,
        )
    }
    val entry = StreamApi.entrySong(song)
    val pluginId = StreamApi.entryPluginId(song).ifBlank {
        val platform = MusicFreePlatforms.normalize(entry.source)
        if (platform == MusicFreePlatforms.OTHER) "" else {
            MusicFreePluginStore.enabledPlugins().firstOrNull {
                MusicFreePlatforms.normalize(it.name) == platform
            }?.id.orEmpty()
        }
    }
    return MusicContainerDestination.Album(
        name = entry.albumText, artist = entry.albumArtist.ifBlank { entry.artistText },
        albumId = entry.albumId, albumMid = entry.albumMid, pluginId = pluginId, cover = cover,
    )
}
