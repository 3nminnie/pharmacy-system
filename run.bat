@echo off
cd /d "%~dp0"
dir /s /b src\*.java > sources.txt
javac -cp "lib\*" -d out @sources.txt
java -cp "out;lib\*" pharmacy.gui.PharmacyApp
pause