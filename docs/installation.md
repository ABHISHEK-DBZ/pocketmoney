# PocketPilot AI — Installation Guide

## Prerequisites
- **JDK 17** (`JAVA_HOME` configured)
- **Android SDK** (Platform 35, Build Tools 35.0.0+) for Android builds
- **Git** and included Gradle Wrapper (`./gradlew` / `.\gradlew.bat`)
- **macOS + Xcode** (only required to compile/run the iOS target)

## Running Locally
- **Desktop (JVM):** `.\gradlew.bat :composeApp:run`
- **Android Debug APK:** `.\gradlew.bat :composeApp:assembleDebug` → install `composeApp/build/outputs/apk/debug/composeApp-debug.apk`
- **Web (Wasm):** `.\gradlew.bat :composeApp:wasmJsBrowserProductionWebpack` → serve `composeApp/build/dist/wasmJs/productionExecutable/`
- **Optional Server:** See [deployment.md](deployment.md)
