package com.divitrack.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.Market

@Entity(tableName = "holdings")
data class HoldingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ticker: String,
    val name: String,
    val market: Market,
    val currency: CurrencyCode,
    val shares: Double,
    val avgCostPrice: Double,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): Holding = Holding(
        id = id,
        ticker = ticker,
        name = name,
        market = market,
        currency = currency,
        shares = shares,
        avgCostPrice = avgCostPrice,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(model: Holding): HoldingEntity = HoldingEntity(
            id = model.id,
            ticker = model.ticker.trim().uppercase(),
            name = model.name.trim(),
            market = model.market,
            currency = model.currency,
            shares = model.shares,
            avgCostPrice = model.avgCostPrice,
            notes = model.notes.trim(),
            createdAt = model.createdAt,
            updatedAt = model.updatedAt
        )
    }
}
