package com.divitrack.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.divitrack.app.R
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.MonthlyDividendPoint
import com.divitrack.app.domain.model.StockAllocationSlice
import com.divitrack.app.domain.model.YearlyDividendPoint
import com.divitrack.app.ui.theme.ChartPalette
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MonthlyDividendBarChart(
    points: List<MonthlyDividendPoint>,
    baseCurrency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    var selectedMonth by remember(points) {
        val peak = points.maxByOrNull { it.netAmountBase }
        mutableIntStateOf(if (peak != null && peak.netAmountBase > 0.0) peak.month else 0)
    }

    val maxVal = (points.maxOfOrNull { it.netAmountBase } ?: 0.0).coerceAtLeast(1.0)
    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val emptyTrack = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        val activePoint = points.firstOrNull { it.month == selectedMonth }
        if (activePoint != null && activePoint.netAmountBase > 0.0) {
            val monthName = Month.of(activePoint.month)
                .getDisplayName(TextStyle.SHORT, Locale.getDefault())
            Text(
                text = stringResource(
                    R.string.dashboard_month_selected,
                    monthName,
                    formatCurrency(activePoint.netAmountBase, baseCurrency),
                    activePoint.recordCount
                ),
                style = MaterialTheme.typography.labelLarge,
                color = primaryColor,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { point ->
                val ratio = (point.netAmountBase / maxVal).toFloat().coerceIn(0f, 1f)
                val isSelected = point.month == selectedMonth && point.netAmountBase > 0.0
                val barColor = when {
                    point.netAmountBase <= 0.0 -> emptyTrack
                    isSelected -> primaryColor
                    else -> mutedColor
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { selectedMonth = point.month },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(124.dp)
                        ) {
                            val barHeight = if (point.netAmountBase <= 0.0) {
                                4.dp.toPx()
                            } else {
                                (size.height * ratio).coerceAtLeast(8.dp.toPx())
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(0f, size.height - barHeight),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${point.month}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun YearlyComparisonBarChart(
    points: List<YearlyDividendPoint>,
    baseCurrency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxVal = (points.maxOfOrNull { it.netAmountBase } ?: 0.0).coerceAtLeast(1.0)
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        points.forEach { point ->
            val ratio = (point.netAmountBase / maxVal).toFloat().coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = point.year.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatCurrency(point.netAmountBase, baseCurrency),
                        style = MaterialTheme.typography.labelLarge,
                        color = primaryColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(trackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceAtLeast(if (point.netAmountBase > 0) 0.04f else 0f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(primaryColor)
                    )
                }
            }
        }
    }
}

@Composable
fun StockAllocationDonutChart(
    slices: List<StockAllocationSlice>,
    baseCurrency: CurrencyCode,
    totalAmountBase: Double,
    modifier: Modifier = Modifier
) {
    if (slices.isEmpty()) return
    val displaySlices = if (slices.size <= 6) slices else slices.take(5)
    val otherSlices = if (slices.size > 6) slices.drop(5) else emptyList()
    val otherTotal = otherSlices.sumOf { it.netAmountBase }
    val otherPct = otherSlices.sumOf { it.percentage }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.size(116.dp)) {
                val strokeWidth = 18.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(diameter, diameter)

                if (totalAmountBase <= 0.0) {
                    drawArc(
                        color = emptyRingColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    var startAngle = -90f
                    displaySlices.forEachIndexed { idx, slice ->
                        val sweep = ((slice.netAmountBase / totalAmountBase) * 360.0).toFloat()
                        drawArc(
                            color = ChartPalette[idx % ChartPalette.size],
                            startAngle = startAngle,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                    if (otherTotal > 0.0) {
                        val sweep = ((otherTotal / totalAmountBase) * 360.0).toFloat()
                        drawArc(
                            color = Color.Gray,
                            startAngle = startAngle,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${slices.size}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = baseCurrency.code,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displaySlices.forEachIndexed { idx, slice ->
                AllocationLegendRow(
                    color = ChartPalette[idx % ChartPalette.size],
                    label = slice.stockName.ifBlank { slice.ticker },
                    amount = formatCurrency(slice.netAmountBase, baseCurrency),
                    percent = String.format(Locale.US, "%.1f%%", slice.percentage)
                )
            }
            if (otherTotal > 0.0) {
                AllocationLegendRow(
                    color = Color.Gray,
                    label = "+${otherSlices.size} more",
                    amount = formatCurrency(otherTotal, baseCurrency),
                    percent = String.format(Locale.US, "%.1f%%", otherPct)
                )
            }
        }
    }
}

@Composable
private fun AllocationLegendRow(
    color: Color,
    label: String,
    amount: String,
    percent: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$amount ($percent)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
