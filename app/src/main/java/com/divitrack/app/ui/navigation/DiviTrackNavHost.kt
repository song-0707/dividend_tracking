package com.divitrack.app.ui.navigation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.divitrack.app.R
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.ui.components.AddEditDividendDialog
import com.divitrack.app.ui.components.AddEditHoldingDialog
import com.divitrack.app.ui.screens.CalendarScreen
import com.divitrack.app.ui.screens.DashboardScreen
import com.divitrack.app.ui.screens.DividendsScreen
import com.divitrack.app.ui.screens.PortfolioScreen
import com.divitrack.app.ui.screens.SettingsScreen
import com.divitrack.app.ui.viewmodel.DiviTrackViewModel
import com.divitrack.app.ui.viewmodel.UiEffect
import java.time.LocalDate

private enum class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", R.string.nav_dashboard, Icons.Rounded.Dashboard),
    DIVIDENDS("dividends", R.string.nav_dividends, Icons.AutoMirrored.Rounded.ReceiptLong),
    PORTFOLIO("portfolio", R.string.nav_portfolio, Icons.Rounded.AccountBalanceWallet),
    CALENDAR("calendar", R.string.nav_calendar, Icons.Rounded.CalendarMonth)
}

private const val ROUTE_SETTINGS = "settings"

@Composable
fun DiviTrackRoot(viewModel: DiviTrackViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TopLevelTab.DASHBOARD.route
    val showBottomBar = currentRoute != ROUTE_SETTINGS

    var showDividendDialog by remember { mutableStateOf(false) }
    var editingDividend by remember { mutableStateOf<DividendRecord?>(null) }
    var prefillHoldingForDividend by remember { mutableStateOf<Holding?>(null) }

    var showHoldingDialog by remember { mutableStateOf(false) }
    var editingHolding by remember { mutableStateOf<Holding?>(null) }

    // Google Drive OAuth consent launcher
    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onDriveConsentResult(result.data)
        } else {
            viewModel.onDriveConsentResult(null)
        }
    }

    // SAF JSON & CSV document launchers
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportJsonToUri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importJsonFromUri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(viewModel::exportCsvToUri) }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importCsvFromUri) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.text)
                is UiEffect.LaunchDriveConsent -> {
                    driveConsentLauncher.launch(
                        IntentSenderRequest.Builder(effect.intentSender).build()
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TopLevelTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == TopLevelTab.DASHBOARD.route ||
                currentRoute == TopLevelTab.DIVIDENDS.route ||
                currentRoute == TopLevelTab.CALENDAR.route
            ) {
                FloatingActionButton(
                    onClick = {
                        editingDividend = null
                        prefillHoldingForDividend = null
                        showDividendDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.dividends_add)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = TopLevelTab.DASHBOARD.route
            ) {
                composable(TopLevelTab.DASHBOARD.route) {
                    DashboardScreen(
                        state = state,
                        onSelectYear = viewModel::selectYear,
                        onUpdateAnnualGoal = viewModel::setAnnualGoal,
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                        onAddDividend = {
                            editingDividend = null
                            prefillHoldingForDividend = null
                            showDividendDialog = true
                        },
                        onLoadSampleData = viewModel::loadSamplePortfolio
                    )
                }

                composable(TopLevelTab.DIVIDENDS.route) {
                    DividendsScreen(
                        state = state,
                        onEditRecord = { rec ->
                            editingDividend = rec
                            prefillHoldingForDividend = null
                            showDividendDialog = true
                        },
                        onDeleteRecord = viewModel::deleteDividend,
                        onMarkReceived = viewModel::markDividendReceived
                    )
                }

                composable(TopLevelTab.PORTFOLIO.route) {
                    PortfolioScreen(
                        state = state,
                        onAddHolding = {
                            editingHolding = null
                            showHoldingDialog = true
                        },
                        onEditHolding = { holding ->
                            editingHolding = holding
                            showHoldingDialog = true
                        },
                        onDeleteHolding = viewModel::deleteHolding,
                        onAddDividendForHolding = { holding ->
                            editingDividend = null
                            prefillHoldingForDividend = holding
                            showDividendDialog = true
                        }
                    )
                }

                composable(TopLevelTab.CALENDAR.route) {
                    CalendarScreen(
                        state = state,
                        onEditRecord = { rec ->
                            editingDividend = rec
                            prefillHoldingForDividend = null
                            showDividendDialog = true
                        }
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSetBaseCurrency = viewModel::setBaseCurrency,
                        onSetAnnualGoal = viewModel::setAnnualGoal,
                        onSetLanguage = viewModel::setLanguageTag,
                        onSetThemeMode = viewModel::setThemeMode,
                        onRefreshRates = viewModel::refreshLiveExchangeRates,
                        onSetManualRate = viewModel::setManualExchangeRate,
                        onSetRemindersEnabled = viewModel::setRemindersEnabled,
                        onSetReminderDaysBefore = viewModel::setReminderDaysBefore,
                        onSendTestNotification = viewModel::sendTestNotification,
                        onDriveBackup = viewModel::startDriveBackup,
                        onDriveRestore = viewModel::startDriveRestore,
                        onSetAutoDriveBackup = viewModel::setAutoDriveBackupEnabled,
                        onDisconnectDrive = viewModel::disconnectDrive,
                        onExportJson = {
                            exportJsonLauncher.launch("divitrack_backup_${LocalDate.now()}.json")
                        },
                        onImportJson = {
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onExportCsv = {
                            exportCsvLauncher.launch("divitrack_dividends_${LocalDate.now()}.csv")
                        },
                        onImportCsv = {
                            importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                        },
                        onLoadSampleData = viewModel::loadSamplePortfolio,
                        onClearAllData = viewModel::clearAllLocalData
                    )
                }
            }
        }
    }

    if (showDividendDialog) {
        AddEditDividendDialog(
            initialRecord = editingDividend,
            prefillHolding = prefillHoldingForDividend,
            holdings = state.holdings,
            settings = state.settings,
            onDismiss = {
                showDividendDialog = false
                editingDividend = null
                prefillHoldingForDividend = null
            },
            onSave = viewModel::saveDividend
        )
    }

    if (showHoldingDialog) {
        AddEditHoldingDialog(
            initialHolding = editingHolding,
            onDismiss = {
                showHoldingDialog = false
                editingHolding = null
            },
            onSave = viewModel::saveHolding
        )
    }
}
