package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningAlbumsTest {
    private fun track(id: String, album: String = "糟糕的日子里", artist: String = "艺人",
        source: String = "local", albumId: String = "", duration: Long = 100): ListeningTrack = ListeningTrack(
        Song(id, id, listOf(artist), album, "", "", source = source,
            albumId = albumId, albumArtist = artist), duration, 1)

    @Test fun localAndCloudCopiesContributeToOneStatisticsAlbum() {
        val albums = groupListeningAlbums(listOf(track("a"), track("b", source = "cloud", duration = 200)))
        assertEquals(1, albums.size)
        assertEquals(300L, albums.single().durationMs)
        assertEquals("b", albums.single().song.id)
    }

    @Test fun identicalTitlesByDifferentArtistsRemainSeparate() {
        assertEquals(2, groupListeningAlbums(listOf(track("a"), track("b", artist = "另一个艺人"))).size)
    }

    @Test fun anIdAliasReconnectsIncompleteMetadata() {
        val albums = groupListeningAlbums(listOf(track("a", album = "", albumId = "42"),
            track("b", albumId = "42"), track("c", source = "cloud")))
        assertEquals(1, albums.size)
        assertEquals(300L, albums.single().durationMs)
    }

    @Test fun unknownAlbumsWithoutIdsStayIndependent() {
        assertEquals(2, groupListeningAlbums(listOf(track("a", album = "未知专辑"), track("b", album = ""))).size)
    }

    @Test fun sourceSpecificIdsDoNotMergeUnrelatedAlbums() {
        assertEquals(2, groupListeningAlbums(listOf(track("a", albumId = "42"),
            track("b", album = "另一个专辑", albumId = "42", source = "cloud"))).size)
    }
}
