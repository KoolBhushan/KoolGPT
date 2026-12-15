# KoolGPT Build Guide

## Prerequisites

- **JDK**: Java 17
- **Android SDK**: `compileSdk 35`, `minSdk 29`, `targetSdk 35`
- **Gradle**: 8.10.2 (via `./gradlew` / `gradlew.bat`)
- **NDK & CMake**: Android NDK `27.0.12077973` and CMake `3.22.1`
- **Upstream `llama.cpp`**: Cloned at `third_party/llama.cpp` (pinned commit `4530d1c`)

## Build & Test Commands

```powershell
# Compile debug APK (arm64-v8a + x86_64)
.\gradlew.bat :app:assembleDebug

# Compile minified R8 release APK
.\gradlew.bat :app:assembleRelease

# Run all unit tests across all modules
.\gradlew.bat :domain:test :ai:api:test :ai:llamacpp:testDebugUnitTest :data:testDebugUnitTest :app:testDebugUnitTest
```
