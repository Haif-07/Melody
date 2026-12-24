package moe.melody.music.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout

internal data class GlassMenuEntry(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

internal data class GlassMenuOption(
    val label: String,
    val icon: ImageVector? = null,
    val selected: Boolean = false,
    val submenu: List<GlassMenuSection> = emptyList(),
    val onClick: () -> Unit = {},
)

internal data class GlassMenuSection(val options: List<GlassMenuOption>)

@Composable
internal fun GlassMenuPopup(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    items: List<GlassMenuEntry>,
) {
    val mounted = rememberPopupMounted(expanded)
    if (!mounted.value) return

    val advanced = LocalAdvancedMaterialEnabled.current

    PopupLayout(
        visible = mounted,
        enableWindowDim = false,
        enableBackHandler = false,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        renderInRootScaffold = true,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlassMenuTransformContent(
                expanded = expanded,
                anchor = anchor,
                anchorContent = anchorContent,
                backdrop = backdrop?.takeIf { advanced },
                onDismiss = onDismiss,
                items = items,
            )
        }
    }
}

@Composable
private fun BoxScope.GlassMenuTransformContent(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    items: List<GlassMenuEntry>,
) {
    val haptic = LocalHapticFeedback.current
    val show = rememberMenuShow(expanded)

    GlassTransformPopup(
        show = show.value,
        onDismissRequest = onDismiss,
        anchor = anchor,
        backdrop = backdrop,
        anchorContent = anchorContent,
    ) {
        items.forEach { item ->
            GlassPopupItem(
                text = item.label,
                icon = item.icon,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDismiss()
                    item.onClick()
                },
            )
        }
    }
}

@Composable
internal fun GlassMenuSectionsPopup(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    sections: List<GlassMenuSection>,
) {
    val mounted = rememberPopupMounted(expanded)
    if (!mounted.value) return

    val advanced = LocalAdvancedMaterialEnabled.current

    PopupLayout(
        visible = mounted,
        enableWindowDim = false,
        enableBackHandler = false,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        renderInRootScaffold = true,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlassMenuSectionsContent(
                expanded = expanded,
                anchor = anchor,
                anchorContent = anchorContent,
                backdrop = backdrop?.takeIf { advanced },
                onDismiss = onDismiss,
                sections = sections,
            )
        }
    }
}

@Composable
private fun BoxScope.GlassMenuSectionsContent(
    expanded: Boolean,
    anchor: GlassPopupAnchor,
    anchorContent: @Composable () -> Unit,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    sections: List<GlassMenuSection>,
) {
    val haptic = LocalHapticFeedback.current
    val show = rememberMenuShow(expanded)
    // GlassIconDropdownMenu in miuix 0.9.5-rc06 drops DropdownItem.icon.
    // Render action menus through GlassPopupItem, which accepts the icon directly.
    if (sections.all { section -> section.options.all { it.submenu.isEmpty() } }) {
        GlassTransformPopup(
            show = show.value,
            onDismissRequest = onDismiss,
            anchor = anchor,
            backdrop = backdrop,
            anchorContent = anchorContent,
        ) {
            sections.forEachIndexed { index, section ->
                section.options.forEach { option ->
                    GlassPopupItem(
                        text = option.label,
                        icon = option.icon,
                        selected = option.selected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onDismiss()
                            option.onClick()
                        },
                    )
                }
                if (index < sections.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = GlassPopupDefaults.DividerPaddingHorizontal,
                            vertical = GlassPopupDefaults.DividerPaddingVertical,
                        ),
                        thickness = GlassPopupDefaults.DividerThickness,
                    )
                }
            }
        }
        return
    }
    fun optionItem(option: GlassMenuOption): DropdownItem = DropdownItem(
        text = option.label,
        selected = option.selected,
        icon = option.icon?.let { vector ->
            { modifier -> Icon(vector, contentDescription = null, modifier = modifier.size(24.dp)) }
        },
        children = option.submenu.takeIf { it.isNotEmpty() }?.flatMap { section -> section.options.map(::optionItem) },
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onDismiss()
            option.onClick()
        },
    )
    GlassIconDropdownMenu(
        show = show.value,
        onDismissRequest = onDismiss,
        anchor = anchor,
        backdrop = backdrop,
        anchorContent = anchorContent,
        entries = sections.map { section -> DropdownEntry(section.options.map(::optionItem)) },
        collapseOnSelection = true,
    )
}

@Composable
private fun rememberMenuShow(expanded: Boolean): MutableState<Boolean> {
    val show = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show.value = true }
    LaunchedEffect(expanded) { if (!expanded) show.value = false }
    return show
}

@Composable
internal fun rememberPopupMounted(
    expanded: Boolean,
    exitMs: Long = 320L,
): MutableState<Boolean> {
    val mounted = remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            mounted.value = true
        } else if (mounted.value) {
            delay(exitMs)
            mounted.value = false
        }
    }
    return mounted
}
