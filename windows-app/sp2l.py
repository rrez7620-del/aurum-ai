"""SP2L (Spike–2Leg–Level) detector — Poursamadi-style price action."""
from __future__ import annotations
from dataclasses import dataclass
from enum import Enum
from typing import List, Optional


class Side(str, Enum):
    LONG = "LONG"
    SHORT = "SHORT"


class Phase(str, Enum):
    PATTERN_FORMED = "PATTERN_FORMED"
    WAITING_PULLBACK = "WAITING_PULLBACK"
    ENTRY_ARMED = "ENTRY_ARMED"
    ACTIVE = "ACTIVE"


@dataclass
class Candle:
    index: int
    open: float
    high: float
    low: float
    close: float
    volume: float = 0.0

    @property
    def bullish(self) -> bool:
        return self.close >= self.open

    @property
    def body(self) -> float:
        return abs(self.close - self.open)

    @property
    def range(self) -> float:
        return max(self.high - self.low, 1e-9)

    @property
    def body_ratio(self) -> float:
        return self.body / self.range


@dataclass
class Sp2lSetup:
    id: str
    side: Side
    phase: Phase
    base_index: int
    spike_index: int
    confirm_index: int
    entry: Optional[float]
    stop: float
    tp1: Optional[float]
    tp2: Optional[float]
    p_gap_top: float
    p_gap_bottom: float
    note: str
    spike_multiple: float


MIN_BODY_RATIO = 0.65
MIN_SPIKE_MULT = 1.5


def detect(candles: List[Candle]) -> List[Sp2lSetup]:
    if len(candles) < 8:
        return []
    out: List[Sp2lSetup] = []
    start = max(2, len(candles) - 48)
    for i in range(start, len(candles) - 1):
        b = _bull(candles, i)
        if b:
            out.append(b)
        s = _bear(candles, i)
        if s:
            out.append(s)
    # unique by side+spike
    seen = set()
    uniq = []
    for s in sorted(out, key=lambda x: (x.spike_index, x.spike_multiple), reverse=True):
        k = f"{s.side}-{s.spike_index}"
        if k not in seen:
            seen.add(k)
            uniq.append(s)
    return uniq[:4]


def _bull(c: List[Candle], spike_idx: int) -> Optional[Sp2lSetup]:
    base, spike, conf = c[spike_idx - 1], c[spike_idx], c[spike_idx + 1]
    if not base.bullish or not spike.bullish:
        return None
    if spike.body_ratio < MIN_BODY_RATIO:
        return None
    mult = spike.body / max(base.body, 1e-9)
    mult_r = spike.body / max(conf.body, 1e-9)
    if mult < MIN_SPIKE_MULT or mult_r < MIN_SPIKE_MULT * 0.85:
        return None
    if conf.low <= base.high:
        return None
    stop = base.low
    entry = None
    phase = Phase.PATTERN_FORMED
    for j in range(spike_idx + 2, len(c)):
        if c[j].low < c[j - 1].low:
            entry = c[j - 1].low
            phase = Phase.ENTRY_ARMED
            break
    if entry is None and len(c) > spike_idx + 2:
        phase = Phase.WAITING_PULLBACK
    risk = (entry - stop) if entry and entry > stop else None
    tp1 = entry + risk if entry and risk else None
    tp2 = entry + 2 * risk if entry and risk else None
    if entry and risk:
        phase = Phase.ACTIVE
    note = f"LONG entry={entry} SL={stop:.2f} TP1={tp1}"
    return Sp2lSetup(
        id=f"long-{spike_idx}",
        side=Side.LONG,
        phase=phase,
        base_index=spike_idx - 1,
        spike_index=spike_idx,
        confirm_index=spike_idx + 1,
        entry=entry,
        stop=stop,
        tp1=tp1,
        tp2=tp2,
        p_gap_top=conf.low,
        p_gap_bottom=base.high,
        note=note,
        spike_multiple=min(mult, mult_r),
    )


def _bear(c: List[Candle], spike_idx: int) -> Optional[Sp2lSetup]:
    base, spike, conf = c[spike_idx - 1], c[spike_idx], c[spike_idx + 1]
    if base.bullish or spike.bullish:
        return None
    if spike.body_ratio < MIN_BODY_RATIO:
        return None
    mult = spike.body / max(base.body, 1e-9)
    mult_r = spike.body / max(conf.body, 1e-9)
    if mult < MIN_SPIKE_MULT or mult_r < MIN_SPIKE_MULT * 0.85:
        return None
    if conf.high >= base.low:
        return None
    stop = base.high
    entry = None
    phase = Phase.PATTERN_FORMED
    for j in range(spike_idx + 2, len(c)):
        if c[j].high > c[j - 1].high:
            entry = c[j - 1].high
            phase = Phase.ENTRY_ARMED
            break
    if entry is None and len(c) > spike_idx + 2:
        phase = Phase.WAITING_PULLBACK
    risk = (stop - entry) if entry and stop > entry else None
    tp1 = entry - risk if entry and risk else None
    tp2 = entry - 2 * risk if entry and risk else None
    if entry and risk:
        phase = Phase.ACTIVE
    note = f"SHORT entry={entry} SL={stop:.2f} TP1={tp1}"
    return Sp2lSetup(
        id=f"short-{spike_idx}",
        side=Side.SHORT,
        phase=phase,
        base_index=spike_idx - 1,
        spike_index=spike_idx,
        confirm_index=spike_idx + 1,
        entry=entry,
        stop=stop,
        tp1=tp1,
        tp2=tp2,
        p_gap_top=base.low,
        p_gap_bottom=conf.high,
        note=note,
        spike_multiple=min(mult, mult_r),
    )
