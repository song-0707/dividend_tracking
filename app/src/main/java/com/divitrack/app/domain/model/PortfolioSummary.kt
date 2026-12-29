package com.divitrack.app.domain.model

data class MonthlyDividendPoint(
    val month: Int,
    val netAmountBase: Double,
    val grossAmountBase: Double,
    val recordCount: Int
)

data class YearlyDividendPoint(
    val year: Int,
    val netAmountBase: Double,
    val recordCount: Int
)

data class StockAllocationSlice(
    val ticker: String,
    val stockName: String,
    val market: Market,
    val netAmountBase: Double,
    val percentage: Double
)

data class HoldingAnalytics(
    val holding: Holding,
    val totalCostBase: Double,
    val ttmNetDividendNative: Double,
    val ttmNetDividendBase: Double,
    val allTimeNetDividendNative: Double,
    val allTimeNetDividendBase: Double,
    val yieldOnCostPercent: Double,
    val totalReturnFromDividendsPercent: Double,
    val payoutCount: Int,
    val lastPaymentDate: String?
)

data class PortfolioSummary(
    val baseCurrency: CurrencyCode,
    val selectedYear: Int,
    val availableYears: List<Int>,
    val yearReceivedNetBase: Double,
    val yearReceivedGrossBase: Double,
    val yearReceivedTaxBase: Double,
    val yearUpcomingNetBase: Double,
    val allTimeReceivedNetBase: Double,
    val monthlyAverageBase: Double,
    val annualGoalBase: Double,
    val goalProgressRatio: Float,
    val totalPortfolioCostBase: Double,
    val portfolioTtmNetBase: Double,
    val portfolioYieldOnCostPercent: Double,
    val monthlySeries: List<MonthlyDividendPoint>,
    val yearlySeries: List<YearlyDividendPoint>,
    val stockAllocation: List<StockAllocationSlice>,
    val holdingAnalytics: List<HoldingAnalytics>,
    val upcomingRecords: List<DividendRecord>
)
