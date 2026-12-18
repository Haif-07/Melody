package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PlaylistCardOrderTest {
    private val favorite = MusicLibrary.FAVORITES_PLAYLIST_ID

    @Test fun firstLaunchKeepsFavoritesAndCurrentPlaylistOrder() {
        assertEquals(listOf(favorite, "a", "b"), PlaylistCardOrder.orderedIds(emptyList(), listOf("a", "b")))
    }

    @Test fun favoritesCanMoveBetweenNormalPlaylistsAndKeepPosition() {
        val saved = listOf("b", favorite, "a")
        assertEquals(saved, PlaylistCardOrder.orderedIds(saved, listOf("a", "b")))
    }

    @Test fun deletedAndDuplicateIdsDisappearWhileNewPlaylistsAreAppended() {
        assertEquals(listOf("b", favorite, "new"),
            PlaylistCardOrder.orderedIds(listOf("deleted", "b", favorite, "b"), listOf("b", "new")))
    }

    @Test fun missingFavoritesAreRestoredWithoutDuplicatingOrReplacingPlaylistContents() {
        val current = Playlist(id = "a", name = "更新后的歌单")
        val favorites = Playlist(id = favorite, name = "最爱歌曲")
        val result = PlaylistCardOrder.arrange(listOf(current), favorites, listOf("a", "unknown"))
        assertEquals(listOf(favorite, "a"), result.map { it.id })
        assertSame(current, result[1])
        assertSame(favorites, result[0])
    }
}
