package com.divitrack.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class EntryMode {
    PER_SHARE,
    TOTAL
}

@Serializable
enum class DividendStatus {
    RECEIVED,
    UPCOMING
}

@Serializable
data class DividendRecord(
    val id: Long = 0L,
    val holdingId: Long? = null,
    val ticker: String,
    val stockName: String,
    val market: Market,
    val currency: CurrencyCode,
    val entryMode: EntryMode = EntryMode.PER_SHARE,
    val shares: Double? = null,
    val dividendPerShare: Double? = null,
    val grossAmount: Double,
    val taxRatePercent: Double = 0.0,
    val taxAmount: Double = 0.0,
    val netAmount: Double,
    val exDividendDate: String? = null,
    val paymentDate: String,
    val status: DividendStatus = DividendStatus.RECEIVED,
    val remindEnabled: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
