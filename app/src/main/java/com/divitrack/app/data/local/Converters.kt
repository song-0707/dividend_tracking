package com.divitrack.app.data.local

import androidx.room.TypeConverter
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Market

class Converters {
    @TypeConverter
    fun fromMarket(value: Market): String = value.name

    @TypeConverter
    fun toMarket(value: String): Market = Market.fromCode(value)

    @TypeConverter
    fun fromCurrency(value: CurrencyCode): String = value.name

    @TypeConverter
    fun toCurrency(value: String): CurrencyCode = CurrencyCode.fromCode(value)

    @TypeConverter
    fun fromEntryMode(value: EntryMode): String = value.name

    @TypeConverter
    fun toEntryMode(value: String): EntryMode =
        runCatching { EntryMode.valueOf(value) }.getOrDefault(EntryMode.TOTAL)

    @TypeConverter
    fun fromDividendStatus(value: DividendStatus): String = value.name

    @TypeConverter
    fun toDividendStatus(value: String): DividendStatus =
        runCatching { DividendStatus.valueOf(value) }.getOrDefault(DividendStatus.RECEIVED)
}
