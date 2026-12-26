@echo off
rem Builds every enabled loader and opens the folder with the jars.
cd /d "%~dp0"
call gradle\use-java21.bat || (pause & exit /b 1)
call gradlew.bat buildAll
if errorlevel 1 (
    echo.
    echo Build failed, see the errors above.
    pause
    exit /b 1
)
explorer dist
