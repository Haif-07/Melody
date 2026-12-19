package moe.melody.music.ui.utils

import moe.melody.music.music.Song
import moe.melody.music.music.LibraryDisplayMode

enum class LibrarySortKey(val label: String) {
    TITLE("标题"),
    ARTIST("歌手"),
    ALBUM("专辑"),
    FILE_SIZE("文件大小"),
    ADDED_TIME("添加时间"),
    DURATION("时长"),
}

enum class LibrarySortTarget {
    LOCAL,
    CLOUD,
    FOLDER,
}

data class LibrarySortSelection(
    val key: LibrarySortKey = LibrarySortKey.TITLE,
    val descending: Boolean = false,
)

data class LibrarySortState(
    val local: LibrarySortSelection = LibrarySortSelection(),
    val cloud: LibrarySortSelection = LibrarySortSelection(),
    val folder: LibrarySortSelection = LibrarySortSelection(),
)

fun List<Song>.sortedForLibrary(
    key: LibrarySortKey,
    descending: Boolean,
): List<Song> {
    if (isEmpty()) return this
    val comparator: Comparator<Song> = when (key) {
        LibrarySortKey.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        LibrarySortKey.ARTIST -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.artistText }
        LibrarySortKey.ALBUM -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.albumText }
        LibrarySortKey.FILE_SIZE -> compareBy { it.fileSizeBytes }
        LibrarySortKey.ADDED_TIME -> compareBy { it.addedAtMs }
        LibrarySortKey.DURATION -> compareBy { it.durationMs }
    }
    return sortedWith(if (descending) comparator.reversed() else comparator)
}

fun LibraryDisplayMode.sortKeys(): List<LibrarySortKey> = when (this) {
    LibraryDisplayMode.SONGS -> LibrarySortKey.entries
    LibraryDisplayMode.ALBUMS -> listOf(LibrarySortKey.ALBUM, LibrarySortKey.ARTIST,
        LibrarySortKey.FILE_SIZE, LibrarySortKey.ADDED_TIME, LibrarySortKey.DURATION)
    LibraryDisplayMode.ARTISTS -> listOf(LibrarySortKey.ARTIST,
        LibrarySortKey.FILE_SIZE, LibrarySortKey.ADDED_TIME, LibrarySortKey.DURATION)
}

fun LibrarySortKey.forDisplayMode(mode: LibraryDisplayMode): LibrarySortKey =
    takeIf { it in mode.sortKeys() } ?: mode.sortKeys().first()

fun LibrarySortKey.labelFor(mode: LibraryDisplayMode): String = when {
    this == LibrarySortKey.ALBUM && mode == LibraryDisplayMode.ALBUMS -> "专辑名"
    this == LibrarySortKey.ARTIST && mode == LibraryDisplayMode.ALBUMS -> "专辑艺人"
    this == LibrarySortKey.ARTIST && mode == LibraryDisplayMode.ARTISTS -> "艺人名"
    this == LibrarySortKey.FILE_SIZE && mode != LibraryDisplayMode.SONGS -> "总文件大小"
    this == LibrarySortKey.DURATION && mode != LibraryDisplayMode.SONGS -> "总时长"
    else -> label
}
