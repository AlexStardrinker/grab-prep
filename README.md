# Grab&Prep

Android app that suggests recipes from the food you already have at home.
One-time price, no account, works offline.

## Tech

- Kotlin, Jetpack Compose (Material 3)
- Room for the on-device database (no server, no sign-in, no INTERNET permission)
- Android Gradle Plugin 9.5 with built-in Kotlin, Gradle 9.9, version catalog in `gradle/libs.versions.toml`
- minSdk 26 (Android 8.0), targetSdk 36, compileSdk 37.2

## Run it

Open the folder in Android Studio and press Run, or from a terminal:

```
./gradlew assembleDebug          # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # JVM unit tests
./gradlew connectedDebugAndroidTest  # Room tests on a device or emulator
```

Needs JDK 17+ and the Android SDK (Android Studio installs both).

## Layout

```
app/src/main/java/com/grabprep/app/
  data/        Room entity, DAO, database, repository
  ui/pantry/   "What's in your kitchen?" screen and its ViewModel
  ui/theme/    Material 3 theme
```

Room schema history is exported to `app/schemas/` and should be committed, so future
database versions can ship tested migrations instead of wiping users' pantries.
