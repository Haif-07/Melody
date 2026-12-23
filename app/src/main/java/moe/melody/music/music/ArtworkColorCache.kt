package moe.melody.music.music

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.melody.music.ui.player.AlbumArtworkSample
import moe.melody.music.ui.player.sampleAlbumArtwork

/** Cache small color results, never the source bitmaps or a theme-dependent fallback. */
internal object ArtworkColorCache {
    private data class Key(val url: String, val width: Int, val height: Int, val excludeNearWhite: Boolean)
    private val samples = LruCacheMap<Key, AlbumArtworkSample>(256)
    private val locks = KeyedMutex<Key>()

    fun cached(url: String, image: ImageBitmap, excludeNearWhite: Boolean = false): AlbumArtworkSample? =
        samples[Key(url, image.width, image.height, excludeNearWhite)]

    suspend fun sample(url: String, image: ImageBitmap, excludeNearWhite: Boolean = false): AlbumArtworkSample =
        withContext(Dispatchers.Default) {
            val key = Key(url, image.width, image.height, excludeNearWhite)
            locks.withLock(key) {
                samples[key] ?: run {
                    val generation = samples.generation()
                    sampleAlbumArtwork(image.asAndroidBitmap(), excludeNearWhite).also {
                        samples.putIfGeneration(key, it, generation)
                    }
                }
            }
        }

    fun clear() = samples.clear()
}
