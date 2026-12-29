package com.divitrack.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
data class AppSettings(
    val baseCurrency: CurrencyCode = CurrencyCode.MYR,
    val annualGoalBase: Double = 12000.0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageTag: String = "zh-CN",
    val remindersEnabled: Boolean = true,
    val reminderDaysBefore: Int = 1,
    val autoDriveBackupEnabled: Boolean = false,
    val exchangeRatesToMyr: Map<CurrencyCode, Double> = CurrencyCode.defaultRatesToMyr(),
    val ratesLastUpdatedMillis: Long = 0L,
    val lastDriveBackupMillis: Long = 0L,
    val driveAccountEmail: String? = null
)
