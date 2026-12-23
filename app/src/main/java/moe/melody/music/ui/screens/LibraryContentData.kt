package moe.melody.music.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.melody.music.music.HiddenLibrary
import moe.melody.music.music.LibraryAlbum
import moe.melody.music.music.LibraryArtist
import moe.melody.music.music.LibraryCollections
import moe.melody.music.music.LibraryDisplayMode
import moe.melody.music.music.LruCacheMap
import moe.melody.music.music.Song
import moe.melody.music.ui.utils.IndexedSongs
import moe.melody.music.ui.utils.LibrarySortKey
import moe.melody.music.ui.utils.sortedForLibraryIndexed

internal data class LibraryContentData(
    val visibleSongs: List<Song>,
    val index: IndexedSongs,
    val albums: List<LibraryAlbum>,
    val artists: List<LibraryArtist>,
)

/** StateFlow lists are immutable snapshots; key by identity without hashing every song. */
private class LibraryContentRequest(
    val songs: List<Song>,
    val hiddenIds: Set<String>,
    val hiddenFolders: Set<String>,
    val mode: LibraryDisplayMode,
    val sort: LibrarySortKey,
    val descending: Boolean,
    val local: Boolean,
) {
    override fun equals(other: Any?): Boolean = other is LibraryContentRequest &&
        songs === other.songs && hiddenIds === other.hiddenIds && hiddenFolders === other.hiddenFolders &&
        mode == other.mode && sort == other.sort && descending == other.descending && local == other.local

    override fun hashCode(): Int {
        var result = System.identityHashCode(songs)
        result = 31 * result + System.identityHashCode(hiddenIds)
        result = 31 * result + System.identityHashCode(hiddenFolders)
        result = 31 * result + mode.hashCode()
        result = 31 * result + sort.hashCode()
        result = 31 * result + descending.hashCode()
        return 31 * result + local.hashCode()
    }
}

private val libraryContentCache = LruCacheMap<LibraryContentRequest, LibraryContentData>(6)

@Composable
internal fun rememberLibraryContentData(
    songs: List<Song>,
    hiddenIds: Set<String>,
    hiddenFolders: Set<String>,
    mode: LibraryDisplayMode,
    sort: LibrarySortKey,
    descending: Boolean,
    local: Boolean = true,
): State<LibraryContentData?> {
    // This key compares snapshot identities; remember(list, ...) would first run
    // structural list equality for newly emitted but otherwise identical songs.
    val request = LibraryContentRequest(songs, hiddenIds, hiddenFolders, mode, sort, descending, local)
    return produceState(libraryContentCache[request], request) {
        libraryContentCache[request]?.let { value = it; return@produceState }
        value = withContext(Dispatchers.Default) {
            val visible = if (local) HiddenLibrary.visibleSongs(request.songs, request.hiddenIds, request.hiddenFolders)
                else request.songs.filterNot { HiddenLibrary.isFolderHidden(it.folderPath, request.hiddenFolders) }
            val index = if (mode == LibraryDisplayMode.SONGS) visible.sortedForLibraryIndexed(sort, descending)
                else IndexedSongs(visible, emptyMap())
            val albums = if (mode == LibraryDisplayMode.ALBUMS)
                LibraryCollections.albums(visible).sortedLibraryAlbums(sort, descending) else emptyList()
            val artists = if (mode == LibraryDisplayMode.ARTISTS)
                LibraryCollections.artists(visible).sortedLibraryArtists(sort, descending) else emptyList()
            LibraryContentData(visible, index, albums, artists).also { libraryContentCache[request] = it }
        }
    }
}
