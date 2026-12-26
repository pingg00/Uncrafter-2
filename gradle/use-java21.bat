@echo off
rem Points JAVA_HOME at a Java 21 install, because Gradle 9.3 cannot run on newer Java versions.
rem Looks at JAVA21_HOME first, then at the usual install folders and the JDKs downloaded by IntelliJ.
if defined JAVA21_HOME if exist "%JAVA21_HOME%\bin\java.exe" (
    set "JAVA_HOME=%JAVA21_HOME%"
    goto :found
)
for %%r in ("%USERPROFILE%\.jdks" "%ProgramFiles%\Eclipse Adoptium" "%ProgramFiles%\Java" "%ProgramFiles%\Microsoft" "%ProgramFiles%\Zulu" "%ProgramFiles%\Amazon Corretto" "%ProgramFiles%\BellSoft") do (
    if exist "%%~r" (
        for /d %%d in ("%%~r\*21*") do (
            if exist "%%~d\bin\java.exe" (
                set "JAVA_HOME=%%~d"
                goto :found
            )
        )
    )
)
echo Java 21 was not found.
echo Install it (for example from https://adoptium.net) or set JAVA21_HOME to its folder.
exit /b 1

:found
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Using Java from %JAVA_HOME%
exit /b 0
