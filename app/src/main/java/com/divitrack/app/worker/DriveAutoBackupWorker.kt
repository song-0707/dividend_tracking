package com.divitrack.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.divitrack.app.BuildConfig
import com.divitrack.app.data.backup.BackupPayload
import com.divitrack.app.data.backup.BackupSerializer
import com.divitrack.app.data.local.DiviTrackDatabase
import com.divitrack.app.data.preferences.SettingsDataStore
import com.divitrack.app.data.remote.DriveAuthOutcome
import com.divitrack.app.data.remote.GoogleDriveBackupManager
import com.divitrack.app.data.repository.DividendRepository
import java.util.concurrent.TimeUnit

class DriveAutoBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settingsStore = SettingsDataStore(applicationContext)
        val settings = settingsStore.getSettingsOnce()
        if (!settings.autoDriveBackupEnabled) return Result.success()

        val driveManager = GoogleDriveBackupManager(applicationContext)
        val auth = driveManager.requestAuthorization()
        if (auth !is DriveAuthOutcome.Authorized) {
            return Result.success()
        }

        val repo = DividendRepository(DiviTrackDatabase.getInstance(applicationContext))
        val payload = BackupPayload(
            appVersion = BuildConfig.VERSION_NAME,
            settings = settings,
            holdings = repo.getHoldingsOnce(),
            dividends = repo.getDividendsOnce()
        )
        val json = BackupSerializer.toJson(payload)
        val uploadResult = driveManager.uploadBackupJson(auth.accessToken, json)
        return if (uploadResult.isSuccess) {
            settingsStore.setDriveSyncMetadata(
                email = auth.accountEmail ?: settings.driveAccountEmail,
                lastBackupMillis = System.currentTimeMillis()
            )
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "divitrack_auto_drive_backup"

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<DriveAutoBackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
