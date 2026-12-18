package moe.melody.music.ui.screens

import moe.melody.music.music.Song
import org.junit.Assert.*
import org.junit.Test

class RecommendationPagesTest {
    private fun song(id: String, source: String = "test") =
        Song(id = id, name = id, artists = emptyList(), album = "", picId = "", lyricId = "", source = source)

    @Test fun retainedCallbacksReadNewPagesAfterPlaybackAddsHistory() {
        var current = RecommendationPages(listOf(song("initial")))
        val count = { current.size }
        val key = { index: Int -> current.keyAt(index) }
        val content = { index: Int -> current.songAt(index) }
        assertEquals(1, count())
        current = RecommendationPages(listOf(song("initial"), song("played")))
        assertEquals(2, count())
        assertEquals("played", content(1)?.id)
        assertNotEquals(key(0), key(1))
    }

    @Test fun retainedCallbacksReadRefreshedPagesEvenAfterShrinkOrClear() {
        var current = RecommendationPages(List(7) { song("$it") })
        val count = { current.size }
        val key = { index: Int -> current.keyAt(index) }
        val content = { index: Int -> current.songAt(index) }
        assertNotNull(content(6))
        current = RecommendationPages(listOf(song("replacement")))
        assertEquals(1, count())
        assertEquals("replacement", content(0)?.id)
        assertNull(content(1))
        assertNull(content(6))
        assertNotEquals(key(0), key(1))
        assertNotEquals(key(1), key(6))
        current = RecommendationPages(emptyList())
        assertEquals(0, count())
        assertNull(content(0))
        assertNotEquals(key(0), key(6))
    }

    @Test fun keysSeparateSourcesDuplicateSongsAndRemovedSlots() {
        val pages = RecommendationPages(listOf(song("same", "one"), song("same", "two"), song("same", "one")))
        assertEquals(6, (-1..4).map(pages::keyAt).toSet().size)
        assertNotEquals(pages.keyAt(0), RecommendationPages(listOf(song("same", "two"))).keyAt(0))
        assertNull(pages.songAt(-1))
    }

    @Test fun snapshotDoesNotChangeWhenOriginalListIsMutated() {
        val input = mutableListOf(song("first"), song("second"))
        val pages = RecommendationPages(input.asReversed())
        input.clear()
        assertEquals(2, pages.size)
        assertEquals("second", pages.songAt(0)?.id)
        assertNotEquals(pages.keyAt(0), pages.keyAt(1))
    }
}
