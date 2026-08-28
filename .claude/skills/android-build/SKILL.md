---
name: android-build
description: Build, install, and run the Haryana City Gas GIS viewer Android app via the Gradle wrapper. Use when asked to build, run, install, test, or lint this app, or to add a debug APK to a connected device/emulator.
---

# Android build/run

Single-module Gradle project at the repo root; module is `app`. Always invoke through the
wrapper (`gradlew` / `gradlew.bat`), never a system-installed `gradle`, so the pinned Gradle
8.13 + AGP 8.13.2 + Kotlin 2.0.21 versions in `gradle/wrapper/gradle-wrapper.properties` and
`gradle/libs.versions.toml` are used.

## Common commands

```
./gradlew assembleDebug              # build debug APK -> app/build/outputs/apk/debug/
./gradlew installDebug               # build + install on the one connected device/emulator
./gradlew assembleRelease            # build release APK (unsigned; isMinifyEnabled = false)
./gradlew test                       # JVM unit tests (app/src/test)
./gradlew connectedAndroidTest       # instrumented tests, needs a device/emulator attached
./gradlew lint                       # Android lint
./gradlew clean                      # wipe build/ outputs
```

On Windows use `gradlew.bat` instead of `./gradlew`.

Run a single unit test class or method:

```
./gradlew test --tests "com.hcg.gisviewer.SomeTest"
./gradlew test --tests "com.hcg.gisviewer.SomeTest.someMethod"
```

## Before building

- `local.properties` (gitignored) must point `sdk.dir` at a local Android SDK install — it's
  not committed, so a fresh checkout needs it created once (Android Studio does this
  automatically on first open; from the CLI, write `sdk.dir=<path to SDK>` yourself).
- `installDebug` / `connectedAndroidTest` require a device or emulator visible to `adb devices`.
- The app needs network access at runtime (talks directly to `https://gis.hcgonline.co.in` for
  every map tile and feature query) — an emulator/device without internet will show a blank map.

## After changing WMS/layer logic

Anything touching `app/src/main/java/com/hcg/gisviewer/wms/` or `HARYANA_GAS_LAYERS` is best
verified by actually running the app against the live GeoServer endpoint (there's no mock/test
server) — build + install and check the Layers sheet and a map tap, rather than trusting a unit
test alone.
