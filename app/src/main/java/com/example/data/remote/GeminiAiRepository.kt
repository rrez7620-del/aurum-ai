package com.example.data.remote

import com.example.BuildConfig
import com.example.data.AiChartIntelligence
import com.example.data.AiRepository
import com.example.data.Candle
import com.example.data.MacroDriver
import com.example.data.PlaceholderAiRepository
import com.example.data.PriceZone
import com.example.data.Timeframe
import com.example.data.TrendLine
import com.example.data.TrendSlopeType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Tries Gemini REST API when GEMINI_API_KEY is present in BuildConfig.
 * Falls back to local structure engine (PlaceholderAiRepository) otherwise.
 */
class GeminiAiRepository : AiRepository {

    private val fallback = PlaceholderAiRepository()

    private val api: GeminiApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    private fun resolveApiKey(): String? {
        return runCatching {
            val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
            (field.get(null) as? String)?.takeIf { it.isNotBlank() && !it.contains("MY_GEMINI") }
        }.getOrNull()
    }

    override suspend fun analyzeChart(
        candles: List<Candle>,
        timeframe: Timeframe,
        macroDrivers: List<MacroDriver>,
        preferPersian: Boolean
    ): AiChartIntelligence = withContext(Dispatchers.IO) {
        val key = resolveApiKey()
        if (key.isNullOrBlank()) {
            return@withContext fallback.analyzeChart(candles, timeframe, macroDrivers, preferPersian)
        }

        runCatching {
            val local = fallback.analyzeChart(candles, timeframe, macroDrivers, preferPersian)
            val prompt = buildPrompt(candles, timeframe, macroDrivers, local, preferPersian)
            val response = api.generateContent(
                apiKey = key,
                body = GeminiRequest(
                    contents = listOf(
                        GeminiContent(parts = listOf(GeminiPart(text = prompt)))
                    )
                )
            )
            val text = response.candidates
                ?.firstOrNull()
                ?.content
                ?.parts
                ?.firstOrNull()
                ?.text
                ?.trim()
                .orEmpty()

            if (text.isBlank()) {
                local
            } else {
                mergeGeminiText(local, text, preferPersian)
            }
        }.getOrElse {
            fallback.analyzeChart(candles, timeframe, macroDrivers, preferPersian)
        }
    }

    private fun buildPrompt(
        candles: List<Candle>,
        timeframe: Timeframe,
        macroDrivers: List<MacroDriver>,
        local: AiChartIntelligence,
        preferPersian: Boolean
    ): String {
        val last = candles.lastOrNull()
        val first = candles.firstOrNull()
        val macroSummary = macroDrivers.take(4).joinToString(" | ") {
            "${it.category.shortLabel}: ${it.metricValue} (impact ${"%.2f".format(Locale.US, it.impactScore)})"
        }
        val langRule = if (preferPersian) {
            "Reply entirely in Persian (Farsi). Use clear trading Persian."
        } else {
            "Reply in English, concise, no markdown lists."
        }
        return """
You are a senior gold (XAU/USD) desk analyst. $langRule
Given:
- Timeframe: ${timeframe.label}
- Bars: ${candles.size}
- First open: ${first?.open}
- Last close: ${last?.close}
- Local structure bias: ${local.bias} (${local.confidencePercent}%)
- Support: ${local.supportLabel}
- Resistance: ${local.resistanceLabel}
- Macro snapshot: $macroSummary

Write 3 short lines:
1) BIAS: bullish / bearish / range + confidence 50-90
2) SUMMARY: one sentence on structure + macro
3) NOTE: one tactical sentence for traders
""".trimIndent()
    }

    private fun mergeGeminiText(local: AiChartIntelligence, text: String, preferPersian: Boolean): AiChartIntelligence {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var bias = local.bias
        var confidence = local.confidencePercent
        var summary = local.summary
        var trendNote = local.trendNote

        for (line in lines) {
            val upper = line.uppercase(Locale.US)
            when {
                upper.startsWith("BIAS") || upper.contains("BULLISH") || upper.contains("BEARISH") || upper.contains("CAUTIOUS") -> {
                    bias = when {
                        upper.contains("BULLISH") -> "BULLISH BIAS"
                        upper.contains("BEARISH") -> "BEARISH BIAS"
                        else -> "CAUTIOUS RANGE"
                    }
                    Regex("(\\d{2})").find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                        confidence = it.coerceIn(50, 95)
                    }
                }
                upper.startsWith("SUMMARY") || upper.startsWith("1)") -> {
                    summary = line.substringAfter(":").trim().ifBlank { line }
                }
                upper.startsWith("NOTE") || upper.startsWith("3)") || upper.startsWith("2)") -> {
                    if (upper.startsWith("2)") || upper.startsWith("SUMMARY")) {
                        summary = line.substringAfter(":").trim().ifBlank { line }
                    } else {
                        trendNote = line.substringAfter(":").trim().ifBlank { line }
                    }
                }
            }
        }
        if (lines.size >= 2 && summary == local.summary) {
            summary = lines.getOrNull(1) ?: summary
        }
        if (lines.size >= 3 && trendNote == local.trendNote) {
            trendNote = lines.getOrNull(2) ?: trendNote
        }

        return local.copy(
            bias = bias,
            confidencePercent = confidence,
            summary = summary.take(280),
            trendNote = trendNote.take(160),
            isSamplePreview = false
        )
    }
}
