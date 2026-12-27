package moe.melody.music.ui.screens

import java.time.LocalDate
import java.time.YearMonth

internal enum class ProfileReportType(val title: String) {
    MONTHLY("月度总结"), YEARLY("年度总结");

    fun other(): ProfileReportType = if (this == MONTHLY) YEARLY else MONTHLY
}

/** One period identity is shared by loading, report text, charts and image sharing. */
internal data class ProfileReportPeriod(val type: ProfileReportType, val month: YearMonth) {
    val yearly: Boolean get() = type == ProfileReportType.YEARLY
    val start: LocalDate get() = if (yearly) month.atDay(1).withDayOfYear(1) else month.atDay(1)
    fun end(today: LocalDate): LocalDate = minOf(today,
        if (yearly) LocalDate.of(month.year, 12, 31) else month.atEndOfMonth())
    val opening: String get() = if (yearly) "${month.year} 年" else "${month.year} 年 ${month.monthValue} 月"
    val subject: String get() = if (yearly) "${month.year}年年度听歌报告"
        else "${month.year}年${month.monthValue}月听歌报告"
    val shareTitle: String get() = if (yearly) "分享年度报告" else "分享月度报告"
    val fileKey: String get() = if (yearly) "year-${month.year}" else "month-$month"
    val durationPhrase: String get() = if (yearly) "这一年" else "这个月"
}
