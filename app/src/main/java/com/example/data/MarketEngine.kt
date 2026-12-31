package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates realistic OHLCV Gold (XAU/USD) candlestick series and real-time simulated ticks.
 * Clearly tagged as SIM FEED in the UI.
 */
class MarketEngine(private val random: Random = Random(2742)) {

    private val timeFormatIntraday = SimpleDateFormat("HH:mm", Locale.US)
    private val timeFormatDaily = SimpleDateFormat("MMM d", Locale.US)

    fun generateSeries(timeframe: Timeframe, count: Int = 56): List<Candle> {
        val nowMillis = System.currentTimeMillis()
        val stepMillis = timeframe.stepMinutes * 60_000L
        val vol = timeframe.volatility

        val basePrice = 2718.50
        var price = basePrice
        val candles = ArrayList<Candle>(count)

        for (i in 0 until count) {
            val timestampMillis = nowMillis - (count - 1 - i) * stepMillis
            val label = if (timeframe == Timeframe.D1) {
                timeFormatDaily.format(Date(timestampMillis))
            } else {
                timeFormatIntraday.format(Date(timestampMillis))
            }

            // Sculpt a compelling multi-leg market structure: accumulation -> breakout -> pullback -> higher low rally
            val structuralDrift = when {
                i < count * 0.22 -> 0.18 * vol
                i < count * 0.42 -> -0.10 * vol
                i < count * 0.68 -> 0.34 * vol
                i < count * 0.80 -> -0.20 * vol
                else -> 0.26 * vol
            }
            val wave = sin(i * 0.47) * vol * 0.32
            val noise = (random.nextDouble() - 0.48) * vol * 1.15
            val open = price
            val close = (open + structuralDrift + wave + noise).coerceIn(2660.0, 2835.0)
            val bodyHigh = max(open, close)
            val bodyLow = min(open, close)
            val wickUp = abs(random.nextDouble()) * vol * (0.35 + (if (i % 7 == 0) 0.55 else 0.18))
            val wickDown = abs(random.nextDouble()) * vol * (0.35 + (if (i % 9 == 0) 0.50 else 0.16))
            val high = bodyHigh + wickUp
            val low = bodyLow - wickDown
            val volume = (1800 + abs(close - open) * 950 + random.nextDouble() * 1400)

            candles.add(
                Candle(
                    index = i,
                    label = label,
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = volume
                )
            )
            price = close
        }
        return candles
    }

    fun applyLiveTick(
        candles: List<Candle>,
        timeframe: Timeframe,
        tickCount: Int
    ): List<Candle> {
        if (candles.isEmpty()) return candles
        val mutable = candles.toMutableList()
        val last = mutable.last()
        val step = (random.nextDouble() - 0.475) * (timeframe.volatility * 0.22)
        val nextClose = (last.close + step).coerceIn(last.open - timeframe.volatility * 2.4, last.open + timeframe.volatility * 2.4)
        val updatedLast = last.copy(
            close = nextClose,
            high = max(last.high, nextClose),
            low = min(last.low, nextClose),
            volume = last.volume + random.nextDouble() * 48.0
        )

        // Roll over to a fresh candle every 14 ticks so the chart genuinely advances
        if (tickCount > 0 && tickCount % 14 == 0) {
            val nextLabel = if (timeframe == Timeframe.D1) {
                timeFormatDaily.format(Date())
            } else {
                timeFormatIntraday.format(Date())
            }
            val nextIndex = updatedLast.index + 1
            mutable[mutable.lastIndex] = updatedLast
            mutable.add(
                Candle(
                    index = nextIndex,
                    label = nextLabel,
                    open = updatedLast.close,
                    high = updatedLast.close + 0.18,
                    low = updatedLast.close - 0.18,
                    close = updatedLast.close,
                    volume = 420.0
                )
            )
            if (mutable.size > 68) {
                mutable.removeAt(0)
            }
        } else {
            mutable[mutable.lastIndex] = updatedLast
        }
        return mutable
    }

    fun seedMacroDrivers(): List<MacroDriver> = listOf(
        MacroDriver(
            id = "rates",
            category = MacroCategory.INTEREST_RATES,
            headline = "Fed signals data-dependent pause; 25bp cut priced at 64%",
            metricValue = "4.25% · -25bp",
            impactScore = 0.72f,
            volatilityWeight = 0.92f,
            updatedAgo = "2m ago",
            aiCommentary = "Lower forward policy rates reduce the opportunity cost of holding non-yielding bullion, supporting steady dip buying above key swing lows."
        ),
        MacroDriver(
            id = "inflation",
            category = MacroCategory.INFLATION,
            headline = "Core PCE prints sticky at 2.8% YoY above consensus",
            metricValue = "2.8% YoY",
            impactScore = 0.54f,
            volatilityWeight = 0.84f,
            updatedAgo = "11m ago",
            aiCommentary = "Persistent services inflation keeps real-asset hedging demand elevated, though hot prints can briefly lift short-end yields."
        ),
        MacroDriver(
            id = "geopolitics",
            category = MacroCategory.GEOPOLITICS,
            headline = "Safe-haven inflows spike on maritime corridor tensions",
            metricValue = "RISK HIGH",
            impactScore = 0.88f,
            volatilityWeight = 0.96f,
            updatedAgo = "4m ago",
            aiCommentary = "Elevated geopolitical risk premiums historically drive sharp upward liquidity sweeps in XAU/USD during London–NY overlap."
        ),
        MacroDriver(
            id = "central_banks",
            category = MacroCategory.CENTRAL_BANKS,
            headline = "EM central banks add +46t net gold reserves this month",
            metricValue = "+46.2t",
            impactScore = 0.65f,
            volatilityWeight = 0.70f,
            updatedAgo = "38m ago",
            aiCommentary = "Structural sovereign reserve diversification continues to anchor institutional floor demand near major multi-week support zones."
        ),
        MacroDriver(
            id = "usd_index",
            category = MacroCategory.USD_INDEX,
            headline = "DXY rebounds off 103.2 support amid month-end flows",
            metricValue = "103.85 +0.28%",
            impactScore = -0.48f,
            volatilityWeight = 0.76f,
            updatedAgo = "6m ago",
            aiCommentary = "Short-term dollar strength acts as a tactical headwind, capping immediate upside breakouts near upper channel resistance."
        ),
        MacroDriver(
            id = "real_yields",
            category = MacroCategory.REAL_YIELDS,
            headline = "US 10Y TIPS real yield ticks higher by +4.2 bps",
            metricValue = "1.94% +4bp",
            impactScore = -0.62f,
            volatilityWeight = 0.80f,
            updatedAgo = "15m ago",
            aiCommentary = "Firmer inflation-adjusted Treasury yields exert moderate valuation pressure on gold; watch for rejection if yields fade."
        )
    )

    fun jitterMacroDrivers(drivers: List<MacroDriver>): List<MacroDriver> {
        return drivers.map { driver ->
            val delta = ((random.nextFloat() - 0.5f) * 0.08f)
            val nextScore = (driver.impactScore + delta).coerceIn(-0.98f, 0.98f)
            driver.copy(impactScore = nextScore)
        }
    }
}
