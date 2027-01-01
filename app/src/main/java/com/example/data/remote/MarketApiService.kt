package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Yahoo Finance chart endpoint — no API key required.
 * Symbol GC=F = Gold Futures (closest liquid proxy for XAU/USD spot).
 * Also supports XAUUSD=X on some regions.
 */
interface MarketApiService {

    @GET("v8/finance/chart/GC=F")
    suspend fun getGoldChart(
        @Query("interval") interval: String,
        @Query("range") range: String,
        @Query("includePrePost") includePrePost: Boolean = false
    ): YahooChartResponse

    @GET("v8/finance/chart/XAUUSD=X")
    suspend fun getXauUsdChart(
        @Query("interval") interval: String,
        @Query("range") range: String,
        @Query("includePrePost") includePrePost: Boolean = false
    ): YahooChartResponse
}
