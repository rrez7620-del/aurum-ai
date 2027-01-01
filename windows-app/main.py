#!/usr/bin/env python3
"""
Aurum AI — Windows Desktop Companion
Live gold dashboard + SP2L analysis + MetaTrader MQL5 editor/tester workflow.
"""
from __future__ import annotations
import os
import sys
import threading
import tkinter as tk
from tkinter import filedialog, messagebox, ttk
from datetime import datetime
from pathlib import Path

# Optional modern theme
try:
    import customtkinter as ctk
    CTK = True
    ctk.set_appearance_mode("dark")
    ctk.set_default_color_theme("dark-blue")
except ImportError:
    CTK = False

import matplotlib
matplotlib.use("TkAgg")
from matplotlib.backends.backend_tkagg import FigureCanvasTkAgg
from matplotlib.figure import Figure

from market_data import fetch_gold, fetch_news
from sp2l import detect, Candle
import broker_demo

APP_DIR = Path(__file__).resolve().parent
MQL_TEMPLATE = APP_DIR / "mql5" / "Aurum_SP2L_EA.mq5"
DEFAULT_MT5_EXPERTS = Path.home() / "AppData/Roaming/MetaQuotes/Terminal"


class AurumApp:
    def __init__(self):
        if CTK:
            self.root = ctk.CTk()
        else:
            self.root = tk.Tk()
        self.root.title("Aurum AI Desktop · Gold + SP2L + MetaTrader")
        self.root.geometry("1280x800")
        self.root.minsize(1000, 640)

        self.interval = tk.StringVar(value="1h")
        self.status = tk.StringVar(value="Ready")
        self.price_var = tk.StringVar(value="—")
        self.feed_var = tk.StringVar(value="—")
        self.sp2l_var = tk.StringVar(value="No SP2L setups")
        self.candles: list[Candle] = []
        self.lang_fa = tk.BooleanVar(value=True)

        self._build_ui()
        self.root.after(400, self.refresh_market)

    def _frame(self, parent, **kw):
        if CTK:
            return ctk.CTkFrame(parent, **kw)
        return ttk.Frame(parent, **kw)

    def _label(self, parent, text="", textvariable=None, **kw):
        if CTK:
            return ctk.CTkLabel(parent, text=text, textvariable=textvariable, **kw)
        return tk.Label(parent, text=text, textvariable=textvariable, bg="#1a1a1a", fg="#e8e8e8", **kw)

    def _btn(self, parent, text, command, **kw):
        if CTK:
            return ctk.CTkButton(parent, text=text, command=command, **kw)
        return ttk.Button(parent, text=text, command=command)

    def _build_ui(self):
        nb = ttk.Notebook(self.root)
        nb.pack(fill=tk.BOTH, expand=True, padx=8, pady=8)

        self.tab_dash = self._frame(nb)
        self.tab_chart = self._frame(nb)
        self.tab_mql = self._frame(nb)
        self.tab_demo = self._frame(nb)
        self.tab_help = self._frame(nb)
        nb.add(self.tab_dash, text="  Dashboard  ")
        nb.add(self.tab_chart, text="  Chart + SP2L  ")
        nb.add(self.tab_mql, text="  MetaTrader Bot  ")
        nb.add(self.tab_demo, text="  Demo Account  ")
        nb.add(self.tab_help, text="  Guide  ")

        self._build_dashboard(self.tab_dash)
        self._build_chart(self.tab_chart)
        self._build_mql(self.tab_mql)
        self._build_demo(self.tab_demo)
        self._build_help(self.tab_help)

        status = self._label(self.root, textvariable=self.status)
        status.pack(fill=tk.X, padx=10, pady=4)

    def _build_dashboard(self, parent):
        top = self._frame(parent)
        top.pack(fill=tk.X, padx=10, pady=10)
        self._label(top, text="Aurum AI Windows", font=("Segoe UI", 18, "bold")).pack(anchor="w")
        self._label(top, textvariable=self.price_var, font=("Consolas", 22, "bold")).pack(anchor="w")
        self._label(top, textvariable=self.feed_var).pack(anchor="w")
        self._label(top, textvariable=self.sp2l_var).pack(anchor="w", pady=4)

        row = self._frame(parent)
        row.pack(fill=tk.X, padx=10)
        self._btn(row, "Refresh live data", self.refresh_market).pack(side=tk.LEFT, padx=4)
        self._btn(row, "FA / EN", self.toggle_lang).pack(side=tk.LEFT, padx=4)
        ttk.Combobox(row, textvariable=self.interval, values=["5m", "15m", "1h", "4h", "1d"], width=8).pack(side=tk.LEFT, padx=6)

        self.news_box = tk.Text(parent, height=18, bg="#111", fg="#ddd", insertbackground="#fff", wrap=tk.WORD)
        self.news_box.pack(fill=tk.BOTH, expand=True, padx=10, pady=10)

    def _build_chart(self, parent):
        self.fig = Figure(figsize=(8, 4.5), facecolor="#121212")
        self.ax = self.fig.add_subplot(111)
        self.ax.set_facecolor("#121212")
        self.canvas = FigureCanvasTkAgg(self.fig, master=parent)
        self.canvas.get_tk_widget().pack(fill=tk.BOTH, expand=True, padx=8, pady=8)
        self.analysis_box = tk.Text(parent, height=8, bg="#111", fg="#cfcfcf", wrap=tk.WORD)
        self.analysis_box.pack(fill=tk.X, padx=8, pady=4)

    def _build_mql(self, parent):
        toolbar = self._frame(parent)
        toolbar.pack(fill=tk.X, padx=8, pady=6)
        self._btn(toolbar, "SP2L", lambda: self.load_named_template("Aurum_SP2L_EA.mq5")).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "EMA Cross", lambda: self.load_named_template("Aurum_EMA_Cross_EA.mq5")).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "RSI", lambda: self.load_named_template("Aurum_RSI_Reversal_EA.mq5")).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "S/R Break", lambda: self.load_named_template("Aurum_SR_Breakout_EA.mq5")).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "Pullback", lambda: self.load_named_template("Aurum_Trend_Pullback_EA.mq5")).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "Gold Grid ⚠", lambda: self.load_named_template("Aurum_Gold_Grid_EA.mq5")).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "Open…", self.open_mql).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "Save as…", self.save_mql).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "Export MT5", self.export_mt5).pack(side=tk.LEFT, padx=2)
        self._btn(toolbar, "MT5 folder", self.open_mt5_folder).pack(side=tk.LEFT, padx=2)

        self.mql_path = tk.StringVar(value=str(MQL_TEMPLATE))
        self._label(parent, textvariable=self.mql_path).pack(anchor="w", padx=10)

        self.mql_editor = tk.Text(
            parent, bg="#0d1117", fg="#e6edf3", insertbackground="#58a6ff",
            font=("Consolas", 11), undo=True, wrap=tk.NONE
        )
        self.mql_editor.pack(fill=tk.BOTH, expand=True, padx=8, pady=8)
        self.load_template()

        tip = (
            "Workflow: edit EA here → Save / Export to MetaTrader 5 Experts\\Advisors → "
            "compile in MetaEditor (F7) → Strategy Tester (Ctrl+R) on XAUUSD."
        )
        self._label(parent, text=tip).pack(anchor="w", padx=10, pady=4)

    def _build_help(self, parent):
        text = tk.Text(parent, bg="#111", fg="#ddd", wrap=tk.WORD, font=("Segoe UI", 11))
        text.pack(fill=tk.BOTH, expand=True, padx=10, pady=10)
        text.insert("1.0", r"""Aurum AI Desktop — Guide (FA/EN)

هدف
- داشبورد طلای زنده (Yahoo Finance GC=F)
- تشخیص استراتژی SP2L روی چارت
- ویرایش و خروجی فایل‌های Expert Advisor متاتریدر (MQL5)

نصب روی ویندوز
1) Python 3.10+ نصب کنید
2) در پوشه windows-app:
   pip install -r requirements.txt
3) اجرا:
   python main.py

or double-click run.bat

EXE build: build_exe.bat → dist\AurumAI\AurumAI.exe

اتصال به MetaTrader 5
1) تب MetaTrader Bot → Load SP2L template (یا کد خودتان)
2) Export to MT5 Experts  یا Save as در مسیر:
   C:\\Users\\<YOU>\\AppData\\Roaming\\MetaQuotes\\Terminal\\<ID>\\MQL5\\Experts\\
3) MetaEditor را باز کنید → Compile (F7)
4) در MT5: View → Strategy Tester (Ctrl+R)
   Symbol: XAUUSD (یا نماد طلای بروکر)
   Model: Every tick / 1 minute OHLC
   EA: Aurum_SP2L_EA

تست بات
- ابتدا در Strategy Tester روی تاریخچه بک‌تست بگیرید
- سپس روی Demo account فوروارد تست کنید
- هرگز بدون بک‌تست روی حساب واقعی اجرا نکنید

نکته
ربات‌های متاتریدر داخل خود ترمینال MT5 اجرا می‌شوند.
این برنامه ویندوزی، میز کار تحلیلی + محیط کدنویسی/خروجی فایل MQL است.
""")
        text.configure(state=tk.DISABLED)

    def toggle_lang(self):
        self.lang_fa.set(not self.lang_fa.get())
        self.refresh_market()

    def refresh_market(self):
        self.status.set("Loading market data…")

        def work():
            try:
                candles, price, source = fetch_gold(self.interval.get(), 100)
                news = fetch_news(12)
                setups = detect(candles)
                self.root.after(0, lambda: self._apply_market(candles, price, source, news, setups))
            except Exception as e:
                self.root.after(0, lambda: self.status.set(f"Error: {e}"))

        threading.Thread(target=work, daemon=True).start()

    def _apply_market(self, candles, price, source, news, setups):
        self.candles = candles
        fa = self.lang_fa.get()
        self.price_var.set(f"XAU (GC=F)  ${price:,.2f}")
        self.feed_var.set(("فید زنده: " if fa else "Live feed: ") + source)
        if setups:
            lines = [s.note for s in setups]
            self.sp2l_var.set(" | ".join(lines[:2]))
        else:
            self.sp2l_var.set("SP2L: —" if not fa else "SP2L: ستاپ فعالی نیست")

        self.news_box.delete("1.0", tk.END)
        self.news_box.insert(tk.END, ("اخبار طلا\n\n" if fa else "Gold news\n\n"))
        for n in news:
            self.news_box.insert(tk.END, f"• {n['title']}\n  ({n['publisher']})\n\n")

        self._draw_chart(candles, setups)
        self._write_analysis(candles, setups, fa)
        self.status.set(f"Updated {datetime.now().strftime('%H:%M:%S')}")

    def _draw_chart(self, candles, setups):
        self.ax.clear()
        self.ax.set_facecolor("#121212")
        for i, c in enumerate(candles):
            color = "#26a69a" if c.bullish else "#ef5350"
            self.ax.plot([i, i], [c.low, c.high], color=color, linewidth=1)
            self.ax.plot([i, i], [c.open, c.close], color=color, linewidth=3)
        for s in setups:
            self.ax.axhspan(s.p_gap_bottom, s.p_gap_top, color="#42a5f5", alpha=0.15)
            if s.entry:
                self.ax.axhline(s.entry, color="#ffd54f", linestyle="--", linewidth=1, label="Entry")
            self.ax.axhline(s.stop, color="#ef5350", linestyle="--", linewidth=1)
            if s.tp1:
                self.ax.axhline(s.tp1, color="#66bb6a", linestyle="--", linewidth=1)
        self.ax.set_title("GC=F · SP2L overlay", color="#ccc")
        self.ax.tick_params(colors="#888")
        for spine in self.ax.spines.values():
            spine.set_color("#333")
        self.canvas.draw_idle()

    def _write_analysis(self, candles, setups, fa):
        self.analysis_box.delete("1.0", tk.END)
        if len(candles) < 5:
            return
        last = candles[-1].close
        chg = last - candles[0].open
        pct = chg / candles[0].open * 100 if candles[0].open else 0
        if fa:
            self.analysis_box.insert(tk.END, f"تحلیل سریع\nقیمت: ${last:,.2f}  تغییر سشن: {pct:+.2f}%\n")
            self.analysis_box.insert(tk.END, f"ستاپ‌های SP2L: {len(setups)}\n")
            for s in setups:
                self.analysis_box.insert(tk.END, f"  - {s.side.value} {s.phase.value}: {s.note}\n")
        else:
            self.analysis_box.insert(tk.END, f"Quick analysis\nPrice: ${last:,.2f}  session: {pct:+.2f}%\n")
            self.analysis_box.insert(tk.END, f"SP2L setups: {len(setups)}\n")
            for s in setups:
                self.analysis_box.insert(tk.END, f"  - {s.side.value} {s.phase.value}: {s.note}\n")

    # —— MQL helpers ——
    def load_template(self):
        self.load_named_template("Aurum_SP2L_EA.mq5")

    def load_named_template(self, filename: str):
        path = APP_DIR / "mql5" / filename
        # PyInstaller frozen path
        if not path.exists() and getattr(sys, "frozen", False):
            path = Path(sys._MEIPASS) / "mql5" / filename
        if path.exists():
            self.mql_editor.delete("1.0", tk.END)
            self.mql_editor.insert("1.0", path.read_text(encoding="utf-8", errors="ignore"))
            self.mql_path.set(str(path))
            self.status.set(f"Template loaded: {filename}")
        else:
            messagebox.showwarning("Missing", f"Template not found:\n{path}")

    def _build_demo(self, parent):
        self._label(parent, text="MetaTrader 5 Demo connection", font=("Segoe UI", 16, "bold")).pack(anchor="w", padx=12, pady=8)
        self._label(
            parent,
            text="MT5 must be installed and running. Use Demo login from your broker."
        ).pack(anchor="w", padx=12)

        form = self._frame(parent)
        form.pack(fill=tk.X, padx=12, pady=8)
        self.demo_login = tk.StringVar()
        self.demo_password = tk.StringVar()
        self.demo_server = tk.StringVar()
        self.demo_path = tk.StringVar()
        for label, var in [
            ("Login (optional if already logged in)", self.demo_login),
            ("Password", self.demo_password),
            ("Server (e.g. Broker-Demo)", self.demo_server),
            ("MT5 terminal64.exe path (optional)", self.demo_path),
        ]:
            self._label(form, text=label).pack(anchor="w")
            if CTK:
                ent = ctk.CTkEntry(form, textvariable=var, width=420, show="*" if "Password" in label else "")
            else:
                ent = ttk.Entry(form, textvariable=var, width=60, show="*" if "Password" in label else "")
            ent.pack(anchor="w", pady=2)

        row = self._frame(parent)
        row.pack(fill=tk.X, padx=12, pady=6)
        self._btn(row, "Connect / Refresh", self.demo_connect).pack(side=tk.LEFT, padx=4)
        self._btn(row, "Disconnect", self.demo_disconnect).pack(side=tk.LEFT, padx=4)

        self.demo_info = tk.Text(parent, height=22, bg="#0d1117", fg="#c9d1d9", wrap=tk.WORD, font=("Consolas", 10))
        self.demo_info.pack(fill=tk.BOTH, expand=True, padx=12, pady=8)
        self.demo_info.insert("1.0", "Status: not connected\n")
        if not broker_demo.mt5_available():
            self.demo_info.insert(tk.END, "\nMetaTrader5 Python package not detected.\nOn Windows: pip install MetaTrader5\n")

    def demo_connect(self):
        def work():
            login = int(self.demo_login.get()) if self.demo_login.get().strip().isdigit() else 0
            snap = broker_demo.connect(
                login=login,
                password=self.demo_password.get().strip(),
                server=self.demo_server.get().strip(),
                path=self.demo_path.get().strip(),
            )
            self.root.after(0, lambda: self._show_demo(snap))
        self.status.set("Connecting to MT5…")
        threading.Thread(target=work, daemon=True).start()

    def _show_demo(self, snap):
        self.demo_info.delete("1.0", tk.END)
        if not snap.connected:
            self.demo_info.insert("1.0", snap.message + "\n")
            self.status.set("Demo connection failed")
            return
        lines = [
            snap.message,
            f"Login: {snap.login}",
            f"Name: {snap.name}",
            f"Server: {snap.server}",
            f"Balance: {snap.balance:.2f} {snap.currency}",
            f"Equity: {snap.equity:.2f}",
            f"Margin: {snap.margin:.2f}",
            f"Free margin: {snap.free_margin:.2f}",
            f"Leverage: 1:{snap.leverage}",
            "",
            f"Open positions ({len(snap.positions)}):",
        ]
        for p in snap.positions:
            lines.append(
                f"  #{p['ticket']} {p['symbol']} {p['type']} {p['volume']} @ {p['price_open']}  P/L={p['profit']:.2f}"
            )
        tick = broker_demo.symbol_tick("XAUUSD")
        if tick:
            lines += ["", f"XAUUSD tick  bid={tick['bid']} ask={tick['ask']}"]
        self.demo_info.insert("1.0", "\n".join(lines))
        self.status.set("MT5 connected")

    def demo_disconnect(self):
        broker_demo.disconnect()
        self.demo_info.delete("1.0", tk.END)
        self.demo_info.insert("1.0", "Disconnected.\n")
        self.status.set("MT5 disconnected")

    def open_mql(self):
        path = filedialog.askopenfilename(
            filetypes=[("MQL files", "*.mq5 *.mq4"), ("All", "*.*")]
        )
        if not path:
            return
        self.mql_editor.delete("1.0", tk.END)
        self.mql_editor.insert("1.0", Path(path).read_text(encoding="utf-8", errors="ignore"))
        self.mql_path.set(path)
        self.status.set(f"Opened {path}")

    def save_mql(self):
        path = filedialog.asksaveasfilename(
            defaultextension=".mq5",
            filetypes=[("MQL5", "*.mq5"), ("MQL4", "*.mq4")],
            initialfile="Aurum_SP2L_EA.mq5",
        )
        if not path:
            return
        Path(path).write_text(self.mql_editor.get("1.0", tk.END), encoding="utf-8")
        self.mql_path.set(path)
        self.status.set(f"Saved {path}")

    def export_mt5(self):
        base = DEFAULT_MT5_EXPERTS
        dest_dir = None
        if base.exists():
            # pick first terminal id folder
            terminals = [p for p in base.iterdir() if p.is_dir()]
            if terminals:
                dest_dir = terminals[0] / "MQL5" / "Experts"
        if dest_dir is None:
            dest_dir = Path(filedialog.askdirectory(title="Select MT5 MQL5/Experts folder"))
        else:
            dest_dir.mkdir(parents=True, exist_ok=True)
        if not dest_dir:
            return
        dest = Path(dest_dir) / "Aurum_SP2L_EA.mq5"
        dest.write_text(self.mql_editor.get("1.0", tk.END), encoding="utf-8")
        self.status.set(f"Exported → {dest}")
        messagebox.showinfo(
            "Exported",
            f"Saved to:\n{dest}\n\nOpen MetaEditor → Compile (F7) → Strategy Tester."
        )

    def open_mt5_folder(self):
        base = DEFAULT_MT5_EXPERTS
        if base.exists():
            os.startfile(str(base))  # Windows
        else:
            messagebox.showinfo("Info", "MetaTrader terminal folder not found yet.\nInstall MT5 and open it once.")

    def run(self):
        self.root.mainloop()


if __name__ == "__main__":
    AurumApp().run()
