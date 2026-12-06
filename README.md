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
./gradlew :matching:test         # recipe matching tests (no Android SDK needed)
./gradlew connectedDebugAndroidTest  # Room tests on a device or emulator
```

Needs JDK 17+ and the Android SDK (Android Studio installs both).

## Layout

```
app/src/main/java/com/grabprep/app/
  data/        Room entity, DAO, database, repository
  data/recipes/ SampleRecipes: placeholder recipe list until the offline dataset is imported
  ui/pantry/   "My kitchen" tab: add food by typing (with suggestions) or quick-add chips
  ui/recipes/  "Recipes" tab: ready-to-cook recipes first, with what's missing
  ui/theme/    Material 3 theme
matching/src/main/kotlin/com/grabprep/matching/
  RecipeMatcher        ranks recipes against your food, lists what's missing
  IngredientNormalizer plurals, aliases ("scallion" = "green onion")
  IngredientSearch     type-ahead suggestions and quick picks
```

Ranking: recipes missing 0 or 1 ingredients come first ("ready to cook"), then recipes that
use the most of your food. Salt, pepper, oil and water are assumed to be on hand.

Room schema history is exported to `app/schemas/` and should be committed, so future
database versions can ship tested migrations instead of wiping users' pantries.

## Try it on a phone

Every green build of `main` publishes the debug APK to the rolling **latest** release:
https://github.com/AlexStardrinker/grab-prep/releases/latest/download/grabprep.apk
(the repo is private, so the phone's browser must be signed in to GitHub). Builds share a
committed debug key (`app/debug.keystore`, not a release key), so each one installs as an update.
