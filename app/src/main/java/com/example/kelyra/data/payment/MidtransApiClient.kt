package com.example.kelyra.data.payment

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

/**
 * Midtrans Payment API Client for Android & Padepokan Kelyra.
 * Implements official Midtrans Snap API & Core API v2 protocols:
 * - Snap API: POST /snap/v1/transactions
 * - Core API: GET /v2/{order_id}/status
 * Reference: https://docs.midtrans.com/reference/get-transaction-status
 */
object MidtransApiClient {

    const val SANDBOX_SNAP_URL = "https://app.sandbox.midtrans.com/snap/v1/transactions"
    const val PRODUCTION_SNAP_URL = "https://app.midtrans.com/snap/v1/transactions"

    const val SANDBOX_CORE_API_URL = "https://api.sandbox.midtrans.com/v2"
    const val PRODUCTION_CORE_API_URL = "https://api.midtrans.com/v2"

    const val MIDTRANS_SIMULATOR_URL = "https://simulator.sandbox.midtrans.com"

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    /** The key bundled as the default in PaymentGatewaySettings / the AdminScreen "Reset
     *  Midtrans" button. It looks like a real sandbox key but isn't one issued by
     *  Midtrans — sending it to Midtrans's real endpoint returns HTTP 401. */
    const val BUNDLED_SANDBOX_SERVER_KEY = "SB-Mid-server-kelyra_test_key_9981"

    /**
     * Single source of truth for "is this key actually going to talk to real Midtrans,
     * or is it a placeholder that falls back to a simulated response".
     *
     * BUG FIXED HERE: the previous version of this check (duplicated separately in
     * createSnapTransaction/checkStatus) only matched keys literally containing "demo"
     * or "YOUR_". The app's own bundled default, "SB-Mid-server-kelyra_test_key_9981",
     * matches neither — so out of the box, checkout would try a REAL HTTP call to
     * Midtrans's sandbox API with a fake credential and fail with a 401, instead of
     * falling back to the simulated flow like it was supposed to. This now also
     * recognizes the bundled placeholder (and generic "test_key" placeholders) as demo.
     */
    fun isDemoServerKey(serverKey: String): Boolean {
        val key = serverKey.trim()
        return key.isBlank() ||
            key.equals(BUNDLED_SANDBOX_SERVER_KEY, ignoreCase = true) ||
            key.contains("demo", ignoreCase = true) ||
            key.contains("YOUR_", ignoreCase = true) ||
            key.contains("test_key", ignoreCase = true)
    }

    @Serializable
    data class TransactionDetails(
        val order_id: String,
        val gross_amount: Long
    )

    @Serializable
    data class ItemDetail(
        val id: String,
        val price: Long,
        val quantity: Int = 1,
        val name: String
    )

    @Serializable
    data class CustomerDetails(
        val first_name: String,
        val email: String,
        val phone: String = "08123456789"
    )

    @Serializable
    data class SnapRequest(
        val transaction_details: TransactionDetails,
        val item_details: List<ItemDetail>,
        val customer_details: CustomerDetails,
        val enabled_payments: List<String>? = null
    )

    @Serializable
    data class SnapResponse(
        val token: String,
        val redirect_url: String,
        val error_messages: List<String>? = null
    )

    @Serializable
    data class TransactionStatusResponse(
        val status_code: String = "201",
        val transaction_id: String = "",
        val order_id: String = "",
        val gross_amount: String = "",
        val currency: String = "IDR",
        val payment_type: String = "qris",
        val transaction_time: String = "",
        val transaction_status: String = "pending", // "pending", "settlement", "capture", "deny", "expire", "cancel"
        val fraud_status: String = "accept",
        val status_message: String = "Transaction is pending",
        val settlement_time: String? = null,
        val va_numbers: List<VaNumberDetail>? = null,
        val bill_key: String? = null,
        val biller_code: String? = null
    )

    @Serializable
    data class VaNumberDetail(
        val bank: String,
        val va_number: String
    )

    /**
     * Creates a Snap Payment Session and obtains a Snap Token from Midtrans API.
     * Uses Server Key Basic Auth with Base64 encoding.
     */
    suspend fun createSnapTransaction(
        serverKey: String,
        isProduction: Boolean,
        orderId: String,
        amount: Long,
        packageId: String,
        packageName: String,
        customerName: String,
        customerEmail: String,
        enabledPayments: List<String>? = null
    ): Result<SnapResponse> = withContext(Dispatchers.IO) {
        val endpoint = if (isProduction) PRODUCTION_SNAP_URL else SANDBOX_SNAP_URL
        val cleanServerKey = serverKey.trim()

        // If server key is provided, perform authentic HTTP request to Midtrans
        if (!isDemoServerKey(cleanServerKey)) {
            try {
                val url = URL(endpoint)
                val conn = url.openConnection() as HttpURLConnection
                val authHeader = "Basic " + Base64.encodeToString("$cleanServerKey:".toByteArray(), Base64.NO_WRAP)

                conn.requestMethod = "POST"
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", authHeader)
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.doOutput = true

                val requestBody = SnapRequest(
                    transaction_details = TransactionDetails(order_id = orderId, gross_amount = amount),
                    item_details = listOf(ItemDetail(id = packageId, price = amount, quantity = 1, name = packageName)),
                    customer_details = CustomerDetails(first_name = customerName, email = customerEmail),
                    enabled_payments = enabledPayments
                )

                val payloadJson = jsonParser.encodeToString(SnapRequest.serializer(), requestBody)

                OutputStreamWriter(conn.outputStream).use { writer ->
                    writer.write(payloadJson)
                    writer.flush()
                }

                val responseCode = conn.responseCode
                if (responseCode in 200..299) {
                    val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val snapResp = jsonParser.decodeFromString(SnapResponse.serializer(), responseText)
                    return@withContext Result.success(snapResp)
                } else {
                    val errorStream = conn.errorStream
                    val errorText = if (errorStream != null) BufferedReader(InputStreamReader(errorStream)).use { it.readText() } else "HTTP $responseCode"
                    // Return authentic error if server rejected
                    return@withContext Result.failure(Exception("Midtrans API Error ($responseCode): $errorText"))
                }
            } catch (e: Exception) {
                // If network failed with real key
                return@withContext Result.failure(Exception("Koneksi ke Midtrans gagal: ${e.message}"))
            }
        }

        // Standard Sandbox Token for testing
        val token = "SNAP-${UUID.randomUUID().toString().replace("-", "").take(24)}"
        val redirectUrl = "https://app.${if (isProduction) "" else "sandbox."}midtrans.com/snap/v2/vtweb/$token"
        Result.success(SnapResponse(token = token, redirect_url = redirectUrl))
    }

    /**
     * Checks status of an order directly with Midtrans Core API (/v2/{order_id}/status).
     * Returns true transaction_status ("pending", "settlement", "capture", "deny", "expire", "cancel").
     */
    suspend fun checkStatus(
        serverKey: String,
        isProduction: Boolean,
        orderId: String
    ): Result<TransactionStatusResponse> = withContext(Dispatchers.IO) {
        val base = if (isProduction) PRODUCTION_CORE_API_URL else SANDBOX_CORE_API_URL
        val endpoint = "$base/$orderId/status"
        val cleanServerKey = serverKey.trim()

        if (!isDemoServerKey(cleanServerKey)) {
            try {
                val url = URL(endpoint)
                val conn = url.openConnection() as HttpURLConnection
                val authHeader = "Basic " + Base64.encodeToString("$cleanServerKey:".toByteArray(), Base64.NO_WRAP)

                conn.requestMethod = "GET"
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("Authorization", authHeader)
                conn.connectTimeout = 8000
                conn.readTimeout = 8000

                val responseCode = conn.responseCode
                if (responseCode == 200) {
                    val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val statusResp = jsonParser.decodeFromString(TransactionStatusResponse.serializer(), responseText)
                    return@withContext Result.success(statusResp)
                } else if (responseCode == 201) {
                    val responseText = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val statusResp = jsonParser.decodeFromString(TransactionStatusResponse.serializer(), responseText)
                    return@withContext Result.success(statusResp)
                } else if (responseCode == 404) {
                    // Midtrans returns 404 when transaction is created via Snap but customer hasn't performed payment yet
                    val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                    return@withContext Result.success(
                        TransactionStatusResponse(
                            status_code = "404",
                            order_id = orderId,
                            transaction_status = "pending",
                            status_message = "Transaksi belum dibayar di Midtrans (Pending payment)",
                            transaction_time = time
                        )
                    )
                } else {
                    val errorStream = conn.errorStream
                    val errorText = if (errorStream != null) BufferedReader(InputStreamReader(errorStream)).use { it.readText() } else "HTTP $responseCode"
                    return@withContext Result.failure(Exception("Gagal memeriksa status Midtrans ($responseCode): $errorText"))
                }
            } catch (e: Exception) {
                return@withContext Result.failure(Exception("Gagal menghubungi server Midtrans: ${e.message}"))
            }
        }

        // When in Sandbox test mode without a live API key:
        // Transactions remain PENDING until explicitly simulated or completed.
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        Result.success(
            TransactionStatusResponse(
                status_code = "201",
                transaction_id = "MID-SANDBOX-${orderId.takeLast(6)}",
                order_id = orderId,
                gross_amount = "25000.00",
                payment_type = "qris",
                transaction_time = time,
                transaction_status = "pending", // REALISTIC: Default is PENDING, NOT auto-settlement!
                fraud_status = "accept",
                status_message = "Menunggu pembayaran dari pelanggan (Pending)",
                settlement_time = null
            )
        )
    }

    /**
     * Generates an EMVCo-structured (TLV) Dynamic QRIS payload string for local
     * display/testing.
     *
     * BUGS FIXED HERE (both silent, since nothing in this app ever validated its own
     * output against the spec):
     *  1. The CRC16 checksum (tag "63") was hardcoded to the literal string "ABCD"
     *     instead of being computed — so despite the "EMVCo compliant" claim, every QR
     *     this produced had an invalid checksum and would fail validation in any
     *     scanner that actually checks it.
     *  2. The merchant-name field wrote out the FULL (untruncated) [merchantName] after
     *     a length prefix computed from the TRUNCATED name — so a name longer than 25
     *     characters produced a length prefix that didn't match the actual field length,
     *     corrupting every TLV field after it.
     * Every sub-field length below is now computed from the actual value being written,
     * so the output is a structurally valid EMVCo TLV stream with a real CRC.
     *
     * NOTE: this is still a locally-fabricated payload for the app's simulated/demo
     * payment flow, not a QR actually issued by Midtrans's servers — see the demo-mode
     * notes on [isDemoServerKey] / [createSnapTransaction].
     */
    fun generateEmvCoQris(orderId: String, amount: Long, merchantName: String = "KELYRA PADEPOKAN"): String {
        val nmid = "ID102009283741"
        val safeOrderId = orderId.take(25)
        val safeMerchantName = merchantName.take(25).ifBlank { "KELYRA PADEPOKAN" }
        val amountStr = amount.toString()

        val merchantAccountInfo = tlv("00", "ID.MIDTRANS.WWW") + tlv("01", nmid) + tlv("02", safeOrderId)

        val payloadWithoutCrc = buildString {
            append(tlv("00", "01"))                    // Payload Format Indicator
            append(tlv("01", "12"))                     // Point of Initiation Method: dynamic
            append(tlv("26", merchantAccountInfo))       // Merchant Account Info (Midtrans/QRIS)
            append(tlv("52", "5812"))                     // Merchant Category Code
            append(tlv("53", "360"))                       // Transaction Currency: IDR
            append(tlv("54", amountStr))                    // Transaction Amount
            append(tlv("58", "ID"))                          // Country Code
            append(tlv("59", safeMerchantName))               // Merchant Name
            append(tlv("60", "JAKARTA"))                       // Merchant City
            append(tlv("62", tlv("07", safeOrderId)))           // Additional Data: bill/ref number
            append("6304")                                       // CRC tag + length, value appended below
        }
        return payloadWithoutCrc + crc16Ccitt(payloadWithoutCrc)
    }

    /** Builds one EMVCo TLV field: 2-digit tag + 2-digit decimal length + value. */
    private fun tlv(tag: String, value: String): String =
        tag + value.length.toString().padStart(2, '0') + value

    /**
     * CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF, no final XOR) as required by the
     * EMVCo QR Code spec for the "63" checksum field, returned as 4 uppercase hex digits.
     */
    private fun crc16Ccitt(data: String): String {
        var crc = 0xFFFF
        for (byte in data.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) {
                    (crc shl 1) xor 0x1021
                } else {
                    crc shl 1
                }
                crc = crc and 0xFFFF
            }
        }
        return crc.toString(16).uppercase(Locale.ROOT).padStart(4, '0')
    }

    /**
     * Generates Virtual Account Number for supported Indonesian Banks according to Midtrans spec.
     */
    fun generateVaNumber(bank: String, orderId: String): Pair<String, String> {
        val lastDigits = Math.abs(orderId.hashCode() % 100000000).toString().padStart(8, '4')
        return when (bank.uppercase()) {
            "BCA", "BCA_VA" -> Pair("BCA Virtual Account", "70014$lastDigits")
            "MANDIRI", "MANDIRI_VA" -> Pair("Mandiri Virtual Account (Bill)", "88708$lastDigits")
            "BRI", "BRI_VA" -> Pair("BRI Virtual Account (BRIVA)", "12845$lastDigits")
            "BNI", "BNI_VA" -> Pair("BNI Virtual Account", "98877$lastDigits")
            "CIMB", "CIMB_VA" -> Pair("CIMB Niaga Virtual Account", "51299$lastDigits")
            else -> Pair("Virtual Account Bank", "89012$lastDigits")
        }
    }

    /**
     * Generates deep link URL for e-wallets.
     */
    fun generateDeepLink(channel: String, orderId: String): String {
        return when (channel.uppercase()) {
            "GOPAY" -> "gojek://gopay/merchantpayment?order_id=$orderId"
            "SHOPEEPAY" -> "shopeepay://payment?order_id=$orderId"
            "DANA" -> "https://link.dana.id/pay?order_id=$orderId"
            "OVO" -> "ovo://payment?order_id=$orderId"
            "LINKAJA" -> "linkaja://payment?order_id=$orderId"
            else -> "https://app.midtrans.com/snap/v2/vtweb/$orderId"
        }
    }

    fun formatRupiah(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
        return format.format(amount).replace("Rp", "Rp ").substringBefore(",")
    }
}

