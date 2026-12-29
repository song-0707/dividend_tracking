package com.divitrack.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.divitrack.app.R
import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Market
import com.divitrack.app.ui.components.FinanceCard
import com.divitrack.app.ui.components.MarketBadge
import com.divitrack.app.ui.components.StatusPill
import com.divitrack.app.ui.components.formatCurrency
import com.divitrack.app.ui.components.formatShares
import com.divitrack.app.ui.components.marketLabel
import com.divitrack.app.ui.theme.PositiveGreen
import com.divitrack.app.ui.theme.WarningAmber
import com.divitrack.app.ui.viewmodel.DiviTrackUiState

@Composable
fun DividendsScreen(
    state: DiviTrackUiState,
    onEditRecord: (DividendRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onMarkReceived: (DividendRecord) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMarket by remember { mutableStateOf<Market?>(null) }
    var selectedStatus by remember { mutableStateOf<DividendStatus?>(null) }
    var recordToDelete by remember { mutableStateOf<DividendRecord?>(null) }

    val base = state.settings.baseCurrency
    val rates = state.settings.exchangeRatesToMyr

    val filtered = remember(state.dividends, searchQuery, selectedMarket, selectedStatus) {
        state.dividends.filter { rec ->
            val matchesQuery = searchQuery.isBlank() ||
                rec.ticker.contains(searchQuery, ignoreCase = true) ||
                rec.stockName.contains(searchQuery, ignoreCase = true) ||
                rec.notes.contains(searchQuery, ignoreCase = true)
            val matchesMarket = selectedMarket == null || rec.market == selectedMarket
            val matchesStatus = selectedStatus == null || rec.status == selectedStatus
            matchesQuery && matchesMarket && matchesStatus
        }
    }

    val filteredTotalBase = remember(filtered, base, rates) {
        filtered.sumOf { DividendAnalyticsCalculator.convert(it.netAmount, it.currency, base, rates) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = stringResource(R.string.dividends_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filtered.size} · ${formatCurrency(filteredTotalBase, base)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.action_search)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Status + Market filters
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text(stringResource(R.string.action_all)) }
                )
                FilterChip(
                    selected = selectedStatus == DividendStatus.RECEIVED,
                    onClick = {
                        selectedStatus = if (selectedStatus == DividendStatus.RECEIVED) null else DividendStatus.RECEIVED
                    },
                    label = { Text(stringResource(R.string.dividends_status_received)) }
                )
                FilterChip(
                    selected = selectedStatus == DividendStatus.UPCOMING,
                    onClick = {
                        selectedStatus = if (selectedStatus == DividendStatus.UPCOMING) null else DividendStatus.UPCOMING
                    },
                    label = { Text(stringResource(R.string.dividends_status_upcoming)) }
                )
                Market.entries.forEach { m ->
                    FilterChip(
                        selected = selectedMarket == m,
                        onClick = { selectedMarket = if (selectedMarket == m) null else m },
                        label = { Text(marketLabel(m)) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.dividends_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { rec ->
                    val convertedNet = DividendAnalyticsCalculator.convert(rec.netAmount, rec.currency, base, rates)
                    FinanceCard(
                        modifier = Modifier.clickable { onEditRecord(rec) }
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
                                        text = rec.stockName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    MarketBadge(market = rec.market)
                                }
                                Text(
                                    text = rec.ticker,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatCurrency(rec.netAmount, rec.currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rec.status == DividendStatus.RECEIVED) PositiveGreen else WarningAmber
                                )
                                if (rec.currency != base) {
                                    Text(
                                        text = "≈ ${formatCurrency(convertedNet, base)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = stringResource(
                                    if (rec.status == DividendStatus.RECEIVED) {
                                        R.string.dividends_status_received
                                    } else {
                                        R.string.dividends_status_upcoming
                                    }
                                ),
                                color = if (rec.status == DividendStatus.RECEIVED) PositiveGreen else WarningAmber
                            )
                            if (rec.taxRatePercent > 0.0) {
                                StatusPill(
                                    text = stringResource(R.string.dividends_tax_short, rec.taxRatePercent),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (rec.entryMode == EntryMode.PER_SHARE && rec.shares != null && rec.dividendPerShare != null) {
                                Text(
                                    text = "${formatShares(rec.shares)} × ${rec.currency.symbol}${rec.dividendPerShare}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = buildString {
                                        if (!rec.exDividendDate.isNullOrBlank()) {
                                            append(stringResource(R.string.dividends_ex_date_prefix, rec.exDividendDate))
                                            append("  ·  ")
                                        }
                                        append(stringResource(R.string.dividends_pay_date_prefix, rec.paymentDate))
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (rec.notes.isNotBlank()) {
                                    Text(
                                        text = rec.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (rec.status == DividendStatus.UPCOMING) {
                                    IconButton(onClick = { onMarkReceived(rec) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.dividends_mark_received),
                                            tint = PositiveGreen
                                        )
                                    }
                                }
                                IconButton(onClick = { recordToDelete = rec }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    recordToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text(stringResource(R.string.dividends_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.dividends_delete_confirm_body,
                        target.stockName,
                        target.paymentDate
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(target.id)
                        recordToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
