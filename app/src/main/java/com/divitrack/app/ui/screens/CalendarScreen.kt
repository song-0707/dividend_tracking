package com.divitrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.divitrack.app.R
import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.ui.components.FinanceCard
import com.divitrack.app.ui.components.MarketBadge
import com.divitrack.app.ui.components.StatusPill
import com.divitrack.app.ui.components.formatCurrency
import com.divitrack.app.ui.theme.PositiveGreen
import com.divitrack.app.ui.theme.WarningAmber
import com.divitrack.app.ui.viewmodel.DiviTrackUiState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class CalendarEventKind {
    PAYMENT,
    EX_DATE
}

private data class CalendarDividendEvent(
    val date: LocalDate,
    val kind: CalendarEventKind,
    val record: DividendRecord
)

@Composable
fun CalendarScreen(
    state: DiviTrackUiState,
    onEditRecord: (DividendRecord) -> Unit
) {
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(today) }

    val base = state.settings.baseCurrency
    val rates = state.settings.exchangeRatesToMyr

    val monthEvents = remember(state.dividends, currentMonth) {
        buildList {
            state.dividends.forEach { rec ->
                DividendAnalyticsCalculator.parseLocalDateOrNull(rec.paymentDate)?.let { pay ->
                    if (YearMonth.from(pay) == currentMonth) {
                        add(CalendarDividendEvent(pay, CalendarEventKind.PAYMENT, rec))
                    }
                }
                DividendAnalyticsCalculator.parseLocalDateOrNull(rec.exDividendDate)?.let { ex ->
                    if (YearMonth.from(ex) == currentMonth) {
                        add(CalendarDividendEvent(ex, CalendarEventKind.EX_DATE, rec))
                    }
                }
            }
        }.sortedBy { it.date }
    }

    val eventsByDay = remember(monthEvents) { monthEvents.groupBy { it.date } }
    val monthPayoutTotalBase = remember(monthEvents, base, rates) {
        monthEvents
            .filter { it.kind == CalendarEventKind.PAYMENT }
            .sumOf { DividendAnalyticsCalculator.convert(it.record.netAmount, it.record.currency, base, rates) }
    }

    val monthTitleFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM") }
    val selectedDayEvents = selectedDate?.let { eventsByDay[it].orEmpty() }.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Calendar Card
        item {
            FinanceCard {
                // Month navigation header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            currentMonth = currentMonth.minusMonths(1)
                            selectedDate = null
                        }
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentMonth.format(monthTitleFormatter),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(
                                R.string.calendar_month_summary,
                                formatCurrency(monthPayoutTotalBase, base),
                                monthEvents.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            currentMonth = currentMonth.plusMonths(1)
                            selectedDate = null
                        }
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = PositiveGreen, label = stringResource(R.string.calendar_legend_pay))
                    Spacer(modifier = Modifier.width(18.dp))
                    LegendDot(color = WarningAmber, label = stringResource(R.string.calendar_legend_ex))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Weekday headers (Sun..Sat)
                val weekdays = listOf(
                    DayOfWeek.SUNDAY,
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                    DayOfWeek.SATURDAY
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { dow ->
                        Text(
                            text = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Days Grid
                val firstDay = currentMonth.atDay(1)
                val leadingBlanks = firstDay.dayOfWeek.value % 7
                val daysInMonth = currentMonth.lengthOfMonth()
                val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (rowStart in 0 until totalCells step 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (offset in 0 until 7) {
                                val cellIndex = rowStart + offset
                                val dayNumber = cellIndex - leadingBlanks + 1
                                if (dayNumber in 1..daysInMonth) {
                                    val date = currentMonth.atDay(dayNumber)
                                    val dayEvents = eventsByDay[date].orEmpty()
                                    val hasPay = dayEvents.any { it.kind == CalendarEventKind.PAYMENT }
                                    val hasEx = dayEvents.any { it.kind == CalendarEventKind.EX_DATE }
                                    val isSelected = selectedDate == date
                                    val isToday = date == today

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { selectedDate = date },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = dayNumber.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (hasPay || hasEx) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    if (hasPay) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary else PositiveGreen
                                                                )
                                                        )
                                                    }
                                                    if (hasEx) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else WarningAmber
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Events
        selectedDate?.let { picked ->
            item {
                Text(
                    text = stringResource(R.string.calendar_selected_day_events, picked.toString()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (selectedDayEvents.isEmpty()) {
                item {
                    FinanceCard {
                        Text(
                            text = stringResource(R.string.calendar_no_events_day),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(selectedDayEvents, key = { "day_${it.kind}_${it.record.id}" }) { event ->
                    CalendarEventRow(
                        event = event,
                        onClick = { onEditRecord(event.record) }
                    )
                }
            }
        }

        // All Month Events
        item {
            Text(
                text = stringResource(
                    R.string.calendar_all_month_events,
                    currentMonth.format(monthTitleFormatter)
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (monthEvents.isEmpty()) {
            item {
                FinanceCard {
                    Text(
                        text = stringResource(R.string.calendar_no_events_month),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(monthEvents, key = { "month_${it.kind}_${it.record.id}_${it.date}" }) { event ->
                CalendarEventRow(
                    event = event,
                    onClick = { onEditRecord(event.record) }
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarEventRow(
    event: CalendarDividendEvent,
    onClick: () -> Unit
) {
    val rec = event.record
    val isPay = event.kind == CalendarEventKind.PAYMENT
    FinanceCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = stringResource(if (isPay) R.string.calendar_event_pay else R.string.calendar_event_ex),
                        color = if (isPay) PositiveGreen else WarningAmber
                    )
                    Text(
                        text = rec.stockName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    MarketBadge(market = rec.market)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${rec.ticker} · ${event.date}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatCurrency(rec.netAmount, rec.currency),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isPay) PositiveGreen else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
