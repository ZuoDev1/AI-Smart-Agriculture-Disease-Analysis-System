@echo off
chcp 65001 >nul
setlocal EnableExtensions

set "ROOT=%~dp0"
set "PY_HOME=%ROOT%python"
set "PY_EXE=%PY_HOME%\.venv\Scripts\python.exe"
set "LOG_DIR=%ROOT%logs"

if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

echo ========================================
echo  AI Smart Agriculture Disease System - Start
echo ========================================
echo.
echo Services:
echo  1. Text ML service          http://localhost:8000
echo  2. Disease API              http://127.0.0.1:8001
echo  3. Java Spring Boot API     http://localhost:8080
echo  4. Vue frontend             http://localhost:5173
echo.

call :stop_port 8000
call :stop_port 8001
call :stop_port 8080
call :stop_port 5173

echo [1/5] Check Python virtual environment...
if not exist "%PY_EXE%" (
    echo Creating python\.venv ...
    python -m venv "%PY_HOME%\.venv"
    if errorlevel 1 (
        echo Failed to create Python venv. Please check Python PATH.
        pause
        exit /b 1
    )
)

echo [2/5] Check Python dependencies...
"%PY_EXE%" -m pip install -r "%PY_HOME%\requirements.txt" -q
if errorlevel 1 (
    echo Failed to install Python dependencies.
    pause
    exit /b 1
)

if not exist "%PY_HOME%\ml\saved_models\classifier.pt" (
    echo Text model not found. Training text model for port 8000...
    "%PY_EXE%" "%PY_HOME%\ml\train.py" --data-dir "%PY_HOME%\data" --model-dir "%PY_HOME%\ml\saved_models"
    if errorlevel 1 (
        echo Text model training failed.
        pause
        exit /b 1
    )
)

echo [3/5] Check Vue dependencies...
if not exist "%ROOT%vue\node_modules" (
    pushd "%ROOT%vue"
    call npm install
    if errorlevel 1 (
        popd
        echo Failed to install Vue dependencies. Please check Node.js/npm.
        pause
        exit /b 1
    )
    popd
)

echo [4/5] Start service windows...
start "Text ML :8000" /D "%PY_HOME%\ml" cmd /k ""%PY_EXE%" main.py"
start "Disease API :8001" /D "%PY_HOME%" cmd /k ""%PY_EXE%" disease\disease_api.py --host 127.0.0.1 --port 8001"
start "Java Backend :8080" /D "%ROOT%java" cmd /k "mvn spring-boot:run"
start "Vue Frontend :5173" /D "%ROOT%vue" cmd /k "npm run dev"

echo [5/5] Wait for services...
timeout /t 8 /nobreak >nul

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$items=@(@('Text ML','http://localhost:8000/health'),@('Disease API','http://127.0.0.1:8001/health'),@('Java API','http://localhost:8080/actuator/health'),@('Vue','http://localhost:5173'));" ^
  "foreach($item in $items){" ^
  "  $ok=$false;" ^
  "  for($i=0;$i -lt 35;$i++){" ^
  "    try{ $r=Invoke-WebRequest -UseBasicParsing -Uri $item[1] -TimeoutSec 2; if($r.StatusCode -ge 200 -and $r.StatusCode -lt 500){$ok=$true; break} }catch{};" ^
  "    Start-Sleep -Seconds 1;" ^
  "  }" ^
  "  if($ok){ Write-Host ('[UP]   '+$item[0]+' '+$item[1]) -ForegroundColor Green } else { Write-Host ('[WAIT] '+$item[0]+' '+$item[1]) -ForegroundColor Yellow }" ^
  "}"

start "" "http://localhost:5173"

echo.
echo Start commands have been sent. If a window reports an error, check:
echo  - MySQL is running: database pest_monitor_db, port 3306
echo  - Project A model exists: F:\F\F\xxq6\code\outputs\common_mixed_pretrained_aug\weights\distill\best.pt
echo.
pause
exit /b 0

:stop_port
echo Releasing port %1 ...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Get-NetTCPConnection -LocalPort %1 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }"
exit /b 0
