package moe.melody.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import moe.melody.music.ui.components.GlassDialog
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileReportPeriodDialog(report: ProfileReportPeriod, today: LocalDate,
    firstYear: Int, backdrop: Backdrop, onSelect: (YearMonth) -> Unit, onDismiss: () -> Unit) {
    var year by remember(report) { mutableIntStateOf(report.month.year) }
    val scheme = MiuixTheme.colorScheme
    GlassDialog(show = true, onDismissRequest = onDismiss,
        title = if (report.yearly) "选择年份" else "选择月份",
        backdrop = backdrop.takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { year-- }, enabled = year > firstYear,
                    backgroundColor = Color.Transparent, minWidth = 44.dp, minHeight = 44.dp) {
                    Icon(MiuixIcons.Symbol.ChevronBackward.toImageVector(), "上一年", Modifier.size(20.dp))
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("${year}年", fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = { year++ }, enabled = year < today.year,
                    backgroundColor = Color.Transparent, minWidth = 44.dp, minHeight = 44.dp) {
                    Icon(MiuixIcons.Symbol.ChevronForward.toImageVector(), "下一年", Modifier.size(20.dp))
                }
            }
            if (!report.yearly) {
                repeat(3) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(4) { column ->
                            val month = YearMonth.of(year, row * 4 + column + 1)
                            val enabled = month <= YearMonth.from(today)
                            val chosen = month == report.month
                            Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (chosen) scheme.primaryContainer else Color.Transparent)
                                .semantics { selected = chosen }
                                .clickable(enabled = enabled, role = Role.Button) { onSelect(month) },
                                contentAlignment = Alignment.Center) {
                                Text("${month.monthValue}月", color = when {
                                    chosen -> scheme.onPrimaryContainer
                                    enabled -> scheme.onSurface
                                    else -> scheme.onSurface.copy(alpha = 0.38f)
                                }, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                }
                TextButton("关闭", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                    TextButton("查看报告", onClick = {
                        val month = if (year == today.year) minOf(report.month.monthValue, today.monthValue)
                            else report.month.monthValue
                        onSelect(YearMonth.of(year, month))
                    }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
