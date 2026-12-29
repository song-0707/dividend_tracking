package com.divitrack.app.data.backup

import com.divitrack.app.domain.calculator.DividendAnalyticsCalculator
import com.divitrack.app.domain.model.AppSettings
import com.divitrack.app.domain.model.CurrencyCode
import com.divitrack.app.domain.model.DividendRecord
import com.divitrack.app.domain.model.DividendStatus
import com.divitrack.app.domain.model.EntryMode
import com.divitrack.app.domain.model.Holding
import com.divitrack.app.domain.model.Market
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0.0",
    val settings: AppSettings = AppSettings(),
    val holdings: List<Holding> = emptyList(),
    val dividends: List<DividendRecord> = emptyList()
)

object BackupSerializer {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private const val UTF8_BOM = "\uFEFF"
    private val CSV_HEADERS = listOf(
        "ticker",
        "stockName",
        "market",
        "currency",
        "entryMode",
        "shares",
        "dividendPerShare",
        "grossAmount",
        "taxRatePercent",
        "taxAmount",
        "netAmount",
        "exDividendDate",
        "paymentDate",
        "status",
        "notes"
    )

    fun toJson(payload: BackupPayload): String = json.encodeToString(payload)

    fun fromJson(raw: String): BackupPayload {
        val cleaned = raw.removePrefix(UTF8_BOM).trim()
        return json.decodeFromString(cleaned)
    }

    fun toCsv(dividends: List<DividendRecord>): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine(CSV_HEADERS.joinToString(","))
        dividends.forEach { rec ->
            val fields = listOf(
                rec.ticker,
                rec.stockName,
                rec.market.code,
                rec.currency.code,
                rec.entryMode.name,
                rec.shares?.toString().orEmpty(),
                rec.dividendPerShare?.toString().orEmpty(),
                rec.grossAmount.toString(),
                rec.taxRatePercent.toString(),
                rec.taxAmount.toString(),
                rec.netAmount.toString(),
                rec.exDividendDate.orEmpty(),
                rec.paymentDate,
                rec.status.name,
                rec.notes
            )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    fun fromCsv(raw: String): List<DividendRecord> {
        val cleaned = raw.removePrefix(UTF8_BOM)
        val rows = parseCsvRows(cleaned)
        if (rows.size <= 1) return emptyList()

        val headerIndex = rows.first()
            .mapIndexed { idx, name -> name.trim().lowercase() to idx }
            .toMap()

        fun rowVal(row: List<String>, col: String, fallbackIndex: Int): String {
            val idx = headerIndex[col.lowercase()] ?: fallbackIndex
            return row.getOrNull(idx)?.trim().orEmpty()
        }

        val now = System.currentTimeMillis()
        return rows.drop(1).mapNotNull { row ->
            if (row.all { it.isBlank() }) return@mapNotNull null

            val ticker = rowVal(row, "ticker", 0).uppercase()
            val paymentDate = rowVal(row, "paymentDate", 12)
            if (ticker.isBlank() || paymentDate.isBlank()) return@mapNotNull null

            val stockName = rowVal(row, "stockName", 1).ifBlank { ticker }
            val market = Market.fromCode(rowVal(row, "market", 2))
            val currencyStr = rowVal(row, "currency", 3)
            val currency = if (currencyStr.isBlank()) market.defaultCurrency else CurrencyCode.fromCode(currencyStr)
            val entryMode = runCatching {
                EntryMode.valueOf(rowVal(row, "entryMode", 4).uppercase())
            }.getOrDefault(EntryMode.TOTAL)

            val shares = rowVal(row, "shares", 5).toDoubleOrNull()
            val dps = rowVal(row, "dividendPerShare", 6).toDoubleOrNull()
            val grossParsed = rowVal(row, "grossAmount", 7).toDoubleOrNull()
            val gross = grossParsed ?: if (shares != null && dps != null) {
                DividendAnalyticsCalculator.calculateGrossFromPerShare(shares, dps)
            } else {
                0.0
            }

            val taxRate = rowVal(row, "taxRatePercent", 8).toDoubleOrNull() ?: 0.0
            val taxParsed = rowVal(row, "taxAmount", 9).toDoubleOrNull()
            val netParsed = rowVal(row, "netAmount", 10).toDoubleOrNull()

            val (computedTax, computedNet) = DividendAnalyticsCalculator.calculateTaxAndNet(gross, taxRate)
            val taxAmount = taxParsed ?: computedTax
            val netAmount = netParsed ?: if (taxParsed != null) {
                DividendAnalyticsCalculator.round2((gross - taxParsed).coerceAtLeast(0.0))
            } else {
                computedNet
            }

            val exDate = rowVal(row, "exDividendDate", 11).takeIf { it.isNotBlank() }
            val status = runCatching {
                DividendStatus.valueOf(rowVal(row, "status", 13).uppercase())
            }.getOrDefault(DividendStatus.RECEIVED)
            val notes = rowVal(row, "notes", 14)

            DividendRecord(
                ticker = ticker,
                stockName = stockName,
                market = market,
                currency = currency,
                entryMode = entryMode,
                shares = shares,
                dividendPerShare = dps,
                grossAmount = gross,
                taxRatePercent = taxRate,
                taxAmount = taxAmount,
                netAmount = netAmount,
                exDividendDate = exDate,
                paymentDate = paymentDate,
                status = status,
                remindEnabled = status == DividendStatus.UPCOMING,
                notes = notes,
                createdAt = now,
                updatedAt = now
            )
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val c = input[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(c)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
