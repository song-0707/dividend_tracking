package com.divitrack.app.data.repository

import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.Market
import java.time.LocalDate

object SampleDataSeeder {

    suspend fun seed(repository: DividendRepository, today: LocalDate = LocalDate.now()) {
        val currentYear = today.year
        val prevYear = currentYear - 1

        val holdings = listOf(
            Holding(
                id = 1L,
                ticker = "1155.KL",
                name = "Maybank",
                market = Market.MY,
                currency = CurrencyCode.MYR,
                shares = 5000.0,
                avgCostPrice = 9.45,
                notes = "Malayan Banking Berhad - Core MY dividend stock"
            ),
            Holding(
                id = 2L,
                ticker = "1295.KL",
                name = "Public Bank",
                market = Market.MY,
                currency = CurrencyCode.MYR,
                shares = 8000.0,
                avgCostPrice = 4.22,
                notes = "Public Bank Berhad"
            ),
            Holding(
                id = 3L,
                ticker = "D05.SI",
                name = "DBS Group",
                market = Market.SG,
                currency = CurrencyCode.SGD,
                shares = 600.0,
                avgCostPrice = 34.80,
                notes = "Quarterly SG bank dividend"
            ),
            Holding(
                id = 4L,
                ticker = "0941.HK",
                name = "China Mobile",
                market = Market.HK,
                currency = CurrencyCode.HKD,
                shares = 2000.0,
                avgCostPrice = 68.50,
                notes = "10% H-share withholding tax"
            ),
            Holding(
                id = 5L,
                ticker = "600900.SS",
                name = "Yangtze Power",
                market = Market.CN,
                currency = CurrencyCode.CNY,
                shares = 1500.0,
                avgCostPrice = 24.60,
                notes = "长江电力 - 稳健水电分红"
            )
        )

        fun buildRecord(
            holdingId: Long,
            ticker: String,
            name: String,
            market: Market,
            currency: CurrencyCode,
            shares: Double,
            dps: Double,
            taxRate: Double,
            exDate: String,
            payDate: String,
            status: DividendStatus,
            notes: String = ""
        ): DividendRecord {
            val gross = DividendAnalyticsCalculator.calculateGrossFromPerShare(shares, dps)
            val (tax, net) = DividendAnalyticsCalculator.calculateTaxAndNet(gross, taxRate)
            return DividendRecord(
                holdingId = holdingId,
                ticker = ticker,
                stockName = name,
                market = market,
                currency = currency,
                entryMode = EntryMode.PER_SHARE,
                shares = shares,
                dividendPerShare = dps,
                grossAmount = gross,
                taxRatePercent = taxRate,
                taxAmount = tax,
                netAmount = net,
                exDividendDate = exDate,
                paymentDate = payDate,
                status = status,
                remindEnabled = status == DividendStatus.UPCOMING,
                notes = notes
            )
        }

        val upcomingDate1 = today.plusDays(3)
        val upcomingEx1 = today.minusDays(5)
        val upcomingDate2 = today.plusDays(12)
        val upcomingEx2 = today.plusDays(2)

        val records = listOf(
            // Previous year baseline for YoY comparison
            buildRecord(1L, "1155.KL", "Maybank", Market.MY, CurrencyCode.MYR, 5000.0, 0.31, 0.0, "$prevYear-03-14", "$prevYear-03-28", DividendStatus.RECEIVED, "Final FY dividend"),
            buildRecord(1L, "1155.KL", "Maybank", Market.MY, CurrencyCode.MYR, 5000.0, 0.29, 0.0, "$prevYear-09-10", "$prevYear-09-25", DividendStatus.RECEIVED, "Interim dividend"),
            buildRecord(2L, "1295.KL", "Public Bank", Market.MY, CurrencyCode.MYR, 8000.0, 0.10, 0.0, "$prevYear-03-08", "$prevYear-03-22", DividendStatus.RECEIVED, "2nd interim"),
            buildRecord(2L, "1295.KL", "Public Bank", Market.MY, CurrencyCode.MYR, 8000.0, 0.10, 0.0, "$prevYear-09-11", "$prevYear-09-23", DividendStatus.RECEIVED, "1st interim"),
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.54, 0.0, "$prevYear-04-08", "$prevYear-04-19", DividendStatus.RECEIVED, "Q4 dividend"),
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.54, 0.0, "$prevYear-08-12", "$prevYear-08-22", DividendStatus.RECEIVED, "Q2 dividend"),
            buildRecord(4L, "0941.HK", "China Mobile", Market.HK, CurrencyCode.HKD, 2000.0, 2.40, 10.0, "$prevYear-06-05", "$prevYear-06-26", DividendStatus.RECEIVED, "Final dividend (10% tax)"),
            buildRecord(5L, "600900.SS", "Yangtze Power", Market.CN, CurrencyCode.CNY, 1500.0, 0.82, 10.0, "$prevYear-07-11", "$prevYear-07-12", DividendStatus.RECEIVED, "年度分红"),

            // Current year received records
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.54, 0.0, "$currentYear-02-14", "$currentYear-02-26", DividendStatus.RECEIVED, "Q4 payout"),
            buildRecord(1L, "1155.KL", "Maybank", Market.MY, CurrencyCode.MYR, 5000.0, 0.32, 0.0, "$currentYear-03-13", "$currentYear-03-27", DividendStatus.RECEIVED, "Final dividend"),
            buildRecord(2L, "1295.KL", "Public Bank", Market.MY, CurrencyCode.MYR, 8000.0, 0.11, 0.0, "$currentYear-03-07", "$currentYear-03-21", DividendStatus.RECEIVED, "2nd interim"),
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.54, 0.0, "$currentYear-05-12", "$currentYear-05-22", DividendStatus.RECEIVED, "Q1 payout"),
            buildRecord(4L, "0941.HK", "China Mobile", Market.HK, CurrencyCode.HKD, 2000.0, 2.60, 10.0, "$currentYear-06-04", "$currentYear-06-25", DividendStatus.RECEIVED, "Final dividend (10% tax)"),
            buildRecord(5L, "600900.SS", "Yangtze Power", Market.CN, CurrencyCode.CNY, 1500.0, 0.85, 10.0, "$currentYear-07-10", "$currentYear-07-11", DividendStatus.RECEIVED, "年度现金分红"),
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.54, 0.0, "$currentYear-08-14", "$currentYear-08-25", DividendStatus.RECEIVED, "Q2 payout"),
            buildRecord(1L, "1155.KL", "Maybank", Market.MY, CurrencyCode.MYR, 5000.0, 0.30, 0.0, "$currentYear-09-10", "$currentYear-09-24", DividendStatus.RECEIVED, "Interim dividend"),
            buildRecord(2L, "1295.KL", "Public Bank", Market.MY, CurrencyCode.MYR, 8000.0, 0.105, 0.0, "$currentYear-09-12", "$currentYear-09-26", DividendStatus.RECEIVED, "1st interim"),
            buildRecord(4L, "0941.HK", "China Mobile", Market.HK, CurrencyCode.HKD, 2000.0, 2.60, 10.0, "$currentYear-09-02", "$currentYear-09-18", DividendStatus.RECEIVED, "Interim dividend (10% tax)"),
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.60, 0.0, "$currentYear-11-12", "$currentYear-11-24", DividendStatus.RECEIVED, "Q3 payout"),

            // Upcoming payouts near today for Calendar & Reminder demo
            buildRecord(1L, "1155.KL", "Maybank", Market.MY, CurrencyCode.MYR, 5000.0, 0.32, 0.0, upcomingEx1.toString(), upcomingDate1.toString(), DividendStatus.UPCOMING, "Upcoming payout"),
            buildRecord(3L, "D05.SI", "DBS Group", Market.SG, CurrencyCode.SGD, 600.0, 0.60, 0.0, upcomingEx2.toString(), upcomingDate2.toString(), DividendStatus.UPCOMING, "Upcoming Q4 payout")
        )

        repository.replaceAllData(holdings, records)
    }
}
