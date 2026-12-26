@echo off
setlocal EnableDelayedExpansion
rem Commits the changes, pushes them and tags a release.
rem GitHub Actions then builds the jars and publishes the release.
cd /d "%~dp0"
call gradle\use-java21.bat || (pause & exit /b 1)

for /f "usebackq tokens=1,* delims==" %%a in ("gradle.properties") do (
    if "%%a"=="mod_version" set "MOD_VERSION=%%b"
    if "%%a"=="minecraft_version" set "MC_VERSION=%%b"
)
set "TAG=v%MOD_VERSION%+%MC_VERSION%"
for /f %%b in ('git rev-parse --abbrev-ref HEAD') do set "BRANCH=%%b"

echo Mod version:       %MOD_VERSION%
echo Minecraft version: %MC_VERSION%
echo Branch:            %BRANCH%
echo Tag:               %TAG%
echo.

git rev-parse -q --verify "refs/tags/%TAG%" >nul
if not errorlevel 1 (
    echo Tag %TAG% already exists. Raise mod_version in gradle.properties first.
    pause
    exit /b 1
)

echo Checking that everything builds...
call gradlew.bat buildAll
if errorlevel 1 (
    echo Build failed, nothing was pushed.
    pause
    exit /b 1
)

set /p "CONFIRM=Publish %TAG%? (y/n) "
if /i not "%CONFIRM%"=="y" exit /b 0

git add -A
git commit -m "Release %MOD_VERSION% for Minecraft %MC_VERSION%"
git push origin %BRANCH%
if errorlevel 1 (
    echo Push failed, the tag was not created.
    pause
    exit /b 1
)
git tag %TAG%
git push origin %TAG%

echo.
echo Done. GitHub is building the release now:
echo https://github.com/pingg00/Uncrafter-2/actions
pause
