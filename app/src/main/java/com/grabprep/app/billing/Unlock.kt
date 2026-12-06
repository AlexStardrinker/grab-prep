package com.grabprep.app.billing

/** The Play Console product id of the one-time unlock. It must match the product set up there. */
const val UNLOCK_PRODUCT_ID = "full_unlock"

enum class UnlockStatus {
    /** Free version. */
    Locked,

    /** Bought, but the payment hasn't cleared yet (for example, cash at a shop). */
    Pending,

    /** Everything is unlocked. */
    Unlocked,
}

/** A purchase as Google Play reports it, reduced to what the unlock logic needs. */
data class OwnedPurchase(
    val productIds: List<String>,
    val state: State,
    val token: String,
    val acknowledged: Boolean,
) {
    enum class State { Purchased, Pending, Unknown }
}

/** What to do after Google Play tells us which purchases this Google account owns. */
data class UnlockDecision(
    val status: UnlockStatus,
    /** Purchases that must be acknowledged, or Google refunds them after 3 days. */
    val tokensToAcknowledge: List<String>,
)

/** Pure decision logic, kept apart from the Play Billing client so it can be unit tested. */
object UnlockRules {
    fun decide(purchases: List<OwnedPurchase>): UnlockDecision {
        val unlockPurchases = purchases.filter { UNLOCK_PRODUCT_ID in it.productIds }
        val paid = unlockPurchases.filter { it.state == OwnedPurchase.State.Purchased }
        val status = when {
            paid.isNotEmpty() -> UnlockStatus.Unlocked
            unlockPurchases.any { it.state == OwnedPurchase.State.Pending } -> UnlockStatus.Pending
            else -> UnlockStatus.Locked
        }
        return UnlockDecision(
            status = status,
            tokensToAcknowledge = paid.filterNot { it.acknowledged }.map { it.token },
        )
    }

    /**
     * Combines the saved unlock with the latest answer from Google Play.
     *
     * [playStatus] is null when Play couldn't be asked (offline, Play Store missing or busy).
     * Then the saved unlock stands, so a paying user keeps everything offline.
     * When Play does answer, its answer wins, so a refunded purchase locks again.
     */
    fun effectiveStatus(savedUnlocked: Boolean, playStatus: UnlockStatus?): UnlockStatus =
        playStatus ?: if (savedUnlocked) UnlockStatus.Unlocked else UnlockStatus.Locked
}
