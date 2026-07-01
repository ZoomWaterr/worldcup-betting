@echo off
setlocal
chcp 65001 >nul

cd /d "%~dp0"

echo.
echo ========================================
echo   World Cup Betting - local startup
echo ========================================
echo.

powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-local.ps1" %*
set EXIT_CODE=%ERRORLEVEL%

echo.
if not "%EXIT_CODE%"=="0" (
  echo Startup failed. Check .runtime\logs for details.
) else (
  echo Startup finished.
)

if not defined START_NO_PAUSE pause
exit /b %EXIT_CODE%
