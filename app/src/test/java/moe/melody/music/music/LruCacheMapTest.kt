package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LruCacheMapTest {
    @Test fun clearingRejectsAnInFlightResultFromAnOlderGeneration() {
        val cache = LruCacheMap<String, String>(2)
        val generation = cache.generation()
        cache["cover"] = "old"
        cache.clear()
        cache.putIfGeneration("cover", "stale", generation)
        assertNull(cache["cover"])
        cache.putIfGeneration("cover", "fresh", cache.generation())
        assertEquals("fresh", cache["cover"])
    }

    @Test fun readingKeepsAnEntryAheadOfTheLeastRecentlyUsedOne() {
        val cache = LruCacheMap<String, Int>(2)
        cache["a"] = 1; cache["b"] = 2
        assertEquals(1, cache["a"])
        cache["c"] = 3
        assertNull(cache["b"])
        assertEquals(2, cache.size())
    }
}
