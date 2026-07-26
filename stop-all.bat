@echo off
chcp 65001 >nul
echo ========================================
echo  AI Smart Agriculture Disease System - Stop
echo ========================================

call :stop_port 5173
call :stop_port 8080
call :stop_port 8001
call :stop_port 8000

echo.
echo Stopped Vue, Java, Disease API, and Text ML if they were running.
pause
exit /b 0

:stop_port
echo Releasing port %1 ...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Get-NetTCPConnection -LocalPort %1 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }"
exit /b 0
