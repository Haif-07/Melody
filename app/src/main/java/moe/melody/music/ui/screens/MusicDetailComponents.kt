package moe.melody.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import moe.melody.music.R
import moe.melody.music.music.CoverSize
import moe.melody.music.music.NetCover
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.components.FavoriteHeartRed
import moe.melody.music.ui.components.ArtworkBackdropState
import moe.melody.music.ui.components.LocalMusicContainerPreviewCover
import moe.melody.music.ui.components.musicArtworkSurface
import moe.melody.music.ui.components.SkeletonBlock
import moe.melody.music.ui.components.SongPairRow
import moe.melody.music.ui.components.TrackCoverSize
import moe.melody.music.ui.components.rememberSkeletonAlpha
import moe.melody.music.ui.player.ShuffleIcon
import moe.melody.music.ui.effects.miuix.LocalActiveBackdrop
import moe.melody.music.ui.effects.miuix.LocalCardGlassStyle
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.theme.artworkCardFallback
import moe.melody.music.ui.theme.artworkCardSurface
import moe.melody.music.ui.utils.isAppDarkTheme
import moe.melody.music.ui.theme.lerpColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.OverseasMusic
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class MusicHeroTitleState {
    var titleBottomY by mutableFloatStateOf(Float.NaN)
    var topBarBottomY by mutableFloatStateOf(Float.NaN)
    val artwork = ArtworkBackdropState()
}

internal val LocalMusicHeroTitleState = staticCompositionLocalOf<MusicHeroTitleState?> { null }

internal val MusicDetailContentInset = 16.dp
internal val MusicDetailHeadingInset = 26.dp
private val MusicDetailHeroInset = 24.dp

// Match the favorite-song list: the action's own 40dp slot supplies the
// trailing space, while a single-column row supplies its leading cover inset.
internal fun musicDetailTrackPadding(columns: Int) = PaddingValues(
    start = if (columns == 1) MusicDetailContentInset else 0.dp,
    top = 8.dp, end = 0.dp, bottom = 8.dp,
)

internal fun musicAlbumTrackPadding(columns: Int) = PaddingValues(
    // The number's 32dp slot and menu's 40dp slot have the same centre inset.
    start = if (columns == 1) MusicDetailContentInset else 0.dp,
    top = 4.dp, end = 12.dp, bottom = 4.dp,
)

@Composable
internal fun MusicDetailTheme(cover: String?, useCardBackground: Boolean = false,
                             content: @Composable (Colors, LayerBackdrop) -> Unit) {
    val artwork = rememberAlbumArtwork(cover, excludeNearWhite = useCardBackground)
    val appDark = isAppDarkTheme()
    val dominant = artwork?.palette?.dominant ?: if (!useCardBackground) artwork?.fallbackColor else null
    // Landscape shelves use the same pale-pixel filtering and surface rule
    // as the "猜你想听" recommendation cards.
    val cardBackground = dominant?.let(::artworkCardSurface)
        ?: artworkCardFallback(MiuixTheme.colorScheme.primary)
    val dark = if (useCardBackground) cardBackground.luminance() <= 0.179f
        else dominant?.let { it.luminance() < 0.38f } ?: appDark
    val targetColors = remember(artwork?.palette, dark, useCardBackground, cardBackground) {
        val base = albumControlColors(artwork?.palette, dark)
        val surface = if (useCardBackground) cardBackground else dominant?.let(::musicArtworkSurface) ?: base.surface
        base.copy(background = surface, surface = surface,
            primary = if (useCardBackground) base.onSurface else base.primary,
            surfaceContainer = lerp(surface, if (dark) Color.White else Color.Black, 0.08f),
            dividerLine = base.onSurface.copy(alpha = 0.12f))
    }
    // Artwork may arrive during expansion; blend its palette instead of flashing
    // between the application's surface and a light/dark album surface.
    var colors by remember { mutableStateOf(targetColors) }
    LaunchedEffect(targetColors) {
        val start = colors
        if (start == targetColors) return@LaunchedEffect
        Animatable(0f).animateTo(1f, tween(450, easing = FastOutSlowInEasing)) {
            colors = lerpColors(start, targetColors, value)
        }
    }
    val cardStyle = rememberUpdatedState(albumControlCardStyle(dark))
    val detailBackdrop = rememberLayerBackdrop(backgroundColor = colors.surface)
    CompositionLocalProvider(
        moe.melody.music.ui.theme.miuixLocalColors provides colors,
        LocalCardGlassStyle provides cardStyle,
        LocalActiveBackdrop provides detailBackdrop,
    ) { content(colors, detailBackdrop) }
}

@Composable
internal fun MusicDetailBackground(color: Color, backdrop: LayerBackdrop) {
    Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(color))
}

@Composable
internal fun MusicHeroHeader(
    cover: String?, title: String, subtitle: String, summary: String,
    onPlay: () -> Unit, onShuffle: () -> Unit,
    actionIcon: ImageVector, actionDescription: String, onAction: () -> Unit,
    selected: Boolean = false, actionEnabled: Boolean = true,
    artistMode: Boolean = false,
    onInfo: (() -> Unit)? = null,
    description: String = "",
    onCoverLongPress: (() -> Unit)? = null,
    actionModifier: Modifier = Modifier,
    actionIconModifier: Modifier = Modifier,
    selectedActionColor: Color = FavoriteHeartRed,
    loading: Boolean = false,
    artists: List<String>? = null,
    onArtistsClick: (() -> Unit)? = null,
) {
    val scheme = MiuixTheme.colorScheme
    val titleState = LocalMusicHeroTitleState.current
    val artworkState = titleState?.artwork
    androidx.compose.runtime.SideEffect {
        if (artworkState != null && artworkState.sourceKey != cover) {
            artworkState.sourceKey = cover
            artworkState.image = null
        }
    }
    DisposableEffect(artworkState) {
        onDispose {
            artworkState?.coverBounds = Rect.Zero
            artworkState?.coverCoordinates = null
        }
    }
    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val heroHeight = (maxWidth * if (artistMode) 1.10f else 1.04f).coerceIn(300.dp, 540.dp)
            Box(
                Modifier.fillMaxWidth().height(heroHeight).onGloballyPositioned { coordinates ->
                    artworkState?.coverCoordinates = coordinates
                    val origin = coordinates.localToWindow(Offset.Zero)
                    val end = coordinates.localToWindow(Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                    artworkState?.coverBounds = Rect(origin, end)
                }.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null,
                    onClick = {}, onLongClick = onCoverLongPress,
                ),
            ) {
                NetCover(cover, modifier = Modifier.fillMaxSize(), corner = 0.dp, maxSize = CoverSize.LARGE.decode,
                    pinned = true, placeholder = true, fadeIn = artistMode,
                    placeholderIcon = (if (artistMode) MiuixIcons.Symbol.ContactsCircle else MiuixIcons.Symbol.OverseasMusic).toImageVector(),
                    fallbackUrl = LocalMusicContainerPreviewCover.current,
                    onImageState = artworkState?.let { state -> { _, alpha ->
                        state.imageAlpha = alpha
                    } },
                    onLoadedImage = artworkState?.let { state -> { source, image ->
                        // Expansion previews may belong to the previous list cover.
                        // Confirm contrast only from the current header's source.
                        if (source == cover) {
                            state.sourceKey = source
                            state.image = image
                        }
                    } })
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0f to Color.Transparent, 0.44f to Color.Transparent,
                    0.78f to scheme.surface.copy(alpha = 0.70f), 1f to scheme.surface,
                )))
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = MusicDetailHeroInset, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(title, modifier = Modifier.onGloballyPositioned { coordinates ->
                        titleState?.titleBottomY = coordinates.positionInRoot().y + coordinates.size.height
                    }, color = scheme.onSurface, fontSize = if (artistMode) 38.sp else 28.sp,
                        fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (artists != null) MusicAlbumArtists(artists, onArtistsClick)
                    else if (subtitle.isNotBlank()) Text(subtitle, color = scheme.onSurfaceSecondary,
                        fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Crossfade(targetState = loading, animationSpec = tween(260), label = "detailSummary",
                        modifier = Modifier.fillMaxWidth().height(20.dp)) { pending ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (pending) SkeletonBlock(Modifier.width(116.dp).height(18.dp), rememberSkeletonAlpha())
                            else if (summary.isNotBlank()) Text(summary, color = scheme.onSurfaceVariantSummary,
                                fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = MusicDetailHeroInset, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (artistMode) MusicDetailCircle(
                imageVector = MiuixIcons.Symbol.Info.toImageVector(), description = "艺人简介",
                onClick = { onInfo?.invoke() }, enabled = onInfo != null,
            ) else MusicDetailCircle(imageVector = ShuffleIcon, description = "随机播放", onClick = onShuffle)
            val interaction = remember { MutableInteractionSource() }
            val bounce = rememberChipBounce(interaction)
            val playModifier = if (artistMode) Modifier.size(64.dp) else Modifier.width(148.dp).height(50.dp)
            Row(
                playModifier.chipBounce(bounce).clip(CircleShape)
                    .background(scheme.onSurface).clickable(interactionSource = interaction, indication = null, onClick = onPlay),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ImageVector.vectorResource(R.drawable.ic_player_play), contentDescription = "播放全部",
                    modifier = Modifier.size(24.dp), tint = scheme.surface)
                if (!artistMode) Text("播放", modifier = Modifier.padding(start = 8.dp),
                    color = scheme.surface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            MusicDetailCircle(actionIcon, actionDescription, onAction,
                modifier = actionModifier, iconModifier = actionIconModifier, selected = selected, enabled = actionEnabled,
                selectedColor = selectedActionColor)
        }
        if (description.isNotBlank()) {
            MusicDescriptionPreview(description, onInfo)
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MusicAlbumArtists(artists: List<String>, onClick: (() -> Unit)?) {
    val scheme = MiuixTheme.colorScheme
    Text(
        text = artists.joinToString(" / ").ifBlank { "未知艺人" },
        modifier = Modifier.width(180.dp).clickable(
            enabled = artists.isNotEmpty() && onClick != null,
            interactionSource = remember { MutableInteractionSource() }, indication = null,
            onClickLabel = "查看全部艺人", onClick = { onClick?.invoke() },
        ),
        color = scheme.onSurfaceSecondary, fontSize = 16.sp, lineHeight = 22.sp,
        fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun MusicTrackListSkeleton(columns: Int, rows: Int = 4, horizontalInset: Dp = 0.dp) {
    Column(Modifier.fillMaxWidth()) {
        repeat(rows) { row ->
            MusicTrackRowSkeleton(columns, row, horizontalInset)
            top.yukonga.miuix.kmp.basic.HorizontalDivider(modifier = Modifier.padding(horizontal = MusicDetailContentInset))
        }
    }
}

@Composable
internal fun MusicTrackRowSkeleton(columns: Int, row: Int = 0, horizontalInset: Dp = 0.dp, titleOnly: Boolean = false) {
    val alpha = rememberSkeletonAlpha()
    SongPairRow(pair = List(columns) { it }, startIndex = row * columns, columns = columns,
        modifier = Modifier.padding(horizontal = horizontalInset), edgeInsetEnabled = horizontalInset == 0.dp) { _, _ ->
                Row(
                    Modifier.fillMaxWidth().padding(start = if (horizontalInset == 0.dp && columns == 1) MusicDetailContentInset else 0.dp,
                        top = if (titleOnly) 4.dp else 8.dp,
                        end = if (titleOnly) 12.dp else 0.dp,
                        bottom = if (titleOnly) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (titleOnly) Box(Modifier.width(32.dp).height(40.dp), contentAlignment = Alignment.Center) {
                        SkeletonBlock(Modifier.width(16.dp).height(18.dp), alpha)
                    } else SkeletonBlock(Modifier.size(TrackCoverSize), alpha, corner = 8.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.74f).height(18.dp), alpha)
                        if (!titleOnly) SkeletonBlock(Modifier.fillMaxWidth(0.46f).height(12.dp), alpha)
                    }
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        SkeletonBlock(Modifier.size(18.dp), alpha)
                    }
                }
    }
}

@Composable
private fun MusicDescriptionPreview(description: String, onMore: (() -> Unit)?) {
    val scheme = MiuixTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val preview = remember(description) { description.trim().replace(Regex("\\s+"), " ") }
    val style = MiuixTheme.textStyles.body2.copy(
        color = scheme.onSurfaceSecondary, fontSize = 14.sp, lineHeight = 21.sp,
    )
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = MusicDetailContentInset)) {
        val textConstraints = Constraints(maxWidth = constraints.maxWidth)
        val text = remember(preview, textConstraints, style, measurer, onMore, scheme.onSurface) {
            fun fits(value: AnnotatedString): Boolean = !measurer.measure(
                text = value, style = style, maxLines = 2, constraints = textConstraints,
            ).hasVisualOverflow
            fun shortened(end: Int): AnnotatedString = buildAnnotatedString {
                val safeEnd = if (end > 0 && end < preview.length && preview[end - 1].isHighSurrogate() &&
                    preview[end].isLowSurrogate()) end - 1 else end
                append(preview.take(safeEnd).trimEnd())
                append("… ")
                withLink(LinkAnnotation.Clickable(
                    tag = "description-more",
                    styles = TextLinkStyles(style = SpanStyle(color = scheme.onSurface, fontWeight = FontWeight.Medium)),
                    linkInteractionListener = { onMore?.invoke() },
                )) { append("更多") }
            }
            val full = AnnotatedString(preview)
            if (onMore == null || fits(full)) full else {
                var low = 0
                var high = preview.length
                while (low < high) {
                    val middle = (low + high + 1) / 2
                    if (fits(shortened(middle))) low = middle else high = middle - 1
                }
                shortened(low)
            }
        }
        Text(text, style = style, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 2,
            overflow = TextOverflow.Clip)
    }
}

@Composable
private fun MusicDetailCircle(
    imageVector: ImageVector, description: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, selected: Boolean = false, enabled: Boolean = true,
    iconModifier: Modifier = Modifier,
    selectedColor: Color = FavoriteHeartRed,
) {
    val interaction = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interaction)
    Box(modifier.size(48.dp)
        .chipBounce(bounce).cardGlass(CircleShape).clip(CircleShape)
        .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center) {
        val tint = if (selected) selectedColor else MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f)
        Icon(imageVector, contentDescription = description, modifier = iconModifier.size(24.dp), tint = tint)
    }
}
