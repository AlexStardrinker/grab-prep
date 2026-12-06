package com.grabprep.app.billing

import org.junit.Assert.assertEquals
import org.junit.Test

class UnlockRulesTest {
    private fun purchase(
        state: OwnedPurchase.State,
        acknowledged: Boolean = true,
        product: String = UNLOCK_PRODUCT_ID,
        token: String = "token-1",
    ) = OwnedPurchase(listOf(product), state, token, acknowledged)

    @Test
    fun noPurchasesMeansLocked() {
        assertEquals(UnlockDecision(UnlockStatus.Locked, emptyList()), UnlockRules.decide(emptyList()))
    }

    @Test
    fun paidUnlockUnlocks() {
        val decision = UnlockRules.decide(listOf(purchase(OwnedPurchase.State.Purchased)))
        assertEquals(UnlockStatus.Unlocked, decision.status)
        assertEquals(emptyList<String>(), decision.tokensToAcknowledge)
    }

    @Test
    fun newPaidUnlockIsAcknowledged() {
        val decision = UnlockRules.decide(listOf(purchase(OwnedPurchase.State.Purchased, acknowledged = false)))
        assertEquals(UnlockStatus.Unlocked, decision.status)
        assertEquals(listOf("token-1"), decision.tokensToAcknowledge)
    }

    @Test
    fun pendingPaymentDoesNotUnlockOrAcknowledge() {
        val decision = UnlockRules.decide(listOf(purchase(OwnedPurchase.State.Pending, acknowledged = false)))
        assertEquals(UnlockStatus.Pending, decision.status)
        assertEquals(emptyList<String>(), decision.tokensToAcknowledge)
    }

    @Test
    fun otherProductsAreIgnored() {
        val decision = UnlockRules.decide(listOf(purchase(OwnedPurchase.State.Purchased, product = "something_else")))
        assertEquals(UnlockStatus.Locked, decision.status)
        assertEquals(emptyList<String>(), decision.tokensToAcknowledge)
    }

    @Test
    fun paidBeatsPending() {
        val decision = UnlockRules.decide(
            listOf(
                purchase(OwnedPurchase.State.Pending, token = "a"),
                purchase(OwnedPurchase.State.Purchased, token = "b"),
            ),
        )
        assertEquals(UnlockStatus.Unlocked, decision.status)
    }

    @Test
    fun savedUnlockHoldsWhenPlayCannotBeReached() {
        assertEquals(UnlockStatus.Unlocked, UnlockRules.effectiveStatus(savedUnlocked = true, playStatus = null))
        assertEquals(UnlockStatus.Locked, UnlockRules.effectiveStatus(savedUnlocked = false, playStatus = null))
    }

    @Test
    fun playAnswerWinsOverSavedUnlock() {
        // A refund: the phone remembers an unlock, but Play no longer lists the purchase.
        assertEquals(UnlockStatus.Locked, UnlockRules.effectiveStatus(savedUnlocked = true, playStatus = UnlockStatus.Locked))
        assertEquals(UnlockStatus.Unlocked, UnlockRules.effectiveStatus(savedUnlocked = false, playStatus = UnlockStatus.Unlocked))
    }
}
