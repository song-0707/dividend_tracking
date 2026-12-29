package com.divitrack.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.divitrack.app.R
import com.divitrack.app.data.local.DiviTrackDatabase
import com.divitrack.app.data.preferences.SettingsDataStore
import com.divitrack.app.data.repository.DividendRepository
import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

class DividendReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settingsStore = SettingsDataStore(applicationContext)
        val settings = settingsStore.getSettingsOnce()
        if (!settings.remindersEnabled) return Result.success()

        val repository = DividendRepository(DiviTrackDatabase.getInstance(applicationContext))
        val upcoming = repository.getUpcomingRemindableOnce()
        val today = LocalDate.now()
        val prefs = applicationContext.getSharedPreferences("divitrack_reminder_sent", Context.MODE_PRIVATE)
        val leadDays = settings.reminderDaysBefore.toLong()

        upcoming.forEach { rec ->
            val payDate = DividendAnalyticsCalculator.parseLocalDateOrNull(rec.paymentDate)
            if (payDate != null) {
                val daysUntilPay = ChronoUnit.DAYS.between(today, payDate)
                if (daysUntilPay in 0..leadDays) {
                    val sentKey = "pay_${rec.id}_${today}"
                    if (!prefs.getBoolean(sentKey, false)) {
                        val title = applicationContext.getString(
                            R.string.notification_payout_title,
                            rec.stockName,
                            rec.ticker
                        )
                        val amountText = String.format(
                            Locale.US,
                            "%s %.2f",
                            rec.currency.symbol,
                            rec.netAmount
                        )
                        val body = if (daysUntilPay == 0L) {
                            applicationContext.getString(R.string.notification_payout_today, amountText)
                        } else {
                            applicationContext.getString(
                                R.string.notification_payout_soon,
                                daysUntilPay.toInt(),
                                amountText,
                                rec.paymentDate
                            )
                        }
                        if (NotificationHelper.postReminderNotification(
                                applicationContext,
                                ("pay_${rec.id}").hashCode(),
                                title,
                                body
                            )
                        ) {
                            prefs.edit().putBoolean(sentKey, true).apply()
                        }
                    }
                }
            }

            val exDate = DividendAnalyticsCalculator.parseLocalDateOrNull(rec.exDividendDate)
            if (exDate != null) {
                val daysUntilEx = ChronoUnit.DAYS.between(today, exDate)
                if (daysUntilEx in 0..leadDays) {
                    val sentKey = "ex_${rec.id}_${today}"
                    if (!prefs.getBoolean(sentKey, false)) {
                        val title = applicationContext.getString(
                            R.string.notification_exdate_title,
                            rec.stockName,
                            rec.ticker
                        )
                        val body = if (daysUntilEx == 0L) {
                            applicationContext.getString(R.string.notification_exdate_today)
                        } else {
                            applicationContext.getString(
                                R.string.notification_exdate_soon,
                                daysUntilEx.toInt(),
                                rec.exDividendDate.orEmpty()
                            )
                        }
                        if (NotificationHelper.postReminderNotification(
                                applicationContext,
                                ("ex_${rec.id}").hashCode(),
                                title,
                                body
                            )
                        ) {
                            prefs.edit().putBoolean(sentKey, true).apply()
                        }
                    }
                }
            }
        }

        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "divitrack_daily_dividend_reminders"

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<DividendReminderWorker>(12, TimeUnit.HOURS)
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
