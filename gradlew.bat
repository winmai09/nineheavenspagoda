@echo off
REM Nine Heavens Pagoda Gradle Launcher (Windows)
where gradle >nul 2>nul
if %ERRORLEVEL%==0 (
    gradle %*
    exit /b %ERRORLEVEL%
)
if exist "%~dp0gradle\wrapper\gradle-wrapper.jar" (
    java -jar "%~dp0gradle\wrapper\gradle-wrapper.jar" %*
    exit /b %ERRORLEVEL%
)
echo ERROR: Neither system gradle nor gradle\wrapper\gradle-wrapper.jar was found.
echo Install Gradle 8.10.2+ or build automatically via GitHub Actions (.github/workflows/build.yml).
exit /b 1
