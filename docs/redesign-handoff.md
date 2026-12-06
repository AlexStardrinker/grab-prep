# Redesign handoff (2026-12-06)

Lucas approved the concept "Build it as shown" on 2026-12-06.
Concept with mockups: https://claude.ai/artifact/VZJoohyuHZY76ZHPLqHNZ6 (copy in `docs/redesign-concept.html`).

## Why
Lucas found the first test build very poor in looks and concept. Competitor reviews (SuperCook, Paprika,
Mealime, Samsung Food, fridge-scanner apps) show people love "cook with what you have" but hate:
random results (sauces, spice blends, cocktails), cluttered lists, and subscriptions. About a third of our
15,000 recipes are sweets/drinks/sauces by title, and about 74% state cooking minutes in their steps.

## Decisions (keep)
- Offline, no account, $3.99 one-time unlock, free tier = top 3 recipes in total (Lucas confirmed, not per day).
- Ranking unchanged: missing 0 or 1 ingredients first ("ready to cook"), then by how many of the user's foods are used.
- No photos (copyright). Each recipe gets a drawn "plate": a ring coloured by its main food groups.
- Look: white ground; tomato #E2442F (actions), saffron #F2B233 (highlights), basil #2F8A57 ("you have it"),
  aubergine #2A1D2E (ink, dark surfaces, selected chips), eggshell #F7EFE0 (soft panels). Real dark mode.
  No dynamic (wallpaper) colour. Font: Figtree (OFL), one family, bold titles.
- Bottom bar: Cook tonight / My kitchen / Saved. Credits move into a settings/about screen.
- Cut: meal planning, shopping lists, fridge photo scanning, accounts/sync, nutrition, the 200-item list.

## Six steps (one PR each, merge when the GitHub Actions build and tests pass)
1. New look: theme colours (light + dark), Figtree typography, Plate composable, bottom navigation, restyled cards.
2. Recipe data: per-recipe meal type (main/side/breakfast/sweet/drink/basics, from title and foods),
   cooking time (from minutes in steps), step count. Likely computed in `tools/recipes/build.py` into new
   db columns, or at load time. Drinks, sauces and desserts leave the default list.
3. Cook tonight screen: "N dishes you can make now" count, filter chips (Dinner, Under 30 min, Breakfast, Sweet),
   "use this up" (pick a food to prioritise), "buy one thing" (the missing food that unlocks the most recipes),
   short list instead of 200 results, honest unlock card.
4. My kitchen: foods as coloured magnets grouped by shelf (Fridge / Cupboard / Spices), first-launch quick setup
   (tick what you usually have), "ran out" tap that keeps the item crossed out for one-tap re-add,
   "foods I avoid" (any food, hides its recipes).
5. Recipe page: plate header, time/steps/serves chips, "You have X of Y" checklist, swaps for missing items
   (small built-in table), saved recipes (heart, stored locally), cook mode (one step per screen, big text,
   timers detected in step text, screen kept on).
6. Polish: empty states, unlock screen, settings/about with credits (add Figtree OFL credit), accessibility pass.

## Done so far (step 1, unfinished, not built yet)
- `matching/.../FoodGroup.kt` + `FoodGroupsTest.kt`: `FoodGroups.of(food)` and `FoodGroups.plate(foods)`
  map our ~380 canonical foods to 14 groups for plate colours (and later kitchen shelves). Not run yet:
  the cloud container can't build; rely on GitHub Actions.
- `app/src/main/res/font/figtree.ttf`: Figtree variable font (weights 300-900). Use it with
  `Font(R.font.figtree, weight, variationSettings = FontVariation.Settings(FontVariation.weight(w)))` (minSdk 26).
  Licence in `docs/figtree-OFL.txt`; credit it on the credits screen.
- Not started: Theme.kt colours/typography, Plate composable, bottom bar, screen restyles.
  `RecipeDetail` needs a `foods` field (select `r.foods` in `BundledRecipes.detail`) for the plate on the recipe page.

## Notes
- Builds only run on GitHub Actions (`./gradlew assembleDebug testDebugUnitTest :matching:test lintDebug`).
  Never use laptop or Remote Control sessions. Green main auto-publishes the test APK.
- Keep billing (PRs 5, 6) and the recipe import (PR 7) working.
