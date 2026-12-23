package moe.melody.music.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Added only by the explicitly enabled test build; deletion does not reseed it. */
internal object ArtworkContrastTestAlbum {
    private const val KEY = "local:artwork-contrast-test-v1"
    private const val NAME = "黑白封面 · 返回按钮测试"
    private const val ARTIST = "Melody 测试"
    private const val SAMPLE_RATE = 8000
    private const val DURATION_SECONDS = 30

    /** Repair only an existing test album; never recreate one the user removed. */
    suspend fun restoreCoverIfPresent(context: Context) {
        val existing = withContext(Dispatchers.Main) { MusicLibrary.savedAlbums.value.firstOrNull { it.key == KEY } }
            ?: return
        val directory = File(context.filesDir, "artwork-contrast-test").apply { mkdirs() }
        val cover = File(directory, "black-top-white-bottom.png")
        if (!cover.isFile || cover.length() == 0L) createCover(cover)
        val coverUri = Uri.fromFile(cover).toString()
        val restored = existing.copy(cover = coverUri, songs = existing.songs.map { song ->
            song.copy(cover = LocalArtwork.uriFor(song.localUri, coverUri))
        })
        withContext(Dispatchers.Main) {
            val current = MusicLibrary.savedAlbums.value.firstOrNull { it.key == KEY }
            if (current == existing) MusicLibrary.updateSavedAlbum(restored)
        }
    }

    suspend fun addOnce(context: Context) {
        val prefs = context.getSharedPreferences("artwork_contrast_test", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY, false)) return
        val alreadyAdded = withContext(Dispatchers.Main) { MusicLibrary.savedAlbums.value.any { it.key == KEY } }
        if (alreadyAdded) {
            prefs.edit().putBoolean(KEY, true).apply()
            return
        }
        val directory = File(context.filesDir, "artwork-contrast-test").apply { mkdirs() }
        val cover = File(directory, "black-top-white-bottom.png")
        createCover(cover)
        val coverUri = Uri.fromFile(cover).toString()
        val songs = (1..16).map { number ->
            val audio = File(directory, "track-$number.wav")
            createSilentAudio(audio)
            Song(
                id = "$KEY:track-$number", name = "测试曲目 ${number.toString().padStart(2, '0')}",
                artists = listOf(ARTIST), album = NAME, picId = "", lyricId = "",
                durationMs = DURATION_SECONDS * 1000L, source = "local", cover = coverUri,
                albumId = KEY, localUri = Uri.fromFile(audio).toString(),
                folderPath = directory.absolutePath, fileSizeBytes = audio.length(),
                bitrateKbps = SAMPLE_RATE * 16 / 1000, sampleRateHz = SAMPLE_RATE, bitDepth = 16,
                albumArtist = ARTIST, trackNumber = number, discNumber = 1,
            )
        }
        val album = SavedAlbum(
            key = KEY, name = NAME, artist = ARTIST, cover = coverUri, albumId = KEY,
            pluginId = "local", songs = songs,
            description = "返回按钮与状态栏测试：封面上半部分纯黑，下半部分纯白。包含 16 首本地静音测试曲目，用于上下滚动检查。",
        )
        withContext(Dispatchers.Main) {
            if (MusicLibrary.savedAlbums.value.none { it.key == KEY }) MusicLibrary.toggleSavedAlbum(album)
        }
        prefs.edit().putBoolean(KEY, true).apply()
    }

    private fun createCover(file: File) {
        val bitmap = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            canvas.drawRect(0f, 0f, 1200f, 600f, Paint().apply { color = Color.BLACK })
            file.outputStream().use { output -> check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) }
        } finally { bitmap.recycle() }
    }

    private fun createSilentAudio(file: File) {
        val dataSize = SAMPLE_RATE * DURATION_SECONDS * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII)); putInt(dataSize + 36)
            put("WAVEfmt ".toByteArray(Charsets.US_ASCII)); putInt(16)
            putShort(1); putShort(1); putInt(SAMPLE_RATE); putInt(SAMPLE_RATE * 2)
            putShort(2); putShort(16)
            put("data".toByteArray(Charsets.US_ASCII)); putInt(dataSize)
        }.array()
        file.outputStream().buffered().use { output ->
            output.write(header)
            val silence = ByteArray(SAMPLE_RATE * 2)
            repeat(DURATION_SECONDS) { output.write(silence) }
        }
    }
}
