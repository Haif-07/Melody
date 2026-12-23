package moe.melody.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalContentColor

object TopBarIconDefaults {
    val Size: Dp = 28.dp
    val Weight: Float = 300f
}

fun VariableSymbol.toTopBarVector(): ImageVector = toImageVector(TopBarIconDefaults.Weight)

@Immutable
data class TopBarSlotFx(
    val alpha: Float = 1f,
)

val LocalTopBarSlotFx = compositionLocalOf { TopBarSlotFx() }

internal val LocalTopBarContentColor = compositionLocalOf<Color?> { null }

internal fun topBarContentColor(background: Color): Color =
    if (background.luminance() <= 0.179f) Color.White else Color(0xFF15151A)

@Composable
fun topBarSlotAlpha(): Float = LocalTopBarSlotFx.current.alpha

@Composable
fun TopBarIcon(
    symbol: VariableSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        imageVector = symbol.toTopBarVector(),
        contentDescription = contentDescription,
        modifier = Modifier.size(TopBarIconDefaults.Size).topBarSlotGlyph(modifier),
        tint = LocalTopBarContentColor.current?.copy(alpha = tint.alpha) ?: tint,
    )
}

@Composable
fun TopBarIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = Modifier.size(TopBarIconDefaults.Size).topBarSlotGlyph(modifier),
        tint = LocalTopBarContentColor.current?.copy(alpha = tint.alpha) ?: tint,
    )
}

@Composable
private fun Modifier.topBarSlotGlyph(outer: Modifier): Modifier {
    val glyphAlpha = LocalTopBarSlotFx.current.alpha
    return this
        .then(outer)
        .then(if (glyphAlpha < 1f) Modifier.graphicsLayer { alpha = glyphAlpha } else Modifier)
}

@Composable
fun TopBarGlassAction(
    imageVector: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = if (enabled) {
        MiuixTheme.colorScheme.onSurface
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    },
) {
    GlassIconButton(
        onClick = { if (enabled) onClick() },
        modifier = modifier,
    ) {
        TopBarIcon(
            imageVector = imageVector,
            contentDescription = description,
            tint = tint,
        )
    }
}

@Composable
fun TopBarGlassAction(
    symbol: VariableSymbol,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = if (enabled) {
        MiuixTheme.colorScheme.onSurface
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    },
) {
    GlassIconButton(
        onClick = { if (enabled) onClick() },
        modifier = modifier,
    ) {
        TopBarIcon(
            symbol = symbol,
            contentDescription = description,
            tint = tint,
        )
    }
}

@Composable
internal fun TopBarSlotGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    appearanceOverride: ArtworkButtonAppearance? = null,
    content: @Composable () -> Unit,
) {
    val contrast = LocalArtworkTopBarContrast.current
    val fixedAppearance = appearanceOverride ?: LocalFixedTopBarButtonAppearance.current
    val surfaceAlpha = topBarSlotAlpha()
    if (contrast == null && fixedAppearance == null) {
        GlassIconButton(onClick = onClick, modifier = modifier, surfaceAlpha = surfaceAlpha, content = content)
        return
    }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    var buttonCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val appearanceState = remember(contrast, contrast?.sourceKey) { ArtworkButtonAppearanceState() }
    val candidate = if (fixedAppearance == null && appearanceState.confirmed == null) contrast?.buttonAppearance(
        buttonCoordinates?.let { contrast.buttonBounds(it) } ?: bounds,
    ) else null
    SideEffect { appearanceState.confirm(candidate) }
    val appearance = fixedAppearance ?: appearanceState.confirmed ?: candidate
        ?: ArtworkButtonAppearance(MiuixTheme.colorScheme.surface.luminance() <= 0.179f)
    val material = remember(appearance) { appearance.material() }
    GlassIconButton(
        onClick = onClick,
        inheritTopBarMaterial = false,
        material = material,
        fill = appearance.fill,
        stroke = GlassEdgeStrokes.forTheme(appearance.lightIcons,
            GlassEdgeStrokes.SmallLight, GlassEdgeStrokes.SmallDark),
        modifier = modifier.then(if (fixedAppearance == null) Modifier.onGloballyPositioned { coordinates ->
            buttonCoordinates = coordinates
            bounds = contrast?.buttonBounds(coordinates) ?: Rect.Zero
        } else Modifier),
        surfaceAlpha = surfaceAlpha,
        content = {
            CompositionLocalProvider(LocalTopBarContentColor provides appearance.iconColor) {
                content()
            }
        },
    )
}

@Composable
fun TopBarSlotSwap(
    selecting: Boolean,
    modifier: Modifier = Modifier,
    align: Alignment = Alignment.CenterEnd,
    normal: @Composable () -> Unit,
    selectingContent: @Composable () -> Unit,
) {
    val timeline = remember { Animatable(if (selecting) 1f else 0f) }
    LaunchedEffect(selecting) {
        timeline.animateTo(
            targetValue = if (selecting) 1f else 0f,
            animationSpec = tween(SlotSwapMillis, easing = FastOutSlowInEasing),
        )
    }
    val progress = timeline.value

    val travel = if (selecting) progress else 1f - progress
    val outT = (travel / SlotOutFraction).coerceIn(0f, 1f)
    val inT = ((travel - SlotInDelay) / (1f - SlotInDelay)).coerceIn(0f, 1f)
    val outAlpha = 1f - outT
    val inAlpha = inT.coerceIn(0f, 1f)
    val outScale = 1f - SlotExitShrink * outT

    val inScale = SlotEnterScale + (1f - SlotEnterScale) * easeOutCubic(inT)

    val selectingAlpha = if (selecting) inAlpha else outAlpha
    val selectingScale = if (selecting) inScale else outScale
    val normalAlpha = if (selecting) outAlpha else inAlpha
    val normalScale = if (selecting) outScale else inScale

    val showNormal = normalAlpha > 0.002f || progress <= 0.002f
    val showSelecting = selectingAlpha > 0.002f || progress >= 0.998f

    Layout(
        modifier = modifier,
        content = {
            if (showNormal) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = normalScale
                        scaleY = normalScale
                    },
                ) {
                    CompositionLocalProvider(
                        LocalTopBarSlotFx provides TopBarSlotFx(alpha = normalAlpha),
                    ) { normal() }
                }
            }
            if (showSelecting) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = selectingScale
                        scaleY = selectingScale
                    },
                ) {
                    CompositionLocalProvider(
                        LocalTopBarSlotFx provides TopBarSlotFx(alpha = selectingAlpha),
                    ) { selectingContent() }
                }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val width = when {
            placeables.isEmpty() -> 0
            placeables.size == 1 -> placeables[0].width

            else -> lerpInt(
                placeables[0].width,
                placeables[1].width,
                (travel / 0.5f).coerceIn(0f, 1f),
            )
        }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            placeables.forEach { placeable ->
                val x = if (align == Alignment.CenterEnd) width - placeable.width else 0
                placeable.place(x, (height - placeable.height) / 2)
            }
        }
    }
}

private const val SlotSwapMillis = 460

private const val SlotOutFraction = 0.26f

private const val SlotInDelay = 0.30f

private const val SlotEnterScale = 0.72f

private const val SlotExitShrink = 0.10f

private fun easeOutCubic(t: Float): Float {
    val u = 1f - t
    return 1f - u * u * u
}

private fun lerpInt(start: Int, stop: Int, fraction: Float): Int =
    (start + (stop - start) * fraction).roundToInt()
