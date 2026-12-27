package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.SavedAlbum
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val AlbumShelfCaptionTopInset = 8.dp
private val CaptionLineGap = 2.dp
private val CaptionTitleLineHeight = 22.sp
private val CaptionArtistLineHeight = 17.sp

@Composable
internal fun albumShelfCaptionHeight(): Dp = with(LocalDensity.current) {
    CaptionTitleLineHeight.toDp() + CaptionArtistLineHeight.toDp() +
        AlbumShelfCaptionTopInset + CaptionLineGap
}

@Composable
internal fun AlbumShelfCaption(album: SavedAlbum, modifier: Modifier = Modifier) {
    val shadowRadius = with(LocalDensity.current) { 1.dp.toPx() }
    val textStyle = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset.Zero, shadowRadius))
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CaptionLineGap)) {
        Text(album.name.ifBlank { "未知专辑" },
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.onSurface, style = textStyle,
            fontSize = 16.sp, lineHeight = CaptionTitleLineHeight, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(album.artist.ifBlank { "未知艺人" }, modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            style = textStyle, fontSize = 12.sp, lineHeight = CaptionArtistLineHeight,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
