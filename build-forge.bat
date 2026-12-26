@echo off
rem Builds only the Forge jar, without touching the NeoForge and Fabric builds.
cd /d "%~dp0"
call gradle\use-java21.bat || (pause & exit /b 1)
call gradlew.bat -Penabled_loaders=forge :forge:build
if errorlevel 1 (
    echo.
    echo Forge build failed, see the errors above.
    pause
    exit /b 1
)
explorer forge\build\libs
