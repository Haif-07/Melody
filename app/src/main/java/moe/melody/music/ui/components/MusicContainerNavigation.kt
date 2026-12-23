package moe.melody.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.Song
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.CoverSize
import moe.melody.music.ui.player.AlbumPaletteExtractor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme
import moe.melody.music.ui.effects.miuix.rememberSquircleShape

/** Describes the destination without coupling reusable cards to the activity's route classes. */
internal data class MusicContainerKey(val type: String, val identity: List<String> = emptyList())

internal sealed interface MusicContainerDestination {
    val bindingKey: MusicContainerKey

    data class Album(
        val name: String,
        val artist: String,
        val albumId: String = "",
        val pluginId: String = "",
        val albumMid: String = "",
        val librarySongs: List<Song> = emptyList(),
        val collectedAlbum: SavedAlbum? = null,
        val cover: String = "",
        val localOnly: Boolean = false,
    ) : MusicContainerDestination {
        override val bindingKey get() = MusicContainerKey("album", listOf(
            name, artist, albumId, pluginId, albumMid, collectedAlbum?.key.orEmpty(),
            if (localOnly) "local" else if (librarySongs.firstOrNull()?.isCloud == true) "cloud" else "online",
            if (localOnly || librarySongs.firstOrNull()?.isCloud == true) librarySongs.firstOrNull()?.id.orEmpty() else "",
        ))
    }

    data class Playlist(val id: String) : MusicContainerDestination {
        override val bindingKey get() = MusicContainerKey("playlist", listOf(id))
    }
    data class OnlinePlaylist(val id: String, val name: String, val cover: String = "") : MusicContainerDestination {
        override val bindingKey get() = MusicContainerKey("online-playlist", listOf(id, name))
    }
    data object Favorites : MusicContainerDestination {
        override val bindingKey get() = MusicContainerKey("favorites")
    }
    data class Artist(val name: String, val id: String = "", val pluginId: String = "",
        val librarySongs: List<Song>? = null, val avatar: String = "") : MusicContainerDestination {
        override val bindingKey get() = MusicContainerKey("artist", listOf(name, id, pluginId,
            librarySongs?.firstOrNull()?.source.orEmpty(), librarySongs?.firstOrNull()?.id.orEmpty()))
    }

}

internal typealias MusicContainerRouteFactory = (NavKey, MusicContainerDestination, String?) -> NavKey
internal val LocalMusicContainerRoutes = staticCompositionLocalOf<MusicContainerRouteFactory?> { null }
internal val LocalMusicContainerPreviewCover = staticCompositionLocalOf<String?> { null }

internal val MusicContainerExpansion = NavTransitions.expansion(
    motion = NavMotion(programmatic = NavSettleSpec.Tween(550, FastOutSlowInEasing)),
)

private val musicContainerArtworkColors = android.util.LruCache<String, Color>(128)

internal fun musicArtworkSurface(dominant: Color): Color {
    val dark = dominant.luminance() < 0.38f
    return lerp(dominant, if (dark) Color.Black else Color.White, if (dark) 0.38f else 0.36f)
}

@Composable
private fun rememberMusicContainerSurface(cover: String?, fallback: Color): Color {
    val url = cover?.takeIf { it.isNotBlank() }
    var surface by remember(url) { mutableStateOf(url?.let(musicContainerArtworkColors::get)) }
    LaunchedEffect(url) {
        if (url == null || surface != null) return@LaunchedEffect
        try {
            val color = withContext(Dispatchers.Default) {
                val bitmap = CoverLoader.cachedBest(url)
                    ?: CoverLoader.load(url, maxSize = CoverSize.MEDIUM.decode, foreground = false)
                    ?: return@withContext null
                val image = bitmap.asAndroidBitmap()
                val dominant = AlbumPaletteExtractor.paletteOf(image)?.dominant
                    ?: Color(image.getPixel(image.width / 2, image.height / 2)).copy(alpha = 1f)
                musicArtworkSurface(dominant)
            }
            if (color != null) {
                musicContainerArtworkColors.put(url, color)
                surface = color
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep an opaque fallback when the preview image is unavailable.
        }
    }
    return surface ?: if (url != null) Color(0xFF2B2930) else fallback
}

/** Record only the visible card surface; Miuix owns its capture, expansion, return and cleanup. */
@Composable
internal fun Modifier.musicContainerSource(
    destination: MusicContainerDestination,
    sourceKey: String,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MiuixTheme.colorScheme.surface,
    shape: Shape? = null,
    enabled: Boolean = true,
    previewCover: String? = null,
): Modifier {
    if (!enabled) return this
    val factory = LocalMusicContainerRoutes.current ?: return this
    val origin = LocalNavTransitionScope.current.entryKey ?: return this
    val route = remember(factory, origin, destination, previewCover) { factory(origin, destination, previewCover) }
    val artworkSurface = when (destination) {
        is MusicContainerDestination.Playlist, MusicContainerDestination.Favorites -> null
        else -> previewCover
    }
    val surface = rememberMusicContainerSurface(artworkSurface, containerColor)
    val outline = shape ?: rememberSquircleShape(cornerRadius)
    return navTransitionSource(route, cornerRadius = cornerRadius, containerColor = surface,
        shape = outline, sourceKey = sourceKey).graphicsLayer {
        this.shape = outline
        clip = true
        // Confine backdrop/blur child layers to the card before Miuix retains its drawing.
        compositingStrategy = CompositingStrategy.Offscreen
    }
}
