package moe.melody.music.music

import java.io.InputStream

/** Reads PCM properties from RIFF chunks, without decoding or loading the audio. */
internal object LocalWaveMetadata {
    data class Properties(
        val durationMs: Long,
        val bitrateKbps: Int,
        val sampleRateHz: Int,
        val bitDepth: Int,
    )

    fun read(input: InputStream): Properties? {
        val header = input.readNBytes(12)
        if (!header.hasId(0, "RIFF") || !header.hasId(8, "WAVE")) return null
        var remaining = header.uint32(4) - 4L
        var scanned = 12L
        var sampleRate = 0
        var channels = 0
        var bitDepth = 0
        var blockBytes = 0
        repeat(1024) {
            if (remaining < 8L || scanned > 16L * 1024 * 1024) return null
            val chunk = input.readNBytes(8)
            if (chunk.size != 8) return null
            val length = chunk.uint32(4)
            val padded = length + (length and 1L)
            if (padded > remaining - 8L) return null
            if (chunk.hasId(0, "data")) {
                if (sampleRate <= 0 || blockBytes <= 0 || length < blockBytes) return null
                val duration = (length / blockBytes) * 1000L / sampleRate
                if (duration <= 0L) return null
                return Properties(
                    durationMs = duration,
                    bitrateKbps = (sampleRate.toLong() * blockBytes * 8L / 1000L).toInt(),
                    sampleRateHz = sampleRate,
                    bitDepth = bitDepth,
                )
            }
            if (padded > 16L * 1024 * 1024 - scanned) return null
            if (chunk.hasId(0, "fmt ")) {
                if (length < 16L) return null
                val format = input.readNBytes(minOf(length, 40L).toInt())
                if (format.size != minOf(length, 40L).toInt()) return null
                var encoding = format.uint16(0)
                if (encoding == 0xFFFE) {
                    if (format.size < 40 || format.uint16(16) < 22) return null
                    // Only the standard PCM / IEEE float subformat GUIDs.
                    if (!format.copyOfRange(26, 40).contentEquals(byteArrayOf(
                            0, 0, 0, 0, 0x10, 0, 0x80.toByte(), 0, 0, 0xAA.toByte(), 0, 0x38, 0x9B.toByte(), 0x71,
                        ))) return null
                    encoding = format.uint16(24)
                }
                channels = format.uint16(2)
                sampleRate = format.uint32(4).takeIf { it in 1L..768_000L }?.toInt() ?: return null
                blockBytes = format.uint16(12)
                bitDepth = format.uint16(14)
                if (channels !in 1..32 ||
                    (encoding == 1 && bitDepth !in setOf(8, 16, 24, 32)) ||
                    (encoding == 3 && bitDepth !in setOf(32, 64)) ||
                    encoding !in setOf(1, 3) || blockBytes != channels * bitDepth / 8
                ) return null
                if (!input.skipFully(padded - format.size)) return null
            } else if (!input.skipFully(padded)) return null
            scanned += 8L + padded
            remaining -= 8L + padded
        }
        return null
    }

    private fun ByteArray.hasId(offset: Int, id: String): Boolean =
        size >= offset + id.length && id.indices.all { this[offset + it] == id[it].code.toByte() }

    private fun ByteArray.uint32(offset: Int): Long = ByteRead.leInt(this, offset).toLong() and 0xFFFFFFFFL

    private fun ByteArray.uint16(offset: Int): Int =
        (this[offset].toInt() and 0xFF) or ((this[offset + 1].toInt() and 0xFF) shl 8)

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
