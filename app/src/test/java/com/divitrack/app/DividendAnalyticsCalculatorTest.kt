package com.divitrack.app

import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.Market
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DividendAnalyticsCalculatorTest {

    private val customRates = mapOf(
        CurrencyCode.MYR to 1.0,
        CurrencyCode.SGD to 3.30,
        CurrencyCode.HKD to 0.57,
        CurrencyCode.CNY to 0.61,
        CurrencyCode.USD to 4.42
    )

    @Test
    fun `convert multi-currency to MYR and cross-currency accurately`() {
        val sgdToMyr = DividendAnalyticsCalculator.convert(100.0, CurrencyCode.SGD, CurrencyCode.MYR, customRates)
        assertEquals(330.0, sgdToMyr, 0.001)

        val hkdToSgd = DividendAnalyticsCalculator.convert(330.0, CurrencyCode.HKD, CurrencyCode.SGD, customRates)
        assertEquals(57.0, hkdToSgd, 0.001)

        val same = DividendAnalyticsCalculator.convert(250.0, CurrencyCode.MYR, CurrencyCode.MYR, customRates)
        assertEquals(250.0, same, 0.0001)
    }

    @Test
    fun `calculate gross from per-share and withholding tax net amount`() {
        val gross = DividendAnalyticsCalculator.calculateGrossFromPerShare(2000.0, 2.60)
        assertEquals(5200.0, gross, 0.001)

        val (tax, net) = DividendAnalyticsCalculator.calculateTaxAndNet(gross, 10.0)
        assertEquals(520.0, tax, 0.001)
        assertEquals(4680.0, net, 0.001)
    }

    @Test
    fun `calculateSummary aggregates multi-currency dividends, YOC, monthly series, and goal`() {
        val today = LocalDate.of(2026, 12, 29)
        val settings = AppSettings(
            baseCurrency = CurrencyCode.MYR,
            annualGoalBase = 10000.0,
            exchangeRatesToMyr = customRates
        )

        val holdings = listOf(
            Holding(
                id = 1L,
                ticker = "1155.KL",
                name = "Maybank",
                market = Market.MY,
                currency = CurrencyCode.MYR,
                shares = 5000.0,
                avgCostPrice = 10.0 // 50,000 MYR cost
            ),
            Holding(
                id = 2L,
                ticker = "D05.SI",
                name = "DBS Group",
                market = Market.SG,
                currency = CurrencyCode.SGD,
                shares = 500.0,
                avgCostPrice = 30.0 // 15,000 SGD = 49,500 MYR cost
            )
        )

        val records = listOf(
            // Maybank: 3,000 MYR received in March 2026 -> 6% YOC on 50,000 MYR
            DividendRecord(
                id = 10L,
                holdingId = 1L,
                ticker = "1155.KL",
                stockName = "Maybank",
                market = Market.MY,
                currency = CurrencyCode.MYR,
                entryMode = EntryMode.PER_SHARE,
                shares = 5000.0,
                dividendPerShare = 0.60,
                grossAmount = 3000.0,
                taxRatePercent = 0.0,
                taxAmount = 0.0,
                netAmount = 3000.0,
                paymentDate = "2026-03-20",
                status = DividendStatus.RECEIVED
            ),
            // DBS: 1,000 SGD received in Aug 2026 -> 3,300 MYR
            DividendRecord(
                id = 11L,
                holdingId = 2L,
                ticker = "D05.SI",
                stockName = "DBS Group",
                market = Market.SG,
                currency = CurrencyCode.SGD,
                entryMode = EntryMode.TOTAL,
                grossAmount = 1000.0,
                taxRatePercent = 0.0,
                taxAmount = 0.0,
                netAmount = 1000.0,
                paymentDate = "2026-08-15",
                status = DividendStatus.RECEIVED
            ),
            // Upcoming payout should NOT count towards received net total
            DividendRecord(
                id = 12L,
                holdingId = 1L,
                ticker = "1155.KL",
                stockName = "Maybank",
                market = Market.MY,
                currency = CurrencyCode.MYR,
                entryMode = EntryMode.TOTAL,
                grossAmount = 1500.0,
                taxRatePercent = 0.0,
                taxAmount = 0.0,
                netAmount = 1500.0,
                paymentDate = "2026-12-31",
                status = DividendStatus.UPCOMING
            )
        )

        val summary = DividendAnalyticsCalculator.calculateSummary(
            holdings = holdings,
            records = records,
            settings = settings,
            selectedYear = 2026,
            today = today
        )

        // 3000 MYR + 1000*3.30 MYR = 6300 MYR
        assertEquals(6300.0, summary.yearReceivedNetBase, 0.01)
        assertEquals(1500.0, summary.yearUpcomingNetBase, 0.01)
        assertEquals(0.63f, summary.goalProgressRatio, 0.001f)

        // March = 3000, August = 3300
        assertEquals(3000.0, summary.monthlySeries[2].netAmountBase, 0.01)
        assertEquals(3300.0, summary.monthlySeries[7].netAmountBase, 0.01)

        // Portfolio Cost = 50,000 + 49,500 = 99,500 MYR
        assertEquals(99500.0, summary.totalPortfolioCostBase, 0.01)
        // Portfolio YOC = 6300 / 99500 * 100 = 6.3316%
        assertEquals(6.3316, summary.portfolioYieldOnCostPercent, 0.01)

        val maybankStats = summary.holdingAnalytics.first { it.holding.id == 1L }
        assertEquals(6.0, maybankStats.yieldOnCostPercent, 0.01)
    }
}
