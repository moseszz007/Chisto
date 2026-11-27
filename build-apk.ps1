# PowerShell script to build an optimized APK for Canta with compression

Write-Host "Creating optimized APK for Canta..." -ForegroundColor Green

# Make sure we're in the right directory
Set-Location $PSScriptRoot

# Check if gradle is available
if (!(Test-Path "./gradlew")) {
    Write-Error "Error: Gradle not found. Please ensure gradlew is available in this directory."
    exit 1
}

Write-Host "Building release APK with optimizations..." -ForegroundColor Yellow
.\gradlew :androidApp:assembleRelease

# Check if build was successful
if ($LASTEXITCODE -eq 0) {
    Write-Host "Build completed successfully!" -ForegroundColor Green
    Write-Host "APK location: androidApp/build/outputs/apk/release/androidApp-release.apk" -ForegroundColor Cyan
    
    # Show APK size information
    $apkPath = "androidApp\build\outputs\apk\release\androidApp-release.apk"
    if (Test-Path $apkPath) {
        Write-Host ""
        Write-Host "APK Size Information:" -ForegroundColor Yellow
        Get-ChildItem $apkPath
    }
} else {
    Write-Error "Error: Build failed!"
    exit 1
}

Write-Host ""
Write-Host "Build process completed." -ForegroundColor Green
Write-Host "The optimized APK is ready for distribution." -ForegroundColor Cyan