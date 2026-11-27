@echo off
echo Creating optimized APK for Canta...

REM Make sure we're in the right directory
cd /d "%~dp0"

REM Check if gradle is available
if not exist "gradlew" (
    echo Error: Gradle not found. Please ensure gradlew is available in this directory.
    exit /b 1
)

echo Building release APK with optimizations...
.\gradlew :androidApp:assembleRelease

REM Check if build was successful
if %ERRORLEVEL% equ 0 (
    echo.
    echo Build completed successfully!
    echo APK location: androidApp\build\outputs\apk\release\androidApp-release.apk
    echo.
    echo APK Size Information:
    dir "androidApp\build\outputs\apk\release\androidApp-release.apk"
) else (
    echo Error: Build failed!
    exit /b 1
)

echo.
echo Build process completed.
echo The optimized APK is ready for distribution.