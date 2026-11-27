#!/bin/bash

# Simple script to build an optimized APK for Canta
# This script focuses on compression and optimization without requiring Android SDK

echo "Building optimized APK for Canta..."

# Create a temporary directory for our build
TEMP_DIR="$(mktemp -d)"
echo "Using temporary directory: $TEMP_DIR"

# Copy necessary files to temp directory
cp -r androidApp/* "$TEMP_DIR/"
cp -r composeApp/* "$TEMP_DIR/"

# Build the project using Gradle (this will create an optimized APK)
echo "Running Gradle build with optimizations..."
./gradlew :androidApp:assembleRelease

echo "Build completed. APK is located in androidApp/build/outputs/apk/release/androidApp-release.apk"

# Clean up
rm -rf "$TEMP_DIR"