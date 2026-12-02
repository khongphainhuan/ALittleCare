package com.nhuanmai.alittlecare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhuanmai.alittlecare.R
import com.nhuanmai.alittlecare.ui.components.SkeletonBox
import com.nhuanmai.alittlecare.ui.theme.ALittleCareTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private const val DAYS_PER_WEEK = 7

// Độ mờ của số ngày chưa tới
private const val FUTURE_DAY_ALPHA = 0.4f

// Nền đỏ nhạt cho ngày bỏ lỡ (màu đỏ cảnh báo pha loãng)
private const val MISSED_BACKGROUND_ALPHA = 0.12f

// Tên thứ, bắt đầu từ thứ Hai như lịch Việt Nam
private val WEEKDAY_LABEL_RES = listOf(
    R.string.weekday_mon, R.string.weekday_tue, R.string.weekday_wed, R.string.weekday_thu,
    R.string.weekday_fri, R.string.weekday_sat, R.string.weekday_sun,
)

// Thống kê một tháng: đã xác nhận bao nhiêu ngày trên tổng số ngày cần xác nhận
private data class MonthStats(val checkedDays: Int, val totalDays: Int) {
    val missedDays: Int get() = totalDays - checkedDays
}

// Nối giao diện (HistoryScreen) với logic (HistoryViewModel)
@Composable
fun HistoryRoute(viewModel: HistoryViewModel = viewModel()) {
    HistoryScreen(
        state = viewModel.uiState,
        onPreviousClick = viewModel::previousMonth,
        onNextClick = viewModel::nextMonth,
        onRetryClick = viewModel::loadHistory,
    )
}

// Màn 12 · Lịch sử check-in (Figma node 2:162)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val checkedInDates = state.checkedInDates

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()) // màn nhỏ vẫn cuộn xem hết được
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )

        when {
            // Đang tải: khung lịch và thẻ tổng kết dạng skeleton
            state.isLoading -> {
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(340.dp), shape = RoundedCornerShape(16.dp))
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(84.dp), shape = RoundedCornerShape(16.dp))
            }

            // Lỗi: báo lỗi và cho thử lại
            checkedInDates == null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                state.errorMessageRes?.let { messageRes ->
                    Text(
                        text = stringResource(messageRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                TextButton(onClick = onRetryClick) {
                    Text(text = stringResource(R.string.home_retry))
                }
            }

            // Có dữ liệu: lịch tháng + chú thích + thẻ tổng kết
            else -> {
                MonthCalendar(
                    month = state.month,
                    checkedInDates = checkedInDates,
                    firstDate = state.firstDate,
                    today = today,
                    canGoPrevious = state.canGoPrevious,
                    canGoNext = state.canGoNext,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                )
                Legend()
                SummaryCard(stats = monthStats(state.month, checkedInDates, state.firstDate, today))
            }
        }
    }
}

// Khung lịch một tháng: tiêu đề có 2 mũi tên, hàng tên thứ, các tuần
@Composable
private fun MonthCalendar(
    month: YearMonth,
    checkedInDates: Set<LocalDate>,
    firstDate: LocalDate?,
    today: LocalDate,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    // Số ô trống trước ngày 1 (thứ Hai = 0 ô, Chủ nhật = 6 ô)
    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
    val weekCount = (leadingBlanks + month.lengthOfMonth() + DAYS_PER_WEEK - 1) / DAYS_PER_WEEK

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Tiêu đề tháng
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousClick, enabled = canGoPrevious) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.history_previous_month),
                )
            }
            Text(
                text = stringResource(R.string.history_month_title, month.monthValue, month.year),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNextClick, enabled = canGoNext) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.history_next_month),
                )
            }
        }

        // Hàng tên thứ
        Row {
            WEEKDAY_LABEL_RES.forEach { labelRes ->
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Các tuần: lịch tối đa 42 ô cố định nên dùng Row/Column, không cần LazyColumn
        repeat(weekCount) { week ->
            Row {
                repeat(DAYS_PER_WEEK) { dayOfWeek ->
                    val dayNumber = week * DAYS_PER_WEEK + dayOfWeek - leadingBlanks + 1
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (dayNumber in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNumber)
                            val isCheckedIn = date in checkedInDates
                            DayCell(
                                day = dayNumber,
                                isCheckedIn = isCheckedIn,
                                isMissed = !isCheckedIn && isMissedDay(date, firstDate, today),
                                isToday = date == today,
                                isFuture = date.isAfter(today),
                            )
                        }
                    }
                }
            }
        }
    }
}

// Ngày bỏ lỡ: đã bắt đầu dùng app (từ ngày tạo tài khoản) và đã qua hẳn (trước hôm nay).
// Hôm nay chưa tính là bỏ lỡ vì vẫn còn hạn đến 0h. Ngày trước khi dùng app cũng không tính.
private fun isMissedDay(date: LocalDate, firstDate: LocalDate?, today: LocalDate): Boolean =
    firstDate != null && !date.isBefore(firstDate) && date.isBefore(today)

// Một ô ngày: đã xác nhận = nền xanh nhạt chữ đậm; bỏ lỡ = nền đỏ nhạt chữ đỏ;
// hôm nay = vòng viền; ngày chưa tới = chữ mờ
@Composable
private fun DayCell(day: Int, isCheckedIn: Boolean, isMissed: Boolean, isToday: Boolean, isFuture: Boolean) {
    val textColor = when {
        isMissed -> MaterialTheme.colorScheme.error
        isCheckedIn || isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = FUTURE_DAY_ALPHA)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .padding(3.dp)
            .fillMaxSize()
            .clip(CircleShape)
            .background(
                when {
                    isCheckedIn -> MaterialTheme.colorScheme.primaryContainer
                    isMissed -> MaterialTheme.colorScheme.error.copy(alpha = MISSED_BACKGROUND_ALPHA)
                    else -> MaterialTheme.colorScheme.surface
                },
            )
            .border(
                width = if (isToday) 1.5.dp else 0.dp,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isCheckedIn || isMissed || isToday) FontWeight.Bold else FontWeight.Normal,
            ),
            color = textColor,
        )
    }
}

// Chú thích dưới lịch
@Composable
private fun Legend() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer))
        Text(
            text = stringResource(R.string.history_legend_checked),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error.copy(alpha = MISSED_BACKGROUND_ALPHA))
                .border(width = 1.dp, color = MaterialTheme.colorScheme.error, shape = CircleShape),
        )
        Text(
            text = stringResource(R.string.history_legend_missed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .size(10.dp)
                .border(width = 1.5.dp, color = MaterialTheme.colorScheme.primary, shape = CircleShape),
        )
        Text(
            text = stringResource(R.string.history_legend_today),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Thẻ tổng kết tháng: "9/9 ngày · Bạn chưa bỏ lỡ ngày nào"
@Composable
private fun SummaryCard(stats: MonthStats) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_heart),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = stringResource(R.string.history_summary_days, stats.checkedDays, stats.totalDays),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = when {
                    stats.totalDays == 0 -> stringResource(R.string.history_summary_no_data)
                    stats.missedDays == 0 -> stringResource(R.string.history_summary_perfect)
                    else -> stringResource(R.string.history_summary_missed, stats.missedDays)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Tính thống kê của một tháng.
// Chỉ đếm từ ngày bắt đầu dùng app (trước đó chưa có tài khoản) đến hôm qua;
// hôm nay chỉ tính khi đã xác nhận, vì hôm nay vẫn còn hạn đến 0h.
private fun monthStats(
    month: YearMonth,
    checkedInDates: Set<LocalDate>,
    firstDate: LocalDate?,
    today: LocalDate,
): MonthStats {
    if (firstDate == null) return MonthStats(checkedDays = 0, totalDays = 0)

    val start = maxOf(month.atDay(1), firstDate)
    val lastCountedDay = if (today in checkedInDates) today else today.minusDays(1)
    val end = minOf(month.atEndOfMonth(), lastCountedDay)
    if (end.isBefore(start)) return MonthStats(checkedDays = 0, totalDays = 0)

    val totalDays = ChronoUnit.DAYS.between(start, end).toInt() + 1
    val checkedDays = checkedInDates.count { !it.isBefore(start) && !it.isAfter(end) }
    return MonthStats(checkedDays = checkedDays, totalDays = totalDays)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HistoryScreenPreview() {
    val today = LocalDate.now()
    ALittleCareTheme {
        HistoryScreen(
            state = HistoryUiState(
                isLoading = false,
                // 8 ngày gần nhất, bỏ trống 2 ngày để xem màu bỏ lỡ
                checkedInDates = (1L..8L).filter { it != 3L && it != 5L }.map { today.minusDays(it) }.toSet(),
            ),
            onPreviousClick = {},
            onNextClick = {},
            onRetryClick = {},
        )
    }
}
