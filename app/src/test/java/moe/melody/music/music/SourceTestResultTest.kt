package moe.melody.music.music

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceTestResultTest {
    @Test
    fun searchSuccessDoesNotClaimPlaybackAvailability() {
        assertEquals(SourceHealth.UNTESTED, result(SourceCheckState.PASSED, SourceCheckState.NOT_TESTED).health)
        assertEquals(SourceHealth.UNTESTED, result(SourceCheckState.PASSED, SourceCheckState.UNSUPPORTED).health)
        assertEquals(SourceHealth.UNTESTED, result(SourceCheckState.INCONCLUSIVE, SourceCheckState.NOT_TESTED).health)
        assertEquals(SourceHealth.AVAILABLE, result(SourceCheckState.PASSED, SourceCheckState.PASSED).health)
    }

    @Test
    fun failedPlaybackIsVisibleEvenWhenSearchPasses() {
        assertEquals(SourceHealth.ISSUE, result(SourceCheckState.PASSED, SourceCheckState.FAILED).health)
        assertEquals(SourceHealth.ISSUE, result(SourceCheckState.FAILED, SourceCheckState.NOT_TESTED).health)
    }

    @Test
    fun savedResultsRetainBothChecksAndTheirTimestamp() {
        val original = result(SourceCheckState.PASSED, SourceCheckState.FAILED)
        assertEquals(original, SourceTestResult.fromJson(JSONObject(original.toJson().toString())))
        assertNull(SourceTestResult.fromJson(null))
        assertNull(SourceTestResult.fromJson(JSONObject().put("search", "future-version")))
    }

    private fun result(search: SourceCheckState, playback: SourceCheckState) =
        SourceTestResult(search, playback, 123_456L, 350L, "搜索可用 · 播放请求失败")
}
