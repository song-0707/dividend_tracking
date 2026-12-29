package com.divitrack.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.divitrack.app.R
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.ThemeMode
import com.divitrack.app.ui.components.FinanceCard
import com.divitrack.app.ui.components.formatTimestamp
import com.divitrack.app.ui.viewmodel.DiviTrackUiState
import java.util.Locale

@Composable
fun SettingsScreen(
    state: DiviTrackUiState,
    onBack: () -> Unit,
    onSetBaseCurrency: (CurrencyCode) -> Unit,
    onSetAnnualGoal: (Double) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onRefreshRates: () -> Unit,
    onSetManualRate: (CurrencyCode, Double) -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetReminderDaysBefore: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onDriveBackup: () -> Unit,
    onDriveRestore: () -> Unit,
    onSetAutoDriveBackup: (Boolean) -> Unit,
    onDisconnectDrive: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit
) {
    val settings = state.settings
    var editingRateCurrency by remember { mutableStateOf<CurrencyCode?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetRemindersEnabled(true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null
                    )
                }
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // General & Display
        item {
            FinanceCard {
                SectionTitle(stringResource(R.string.settings_section_general))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.settings_base_currency),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyCode.entries.forEach { curr ->
                        FilterChip(
                            selected = settings.baseCurrency == curr,
                            onClick = { onSetBaseCurrency(curr) },
                            label = { Text("${curr.flag} ${curr.code}") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showGoalDialog = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_annual_goal),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${settings.baseCurrency.symbol} ${String.format(Locale.US, "%,.2f", settings.annualGoalBase)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = settings.languageTag.startsWith("zh"),
                        onClick = { onSetLanguage("zh-CN") },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        label = { Text(stringResource(R.string.settings_lang_zh)) }
                    )
                    SegmentedButton(
                        selected = settings.languageTag.startsWith("en"),
                        onClick = { onSetLanguage("en") },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        label = { Text(stringResource(R.string.settings_lang_en)) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                            label = {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.settings_theme_system
                                            ThemeMode.LIGHT -> R.string.settings_theme_light
                                            ThemeMode.DARK -> R.string.settings_theme_dark
                                        }
                                    ),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }

        // Exchange Rates
        item {
            FinanceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionTitle(stringResource(R.string.settings_section_fx))
                    TextButton(
                        onClick = onRefreshRates,
                        enabled = !state.isRefreshingRates
                    ) {
                        if (state.isRefreshingRates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_fx_refreshing))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.settings_fx_refresh))
                        }
                    }
                }

                Text(
                    text = if (settings.ratesLastUpdatedMillis > 0L) {
                        stringResource(
                            R.string.settings_fx_last_updated,
                            formatTimestamp(settings.ratesLastUpdatedMillis)
                        )
                    } else {
                        stringResource(R.string.settings_fx_default_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                CurrencyCode.entries
                    .filter { it != CurrencyCode.MYR }
                    .forEachIndexed { idx, curr ->
                        val rate = settings.exchangeRatesToMyr[curr] ?: curr.defaultRateToMyr
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingRateCurrency = curr }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${curr.flag}  1 ${curr.code}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "= ${String.format(Locale.US, "%.4f", rate)} MYR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (idx < CurrencyCode.entries.size - 2) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
            }
        }

        // Payout Reminders
        item {
            FinanceCard {
                SectionTitle(stringResource(R.string.settings_section_reminders))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminders_enable),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = settings.remindersEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onSetRemindersEnabled(enable)
                        }
                    )
                }

                if (settings.remindersEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_reminders_days),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 1, 3, 7).forEach { days ->
                            FilterChip(
                                selected = settings.reminderDaysBefore == days,
                                onClick = { onSetReminderDaysBefore(days) },
                                label = {
                                    Text(
                                        if (days == 0) {
                                            stringResource(R.string.settings_reminders_same_day)
                                        } else {
                                            stringResource(R.string.settings_reminders_days_value, days)
                                        }
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onSendTestNotification()
                        }
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_reminders_test))
                    }
                }
            }
        }

        // Google Drive appDataFolder Sync
        item {
            FinanceCard {
                SectionTitle(stringResource(R.string.settings_section_drive))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_drive_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (!settings.driveAccountEmail.isNullOrBlank()) {
                        stringResource(R.string.settings_drive_connected, settings.driveAccountEmail)
                    } else {
                        stringResource(R.string.settings_drive_not_connected)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!settings.driveAccountEmail.isNullOrBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (settings.lastDriveBackupMillis > 0L) {
                    Text(
                        text = stringResource(
                            R.string.settings_drive_last_backup,
                            formatTimestamp(settings.lastDriveBackupMillis)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDriveBackup,
                        enabled = !state.isDriveSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (state.isDriveSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_drive_backup_now), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onDriveRestore,
                        enabled = !state.isDriveSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_drive_restore_now), maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_drive_auto_backup),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.autoDriveBackupEnabled,
                        onCheckedChange = onSetAutoDriveBackup
                    )
                }

                if (!settings.driveAccountEmail.isNullOrBlank()) {
                    TextButton(onClick = onDisconnectDrive) {
                        Text(stringResource(R.string.settings_drive_disconnect))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_drive_setup_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Local Backup JSON / CSV
        item {
            FinanceCard {
                SectionTitle(stringResource(R.string.settings_section_local_backup))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Upload, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("JSON ↑", maxLines = 1)
                    }
                    OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("JSON ↓", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Upload, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV ↑", maxLines = 1)
                    }
                    OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV ↓", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${stringResource(R.string.settings_export_json)} · ${stringResource(R.string.settings_export_csv)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Sample Data & Reset
        item {
            FinanceCard {
                SectionTitle(stringResource(R.string.settings_section_data))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onLoadSampleData,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_load_sample), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.settings_clear_data),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // Edit manual FX rate dialog
    editingRateCurrency?.let { curr ->
        val currentRate = settings.exchangeRatesToMyr[curr] ?: curr.defaultRateToMyr
        var input by remember(curr) { mutableStateOf(String.format(Locale.US, "%.4f", currentRate)) }
        AlertDialog(
            onDismissRequest = { editingRateCurrency = null },
            title = { Text(stringResource(R.string.settings_fx_edit_title, curr.code)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(stringResource(R.string.settings_fx_edit_label, curr.code)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        input.toDoubleOrNull()?.takeIf { it > 0.0 }?.let {
                            onSetManualRate(curr, it)
                        }
                        editingRateCurrency = null
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRateCurrency = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showGoalDialog) {
        var goalText by remember { mutableStateOf(settings.annualGoalBase.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(stringResource(R.string.dashboard_edit_goal)) },
            text = {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("${stringResource(R.string.dashboard_annual_goal)} (${settings.baseCurrency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        goalText.toDoubleOrNull()?.let(onSetAnnualGoal)
                        showGoalDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
            text = { Text(stringResource(R.string.settings_clear_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
}
