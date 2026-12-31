package com.example.data

import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Unified AI repository interface for Aurum AI market intelligence.
 * Currently backed by PlaceholderAiRepository because Firebase setup was declined.
 * Can be swapped to a Firebase AI Logic (Gemini) implementation if Firebase is enabled later.
 */
interface AiRepository {
    suspend fun analyzeChart(
        candles: List<Candle>,
        timeframe: Timeframe,
        macroDrivers: List<MacroDriver>
    ): AiChartIntelligence
}

class PlaceholderAiRepository : AiRepository {

    override suspend fun analyzeChart(
        candles: List<Candle>,
        timeframe: Timeframe,
        macroDrivers: List<MacroDriver>
    ): AiChartIntelligence {
        // Brief realistic computation delay so refresh animation reads smoothly
        delay(260)

        if (candles.size < 12) {
            return AiChartIntelligence(
                bias = "NEUTRAL",
                confidencePercent = 50,
                summary = "Insufficient candle history for structure detection.",
                trendNote = "Awaiting bar formation.",
                resistanceLabel = "R1 —",
                supportLabel = "S1 —",
                trendLines = emptyList(),
                zones = emptyList(),
                isSamplePreview = true
            )
        }

        val lastIndex = candles.size - 1
        val anchorStart = (candles.size * 0.20).toInt().coerceAtLeast(2)
        val anchorMid = (candles.size * 0.55).toInt().coerceAtLeast(anchorStart + 4)

        val earlyLowSlice = candles.subList(anchorStart, anchorMid)
        val recentLowSlice = candles.subList(anchorMid, candles.size)
        val swingLow1 = earlyLowSlice.minBy { it.low }
        val swingLow2 = recentLowSlice.minBy { it.low }
        val swingHigh1 = candles.subList(anchorStart, lastIndex).maxBy { it.high }
        val swingHigh2 = candles.subList((candles.size * 0.60).toInt(), candles.size).maxBy { it.high }

        val idx1 = candles.indexOf(swingLow1)
        val idx2 = candles.indexOf(swingLow2).coerceAtLeast(idx1 + 6)
        val slope = (swingLow2.low - swingLow1.low) / (idx2 - idx1).coerceAtLeast(1)
        val projectedEnd = swingLow2.low + slope * (lastIndex - idx2 + 3)

        val highIdx1 = candles.indexOf(swingHigh1)
        val highIdx2 = candles.indexOf(swingHigh2).coerceAtLeast(highIdx1 + 5)
        val resStartPrice = swingHigh1.high
        val resSlope = ((swingHigh2.high - swingHigh1.high) / (highIdx2 - highIdx1).coerceAtLeast(1))
            .coerceIn(-0.4, 1.4)
        val resProjectedEnd = resStartPrice + resSlope * (lastIndex - highIdx1 + 3)

        val recentMax = candles.takeLast(28).maxOf { it.high }
        val recentMin = candles.takeLast(28).minOf { it.low }
        val zoneThickness = ((recentMax - recentMin) * 0.11).coerceAtLeast(2.6)

        val supportBottom = recentMin
        val supportTop = recentMin + zoneThickness
        val resistanceTop = recentMax
        val resistanceBottom = recentMax - zoneThickness

        val avgMacro = if (macroDrivers.isNotEmpty()) {
            macroDrivers.map { it.impactScore }.average().toFloat()
        } else 0.15f
        val currentClose = candles.last().close
        val isBullish = slope >= -0.05 && avgMacro > -0.10f
        val confidence = (64 + (avgMacro * 18).toInt() + if (currentClose > candles[anchorMid].close) 8 else -4)
            .coerceIn(52, 89)

        val resFormatted = String.format(Locale.US, "$%,.2f", resistanceTop)
        val supFormatted = String.format(Locale.US, "$%,.2f", supportBottom)

        val trendLines = listOf(
            TrendLine(
                id = "ai_support_trend",
                label = "AI Ascending Support",
                startIndex = idx1,
                startPrice = swingLow1.low,
                endIndex = lastIndex,
                endPrice = projectedEnd,
                slopeType = TrendSlopeType.ASCENDING_SUPPORT,
                confidence = confidence
            ),
            TrendLine(
                id = "ai_resistance_channel",
                label = "AI Upper Channel",
                startIndex = highIdx1,
                startPrice = resStartPrice,
                endIndex = lastIndex,
                endPrice = resProjectedEnd,
                slopeType = TrendSlopeType.CHANNEL_RESISTANCE,
                confidence = (confidence - 6).coerceAtLeast(50)
            )
        )

        val zones = listOf(
            PriceZone(
                id = "zone_r1",
                label = "R1 SUPPLY $resFormatted",
                topPrice = resistanceTop,
                bottomPrice = resistanceBottom,
                isSupport = false,
                strengthPercent = (74 + if (!isBullish) 9 else 2)
            ),
            PriceZone(
                id = "zone_s1",
                label = "S1 DEMAND $supFormatted",
                topPrice = supportTop,
                bottomPrice = supportBottom,
                isSupport = true,
                strengthPercent = (78 + if (isBullish) 8 else 1)
            )
        )

        return AiChartIntelligence(
            bias = if (isBullish) "BULLISH BIAS" else "CAUTIOUS RANGE",
            confidencePercent = confidence,
            summary = if (isBullish) {
                "[Sample Preview] ${timeframe.label} structure shows higher lows aligned with safe-haven macro inflows. Watch $resFormatted for breakout confirmation."
            } else {
                "[Sample Preview] ${timeframe.label} momentum is compressing between $supFormatted demand and $resFormatted supply amid firmer real yields."
            },
            trendNote = if (isBullish) "Rising channel intact · Dip buyers active" else "Range-bound rotation · Tight stops advised",
            resistanceLabel = "R1 $resFormatted",
            supportLabel = "S1 $supFormatted",
            trendLines = trendLines,
            zones = zones,
            isSamplePreview = true
        )
    }
}
