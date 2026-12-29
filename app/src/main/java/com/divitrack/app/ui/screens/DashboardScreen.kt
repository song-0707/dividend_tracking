package com.divitrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.divitrack.app.R
import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.ui.components.EmptyPortfolioBanner
import com.divitrack.app.ui.components.FinanceCard
import com.divitrack.app.ui.components.KpiTile
import com.divitrack.app.ui.components.MarketBadge
import com.divitrack.app.ui.components.MonthlyDividendBarChart
import com.divitrack.app.ui.components.StatusPill
import com.divitrack.app.ui.components.StockAllocationDonutChart
import com.divitrack.app.ui.components.YearlyComparisonBarChart
import com.divitrack.app.ui.components.formatCurrency
import com.divitrack.app.ui.components.formatPercent
import com.divitrack.app.ui.theme.PositiveGreen
import com.divitrack.app.ui.theme.WarningAmber
import com.divitrack.app.ui.viewmodel.DiviTrackUiState

@Composable
fun DashboardScreen(
    state: DiviTrackUiState,
    onSelectYear: (Int) -> Unit,
    onUpdateAnnualGoal: (Double) -> Unit,
    onOpenSettings: () -> Unit,
    onAddDividend: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val summary = state.summary
    val base = summary.baseCurrency
    var showEditGoalDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.dashboard_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${base.flag} ${base.code}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.nav_settings)
                    )
                }
            }
        }

        // Year filter chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                summary.availableYears.forEach { year ->
                    FilterChip(
                        selected = year == state.selectedYear,
                        onClick = { onSelectYear(year) },
                        label = { Text(year.toString()) }
                    )
                }
            }
        }

        if (state.dividends.isEmpty() && state.holdings.isEmpty()) {
            item {
                EmptyPortfolioBanner(
                    title = stringResource(R.string.dashboard_empty_title),
                    subtitle = stringResource(R.string.dashboard_empty_subtitle),
                    primaryLabel = stringResource(R.string.dividends_add),
                    onPrimaryClick = onAddDividend,
                    secondaryLabel = stringResource(R.string.action_load_sample),
                    onSecondaryClick = onLoadSampleData
                )
            }
        }

        // Hero Net Dividend Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_net_received, summary.selectedYear),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Text(
                        text = formatCurrency(summary.yearReceivedNetBase, base),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.dashboard_gross_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                            )
                            Text(
                                text = formatCurrency(summary.yearReceivedGrossBase, base),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.dashboard_tax_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "-${formatCurrency(summary.yearReceivedTaxBase, base)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.dashboard_upcoming_year, summary.selectedYear),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                            )
                            Text(
                                text = formatCurrency(summary.yearUpcomingNetBase, base),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        label = stringResource(R.string.dashboard_monthly_avg),
                        value = formatCurrency(summary.monthlyAverageBase, base),
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.dashboard_portfolio_yoc),
                        value = formatPercent(summary.portfolioYieldOnCostPercent),
                        valueColor = PositiveGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        label = stringResource(R.string.dashboard_all_time),
                        value = formatCurrency(summary.allTimeReceivedNetBase, base),
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.portfolio_total_cost),
                        value = formatCurrency(summary.totalPortfolioCostBase, base),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Annual Dividend Goal Card
        item {
            FinanceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_annual_goal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${formatCurrency(summary.yearReceivedNetBase, base)} / ${formatCurrency(summary.annualGoalBase, base)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = stringResource(
                                R.string.dashboard_goal_achieved,
                                summary.goalProgressRatio * 100f
                            ),
                            color = PositiveGreen
                        )
                        IconButton(onClick = { showEditGoalDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.dashboard_edit_goal)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { summary.goalProgressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }

        // Monthly Bar Chart
        item {
            FinanceCard {
                Text(
                    text = stringResource(R.string.dashboard_monthly_chart_title, summary.selectedYear),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))
                MonthlyDividendBarChart(
                    points = summary.monthlySeries,
                    baseCurrency = base
                )
            }
        }

        // Stock Allocation Donut Chart
        if (summary.stockAllocation.isNotEmpty()) {
            item {
                FinanceCard {
                    Text(
                        text = stringResource(R.string.dashboard_allocation_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StockAllocationDonutChart(
                        slices = summary.stockAllocation,
                        baseCurrency = base,
                        totalAmountBase = summary.yearReceivedNetBase
                    )
                }
            }
        }

        // Year-over-Year Growth
        if (summary.yearlySeries.size >= 2 || summary.yearlySeries.any { it.netAmountBase > 0.0 }) {
            item {
                FinanceCard {
                    Text(
                        text = stringResource(R.string.dashboard_yoy_chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    YearlyComparisonBarChart(
                        points = summary.yearlySeries,
                        baseCurrency = base
                    )
                }
            }
        }

        // Upcoming Payouts Preview
        if (summary.upcomingRecords.isNotEmpty()) {
            item {
                FinanceCard {
                    Text(
                        text = stringResource(R.string.dashboard_upcoming_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    summary.upcomingRecords.take(4).forEachIndexed { idx, rec ->
                        val converted = DividendAnalyticsCalculator.convert(
                            rec.netAmount,
                            rec.currency,
                            base,
                            state.settings.exchangeRatesToMyr
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = rec.stockName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    MarketBadge(market = rec.market)
                                }
                                Text(
                                    text = stringResource(R.string.dividends_pay_date_prefix, rec.paymentDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatCurrency(rec.netAmount, rec.currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                                if (rec.currency != base) {
                                    Text(
                                        text = "≈ ${formatCurrency(converted, base)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (idx < summary.upcomingRecords.take(4).lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }

    if (showEditGoalDialog) {
        var goalInput by remember { mutableStateOf(summary.annualGoalBase.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { showEditGoalDialog = false },
            title = { Text(stringResource(R.string.dashboard_edit_goal)) },
            text = {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("${stringResource(R.string.dashboard_annual_goal)} (${base.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        goalInput.toDoubleOrNull()?.let(onUpdateAnnualGoal)
                        showEditGoalDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
