package com.example.data

import androidx.compose.runtime.Immutable

enum class Timeframe(val label: String, val stepMinutes: Int, val volatility: Double) {
    M5("5M", 5, 1.35),
    M15("15M", 15, 2.25),
    H1("1H", 60, 4.4),
    H4("4H", 240, 8.6),
    D1("1D", 1440, 16.5)
}

@Immutable
data class Candle(
    val index: Int,
    val label: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
) {
    val isBullish: Boolean get() = close >= open
}

enum class TrendSlopeType {
    ASCENDING_SUPPORT,
    CHANNEL_RESISTANCE,
    BREAKOUT_VECTOR
}

@Immutable
data class TrendLine(
    val id: String,
    val label: String,
    val startIndex: Int,
    val startPrice: Double,
    val endIndex: Int,
    val endPrice: Double,
    val slopeType: TrendSlopeType,
    val confidence: Int
)

@Immutable
data class PriceZone(
    val id: String,
    val label: String,
    val topPrice: Double,
    val bottomPrice: Double,
    val isSupport: Boolean,
    val strengthPercent: Int
)

@Immutable
data class ExecutionMarker(
    val id: Long,
    val candleIndex: Int,
    val price: Double,
    val isBuy: Boolean,
    val label: String,
    val lotSize: Double
)

enum class MacroCategory(val shortLabel: String, val fullLabel: String) {
    INTEREST_RATES("RATES", "Interest Rates"),
    INFLATION("CPI", "Inflation"),
    GEOPOLITICS("GEO", "Geopolitics"),
    CENTRAL_BANKS("CBANK", "Central Banks"),
    USD_INDEX("DXY", "USD Strength"),
    REAL_YIELDS("YIELD", "Real Yields")
}

@Immutable
data class MacroDriver(
    val id: String,
    val category: MacroCategory,
    val headline: String,
    val metricValue: String,
    val impactScore: Float,       // -1.0f (strongly bearish gold) to +1.0f (strongly bullish gold)
    val volatilityWeight: Float,  // 0.0f to 1.0f
    val updatedAgo: String,
    val aiCommentary: String
)

enum class TradeSide {
    LONG,
    SHORT
}

@Immutable
data class TradeRecord(
    val id: Long,
    val symbol: String,
    val side: TradeSide,
    val lotSize: Double,
    val entryPrice: Double,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val openedAtMillis: Long,
    val openCandleIndex: Int,
    val isOpen: Boolean,
    val exitPrice: Double?,
    val realizedPnl: Double?,
    val closedAtMillis: Long?
) {
    fun unrealizedPnl(currentBid: Double, currentAsk: Double): Double {
        if (!isOpen) return realizedPnl ?: 0.0
        val contractOunces = lotSize * 100.0
        return when (side) {
            TradeSide.LONG -> (currentBid - entryPrice) * contractOunces
            TradeSide.SHORT -> (entryPrice - currentAsk) * contractOunces
        }
    }
}

@Immutable
data class AiChartIntelligence(
    val bias: String,
    val confidencePercent: Int,
    val summary: String,
    val trendNote: String,
    val resistanceLabel: String,
    val supportLabel: String,
    val trendLines: List<TrendLine>,
    val zones: List<PriceZone>,
    val isSamplePreview: Boolean = true
)

sealed interface AiAnalysisState {
    data object Idle : AiAnalysisState
    data object Loading : AiAnalysisState
    data class Ready(val intelligence: AiChartIntelligence) : AiAnalysisState
    data class Error(val message: String) : AiAnalysisState
}

enum class Sp2lSide { LONG, SHORT }

enum class Sp2lPhase {
    PATTERN_FORMED,   // 3-candle pattern + P-Gap ready
    WAITING_PULLBACK, // waiting first corrective trigger
    ENTRY_ARMED,      // entry level known
    ACTIVE            // levels drawn for trade management
}

@Immutable
data class Sp2lSetup(
    val id: String,
    val side: Sp2lSide,
    val phase: Sp2lPhase,
    val baseIndex: Int,
    val spikeIndex: Int,
    val confirmIndex: Int,
    val baseHigh: Double,
    val baseLow: Double,
    val spikeHigh: Double,
    val spikeLow: Double,
    val pGapTop: Double,
    val pGapBottom: Double,
    val entryPrice: Double?,
    val stopLoss: Double,
    val takeProfit1: Double?,
    val takeProfit2: Double?,
    val risk: Double,
    val bodyRatio: Double,
    val spikeMultiple: Double,
    val note: String
)

@Immutable
data class LiveNewsItem(
    val id: String,
    val title: String,
    val source: String,
    val publishedAgo: String,
    val impactScore: Float, // -1 bearish gold .. +1 bullish gold
    val category: MacroCategory,
    val summary: String
)
