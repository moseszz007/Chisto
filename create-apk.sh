#!/bin/bash

# Script to create an optimized APK for Canta with compression
echo "Creating optimized APK for Canta..."

# Make sure we're in the right directory
cd "$(dirname "$0")"

# Check if gradle is available
if ! command -v ./gradlew &> /dev/null; then
    echo "Error: Gradle not found. Please install Gradle or ensure gradlew is available."
    exit 1
fi

echo "Building release APK with optimizations..."
./gradlew :androidApp:assembleRelease

# Check if build was successful
if [ $? -eq 0 ]; then
    echo "Build completed successfully!"
    echo "APK location: androidApp/build/outputs/apk/release/androidApp-release.apk"
    
    # Show APK size information
    if command -v ls &> /dev/null; then
        echo ""
        echo "APK Size Information:"
        ls -lh androidApp/build/outputs/apk/release/androidApp-release.apk
    fi
else
    echo "Error: Build failed!"
    exit 1
fi