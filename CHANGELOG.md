# Changelog

All notable changes to Grab&Prep. Versions follow [semantic versioning](docs/versioning.md); each release
has a git tag (`v0.12.0`) and a GitHub release. Write new entries under **Unreleased** as you merge work.

Versions 0.1.0 to 0.11.1 were worked out afterwards from the merged pull requests (new features raise the
minor number, fixes the patch number); their tags point at the last pull request of each version, and only
0.12.0 and later come with an APK. The app stays on 0.x until the Google Play launch, which will be 1.0.0.

## [Unreleased]

- All 10,056 recipes now have full German text (steps and ingredients), translated on the PC with a local model; before, about 5,700 did.

## [0.12.0] - 2026-12-10

- Version numbers, this changelog and tagged releases (#86, #87). The version shows at the bottom of
  "Settings and credits".

## [0.11.1] - 2026-12-10

- Fixed wrong ingredient photos and removed the outline around them (#84).

## [0.11.0] - 2026-12-10

- My kitchen: a search drop-down replaces the Add button (#83).

## [0.10.1] - 2026-12-10

- Home filters line up with the count card at any height, with equal 10dp gaps (#81, #82).

## [0.10.0] - 2026-12-10

- Realistic photos for every dish and ingredient (#80).
- The app is locked to portrait (#79).
- Release readiness: Play signing, release-bundle workflow, size guards and backup rules (#78).
- Privacy policy served from the repo with GitHub Pages; PolyForm Strict license (#76, #77).

## [0.9.0] - 2026-12-09

- In-app language picker (#67). The dark theme is removed: always light (#68).
- First-time tutorial and a grocery bag app icon (#72).
- The test download is an optimised build that starts about 6 times faster (#69, #70).
- Home screen: a meal drop-down instead of sideways chips, filters beside the count card (#71, #75).
- My kitchen: Add button matches the field, tiles fill the width (#73). Food pictures get a thin rim (#74).

## [0.8.0] - 2026-12-08

- Free users get 3 recipes in each category (#63); the unlock button under the list opens the unlock card (#65).
- Meal of the day uses what you have (#62).
- The app shows after the first 100 recipes and loads the rest in the background (#64).
- Descriptions and recipe steps cleaned up; descriptions back to about 150 characters (#61, #66).

## [0.7.0] - 2026-12-08

- Short dish descriptions written for all 10,056 recipes, in batches (#30 to #60 apart from #31, #35 and #50).
- A charcoal and tomato dark theme (#50; removed again in 0.9.0).

## [0.6.0] - 2026-12-07

- Meal of the day suggestion (#25) and a short description on recipe pages (#29).
- One recipe per dish: 10,056 recipes (#28).
- Free tier: one free breakfast, lunch and dinner with the daily meal locked (#31); free search and a redesigned
  unlock card (#35).
- The app feels faster (#26).

## [0.5.0] - 2026-12-07

- The app in six languages, recipe titles translated, food names in the phone language, metric units
  (#20, #22, #23, #27).
- A Lunch category (#21) and a light/dark choice in settings (#24).

## [0.4.0] - 2026-12-07

- Privacy policy in the app and on the web (#17).
- Pictures of the foods each step uses (#18).
- Duplicate recipes removed (#16); non-bread dishes no longer get the bread picture (#19).

## [0.3.0] - 2026-12-06

- Redesigned screens in five steps: new look, meal type and cooking time, Cook tonight, My kitchen as fridge
  magnets, recipe checklist with swaps, saved hearts and cook mode with timers (#8 to #11, #14).
- Pictures drawn for every food and recipe, different ones for similar recipes (#12, #15).
- A recipe search bar (#13).

## [0.2.0] - 2026-12-06

- One-time unlock with Google Play Billing, free tier marked as confirmed (#5, #6).
- About 15,000 real recipes with a recipe page and credits (#7).

## [0.1.0] - 2026-12-06

- Android app skeleton (Kotlin, Compose, Room) (#1).
- Recipe matching: ranking, missing ingredients, ingredient search; ranked recipes, suggestions and quick
  picks (#2, #3).
- Test APK published to a rolling "latest" release (#4).
