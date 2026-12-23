package moe.melody.music.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

val SectionSpacing = 20.dp
val SectionTitleHorizontalPadding = 26.dp
val SectionCardHorizontalPadding = 16.dp
val SectionHeadingTopPadding = 4.dp
val SectionHeadingBottomPadding = 12.dp

@Composable
internal fun SectionArrowHeading(text: String, onClick: () -> Unit,
                                 startPadding: Dp = 26.dp, endPadding: Dp = 16.dp) {
    Row(Modifier.fillMaxWidth().padding(start = startPadding, end = endPadding),
        verticalAlignment = Alignment.CenterVertically) {
        SectionHeading(text, modifier = Modifier.weight(1f))
        IconButton(onClick = onClick, backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
            minWidth = 40.dp, minHeight = 40.dp) {
            Icon(MiuixIcons.Symbol.ChevronForward.toImageVector(), "查看$text",
                modifier = Modifier.size(20.dp), tint = MiuixTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
) {
    Text(
        text = text,
        color = MiuixTheme.colorScheme.onSurface,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(
            start = startPadding,
            end = endPadding,
            top = SectionHeadingTopPadding,
            bottom = SectionHeadingBottomPadding,
        ),
    )
}
