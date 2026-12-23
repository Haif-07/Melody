package moe.melody.music.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.NetCover
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.Collator
import java.util.Locale
import moe.melody.music.music.CoverSize
import moe.melody.music.music.LibraryAlbum
import moe.melody.music.music.LibraryArtist
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import moe.melody.music.ui.utils.LibrarySortKey
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun List<LibraryAlbum>.sortedLibraryAlbums(key: LibrarySortKey, descending: Boolean): List<LibraryAlbum> {
    val collator = Collator.getInstance(Locale.CHINA)
    val comparator: Comparator<LibraryAlbum> = when (key) {
        LibrarySortKey.ARTIST -> Comparator<LibraryAlbum> { a, b -> collator.compare(a.artist, b.artist) }
        LibrarySortKey.FILE_SIZE -> compareBy { it.fileSize }
        LibrarySortKey.ADDED_TIME -> compareBy { it.addedAt }
        LibrarySortKey.DURATION -> compareBy { it.duration }
        else -> Comparator { a, b -> collator.compare(a.name, b.name) }
    }
    return sortedWith(if (descending) comparator.reversed() else comparator)
}

internal fun List<LibraryArtist>.sortedLibraryArtists(key: LibrarySortKey, descending: Boolean): List<LibraryArtist> {
    val collator = Collator.getInstance(Locale.CHINA)
    val comparator: Comparator<LibraryArtist> = when (key) {
        LibrarySortKey.FILE_SIZE -> compareBy<LibraryArtist> { it.fileSize }
        LibrarySortKey.ADDED_TIME -> compareBy { it.addedAt }
        LibrarySortKey.DURATION -> compareBy { it.duration }
        else -> Comparator { a, b -> collator.compare(a.name, b.name) }
    }
    return sortedWith(if (descending) comparator.reversed() else comparator)
}

@Composable
internal fun LibraryAlbumGridCell(album: LibraryAlbum, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cover = remember(album.songs) { album.songs.firstOrNull()?.let { StreamApi.coverUrl(it, CoverSize.MEDIUM.request) } }
    val destination = remember(album, cover) { album.destination(cover.orEmpty()) }
    val interactionSource = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interactionSource)
    Column(
        modifier = modifier.chipBounce(bounce)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NetCover(
            url = cover, corner = 20.dp, contentDescription = album.name,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).musicContainerSource(
                destination = destination,
                sourceKey = "library-album:${album.key}", cornerRadius = 20.dp, previewCover = cover,
            ),
        )
        Text(album.name, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            color = MiuixTheme.colorScheme.onSurface, fontSize = 17.sp, lineHeight = 22.sp,
            fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun LibraryArtistRow(artist: LibraryArtist, onClick: () -> Unit) {
    val followed by MusicLibrary.followedArtists.collectAsState()
    val avatar = followed.firstOrNull { it.name.equals(artist.name, ignoreCase = true) }?.avatar?.ifBlank { null }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NetCover(avatar, modifier = Modifier.size(60.dp)
            .musicContainerSource(MusicContainerDestination.Artist(artist.name, librarySongs = artist.songs,
                avatar = avatar.orEmpty()), sourceKey = "library-artist:${artist.name}",
                cornerRadius = 30.dp, shape = CircleShape, previewCover = avatar), corner = 30.dp,
            contentDescription = artist.name, placeholderIcon = MiuixIcons.Symbol.ContactsCircle.toImageVector())
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(artist.name, color = MiuixTheme.colorScheme.onSurface, fontSize = 17.sp,
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${artist.songs.size} 首歌曲", color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp)
        }
    }
}

internal fun LibraryAlbum.destination(cover: String = ""): MusicContainerDestination.Album =
    MusicContainerDestination.Album(name = name, artist = artist, librarySongs = songs,
        pluginId = if (songs.firstOrNull()?.isCloud == true) "cloud" else "",
        localOnly = songs.firstOrNull()?.isCloud != true, cover = cover)
