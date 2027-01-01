"""
Demo account bridge via MetaTrader5 Python package (Windows + MT5 installed).

Install:  pip install MetaTrader5
Requires MetaTrader 5 terminal running and logged into a Demo account.
"""
from __future__ import annotations
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional

try:
    import MetaTrader5 as mt5
    HAS_MT5 = True
except ImportError:
    mt5 = None
    HAS_MT5 = False


@dataclass
class AccountSnapshot:
    connected: bool
    message: str
    login: int = 0
    name: str = ""
    server: str = ""
    balance: float = 0.0
    equity: float = 0.0
    margin: float = 0.0
    free_margin: float = 0.0
    leverage: int = 0
    currency: str = ""
    positions: List[Dict[str, Any]] = field(default_factory=list)


def mt5_available() -> bool:
    return HAS_MT5


def connect(login: int = 0, password: str = "", server: str = "", path: str = "") -> AccountSnapshot:
    """
    Connect to MT5 terminal. If login/password/server empty, attaches to already-open terminal session.
    """
    if not HAS_MT5:
        return AccountSnapshot(
            False,
            "MetaTrader5 package not installed. Run: pip install MetaTrader5\n"
            "(Only works on Windows with MT5 terminal installed.)"
        )
    ok = mt5.initialize(path) if path else mt5.initialize()
    if not ok:
        err = mt5.last_error()
        return AccountSnapshot(False, f"initialize failed: {err}")

    if login and password and server:
        authorized = mt5.login(login, password=password, server=server)
        if not authorized:
            err = mt5.last_error()
            mt5.shutdown()
            return AccountSnapshot(False, f"login failed: {err}")

    info = mt5.account_info()
    if info is None:
        err = mt5.last_error()
        return AccountSnapshot(False, f"account_info failed: {err}")

    positions = []
    for p in mt5.positions_get() or []:
        positions.append({
            "ticket": p.ticket,
            "symbol": p.symbol,
            "type": "BUY" if p.type == 0 else "SELL",
            "volume": p.volume,
            "price_open": p.price_open,
            "sl": p.sl,
            "tp": p.tp,
            "profit": p.profit,
        })

    return AccountSnapshot(
        connected=True,
        message="Connected to MT5 Demo/Live session",
        login=info.login,
        name=info.name,
        server=info.server,
        balance=info.balance,
        equity=info.equity,
        margin=info.margin,
        free_margin=info.margin_free,
        leverage=info.leverage,
        currency=info.currency,
        positions=positions,
    )


def disconnect() -> None:
    if HAS_MT5 and mt5 is not None:
        mt5.shutdown()


def symbol_tick(symbol: str = "XAUUSD") -> Optional[Dict[str, float]]:
    if not HAS_MT5:
        return None
    t = mt5.symbol_info_tick(symbol)
    if t is None:
        return None
    return {"bid": t.bid, "ask": t.ask, "last": t.last, "time": float(t.time)}
