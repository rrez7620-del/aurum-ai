@echo off
chcp 65001 >nul
echo === Aurum AI Windows — build EXE ===
cd /d "%~dp0"

if not exist .venv (
  py -3 -m venv .venv
)
call .venv\Scripts\activate.bat
python -m pip install --upgrade pip
pip install -r requirements.txt
pip install pyinstaller

pyinstaller --noconfirm --clean --windowed --name AurumAI ^
  --add-data "mql5;mql5" ^
  --hidden-import=matplotlib ^
  --hidden-import=customtkinter ^
  main.py

echo.
echo Done. EXE path:
echo   dist\AurumAI\AurumAI.exe
echo.
pause
