# Aurum AI — Windows Desktop

میز کار ویندوز برای طلا + SP2L + ربات‌های MetaTrader 5.

## قابلیت‌ها

| بخش | توضیح |
|-----|--------|
| Dashboard | قیمت زنده GC=F + اخبار |
| Chart + SP2L | چارت و تشخیص ستاپ SP2L |
| MetaTrader Bot | ویرایشگر MQL5 + ۵ قالب استراتژی |
| Demo Account | اتصال به حساب Demo از طریق MT5 |
| EXE | ساخت فایل اجرایی یک‌کلیکه |

### قالب‌های Expert Advisor

- `Aurum_SP2L_EA.mq5` — اسپایک + P-Gap + پولبک
- `Aurum_EMA_Cross_EA.mq5` — تقاطع EMA 9/21
- `Aurum_RSI_Reversal_EA.mq5` — بازگشت RSI
- `Aurum_SR_Breakout_EA.mq5` — شکست سقف/کف
- `Aurum_Trend_Pullback_EA.mq5` — پولبک به EMA روند
- `Aurum_Gold_Grid_EA.mq5` — گرید/میانگین‌گیری طلا (پرریسک، فقط Demo)

## نصب سریع

```bat
cd windows-app
run.bat
```

یا دستی:

```bat
py -3 -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python main.py
```

## ساخت EXE

```bat
build_exe.bat
```

خروجی: `dist\AurumAI\AurumAI.exe`

## اتصال حساب Demo (MT5)

1. MetaTrader 5 را نصب و با **Demo** لاگین کنید.
2. در برنامه تب **Demo Account**.
3. اگر ترمینال از قبل باز و لاگین است → فقط **Connect / Refresh**.
4. در غیر این صورت Login / Password / Server بروکر Demo را وارد کنید.
5. موجودی، اکوئیتی و پوزیشن‌های باز نمایش داده می‌شود.

پکیج `MetaTrader5` فقط روی ویندوز و با ترمینال نصب‌شده کار می‌کند.

## تست بات در Strategy Tester

1. تب **MetaTrader Bot** → یکی از قالب‌ها (SP2L / EMA / RSI / …)
2. **Export MT5** → فایل می‌رود داخل `MQL5\Experts`
3. MetaEditor → `F7` Compile
4. MT5 → `Ctrl+R` Strategy Tester → نماد `XAUUSD` → Start

## ساختار

```
windows-app/
  main.py
  market_data.py
  sp2l.py
  broker_demo.py
  mql5/*.mq5
  run.bat
  build_exe.bat
  requirements.txt
```
