@echo off
setlocal
echo ECHO - Origin Island setup for vivo / iQOO
echo.
echo 1. Check phone (read only)
echo 2. Add ECHO to existing music lists (with backup)
echo 3. Restore the last backup
echo Q. Quit
echo.
choice /C 123Q /N /M "Choose: "
if errorlevel 4 exit /b 0
if errorlevel 3 goto restore
if errorlevel 2 goto enable
set "echo_action=Check"
goto run
:enable
set "echo_action=Enable"
goto run
:restore
set "echo_action=Restore"
:run
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0ECHO-OriginIsland.ps1" -Action %echo_action%
echo.
pause
