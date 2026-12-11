@echo off
rem Deletes the database file so the next start creates a fresh one with the sample data.
setlocal
cd /d "%~dp0"
if exist data\library.db del data\library.db
echo The database was reset. Start the application again.
pause
endlocal
