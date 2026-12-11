@echo off
rem ============================================================
rem  Library Management System - start
rem  Needs Java 8 or newer. Nothing else to install.
rem ============================================================
setlocal
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo.
    echo   Java was not found on this computer.
    echo   Install Java 8 or newer from https://adoptium.net
    echo   then run this file again.
    echo.
    pause
    exit /b 1
)

java -cp "build\classes;lib\*" lms.App
if errorlevel 1 (
    echo.
    echo   The application stopped with an error. The message above says why.
    pause
)
endlocal
