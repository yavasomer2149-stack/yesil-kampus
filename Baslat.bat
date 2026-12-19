@echo off
chcp 65001 >nul
title Yesil Kampus
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Android\openjdk\jdk-21.0.8"

call :sunucu_acik
if not errorlevel 1 goto hazir
echo Sunucu baslatiliyor. Acilan "Yesil Kampus Sunucu" penceresini kapatma.
start "Yesil Kampus Sunucu" cmd /k gradlew.bat --configure-on-demand :server:run
:bekle
timeout /t 3 /nobreak >nul
call :sunucu_acik
if errorlevel 1 goto bekle

:hazir
echo Sunucu hazir.
echo BlueStacks aciliyor...
start "" "C:\Program Files\BlueStacks_nxt\HD-Player.exe" --instance Pie64
echo.
echo BlueStacks acilinca "Yesil Kampus" uygulamasina tikla.
echo Sunucu penceresini test bitene kadar acik birak.
timeout /t 15
exit /b

:sunucu_acik
powershell -NoProfile -Command "try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://127.0.0.1:8080/ | Out-Null; exit 0 } catch { exit 1 }"
exit /b %errorlevel%
