package com.divitrack.app

import com.divitrack.app.data.backup.BackupPayload
import com.divitrack.app.data.backup.BackupSerializer
import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.Market
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun `json backup round-trip preserves holdings, dividends, and settings`() {
        val payload = BackupPayload(
            appVersion = "1.0.0",
            settings = AppSettings(
                baseCurrency = CurrencyCode.MYR,
                annualGoalBase = 24000.0,
                languageTag = "zh-CN"
            ),
            holdings = listOf(
                Holding(
                    id = 1L,
                    ticker = "0941.HK",
                    name = "中国移动",
                    market = Market.HK,
                    currency = CurrencyCode.HKD,
                    shares = 2000.0,
                    avgCostPrice = 68.5
                )
            ),
            dividends = listOf(
                DividendRecord(
                    id = 10L,
                    holdingId = 1L,
                    ticker = "0941.HK",
                    stockName = "中国移动",
                    market = Market.HK,
                    currency = CurrencyCode.HKD,
                    entryMode = EntryMode.PER_SHARE,
                    shares = 2000.0,
                    dividendPerShare = 2.60,
                    grossAmount = 5200.0,
                    taxRatePercent = 10.0,
                    taxAmount = 520.0,
                    netAmount = 4680.0,
                    exDividendDate = "2026-06-04",
                    paymentDate = "2026-06-25",
                    status = DividendStatus.RECEIVED,
                    notes = "末期股息, 含10%红利税"
                )
            )
        )

        val serialized = BackupSerializer.toJson(payload)
        val restored = BackupSerializer.fromJson(serialized)

        assertEquals(payload.settings.annualGoalBase, restored.settings.annualGoalBase, 0.01)
        assertEquals(1, restored.holdings.size)
        assertEquals("中国移动", restored.holdings.first().name)
        assertEquals(1, restored.dividends.size)
        assertEquals(4680.0, restored.dividends.first().netAmount, 0.01)
    }

    @Test
    fun `csv export and import handles commas, quotes, Chinese text, and BOM`() {
        val records = listOf(
            DividendRecord(
                ticker = "600900.SS",
                stockName = "长江电力, A股",
                market = Market.CN,
                currency = CurrencyCode.CNY,
                entryMode = EntryMode.PER_SHARE,
                shares = 1500.0,
                dividendPerShare = 0.85,
                grossAmount = 1275.0,
                taxRatePercent = 10.0,
                taxAmount = 127.5,
                netAmount = 1147.5,
                exDividendDate = "2026-07-10",
                paymentDate = "2026-07-11",
                status = DividendStatus.RECEIVED,
                notes = "备注含\"双引号\"和,逗号"
            )
        )

        val csv = BackupSerializer.toCsv(records)
        assertTrue(csv.startsWith("\uFEFF"))

        val parsed = BackupSerializer.fromCsv(csv)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("600900.SS", item.ticker)
        assertEquals("长江电力, A股", item.stockName)
        assertEquals(Market.CN, item.market)
        assertEquals(CurrencyCode.CNY, item.currency)
        assertEquals(1147.5, item.netAmount, 0.01)
        assertEquals("备注含\"双引号\"和,逗号", item.notes)
    }
}
