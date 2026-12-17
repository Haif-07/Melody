package moe.melody.music.music

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SourceMediaResponseTest {
    @Test fun missingAndUnsupportedPlaybackAddressesAreRejected() {
        listOf("", "null", "javascript:alert(1)", "file:///tmp/audio.mp3", "http://", "not-a-url")
            .forEach { assertNull(SourceApi.mediaFrom(JSONObject().put("url", it))) }
        assertNull(SourceApi.mediaFrom(JSONObject()))
    }

    @Test fun invalidHeadersCannotReachTheHttpDataSource() {
        val response = JSONObject().put("url", "https://audio.example.com/song.mp3").put("headers", JSONObject()
            .put("Referer", "https://example.com/")
            .put("X-Broken", "value\nInjected: true")
            .put("Bad Header", "invalid"))
        val media = SourceApi.mediaFrom(response)
        assertNotNull(media)
        assertEquals(mapOf("Referer" to "https://example.com/"), media!!.headers)
    }

    @Test fun validMediaMetadataAndHeadersAreRetained() {
        val response = JSONObject().put("url", "https://audio.example.com/song.mp3").put("size", 512)
            .put("headers", JSONObject().put("User-Agent", "Melody"))
        val media = SourceApi.mediaFrom(response)!!
        assertEquals("https://audio.example.com/song.mp3", media.url)
        assertEquals(512L, media.size)
        assertEquals(mapOf("User-Agent" to "Melody"), media.headers)
    }
}
