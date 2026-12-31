package moe.melody.music.music

import java.util.Locale

enum class LibraryDisplayMode(val label: String, val visibleInMenu: Boolean = true) {
    SONGS("按歌曲"), ALBUMS("按专辑"), ARTISTS("按艺人", visibleInMenu = false);

    // Keep artist grouping available in code while its library entry is hidden.
    fun visibleMode(): LibraryDisplayMode = if (visibleInMenu) this else SONGS
}

data class LibraryAlbum(val key: String, val name: String, val artist: String, val songs: List<Song>) {
    val fileSize = songs.sumOf { it.fileSizeBytes }
    val addedAt = songs.maxOfOrNull { it.addedAtMs } ?: 0L
    val duration = songs.sumOf { it.durationMs }
}
data class LibraryArtist(val name: String, val songs: List<Song>) {
    val fileSize = songs.sumOf { it.fileSizeBytes }
    val addedAt = songs.maxOfOrNull { it.addedAtMs } ?: 0L
    val duration = songs.sumOf { it.durationMs }
}

/** Group the supplied file library by its metadata, without online matching. */
object LibraryCollections {
    private fun known(value: String): String = value.trim().takeUnless {
        it.isBlank() || it.lowercase(Locale.ROOT) in setOf("未知", "未知专辑", "未知歌手", "未知艺术家", "未知艺人", "<unknown>")
    }.orEmpty()

    private fun normalized(value: String) = value.trim().lowercase(Locale.ROOT)
    private fun folder(song: Song) = song.folderPath.trimEnd('/').ifBlank {
        song.localUri.substringBeforeLast('/', song.localUri)
    }

    /** Keep all credited file artists, including collaborators on individual tracks. */
    fun albumArtists(songs: List<Song>): List<String> =
        (songs.flatMap { SongText.splitArtists(it.albumArtist) } + songs.flatMap { it.artists })
            .map(::known)
            .filter { it.isNotBlank() && normalized(it) !in setOf("群星", "various artists", "various artist") }
            .distinctBy(::normalized)

    fun albums(songs: List<Song>): List<LibraryAlbum> {
        val local = songs
        // Infer a missing album-artist only within the same named album and directory.
        val directoryArtists = local.groupBy { normalized(it.album) to folder(it) }.mapValues { (_, entries) ->
            entries.map { known(it.albumArtist) }.filter(String::isNotBlank)
                .distinctBy(::normalized).singleOrNull().orEmpty()
        }
        val groups = local.groupBy { song ->
            val title = known(song.album)
            val artist = known(song.albumArtist).ifBlank {
                directoryArtists[normalized(song.album) to folder(song)].orEmpty()
            }
            val scope = if (title.isNotBlank() && artist.isNotBlank()) "artist:${normalized(artist)}"
                else "folder:${folder(song)}"
            "${normalized(title)}\u0000$scope"
        }
        return groups.map { (key, entries) ->
            val first = entries.first()
            val artists = albumArtists(entries)
            LibraryAlbum(
                key = key,
                name = known(first.album).ifBlank { folder(first).substringAfterLast('/').ifBlank { "未知专辑" } },
                artist = artists.joinToString(" / ").ifBlank { "未知艺人" },
                songs = entries.sortedWith(compareBy<Song> { it.discNumber.takeIf { n -> n > 0 } ?: 1 }
                    .thenBy { it.trackNumber.takeIf { n -> n > 0 } ?: Int.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }),
            )
        }
    }

    fun albumFor(song: Song, library: List<Song>): LibraryAlbum {
        val available = if (library.any { it.id == song.id }) library else library + song
        return albums(available).first { album -> album.songs.any { it.id == song.id } }
    }

    fun artists(songs: List<Song>): List<LibraryArtist> {
        val grouped = linkedMapOf<String, Pair<String, MutableList<Song>>>()
        songs.forEach { song ->
            val names = song.artists.map(::known).filter(String::isNotBlank).distinctBy(::normalized)
                .ifEmpty { listOf("未知艺人") }
            names.forEach { name -> grouped.getOrPut(normalized(name)) { name to mutableListOf() }.second.add(song) }
        }
        return grouped.values.map { (name, entries) -> LibraryArtist(name, entries) }
    }
}
