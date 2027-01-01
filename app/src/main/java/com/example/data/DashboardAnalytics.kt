package com.example.data

import androidx.compose.runtime.Immutable

import java.util.Locale
import kotlin.math.abs

@Immutable
data class DashboardSnapshot(
    val technical: AnalysisCard,
    val fundamental: AnalysisCard,
    val hourly: AnalysisCard,
    val buySell: AnalysisCard,
    val aiForecast: AnalysisCard,
    val strategies: List<StrategyCard>,
    val marketPulse: String,
    val sessionBias: String
)

@Immutable
data class AnalysisCard(
    val title: String,
    val bias: String,
    val score: Int,
    val summary: String,
    val bullets: List<String>
)

@Immutable
data class StrategyCard(
    val id: String,
    val name: String,
    val status: String,
    val signal: String,
    val detail: String,
    val active: Boolean
)

object DashboardAnalytics {

    fun build(
        candles: List<Candle>,
        macroDrivers: List<MacroDriver>,
        sp2l: List<Sp2lSetup>,
        ai: AiChartIntelligence?,
        preferPersian: Boolean
    ): DashboardSnapshot {
        val tech = technical(candles, preferPersian)
        val fund = fundamental(macroDrivers, preferPersian)
        val hour = hourly(candles, preferPersian)
        val bs = buySell(candles, sp2l, ai, preferPersian)
        val forecast = aiForecast(candles, ai, macroDrivers, preferPersian)
        val strategies = strategies(candles, sp2l, preferPersian)
        val pulse = if (preferPersian) {
            "قیمت ${fmt(candles.lastOrNull()?.close)} · تغییر سشن ${pct(candles)}"
        } else {
            "Spot ${fmt(candles.lastOrNull()?.close)} · session ${pct(candles)}"
        }
        val session = when {
            tech.score >= 60 && fund.score >= 55 -> if (preferPersian) "سوگیری صعودی سشن" else "Bullish session bias"
            tech.score <= 40 && fund.score <= 45 -> if (preferPersian) "سوگیری نزولی سشن" else "Bearish session bias"
            else -> if (preferPersian) "سشن متعادل / رنج" else "Balanced / range session"
        }
        return DashboardSnapshot(tech, fund, hour, bs, forecast, strategies, pulse, session)
    }

    private fun technical(candles: List<Candle>, fa: Boolean): AnalysisCard {
        if (candles.size < 10) return emptyCard(fa, if (fa) "تکنیکال" else "Technical")
        val closes = candles.map { it.close }
        val ema9 = emaLast(closes, 9)
        val ema21 = emaLast(closes, 21)
        val rsi = rsi(closes, 14)
        val last = closes.last()
        val slope = closes.last() - closes[closes.size - 6]
        val score = ((if (ema9 > ema21) 20 else 0) + (if (slope > 0) 20 else 0) +
            (when {
                rsi in 45.0..65.0 -> 25
                rsi > 70 -> 10
                rsi < 30 -> 15
                else -> 12
            }) + 20).coerceIn(20, 95)
        val bias = when {
            score >= 62 -> if (fa) "صعودی" else "Bullish"
            score <= 40 -> if (fa) "نزولی" else "Bearish"
            else -> if (fa) "خنثی" else "Neutral"
        }
        return AnalysisCard(
            title = if (fa) "تحلیل تکنیکال" else "Technical analysis",
            bias = bias,
            score = score,
            summary = if (fa)
                "EMA9 ${fmt(ema9)} در برابر EMA21 ${fmt(ema21)} · RSI ${rsi.toInt()}"
            else
                "EMA9 ${fmt(ema9)} vs EMA21 ${fmt(ema21)} · RSI ${rsi.toInt()}",
            bullets = if (fa) listOf(
                if (ema9 > ema21) "میانگین کوتاه بالای بلند — مومنتوم مثبت" else "میانگین کوتاه زیر بلند — فشار فروش",
                "RSI روی ${rsi.toInt()} — ${if (rsi > 70) "اشباع خرید" else if (rsi < 30) "اشباع فروش" else "محدوده متعادل"}",
                "شیب ۶ کندل اخیر: ${if (slope >= 0) "مثبت" else "منفی"}"
            ) else listOf(
                if (ema9 > ema21) "Fast EMA above slow — positive momentum" else "Fast EMA below slow — selling pressure",
                "RSI at ${rsi.toInt()} — ${if (rsi > 70) "overbought" else if (rsi < 30) "oversold" else "balanced"}",
                "Last 6-bar slope: ${if (slope >= 0) "up" else "down"}"
            )
        )
    }

    private fun fundamental(drivers: List<MacroDriver>, fa: Boolean): AnalysisCard {
        if (drivers.isEmpty()) return emptyCard(fa, if (fa) "فاندامنتال" else "Fundamental")
        val w = drivers.sumOf { it.volatilityWeight.toDouble() }.toFloat().coerceAtLeast(0.01f)
        val scoreRaw = drivers.sumOf { (it.impactScore * it.volatilityWeight).toDouble() }.toFloat() / w
        val score = ((scoreRaw + 1f) / 2f * 100).toInt().coerceIn(15, 95)
        val bias = when {
            scoreRaw > 0.2f -> if (fa) "حمایتی برای طلا" else "Gold supportive"
            scoreRaw < -0.2f -> if (fa) "فشار روی طلا" else "Gold headwind"
            else -> if (fa) "مختلط" else "Mixed"
        }
        val top = drivers.sortedByDescending { abs(it.impactScore) }.take(3)
        return AnalysisCard(
            title = if (fa) "تحلیل فاندامنتال" else "Fundamental analysis",
            bias = bias,
            score = score,
            summary = if (fa) "امتیاز ترکیبی ماکرو ${"%.2f".format(Locale.US, scoreRaw)}"
            else "Composite macro score ${"%.2f".format(Locale.US, scoreRaw)}",
            bullets = top.map {
                "${it.category.shortLabel}: ${it.headline.take(64)}"
            }
        )
    }

    private fun hourly(candles: List<Candle>, fa: Boolean): AnalysisCard {
        val slice = candles.takeLast(12)
        if (slice.size < 4) return emptyCard(fa, if (fa) "تحلیل ۱ ساعته" else "1H candle analysis")
        val up = slice.count { it.isBullish }
        val down = slice.size - up
        val range = slice.maxOf { it.high } - slice.minOf { it.low }
        val body = slice.map { abs(it.close - it.open) }.average()
        val score = (40 + (up - down) * 6 + if (slice.last().isBullish) 10 else 0).coerceIn(20, 90)
        val bias = when {
            up > down + 2 -> if (fa) "کندل‌های صعودی غالب" else "Bullish candle dominance"
            down > up + 2 -> if (fa) "کندل‌های نزولی غالب" else "Bearish candle dominance"
            else -> if (fa) "نوسان متعادل" else "Balanced oscillation"
        }
        return AnalysisCard(
            title = if (fa) "تحلیل ۱ ساعته کندل‌ها" else "1H candle analysis",
            bias = bias,
            score = score,
            summary = if (fa) "در ۱۲ کندل اخیر: $up سبز / $down قرمز · رنج ${fmt(range)}"
            else "Last 12 bars: $up up / $down down · range ${fmt(range)}",
            bullets = if (fa) listOf(
                "میانگین بدنه: ${fmt(body)}",
                "آخرین کندل: ${if (slice.last().isBullish) "صعودی" else "نزولی"}",
                "نوسان نسبی: ${if (range > body * 6) "بالا" else "متوسط"}"
            ) else listOf(
                "Avg body: ${fmt(body)}",
                "Last candle: ${if (slice.last().isBullish) "bullish" else "bearish"}",
                "Relative volatility: ${if (range > body * 6) "elevated" else "moderate"}"
            )
        )
    }

    private fun buySell(
        candles: List<Candle>,
        sp2l: List<Sp2lSetup>,
        ai: AiChartIntelligence?,
        fa: Boolean
    ): AnalysisCard {
        val last = candles.lastOrNull()?.close ?: 0.0
        val activeLong = sp2l.any { it.side == Sp2lSide.LONG && it.phase == Sp2lPhase.ACTIVE }
        val activeShort = sp2l.any { it.side == Sp2lSide.SHORT && it.phase == Sp2lPhase.ACTIVE }
        val aiBull = ai?.bias?.contains("BULL", true) == true || ai?.bias?.contains("صعود") == true
        val aiBear = ai?.bias?.contains("BEAR", true) == true || ai?.bias?.contains("نزول") == true
        val score = when {
            activeLong || aiBull -> 72
            activeShort || aiBear -> 28
            else -> 50
        }
        val signal = when {
            activeLong -> if (fa) "سیگنال خرید (SP2L)" else "BUY signal (SP2L)"
            activeShort -> if (fa) "سیگنال فروش (SP2L)" else "SELL signal (SP2L)"
            aiBull -> if (fa) "تمایل خرید AI" else "AI lean BUY"
            aiBear -> if (fa) "تمایل فروش AI" else "AI lean SELL"
            else -> if (fa) "بدون سیگنال قطعی" else "No hard signal"
        }
        return AnalysisCard(
            title = if (fa) "تحلیل خرید / فروش" else "Buy / Sell analysis",
            bias = signal,
            score = score,
            summary = if (fa) "قیمت مرجع ${fmt(last)}" else "Reference price ${fmt(last)}",
            bullets = if (fa) listOf(
                "ستاپ SP2L فعال: ${sp2l.count { it.phase == Sp2lPhase.ACTIVE }}",
                "در انتظار پولبک: ${sp2l.count { it.phase == Sp2lPhase.WAITING_PULLBACK }}",
                ai?.trendNote ?: "تحلیل AI در دسترس نیست"
            ) else listOf(
                "Active SP2L setups: ${sp2l.count { it.phase == Sp2lPhase.ACTIVE }}",
                "Waiting pullback: ${sp2l.count { it.phase == Sp2lPhase.WAITING_PULLBACK }}",
                ai?.trendNote ?: "AI note unavailable"
            )
        )
    }

    private fun aiForecast(
        candles: List<Candle>,
        ai: AiChartIntelligence?,
        drivers: List<MacroDriver>,
        fa: Boolean
    ): AnalysisCard {
        val conf = ai?.confidencePercent ?: 55
        val bias = ai?.bias ?: if (fa) "نامشخص" else "Unclear"
        val macro = drivers.map { it.impactScore }.average().toFloat()
        return AnalysisCard(
            title = if (fa) "پیش‌بینی روند با هوش مصنوعی" else "AI trend forecast",
            bias = bias,
            score = conf,
            summary = ai?.summary?.take(160)
                ?: if (fa) "موتور AI در حال جمع‌آوری ساختار است." else "AI engine gathering structure.",
            bullets = listOf(
                ai?.trendNote ?: if (fa) "—" else "—",
                if (fa) "ماکرو: ${"%.2f".format(Locale.US, macro)}" else "Macro: ${"%.2f".format(Locale.US, macro)}",
                if (fa) "حمایت ${ai?.supportLabel ?: "—"} · مقاومت ${ai?.resistanceLabel ?: "—"}"
                else "Support ${ai?.supportLabel ?: "—"} · Resistance ${ai?.resistanceLabel ?: "—"}"
            )
        )
    }

    private fun strategies(candles: List<Candle>, sp2l: List<Sp2lSetup>, fa: Boolean): List<StrategyCard> {
        val closes = candles.map { it.close }
        val ema9 = if (closes.size > 10) emaLast(closes, 9) else 0.0
        val ema21 = if (closes.size > 22) emaLast(closes, 21) else 0.0
        val rsi = if (closes.size > 15) rsi(closes, 14) else 50.0
        val last = closes.lastOrNull() ?: 0.0
        val hi = candles.takeLast(20).maxOfOrNull { it.high } ?: last
        val lo = candles.takeLast(20).minOfOrNull { it.low } ?: last

        val sp2lActive = sp2l.firstOrNull { it.phase == Sp2lPhase.ACTIVE || it.phase == Sp2lPhase.ENTRY_ARMED }
        val list = mutableListOf<StrategyCard>()
        list += StrategyCard(
            id = "sp2l",
            name = "SP2L",
            status = if (sp2lActive != null) (if (fa) "فعال" else "Active") else (if (fa) "مانیتور" else "Watching"),
            signal = when {
                sp2lActive?.side == Sp2lSide.LONG -> if (fa) "خرید" else "BUY"
                sp2lActive?.side == Sp2lSide.SHORT -> if (fa) "فروش" else "SELL"
                else -> if (fa) "—" else "—"
            },
            detail = sp2lActive?.note ?: if (fa) "در جستجوی اسپایک و P-Gap" else "Scanning spike + P-Gap",
            active = sp2lActive != null
        )
        list += StrategyCard(
            id = "ema_cross",
            name = if (fa) "تقاطع EMA" else "EMA cross",
            status = if (ema9 > ema21) (if (fa) "طلایی" else "Golden") else (if (fa) "مرگ" else "Death"),
            signal = if (ema9 > ema21) (if (fa) "خرید" else "BUY") else (if (fa) "فروش" else "SELL"),
            detail = if (fa) "EMA9 ${fmt(ema9)} / EMA21 ${fmt(ema21)}" else "EMA9 ${fmt(ema9)} / EMA21 ${fmt(ema21)}",
            active = abs(ema9 - ema21) / last.coerceAtLeast(1.0) < 0.004
        )
        list += StrategyCard(
            id = "rsi_rev",
            name = if (fa) "بازگشت RSI" else "RSI reversal",
            status = when {
                rsi < 30 -> if (fa) "اشباع فروش" else "Oversold"
                rsi > 70 -> if (fa) "اشباع خرید" else "Overbought"
                else -> if (fa) "خنثی" else "Neutral"
            },
            signal = when {
                rsi < 30 -> if (fa) "خرید" else "BUY"
                rsi > 70 -> if (fa) "فروش" else "SELL"
                else -> "—"
            },
            detail = "RSI ${rsi.toInt()}",
            active = rsi < 30 || rsi > 70
        )
        list += StrategyCard(
            id = "sr_break",
            name = if (fa) "شکست حمایت/مقاومت" else "S/R breakout",
            status = when {
                last > hi * 0.998 -> if (fa) "نزدیک مقاومت" else "Near resistance"
                last < lo * 1.002 -> if (fa) "نزدیک حمایت" else "Near support"
                else -> if (fa) "میانه رنج" else "Mid-range"
            },
            signal = when {
                last >= hi -> if (fa) "خرید شکست" else "BUY break"
                last <= lo -> if (fa) "فروش شکست" else "SELL break"
                else -> "—"
            },
            detail = if (fa) "سقف ${fmt(hi)} · کف ${fmt(lo)}" else "High ${fmt(hi)} · Low ${fmt(lo)}",
            active = last >= hi || last <= lo
        )
        list += StrategyCard(
            id = "pullback",
            name = if (fa) "پولبک روند" else "Trend pullback",
            status = if (ema9 > ema21 && last < ema9) (if (fa) "پولبک صعودی" else "Bull pullback")
            else if (ema9 < ema21 && last > ema9) (if (fa) "پولبک نزولی" else "Bear pullback")
            else (if (fa) "بدون ستاپ" else "No setup"),
            signal = if (ema9 > ema21 && last < ema9) (if (fa) "خرید" else "BUY")
            else if (ema9 < ema21 && last > ema9) (if (fa) "فروش" else "SELL") else "—",
            detail = if (fa) "قیمت نسبت به EMA9" else "Price vs EMA9",
            active = (ema9 > ema21 && last < ema9) || (ema9 < ema21 && last > ema9)
        )
        return list
    }

    private fun emptyCard(fa: Boolean, title: String) = AnalysisCard(
        title = title,
        bias = if (fa) "در انتظار داده" else "Awaiting data",
        score = 50,
        summary = if (fa) "کندل کافی نیست." else "Not enough candles.",
        bullets = emptyList()
    )

    private fun emaLast(values: List<Double>, period: Int): Double {
        val k = 2.0 / (period + 1)
        var prev = values.first()
        for (i in 1 until values.size) prev = values[i] * k + prev * (1 - k)
        return prev
    }

    private fun rsi(closes: List<Double>, period: Int): Double {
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

    private fun fmt(v: Double?) =
        if (v == null) "—" else String.format(Locale.US, "$%,.2f", v)

    private fun pct(candles: List<Candle>): String {
        if (candles.size < 2) return "—"
        val a = candles.first().open
        val b = candles.last().close
        val p = if (a != 0.0) ((b - a) / a) * 100 else 0.0
        return String.format(Locale.US, "%+.2f%%", p)
    }
}
