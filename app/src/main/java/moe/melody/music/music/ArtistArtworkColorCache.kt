package moe.melody.music.music

import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class ArtistArtworkRequest(
    val name: String,
    val artistId: String,
    val pluginId: String,
    val avatar: String,
    val fallbackCover: String,
)

/** Retain resolved colors across statistics-card disposal and navigation. */
internal object ArtistArtworkColorCache {
    private const val MAX_ENTRIES = 256
    private const val SUCCESS_TTL_MS = 6 * 60 * 60 * 1000L
    private const val RETRY_TTL_MS = 60 * 1000L
    private data class Entry<T>(val value: T, val expiresAt: Long) {
        fun fresh() = SystemClock.elapsedRealtime() < expiresAt
    }
    private data class ArtistKey(val name: String, val id: String, val plugin: String)
    private val colors = LruCacheMap<ArtistArtworkRequest, Entry<Color?>>(MAX_ENTRIES)
    private val avatars = LruCacheMap<ArtistKey, Entry<String>>(MAX_ENTRIES)
    private val colorLocks = KeyedMutex<ArtistArtworkRequest>()
    private val avatarLocks = KeyedMutex<ArtistKey>()

    // Even an expired color is a better first frame while its refresh is pending.
    fun cached(request: ArtistArtworkRequest): Color? = colors[request]?.value

    suspend fun load(request: ArtistArtworkRequest): Color? = withContext(Dispatchers.IO) {
        colorLocks.withLock(request) {
            colors[request]?.takeIf { it.fresh() }?.let { return@withLock it.value }
            val generation = colors.generation()
            val avatar = request.avatar.ifBlank { resolveAvatar(request) }
            var url = avatar
            var image = readArtwork(url)
            val avatarLoaded = image != null
            if (image == null) {
                url = request.fallbackCover
                image = readArtwork(url)
            }
            val color = image?.let { ArtworkColorCache.sample(url, it).palette?.dominant }
            // A fallback cover may resolve a color while the avatar is still unavailable.
            // Keep that first-frame color, but retry the avatar after a short window.
            val ttl = if (avatarLoaded && color != null) SUCCESS_TTL_MS else RETRY_TTL_MS
            val retained = color ?: colors[request]?.value
            colors.putIfGeneration(request, Entry(retained, SystemClock.elapsedRealtime() + ttl), generation)
            retained
        }
    }

    suspend fun avatar(name: String, artistId: String, pluginId: String): String =
        resolveAvatar(ArtistArtworkRequest(name, artistId, pluginId, "", ""))

    private suspend fun resolveAvatar(request: ArtistArtworkRequest): String {
        val key = ArtistKey(request.name, request.artistId, request.pluginId)
        return avatarLocks.withLock(key) {
            avatars[key]?.takeIf { it.fresh() }?.let { return@withLock it.value }
            val generation = avatars.generation()
            val avatar = runCatchingCancellable {
                StreamApi.artistAvatar(request.name, request.artistId, request.pluginId)
            }.getOrDefault("")
            val ttl = if (avatar.isBlank()) RETRY_TTL_MS else SUCCESS_TTL_MS
            avatars.putIfGeneration(key, Entry(avatar, SystemClock.elapsedRealtime() + ttl), generation)
            avatar
        }
    }

    private suspend fun readArtwork(url: String) = runCatchingCancellable {
        if (url.isBlank()) null
        else CoverLoader.cached(url, CoverSize.SMALL.decode) ?: CoverLoader.load(url, CoverSize.SMALL.decode)
    }.getOrNull()

    fun clear() {
        colors.clear()
        avatars.clear()
    }
}
