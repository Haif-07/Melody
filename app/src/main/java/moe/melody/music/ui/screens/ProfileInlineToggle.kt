package moe.melody.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Shared by song ranking and the day timeline so both switches keep the same appearance. */
@Composable
internal fun ProfileInlineToggle(label: String, onClickLabel: String, description: String,
    enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val color = if (enabled) MiuixTheme.colorScheme.onSurfaceVariantActions
        else MiuixTheme.colorScheme.onSurfaceVariantSummary
    Box(Modifier.height(44.dp).clickable(interactionSource = interaction, indication = null,
        enabled = enabled, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(MiuixIcons.Symbol.Sort1.toImageVector(), null, Modifier.size(14.dp), tint = color)
            Text(label, fontSize = 13.sp, color = color)
        }
    }
}
