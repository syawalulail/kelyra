package com.example.kelyra.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kelyra.data.db.UserEntity
import com.example.kelyra.data.model.*
import com.example.kelyra.data.payment.GooglePlayBillingManager
import com.example.kelyra.data.payment.MidtransApiClient
import com.example.kelyra.data.payment.RealGooglePlayBillingManager
import com.example.kelyra.data.repository.KelyraRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: KelyraRepository = KelyraRepository.getInstance()
) : ViewModel() {

    val currentUser: StateFlow<User?> = repository.currentUser
    val registeredUsers: StateFlow<List<UserEntity>> = repository.registeredUsers
    val currentLanguage: StateFlow<String> = repository.currentLanguage
    val dukuns: StateFlow<List<Dukun>> = repository.dukuns
    val packages: StateFlow<List<PackageDef>> = repository.packages
    val missions: StateFlow<List<Mission>> = repository.missions
    val notifications: StateFlow<List<NotificationItem>> = repository.notifications
    val weeklyChallenge: StateFlow<WeeklyChallenge> = repository.weeklyChallenge
    val consultations: StateFlow<List<Consultation>> = repository.consultations
    val transactions: StateFlow<List<WalletTransaction>> = repository.transactions
    val chatHistories: StateFlow<Map<String, List<ChatMessage>>> = repository.chatHistories
    val paymentSettings: StateFlow<PaymentGatewaySettings> = repository.paymentSettings
    val paymentOrders: StateFlow<List<PaymentOrder>> = repository.paymentOrders
    val promoCodes: StateFlow<List<PromoCode>> = repository.promoCodes
    val revenueStats: StateFlow<List<RevenueDataPoint>> = repository.revenueStats
    val isFortuneCardEnabled: StateFlow<Boolean> = repository.isFortuneCardEnabled

    /** Susulan 2026-09-04 -- lihat `RegionPricing`/`KelyraRepository.isIndonesiaRegion`.
     * Passthrough biasa (bukan StateFlow) -- nilainya sekali dibaca saat repository
     * dibuat, tidak berubah selama sesi. */
    val isIndonesiaRegion: Boolean = repository.isIndonesiaRegion

    val appTaglineId: StateFlow<String> = repository.appTaglineId
    val appTaglineEn: StateFlow<String> = repository.appTaglineEn

    private val _selectedDukun = MutableStateFlow<Dukun?>(null)
    val selectedDukun: StateFlow<Dukun?> = _selectedDukun.asStateFlow()

    private val _currentConsultation = MutableStateFlow<Consultation?>(null)
    val currentConsultation: StateFlow<Consultation?> = _currentConsultation.asStateFlow()

    private val _isConsulting = MutableStateFlow(false)
    val isConsulting: StateFlow<Boolean> = _isConsulting.asStateFlow()

    // Susulan 2026-09-04 -- baru, dipasangkan dengan perbaikan bug ANR
    // login()/register() (lihat doc comment AuthRepository.login()). Sekadar
    // memindahkan panggilan jaringan ke luar thread utama TIDAK cukup untuk
    // keluhan "app hang dan blank" -- tanpa indikator apa pun, 1-3 detik jeda
    // nyata sebelum toast/navigasi muncul masih TERASA seperti macet, cuma
    // sekarang tidak forced-close. Dipakai LoginScreen untuk memutar
    // CircularProgressIndicator & mencegah tombol ditekan berkali-kali
    // (double-submit) selama panggilan berlangsung.
    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _activeCheckoutPackage = MutableStateFlow<PackageDef?>(null)
    val activeCheckoutPackage: StateFlow<PackageDef?> = _activeCheckoutPackage.asStateFlow()

    private val _activePaymentOrder = MutableStateFlow<PaymentOrder?>(null)
    val activePaymentOrder: StateFlow<PaymentOrder?> = _activePaymentOrder.asStateFlow()

    private val _isProcessingPayment = MutableStateFlow(false)
    val isProcessingPayment: StateFlow<Boolean> = _isProcessingPayment.asStateFlow()

    private val _paymentVerificationStep = MutableStateFlow("")
    val paymentVerificationStep: StateFlow<String> = _paymentVerificationStep.asStateFlow()

    private val _paymentCreationLoading = MutableStateFlow(false)
    val paymentCreationLoading: StateFlow<Boolean> = _paymentCreationLoading.asStateFlow()

    private val _appliedPromo = MutableStateFlow<PromoCode?>(null)
    val appliedPromo: StateFlow<PromoCode?> = _appliedPromo.asStateFlow()

    private val _promoError = MutableStateFlow<String?>(null)
    val promoError: StateFlow<String?> = _promoError.asStateFlow()

    private val _loadingMantraIndex = MutableStateFlow(0)
    val loadingMantraIndex: StateFlow<Int> = _loadingMantraIndex.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _showNotificationsDialog = MutableStateFlow(false)
    val showNotificationsDialog: StateFlow<Boolean> = _showNotificationsDialog.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    /** Real Billing Library client (POINT 4). Built once from applicationContext — safe
     *  to retain across configuration changes, unlike an Activity reference. */
    private var billingManager: RealGooglePlayBillingManager? = null

    /** Call once (e.g. from MainActivity.onCreate) before any real-mode Google Play
     *  purchase can be launched. Safe to call multiple times. */
    fun attachBillingContext(context: Context) {
        if (billingManager == null) {
            billingManager = RealGooglePlayBillingManager(context.applicationContext)
        }
    }

    override fun onCleared() {
        super.onCleared()
        billingManager?.disconnect()
    }

    fun checkForUpdatesAndSync(isInitialLaunch: Boolean = false) {
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            val result = repository.checkForUpdatesAndSync(isInitialLaunch)
            _isCheckingUpdates.value = false
            if (!isInitialLaunch) {
                result.onSuccess { msg ->
                    _toastMessage.value = "✓ $msg"
                }.onFailure { err ->
                    _toastMessage.value = "Gagal cek update: ${err.message}"
                }
            }
        }
    }

    fun setMaintenanceMode(
        enabled: Boolean,
        title: String? = null,
        message: String? = null,
        estimatedTime: String? = null
    ) {
        repository.setMaintenanceMode(enabled, title, message, estimatedTime)
        _toastMessage.value = if (enabled) "⚠️ Mode Pemeliharaan (Maintenance) DIAKTIFKAN" else "✓ Mode Pemeliharaan DINONAKTIFKAN (Normal)"
    }

    fun setFortuneCardEnabled(enabled: Boolean) {
        repository.setFortuneCardEnabled(enabled)
    }

    fun selectDukun(dukun: Dukun?) {
        _selectedDukun.value = dukun
    }

    fun selectConsultation(consultation: Consultation?) {
        _currentConsultation.value = consultation
        // Dibuka dari riwayat -> BUKAN bacaan baru, jadi tanpa Babak Pengakuan.
        _bacaanBaruId.value = null
    }

    // Susulan 2026-09-06 -- lihat RencanaPengakuan (penyempurnaan no. 7).
    private val _bacaanBaruId = MutableStateFlow<String?>(null)
    val bacaanBaruId: StateFlow<String?> = _bacaanBaruId.asStateFlow()

    /** Dipanggil begitu Babak Pengakuan selesai/dilewati, supaya tidak terputar
     *  ulang saat pengguna berpindah tab lalu kembali ke bacaan yang sama. */
    fun tandaiPengakuanSelesai() {
        _bacaanBaruId.value = null
    }

    fun setShowNotifications(show: Boolean) {
        _showNotificationsDialog.value = show
    }

    fun markNotificationRead(id: String) {
        repository.markNotificationRead(id)
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // Susulan 2026-09-04 -- BUG NYATA diperbaiki: dulu memanggil
    // repository.login() LANGSUNG dari sini (bukan suspend saat itu, dipanggil
    // sinkron dari onClick Compose di thread utama) -- repository.login() dulu
    // membungkus panggilan jaringan Firebase Auth lewat `runBlocking
    // (Dispatchers.IO)`, yang MEMBLOKIR THREAD PEMANGGIL (thread utama di sini)
    // sampai panggilan jaringan selesai, bukan cuma memindahkannya ke thread
    // lain seperti namanya terkesan. Sekarang genuinely async lewat
    // viewModelScope.launch + repository.login() suspend sungguhan (lihat doc
    // comment lengkap di AuthRepository.login()) -- thread utama bebas
    // sepanjang panggilan, UI tetap responsif, tombol lain (mis. "Lanjutkan
    // dengan Google") tidak ikut macet.
    fun login(email: String, pass: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            val res = repository.login(email, pass)
            _isAuthenticating.value = false
            res.onSuccess {
                _toastMessage.value = if (it.language == "id") "Selamat datang di Padepokan, ${it.name}" else "Welcome to Padepokan, ${it.name}"
                onSuccess()
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal masuk"
            }
        }
    }

    /**
     * TAHAP XXII (FASE 71 lanjutan) — Google Sign-In NYATA (Credential Manager +
     * Firebase Auth), menggantikan simulasi identitas-acak lama.
     *
     * [context] WAJIB konteks Activity segar dari `LocalContext.current` di
     * Composable pemanggil (BUKAN disimpan lintas-panggilan di ViewModel ini,
     * beda pola dari `attachBillingContext` yang menyimpan `applicationContext`
     * -- Credential Manager butuh jendela Activity utk menampilkan lembar
     * pilihan akun, `applicationContext` tidak cukup untuk itu).
     * `R.string.default_web_client_id` digenerate OTOMATIS oleh plugin
     * `google-services` dari `google-services.json` (bukan ditulis manual).
     */
    fun loginWithGoogle(context: Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val webClientId = context.getString(com.example.kelyra.R.string.default_web_client_id)
            val res = repository.loginWithGoogle(context, webClientId)
            res.onSuccess {
                _toastMessage.value = if (it.language == "id") "Berhasil masuk dengan Akun Google!" else "Signed in with Google Account!"
                onSuccess()
            }.onFailure {
                // "Dibatalkan." -- pengguna sendiri menutup lembar pilihan akun,
                // bukan galat sungguhan, tidak perlu toast yang terkesan error.
                if (it.message != "Dibatalkan.") {
                    _toastMessage.value = it.message ?: "Gagal masuk dengan Google"
                }
            }
        }
    }

    // Susulan 2026-09-04 -- BUG NYATA dilaporkan pemilik proyek langsung dari
    // device: "app hang dan blank saat klik tombol daftar, lalu forced close."
    // Akar & perbaikan sama seperti login() di atas -- register() dulu
    // melakukan DUA (kadang TIGA) panggilan jaringan Firebase berurutan (buat
    // akun + tulis profil Firestore + kirim email verifikasi) sinkron di
    // thread utama lewat runBlocking, lebih sering menabrak ambang ANR
    // Android (~5 detik) daripada login() yang cuma satu panggilan -- inilah
    // kenapa keluhannya spesifik ke tombol Daftar. Diperbaiki dengan pola yang
    // identik: viewModelScope.launch + repository.register() suspend
    // sungguhan.
    fun register(email: String, pass: String, name: String, agree: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            val res = repository.register(email, pass, name, agree)
            _isAuthenticating.value = false
            res.onSuccess {
                _toastMessage.value = if (it.language == "id") "Selamat datang, namamu telah terukir di naskah." else "Welcome, your name is inscribed on the scroll."
                onSuccess()
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal mendaftar"
            }
        }
    }

    // Susulan 2026-09-06 -- BUG NYATA kelas yang SAMA dengan login/register
    // (susulan 2026-09-04), ditemukan lewat audit dan diperbaiki di sini.
    // Doc comment lama fungsi ini berbunyi "the underlying Room call already
    // blocks internally" -- itu SUDAH TIDAK BENAR sejak TAHAP XXII memindahkan
    // auth dari Room ke Firebase; asumsi usang itulah yang membuat bug ini lolos
    // saat login/register diperbaiki. `changePassword` melakukan DUA panggilan
    // jaringan berurutan (reauthenticate + updatePassword) lewat
    // `runBlocking(Dispatchers.IO)` yang dipanggil sinkron dari onClick Compose --
    // memblokir thread utama persis seperti bug daftar yang dilaporkan pemilik.
    // Sekarang: repository suspend + viewModelScope.launch, hasil dikembalikan
    // lewat callback supaya dialog bisa menampilkan status memproses.
    fun changePassword(oldPassword: String, newPassword: String, onResult: (Result<Unit>) -> Unit) {
        val userId = currentUser.value?.id
        if (userId == null) {
            onResult(Result.failure(Exception("Tidak ada pengguna yang login.")))
            return
        }
        viewModelScope.launch {
            onResult(repository.changePassword(userId, oldPassword, newPassword))
        }
    }

    fun logout() {
        repository.logout()
        _currentConsultation.value = null
        _selectedDukun.value = null
    }

    /** FASE 73 (Standar Play Store) — hapus akun, wired to DeleteAccountDialog via
     *  ProfileScreen. Sukses -> repository sudah mengosongkan currentUser, MainActivity's
     *  pemeriksaan `currentUser == null` bawaan otomatis navigasi ke LoginScreen.
     *
     *  Susulan 2026-09-06 -- dulu sinkron seperti changePassword() dan punya risiko
     *  ANR yang LEBIH BESAR: menghapus 4 subkoleksi Firestore (tiap subkoleksi =
     *  satu query + batch delete berulang) + dokumen pengguna + akun Auth, semuanya
     *  berurutan. Sekarang suspend + viewModelScope.launch. */
    fun deleteAccount(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteAccount()
            if (result.isSuccess) {
                _currentConsultation.value = null
                _selectedDukun.value = null
            }
            onResult(result)
        }
    }

    fun toggleLanguage() {
        val current = currentUser.value?.language ?: "id"
        val next = when (current.lowercase().take(2)) {
            "id" -> "en"
            "en" -> "zh"
            "zh" -> "hi"
            "hi" -> "id"
            else -> "id"
        }
        repository.switchLanguage(next)
    }

    fun setLanguage(lang: String) {
        repository.switchLanguage(lang)
    }

    fun claimMission(missionId: String) {
        val res = repository.claimMission(missionId)
        res.onSuccess {
            val isId = currentUser.value?.language == "id"
            _toastMessage.value = if (isId) "Hadiah misi berhasil diambil!" else "Mission reward claimed!"
        }.onFailure {
            _toastMessage.value = it.message ?: "Gagal klaim"
        }
    }

    fun isShareResultClaimedThisMonth(): Boolean {
        return repository.isShareResultClaimedThisMonth(currentUser.value?.id)
    }

    fun claimShareResultMission(onCompleted: ((Boolean, String) -> Unit)? = null) {
        val user = currentUser.value
        val isId = user?.language == "id"
        val res = repository.claimShareResultMission()
        res.onSuccess {
            val msg = if (isId) "🎉 Berkah 1 Tiket! Terima kasih telah membagikan hasil konsultasimu. Misi ini tersedia lagi bulan depan." else "🎉 +1 Ticket Earned! Thank you for sharing your reading. Available again next month."
            _toastMessage.value = msg
            onCompleted?.invoke(true, msg)
        }.onFailure { err ->
            val msg = err.message ?: if (isId) "Misi share hasil sudah diklaim bulan ini." else "Monthly share mission already claimed."
            _toastMessage.value = msg
            onCompleted?.invoke(false, msg)
        }
    }

    fun openCheckout(pkg: PackageDef) {
        _activeCheckoutPackage.value = pkg
        _activePaymentOrder.value = null
        _appliedPromo.value = null
        _promoError.value = null
    }

    fun closeCheckout() {
        val currentOrder = _activePaymentOrder.value
        if (currentOrder != null && currentOrder.status == "PENDING") {
            repository.cancelPayment(currentOrder.orderId)
        }
        _activeCheckoutPackage.value = null
        _activePaymentOrder.value = null
        _appliedPromo.value = null
        _promoError.value = null
        _isProcessingPayment.value = false
    }

    fun validatePromoCode(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            val result = repository.validatePromoCode(code)
            result.onSuccess {
                _appliedPromo.value = it
                _promoError.value = null
                _toastMessage.value = "Kode promo '${it.code}' berhasil dipasang! Diskon ${it.discountPct}%"
            }.onFailure {
                _appliedPromo.value = null
                _promoError.value = it.message
            }
        }
    }

    fun initiatePaymentOrder(packageId: String, gateway: String, channel: String) {
        viewModelScope.launch {
            _paymentCreationLoading.value = true
            _isProcessingPayment.value = true
            val isId = currentUser.value?.language == "id"
            _paymentVerificationStep.value = if (gateway == "MIDTRANS") 
                (if (isId) "Menghubungi Midtrans Snap API..." else "Connecting to Midtrans Snap API...") 
            else 
                (if (isId) "Menyiapkan Google Play In-App Billing..." else "Initializing Google Play In-App Billing...")

            val promo = _appliedPromo.value
            val res = repository.createPaymentOrder(packageId, gateway, channel)
            
            _paymentCreationLoading.value = false
            _isProcessingPayment.value = false
            _paymentVerificationStep.value = ""
            res.onSuccess { order ->
                // Apply promo discount to the amount if promo is present
                val finalOrder = if (promo != null) {
                    val discountFactor = (100 - promo.discountPct) / 100.0
                    order.copy(amount = order.amount * discountFactor)
                } else order
                
                _activePaymentOrder.value = finalOrder
                // If promo was used, we should ideally record it in repo, but for now we just 
                // update the local state. completePayment in repo will use the crystals.
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal membuat pesanan"
            }
        }
    }

    /**
     * Checks payment status directly with provider (Midtrans Core API / Google Play Billing).
     * Strictly verifies transaction_status == "settlement" or "capture" before crediting crystals.
     */
    fun confirmAndCompletePayment(orderId: String, activity: Activity? = null, onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            val isId = currentUser.value?.language == "id"
            val order = activePaymentOrder.value ?: paymentOrders.value.find { it.orderId == orderId }
            if (order == null) {
                _toastMessage.value = if (isId) "Pesanan tidak ditemukan" else "Order not found"
                return@launch
            }

            _isProcessingPayment.value = true
            val settings = paymentSettings.value

            if (order.gateway == "MIDTRANS") {
                _paymentVerificationStep.value = if (isId) "1/2. Menghubungi Midtrans Core API (GET /v2/$orderId/status)..." else "1/2. Querying Midtrans Core API (/v2/$orderId/status)..."
                delay(700)

                val statusResult = MidtransApiClient.checkStatus(
                    serverKey = settings.midtransServerKey,
                    isProduction = settings.midtransIsProduction,
                    orderId = order.orderId
                )

                _paymentVerificationStep.value = if (isId) "2/2. Memvalidasi status transaksi..." else "2/2. Validating transaction status..."
                delay(400)

                if (statusResult.isFailure) {
                    _isProcessingPayment.value = false
                    _paymentVerificationStep.value = ""
                    _toastMessage.value = statusResult.exceptionOrNull()?.message ?: "Gagal memeriksa status ke server Midtrans"
                    return@launch
                }

                val statusResp = statusResult.getOrNull()
                val txStatus = statusResp?.transaction_status?.lowercase() ?: "pending"
                val fraudStatus = statusResp?.fraud_status?.lowercase() ?: "accept"

                // STRICT PROVIDER STATUS VERIFICATION
                when (txStatus) {
                    "settlement", "capture" -> {
                        if (txStatus == "capture" && fraudStatus != "accept") {
                            _isProcessingPayment.value = false
                            _paymentVerificationStep.value = ""
                            _toastMessage.value = if (isId) "Pembayaran ditahan oleh Fraud Detection System Midtrans." else "Payment flagged by Midtrans Fraud Detection."
                            return@launch
                        }

                        // Legitimate Settlement Confirmed
                        val res = repository.completePayment(orderId)
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        res.onSuccess { completedOrder ->
                            _activePaymentOrder.value = completedOrder
                            _toastMessage.value = if (isId) "Pembayaran Berhasil Terverifikasi! +${completedOrder.crystals} Kristal ditambahkan." else "Payment Verified! +${completedOrder.crystals} Crystals added."
                            onFinished()
                        }.onFailure {
                            _toastMessage.value = it.message ?: "Gagal mengkredit kristal"
                        }
                    }
                    "pending" -> {
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = if (isId) 
                            "Status Midtrans: PENDING (Belum Dibayar). Selesaikan pembayaran via QRIS/VA/E-Wallet terlebih dahulu." 
                        else 
                            "Midtrans Status: PENDING (Unpaid). Please complete the payment first."
                    }
                    "expire" -> {
                        repository.updateOrderStatus(orderId, "EXPIRED")
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = if (isId) "Transaksi telah kadaluarsa di Midtrans." else "Transaction has expired on Midtrans."
                    }
                    "cancel", "deny" -> {
                        repository.updateOrderStatus(orderId, "FAILED")
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = if (isId) "Transaksi dibatalkan atau ditolak oleh Midtrans." else "Transaction cancelled or denied by Midtrans."
                    }
                    else -> {
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = if (isId) "Status transaksi: $txStatus (Belum lunas)" else "Transaction status: $txStatus"
                    }
                }
            } else if (settings.googleTestSandboxMode) {
                // DEMO MODE (POINT 4): simulated Google Play flow, unchanged — useful for
                // exercising the checkout UI without a Play Console listing. Toggle off
                // in AdminScreen's Google Play Billing section to use the real flow below.
                _paymentVerificationStep.value = if (isId) "1/3. [DEMO] Menghubungi Google Play Billing Client..." else "1/3. [DEMO] Contacting Google Play Billing..."
                delay(700)

                val billingResult = GooglePlayBillingManager.launchPurchaseFlow(
                    packageId = order.packageId,
                    sku = "com.kelyra.crystals.${order.crystals}",
                    orderId = order.orderId,
                    price = order.amount.toInt(),
                    isSandbox = settings.googleTestSandboxMode
                )

                if (billingResult.purchaseState != GooglePlayBillingManager.PurchaseState.PURCHASED) {
                    _isProcessingPayment.value = false
                    _paymentVerificationStep.value = ""
                    _toastMessage.value = if (isId) "Pembelian Google Play masih berstatus PENDING atau belum selesai." else "Google Play purchase is still PENDING."
                    return@launch
                }

                _paymentVerificationStep.value = if (isId) "2/3. [DEMO] Memverifikasi lisensi & tanda tangan Google Play..." else "2/3. [DEMO] Verifying Google Play license..."
                delay(500)

                if (settings.requireServerVerification) {
                    val verified = GooglePlayBillingManager.verifyPurchaseSignature(
                        purchaseData = billingResult.purchaseDataJson,
                        signature = billingResult.purchaseSignature,
                        publicKeyBase64 = settings.googleBase64PublicKey
                    )
                    if (!verified) {
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = if (isId) "Verifikasi lisensi Google Play gagal! Tanda tangan tidak valid." else "Google Play license verification failed! Invalid signature."
                        return@launch
                    }
                }

                _paymentVerificationStep.value = if (isId) "3/3. [DEMO] Memvalidasi token konsumsi & menambah saldo..." else "3/3. [DEMO] Consuming purchase token & crediting crystals..."
                delay(400)

                val res = repository.completePayment(orderId)
                _isProcessingPayment.value = false
                _paymentVerificationStep.value = ""

                res.onSuccess { completedOrder ->
                    _activePaymentOrder.value = completedOrder
                    _toastMessage.value = if (isId) "[DEMO] Google Play Billing Berhasil! +${completedOrder.crystals} Kristal ditambahkan." else "[DEMO] Google Play Purchase verified! +${completedOrder.crystals} Crystals added."
                    onFinished()
                }.onFailure {
                    _toastMessage.value = it.message ?: "Gagal memproses pembayaran"
                }
            } else {
                // REAL Google Play Billing flow (POINT 4).
                val manager = billingManager
                if (manager == null || activity == null) {
                    _isProcessingPayment.value = false
                    _paymentVerificationStep.value = ""
                    _toastMessage.value = if (isId)
                        "Google Play Billing belum siap (attachBillingContext belum dipanggil, atau layar sedang tidak aktif)."
                    else
                        "Google Play Billing isn't ready (attachBillingContext not called, or no active screen)."
                    return@launch
                }

                _paymentVerificationStep.value = if (isId) "1/3. Membuka layar pembayaran Google Play..." else "1/3. Opening Google Play purchase sheet..."
                // Susulan 2026-09-03 -- googleProductMappings diteruskan supaya pemetaan
                // admin (dashboard/AdminScreen) genuinely dipakai, bukan cuma tersimpan
                // tanpa efek. Lihat doc comment getSkuForPackage() untuk penjelasan lengkap.
                val sku = GooglePlayBillingManager.getSkuForPackage(order.packageId, settings.googleProductMappings)
                val purchaseResult = manager.launchPurchase(activity, sku.productId)

                when (purchaseResult) {
                    is RealGooglePlayBillingManager.PurchaseResult.Cancelled -> {
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = if (isId) "Pembelian dibatalkan." else "Purchase cancelled."
                        return@launch
                    }
                    is RealGooglePlayBillingManager.PurchaseResult.Failed -> {
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""
                        _toastMessage.value = purchaseResult.message
                        return@launch
                    }
                    is RealGooglePlayBillingManager.PurchaseResult.Success -> {
                        val purchase = purchaseResult.purchase

                        _paymentVerificationStep.value = if (isId) "2/3. Memverifikasi lisensi & tanda tangan Google Play..." else "2/3. Verifying Google Play license..."
                        if (settings.requireServerVerification) {
                            val verified = GooglePlayBillingManager.verifyPurchaseSignature(
                                purchaseData = purchase.originalJson,
                                signature = purchase.signature,
                                publicKeyBase64 = settings.googleBase64PublicKey
                            )
                            if (!verified) {
                                _isProcessingPayment.value = false
                                _paymentVerificationStep.value = ""
                                _toastMessage.value = if (isId) "Verifikasi lisensi Google Play gagal! Tanda tangan tidak valid." else "Google Play license verification failed! Invalid signature."
                                return@launch
                            }
                        }

                        _paymentVerificationStep.value = if (isId) "3/3. Menyelesaikan pembelian & menambah saldo..." else "3/3. Consuming purchase & crediting balance..."
                        manager.consumePurchase(purchase)

                        val res = repository.completePayment(orderId)
                        _isProcessingPayment.value = false
                        _paymentVerificationStep.value = ""

                        res.onSuccess { completedOrder ->
                            _activePaymentOrder.value = completedOrder
                            _toastMessage.value = if (isId) "Google Play Billing Berhasil! +${completedOrder.crystals} Kristal ditambahkan." else "Google Play Purchase verified! +${completedOrder.crystals} Crystals added."
                            onFinished()
                        }.onFailure {
                            _toastMessage.value = it.message ?: "Gagal memproses pembayaran"
                        }
                    }
                }
            }
        }
    }

    /**
     * Explicit Sandbox Simulator action to simulate successful payment during development/testing.
     */
    fun simulateSandboxPayment(orderId: String, onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            val isId = currentUser.value?.language == "id"
            val res = repository.completePayment(orderId)
            res.onSuccess { completedOrder ->
                _activePaymentOrder.value = completedOrder
                _toastMessage.value = if (isId) 
                    "[Sandbox Simulator] Pembayaran disimulasikan lunas! +${completedOrder.crystals} Kristal ditambahkan." 
                else 
                    "[Sandbox Simulator] Payment marked as settled! +${completedOrder.crystals} Crystals added."
                onFinished()
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal simulasi pembayaran"
            }
        }
    }

    fun updatePaymentSettings(settings: PaymentGatewaySettings) {
        repository.updatePaymentSettings(settings)
        val isId = currentUser.value?.language == "id"
        _toastMessage.value = if (isId) "Pengaturan Gerbang Pembayaran berhasil disimpan!" else "Payment Gateway configuration saved!"
    }

    fun buyPackage(packageId: String) {
        val pkg = packages.value.find { it.packageId == packageId }
        if (pkg != null) {
            openCheckout(pkg)
        } else {
            val isId = currentUser.value?.language == "id"
            _toastMessage.value = if (isId) "Paket tidak ditemukan" else "Package not found"
        }
    }

    fun startRitual(
        dukunId: String,
        birthDate: String,
        targetBirthDate: String,
        gender: String,
        question: String,
        birthTime: String = "",
        relationshipType: String = "",
        onSuccess: (Consultation) -> Unit = {}
    ) {
        if (birthDate.isBlank()) {
            _toastMessage.value = if (currentUser.value?.language == "id") "Pilih tanggal lahirmu terlebih dahulu." else "Please select your birth date."
            return
        }

        viewModelScope.launch {
            _isConsulting.value = true
            _loadingMantraIndex.value = 0

            val startTime = System.currentTimeMillis()

            // Asynchronously perform consultation calculation & AI generation in background
            val consultationDeferred = async {
                repository.performConsultation(
                    dukunId = dukunId,
                    birthDate = birthDate,
                    targetBirthDate = targetBirthDate,
                    gender = gender,
                    question = question,
                    birthTime = birthTime,
                    relationshipType = relationshipType
                )
            }

            // Susulan 2026-09-04 -- BUG NYATA dilaporkan pemilik proyek dari device
            // sungguhan: "hasil sudah keluar lengkap dan baik, tapi prosesnya sangat
            // lama... loading proses [sebaiknya] mengikuti waktu ini... memberikan
            // kesan ke user bahwa proses masih berjalan, tidak stuck." Akarnya: mantra
            // dulu berhenti berputar TEPAT di 10 detik (5 langkah × 2 detik) lalu diam
            // di langkah terakhir menunggu consultationDeferred yang bisa memakan waktu
            // jauh lebih lama (skema Tahap 2/3 sekarang besar, mode nalar DeepSeek untuk
            // Tahap 2 saja bisa puluhan detik) -- progress bar & teks mantra membeku di
            // 100%, terlihat identik dengan macet walau sebenarnya masih bekerja.
            // Diperbaiki: mantra terus berputar (bukan berhenti) SELAMA
            // consultationDeferred belum selesai, dibatalkan begitu hasil nyata tiba --
            // `_loadingMantraIndex` naik tanpa batas (bukan 0..4 lalu berhenti), MODULO-
            // nya dibaca di sisi UI (MysticalLoadingOverlay) untuk memilih teks mantra
            // & menentukan kapan pindah dari progress bar determinate ke indeterminate.
            val totalLoadingMs = 10_000L
            val stepDelay = 2_000L
            val mantraJob = launch {
                var i = 0
                while (true) {
                    _loadingMantraIndex.value = i
                    delay(stepDelay)
                    i++
                }
            }

            val res = consultationDeferred.await()
            mantraJob.cancel()

            // Jeda minimum tetap dijaga (bukan lagi jeda TETAP 10 detik) -- supaya
            // jawaban yang genuinely instan (mis. Lapis 2 cache hit) tidak terasa
            // sekejap mata/tidak seperti proses ritual, TANPA menahan jawaban yang
            // memang butuh lebih lama lebih lama dari perlu.
            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < totalLoadingMs) {
                delay(totalLoadingMs - elapsed)
            }

            _isConsulting.value = false

            res.onSuccess { consultation ->
                _currentConsultation.value = consultation
                // Susulan 2026-09-06 -- penanda "bacaan ini BARU saja dihasilkan",
                // satu-satunya keadaan yang boleh memutar Babak Pengakuan
                // (penyempurnaan no. 7: membuka riwayat tidak pernah mengulanginya).
                _bacaanBaruId.value = consultation.id
                onSuccess(consultation)
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal memulai ritual"
            }
        }
    }

    fun unlockFollowupChat(consultationId: String) {
        viewModelScope.launch {
            val res = repository.unlockFollowupChatQuota(consultationId)
            res.onSuccess { updatedConsult ->
                if (_currentConsultation.value?.id == consultationId) {
                    _currentConsultation.value = updatedConsult
                }
                val isId = currentUser.value?.language == "id"
                _toastMessage.value = if (isId) "🔓 Sesi Chat Terbuka! Kuota 3 Pertanyaan aktif (1 Tiket terpakai)." else "🔓 Chat Unlocked! 3 Questions active (1 Ticket used)."
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal membuka sesi chat"
            }
        }
    }

    // Susulan 2026-09-04 -- bukaGerbangTerkunci() (FASE 37/TAHAP XIV) DIHAPUS dari
    // sini -- fitur "Gerbang Terkunci" dihapus total atas permintaan eksplisit
    // pemilik proyek. Lihat doc comment lengkap di posisi lama
    // KelyraRepository.bukaGerbangTerkunci().

    // Susulan 2026-09-04 -- BUG NYATA dilaporkan dari device sungguhan: "saat klik
    // kirim pesan, tidak ada reaksi apa apa namun beberapa lama kemudian seluruh
    // klik ternyata bekerja... saya langsung habiskan 3 kesempatan karena tidak
    // ada pertanda pertanyaan terkirim." Ditelusuri sampai ke akarnya: seluruh
    // rantai (MainViewModel -> KelyraRepository.sendFollowupMessage -> ... ->
    // callAiApi) SUDAH genuinely suspend/async sejak awal (tidak ada
    // runBlocking di jalur ini, beda dari bug login/register susulan
    // sebelumnya) -- yang HILANG adalah pertanda visual "sedang dikirim" di
    // tombol kirim itu sendiri. Balasan AI untuk chat lanjutan bisa memakan
    // waktu nyata (sama seperti keluhan loading lama di startRitual), dan
    // tanpa penanda apa pun pengguna wajar menekan kirim berkali-kali -- tiap
    // tekan MEMANG diproses sungguhan secara independen (bukan diam-diam
    // hilang), tapi masing-masing mengonsumsi kuota pertanyaan sendiri-
    // sendiri, persis "menghabiskan 3 kesempatan" yang dilaporkan. isSendingFollowup
    // + guard early-return di bawah menutup dua sisi masalah sekaligus:
    // sinyal visual (ConsultScreen mengunci tombol + tampilkan indikator
    // "mengetik...") DAN penjagaan sungguhan (bukan cuma tombol terkunci
    // secara visual -- percobaan kirim kedua/ketiga yang entah bagaimana
    // masih lolos tetap ditolak di sini sebelum menyentuh kuota sama sekali).
    private val _isSendingFollowup = MutableStateFlow(false)
    val isSendingFollowup: StateFlow<Boolean> = _isSendingFollowup.asStateFlow()

    fun sendFollowupMessage(consultationId: String, message: String, dukunId: String) {
        if (message.isBlank()) return
        if (_isSendingFollowup.value) return // sudah ada satu yang sedang berjalan, jangan dobel
        viewModelScope.launch {
            _isSendingFollowup.value = true
            val res = repository.sendFollowupMessage(consultationId, message, dukunId)
            _isSendingFollowup.value = false
            res.onSuccess {
                val updated = repository.consultations.value.find { it.id == consultationId }
                if (updated != null && _currentConsultation.value?.id == consultationId) {
                    _currentConsultation.value = updated
                }
            }.onFailure {
                _toastMessage.value = it.message ?: "Gagal mengirim pesan"
            }
        }
    }

    val knowledgeUnits = repository.knowledgeUnits
    val remoteSyncUrl = repository.remoteSyncUrl
    val lastSyncTimestamp = repository.lastSyncTimestamp

    // Knowledge Base Helpers
    fun saveKnowledgeUnit(unit: KnowledgeUnit, isNew: Boolean = false) {
        if (isNew) {
            repository.addKnowledgeUnit(unit)
            _toastMessage.value = "Kaidah pengetahuan '${unit.tag}' berhasil ditambahkan!"
        } else {
            repository.updateKnowledgeUnit(unit)
            _toastMessage.value = "Kaidah pengetahuan '${unit.tag}' diperbarui!"
        }
    }

    fun deleteKnowledgeUnit(unitId: String) {
        repository.deleteKnowledgeUnit(unitId)
        _toastMessage.value = "Kaidah pengetahuan telah dihapus"
    }

    fun toggleKnowledgeUnitActive(unitId: String) {
        repository.toggleKnowledgeUnitActive(unitId)
        _toastMessage.value = "Status keaktifan kaidah diperbarui"
    }

    fun resetKnowledgeUnitsToDefault() {
        repository.resetKnowledgeUnitsToDefault()
        _toastMessage.value = "Basis pengetahuan Primbon dikembalikan ke standar Sesepuh"
    }

    fun updateRemoteSyncUrl(url: String) {
        repository.updateRemoteSyncUrl(url)
        _toastMessage.value = "URL sinkronisasi cloud diperbarui"
    }

    fun syncFromRemoteWebAdmin(customUrl: String? = null) {
        viewModelScope.launch {
            _toastMessage.value = "Menghubungi Web Admin / Cloud Endpoint..."
            val result = repository.syncRemoteConfig(customUrl)
            result.onSuccess { msg ->
                _toastMessage.value = "✓ $msg"
            }.onFailure { err ->
                _toastMessage.value = "Gagal sinkronisasi: ${err.message}"
            }
        }
    }

    fun importSettingsJson(jsonStr: String): Boolean {
        val result = repository.importSettingsFromJson(jsonStr)
        return result.fold(
            onSuccess = { msg ->
                _toastMessage.value = "✓ $msg"
                true
            },
            onFailure = { err ->
                _toastMessage.value = "Gagal impor: ${err.message}"
                false
            }
        )
    }

    fun exportSettingsJson(): String {
        return repository.exportSettingsToJson()
    }

    // Admin helpers
    fun saveDukun(dukun: Dukun, isNew: Boolean = false) {
        if (isNew) {
            repository.addDukun(dukun)
            _toastMessage.value = "Tokoh ${dukun.host} berhasil ditambahkan ke Padepokan!"
        } else {
            repository.updateDukun(dukun)
            _toastMessage.value = "Profil ${dukun.host} berhasil diperbarui!"
        }
    }

    fun deleteDukun(dukunId: String) {
        repository.deleteDukun(dukunId)
        _toastMessage.value = "Tokoh telah dihapus dari Padepokan"
    }

    fun updateDukunPrice(dukun: Dukun, newCost: Int) {
        repository.updateDukun(dukun.copy(costN = newCost))
        _toastMessage.value = "Mahar diperbarui"
    }

    fun toggleDukunActive(dukun: Dukun) {
        repository.updateDukun(dukun.copy(active = !dukun.active))
        _toastMessage.value = "Status paranormal diperbarui"
    }

    fun resetDukunsToDefault() {
        repository.resetDukunsToDefault()
        _toastMessage.value = "Karakter & mahar paranormal dikembalikan ke default"
    }

    fun resetPaymentSettingsToDefault() {
        repository.resetPaymentSettingsToDefault()
        _toastMessage.value = "Pengaturan pembayaran & gateway dikembalikan ke default"
    }

    fun resetAllSettingsToDefault() {
        repository.resetAllSettingsToDefault()
        _toastMessage.value = "Semua pengaturan dikembalikan ke kondisi awal (default)"
    }

    fun addBroadcastNotification(titleId: String, bodyId: String) {
        if (titleId.isBlank()) return
        val item = NotificationItem(
            id = "n_${System.currentTimeMillis()}",
            titleId = titleId,
            titleEn = titleId,
            bodyId = bodyId,
            bodyEn = bodyId,
            icon = "sparkle",
            scheduledAt = "Baru saja",
            read = false
        )
        repository.addNotification(item)
        _toastMessage.value = "Wangsit berhasil disiarkan"
    }

    fun grantTicketsToUser(userId: String, amount: Int, reason: String) {
        val res = repository.grantTicketsToUser(userId, amount, reason)
        res.onSuccess { newTotal ->
            _toastMessage.value = "Berhasil mengirim $amount Tiket ke pengguna!"
        }.onFailure { err ->
            _toastMessage.value = err.message ?: "Gagal mengirim tiket"
        }
    }

    fun grantCrystalsToUser(userId: String, amount: Int, reason: String) {
        val res = repository.grantCrystalsToUser(userId, amount, reason)
        res.onSuccess {
            _toastMessage.value = "Berhasil mengirim $amount Kristal ke pengguna!"
        }.onFailure { err ->
            _toastMessage.value = err.message ?: "Gagal mengirim kristal"
        }
    }

    fun updateUserRole(userId: String, role: String) {
        repository.updateUserRole(userId, role)
        _toastMessage.value = "Peran pengguna diperbarui menjadi ${role.uppercase()}"
    }

    fun deleteUserAccount(userId: String) {
        repository.deleteUserAccount(userId)
        _toastMessage.value = "Akun pengguna telah dihapus"
    }

    // Admin Promo Management
    fun addPromoCode(code: String, discount: Int, maxUses: Int, daysValid: Int) {
        val expiry = System.currentTimeMillis() + (daysValid * 24 * 3600 * 1000L)
        val promo = PromoCode(
            id = "prm_${System.currentTimeMillis()}",
            code = code.uppercase(),
            discountPct = discount,
            expiryTimestamp = expiry,
            maxUses = maxUses,
            currentUses = 0,
            active = true
        )
        repository.addPromoCode(promo)
        _toastMessage.value = "Kode promo '$code' berhasil dibuat!"
    }

    fun deletePromoCode(id: String) {
        repository.deletePromoCode(id)
        _toastMessage.value = "Kode promo telah dihapus"
    }
}
