# Aurum AI — Windows Desktop

نسخه ویندوز همراه با:

- داشبورد قیمت زنده طلا (Yahoo Finance / GC=F)
- تشخیص استراتژی **SP2L** روی چارت
- ویرایشگر کد **MQL5 / MQL4** برای ربات متاتریدر
- خروجی مستقیم به پوشه Experts متاتریدر ۵
- قالب آماده `Aurum_SP2L_EA.mq5` برای Strategy Tester

## نصب (ویندوز)

```bat
cd windows-app
py -3 -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python main.py
```

### ساخت فایل اجرایی (اختیاری)

```bat
pip install pyinstaller
pyinstaller --noconfirm --windowed --name AurumAI main.py
```

خروجی در `dist\AurumAI\AurumAI.exe`

## متاتریدر — افزودن و تست بات

1. در برنامه تب **MetaTrader Bot** را باز کنید.
2. قالب SP2L را لود کنید یا فایل `.mq5` خود را Open کنید.
3. کد را ویرایش کنید → **Export to MT5 Experts** یا Save as.
4. در **MetaEditor**: Compile با `F7`.
5. در **MT5**: `Ctrl+R` (Strategy Tester)  
   - Expert: `Aurum_SP2L_EA`  
   - Symbol: `XAUUSD`  
   - Period: M5 / M15 / H1  
   - بک‌تست بگیرید، سپس Demo.

مسیر معمول Experts:

`C:\Users\<USER>\AppData\Roaming\MetaQuotes\Terminal\<TERMINAL_ID>\MQL5\Experts\`

## ساختار

```
windows-app/
  main.py              # UI اصلی
  market_data.py       # داده زنده
  sp2l.py              # موتور SP2L
  mql5/Aurum_SP2L_EA.mq5
  requirements.txt
```

## محدودیت‌ها

- ربات‌ها **داخل** ترمینال MetaTrader اجرا می‌شوند؛ این اپ محیط تحلیل + کدنویسی/خروجی است.
- داده چارت دسکتاپ از Yahoo (آتی طلا GC=F) است؛ نماد بروکر در تستر ممکن است اسپرد/ساعت متفاوت داشته باشد.
