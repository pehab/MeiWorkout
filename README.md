# MeiWorkout

Offline-first OCR training app for Android, written in Kotlin and Jetpack Compose.

## Initial milestone
Equipment catalog with indoor/outdoor filtering and local Room persistence. The starting catalog contains the user's OCR obstacles, grip trainers, weights and cardio machines.

## Build
Use Android Studio or run `gradle :app:assembleDebug :app:testDebugUnitTest` with JDK 17 and Android SDK 35. The GitHub Actions workflow generates a debug APK artifact.

## Roadmap
Adaptive training generator, offline animations, workout history and diagnostics, flexible weekly planning, Garmin FIT export feasibility investigation.
