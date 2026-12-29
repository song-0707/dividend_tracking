package com.divitrack.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.divitrack.app.R
import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.Market
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDividendDialog(
    initialRecord: DividendRecord? = null,
    prefillHolding: Holding? = null,
    holdings: List<Holding>,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (DividendRecord) -> Unit
) {
    val startHolding = prefillHolding ?: initialRecord?.holdingId?.let { id ->
        holdings.firstOrNull { it.id == id }
    }

    var selectedHoldingId by remember { mutableStateOf(startHolding?.id) }
    var holdingMenuExpanded by remember { mutableStateOf(false) }

    var ticker by remember { mutableStateOf(initialRecord?.ticker ?: startHolding?.ticker.orEmpty()) }
    var stockName by remember { mutableStateOf(initialRecord?.stockName ?: startHolding?.name.orEmpty()) }
    var market by remember { mutableStateOf(initialRecord?.market ?: startHolding?.market ?: Market.MY) }
    var currency by remember { mutableStateOf(initialRecord?.currency ?: startHolding?.currency ?: Market.MY.defaultCurrency) }
    var entryMode by remember { mutableStateOf(initialRecord?.entryMode ?: EntryMode.PER_SHARE) }

    var sharesText by remember {
        mutableStateOf(
            initialRecord?.shares?.let { formatCleanDecimal(it) }
                ?: startHolding?.shares?.let { formatCleanDecimal(it) }
                ?: ""
        )
    }
    var dpsText by remember {
        mutableStateOf(initialRecord?.dividendPerShare?.let { formatCleanDecimal(it) } ?: "")
    }
    var grossText by remember {
        mutableStateOf(initialRecord?.grossAmount?.let { formatCleanDecimal(it) } ?: "")
    }
    var taxRateText by remember {
        mutableStateOf(
            formatCleanDecimal(initialRecord?.taxRatePercent ?: market.defaultTaxRatePercent)
        )
    }

    var exDate by remember { mutableStateOf(initialRecord?.exDividendDate.orEmpty()) }
    var payDate by remember { mutableStateOf(initialRecord?.paymentDate ?: LocalDate.now().toString()) }
    var status by remember { mutableStateOf(initialRecord?.status ?: DividendStatus.RECEIVED) }
    var remindEnabled by remember { mutableStateOf(initialRecord?.remindEnabled ?: true) }
    var notes by remember { mutableStateOf(initialRecord?.notes.orEmpty()) }

    var showExDatePicker by remember { mutableStateOf(false) }
    var showPayDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedShares = sharesText.toDoubleOrNull() ?: 0.0
    val parsedDps = dpsText.toDoubleOrNull() ?: 0.0
    val computedGross = if (entryMode == EntryMode.PER_SHARE) {
        DividendAnalyticsCalculator.calculateGrossFromPerShare(parsedShares, parsedDps)
    } else {
        DividendAnalyticsCalculator.round2(grossText.toDoubleOrNull() ?: 0.0)
    }
    val parsedTaxRate = (taxRateText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val (computedTax, computedNet) = DividendAnalyticsCalculator.calculateTaxAndNet(computedGross, parsedTaxRate)
    val convertedNetBase = DividendAnalyticsCalculator.convert(
        amount = computedNet,
        from = currency,
        to = settings.baseCurrency,
        ratesToMyr = settings.exchangeRatesToMyr
    )

    val requiredErrorText = stringResource(R.string.form_error_required)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            if (initialRecord == null) R.string.dividends_add else R.string.dividends_edit
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (holdings.isNotEmpty()) {
                        val selectedHoldingLabel = holdings.firstOrNull { it.id == selectedHoldingId }
                            ?.let { "${it.ticker} · ${it.name}" }
                            ?: stringResource(R.string.form_manual_entry)

                        ExposedDropdownMenuBox(
                            expanded = holdingMenuExpanded,
                            onExpandedChange = { holdingMenuExpanded = !holdingMenuExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedHoldingLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.form_select_holding)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = holdingMenuExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = holdingMenuExpanded,
                                onDismissRequest = { holdingMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.form_manual_entry)) },
                                    onClick = {
                                        selectedHoldingId = null
                                        holdingMenuExpanded = false
                                    }
                                )
                                holdings.forEach { holding ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${holding.ticker} · ${holding.name} (${formatShares(holding.shares)})")
                                        },
                                        onClick = {
                                            selectedHoldingId = holding.id
                                            ticker = holding.ticker
                                            stockName = holding.name
                                            market = holding.market
                                            currency = holding.currency
                                            sharesText = formatCleanDecimal(holding.shares)
                                            taxRateText = formatCleanDecimal(holding.market.defaultTaxRatePercent)
                                            holdingMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ticker,
                            onValueChange = { ticker = it.uppercase() },
                            label = { Text(stringResource(R.string.form_ticker)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = stockName,
                            onValueChange = { stockName = it },
                            label = { Text(stringResource(R.string.form_stock_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    // Market chips
                    Text(
                        text = stringResource(R.string.form_market),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Market.entries.forEach { item ->
                            FilterChip(
                                selected = market == item,
                                onClick = {
                                    market = item
                                    currency = item.defaultCurrency
                                    taxRateText = formatCleanDecimal(item.defaultTaxRatePercent)
                                },
                                label = { Text(marketLabel(item)) }
                            )
                        }
                    }

                    // Currency chips
                    Text(
                        text = stringResource(R.string.form_currency),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyCode.entries.forEach { curr ->
                            FilterChip(
                                selected = currency == curr,
                                onClick = { currency = curr },
                                label = { Text("${curr.flag} ${curr.code}") }
                            )
                        }
                    }

                    // Entry Mode toggle: Per-Share vs Total
                    Text(
                        text = stringResource(R.string.form_entry_mode),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = entryMode == EntryMode.PER_SHARE,
                            onClick = { entryMode = EntryMode.PER_SHARE },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text(stringResource(R.string.form_mode_per_share), maxLines = 1) }
                        )
                        SegmentedButton(
                            selected = entryMode == EntryMode.TOTAL,
                            onClick = {
                                if (grossText.isBlank() && computedGross > 0.0) {
                                    grossText = formatCleanDecimal(computedGross)
                                }
                                entryMode = EntryMode.TOTAL
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text(stringResource(R.string.form_mode_total), maxLines = 1) }
                        )
                    }

                    if (entryMode == EntryMode.PER_SHARE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = sharesText,
                                onValueChange = { sharesText = filterDecimalInput(it) },
                                label = { Text(stringResource(R.string.form_shares)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dpsText,
                                onValueChange = { dpsText = filterDecimalInput(it) },
                                label = { Text("${stringResource(R.string.form_dps)} (${currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = grossText,
                            onValueChange = { grossText = filterDecimalInput(it) },
                            label = { Text("${stringResource(R.string.form_gross_amount)} (${currency.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Withholding tax rate + quick market presets
                    OutlinedTextField(
                        value = taxRateText,
                        onValueChange = { taxRateText = filterDecimalInput(it) },
                        label = { Text(stringResource(R.string.form_tax_rate)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        market.taxPresets.forEach { preset ->
                            FilterChip(
                                selected = kotlin.math.abs(parsedTaxRate - preset) < 0.01,
                                onClick = { taxRateText = formatCleanDecimal(preset) },
                                label = { Text("${formatCleanDecimal(preset)}%") }
                            )
                        }
                    }

                    // Live calculation summary card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_gross_label),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = formatCurrency(computedGross, currency),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.form_tax_amount),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "-${formatCurrency(computedTax, currency)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.form_net_preview),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatCurrency(computedNet, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (currency != settings.baseCurrency) {
                                Text(
                                    text = "≈ ${formatCurrency(convertedNetBase, settings.baseCurrency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }

                    // Dates
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = exDate,
                            onValueChange = { exDate = it },
                            label = { Text(stringResource(R.string.form_ex_date)) },
                            placeholder = { Text("YYYY-MM-DD") },
                            readOnly = true,
                            trailingIcon = {
                                IconButton(onClick = { showExDatePicker = true }) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showExDatePicker = true }
                        )
                        OutlinedTextField(
                            value = payDate,
                            onValueChange = { payDate = it },
                            label = { Text(stringResource(R.string.form_pay_date)) },
                            readOnly = true,
                            trailingIcon = {
                                IconButton(onClick = { showPayDatePicker = true }) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showPayDatePicker = true }
                        )
                    }

                    // Status
                    Text(
                        text = stringResource(R.string.form_status),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = status == DividendStatus.RECEIVED,
                            onClick = { status = DividendStatus.RECEIVED },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text(stringResource(R.string.dividends_status_received)) }
                        )
                        SegmentedButton(
                            selected = status == DividendStatus.UPCOMING,
                            onClick = { status = DividendStatus.UPCOMING },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text(stringResource(R.string.dividends_status_upcoming)) }
                        )
                    }

                    if (status == DividendStatus.UPCOMING) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.form_remind),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = remindEnabled,
                                onCheckedChange = { remindEnabled = it }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(stringResource(R.string.form_notes)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.padding(4.dp))
                    Button(
                        onClick = {
                            if (ticker.isBlank() || stockName.isBlank() || payDate.isBlank() || computedGross <= 0.0) {
                                validationError = requiredErrorText
                                return@Button
                            }
                            onSave(
                                DividendRecord(
                                    id = initialRecord?.id ?: 0L,
                                    holdingId = selectedHoldingId,
                                    ticker = ticker.trim().uppercase(),
                                    stockName = stockName.trim(),
                                    market = market,
                                    currency = currency,
                                    entryMode = entryMode,
                                    shares = if (entryMode == EntryMode.PER_SHARE) parsedShares else null,
                                    dividendPerShare = if (entryMode == EntryMode.PER_SHARE) parsedDps else null,
                                    grossAmount = computedGross,
                                    taxRatePercent = parsedTaxRate,
                                    taxAmount = computedTax,
                                    netAmount = computedNet,
                                    exDividendDate = exDate.takeIf { it.isNotBlank() },
                                    paymentDate = payDate.trim(),
                                    status = status,
                                    remindEnabled = status == DividendStatus.UPCOMING && remindEnabled,
                                    notes = notes.trim(),
                                    createdAt = initialRecord?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }

    if (showExDatePicker) {
        IsoDatePickerDialog(
            initialIsoDate = exDate.ifBlank { LocalDate.now().toString() },
            onDismiss = { showExDatePicker = false },
            onDateSelected = { exDate = it }
        )
    }

    if (showPayDatePicker) {
        IsoDatePickerDialog(
            initialIsoDate = payDate,
            onDismiss = { showPayDatePicker = false },
            onDateSelected = { picked ->
                payDate = picked
                val parsed = DividendAnalyticsCalculator.parseLocalDateOrNull(picked)
                if (parsed != null && parsed.isAfter(LocalDate.now())) {
                    status = DividendStatus.UPCOMING
                }
            }
        )
    }
}

@Composable
fun AddEditHoldingDialog(
    initialHolding: Holding? = null,
    onDismiss: () -> Unit,
    onSave: (Holding) -> Unit
) {
    var ticker by remember { mutableStateOf(initialHolding?.ticker.orEmpty()) }
    var name by remember { mutableStateOf(initialHolding?.name.orEmpty()) }
    var market by remember { mutableStateOf(initialHolding?.market ?: Market.MY) }
    var currency by remember { mutableStateOf(initialHolding?.currency ?: Market.MY.defaultCurrency) }
    var sharesText by remember { mutableStateOf(initialHolding?.shares?.let { formatCleanDecimal(it) } ?: "") }
    var avgCostText by remember { mutableStateOf(initialHolding?.avgCostPrice?.let { formatCleanDecimal(it) } ?: "") }
    var notes by remember { mutableStateOf(initialHolding?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val shares = sharesText.toDoubleOrNull() ?: 0.0
    val avgCost = avgCostText.toDoubleOrNull() ?: 0.0
    val totalCost = shares * avgCost
    val requiredError = stringResource(R.string.form_error_required)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            if (initialHolding == null) R.string.portfolio_add else R.string.portfolio_edit
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ticker,
                            onValueChange = { ticker = it.uppercase() },
                            label = { Text(stringResource(R.string.form_ticker)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.form_stock_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    Text(
                        text = stringResource(R.string.form_market),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Market.entries.forEach { item ->
                            FilterChip(
                                selected = market == item,
                                onClick = {
                                    market = item
                                    currency = item.defaultCurrency
                                },
                                label = { Text(marketLabel(item)) }
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.form_currency),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyCode.entries.forEach { curr ->
                            FilterChip(
                                selected = currency == curr,
                                onClick = { currency = curr },
                                label = { Text("${curr.flag} ${curr.code}") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = sharesText,
                            onValueChange = { sharesText = filterDecimalInput(it) },
                            label = { Text(stringResource(R.string.form_shares)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = avgCostText,
                            onValueChange = { avgCostText = filterDecimalInput(it) },
                            label = { Text("${stringResource(R.string.portfolio_avg_cost_input)} (${currency.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.portfolio_total_cost),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = formatCurrency(totalCost, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(stringResource(R.string.form_notes)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.padding(4.dp))
                    Button(
                        onClick = {
                            if (ticker.isBlank() || name.isBlank() || shares <= 0.0 || avgCost <= 0.0) {
                                errorMsg = requiredError
                                return@Button
                            }
                            onSave(
                                Holding(
                                    id = initialHolding?.id ?: 0L,
                                    ticker = ticker.trim().uppercase(),
                                    name = name.trim(),
                                    market = market,
                                    currency = currency,
                                    shares = shares,
                                    avgCostPrice = avgCost,
                                    notes = notes.trim(),
                                    createdAt = initialHolding?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

private fun filterDecimalInput(input: String): String {
    var dotSeen = false
    return buildString {
        for (c in input) {
            if (c.isDigit()) {
                append(c)
            } else if (c == '.' && !dotSeen) {
                dotSeen = true
                append(c)
            }
        }
    }
}

private fun formatCleanDecimal(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        value.toBigDecimal().stripTrailingZeros().toPlainString()
    }
}
