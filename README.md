# Planner

A native Android planner (calendar, Eisenhower Matrix to-do list and calculator) with an original
Windows 7 "Aero"-inspired look: glass, glossy gradients and soft glows, all drawn in code.

## Build

Requirements: JDK 17+ and the Android SDK with platform **android-37.1** (Compose 1.13 requires
compileSdk 37.1).

```bash
./gradlew assembleDebug                # build the APK
./gradlew testDebugUnitTest            # JVM unit tests
./gradlew connectedDebugAndroidTest    # Compose UI tests (needs a device or emulator)
./gradlew lintDebug
```

## Toolchain

| Tool | Version | Note |
|---|---|---|
| AGP | 9.5.3 | built-in Kotlin support |
| Gradle | 9.9.3 | |
| Kotlin | 2.4.21 | Hilt 2.61 cannot yet read Kotlin 2.5 metadata |
| Compose BOM | 2026.12.00 | |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / 26 | |

`settings.gradle.kts` lists Google's Maven Central mirror ahead of `mavenCentral()`. It serves
the same artifacts and avoids Central's rate limits on CI machines.

## Layout

```
ui/theme/            design system (colors, type, glass, components, icons, transitions)
ui/shell/            activity root, desktop background, taskbar navigation
feature/<name>/      calendar, tasks, calculator, settings
data/, domain/       repositories, Room (from phase C), settings (DataStore)
```

Fonts: Noto Sans, bundled under the SIL Open Font License (`licenses/NotoSans-OFL.txt`).
