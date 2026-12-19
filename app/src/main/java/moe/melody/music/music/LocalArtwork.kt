package moe.melody.music.music

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.id3.ApicFrame
import androidx.media3.extractor.metadata.id3.Id3Decoder
import java.io.File
import java.security.MessageDigest

internal object LocalArtwork {
    private const val PREFIX = "localart:"
    private const val DIR = "local_art"
    private const val CACHE_VERSION = 3
    private const val MAX_FILES = 512
    private const val MAX_BYTES = 96L * 1024 * 1024

    fun uriFor(localUri: String, fallback: String = ""): String =
        if (localUri.isBlank()) fallback else PREFIX + Uri.encode(localUri) +
            if (fallback.isBlank()) "" else "#" + Uri.encode(fallback)

    fun fallbackOf(url: String): String = Uri.decode(url.substringAfter('#', ""))

    fun isLocalArt(url: String): Boolean = url.startsWith(PREFIX)

    fun read(context: Context, url: String, refresh: Boolean = false): ByteArray? {
        val localUri = Uri.decode(url.removePrefix(PREFIX).substringBefore('#'))
        if (localUri.isBlank()) return null
        val parsed = Uri.parse(localUri)
        val target = cacheFile(context, localUri, parsed)
        val dir = target.parentFile ?: return null
        if (!refresh && target.isFile && target.length() in 1..LocalArtworkReader.MAX_ARTWORK_BYTES.toLong()) {
            val cached = runCatching { target.readBytes() }.getOrNull()
            if (cached != null && isImage(cached)) {
                val _ = runCatching { target.setLastModified(System.currentTimeMillis()) }
                return cached
            }
        }
        val bytes = extract(context, parsed) ?: return null
        val _ = runCatching {
            val temporary = File.createTempFile("cover-", ".tmp", dir)
            try {
                temporary.writeBytes(bytes)
                temporary.renameTo(target)
            } finally {
                temporary.delete()
            }
        }
        prune(dir)
        return bytes
    }

    /** Expose the same embedded-art cache to Media3 and the system media controls. */
    fun file(context: Context, url: String): File? {
        if (read(context, url) == null) return null
        val localUri = Uri.decode(url.removePrefix(PREFIX).substringBefore('#'))
        return cacheFile(context, localUri, Uri.parse(localUri)).takeIf { it.isFile && it.length() > 0L }
    }

    private fun cacheFile(context: Context, localUri: String, uri: Uri): File {
        val dir = File(context.cacheDir, DIR).apply { if (!exists()) mkdirs() }
        val cacheKey = "$CACHE_VERSION|$localUri|${sourceStamp(context, uri)}"
        return File(dir, digest(cacheKey) + ".img")
    }

    private fun extract(context: Context, uri: Uri): ByteArray? {
        val embedded = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                when {
                    uri.scheme.isNullOrBlank() -> retriever.setDataSource(uri.toString())
                    uri.scheme.equals("file", ignoreCase = true) ->
                        retriever.setDataSource(uri.path.orEmpty())
                    else -> retriever.setDataSource(context, uri)
                }
                retriever.embeddedPicture
            } finally {
                val _ = runCatching { retriever.release() }
            }
        }.getOrNull()
        if (embedded != null && isImage(embedded)) return embedded

        LocalFileMetadata.artwork(context, uri, ::isImage)?.let { return it }

        // In particular, WAV artwork lives in an ID3 chunk after the audio data.
        val tagged = runCatching {
            if (uri.scheme.isNullOrBlank() || uri.scheme.equals("file", ignoreCase = true)) {
                File(uri.path ?: uri.toString()).inputStream().use { LocalArtworkReader.read(it, ::decodeId3) }
            } else {
                context.contentResolver.openInputStream(uri)?.use { LocalArtworkReader.read(it, ::decodeId3) }
            }
        }.getOrNull()
        return tagged?.takeIf(::isImage)
    }

    @OptIn(UnstableApi::class)
    private fun decodeId3(tag: ByteArray): ByteArray? {
        val metadata = Id3Decoder { version, a, b, c, d ->
            if (version == 2) a == 'P'.code && b == 'I'.code && c == 'C'.code
            else a == 'A'.code && b == 'P'.code && c == 'I'.code && d == 'C'.code
        }.decode(tag, tag.size) ?: return null
        var fallback: ByteArray? = null
        for (index in 0 until metadata.length()) {
            val picture = metadata[index] as? ApicFrame ?: continue
            if (!isImage(picture.pictureData)) continue
            if (picture.pictureType == 3) return picture.pictureData
            if (fallback == null) fallback = picture.pictureData
        }
        return fallback
    }

    private fun isImage(bytes: ByteArray): Boolean {
        if (bytes.size !in 1..LocalArtworkReader.MAX_ARTWORK_BYTES) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    private fun sourceStamp(context: Context, uri: Uri): String = runCatching {
        if (uri.scheme.isNullOrBlank() || uri.scheme.equals("file", ignoreCase = true)) {
            val file = File(uri.path ?: uri.toString())
            "${file.length()}:${file.lastModified()}"
        } else {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use ""
                fun value(column: String): Long {
                    val index = cursor.getColumnIndex(column)
                    return if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else 0L
                }
                val modified = maxOf(
                    value(MediaStore.MediaColumns.DATE_MODIFIED),
                    value(DocumentsContract.Document.COLUMN_LAST_MODIFIED),
                )
                "${value(OpenableColumns.SIZE)}:$modified"
            }.orEmpty()
        }
    }.getOrDefault("")

    private fun digest(key: String): String =
        MessageDigest.getInstance("MD5").digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun prune(dir: File) {
        val files = dir.listFiles()?.filter { it.extension == "img" }
            ?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        var count = files.size
        for (file in files) {
            if (count <= MAX_FILES && total <= MAX_BYTES) break
            total -= file.length()
            count--
            val _ = runCatching { file.delete() }
        }
    }
}
