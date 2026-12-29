package com.divitrack.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.divitrack.app.R
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.HoldingAnalytics
import com.divitrack.app.ui.components.FinanceCard
import com.divitrack.app.ui.components.KpiTile
import com.divitrack.app.ui.components.MarketBadge
import com.divitrack.app.ui.components.StatusPill
import com.divitrack.app.ui.components.formatCurrency
import com.divitrack.app.ui.components.formatPercent
import com.divitrack.app.ui.components.formatShares
import com.divitrack.app.ui.theme.PositiveGreen
import com.divitrack.app.ui.viewmodel.DiviTrackUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioScreen(
    state: DiviTrackUiState,
    onAddHolding: () -> Unit,
    onEditHolding: (Holding) -> Unit,
    onDeleteHolding: (Long) -> Unit,
    onAddDividendForHolding: (Holding) -> Unit
) {
    val summary = state.summary
    val base = summary.baseCurrency

    var selectedHoldingStats by remember { mutableStateOf<HoldingAnalytics?>(null) }
    var holdingToDelete by remember { mutableStateOf<Holding?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.portfolio_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(onClick = onAddHolding) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.portfolio_add))
                }
            }
        }

        // Portfolio KPI Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiTile(
                    label = stringResource(R.string.portfolio_total_cost),
                    value = formatCurrency(summary.totalPortfolioCostBase, base),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.portfolio_avg_yoc),
                    value = formatPercent(summary.portfolioYieldOnCostPercent),
                    subtitle = formatCurrency(summary.portfolioTtmNetBase, base),
                    valueColor = PositiveGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (summary.holdingAnalytics.isEmpty()) {
            item {
                FinanceCard {
                    Text(
                        text = stringResource(R.string.portfolio_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(summary.holdingAnalytics, key = { it.holding.id }) { stats ->
                val h = stats.holding
                FinanceCard(
                    modifier = Modifier.clickable { selectedHoldingStats = stats }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = h.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MarketBadge(market = h.market)
                            }
                            Text(
                                text = "${h.ticker} · ${
                                    stringResource(
                                        R.string.portfolio_shares_cost,
                                        formatShares(h.shares),
                                        formatCurrency(h.avgCostPrice, h.currency)
                                    )
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = "${stringResource(R.string.portfolio_yoc_label)} ${formatPercent(stats.yieldOnCostPercent)}",
                            color = PositiveGreen
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.portfolio_cost_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatCurrency(h.totalCostNative, h.currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (h.currency != base) {
                                Text(
                                    text = "≈ ${formatCurrency(stats.totalCostBase, base)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.portfolio_ttm_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatCurrency(stats.ttmNetDividendNative, h.currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = PositiveGreen
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.portfolio_all_time_return),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatPercent(stats.totalReturnFromDividendsPercent),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    // Holding Detail Bottom Sheet
    selectedHoldingStats?.let { stats ->
        val h = stats.holding
        val history = state.dividends.filter { rec ->
            rec.holdingId == h.id || (rec.holdingId == null && rec.ticker.equals(h.ticker, true) && rec.market == h.market)
        }

        ModalBottomSheet(onDismissRequest = { selectedHoldingStats = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = h.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            MarketBadge(market = h.market)
                        }
                        Text(
                            text = "${h.ticker} · ${formatShares(h.shares)} @ ${formatCurrency(h.avgCostPrice, h.currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = {
                                selectedHoldingStats = null
                                onEditHolding(h)
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                        IconButton(
                            onClick = {
                                selectedHoldingStats = null
                                holdingToDelete = h
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        label = stringResource(R.string.portfolio_yoc_label),
                        value = formatPercent(stats.yieldOnCostPercent),
                        valueColor = PositiveGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.dashboard_all_time),
                        value = formatCurrency(stats.allTimeNetDividendNative, h.currency),
                        subtitle = formatPercent(stats.totalReturnFromDividendsPercent),
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        selectedHoldingStats = null
                        onAddDividendForHolding(h)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.portfolio_add_dividend_for))
                }

                Text(
                    text = stringResource(R.string.portfolio_history_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                if (history.isEmpty()) {
                    Text(
                        text = stringResource(R.string.portfolio_no_history),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        history.take(8).forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = rec.paymentDate,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (rec.notes.isNotBlank()) {
                                        Text(
                                            text = rec.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = formatCurrency(rec.netAmount, rec.currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PositiveGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    holdingToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { holdingToDelete = null },
            title = { Text(stringResource(R.string.portfolio_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.portfolio_delete_confirm_body,
                        target.name,
                        target.ticker
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHolding(target.id)
                        holdingToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { holdingToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
