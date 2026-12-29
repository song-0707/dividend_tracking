package com.divitrack.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "divitrack_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val BASE_CURRENCY = stringPreferencesKey("base_currency")
        val ANNUAL_GOAL = doublePreferencesKey("annual_goal_base")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_DAYS_BEFORE = intPreferencesKey("reminder_days_before")
        val AUTO_DRIVE_BACKUP = booleanPreferencesKey("auto_drive_backup")
        val RATES_UPDATED_MILLIS = longPreferencesKey("rates_updated_millis")
        val LAST_DRIVE_BACKUP_MILLIS = longPreferencesKey("last_drive_backup_millis")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")

        fun rateKey(currency: CurrencyCode) = doublePreferencesKey("rate_to_myr_${currency.code}")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rates = CurrencyCode.entries.associateWith { currency ->
            if (currency == CurrencyCode.MYR) {
                1.0
            } else {
                prefs[Keys.rateKey(currency)] ?: currency.defaultRateToMyr
            }
        }
        AppSettings(
            baseCurrency = CurrencyCode.fromCode(prefs[Keys.BASE_CURRENCY] ?: CurrencyCode.MYR.code),
            annualGoalBase = prefs[Keys.ANNUAL_GOAL] ?: 12000.0,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            languageTag = prefs[Keys.LANGUAGE_TAG] ?: "zh-CN",
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            reminderDaysBefore = prefs[Keys.REMINDER_DAYS_BEFORE] ?: 1,
            autoDriveBackupEnabled = prefs[Keys.AUTO_DRIVE_BACKUP] ?: false,
            exchangeRatesToMyr = rates,
            ratesLastUpdatedMillis = prefs[Keys.RATES_UPDATED_MILLIS] ?: 0L,
            lastDriveBackupMillis = prefs[Keys.LAST_DRIVE_BACKUP_MILLIS] ?: 0L,
            driveAccountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL]
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun setBaseCurrency(currency: CurrencyCode) {
        context.dataStore.edit { it[Keys.BASE_CURRENCY] = currency.code }
    }

    suspend fun setAnnualGoal(goalBase: Double) {
        context.dataStore.edit { it[Keys.ANNUAL_GOAL] = goalBase.coerceAtLeast(0.0) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageTag(tag: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_TAG] = tag }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setReminderDaysBefore(days: Int) {
        context.dataStore.edit { it[Keys.REMINDER_DAYS_BEFORE] = days.coerceIn(0, 14) }
    }

    suspend fun setAutoDriveBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DRIVE_BACKUP] = enabled }
    }

    suspend fun updateExchangeRates(ratesToMyr: Map<CurrencyCode, Double>, timestampMillis: Long) {
        context.dataStore.edit { prefs ->
            ratesToMyr.forEach { (currency, rate) ->
                if (currency != CurrencyCode.MYR && rate > 0.0) {
                    prefs[Keys.rateKey(currency)] = rate
                }
            }
            prefs[Keys.RATES_UPDATED_MILLIS] = timestampMillis
        }
    }

    suspend fun setSingleExchangeRate(currency: CurrencyCode, rateToMyr: Double) {
        if (currency == CurrencyCode.MYR || rateToMyr <= 0.0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.rateKey(currency)] = rateToMyr
            prefs[Keys.RATES_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun setDriveSyncMetadata(email: String?, lastBackupMillis: Long? = null) {
        context.dataStore.edit { prefs ->
            if (email == null) {
                prefs.remove(Keys.DRIVE_ACCOUNT_EMAIL)
            } else {
                prefs[Keys.DRIVE_ACCOUNT_EMAIL] = email
            }
            if (lastBackupMillis != null) {
                prefs[Keys.LAST_DRIVE_BACKUP_MILLIS] = lastBackupMillis
            }
        }
    }

    suspend fun importSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BASE_CURRENCY] = settings.baseCurrency.code
            prefs[Keys.ANNUAL_GOAL] = settings.annualGoalBase
            prefs[Keys.REMINDERS_ENABLED] = settings.remindersEnabled
            prefs[Keys.REMINDER_DAYS_BEFORE] = settings.reminderDaysBefore
            settings.exchangeRatesToMyr.forEach { (currency, rate) ->
                if (currency != CurrencyCode.MYR && rate > 0.0) {
                    prefs[Keys.rateKey(currency)] = rate
                }
            }
            if (settings.ratesLastUpdatedMillis > 0L) {
                prefs[Keys.RATES_UPDATED_MILLIS] = settings.ratesLastUpdatedMillis
            }
        }
    }
}
