package com.example.kelyra.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.kelyra.BuildConfig
import com.example.kelyra.KelyraApp
import com.example.kelyra.data.db.*
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.data.knowledge.DefaultKnowledgeStore
import com.example.kelyra.data.model.*
import com.example.kelyra.data.payment.GooglePlayBillingManager
import com.example.kelyra.data.payment.MidtransApiClient
import com.example.kelyra.data.payment.RegionPricing
import com.example.kelyra.data.security.PasswordHasher
import com.example.kelyra.data.security.SecureSettingsStore
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

/**
 * FASE 38 (TAHAP XIV) — arsitektur harga: tiket & kristal bernilai SAMA per unit dan
 * satu tagihan boleh dibayar CAMPURAN keduanya (arahan pemilik, 2026-08-31: "tiket =
 * kristal ... kristal dari top up, tiket dari bonus app. tiket dan kristal bisa di
 * mix"). Tiket (gratis, dari bonus/misi) dipakai LEBIH DULU; sisa tagihan baru diambil
 * dari kristal (dibeli/top up) — supaya saldo berbayar pengguna tidak tergerus duluan
 * selama tiket gratis masih ada.
 *
 * Angka harga per fitur (mis. `dukun.costN`, `gerbang.kristal`) sengaja TIDAK dipatok
 * di sini — itu tetap admin-configurable (pemilik: "harga bisa diatur dan dirubah
 * admin. jgn dipersoalkan"). Fungsi ini murni menghitung RINCIAN pembayaran dari harga
 * yang sudah ditentukan di tempat lain.
 *
 * Sengaja diletakkan di luar `KelyraRepository` (yang konstruktornya `private` dan
 * tidak pernah diuji unit langsung di proyek ini — tidak ada mocking framework) supaya
 * logika murni ini bisa diuji unit tanpa perlu menyentuh jaringan/DB sama sekali.
 */
internal data class RincianDebit(val tiket: Int, val kristal: Int) {
    /** Label untuk `currencyUsed`/`WalletTransaction.currency`: tetap "tiket" atau
     *  "kristal" saat pembayaran murni satu sumber (riwayat lama tidak berubah makna),
     *  "campuran" hanya saat sungguh keduanya terpakai. */
    val label: String get() = when {
        kristal == 0 -> "tiket"
        tiket == 0 -> "kristal"
        else -> "campuran"
    }
}

/**
 * TAHAP XXIV (FASE 81) — hasil upaya debit ATOMIK lewat `Firestore.runTransaction`.
 * Tiga kemungkinan disengaja dibedakan (bukan `Result<RincianDebit>?` biasa)
 * supaya pemanggil bisa membedakan "saldo memang kurang" (kegagalan ASLI,
 * diteruskan ke pengguna apa adanya) dari "transaksi tidak terjangkau, mis.
 * offline" (BUKAN kegagalan pengguna -- pemanggil jatuh ke jalur mundur lokal
 * yang sudah ada sejak sebelum fase ini, disiplin luring yang sama sejak
 * awal proyek). `tiketBaru`/`kristalBaru` di [Berhasil] adalah saldo
 * SESUDAH transaksi menurut Firestore (bukan dihitung dari snapshot lokal
 * yang mungkin basi) -- dipakai pemanggil men-set `_currentUser.value` supaya
 * tidak melenceng dari kebenaran server begitu ada perangkat lain yang juga
 * baru saja mengubah saldo yang sama.
 */
internal sealed class HasilDebitAtomik {
    data class Berhasil(val rincian: RincianDebit, val tiketBaru: Int, val kristalBaru: Int) : HasilDebitAtomik()
    object SaldoKurang : HasilDebitAtomik()
    object TidakTerjangkau : HasilDebitAtomik()
}

/** Penanda internal "saldo kurang" di DALAM blok `runTransaction` (yang cuma
 *  bisa keluar lewat return biasa atau exception) -- ditangkap lalu diterjemahkan
 *  jadi [HasilDebitAtomik.SaldoKurang], tidak pernah bocor keluar fungsi. */
private class SaldoTidakCukupUntukTransaksi : Exception()

/**
 * ⚠️ **Bug nyata ditemukan & diperbaiki 2026-09-02 sambil menulis FASE 81** —
 * `Tasks.await(task)` MEMBUNGKUS galat asli dalam
 * `java.util.concurrent.ExecutionException` (`getCause()` berisi galat
 * sungguhan), BUKAN melempar galat aslinya langsung — dikonfirmasi dari
 * dokumentasi resmi Google (`developers.google.com/android/guides/tasks`,
 * dicek 2026-09-02), bukan diasumsikan. Kalau `debitSaldoAtomik` di bawah
 * cuma `catch (e: SaldoTidakCukupUntukTransaksi)` APA ADANYA di sekitar
 * `Tasks.await(...)`, catch itu TIDAK PERNAH cocok -- exception yang benar-
 * benar tertangkap selalu `ExecutionException`, bukan `SaldoTidakCukupUntukTransaksi`
 * secara langsung. Akibatnya SETIAP kegagalan (termasuk saldo yang memang
 * kurang) akan salah kelola jadi [HasilDebitAtomik.TidakTerjangkau], diam-diam
 * jatuh ke jalur mundur LOKAL yang memakai saldo `_currentUser.value` yang
 * mungkin BASI -- persis race condition lintas-perangkat yang FASE 81 ada
 * untuk mencegah, bukan cuma bug kosmetik seperti versi yang sama di
 * `AuthRepository.petakanGalat`. Bug yang sama ditemukan & diperbaiki di
 * SANA juga (lihat doc comment `AuthRepository.akarPenyebab`) -- dua tempat
 * terpisah, akar penyebab identik, ditemukan lewat riset resmi ("jangan
 * mengarang") saat FASE 81 dikerjakan, bukan diasumsikan dari awal.
 */
// internal (bukan private) -- pola sama seperti RincianDebit/hitungRincianDebit
// di atas: supaya fungsi murni ini (tidak menyentuh jaringan/DB sama sekali)
// punya cakupan tes unit nyata, lihat Fase81TransaksiAtomikTest.kt.
internal fun akarPenyebabAsli(e: Throwable): Throwable =
    (e as? java.util.concurrent.ExecutionException)?.cause ?: e

/** Ditemukan lewat ANR nyata di emulator (bukan diasumsikan): `attach*Listener()`
 *  di bawah (missions/packages/dukuns/knowledge) sengaja me-reset flag
 *  "sudahMencoba..." ke `false` saat batch-seed gagal, supaya kegagalan
 *  SEMENTARA (mis. jaringan putus) boleh dicoba lagi. Tapi tulis ke koleksi
 *  ini butuh `isAdmin()` (lihat `docs/firestore.rules`) -- untuk sesi
 *  non-admin, PERMISSION_DENIED bukan kegagalan sementara, melainkan
 *  PERMANEN, tidak akan pernah berhasil di sesi yang sama. Firestore SDK
 *  menerapkan tulisan lokal secara optimis lalu membatalkannya saat ditolak
 *  server -- pembatalan itu sendiri memicu ulang `addSnapshotListener` dengan
 *  koleksi yang masih kosong, jadi reset-ke-false + PERMISSION_DENIED bersama-
 *  sama membentuk retry-loop TANPA HENTI (~2x/detik, diverifikasi via logcat)
 *  yang membanjiri Firestore & akhirnya nge-ANR UI thread (`Input dispatching
 *  timed out ... Waited 15001ms`). Kegagalan lain (jaringan, dsb.) tetap boleh
 *  di-retry seperti semula -- hanya PERMISSION_DENIED yang WAJIB berhenti. */
internal fun adalahPermissionDenied(e: Throwable): Boolean =
    (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
        com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED

/** TAHAP XXIV (FASE 81) — lihat doc comment `debitSaldoAtomik` untuk alasan
 *  lengkap kenapa ini WAJIB eksplisit (transaksi Firestore TIDAK gagal instan
 *  saat offline, bisa makan 10-30+ detik tanpa batas ini). 6 detik dipilih
 *  supaya masih ada ruang wajar untuk koneksi lambat-tapi-hidup, sekaligus
 *  jauh lebih cepat dari 10-30+ detik yang dilaporkan tanpa batas eksplisit. */
private const val TIMEOUT_TRANSAKSI_SALDO_MS = 6000L

/** null jika `tiketTersedia + kristalTersedia` tidak cukup menutup `biaya`. */
internal fun hitungRincianDebit(tiketTersedia: Int, kristalTersedia: Int, biaya: Int): RincianDebit? {
    if (biaya <= 0) return RincianDebit(0, 0)
    if (tiketTersedia < 0 || kristalTersedia < 0) return null
    if (tiketTersedia + kristalTersedia < biaya) return null
    val tiketDipakai = minOf(tiketTersedia, biaya)
    val kristalDipakai = biaya - tiketDipakai
    return RincianDebit(tiketDipakai, kristalDipakai)
}

/**
 * FASE 39 (TAHAP XIV) — varian harga untuk pintu palsu "Bedah Dia" (uji kesediaan
 * bayar, BUKAN penetapan harga final — belum ada fitur nyata di baliknya). "Acak" di
 * rencana berarti STABIL per pengguna, bukan diacak ulang tiap kali kartu tampil —
 * kalau berubah tiap tampil, sinyal kesediaan-bayarnya tidak bisa dibaca sama sekali.
 * Ditentukan dari hash id pengguna supaya deterministik tanpa field baru di `User`.
 */
internal fun variantBedahDia(userId: String): Int =
    if (Math.floorMod(userId.hashCode(), 2) == 0) 16_500 else 26_400

class KelyraRepository private constructor() {

    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null

    /** Encrypted store used ONLY for the sensitive PaymentGatewaySettings blob (API
     *  keys). Everything else (knowledge units, dukuns, taglines, sync state) stays in
     *  the regular [prefs] since none of it is a secret. See [SecureSettingsStore]. */
    private var securePrefs: SharedPreferences? = null
    private var database: KelyraDatabase? = null
    private val repoScope = CoroutineScope(Dispatchers.IO)

    /** Susulan 2026-09-04 -- kode negara mentah (sinyal, bukan kepastian, lihat
     * [RegionPricing]) dibaca SEKALI saat repository ini dibuat, bukan tiap
     * dipakai -- locale device praktis tidak berubah selama sesi aplikasi
     * berjalan. Satu-satunya titik yang menyentuh `Locale`; [isIndonesiaRegion]
     * (harga GOOGLE_PLAY, MIDTRANS tidak pernah dipengaruhi) dan bahasa bawaan
     * `_currentLanguage` di bawah SAMA-SAMA diturunkan dari nilai ini, bukan
     * membaca `Locale` masing-masing sendiri-sendiri. */
    private val kodeNegaraTerdeteksi: String = RegionPricing.kodeNegaraSaatIni()
    val isIndonesiaRegion: Boolean = RegionPricing.apakahIndonesia(kodeNegaraTerdeteksi)

    // TAHAP XXIII (FASE 74, docs/RENCANA_BACKEND_UTAMA.md) — config/global jadi
    // sumber kebenaran real-time untuk PaymentGatewaySettings, lihat
    // attachRemoteConfigListener()/tulisPaymentSettingsKeFirestore() di bawah.
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    // TAHAP XXII (FASE 71, docs/RENCANA_BACKEND_UTAMA.md) — akun lintas-perangkat
    // lewat Firebase Auth + Firestore, menggantikan UserEntity Room di bawah untuk
    // login/register/changePassword. Lihat doc comment AuthRepository.kt untuk
    // batas kejujuran (belum diuji di perangkat/emulator nyata dari sesi ini).
    private val authRepository = AuthRepository()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _registeredUsers = MutableStateFlow<List<UserEntity>>(emptyList())
    val registeredUsers: StateFlow<List<UserEntity>> = _registeredUsers.asStateFlow()

    // Susulan 2026-09-04 -- "apakah jika regional terdetect non indonesia, bahasa
    // default setting ke inggris?" lalu diperluas: "kalau india, bahasa default
    // Hindi; kalau cina, Mandarin. HANYA bahasa saja" (tidak memengaruhi
    // isIndonesiaRegion/harga di atas sama sekali -- lihat RegionPricing.
    // bahasaBawaanDariNegara). Sebelum susulan ini SELALU "id" apa pun region --
    // diaudit & dikonfirmasi bug nyata: pengguna baru non-Indonesia melihat layar
    // login/daftar berbahasa Indonesia secara default, dan `register()` di bawah
    // memakai NILAI INI sebagai bahasa TERSIMPAN PERMANEN akun baru (lihat
    // pemanggilan `authRepository.register(..., _currentLanguage.value, ...)`).
    // Ini HANYA bawaan SEBELUM login -- begitu ada `User` (login/register/pulih
    // sesi), `user.language` miliknya sendiri yang berlaku di mana pun (lihat
    // `switchLanguage()`/`toggleLanguage()`), pengguna tetap bebas menggantinya
    // kapan saja lewat pemilih bahasa manual, ini bukan penguncian.
    private val _currentLanguage = MutableStateFlow(RegionPricing.bahasaBawaanDariNegara(kodeNegaraTerdeteksi))
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    private val _dukuns = MutableStateFlow<List<Dukun>>(initialDukuns())
    val dukuns: StateFlow<List<Dukun>> = _dukuns.asStateFlow()

    private val _knowledgeUnits = MutableStateFlow<List<KnowledgeUnit>>(initialKnowledgeUnits())
    val knowledgeUnits: StateFlow<List<KnowledgeUnit>> = _knowledgeUnits.asStateFlow()

    private val _remoteSyncUrl = MutableStateFlow("https://kelyra.padepokan.id/api/v1/config")
    val remoteSyncUrl: StateFlow<String> = _remoteSyncUrl.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow("")
    val lastSyncTimestamp: StateFlow<String> = _lastSyncTimestamp.asStateFlow()

    private val _packages = MutableStateFlow<List<PackageDef>>(initialPackages())
    val packages: StateFlow<List<PackageDef>> = _packages.asStateFlow()

    // TAHAP XXIII (FASE 77) -- katalog MURNI (tanpa overlay `completed` per-
    // pengguna), sumbernya sekarang Firestore (koleksi `missions`) begitu
    // terisi, lihat attachMissionsListener(). `_missions` di bawah TETAP jadi
    // StateFlow publik yang dibaca UI -- isinya hasil `refreshMissionsForUser()`
    // memetakan katalog ini + status klaim per-pengguna (tetap lokal per
    // perangkat lewat `prefs`, TIDAK disentuh fase ini -- lihat catatan jujur
    // di plan doc kenapa itu di luar cakupan FASE 77).
    private val _missionCatalog = MutableStateFlow<List<Mission>>(initialMissions())

    private val _missions = MutableStateFlow<List<Mission>>(initialMissions())
    val missions: StateFlow<List<Mission>> = _missions.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(initialNotifications())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _weeklyChallenge = MutableStateFlow(
        WeeklyChallenge(
            titleId = "Minggu Cermin",
            titleEn = "Mirror Week",
            descId = "Konsultasi Mbah Aruna diskon 50% kristal!",
            descEn = "Mbah Aruna readings at 50% crystal discount!",
            dukunId = "cermin",
            discountPct = 50,
            active = true
        )
    )
    val weeklyChallenge: StateFlow<WeeklyChallenge> = _weeklyChallenge.asStateFlow()

    private val _consultations = MutableStateFlow<List<Consultation>>(emptyList())
    val consultations: StateFlow<List<Consultation>> = _consultations.asStateFlow()

    private val _transactions = MutableStateFlow<List<WalletTransaction>>(
        listOf(
            WalletTransaction(
                id = "tx_welcome",
                type = "credit",
                currency = "tiket",
                amount = 5,
                reason = "Tiket Sambutan (5x)",
                createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            )
        )
    )
    val transactions: StateFlow<List<WalletTransaction>> = _transactions.asStateFlow()

    private val _chatHistories = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val chatHistories: StateFlow<Map<String, List<ChatMessage>>> = _chatHistories.asStateFlow()

    private val _appTaglineId = MutableStateFlow("your private fortune teller")
    val appTaglineId: StateFlow<String> = _appTaglineId.asStateFlow()

    private val _appTaglineEn = MutableStateFlow("your private fortune teller")
    val appTaglineEn: StateFlow<String> = _appTaglineEn.asStateFlow()

    private val _paymentSettings = MutableStateFlow(PaymentGatewaySettings())
    val paymentSettings: StateFlow<PaymentGatewaySettings> = _paymentSettings.asStateFlow()

    /**
     * FASE 28 — satu-satunya jembatan setelan Admin ke mesin AI.
     *
     * [_paymentSettings] diubah dari SEMBILAN tempat berbeda (muat lokal, sinkron jauh,
     * simpan dari layar Admin, dan seterusnya). Mengaitkan satu per satu berarti cepat atau
     * lambat ada yang terlewat, lalu setelannya kembali jadi tombol mati tanpa ada yang
     * sadar. Dikumpulkan sekali dari alirannya di sini: berapa pun tempat yang mengubahnya,
     * mesin AI selalu ikut.
     *
     * Hanya DUA setelan Gemini yang disambungkan. Lima sisanya sengaja dibiarkan terputus —
     * lihat catatan lengkapnya di [KelyraAIEngine.KonfigurasiMesin].
     *
     * TAHAP XX (FASE 62) — ditambah TIGA setelan: penyedia AI aktif (`aiProviderAktif`,
     * murni pilihan admin, tanpa gagal-alih otomatis) dan suhu/batas keluaran DeepSeek
     * (terpisah dari milik Gemini di atas, sama pola penyambungan).
     *
     * Susulan 2026-09-03 — ditambah EMPAT setelan lagi: `geminiApiEnabled`/`deepseekApiEnabled`
     * (dulu tombol mati, sekarang gerbang sungguhan di KonfigurasiMesin) TAPI kunci API
     * sungguhan-nya SENGAJA TIDAK diambil dari `setelan.geminiApiKey`/`deepseekApiKey` di
     * sini — dua field itu SELALU kosong di `_paymentSettings` lokal (lihat
     * `redaksiKredensialUntukFirestore`, field itu direadaksi sebelum dikirim ke
     * `config/global` yang publik) kalau hanya mengandalkan sinkron config/global biasa.
     * Kunci sungguhan datang dari dua dokumen TERPISAH `secrets/gemini`/`secrets/deepseek`
     * (allow read: authenticated saja, bukan publik) lewat `attachSecretsListener()` di
     * bawah, yang menimpa `_paymentSettings.value.geminiApiKey`/`deepseekApiKey` LANGSUNG —
     * begitu nilai itu berubah, collect ini otomatis jalan lagi dan mengalir ke
     * KonfigurasiMesin lewat parameter di bawah, pola sama seperti empat setelan lainnya.
     */
    init {
        repoScope.launch {
            _paymentSettings.collect { setelan ->
                KelyraAIEngine.KonfigurasiMesin.terapkan(
                    batasKeluaranTersimpan = setelan.geminiMaxOutputTokens,
                    suhuTersimpan = setelan.geminiTemperature,
                    providerTersimpan = setelan.aiProviderAktif,
                    batasKeluaranDeepSeekTersimpan = setelan.deepseekMaxOutputTokens,
                    suhuDeepSeekTersimpan = setelan.deepseekTemperature,
                    geminiEnabledTersimpan = setelan.geminiApiEnabled,
                    deepseekEnabledTersimpan = setelan.deepseekApiEnabled,
                    apiKeyGeminiDariSecrets = setelan.geminiApiKey,
                    apiKeyDeepSeekDariSecrets = setelan.deepseekApiKey
                )
            }
        }
        // Susulan 2026-09-03 — jembatan BARU: katalog Basis Pengetahuan (`KnowledgeUnit`)
        // sekarang genuinely mengalir ke mesin AI (lihat doc comment lengkap di
        // KelyraAIEngine.KonteksPengetahuan). Pola identik collect() di atas — berapa
        // pun tempat `_knowledgeUnits` berubah (CRUD admin, listener Firestore, reset
        // ke bawaan), mesin AI selalu ikut tanpa perlu menyambungkan satu-satu.
        repoScope.launch {
            _knowledgeUnits.collect { units ->
                KelyraAIEngine.KonteksPengetahuan.terapkan(units)
            }
        }
    }

    private val _paymentOrders = MutableStateFlow<List<PaymentOrder>>(emptyList())
    val paymentOrders: StateFlow<List<PaymentOrder>> = _paymentOrders.asStateFlow()

    private val _promoCodes = MutableStateFlow<List<PromoCode>>(emptyList())
    val promoCodes: StateFlow<List<PromoCode>> = _promoCodes.asStateFlow()

    private val _revenueStats = MutableStateFlow<List<RevenueDataPoint>>(emptyList())
    val revenueStats: StateFlow<List<RevenueDataPoint>> = _revenueStats.asStateFlow()

    private val _isFortuneCardEnabled = MutableStateFlow(false)
    val isFortuneCardEnabled: StateFlow<Boolean> = _isFortuneCardEnabled.asStateFlow()

    fun setFortuneCardEnabled(enabled: Boolean) {
        _isFortuneCardEnabled.value = enabled
        prefs?.edit()?.putBoolean("kelyra_fortune_card_enabled", enabled)?.apply()
    }

    // --- Revenue Stats & Promo Management ---

    private fun updateRevenueStats() {
        repoScope.launch {
            val db = database ?: return@launch
            val orders = db.paymentOrderDao().getAllOrdersDirect()
                .filter { it.status == "SUCCESS" }
            
            val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
            val grouped = orders.groupBy { 
                sdf.format(Date(it.timestamp))
            }

            val stats = grouped.map { (date, list) ->
                RevenueDataPoint(
                    dateLabel = date,
                    totalRevenue = list.sumOf { it.amount },
                    orderCount = list.size,
                    timestamp = list.first().timestamp
                )
            }.sortedBy { it.timestamp }.takeLast(7)

            _revenueStats.value = stats
        }
    }

    // TAHAP XXIV (FASE 82) -- keempat fungsi di bawah sekarang juga menyentuh
    // Firestore (`promoCodes/{code}`), pola serupa FASE 75/76 TAPI dengan aturan
    // baca BEDA (get publik, list admin-saja -- FASE 72 Jebakan #4): fungsi
    // `tulisPromoCodeKeFirestore`/`attachPromoCodesListener` di bawah cuma benar-
    // benar berhasil untuk sesi ADMIN (aturan yang menentukan, bukan kode ini) --
    // percobaan dari pengguna biasa gagal permission-denied dengan aman, ditangkap
    // & dilewati, TIDAK memicu apa pun yang terlihat pengguna.
    fun addPromoCode(promo: PromoCode) {
        repoScope.launch {
            val db = database ?: return@launch
            db.promoCodeDao().insertPromo(
                PromoCodeEntity(
                    id = promo.id,
                    code = promo.code.uppercase(),
                    discountPct = promo.discountPct,
                    expiryTimestamp = promo.expiryTimestamp,
                    maxUses = promo.maxUses,
                    currentUses = promo.currentUses,
                    active = promo.active
                )
            )
        }
        tulisPromoCodeKeFirestore(promo.copy(code = promo.code.uppercase()))
    }

    fun deletePromoCode(id: String) {
        val kode = _promoCodes.value.find { it.id == id }?.code
        repoScope.launch {
            val db = database ?: return@launch
            db.promoCodeDao().deletePromoById(id)
        }
        // Dokumen Firestore berkunci `code` (bukan `id` Room) -- lihat
        // tulisPromoCodeKeFirestore. Kalau kode-nya sudah tidak diketahui lokal
        // (jarang, mis. dihapus tepat sebelum sinkron), lewati saja -- tidak ada
        // dokumen jauh yang perlu dihapus.
        if (!kode.isNullOrBlank()) {
            try {
                firestore.collection("promoCodes").document(kode)
                    .delete()
                    .addOnFailureListener { e -> e.printStackTrace() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * TAHAP XXIV (FASE 82) — Firestore dicoba LEBIH DULU (lewat `get` satu
     * dokumen, publik untuk siapa pun per FASE 72 Jebakan #4 -- BEDA dari
     * `list` seluruh koleksi yang admin-saja), jatuh ke Room kalau tidak
     * ditemukan/tidak terjangkau (disiplin luring yang sama, kode promo yang
     * dibuat admin di perangkat lain sekarang bisa langsung divalidasi
     * pengguna manapun tanpa menunggu Room lokalnya ikut tersinkron).
     */
    suspend fun validatePromoCode(code: String): Result<PromoCode> {
        val kodeUpper = code.uppercase()
        val dariFirestore = try {
            withContext(Dispatchers.IO) {
                Tasks.await(
                    firestore.collection("promoCodes").document(kodeUpper).get(),
                    TIMEOUT_TRANSAKSI_SALDO_MS, java.util.concurrent.TimeUnit.MILLISECONDS
                )
            }
        } catch (e: Exception) {
            null
        }
        val promo = if (dariFirestore != null && dariFirestore.exists()) {
            dariFirestore.getString("json")?.let { str ->
                try {
                    val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                    jsonParser.decodeFromString<PromoCode>(str)
                } catch (e: Exception) { null }
            }
        } else null

        val entity = promo ?: run {
            val db = database ?: return Result.failure(Exception("Database belum siap"))
            db.promoCodeDao().getPromoByCode(kodeUpper)?.toPromoCode()
        } ?: return Result.failure(Exception("Kode promo tidak valid"))

        if (!entity.active) return Result.failure(Exception("Kode promo sudah tidak aktif"))
        if (System.currentTimeMillis() > entity.expiryTimestamp) return Result.failure(Exception("Kode promo sudah kadaluarsa"))
        if (entity.currentUses >= entity.maxUses) return Result.failure(Exception("Kuota kode promo sudah habis"))

        return Result.success(entity)
    }

    /**
     * TAHAP XXIV (FASE 82) — `currentUses` juga disinkron ke Firestore, dihitung
     * dari `_promoCodes.value` (sudah reactive dari Room, lihat collector di
     * `loadFromPreferences`) +1 SECARA MANUAL di sini, bukan menunggu Room's
     * Flow ikut ter-refresh (race -- `repoScope.launch` di atas bisa belum
     * selesai saat baris ini jalan). ⚠️ BUKAN transaksi atomik seperti FASE 81
     * -- kuota promo bukan uang, risiko dua pemakaian nyaris bersamaan
     * melewati `maxUses` sedikit jauh lebih ringan daripada overspend saldo,
     * sengaja tidak diberi perlakuan sama.
     */
    fun usePromoCode(id: String) {
        repoScope.launch {
            val db = database ?: return@launch
            db.promoCodeDao().incrementUsage(id)
        }
        val promo = _promoCodes.value.find { it.id == id } ?: return
        tulisPromoCodeKeFirestore(promo.copy(currentUses = promo.currentUses + 1))
    }

    /**
     * TAHAP XXIII (FASE 74) — sekarang menulis ke `config/global` (Firestore),
     * BUKAN lagi `saveToPreferences()` sebagai sumber kebenaran. `saveToPreferences()`
     * TETAP dipanggil (poin 3 rencana) supaya cache lokal terenkripsi selalu
     * punya salinan terbaru untuk dipakai kalau Firestore tidak terjangkau saat
     * app dibuka berikutnya -- perannya turun jadi cadangan luring, bukan dihapus.
     *
     * Efek lokal (`_paymentSettings.value = settings`) tetap dilakukan LANGSUNG
     * di sini (bukan menunggu gema dari `attachRemoteConfigListener`) supaya HP
     * admin sendiri terasa instan -- HP lain baru menerima lewat listener,
     * itulah yang sebenarnya menjawab pertanyaan awal pemilik proyek ini
     * ("apakah mengupdate dari 1 HP berpengaruh ke HP lain?").
     */
    fun updatePaymentSettings(settings: PaymentGatewaySettings) {
        _paymentSettings.value = settings
        saveToPreferences()
        tulisPaymentSettingsKeFirestore(redaksiKredensialUntukFirestore(settings))
    }

    /**
     * ⚠️ **Temuan keamanan nyata, diperbaiki SEBELUM sempat terkirim** (pola sama
     * seperti jebakan-jebakan yang ditemukan lewat kritik-ulang FASE 72): `config/
     * global` bersifat `allow read: if true` -- PUBLIK, bisa dibaca siapa pun,
     * bahkan tanpa login. Rencana FASE 74 secara eksplisit cuma menyebut
     * `geminiApiKey`/`deepseekApiKey` sebagai field yang harus dikecualikan
     * (SAAT ITU memang dekoratif, kunci asli murni dari `BuildConfig`) -- tapi
     * `PaymentGatewaySettings` berisi BEBERAPA field kredensial berbentuk sama, dan
     * `midtransServerKey` KHUSUSNYA **BUKAN dekoratif**: `MidtransApiClient` (diaudit
     * "susulan 2026-09-01" di plan doc) sungguh-sungguh memakainya untuk menandatangani
     * panggilan Basic-Auth ke API Midtrans NYATA. Mengirim `PaymentGatewaySettings`
     * APA ADANYA ke Firestore berarti membocorkan kredensial pembayaran sungguhan
     * (kalau admin sudah mengisinya) ke dokumen publik. Field-field ini
     * DIKOSONGKAN sebelum ditulis ke Firestore -- lihat `attachRemoteConfigListener`
     * untuk sisi pembacanya (nilai lokal dipertahankan, TIDAK ditimpa string
     * kosong dari dokumen jauh).
     *
     * Susulan 2026-09-03 -- `geminiApiKey`/`deepseekApiKey` TIDAK LAGI dekoratif
     * murni: sekarang punya jalur nyata via `secrets/gemini`/`secrets/deepseek`
     * (lihat `attachSecretsListener`), pola SAMA seperti `midtransServerKey`. Field
     * ini TETAP wajib diredaksi di sini -- `config/global` publik TETAP bukan
     * tempatnya kunci sungguhan, terlepas dari BuildConfig atau dokumen secrets.
     */
    private fun redaksiKredensialUntukFirestore(settings: PaymentGatewaySettings): PaymentGatewaySettings = settings.copy(
        geminiApiKey = "",
        deepseekApiKey = "",
        googleClientSecret = "",
        midtransServerKey = "",
        smtpApiKey = "",
        fcmServerKey = "",
        imageUploadApiKey = ""
    )

    /**
     * Firestore cuma menyinkronkan `PaymentGatewaySettings` YANG SUDAH DIREDAKSI
     * (lihat [redaksiKredensialUntukFirestore]) sebagai SATU string JSON dalam
     * SATU field dokumen -- pola sama seperti cache `dataSekunderJson`/
     * `naskahJson` TAHAP XVI, dipilih supaya tidak perlu memecah ~80 field data
     * class jadi field Firestore satu-satu (rawan mismatch tipe Double/Long/Map
     * di Firestore) dan supaya format simpan persis sama dengan `securePrefs`'s
     * `kelyra_payment_settings` -- SATU fungsi decode
     * (`json.decodeFromString<PaymentGatewaySettings>`) berlaku untuk kedua
     * sumber, lokal maupun jauh.
     */
    private fun tulisPaymentSettingsKeFirestore(settings: PaymentGatewaySettings) {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            val str = jsonEncoder.encodeToString(settings)
            firestore.collection("config").document("global")
                .set(mapOf("json" to str))
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // TAHAP XXIII (FASE 77) -- guard sekali-pakai, pola identik FASE 75-76.
    private var sudahMencobaSemaiPackages = false
    private var sudahMencobaSemaiMissions = false

    /**
     * TAHAP XXIII (FASE 77) — pola identik `attachDukunsListener`/
     * `attachKnowledgeListener` (FASE 75-76): remote kosong tidak pernah
     * menimpa lokal, disemai sekali begitu terdeteksi kosong. `PackageDef`
     * tidak punya field kredensial, tidak butuh redaksi.
     *
     * **Ini fungsi PERTAMA yang membuat katalog paket kristal benar-benar
     * persisten** — sebelum fase ini, `_packages` cuma `MutableStateFlow` di
     * memori tanpa jalur simpan sama sekali (beda dari dukuns/knowledge yang
     * setidaknya sudah punya `saveToPreferences()` lokal) — bukan migrasi dari
     * cache lama, benar-benar dari nol.
     */
    private fun attachPackagesListener() {
        try {
            firestore.collection("packages")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (snapshot.isEmpty) {
                        if (!sudahMencobaSemaiPackages) {
                            sudahMencobaSemaiPackages = true
                            semaiPackagesKeFirestoreJikaKosong()
                        }
                        return@addSnapshotListener
                    }
                    try {
                        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                        val remoteList = snapshot.documents.mapNotNull { doc ->
                            doc.getString("json")?.let { str ->
                                try { jsonParser.decodeFromString<PackageDef>(str) } catch (e: Exception) { null }
                            }
                        }.sortedBy { it.sortOrder }
                        if (remoteList.isNotEmpty()) {
                            _packages.value = remoteList
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun tulisPackageKeFirestore(pkg: PackageDef) {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            firestore.collection("packages").document(pkg.packageId)
                .set(mapOf("json" to jsonEncoder.encodeToString(pkg)))
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun semaiPackagesKeFirestoreJikaKosong() {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            val batch = firestore.batch()
            _packages.value.forEach { pkg ->
                val ref = firestore.collection("packages").document(pkg.packageId)
                batch.set(ref, mapOf("json" to jsonEncoder.encodeToString(pkg)))
            }
            batch.commit().addOnFailureListener { e ->
                e.printStackTrace()
                if (!adalahPermissionDenied(e)) sudahMencobaSemaiPackages = false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            sudahMencobaSemaiPackages = false
        }
    }

    /**
     * TAHAP XXIII (FASE 77) — pola serupa `attachPackagesListener`, TAPI
     * memperbarui `_missionCatalog` (KATALOG MURNI, `completed` selalu `false`
     * di Firestore), BUKAN `_missions` langsung — lihat doc comment
     * `_missionCatalog`/`refreshMissionsForUser` kenapa: `_missions` adalah
     * VIEW per-pengguna (katalog + status klaim lokal per `prefs`), menulis
     * hasil remote langsung ke sana akan membocorkan status "sudah diklaim"
     * SATU pengguna ke SEMUA pengguna lewat dokumen bersama. `refreshMissionsForUser()`
     * dipanggil ulang di akhir supaya sesi yang sedang berjalan langsung
     * melihat katalog baru, bukan menunggu login berikutnya.
     */
    private fun attachMissionsListener() {
        try {
            firestore.collection("missions")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (snapshot.isEmpty) {
                        if (!sudahMencobaSemaiMissions) {
                            sudahMencobaSemaiMissions = true
                            semaiMissionsKeFirestoreJikaKosong()
                        }
                        return@addSnapshotListener
                    }
                    try {
                        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                        val remoteList = snapshot.documents.mapNotNull { doc ->
                            doc.getString("json")?.let { str ->
                                try { jsonParser.decodeFromString<Mission>(str) } catch (e: Exception) { null }
                            }
                        }.sortedBy { it.sortOrder }
                        if (remoteList.isNotEmpty()) {
                            // Katalog jauh SELALU dianggap completed=false (bentuk
                            // seed-nya juga begitu) -- ditegaskan lagi di sini
                            // sebagai jaga-jaga kalau suatu saat ada dokumen yang
                            // ditulis manual di Console dengan completed=true.
                            _missionCatalog.value = remoteList.map { it.copy(completed = false) }
                            refreshMissionsForUser()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun semaiMissionsKeFirestoreJikaKosong() {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            val batch = firestore.batch()
            _missionCatalog.value.forEach { mission ->
                val ref = firestore.collection("missions").document(mission.missionId)
                // completed=false dipatok eksplisit -- katalog bersama TIDAK
                // pernah boleh membawa status klaim siapa pun.
                batch.set(ref, mapOf("json" to jsonEncoder.encodeToString(mission.copy(completed = false))))
            }
            batch.commit().addOnFailureListener { e ->
                e.printStackTrace()
                if (!adalahPermissionDenied(e)) sudahMencobaSemaiMissions = false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            sudahMencobaSemaiMissions = false
        }
    }

    /** Satu kode promo = satu dokumen `promoCodes/{code}` (KUNCI adalah `code`,
     *  BUKAN `id` Room -- dua identitas berbeda, disengaja per skema FASE 70).
     *  `PromoCode` tidak punya field kredensial, tidak butuh redaksi. Percobaan
     *  tulis dari sesi BUKAN admin gagal permission-denied dengan aman (aturan
     *  FASE 72), ditangkap & dilewati -- lihat komentar di pemanggilnya. */
    private fun tulisPromoCodeKeFirestore(promo: PromoCode) {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            firestore.collection("promoCodes").document(promo.code.uppercase())
                .set(mapOf("json" to jsonEncoder.encodeToString(promo)))
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * TAHAP XXIV (FASE 82) — pola serupa `attachDukunsListener`, TAPI aturan
     * bacanya BEDA (FASE 72 Jebakan #4): `list` seluruh koleksi ini CUMA boleh
     * admin (cegah pengguna biasa mendaftar/enumerasi kode yang belum resmi
     * diumumkan). Karena itu listener KOLEKSI PENUH ini hanya benar-benar
     * berhasil untuk sesi admin -- untuk pengguna biasa, percobaan `list` akan
     * gagal permission-denied (DIHARAPKAN, bukan galat untuk ditindaklanjuti),
     * `_promoCodes.value` tetap bersumber dari Room (collector yang sudah ada
     * di `loadFromPreferences`) untuk sesi itu. Validasi SATU kode oleh
     * pengguna biasa memakai `get` (publik) di [validatePromoCode], BUKAN
     * lewat listener ini -- lihat doc comment fungsi itu.
     *
     * TIDAK ADA mekanisme semai-jika-kosong di sini (beda dari dukuns/
     * knowledge/missions/packages) -- kode promo murni dibuat admin, tidak
     * punya "katalog bawaan" yang wajar disemai otomatis; koleksi kosong
     * adalah keadaan normal, bukan tanda rusak.
     */
    private fun attachPromoCodesListener() {
        try {
            firestore.collection("promoCodes")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || snapshot.isEmpty) return@addSnapshotListener
                    try {
                        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                        val remoteList = snapshot.documents.mapNotNull { doc ->
                            doc.getString("json")?.let { str ->
                                try { jsonParser.decodeFromString<PromoCode>(str) } catch (e: Exception) { null }
                            }
                        }
                        if (remoteList.isNotEmpty()) {
                            _promoCodes.value = remoteList
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // TAHAP XXIII (FASE 75) -- guard SEKALI PAKAI supaya listener yang ber-refire
    // (mis. gema dari batch seeding-nya sendiri) tidak berulang kali mencoba
    // menyemai koleksi yang sama. Aman di-reset ke false kalau perlu dicoba lagi
    // (mis. batch commit gagal) -- lihat semaiDukunsKeFirestoreJikaKosong().
    private var sudahMencobaSemaiDukuns = false

    /**
     * TAHAP XXIII (FASE 75) — dipanggil sekali dari `loadFromPreferences()`,
     * pola & alasan identik `attachRemoteConfigListener` (FASE 74): cache lokal
     * dulu (TAHAP 1), listener ini yang jadi TAHAP 3. Katalog dukun jadi sumber
     * kebenaran TUNGGAL di Firestore begitu koleksi `dukuns` sudah terisi --
     * logika merge canonical-vs-tersimpan lama di `loadFromPreferences` TETAP
     * ADA APA ADANYA (tidak disentuh fase ini) sebagai cache/fallback luring,
     * bukan digantikan.
     *
     * ⚠️ **Jebakan bootstrap, ditemukan sebelum sempat jadi bug nyata**: proyek
     * `kelyra-6b434` yang sungguhan BELUM PERNAH diisi koleksi `dukuns` sama
     * sekali -- kalau listener ini menimpa `_dukuns.value` dengan daftar KOSONG
     * begitu saja saat koleksi memang kosong, app kehilangan seluruh 7 dukun
     * sampai admin mengisi ulang manual satu-satu. Dua pengaman: (1) hasil
     * remote HANYA dipakai kalau tidak kosong; (2) kalau memang kosong, koleksi
     * itu SEKALI disemai dari data lokal yang sudah ada (`_dukuns.value` --
     * canonical + kustomisasi tersimpan, hasil merge yang sudah dimuat sebelum
     * listener ini terpasang), supaya proyek Firestore yang sungguhan langsung
     * punya data nyata, bukan tetap kosong selamanya.
     */
    private fun attachDukunsListener() {
        try {
            firestore.collection("dukuns")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (snapshot.isEmpty) {
                        if (!sudahMencobaSemaiDukuns) {
                            sudahMencobaSemaiDukuns = true
                            semaiDukunsKeFirestoreJikaKosong()
                        }
                        return@addSnapshotListener
                    }
                    try {
                        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                        val remoteList = snapshot.documents.mapNotNull { doc ->
                            doc.getString("json")?.let { str ->
                                try { jsonParser.decodeFromString<Dukun>(str) } catch (e: Exception) { null }
                            }
                        }.sortedBy { it.sortOrder }
                        if (remoteList.isNotEmpty()) {
                            _dukuns.value = remoteList
                            saveToPreferences()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** Dipanggil HANYA saat koleksi `dukuns` di Firestore terbukti kosong (lihat
     *  [attachDukunsListener]) -- migrasi sekali-jalan dari data lokal yang
     *  sudah dimuat (`_dukuns.value`) ke Firestore, bukan hardcode ulang
     *  `initialDukuns()` saja, supaya kustomisasi admin lokal (harga, urutan,
     *  aktif/nonaktif) yang mungkin sudah ada tidak hilang begitu migrasi. */
    private fun semaiDukunsKeFirestoreJikaKosong() {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            val batch = firestore.batch()
            _dukuns.value.forEach { dukun ->
                val ref = firestore.collection("dukuns").document(dukun.dukunId)
                batch.set(ref, mapOf("json" to jsonEncoder.encodeToString(dukun)))
            }
            batch.commit().addOnFailureListener { e ->
                e.printStackTrace()
                if (!adalahPermissionDenied(e)) sudahMencobaSemaiDukuns = false // boleh dicoba lagi kalau gagal SEMENTARA
            }
        } catch (e: Exception) {
            e.printStackTrace()
            sudahMencobaSemaiDukuns = false
        }
    }

    // TAHAP XXIII (FASE 76) -- guard sekali-pakai, pola & alasan identik
    // sudahMencobaSemaiDukuns (FASE 75).
    private var sudahMencobaSemaiKnowledge = false

    /**
     * TAHAP XXIII (FASE 76) — pola & alasan identik `attachDukunsListener`
     * (FASE 75): cache lokal dulu (TAHAP 1, logika merge/fallback lama di
     * `loadFromPreferences` TETAP ADA apa adanya), listener ini TAHAP 3, koleksi
     * `knowledge` jadi sumber kebenaran begitu terisi, remote KOSONG tidak
     * pernah menimpa state lokal, dan begitu terdeteksi kosong disemai SEKALI
     * dari `_knowledgeUnits.value` yang sudah dimuat (hanya 29 entitas bawaan
     * `DefaultKnowledgeStore` saat ini -- jauh di bawah batas 500 operasi
     * `WriteBatch`, satu batch saja cukup, tidak perlu skrip Admin SDK Node.js
     * terpisah seperti yang draf rencana pertimbangkan untuk skenario "ratusan
     * entitas").
     */
    private fun attachKnowledgeListener() {
        try {
            firestore.collection("knowledge")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (snapshot.isEmpty) {
                        if (!sudahMencobaSemaiKnowledge) {
                            sudahMencobaSemaiKnowledge = true
                            semaiKnowledgeKeFirestoreJikaKosong()
                        }
                        return@addSnapshotListener
                    }
                    try {
                        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                        val remoteList = snapshot.documents.mapNotNull { doc ->
                            doc.getString("json")?.let { str ->
                                try { jsonParser.decodeFromString<KnowledgeUnit>(str) } catch (e: Exception) { null }
                            }
                        }.sortedByDescending { it.priority }
                        if (remoteList.isNotEmpty()) {
                            _knowledgeUnits.value = remoteList
                            saveToPreferences()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** Dipanggil HANYA saat koleksi `knowledge` terbukti kosong -- pola identik
     *  [semaiDukunsKeFirestoreJikaKosong] (FASE 75). */
    private fun semaiKnowledgeKeFirestoreJikaKosong() {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            val batch = firestore.batch()
            _knowledgeUnits.value.forEach { unit ->
                val ref = firestore.collection("knowledge").document(unit.unitId)
                batch.set(ref, mapOf("json" to jsonEncoder.encodeToString(unit)))
            }
            batch.commit().addOnFailureListener { e ->
                e.printStackTrace()
                if (!adalahPermissionDenied(e)) sudahMencobaSemaiKnowledge = false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            sudahMencobaSemaiKnowledge = false
        }
    }

    /**
     * TAHAP XXIII (FASE 74) — dipanggil sekali dari `loadFromPreferences()`,
     * SESUDAH cache lokal (SharedPreferences) selesai dimuat -- persis TAHAP 1
     * (LOADING, dari cache) -> TAHAP 3 (SINKRONISASI, listener Firestore) di
     * kontrak buka-app (FASE 70). UI utama sudah bisa tampil dari cache lokal
     * SEBELUM listener ini sempat terpasang; begitu Firestore menjawab (baik
     * dari cache disknya sendiri maupun jaringan), `_paymentSettings` diperbarui
     * lagi -- inilah yang membuat perubahan admin dari SATU HP terlihat oleh HP
     * lain dalam hitungan detik, pertanyaan awal yang memicu seluruh rencana
     * backend ini.
     *
     * Galat (Firestore tidak terjangkau, dsb.) SENGAJA dilewati diam-diam --
     * UI tetap jalan dari cache lokal yang sudah dimuat, disiplin luring yang
     * sama sejak awal proyek ini (`catatPemakaianToken` FASE 28 dst.), bukan
     * kegagalan yang perlu ditampilkan ke pengguna.
     */
    private fun attachRemoteConfigListener() {
        try {
            firestore.collection("config").document("global")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val str = snapshot?.getString("json") ?: return@addSnapshotListener
                    try {
                        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                        val remote = jsonParser.decodeFromString<PaymentGatewaySettings>(str)
                        // Field kredensial TIDAK PERNAH datang dari Firestore (lihat
                        // redaksiKredensialUntukFirestore) -- pertahankan nilai LOKAL
                        // yang sudah ada untuk field-field itu, jangan ditimpa string
                        // kosong dari dokumen publik.
                        val current = _paymentSettings.value
                        val gabungan = remote.copy(
                            geminiApiKey = current.geminiApiKey,
                            deepseekApiKey = current.deepseekApiKey,
                            googleClientSecret = current.googleClientSecret,
                            midtransServerKey = current.midtransServerKey,
                            smtpApiKey = current.smtpApiKey,
                            fcmServerKey = current.fcmServerKey,
                            imageUploadApiKey = current.imageUploadApiKey
                        )
                        _paymentSettings.value = gabungan
                        saveToPreferences()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * TAHAP XXVIII (susulan 2026-09-03) — permintaan eksplisit pemilik
     * proyek: "tidak ada setting server key di admin, analisa dan
     * kerjakan". `attachRemoteConfigListener()` di atas SENGAJA
     * mempertahankan `midtransServerKey` LOKAL (redaksi FASE 74, karena
     * `config/global` publik) -- artinya kunci Midtrans ASLI yang admin
     * isi di SATU perangkat sebelumnya tidak PERNAH terlihat perangkat
     * lain, termasuk perangkat pengguna yang sungguh-sungguh checkout.
     * Fungsi ini membaca dokumen TERPISAH `secrets/midtrans` (BUKAN
     * publik -- `allow read` mensyaratkan login, `allow write` cuma
     * admin, lihat `docs/firestore.rules`) supaya kunci sungguhan yang
     * admin isi lewat dashboard web BENAR-BENAR dipakai SEMUA pengguna
     * saat checkout, bukan cuma di perangkat admin sendiri.
     *
     * ⚠️ **Batasan keamanan yang jujur diakui, bukan disembunyikan**: ini
     * BUKAN penyimpanan rahasia sungguhan di server. Siapa pun yang
     * PUNYA AKUN (gratis didaftarkan) & buka DevTools/Firestore SDK BISA
     * membaca dokumen ini. Levelnya SAMA dengan risiko kunci tertanam di
     * APK yang didekompilasi -- BUKAN regresi dari kondisi sebelumnya,
     * tapi juga BUKAN solusi akhir. Solusi sungguhan (kunci TIDAK PERNAH
     * menyentuh klien sama sekali) butuh Cloud Function yang MEMBUAT
     * transaksi Snap di server (lebih besar dari FASE 88 yang cuma
     * menerima webhook) -- di luar cakupan susulan ini, dicatat sebagai
     * perbaikan masa depan yang benar.
     */
    private fun attachSecretsListener() {
        try {
            firestore.collection("secrets").document("midtrans")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val key = snapshot?.getString("serverKey") ?: return@addSnapshotListener
                    if (key.isBlank()) return@addSnapshotListener
                    _paymentSettings.value = _paymentSettings.value.copy(midtransServerKey = key)
                    saveToPreferences()
                }
            // Susulan 2026-09-03 -- pola identik persis di atas, dua dokumen baru
            // `secrets/gemini`/`secrets/deepseek` (field `apiKey`), menimpa kunci AI
            // sungguhan yang tadinya HANYA bisa diisi lewat BuildConfig (env var saat
            // build). Sekarang admin bisa mengisinya lewat dashboard web tanpa rebuild --
            // lihat KonfigurasiMesin.apiKeyGemini()/apiKeyDeepSeek() di KelyraAIEngine.kt
            // untuk aturan jatuh-mundurnya. Batasan keamanan SAMA seperti secrets/midtrans
            // di atas (bukan rahasia server sungguhan, level risiko setara kunci di APK
            // yang didekompilasi) -- lihat doc comment lengkap di atas fungsi ini.
            firestore.collection("secrets").document("gemini")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val key = snapshot?.getString("apiKey") ?: return@addSnapshotListener
                    if (key.isBlank()) return@addSnapshotListener
                    _paymentSettings.value = _paymentSettings.value.copy(geminiApiKey = key)
                    saveToPreferences()
                }
            firestore.collection("secrets").document("deepseek")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val key = snapshot?.getString("apiKey") ?: return@addSnapshotListener
                    if (key.isBlank()) return@addSnapshotListener
                    _paymentSettings.value = _paymentSettings.value.copy(deepseekApiKey = key)
                    saveToPreferences()
                }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setMaintenanceMode(
        enabled: Boolean,
        title: String? = null,
        message: String? = null,
        estimatedTime: String? = null
    ) {
        val current = _paymentSettings.value
        _paymentSettings.value = current.copy(
            maintenanceModeEnabled = enabled,
            maintenanceTitle = title ?: current.maintenanceTitle,
            maintenanceMessage = message ?: current.maintenanceMessage,
            maintenanceEstimatedTime = estimatedTime ?: current.maintenanceEstimatedTime
        )
        saveToPreferences()
    }

    fun createPaymentOrder(packageId: String, gateway: String, channel: String): Result<PaymentOrder> {
        val user = _currentUser.value ?: return Result.failure(Exception("Pengguna belum login"))
        val pkg = _packages.value.find { it.packageId == packageId } ?: return Result.failure(Exception("Paket tidak ditemukan"))
        val settings = _paymentSettings.value

        if (gateway == "MIDTRANS") {
            if (!settings.midtransEnabled) {
                return Result.failure(Exception("Gerbang pembayaran Midtrans sedang dinonaktifkan oleh Sesepuh."))
            }
            // Channel verification based on dashboard toggles
            when (channel.uppercase()) {
                "QRIS" -> if (!settings.enableQris) return Result.failure(Exception("Saluran QRIS sedang dinonaktifkan di Pengaturan."))
                "GOPAY" -> if (!settings.enableGopay) return Result.failure(Exception("Saluran GoPay sedang dinonaktifkan."))
                "SHOPEEPAY" -> if (!settings.enableShopeePay) return Result.failure(Exception("Saluran ShopeePay sedang dinonaktifkan."))
                "DANA" -> if (!settings.enableDana) return Result.failure(Exception("Saluran DANA sedang dinonaktifkan."))
                "OVO" -> if (!settings.enableOvo) return Result.failure(Exception("Saluran OVO sedang dinonaktifkan."))
                "LINKAJA" -> if (!settings.enableLinkAja) return Result.failure(Exception("Saluran LinkAja sedang dinonaktifkan."))
                "BCA_VA" -> if (!settings.enableBcaVa) return Result.failure(Exception("BCA Virtual Account sedang dinonaktifkan."))
                "MANDIRI_VA" -> if (!settings.enableMandiriVa) return Result.failure(Exception("Mandiri Virtual Account sedang dinonaktifkan."))
                "BRI_VA" -> if (!settings.enableBriVa) return Result.failure(Exception("BRI Virtual Account sedang dinonaktifkan."))
                "BNI_VA" -> if (!settings.enableBniVa) return Result.failure(Exception("BNI Virtual Account sedang dinonaktifkan."))
                "CIMB_VA" -> if (!settings.enableCimbVa) return Result.failure(Exception("CIMB Virtual Account sedang dinonaktifkan."))
                "CREDIT_CARD" -> if (!settings.enableCreditCard) return Result.failure(Exception("Kartu Kredit/Debit sedang dinonaktifkan."))
            }
        }
        if (gateway == "GOOGLE_PLAY" && !settings.googleBillingEnabled) {
            return Result.failure(Exception("Pembayaran Google Play Billing sedang dinonaktifkan."))
        }

        val orderNum = "KLYR-${System.currentTimeMillis().toString().takeLast(7)}"
        val timeStamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

        val snapToken = "SNAP-${UUID.randomUUID().toString().replace("-", "").take(20)}"
        // Susulan 2026-09-04 -- harga per region. MIDTRANS SELALU domestik (IDR) di
        // sini apa pun region -- gateway itu cuma bisa memproses Rupiah. GOOGLE_PLAY
        // memakai harga terdeteksi (jatuh balik ke domestik kalau admin belum mengisi
        // priceIntl) sebagai NILAI YANG DICATAT, bukan yang benar-benar ditagihkan --
        // Play tetap menagih sesuai ProductDetails-nya sendiri, lihat doc comment
        // PackageDef.priceIntl.
        val (hargaTertagih, mataUangTertagih, _) = RegionPricing.hargaUntukGerbang(pkg, isIndonesiaRegion, gateway)
        val qrPayload = MidtransApiClient.generateEmvCoQris(orderNum, pkg.price.toLong())
        val vaInfo = MidtransApiClient.generateVaNumber(channel, orderNum)
        val deepLink = MidtransApiClient.generateDeepLink(channel, orderNum)

        val order = PaymentOrder(
            orderId = orderNum,
            packageId = pkg.packageId,
            packageName = "${pkg.crystals} Kristal Padepokan",
            crystals = pkg.crystals,
            amount = hargaTertagih,
            currency = mataUangTertagih,
            gateway = gateway,
            channel = channel,
            status = "PENDING",
            snapToken = snapToken,
            qrCodePayload = qrPayload,
            vaNumber = vaInfo.second,
            bankName = vaInfo.first,
            deepLinkUrl = deepLink,
            createdAt = timeStamp
        )

        _paymentOrders.value = listOf(order) + _paymentOrders.value

        // TAHAP XXIV (FASE 82) -- celah "T2" nyata KETIGA ditemukan di fase ini:
        // PaymentOrderDao.insertOrder()/updateOrder() SUDAH ADA sejak awal (dipakai
        // Admin's revenue-stats query `getAllOrdersDirect()`) tapi TIDAK PERNAH
        // dipanggil dari sini -- order sebelumnya cuma hidup di _paymentOrders.value,
        // hilang total tiap app di-restart, pola sama seperti FASE 77 (misi/paket).
        database?.let { db ->
            repoScope.launch {
                try {
                    db.paymentOrderDao().insertOrder(
                        PaymentOrderEntity(
                            orderId = order.orderId,
                            userId = user.id,
                            packageId = order.packageId,
                            packageName = order.packageName,
                            crystals = order.crystals,
                            amount = order.amount,
                            currency = order.currency,
                            gateway = order.gateway,
                            channel = order.channel,
                            status = order.status,
                            snapToken = order.snapToken,
                            qrCodePayload = order.qrCodePayload,
                            vaNumber = order.vaNumber,
                            bankName = order.bankName,
                            deepLinkUrl = order.deepLinkUrl,
                            createdAt = order.createdAt,
                            completedAt = order.completedAt
                        )
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // TAHAP XXIV (FASE 82) -- tulis order BARU (status PENDING) ke Firestore juga.
        // ⚠️ Order yang SUDAH SELESAI (completePayment(), di bawah) SENGAJA TIDAK
        // ditulis ke Firestore -- lihat doc comment completePayment() kenapa.
        tulisPaymentOrderKeFirestore(user.id, order)

        return Result.success(order)
    }

    /** Satu order = satu dokumen `users/{uid}/paymentOrders/{orderId}`, pola SATU
     *  field JSON identik koleksi lain. Aturan FASE 72 mengizinkan klien membuat
     *  (`status == "PENDING"`), jadi write ini SELALU comply -- beda dari upaya
     *  update status di completePayment() yang SENGAJA tidak dicoba. */
    private fun tulisPaymentOrderKeFirestore(userId: String, order: PaymentOrder) {
        repoScope.launch {
            try {
                val jsonEncoder = Json { encodeDefaults = true }
                firestore.collection("users").document(userId)
                    .collection("paymentOrders").document(order.orderId)
                    .set(mapOf("json" to jsonEncoder.encodeToString(order)))
                    .addOnFailureListener { e -> e.printStackTrace() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * TAHAP XXIV (FASE 82) — dipanggil dari SETIAP jalur yang mengisi
     * `_currentUser.value` (login, register, loginWithGoogle, pemulihan sesi),
     * pola identik `loadUserWalletTransactionsFromDb`. Menutup celah T2 di atas
     * (order sekarang benar-benar tersimpan Room, jadi ada yang perlu dimuat
     * balik).
     */
    private fun loadUserPaymentOrdersFromDb(userId: String) {
        val db = database ?: return
        repoScope.launch {
            try {
                val dbOrders = db.paymentOrderDao().getOrdersForUser(userId)
                // getOrdersForUser mengembalikan Flow -- ambil snapshot pertama saja
                // di sini (pola muat-sekali, sama seperti loadUserWalletTransactionsFromDb/
                // loadUserConsultationsFromDb, BUKAN listener Room jangka panjang).
                val list = dbOrders.firstOrNull()
                if (!list.isNullOrEmpty()) {
                    _paymentOrders.value = list.map { it.toPaymentOrder() }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * TAHAP XXIV (FASE 82) — ⚠️ **sengaja TIDAK menulis status "SUCCESS" ke
     * Firestore.** `docs/firestore.rules` (FASE 72) eksplisit melarangnya:
     * `allow update: if ... request.resource.data.status == resource.data.status`
     * pada `users/{uid}/paymentOrders/{id}` — klien HANYA boleh membuat order
     * (status awal `PENDING`), TIDAK BOLEH menandai sukses sendiri. Itu
     * disengaja sejak FASE 72 (anti-fraud: mencegah pengguna memalsukan
     * pembayaran lewat panggilan Firestore langsung) — fungsi ini tetap
     * menandai sukses secara LOKAL (Room + memori, sama seperti sebelum fase
     * ini) karena verifikasi server sungguhan (Cloud Function membaca webhook
     * Midtrans/RTDN Google Play asli lalu menulis via Admin SDK yang
     * MELEWATI rules ini) masih TAHAP XXVI, sengaja ditunda. Mencoba menulis
     * status ke sini akan SELALU ditolak `permission-denied` -- tidak dicoba
     * sama sekali, bukan kegagalan yang perlu ditangkap.
     */
    fun completePayment(orderId: String): Result<PaymentOrder> {
        val user = _currentUser.value ?: return Result.failure(Exception("Pengguna belum login"))

        // Whole check-then-mutate sequence is atomic now (see walletLock doc comment) —
        // previously two near-simultaneous calls for the same orderId (e.g. a confirm
        // button double-tap) could both pass the "status != SUCCESS" check before either
        // wrote the new status, crediting crystals twice for one order.
        val updatedOrder: PaymentOrder
        val completedTime: String
        synchronized(walletLock) {
            val existingOrder = _paymentOrders.value.find { it.orderId == orderId }
                ?: return Result.failure(Exception("Pesanan tidak ditemukan"))

            if (existingOrder.status == "SUCCESS") {
                return Result.success(existingOrder)
            }

            completedTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            updatedOrder = existingOrder.copy(status = "SUCCESS", completedAt = completedTime)

            _paymentOrders.value = _paymentOrders.value.map {
                if (it.orderId == orderId) updatedOrder else it
            }

            // Credit crystals to user balance in memory
            val currentSnapshot = _currentUser.value ?: user
            _currentUser.value = currentSnapshot.copy(crystals = currentSnapshot.crystals + updatedOrder.crystals)
        }

        // Add to wallet transaction ledger
        val gatewayLabel = if (updatedOrder.gateway == "MIDTRANS") "Midtrans (${updatedOrder.channel})" else "Google Play"
        val txId = "tx_${updatedOrder.orderId}"
        val reasonText = "Top Up $gatewayLabel [#${updatedOrder.orderId}]"
        val newTx = WalletTransaction(
            id = txId,
            type = "credit",
            currency = "kristal",
            amount = updatedOrder.crystals,
            reason = reasonText,
            createdAt = completedTime
        )
        _transactions.value = listOf(newTx) + _transactions.value

        // Persist to Room Database atomically
        val db = database
        if (db != null) {
            repoScope.launch {
                try {
                    db.userDao().addCrystals(user.id, updatedOrder.crystals)
                    db.walletTransactionDao().insertTransaction(
                        WalletTransactionEntity(
                            id = txId,
                            userId = user.id,
                            type = "credit",
                            currency = "kristal",
                            amount = updatedOrder.crystals,
                            reason = reasonText,
                            createdAt = completedTime
                        )
                    )
                    // TAHAP XXIV (FASE 82) -- order-nya SENDIRI juga disimpan sekarang
                    // (lihat celah T2 di doc comment createPaymentOrder). SENGAJA TIDAK
                    // ditulis ke Firestore di sini -- lihat doc comment di bawah
                    // tulisPaymentOrderKeFirestore untuk alasannya.
                    db.paymentOrderDao().updateOrder(
                        PaymentOrderEntity(
                            orderId = updatedOrder.orderId,
                            userId = user.id,
                            packageId = updatedOrder.packageId,
                            packageName = updatedOrder.packageName,
                            crystals = updatedOrder.crystals,
                            amount = updatedOrder.amount,
                            currency = updatedOrder.currency,
                            gateway = updatedOrder.gateway,
                            channel = updatedOrder.channel,
                            status = updatedOrder.status,
                            snapToken = updatedOrder.snapToken,
                            qrCodePayload = updatedOrder.qrCodePayload,
                            vaNumber = updatedOrder.vaNumber,
                            bankName = updatedOrder.bankName,
                            deepLinkUrl = updatedOrder.deepLinkUrl,
                            createdAt = updatedOrder.createdAt,
                            completedAt = updatedOrder.completedAt
                        )
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Also add celebratory notification
        val notif = NotificationItem(
            id = "notif_pay_${updatedOrder.orderId}",
            titleId = "Pembayaran Diterima!",
            titleEn = "Payment Confirmed!",
            bodyId = "Selamat! ${updatedOrder.crystals} Kristal telah berhasil ditambahkan ke dompetmu via ${updatedOrder.gateway}.",
            bodyEn = "Success! ${updatedOrder.crystals} Crystals have been added to your wallet via ${updatedOrder.gateway}.",
            icon = "diamond",
            read = false
        )
        _notifications.value = listOf(notif) + _notifications.value

        return Result.success(updatedOrder)
    }

    fun cancelPayment(orderId: String) {
        _paymentOrders.value = _paymentOrders.value.map {
            if (it.orderId == orderId) it.copy(status = "CANCELLED") else it
        }
    }

    fun updateOrderStatus(orderId: String, status: String) {
        _paymentOrders.value = _paymentOrders.value.map {
            if (it.orderId == orderId) it.copy(status = status) else it
        }
    }

    /**
     * TAHAP XXII (FASE 71) — login lewat Firebase Auth nyata (`authRepository`),
     * BUKAN Room lagi. `UserEntity`/`PasswordHasher` di bawah dipensiunkan dari
     * jalur ini (dibiarkan ada, dipakai fase lain yang belum bermigrasi — lihat
     * doc comment `AuthRepository`), bukan dihapus buru-buru.
     *
     * Efek samping SENGAJA dipertahankan sama persis seperti jalur Room lama
     * (currentUser, prefs, muat riwayat wallet/konsultasi, refresh misi) --
     * cuma sumber VERIFIKASI IDENTITAS-nya yang berganti.
     *
     * ⚠️ Riwayat wallet/konsultasi Room LAMA (kalau ada, tersimpan di bawah ID
     * buatan sendiri "u_xxxxx") TIDAK otomatis muncul lagi di sini -- UID
     * Firebase yang baru beda formatnya sama sekali. Ini bukan bug, ini batas
     * cakupan FASE 71 yang sudah dicatat di rencana (migrasi data lama itu
     * sendiri baru FASE 91, kondisional). Dicatat eksplisit di sini juga supaya
     * tidak ada yang bingung nanti kenapa akun lama "kosong".
     */
    // Susulan 2026-09-04 -- suspend sungguhan (dulu sinkron, membungkus
    // authRepository.login() yang sendirinya dulu runBlocking(Dispatchers.IO))
    // -- lihat doc comment lengkap di AuthRepository.login() ihwal bug ANR
    // "app hang & forced close saat daftar" yang diperbaiki bersamaan.
    // Pemanggil (MainViewModel) WAJIB dari viewModelScope.launch { }.
    suspend fun login(identifier: String, pass: String): Result<User> {
        val result = authRepository.login(identifier, pass, _currentLanguage.value)
        result.onSuccess { user ->
            _currentUser.value = user
            prefs?.edit()?.putString("kelyra_active_user_id", user.id)?.apply()
            loadUserWalletTransactionsFromDb(user.id)
            loadUserConsultationsFromDb(user.id) // FASE 80: juga memuat chatHistories dari Room, lihat doc comment fungsinya
            loadUserPaymentOrdersFromDb(user.id) // FASE 82
            attachConsultationsListener(user.id)
            attachChatMessagesListener(user.id)
        }
        return result
    }

    /**
     * TAHAP XXII (FASE 71) — ganti kata sandi lewat Firebase Auth nyata. Beda
     * dari jalur Room lama: TIDAK butuh [userId] lagi (Firebase Auth selalu
     * bertindak atas sesi yang SEDANG masuk, `firebaseAuth.currentUser`) --
     * tanda tangan fungsi dipertahankan apa adanya (parameter [userId] tetap
     * ada tapi tidak dipakai) supaya pemanggil yang ada TIDAK perlu diubah.
     */
    suspend fun changePassword(userId: String, oldPass: String, newPass: String): Result<Unit> {
        if (newPass.length < 4) return Result.failure(Exception("Kata sandi baru minimal 4 karakter."))
        return authRepository.changePassword(oldPass, newPass)
    }

    /**
     * TAHAP XXII (FASE 71 lanjutan) — Google Sign-In NYATA lewat
     * `AuthRepository.signInWithGoogle` (Credential Manager + Firebase Auth),
     * BUKAN lagi simulasi email/nama acak. `suspend` (beda dari `login`/
     * `register` di atas yang tetap sinkron) -- lihat doc comment
     * `AuthRepository.signInWithGoogle` kenapa fungsi ini TIDAK BISA dibungkus
     * `runBlocking` seperti yang lain. Pemanggil (`MainViewModel`) WAJIB
     * memanggil ini dari `viewModelScope.launch { }`, bukan langsung.
     *
     * [context] wajib konteks Activity (dari `LocalContext.current` di
     * Composable pemanggil) -- lihat doc comment `signInWithGoogle` kenapa
     * `applicationContext` tidak cukup.
     */
    suspend fun loginWithGoogle(context: android.content.Context, webClientId: String): Result<User> {
        val settings = _paymentSettings.value
        if (!settings.googleAuthEnabled) {
            return Result.failure(Exception("Autentikasi Google Sign-In sedang dinonaktifkan di pengaturan Padepokan."))
        }

        val result = authRepository.signInWithGoogle(
            context = context,
            webClientId = webClientId,
            currentLanguage = _currentLanguage.value,
            welcomeTickets = settings.googleWelcomeTickets
        )
        result.onSuccess { user ->
            _currentUser.value = user
            prefs?.edit()?.putString("kelyra_active_user_id", user.id)?.apply()
            loadUserWalletTransactionsFromDb(user.id)
            loadUserConsultationsFromDb(user.id)
            loadUserPaymentOrdersFromDb(user.id) // FASE 82
            attachConsultationsListener(user.id)
            attachChatMessagesListener(user.id)
            refreshMissionsForUser(user)
        }
        return result
    }

    /**
     * TAHAP XXII (FASE 71) — daftar akun lewat Firebase Auth nyata + dokumen
     * profil `users/{uid}` di Firestore (tiket=2, kristal=0, role="user"),
     * BUKAN `UserEntity` Room lagi. `agree` tetap wajib true (persis perilaku
     * lama). **FASE 73 (Standar Play Store) susulan**: bukti waktu
     * persetujuan (`consentAgreedAt`) dan verifikasi email sekarang benar-benar
     * tersambung -- lihat `AuthRepository.register` untuk detailnya.
     * `googleRequireEmailVerification` dari setelan admin dioper apa adanya,
     * pola sama seperti `googleWelcomeTickets` di `loginWithGoogle`.
     */
    // Susulan 2026-09-04 -- suspend sungguhan, alasan sama seperti login() di
    // atas. Pemanggil (MainViewModel) WAJIB dari viewModelScope.launch { }.
    suspend fun register(email: String, pass: String, name: String, agree: Boolean): Result<User> {
        if (!agree) {
            return Result.failure(Exception("Segel perjanjian di depan tungku wajib disetujui."))
        }
        if (pass.length < 4) {
            return Result.failure(Exception("Kata sandi minimal 4 karakter."))
        }

        val result = authRepository.register(
            email, pass, name, _currentLanguage.value,
            requireEmailVerification = _paymentSettings.value.googleRequireEmailVerification
        )
        result.onSuccess { user ->
            _currentUser.value = user
            prefs?.edit()?.putString("kelyra_active_user_id", user.id)?.apply()
            attachConsultationsListener(user.id)
            attachChatMessagesListener(user.id)
            refreshMissionsForUser(user)
        }
        return result
    }

    fun logout() {
        detachConsultationsListener()
        detachChatMessagesListener()
        _currentUser.value = null
        _consultations.value = emptyList()
        _chatHistories.value = emptyMap()
        _paymentOrders.value = emptyList() // FASE 82 -- cegah riwayat order akun lama bocor ke sesi berikutnya
        prefs?.edit()?.remove("kelyra_active_user_id")?.apply()
    }

    /**
     * TAHAP XXII (FASE 73, Standar Play Store) — jalur DALAM-APLIKASI
     * penghapusan akun, wajib menurut kebijakan Google Play (lihat doc comment
     * `AuthRepository.deleteAccount` untuk urutan operasi & alasan detailnya).
     * Efek samping lokal sengaja SAMA seperti `logout()` (kosongkan
     * currentUser/consultations/prefs) supaya `MainActivity`'s pemeriksaan
     * `currentUser == null` yang sudah ada otomatis membawa pengguna kembali
     * ke LoginScreen -- tidak perlu jalur navigasi baru.
     */
    suspend fun deleteAccount(): Result<Unit> {
        val result = authRepository.deleteAccount()
        result.onSuccess {
            detachConsultationsListener()
            detachChatMessagesListener()
            _currentUser.value = null
            _consultations.value = emptyList()
            _chatHistories.value = emptyMap()
            _paymentOrders.value = emptyList() // FASE 82
            prefs?.edit()?.remove("kelyra_active_user_id")?.apply()
        }
        return result
    }

    // --- Admin Feature: Send Tickets / Crystals to Specific User ---
    fun grantTicketsToUser(
        userId: String,
        amount: Int,
        reason: String,
        adminSender: String = "Sesepuh Padepokan"
    ): Result<Int> {
        val db = database ?: return Result.failure(Exception("Database belum siap"))
        if (amount <= 0) return Result.failure(Exception("Jumlah tiket harus lebih dari 0"))

        val timeFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val txId = "tx_admin_${System.currentTimeMillis()}_${(100..999).random()}"
        val reasonText = if (reason.isNotBlank()) "Kiriman Berkah Sesepuh: $reason" else "Kiriman Berkah dari Sesepuh Padepokan"

        val updatedBalance = runBlocking(Dispatchers.IO) {
            val user = db.userDao().getUserByIdDirect(userId) ?: return@runBlocking -1
            db.userDao().addTickets(userId, amount)
            db.walletTransactionDao().insertTransaction(
                WalletTransactionEntity(
                    id = txId,
                    userId = userId,
                    type = "credit",
                    currency = "tiket",
                    amount = amount,
                    reason = reasonText,
                    adminSender = adminSender,
                    createdAt = timeFormatted
                )
            )
            user.tickets + amount
        }

        if (updatedBalance < 0) {
            return Result.failure(Exception("Pengguna dengan ID $userId tidak ditemukan"))
        }

        // If currently logged in user is the recipient, update their active state
        if (_currentUser.value?.id == userId) {
            _currentUser.value = _currentUser.value?.copy(tickets = updatedBalance)
            loadUserWalletTransactionsFromDb(userId)
        }

        // Add celebratory notification
        val notif = NotificationItem(
            id = "notif_grant_${System.currentTimeMillis()}",
            titleId = "Wangsit Kiriman Berkah!",
            titleEn = "Gift of Tickets Received!",
            bodyId = "$adminSender telah mengirimkan $amount Tiket untukmu. Alasan: $reasonText",
            bodyEn = "$adminSender sent you $amount Tickets. Reason: $reasonText",
            icon = "sparkle",
            read = false
        )
        _notifications.value = listOf(notif) + _notifications.value

        return Result.success(updatedBalance)
    }

    fun grantCrystalsToUser(
        userId: String,
        amount: Int,
        reason: String,
        adminSender: String = "Sesepuh Padepokan"
    ): Result<Int> {
        val db = database ?: return Result.failure(Exception("Database belum siap"))
        if (amount <= 0) return Result.failure(Exception("Jumlah kristal harus lebih dari 0"))

        val timeFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val txId = "tx_admin_c_${System.currentTimeMillis()}_${(100..999).random()}"
        val reasonText = if (reason.isNotBlank()) "Kiriman Berkah Kristal: $reason" else "Kiriman Berkah Kristal dari Sesepuh Padepokan"

        val updatedBalance = runBlocking(Dispatchers.IO) {
            val user = db.userDao().getUserByIdDirect(userId) ?: return@runBlocking -1
            db.userDao().addCrystals(userId, amount)
            db.walletTransactionDao().insertTransaction(
                WalletTransactionEntity(
                    id = txId,
                    userId = userId,
                    type = "credit",
                    currency = "kristal",
                    amount = amount,
                    reason = reasonText,
                    adminSender = adminSender,
                    createdAt = timeFormatted
                )
            )
            user.crystals + amount
        }

        if (updatedBalance < 0) {
            return Result.failure(Exception("Pengguna tidak ditemukan"))
        }

        if (_currentUser.value?.id == userId) {
            _currentUser.value = _currentUser.value?.copy(crystals = updatedBalance)
            loadUserWalletTransactionsFromDb(userId)
        }

        return Result.success(updatedBalance)
    }

    fun updateUserRole(userId: String, role: String): Result<Boolean> {
        val db = database ?: return Result.failure(Exception("Database belum siap"))
        repoScope.launch {
            db.userDao().updateRole(userId, role)
        }
        if (_currentUser.value?.id == userId) {
            _currentUser.value = _currentUser.value?.copy(role = role)
        }
        return Result.success(true)
    }

    fun deleteUserAccount(userId: String): Result<Boolean> {
        val db = database ?: return Result.failure(Exception("Database belum siap"))
        repoScope.launch {
            db.userDao().deleteUserById(userId)
        }
        return Result.success(true)
    }

    private fun loadUserWalletTransactionsFromDb(userId: String) {
        val db = database ?: return
        repoScope.launch {
            try {
                val dbTxs = db.walletTransactionDao().getTransactionsForUserDirect(userId)
                if (dbTxs.isNotEmpty()) {
                    _transactions.value = dbTxs.map { it.toWalletTransaction() }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadUserConsultationsFromDb(userId: String) {
        val db = database ?: return
        repoScope.launch {
            try {
                val dbConsultations = db.consultationDao().getConsultationsForUserDirect(userId)
                if (dbConsultations.isNotEmpty()) {
                    _consultations.value = dbConsultations.mapNotNull { it.toConsultation() }
                }
                // TAHAP XXIV (FASE 80) -- DALAM coroutine yang SAMA (bukan
                // repoScope.launch terpisah) supaya urutan terjamin:
                // muatChatHistoriesDariDb butuh _consultations.value yang SUDAH
                // terisi baris di atas untuk tahu ID mana yang perlu ditanya.
                muatChatHistoriesDariDb(db)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun switchLanguage(newLang: String) {
        _currentLanguage.value = newLang
        val current = _currentUser.value
        if (current != null) {
            _currentUser.value = current.copy(language = newLang)
            database?.let { db ->
                repoScope.launch {
                    db.userDao().updateLanguage(current.id, newLang)
                }
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        _notifications.value = _notifications.value.map {
            if (it.id == notifId) it.copy(read = true) else it
        }
    }

    private val missionLock = Any()

    /** Guards the read-check-deduct/credit sequence on user.tickets / user.crystals.
     *  Previously only claimMission() was synchronized (via missionLock) — every other
     *  balance mutation (performConsultation, unlockFollowupChatQuota, sendFollowupMessage,
     *  purchasePackage, completePayment) read then wrote _currentUser.value with no lock
     *  at all, so a rapid double-tap (or any other concurrent call) could race: both calls
     *  read the same starting balance, both pass the "enough balance?" check, and both
     *  deduct — an effective double-spend. Wrap just the balance check+mutate step (not
     *  slow AI calls) in synchronized(walletLock) below to close that. */
    private val walletLock = Any()

    /**
     * TAHAP XXIV (FASE 81) — **inti perbaikan fase ini.** `walletLock` di atas
     * cuma menjamin atomik DI SATU PERANGKAT (satu proses JVM) — begitu satu
     * akun bisa dipakai dari BEBERAPA perangkat sekaligus (tujuan utama
     * TAHAP XXIV), dua perangkat yang sama-sama online bisa saja membaca
     * saldo yang sama nyaris bersamaan lalu SAMA-SAMA lolos pemeriksaan cukup,
     * dan sama-sama mendebit — race condition lintas-perangkat yang tidak
     * bisa dicegah `synchronized` biasa sama sekali (itu cuma berlaku dalam
     * satu proses). `Firestore.runTransaction` yang menutupnya: baca+tulis
     * `users/{uid}` di sini dijalankan server-side, atomik, dan Firestore
     * SENDIRI yang otomatis mengulang transaksi kalau ada konflik konkuren
     * (optimistic concurrency) -- bukan sesuatu yang kode ini perlu tangani
     * manual.
     *
     * Split tiket-dulu-baru-kristal (`hitungRincianDebit`) dihitung DI DALAM
     * blok transaksi, terhadap saldo yang BARU DIBACA saat itu juga -- bukan
     * dari `_currentUser.value` yang mungkin sudah basi kalau perangkat lain
     * baru saja mengubahnya.
     *
     * ⚠️ **Batas waktu eksplisit, diriset bukan diasumsikan**: transaksi
     * Firestore TIDAK gagal instan saat offline -- laporan resmi & isu publik
     * SDK (`firebase/firebase-android-sdk`, dicek 2026-09-02) menunjukkan bisa
     * makan 10-30+ DETIK sebelum benar-benar menyerah dengan `UNAVAILABLE`.
     * Tanpa batas waktu sendiri, pengguna OFFLINE akan menunggu puluhan detik
     * SETIAP kali membayar (konsultasi/chat/gerbang) sebelum jatuh ke jalur
     * mundur lokal yang seharusnya instan -- regresi nyata terhadap disiplin
     * "app terasa instan+luring" yang berlaku sejak FASE 28. [TIMEOUT_TRANSAKSI_SALDO_MS]
     * (di bawah) memotong ini jadi maksimal beberapa detik, pola sama seperti
     * `readTimeout`/`connectTimeout` eksplisit yang sudah dipasang untuk
     * panggilan Gemini/DeepSeek.
     */
    private suspend fun debitSaldoAtomik(userId: String, biaya: Int): HasilDebitAtomik {
        val userRef = firestore.collection("users").document(userId)
        return try {
            val (rincian, tiketBaru, kristalBaru) = withContext(Dispatchers.IO) {
                Tasks.await(
                    firestore.runTransaction { transaction ->
                        val snapshot = transaction.get(userRef)
                        val tiketSekarang = (snapshot.getLong("tickets") ?: 0L).toInt()
                        val kristalSekarang = (snapshot.getLong("crystals") ?: 0L).toInt()
                        val r = hitungRincianDebit(tiketSekarang, kristalSekarang, biaya)
                            ?: throw SaldoTidakCukupUntukTransaksi()
                        val tBaru = tiketSekarang - r.tiket
                        val kBaru = kristalSekarang - r.kristal
                        transaction.update(userRef, mapOf("tickets" to tBaru.toLong(), "crystals" to kBaru.toLong()))
                        Triple(r, tBaru, kBaru)
                    },
                    TIMEOUT_TRANSAKSI_SALDO_MS, java.util.concurrent.TimeUnit.MILLISECONDS
                )
            }
            HasilDebitAtomik.Berhasil(rincian, tiketBaru, kristalBaru)
        } catch (e: Exception) {
            // ⚠️ WAJIB dibongkar lewat akarPenyebabAsli() dulu -- Tasks.await()
            // membungkus galat asli dalam ExecutionException, `catch (e:
            // SaldoTidakCukupUntukTransaksi)` terpisah TIDAK PERNAH cocok. Lihat
            // doc comment akarPenyebabAsli() untuk kenapa ini bug fungsional
            // nyata di sini, bukan cuma kosmetik.
            if (akarPenyebabAsli(e) is SaldoTidakCukupUntukTransaksi) {
                HasilDebitAtomik.SaldoKurang
            } else {
                // Offline/jaringan/galat lain -- BUKAN "saldo kurang", pemanggil
                // jatuh ke jalur mundur lokal.
                HasilDebitAtomik.TidakTerjangkau
            }
        }
    }

    /**
     * Titik masuk TUNGGAL dipakai KETIGA pemanggil FASE 81
     * (`performConsultation`, `unlockFollowupChatQuota`, `bukaGerbangTerkunci`):
     * coba [debitSaldoAtomik] dulu; kalau [HasilDebitAtomik.TidakTerjangkau]
     * (offline), jatuh ke jalur LOKAL lama (`synchronized(walletLock)`,
     * `hitungRincianDebit` terhadap `_currentUser.value` -- persis logika yang
     * berlaku di KETIGA fungsi itu SEBELUM fase ini, tidak diubah, cuma
     * dipindah ke satu tempat supaya tidak diketik ulang 3×). Efek samping
     * `_currentUser.value` SUDAH di-set oleh fungsi ini di kedua jalur --
     * pemanggil TIDAK PERLU melakukannya lagi.
     */
    private suspend fun debitSaldoDenganFallback(user: User, biaya: Int, pesanSaldoKurang: String): Result<RincianDebit> {
        return when (val hasil = debitSaldoAtomik(user.id, biaya)) {
            is HasilDebitAtomik.Berhasil -> {
                _currentUser.value = (_currentUser.value ?: user).copy(
                    tickets = hasil.tiketBaru,
                    crystals = hasil.kristalBaru
                )
                Result.success(hasil.rincian)
            }
            is HasilDebitAtomik.SaldoKurang -> Result.failure(Exception(pesanSaldoKurang))
            is HasilDebitAtomik.TidakTerjangkau -> synchronized(walletLock) {
                val currentSnapshot = _currentUser.value ?: user
                val r = hitungRincianDebit(currentSnapshot.tickets, currentSnapshot.crystals, biaya)
                    ?: return Result.failure(Exception(pesanSaldoKurang))
                _currentUser.value = currentSnapshot.copy(
                    tickets = currentSnapshot.tickets - r.tiket,
                    crystals = currentSnapshot.crystals - r.kristal
                )
                Result.success(r)
            }
        }
    }

    // Susulan 2026-09-04 -- kreditSaldoAtomik() (refund atomik) DIHAPUS dari sini.
    // Satu-satunya pemanggilnya adalah bukaGerbangTerkunci() (dihapus juga, lihat
    // catatan dekat definisi lamanya) -- fitur "Gerbang Terkunci" dihapus total atas
    // permintaan eksplisit pemilik proyek ("menu aneh yg meminta 8 kristal... jika
    // fungsi tidak jelas hilangkan saja" -> dikonfirmasi "hapus total fiturnya").
    // debitSaldoAtomik/debitSaldoDenganFallback TIDAK disentuh -- keduanya masih
    // dipakai performConsultation & unlockFollowupChatQuota.

    fun getCurrentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
    fun getCurrentWeekKey(): String = SimpleDateFormat("yyyy-'W'ww", Locale.getDefault()).format(Date())

    fun isShareResultClaimedThisMonth(userId: String?): Boolean {
        if (userId.isNullOrBlank()) return false
        val p = prefs ?: return false
        val savedMonth = p.getString("kelyra_last_share_month_$userId", "") ?: ""
        return savedMonth == getCurrentMonthKey()
    }

    fun isWeeklyClaimedThisWeek(userId: String?): Boolean {
        if (userId.isNullOrBlank()) return false
        val p = prefs ?: return false
        val savedWeek = p.getString("kelyra_last_weekly_claim_$userId", "") ?: ""
        return savedWeek == getCurrentWeekKey()
    }

    fun isFirstRitualClaimed(userId: String?): Boolean {
        if (userId.isNullOrBlank()) return false
        val p = prefs ?: return false
        return p.getBoolean("kelyra_ritual_claimed_$userId", false)
    }

    /**
     * TAHAP XXIII (FASE 77) — sekarang memetakan `_missionCatalog.value`
     * (Firestore-synced sejak `attachMissionsListener`, jatuh ke `initialMissions()`
     * bawaan sampai listener itu menjawab) alih-alih memanggil `initialMissions()`
     * langsung. Status `completed` di sini TETAP dihitung dari `prefs` lokal
     * per-pengguna seperti sebelumnya — TIDAK diubah — cuma sumber KATALOGnya
     * (judul/deskripsi/hadiah tiap misi) yang sekarang bisa disunting admin
     * lintas-perangkat lewat Firestore.
     */
    fun refreshMissionsForUser(user: User? = _currentUser.value) {
        val catalog = _missionCatalog.value
        if (user == null) {
            _missions.value = catalog
            return
        }
        val isShareDone = isShareResultClaimedThisMonth(user.id)
        val isWeeklyDone = isWeeklyClaimedThisWeek(user.id)
        val isRitualDone = isFirstRitualClaimed(user.id)

        _missions.value = catalog.map { mission ->
            when (mission.missionId) {
                "share" -> mission.copy(completed = isShareDone)
                "weekly" -> mission.copy(completed = isWeeklyDone)
                "ritual" -> mission.copy(completed = isRitualDone)
                else -> mission
            }
        }
    }

    fun claimMission(missionId: String): Result<Int> = synchronized(missionLock) {
        val user = _currentUser.value ?: return Result.failure(Exception("Silakan masuk akun terlebih dahulu."))
        val mission = _missions.value.find { it.missionId == missionId } ?: return Result.failure(Exception("Misi tidak ditemukan."))
        
        val currentMonth = getCurrentMonthKey()
        val currentWeek = getCurrentWeekKey()
        val timeNow = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val txId = "tx_${UUID.randomUUID().toString().take(8)}"
        var reasonText = "Misi: ${if (user.language == "id") mission.titleId else mission.title}"

        when (missionId) {
            "share" -> {
                if (isShareResultClaimedThisMonth(user.id)) {
                    return Result.failure(Exception("Misi share hasil sudah diklaim untuk bulan ini. Hadiah tiket akan terbuka lagi bulan depan."))
                }
                prefs?.edit()?.putString("kelyra_last_share_month_${user.id}", currentMonth)?.apply()
                val monthName = SimpleDateFormat("MMMM yyyy", Locale("id")).format(Date())
                reasonText = "Misi: Bagikan Hasil Bacaan ($monthName)"
            }
            "weekly" -> {
                if (isWeeklyClaimedThisWeek(user.id)) {
                    return Result.failure(Exception("Tiket mingguan sudah kamu ambil untuk minggu ini. Segel akan terbuka kembali minggu depan."))
                }
                prefs?.edit()?.putString("kelyra_last_weekly_claim_${user.id}", currentWeek)?.apply()
                val weekNum = SimpleDateFormat("ww", Locale.getDefault()).format(Date())
                reasonText = "Misi: Tiket Mingguan (Minggu ke-$weekNum)"
            }
            "ritual" -> {
                if (isFirstRitualClaimed(user.id)) {
                    return Result.failure(Exception("Misi ritual konsultasi pertama sudah pernah diklaim."))
                }
                if (_consultations.value.isEmpty()) {
                    return Result.failure(Exception("Selesaikan ritual konsultasi pertamamu di Lorong Padepokan terlebih dahulu."))
                }
                prefs?.edit()?.putBoolean("kelyra_ritual_claimed_${user.id}", true)?.apply()
                reasonText = "Misi: Selesaikan Ritual Konsultasi Pertama"
            }
            else -> {
                if (mission.completed) {
                    return Result.failure(Exception("Misi sudah diambil."))
                }
            }
        }

        val updatedUser = user.copy(tickets = user.tickets + mission.rewardAmount)
        _currentUser.value = updatedUser

        val newTx = WalletTransaction(
            id = txId,
            type = "credit",
            currency = mission.rewardType,
            amount = mission.rewardAmount,
            reason = reasonText,
            createdAt = timeNow
        )
        _transactions.value = listOf(newTx) + _transactions.value

        // Persist to Room DB
        database?.let { db ->
            repoScope.launch {
                db.userDao().addTickets(user.id, mission.rewardAmount)
                db.walletTransactionDao().insertTransaction(
                    WalletTransactionEntity(
                        id = txId,
                        userId = user.id,
                        type = "credit",
                        currency = mission.rewardType,
                        amount = mission.rewardAmount,
                        reason = reasonText,
                        createdAt = timeNow
                    )
                )
            }
        }

        refreshMissionsForUser(updatedUser)
        return Result.success(updatedUser.tickets)
    }

    fun claimShareResultMission(): Result<Int> {
        return claimMission("share")
    }

    // NOTE: not called from anywhere in the app right now (verified — no ViewModel/UI
    // call site). Left here in case it's wired up later, but be aware it credits
    // crystals unconditionally with NO payment/order check at all — real purchases go
    // through createPaymentOrder()/completePayment() instead, which do verify payment
    // status first. Don't wire a "buy" button straight to this.
    fun purchasePackage(packageId: String): Result<Int> {
        val user = _currentUser.value ?: return Result.failure(Exception("Belum masuk"))
        val pkg = _packages.value.find { it.packageId == packageId } ?: return Result.failure(Exception("Paket tidak ditemukan"))

        val updatedUser = synchronized(walletLock) {
            val currentSnapshot = _currentUser.value ?: user
            currentSnapshot.copy(crystals = currentSnapshot.crystals + pkg.crystals).also {
                _currentUser.value = it
            }
        }

        val txId = "tx_${UUID.randomUUID().toString().take(6)}"
        val timeNow = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val reasonText = "Beli paket ${pkg.priceLabel}"

        val newTx = WalletTransaction(
            id = txId,
            type = "credit",
            currency = "kristal",
            amount = pkg.crystals,
            reason = reasonText,
            createdAt = timeNow
        )
        _transactions.value = listOf(newTx) + _transactions.value

        // Persist to Room DB
        database?.let { db ->
            repoScope.launch {
                db.userDao().addCrystals(user.id, pkg.crystals)
                db.walletTransactionDao().insertTransaction(
                    WalletTransactionEntity(
                        id = txId,
                        userId = user.id,
                        type = "credit",
                        currency = "kristal",
                        amount = pkg.crystals,
                        reason = reasonText,
                        createdAt = timeNow
                    )
                )
            }
        }

        return Result.success(updatedUser.crystals)
    }

    suspend fun performConsultation(
        dukunId: String,
        birthDate: String,
        targetBirthDate: String = "",
        gender: String = "",
        question: String = "",
        birthTime: String = "",
        relationshipType: String = ""
    ): Result<Consultation> {
        val user = _currentUser.value ?: return Result.failure(Exception("Belum masuk padepokan"))
        val dukun = _dukuns.value.find { it.dukunId == dukunId } ?: return Result.failure(Exception("Paranormal tidak ditemukan"))

        val cost = dukun.costN

        // FASE 38: tiket & kristal dibayar campuran (lihat hitungRincianDebit doc).
        // Check + deduct atomically (see walletLock doc comment) — done before the slow
        // AI generation call below, and NOT held during it, so this stays fast.
        // TAHAP XXIV (FASE 81) -- debit ATOMIK lintas-perangkat, lihat doc comment
        // debitSaldoDenganFallback() untuk urutan (atomik dulu, jatuh ke lokal
        // cuma kalau offline) dan kenapa ini wajib sejak akun bisa dipakai
        // multi-perangkat.
        val rincian = debitSaldoDenganFallback(
            user, cost,
            if (user.language == "id") "Tiket & kristalmu tidak cukup untuk ritual ini." else "Insufficient tickets & crystals for this ritual."
        ).getOrElse { return Result.failure(it) }

        val txId = "tx_${UUID.randomUUID().toString().take(6)}"
        val timeNow = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val reasonText = "Konsultasi: ${dukun.test}"

        // Record transaction(s) — satu baris per mata uang yang sungguh terpakai, supaya
        // riwayat lama (selalu murni tiket) tidak berubah bentuk.
        val newTxs = buildList {
            if (rincian.tiket > 0) add(WalletTransaction(id = "${txId}_t", type = "debit", currency = "tiket", amount = rincian.tiket, reason = reasonText, createdAt = timeNow))
            if (rincian.kristal > 0) add(WalletTransaction(id = "${txId}_k", type = "debit", currency = "kristal", amount = rincian.kristal, reason = reasonText, createdAt = timeNow))
        }
        _transactions.value = newTxs + _transactions.value

        // Synthesize mystical reading result with dynamic Gemini AI & procedural fallback
        val result = generateMysticalReading(
            dukun = dukun,
            birthDate = birthDate,
            targetBirthDate = targetBirthDate,
            gender = gender,
            question = question,
            language = user.language,
            birthTime = birthTime,
            relationshipType = relationshipType
        )

        val consultationId = "c_${UUID.randomUUID().toString().take(8)}"
        val effectiveQuestion = if (relationshipType.isNotBlank()) {
            "[Relasi: $relationshipType] ${if (question.isNotBlank()) question else ""}".trim()
        } else question

        val consultation = Consultation(
            id = consultationId,
            dukunId = dukunId,
            dukunHost = dukun.host,
            birthDate = birthDate,
            birthTime = birthTime,
            targetBirthDate = targetBirthDate,
            gender = gender,
            question = effectiveQuestion,
            result = result,
            currencyUsed = rincian.label,
            tokensUsed = cost,
            language = user.language,
            createdAt = timeNow
        )

        _consultations.value = listOf(consultation) + _consultations.value

        // Persist to Room Database
        database?.let { db ->
            repoScope.launch {
                try {
                    if (rincian.tiket > 0) {
                        db.userDao().addTickets(user.id, -rincian.tiket)
                        db.walletTransactionDao().insertTransaction(
                            WalletTransactionEntity(
                                id = "${txId}_t",
                                userId = user.id,
                                type = "debit",
                                currency = "tiket",
                                amount = rincian.tiket,
                                reason = reasonText,
                                createdAt = timeNow
                            )
                        )
                    }
                    if (rincian.kristal > 0) {
                        db.userDao().addCrystals(user.id, -rincian.kristal)
                        db.walletTransactionDao().insertTransaction(
                            WalletTransactionEntity(
                                id = "${txId}_k",
                                userId = user.id,
                                type = "debit",
                                currency = "kristal",
                                amount = rincian.kristal,
                                reason = reasonText,
                                createdAt = timeNow
                            )
                        )
                    }
                    db.consultationDao().insertConsultation(
                        ConsultationEntity(
                            id = consultationId,
                            userId = user.id,
                            dukunId = dukunId,
                            dukunHost = dukun.host,
                            birthDate = birthDate,
                            birthTime = birthTime,
                            targetBirthDate = targetBirthDate,
                            gender = gender,
                            question = effectiveQuestion,
                            resultJson = Json.encodeToString(result),
                            currencyUsed = rincian.label,
                            tokensUsed = cost,
                            remainingQuestions = 3,
                            language = user.language,
                            createdAt = timeNow
                        )
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // TAHAP XXIV (FASE 79) -- tulis ke Firestore JUGA, terpisah dari blok Room
        // di atas (galat di satu sisi tidak boleh menggagalkan sisi lain -- disiplin
        // luring yang sama sejak awal proyek ini). Room tetap yang membuat bacaan ini
        // terasa instan+luring; Firestore yang membuatnya lintas-perangkat.
        tulisConsultationKeFirestore(user.id, consultation)

        return Result.success(consultation)
    }

    /** Satu bacaan = satu dokumen `users/{uid}/consultations/{id}`, pola SATU
     *  field JSON identik koleksi lain (FASE 74-77) -- `Consultation` tidak
     *  punya field kredensial, tidak butuh redaksi. */
    private fun tulisConsultationKeFirestore(userId: String, consultation: Consultation) {
        repoScope.launch {
            try {
                val jsonEncoder = Json { encodeDefaults = true }
                firestore.collection("users").document(userId)
                    .collection("consultations").document(consultation.id)
                    .set(mapOf("json" to jsonEncoder.encodeToString(consultation)))
                    .addOnFailureListener { e -> e.printStackTrace() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // TAHAP XXIV (FASE 79) -- listener per-pengguna, BEDA dari FASE 74-77 (yang
    // dipasang sekali untuk umur app): ini WAJIB dilepas saat pengguna keluar/
    // ganti akun, kalau tidak listener milik pengguna LAMA bisa menimpa
    // `_consultations.value` pengguna BARU begitu Firestore-nya menjawab
    // belakangan -- kesalahan nyata yang mudah lolos kalau cuma ditambah tanpa
    // dilepas.
    private var consultationsListenerReg: ListenerRegistration? = null

    /**
     * TAHAP XXIV (FASE 79) — dipanggil dari SETIAP jalur yang men-set
     * `_currentUser.value` (login, register, loginWithGoogle, pemulihan sesi
     * saat boot). Pola sama seperti listener FASE 74-77 (remote kosong tidak
     * pernah menimpa lokal -- di sini artinya Room tetap dipakai, cocok dengan
     * "jatuh ke Room kalau [Firestore] tidak [terjangkau]" di rencana), TAPI
     * TANPA mekanisme semai-jika-kosong (pengguna lama yang belum pernah
     * bikin bacaan lewat Firestore memang WAJAR kosong, bukan tanda rusak yang
     * perlu ditambal otomatis).
     */
    private fun attachConsultationsListener(userId: String) {
        consultationsListenerReg?.remove()
        consultationsListenerReg = firestore.collection("users").document(userId)
            .collection("consultations")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.isEmpty) return@addSnapshotListener
                try {
                    val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                    val remoteList = snapshot.documents.mapNotNull { doc ->
                        doc.getString("json")?.let { str ->
                            try { jsonParser.decodeFromString<Consultation>(str) } catch (e: Exception) { null }
                        }
                    }.sortedByDescending { it.createdAt }
                    if (remoteList.isNotEmpty()) {
                        _consultations.value = remoteList
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
    }

    /** Dipanggil dari `logout()`/`deleteAccount()` -- lihat doc comment
     *  [consultationsListenerReg] kenapa ini wajib, bukan opsional. */
    private fun detachConsultationsListener() {
        consultationsListenerReg?.remove()
        consultationsListenerReg = null
    }

    // TAHAP XXIV (FASE 81) -- `suspend` (sebelumnya sinkron biasa) supaya bisa
    // memanggil debitSaldoDenganFallback()/Firestore.runTransaction. Satu-
    // satunya pemanggil (MainViewModel.unlockFollowupChat) SUDAH memanggil ini
    // dari dalam viewModelScope.launch{}, jadi perubahan tanda tangan ini TIDAK
    // butuh perubahan lain di sisi pemanggil.
    suspend fun unlockFollowupChatQuota(consultationId: String): Result<Consultation> {
        val user = _currentUser.value ?: return Result.failure(Exception("Belum masuk padepokan"))
        val consult = _consultations.value.find { it.id == consultationId }
            ?: return Result.failure(Exception("Sesi konsultasi tidak ditemukan"))

        // TAHAP XXIV (FASE 81) -- debit ATOMIK lintas-perangkat, pola sama
        // seperti performConsultation.
        val rincian = debitSaldoDenganFallback(
            user, 1,
            if (user.language == "id") "Tiket & kristal tidak cukup. Butuh 1 untuk 3 pertanyaan." else "Insufficient tickets & crystals. Need 1 for 3 questions."
        ).getOrElse { return Result.failure(it) }

        val updatedConsult: Consultation
        val newQuota: Int
        synchronized(walletLock) {
            // Add 3 questions to quota — re-read the consultation from state in case it
            // changed concurrently (e.g. a follow-up message consumed a question).
            val currentConsult = _consultations.value.find { it.id == consultationId } ?: consult
            newQuota = currentConsult.remainingQuestions + 3
            updatedConsult = currentConsult.copy(remainingQuestions = newQuota)

            _consultations.value = _consultations.value.map {
                if (it.id == consultationId) updatedConsult else it
            }
        }

        val txId = "tx_${UUID.randomUUID().toString().take(6)}"
        val timeNow = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val reasonText = "Buka Quota Chat 3 Pertanyaan"

        val newTxs = buildList {
            if (rincian.tiket > 0) add(WalletTransaction(id = "${txId}_t", type = "debit", currency = "tiket", amount = rincian.tiket, reason = reasonText, createdAt = timeNow))
            if (rincian.kristal > 0) add(WalletTransaction(id = "${txId}_k", type = "debit", currency = "kristal", amount = rincian.kristal, reason = reasonText, createdAt = timeNow))
        }
        _transactions.value = newTxs + _transactions.value

        // Persist to Room Database
        database?.let { db ->
            repoScope.launch {
                try {
                    if (rincian.tiket > 0) {
                        db.userDao().addTickets(user.id, -rincian.tiket)
                        db.walletTransactionDao().insertTransaction(
                            WalletTransactionEntity(id = "${txId}_t", userId = user.id, type = "debit", currency = "tiket", amount = rincian.tiket, reason = reasonText, createdAt = timeNow)
                        )
                    }
                    if (rincian.kristal > 0) {
                        db.userDao().addCrystals(user.id, -rincian.kristal)
                        db.walletTransactionDao().insertTransaction(
                            WalletTransactionEntity(id = "${txId}_k", userId = user.id, type = "debit", currency = "kristal", amount = rincian.kristal, reason = reasonText, createdAt = timeNow)
                        )
                    }
                    db.consultationDao().updateRemainingQuestions(consultationId, newQuota)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        return Result.success(updatedConsult)
    }

    suspend fun sendFollowupMessage(
        consultationId: String,
        message: String,
        dukunId: String
    ): Result<ChatMessage> {
        val user = _currentUser.value ?: return Result.failure(Exception("Belum masuk padepokan"))
        val consult = _consultations.value.find { it.id == consultationId }
            ?: return Result.failure(Exception("Sesi konsultasi tidak ditemukan"))

        // Check + deduct atomically (see walletLock doc comment), and capture whether a
        // ticket was actually spent so we know what to persist below.
        var ticketWasDeducted = false
        val currentQuota: Int
        val unlockTx: WalletTransaction?
        synchronized(walletLock) {
            val currentUserSnapshot = _currentUser.value ?: user
            val currentConsult = _consultations.value.find { it.id == consultationId } ?: consult
            var quota = currentConsult.remainingQuestions

            if (quota <= 0) {
                // Must unlock 3-question bundle with exactly 1 ticket
                if (currentUserSnapshot.tickets < 1) {
                    val errMsg = if (user.language == "id") "Sesi chat terkunci. Butuh 1 tiket untuk membuka 3 pertanyaan." else "Chat locked. Need 1 ticket to unlock 3 questions."
                    return Result.failure(Exception(errMsg))
                }

                // Deduct 1 ticket and set quota: 1 used immediately, 2 remaining
                _currentUser.value = currentUserSnapshot.copy(tickets = currentUserSnapshot.tickets - 1)
                ticketWasDeducted = true
                quota = 3 - 1

                unlockTx = WalletTransaction(
                    id = "tx_${UUID.randomUUID().toString().take(6)}",
                    type = "debit",
                    currency = "tiket",
                    amount = 1,
                    reason = "Buka Sesi Chat Lanjutan (1 Tiket = 3 Pertanyaan)",
                    createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                )
                _transactions.value = listOf(unlockTx) + _transactions.value
            } else {
                // Deduct 1 from existing quota
                quota -= 1
                unlockTx = null
            }

            currentQuota = quota
            // Update consultation quota (when it reaches 0, it is locked again)
            val updatedConsult = currentConsult.copy(remainingQuestions = quota)
            _consultations.value = _consultations.value.map {
                if (it.id == consultationId) updatedConsult else it
            }
        }

        val dukun = _dukuns.value.find { it.dukunId == dukunId }
        val hostName = dukun?.host ?: "Mbah Aruna"

        val userMsg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(6)}",
            consultationId = consultationId,
            role = "user",
            content = message,
            createdAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        )

        val currentList = _chatHistories.value[consultationId] ?: emptyList()

        val replyText = generateFollowupReply(
            dukun = dukun,
            consultation = consult,
            chatHistory = currentList,
            userMessage = message,
            language = user.language
        )

        val emotion = when {
            message.lowercase().contains("nyinyir") || message.lowercase().contains("lucu") -> "nyinyir"
            message.lowercase().contains("kenapa") || message.lowercase().contains("bagaimana") || message.lowercase().contains("cara") -> "mikir"
            message.lowercase().contains("hebat") || message.lowercase().contains("cocok") || message.lowercase().contains("bener") -> "terkesan"
            message.lowercase().contains("haha") || message.lowercase().contains("wkwk") -> "tertawa"
            else -> "normal"
        }

        val assistantMsg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(6)}",
            consultationId = consultationId,
            role = "assistant",
            content = replyText,
            emotion = emotion,
            createdAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        )

        val updatedList = currentList + userMsg + assistantMsg
        _chatHistories.value = _chatHistories.value + (consultationId to updatedList)

        // BUG FIXED HERE: this whole function previously had NO Room persistence at
        // all — the ticket spent to unlock a new question bundle, the wallet ledger
        // entry for it, the updated remainingQuestions count, and both chat messages
        // only ever lived in in-memory StateFlows. Restarting the app silently lost the
        // follow-up chat history and left the DB's ticket balance/quota stale (out of
        // sync with what the UI showed and what performConsultation/unlockFollowupChatQuota
        // persist correctly).
        database?.let { db ->
            repoScope.launch {
                try {
                    if (ticketWasDeducted) {
                        db.userDao().addTickets(user.id, -1)
                        unlockTx?.let { tx ->
                            db.walletTransactionDao().insertTransaction(
                                WalletTransactionEntity(
                                    id = tx.id,
                                    userId = user.id,
                                    type = tx.type,
                                    currency = tx.currency,
                                    amount = tx.amount,
                                    reason = tx.reason,
                                    createdAt = tx.createdAt
                                )
                            )
                        }
                    }
                    db.consultationDao().updateRemainingQuestions(consultationId, currentQuota)
                    db.consultationDao().insertChatMessage(
                        ChatMessageEntity(
                            id = userMsg.id,
                            consultationId = consultationId,
                            role = userMsg.role,
                            content = userMsg.content,
                            emotion = userMsg.emotion,
                            createdAt = userMsg.createdAt,
                            timestamp = userMsg.timestamp
                        )
                    )
                    db.consultationDao().insertChatMessage(
                        ChatMessageEntity(
                            id = assistantMsg.id,
                            consultationId = consultationId,
                            role = assistantMsg.role,
                            content = assistantMsg.content,
                            emotion = assistantMsg.emotion,
                            createdAt = assistantMsg.createdAt,
                            timestamp = assistantMsg.timestamp
                        )
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // TAHAP XXIV (FASE 80) -- tulis KEDUA pesan ke Firestore juga, pola identik
        // FASE 79 (blok terpisah dari Room, satu sisi gagal tidak menggagalkan sisi
        // lain).
        tulisChatMessageKeFirestore(user.id, userMsg)
        tulisChatMessageKeFirestore(user.id, assistantMsg)

        return Result.success(assistantMsg)
    }

    /** Satu pesan = satu dokumen `users/{uid}/chatMessages/{id}` (koleksi RATA --
     *  `consultationId` sudah jadi field DI DALAM `ChatMessage`, dipakai
     *  attachChatMessagesListener() mengelompokkan balik jadi Map per bacaan,
     *  sesuai skema FASE 70). Pola tulis SATU field JSON identik koleksi lain. */
    private fun tulisChatMessageKeFirestore(userId: String, msg: ChatMessage) {
        repoScope.launch {
            try {
                val jsonEncoder = Json { encodeDefaults = true }
                firestore.collection("users").document(userId)
                    .collection("chatMessages").document(msg.id)
                    .set(mapOf("json" to jsonEncoder.encodeToString(msg)))
                    .addOnFailureListener { e -> e.printStackTrace() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // TAHAP XXIV (FASE 80) -- listener per-pengguna, pola & alasan (WAJIB dilepas
    // saat ganti akun) identik consultationsListenerReg (FASE 79).
    private var chatMessagesListenerReg: ListenerRegistration? = null

    /** Pola identik `attachConsultationsListener` (FASE 79), TAPI hasilnya
     *  dikelompokkan per `consultationId` jadi Map (bentuk `_chatHistories`),
     *  bukan List rata. */
    private fun attachChatMessagesListener(userId: String) {
        chatMessagesListenerReg?.remove()
        chatMessagesListenerReg = firestore.collection("users").document(userId)
            .collection("chatMessages")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.isEmpty) return@addSnapshotListener
                try {
                    val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
                    val remoteList = snapshot.documents.mapNotNull { doc ->
                        doc.getString("json")?.let { str ->
                            try { jsonParser.decodeFromString<ChatMessage>(str) } catch (e: Exception) { null }
                        }
                    }.sortedBy { it.timestamp }
                    if (remoteList.isNotEmpty()) {
                        _chatHistories.value = remoteList.groupBy { it.consultationId }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
    }

    private fun detachChatMessagesListener() {
        chatMessagesListenerReg?.remove()
        chatMessagesListenerReg = null
    }

    /**
     * TAHAP XXIV (FASE 80) — **celah "T2" nyata ditemukan & ditutup di sini**:
     * `ChatMessageEntity` sudah lama disimpan ke Room (lihat komentar "BUG FIXED
     * HERE" di atas `sendFollowupMessage`), tapi TIDAK ADA SATU PUN pemanggil
     * `chatMessageDao().getChatMessagesDirect(...)`/`getChatMessages(...)` di
     * seluruh berkas ini sebelum fase ini — riwayat chat lanjutan yang sudah
     * tersimpan di Room TIDAK PERNAH dibaca balik, hilang dari layar (walau
     * TIDAK hilang dari database) setiap app di-restart, sampai koleksi
     * Firestore-nya terisi. Ditutup dengan memuat ulang dari Room untuk SETIAP
     * konsultasi yang sudah dimuat -- `suspend`, dipanggil dari DALAM coroutine
     * `loadUserConsultationsFromDb` (bukan `repoScope.launch` sendiri) supaya
     * urutannya terjamin (butuh `_consultations.value` yang sudah terisi) --
     * ini cadangan luring (TAHAP 1) sebelum `attachChatMessagesListener`
     * (TAHAP 3) sempat menjawab, pola sama seperti FASE 79.
     */
    private suspend fun muatChatHistoriesDariDb(db: KelyraDatabase) {
        try {
            val map = mutableMapOf<String, List<ChatMessage>>()
            _consultations.value.forEach { consult ->
                val msgs = db.consultationDao().getChatMessagesDirect(consult.id)
                if (msgs.isNotEmpty()) {
                    map[consult.id] = msgs.map { it.toChatMessage() }.sortedBy { it.timestamp }
                }
            }
            if (map.isNotEmpty()) {
                _chatHistories.value = map
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Susulan 2026-09-04 -- BUG/keluhan NYATA dari pemilik proyek (device sungguhan):
    // "ada menu aneh yg meminta 8 kristal setelah hasil keluar... saya tidak tau
    // sama sekali untuk apa. jika fungsi tidak jelas hilangkan saja. 8 kristal
    // terlalu mahal." Diperlihatkan kartu yang sesungguhnya (GerbangTerkunciCard --
    // ternyata tidak pernah punya penjelasan tetap, cuma teks penggoda tulisan AI),
    // pemilik proyek diberi pilihan eksplisit dan memilih HAPUS TOTAL fiturnya
    // (bukan tambah penjelasan). Fungsi bukaGerbangTerkunci() (dulu di sini, FASE
    // 37/TAHAP XIV) dihapus bersama kartunya di ConsultScreen.kt dan pemanggilnya di
    // MainViewModel.kt -- kreditSaldoAtomik() (refund helper, dulu satu-satunya
    // pemanggilnya ya fungsi ini) ikut dihapus, lihat catatan di posisi lamanya.
    // SENGAJA TIDAK menyentuh instruksi/skema "gerbang_terkunci" di 7 prompt Tahap 3
    // -- AI akan tetap menghasilkan field ini per bacaan (kini genuinely tidak pernah
    // dibaca/ditampilkan/bisa dibeli siapa pun), menghapusnya dari situ butuh
    // menyunting prompt raksasa 7 host dengan risiko jauh lebih besar (berpotensi
    // merusak skema JSON semua host) daripada manfaatnya (sedikit token terbuang) --
    // pekerjaan terpisah kalau pemilik proyek nanti memang menginginkannya.

    private suspend fun generateMysticalReading(
        dukun: Dukun,
        birthDate: String,
        targetBirthDate: String,
        gender: String,
        question: String,
        language: String,
        birthTime: String = "",
        relationshipType: String = ""
    ): ReadingResult {
        return KelyraAIEngine.generateReadingAsync(
            dukun = dukun,
            birthDate = birthDate,
            targetBirthDate = targetBirthDate,
            gender = gender,
            question = question,
            language = language,
            birthTime = birthTime,
            relationshipType = relationshipType
        )
    }

    private suspend fun generateFollowupReply(
        dukun: Dukun?,
        consultation: Consultation? = null,
        chatHistory: List<ChatMessage> = emptyList(),
        userMessage: String,
        language: String
    ): String {
        return KelyraAIEngine.generateFollowupReplyAsync(
            dukun = dukun,
            consultation = consultation,
            chatHistory = chatHistory,
            userMessage = userMessage,
            language = language
        )
    }


    // --- Admin Knowledge Base & System Operations ---
    // TAHAP XXIII (FASE 76) -- kelima fungsi di bawah sekarang menulis ke
    // Firestore (knowledge/{unitId}) selain state lokal, pola identik FASE 75
    // (dukuns) -- permintaan eksplisit pemilik proyek ("knowledge juga
    // seharusnya ada di backend").
    fun addKnowledgeUnit(unit: KnowledgeUnit) {
        val existingIndex = _knowledgeUnits.value.indexOfFirst { it.unitId == unit.unitId }
        if (existingIndex >= 0) {
            _knowledgeUnits.value = _knowledgeUnits.value.mapIndexed { idx, k -> if (idx == existingIndex) unit else k }
        } else {
            _knowledgeUnits.value = listOf(unit) + _knowledgeUnits.value
        }
        saveToPreferences()
        tulisKnowledgeUnitKeFirestore(unit)
    }

    fun updateKnowledgeUnit(updated: KnowledgeUnit) {
        _knowledgeUnits.value = _knowledgeUnits.value.map { if (it.unitId == updated.unitId) updated else it }
        saveToPreferences()
        tulisKnowledgeUnitKeFirestore(updated)
    }

    fun deleteKnowledgeUnit(unitId: String) {
        _knowledgeUnits.value = _knowledgeUnits.value.filterNot { it.unitId == unitId }
        saveToPreferences()
        try {
            firestore.collection("knowledge").document(unitId).delete()
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toggleKnowledgeUnitActive(unitId: String) {
        _knowledgeUnits.value = _knowledgeUnits.value.map {
            if (it.unitId == unitId) it.copy(active = !it.active) else it
        }
        saveToPreferences()
        _knowledgeUnits.value.find { it.unitId == unitId }?.let { tulisKnowledgeUnitKeFirestore(it) }
    }

    fun resetKnowledgeUnitsToDefault() {
        val defaults = initialKnowledgeUnits()
        _knowledgeUnits.value = defaults
        saveToPreferences()
        defaults.forEach { tulisKnowledgeUnitKeFirestore(it) }
    }

    /** Satu kaidah pengetahuan = satu dokumen `knowledge/{unitId}`, pola SATU
     *  field JSON identik `tulisDukunKeFirestore` (FASE 75) -- `KnowledgeUnit`
     *  juga tidak punya field kredensial, tidak butuh redaksi. */
    private fun tulisKnowledgeUnitKeFirestore(unit: KnowledgeUnit) {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            firestore.collection("knowledge").document(unit.unitId)
                .set(mapOf("json" to jsonEncoder.encodeToString(unit)))
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // --- Admin Operations ---
    // TAHAP XXIII (FASE 75) -- keempat fungsi di bawah sekarang menulis ke
    // Firestore (dukuns/{dukunId}) selain state lokal, pola sama seperti FASE 74.
    fun addDukun(newDukun: Dukun) {
        val existingIndex = _dukuns.value.indexOfFirst { it.dukunId == newDukun.dukunId }
        if (existingIndex >= 0) {
            _dukuns.value = _dukuns.value.mapIndexed { idx, d -> if (idx == existingIndex) newDukun else d }
        } else {
            _dukuns.value = _dukuns.value + newDukun
        }
        saveToPreferences()
        tulisDukunKeFirestore(newDukun)
    }

    fun deleteDukun(dukunId: String) {
        _dukuns.value = _dukuns.value.filterNot { it.dukunId == dukunId }
        saveToPreferences()
        try {
            firestore.collection("dukuns").document(dukunId).delete()
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun updateDukun(updated: Dukun) {
        _dukuns.value = _dukuns.value.map { if (it.dukunId == updated.dukunId) updated else it }
        saveToPreferences()
        tulisDukunKeFirestore(updated)
    }

    fun resetDukunsToDefault() {
        val canonical = initialDukuns()
        _dukuns.value = canonical
        saveToPreferences()
        canonical.forEach { tulisDukunKeFirestore(it) }
    }

    /** Satu dukun = satu dokumen `dukuns/{dukunId}`, isinya SATU field JSON --
     *  pola sama seperti `tulisPaymentSettingsKeFirestore` (FASE 74), tapi
     *  TANPA redaksi -- `Dukun` tidak punya field kredensial sama sekali,
     *  semua isinya memang untuk ditampilkan/dikonfigurasi publik. */
    private fun tulisDukunKeFirestore(dukun: Dukun) {
        try {
            val jsonEncoder = Json { encodeDefaults = true }
            firestore.collection("dukuns").document(dukun.dukunId)
                .set(mapOf("json" to jsonEncoder.encodeToString(dukun)))
                .addOnFailureListener { e -> e.printStackTrace() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resetPaymentSettingsToDefault() {
        _paymentSettings.value = PaymentGatewaySettings()
        saveToPreferences()
    }

    /** TAHAP XXIII (FASE 77) -- sekarang juga menulis ke Firestore
     *  (`packages/{packageId}`), bukan cuma memori (dulu hilang begitu app
     *  di-restart, temuan audit "tidak persisten sama sekali"). */
    fun resetPackagesToDefault() {
        val defaults = initialPackages()
        _packages.value = defaults
        defaults.forEach { tulisPackageKeFirestore(it) }
    }

    fun resetTaglinesToDefault() {
        _appTaglineId.value = "Sahabat spiritual pribadimu untuk mengenal diri & harmoni hidup."
        _appTaglineEn.value = "Your private fortune teller & soul journey companion."
        saveToPreferences()
    }

    fun resetAllSettingsToDefault() {
        _dukuns.value = initialDukuns()
        _knowledgeUnits.value = initialKnowledgeUnits()
        _paymentSettings.value = PaymentGatewaySettings()
        _packages.value = initialPackages()
        _appTaglineId.value = "Sahabat spiritual pribadimu untuk mengenal diri & harmoni hidup."
        _appTaglineEn.value = "Your private fortune teller & soul journey companion."
        saveToPreferences()
    }

    fun addNotification(item: NotificationItem) {
        _notifications.value = listOf(item) + _notifications.value
    }

    fun updateTagline(taglineId: String, taglineEn: String) {
        _appTaglineId.value = taglineId
        _appTaglineEn.value = taglineEn
        saveToPreferences()
    }

    fun updateRemoteSyncUrl(url: String) {
        _remoteSyncUrl.value = url.trim()
        saveToPreferences()
    }

    // --- Persistence (SharedPreferences & JSON) ---
    private fun saveToPreferences() {
        val p = prefs ?: return
        try {
            val json = Json { prettyPrint = false; ignoreUnknownKeys = true; encodeDefaults = true }
            p.edit()
                .putString("kelyra_knowledge_units", json.encodeToString(_knowledgeUnits.value))
                .putString("kelyra_dukuns", json.encodeToString(_dukuns.value))
                .putString("kelyra_tagline_id", _appTaglineId.value)
                .putString("kelyra_tagline_en", _appTaglineEn.value)
                .putString("kelyra_remote_sync_url", _remoteSyncUrl.value)
                .putString("kelyra_last_sync", _lastSyncTimestamp.value)
                .putBoolean("kelyra_fortune_card_enabled", _isFortuneCardEnabled.value)
                .apply()

            // Sensitive API-key settings go into the encrypted store, not the plain one.
            securePrefs?.edit()
                ?.putString("kelyra_payment_settings", json.encodeToString(_paymentSettings.value))
                ?.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadFromPreferences(context: Context) {
        appContext = context.applicationContext
        prefs = context.getSharedPreferences("kelyra_admin_prefs", Context.MODE_PRIVATE)
        securePrefs = SecureSettingsStore.get(context.applicationContext)
        val p = prefs ?: return
        val sp = securePrefs

        // One-time migration: earlier versions stored the API-key settings blob in the
        // plain, unencrypted prefs file. Move any existing value into the encrypted
        // store and scrub the plaintext copy so it doesn't linger on disk.
        try {
            val legacyPlainSettings = p.getString("kelyra_payment_settings", null)
            if (!legacyPlainSettings.isNullOrBlank()) {
                sp?.edit()?.putString("kelyra_payment_settings", legacyPlainSettings)?.apply()
                p.edit().remove("kelyra_payment_settings").apply()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
        try {
            p.getString("kelyra_knowledge_units", null)?.let { str ->
                if (str.isNotBlank()) {
                    val list = json.decodeFromString<List<KnowledgeUnit>>(str)
                    if (list.isNotEmpty()) {
                        val defaults = DefaultKnowledgeStore.getDefaultKnowledgeUnits()
                        val merged = list + defaults.filter { d -> list.none { it.unitId == d.unitId } }
                        _knowledgeUnits.value = merged
                    }
                }
            }
            val canonical = initialDukuns()
            val savedDukunsStr = p.getString("kelyra_dukuns", null)
            if (!savedDukunsStr.isNullOrBlank()) {
                try {
                    val savedList = json.decodeFromString<List<Dukun>>(savedDukunsStr)
                    // Merge canonical definitions (new names, lore, images, culture, titles) with saved customizations
                    val mergedList = canonical.map { canon ->
                        val saved = savedList.find { it.dukunId == canon.dukunId }
                        if (saved != null) {
                            canon.copy(
                                costN = if (saved.costN > 0) saved.costN else canon.costN,
                                active = saved.active,
                                sortOrder = saved.sortOrder
                            )
                        } else canon
                    }
                    // Also include any custom added dukuns
                    val customDukuns = savedList.filter { s -> canonical.none { it.dukunId == s.dukunId } }
                    _dukuns.value = mergedList + customDukuns
                    p.edit().putString("kelyra_dukuns", json.encodeToString(_dukuns.value)).apply()
                } catch (e: Exception) {
                    _dukuns.value = canonical
                    p.edit().putString("kelyra_dukuns", json.encodeToString(canonical)).apply()
                }
            } else {
                _dukuns.value = canonical
                p.edit().putString("kelyra_dukuns", json.encodeToString(canonical)).apply()
            }
            sp?.getString("kelyra_payment_settings", null)?.let { str ->
                if (str.isNotBlank()) {
                    val settings = json.decodeFromString<PaymentGatewaySettings>(str)
                    _paymentSettings.value = settings
                }
            }
            p.getString("kelyra_tagline_id", null)?.let { if (it.isNotBlank()) _appTaglineId.value = it }
            p.getString("kelyra_tagline_en", null)?.let { if (it.isNotBlank()) _appTaglineEn.value = it }
            p.getString("kelyra_remote_sync_url", null)?.let { if (it.isNotBlank()) _remoteSyncUrl.value = it }
            p.getString("kelyra_last_sync", null)?.let { if (it.isNotBlank()) _lastSyncTimestamp.value = it }
            _isFortuneCardEnabled.value = p.getBoolean("kelyra_fortune_card_enabled", false)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // TAHAP XXIII (FASE 74-77) -- cache lokal di atas sudah dimuat (TAHAP 1
        // kontrak buka-app, FASE 70), sekarang pasang listener real-time
        // (TAHAP 3) yang akan menimpa _paymentSettings/_dukuns/_knowledgeUnits/
        // _packages/_missionCatalog begitu Firestore menjawab. Lihat doc
        // comment tiap fungsi masing-masing.
        attachRemoteConfigListener()
        attachSecretsListener()
        attachDukunsListener()
        attachKnowledgeListener()
        attachPackagesListener()
        attachMissionsListener()
        attachPromoCodesListener() // FASE 82

        // Initialize persistent Room database
        val db = KelyraDatabase.getDatabase(context)
        database = db

        // SECURITY: this used to run inside the async repoScope.launch{} below, racing
        // against the very first login attempt — a login that arrived before this coroutine
        // got scheduled would fall into the "unknown identifier" branch of login() and (on
        // the old code) could self-provision an unauthenticated admin session. Seeding now
        // runs synchronously (blocking, like the rest of this file's DB calls) before
        // initialize() returns, so the seed accounts always exist before any UI can log in.
        // Seed passwords are hashed too — the demo defaults below are intentionally simple
        // ("adminadmin" / "123456") since this is bundled sample data, but they now go
        // through the same PBKDF2 hashing as real accounts rather than sitting in the DB
        // as plaintext.
        runBlocking(Dispatchers.IO) {
            try {
                val existingCount = db.userDao().getUserCount()
                if (existingCount == 0) {
                    val seedUsers = listOf(
                        UserEntity(
                            id = "u_admin",
                            email = "syawalulail04@gmail.com",
                            name = "Sesepuh Padepokan",
                            role = "admin",
                            tickets = 999,
                            crystals = 999,
                            passwordHash = PasswordHasher.hash("adminadmin"),
                            language = "id"
                        ),
                        UserEntity(
                            id = "u_admin_legacy",
                            email = "syawalulail@gmail.com",
                            name = "Sesepuh Padepokan",
                            role = "admin",
                            tickets = 999,
                            crystals = 999,
                            passwordHash = PasswordHasher.hash("adminadmin"),
                            language = "id"
                        ),
                        UserEntity(
                            id = "u_peziarah",
                            email = "peziarah@kelyra.id",
                            name = "Peziarah Cahaya",
                            role = "user",
                            tickets = 12,
                            crystals = 40,
                            passwordHash = PasswordHasher.hash("123456"),
                            language = "id"
                        ),
                        UserEntity(
                            id = "u_raden",
                            email = "raden.satrio@gmail.com",
                            name = "Raden Satrio",
                            role = "user",
                            tickets = 8,
                            crystals = 20,
                            passwordHash = PasswordHasher.hash("123456"),
                            language = "id"
                        ),
                        UserEntity(
                            id = "u_kartika",
                            email = "kartika.dewi@gmail.com",
                            name = "Kartika Dewi",
                            role = "user",
                            tickets = 25,
                            crystals = 150,
                            passwordHash = PasswordHasher.hash("123456"),
                            language = "id"
                        )
                    )
                    db.userDao().insertUsers(seedUsers)

                    // Seed initial welcome transaction
                    val seedTx = WalletTransactionEntity(
                        id = "tx_welcome_seed",
                        userId = "u_peziarah",
                        type = "credit",
                        currency = "tiket",
                        amount = 12,
                        reason = "Tiket Sambutan Awal Padepokan",
                        createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                    )
                    db.walletTransactionDao().insertTransaction(seedTx)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        repoScope.launch {
            try {
                // TAHAP XXIV (FASE 79) -- BUG NYATA ditemukan & diperbaiki di sini
                // (lihat doc comment AuthRepository.pulihkanSesiTersimpan untuk detail
                // lengkap): sejak FASE 71, jalur pemulihan sesi ini TIDAK PERNAH
                // memeriksa Firebase Auth sama sekali, cuma Room -- akibatnya siapa
                // pun yang login lewat email/password/Google terlihat logout lagi
                // setiap app dibuka ulang. Coba pulihkan dari Firebase Auth DULU;
                // jalur Room di bawah cuma jalur MUNDUR untuk akun demo lama yang
                // belum bermigrasi (FASE 91), bukan lagi jalur utama.
                val activeFromFirebase = authRepository.pulihkanSesiTersimpan(_currentLanguage.value)
                if (activeFromFirebase != null) {
                    _currentUser.value = activeFromFirebase
                    prefs?.edit()?.putString("kelyra_active_user_id", activeFromFirebase.id)?.apply()
                    loadUserWalletTransactionsFromDb(activeFromFirebase.id)
                    loadUserConsultationsFromDb(activeFromFirebase.id)
                    loadUserPaymentOrdersFromDb(activeFromFirebase.id) // FASE 82
                    attachConsultationsListener(activeFromFirebase.id)
                    attachChatMessagesListener(activeFromFirebase.id)
                    refreshMissionsForUser(activeFromFirebase)
                } else {
                    // Restore active user if previously logged in (jalur lama, Room --
                    // akun demo lama yang belum pernah lewat Firebase Auth sama sekali)
                    val savedActiveUserId = p.getString("kelyra_active_user_id", null)
                    if (!savedActiveUserId.isNullOrBlank()) {
                        val activeUserEntity = db.userDao().getUserByIdDirect(savedActiveUserId)
                        if (activeUserEntity != null) {
                            val activeUser = activeUserEntity.toUser()
                            _currentUser.value = activeUser
                            loadUserWalletTransactionsFromDb(activeUserEntity.id)
                            loadUserConsultationsFromDb(activeUserEntity.id)
                            loadUserPaymentOrdersFromDb(activeUserEntity.id) // FASE 82
                            refreshMissionsForUser(activeUser)
                        }
                    }
                }

                // Collect users reactively from Room
                db.userDao().getAllUsers().collect { userList ->
                    _registeredUsers.value = userList
                    // Sync currentUser balance if active
                    val currentId = _currentUser.value?.id
                    if (currentId != null) {
                        val matching = userList.find { it.id == currentId }
                        if (matching != null && (matching.tickets != _currentUser.value?.tickets || matching.crystals != _currentUser.value?.crystals)) {
                            _currentUser.value = matching.toUser()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        repoScope.launch {
            try {
                db.promoCodeDao().getAllPromos().collect { promos ->
                    _promoCodes.value = promos.map { it.toPromoCode() }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        repoScope.launch {
            try {
                db.paymentOrderDao().getAllOrders().collect {
                    updateRevenueStats()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- JSON Export & Import (Compatible with Web Admin) ---
    fun exportSettingsToJson(): String {
        val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
        val map = buildJsonObject {
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
            put("version", _paymentSettings.value.appCurrentVersion)
            put("taglineId", _appTaglineId.value)
            put("taglineEn", _appTaglineEn.value)
            put("knowledge", json.encodeToJsonElement(_knowledgeUnits.value))
            put("dukuns", json.encodeToJsonElement(_dukuns.value))
            put("paymentSettings", json.encodeToJsonElement(_paymentSettings.value))
            put("maintenance", buildJsonObject {
                put("enabled", _paymentSettings.value.maintenanceModeEnabled)
                put("title", _paymentSettings.value.maintenanceTitle)
                put("message", _paymentSettings.value.maintenanceMessage)
                put("estimatedTime", _paymentSettings.value.maintenanceEstimatedTime)
            })
            put("update", buildJsonObject {
                put("autoCheckOnLaunch", _paymentSettings.value.autoCheckUpdateOnLaunch)
                put("latestServerVersion", _paymentSettings.value.latestServerVersion)
                put("minimumAppVersion", _paymentSettings.value.minimumAppVersion)
                put("forceUpdate", _paymentSettings.value.forceUpdateEnabled)
                put("changelog", _paymentSettings.value.updateChangelog)
                put("downloadUrl", _paymentSettings.value.updateDownloadUrl)
            })
        }
        return json.encodeToString(JsonObject.serializer(), map)
    }

    /**
     * [allowSensitiveSettings] gates section 4 below (paymentSettings + ai), which is the
     * only part of this payload that can touch API keys / the Gemini system prompt.
     *
     * BUG FIXED HERE: this function used to apply EVERYTHING unconditionally, and was
     * reachable from the fully unauthenticated automatic launch sync (checkForUpdatesAndSync
     * -> syncRemoteConfig, fired on every cold start by default) with no way to tell "this
     * came from a URL nobody verified" apart from "an admin explicitly typed this URL/JSON
     * into the Admin Dashboard, already having full access to those settings anyway".
     * Keep the default `true` for the explicit admin-triggered paths (manual "Sync Now" /
     * "Import Settings JSON" buttons in the Admin Dashboard) so those keep working exactly
     * as before; the automatic path now passes `false` explicitly (see
     * checkForUpdatesAndSync).
     */
    fun importSettingsFromJson(jsonStr: String, allowSensitiveSettings: Boolean = true): Result<String> {
        return try {
            val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
            val root = json.parseToJsonElement(jsonStr).jsonObject

            // 1. Taglines
            root["taglineId"]?.jsonPrimitive?.contentOrNull?.let { if (it.isNotBlank()) _appTaglineId.value = it }
            root["taglineEn"]?.jsonPrimitive?.contentOrNull?.let { if (it.isNotBlank()) _appTaglineEn.value = it }

            // 2. Knowledge Entries (Native format or Web Admin format)
            root["knowledge"]?.let { kEl ->
                if (kEl is JsonArray) {
                    val parsedKnowledge = mutableListOf<KnowledgeUnit>()
                    for (item in kEl) {
                        if (item is JsonObject) {
                            val id = item["unitId"]?.jsonPrimitive?.contentOrNull
                                ?: item["id"]?.jsonPrimitive?.contentOrNull
                                ?: "k_${System.currentTimeMillis()}_${(100..999).random()}"
                            val tag = item["tag"]?.jsonPrimitive?.contentOrNull
                                ?: item["category"]?.jsonPrimitive?.contentOrNull
                                ?: "Primbon Jawa"
                            val core = item["core"]?.jsonPrimitive?.contentOrNull
                                ?: item["snippet"]?.jsonPrimitive?.contentOrNull
                                ?: item["title"]?.jsonPrimitive?.contentOrNull
                                ?: ""
                            val meta = item["meta"]?.jsonPrimitive?.contentOrNull
                                ?: item["title"]?.jsonPrimitive?.contentOrNull
                                ?: ""
                            val priority = item["priority"]?.jsonPrimitive?.intOrNull ?: 50
                            val active = item["active"]?.jsonPrimitive?.booleanOrNull ?: true

                            if (core.isNotBlank()) {
                                parsedKnowledge.add(
                                    KnowledgeUnit(
                                        unitId = id,
                                        tag = tag,
                                        core = core,
                                        meta = meta,
                                        priority = priority,
                                        active = active
                                    )
                                )
                            }
                        }
                    }
                    if (parsedKnowledge.isNotEmpty()) {
                        _knowledgeUnits.value = parsedKnowledge
                    }
                }
            }

            // 3. Dukuns
            root["dukuns"]?.let { dEl ->
                if (dEl is JsonArray) {
                    try {
                        val list = json.decodeFromJsonElement<List<Dukun>>(dEl)
                        if (list.isNotEmpty()) _dukuns.value = list
                    } catch (_: Exception) {}
                }
            }

            // 4. Payment & AI Settings — gated behind allowSensitiveSettings, see doc
            // comment on this function. This is the section that can carry Midtrans/FCM/
            // Gemini/Google API keys and the Gemini system prompt, so it's never applied
            // from the unauthenticated automatic sync path.
            if (allowSensitiveSettings) {
                root["paymentSettings"]?.let { pEl ->
                    try {
                        val settings = json.decodeFromJsonElement<PaymentGatewaySettings>(pEl)
                        _paymentSettings.value = settings
                    } catch (_: Exception) {}
                }
                root["ai"]?.let { aiEl ->
                    if (aiEl is JsonObject) {
                        val model = aiEl["model"]?.jsonPrimitive?.contentOrNull ?: "gemini-2.5-flash"
                        val temp = aiEl["temperature"]?.jsonPrimitive?.doubleOrNull ?: 0.75
                        val maxTokens = aiEl["maxTokens"]?.jsonPrimitive?.intOrNull ?: 8192
                        val masterPrompt = aiEl["masterPrompt"]?.jsonPrimitive?.contentOrNull
                        _paymentSettings.value = _paymentSettings.value.copy(
                            geminiModel = model,
                            geminiTemperature = temp,
                            geminiMaxOutputTokens = maxTokens,
                            geminiSystemInstruction = masterPrompt ?: _paymentSettings.value.geminiSystemInstruction
                        )
                    }
                }
            }

            // 5. Maintenance Mode Override from Remote / Web Admin
            root["maintenance"]?.let { mEl ->
                if (mEl is JsonObject) {
                    val enabled = mEl["enabled"]?.jsonPrimitive?.booleanOrNull
                    val title = mEl["title"]?.jsonPrimitive?.contentOrNull
                    val message = mEl["message"]?.jsonPrimitive?.contentOrNull
                    val estTime = mEl["estimatedTime"]?.jsonPrimitive?.contentOrNull
                    _paymentSettings.value = _paymentSettings.value.copy(
                        maintenanceModeEnabled = enabled ?: _paymentSettings.value.maintenanceModeEnabled,
                        maintenanceTitle = title ?: _paymentSettings.value.maintenanceTitle,
                        maintenanceMessage = message ?: _paymentSettings.value.maintenanceMessage,
                        maintenanceEstimatedTime = estTime ?: _paymentSettings.value.maintenanceEstimatedTime
                    )
                }
            }

            // 6. Update Config from Remote / Web Admin
            root["update"]?.let { uEl ->
                if (uEl is JsonObject) {
                    val latestVer = uEl["latestServerVersion"]?.jsonPrimitive?.contentOrNull
                    val minVer = uEl["minimumAppVersion"]?.jsonPrimitive?.contentOrNull
                    val force = uEl["forceUpdate"]?.jsonPrimitive?.booleanOrNull
                    val changelog = uEl["changelog"]?.jsonPrimitive?.contentOrNull
                    val downloadUrl = uEl["downloadUrl"]?.jsonPrimitive?.contentOrNull
                    _paymentSettings.value = _paymentSettings.value.copy(
                        latestServerVersion = latestVer ?: _paymentSettings.value.latestServerVersion,
                        minimumAppVersion = minVer ?: _paymentSettings.value.minimumAppVersion,
                        forceUpdateEnabled = force ?: _paymentSettings.value.forceUpdateEnabled,
                        updateChangelog = changelog ?: _paymentSettings.value.updateChangelog,
                        updateDownloadUrl = downloadUrl ?: _paymentSettings.value.updateDownloadUrl
                    )
                }
            }

            _lastSyncTimestamp.value = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            saveToPreferences()
            Result.success("Seluruh data pengetahuan, dukun, dan konfigurasi sistem berhasil disinkronkan (${_knowledgeUnits.value.size} kaidah aktif)")
        } catch (e: Exception) {
            Result.failure(Exception("Format data JSON tidak valid: ${e.message}"))
        }
    }

    /**
     * Susulan 2026-09-03 — audit "pastikan sistem update app... bisa berjalan,
     * jangan mengarang" menemukan bug NYATA: baris ini SEBELUMNYA membandingkan
     * `settings.appCurrentVersion` -- string bebas yang admin ketik sendiri di
     * dashboard, TIDAK ADA hubungannya dengan versi APK yang SUNGGUHAN
     * terpasang di perangkat pengguna -- terhadap `settings.latestServerVersion`.
     * Admin bisa lupa memperbarui field itu setiap rilis, dan bahkan kalau
     * rajin diperbarui, field itu SAMA untuk SEMUA pengguna terlepas dari versi
     * APK yang benar-benar mereka pasang (yang bisa berbeda-beda: ada yang baru
     * update, ada yang belum). Diganti memakai [BuildConfig.VERSION_NAME] --
     * versi SUNGGUHAN dari APK yang sedang berjalan saat ini, dibaca dari
     * `versionName` di `app/build.gradle.kts`, mustahil salah ketik karena
     * bukan input manual.
     */
    suspend fun checkForUpdatesAndSync(isInitialLaunch: Boolean = false): Result<String> = withContext(Dispatchers.IO) {
        val settings = _paymentSettings.value
        if (isInitialLaunch && !settings.autoCheckUpdateOnLaunch) {
            return@withContext Result.success("Pemeriksaan update otomatis dinonaktifkan")
        }

        val targetUrl = _remoteSyncUrl.value.trim()
        if (targetUrl.isNotBlank() && targetUrl.startsWith("https://")) {
            // allowSensitiveSettings = false: this runs automatically and unauthenticated
            // on every cold start, so it must never be able to overwrite API keys / the
            // Gemini system prompt — see importSettingsFromJson's doc comment.
            val syncResult = syncRemoteConfig(targetUrl, allowSensitiveSettings = false)
            if (syncResult.isSuccess) {
                return@withContext Result.success("Data padepokan & naskah spiritual telah disinkronkan ke versi terbaru.")
            }
        }

        // Local deterministic update check -- lihat doc comment fungsi ini
        // ihwal kenapa VERSION_NAME sungguhan dipakai, bukan field admin.
        val currentVer = BuildConfig.VERSION_NAME
        val latestVer = settings.latestServerVersion
        if (latestVer.isNotBlank() && bandingkanVersi(currentVer, latestVer) < 0) {
            return@withContext Result.success("Pembaruan versi $latestVer tersedia.")
        }

        return@withContext Result.success("Aplikasi dan data padepokan telah berada pada versi termutakhir (v$currentVer).")
    }

    /**
     * [allowSensitiveSettings] defaults to true here (this function is also reachable
     * from the admin-triggered "Sync Now" button, which should keep working exactly as
     * before) — see checkForUpdatesAndSync for the one call site that explicitly passes
     * false because it runs unauthenticated on every app launch.
     *
     * BUG FIXED HERE: this used to accept `http://` (plain, unencrypted) sync URLs, so a
     * network-position attacker (public WiFi, compromised router, DNS spoof) could tamper
     * with the response in transit even for a "legitimate" URL. HTTPS is now required.
     */
    suspend fun syncRemoteConfig(customUrl: String? = null, allowSensitiveSettings: Boolean = true): Result<String> = withContext(Dispatchers.IO) {
        val targetUrl = (customUrl ?: _remoteSyncUrl.value).trim()
        if (targetUrl.isBlank() || !targetUrl.startsWith("https://")) {
            return@withContext Result.failure(Exception("URL endpoint sinkronisasi harus menggunakan https:// (koneksi terenkripsi)."))
        }

        try {
            val url = URL(targetUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "KelyraApp/2.5")
            }

            if (conn.responseCode in 200..299) {
                val reader = BufferedReader(InputStreamReader(conn.inputStream))
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line)
                }
                reader.close()
                conn.disconnect()

                val jsonBody = sb.toString()
                return@withContext importSettingsFromJson(jsonBody, allowSensitiveSettings = allowSensitiveSettings)
            } else {
                conn.disconnect()
                return@withContext Result.failure(Exception("Server merespons kode ${conn.responseCode}: ${conn.responseMessage}"))
            }
        } catch (e: Exception) {
            return@withContext Result.failure(Exception("Tidak dapat menghubungi server: ${e.message ?: "Koneksi terputus"}"))
        }
    }

    companion object {
        @Volatile
        private var instance: KelyraRepository? = null

        /** Email of the bootstrap admin account seeded on first run. "admin" is accepted
         *  as a login alias for this email, but the real password is still required. */
        const val ADMIN_BOOTSTRAP_EMAIL = "syawalulail04@gmail.com"

        /**
         * Susulan 2026-09-03 — fungsi murni (tidak menyentuh Firestore/Context),
         * dipisah dari [checkForUpdatesAndSync] supaya bisa diuji unit nyata
         * (lihat `AppUpdateVersionCompareTest.kt`). Membandingkan dua string versi
         * bergaya semver longgar ("1.10.2" > "1.9.0" -- perbandingan NUMERIK per
         * segmen, BUKAN perbandingan string leksikografis yang akan salah
         * menilai "1.10.0" < "1.9.0"). Segmen bukan angka diperlakukan sebagai 0.
         * Jumlah segmen boleh beda ("1.2" vs "1.2.0" dianggap SAMA).
         *
         * @return negatif kalau [a] < [b], 0 kalau sama, positif kalau [a] > [b].
         */
        internal fun bandingkanVersi(a: String, b: String): Int {
            val segA = a.trim().split(".").map { it.toIntOrNull() ?: 0 }
            val segB = b.trim().split(".").map { it.toIntOrNull() ?: 0 }
            val panjang = maxOf(segA.size, segB.size)
            for (i in 0 until panjang) {
                val na = segA.getOrElse(i) { 0 }
                val nb = segB.getOrElse(i) { 0 }
                if (na != nb) return na.compareTo(nb)
            }
            return 0
        }

        /**
         * Susulan 2026-09-03 — TEMUAN AUDIT ("pastikan sistem update app...
         * bisa berjalan, jangan mengarang"): `forceUpdateEnabled` &
         * `minimumAppVersion` bisa diisi admin (Android maupun dashboard web)
         * tapi SEBELUM ini TIDAK PERNAH dibaca untuk memblokir apa pun -- app
         * cuma menampilkan toast info yang bahkan tidak muncul saat app baru
         * dibuka (`isInitialLaunch`), dan `updateDownloadUrl`/`updateChangelog`
         * tidak pernah ditampilkan sama sekali. Fungsi murni ini SEKARANG
         * genuinely dipanggil dari `MainActivity.kt` untuk memutuskan apakah
         * `UpdateRequiredScreen` wajib tampil.
         */
        internal fun wajibUpdatePaksa(settings: PaymentGatewaySettings): Boolean {
            if (!settings.forceUpdateEnabled) return false
            if (settings.minimumAppVersion.isBlank()) return false
            return bandingkanVersi(BuildConfig.VERSION_NAME, settings.minimumAppVersion) < 0
        }

        fun initialize(context: Context): KelyraRepository {
            return instance ?: synchronized(this) {
                instance ?: KelyraRepository().also { repo ->
                    repo.loadFromPreferences(context)
                    instance = repo
                }
            }
        }

        fun getInstance(): KelyraRepository {
            return instance ?: synchronized(this) {
                instance ?: KelyraRepository().also { repo ->
                    try {
                        if (KelyraApp.instance != null) {
                            repo.loadFromPreferences(KelyraApp.instance)
                        }
                    } catch (_: Exception) {}
                    instance = repo
                }
            }
        }

        private fun initialKnowledgeUnits(): List<KnowledgeUnit> =
            DefaultKnowledgeStore.getDefaultKnowledgeUnits()

        private fun initialDukuns(): List<Dukun> = listOf(
            Dukun(
                dukunId = "cermin",
                host = "Mbah Aruna",
                title = "Pembaca Cermin Sukma",
                test = "Analisis Karakter & Titik Lemah Diri",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/cermin_avatar",
                ring = "#8B5CF6",
                costKind = "tiket",
                costN = 1,
                needsTarget = false,
                culture = "Kasepuhan Jawa",
                energy = "Dingin, berwibawa, penuh sastra lama, tajam menusuk batin tapi berempati tinggi",
                trait = "Bijak, sedikit nyinyir, tapi sangat peduli. Selalu tahu lebih dulu.",
                motto = "Cermin ini retak bukan karena rusak, tapi karena begitulah caramu belajar melihat pantulan aslimu.",
                artifactName = "Kaca Benggala Keramat (Retak Berlapis Emas)",
                artifactDesc = "Menyingkap 3 titik lemah diri, 2 bakat utama, dan 3 panduan aksi nyata harian.",
                greet = "Duduklah di samping tungku. Jangan buru-buru merapikan rambut atau memasang topeng; cermin ini membaca apa yang kamu sembunyikan bahkan dari dirimu sendiri. Tarik napasmu, Mbah sudah siapkan teh melati hangat.",
                ask = "Bisikkan tanggal lahirmu. Kalau kebetulan kamu tahu jamnya, bisikkan juga — jam lahir memberi Mbah sudut pandang yang lebih tajam ke dalam bilik hatimu...",
                desc = "Kenali 3 titik lemah yang menghambatmu, 2 bakat utama pembawa sukses, dan 3 aksi harian untuk berkembang lewat analisis tanggal lahir.",
                cardSummary = "Analisis tanggal lahir: bedah 3 titik lemah diri, 2 bakat utama, dan 3 aksi nyata harian.",
                gets = listOf(
                    "3 titik lemah diri yang paling sering menghambat langkahmu",
                    "2 bakat dan kekuatan alami pembawa keberuntungan",
                    "3 panduan aksi nyata harian untuk perbaikan diri",
                    "Pesan kesimpulan personal berdasarkan tanggal lahirmu"
                ),
                notGets = listOf(
                    "Istilah psikologi yang rumit dan membingungkan",
                    "Tebakan umum klise yang cocok untuk semua orang",
                    "Janji instan tanpa usaha dan tindakan nyata"
                ),
                premiumTeaser = "Jika kamu ingin mendalami jam lahirmu sampai ke pilar keempat, atau menanyakan satu hal spesifik yang sedang mengganjal hatimu — bilik konsultasi Mbah selalu terbuka.",
                active = true,
                sortOrder = 0
            ),
            Dukun(
                dukunId = "comblang",
                host = "Halmeoni Bomi",
                title = "Perajut Empat Panel",
                test = "Tes Kecocokan Pasangan & Tips Asmara",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/comblang_avatar",
                ring = "#FF6B97",
                costKind = "tiket",
                costN = 2,
                needsTarget = true,
                culture = "Koreana Kuno (Saju Honin)",
                energy = "Hangat, blak-blakan seperti nenek sendiri, tidak menoleransi delusi asmara tapi sangat melindungi",
                trait = "Cepat menangkap getaran dua hati, jujur tanpa basa-basi, perawat ikatan sejati.",
                motto = "Benang merah kusut bukan akhir dunia; yang bahaya itu kalau kamu tarik kencang-kencang sampai putus.",
                artifactName = "Empat Panel Kain Sutra Merah",
                artifactDesc = "Membedah kecocokan karakter, 3 kunci meluluhkan hati, 3 pantangan konflik, dan tips hubungan awet.",
                greet = "Bawa dua tanggal lahir itu ke hadapanku. Jangan disaring, jangan dibagus-baguskan. Halmeoni mau lihat benang merah kalian apa adanya — kusut di mana, rapuh di mana, dan yang paling penting: masih bisa dirajut atau tidak.",
                ask = "Tuliskan tanggal lahirmu dulu, baru tanggal si dia. Dua jiwa butuh dua nama dan dua tanggal untuk saling bersua di atas kain sutra merah...",
                desc = "Cek kecocokan dua tanggal lahir: dapatkan 3 cara meluluhkan hati pasangan, 3 pantangan pemicu konflik, dan tips menjaga hubungan tetap harmonis.",
                cardSummary = "Cek kecocokan asmara: 3 cara luluhkan hati pasangan, 3 pantangan konflik, dan tips hubungan awet.",
                gets = listOf(
                    "Skor dan peta kecocokan karakter kamu dan pasangan",
                    "3 cara ampuh meluluhkan hati dan mendekatkan emosi si dia",
                    "3 pantangan fatal yang paling sering memicu pertengkaran",
                    "4 tips mingguan agar hubungan tetap mesra dan awet"
                ),
                notGets = listOf(
                    "Vonis mutlak 'pasti putus' atau 'tidak jodoh' yang mematahkan semangat",
                    "Persentase angka acak tanpa penjelasan yang jelas",
                    "Saran yang merugikan atau memaksakan kehendak"
                ),
                premiumTeaser = "Ada satu pertanyaan spesifik tentang sikapnya akhir-akhir ini? Halmeoni bisa buka panel kelima — panel rahasia yang membaca dinamika bulan berjalan.",
                active = true,
                sortOrder = 1
            ),
            Dukun(
                dukunId = "sinyal",
                host = "Obaa Hoshi",
                title = "Tabib Omikuji & Radar Sinyal",
                test = "Dekode Sinyal & Sikap Gebetan",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/sinyal_avatar",
                ring = "#64E3B8",
                costKind = "tiket",
                costN = 2,
                needsTarget = true,
                culture = "Jepang Klasik (Onmyōdō)",
                energy = "Tenang, teratur, tajam mengamati detail kecil, seperti upacara minum teh di tengah malam",
                trait = "Pakar membaca gestur mikro, keheningan, dan jarak batin tanpa overthinking.",
                motto = "Sinyal yang paling keras sering kali datang dari keheningan yang paling panjang.",
                artifactName = "Kotak Omikuji Kayu Hinoki & Cermin Perunggu",
                artifactDesc = "Membongkar 3 arti sikap si dia, klarifikasi sinyal palsu, dan langkah aman 7 hari ke depan.",
                greet = "Duduklah dengan tegak. Jangan terburu-buru menceritakan semuanya; biarkan kotak omikuji ini merasakan getaran yang kamu bawa terlebih dahulu. Terkadang apa yang tidak diucapkan justru yang paling jujur.",
                ask = "Ketik tanggal lahirmu, lalu tanggal lahirnya jika ada. Kalau hanya tahu perkiraan usianya, sebutkan di catatan — omikuji tetap bisa membaca arah anginnya...",
                desc = "Pahami arti sikap dan chat si dia: bongkar 3 maksud perilakunya, stop overthinking dengan membedakan sinyal asli vs palsu, plus langkah aman 7 hari ke depan.",
                cardSummary = "Baca sinyal & chat gebetan: 3 arti sikapnya, bedakan tulus vs basa-basi, dan langkah aman 7 hari.",
                gets = listOf(
                    "3 arti sebenarnya di balik sikap, tatapan, dan gaya chat si dia",
                    "Klarifikasi apa yang BUKAN maksudnya (agar berhenti overthinking)",
                    "Waktu dan momen terbaik untuk menghubunginya dalam 7 hari ke depan",
                    "1 langkah aman merespons tanpa terlihat agresif atau menurunkan harga diri"
                ),
                notGets = listOf(
                    "Kepastian mutlak dia cinta mati atau benci padamu",
                    "Trik manipulasi psikologi murahan yang merendahkan diri",
                    "Saran spam chat atau bermain tarik-ulur berlebihan"
                ),
                premiumTeaser = "Jika kamu punya screenshot percakapan terakhir atau ingin membedah satu situasi spesifik yang bikin bingung — Obaa Hoshi bisa menarik satu batang omikuji khusus.",
                active = true,
                sortOrder = 2
            ),
            Dukun(
                dukunId = "tabib",
                host = "Sabia Zahra",
                title = "Penenun Luka & Rekonsiliasi",
                test = "Solusi Konflik & Draf Pesan Baikan",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/tabib_avatar",
                ring = "#2DD4BF",
                costKind = "tiket",
                costN = 2,
                needsTarget = true,
                culture = "Timur Tengah / Levantine (Sufi & Hikmah Kuno)",
                energy = "Sejuk, penuh belas kasih, kata-katanya mengalir seperti air zamzam di gurun batin",
                trait = "Penenun damai, mengurai benang kusut tanpa menyalahkan, perawat luka hati.",
                motto = "Setiap luka adalah pintu masuk cahaya, asalkan tidak kamu tutupi dengan debu amarah.",
                artifactName = "Alat Tenun Mimpi Berukir Kayu Zaitun",
                artifactDesc = "Menemukan akar masalah, memetakan batasan sehat, dan menyiapkan draf pesan baikan siap kirim.",
                greet = "Masuklah, saudaraku. Jangan bawa rasa bersalah atau amarahmu ke ruangan ini — letakkan keduanya di ambang pintu. Di sini, kita tidak mencari siapa yang salah, kita mencari di mana benangnya mulai kusut.",
                ask = "Tuliskan tanggal lahirmu dan tanggal lahir orang yang sedang berselisih denganmu. Jika kamu tidak tahu tanggalnya, tuliskan peran dan hubungan kalian di kolom catatan...",
                desc = "Selesaikan pertengkaran hubungan: temukan akar masalah sebenarnya, tetapkan batasan sehat, dan dapatkan draf kalimat siap kirim untuk baikan tanpa drama.",
                cardSummary = "Solusi konflik hubungan: bongkar akar masalah, pasang batas sehat, dan draf pesan baikan siap kirim.",
                gets = listOf(
                    "Akar masalah sebenarnya yang memicu pertengkaran (bukan sekadar pemicu di permukaan)",
                    "3 kebiasaan kedua belah pihak yang memperparah suasana secara adil",
                    "Batasan sehat yang perlu disepakati agar masalah tidak terulang",
                    "1 draf kalimat penawar siap kirim untuk mencairkan suasana dan mengajak baikan"
                ),
                notGets = listOf(
                    "Penghakiman sepihak tentang siapa yang paling benar atau salah",
                    "Saran saling mendiamkan (silent treatment) atau membalas dendam",
                    "Paksaan untuk memaafkan jika hatimu belum siap"
                ),
                premiumTeaser = "Jika perselisihan ini sudah menahun atau melibatkan keluarga besar — Sabia Zahra menyediakan sesi tenun mendalam dengan panduan dialog bertahap.",
                active = true,
                sortOrder = 3
            ),
            Dukun(
                dukunId = "pimpinan",
                host = "Papo Amanzi",
                title = "Penerjemah Bahasa Kekuasaan",
                test = "Strategi Hadapi Atasan & Karier",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/pimpinan_avatar",
                ring = "#F5B759",
                costKind = "tiket",
                costN = 2,
                needsTarget = true,
                culture = "Afrika Selatan / Zulu (Inyanga & Hikmah Leluhur Bintang)",
                energy = "Bumi, dalam, berwibawa seperti pohon baobab tua, bicaranya hemat tapi sekali bicara merombak cara pandang",
                trait = "Ahli membaca peta kekuasaan, pimpinan, dan hierarki sosial tanpa menjadi penjilat.",
                motto = "Pohon yang bertahan di badai bukan yang paling keras batangnya, tapi yang akarnya tahu kapan harus memeluk batu.",
                artifactName = "Kompas Bintang Berukir Kayu Tamboti",
                artifactDesc = "Memetakan karakter bos, 3 cara ajukan usulan aman, 3 jebakan karier, serta draf 1 halaman.",
                greet = "Lihat ke atas sebelum kamu bicara. Bintang-bintang tidak pernah terburu-buru, tapi mereka selalu sampai ke titik tertinggi. Begitu juga caramu menghadapi mereka yang duduk di kursi yang lebih tinggi darimu. Duduklah.",
                ask = "Ketik tanggal lahirmu dulu. Jika kamu tahu tanggal lahir pimpinanmu, itu bagus. Jika tidak, sebutkan gaya kepemimpinannya di catatan — Papo bisa membaca rasi bintangnya dari perilakunya...",
                desc = "Taklukkan dinamika kerja dengan bos: kenali karakter pimpinan, pelajari 3 cara aman ajukan ide tanpa ditolak, hindari 3 jebakan karier, plus draf komunikasi 1 halaman.",
                cardSummary = "Strategi hadapi atasan: kenali tipe bos, 3 cara ajukan ide, hindari jebakan karier & draf 1 halaman.",
                gets = listOf(
                    "Analisis karakter kerja dan hal yang paling diprioritaskan oleh atasanmu",
                    "Posisimu saat ini di mata bos (aset penting, ancaman terselubung, atau belum terlihat)",
                    "3 cara aman menyampaikan usulan dan ide baru tanpa menyinggung egonya",
                    "3 kesalahan fatal di tempat kerja yang bisa menghambat kenaikan jabatan",
                    "1 format draf laporan/percakapan ringkas 1 halaman yang siap kamu gunakan"
                ),
                notGets = listOf(
                    "Trik menjilat murahan yang mengorbankan harga diri dan integritasmu",
                    "Janji promosi instan tanpa bukti kinerja yang nyata",
                    "Saran konfrontasi gegabah yang membahayakan posisimu di kantor"
                ),
                premiumTeaser = "Menghadapi evaluasi tahunan, negosiasi promosi, atau situasi politik kantor yang rumit? Papo Amanzi bisa menyusun strategi navigasi 30 hari ke depan.",
                active = true,
                sortOrder = 4
            ),
            Dukun(
                dukunId = "saudagar",
                host = "Nanna Sirius",
                title = "Penunjuk Arah Rezeki & Karier",
                test = "Peta Arah Rezeki & Karier Cocok",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/saudagar_avatar",
                ring = "#B78BF0",
                costKind = "tiket",
                costN = 3,
                needsTarget = false,
                culture = "Mesopotamia / Sumeria Kuno (Bintang Zodiak Kuno)",
                energy = "Kosmik, matematis tapi mistis, dingin di permukaan tapi sangat presisi dalam membaca angka dan arah",
                trait = "Ahli peta langit dan jalur keberlimpahan, penunjuk profesi selaras dan musim kerja.",
                motto = "Bintang tidak menentukan berapa banyak emas yang kamu punya, tapi bintang tahu di tanah mana emasmu terkubur.",
                artifactName = "Astro Compass Tembaga Berlapis Lapis Lazuli",
                artifactDesc = "Menyingkap 4 potensi bawaan, sektor karier/usaha paling menghasilkan, dan cara tutup kebocoran dana.",
                greet = "Bintang-bintang di langit Mesopotamia sudah mencatat peta ini ribuan tahun sebelum kamu lahir. Jangan tanya apakah kamu akan kaya — tanyakan di mana tanah yang siap menerima benihmu. Buka matamu, lihat jarum kompas ini.",
                ask = "Ketik tanggal lahirmu. Kalau kamu tahu jam lahirmu, masukkan juga — menit kelahiran adalah derajat kompas yang menentukan ketepatan sudutnya...",
                desc = "Temukan arah karier & rezeki terbaikmu: ketahui 4 potensi bawaan (Gairah, Panggilan, Pintu Cuan, Keahlian), rekomendasi bidang kerja/bisnis yang cocok, dan cara tutup kebocoran uang.",
                cardSummary = "Peta karier & rezeki: 4 potensi uang alami, bidang usaha paling cocok, dan evaluasi kebocoran dana.",
                gets = listOf(
                    "4 Potensi Rezeki Bawaan: Gairah, Panggilan Hidup, Pintu Cuan, dan Keahlian Alami",
                    "3 bidang pekerjaan atau peluang usaha yang paling menghasilkan untuk karaktermu",
                    "Fase kariermu saat ini: apakah waktu yang tepat untuk belajar, merintis, atau memanen",
                    "1 sumber kebocoran finansial terbesar yang sering tidak kamu sadari",
                    "3 langkah konkret dalam 30 hari ke depan untuk melipatgandakan penghasilan"
                ),
                notGets = listOf(
                    "Tebakan nomor lotre/judi atau angka keberuntungan instan",
                    "Janji kaya mendadak tanpa kerja keras dan strategi terukur",
                    "Rekomendasi investasi spekulatif berisiko tinggi"
                ),
                premiumTeaser = "Sedang di persimpangan karier besar — pindah kerja, mulai usaha baru, atau beralih profesi? Nanna Sirius bisa membedah perbandingan dua pilihan secara mendalam.",
                active = true,
                sortOrder = 5
            ),
            Dukun(
                dukunId = "empu",
                host = "Master Lian",
                title = "Penimbang Kemitraan & Aliansi",
                test = "Uji Kemitraan Bisnis & Pembagian Peran",
                img = "android.resource://com.aistudio.kelyra.mryqza/drawable/empu_avatar",
                ring = "#FF9A76",
                costKind = "tiket",
                costN = 3,
                needsTarget = true,
                culture = "Tiongkok Klasik (Feng Shui & Ba Zi Niaga)",
                energy = "Tajam, pragmatis, sangat berhati-hati dalam urusan kepercayaan dan uang, seperti ahli strategi perang yang menjaga benteng kerajaan",
                trait = "Ahli tata kelola wewenang, penimbang risiko modal, pelindung kedaulatan persekutuan.",
                motto = "Kepercayaan tanpa batas wewenang yang jelas adalah undangan terbuka untuk pengkhianatan.",
                artifactName = "Sempoa Giok & Batu Uji Emas Kuno",
                artifactDesc = "Uji kemitraan 3 mode (Partner, Pegawai, Klien): matriks wewenang, mitigasi risiko, & klausul aman.",
                greet = "Sebelum kamu mencampur modal, sebelum kamu menandatangani selembar kertas, sebelum kamu menyebut seseorang sebagai 'partner' — letakkan dua tanggal lahir itu di atas sempoa giok ini. Bisnis yang baik dimulai dari kejelasan, bukan dari rasa tidak enakan.",
                ask = "Pilih jenis relasimu dulu (Partner Bisnis, Pegawai, atau Client), lalu masukkan tanggal lahirmu dan tanggal lahir rekannya...",
                desc = "Amankan kerja sama bisnis: uji kecocokan dengan partner/pegawai/klien, bagi peran & wewenang secara jelas, petakan risiko modal, dan dapatkan 3 poin perjanjian pengaman.",
                cardSummary = "Uji kerja sama bisnis (Partner, Pegawai, Klien): pembagian tugas, cegah sengketa modal & klausul aman.",
                gets = listOf(
                    "Matriks Pembagian Peran: siapa pengambil keputusan utama dan siapa pengelola operasional",
                    "Titik Rawan Uang & Wewenang: potensi perselisihan modal dan solusi pencegahannya",
                    "3 Klausul Perjanjian Penting yang wajib disepakati sebelum mulai kerja sama",
                    "Panduan Praktis sesuai mode pilihan (Matriks Wewenang Partner, Kartu Tim Pegawai, atau Tawar Klien)"
                ),
                notGets = listOf(
                    "Penilaian sepihak yang memojokkan salah satu pihak",
                    "Nasihat hukum formil (ini panduan karakter & strategi, bukan pengganti notaris)",
                    "Jaminan bisnis bebas rugi tanpa disiplin tata kelola"
                ),
                premiumTeaser = "Butuh draf klausul kesepakatan yang lebih detail atau sedang menghadapi sengketa pembagian hasil? Master Lian bisa menyusun panduan mediasi dan restrukturisasi peran.",
                active = true,
                sortOrder = 6
            )
        )

        private fun initialPackages(): List<PackageDef> = listOf(
            PackageDef("promo3", 3, 9900.0, "Rp9.900", "First-time deal!", "Promo", "IDR", true, sortOrder = 0),
            PackageDef("starter5", 5, 14900.0, "Rp14.900", "Starter pack", "", "IDR", true, sortOrder = 1),
            PackageDef("value15", 15, 49000.0, "Rp49.000", "Best value", "", "IDR", true, sortOrder = 2),
            PackageDef("popular40", 40, 99000.0, "Rp99.000", "Most popular!", "Best Seller", "IDR", true, sortOrder = 3)
        )

        private fun initialMissions(): List<Mission> = listOf(
            Mission("share", "Share Reading Result", "Bagikan Hasil Konsultasi", "Share your reading result to social media (1x/month).", "Bagikan hasil konsultasi atau primbonmu ke media sosial (WhatsApp, IG, TikTok, X, dll). Berlaku 1x tiap bulan.", "tiket", 1, "Share", "Bagikan", "#2DD4BF", false, sortOrder = 0),
            Mission("weekly", "Weekly Ticket", "Ambil Tiket Mingguan", "One ticket per week — claim before expiry.", "Satu tiket tiap minggu — hangus kalau tidak diambil.", "tiket", 1, "Claim", "Ambil", "#F5B759", false, sortOrder = 1),
            Mission("ritual", "Complete First Ritual", "Selesaikan Ritual Pertamamu", "Visit any of our seven experts.", "Temui salah satu dari tujuh paranormal kami.", "tiket", 1, "Go", "Ke Lorong", "#8B5CF6", false, sortOrder = 2)
        )

        private fun initialNotifications(): List<NotificationItem> = listOf(
            NotificationItem(
                id = "n1",
                titleId = "Wangsit Bintang Purnama",
                titleEn = "Full Moon Omens",
                bodyId = "Malam ini energi Padepokan sedang jernih. Cocok untuk membuka Cermin Pola Diri.",
                bodyEn = "The celestial currents are crystal clear tonight. Auspicious for reading the Mirror of Self.",
                icon = "sparkle",
                scheduledAt = "2026-08-19 12:00",
                read = false
            ),
            NotificationItem(
                id = "n2",
                titleId = "Tiket Mingguan Tersedia",
                titleEn = "Weekly Ticket Ready",
                bodyId = "Segel mingguanmu sudah terbuka di Dompet Wangsit. Klaim sebelum pudar.",
                bodyEn = "Your weekly seal is ready in the Vision Wallet. Claim it before it fades.",
                icon = "ticket",
                scheduledAt = "2026-08-18 09:00",
                read = false
            )
        )
    }
}
