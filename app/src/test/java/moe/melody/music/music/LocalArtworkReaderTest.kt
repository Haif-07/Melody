package moe.melody.music.music

import java.io.ByteArrayOutputStream
import java.io.InputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalArtworkReaderTest {
    private val image = byteArrayOf(0xff.toByte(), 0xd8.toByte(), 1, 2, 0xff.toByte(), 0xd9.toByte())

    @Test fun readsCompleteId3TagsAcrossVersions() {
        for (version in 2..4) {
            val tag = id3(version, listOf(3 to image))
            assertArrayEquals(tag, LocalArtworkReader.read(tag.inputStream()) { it })
        }
    }

    @Test fun passesAllPictureFramesToDecoder() {
        val tag = id3(4, listOf(4 to byteArrayOf(1, 2, 3), 3 to image))
        assertArrayEquals(tag, LocalArtworkReader.read(tag.inputStream()) { it })
    }

    @Test fun readsWaveTagAfterAudioAndOddSizedChunk() {
        val tag = id3(4, listOf(3 to image))
        val chunks = chunk("JUNK", byteArrayOf(1, 2, 3)) + chunk("data", ByteArray(256)) +
            chunk("ID3 ", tag)
        val wav = ascii("RIFF") + little(4 + chunks.size) + ascii("WAVE") + chunks
        assertArrayEquals(tag, LocalArtworkReader.read(wav.inputStream()) { it })
    }

    @Test fun skipsLargeWaveAudioWithoutReadingIt() {
        val audioSize = 100_000_000
        val tag = id3(3, listOf(3 to image))
        val tagChunk = chunk("id3 ", tag)
        val prefix = ascii("RIFF") + little(4 + 8 + audioSize + tagChunk.size) +
            ascii("WAVEdata") + little(audioSize)
        val input = SparseWaveInput(prefix, audioSize, tagChunk)
        assertArrayEquals(tag, LocalArtworkReader.read(input) { it })
        assertTrue("Audio must be skipped rather than buffered", input.bytesRead < 32_768)
    }

    @Test fun readsFlacPictureBlock() {
        val mime = ascii("image/jpeg")
        val picture = big(3) + big(mime.size) + mime + big(0) +
            big(100) + big(100) + big(24) + big(0) + big(image.size) + image
        val streamInfo = byteArrayOf(0) + big(34, 3) + ByteArray(34)
        val pictureBlock = byteArrayOf(0x86.toByte()) + big(picture.size, 3) + picture
        assertArrayEquals(image, LocalArtworkReader.read((ascii("fLaC") + streamInfo + pictureBlock).inputStream()) { it })
    }

    @Test fun preservesArtworkLargerThanOldEightMegabyteLimit() {
        val largeImage = ByteArray(8 * 1024 * 1024 + 1) { 1 }
        val tag = id3(4, listOf(3 to largeImage))
        assertArrayEquals(tag, LocalArtworkReader.read(tag.inputStream()) { it })
    }

    @Test fun rejectsTruncatedOrOversizedTags() {
        val tag = id3(4, listOf(3 to image))
        assertNull(LocalArtworkReader.read(tag.copyOf(tag.size - 2).inputStream()) { it })
        val oversized = ascii("ID3") + byteArrayOf(4, 0, 0) + synchsafe(LocalArtworkReader.MAX_ARTWORK_BYTES)
        assertNull(LocalArtworkReader.read(oversized.inputStream()) { it })
    }

    @Test fun rejectsWaveChunksOutsideContainer() {
        val wav = ascii("RIFF") + little(12) + ascii("WAVEID3 ") + little(Int.MAX_VALUE)
        assertNull(LocalArtworkReader.read(wav.inputStream()) { it })
        assertNull(LocalArtworkReader.read(ascii("not an audio file").inputStream()) { it })
    }

    private fun id3(version: Int, pictures: List<Pair<Int, ByteArray>>): ByteArray {
        val body = ByteArrayOutputStream()
        for ((type, data) in pictures) {
            val mime = if (version == 2) ascii("JPG") else ascii("image/jpeg") + byteArrayOf(0)
            val payload = byteArrayOf(0) + mime + byteArrayOf(type.toByte(), 0) + data
            body.write(ascii(if (version == 2) "PIC" else "APIC"))
            body.write(when (version) {
                2 -> big(payload.size, 3)
                3 -> big(payload.size)
                else -> synchsafe(payload.size)
            })
            if (version != 2) body.write(byteArrayOf(0, 0))
            body.write(payload)
        }
        val frames = body.toByteArray()
        return ascii("ID3") + byteArrayOf(version.toByte(), 0, 0) + synchsafe(frames.size) + frames
    }

    private fun chunk(id: String, bytes: ByteArray): ByteArray =
        ascii(id) + little(bytes.size) + bytes + if (bytes.size and 1 != 0) byteArrayOf(0) else byteArrayOf()

    private fun ascii(text: String) = text.toByteArray(Charsets.US_ASCII)
    private fun little(value: Int) = ByteArray(4) { (value ushr (it * 8)).toByte() }
    private fun big(value: Int, length: Int = 4) = ByteArray(length) { (value ushr ((length - 1 - it) * 8)).toByte() }
    private fun synchsafe(value: Int) = ByteArray(4) { ((value ushr ((3 - it) * 7)) and 0x7f).toByte() }

    private class SparseWaveInput(
        private val prefix: ByteArray,
        audioSize: Int,
        private val suffix: ByteArray,
    ) : InputStream() {
        private val suffixStart = prefix.size.toLong() + audioSize
        private val end = suffixStart + suffix.size
        private var position = 0L
        var bytesRead = 0
            private set

        override fun read(): Int {
            if (position >= end) return -1
            bytesRead++
            val value = when {
                position < prefix.size -> prefix[position.toInt()].toInt() and 0xff
                position >= suffixStart -> suffix[(position - suffixStart).toInt()].toInt() and 0xff
                else -> 0
            }
            position++
            return value
        }

        override fun skip(n: Long): Long {
            val skipped = n.coerceIn(0L, end - position)
            position += skipped
            return skipped
        }
    }
}
