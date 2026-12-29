package com.divitrack.app

import android.app.Application
import com.divitrack.app.data.local.DiviTrackDatabase
import com.divitrack.app.data.preferences.SettingsDataStore
import com.divitrack.app.data.remote.ExchangeRateService
import com.divitrack.app.data.remote.GoogleDriveBackupManager
import com.divitrack.app.data.repository.DividendRepository
import com.divitrack.app.worker.DividendReminderWorker
import com.divitrack.app.worker.NotificationHelper

class DiviTrackApp : Application() {

    lateinit var database: DiviTrackDatabase
        private set
    lateinit var repository: DividendRepository
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var exchangeRateService: ExchangeRateService
        private set
    lateinit var driveBackupManager: GoogleDriveBackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = DiviTrackDatabase.getInstance(this)
        repository = DividendRepository(database)
        settingsDataStore = SettingsDataStore(this)
        exchangeRateService = ExchangeRateService()
        driveBackupManager = GoogleDriveBackupManager(this)

        NotificationHelper.ensureChannel(this)
        DividendReminderWorker.schedule(this, enabled = true)
    }
}
