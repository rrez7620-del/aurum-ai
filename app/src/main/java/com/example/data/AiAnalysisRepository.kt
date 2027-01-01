package com.example.data

import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Unified AI repository interface for Aurum AI market intelligence.
 */
interface AiRepository {
    suspend fun analyzeChart(
        candles: List<Candle>,
        timeframe: Timeframe,
        macroDrivers: List<MacroDriver>,
        preferPersian: Boolean = false
    ): AiChartIntelligence
}

/**
 * Local structure + momentum engine.
 * Produces actionable trend bias, S/R zones, trend lines and bilingual commentary.
 */
class PlaceholderAiRepository : AiRepository {

    override suspend fun analyzeChart(
        candles: List<Candle>,
        timeframe: Timeframe,
        macroDrivers: List<MacroDriver>,
        preferPersian: Boolean
    ): AiChartIntelligence {
        delay(220)

        if (candles.size < 12) {
            return AiChartIntelligence(
                bias = if (preferPersian) "خنثی" else "NEUTRAL",
                confidencePercent = 50,
                summary = if (preferPersian)
                    "تاریخچه کندل کافی برای تشخیص ساختار نیست."
                else
                    "Insufficient candle history for structure detection.",
                trendNote = if (preferPersian) "در انتظار تشکیل بار بیشتر." else "Awaiting bar formation.",
                resistanceLabel = "R1 —",
                supportLabel = "S1 —",
                trendLines = emptyList(),
                zones = emptyList(),
                isSamplePreview = false
            )
        }

        val closes = candles.map { it.close }
        val highs = candles.map { it.high }
        val lows = candles.map { it.low }
        val lastIndex = candles.lastIndex
        val last = candles.last()

        // --- Momentum / structure metrics ---
        val emaFast = ema(closes, 9)
        val emaSlow = ema(closes, 21)
        val emaFastNow = emaFast.last()
        val emaSlowNow = emaSlow.last()
        val emaFastPrev = emaFast.getOrElse(emaFast.size - 4) { emaFastNow }
        val slopeEma = emaFastNow - emaFastPrev

        val lookback = min(28, candles.size)
        val recent = candles.takeLast(lookback)
        val swingHigh = recent.maxBy { it.high }
        val swingLow = recent.minBy { it.low }
        val range = (swingHigh.high - swingLow.low).coerceAtLeast(0.5)

        val rsi = rsi(closes, 14)
        val avgMacro = if (macroDrivers.isNotEmpty()) {
            macroDrivers.map { it.impactScore * it.volatilityWeight }.sum() /
                macroDrivers.map { it.volatilityWeight }.sum().coerceAtLeast(0.01f)
        } else 0f

        val higherLows = countHigherLows(lows.takeLast(16))
        val lowerHighs = countLowerHighs(highs.takeLast(16))

        val bullScore =
            (if (emaFastNow > emaSlowNow) 1.2 else -1.0) +
                (if (slopeEma > 0) 0.8 else -0.6) +
                (if (rsi in 48.0..68.0) 0.5 else if (rsi > 70) -0.2 else if (rsi < 35) 0.3 else 0.0) +
                (higherLows * 0.35) - (lowerHighs * 0.35) +
                (avgMacro * 1.4)

        val isBullish = bullScore >= 0.55
        val isBearish = bullScore <= -0.55
        val confidence = (58 + abs(bullScore) * 12 + abs(avgMacro) * 10)
            .toInt()
            .coerceIn(55, 92)

        // Trend lines from swing anchors
        val anchorStart = (candles.size * 0.18).toInt().coerceAtLeast(2)
        val anchorMid = (candles.size * 0.55).toInt().coerceAtLeast(anchorStart + 4)
        val earlyLow = candles.subList(anchorStart, anchorMid).minBy { it.low }
        val lateLow = candles.subList(anchorMid, candles.size).minBy { it.low }
        val earlyHigh = candles.subList(anchorStart, lastIndex).maxBy { it.high }
        val lateHigh = candles.subList((candles.size * 0.58).toInt(), candles.size).maxBy { it.high }

        val idx1 = candles.indexOf(earlyLow)
        val idx2 = candles.indexOf(lateLow).coerceAtLeast(idx1 + 5)
        val slope = (lateLow.low - earlyLow.low) / (idx2 - idx1).coerceAtLeast(1)
        val projectedSupport = lateLow.low + slope * (lastIndex - idx2 + 2)

        val highIdx1 = candles.indexOf(earlyHigh)
        val highIdx2 = candles.indexOf(lateHigh).coerceAtLeast(highIdx1 + 4)
        val resSlope = (lateHigh.high - earlyHigh.high) / (highIdx2 - highIdx1).coerceAtLeast(1)
        val projectedRes = lateHigh.high + resSlope * (lastIndex - highIdx2 + 2)

        val zoneThickness = (range * 0.12).coerceIn(2.0, 18.0)
        val supportBottom = swingLow.low
        val supportTop = swingLow.low + zoneThickness
        val resistanceTop = swingHigh.high
        val resistanceBottom = swingHigh.high - zoneThickness

        val resFormatted = String.format(Locale.US, "$%,.2f", resistanceTop)
        val supFormatted = String.format(Locale.US, "$%,.2f", supportBottom)

        val bias = when {
            isBullish -> if (preferPersian) "تمایل صعودی" else "BULLISH BIAS"
            isBearish -> if (preferPersian) "تمایل نزولی" else "BEARISH BIAS"
            else -> if (preferPersian) "محدوده احتیاطی" else "CAUTIOUS RANGE"
        }

        val summary = if (preferPersian) {
            when {
                isBullish ->
                    "ساختار ${timeframe.label} با کف‌های بالاتر و میانگین‌های صعودی هم‌راستا است. ماکرو با امتیاز ${"%.2f".format(Locale.US, avgMacro)} از طلا حمایت می‌کند. شکست بالای $resFormatted تأیید مومنتوم است."
                isBearish ->
                    "فشار فروش در ${timeframe.label} دیده می‌شود؛ سقف‌های پایین‌تر و ماکرو ضعیف‌تر. حفظ $supFormatted حیاتی است؛ از دست رفتن آن مسیر نزولی را باز می‌کند."
                else ->
                    "قیمت بین $supFormatted و $resFormatted فشرده شده. RSI≈${rsi.toInt()} و امتیاز ماکرو ${"%.2f".format(Locale.US, avgMacro)}؛ تا شکست واضح، معاملات کوتاه‌مدت ترجیح داده شود."
            }
        } else {
            when {
                isBullish ->
                    "${timeframe.label} structure prints higher lows with rising EMAs. Macro score ${"%.2f".format(Locale.US, avgMacro)} supports gold. A clean break above $resFormatted confirms momentum continuation."
                isBearish ->
                    "Selling pressure on ${timeframe.label}: lower highs and softer macro. Holding $supFormatted is critical; a break opens downside liquidity."
                else ->
                    "Price is compressing between $supFormatted and $resFormatted. RSI≈${rsi.toInt()}, macro ${"%.2f".format(Locale.US, avgMacro)}. Prefer tactical range trades until a decisive break."
            }
        }

        val trendNote = if (preferPersian) {
            when {
                isBullish -> "کانال صعودی فعال · خرید در اصلاح منطقی است"
                isBearish -> "ساختار ضعیف · حد ضرر فشرده توصیه می‌شود"
                else -> "نوسان در رنج · منتظر شکست بمانید"
            }
        } else {
            when {
                isBullish -> "Rising structure intact · dips are preferred entries"
                isBearish -> "Soft structure · keep stops tight"
                else -> "Range-bound · wait for breakout confirmation"
            }
        }

        val trendLines = listOf(
            TrendLine(
                id = "ai_support_trend",
                label = if (preferPersian) "حمایت صعودی AI" else "AI Ascending Support",
                startIndex = idx1,
                startPrice = earlyLow.low,
                endIndex = lastIndex,
                endPrice = projectedSupport,
                slopeType = TrendSlopeType.ASCENDING_SUPPORT,
                confidence = confidence
            ),
            TrendLine(
                id = "ai_resistance_channel",
                label = if (preferPersian) "کانال مقاومت AI" else "AI Upper Channel",
                startIndex = highIdx1,
                startPrice = earlyHigh.high,
                endIndex = lastIndex,
                endPrice = projectedRes,
                slopeType = TrendSlopeType.CHANNEL_RESISTANCE,
                confidence = (confidence - 5).coerceAtLeast(50)
            )
        )

        val zones = listOf(
            PriceZone(
                id = "zone_r1",
                label = if (preferPersian) "مقاومت R1 $resFormatted" else "R1 SUPPLY $resFormatted",
                topPrice = resistanceTop,
                bottomPrice = resistanceBottom,
                isSupport = false,
                strengthPercent = (72 + if (isBearish) 10 else 3)
            ),
            PriceZone(
                id = "zone_s1",
                label = if (preferPersian) "حمایت S1 $supFormatted" else "S1 DEMAND $supFormatted",
                topPrice = supportTop,
                bottomPrice = supportBottom,
                isSupport = true,
                strengthPercent = (74 + if (isBullish) 10 else 2)
            )
        )

        return AiChartIntelligence(
            bias = bias,
            confidencePercent = confidence,
            summary = summary,
            trendNote = trendNote,
            resistanceLabel = if (preferPersian) "مقاومت $resFormatted" else "R1 $resFormatted",
            supportLabel = if (preferPersian) "حمایت $supFormatted" else "S1 $supFormatted",
            trendLines = trendLines,
            zones = zones,
            isSamplePreview = false
        )
    }

    private fun ema(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1)
        val out = ArrayList<Double>(values.size)
        var prev = values.first()
        out.add(prev)
        for (i in 1 until values.size) {
            prev = values[i] * k + prev * (1 - k)
            out.add(prev)
        }
        return out
    }

    private fun rsi(closes: List<Double>, period: Int = 14): Double {
        if (closes.size < period + 1) return 50.0
        var gain = 0.0
        var loss = 0.0
        for (i in closes.size - period until closes.size) {
            val d = closes[i] - closes[i - 1]
            if (d >= 0) gain += d else loss -= d
        }
        if (loss == 0.0) return 100.0
        val rs = gain / loss
        return 100.0 - (100.0 / (1.0 + rs))
    }

    private fun countHigherLows(lows: List<Double>): Int {
        var c = 0
        for (i in 1 until lows.size) if (lows[i] > lows[i - 1]) c++
        return c
    }

    private fun countLowerHighs(highs: List<Double>): Int {
        var c = 0
        for (i in 1 until highs.size) if (highs[i] < highs[i - 1]) c++
        return c
    }
}
