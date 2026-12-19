@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"

echo Starting ImageShare...
echo.

powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start.ps1" %*
set "EXIT_CODE=%ERRORLEVEL%"

echo.
if "%EXIT_CODE%"=="0" (
    echo [ImageShare] Command completed successfully.
) else (
    echo [ImageShare] Startup failed. Please check the messages above.
)
echo.
echo Press any key to close this launcher window...
pause >nul
exit /b %EXIT_CODE%
