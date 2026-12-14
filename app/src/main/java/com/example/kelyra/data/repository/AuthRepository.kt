package com.example.kelyra.data.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.kelyra.data.model.User
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * TAHAP XXII (FASE 71, `docs/RENCANA_BACKEND_UTAMA.md`) — login/register nyata
 * lewat Firebase Auth + dokumen profil `users/{uid}` di Firestore, menggantikan
 * jalur `UserEntity` Room lama.
 *
 * `google-services.json` sudah terpasang & terverifikasi (proyek `kelyra-6b434`,
 * FASE 69) dan Authentication → Email/Password sudah diaktifkan pemilik di
 * Firebase Console (dikonfirmasi 2026-09-01) -- fase ini AMAN benar-benar
 * memanggil Firebase, bukan cuma kerangka kosong lagi seperti FASE 69.
 *
 * Fungsi di sini SENGAJA tetap SINKRON (`Result<User>`, bukan `suspend`) --
 * meniru persis gaya `KelyraRepository.login/register/changePassword` yang
 * sudah ada (juga sinkron, membungkus panggilan Room lewat `runBlocking
 * (Dispatchers.IO)`), supaya KelyraRepository & seluruh pemanggilnya
 * (MainViewModel, layar UI) TIDAK PERLU diubah sama sekali -- cukup jadi
 * pembungkus tipis yang mendelegasikan ke sini. `Tasks.await(...)` (API
 * Google Play Services, transitif tersedia dari SDK Firebase manapun) WAJIB
 * dipanggil di luar thread utama -- makanya seluruh isi tiap fungsi dibungkus
 * `runBlocking(Dispatchers.IO)`, pola identik dengan Room lama, bukan pola baru.
 *
 * BATAS KEJUJURAN (sama seperti seluruh panggilan jaringan nyata proyek ini,
 * lihat `callGeminiApi`/`callDeepSeekApi`): lingkungan sesi ini tidak punya
 * emulator/perangkat Android nyata -- kode ini TERBUKTI KOMPILASI BERSIH dan
 * lolos regresi JVM, tapi PERILAKU RUNTIME SUNGGUHAN (apakah login/daftar
 * betul-betul jalan melawan proyek `kelyra-6b434`) belum bisa diverifikasi
 * dari sesi ini -- perlu dicoba di perangkat/emulator nyata sebelum dianggap
 * benar-benar selesai.
 *
 * Google Sign-In NYATA (`signInWithGoogle`) ditambahkan susulan sesudahnya di
 * hari yang sama, sesudah SHA-1 (`B2:1E:...`) dan Google sebagai provider
 * sign-in dikonfirmasi terdaftar (dibuktikan `google-services.json` versi
 * kedua memuat `oauth_client` type 1 & type 3, sebelumnya kosong). BEDA gaya
 * dari `login`/`register`/`changePassword` di atas: fungsi itu `suspend`
 * sungguhan (bukan dibungkus `runBlocking`), karena `CredentialManager`
 * menampilkan UI yang butuh thread utama bebas -- lihat doc comment
 * `signInWithGoogle` sendiri untuk detail.
 *
 * Belum termasuk di fase ini (menunggu fase lain, sengaja tidak diborong):
 * bukti waktu persetujuan (`agree`) tersimpan (FASE 73), migrasi akun
 * demo/data Room lama (FASE 91).
 */
class AuthRepository {

    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private fun bacaProfilPengguna(uid: String, fallbackEmail: String, fallbackLanguage: String): User? {
        val snap = Tasks.await(firestore.collection("users").document(uid).get())
        if (!snap.exists()) return null
        return User(
            id = uid,
            email = snap.getString("email") ?: fallbackEmail,
            name = snap.getString("name") ?: "",
            role = snap.getString("role") ?: "user",
            tickets = (snap.getLong("tickets") ?: 0L).toInt(),
            crystals = (snap.getLong("crystals") ?: 0L).toInt(),
            language = snap.getString("language") ?: fallbackLanguage
        )
    }

    /**
     * TAHAP XXIV (FASE 79) — memulihkan sesi yang SUDAH tersimpan Firebase Auth
     * SDK sendiri (persisten otomatis di disk, tidak perlu token disimpan
     * manual oleh kode ini) saat app dibuka ulang.
     *
     * ⚠️ **Bug nyata ditemukan sambil mengerjakan FASE 79, diperbaiki di sini**:
     * sejak FASE 71 (login/register pindah dari Room ke Firebase Auth), jalur
     * "pulihkan sesi saat app dibuka" di `KelyraRepository.loadFromPreferences()`
     * TIDAK PERNAH diperbarui — ia cuma mencari `kelyra_active_user_id` di tabel
     * `UserEntity` Room, yang SELALU kosong untuk akun Firebase Auth (UID-nya
     * beda format sama sekali dari ID Room lama "u_xxxxx"). Akibatnya: pengguna
     * yang login lewat email/password atau Google (siapa pun sejak FASE 71)
     * TERLIHAT LOGOUT LAGI setiap app ditutup lalu dibuka ulang, padahal sesi
     * Firebase Auth-nya sendiri sebenarnya masih aktif & valid, cuma tidak
     * pernah dicek. Fungsi ini yang menutup celah itu — dipanggil PALING DULU
     * dari `loadFromPreferences()`, jalur Room lama tetap ada sebagai jalur
     * mundur untuk akun demo lama yang belum bermigrasi (FASE 91).
     */
    fun pulihkanSesiTersimpan(currentLanguage: String): User? = runBlocking(Dispatchers.IO) {
        val fbUser = firebaseAuth.currentUser ?: return@runBlocking null
        try {
            bacaProfilPengguna(fbUser.uid, fbUser.email ?: "", currentLanguage)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Susulan 2026-09-04 — BUG NYATA ditemukan & diperbaiki: pemilik proyek melapor
     * "app hang dan blank saat klik tombol daftar, lalu forced close". Akarnya
     * PERSIS di `runBlocking(Dispatchers.IO)` yang doc comment lama di atas berkas
     * ini sendiri mengaku SENGAJA meniru pola `KelyraRepository` yang lama --
     * TAPI pola itu aman untuk Room (baca/tulis disk lokal, sub-milidetik) dan
     * TIDAK aman untuk Firebase Auth/Firestore (panggilan jaringan sungguhan,
     * ratusan milidetik sampai beberapa detik). `runBlocking` TIDAK membuat
     * pemanggilnya asinkron -- ia memblokir THREAD PEMANGGIL sampai isinya
     * selesai, terlepas dispatcher apa yang dipakai DI DALAMNYA. Karena
     * `MainViewModel.login()`/`register()` memanggil fungsi ini langsung dari
     * `onClick` Compose (thread utama, TANPA `viewModelScope.launch`), thread
     * utama benar-benar berhenti total selama panggilan jaringan berlangsung --
     * `register()` lebih sering memicu ANR/paksa-tutup karena melakukan DUA
     * panggilan jaringan berurutan (buat akun + tulis profil Firestore, kadang
     * TIGA dengan email verifikasi), `login()` cuma satu (masuk + baca profil)
     * jadi kadang lolos di bawah ambang ANR (~5 detik) tergantung kecepatan
     * jaringan -- bug yang SAMA, cuma kelihatan lebih jarang.
     *
     * Diperbaiki dengan menjadikan fungsi ini SUSPEND SUNGGUHAN (bukan `Result`
     * sinkron dibungkus `runBlocking`) + `withContext(Dispatchers.IO)` --
     * `KelyraRepository.login()`/`register()` DAN `MainViewModel.login()`/
     * `register()` ikut diubah jadi suspend/`viewModelScope.launch` di berkas
     * masing-masing supaya thread utama benar-benar bebas selama panggilan
     * jaringan, bukan cuma "terlihat" bebas.
     *
     * ✅ Susulan 2026-09-06 -- `changePassword()`/`deleteAccount()` SUDAH ikut
     * diperbaiki (suspend + withContext), lihat catatan di masing-masing.
     * Catatan lama di bawah dipertahankan sebagai rekaman sejarah bug-nya:
     * ⚠️ `changePassword()`/`deleteAccount()` di bawah MASIH memakai pola
     * `runBlocking(Dispatchers.IO)` yang SAMA persis -- bug kelas yang identik,
     * belum dilaporkan pemilik proyek, SENGAJA belum ikut diperbaiki di susulan
     * ini (mengubahnya butuh menyentuh UI dialog pemanggil juga, di luar cakupan
     * laporan bug ini) -- dicatat jujur sebagai celah tersisa yang diketahui,
     * bukan diam-diam dianggap aman.
     */
    suspend fun login(identifier: String, pass: String, currentLanguage: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val email = identifier.trim().lowercase()
            val authResult = Tasks.await(firebaseAuth.signInWithEmailAndPassword(email, pass))
            val uid = authResult.user?.uid
                ?: return@withContext Result.failure(Exception("Masuk gagal: akun tidak ditemukan."))
            val user = bacaProfilPengguna(uid, email, currentLanguage)
                ?: return@withContext Result.failure(Exception("Profil pengguna tidak ditemukan di server."))
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(petakanGalat(e)))
        }
    }

    /**
     * TAHAP XXII (FASE 73, Standar Play Store) — [requireEmailVerification] dan
     * bukti waktu persetujuan (`consentAgreedAt`) ditambahkan susulan. `agree`
     * sendiri (boolean) sudah divalidasi WAJIB true di pemanggil
     * (`KelyraRepository.register`) sebelum fungsi ini dipanggil sama sekali —
     * di sini cuma menyimpan BUKTI KAPAN, bukan mengulang validasinya.
     */
    suspend fun register(
        email: String,
        pass: String,
        name: String,
        currentLanguage: String,
        requireEmailVerification: Boolean = false
    ): Result<User> = withContext(Dispatchers.IO) {
        try {
            val trimmedEmail = email.trim().lowercase()
            val userName = if (name.isNotBlank()) name else trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }

            val authResult = Tasks.await(firebaseAuth.createUserWithEmailAndPassword(trimmedEmail, pass))
            val uid = authResult.user?.uid
                ?: return@withContext Result.failure(Exception("Pendaftaran gagal, silakan coba lagi."))

            val dataAwal = hashMapOf(
                "name" to userName,
                "email" to trimmedEmail,
                "role" to "user",
                "tickets" to 2,
                "crystals" to 0,
                "language" to currentLanguage,
                // FASE 73 -- bukti waktu persetujuan `agree`. Server timestamp
                // (bukan jam klien) supaya tidak bisa dipalsukan/salah zona --
                // ini yang dimaksud "tersambung nyata" di rencana, sebelumnya
                // `agree` cuma dicek sesaat lalu dibuang begitu saja.
                "consentAgreedAt" to FieldValue.serverTimestamp()
            )
            Tasks.await(firestore.collection("users").document(uid).set(dataAwal))

            // FASE 73 -- verifikasi email, cuma kalau admin mengaktifkan lewat
            // `googleRequireEmailVerification` di dashboard. Kegagalan MENGIRIM
            // email verifikasi TIDAK membatalkan pendaftaran yang sudah berhasil
            // (akun + profil sudah tercipta) -- dicoba sebaik-baiknya, dilewati
            // diam-diam kalau gagal (mis. kuota SMTP Firebase habis), bukan fatal.
            if (requireEmailVerification) {
                try {
                    Tasks.await(authResult.user!!.sendEmailVerification())
                } catch (_: Exception) {
                    // Sengaja dilewati -- lihat alasan di komentar atas.
                }
            }

            Result.success(
                User(
                    id = uid, email = trimmedEmail, name = userName, role = "user",
                    tickets = 2, crystals = 0, language = currentLanguage
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(petakanGalat(e)))
        }
    }

    /**
     * TAHAP XXII (FASE 71 lanjutan) — Google Sign-In NYATA lewat Credential
     * Manager (bukan `GoogleSignInClient` lama yang deprecated). Web Client ID
     * diambil dari [webClientId] (dipetik pemanggil dari `R.string.
     * default_web_client_id` -- string itu digenerate OTOMATIS oleh plugin
     * `google-services` dari `oauth_client` di `google-services.json`, TIDAK
     * ditulis manual di kode, supaya tidak pernah bisa basi/salah ketik).
     *
     * BEDA dari login/register di atas: fungsi ini `suspend`, BUKAN dibungkus
     * `runBlocking`. `CredentialManager.getCredential()` menampilkan UI (lembar
     * bawah pemilihan akun Google) yang butuh thread utama BEBAS untuk
     * digambar -- membungkusnya dengan panggilan blocking akan macet
     * (deadlock), bukan sekadar lambat. [context] WAJIB konteks Activity
     * (bukan `applicationContext`), karena UI itu perlu jendela Activity untuk
     * ditampilkan.
     */
    suspend fun signInWithGoogle(context: Context, webClientId: String, currentLanguage: String, welcomeTickets: Int): Result<User> {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false) // tampilkan semua akun Google di perangkat, bukan cuma yang pernah dipakai di app ini
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(context)
            val response = credentialManager.getCredential(context, request)
            val credential = response.credential

            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(Exception("Jenis kredensial dari Google tidak dikenali."))
            }
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)

            withContext(Dispatchers.IO) {
                val authResult = Tasks.await(firebaseAuth.signInWithCredential(firebaseCredential))
                val uid = authResult.user?.uid
                    ?: return@withContext Result.failure(Exception("Masuk dengan Google gagal."))
                val email = authResult.user?.email ?: googleIdTokenCredential.id
                val name = authResult.user?.displayName?.takeIf { it.isNotBlank() }
                    ?: googleIdTokenCredential.displayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@")

                val existingProfil = bacaProfilPengguna(uid, email, currentLanguage)
                if (existingProfil != null) {
                    return@withContext Result.success(existingProfil)
                }

                // Akun Google baru -- buat dokumen profil awal, pola sama seperti
                // register() email/password, cuma jumlah tiket sambutannya diatur
                // admin (googleWelcomeTickets), sesuai perilaku lama.
                val dataAwal = hashMapOf(
                    "name" to name,
                    "email" to email,
                    "role" to "user",
                    "tickets" to welcomeTickets,
                    "crystals" to 0,
                    "language" to currentLanguage
                )
                Tasks.await(firestore.collection("users").document(uid).set(dataAwal))
                Result.success(
                    User(
                        id = uid, email = email, name = name, role = "user",
                        tickets = welcomeTickets, crystals = 0, language = currentLanguage
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            // Pengguna menutup lembar pilihan akun sendiri -- bukan galat sungguhan,
            // tidak perlu pesan "terjadi kesalahan".
            Result.failure(Exception("Dibatalkan."))
        } catch (e: GetCredentialException) {
            Result.failure(Exception("Tidak bisa mengambil akun Google: ${e.message ?: "coba lagi."}"))
        } catch (e: GoogleIdTokenParsingException) {
            Result.failure(Exception("Token Google tidak valid, coba lagi."))
        } catch (e: Exception) {
            Result.failure(Exception(petakanGalat(e)))
        }
    }

    suspend fun changePassword(oldPass: String, newPass: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val fbUser = firebaseAuth.currentUser
                ?: return@withContext Result.failure(Exception("Tidak ada sesi masuk yang aktif."))
            val email = fbUser.email
                ?: return@withContext Result.failure(Exception("Akun ini tidak memakai email/kata sandi."))

            // Firebase Auth mewajibkan sesi "baru" (re-autentikasi) sebelum operasi
            // sensitif seperti ganti kata sandi -- bukan langkah tambahan yang saya
            // pilih sendiri, itu perilaku wajib SDK-nya.
            val credential = EmailAuthProvider.getCredential(email, oldPass)
            Tasks.await(fbUser.reauthenticate(credential))
            Tasks.await(fbUser.updatePassword(newPass))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(petakanGalat(e)))
        }
    }

    /**
     * TAHAP XXII (FASE 73, Standar Play Store) — jalur DALAM-APLIKASI penghapusan
     * akun (satu dari DUA jalur wajib kebijakan Google Play, jalur satunya
     * halaman web statis `docs/web/account-deletion.html`). Menghapus SELURUH
     * data pengguna, bukan cuma logout.
     *
     * Urutan sengaja: subkoleksi Firestore → dokumen `users/{uid}` → akun
     * Firebase Auth PALING TERAKHIR. Alasannya: `fbUser.delete()` bisa gagal
     * dengan [FirebaseAuthRecentLoginRequiredException] kalau sesi masuknya
     * sudah "lama" (kebijakan keamanan Firebase Auth sendiri, bukan pilihan
     * kode ini) -- kalau Auth dihapus DULU lalu Firestore gagal, data
     * pengguna jadi SAMPAH YATIM yang tidak bisa pernah dibersihkan lagi
     * (UID-nya sudah hilang, tidak ada cara masuk ulang sebagai akun itu).
     * Urutan sebaliknya (dipakai di sini) aman: kalau langkah Auth gagal,
     * Firestore-nya sudah bersih, pengguna tinggal masuk ulang lalu ulangi
     * panggilan ini untuk menuntaskan penghapusan akun Auth yang sudah kosong.
     *
     * ⚠️ **Bukan atomik sepenuhnya** -- penghapusan subkoleksi+dokumen+akun
     * lewat TIGA panggilan terpisah dari klien, bukan satu transaksi/fungsi
     * server. Cara yang benar-benar atomik adalah Cloud Function (TAHAP XXVI,
     * sengaja ditunda ke akhir rencana per keputusan pemilik) -- dicatat
     * jujur di sini, bukan diklaim sempurna.
     */
    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val fbUser = firebaseAuth.currentUser
                ?: return@withContext Result.failure(Exception("Tidak ada sesi masuk yang aktif."))
            val uid = fbUser.uid

            listOf("consultations", "chatMessages", "walletTransactions", "paymentOrders").forEach { namaSubkoleksi ->
                hapusSeluruhIsiSubkoleksi(uid, namaSubkoleksi)
            }
            Tasks.await(firestore.collection("users").document(uid).delete())
            Tasks.await(fbUser.delete())
            Result.success(Unit)
        } catch (e: Exception) {
            // ⚠️ Bug nyata FASE 81 -- lihat doc comment akarPenyebab(). Dulu ditulis
            // sebagai `catch (e: FirebaseAuthRecentLoginRequiredException)` terpisah,
            // yang TIDAK PERNAH cocok karena Tasks.await() membungkusnya dalam
            // ExecutionException -- diganti jadi pengecekan manual sesudah dibongkar.
            if (akarPenyebab(e) is FirebaseAuthRecentLoginRequiredException) {
                Result.failure(Exception("Demi keamanan, masuk ulang (login) dulu sebelum menghapus akun, lalu coba lagi."))
            } else {
                Result.failure(Exception(petakanGalat(e)))
            }
        }
    }

    /**
     * Firestore TIDAK menghapus subkoleksi otomatis saat dokumen induknya
     * dihapus -- wajib dienumerasi & dihapus eksplisit satu per satu (lewat
     * `WriteBatch`, dipecah per 400 dokumen supaya aman dari batas 500 operasi
     * per batch Firestore). Dipanggil dari [deleteAccount] SEBELUM dokumen
     * induk `users/{uid}` dihapus.
     */
    private fun hapusSeluruhIsiSubkoleksi(uid: String, namaSubkoleksi: String) {
        val snapshot = Tasks.await(
            firestore.collection("users").document(uid).collection(namaSubkoleksi).get()
        )
        if (snapshot.isEmpty) return
        snapshot.documents.chunked(400).forEach { potongan ->
            val batch = firestore.batch()
            potongan.forEach { batch.delete(it.reference) }
            Tasks.await(batch.commit())
        }
    }

    /**
     * ⚠️ **Bug nyata ditemukan & diperbaiki 2026-09-02, sambil mengerjakan
     * FASE 81 (`KelyraRepository`) — akar masalahnya identik di sini.**
     * `Tasks.await(task)` MEMBUNGKUS galat asli dalam
     * `java.util.concurrent.ExecutionException` (`getCause()` berisi galat
     * sungguhan), BUKAN melempar galat aslinya langsung — dikonfirmasi dari
     * dokumentasi resmi Google (`developers.google.com/android/guides/tasks`,
     * dicek 2026-09-02), bukan diasumsikan. Akibatnya, SETIAP `catch (e:
     * FirebaseAuthXxxException)`/`when (e) { is FirebaseAuthXxxException -> }`
     * di seluruh berkas ini (ditulis FASE 71/73) **TIDAK PERNAH cocok** sejak
     * awal — selalu jatuh ke cabang generik, pesan galat Indonesia yang
     * dirancang [petakanGalat] TIDAK PERNAH benar-benar tampil, cuma pesan
     * Inggris mentah dari `ExecutionException.toString()`. Dampaknya di
     * `AuthRepository` murni kosmetik (pesan kurang ramah, bukan salah
     * fungsi) — TAPI pola yang sama di `KelyraRepository.debitSaldoAtomik`
     * (FASE 81) akan jadi bug FUNGSIONAL kalau tidak diperbaiki di situ juga
     * (pemeriksaan "saldo kurang" atomik bisa salah kelola jadi "server tidak
     * terjangkau", diam-diam melewati pemeriksaan lintas-perangkat yang jadi
     * TUJUAN UTAMA fase itu) — lihat doc comment `debitSaldoAtomik` di sana.
     */
    private fun akarPenyebab(e: Throwable): Throwable =
        (e as? java.util.concurrent.ExecutionException)?.cause ?: e

    /**
     * Memetakan pesan galat Firebase Auth ke Bahasa Indonesia yang sudah dipakai
     * proyek ini sejak jalur Room lama -- SDK Firebase sendiri mengembalikan
     * pesan bahasa Inggris mentah, tidak konsisten dengan seluruh pesan galat
     * lain di aplikasi ini. [e] dibongkar dulu lewat [akarPenyebab] -- lihat
     * doc comment fungsi itu kenapa WAJIB, bukan opsional.
     */
    private fun petakanGalat(e: Exception): String {
        val penyebab = akarPenyebab(e)
        return when (penyebab) {
            is FirebaseAuthInvalidUserException,
            is FirebaseAuthInvalidCredentialsException -> "Email atau kata sandi salah."
            is FirebaseAuthUserCollisionException -> "Email sudah terdaftar. Silakan masuk menggunakan kata sandi Anda."
            is FirebaseAuthWeakPasswordException -> "Kata sandi terlalu lemah, coba yang lebih panjang atau lebih rumit."
            is FirebaseNetworkException -> "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
            else -> penyebab.message ?: "Terjadi kesalahan. Silakan coba lagi."
        }
    }
}
