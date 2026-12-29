package com.divitrack.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.divitrack.app.BuildConfig
import com.divitrack.app.DiviTrackApp
import com.divitrack.app.R
import com.divitrack.app.data.backup.BackupPayload
import com.divitrack.app.data.backup.BackupSerializer
import com.divitrack.app.data.remote.DriveAuthOutcome
import com.divitrack.app.data.repository.SampleDataSeeder
import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.PortfolioSummary
import com.divitrack.app.domain.model.ThemeMode
import com.divitrack.app.worker.DividendReminderWorker
import com.divitrack.app.worker.DriveAutoBackupWorker
import com.divitrack.app.worker.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class PendingDriveAction {
    BACKUP,
    RESTORE
}

sealed interface UiEffect {
    data class ShowMessage(val text: String) : UiEffect
    data class LaunchDriveConsent(val intentSender: IntentSender) : UiEffect
}

data class DiviTrackUiState(
    val holdings: List<Holding> = emptyList(),
    val dividends: List<DividendRecord> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val selectedYear: Int = LocalDate.now().year,
    val summary: PortfolioSummary = DividendAnalyticsCalculator.calculateSummary(
        holdings = emptyList(),
        records = emptyList(),
        settings = AppSettings(),
        selectedYear = LocalDate.now().year
    ),
    val isRefreshingRates: Boolean = false,
    val isDriveSyncing: Boolean = false
)

class DiviTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DiviTrackApp
    private val repository = app.repository
    private val settingsStore = app.settingsDataStore
    private val fxService = app.exchangeRateService
    private val driveManager = app.driveBackupManager

    private val selectedYearFlow = MutableStateFlow(LocalDate.now().year)
    private val isRefreshingRatesFlow = MutableStateFlow(false)
    private val isDriveSyncingFlow = MutableStateFlow(false)

    private var pendingDriveAction: PendingDriveAction? = null

    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<UiEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<DiviTrackUiState> = combine(
        repository.holdingsFlow,
        repository.dividendsFlow,
        settingsStore.settingsFlow,
        selectedYearFlow,
        combine(isRefreshingRatesFlow, isDriveSyncingFlow) { fx, drive -> fx to drive }
    ) { holdings, dividends, settings, selectedYear, (fxBusy, driveBusy) ->
        val summary = DividendAnalyticsCalculator.calculateSummary(
            holdings = holdings,
            records = dividends,
            settings = settings,
            selectedYear = selectedYear
        )
        DiviTrackUiState(
            holdings = holdings,
            dividends = dividends,
            settings = settings,
            selectedYear = selectedYear,
            summary = summary,
            isRefreshingRates = fxBusy,
            isDriveSyncing = driveBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiviTrackUiState()
    )

    fun selectYear(year: Int) {
        selectedYearFlow.value = year
    }

    fun saveDividend(record: DividendRecord) {
        viewModelScope.launch {
            repository.upsertDividend(record)
        }
    }

    fun deleteDividend(id: Long) {
        viewModelScope.launch {
            repository.deleteDividend(id)
        }
    }

    fun markDividendReceived(record: DividendRecord) {
        viewModelScope.launch {
            repository.upsertDividend(
                record.copy(
                    status = DividendStatus.RECEIVED,
                    remindEnabled = false
                )
            )
        }
    }

    fun saveHolding(holding: Holding) {
        viewModelScope.launch {
            repository.upsertHolding(holding)
        }
    }

    fun deleteHolding(id: Long) {
        viewModelScope.launch {
            repository.deleteHolding(id)
        }
    }

    fun setBaseCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            settingsStore.setBaseCurrency(currency)
        }
    }

    fun setAnnualGoal(goalBase: Double) {
        viewModelScope.launch {
            settingsStore.setAnnualGoal(goalBase)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsStore.setThemeMode(mode)
        }
    }

    fun setLanguageTag(tag: String) {
        viewModelScope.launch {
            settingsStore.setLanguageTag(tag)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setRemindersEnabled(enabled)
            DividendReminderWorker.schedule(app, enabled)
        }
    }

    fun setReminderDaysBefore(days: Int) {
        viewModelScope.launch {
            settingsStore.setReminderDaysBefore(days)
        }
    }

    fun setManualExchangeRate(currency: CurrencyCode, rateToMyr: Double) {
        viewModelScope.launch {
            settingsStore.setSingleExchangeRate(currency, rateToMyr)
        }
    }

    fun refreshLiveExchangeRates() {
        if (isRefreshingRatesFlow.value) return
        viewModelScope.launch {
            isRefreshingRatesFlow.value = true
            val result = fxService.fetchLiveRatesToMyr()
            result.onSuccess { fetched ->
                settingsStore.updateExchangeRates(fetched.ratesToMyr, fetched.fetchedAtMillis)
                _effects.tryEmit(
                    UiEffect.ShowMessage(app.getString(R.string.msg_fx_updated, fetched.source))
                )
            }.onFailure { err ->
                _effects.tryEmit(
                    UiEffect.ShowMessage(
                        app.getString(R.string.msg_fx_failed, err.localizedMessage ?: "Network error")
                    )
                )
            }
            isRefreshingRatesFlow.value = false
        }
    }

    fun sendTestNotification() {
        val sent = NotificationHelper.postReminderNotification(
            context = app,
            notificationId = 9901,
            title = app.getString(R.string.notification_test_title),
            body = app.getString(R.string.notification_test_body)
        )
        val msg = if (sent) {
            app.getString(R.string.msg_test_notif_sent)
        } else {
            app.getString(R.string.msg_test_notif_denied)
        }
        _effects.tryEmit(UiEffect.ShowMessage(msg))
    }

    fun loadSamplePortfolio() {
        viewModelScope.launch {
            SampleDataSeeder.seed(repository)
            selectedYearFlow.value = LocalDate.now().year
            _effects.tryEmit(UiEffect.ShowMessage(app.getString(R.string.msg_sample_loaded)))
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllData()
        }
    }

    // --- Local SAF JSON & CSV Import / Export ---

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val payload = BackupPayload(
                    appVersion = BuildConfig.VERSION_NAME,
                    settings = settingsStore.getSettingsOnce(),
                    holdings = repository.getHoldingsOnce(),
                    dividends = repository.getDividendsOnce()
                )
                val content = BackupSerializer.toJson(payload)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination file")
                }
            }.onSuccess {
                _effects.tryEmit(UiEffect.ShowMessage(app.getString(R.string.msg_export_ok)))
            }.onFailure { err ->
                _effects.tryEmit(UiEffect.ShowMessage(err.localizedMessage ?: "Export failed"))
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Cannot open backup file")
                }
                val payload = BackupSerializer.fromJson(raw)
                repository.replaceAllData(payload.holdings, payload.dividends)
                settingsStore.importSettings(payload.settings)
                payload
            }.onSuccess { payload ->
                _effects.tryEmit(
                    UiEffect.ShowMessage(
                        app.getString(
                            R.string.msg_import_json_ok,
                            payload.holdings.size,
                            payload.dividends.size
                        )
                    )
                )
            }.onFailure { err ->
                _effects.tryEmit(UiEffect.ShowMessage(err.localizedMessage ?: "JSON import failed"))
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val dividends = repository.getDividendsOnce()
                val content = BackupSerializer.toCsv(dividends)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open CSV destination")
                }
            }.onSuccess {
                _effects.tryEmit(UiEffect.ShowMessage(app.getString(R.string.msg_export_ok)))
            }.onFailure { err ->
                _effects.tryEmit(UiEffect.ShowMessage(err.localizedMessage ?: "CSV export failed"))
            }
        }
    }

    fun importCsvFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Cannot open CSV file")
                }
                val records = BackupSerializer.fromCsv(raw)
                repository.appendDividends(records)
                records.size
            }.onSuccess { count ->
                _effects.tryEmit(
                    UiEffect.ShowMessage(app.getString(R.string.msg_import_csv_ok, count))
                )
            }.onFailure { err ->
                _effects.tryEmit(UiEffect.ShowMessage(err.localizedMessage ?: "CSV import failed"))
            }
        }
    }

    // --- Google Drive appDataFolder Sync ---

    fun startDriveBackup() {
        initiateDriveAction(PendingDriveAction.BACKUP)
    }

    fun startDriveRestore() {
        initiateDriveAction(PendingDriveAction.RESTORE)
    }

    fun setAutoDriveBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setAutoDriveBackupEnabled(enabled)
            DriveAutoBackupWorker.schedule(app, enabled)
        }
    }

    fun disconnectDrive() {
        viewModelScope.launch {
            settingsStore.setAutoDriveBackupEnabled(false)
            DriveAutoBackupWorker.schedule(app, false)
            settingsStore.setDriveSyncMetadata(email = null, lastBackupMillis = 0L)
        }
    }

    private fun initiateDriveAction(action: PendingDriveAction) {
        if (isDriveSyncingFlow.value) return
        viewModelScope.launch {
            isDriveSyncingFlow.value = true
            pendingDriveAction = action
            when (val auth = driveManager.requestAuthorization()) {
                is DriveAuthOutcome.Authorized -> {
                    executeDriveAction(action, auth.accessToken, auth.accountEmail)
                    isDriveSyncingFlow.value = false
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    isDriveSyncingFlow.value = false
                    _effects.tryEmit(UiEffect.LaunchDriveConsent(auth.intentSender))
                }
                is DriveAuthOutcome.Error -> {
                    pendingDriveAction = null
                    isDriveSyncingFlow.value = false
                    val msg = if (auth.isOAuthConfigError) {
                        app.getString(R.string.msg_drive_oauth_help)
                    } else {
                        auth.message
                    }
                    _effects.tryEmit(UiEffect.ShowMessage(msg))
                }
            }
        }
    }

    fun onDriveConsentResult(data: Intent?) {
        val action = pendingDriveAction ?: return
        pendingDriveAction = null
        viewModelScope.launch {
            isDriveSyncingFlow.value = true
            when (val auth = driveManager.handleAuthorizationIntent(data)) {
                is DriveAuthOutcome.Authorized -> {
                    executeDriveAction(action, auth.accessToken, auth.accountEmail)
                }
                is DriveAuthOutcome.Error -> {
                    val msg = if (auth.isOAuthConfigError) {
                        app.getString(R.string.msg_drive_oauth_help)
                    } else {
                        auth.message
                    }
                    _effects.tryEmit(UiEffect.ShowMessage(msg))
                }
                is DriveAuthOutcome.NeedsConsent -> Unit
            }
            isDriveSyncingFlow.value = false
        }
    }

    private suspend fun executeDriveAction(
        action: PendingDriveAction,
        accessToken: String,
        accountEmail: String?
    ) {
        val currentSettings = settingsStore.getSettingsOnce()
        val emailToStore = accountEmail ?: currentSettings.driveAccountEmail ?: "Google Drive"
        when (action) {
            PendingDriveAction.BACKUP -> {
                val holdings = repository.getHoldingsOnce()
                val dividends = repository.getDividendsOnce()
                val payload = BackupPayload(
                    appVersion = BuildConfig.VERSION_NAME,
                    settings = currentSettings,
                    holdings = holdings,
                    dividends = dividends
                )
                val json = BackupSerializer.toJson(payload)
                driveManager.uploadBackupJson(accessToken, json)
                    .onSuccess {
                        settingsStore.setDriveSyncMetadata(
                            email = emailToStore,
                            lastBackupMillis = System.currentTimeMillis()
                        )
                        _effects.tryEmit(
                            UiEffect.ShowMessage(
                                app.getString(
                                    R.string.msg_drive_backup_ok,
                                    holdings.size,
                                    dividends.size
                                )
                            )
                        )
                    }
                    .onFailure { err ->
                        _effects.tryEmit(
                            UiEffect.ShowMessage(err.localizedMessage ?: "Drive backup failed")
                        )
                    }
            }
            PendingDriveAction.RESTORE -> {
                driveManager.downloadBackupJson(accessToken)
                    .onSuccess { rawJson ->
                        runCatching {
                            val payload = BackupSerializer.fromJson(rawJson)
                            repository.replaceAllData(payload.holdings, payload.dividends)
                            settingsStore.importSettings(payload.settings)
                            settingsStore.setDriveSyncMetadata(email = emailToStore)
                            payload
                        }.onSuccess { payload ->
                            _effects.tryEmit(
                                UiEffect.ShowMessage(
                                    app.getString(
                                        R.string.msg_drive_restore_ok,
                                        payload.holdings.size,
                                        payload.dividends.size
                                    )
                                )
                            )
                        }.onFailure { err ->
                            _effects.tryEmit(
                                UiEffect.ShowMessage(err.localizedMessage ?: "Restore parse failed")
                            )
                        }
                    }
                    .onFailure { err ->
                        val msg = if (err.message == "NO_BACKUP_FOUND") {
                            app.getString(R.string.msg_drive_no_backup)
                        } else {
                            err.localizedMessage ?: "Drive restore failed"
                        }
                        _effects.tryEmit(UiEffect.ShowMessage(msg))
                    }
            }
        }
    }
}
