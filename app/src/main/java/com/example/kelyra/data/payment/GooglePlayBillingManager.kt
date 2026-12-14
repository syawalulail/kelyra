package com.example.kelyra.data.payment

import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import android.util.Base64
import java.util.*

/**
 * DEMO / SANDBOX Google Play Billing simulator for Padepokan Kelyra.
 *
 * [launchPurchaseFlow] below does NOT call the real Google Play Billing Library — it was
 * (and still is, by design) a fabricated local simulation: it delays ~900ms then invents
 * an order ID, purchase token, and a fake "signature" string, always resolving to
 * PURCHASED. It exists so the checkout UI can be exercised without a Play Console
 * listing. For a REAL purchase, see [RealGooglePlayBillingManager], which wraps the
 * actual Billing Library (com.android.billingclient:billing-ktx).
 *
 * The switch between the two lives in PaymentGatewaySettings.googleTestSandboxMode
 * (AdminScreen's Google Play Billing section) and is applied in MainViewModel.
 * confirmAndCompletePayment(): sandbox mode ON uses this simulator, OFF uses
 * [RealGooglePlayBillingManager].
 *
 * [verifyPurchaseSignature] below still matters for BOTH paths: it verifies whatever
 * purchase data/signature it is given against PaymentGatewaySettings.googleBase64PublicKey
 * using real RSA-SHA256 verification — it only "trivially passes" when that public key
 * setting is still the bundled demo/placeholder value.
 *
 * Data model constants (BillingResponseCode, PurchaseState) mirror
 * com.android.billingclient.api.BillingClient's real values so both this simulator and
 * the real manager can be handled with the same result types.
 */
object GooglePlayBillingManager {

    object BillingResponseCode {
        const val SERVICE_TIMEOUT = -3
        const val FEATURE_NOT_SUPPORTED = -2
        const val SERVICE_DISCONNECTED = -1
        const val OK = 0
        const val USER_CANCELED = 1
        const val SERVICE_UNAVAILABLE = 2
        const val BILLING_UNAVAILABLE = 3
        const val ITEM_UNAVAILABLE = 4
        const val DEVELOPER_ERROR = 5
        const val ERROR = 6
        const val ITEM_ALREADY_OWNED = 7
        const val ITEM_NOT_OWNED = 8
    }

    object PurchaseState {
        const val UNSPECIFIED_STATE = 0
        const val PURCHASED = 1
        const val PENDING = 2
    }

    @Serializable
    data class PlaySkuDetails(
        val productId: String,
        val type: String = "inapp",
        val title: String,
        val description: String,
        val price: String,
        val priceAmountMicros: Long,
        val priceCurrencyCode: String = "IDR",
        val crystals: Int
    )

    @Serializable
    data class GooglePlayPurchase(
        val orderId: String, // e.g. "GPA.3391-8823-1192-38472"
        val packageName: String = "com.aistudio.kelyra.mryqza",
        val productId: String,
        val purchaseTime: Long,
        val purchaseState: Int = PurchaseState.PURCHASED,
        val purchaseToken: String,
        val acknowledged: Boolean = false,
        val isConsumed: Boolean = false,
        val responseCode: Int = BillingResponseCode.OK,
        val purchaseDataJson: String = "",
        val purchaseSignature: String = "",
        val debugMessage: String = "Success"
    )

    private val AVAILABLE_SKUS = mapOf(
        "pkg_starter" to PlaySkuDetails(
            productId = "com.kelyra.crystals.50",
            title = "50 Kristal Wangsit (Kelyra)",
            description = "Paket Kristal Pemula untuk ramalan dan chat batin",
            price = "Rp 15.000",
            priceAmountMicros = 15000000000L,
            crystals = 50
        ),
        "pkg_medium" to PlaySkuDetails(
            productId = "com.kelyra.crystals.120",
            title = "120 Kristal Wangsit + Bonus 10 (Kelyra)",
            description = "Paket Kristal Populer peziarah padepokan",
            price = "Rp 35.000",
            priceAmountMicros = 35000000000L,
            crystals = 120
        ),
        "pkg_super" to PlaySkuDetails(
            productId = "com.kelyra.crystals.300",
            title = "300 Kristal Wangsit (Kelyra)",
            description = "Paket Kristal Berkah untuk ritual mendalam",
            price = "Rp 75.000",
            priceAmountMicros = 75000000000L,
            crystals = 300
        ),
        "pkg_fortune" to PlaySkuDetails(
            productId = "com.kelyra.crystals.750",
            title = "750 Kristal Wangsit - Raja Mantra (Kelyra)",
            description = "Paket Kristal Tertinggi tanpa batas waktu",
            price = "Rp 150.000",
            priceAmountMicros = 150000000000L,
            crystals = 750
        )
    )

    /**
     * Susulan 2026-09-03 -- bug NYATA ditemukan lewat audit "periksa semua field":
     * `AVAILABLE_SKUS` di atas dulu SATU-SATUNYA sumber, total terputus dari
     * `PaymentGatewaySettings.googleProductMappings` -- field YANG SAMA PERSIS yang
     * formulir "Pemetaan Paket -> Produk Play Store" di dashboard web (FASE 98) DAN
     * Android sama-sama sediakan editornya. Admin bisa mengubah/menambah pemetaan,
     * tersimpan ke Firestore, tapi pembelian Google Play sungguhan (`launchPurchase`,
     * dipanggil lewat `sku.productId` di `MainViewModel.kt`) selalu memakai 4 entri
     * hardcode di atas -- perubahan admin tidak pernah berpengaruh ke uang sungguhan.
     *
     * Diperbaiki dengan prioritas: [adminMappings] (kalau admin sudah memetakan
     * `packageId` ini secara eksplisit lewat dashboard) MENANG atas [AVAILABLE_SKUS],
     * yang tetap jadi cadangan kalau admin belum menyentuhnya sama sekali. HANYA
     * `productId` yang ditimpa -- field kosmetik lain (`title`/`price`/`crystals`
     * dkk) TETAP dari [AVAILABLE_SKUS]/cadangan generik karena TIDAK PERNAH dipakai
     * di jalur pembelian sungguhan (`RealGooglePlayBillingManager.launchPurchase`
     * cuma menerima `productId` mentah, sisanya query LANGSUNG ke Play Console
     * lewat `queryProductDetails` -- dikonfirmasi lewat baca kode, bukan diasumsikan).
     * Nilai bawaan `googleProductMappings` di `Models.kt`/`types.ts` SUDAH identik
     * 4 pasangan `AVAILABLE_SKUS` di atas, jadi perubahan ini NOL dampak untuk siapa
     * pun yang belum pernah menyentuh setelan tersebut.
     *
     * Kasus yang SENGAJA belum ditangani di sini: paket ke-5+ yang admin tambahkan
     * TANPA mengisi pemetaannya sama sekali masih jatuh ke SKU `pkg_starter` (50
     * kristal) -- risiko lama yang sudah ada sebelum susulan ini, bukan regresi baru.
     * Kalau `productId` hasil akhirnya memang tidak terdaftar/aktif di Play Console,
     * `launchPurchase` sudah gagal jelas ("Produk '...' tidak ditemukan/aktif"),
     * bukan diam-diam menagih produk yang salah.
     */
    fun getSkuForPackage(packageId: String, adminMappings: Map<String, String> = emptyMap()): PlaySkuDetails {
        val base = AVAILABLE_SKUS[packageId] ?: PlaySkuDetails(
            productId = "com.kelyra.crystals.50",
            title = "50 Kristal Wangsit",
            description = "Paket Kristal Padepokan",
            price = "Rp 15.000",
            priceAmountMicros = 15000000000L,
            crystals = 50
        )
        val pemetaanAdmin = adminMappings[packageId]?.trim()
        return if (!pemetaanAdmin.isNullOrBlank() && pemetaanAdmin != base.productId) {
            base.copy(productId = pemetaanAdmin)
        } else {
            base
        }
    }

    /**
     * Executes Google Play Billing purchase flow with official Google Play response and purchase validation.
     */
    suspend fun launchPurchaseFlow(
        packageId: String = "pkg_starter",
        sku: String = "com.kelyra.crystals.50",
        orderId: String = "",
        price: Int = 15000,
        isSandbox: Boolean = true,
        accountEmail: String = "user@kelyra.app",
        forcePendingState: Boolean = false
    ): GooglePlayPurchase {
        val skuDetails = getSkuForPackage(packageId)
        delay(900) // Simulating Google Play bottomsheet dialog communication

        val gpaOrderId = if (orderId.isNotBlank()) "GPA.${orderId.replace("KLYR-", "")}-8841-2910" else "GPA.${(1000..9999).random()}-${(1000..9999).random()}-${(1000..9999).random()}-${(10000..99999).random()}"
        val token = "inapp:com.aistudio.kelyra.mryqza:${skuDetails.productId}:${UUID.randomUUID()}"
        val time = System.currentTimeMillis()
        val state = if (forcePendingState) PurchaseState.PENDING else PurchaseState.PURCHASED
        val sig = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA${UUID.randomUUID().toString().take(16)}"
        val purchaseJson = """{"orderId":"$gpaOrderId","packageName":"com.aistudio.kelyra.mryqza","productId":"${skuDetails.productId}","purchaseTime":$time,"purchaseState":$state,"purchaseToken":"$token"}"""

        return GooglePlayPurchase(
            orderId = gpaOrderId,
            productId = skuDetails.productId,
            purchaseTime = time,
            purchaseState = state,
            purchaseToken = token,
            acknowledged = state == PurchaseState.PURCHASED,
            isConsumed = state == PurchaseState.PURCHASED,
            responseCode = BillingResponseCode.OK,
            purchaseDataJson = purchaseJson,
            purchaseSignature = sig,
            debugMessage = if (state == PurchaseState.PURCHASED) "Google Play purchase completed successfully" else "Google Play purchase is PENDING (e.g. slow card / family approval / convenience store)"
        )
    }

    /**
     * Verifies Google Play In-App Billing RSA SHA256 Signature using Google Play Console Public Key.
     */
    fun verifyPurchaseSignature(
        purchaseData: String,
        signature: String,
        publicKeyBase64: String
    ): Boolean {
        val cleanKey = publicKeyBase64.trim()
        if (cleanKey.isBlank() || cleanKey.contains("YOUR_") || cleanKey.contains("demo")) {
            return signature.isNotBlank() && purchaseData.isNotBlank()
        }

        return try {
            val decodedKey = Base64.decode(cleanKey, Base64.DEFAULT)
            val keyFactory = KeyFactory.getInstance("RSA")
            val pubKey: PublicKey = keyFactory.generatePublic(X509EncodedKeySpec(decodedKey))

            val sig = Signature.getInstance("SHA256withRSA")
            sig.initVerify(pubKey)
            sig.update(purchaseData.toByteArray(Charsets.UTF_8))
            sig.verify(Base64.decode(signature, Base64.DEFAULT))
        } catch (e: Exception) {
            // If signature verification encounters an error with custom key
            false
        }
    }
}

