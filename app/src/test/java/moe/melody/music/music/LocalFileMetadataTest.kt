package moe.melody.music.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileMetadataTest {
    @Test fun readsContainerAliasesAndMultipleArtists() {
        val tags = LocalFileMetadata.tags(mapOf(
            "ID3:TIT2" to arrayOf(" 转眼 "),
            "©ART" to arrayOf("五月天", "<unknown>", "五月天", "嘉宾"),
            "IPRD" to arrayOf("自传"),
        ))
        assertEquals("转眼", tags.title)
        assertEquals("五月天/嘉宾", tags.artist)
        assertEquals("自传", tags.album)
    }

    @Test fun fallsBackFromEmptyOrInvalidPreferredTags() {
        val tags = LocalFileMetadata.tags(mapOf(
            "TITLE" to arrayOf(" ", "坏\uFFFD标题"),
            "TIT2" to arrayOf("文件标题"),
            "ARTIST" to arrayOf("<unknown>"),
        ))
        assertEquals("文件标题", tags.title)
        assertNull(tags.artist)
    }

    @Test fun keepsMainLyricsAndTranslationsSeparate() {
        val properties = mapOf(
            "ID3:UNSYNCED_LYRICS" to arrayOf("[00:01.00]原文"),
            "LYRICS_TRANSLATION" to arrayOf("[00:01.00]译文"),
            "LYRICIST" to arrayOf("作词人"),
        )
        assertEquals(listOf("[00:01.00]原文"), LocalFileMetadata.lyricCandidates(properties))
        assertEquals(listOf("[00:01.00]译文"), LocalFileMetadata.lyricCandidates(properties, translation = true))
    }

    @Test fun prefersTimedLyricsAndPreservesTheirTimestamps() {
        val timed = "[00:01.00]<00:01.00>逐<00:01.30>字"
        assertEquals(listOf(timed, "普通歌词"), LocalFileMetadata.lyricCandidates(mapOf(
            "UNSYNCEDLYRICS" to arrayOf("普通歌词"),
            "SYNCED_LYRICS" to arrayOf(timed, timed),
        )))
    }
}
