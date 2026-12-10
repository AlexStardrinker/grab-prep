# Grab&Prep

Android app that suggests recipes from the food you already have at home.
One-time price, no account, works offline.

## Tech

- Kotlin, Jetpack Compose (Material 3)
- Room for the on-device database (no server, no sign-in; only the Play Billing library goes online)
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
  data/recipes/ BundledRecipes reads assets/recipes.db; RecipeCatalog builds the matcher from it
               (SampleRecipes is a tiny fixed list for previews and tests)
  ui/pantry/   "My kitchen" tab: add food by typing (with suggestions) or quick-add chips
  ui/recipes/  "Recipes" tab: ready-to-cook recipes first, with what's missing
  ui/recipe/   Recipe page: ingredients, steps and the author/licence credit
  ui/credits/  "Recipe sources and licences" screen
  ui/theme/    Material 3 theme
matching/src/main/kotlin/com/grabprep/matching/
  RecipeMatcher        ranks recipes against your food, lists what's missing
  IngredientNormalizer plurals, aliases ("scallion" = "green onion")
  IngredientSearch     type-ahead suggestions and quick picks
```

Ranking: recipes missing 0 or 1 ingredients come first ("ready to cook"), then recipes that
use the most of your food. Salt, pepper, oil and water are assumed to be on hand.

## Recipe data

`app/src/main/assets/recipes.db` holds 10,000 recipes from Foodista (CC BY 3.0) and the
Wikibooks Cookbook (CC BY-SA 4.0). It is built once by `tools/recipes/build.py`:

- `clean_line.py` strips quantities, units and preparation words from each ingredient line.
- `vocab.txt` maps what's left to about 380 plain food names ("scallions" -> "green onion").
  Recipes with an ingredient line it can't place are left out rather than shown with a wrong match.
- The best 15,000 of the ~33,000 clean recipes are numbered (everyday foods, sensible length), and
  the ones listed in `dropped.tsv` are left out, so the app ships about 10,000: one recipe per dish
  (different flavors, regional versions and gluten-free or vegan ones count as their own dish).
- Nothing is thrown away: `dropped-recipes.jsonl.gz` holds the left-out recipes and their translations
  stay in `translations/`. To bring one back, delete its line in `dropped.tsv`, rebuild, and add its id
  to `kept-ids.txt`. Ids never change.

The raw sources live on Hugging Face, which some dev machines can't reach, so the
"Recipe data" GitHub workflow downloads them, runs the cleaner tests, rebuilds the database and
checks it matches the committed one. Its `recipes-db` artifact is the file to commit after a change.

Room schema history is exported to `app/schemas/` and should be committed, so future
database versions can ship tested migrations instead of wiping users' pantries.

## Privacy policy

`app/src/main/assets/privacy-policy.md` is the one source. The app shows it under About and credits,
and `tools/privacy/build_page.py` turns it into the public page Google Play links to:
https://alexstardrinker.github.io/grab-prep/privacy/ . The pages are committed in `docs/privacy/` and
served by GitHub Pages (main branch, `/docs` folder). After changing the policy, run
`python tools/privacy/build_page.py docs/privacy` and commit the result; the "Privacy policy page"
workflow and `tools\local\check.ps1` fail until the two match.

## Try it on a phone

Every green build of `main` publishes the debug APK to the rolling **latest** release:
https://github.com/AlexStardrinker/grab-prep/releases/latest/download/grabprep.apk
(the repo is public, so no sign-in is needed). Builds share a
committed debug key (`app/debug.keystore`, not a release key), so each one installs as an update.

## License

The source code is under the [PolyForm Strict License 1.0.0](LICENSE): you may read it and use it for
noncommercial purposes, but not distribute it or make changes or new works based on it.

The name "Grab&Prep", the logo and app artwork, the dish photos, and the translations and recipe
descriptions written for this app are also all rights reserved and may not be copied or reused without
written permission.

The recipe texts themselves are not covered by that license. They come from Foodista (CC BY 3.0) and the
Wikibooks Cookbook (CC BY-SA 4.0) and stay under those licenses, credited in the app under
"Recipe sources and licences". The bundled Figtree font is under the SIL OFL (`docs/figtree-OFL.txt`).

## Versions

Semantic versioning with one source (`version.properties`), a `CHANGELOG.md`, and a git tag plus GitHub release
per version. How to bump and release: `docs/versioning.md`.
