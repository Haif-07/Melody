package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SongTrackKeyTest {
    private val song = Song("123", "歌", emptyList(), "", "", "", source = "local")

    @Test fun sameIdsFromDifferentSourcesHaveDifferentKeys() {
        assertNotEquals(song.trackKey, song.copy(source = "cloud").trackKey)
    }

    @Test fun metadataUpdatesKeepTheSameRecordingKey() {
        assertEquals(song.trackKey, song.copy(name = "新标题", cover = "新封面").trackKey)
    }
}
