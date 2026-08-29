#!/bin/bash
# Move to the project root
cd "/Users/tahir/Appdevelopment/Vault/Android/"

# Ensure gradlew is executable if it exists
if [ -f "./gradlew" ]; then
    chmod +x ./gradlew
fi

# Build the release APK
./gradlew :app:assembleRelease
