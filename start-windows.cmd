@echo off
rem Double-click helper: runs start-windows.ps1 with a relaxed execution policy for this process only.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-windows.ps1" %*
pause
