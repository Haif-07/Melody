package moe.melody.music.music

import java.io.BufferedInputStream
import java.io.InputStream

/** Reads artwork tags without decoding or buffering the audio payload. */
internal object LocalArtworkReader {
    const val MAX_ARTWORK_BYTES = 32 * 1024 * 1024
    private const val MAX_CHUNKS = 1024

    fun read(source: InputStream, decodeId3: (ByteArray) -> ByteArray?): ByteArray? {
        val input = BufferedInputStream(source)
        input.mark(12)
        val header = input.readNBytes(12)
        input.reset()
        return when {
            header.hasId(0, "ID3") -> readId3(input, decodeId3)
            header.hasId(0, "fLaC") -> readFlac(input)
            header.hasId(0, "RIFF") && header.hasId(8, "WAVE") -> readWave(input, decodeId3)
            else -> null
        }
    }

    /** The same bounded container traversal also exposes text and lyric tags. */
    fun <T> readId3Tag(source: InputStream, waveOnly: Boolean = false, decode: (ByteArray) -> T?): T? {
        val input = BufferedInputStream(source)
        input.mark(12)
        val header = input.readNBytes(12)
        input.reset()
        return when {
            header.hasId(0, "RIFF") && header.hasId(8, "WAVE") -> readWave(input, decode)
            !waveOnly && header.hasId(0, "ID3") -> readId3(input, decode)
            else -> null
        }
    }

    private fun <T> readId3(input: InputStream, decodeId3: (ByteArray) -> T?): T? {
        val header = input.readNBytes(10)
        if (header.size != 10 || !header.hasId(0, "ID3")) return null
        if ((header[3].toInt() and 0xff) !in 2..4 || (6..9).any { header[it] < 0 }) return null
        val bodySize = ByteRead.synchsafe(header, 6)
        if (bodySize <= 0 || bodySize > MAX_ARTWORK_BYTES - header.size) return null
        val tag = header.copyOf(header.size + bodySize)
        if (!input.readFully(tag, header.size, bodySize)) return null
        return decodeId3(tag)
    }

    private fun <T> readWave(input: InputStream, decodeId3: (ByteArray) -> T?): T? {
        val header = input.readNBytes(12)
        if (header.size != 12) return null
        var remaining = header.unsignedLittleEndian(4) - 4L
        repeat(MAX_CHUNKS) {
            if (remaining < 8L) return null
            val chunk = input.readNBytes(8)
            if (chunk.size != 8) return null
            val length = chunk.unsignedLittleEndian(4)
            val paddedLength = length + (length and 1L)
            if (paddedLength > remaining - 8L) return null
            if (chunk.hasId(0, "ID3 ") || chunk.hasId(0, "id3 ")) {
                if (length > MAX_ARTWORK_BYTES) return null
                val bytes = input.readNBytes(length.toInt())
                if (bytes.size != length.toInt()) return null
                readId3(bytes.inputStream(), decodeId3)?.let { return it }
                if (length and 1L != 0L && !input.skipFully(1L)) return null
            } else if (!input.skipFully(paddedLength)) {
                return null
            }
            remaining -= 8L + paddedLength
        }
        return null
    }

    private fun readFlac(input: InputStream): ByteArray? {
        if (input.readNBytes(4).size != 4) return null
        var fallback: ByteArray? = null
        repeat(MAX_CHUNKS) {
            val block = input.readNBytes(4)
            if (block.size != 4) return fallback
            val type = block[0].toInt() and 0x7f
            val length = ByteRead.beInt(block, 1, 3)
            if (type == 6) {
                val bytes = input.readNBytes(length)
                if (bytes.size != length) return fallback
                val picture = readFlacPicture(bytes)
                if (picture != null) {
                    if (picture.type == 3) return picture.data
                    if (fallback == null) fallback = picture.data
                }
            } else if (!input.skipFully(length.toLong())) {
                return fallback
            }
            if (block[0].toInt() and 0x80 != 0) return fallback
        }
        return fallback
    }

    private class FlacPicture(val type: Int, val data: ByteArray)

    private fun readFlacPicture(bytes: ByteArray): FlacPicture? {
        if (bytes.size < 32) return null
        val type = ByteRead.beInt(bytes, 0, 4)
        var position = 4
        repeat(2) { // MIME type and description are length-prefixed UTF-8 fields.
            if (bytes.size - position < 4) return null
            val length = ByteRead.beInt(bytes, position, 4)
            position += 4
            if (length < 0 || length > bytes.size - position) return null
            position += length
        }
        if (bytes.size - position < 20) return null
        position += 16 // Width, height, depth, and indexed color count.
        val length = ByteRead.beInt(bytes, position, 4)
        position += 4
        if (length <= 0 || length > bytes.size - position) return null
        return FlacPicture(type, bytes.copyOfRange(position, position + length))
    }

    private fun ByteArray.hasId(offset: Int, id: String): Boolean =
        size >= offset + id.length && id.indices.all { this[offset + it] == id[it].code.toByte() }

    private fun ByteArray.unsignedLittleEndian(offset: Int): Long =
        ByteRead.leInt(this, offset).toLong() and 0xffffffffL

    private fun InputStream.readFully(bytes: ByteArray, offset: Int, length: Int): Boolean {
        var position = offset
        val end = offset + length
        while (position < end) {
            val count = read(bytes, position, end - position)
            if (count < 0) return false
            if (count == 0) {
                val next = read()
                if (next < 0) return false
                bytes[position++] = next.toByte()
            } else {
                position += count
            }
        }
        return true
    }

    private fun InputStream.skipFully(length: Long): Boolean {
        var remaining = length
        while (remaining > 0L) {
            val skipped = skip(remaining)
            if (skipped > 0L) remaining -= skipped
            else if (read() < 0) return false
            else remaining--
        }
        return true
    }
}
