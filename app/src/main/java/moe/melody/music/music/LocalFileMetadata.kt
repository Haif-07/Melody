package moe.melody.music.music

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.id3.Id3Decoder
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import com.kyant.taglib.TagLib
import java.io.File
import java.util.Locale

/** Local file tags shared by library scanning and lyric loading. No network lookup. */
internal object LocalFileMetadata {
    private const val MAX_LYRIC_CHARS = 2 * 1024 * 1024

    fun properties(context: Context, uri: Uri): Map<String, Array<String>> {
        val native = runCatching {
            descriptor(context, uri)?.use { source ->
                TagLib.getMetadata(source.dup().detachFd(), false)?.propertyMap
            }
        }.getOrNull().orEmpty()
        // WAV may keep ID3 after PCM. Walk chunk lengths rather than reading PCM into memory.
        val id3 = runCatching {
            open(context, uri)?.use {
                LocalArtworkReader.readId3Tag(it, waveOnly = native.isNotEmpty(), decode = ::id3Properties)
            }
        }.getOrNull().orEmpty()
        return native + id3
    }

    fun tags(context: Context, uri: Uri): BasicTags = tags(properties(context, uri))

    fun waveProperties(context: Context, uri: Uri): LocalWaveMetadata.Properties? = runCatching {
        open(context, uri)?.use(LocalWaveMetadata::read)
    }.getOrNull()

    fun artwork(context: Context, uri: Uri, valid: (ByteArray) -> Boolean): ByteArray? = runCatching {
        descriptor(context, uri)?.use { source ->
            val pictures = TagLib.getPictures(source.dup().detachFd())
            pictures.sortedBy { when (it.pictureType) {
                "Front Cover" -> 0
                "Back Cover" -> 1
                "Artist", "Band/Orchestra", "Composer" -> 3
                else -> 2
            } }.firstOrNull { valid(it.data) }?.data
        }
    }.getOrNull()

    internal fun tags(properties: Map<String, Array<String>>): BasicTags {
        val normalized = normalize(properties)
        fun text(vararg names: String): String? = names.firstNotNullOfOrNull { name ->
            normalized[normalizeKey(name)]?.mapNotNull(::clean)?.distinct()
                ?.takeIf { it.isNotEmpty() }?.joinToString("/")
        }
        fun number(vararg names: String): Int = text(*names)?.substringBefore('/')?.trim()
            ?.toIntOrNull()?.takeIf { it > 0 } ?: 0
        return BasicTags(
            text("TITLE", "TIT2", "TT2", "©NAM", "INAM", "NAME"),
            text("ARTIST", "TPE1", "TP1", "©ART", "IART"),
            text("ALBUM", "TALB", "TAL", "©ALB", "IPRD", "PRODUCT"),
            text("ALBUMARTIST", "ALBUM ARTIST", "TPE2", "TP2", "AART"),
            number("TRACKNUMBER", "TRACK", "TRCK", "TRK", "ITRK"),
            number("DISCNUMBER", "DISC", "TPOS", "TPA", "DISKNUMBER"),
            genres = MusicGenres.normalize(listOf("GENRE", "STYLE", "TCON", "TCO", "©GEN", "IGNR")
                .flatMap { normalized[normalizeKey(it)].orEmpty() }),
        )
    }

    internal fun lyricCandidates(properties: Map<String, Array<String>>, translation: Boolean = false): List<String> =
        normalize(properties).entries
            .filter { (key, _) ->
                (key in setOf("LYRICS", "LYRIC", "USLT", "ULT", "SYLT", "SLT", "©LYR", "TTML", "ITXT", "ITEXT") ||
                    key.contains("LYRICS") || key.startsWith("LYRICTTML")) &&
                    key.contains("TRANSLAT") == translation
            }
            .sortedBy { (key, _) -> when {
                key.contains("TTML") -> 0
                key.contains("SYNCED") && !key.contains("UNSYNCED") -> 1
                else -> 2
            } }
            .flatMap { (_, values) -> values.mapNotNull(::clean) }
            .filter { it.length <= MAX_LYRIC_CHARS }
            .distinct()

    private fun normalize(properties: Map<String, Array<String>>): Map<String, List<String>> = buildMap {
        properties.forEach { (name, values) ->
            val key = normalizeKey(name)
            put(key, get(key).orEmpty() + values)
        }
    }

    private fun normalizeKey(key: String): String = key.uppercase(Locale.ROOT)
        .substringAfterLast(':').replace(" ", "").replace("_", "")

    private fun clean(value: String): String? = value.trim('\u0000', ' ', '\n', '\r', '\t')
        .takeIf { it.isNotBlank() && !it.equals("<unknown>", true) && '\uFFFD' !in it }

    private fun descriptor(context: Context, uri: Uri): ParcelFileDescriptor? =
        if (uri.scheme.isNullOrBlank() || uri.scheme.equals("file", true)) {
            ParcelFileDescriptor.open(File(uri.path ?: uri.toString()), ParcelFileDescriptor.MODE_READ_ONLY)
        } else context.contentResolver.openFileDescriptor(uri, "r")

    private fun open(context: Context, uri: Uri) =
        if (uri.scheme.isNullOrBlank() || uri.scheme.equals("file", true)) {
            File(uri.path ?: uri.toString()).inputStream()
        } else context.contentResolver.openInputStream(uri)

    @OptIn(UnstableApi::class)
    private fun id3Properties(bytes: ByteArray): Map<String, Array<String>>? {
        val metadata = Id3Decoder { version, a, b, c, d ->
            a == 'T'.code || if (version == 2) {
                a == 'U'.code && b == 'L'.code && c == 'T'.code
            } else {
                a == 'U'.code && b == 'S'.code && c == 'L'.code && d == 'T'.code
            }
        }.decode(bytes, bytes.size) ?: return null
        val result = linkedMapOf<String, Array<String>>()
        for (index in 0 until metadata.length()) {
            val frame = metadata[index] as? TextInformationFrame ?: continue
            val name = if (frame.id == "TXXX" || frame.id == "TXX") frame.description ?: frame.id else frame.id
            result[name] = frame.values.toTypedArray()
        }
        LocalLyrics.parse(bytes)?.let {
            result["LYRICS"] = arrayOf(it.lyric)
            if (it.translation.isNotBlank()) result["LYRICS_TRANSLATION"] = arrayOf(it.translation)
        }
        val tags = tags(result)
        tags.title?.let { result["TITLE"] = arrayOf(it) }
        tags.artist?.let { result["ARTIST"] = arrayOf(it) }
        tags.album?.let { result["ALBUM"] = arrayOf(it) }
        tags.albumArtist?.let { result["ALBUMARTIST"] = arrayOf(it) }
        if (tags.genres.isNotEmpty()) result["GENRE"] = tags.genres.toTypedArray()
        if (tags.trackNumber > 0) result["TRACKNUMBER"] = arrayOf(tags.trackNumber.toString())
        if (tags.discNumber > 0) result["DISCNUMBER"] = arrayOf(tags.discNumber.toString())
        return result.takeIf { it.isNotEmpty() }
    }
}
