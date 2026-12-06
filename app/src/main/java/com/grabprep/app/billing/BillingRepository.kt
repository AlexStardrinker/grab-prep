package com.grabprep.app.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one-time unlock through Google Play Billing: buying it, restoring it on a new phone or
 * after a reinstall, and remembering it offline. No account of our own: Google Play holds the
 * record of the purchase against the user's Google account.
 */
class BillingRepository(
    context: Context,
    private val cache: UnlockCache,
    /** True in debug builds: lets a sideloaded copy try the unlocked app without Google Play. */
    private val testUnlockAllowed: Boolean,
) {
    private val _status = MutableStateFlow(currentStatus(playStatus = null))
    val status: StateFlow<UnlockStatus> = _status.asStateFlow()

    /** The unlock's price in the user's currency, as Google Play shows it. Null until loaded. */
    private val _price = MutableStateFlow<String?>(null)
    val price: StateFlow<String?> = _price.asStateFlow()

    /** A short notice to show once, such as "Your unlock is restored". */
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private var productDetails: ProductDetails? = null
    private var restoreRequested = false

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    val testUnlocked: Boolean get() = testUnlockAllowed && cache.testUnlocked

    /** Checks the price and the user's purchases with Google Play. Safe to call often. */
    fun refresh() {
        when (client.connectionState) {
            BillingClient.ConnectionState.CONNECTED -> {
                loadProductDetails()
                loadPurchases()
            }
            BillingClient.ConnectionState.DISCONNECTED -> client.startConnection(connectionListener)
            else -> Unit // Connecting: the listener below refreshes once connected.
        }
    }

    /** Opens Google Play's purchase sheet for the unlock. */
    fun buy(activity: Activity) {
        val details = productDetails
        if (details == null) {
            if (testUnlockAllowed) {
                cache.testUnlocked = true
                _status.value = UnlockStatus.Unlocked
                _notice.value = "Test unlock turned on. This only works in test builds: " +
                    "real purchases need the app from Google Play."
            } else {
                _notice.value = "Google Play isn't reachable right now. Check your connection and try again."
                refresh()
            }
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()),
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        when (result.responseCode) {
            BillingResponseCode.OK, BillingResponseCode.USER_CANCELED -> Unit
            BillingResponseCode.ITEM_ALREADY_OWNED -> loadPurchases()
            else -> _notice.value = "The purchase couldn't start. Please try again."
        }
    }

    /** Asks Google Play again for this Google account's purchases and says what it found. */
    fun restore() {
        restoreRequested = true
        if (client.connectionState == BillingClient.ConnectionState.CONNECTED) {
            loadPurchases()
        } else {
            refresh()
        }
    }

    /** Debug builds only: go back to the free version to try the purchase screen again. */
    fun resetTestUnlock() {
        cache.testUnlocked = false
        _status.value = currentStatus(playStatus = null)
    }

    fun clearNotice() {
        _notice.value = null
    }

    private val connectionListener = object : BillingClientStateListener {
        override fun onBillingSetupFinished(result: BillingResult) {
            if (result.responseCode == BillingResponseCode.OK) {
                loadProductDetails()
                loadPurchases()
            } else if (restoreRequested) {
                restoreRequested = false
                _notice.value = "Couldn't reach Google Play. Check your connection and try again."
            }
        }

        override fun onBillingServiceDisconnected() {
            // Automatic reconnection is on: the next call reconnects by itself.
        }
    }

    private fun loadProductDetails() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(UNLOCK_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        client.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingResponseCode.OK) {
                val details = queryResult.productDetailsList.firstOrNull { it.productId == UNLOCK_PRODUCT_ID }
                productDetails = details
                _price.value = details?.oneTimePurchaseOfferDetails?.formattedPrice
            }
        }
    }

    private fun loadPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { result, purchases ->
            val userAsked = restoreRequested
            restoreRequested = false
            if (result.responseCode != BillingResponseCode.OK) {
                // Play couldn't answer: keep whatever the phone remembers.
                if (userAsked) _notice.value = "Couldn't reach Google Play. Check your connection and try again."
                return@queryPurchasesAsync
            }
            val decision = UnlockRules.decide(purchases.map { it.toOwned() })
            cache.unlocked = decision.status == UnlockStatus.Unlocked
            _status.value = currentStatus(playStatus = decision.status)
            decision.tokensToAcknowledge.forEach(::acknowledge)
            if (userAsked) {
                _notice.value = when (decision.status) {
                    UnlockStatus.Unlocked -> "Your unlock is restored. Enjoy every recipe!"
                    UnlockStatus.Pending -> "Your payment is still being processed. We'll unlock as soon as it clears."
                    UnlockStatus.Locked -> "No purchase found for the Google account on this phone."
                }
            }
        }
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingResponseCode.OK -> {
                // This list holds only the new purchases, so it can unlock but never lock.
                val decision = UnlockRules.decide(purchases.orEmpty().map { it.toOwned() })
                when (decision.status) {
                    UnlockStatus.Unlocked -> {
                        cache.unlocked = true
                        _status.value = UnlockStatus.Unlocked
                        _notice.value = "Thank you! Every recipe is now unlocked."
                    }
                    UnlockStatus.Pending -> if (_status.value != UnlockStatus.Unlocked) {
                        _status.value = UnlockStatus.Pending
                        _notice.value = "Thanks! We'll unlock everything as soon as your payment clears."
                    }
                    UnlockStatus.Locked -> Unit
                }
                decision.tokensToAcknowledge.forEach(::acknowledge)
            }
            BillingResponseCode.USER_CANCELED -> Unit
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restoreRequested = true
                loadPurchases()
            }
            else -> _notice.value = "The purchase didn't go through. You haven't been charged. Please try again."
        }
    }

    private fun acknowledge(token: String) {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
        // If this fails, the next refresh finds the purchase still unacknowledged and tries again.
        client.acknowledgePurchase(params) { }
    }

    private fun currentStatus(playStatus: UnlockStatus?): UnlockStatus =
        if (testUnlocked) {
            UnlockStatus.Unlocked
        } else {
            UnlockRules.effectiveStatus(savedUnlocked = cache.unlocked, playStatus = playStatus)
        }

    private fun Purchase.toOwned() = OwnedPurchase(
        productIds = products,
        state = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> OwnedPurchase.State.Purchased
            Purchase.PurchaseState.PENDING -> OwnedPurchase.State.Pending
            else -> OwnedPurchase.State.Unknown
        },
        token = purchaseToken,
        acknowledged = isAcknowledged,
    )
}
