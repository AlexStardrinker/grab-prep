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

## Progress
- Steps 1-5 merged (PRs #8-#11 and the step 5 PR), plus drawn food and dish pictures for every recipe
  (#12, `ui/art`, replaced the Plate composable) and a recipe search bar (#13). Recipe source lines removed at Lucas's request.
- Step 5 notes: the recipe page shows "You have X of Y" with swaps (`matching/Swaps.kt`) and a food picture per line;
  hearts are stored in a small preferences file (`data/saved/SavedRecipes.kt`); cook mode (`ui/cook/CookModeScreen.kt`)
  finds timers with `matching/StepTimers.kt` and keeps the screen on. "Serves" is not shown: the recipe data has no servings.
- Dish variety (after step 5): 12 more dish kinds drawn (cookies, cake, bars, donut, sweets, pie, pudding cup, bread,
  pizza, burger/sandwich, taco/wrap, skewers) and six dishware colours picked per recipe, so far fewer recipes share
  one picture (largest group was 278 recipes). `DishVarietyTest` prints the counts on CI and fails if one picture is
  shared by more than 40 recipes. Dish layers can be rebuilt without Playwright: `python tools/illustrations/build.py --dishes`.
- Duplicate recipes removed (2026-12-07): `tools/recipes/dedupe.py` drops 545 near-duplicates from the ~33k pool
  before the 15,000 cap (242 of them were in the app), keeping the most complete version. Same dish = same title
  after ignoring numbering ("Crêpes II"), brackets and filler words, plus at least 60% shared foods (salt, pepper,
  water ignored); word-for-word identical steps with the same food test also count. Rebuilding changes recipe ids,
  so hearts saved on a test phone may point at other recipes once.
- Step pictures (2026-12-07): each recipe step shows small pictures of the foods it mentions, on the recipe page
  and (with names) in cook mode. `matching/StepFoods.kt` looks only for the recipe's own foods: by name (plurals
  too), by other names the recipe's ingredient list uses ("Kahlua" = liqueur, "scallions" = green onion), or by a
  clear last word ("oil" for olive oil). It shows nothing when unsure ("onion powder", "cream the butter",
  "peppers" when it can't tell which). About two thirds of all steps get pictures; `StepFoodsTest` prints the count.
- Next: step 6 (polish). Open product items: more realistic dish pictures (Lucas to choose), Google Play account.

## Notes
- Builds only run on GitHub Actions (`./gradlew assembleDebug testDebugUnitTest :matching:test lintDebug`).
  Never use laptop or Remote Control sessions. Green main auto-publishes the test APK.
- Keep billing (PRs 5, 6) and the recipe import (PR 7) working.
