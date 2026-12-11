@echo off
rem Rebuilds the application from source. Only needed after changing the code.
setlocal
cd /d "%~dp0"
if exist build\classes rmdir /s /q build\classes
mkdir build\classes
dir /s /b src\main\java\*.java > build\sources.txt
javac --release 8 -encoding UTF-8 -d build\classes -cp "lib\*" @build\sources.txt
if errorlevel 1 goto :failed
xcopy /E /I /Y sql build\classes\sql >nul
echo.
echo   Compiled to build\classes
goto :eof
:failed
echo.
echo   Compilation failed. The message above says why.
pause
