package com.divitrack.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Market(
    val code: String,
    val defaultCurrency: CurrencyCode,
    val defaultTaxRatePercent: Double,
    val taxPresets: List<Double>,
    val badgeColorHex: Long
) {
    MY(
        code = "MY",
        defaultCurrency = CurrencyCode.MYR,
        defaultTaxRatePercent = 0.0,
        taxPresets = listOf(0.0, 10.0),
        badgeColorHex = 0xFF0D7A5F
    ),
    HK(
        code = "HK",
        defaultCurrency = CurrencyCode.HKD,
        defaultTaxRatePercent = 10.0,
        taxPresets = listOf(0.0, 10.0, 20.0),
        badgeColorHex = 0xFFD97706
    ),
    CN(
        code = "CN",
        defaultCurrency = CurrencyCode.CNY,
        defaultTaxRatePercent = 10.0,
        taxPresets = listOf(0.0, 10.0, 20.0),
        badgeColorHex = 0xFFDC2626
    ),
    SG(
        code = "SG",
        defaultCurrency = CurrencyCode.SGD,
        defaultTaxRatePercent = 0.0,
        taxPresets = listOf(0.0, 10.0, 17.0),
        badgeColorHex = 0xFF2563EB
    ),
    US(
        code = "US",
        defaultCurrency = CurrencyCode.USD,
        defaultTaxRatePercent = 30.0,
        taxPresets = listOf(0.0, 15.0, 30.0),
        badgeColorHex = 0xFF7C3AED
    );

    companion object {
        fun fromCode(code: String): Market =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: MY
    }
}
