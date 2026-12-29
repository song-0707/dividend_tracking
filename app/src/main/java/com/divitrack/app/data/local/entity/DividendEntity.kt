package com.divitrack.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Market

@Entity(
    tableName = "dividends",
    foreignKeys = [
        ForeignKey(
            entity = HoldingEntity::class,
            parentColumns = ["id"],
            childColumns = ["holdingId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["holdingId"]),
        Index(value = ["paymentDate"]),
        Index(value = ["exDividendDate"])
    ]
)
data class DividendEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val holdingId: Long? = null,
    val ticker: String,
    val stockName: String,
    val market: Market,
    val currency: CurrencyCode,
    val entryMode: EntryMode,
    val shares: Double?,
    val dividendPerShare: Double?,
    val grossAmount: Double,
    val taxRatePercent: Double,
    val taxAmount: Double,
    val netAmount: Double,
    val exDividendDate: String?,
    val paymentDate: String,
    val status: DividendStatus,
    val remindEnabled: Boolean,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): DividendRecord = DividendRecord(
        id = id,
        holdingId = holdingId,
        ticker = ticker,
        stockName = stockName,
        market = market,
        currency = currency,
        entryMode = entryMode,
        shares = shares,
        dividendPerShare = dividendPerShare,
        grossAmount = grossAmount,
        taxRatePercent = taxRatePercent,
        taxAmount = taxAmount,
        netAmount = netAmount,
        exDividendDate = exDividendDate,
        paymentDate = paymentDate,
        status = status,
        remindEnabled = remindEnabled,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(model: DividendRecord): DividendEntity = DividendEntity(
            id = model.id,
            holdingId = model.holdingId,
            ticker = model.ticker.trim().uppercase(),
            stockName = model.stockName.trim(),
            market = model.market,
            currency = model.currency,
            entryMode = model.entryMode,
            shares = model.shares,
            dividendPerShare = model.dividendPerShare,
            grossAmount = model.grossAmount,
            taxRatePercent = model.taxRatePercent,
            taxAmount = model.taxAmount,
            netAmount = model.netAmount,
            exDividendDate = model.exDividendDate?.takeIf { it.isNotBlank() },
            paymentDate = model.paymentDate.trim(),
            status = model.status,
            remindEnabled = model.remindEnabled,
            notes = model.notes.trim(),
            createdAt = model.createdAt,
            updatedAt = model.updatedAt
        )
    }
}
