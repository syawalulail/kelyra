package com.example.kelyra.data.payment

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Real Google Play Billing Library integration (com.android.billingclient:billing-ktx).
 *
 * POINT 4 FIX: previously "Google Play Billing" (see [GooglePlayBillingManager]) was
 * entirely fabricated client-side — `delay(900)`, then a made-up order ID, purchase
 * token, and even a made-up RSA "signature" string, always returning PURCHASED. No real
 * Play Store dialog ever opened and no real money ever changed hands, yet crystals were
 * credited as if it had. This class replaces that with the real Billing Library flow.
 *
 * [GooglePlayBillingManager] is kept as the explicit DEMO/sandbox path — the switch
 * between the two lives in PaymentGatewaySettings.googleTestSandboxMode (surfaced in
 * AdminScreen's Google Play Billing section) and is wired in MainViewModel.
 * confirmAndCompletePayment(). Demo mode is useful for UI/dev testing without needing a
 * Play Console listing; turn it off to use this real flow.
 *
 * Prerequisites this code cannot fabricate for you (external Play Console setup):
 *  - The app must be uploaded to at least an internal testing track.
 *  - In-app products with IDs matching GooglePlayBillingManager.AVAILABLE_SKUS'
 *    productId (e.g. "com.kelyra.crystals.50") must exist and be ACTIVE in Play Console.
 *  - The test Google account must be added as a license tester (Play Console > Setup >
 *    License testing), and the app installed from a testing track — a sideloaded debug
 *    APK cannot complete a real purchase.
 *  - PaymentGatewaySettings.googleBase64PublicKey must be the real Base64-encoded RSA
 *    public key from Play Console > Monetization setup, so [GooglePlayBillingManager.
 *    verifyPurchaseSignature] can actually verify purchases instead of trivially passing.
 *
 * NOTE: I could not compile or run this against the real Billing Library here (no
 * Android SDK/Gradle available in this environment) — please build it once in Android
 * Studio and report anything that doesn't match this Billing Library version's API.
 */
class RealGooglePlayBillingManager(context: Context) {

    sealed class PurchaseResult {
        data class Success(val purchase: Purchase) : PurchaseResult()
        data class Failed(val message: String) : PurchaseResult()
        object Cancelled : PurchaseResult()
    }

    private var pendingPurchase: CompletableDeferred<PurchaseResult>? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        val deferred = pendingPurchase
        pendingPurchase = null
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val purchase = purchases?.firstOrNull()
                if (purchase != null) {
                    deferred?.complete(PurchaseResult.Success(purchase))
                } else {
                    deferred?.complete(PurchaseResult.Failed("Google Play tidak mengembalikan data pembelian."))
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> deferred?.complete(PurchaseResult.Cancelled)
            else -> deferred?.complete(
                PurchaseResult.Failed(billingResult.debugMessage.ifBlank { "Kode error Google Play: ${billingResult.responseCode}" })
            )
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private var isConnected = false

    private suspend fun ensureConnected(): Boolean {
        if (isConnected && billingClient.isReady) return true
        return suspendCancellableCoroutine { cont ->
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnected = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                    if (cont.isActive) cont.resume(isConnected)
                }

                override fun onBillingServiceDisconnected() {
                    isConnected = false
                }
            })
        }
    }

    private suspend fun queryProductDetails(productId: String): ProductDetails? {
        if (!ensureConnected()) return null
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()
        return suspendCancellableCoroutine { cont ->
            billingClient.queryProductDetailsAsync(params) { billingResult, result ->
                val details = if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    result.firstOrNull()
                } else null
                if (cont.isActive) cont.resume(details)
            }
        }
    }

    /**
     * Launches the real Google Play purchase sheet for [productId] and suspends until a
     * result comes back through the Billing Library's purchase listener. [activity] is
     * required by the library to attach the purchase UI — pass the current foreground
     * Activity at call time, never store it across configuration changes.
     */
    suspend fun launchPurchase(activity: Activity, productId: String): PurchaseResult {
        if (!ensureConnected()) {
            return PurchaseResult.Failed("Gagal terhubung ke layanan Google Play Billing.")
        }
        val productDetails = queryProductDetails(productId)
            ?: return PurchaseResult.Failed(
                "Produk '$productId' tidak ditemukan/aktif di Google Play Console untuk aplikasi ini."
            )

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .build()
                )
            )
            .build()

        val deferred = CompletableDeferred<PurchaseResult>()
        pendingPurchase = deferred

        val launchResult = billingClient.launchBillingFlow(activity, flowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            pendingPurchase = null
            return PurchaseResult.Failed(
                launchResult.debugMessage.ifBlank { "Gagal membuka layar pembayaran Google Play." }
            )
        }
        return deferred.await()
    }

    /**
     * Consumes a completed purchase so the (consumable) crystal package can be bought
     * again. Must be called only after the purchase has been verified.
     */
    suspend fun consumePurchase(purchase: Purchase): Boolean {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return false
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        return suspendCancellableCoroutine { cont ->
            billingClient.consumeAsync(params) { billingResult, _ ->
                if (cont.isActive) cont.resume(billingResult.responseCode == BillingClient.BillingResponseCode.OK)
            }
        }
    }

    fun disconnect() {
        if (billingClient.isReady) billingClient.endConnection()
    }
}
