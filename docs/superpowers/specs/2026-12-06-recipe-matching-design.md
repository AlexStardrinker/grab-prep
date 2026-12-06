# Ingredient-to-recipe matching: design

Status: approved by Lucas on 2026-12-06 ("just approve the PRs automatically"). Items marked *(guess)* are Claude's calls, open to change.

Main use case: cook tonight without going shopping. Using up food is a secondary benefit.

## Intent
Someone in their kitchen enters the food they have (search plus quick picks). The app lists recipes they can make, best match first, and shows what each one is missing. Fully offline, no account.

## Goals
- Fast, offline matching over a bundled recipe dataset (dataset chosen in a separate thread).
- Clear "uses N of yours, missing: X, Y" on every result.
- Ingredient entry that is quick with one thumb: type-ahead search and quick-pick chips.

## Non-goals (for now)
- Quantities and unit conversion. Matching is on ingredient presence only.
- Substitutions ("use yogurt instead of sour cream").
- Diet filters, cuisine filters, shopping lists.

## Anti-goals
- Any network call or account in the matching path.
- Results dominated by trivial recipes that use none of the user's food.

## Ranking (decided by Lucas, 2026-12-06)
1. **Ready to cook** first: recipes missing 0 or 1 required ingredients (0 before 1).
2. Within each group, and for the rest: more of the user's ingredients used ranks higher.
3. Tie-breaks *(guess)*: higher share of the recipe covered, then fewer missing, then title A-Z.
4. Recipes that use none of the user's ingredients are hidden *(guess)*.

## Matching rules *(guess)*
- **Staples** (salt, pepper, oil, water) count as always on hand and never appear as missing. A setting turns this off.
- **Normalisation**: lowercase, trim, drop preparation words ("chopped", "fresh"), strip simple plurals ("tomatoes" -> "tomato"), and an alias table ("scallion" -> "green onion").
- **Specific covers general**: "cheddar cheese" in the kitchen covers a recipe's "cheese", except for compound foods that are a different thing ("peanut butter" does not cover "butter").
- **Optional ingredients** in a recipe (garnishes) never count as missing.

## Ingredient entry *(guess)*
- Search matches prefixes and words inside names and aliases as you type.
- Quick picks: the ingredients that appear in the most recipes, merged with the user's recently used ones.

## Approaches considered
- **Standalone pure-Kotlin module (chosen)**: no Android dependencies, unit-tested on the JVM, plugged into the app skeleton being built in another thread. Avoids two competing project setups.
- Matching inside Room SQL queries: fast on large data but hard to test, ties logic to the database schema before the dataset is chosen.
- Build inside the app module directly: blocked on the skeleton and harder to test in isolation.

## Shape of the module
- `Ingredient(id, name, aliases)`, `Recipe(id, title, ingredients: List<RecipeIngredient(ingredientId, optional)>)`.
- `IngredientNormalizer` (plurals, aliases), `IngredientSearch` (type-ahead, quick picks), `RecipeMatcher.rank(pantry, recipes, options) -> List<RecipeMatch(recipe, used, missing, readyToCook)>`.

## Left to the builder
- Exact plural rules and initial alias table (small, extend with the dataset).
- Performance: linear scan is fine for a few thousand recipes; add an inverted index if the dataset is larger.
