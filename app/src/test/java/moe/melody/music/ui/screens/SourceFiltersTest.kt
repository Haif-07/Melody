package moe.melody.music.ui.screens

import moe.melody.music.music.MusicFreePlugin
import moe.melody.music.music.SourceCheckState
import moe.melody.music.music.SourceTestResult
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceFiltersTest {
    @Test
    fun defaultListIncludesEverySourceInPriorityOrder() {
        val sources = listOf(plugin("later", 2, false), plugin("first", 0), plugin("middle", 1))
        assertEquals(listOf("first", "middle", "later"), filter(sources).map { it.id })
    }

    @Test
    fun searchFindsOriginalNameAfterRenameAndMatchesAuthor() {
        val source = plugin("one", 0).copy(name = "Cloud Music", customName = "常用", author = "Music Lab")
        assertEquals(listOf(source), filter(listOf(source), query = "cloud"))
        assertEquals(listOf(source), filter(listOf(source), query = "LAB"))
        assertEquals(emptyList<MusicFreePlugin>(), filter(listOf(source), query = "missing"))
    }

    @Test
    fun statusAndEnabledFiltersIntersectWithoutTreatingUntestedAsFailed() {
        val good = plugin("good", 0).copy(lastTest = result(SourceCheckState.PASSED, 200))
        val bad = plugin("bad", 1, false).copy(lastTest = result(SourceCheckState.FAILED, 100))
        val searchOnly = plugin("search-only", 2).copy(lastTest = result(SourceCheckState.NOT_TESTED, 50))
        val untested = plugin("untested", 3)
        val sources = listOf(good, bad, searchOnly, untested)
        assertEquals(listOf(bad), filter(sources, status = SourceFilter.ISSUE, enabled = SourceEnabledFilter.DISABLED))
        assertEquals(listOf(searchOnly, untested), filter(sources, status = SourceFilter.UNTESTED))
        assertEquals(emptyList<MusicFreePlugin>(), filter(sources, status = SourceFilter.ISSUE, enabled = SourceEnabledFilter.ENABLED))
    }

    @Test
    fun latencySortingKeepsFailedAndUntestedSourcesAfterVerifiedSources() {
        val slow = plugin("slow", 0).copy(lastTest = result(SourceCheckState.PASSED, 500))
        val fast = plugin("fast", 1).copy(lastTest = result(SourceCheckState.PASSED, 100))
        val bad = plugin("bad", 2).copy(lastTest = result(SourceCheckState.FAILED, 20))
        val untested = plugin("untested", 3)
        assertEquals(listOf("fast", "slow", "bad", "untested"),
            filter(listOf(untested, slow, bad, fast), sort = SourceListSort.LATENCY).map { it.id })
    }

    private fun plugin(id: String, order: Int, enabled: Boolean = true) =
        MusicFreePlugin(id, id, "1.0", "", "", "code", enabled, 0L, 0L, order = order)

    private fun result(playback: SourceCheckState, duration: Long) =
        SourceTestResult(SourceCheckState.PASSED, playback, 1000L, duration, "result")

    private fun filter(sources: List<MusicFreePlugin>, query: String = "", status: SourceFilter = SourceFilter.ALL,
        enabled: SourceEnabledFilter = SourceEnabledFilter.ALL, sort: SourceListSort = SourceListSort.PRIORITY) =
        filterSources(sources, query, status, enabled, null, sort)
}
