package com.example.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * SP2L (Spike – 2 Leg – Level) detector — Poursamadi-style price action.
 *
 * Bullish 3-candle core:
 * 1) Base candle closes bullish
 * 2) Spike: bullish, body >= 1.5× both neighbors, body >= 65% of range
 * 3) Confirm: open & close above spike; low > base high  → P-Gap
 * Then wait for first candle that makes a lower low than previous → entry at prior low
 * SL under base low; TP1=1R, TP2=2R
 *
 * Bearish is the mirror image.
 */
object Sp2lDetector {

    private const val MIN_BODY_RATIO = 0.65
    private const val MIN_SPIKE_MULT = 1.5

    fun detect(candles: List<Candle>, preferPersian: Boolean = false): List<Sp2lSetup> {
        if (candles.size < 8) return emptyList()
        val setups = ArrayList<Sp2lSetup>()
        // Scan recent bars only for performance / relevance
        val start = max(2, candles.size - 48)
        for (i in start until candles.size - 1) {
            detectBullAt(candles, i, preferPersian)?.let { setups.add(it) }
            detectBearAt(candles, i, preferPersian)?.let { setups.add(it) }
        }
        // Keep newest / highest quality first
        return setups
            .sortedByDescending { it.spikeIndex * 10 + it.spikeMultiple }
            .distinctBy { "${it.side}-${it.spikeIndex}" }
            .take(4)
    }

    private fun body(c: Candle) = abs(c.close - c.open)
    private fun range(c: Candle) = (c.high - c.low).coerceAtLeast(1e-9)
    private fun bodyRatio(c: Candle) = body(c) / range(c)

    private fun detectBullAt(candles: List<Candle>, spikeIdx: Int, fa: Boolean): Sp2lSetup? {
        if (spikeIdx < 1 || spikeIdx >= candles.lastIndex) return null
        val base = candles[spikeIdx - 1]
        val spike = candles[spikeIdx]
        val conf = candles[spikeIdx + 1]

        if (!base.isBullish || !spike.isBullish) return null
        if (bodyRatio(spike) < MIN_BODY_RATIO) return null
        val leftBody = body(base)
        val rightBody = body(conf)
        val spikeBody = body(spike)
        val mult = spikeBody / max(leftBody, 1e-9)
        val multRight = spikeBody / max(rightBody, 1e-9)
        if (mult < MIN_SPIKE_MULT || multRight < MIN_SPIKE_MULT * 0.85) return null

        // P-Gap: confirm low above base high
        if (conf.low <= base.high) return null
        if (conf.open < spike.close * 0.999 && conf.close < spike.open) return null

        val pGapBottom = base.high
        val pGapTop = conf.low
        val stop = base.low

        // After confirm, look for first pullback trigger
        var entry: Double? = null
        var phase = Sp2lPhase.PATTERN_FORMED
        var entryIdx = -1
        for (j in spikeIdx + 2 until candles.size) {
            val cur = candles[j]
            val prev = candles[j - 1]
            if (cur.low < prev.low) {
                entry = prev.low
                entryIdx = j
                phase = Sp2lPhase.ENTRY_ARMED
                break
            }
        }
        if (entry == null && candles.size > spikeIdx + 2) {
            phase = Sp2lPhase.WAITING_PULLBACK
        }

        val risk = entry?.let { it - stop }?.takeIf { it > 0 }
        val tp1 = if (entry != null && risk != null) entry + risk else null
        val tp2 = if (entry != null && risk != null) entry + 2 * risk else null
        if (entry != null && risk != null) phase = Sp2lPhase.ACTIVE

        val note = if (fa) {
            when (phase) {
                Sp2lPhase.PATTERN_FORMED -> "الگوی اسپایک صعودی + P-Gap شناسایی شد"
                Sp2lPhase.WAITING_PULLBACK -> "منتظر اولین اصلاح برای ورود لیمیت"
                Sp2lPhase.ENTRY_ARMED, Sp2lPhase.ACTIVE ->
                    "ورود ${fmt(entry!!)} · حدضرر ${fmt(stop)} · هدف۱ ${fmt(tp1)}"
            }
        } else {
            when (phase) {
                Sp2lPhase.PATTERN_FORMED -> "Bullish spike + P-Gap formed"
                Sp2lPhase.WAITING_PULLBACK -> "Waiting first pullback for limit entry"
                Sp2lPhase.ENTRY_ARMED, Sp2lPhase.ACTIVE ->
                    "Entry ${fmt(entry!!)} · SL ${fmt(stop)} · TP1 ${fmt(tp1)}"
            }
        }

        return Sp2lSetup(
            id = "sp2l-long-$spikeIdx",
            side = Sp2lSide.LONG,
            phase = phase,
            baseIndex = spikeIdx - 1,
            spikeIndex = spikeIdx,
            confirmIndex = spikeIdx + 1,
            baseHigh = base.high,
            baseLow = base.low,
            spikeHigh = spike.high,
            spikeLow = spike.low,
            pGapTop = pGapTop,
            pGapBottom = pGapBottom,
            entryPrice = entry,
            stopLoss = stop,
            takeProfit1 = tp1,
            takeProfit2 = tp2,
            risk = risk ?: (spike.high - stop),
            bodyRatio = bodyRatio(spike),
            spikeMultiple = min(mult, multRight),
            note = note
        )
    }

    private fun detectBearAt(candles: List<Candle>, spikeIdx: Int, fa: Boolean): Sp2lSetup? {
        if (spikeIdx < 1 || spikeIdx >= candles.lastIndex) return null
        val base = candles[spikeIdx - 1]
        val spike = candles[spikeIdx]
        val conf = candles[spikeIdx + 1]

        if (base.isBullish || spike.isBullish) return null
        if (bodyRatio(spike) < MIN_BODY_RATIO) return null
        val leftBody = body(base)
        val rightBody = body(conf)
        val spikeBody = body(spike)
        val mult = spikeBody / max(leftBody, 1e-9)
        val multRight = spikeBody / max(rightBody, 1e-9)
        if (mult < MIN_SPIKE_MULT || multRight < MIN_SPIKE_MULT * 0.85) return null

        // Bearish P-Gap: confirm high below base low
        if (conf.high >= base.low) return null

        val pGapTop = base.low
        val pGapBottom = conf.high
        val stop = base.high

        var entry: Double? = null
        var phase = Sp2lPhase.PATTERN_FORMED
        for (j in spikeIdx + 2 until candles.size) {
            val cur = candles[j]
            val prev = candles[j - 1]
            if (cur.high > prev.high) {
                entry = prev.high
                phase = Sp2lPhase.ENTRY_ARMED
                break
            }
        }
        if (entry == null && candles.size > spikeIdx + 2) {
            phase = Sp2lPhase.WAITING_PULLBACK
        }

        val risk = entry?.let { stop - it }?.takeIf { it > 0 }
        val tp1 = if (entry != null && risk != null) entry - risk else null
        val tp2 = if (entry != null && risk != null) entry - 2 * risk else null
        if (entry != null && risk != null) phase = Sp2lPhase.ACTIVE

        val note = if (fa) {
            when (phase) {
                Sp2lPhase.PATTERN_FORMED -> "الگوی اسپایک نزولی + P-Gap شناسایی شد"
                Sp2lPhase.WAITING_PULLBACK -> "منتظر اولین اصلاح برای ورود فروش"
                Sp2lPhase.ENTRY_ARMED, Sp2lPhase.ACTIVE ->
                    "ورود ${fmt(entry!!)} · حدضرر ${fmt(stop)} · هدف۱ ${fmt(tp1)}"
            }
        } else {
            when (phase) {
                Sp2lPhase.PATTERN_FORMED -> "Bearish spike + P-Gap formed"
                Sp2lPhase.WAITING_PULLBACK -> "Waiting first pullback for short entry"
                Sp2lPhase.ENTRY_ARMED, Sp2lPhase.ACTIVE ->
                    "Entry ${fmt(entry!!)} · SL ${fmt(stop)} · TP1 ${fmt(tp1)}"
            }
        }

        return Sp2lSetup(
            id = "sp2l-short-$spikeIdx",
            side = Sp2lSide.SHORT,
            phase = phase,
            baseIndex = spikeIdx - 1,
            spikeIndex = spikeIdx,
            confirmIndex = spikeIdx + 1,
            baseHigh = base.high,
            baseLow = base.low,
            spikeHigh = spike.high,
            spikeLow = spike.low,
            pGapTop = pGapTop,
            pGapBottom = pGapBottom,
            entryPrice = entry,
            stopLoss = stop,
            takeProfit1 = tp1,
            takeProfit2 = tp2,
            risk = risk ?: (stop - spike.low),
            bodyRatio = bodyRatio(spike),
            spikeMultiple = min(mult, multRight),
            note = note
        )
    }

    private fun fmt(v: Double?) =
        if (v == null) "—" else String.format(Locale.US, "$%,.2f", v)
}
