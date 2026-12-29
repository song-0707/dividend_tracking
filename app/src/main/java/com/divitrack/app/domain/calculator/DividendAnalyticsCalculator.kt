package com.divitrack.app.domain.calculator

import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.HoldingAnalytics
import com.divitrack.app.domain.model.MonthlyDividendPoint
import com.divitrack.app.domain.model.PortfolioSummary
import com.divitrack.app.domain.model.StockAllocationSlice
import com.divitrack.app.domain.model.YearlyDividendPoint
import java.time.LocalDate
import kotlin.math.roundToLong

object DividendAnalyticsCalculator {

    fun convert(
        amount: Double,
        from: CurrencyCode,
        to: CurrencyCode,
        ratesToMyr: Map<CurrencyCode, Double>
    ): Double {
        if (from == to) return amount
        val fromToMyr = ratesToMyr[from] ?: from.defaultRateToMyr
        val toToMyr = ratesToMyr[to] ?: to.defaultRateToMyr
        if (toToMyr <= 0.0) return amount
        return amount * (fromToMyr / toToMyr)
    }

    fun calculateTaxAndNet(
        grossAmount: Double,
        taxRatePercent: Double
    ): Pair<Double, Double> {
        val safeGross = grossAmount.coerceAtLeast(0.0)
        val safeRate = taxRatePercent.coerceIn(0.0, 100.0)
        val tax = round2(safeGross * safeRate / 100.0)
        val net = round2((safeGross - tax).coerceAtLeast(0.0))
        return tax to net
    }

    fun calculateGrossFromPerShare(
        shares: Double,
        dividendPerShare: Double
    ): Double = round2((shares.coerceAtLeast(0.0) * dividendPerShare.coerceAtLeast(0.0)))

    fun calculateSummary(
        holdings: List<Holding>,
        records: List<DividendRecord>,
        settings: AppSettings,
        selectedYear: Int,
        today: LocalDate = LocalDate.now()
    ): PortfolioSummary {
        val base = settings.baseCurrency
        val rates = settings.exchangeRatesToMyr

        val parsedDates = records.associate { it.id to parseLocalDateOrNull(it.paymentDate) }
        val yearsFromRecords = parsedDates.values.filterNotNull().map { it.year }
        val availableYears = (yearsFromRecords + today.year + selectedYear)
            .distinct()
            .sortedDescending()

        val receivedRecords = records.filter { it.status == DividendStatus.RECEIVED }
        val upcomingRecords = records
            .filter { record ->
                val date = parsedDates[record.id]
                record.status == DividendStatus.UPCOMING || (date != null && date.isAfter(today))
            }
            .sortedBy { it.paymentDate }

        val yearReceived = receivedRecords.filter { parsedDates[it.id]?.year == selectedYear }
        val yearUpcoming = records.filter {
            it.status == DividendStatus.UPCOMING && parsedDates[it.id]?.year == selectedYear
        }

        val yearReceivedNetBase = yearReceived.sumOf { convert(it.netAmount, it.currency, base, rates) }
        val yearReceivedGrossBase = yearReceived.sumOf { convert(it.grossAmount, it.currency, base, rates) }
        val yearReceivedTaxBase = yearReceived.sumOf { convert(it.taxAmount, it.currency, base, rates) }
        val yearUpcomingNetBase = yearUpcoming.sumOf { convert(it.netAmount, it.currency, base, rates) }
        val allTimeReceivedNetBase = receivedRecords.sumOf { convert(it.netAmount, it.currency, base, rates) }

        val monthsElapsed = if (selectedYear == today.year) today.monthValue.coerceAtLeast(1) else 12
        val monthlyAverageBase = yearReceivedNetBase / monthsElapsed

        val monthlySeries = (1..12).map { month ->
            val monthItems = yearReceived.filter { parsedDates[it.id]?.monthValue == month }
            MonthlyDividendPoint(
                month = month,
                netAmountBase = monthItems.sumOf { convert(it.netAmount, it.currency, base, rates) },
                grossAmountBase = monthItems.sumOf { convert(it.grossAmount, it.currency, base, rates) },
                recordCount = monthItems.size
            )
        }

        val yearlySeries = availableYears
            .sorted()
            .takeLast(5)
            .map { year ->
                val items = receivedRecords.filter { parsedDates[it.id]?.year == year }
                YearlyDividendPoint(
                    year = year,
                    netAmountBase = items.sumOf { convert(it.netAmount, it.currency, base, rates) },
                    recordCount = items.size
                )
            }

        val groupedByTicker = yearReceived.groupBy { it.ticker.uppercase() }
        val stockAllocation = groupedByTicker.map { (_, items) ->
            val first = items.first()
            val totalBase = items.sumOf { convert(it.netAmount, it.currency, base, rates) }
            val pct = if (yearReceivedNetBase > 0.0) (totalBase / yearReceivedNetBase) * 100.0 else 0.0
            StockAllocationSlice(
                ticker = first.ticker,
                stockName = first.stockName,
                market = first.market,
                netAmountBase = totalBase,
                percentage = pct
            )
        }.sortedByDescending { it.netAmountBase }

        // Trailing 12 months cutoff for Yield on Cost (YOC)
        val ttmStart = today.minusMonths(12).plusDays(1)
        val holdingAnalytics = holdings.map { holding ->
            val matching = receivedRecords.filter { rec ->
                (rec.holdingId != null && rec.holdingId == holding.id) ||
                    (rec.holdingId == null &&
                        rec.ticker.equals(holding.ticker, ignoreCase = true) &&
                        rec.market == holding.market)
            }
            val ttmMatching = matching.filter { rec ->
                val d = parsedDates[rec.id]
                d != null && !d.isBefore(ttmStart) && !d.isAfter(today)
            }

            val costBase = convert(holding.totalCostNative, holding.currency, base, rates)
            val ttmNetNative = ttmMatching.sumOf { convert(it.netAmount, it.currency, holding.currency, rates) }
            val ttmNetBase = ttmMatching.sumOf { convert(it.netAmount, it.currency, base, rates) }
            val allTimeNetNative = matching.sumOf { convert(it.netAmount, it.currency, holding.currency, rates) }
            val allTimeNetBase = matching.sumOf { convert(it.netAmount, it.currency, base, rates) }

            val yoc = if (costBase > 0.0) (ttmNetBase / costBase) * 100.0 else 0.0
            val totalDivReturn = if (costBase > 0.0) (allTimeNetBase / costBase) * 100.0 else 0.0
            val lastPayDate = matching.maxByOrNull { it.paymentDate }?.paymentDate

            HoldingAnalytics(
                holding = holding,
                totalCostBase = costBase,
                ttmNetDividendNative = ttmNetNative,
                ttmNetDividendBase = ttmNetBase,
                allTimeNetDividendNative = allTimeNetNative,
                allTimeNetDividendBase = allTimeNetBase,
                yieldOnCostPercent = yoc,
                totalReturnFromDividendsPercent = totalDivReturn,
                payoutCount = matching.size,
                lastPaymentDate = lastPayDate
            )
        }.sortedByDescending { it.totalCostBase }

        val totalPortfolioCostBase = holdingAnalytics.sumOf { it.totalCostBase }
        val portfolioTtmNetBase = receivedRecords
            .filter { rec ->
                val d = parsedDates[rec.id]
                d != null && !d.isBefore(ttmStart) && !d.isAfter(today)
            }
            .sumOf { convert(it.netAmount, it.currency, base, rates) }
        val portfolioYoc = if (totalPortfolioCostBase > 0.0) {
            (portfolioTtmNetBase / totalPortfolioCostBase) * 100.0
        } else {
            0.0
        }

        val goalProgress = if (settings.annualGoalBase > 0.0) {
            (yearReceivedNetBase / settings.annualGoalBase).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        return PortfolioSummary(
            baseCurrency = base,
            selectedYear = selectedYear,
            availableYears = availableYears,
            yearReceivedNetBase = yearReceivedNetBase,
            yearReceivedGrossBase = yearReceivedGrossBase,
            yearReceivedTaxBase = yearReceivedTaxBase,
            yearUpcomingNetBase = yearUpcomingNetBase,
            allTimeReceivedNetBase = allTimeReceivedNetBase,
            monthlyAverageBase = monthlyAverageBase,
            annualGoalBase = settings.annualGoalBase,
            goalProgressRatio = goalProgress,
            totalPortfolioCostBase = totalPortfolioCostBase,
            portfolioTtmNetBase = portfolioTtmNetBase,
            portfolioYieldOnCostPercent = portfolioYoc,
            monthlySeries = monthlySeries,
            yearlySeries = yearlySeries,
            stockAllocation = stockAllocation,
            holdingAnalytics = holdingAnalytics,
            upcomingRecords = upcomingRecords
        )
    }

    fun parseLocalDateOrNull(isoDate: String?): LocalDate? {
        if (isoDate.isNullOrBlank()) return null
        return runCatching { LocalDate.parse(isoDate.trim()) }.getOrNull()
    }

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
