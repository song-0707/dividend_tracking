package com.divitrack.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Holding(
    val id: Long = 0L,
    val ticker: String,
    val name: String,
    val market: Market,
    val currency: CurrencyCode,
    val shares: Double,
    val avgCostPrice: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalCostNative: Double
        get() = (shares * avgCostPrice).coerceAtLeast(0.0)
}
