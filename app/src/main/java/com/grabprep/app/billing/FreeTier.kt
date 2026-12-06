package com.grabprep.app.billing

/**
 * What the free version shows before the one-time unlock.
 *
 * Confirmed by Lucas (2026-12-06): free users see the best 3 recipe matches for their
 * kitchen, and the unlock shows every match. The unlock price ($3.99) is set in Play Console. The kitchen list, ingredient suggestions and
 * quick picks stay fully free, so people can see the app working before they pay.
 */
object FreeTier {
    /** How many recipe suggestions the free version shows. */
    const val FREE_RECIPE_SUGGESTIONS = 3

    /** Splits a ranked list into what this user can see and how many more the unlock would show. */
    fun <T> limit(ranked: List<T>, unlocked: Boolean): Limited<T> =
        if (unlocked || ranked.size <= FREE_RECIPE_SUGGESTIONS) {
            Limited(ranked, hiddenCount = 0)
        } else {
            Limited(ranked.take(FREE_RECIPE_SUGGESTIONS), hiddenCount = ranked.size - FREE_RECIPE_SUGGESTIONS)
        }

    data class Limited<T>(val visible: List<T>, val hiddenCount: Int)
}
