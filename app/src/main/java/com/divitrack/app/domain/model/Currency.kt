package com.divitrack.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val defaultRateToMyr: Double,
    val flag: String
) {
    MYR("MYR", "RM", 1.0, "🇲🇾"),
    HKD("HKD", "HK$", 0.57, "🇭🇰"),
    CNY("CNY", "¥", 0.61, "🇨🇳"),
    SGD("SGD", "S$", 3.30, "🇸🇬"),
    USD("USD", "$", 4.42, "🇺🇸");

    companion object {
        fun fromCode(code: String): CurrencyCode =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: MYR

        fun defaultRatesToMyr(): Map<CurrencyCode, Double> =
            entries.associateWith { it.defaultRateToMyr }
    }
}
