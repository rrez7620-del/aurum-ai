package com.example.data.remote

import com.example.data.Candle
import com.example.data.Timeframe
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Fetches live XAU/USD (Gold) OHLCV data from Yahoo Finance.
 * Falls back gracefully — callers should keep simulation as backup.
 */
class LiveMarketRepository {

    private val api: MarketApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (compatible; AurumAI/1.0)")
                    .build()
                chain.proceed(request)
            }
            .build()

        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://query1.finance.yahoo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MarketApiService::class.java)
    }

    private val intradayFormat = SimpleDateFormat("HH:mm", Locale.US)
    private val dailyFormat = SimpleDateFormat("MMM d", Locale.US)

    data class LiveSeriesResult(
        val candles: List<Candle>,
        val lastPrice: Double,
        val source: String,
        val isLive: Boolean
    )

    suspend fun fetchCandles(timeframe: Timeframe, desiredCount: Int = 56): Result<LiveSeriesResult> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val (interval, range) = mapTimeframe(timeframe)
                // Prefer GC=F (Gold Futures) — more reliable liquidity on Yahoo
                val response = try {
                    api.getGoldChart(interval = interval, range = range)
                } catch (e: Exception) {
                    api.getXauUsdChart(interval = interval, range = range)
                }

                val result = response.chart?.result?.firstOrNull()
                    ?: error("Empty chart result from Yahoo Finance")

                val timestamps = result.timestamp ?: error("No timestamps")
                val quote = result.indicators?.quote?.firstOrNull()
                    ?: error("No quote data")

                val opens = quote.open ?: emptyList()
                val highs = quote.high ?: emptyList()
                val lows = quote.low ?: emptyList()
                val closes = quote.close ?: emptyList()
                val volumes = quote.volume ?: emptyList()

                val size = minOf(timestamps.size, opens.size, highs.size, lows.size, closes.size)
                if (size < 5) error("Not enough bars returned ($size)")

                val start = (size - desiredCount).coerceAtLeast(0)
                val candles = ArrayList<Candle>(size - start)

                for (i in start until size) {
                    val o = opens[i] ?: continue
                    val h = highs[i] ?: continue
                    val l = lows[i] ?: continue
                    val c = closes[i] ?: continue
                    val v = volumes.getOrNull(i)?.toDouble() ?: 0.0
                    val ts = timestamps[i] * 1000L
                    val label = if (timeframe == Timeframe.D1) {
                        dailyFormat.format(Date(ts))
                    } else {
                        intradayFormat.format(Date(ts))
                    }
                    candles.add(
                        Candle(
                            index = candles.size,
                            label = label,
                            open = o,
                            high = h,
                            low = l,
                            close = c,
                            volume = v
                        )
                    )
                }

                if (candles.isEmpty()) error("No valid OHLC bars after filtering")

                val lastPrice = result.meta?.regularMarketPrice
                    ?: candles.last().close

                LiveSeriesResult(
                    candles = candles,
                    lastPrice = lastPrice,
                    source = "Yahoo Finance · GC=F",
                    isLive = true
                )
            }
        }
    }

    private fun mapTimeframe(tf: Timeframe): Pair<String, String> {
        return when (tf) {
            Timeframe.M5 -> "5m" to "5d"
            Timeframe.M15 -> "15m" to "5d"
            Timeframe.H1 -> "1h" to "1mo"
            Timeframe.H4 -> "1h" to "3mo"   // Yahoo has no native 4h; we resample later if needed
            Timeframe.D1 -> "1d" to "6mo"
        }
    }
}
