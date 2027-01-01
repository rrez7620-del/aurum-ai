package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class YahooChartResponse(
    val chart: YahooChart?
)

@JsonClass(generateAdapter = true)
data class YahooChart(
    val result: List<YahooChartResult>?,
    val error: Any?
)

@JsonClass(generateAdapter = true)
data class YahooChartResult(
    val meta: YahooMeta?,
    val timestamp: List<Long>?,
    val indicators: YahooIndicators?
)

@JsonClass(generateAdapter = true)
data class YahooMeta(
    val currency: String?,
    val symbol: String?,
    val regularMarketPrice: Double?,
    val previousClose: Double?,
    val chartPreviousClose: Double?,
    val regularMarketDayHigh: Double?,
    val regularMarketDayLow: Double?
)

@JsonClass(generateAdapter = true)
data class YahooIndicators(
    val quote: List<YahooQuote>?
)

@JsonClass(generateAdapter = true)
data class YahooQuote(
    val open: List<Double?>?,
    val high: List<Double?>?,
    val low: List<Double?>?,
    val close: List<Double?>?,
    val volume: List<Long?>?
)
