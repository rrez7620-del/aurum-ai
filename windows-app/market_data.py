"""Live gold (GC=F) OHLCV from Yahoo Finance — no API key."""
from __future__ import annotations
import time
from typing import List, Tuple
import requests
from sp2l import Candle

SESSION = requests.Session()
SESSION.headers.update({"User-Agent": "Mozilla/5.0 (compatible; AurumDesktop/1.0)"})

INTERVAL_MAP = {
    "5m": ("5m", "5d"),
    "15m": ("15m", "5d"),
    "1h": ("1h", "1mo"),
    "4h": ("1h", "3mo"),
    "1d": ("1d", "6mo"),
}


def fetch_gold(interval_key: str = "1h", count: int = 80) -> Tuple[List[Candle], float, str]:
    interval, range_ = INTERVAL_MAP.get(interval_key, ("1h", "1mo"))
    url = f"https://query1.finance.yahoo.com/v8/finance/chart/GC=F"
    params = {"interval": interval, "range": range_, "includePrePost": "false"}
    r = SESSION.get(url, params=params, timeout=20)
    r.raise_for_status()
    data = r.json()
    result = data["chart"]["result"][0]
    ts = result.get("timestamp") or []
    q = result["indicators"]["quote"][0]
    opens, highs, lows, closes = q["open"], q["high"], q["low"], q["close"]
    vols = q.get("volume") or [0] * len(ts)
    candles: List[Candle] = []
    for i in range(len(ts)):
        o, h, l, c = opens[i], highs[i], lows[i], closes[i]
        if None in (o, h, l, c):
            continue
        candles.append(Candle(len(candles), float(o), float(h), float(l), float(c), float(vols[i] or 0)))
    if len(candles) > count:
        candles = candles[-count:]
        for i, c in enumerate(candles):
            c.index = i
    if not candles:
        raise RuntimeError("No candles returned")
    price = float(result.get("meta", {}).get("regularMarketPrice") or candles[-1].close)
    return candles, price, "Yahoo Finance · GC=F"


def fetch_news(limit: int = 10) -> list:
    url = "https://query1.finance.yahoo.com/v1/finance/search"
    params = {"q": "gold XAU", "newsCount": limit, "quotesCount": 0}
    try:
        r = SESSION.get(url, params=params, timeout=15)
        r.raise_for_status()
        news = r.json().get("news") or []
        out = []
        for n in news[:limit]:
            out.append({
                "title": n.get("title", ""),
                "publisher": (n.get("publisher") or {}).get("displayName")
                if isinstance(n.get("publisher"), dict)
                else str(n.get("publisher", "Yahoo")),
                "time": n.get("providerPublishTime", 0),
            })
        return out
    except Exception:
        return []
