@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"

rem Build a quoted source list so paths containing spaces work
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
    set "p=%%f"
    echo "!p:\=/!">> sources.txt
)

javac -cp "lib\*" -d out @sources.txt
if errorlevel 1 (
    echo.
    echo Compilation failed.
    pause
    exit /b 1
)

java -cp "out;lib\*" pharmacy.gui.PharmacyApp
pause
