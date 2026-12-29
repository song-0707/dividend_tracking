package com.divitrack.app.data.remote

import com.divitrack.app.domain.model.CurrencyCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class ExchangeRateFetchResult(
    val ratesToMyr: Map<CurrencyCode, Double>,
    val source: String,
    val fetchedAtMillis: Long
)

class ExchangeRateService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class OpenErResponse(
        val result: String = "",
        val rates: Map<String, Double> = emptyMap()
    )

    @Serializable
    private data class FrankfurterResponse(
        @SerialName("base") val base: String = "",
        val rates: Map<String, Double> = emptyMap()
    )

    suspend fun fetchLiveRatesToMyr(): Result<ExchangeRateFetchResult> = withContext(Dispatchers.IO) {
        val primary = runCatching { fetchFromOpenErApi() }
        if (primary.isSuccess) return@withContext primary

        val fallback = runCatching { fetchFromFrankfurter() }
        if (fallback.isSuccess) return@withContext fallback

        Result.failure(
            primary.exceptionOrNull()
                ?: fallback.exceptionOrNull()
                ?: IllegalStateException("Unable to fetch live exchange rates")
        )
    }

    private fun fetchFromOpenErApi(): ExchangeRateFetchResult {
        val request = Request.Builder()
            .url("https://open.er-api.com/v6/latest/MYR")
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Open ER API HTTP ${response.code}")
            }
            val body = response.body?.string() ?: error("Empty response body")
            val parsed = json.decodeFromString<OpenErResponse>(body)
            if (!parsed.result.equals("success", ignoreCase = true) || parsed.rates.isEmpty()) {
                error("Invalid Open ER API payload")
            }
            val ratesToMyr = convertFromMyrBaseRates(parsed.rates)
            return ExchangeRateFetchResult(
                ratesToMyr = ratesToMyr,
                source = "open.er-api.com",
                fetchedAtMillis = System.currentTimeMillis()
            )
        }
    }

    private fun fetchFromFrankfurter(): ExchangeRateFetchResult {
        val request = Request.Builder()
            .url("https://api.frankfurter.app/latest?from=MYR&to=HKD,CNY,SGD,USD")
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Frankfurter API HTTP ${response.code}")
            }
            val body = response.body?.string() ?: error("Empty response body")
            val parsed = json.decodeFromString<FrankfurterResponse>(body)
            if (parsed.rates.isEmpty()) error("Empty Frankfurter rates")
            val ratesToMyr = convertFromMyrBaseRates(parsed.rates)
            return ExchangeRateFetchResult(
                ratesToMyr = ratesToMyr,
                source = "frankfurter.app",
                fetchedAtMillis = System.currentTimeMillis()
            )
        }
    }

    private fun convertFromMyrBaseRates(perOneMyr: Map<String, Double>): Map<CurrencyCode, Double> {
        return CurrencyCode.entries.associateWith { code ->
            if (code == CurrencyCode.MYR) {
                1.0
            } else {
                val unitsPerMyr = perOneMyr[code.code]
                if (unitsPerMyr != null && unitsPerMyr > 0.0) {
                    1.0 / unitsPerMyr
                } else {
                    code.defaultRateToMyr
                }
            }
        }
    }
}
