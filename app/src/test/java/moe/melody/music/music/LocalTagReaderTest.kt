package moe.melody.music.music

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalTagReaderTest {
    private fun frame(name: String, text: String): ByteArray {
        val bytes = byteArrayOf(3) + text.toByteArray(Charsets.UTF_8)
        return name.toByteArray(Charsets.US_ASCII) + ByteBuffer.allocate(4).putInt(bytes.size).array() +
            byteArrayOf(0, 0) + bytes
    }
    private fun id3(body: ByteArray): ByteArray = "ID3".toByteArray() + byteArrayOf(3, 0, 0, 0, 0, 0, 0) + body
    private fun littleInt(value: Int): ByteArray = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()
    private fun flac(body: ByteArray): ByteArray = "fLaC".toByteArray() + byteArrayOf(0x84.toByte(),
        (body.size shr 16).toByte(), (body.size shr 8).toByte(), body.size.toByte()) + body

    @Test fun genresAfterTheBasicMetadataAreStillRead() {
        val tags = LocalTagReader.read(id3(frame("TIT2", "歌") + frame("TPE1", "艺人") +
            frame("TALB", "专辑") + frame("TCON", "(17)Rock;Pop")), "MP3")
        assertEquals("歌", tags.title)
        assertEquals(listOf("摇滚", "流行"), tags.genres)
    }

    @Test fun oversizedId3FramesStopWithoutOverflowing() {
        val invalid = "TCON".toByteArray() + ByteBuffer.allocate(4).putInt(Int.MAX_VALUE).array() + byteArrayOf(0, 0, 3)
        val tags = LocalTagReader.read(id3(frame("TIT2", "有效标题") + invalid), "mp3")
        assertEquals("有效标题", tags.title)
        assertEquals(emptyList<String>(), tags.genres)
    }

    @Test fun invalidFlacVendorLengthDoesNotReadAudioAsTags() {
        val tags = LocalTagReader.read(flac(littleInt(Int.MAX_VALUE) + littleInt(1)), "flac")
        assertEquals(BasicTags.EMPTY, tags)
    }

    @Test fun flacCommentsCannotCrossTheirMetadataBlock() {
        val body = littleInt(0) + littleInt(1) + littleInt(11)
        val tags = LocalTagReader.read(flac(body) + "GENRE=Rock!!".toByteArray(), "flac")
        assertEquals(emptyList<String>(), tags.genres)
    }

    @Test fun flacGenresAreNormalizedAndDeduplicated() {
        val comments = listOf("GENRE=Rock", "STYLE=摇滚", "GENRE=Pop")
        val body = littleInt(0) + littleInt(comments.size) + comments.fold(ByteArray(0)) { bytes, text ->
            val value = text.toByteArray()
            bytes + littleInt(value.size) + value
        }
        assertEquals(listOf("摇滚", "流行"), LocalTagReader.read(flac(body), "flac").genres)
    }
}
