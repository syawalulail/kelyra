# Kelyra — Rencana Backend Utama (draf 1)

## Konteks & cakupan

Ini **menggantikan cakupan TAHAP XVI lama** (`RENCANA_TAHAP_XV_XVIII.md`), bukan
menambah di sampingnya. TAHAP XVI dulu cuma soal "cache hasil AI lintas pengguna".
Permintaan sekarang lebih besar, dikutip langsung: *"ini bukan cuma backend untuk
tampung data pencarian saja. ini jadi backend utama, termasuk knowledge juga
seharusnya ada di backend."* FASE 41-45 TAHAP XVI (Lapis 1/2 cache AI) **tetap
dipakai isinya**, tapi diserap jadi satu TAHAP di dalam rencana ini (TAHAP XXV),
bukan proyek terpisah lagi.

Tiga percakapan yang melahirkan rencana ini, dikutip supaya tidak hilang konteks:
1. *"apakah mengupdate kelyra dari akun admin di 1 hp bisa berpengaruh terhadap
   settingan seluruh user / seluruh hp yg install kelyra?"* → jawaban: TIDAK,
   sekarang semua lokal per-perangkat. Ini pemicu utama.
2. *"solusinya ada? admin dashboard harus pisah dari aplikasi"* → diluruskan:
   pemisahan UI TIDAK cukup, akar masalahnya tempat penyimpanan data, bukan lokasi
   layar admin. Pemisahan dashboard tetap masuk rencana (TAHAP XXVIII), tapi belakangan.
3. *"di kondisi sekarang berarti data user dan pw disimpan di device masing masing?
   kalo iya sangat bodoh"* → diaudit: password SUDAH di-hash benar (PBKDF2), tapi
   akun itu sendiri cuma hidup di satu perangkat — ganti HP = akun hilang. Ini
   pemicu TAHAP XXII.

## AUDIT PENUH — semua yang sekarang lokal-saja, sebelum satu baris kode ditulis

Dicek langsung dari kode (`Entities.kt`, `KelyraRepository.kt` bagian
`saveToPreferences()`/`loadFromPreferences()`), bukan diasumsikan:

| Data | Tempat sekarang | Sifat | Masalah |
|---|---|---|---|
| Akun (email, nama, role, saldo) + hash password | Room `UserEntity` | Per-perangkat | Ganti HP = akun hilang total |
| Riwayat bacaan (`Consultation` + `ReadingResult` lengkap) | Room `ConsultationEntity` | Per-perangkat | Tidak bisa dilihat dari HP lain |
| Chat lanjutan | Room `ChatMessageEntity` | Per-perangkat | Sama |
| Transaksi tiket/kristal | Room `WalletTransactionEntity` | Per-perangkat | Sama, plus rawan race-condition kalau nanti multi-device |
| Payment order | Room `PaymentOrderEntity` | Per-perangkat | Status bayar cuma tercatat di HP yang membeli |
| Kode promo | Room `PromoCodeEntity` | Per-perangkat | Admin buat kode di HP-nya, TIDAK muncul di HP pengguna lain sama sekali |
| **Setelan admin** (`PaymentGatewaySettings` — kunci AI, harga, Midtrans, dst.) | SharedPreferences terenkripsi | Per-perangkat | Inti keluhan Anda — sudah dibahas |
| **Katalog 7 dukun** (harga, aktif/nonaktif, urutan) | SharedPreferences | Per-perangkat | Admin ubah harga di HP-nya, pengguna lain tidak lihat |
| **Basis pengetahuan Primbon** (`KnowledgeUnit`) | SharedPreferences | Per-perangkat | **Ini yang Anda tegaskan eksplisit harus di backend** |
| Misi & paket wallet (`Mission`, `PackageDef`) | **Tidak tersimpan sama sekali** — `MutableStateFlow` diisi ulang dari fungsi hardcode tiap start | Hilang tiap restart | Bukan "lokal", malah lebih parah — tidak persisten sama sekali |
| Cache hasil AI lintas-pengguna | **Belum ada** | — | Ini rencana TAHAP XVI lama, diserap jadi TAHAP XXV di sini |
| Verifikasi pembayaran Midtrans | `webhookUrl` menunjuk domain placeholder (`kelyra.padepokan.id`, kemungkinan besar tidak nyata) | Klien self-report | **Temuan baru, di luar yang Anda tanya**: tidak ada server sungguhan yang menerima webhook Midtrans — status "sukses" saat ini kemungkinan besar cuma diklaim oleh klien sendiri, bukan diverifikasi pihak ketiga. Ini celah keamanan pembayaran nyata, bukan cuma soal sync |

**Kesimpulan audit:** hampir seluruh isi aplikasi ini kandidat backend. Rencana ini
memprioritaskan berdasar risiko (akun & uang dulu, baru konten, baru kenyamanan).

## Susulan (2026-09-01) — audit "mana yang dummy" DIVERIFIKASI ULANG dari kode nyata, bukan diasumsikan

Pertanyaan pemilik: *"soal google login dll, selama ini hanya dummi?"* — jawabannya
**tidak seragam**, tiap sistem beda tingkat kenyataannya. Dicek langsung kode
(`KelyraRepository.loginWithGoogle`, `MainViewModel.loginWithGoogle`,
`MidtransApiClient.kt`, `RealGooglePlayBillingManager.kt`) supaya jujur per-bagian,
bukan digebyah-uyah "semua dummy":

| Sistem | Status nyata | Bukti |
|---|---|---|
| **Google Sign-In (login)** | **100% PALSU** | `MainViewModel.loginWithGoogle()` membuat email acak (`demo.google.user.123456@kelyra.app`) & nama acak — NOL pemanggilan SDK Google OAuth sungguhan. Komentar di kode sendiri sudah jujur mengakui ini. |
| **Midtrans — sisi KLIEN (buat transaksi, cek status)** | **NYATA, sudah benar** | `MidtransApiClient.createSnapTransaction`/`checkStatus` betul-betul memanggil endpoint asli Midtrans (Sandbox/Production) pakai Basic Auth server key, kalau kuncinya bukan placeholder. Bawaan aplikasi memang placeholder (`SB-Mid-server-kelyra_test_key_9981`) sehingga OUT-OF-THE-BOX jalan simulasi — tapi jalur nyatanya sudah ada & benar, tinggal ganti kunci sungguhan. |
| **Midtrans — sisi SERVER (terima notifikasi webhook)** | **TIDAK ADA** | `webhookUrl` menunjuk domain placeholder, dan memang TIDAK ADA server di proyek ini yang bisa menerima panggilan masuk (aplikasi Android murni klien). Ini satu-satunya bagian Midtrans yang benar-benar kosong. |
| **Google Play Billing (Google Pay/pembelian dalam-app)** | **NYATA, sudah ditulis, BELUM DIUJI** | `RealGooglePlayBillingManager.kt` memakai Billing Library resmi (`com.android.billingclient:billing-ktx`) sungguhan, bukan simulasi — ada juga `GooglePlayBillingManager.kt` sebagai jalur DEMO sengaja, dipilih lewat `googleTestSandboxMode`. Prasyarat EKSTERNAL yang belum terpenuhi (bukan kode kurang): app harus di-upload ke Play Console (minimal internal testing track), produk dalam-app terdaftar aktif, akun penguji terdaftar sebagai license tester, kunci publik RSA asli terpasang. Catatan jujur dari penulis kode sebelumnya: belum pernah dikompilasi/diuji terhadap Billing Library sungguhan di lingkungan ini. |
| **Google Play Billing — sisi SERVER (verifikasi pembelian, RTDN)** | **TIDAK ADA** | Sama seperti Midtrans, verifikasi pembelian yang sungguh aman (Google Play Developer API + Real-time Developer Notifications lewat Cloud Pub/Sub) butuh server — belum ada. `googleServiceAccountEmail` sudah jadi field di `PaymentGatewaySettings` (disiapkan sejak awal), tapi belum tersambung ke apa pun. |

**Ringkasan yang benar:** bukan "semua dummy" — Midtrans & Google Play Billing sisi
KLIEN sudah ditulis benar dan nyata, cuma butuh kunci/setup asli + prasyarat Play
Console. Yang benar-benar kosong: (1) Google Sign-In seutuhnya, (2) sisi SERVER
kedua sistem pembayaran (webhook Midtrans, verifikasi & RTDN Google Play) — ini
PERSIS pekerjaan TAHAP XXVI (Cloud Functions) di rencana ini, sekarang diperluas
mencakup DUA jalur pembayaran, bukan cuma Midtrans seperti draf sebelumnya.

## Susulan (2026-09-01) — kritik menyeluruh atas seluruh draf, per permintaan eksplisit *"kritisi dan periksa semua fase, pastikan tidak ada yang tertinggal"*

Dibaca ulang dari awal sampai akhir, bukan cuma dipindai. Ditemukan & sudah
diperbaiki LANGSUNG di badan dokumen (bukan cuma dicatat di sini): (1) dua salah
ketik nomor fase peninggalan proses ganti-nomor sebelumnya; (2) **aturan
keamanan FASE 72 draf pertama SALAH** — admin cuma bisa baca/tulis dokumennya
SENDIRI, sama seperti user biasa, artinya `UserManagementAdminSection` (fitur
kelola pengguna lain yang SUDAH ADA di kode sekarang) diam-diam jadi mustahil
begitu pindah ke Firestore; (3) **tidak pernah dijawab bagaimana admin PERTAMA
dibuat** — aturan "cuma admin boleh menaikkan admin" itu sendiri sirkular tanpa
ada admin pertama; (4) **`promoCodes/` kalau ikut pola baca-publik yang sama
seperti katalog/knowledge, siapa pun bisa mendaftar SELURUH kode promo** yang
belum resmi diumumkan; (5) **celah keamanan nyata warisan TAHAP XVI** —
`data_sekunder_cache`/`naskah_cache` sekarang boleh ditulis siapa pun TANPA
login sama sekali, dulu wajar (belum ada Auth), sekarang jadi risiko biaya/
pencemaran data nyata karena ini backend utama, bukan cache sampingan lagi.
Detail perbaikan tiap satu ada di fase terkait (FASE 72, FASE 78, FASE 82,
TAHAP XXV) — tidak diulang di sini.

**Ditemukan tapi SENGAJA belum diperbaiki, cuma dicatat (butuh keputusan/riset
lanjutan, bukan bug tulis-ulang teks):**
- **Belum ada taksiran biaya Firestore untuk cakupan yang sudah membesar.**
  Draf TAHAP XVI lama cuma menghitung biaya 2 koleksi cache. Sekarang rencana
  ini menambah listener real-time di HAMPIR SETIAP layar (setelan, katalog,
  knowledge, misi, paket, + seluruh data per-pengguna) yang menyala di SETIAP
  kali app dibuka, oleh SETIAP pengguna. Firestore menagih per baca/tulis/hapus
  dokumen — volumenya belum pernah ditaksir sama sekali di draf ini. **Perlu
  fase tersendiri (taksiran biaya, sebelum FASE 74 dieksekusi) begitu ada
  gambaran jumlah pengguna aktif yang realistis** — tidak dipaksakan sekarang
  karena angkanya akan spekulatif tanpa data pemakaian nyata.
- **Gambar/aset media dicek — TERNYATA AMAN, bukan celah.** Sempat saya
  curigai `mediaCdnEndpoint`/`imageUploadApiKey`/`maxUploadSizeMb` (field
  "Cloud CDN" di `PaymentGatewaySettings`) sebagai sesuatu yang tertinggal dari
  rencana ini. Dicek langsung: `mediaCdnEndpoint` defaultnya STRING KOSONG
  (beda dari field placeholder lain yang minimal terisi contoh), dan avatar
  ke-7 dukun ternyata `android.resource://.../drawable/...` — sumber daya
  BUNDLED di dalam APK, bukan dihost eksternal sama sekali. Kesimpulan: field
  CDN itu memang belum dipakai apa pun, tidak perlu masuk rencana backend ini
  (tidak ada gambar yang butuh dipindah), bukan sesuatu yang tertinggal.

---

# KEPUTUSAN PLATFORM (usulan, perlu konfirmasi Anda)

**Firebase, tiga layanan sekaligus** (bukan cuma Firestore seperti TAHAP XVI lama):

1. **Firebase Authentication** — akun & password. Alasan: gratis di skala proyek
   ini, sudah teruji dunia nyata, TIDAK perlu kita menulis ulang hashing/verifikasi
   password sendiri (bagian paling gampang salah kalau bikin sendiri), langsung
   kompatibel dengan aturan keamanan Firestore (`request.auth.uid`).
2. **Firestore** — seluruh data terstruktur (setelan, katalog, knowledge, riwayat
   pengguna, cache AI). Sudah jadi keputusan terkunci sejak draf TAHAP XVI, tidak
   diubah.
3. **Cloud Functions** — **BARU, belum pernah dibahas sebelumnya di proyek ini**,
   dan **ini satu-satunya bagian yang sungguh butuh server (kode belakang layar)**,
   bukan cuma "klien bicara langsung ke database terkelola". Wajib untuk SATU hal:
   **menerima webhook Midtrans yang sungguhan** dan memverifikasi tanda tangan
   (signature) sebelum menandai order "SUKSES" — ini TIDAK BISA dilakukan murni
   dari klien Android, karena webhook adalah panggilan SERVER-KE-SERVER dari
   Midtrans, bukan sesuatu yang bisa diterima aplikasi mobile. **Poin ini saya
   tandai eksplisit sebagai keputusan yang beban kerjanya beda kelas** dari
   Auth+Firestore (perlu menulis & men-deploy kode server sungguhan, bukan cuma
   pemakaian SDK) — lihat pertanyaan terbuka di bagian akhir soal boleh ditunda
   ke tahap belakangan atau tidak.

Alternatif (Supabase/backend kustom penuh) tetap saya nilai lebih mahal usaha
untuk manfaat setara di skala proyek ini — alasan sama seperti draf TAHAP XVI lama.

---

# PERTANYAAN TERBUKA — butuh jawaban Anda sebelum eksekusi dimulai

1. **Migrasi data lama — DIJAWAB (2026-09-02): data uji, boleh hilang.**
   Dikonfirmasi langsung oleh pemilik saat FASE 91 tercapai. TAHAP XXVII
   FASE 91 DILEWATI, tidak ada skrip migrasi ditulis — lihat detail di FASE
   91 sendiri.
2. **Cloud Functions sekarang atau belakangan?** Bagian ini butuh Node.js/Python
   dideploy (bukan cuma Kotlin di app), plus tingkat gratis Firebase Functions
   lebih ketat dari Firestore. Boleh ditunda jadi TAHAP paling akhir (aplikasi
   tetap jalan tanpa ini, cuma verifikasi pembayaran tetap lemah untuk sementara)
   kalau Anda mau backend Auth+Firestore berdiri dulu.
3. **Prasyarat sama seperti sebelumnya**: proyek Firebase + `google-services.json`
   harus Anda buat sendiri (langkah sudah saya berikan di percakapan sebelumnya) —
   kalau belum, itu tetap jadi FASE 69 pertama sebelum apa pun lain bisa jalan.
4. **(Baru, dari kritik 2026-09-01) Taksiran biaya Firestore skala penuh** —
   belum bisa dihitung jujur tanpa gambaran jumlah pengguna aktif yang
   realistis. Kalau Anda punya angka kasar (mis. target pengguna aktif harian
   dalam 3-6 bulan pertama), beri tahu supaya bisa ditaksir sebelum FASE 74
   mulai — kalau tidak, saya taksir dengan skenario konservatif sendiri dan
   tandai jelas sebagai asumsi, bukan janji.

Saya lanjutkan susun rencana lengkap di bawah dengan ASUMSI SEMENTARA (bisa saya
sesuaikan setelah Anda jawab): (1) data sekarang boleh dianggap data uji, migrasi
disederhanakan; (2) Cloud Functions tetap masuk rencana tapi jadi TAHAP PALING
AKHIR, supaya bagian yang lebih murah/cepat (Auth+Firestore) bisa mulai duluan
dan dirasakan manfaatnya lebih awal.

---

# TAHAP XXI — Fondasi (Firebase Auth + Firestore, belum ada perubahan perilaku)

## FASE 69 — Setup proyek Firebase (perluasan FASE 41 lama)
Berkas: `app/build.gradle.kts`, `build.gradle.kts` (root), `google-services.json` (baru,
dari Anda), `data/repository/AuthRepository.kt` (baru, kerangka kosong).

1. Prasyarat dari Anda (sama seperti sudah diarahkan): buat proyek Firebase, daftarkan
   app Android dengan `applicationId = com.aistudio.kelyra.mryqza`, unduh
   `google-services.json`, taruh di `app/`. **SELESAI (2026-09-01)** — proyek
   `kelyra-6b434` dibuat, package name cocok persis, file ditaruh di `app/`,
   plugin `google-services` diterapkan nyata di `app/build.gradle.kts` (bukan
   lagi `apply false`). `processDebugGoogleServices` jalan bersih, compile
   bersih, regresi penuh 387 tes/50 kelas tetap hijau — file itu genuinely
   sudah dipakai proses build, bukan cuma diletakkan.
2. **Tambahan dari rencana lama**: di Firebase Console, aktifkan **Authentication →
   Sign-in method → Email/Password**. Ini langkah klik manual, sama sifatnya seperti
   mengaktifkan Firestore — cuma Anda yang bisa klik. **BELUM DIPASTIKAN** —
   `google-services.json` cuma bukti proyek+app terdaftar, bukan bukti metode
   sign-in sudah dinyalakan. Perlu dikonfirmasi sebelum FASE 71 (login/register
   nyata) dieksekusi, kalau tidak panggilan `signInWithEmailAndPassword` akan
   gagal dengan galat "operation not allowed".
3. Tambah dependensi `firebase-auth`/`firebase-firestore` (**BUKAN** `-ktx`, lihat
   catatan). **SUDAH DIKERJAKAN (2026-09-01)** — `libs.versions.toml` +
   `app/build.gradle.kts` + plugin `google-services` didaftarkan `apply false` di
   root `build.gradle.kts` (aman, belum diterapkan). Kompilasi nyata dicoba dua
   kali: BOM terbaru (34.17.0) gagal — dikompilasi dengan metadata Kotlin 2.3.0,
   tidak kompatibel dengan Kotlin proyek ini (2.0.21); turun ke **BOM 33.7.0**
   (masih memakai nama artefak tanpa `-ktx` yang benar, cuma versinya lebih tua)
   dan BERHASIL kompilasi bersih. Menaikkan Kotlin proyek ini (supaya bisa pakai
   BOM terbaru) BUKAN dikerjakan diam-diam di sini — keputusan terpisah kalau
   nanti diperlukan.
4. `AuthRepository.kt`: kerangka kosong (constructor + instance `FirebaseAuth`),
   belum ada fungsi login/register nyata. **SUDAH DIKERJAKAN** — sengaja TIDAK
   disambungkan ke `KelyraRepository`/`MainViewModel` mana pun (lihat doc comment
   di berkas itu sendiri kenapa).

**Selesai bila:** compile bersih, seluruh 387 tes lama tetap hijau (murni pemasangan
pipa, belum ada yang memakainya, sama disiplinnya seperti FASE 41 lama). **Poin
3-4 terverifikasi 2026-09-01: compile bersih, 387 tes/50 kelas tetap hijau, 0
gagal.** Poin 1-2 tetap menunggu Anda — fase ini BELUM SEPENUHNYA selesai.

⚠️ **SHA-1 fingerprint debug sudah diambil duluan** (prasyarat FASE 71, Google
Sign-In nyata) — tidak butuh proyek Firebase nyala untuk sekadar diambil:
`B2:1E:18:B7:95:86:0D:FA:40:28:71:F2:35:53:65:A2:8D:FC:AD:57` (dari
`~/.android/debug.keystore` bawaan, dipakai proyek ini apa adanya — tidak ada
`signingConfig` kustom). Ini fingerprint **DEBUG SAJA** — build rilis/Play Store
nanti butuh fingerprint dari keystore rilis yang terpisah (belum ada, di luar
cakupan sesi ini). Sengaja tidak ditulis sebagai default baru di
`PaymentGatewaySettings.googleAndroidSha1Fingerprint` (field itu memang untuk
diisi admin lewat dashboard saat runtime, bukan dipatok di kode) — dicatat di
sini supaya tidak hilang, tinggal ditempel ke Firebase Console saat FASE 69
poin 1-2 dikerjakan.

## FASE 70 — Skema data Firestore, ditulis lengkap sebelum kode (bukan sambil jalan)
Berkas: dokumen ini saja (bagian ini), plus `docs/firestore.rules` (diperluas).

Struktur koleksi final (gabungan seluruh kebutuhan di bawah, ditulis sekali di sini
supaya tiap FASE berikutnya tinggal mengacu, bukan menciptakan skema baru per-fase):

```
users/{uid}                          — profil (nama, role, saldo tiket/kristal, bahasa)
users/{uid}/consultations/{id}       — riwayat bacaan milik user itu
users/{uid}/chatMessages/{id}        — chat lanjutan per bacaan
users/{uid}/walletTransactions/{id}  — mutasi tiket/kristal
users/{uid}/paymentOrders/{id}       — order pembelian kristal

config/global                        — PaymentGatewaySettings (satu dokumen)
dukuns/{dukunId}                     — katalog 7 host
knowledge/{unitId}                   — basis pengetahuan Primbon
missions/{missionId}                 — misi wallet
packages/{packageId}                 — paket kristal dibeli
promoCodes/{code}                    — kode promo

data_sekunder_cache/{tanggal}        — Lapis 1 cache AI (dari TAHAP XVI lama, tidak diubah)
naskah_cache/{hostId_tanggal_gender} — Lapis 2 cache AI (dari TAHAP XVI lama, tidak diubah)
```

⚠️ **Kenapa `users/{uid}/...` sebagai subkoleksi, bukan koleksi rata dengan field
`userId`** (beda dari pola Room lama yang pakai `userId` sebagai kolom biasa):
subkoleksi bikin aturan keamanan Firestore jadi SATU baris sederhana ("cuma pemilik
`uid` yang sama boleh baca/tulis isinya") dan otomatis skalanya per-user, tidak perlu
query `where userId ==` yang butuh index manual di skala besar.

**Selesai bila:** skema ini tidak berubah lagi di FASE-FASE berikutnya (kalau
berubah, berarti audit di sini kurang lengkap — catat sebagai temuan, bukan tambal
diam-diam).

## Kontrak: proses terhubung ke server saat app dibuka

**Permintaan pemilik**: *"buat juga proses terhubung dengan server di awal buka
app."* Ini benang lintas-fase (tiap domain data memasang bagiannya sendiri saat
FASE-nya masing-masing dikerjakan — FASE 74 memasang bagian setelan, FASE 79
memasang bagian riwayat bacaan, dst.), bukan satu fase berdiri sendiri — supaya
tidak ada dua sumber kebenaran soal "urutan buka app", kontraknya ditulis LENGKAP
di sini sekali, tiap fase nanti tinggal mengacu & mengisi bagiannya.

Menggantikan `LaunchedEffect(Unit) { viewModel.checkForUpdatesAndSync(...) }` yang
sekarang ada di `MainActivity.kt` (jalur GET lama ke URL placeholder, lihat audit
di atas) dengan `viewModel.initializeAppSession()` baru. **Susulan (2026-09-01)**
— pemilik menegaskan tiga tahap yang draf pertama kurang eksplisit: *"disitu
seharusnya ada proses loading, mencari update, sinkronisasi dll"* — ketiganya
sekarang dipisah jelas sebagai TAHAP BERURUTAN (bukan digabung jadi satu langkah
kabur), dan tahap "cari update" MEWARISI logika yang sudah ada
(`checkForUpdatesAndSync`'s pengecekan `appCurrentVersion` vs
`latestServerVersion`/`minimumAppVersion`/`forceUpdateEnabled` di
`PaymentGatewaySettings`), bukan dibuang:

```
App dibuka (MainActivity.onCreate)
  |
  v
[TAHAP 1 — LOADING] Splash/layar muat sebentar (bukan blank putih) SAMBIL:
  a. Baca cache lokal (Room/SharedPreferences + cache Firestore bawaan sejak
     pemakaian sebelumnya) -- ini yang PALING DULU siap ditampilkan.
  b. FirebaseAuth.currentUser dicek BERSAMAAN (bukan menunggu langkah a) --
     Firebase Auth SDK menyimpan sesi lokal sendiri, pemeriksaannya cepat &
     tidak perlu jaringan.
  Selesai TAHAP 1 dalam hitungan milidetik (murni baca lokal) -- UI utama SUDAH
  bisa tampil di titik ini dengan data cache, TIDAK menunggu jaringan sama
  sekali untuk pertama kali terlihat.
  |
  v
[TAHAP 2 — CARI UPDATE] Baca dokumen config/global (sudah dipasang listener-nya
  di TAHAP 3 di bawah, tapi versi/update dicek SEKALI di awal, bukan lewat
  listener terus-menerus):
  - `appCurrentVersion` (lokal, BuildConfig.VERSION_NAME) dibanding
    `minimumAppVersion` (dari server) -> WAJIB update, app TIDAK BOLEH dipakai
    sampai diperbarui (dialog blocking, tombol cuma "Update", tidak ada "Nanti")
  - dibanding `latestServerVersion` + `forceUpdateEnabled=false` -> update
    TERSEDIA tapi opsional (banner/dialog dengan tombol "Nanti")
  - Firestore tidak terjangkau di langkah ini -> LEWATI, anggap versi sekarang
    baik-baik saja (jangan pernah blokir app cuma karena gagal cek update)
  |
  v
[TAHAP 3 — SINKRONISASI] Pasang SELURUH listener real-time (baru menyala dari
  titik ini, UI utama sudah terlihat sejak TAHAP 1 -- proses ini jalan di
  BELAKANG LAYAR, bukan menahan tampilan):
  - Data BERSAMA (semua pengguna, login atau tidak): config/global, dukuns/*,
    knowledge/*, missions/*, packages/* (FASE 74-77)
  - Kalau ADA sesi login: + data milik user (consultations, chatMessages,
    walletTransactions, paymentOrders -- FASE 79-82)
  - Kalau TIDAK ada sesi -> lanjut sebagai tamu, LoginScreen tetap bisa diakses
    kapan saja, bukan dipaksa di awal (lihat bagian "Sign Up & Standar
    Play Store" di TAHAP XXII soal KAPAN login sebaiknya diminta)
  - Firestore TIDAK terjangkau di titik mana pun -> UI TETAP jalan dari cache
    yang sudah tampil sejak TAHAP 1, tanpa dialog galat -- sama disiplin luring
    yang sudah berlaku sepanjang proyek ini sejak `catatPemakaianToken` FASE 28.
    Begitu koneksi kembali, listener yang sudah terpasang otomatis menyusul
    (perilaku bawaan Firestore, bukan kode tambahan yang perlu ditulis manual).
```

⚠️ **Batas waktu.** `FirebaseFirestoreSettings.setPersistenceEnabled(true)`
(bawaan Firestore Android SDK, cache Firestore sendiri di disk) dipasang sejak
FASE 69 supaya "data cache lokal" di langkah pertama BISA berasal dari cache
Firestore sendiri setelah pemakaian pertama, bukan cuma SharedPreferences/Room
lama — dua lapis cache (Firestore bawaan + cache lokal proyek yang sudah ada)
saling melengkapi, bukan saling menggantikan.

⚠️ **Bukan pemeriksaan izin/keamanan** — listener yang dipasang di sini cuma
BACA. Aturan keamanan (FASE 72/78) tetap satu-satunya penjaga sungguhan; kontrak
di atas soal PENGALAMAN PENGGUNA (cepat, tidak nge-blank, luring tetap jalan),
bukan lapis keamanan tambahan.

**Selesai bila:** setiap FASE 74-82 yang disebut di diagram di atas, begitu
selesai dikerjakan, MEMASANG listener-nya ke `initializeAppSession()` sebagai
bagian dari "Selesai bila"-nya sendiri (dicatat eksplisit di FASE masing-masing,
bukan dianggap otomatis) — dan FASE 92 (Disiplin Luring Menyeluruh) adalah
tempat SELURUH rangkaian ini diuji utuh sebagai satu alur, bukan potongan
terpisah.

---

# TAHAP XXII — Autentikasi Nyata (akun lintas-perangkat)

## FASE 71 — Login & register lewat Firebase Auth, bukan Room lagi
Berkas: `AuthRepository.kt`, `KelyraRepository.kt` (`login`, `register`,
`loginWithGoogle`, `changePassword`).

1. `login(email, pass)` → `FirebaseAuth.signInWithEmailAndPassword`. Hapus
   pemakaian `PasswordHasher.verify` di jalur ini (Firebase Auth yang pegang hash,
   BUKAN lagi kode kita — `PasswordHasher.kt` boleh dipensiunkan setelah migrasi
   selesai, ditandai bukan dihapus buru-buru).
2. `register(...)` → `FirebaseAuth.createUserWithEmailAndPassword`, lalu buat
   dokumen `users/{uid}` awal (tiket=2, kristal=0, role="user").
3. `loginWithGoogle` → **SELESAI (2026-09-01)**. Sempat 100% palsu (dikonfirmasi
   2026-09-01: `MainViewModel.loginWithGoogle()` lama membuat email & nama ACAK,
   nol pemanggilan SDK Google sungguhan) — sekarang jalur asli: Credential
   Manager API Android modern (BUKAN `GoogleSignInClient` lama yang deprecated)
   + `GoogleAuthProvider`/Firebase Auth. Prasyarat eksternal (SHA-1 + Google
   sebagai provider sign-in di Firebase Console) sudah dikonfirmasi pemilik &
   dibuktikan lewat `google-services.json` versi kedua — detail lengkap di
   catatan "Susulan Google Sign-In" tepat sebelum FASE 72 di bawah.
4. **UID Firebase Auth MENGGANTIKAN `User.id` buatan sendiri** — seluruh referensi
   `userId` di skema FASE 70 memakai UID ini.

⚠️ Akun demo (`admin`/`adminadmin`, dst. dari `loadFromPreferences`) perlu dibuat
ULANG lewat Firebase Auth Console secara manual, atau lewat skrip sekali-jalan —
tidak bisa "ikut migrasi otomatis" karena password hash lama (PBKDF2 buatan sendiri)
tidak kompatibel dengan hashing internal Firebase Auth.

**STATUS (2026-09-01): SELURUH FASE 71 (poin 1-4) SELESAI ditulis & terkompilasi
— termasuk Google Sign-In nyata, susulan sesudah SHA-1 & provider Google
dikonfirmasi aktif.**

**Susulan Google Sign-In**: SHA-1 dikonfirmasi terdaftar, lalu pemilik mengirim
`google-services.json` VERSI KEDUA (`oauth_client` sekarang berisi 2 entri --
`client_type: 1` dengan `certificate_hash` cocok persis dengan SHA-1 debug, dan
`client_type: 3` = **Web Client ID**, yang sebelumnya kosong). Web Client ID
TIDAK diketik manual di kode -- diverifikasi LANGSUNG dari berkas hasil-generate
plugin `google-services` (`app/build/generated/res/processDebugGoogleServices/
values/values.xml`) sesudah kompilasi, isinya `<string name=
"default_web_client_id">273107913416-ciagoetm2d0hna2np946t6cmocc8utug.
apps.googleusercontent.com</string>` -- cocok persis dengan `client_type: 3` di
JSON, membuktikan plugin benar-benar memprosesnya, bukan cuma ditaruh di kode.
`AuthRepository.signInWithGoogle()` ditulis sebagai `suspend fun` SUNGGUHAN
(bukan dibungkus `runBlocking` seperti login/register -- `CredentialManager`
menampilkan UI, butuh thread utama bebas), memakai Credential Manager (bukan
`GoogleSignInClient` lama). `MainViewModel.loginWithGoogle` sekarang menerima
`Context` Activity dan memanggil lewat `viewModelScope.launch`;
`MainActivity.kt` mengoper `this@MainActivity` (pola sama seperti
`attachBillingContext(this)` yang sudah ada).

- `AuthRepository.kt` ditulis lengkap: `login()`/`register()`/`changePassword()`
  nyata lewat `FirebaseAuth` + dokumen `users/{uid}` Firestore, memetakan galat
  ke Bahasa Indonesia. Sinkron (`Result<User>`, bukan `suspend`), dibungkus
  `runBlocking(Dispatchers.IO)` per fungsi (persis pola Room lama) supaya
  `Tasks.await()` -- yang WAJIB di luar thread utama -- aman dipanggil dan
  seluruh pemanggil lama (`MainViewModel`, layar UI) TIDAK PERLU diubah.
- `KelyraRepository.login/register/changePassword` diganti jadi pembungkus tipis
  yang mendelegasikan ke `AuthRepository`, efek samping lama (currentUser, prefs,
  muat riwayat wallet/konsultasi, refresh misi) dipertahankan apa adanya.
- `loginWithGoogle` **SENGAJA BELUM disentuh** — masih 100% simulasi seperti
  sebelumnya, menunggu jawaban soal SHA-1.
- Kompilasi bersih + regresi penuh nyata dijalankan: **387 tes, 50 kelas, 0
  gagal**, tidak berubah dari sebelumnya (`KelyraRepository`'s logika
  jaringan/uang memang tidak pernah tercakup unit test sejak awal proyek --
  batas yang sudah ada, bukan baru).

⚠️ **BATAS KEJUJURAN PALING PENTING di fase ini**: kompilasi bersih dan regresi
JVM hijau **BUKAN bukti login/daftar sungguhan bekerja**. Sesi ini tidak punya
emulator/perangkat Android nyata untuk benar-benar mencoba menekan tombol
"Daftar"/"Masuk" dan melihat panggilan sampai ke proyek `kelyra-6b434`. **Wajib
dicoba di perangkat/emulator nyata sebelum dianggap benar-benar selesai** --
sama batasnya seperti setiap panggilan API nyata lain sepanjang proyek ini
(Gemini/DeepSeek juga baru terverifikasi setelah dicoba sungguhan, bukan cuma
lolos kompilasi).

⚠️ Akun demo (`admin`/`adminadmin`, dst. dari `loadFromPreferences`) **TIDAK
LAGI bisa dipakai login** lewat jalur baru ini -- akun itu masih ada di Room,
tapi Firebase Auth punya penyimpanan akun sendiri yang terpisah total. Perlu
dibuat ULANG lewat Firebase Auth Console secara manual, atau lewat skrip
sekali-jalan, sebelum bisa dipakai lagi.

## FASE 72 — Peran admin ditegakkan di SERVER, bukan cuma di klien
Berkas: `docs/firestore.rules` (diperluas).

Sekarang `currentUser?.role == "admin"` murni cek klien — siapa pun yang membongkar
APK bisa menulis langsung ke Firestore memakai kredensial akunnya sendiri, melewati
pengecekan itu sepenuhnya.

```
function isAdmin() {
  return request.auth != null &&
    get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == "admin";
}

match /users/{uid} {
  // BUKAN cuma request.auth.uid == uid -- admin WAJIB bisa baca & tulis dokumen
  // MILIK USER LAIN juga (lihat jebakan #1 di bawah), supaya UserManagementAdminSection
  // (mengelola saldo/peran pengguna lain) benar-benar bisa jalan lewat aturan ini,
  // bukan diam-diam mustahil.
  allow read: if request.auth.uid == uid || isAdmin();
  allow write: if (request.auth.uid == uid || isAdmin())
               && (request.resource.data.role == resource.data.role || isAdmin());
               // user biasa TIDAK BOLEH mengubah role-nya sendiri; admin BOLEH
               // mengubah role siapa pun (termasuk menaikkan user lain jadi admin)
}
match /config/{doc} {
  allow read: if true; // seluruh app perlu baca setelan
  allow write: if isAdmin();
}
```
Pola serupa berlaku untuk `dukuns/`, `knowledge/`, `missions/`, `packages/` — baca
publik, tulis cuma `isAdmin()`. **`promoCodes/` beda pola, lihat jebakan #3.**

⚠️ **Jebakan #1 (ditemukan lewat kritik-ulang 2026-09-01) — draf pertama rule ini
SALAH: admin cuma bisa baca/tulis dokumennya SENDIRI, sama seperti user biasa.**
`AdminScreen`'s `UserManagementAdminSection.kt` (sudah ada di kode sekarang, kerja
di atas Room lokal) perlu melihat & mengubah saldo/peran SEMUA pengguna, bukan
cuma akun admin itu sendiri — rule versi pertama diam-diam membuat fitur itu
mustahil begitu pindah ke Firestore. Sudah diperbaiki di atas lewat fungsi
`isAdmin()` yang dipakai ulang, bukan cuma dicek sekali di `config/`.

⚠️ **Jebakan #2**: field `role` di dokumen `users/{uid}` sendiri HARUS dilindungi
dari user BIASA (bukan admin) mempromosikan diri sendiri — baris kondisi `role`
di atas tetap wajib ada untuk kasus non-admin, cuma sekarang admin dikecualikan
dari batasan itu (karena admin MEMANG boleh mengubah role orang lain, itu tujuan
`UserManagementAdminSection`).

⚠️ **Jebakan #3 — bootstrap admin PERTAMA, belum ada jawabannya sebelum ini
ditulis eksplisit.** Aturan `isAdmin()` di atas circular kalau BELUM ADA admin
sama sekali: butuh admin untuk mengangkat admin. Jalan keluarnya BUKAN kode —
admin pertama diset **manual** lewat Firebase Console (tab Firestore Database →
buka dokumen `users/{uid}` akun pertama Anda sendiri → ubah field `role` jadi
`"admin"` langsung di situ) atau lewat Firebase Admin SDK (skrip Node.js
sekali-jalan, py Anda konfirmasi FASE 76's cara seed knowledge) — KEDUANYA
memakai kredensial pemilik proyek yang melewati Firestore Rules sepenuhnya
(itu memang bagaimana Console/Admin SDK dirancang bekerja). Dicatat eksplisit
di sini supaya tidak jadi jebakan tersembunyi saat FASE 71-72 selesai dan
ternyata TIDAK ADA satu pun akun admin yang bisa dipakai.

⚠️ **Jebakan #4 — `promoCodes/` TIDAK BOLEH memakai pola baca-publik yang sama.**
Kalau `allow read: if true` (pola FASE 74-77) dipakai apa adanya di sini, SIAPA
PUN bisa membuka koleksi ini dan membaca/mendaftar SELURUH kode promo yang ada —
termasuk kode yang belum resmi diumumkan atau kode uji internal admin — lalu
memakainya sebelum waktunya. Aturan yang benar: `allow get: if true` (boleh
menanyakan "apakah kode X ada dan aktif", cara app sungguhan memvalidasi kode
yang DIKETAHUI pengguna) TAPI **`allow list: if isAdmin()`** (cuma admin boleh
melihat/mengunduh SELURUH daftar kode sekaligus). Firestore membedakan `get`
(satu dokumen, tahu ID-nya) dari `list` (menjelajah seluruh koleksi) sebagai dua
izin terpisah — pola FASE 74-77 yang lain (`config`, `dukuns`, `knowledge`,
`missions`, `packages`) memang sengaja boleh di-`list` bebas (isinya publik by
design), promoCodes yang beda.

**SELESAI (2026-09-01) — diuji NYATA lewat Firebase Emulator Suite, bukan cuma
dicatat sebagai batas.** Node.js/npm/Java ternyata tersedia di lingkungan sesi
ini (dicek langsung, bukan diasumsikan) — jadi verifikasi paling kuat yang
ditulis di draf ini SEBAGAI KEMUNGKINAN, benar-benar dijalankan:

- `firebase-tests/` (folder baru, di luar `app/` — Node.js, bukan Kotlin):
  `firebase.json`, `package.json` (`@firebase/rules-unit-testing` +
  `firebase` SDK), `rules.test.mjs` (17 kasus uji: keempat jebakan di atas +
  pemeriksaan `data_sekunder_cache` wajib login + `config/` baca-publik/tulis-
  admin).
- Skema pengujian: `withSecurityRulesDisabled()` men-seed 1 admin + 2 user
  biasa + 1 kode promo (persis situasi Jebakan #3 -- bootstrap admin lewat
  kredensial yang melewati rules, disimulasikan nyata), lalu tiap kasus uji
  memakai konteks admin/user-biasa/tamu yang SUNGGUH tunduk pada
  `docs/firestore.rules` yang sama persis dengan yang akan ditempel ke Console
  (`npm run pretest` menyalinnya otomatis, bukan disalin manual & bisa basi).
- **Hasil: `npx firebase-tools emulators:exec --only firestore "node
  rules.test.mjs"` → 17/17 tes lolos**, mencakup semua 4 jebakan (admin
  lintas-user BERHASIL, user biasa lintas-user GAGAL, promosi-diri GAGAL,
  `list` promoCodes non-admin GAGAL tapi `get` satu kode oleh tamu BERHASIL)
  plus cache wajib login.

Cara menjalankan ulang kapan pun `docs/firestore.rules` berubah:
```bash
cd firebase-tests && npm install && npm test
```

⚠️ Ini menguji LOGIKA aturan lewat emulator LOKAL — bukan bukti aturan ini
sudah ditempel & di-Publish ke proyek `kelyra-6b434` yang sungguhan di Firebase
Console. Itu tetap langkah manual terpisah yang cuma bisa Anda lakukan
(salin isi `docs/firestore.rules` → Console → tab Rules → Publish).

## FASE 73 — Sign Up & Standar Play Store

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi** — detail per-poin dan
batas kejujuran di bagian "Selesai bila" di akhir fase ini.

Pertanyaan pemilik: *"kita akan mulai dari awal experience user saat masuk. sign
up. auth dulu sudah pernah dibuat, bagaimana cara agar proses itu bisa sesuai
standar playstore?"* — diriset dari kebijakan & dokumentasi resmi Google
(dicek 2026-09-01, bukan dikarang), bukan cuma teknis FASE 71-72 di atas, tapi
KEBIJAKAN yang bisa membuat app ditolak/diturunkan dari Play Store kalau
dilanggar.

### 1. Penghapusan akun — WAJIB, dua jalur sekaligus (bukan pilih salah satu)
Dikonfirmasi dari kebijakan resmi Google Play (`support.google.com/googleplay/
android-developer`, topik penghapusan akun): app yang mengizinkan pembuatan akun
**WAJIB** menyediakan **KEDUA** jalur ini, bukan cukup salah satu:
1. **Jalur dalam-aplikasi** — tombol/menu yang menonjol (bukan tersembunyi
   berlapis-lapis), lazimnya di Pengaturan Akun, yang benar-benar menghapus akun
   Firebase Auth DAN seluruh data terkait di Firestore (`users/{uid}` dan semua
   subkoleksinya) — bukan cuma "logout" atau menonaktifkan.
2. **Jalur web** — halaman publik (di luar aplikasi, bisa diakses tanpa install
   app) tempat pengguna meminta penghapusan akun+data, untuk pengguna yang sudah
   uninstall atau tidak bisa akses aplikasinya lagi. Halaman ini WAJIB
   menyebutkan nama app/pengembang, dan jalurnya harus mudah ditemukan di
   halaman itu (bukan disembunyikan).
3. Status penghapusan (dan praktik retensi data terkait) WAJIB diisi jujur di
   formulir **Data Safety** Play Console — ini yang menentukan lencana
   "Data deletion" muncul di listing Play Store app ini.

⚠️ **Ini kebijakan BERLAKU dengan tenggat, bukan saran opsional** — kegagalan
memenuhi berisiko app diturunkan dari Play Store. Wajib masuk rencana sebelum
rilis publik, bukan "nanti kalau sempat".

**Desain teknis — SELESAI, dengan satu penyesuaian sadar dari draf awal:** draf
ini semula menyebut "Firestore: hapus subkoleksi lewat Cloud Function". Karena
Cloud Functions (TAHAP XXVI) sengaja ditunda ke akhir rencana, `AuthRepository.
deleteAccount()` yang ditulis SEKARANG melakukannya lewat penghapusan
subkoleksi CLIENT-SIDE (query seluruh dokumen tiap subkoleksi
`consultations`/`chatMessages`/`walletTransactions`/`paymentOrders`, hapus lewat
`WriteBatch` dipecah 400 dokumen per batch), baru dokumen `users/{uid}`, baru
`FirebaseAuth`'s `user.delete()` PALING TERAKHIR — urutan ini disengaja (lihat
doc comment fungsi itu sendiri): kalau langkah Auth gagal (butuh re-login "baru",
kebijakan SDK bawaan, ditangani lewat `FirebaseAuthRecentLoginRequiredException`),
Firestore-nya sudah bersih duluan, bukan sebaliknya (yang akan meninggalkan data
Firestore yatim tanpa cara membersihkannya). **Bukan atomik sepenuhnya** — tiga
panggilan terpisah dari klien, bukan satu transaksi server; dicatat jujur sebagai
batas, cara benar-benar atomik tetap Cloud Function nanti.

`docs/firestore.rules` (`paymentOrders` subkoleksi) ditambah `allow delete` untuk
pemilik akun sendiri — sebelumnya cuma `read`/`create`/`update` (sengaja, supaya
klien tidak bisa menandai order "SUKSES" sendiri), tapi itu juga diam-diam
membuat order lama TIDAK BISA PERNAH dihapus lewat jalur mana pun. Diverifikasi
lewat Firebase Emulator Suite (2 kasus uji baru: pemilik BOLEH hapus order
miliknya, user lain DILARANG) — `firebase-tests/rules.test.mjs`, **20/20 tes
lolos** (naik dari 17/17 FASE 72).

Halaman web: `docs/web/account-deletion.html` — statis, tanpa dependensi
eksternal, aman dihost lewat Firebase Hosting (proyek `kelyra-6b434` yang sama).
Jalur permintaannya lewat email (`mailto:`), BUKAN formulir aktif — kebijakan
Google Play mengizinkan proses berbasis email selama jelas & bisa
ditindaklanjuti; formulir self-service yang benar-benar mengeksekusi hapus dari
sisi server tetap butuh Cloud Function. **BELUM DI-DEPLOY** (sengaja — men-deploy
konten publik lewat Firebase Hosting perlu izin eksplisit Anda dulu) dan berisi
DUA placeholder (`[ALAMAT_EMAIL_DUKUNGAN]`, `[NAMA_PENGEMBANG]`) yang wajib diisi
sebelum deploy — lihat komentar di berkas itu sendiri untuk langkah lengkapnya.

### 2. Google Sign-In — konfirmasi ulang FASE 71 sudah memakai standar TERKINI
Dikonfirmasi dari dokumentasi resmi Android (`developer.android.com/identity`):
`GoogleSignInClient`/API "Google Sign-In for Android" lama **sudah usang, akan
dihapus dari SDK Google Play services** — FASE 71 di atas SUDAH benar mengarah
ke **Credential Manager API** (mendukung passkey, password, DAN Sign-in with
Google dalam satu lembar bawah terpadu) sebagai gantinya, bukan API lama. Tidak
ada perubahan tambahan diperlukan di sini, cuma penegasan supaya FASE 71 tidak
diam-diam mundur ke API lama saat implementasi.

### 3. Kebijakan lain yang relevan langsung ke alur sign-up (sudah ada fondasinya)
- **Kebijakan Privasi** — WAJIB tertaut di listing Play Console DAN bisa diakses
  dari dalam app. `PrivacyPolicyScreen.kt` **sudah ada** — tinggal pastikan
  tautannya juga didaftarkan di Play Console App Content, bukan cuma di dalam app.
- **Persetujuan (consent)** — parameter `agree: Boolean` di `register()` **sudah
  ada** sejak awal proyek, tinggal dipastikan benar-benar menyimpan bukti
  persetujuan (timestamp), bukan cuma boolean sesaat.
- **Verifikasi email** — `googleRequireEmailVerification` **sudah jadi field**
  di `PaymentGatewaySettings` sejak awal, belum tersambung ke jalur mana pun.
  Firebase Auth punya `sendEmailVerification()` bawaan — tinggal disambungkan
  kalau setelan ini aktif.
- **Jangan paksa sign-up di awal** — sudah tercermin di kontrak FASE 70 (langkah
  TAHAP 3 SINKRONISASI): pengguna tamu tetap bisa memakai app, LoginScreen
  diakses saat dibutuhkan (mis. saat mau menyimpan riwayat lintas-perangkat),
  bukan gerbang wajib di layar pertama — praktik yang Google sendiri anjurkan
  (menaikkan retensi, bukan cuma soal kebijakan).

**Selesai bila (SELESAI 2026-09-02, dengan batas kejujuran yang sama seperti
FASE 71):**
- Tombol "Hapus Akun" ada di `ProfileScreen` (dipisah visual, warna redup, di
  bawah "Keluar") → `DeleteAccountDialog.kt` (baru, wajib ketik "HAPUS" untuk
  konfirmasi — aksi ireversibel) → `MainViewModel.deleteAccount()` →
  `KelyraRepository.deleteAccount()` → `AuthRepository.deleteAccount()` yang
  benar-benar menghapus Firestore (subkoleksi + dokumen profil) DAN akun
  Firebase Auth, bukan cuma `logout()`.
- `agree` tersambung nyata: `consentAgreedAt` (Firestore `serverTimestamp()`,
  bukan jam klien) disimpan ke `users/{uid}` saat `register()`.
- Verifikasi email tersambung nyata: `googleRequireEmailVerification` dari
  `config/global` dioper ke `AuthRepository.register()`, memanggil
  `sendEmailVerification()` kalau aktif (gagal kirim TIDAK membatalkan
  pendaftaran, dicoba-lewati saja).
- Halaman web hapus-akun ada (`docs/web/account-deletion.html`, belum
  di-deploy) & `PaymentGatewaySettings.accountDeletionWebUrl` (field baru)
  siap ditaut ke Play Console App Content begitu URL sungguhan ada.
- Kompilasi bersih + regresi penuh nyata dijalankan: **387 tes, 50 kelas, 0
  gagal**, tidak berubah (tidak ada fungsi baru di sini yang masuk cakupan
  unit test JVM yang sudah ada — semuanya panggilan Firebase nyata, sama
  batasnya seperti `AuthRepository.login/register/signInWithGoogle` di FASE 71,
  bukan cakupan baru yang tertinggal).
- Firestore Rules (perubahan `paymentOrders`) diverifikasi lewat Firebase
  Emulator Suite: **20/20 tes lolos** (17 lama + 2 baru untuk `allow delete`).

⚠️ **Sengaja TIDAK membuat `Fase73PlayStoreComplianceTest.kt`** seperti draf
awal fase ini menyebut — nama file itu tersirat tes UI/instrumented ("tombol
ada & memanggil fungsi yang benar"), sementara proyek ini tidak punya
infrastruktur instrumented test Android sama sekali, dan JVM unit test murni
tidak bisa menjalankan `FirebaseAuth`/`CredentialManager` sungguhan. Menulis
tes yang seolah memverifikasi ini di JVM akan MENYESATKAN, bukan jujur — lebih
konsisten mengikuti batas yang sudah berlaku sejak FASE 71 (perangkat/emulator
Android nyata WAJIB dicoba sebelum dianggap benar-benar selesai) daripada
memaksakan nama fase di rencana.

---

# TAHAP XXIII — Setelan & Konten Admin di Backend

## FASE 74 — `PaymentGatewaySettings` pindah ke `config/global`, real-time

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.**

Berkas: `KelyraRepository.kt` (`_paymentSettings`, `updatePaymentSettings`,
`attachRemoteConfigListener` baru, `tulisPaymentSettingsKeFirestore` baru,
`redaksiKredensialUntukFirestore` baru).

1. **SELESAI** — `attachRemoteConfigListener()` (`addSnapshotListener` pada
   `config/global`) dipasang sekali dari `loadFromPreferences()`, TEPAT SESUDAH
   cache lokal (SharedPreferences) selesai dimuat — persis urutan TAHAP 1→3
   kontrak buka-app (FASE 70). Begitu admin ubah dari HP mana pun, SEMUA HP
   yang online menerima dalam hitungan detik, PERSIS menjawab pertanyaan awal
   Anda.
2. **SELESAI** — `updatePaymentSettings()` sekarang menulis ke `config/global`
   lewat `tulisPaymentSettingsKeFirestore()` (fire-and-forget, `.set()` bukan
   `Tasks.await()`, aman dipanggil langsung dari thread UI persis seperti
   pemanggil lama). `saveToPreferences()` (poin 3) TETAP dipanggil di baris yang
   sama.
3. **SELESAI** — SharedPreferences terenkripsi tetap dipertahankan sebagai cache
   offline, turun peran dari "sumber kebenaran" jadi "cadangan luring" — tidak
   satu baris pun `saveToPreferences()`/`loadFromPreferences()` yang berubah.

⚠️ **Ditemukan & diperbaiki SEBELUM sempat terkirim, selama implementasi —
bukan cuma `geminiApiKey`/`deepseekApiKey`.** Draf fase ini cuma menyebut dua
field itu, tapi `config/global` bersifat `allow read: if true` (publik, bahkan
tanpa login) — mengirim `PaymentGatewaySettings` APA ADANYA ke sana akan ikut
membocorkan SEMUA field berbentuk kredensial ke siapa pun, dan
**`midtransServerKey` khususnya BUKAN dekoratif** (beda dari kedua kunci AI) —
`MidtransApiClient` sungguh memakainya menandatangani panggilan API Midtrans
NYATA (lihat audit "susulan 2026-09-01"). Diperbaiki lewat
`redaksiKredensialUntukFirestore()` (mengosongkan `geminiApiKey`,
`deepseekApiKey`, `googleClientSecret`, `midtransServerKey`, `smtpApiKey`,
`fcmServerKey`, `imageUploadApiKey` sebelum ditulis) + sisi baca
`attachRemoteConfigListener()` mempertahankan nilai LOKAL untuk field-field itu
(TIDAK ditimpa string kosong dari dokumen jauh) — supaya admin yang baru saja
menyimpan kredensial asli di HP-nya sendiri tidak melihatnya lenyap begitu
listener menerima gema dari Firestore.

⚠️ **Implikasi nyata dari perbaikan di atas, belum ada solusinya di fase ini
— dicatat, bukan diselesaikan diam-diam:** karena field kredensial SENGAJA
tidak pernah lewat Firestore, admin yang mengisi `midtransServerKey` (dkk) di
SATU HP TIDAK akan melihatnya tersinkron ke HP admin lain — beda dari seluruh
field lain di `PaymentGatewaySettings` yang sekarang benar-benar real-time
lintas-perangkat. Menyamakan kredensial lintas-perangkat dengan aman butuh
mekanisme terpisah (mis. Cloud Functions + Secret Manager, bukan dokumen
Firestore biasa) — di luar cakupan FASE 74, dicatat sebagai batas sadar.

**Selesai bila:** perubahan `aiProviderAktif` dari satu sesi admin (disimulasikan)
terlihat oleh sesi klien lain dalam tes terintegrasi. **Belum dijalankan** —
per arahan pemilik 2026-09-02 ("keep daftar tes untuk running nanti"), daftar
tes berikut DITUNDA dijalankan sampai diminta, bukan dilewati permanen:
- Regresi JVM penuh (`./gradlew.bat testDebugUnitTest`) — belum dijalankan
  sejak FASE 74 mulai diimplementasikan (compile-only sejauh ini).
- Tes integrasi real-time `config/global` (satu sesi admin simulasi menulis,
  sesi klien lain melihat perubahan) — belum ditulis maupun dijalankan.
- Verifikasi manual di perangkat/emulator nyata (standing limitation sejak
  FASE 71, belum berubah).

## FASE 75 — Katalog dukun pindah ke Firestore

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.**

Berkas: `KelyraRepository.kt` (`_dukuns`, `addDukun`/`updateDukun`/`deleteDukun`/
`resetDukunsToDefault`, `attachDukunsListener` baru, `tulisDukunKeFirestore`
baru, `semaiDukunsKeFirestoreJikaKosong` baru).

Pola identik FASE 74: listener real-time (`attachDukunsListener`, dipasang dari
`loadFromPreferences` bersama `attachRemoteConfigListener`) menjadikan koleksi
`dukuns/{dukunId}` sumber kebenaran begitu terisi. Logika merge canonical-vs-
tersimpan yang sudah ada di `loadFromPreferences` **SENGAJA TIDAK disentuh** —
tetap berfungsi persis seperti sebelumnya sebagai cache/fallback luring
(dipakai sebelum listener sempat menjawab, atau saat Firestore tidak
terjangkau), bukan digantikan/dihapus — sesuai instruksi baku "jangan ubah
kondisi saat ini, tambahkan/sisipkan." `Dukun` (beda dari `PaymentGatewaySettings`
di FASE 74) tidak punya field kredensial sama sekali — semua isinya memang
untuk ditampilkan/dikonfigurasi publik — jadi TIDAK butuh redaksi apa pun,
dikirim apa adanya.

⚠️ **Jebakan bootstrap nyata, ditemukan & dicegah sebelum sempat jadi bug**:
proyek `kelyra-6b434` yang sungguhan belum pernah punya satu dokumen pun di
koleksi `dukuns`. Kalau listener menimpa `_dukuns.value` dengan hasil KOSONG
begitu saja saat koleksi memang kosong, app kehilangan seluruh 7 dukun sampai
diisi ulang manual. Dua pengaman ditulis: (1) hasil remote KOSONG tidak pernah
dipakai menimpa state lokal; (2) begitu terdeteksi kosong, koleksi itu
DISEMAI SEKALI dari `_dukuns.value` yang sudah dimuat (canonical + kustomisasi
lokal yang mungkin ada, BUKAN `initialDukuns()` polos) lewat `WriteBatch` — jadi
proyek Firestore yang sungguhan otomatis dapat data nyata begitu app pertama
kali dibuka pasca-fase ini, tidak perlu migrasi manual terpisah.

**Selesai bila:** perubahan katalog (harga/urutan/aktif-nonaktif dukun) dari
satu sesi admin terlihat oleh sesi klien lain. **Belum dijalankan** — masuk
daftar tes tertunda yang sama seperti FASE 74 (lihat catatan di sana), bukan
dilewati.

## FASE 76 — Basis pengetahuan Primbon pindah ke Firestore

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.**

Berkas: `KelyraRepository.kt` (`_knowledgeUnits`,
`addKnowledgeUnit`/`updateKnowledgeUnit`/`deleteKnowledgeUnit`/
`toggleKnowledgeUnitActive`/`resetKnowledgeUnitsToDefault`,
`attachKnowledgeListener` baru, `tulisKnowledgeUnitKeFirestore` baru,
`semaiKnowledgeKeFirestoreJikaKosong` baru).

**Ini permintaan eksplisit Anda.** Pola identik FASE 75 (dukuns) diterapkan apa
adanya, termasuk pengaman bootstrap-kosong yang sama (remote kosong tidak
pernah menimpa lokal, disemai sekali dari data lokal begitu terdeteksi kosong).
`DefaultKnowledgeStore` (kode) TETAP jadi data seed awal, sekarang lewat
mekanisme auto-seed-jika-kosong yang sama seperti FASE 75, BUKAN dibaca dari
kode Kotlin lagi sebagai fallback permanen setelah koleksi Firestore terisi
sekali.

⚠️ **Ukuran dicek dulu (bukan diasumsikan)**, sesuai peringatan draf fase ini:
`DefaultKnowledgeStore` **cuma berisi 29 entitas** (dihitung langsung dari
berkas), BUKAN "ratusan/308" seperti angka leksikon wuku/pancasuda dari sesi
sebelumnya (subsistem berbeda, jangan tertukar) — jauh di bawah batas 500
operasi per `WriteBatch`. Karena itu skrip migrasi Node.js/Admin SDK terpisah
yang draf awal pertimbangkan **TIDAK diperlukan** — pola client-side
auto-seed-jika-kosong yang sama seperti FASE 75 sudah cukup & lebih sederhana
(tidak perlu dependensi/proses tambahan di luar app).

**Selesai bila:** perubahan basis pengetahuan dari satu sesi admin terlihat
oleh sesi klien lain. **Belum dijalankan** — masuk daftar tes tertunda yang
sama seperti FASE 74-75.

## FASE 77 — Misi & paket wallet: pertama kalinya benar-benar persisten

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.**

Berkas: `KelyraRepository.kt` (`_missions`, `_missionCatalog` baru, `_packages`,
`refreshMissionsForUser`, `resetPackagesToDefault`, `attachPackagesListener`/
`attachMissionsListener` baru + pasangan tulis/semai masing-masing).

Bukan migrasi — ini **perbaikan bug nyata** yang ditemukan lewat audit di atas:
sekarang, admin yang "mengubah" misi/paket cuma mengubah `MutableStateFlow` di
memori, hilang begitu app di-restart. Pindah ke Firestore SEKALIGUS jadi
persistensi pertama yang pernah ada untuk dua hal ini.

⚠️ **Diperiksa dulu sebelum menulis kode, sesuai disiplin sesi ini — TIDAK ada
fungsi `addMission`/`updateMission`/`deleteMission`/`addPackage`/`updatePackage`/
`deletePackage` di mana pun di proyek ini** (dicek lewat grep whole-project,
nol hasil) — draf fase ini menyiratkan "admin mengubah misi/paket" seolah jalur
edit sudah ada, padahal cuma `resetPackagesToDefault()` yang benar-benar
menjadi aksi admin nyata untuk keduanya. FASE 77 diselesaikan APA ADANYA sesuai
cakupan sebenarnya: katalog jadi persisten + tersinkron Firestore (matching
skema `missions/{missionId}`/`packages/{packageId}`) lewat pola identik FASE
75-76 (listener + tulis + semai-sekali-kalau-kosong). **Sengaja TIDAK
menambahkan fungsi CRUD admin baru** yang tidak dipanggil UI mana pun — itu
scope creep di luar "bikin yang sudah ada jadi persisten", bukan permintaan
fase ini. Kalau admin edit UI untuk misi/paket memang diinginkan, itu kerja
terpisah (fase baru) yang eksplisit perlu diminta.

⚠️ **Jebakan nyata khusus `Mission`, ditemukan sebelum sempat jadi bug**:
beda dari `Dukun`/`KnowledgeUnit`, `Mission.completed` BUKAN bagian katalog —
itu status "sudah diklaim ATAU BELUM" milik **satu pengguna tertentu**
(`refreshMissionsForUser()` menghitungnya dari `prefs` lokal per `userId`,
tidak diubah fase ini). Kalau `_missions` (StateFlow yang sudah tercampur
katalog+status-klaim) disinkron mentah-mentah ke dokumen `missions/{id}`
BERSAMA, status "sudah diklaim" SATU pengguna akan bocor jadi terlihat oleh
SEMUA pengguna lewat dokumen bersama itu. Diperbaiki dengan memisahkan
`_missionCatalog` (murni katalog, `completed` dipatok `false` di setiap
tulis/baca Firestore) dari `_missions` (view per-sesi, tetap dihitung dari
`_missionCatalog` + `prefs` seperti sebelumnya, tidak berubah logikanya sama
sekali).

⚠️ **Bug urutan tampil, ditemukan & diperbaiki sebelum sempat terlihat
pengguna**: `packageId` (`"promo3"/"starter5"/"value15"/"popular40"`, murah→
mahal) dan `missionId` (`"share"/"weekly"/"ritual"`) TIDAK alfabetis dalam
urutan tampil yang dimaksud, dan Firestore TIDAK menjamin urutan dokumen
sebuah koleksi mengikuti urutan penulisan tanpa `.orderBy()` eksplisit — begitu
katalog ini disinkron, paket/misi bisa tampil dalam urutan acak/salah
(mis. "popular40" duluan, sebelum "promo3"). Diperbaiki dengan menambah field
`sortOrder: Int = 0` (aditif, default aman) ke `PackageDef` dan `Mission`,
diisi eksplisit sesuai urutan asli di `initialPackages()`/`initialMissions()`,
dan kedua listener mengurutkan hasil Firestore dengan `.sortedBy { it.sortOrder }`
— pola persis sama yang sudah dipakai `Dukun.sortOrder` sejak awal proyek.

⚠️ **Batas yang sadar ditinggalkan, bukan diselesaikan diam-diam**: status
klaim misi (`kelyra_last_share_month_*`, dst.) **masih murni lokal per
perangkat** — klaim misi mingguan di HP A tidak akan terlihat sebagai sudah
diklaim di HP B milik pengguna yang sama. Ini celah cross-device yang nyata,
tapi di luar cakupan literal FASE 77 (yang cuma soal KATALOG) — masuk kandidat
kerja TAHAP XXIV (data milik pengguna) kalau diminta nanti, dicatat di sini
supaya tidak dianggap "sudah beres" oleh FASE 77.

⚠️ **Catatan bersama FASE 74-77, ditemukan sambil mengimplementasikan mekanisme
semai-jika-kosong**: keempat fungsi `semaiXKeFirestoreJikaKosong()` dipanggil
OTOMATIS dari `loadFromPreferences()` — SIAPA PUN yang membuka app (termasuk
tamu belum login) memicu percobaan itu kalau koleksinya masih kosong. Tapi
aturan keamanan (FASE 72/78 di bawah) mewajibkan `isAdmin()` untuk menulis ke
`config`/`dukuns`/`knowledge`/`missions`/`packages` — jadi percobaan semai dari
pengguna biasa/tamu akan GAGAL dengan permission-denied (ditangkap
`.addOnFailureListener`, dicatat ke log, guard direset supaya dicoba lagi lain
kali), bukan celah keamanan (rules tetap yang memutuskan, bukan kode klien).
Konsekuensinya: koleksi baru benar-benar tersemai begitu **admin** (bukan
sembarang pengguna) membuka app pertama kali pasca-fase ini. **Bukan app rusak
buat tamu sementara itu** — `_dukuns`/`_knowledgeUnits`/`_packages`/
`_missionCatalog` semua tetap mulai dari nilai bawaan lokal (`initialDukuns()`
dst.) sampai listener menerima hasil non-kosong, jadi pengalaman tamu sebelum
Firestore tersemai IDENTIK dengan sebelum FASE 74-77 — cuma belum lintas-
perangkat, bukan kosong/error.

## FASE 78 — Kunci aturan keamanan seluruh koleksi FASE 74-77

**STATUS (2026-09-02): SUDAH TERPENUHI sejak FASE 72** — bukan pekerjaan baru.

Berkas: `docs/firestore.rules`.

Terapkan pola `allow read: if true; allow write: if isAdmin()` (dari FASE 72)
secara seragam ke `config/`, `dukuns/`, `knowledge/`, `missions/`, `packages/`.
`promoCodes/` **TIDAK** ikut pola seragam ini — pakai pola `get`/`list` terpisah
yang sudah ditulis di FASE 72 Jebakan #4 (cegah enumerasi kode belum rilis).

Diverifikasi ulang (2026-09-02) langsung dari `docs/firestore.rules`: kelima
koleksi itu **sudah** memakai pola `allow read: if true; allow write: if
isAdmin();` persis seperti yang diminta fase ini — ditulis lebih dulu di FASE
72 sebagai bagian dari "aturan keamanan LENGKAP" (bukan cuma draf sebagian),
sebelum FASE 74-77 (kode Kotlin yang benar-benar memakainya) ada. Tidak ada
perubahan `docs/firestore.rules` yang diperlukan di fase ini — **nol baris
diubah**, murni verifikasi bahwa yang sudah ada memang cocok.

**Selesai bila (FASE 74-78 sekaligus):** regresi wajib proyek diperluas mencakup
"Firestore mati saat baca setelan/katalog/knowledge → aplikasi tetap jalan pakai
cache SharedPreferences terakhir", sama disiplinnya seperti pola luring yang sudah
berlaku di seluruh proyek ini sejak awal. **Belum dijalankan** — masuk daftar
tes tertunda (lihat FASE 74). Kompilasi bersih untuk seluruh FASE 74-77 sudah
diverifikasi nyata setiap fase (lihat status masing-masing di atas); FASE 78
sendiri tidak mengubah kode sama sekali jadi tidak butuh kompilasi ulang.
**TAHAP XXIII (FASE 74-78) sekarang SELESAI seluruhnya.**

---

# TAHAP XXIV — Data Milik Pengguna, Lintas Perangkat

## FASE 79 — Riwayat bacaan (`consultations`) pindah ke `users/{uid}/consultations`

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.**

Berkas: `KelyraRepository.kt` (`performConsultation`, `login`/`register`/
`loginWithGoogle`/`logout`/`deleteAccount`, `loadFromPreferences`,
`tulisConsultationKeFirestore`/`attachConsultationsListener`/
`detachConsultationsListener` baru), `AuthRepository.kt`
(`pulihkanSesiTersimpan` baru).

Tulis SETIAP bacaan baru ke Firestore DAN Room sekaligus (Room = cache
cepat+luring, Firestore = sumber kebenaran lintas-perangkat) — **SELESAI**,
`performConsultation()` sekarang memanggil `tulisConsultationKeFirestore()`
terpisah dari blok Room (galat satu sisi tidak menggagalkan sisi lain). Baca:
Firestore dulu kalau online, jatuh ke Room kalau tidak — **SELESAI** lewat
`attachConsultationsListener(userId)`, dipasang di SETIAP jalur yang mengisi
`_currentUser.value` (login, register, loginWithGoogle, pemulihan sesi saat
boot — lihat temuan besar di bawah), dilepas (`detachConsultationsListener()`)
di `logout()`/`deleteAccount()` — WAJIB dilepas, beda dari listener FASE 74-77
yang hidup seumur app: listener konsultasi ini milik SATU pengguna, kalau
tidak dilepas saat ganti akun, gema dari akun LAMA bisa menimpa data akun BARU.

⚠️ **TEMUAN BESAR, di luar cakupan literal fase ini tapi diperbaiki di sini
karena satu keluarga masalah — "sesi login tidak pernah benar-benar
dipulihkan sejak FASE 71":** Ditemukan sambil menelusuri kode untuk fase ini
(bukan dicari sengaja). Sejak FASE 71 memindahkan login/register dari Room ke
Firebase Auth, jalur "pulihkan sesi saat app dibuka ulang" di
`loadFromPreferences()` **TIDAK PERNAH diperbarui** — ia cuma mencari
`kelyra_active_user_id` di tabel `UserEntity` Room, yang **SELALU kosong**
untuk akun Firebase Auth (UID-nya beda format total dari ID Room lama
`"u_xxxxx"`). Akibat nyata: **siapa pun yang login lewat email/password atau
Google (yaitu SEMUA orang sejak FASE 71) terlihat logout lagi setiap app
ditutup lalu dibuka ulang**, padahal Firebase Auth SDK sebenarnya sudah
menyimpan sesi itu sendiri secara otomatis di disk — cuma tidak pernah
dicek/dipakai. Ini regresi paling terlihat dari SELURUH pekerjaan TAHAP XXI-
XXIII (compile & lolos regresi berkali-kali, tapi pengalaman "tetap masuk"
yang paling dasar diam-diam rusak sejak FASE 71).

**Diperbaiki**: `AuthRepository.pulihkanSesiTersimpan(currentLanguage): User?`
(baru) memeriksa `firebaseAuth.currentUser` dan membaca ulang profil dari
`users/{uid}` kalau ada sesi tersimpan. `loadFromPreferences()` sekarang
mencoba jalur ini **LEBIH DULU** saat app dibuka; jalur Room lama (`getUserByIdDirect`)
diturunkan jadi jalur MUNDUR khusus akun demo lama yang belum pernah lewat
Firebase Auth sama sekali (belum bermigrasi, FASE 91), bukan lagi jalur utama.

**Selesai bila:** bacaan baru muncul di dokumen `users/{uid}/consultations/{id}`
DAN tabel Room; sesi Firebase Auth pulih otomatis setelah app ditutup-buka
tanpa perlu login ulang. **Belum dijalankan** — masuk daftar tes tertunda
(regresi JVM penuh + verifikasi manual perangkat nyata, termasuk KHUSUS
mengetes ulang alur tutup-buka app yang selama ini diam-diam rusak).

## FASE 80 — Chat lanjutan pindah ke `users/{uid}/chatMessages`

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.**

Berkas: `KelyraRepository.kt` (`sendFollowupMessage`, `loadUserConsultationsFromDb`,
`login`/`register`/`loginWithGoogle`/`logout`/`deleteAccount`,
`tulisChatMessageKeFirestore`/`attachChatMessagesListener`/
`detachChatMessagesListener`/`muatChatHistoriesDariDb` baru), `Models.kt`
(`ChatMessage.timestamp` baru), `Entities.kt` (`ChatMessageEntity.toChatMessage()`).

Pola identik FASE 79 (koleksi RATA `users/{uid}/chatMessages/{id}` per skema
FASE 70, satu field JSON per dokumen, listener per-pengguna WAJIB dilepas saat
ganti akun) — hasilnya dikelompokkan ulang per `consultationId` jadi `Map`
(bentuk `_chatHistories`), bukan `List` rata seperti consultations.

⚠️ **Celah "T2" nyata KEDUA ditemukan sambil mengerjakan fase ini** (pola
persis yang sudah dicatat sebagai jebakan berulang proyek ini — data
tersimpan tapi tidak pernah dibaca balik): `ChatMessageEntity` sudah lama
ditulis ke Room (ada komentar "BUG FIXED HERE" dari sesi sebelumnya di atas
`sendFollowupMessage` yang menambahkan penulisannya), tapi **tidak ada satu
pun pemanggil `getChatMessagesDirect()`/`getChatMessages()` di seluruh
`KelyraRepository.kt`** sebelum fase ini — riwayat chat lanjutan yang sudah
tersimpan di Room TIDAK PERNAH dibaca balik ke `_chatHistories`, jadi hilang
dari layar (walau tetap ada di database) setiap app di-restart. Ditutup lewat
`muatChatHistoriesDariDb()` — dipanggil dari DALAM coroutine
`loadUserConsultationsFromDb` yang sudah ada (BUKAN coroutine terpisah, supaya
urutan terjamin: fungsi ini butuh `_consultations.value` yang sudah terisi
untuk tahu ID konsultasi mana yang perlu ditanya ke Room) sebagai cadangan
luring, sebelum `attachChatMessagesListener` (Firestore) sempat menjawab.

⚠️ **Bug urutan pesan, ditemukan & diperbaiki sebelum sempat aktif**:
`ChatMessage.createdAt` cuma `"HH:mm"` (TANPA tanggal) — aman untuk tampilan
satu sesi chat yang sedang berjalan (append berurutan di memori), tapi TIDAK
aman dipakai mengurutkan pesan lintas hari/sesi setelah dimuat ulang dari
penyimpanan — masalah yang sebelumnya LATEN (tidak pernah termanifestasi
karena tidak ada jalur muat-ulang sama sekali sampai fase ini). Diperbaiki
dengan menambah `timestamp: Long` (aditif) ke `ChatMessage` — `ChatMessageEntity`
Room sudah lama punya field ini, cuma belum pernah diteruskan lewat
`toChatMessage()` (juga diperbaiki di sini) — dipakai mengurutkan hasil
Firestore maupun Room.

**Selesai bila:** pesan follow-up baru muncul di `users/{uid}/chatMessages/{id}`
DAN Room; riwayat chat (bukan cuma riwayat bacaan) tetap ada setelah app
ditutup-buka, sesuatu yang sebelumnya TIDAK PERNAH benar sejak fitur chat
lanjutan ada. **Belum dijalankan** — masuk daftar tes tertunda yang sama.

## FASE 81 — Transaksi wallet: WAJIB atomik, bukan sekadar pindah tempat

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi.** Fase paling padat
sejauh ini — satu perbaikan inti + DUA bug nyata ketemu sambil mengerjakannya,
satu di antaranya juga membongkar cacat tersembunyi di FASE 71/73.

Berkas: `KelyraRepository.kt` (`hitungRincianDebit` dan seluruh pemanggilnya —
`performConsultation`, `unlockFollowupChatQuota` [sekarang `suspend`],
`bukaGerbangTerkunci` — plus `debitSaldoAtomik`/`debitSaldoDenganFallback`/
`kreditSaldoAtomik`/`akarPenyebabAsli` baru), `AuthRepository.kt`
(`akarPenyebab` baru, `petakanGalat`/`deleteAccount` diperbaiki).

⚠️ **Ini bukan migrasi biasa.** Begitu satu akun bisa dipakai dari BEBERAPA
perangkat sekaligus (itulah tujuan seluruh rencana ini), debit saldo yang sekarang
cuma baca-lalu-tulis biasa (`_paymentSettings.value = current.copy(...)`) jadi
rawan race condition: dua perangkat memotong saldo yang sama nyaris bersamaan bisa
membuat saldo salah (dobel pakai, atau saldo negatif). **Wajib pakai
`Firestore.runTransaction { ... }`** (transaksi atomik bawaan Firestore) untuk
SETIAP operasi debit/kredit saldo, bukan baca-modifikasi-tulis biasa.

**Desain — SELESAI, konsisten di ketiga pemanggil:**
- `debitSaldoAtomik(userId, biaya)`: baca `tickets`/`crystals` `users/{uid}` DI
  DALAM `runTransaction` (bukan dari `_currentUser.value` yang mungkin basi),
  hitung split lewat `hitungRincianDebit` yang SUDAH ADA (tidak diubah, tetap
  fungsi murni tertes) terhadap saldo yang BARU dibaca, tulis balik atomik.
  Firestore sendiri yang mengulang transaksi kalau ada konflik konkuren
  (optimistic concurrency) — bukan sesuatu yang ditangani manual.
- `debitSaldoDenganFallback(...)`: titik masuk TUNGGAL ketiga pemanggil — coba
  atomik dulu; kalau `TidakTerjangkau` (offline/jaringan, BUKAN "saldo
  kurang"), jatuh ke jalur `synchronized(walletLock)` LOKAL yang SUDAH ADA
  sebelum fase ini, TIDAK diubah logikanya, cuma dipindah ke satu tempat
  (sebelumnya diketik ulang 3×). "Saldo kurang" ASLI diteruskan sebagai
  kegagalan apa adanya, tidak pernah jatuh ke lokal.
- `kreditSaldoAtomik(...)`: dipakai jalur REFUND `bukaGerbangTerkunci` —
  best-effort (jumlah refund sudah pasti diketahui, tidak perlu split
  terhadap saldo terkini seperti debit, jadi risiko drift kalau gagal jauh
  lebih rendah) — `_currentUser.value` tetap diperbarui lokal REGARDLESS
  hasil atomiknya, sama seperti sebelum fase ini.
- `unlockFollowupChatQuota` diubah jadi `suspend fun` (sebelumnya sinkron) —
  satu-satunya pemanggil (`MainViewModel.unlockFollowupChat`) SUDAH memanggil
  dari `viewModelScope.launch{}`, jadi TIDAK butuh perubahan lain di sisi UI.

⚠️ **BUG NYATA #1, ditemukan lewat riset resmi ("jangan mengarang"), BUKAN
cuma di fase ini** — `Tasks.await(task)` (dipakai proyek ini sejak FASE 71)
**MEMBUNGKUS galat asli dalam `java.util.concurrent.ExecutionException`**
(`getCause()` berisi galat sungguhan), BUKAN melempar galat aslinya langsung
— dikonfirmasi dari dokumentasi resmi Google
(`developers.google.com/android/guides/tasks`, dicek 2026-09-02, bukan
diasumsikan). Dua konsekuensi nyata, ditemukan & diperbaiki SEKALIGUS:
1. **Di kode BARU fase ini**: kalau `debitSaldoAtomik` cuma `catch (e:
   SaldoTidakCukupUntukTransaksi)` apa adanya, catch itu TIDAK PERNAH cocok —
   SETIAP kegagalan (termasuk saldo yang memang kurang) salah kelola jadi
   "server tidak terjangkau", diam-diam jatuh ke jalur mundur lokal yang
   memakai saldo yang mungkin BASI — **persis race condition lintas-perangkat
   yang fase ini ada untuk mencegah**, bukan cuma bug kosmetik.
2. **Di kode LAMA `AuthRepository.kt` (FASE 71/73), ditemukan sebagai efek
   samping**: `petakanGalat`'s `when (e) { is FirebaseAuthXxxException -> }`
   dan `deleteAccount`'s `catch (e: FirebaseAuthRecentLoginRequiredException)`
   punya cacat IDENTIK — TIDAK PERNAH cocok sejak ditulis, pesan galat
   Indonesia yang dirancang tidak pernah benar-benar tampil (jatuh ke pesan
   Inggris mentah `ExecutionException.toString()`). Dampaknya di sana murni
   kosmetik (bukan fungsional/keamanan), tapi akar penyebabnya sama persis.

Diperbaiki di KEDUA tempat: `akarPenyebabAsli()`/`akarPenyebab()` (satu di
`KelyraRepository.kt`, satu di `AuthRepository.kt` — dua fungsi identik,
sengaja tidak digabung lintas-kelas untuk cakupan minim) membongkar
`ExecutionException.cause` sebelum pengecekan tipe apa pun.

⚠️ **BUG NYATA #2, ditemukan lewat riset resmi lagi**: transaksi Firestore
**TIDAK gagal instan saat offline** — laporan resmi & isu publik SDK
(`firebase/firebase-android-sdk`, dicek 2026-09-02) menunjukkan bisa makan
**10-30+ detik** sebelum benar-benar menyerah dengan `UNAVAILABLE`. Tanpa
batas waktu eksplisit, pengguna OFFLINE akan menunggu puluhan detik SETIAP
kali membayar (konsultasi/chat/gerbang) sebelum jatuh ke jalur mundur lokal
yang seharusnya instan — regresi nyata terhadap disiplin "app terasa
instan+luring" sejak FASE 28. Diperbaiki: `TIMEOUT_TRANSAKSI_SALDO_MS = 6000L`
eksplisit lewat overload `Tasks.await(task, timeout, unit)`, pola sama seperti
`readTimeout`/`connectTimeout` yang sudah dipasang untuk Gemini/DeepSeek.

**Selesai bila:** `Fase81TransaksiAtomikTest.kt` (baru, terkompilasi bersih,
BELUM dijalankan) — **cakupan JUJUR, bukan "selesai bila" asli fase ini
sepenuhnya**: simulasi dua-coroutine-paralel yang diminta draf awal TIDAK
BISA dilakukan di sini (`FirebaseFirestore`/`Transaction` kelas SDK Android,
proyek ini tanpa mocking framework/Robolectric — batas yang sama seperti
`performConsultation` dkk. sendiri, tidak pernah diuji unit sejak awal
proyek). Yang BISA & sungguh diuji: [akarPenyebabAsli] (fungsi murni, 4 kasus
uji nyata) + 2 tes pemindaian teks sumber memverifikasi `AuthRepository.kt`
benar-benar menerapkan perbaikan yang sama. **Belum dijalankan** — masuk
daftar tes tertunda (regresi JVM penuh + verifikasi manual perangkat nyata,
KHUSUS mengetes race condition sungguhan butuh 2 perangkat/emulator fisik,
di luar kemampuan sesi mana pun sejauh ini).

## FASE 82 — Payment order & kode promo pindah ke Firestore

**STATUS (2026-09-02): SELESAI ditulis & terkompilasi — TAHAP XXIV (FASE
79-82) sekarang SELESAI seluruhnya.**

Berkas: `KelyraRepository.kt` (`createPaymentOrder`/`completePayment`/
`cancelPayment`, `addPromoCode`/`deletePromoCode`/`validatePromoCode`/
`usePromoCode`, + fungsi baru masing-masing), `Entities.kt`
(`PaymentOrderEntity.toPaymentOrder()` baru).

Pola identik FASE 79, kode promo ikut aturan `get`/`list` terpisah dari FASE 72
Jebakan #4 (BUKAN publik-`list`, dan BUKAN per-user seperti payment order).

⚠️ **Celah "T2" nyata KETIGA ditemukan di fase ini** (pola sama seperti FASE
77 [misi/paket] dan FASE 80 [chat]): `PaymentOrderDao.insertOrder()`/
`updateOrder()` SUDAH ADA sejak awal (dipakai query statistik pendapatan
admin, `getAllOrdersDirect()`) tapi **TIDAK PERNAH dipanggil** dari
`createPaymentOrder()`/`completePayment()` — order pembelian kristal
sebelumnya cuma hidup di `_paymentOrders.value` (memori), hilang total
tiap app di-restart. Ditutup: `createPaymentOrder` & `completePayment`
sekarang benar-benar menulis `PaymentOrderEntity` ke Room (`toPaymentOrder()`
baru ditambahkan ke entity-nya, sama-sama tidak pernah ada sebelumnya), dan
`loadUserPaymentOrdersFromDb(userId)` (baru) memuatnya balik di SETIAP jalur
pemulihan sesi (login/register/loginWithGoogle/boot), pola sama seperti
`loadUserWalletTransactionsFromDb`.

⚠️ **Keputusan desain penting soal payment order & Firestore, dipikirkan
sebelum menulis kode — BUKAN diterapkan mentah-mentah seperti FASE 79**:
`docs/firestore.rules` (FASE 72) SENGAJA melarang klien mengubah `status`
dokumen `paymentOrders` (`allow update: if ... request.resource.data.status ==
resource.data.status`) — anti-fraud, cegah pengguna memalsukan pembayaran
lewat panggilan Firestore langsung, menunggu Cloud Function TAHAP XXVI
memverifikasi webhook asli sebelum status boleh berubah (lewat Admin SDK yang
melewati rules ini). Konsekuensinya bagi FASE 82:
- `createPaymentOrder()` MENULIS order baru (status `PENDING`) ke Firestore —
  ini SELALU comply dengan rules (klien memang boleh membuat).
- `completePayment()`/`cancelPayment()` **SENGAJA TIDAK mencoba** menulis
  status baru ke Firestore — percobaan itu akan SELALU ditolak
  permission-denied (bukan kegagalan yang perlu ditangani, memang dirancang
  begitu). Status "SUKSES" tetap ditandai LOKAL (Room + memori) seperti
  sebelum fase ini — jalur self-report klien yang SUDAH dicatat sebagai celah
  keamanan diketahui, ditunggu TAHAP XXVI, bukan pura-pura sudah aman.
- **TIDAK ADA listener Firestore untuk `paymentOrders`** — dipertimbangkan
  (merge status lokal vs jauh) tapi SENGAJA tidak ditulis: mencoba
  menyinkron status yang Firestore-nya sendiri tidak pernah bisa mutakhir
  (karena larangan di atas) berisiko menambah kerumitan/bug baru tanpa
  manfaat nyata sebelum TAHAP XXVI ada. Cross-device visibility payment order
  sepenuhnya nyata baru setelah Cloud Function berdiri — dicatat sebagai
  batas sadar, bukan diselesaikan setengah-setengah.

**Kode promo — pola BEDA dari payment order**, mengikuti Jebakan #4 FASE 72:
- `addPromoCode`/`deletePromoCode`/`usePromoCode` menulis ke
  `promoCodes/{code}` (kunci dokumen `code`, BUKAN `id` Room — dua identitas
  berbeda, disengaja per skema FASE 70). Percobaan tulis dari sesi BUKAN admin
  gagal permission-denied dengan aman (rules yang menegakkan, bukan kode ini).
- `attachPromoCodesListener()` (koleksi PENUH, perlu `list` — admin-saja per
  Jebakan #4) cuma benar-benar berhasil untuk sesi admin; sesi biasa tetap
  bersumber dari Room (collector reaktif yang sudah ada sejak awal proyek,
  tidak disentuh). **Tidak ada mekanisme semai-jika-kosong** di sini (beda
  dari dukuns/knowledge/missions/packages) — kode promo murni buatan admin,
  koleksi kosong itu wajar, bukan tanda rusak.
- `validatePromoCode(code)` (dipakai pengguna BIASA memvalidasi satu kode
  yang mereka ketik) sekarang mencoba Firestore `get` (publik, per Jebakan
  #4) DULU dengan batas waktu 6 detik (`TIMEOUT_TRANSAKSI_SALDO_MS`, dipakai
  ulang dari FASE 81 — alasan sama: transaksi/panggilan Firestore tidak gagal
  instan saat offline), jatuh ke Room kalau tidak ditemukan/tidak
  terjangkau — kode promo yang baru dibuat admin di perangkat lain sekarang
  BISA langsung divalidasi pengguna manapun, tanpa menunggu Room lokalnya
  ikut tersinkron.
- `usePromoCode` menghitung `currentUses+1` MANUAL dari `_promoCodes.value`
  (bukan menunggu Room's Flow ikut ter-refresh, hindari race) untuk ditulis
  ke Firestore. ⚠️ **BUKAN transaksi atomik** seperti FASE 81 — kuota promo
  bukan uang, risiko dua pemakaian nyaris bersamaan sedikit melewati
  `maxUses` jauh lebih ringan daripada overspend saldo, sengaja tidak diberi
  perlakuan sama (scope creep di luar yang diminta).

**Selesai bila:** order baru & kode promo baru muncul di Firestore
(`users/{uid}/paymentOrders/`, `promoCodes/`); order lama tetap ada setelah
app ditutup-buka (sebelumnya TIDAK PERNAH benar). **Belum dijalankan** —
masuk daftar tes tertunda yang sama.

**TAHAP XXIV (FASE 79-82) sekarang SELESAI seluruhnya** — riwayat bacaan,
chat lanjutan, transaksi wallet (atomik lintas-perangkat), payment order, dan
kode promo semuanya sudah lintas-perangkat lewat Firestore, dengan cache/
fallback Room tetap terjaga di setiap satu.

---

# TAHAP XXV — Cache Hasil AI Lintas Pengguna (diserap dari TAHAP XVI lama)

**KOREKSI PENTING (2026-09-01) — draf sebelumnya SALAH TANGKAP di sini, sudah
diperbaiki.** Sempat saya tulis rencana pra-hitung AKTIF (Cloud Function memanggil
AI sendiri untuk ~31.400 tanggal, taksiran biaya jutaan rupiah) — **ini BUKAN yang
diminta**, dan pemilik menegaskan tegas: *"bukan saya yang lakukan pra hitung
aktif. biarkan user yg melakukannya secara organik, hasil user ini akan disimpan
sebagai data pra hitung. dikumpulkan hingga ke output aruna, mode tanpa jam."*

Artinya: TIDAK ADA proses buatan yang memanggil AI sendiri. "Data pra-hitung" yang
dimaksud terkumpul **murni dari pemakaian nyata** — setiap kali pengguna sungguhan
memasukkan tanggal lahirnya (mode tanpa jam), hasilnya DISIMPAN, dan simpanan itu
sendiri YANG JADI "data pra-hitung" untuk pengguna berikutnya dengan tanggal sama.
Nol biaya tambahan di luar apa yang sudah dibayar pengguna yang membuat bacaan itu.
**Ini persis desain Lapis 1/2 yang sudah ada di FASE 83-87 di bawah** — permintaan
"lebih advanced" terpenuhi dengan memastikan cakupannya utuh sampai ke naskah
Aruna (bukan cuma Data Sekunder), bukan dengan menambah mesin baru yang
mengeluarkan uang sendiri.

FASE 83-87 = **FASE 41-45 dari `RENCANA_TAHAP_XV_XVIII.md`, TIDAK DIUBAH ISINYA**,
cuma diberi nomor baru supaya urut dengan rencana ini:
- **FASE 83 = FASE 41 lama (setup) — STATUS (2026-09-02): SUDAH TERPENUHI
  SELURUHNYA, nol kode baru.** Dicek ulang tumpang tindih per instruksi
  eksplisit di atas, BUKAN diasumsikan: keempat langkah FASE 41 lama sudah
  tuntas lewat fase lain jauh sebelum TAHAP XXV ditulis —
  1. Proyek Firebase + `google-services.json` → FASE 69.
  2. Plugin `google-services` + dependensi `firebase-bom`/`firebase-firestore`
     → FASE 69 (dengan catatan versi BOM/nama artefak `-ktx` yang sudah
     diriset di sana, tidak diulang di sini).
  3. Security rules `data_sekunder_cache`/`naskah_cache` (baca publik, tulis
     sesuai bentuk skema) → **sudah ada di `docs/firestore.rules` sejak FASE
     72, malah LEBIH KETAT dari draf FASE 41 asli**: FASE 41 lama cuma minta
     validasi bentuk dokumen (`hasOnly([...])`, tipe field benar); FASE 72
     menambah `request.auth != null` yang FASE 41 lama TIDAK minta (celah
     keamanan warisan TAHAP XVI yang ditutup lewat kritik-ulang 2026-09-01,
     lihat catatan di atas doc ini). Field yang sudah dipatok di rules —
     **wajib dipakai APA ADANYA di FASE 84/85**, bukan direka ulang:
     `data_sekunder_cache/{docId}` → `{dataSekunderJson: string, versiPrompt:
     int, dibuatPada: timestamp}`; `naskah_cache/{docId}` → `{naskahJson:
     string, versiPrompt: int, dibuatPada: timestamp}`.
  4. `CacheHasilJadiRepository.kt` kerangka kosong → **TIDAK dibuat sebagai
     kelas terpisah** — keputusan sadar, beda dari draf FASE 41 asli:
     seluruh TAHAP XXIII-XXIV sesi ini konsisten menaruh fungsi Firestore
     langsung di `KelyraRepository`/`AuthRepository` (tanpa kelas repository
     per-fitur terpisah), dan Lapis 1/2 ini justru hidup paling dekat dengan
     `KelyraAIEngine.kt` (`callTahap2Analysis`/`generateReadingAsync`) — BUKAN
     `KelyraRepository`. Mengikuti pola yang sama: fungsi cache ditulis
     langsung di `KelyraAIEngine.kt` (yang perlu `FirebaseFirestore` instance
     `by lazy` sendiri, `object` singleton ini belum punya satu pun sebelum
     fase ini), bukan membuat kelas baru untuk satu fitur.

  **Selesai bila:** compile bersih, tes lama tetap hijau — **terpenuhi tanpa
  menyentuh kode sama sekali**, cuma verifikasi. FASE 83 SELESAI.
- **FASE 84 = FASE 42 lama (Lapis 1) — STATUS (2026-09-02): SELESAI ditulis &
  terkompilasi.** Berkas: `KelyraAIEngine.kt` (`callTahap2Analysis` diperluas
  parameternya, `bacaDataSekunderDariCache`/`simpanDataSekunderKeCache`/
  `kunciCacheDataSekunder`/`cacheDataSekunderMasihValid` baru,
  `VersiPromptCache`/`firestore`/`cacheScope` baru di level `object`).
  Diterapkan APA ADANYA sesuai draf: `callTahap2Analysis` sekarang menerima
  `tanggalA`/`jamAda`/`tanggalB`, cek cache HANYA kalau `jamAda == false`,
  hasil API BARU (bukan dari cache) disimpan fire-and-forget lewat
  `cacheScope` (`object` singleton ini tidak punya lifecycle pemilik seperti
  `KelyraRepository.repoScope` — scope baru dibuat khusus, seumur proses app,
  bukan `GlobalScope` langsung). Field Firestore dipakai APA ADANYA sesuai
  yang sudah dipatok rules FASE 72 (`dataSekunderJson`/`versiPrompt`/
  `dibuatPada`), bukan direka ulang. `pangkasVariabelDipakaiDariJangkar` TETAP
  diterapkan di sisi pemanggil (`buildUserPromptForReading`) untuk HASIL
  CACHE maupun HASIL API BARU secara seragam — cache menyimpan Data Sekunder
  APA ADANYA (belum dipangkas), sesuai peringatan draf asli.

  ⚠️ Dua fungsi murni (`kunciCacheDataSekunder`, `cacheDataSekunderMasihValid`)
  sengaja diekstrak `internal` (bukan `private`) supaya logika kunci cache &
  deteksi cache-basi punya cakupan tes nyata — `Fase84CacheDataSekunderTest.kt`
  (baru, terkompilasi bersih, **belum dijalankan**) mengujinya sungguhan (8
  kasus). **Sama seperti FASE 81**: "Selesai bila" ASLI draf ini (cache MISS→HIT
  nyata lewat Firestore, simulasi kegagalan) TIDAK tercapai — `bacaDataSekunderDariCache`/
  `simpanDataSekunderKeCache` sendiri butuh `FirebaseFirestore` sungguhan,
  proyek ini tanpa mocking framework/Robolectric, batas yang sama persis.
- **FASE 85 = FASE 43 lama (Lapis 2, Aruna/cermin) — STATUS (2026-09-02):
  SELESAI ditulis & terkompilasi.** Inilah "dikumpulkan hingga ke output
  aruna" yang dimaksud pemilik. Berkas: `KelyraAIEngine.kt`
  (`generateReadingAsync` diperluas, `bacaNaskahDariCache`/
  `simpanNaskahKeCache`/`kunciCacheNaskah`/`versiNaskahUntukHost` baru,
  `VersiPromptCache.TAHAP3_CERMIN` baru).

  Diterapkan APA ADANYA sesuai draf: syarat masuk jalur cache
  (`dukun.dukunId == "cermin"` DAN `birthTime` kosong DAN `question` kosong)
  dicek PALING AWAL di `generateReadingAsync` — SEBELUM `fallbackResult`
  dihitung sama sekali, bukan cuma sebelum panggilan API — HIT di sini
  berarti **NOL kerja sama sekali**, beda dari Lapis 1 yang cuma menghemat
  satu panggilan. Kunci dokumen `"${dukunId}_${birthDate}_${gender}"` persis
  sesuai draf. MISS → jalur lama SEPENUHNYA (Lapis 1 FASE 84 di dalamnya
  tetap jalan, tidak ikut dilewati) → hasil disimpan ke cache **HANYA**
  kalau sudah lolos `pastikanBersihAtauNull()` (SecrecyGuard, FASE 6.2 yang
  sudah ada) — kalau naskah sempat bocor lalu jatuh ke `fallbackResult`,
  fallback itu TIDAK PERNAH masuk cache, sesuai peringatan draf asli.
  Serialisasi memakai `ReadingResult` utuh (`@Serializable` sejak awal model
  ini ditulis) — menangkap SELURUH struktur (`envelope` + `arunaBody`)
  otomatis, kartu ramalan (`sorotan`) dari hasil cache tetap lengkap.

  ⚠️ `VersiPromptCache.TAHAP3_CERMIN` **terpisah** dari `TAHAP2` DAN dari
  `TAHAP3_SAUDAGAR` yang akan datang (FASE 86) — cache cermin basi tidak
  ikut membasikan cache saudagar begitu keduanya ada, sesuai peringatan draf.
  `versiNaskahUntukHost(dukunId)` sengaja `null` untuk host yang belum masuk
  Lapis 2 (termasuk saudagar UNTUK SEMENTARA — diuji eksplisit lewat tes
  penjaga, supaya FASE 86 tidak lupa benar-benar menambahkannya).

  Kompilasi sempat gagal sekali (Kotlin tidak bisa infer tipe generik
  `encodeToString(hasil)` untuk `ReadingResult`, beda dari string biasa yang
  dipakai Lapis 1) — diperbaiki dengan `encodeToString(ReadingResult.serializer(),
  hasil)` eksplisit, bukan diabaikan.

  Dua fungsi murni (`kunciCacheNaskah`, `versiNaskahUntukHost`) diekstrak
  `internal`, `Fase85CacheNaskahArunaTest.kt` (baru, 7 kasus, terkompilasi
  bersih, **belum dijalankan**) mengujinya. Batas cakupan sama seperti
  FASE 81/84 — "Selesai bila" ASLI (HIT/MISS/SecrecyGuard nyata lewat
  Firestore) tidak tercapai di JVM murni, dicatat jujur.
- **FASE 86 = FASE 44 lama (susul saudagar/Sirius) — STATUS (2026-09-02):
  SELESAI ditulis & terkompilasi.** Berkas: `KelyraAIEngine.kt` (gerbang
  `cocokLapis2` di `generateReadingAsync` digeneralisasi, `versiNaskahUntukHost`
  ditambah cabang `"saudagar"`, `VersiPromptCache.TAHAP3_SAUDAGAR` baru —
  TERPISAH dari `TAHAP3_CERMIN`, sesuai peringatan draf: basi salah satu
  TIDAK ikut membasikan yang lain).

  Diterapkan APA ADANYA sesuai draf: `dukun.dukunId == "cermin"` →
  `dukun.dukunId in setOf("cermin", "saudagar")`, satu baris perubahan di
  gerbang kelayakan cache, memanfaatkan struktur `versiNaskahUntukHost` yang
  memang sudah disiapkan generik sejak FASE 85 (bukan direfaktor ulang).

  ⚠️ **Peringatan draf soal `SiriusBody` beda skema dari `ArunaBody`
  diverifikasi, bukan diasumsikan**: `bacaNaskahDariCache`/`simpanNaskahKeCache`
  memang sudah generik terhadap `ReadingResult` SECARA KESELURUHAN
  (`ReadingResult.serializer()`, bukan ditulis khusus bentuk `ArunaBody`)
  sejak ditulis FASE 85 — tidak perlu perubahan serialisasi apa pun untuk
  menambah saudagar, persis seperti yang draf ini harapkan "kalau didesain
  benar".

  Tes: `Fase85CacheNaskahArunaTest.kt` **diperluas di tempat** (bukan kelas
  baru — opsi yang draf ini sendiri sebutkan), mengikuti pola supersession
  `Fase34UrutanSeksiTest.kt`/FASE 58: tes lama "saudagar belum masuk, wajib
  null" DIGANTI (bukan dihapus diam-diam) jadi tes positif "saudagar sekarang
  masuk, versi TERPISAH dari cermin" — didokumentasikan eksplisit di doc
  comment kelas kenapa berubah. Kompilasi bersih, tes lama+baru terkompilasi
  bersih, **belum dijalankan**.

  **TAHAP XXV kini tersisa FASE 87 (uji ketahanan luring Lapis 1+2 sekaligus)
  sebelum tuntas seluruhnya.**
- **FASE 87 = FASE 45 lama (uji ketahanan luring Lapis 1+2) — STATUS
  (2026-09-02): SELESAI lewat audit kode, bukan simulasi berjalan.**

  ⚠️ **Cakupan jujur, sama polanya seperti FASE 81/84/85/86**: "Selesai bila"
  ASLI draf ini secara literal minta simulasi Firestore mati (mock yang
  selalu melempar exception) di titik baca DAN tulis — TIDAK BISA dijalankan
  nyata di sini, proyek ini tanpa mocking framework/Robolectric untuk
  `FirebaseFirestore`, batas yang sama persis sepanjang TAHAP XXV.

  Sebagai gantinya, dilakukan **audit kode nyata** (dibaca ulang baris demi
  baris, bukan dipercaya begitu saja) atas KEEMPAT titik panggilan Firestore
  yang ditulis FASE 84-86 (`grep "firestore\."` di `KelyraAIEngine.kt` →
  persis 4 hasil, tidak lebih tidak kurang):
  1. `bacaDataSekunderDariCache` — SELURUH badan fungsi dalam satu blok
     try/catch, `catch` mengembalikan `null` untuk APA PUN jenis galatnya
     (offline, timeout, permission-denied, data rusak) — tidak dibedakan,
     pemanggil memperlakukan semua sebagai "coba jalur lama".
  2. `simpanDataSekunderKeCache` — try/catch DI DALAM `cacheScope.launch`
     (menangkap galat SINKRON) **+** `.addOnFailureListener` pada Task
     Firestore-nya (menangkap galat ASINKRON — jaringan/permission yang
     baru diketahui setelah panggilan dikirim) — DUA lapis, bukan cuma satu,
     supaya kedua jenis kegagalan tertangkap.
  3. `bacaNaskahDariCache` — pola identik #1.
  4. `simpanNaskahKeCache` — pola identik #2.

  Pemanggil (`callTahap2Analysis`, `generateReadingAsync`) memanggil keempat
  fungsi ini lewat `?.let { return ... }` — karena fungsi-fungsi di atas
  TIDAK PERNAH melempar exception (semua ditangkap di dalam), `null` (MISS
  ATAUPUN galat, tidak dibedakan) selalu jatuh mulus ke jalur panggilan API
  lama yang SUDAH TERBUKTI sejak sebelum TAHAP XXV ada — "Firestore mati"
  secara efektif terlihat SAMA PERSIS seperti "cache belum pernah dibangun
  sama sekali" dari sudut pandang pemanggil, bukan skenario baru yang perlu
  ditangani terpisah.

  Tidak ada perubahan kode dari audit ini (sesuai draf: "tidak ada perubahan
  produksi kecuali kalau tes ini menemukan celah try/catch yang bocor" — nol
  celah ditemukan). Verifikasi RUNTIME nyata (bukan cuma audit statis) tetap
  jadi bagian FASE 92 (Disiplin Luring Menyeluruh) yang mengaudit SELURUH
  titik baca/tulis Firestore proyek ini sekaligus, TAHAP XXI-XXV, bukan
  diulang terpisah di sini.

  **TAHAP XXV (FASE 83-87) sekarang SELESAI seluruhnya.**

Lihat `RENCANA_TAHAP_XV_XVIII.md` untuk detail lengkap tiap fase (kunci cache,
`VersiPromptCache`, syarat skip, dst.) — tidak disalin ulang di sini supaya tidak
ada dua sumber kebenaran yang bisa saling berbeda.

⚠️ **Ditemukan lewat kritik-ulang 2026-09-01 — celah keamanan nyata di
`docs/firestore.rules` warisan TAHAP XVI, perlu diperketat sebelum FASE 83
dieksekusi (bukan cuma "TIDAK DIUBAH ISINYA" secara membabi buta).** Aturan lama
untuk `data_sekunder_cache`/`naskah_cache` cuma mengecek BENTUK dokumen
(`hasOnly([...])`, tipe field benar) — **TIDAK ADA `request.auth != null` sama
sekali**. Waktu ditulis (TAHAP XVI, sebelum ada Auth di proyek ini) itu wajar;
sekarang Firebase Auth SUDAH ada sejak FASE 69-71, jadi celah ini bukan lagi
keterbatasan teknis, tapi risiko yang bisa & harus ditutup:
- Siapa pun yang mengekstrak config Firebase publik dari APK (bukan rahasia,
  cuma identifier proyek) bisa menulis dokumen sampah berbentuk-valid ke koleksi
  ini TANPA login sama sekali, berulang-ulang tanpa batas — mencemari cache yang
  ditampilkan ke pengguna nyata, dan berpotensi membengkakkan biaya tulis
  Firestore (serangan biaya, bukan cuma vandalisme data).
- **Perbaikan minimum sebelum FASE 83 dieksekusi**: tambahkan `request.auth !=
  null` ke `allow write` kedua koleksi ini (boleh akun anonim Firebase Auth,
  tidak harus akun terdaftar — cukup untuk memberi jejak identitas dasar &
  potensi pembatasan laju di masa depan, bukan penghalang total).
- **Belum sepenuhnya tertutup** bahkan dengan perbaikan minimum ini — akun
  anonim bisa dibuat tanpa batas juga. Perlindungan penuh butuh **Firebase App
  Check** (memverifikasi permintaan benar-benar datang dari APK asli, bukan
  skrip luar) — sengaja BELUM masuk cakupan draf ini (kerja tambahan nyata:
  Play Integrity API + setup terpisah), tapi dicatat eksplisit sebagai utang
  keamanan yang lebih besar sekarang dibanding saat TAHAP XVI ditulis pertama
  kali (dulu ini cuma cache sampingan; sekarang ini backend utama).

**Tambahan kecil, TANPA biaya AI** (boleh, karena cuma MEMBACA data yang sudah
ada, bukan membuat data baru): dasbor Admin bisa menampilkan **berapa dari ~36.500
kemungkinan tanggal yang sudah organik terisi** di Lapis 1/2 — sekadar hitung
jumlah dokumen Firestore yang sudah ada, murni observasi, bukan memicu apa pun.
Kalau Anda mau ini, beri tahu — belum saya masukkan sebagai fase wajib supaya
tidak mengulang kesalahan menambah sesuatu yang tidak diminta.

---

# TAHAP XXVI — Pembayaran Sungguhan di Server (Cloud Functions)

*Boleh ditunda ke paling akhir — lihat "Pertanyaan Terbuka" #2. Aplikasi tetap
berfungsi tanpa tahap ini, cuma verifikasi pembayaran tetap bergantung klaim klien
sampai ini selesai.*

**Susulan (2026-09-01) — spesifikasi di bawah sudah diriset dari dokumentasi resmi
per permintaan eksplisit pemilik ("jngan mengarang"), bukan dikarang:**

## FASE 88 — Cloud Function penerima webhook Midtrans
Berkas baru: `functions/` (Node.js/TypeScript, proyek terpisah dari `app/` Android
— Cloud Functions BUKAN kode Kotlin).

1. Endpoint HTTP nyata (Firebase memberi URL asli, menggantikan placeholder
   `kelyra.padepokan.id/api/v1/payment/midtrans/webhook`). Midtrans mengirim
   **POST**, `Content-Type: application/json`, field payload mencakup
   `order_id`, `status_code`, `gross_amount`, `transaction_status`, `fraud_status`,
   `transaction_id`, `merchant_id`, dan `signature_key` (dikonfirmasi dari
   `docs.midtrans.com/docs/https-notification-webhooks`, dicek 2026-09-01).
2. **Verifikasi signature — formula resmi persis, jangan diubah:**
   ```
   signature_key_harapan = SHA512(order_id + status_code + gross_amount + ServerKey)
   ```
   Bandingkan dengan `signature_key` yang dikirim Midtrans di payload — tolak
   (jangan proses) kalau tidak cocok. `ServerKey` yang dipakai HARUS server key
   Midtrans asli (bukan client key), disimpan sebagai secret Cloud Functions
   (`firebase functions:secrets:set`), BUKAN di kode/Firestore biasa.
3. Respons **HTTP 200 dalam 5 detik** (persyaratan resmi Midtrans — lewat dari itu
   dianggap gagal dan Midtrans akan mengirim ulang notifikasi berkali-kali).
4. Setelah terverifikasi: Cloud Function sendiri yang menulis status ke Firestore
   (`users/{uid}/paymentOrders/{id}`, memetakan `transaction_status` Midtrans:
   `settlement`/`capture`+`fraud_status=accept` → "SUKSES", `deny`/`expire`/`cancel`
   → gagal, lainnya → tetap pending) dan mengkredit saldo kristal secara atomik
   (`runTransaction`, sama disiplin dengan FASE 81).
5. **Idempoten wajib** (disebut eksplisit di dokumentasi resmi sebagai praktik
   wajib): Midtrans BISA mengirim notifikasi yang sama lebih dari sekali — cek
   dulu status order saat ini di Firestore sebelum mengkredit ulang, supaya satu
   pembayaran tidak pernah mengkredit kristal dua kali.

## FASE 89 — Verifikasi pembelian Google Play (Google Pay) di server
Berkas: `functions/` (perluasan FASE 88), Firebase Console (setup Cloud Pub/Sub).

**Arsitektur BEDA dari Midtrans** (dikonfirmasi dari `developer.android.com/google/play/billing/rtdn-reference` & `.../billing/backend`, dicek 2026-09-01)
— bukan webhook HTTP sederhana, tapi dua komponen:
1. **Google Play Developer API** — Cloud Function memanggil API ini (butuh kredensial
   Service Account — field `googleServiceAccountEmail` di `PaymentGatewaySettings`
   SUDAH disiapkan sejak awal proyek, tinggal disambungkan) untuk memverifikasi
   token pembelian yang dikirim klien SETELAH `RealGooglePlayBillingManager`
   menyelesaikan alur beli — jangan percaya `Purchase` dari klien mentah-mentah,
   verifikasi ulang di server sebelum kredit saldo.
2. **Real-time Developer Notifications (RTDN)** — opsional tapi direkomendasikan
   resmi Google: buat topik **Cloud Pub/Sub** di proyek Google Cloud yang SAMA
   dengan Firebase (satu proyek, dua layanan — tidak perlu proyek terpisah),
   daftarkan topik itu di Play Console (Monetization setup), Cloud Function
   berlangganan topik itu untuk update status pembelian/langganan real-time TANPA
   perlu polling.

⚠️ **Prasyarat eksternal, sama sifatnya seperti sebelumnya**: Service Account +
Play Console harus dibuat/dihubungkan oleh Anda sendiri (akses akun Google/Play
Console developer), bukan sesuatu yang bisa saya fabrikasi.

## FASE 90 — Klien berhenti self-report status bayar (kedua jalur)
Berkas: `KelyraRepository.kt`, `MidtransApiClient.kt`, `RealGooglePlayBillingManager.kt`.

Klien HANYA membaca status dari Firestore (ditulis Cloud Function di FASE 88/89)
lewat listener, TIDAK PERNAH lagi menandai order-nya sendiri "SUKSES" secara
langsung — berlaku untuk KEDUA jalur pembayaran, bukan cuma Midtrans.
`autoCreditSimulation`/sandbox mode tetap dipertahankan sebagai jalur uji, tapi
diberi label jelas "simulasi", bukan tercampur dengan jalur nyata.

**Selesai bila:** payment order tidak bisa lagi ditandai sukses lewat Firestore
Console diubah manual (tanpa lewat Cloud Function) — dicegah aturan keamanan
(hanya Cloud Function, lewat Admin SDK yang melewati rules, yang boleh menulis
field status).

---

# TAHAP XXVII — Migrasi & Ketahanan (final)

## FASE 91 — Migrasi data lama

**STATUS (2026-09-02): DILEWATI — Pertanyaan Terbuka #1 dijawab eksplisit oleh
pemilik.** Ditanya langsung ("apakah data Room yang ada sekarang data
pengguna nyata yang wajib dimigrasi, atau data uji yang boleh hilang begitu
backend menyala?"): **data uji, boleh hilang** — jawaban sesuai asumsi kerja
yang sudah dipakai sepanjang TAHAP XXI-XXV (akun demo Room lama —
`admin`/`adminadmin`, dkk. — memang tidak pernah dibuat jalur migrasi ke
Firebase Auth sejak FASE 71, konsisten dengan jawaban ini). Tidak ada skrip
migrasi yang ditulis. Akun/riwayat Room lama tetap ada di perangkat masing-
masing (tidak dihapus paksa), cuma tidak ada jalur otomatis memindahkannya ke
akun Firebase Auth baru — pengguna lama (kalau ada) perlu mendaftar ulang
lewat jalur Firebase Auth yang sekarang jadi satu-satunya jalur nyata.

## FASE 92 — Disiplin luring menyeluruh + rakit utuh proses buka app

**STATUS (2026-09-02): SELESAI — audit manual + `Fase92BukaAppTest.kt` baru.**

**Bagian 1 — audit try/catch, dilakukan nyata (bukan dipercaya begitu saja):**
Digrep SEMUA `firestore.` di `KelyraRepository.kt` — **30 titik panggilan**
(beda dari 4 titik `KelyraAIEngine.kt` yang sudah diaudit FASE 87). Diperiksa
per KATEGORI pola (proyek ini konsisten memakai 4 bentuk sepanjang FASE
74-82, bukan pola ad-hoc per fase):
1. **Listener koleksi** (8 titik: config/dukuns/knowledge/packages/missions/
   promoCodes + 2 per-pengguna consultations/chatMessages) — digrep otomatis:
   jumlah `.addSnapshotListener { snapshot, error ->` == jumlah `if (error !=
   null` == **8 = 8**, semua memeriksa galat SEBELUM memproses apa pun.
2. **Tulis/hapus tunggal** (spot-check representatif atas tiap fungsi
   `tulisXKeFirestore`/`deleteX` — FASE 74/75/76/77/79/80/82) — SEMUA
   dibungkus `try { ... } catch (e: Exception) { e.printStackTrace() }` +
   `.addOnFailureListener` pada `Task` hasil `.set()`/`.delete()` (DUA lapis:
   galat sinkron vs asinkron, sama seperti audit FASE 87).
3. **Tulis batch/semai-jika-kosong** (`semaiXKeFirestoreJikaKosong`, FASE
   75-77) — `batch.commit().addOnFailureListener { ... }` + try/catch
   membungkus seluruh badan fungsi, keduanya menyetel guard
   `sudahMencobaSemaiX = false` supaya bisa dicoba lagi.
4. **Transaksi & get bertarget** (FASE 81 `debitSaldoAtomik`/`kreditSaldoAtomik`,
   FASE 82 `validatePromoCode`) — try/catch + `akarPenyebabAsli()` yang sudah
   diverifikasi FASE 81 sendiri.

Nol celah ditemukan di keempat kategori — disiplin `catatPemakaianToken` FASE
28 terwarisi konsisten, bukan pola baru per fase.

**Bagian 2 — `Fase92BukaAppTest.kt` (baru, 6 kasus, dijalankan NYATA sesi ini
— bukan cuma dikompilasi, sengaja dikecualikan dari daftar tes tertunda
karena baru ditulis & perlu divalidasi kalibrasinya sendiri):**
- TAHAP 3 (listener) dipasang SESUDAH TAHAP 1 (cache lokal) dalam urutan baris.
- Keenam listener bersama (FASE 74-77, 82) semuanya terpasang.
- Pemulihan sesi Firebase Auth (bug FASE 79) tetap dicoba SEBELUM jalur Room
  lama — penjaga regresi eksplisit.
- Kesimetrisan pemeriksaan galat listener (poin 1 audit di atas, otomatis).
- TAHAP 2 (`checkForUpdatesAndSync`) benar-benar dipanggil dari `MainActivity`
  saat app dibuka, di dalam `LaunchedEffect(Unit)` (sekali per sesi, bukan
  tiap rekomposisi).

⚠️ **Bug nyata KETUJUH ditemukan — di dalam tes yang baru ditulis untuk fase
ini sendiri, bukan di kode produksi**: percobaan pertama tes urutan TAHAP 1→3
GAGAL — `indexOf("attachRemoteConfigListener()")` menemukan kemunculan
PERTAMA di seluruh berkas, yang ternyata sebuah doc comment JAUH lebih awal
("attachRemoteConfigListener()/tulisPaymentSettingsKeFirestore() di bawah",
dekat deklarasi `_paymentSettings`), bukan panggilan nyatanya di
`loadFromPreferences()`. Diperbaiki dengan `indexOf(..., startIndex =
posisiMuatCacheLokal)` — mencari kemunculan SESUDAH titik cache-lokal, bukan
kemunculan pertama di mana pun. Dijalankan ulang: 6/6 lolos. Pelajaran
ditambahkan ke disiplin sesi ini: tes pemindaian teks-sumber yang memakai
`indexOf` mentah rawan salah tangkap comment sebagai kode nyata — perlu
dijalankan nyata (bukan cuma dikompilasi) untuk ketahuan, persis yang terjadi
di sini.

⚠️ **Celah nyata DITEMUKAN, sengaja TIDAK diperbaiki di fase ini (di luar
cakupan audit/tes, dicatat sebagai temuan)**: kontrak FASE 70 TAHAP 2 minta
"WAJIB update, app TIDAK BOLEH dipakai sampai diperbarui (dialog blocking)"
saat `appCurrentVersion` di bawah `minimumAppVersion`. Kode SUNGGUHAN
(`checkForUpdatesAndSync`) TIDAK PERNAH mengimplementasikan blokir ini — cuma
menampilkan toast "Pembaruan tersedia", app tetap bisa dipakai penuh apa pun
versinya. **Bukan bug baru dari fase ini** — sudah begitu sejak sebelum TAHAP
XXI, TIDAK PERNAH ditutup sepanjang FASE 74 (yang cuma membuat
`latestServerVersion`/`minimumAppVersion` itu sendiri benar-benar tersinkron
dari Firestore — datanya sekarang nyata, tapi logika BLOKIR-nya sendiri
belum pernah ditulis). Perbaikannya kecil kalau diminta (bisa memakai ulang
pola `MaintenanceScreen` yang sudah ada, dipicu perbandingan versi alih-alih
toggle admin manual) — TIDAK dikerjakan di sini karena di luar cakupan literal
audit+tes fase ini (itu fitur UI baru, bukan verifikasi yang sudah ada).

⚠️ **Klarifikasi jujur soal `initializeAppSession()`**: nama fungsi itu SENDIRI
(disebut FASE 70) tidak pernah benar-benar dibuat sebagai satu fungsi bernama
persis itu — TAHAP 1+3 hidup di `KelyraRepository.loadFromPreferences()`,
TAHAP 2 hidup terpisah di `MainViewModel.checkForUpdatesAndSync()` dipanggil
dari `MainActivity`'s `LaunchedEffect(Unit)`. Ketiganya SECARA PRAKTIS tetap
memenuhi kontrak 3-tahap (dikonfirmasi lewat tes di atas) — Compose's
`collectAsState()` di `MainActivity` bereaksi otomatis begitu StateFlow mana
pun berubah, baik dari cache awal maupun listener belakangan, jadi tidak
perlu satu fungsi pemersatu literal untuk kontraknya benar-benar berlaku.
Dicatat di sini supaya tidak ada yang bingung mencari fungsi bernama
`initializeAppSession` yang sebenarnya tidak ada.

## FASE 93 — Regresi penuh + audit keamanan akhir

**STATUS (2026-09-02): SELESAI — TAHAP XXVII (FASE 91-93) sekarang SELESAI
seluruhnya, dan ini titik pertama sejak FASE 73 seluruh regresi JVM benar-
benar dijalankan (bukan cuma dikompilasi).**

1. **Seluruh tes lama (387+) tetap hijau — SELESAI, dijalankan nyata.**
   `./gradlew.bat clean testDebugUnitTest`: **413 tes, 54 kelas, 0 gagal**
   (387 dari FASE 73 + 26 baru dari FASE 81/84/85/92, empat kelas tes baru:
   `Fase81TransaksiAtomikTest`/`Fase84CacheDataSekunderTest`/
   `Fase85CacheNaskahArunaTest`/`Fase92BukaAppTest`).

   ⚠️ **Percobaan PERTAMA gagal 1 dari 413** — bukan bug produksi, bug di TES
   `Fase81TransaksiAtomikTest` itu sendiri (kasus KEDELAPAN dalam sesi ini di
   mana pemindaian teks-sumber salah tangkap): `assertFalse(src.contains(
   "catch (e: FirebaseAuthRecentLoginRequiredException)"))` gagal karena doc
   comment PERBAIKAN bug itu SENDIRI mengutip pola lama sebagai penjelasan
   sejarah ("Dulu ditulis sebagai `catch (e:
   FirebaseAuthRecentLoginRequiredException)`...") — `.contains()` mentah
   tidak bisa membedakan kutipan di komentar dari kode nyata. Diperbaiki
   dengan memeriksa per-baris, mengecualikan baris yang diawali `//`/`*`.
   Dijalankan ulang: **413/54/0**, bersih.

2. **Akses Firestore LANGSUNG per koleksi — SELESAI, diperluas & dijalankan
   nyata lewat Firebase Emulator Suite** (bukan cuma disimpulkan dari
   kemiripan pola aturan). `firebase-tests/rules.test.mjs` diperluas dengan
   kasus BARU yang FASE 93 minta eksplisit ("tiap koleksi", bukan cuma
   `config/global` yang representatif): `dukuns`/`knowledge`/`missions`/
   `packages` (baca publik/tulis admin-saja, dicoba LANGSUNG satu-satu, tidak
   diasumsikan otomatis benar dari kemiripan `isAdmin()`) + subkoleksi
   `consultations`/`chatMessages` (pemilik boleh baca/tulis, user lain &
   tamu dilarang, dicoba langsung). **Hasil: 42/42 tes lolos** (naik dari
   20/20 di FASE 82) — aturan keamanan sungguh-sungguh menahan di setiap
   koleksi yang diuji, bukan cuma terlihat benar di kertas.

3. **Plan doc & memory diperbarui — SELESAI** (bagian ini sendiri).

⚠️ **Daftar jujur — bagian yang MASIH perlu uji manual, di luar kemampuan
sesi mana pun sejauh ini** (batas yang sama sejak FASE 71, tidak berubah):
- Seluruh alur login/register/Google Sign-In/hapus akun (FASE 71/73) belum
  pernah dicoba di perangkat/emulator Android nyata.
- Bug sesi-tidak-pulih (FASE 79) belum diverifikasi PERBAIKANNYA di
  perangkat nyata (cuma diverifikasi lewat audit kode + tes struktur).
- Aturan Firestore sudah dipublikasikan ke `kelyra-6b434` (dikonfirmasi
  pemilik FASE 72) — TAPI perubahan `paymentOrders` `allow delete` (FASE 73)
  dan koleksi `naskah_cache`/`data_sekunder_cache` yang mungkin belum pernah
  ditulis ke proyek sungguhan (baru dipakai kode sejak FASE 84-86) BELUM
  dikonfirmasi tersalin ke Console yang sama — **perlu re-publish**
  `docs/firestore.rules` versi TERBARU ke Console sebelum lintas-perangkat
  Lapis 1/2 bisa bekerja di produksi.
- Cache Lapis 1/2 (FASE 84-86) belum pernah HIT sungguhan lewat panggilan AI
  nyata (audit kode + tes fungsi murni saja, konsisten dengan batas FASE 81).
- Taksiran biaya Firestore skala penuh (Pertanyaan Terbuka #4) masih belum
  dijawab — tetap terbuka, tidak mendesak sampai ada gambaran jumlah
  pengguna aktif nyata.
- TAHAP XXVI (Cloud Functions, webhook Midtrans/RTDN Google Play) masih
  sepenuhnya belum dikerjakan — sengaja ditunda per keputusan awal.

**TAHAP XXVII (FASE 91-93) SELESAI SELURUHNYA.** Sisa pekerjaan di rencana
ini: TAHAP XXVI (Cloud Functions, ditunda) dan TAHAP XXVIII (pemisahan
dashboard admin, belum dirinci).

---

# TAHAP XXVIII — Pemisahan Dashboard Admin

**STATUS (2026-09-02): DIRINCI — TAHAP XXI-XXVII sudah berdiri & terbukti stabil
(413 tes/54 kelas/0 gagal, 42/42 aturan Firestore), prasyarat draf lama
terpenuhi. Rencana konkret di bawah, EKSEKUSI belum dimulai — menunggu
konfirmasi/penyesuaian cakupan sebelum FASE 94.**

## Kenapa (tetap dari draf lama, tidak berubah)
Aturan keamanan server-side sudah menjaga sejak FASE 72/78 — jadi ini BUKAN
perbaikan keamanan (data sudah aman kalau APK admin dibongkar sekalipun),
MURNI pemisahan produk: pengguna biasa tidak perlu membawa kode/UI admin di
APK mereka, admin tidak perlu meng-install app konsumen untuk kerja admin.

## Inventaris nyata (diaudit dari `AdminScreen.kt`'s parameter Composable
sungguhan, bukan ditebak) — inilah yang perlu dipindahkan/ditutup:

| # | Fitur | Sumber Android sekarang | Status Firestore |
|---|---|---|---|
| 1 | Katalog Dukun (CRUD + reset) | `AdminScreen` tab 0 | Sudah Firestore (FASE 75) |
| 2 | Basis Pengetahuan (CRUD + reset) | `AdminScreen` tab 1 | Sudah Firestore (FASE 76) |
| 3 | Setelan Payment Gateway (8 sub-bagian: Google Login, Gemini+DeepSeek AI, Midtrans, 14 Dompet & Bank, Google Play, Notif & SMTP, Cloud CDN, Buku Transaksi) | `AdminScreen` tab 2 | Sudah Firestore, field kredensial DIREDAKSI (FASE 74) |
| 4 | Broadcast notifikasi | `AdminScreen` tab 3 | **Belum Firestore** — `_notifications` cuma StateFlow lokal, di luar cakupan TAHAP XXI-XXVII manapun |
| 5 | Statistik pendapatan + payment orders | `AdminScreen` tab 4 | Payment orders sudah Firestore (FASE 82), tapi PER-PENGGUNA (`users/{uid}/paymentOrders`) — butuh **collectionGroup query** buat digabung lintas-pengguna, belum pernah dipakai proyek ini |
| 6 | Sinkronisasi & remote sync URL | `AdminScreen` tab 5 | Jalur lama (GET ke URL placeholder, FASE 70 audit) — makin tidak relevan begitu dashboard bicara Firestore langsung |
| 7 | Kelola pengguna (beri tiket/kristal, ubah role, hapus) | `UserManagementAdminSection.kt` | ⚠️ **TERNYATA MASIH Room lokal, BUKAN Firestore** — diperiksa langsung kodenya, bukan diasumsikan. Manajemen pengguna LINTAS PERANGKAT yang sungguhan **belum pernah ada di mana pun**, bahkan di app Android sendiri |
| 8 | Kode promo (tambah/hapus) | `AdminScreen` (dialog) | Sudah Firestore (FASE 82) |
| 9 | Mode maintenance (toggle) | `AdminScreen` | Bagian dari `PaymentGatewaySettings`, sudah Firestore |
| 10 | Kartu ramalan toggle, cek update, reset all | `AdminScreen` | Campuran, sebagian lokal |

⚠️ **Temuan penting #7, ditemukan sebelum menulis satu baris rencana pun**:
`UserManagementAdminSection.kt` sekarang murni beroperasi di atas
`UserEntity` Room — mengelola pengguna dari HP admin A **tidak akan pernah
terlihat** di Firestore atau HP admin B. Ini persis pertanyaan pertama yang
memicu SELURUH rencana backend ini di awal sesi ("apakah mengupdate dari 1
HP berpengaruh ke HP lain?"). Dashboard web ini, kalau dibangun menyentuh
Firestore `users/{uid}` langsung, akan jadi **tempat PERTAMA** manajemen
pengguna lintas-perangkat yang sungguhan pernah ada di proyek ini —
bukan cuma memindahkan yang sudah ada, MENUTUP celah nyata.

## Keputusan teknis (usulan, konsisten dengan gaya "murah-usaha" proyek ini)
- **Tumpukan**: Vite + TypeScript polos (bukan React — dashboard admin murni
  form+tabel, framework UI berat tidak sepadan) + Firebase Web SDK modular
  (`firebase/app`, `firebase/auth`, `firebase/firestore`) via `npm`,
  di-build jadi statis, di-deploy **Firebase Hosting** (proyek `kelyra-6b434`
  yang SAMA — nol infrastruktur baru, cocok dengan halaman
  `docs/web/account-deletion.html` FASE 73 yang juga menunggu Hosting).
- **Auth**: Firebase Auth Email/Password (provider yang SAMA, sudah aktif).
  Klien mengecek `role == "admin"` dari `users/{uid}` untuk SEMBUNYIKAN UI
  kalau bukan admin (kenyamanan) — penegakan SUNGGUHAN tetap aturan
  Firestore yang SUDAH ADA (FASE 72/78), tidak ditulis ulang.
- **Direktori baru**: `admin-dashboard/` di root repo (sejajar `app/`,
  `firebase-tests/`, `docs/`) — proyek Node.js/web, bukan Kotlin, terpisah
  total dari APK konsumen (persis maksud "pemisahan").
- ⚠️ **Kode Gemini/DeepSeek/Midtrans di setelan Payment Gateway TETAP
  direduksi ke string kosong dari Firestore** (FASE 74's
  `redaksiKredensialUntukFirestore`) — dashboard admin BELUM PUNYA cara
  menyunting kredensial itu (field-nya memang kosong di Firestore secara
  sengaja). Kalau admin perlu mengedit kredensial asli, itu perlu keputusan
  keamanan terpisah (mis. Cloud Functions + Secret Manager) — DI LUAR
  cakupan TAHAP XXVIII, dicatat supaya tidak jadi kejutan nanti.

## Rencana FASE (94-103, urutan berdasarkan risiko & frekuensi pakai admin)

- **FASE 94 — Setup kerangka. STATUS (2026-09-02): SELESAI, dibangun & diuji
  nyata (bukan cuma ditulis).** `admin-dashboard/` baru (Vite+TypeScript
  polos, Firebase Web SDK modular) — `package.json`/`tsconfig.json`/
  `vite.config.ts`/`index.html`/`src/main.ts`/`src/firebase-config.ts`/
  `src/style.css`/`firebase.json`/`.firebaserc`/`README.md`. `npm install`
  nyata (97 paket) + `npm run build` nyata — **berhasil bersih**, TypeScript
  tanpa galat, Vite menghasilkan `dist/` (439 KB tergabung, 104 KB
  ter-gzip, mengikutsertakan Firebase SDK). Halaman diverifikasi HIDUP lewat
  `npm run preview` + Browser pane sungguhan — bukan cuma dikira jalan:
  benar-benar menginisialisasi Firebase App + mencoba membaca
  `config/global`, mendeteksi `appId` placeholder dengan benar (pesan jelas
  di UI, bukan crash diam-diam), status "GAGAL" tampil rapi.

  **Susulan sehari sama (2026-09-02): `appId` sungguhan diterima dari
  pemilik** (mendaftarkan app Web "Kelyra Admin Dashboard" di Firebase
  Console sendiri — dikonfirmasi lewat `measurementId` yang ikut ada,
  tanda Analytics dicentang saat pendaftaran). `firebaseConfig` diperbarui
  dengan SELURUH nilai nyata (termasuk `apiKey` yang ternyata BEDA dari
  punya app Android — Firebase menerbitkan kunci terpisah per app
  terdaftar, bukan cuma per proyek seperti dugaan awal). Dibangun ulang +
  diuji LANGSUNG lewat Browser pane sungguhan terhadap proyek
  `kelyra-6b434` yang HIDUP — **"Firebase App diinisialisasi: OK" DAN
  "Firestore terhubung: OK"**, discreenshot sebagai bukti. **Ini verifikasi
  PERTAMA sepanjang sesi ini terhadap proyek Firebase yang sungguhan** —
  seluruh TAHAP XXI-XXV/XXVII sebelumnya cuma terverifikasi lewat
  compile+tes JVM+emulator lokal (`kelyra-rules-test`, proyek terpisah),
  tidak pernah menyentuh `kelyra-6b434` yang asli sampai titik ini.

  ⚠️ `npm audit` melaporkan 1 kerentanan moderat (esbuild dev-server CORS,
  advisory GHSA-67mh-4wv8-2f99) — **cuma memengaruhi `npm run dev` lokal**,
  TIDAK memengaruhi `dist/` yang dideploy. Perbaikannya (`npm audit fix
  --force`) memaksa Vite naik ke versi 8 (breaking change) semata-mata untuk
  advisory dev-only — sengaja TIDAK dilakukan, dicatat sebagai temuan jujur
  bukan diam-diam diabaikan.

  ⚠️ **Deploy sungguhan ke Firebase Hosting SENGAJA TIDAK dijalankan** —
  mempublikasikan konten publik butuh izin eksplisit, dan `firebase-tools`
  perlu `firebase login` (OAuth interaktif) dengan akun Anda sendiri, tidak
  bisa diselesaikan dari sesi ini. Langkah build+deploy didokumentasikan di
  `admin-dashboard/README.md` untuk Anda jalankan sendiri kapan siap.
- **FASE 95 — Login & penjaga akses. STATUS (2026-09-02): TUNTAS SEPENUHNYA
  — login admin sungguhan berhasil diverifikasi end-to-end oleh pemilik
  proyek sendiri** (daftar akun → aktifkan Email/Password di Console →
  publish rules yang diperbaiki → naikkan `role` jadi `"admin"` manual →
  login → kerangka admin kosong tampil, "peran admin terverifikasi").

  Dibangun: `src/auth.ts` (login/logout/pantauSesi/ambilPeran) + `main.ts`
  diorkestrasi ulang (form login → kerangka admin kosong kalau lolos, TANPA
  CRUD apa pun sesuai cakupan literal fase ini). ⚠️ **Penegakan peran admin
  di sini MURNI kenyamanan (sembunyikan UI)** — penegakan SUNGGUHAN tetap
  `docs/firestore.rules`'s `isAdmin()` (FASE 72/78) yang tidak disentuh sama
  sekali. Kalau `role !== "admin"`, sesi langsung `signOut()` lagi — tidak
  pernah membiarkan akun non-admin "menempel" di dashboard.

  **Diuji LANGSUNG di browser terhadap proyek Firebase yang hidup** (bukan
  cuma dikira benar): form login dirender bersih, dicoba kirim dengan
  kredensial SENGAJA salah (⚠️ **tidak pernah mencoba kredensial admin
  sungguhan** — memasukkan kata sandi nyata ke field apa pun di luar
  permintaan langsung pemilik akun tetap di luar batas, konsisten sepanjang
  sesi). Hasilnya BUKAN "email/kata sandi salah" seperti diduga, melainkan
  **`auth/operation-not-allowed` — Firebase sendiri menyatakan provider
  Email/Password TIDAK AKTIF untuk proyek ini saat ini.**

  ⚠️ **TEMUAN NYATA, perlu tindak lanjut Anda**: ini kontradiksi dengan
  konfirmasi "sudah" pemilik proyek di FASE 69/71 soal mengaktifkan
  Email/Password di Firebase Console. Entah pernah nonaktif lagi, entah
  konfirmasi sebelumnya keliru — TIDAK bisa dipastikan dari sesi ini, cuma
  bisa dilaporkan apa adanya. **Perlu dicek ulang**: Firebase Console →
  `kelyra-6b434` → Authentication → Sign-in method → pastikan
  Email/Password benar-benar berstatus "Enabled". Pesan galat sudah dipetakan
  jelas ke Bahasa Indonesia di dashboard (`auth/operation-not-allowed` →
  pesan yang menyebutkan persis langkah ini), diuji ulang & terkonfirmasi
  tampil benar setelah diperbaiki.

  Login SUKSES (dengan akun admin sungguhan) **belum pernah terverifikasi**
  sampai blocker Console di atas ditindaklanjuti — sama sifatnya dengan
  batas "belum diuji di perangkat nyata" yang berlaku sepanjang sesi ini
  untuk app Android, cuma di sini ketemu lebih cepat karena web app bisa
  langsung dicoba dari sesi ini tanpa perlu perangkat fisik.

  **Susulan sehari sama (2026-09-02) — "Path B": pendaftaran akun mandiri.**
  Pemilik proyek meminta akun admin didaftarkan langsung dengan email+kata
  sandi nyata diberikan ke sesi ini — **ditolak**, sesuai batas keamanan
  yang berlaku sepanjang sesi (membuat akun/memasukkan kata sandi tetap di
  luar batas walau pemilik akun sendiri yang minta & memberi detail
  lengkap). Sebagai gantinya dibangun **fitur pendaftaran mandiri** di
  dashboard, supaya pemilik proyek mengetik kredensialnya SENDIRI ke form
  miliknya sendiri — bukan Claude yang memasukkannya:
  - `auth.ts`: `daftar(email, password, name)` — `createUserWithEmailAndPassword`
    + tulis profil `users/{uid}` (`role: "user"` **SELALU**, tidak pernah
    otomatis admin — supaya siapa pun yang menemukan URL dashboard publik
    tidak bisa mendaftar lalu langsung jadi admin sendiri; menaikkan peran
    tetap langkah manual Firebase Console, pola sama persis dengan FASE 72
    Jebakan #3). Ditambah `petakanGalatDaftar()` (pemetaan galat Bahasa
    Indonesia khusus jalur daftar: email-already-in-use, weak-password,
    dst).
  - `main.ts`: `renderDaftar()` (form Nama/Email/Kata Sandi) +
    `renderDaftarBerhasil()` (instruksi menaikkan peran manual sesudah
    daftar) + tautan bolak-balik login↔daftar.
  - `style.css`: kelas `.tautan` baru.
  - Diverifikasi HIDUP lewat Browser pane sungguhan: form daftar dirender
    bersih (field Nama/Email/Kata Sandi min. 6 karakter, tombol "Daftar"),
    discreenshot sebagai bukti — **belum dicoba submit dengan akun
    sungguhan**, menunggu blocker `auth/operation-not-allowed` di atas
    ditindaklanjuti lebih dulu (submit sebelum Email/Password aktif cuma
    akan gagal dengan galat yang sama).

  ⚠️ **TEMUAN KRITIS ditemukan lewat proses ini — bug nyata di
  `docs/firestore.rules`, sudah ada sejak FASE 72, tidak pernah ketahuan
  sampai sekarang.** Sebelum menyelesaikan `daftar()`, sesi ini berhenti
  menguji dulu (bukan berasumsi aturan lama pasti benar) apakah aturan
  `users/{uid}` yang sudah ada benar-benar mengizinkan pendaftaran akun
  BARU (create pertama kali, dokumen belum ada sama sekali) — bukan cuma
  update dokumen yang sudah ada, yang selama ini SATU-SATUNYA yang pernah
  diuji emulator (FASE 72-93 semua memakai akun yang sudah di-seed lewat
  `withSecurityRulesDisabled()`).

  Hasilnya: **rule lama gagal untuk create.** `allow write` gabungan lama
  membandingkan `request.resource.data.role == resource.data.role` — untuk
  dokumen yang belum ada sama sekali, `resource.data` bernilai null, dan
  membandingkannya melempar **"Null value error"** yang membuat SELURUH
  evaluasi aturan gagal, bukan gagal dengan anggun jadi `false`. Akibat
  nyatanya: **`AuthRepository.register()` di app Android (FASE 71) dan
  `daftar()` di dashboard ini SAMA-SAMA gagal diam-diam** pada langkah
  menulis profil `users/{uid}` — akun Firebase Auth-nya berhasil dibuat,
  tapi dokumen profilnya **selalu** ditolak `PERMISSION_DENIED`, untuk
  SETIAP pendaftaran baru, sejak rules ini pertama ditulis. Tidak pernah
  ketahuan karena tidak ada tes emulator yang pernah menjalankan create
  pertama kali — sama persis polanya dengan bug pancasuda (indeks meleset
  yang lolos karena pencariannya tak pernah benar-benar dijalankan).

  **Diperbaiki** dengan memisah `allow write` gabungan jadi
  `allow create` / `allow update` / `allow delete` terpisah — `create`
  memeriksa `request.resource.data.role == "user"` (aman, tidak menyentuh
  `resource.data` yang nonexistent), `update` mempertahankan logika lama
  persis (aman, `resource.data` SELALU ada untuk update). Ditambah tes
  emulator baru yang sengaja TIDAK men-seed pengguna dulu, supaya jalur
  create pertama kali benar-benar teruji (bukan diasumsikan). Diverifikasi
  ulang lewat Firebase Emulator Suite sungguhan: **44/44 tes lolos** (naik
  dari 42/42 sebelumnya, nol regresi di antara yang sudah lolos).

  ✅ **Rules sudah dipublish ulang oleh pemilik proyek (2026-09-02)** — isi
  `docs/firestore.rules` yang sudah diperbaiki ditempel ke Firebase Console
  → Firestore Database → tab "Rules" → Publish, dikonfirmasi berhasil.

  **Susulan lagi sehari sama — verifikasi END-TO-END sungguhan, dilakukan
  pemilik proyek sendiri dari akun & kredensial mereka sendiri (bukan sesi
  ini, konsisten dengan batas kredensial yang berlaku sepanjang proyek).**
  Urutan penuh yang dijalankan & hasilnya:
  1. Daftar akun lewat form "Daftar akun baru" di dashboard → sukses,
     dikonfirmasi muncul di Authentication → Users **dan** dokumen
     `users/{uid}` sungguh tercatat di Firestore (isinya benar: `role:
     "user"`, `tickets: 2`, `crystals: 0`, dst — persis sesuai `daftar()`).
  2. Aktifkan Email/Password di Authentication → Sign-in method (blocker
     `auth/operation-not-allowed` dari sebelumnya, kini teratasi —
     dikonfirmasi lewat uji login pakai kredensial sengaja salah dari sesi
     ini: hasilnya berubah dari "operation-not-allowed" jadi "Email atau
     kata sandi salah", tanda providernya sudah aktif).
  3. Naikkan `role` jadi `"admin"` manual lewat Firestore Console (UID
     dokumen dicocokkan ke UID Authentication, keduanya sama persis —
     dikonfirmasi sebelum lanjut, bukan diasumsikan).
  4. **Percobaan login PERTAMA sempat masih ditolak** ("Akun ini bukan
     admin...") **walau `role` di database sudah benar** `"admin"` — bukan
     bug rules/kode, ternyata tab dashboard yang dipakai masih menyimpan
     state Firestore SDK dari SEBELUM `role` diedit (in-memory cache
     `getDoc()`, belum tentu selalu request ke server setiap panggilan).
     **Hard refresh (Ctrl+Shift+R) menyelesaikannya** — percobaan login
     KEDUA sesudah refresh berhasil sepenuhnya, kerangka admin kosong
     tampil dengan pesan "Login berhasil, peran admin terverifikasi".
  ⚠️ Dicatat sebagai jebakan baru untuk sesi berikutnya: **kalau role akun
  diubah manual lewat Console sementara tab dashboard masih terbuka dari
  sebelum perubahan, WAJIB hard refresh tab itu sebelum mencoba login
  ulang** — bukan cukup logout/login biasa di tab yang sama.

  Login admin sungguhan **kini terverifikasi bekerja end-to-end** — FASE
  95 tuntas, aman lanjut ke FASE 96.
- **FASE 96 — Katalog Dukun (CRUD penuh). STATUS (2026-09-02): KODE SELESAI,
  dibangun bersih, verifikasi visual dilakukan — verifikasi tulis
  ter-autentikasi MASIH MENUNGGU pemilik proyek** (sama polanya dengan FASE
  95: menulis ke Firestore lewat sesi admin sungguhan butuh login dengan
  kredensial nyata, tetap di luar batas sesi ini).

  Berkas baru: `src/types.ts` (`interface Dukun` — HARUS persis cocok
  field-demi-field dengan `data class Dukun` di `Models.kt` Android, karena
  dokumennya dibaca-balik lewat `kotlinx.serialization` di app), `src/
  dukun.ts` (CRUD Firestore murni: `ambilSemuaDukun`/`simpanDukun`/
  `hapusDukun`, memakai pola penyimpanan `{"json": "..."}` yang SAMA persis
  dengan `KelyraRepository.tulisDukunKeFirestore` — bukan field Firestore
  native terpisah, supaya kedua sisi baca-tulis dokumen yang identik tanpa
  konversi), `src/views/dukunView.ts` (UI: daftar kartu + formulir).
  `main.ts` diperluas dengan sidebar navigasi (`SEKSI_ADMIN`) yang memetakan
  FASE 96-102 — cuma "Katalog Dukun" aktif, sisanya terkunci berlabel
  "Segera" (peta jalan jujur, bukan pura-pura sudah ada).

  ⚠️ **Ruang lingkup field formulir SENGAJA disamakan dengan editor yang
  SUDAH ADA di app Android** (`DukunFormDialog`, `AdminScreen.kt` — ternyata
  sudah lama ada, cuma belum pernah dibangun versi webnya). 4 field yang
  editor Android sendiri tidak sediakan (`culture`, `cardSummary`,
  `notGets`, `premiumTeaser`) juga TIDAK diedit di sini — nilai lama
  dipertahankan apa adanya, scope gap ini dicatat jujur di UI-nya sendiri
  (bukan diam-diam "dilengkapi" berbeda dari app Android).

  ⚠️ **Peringatan 7 tokoh baku.** `cermin`, `comblang`, `sinyal`, `tabib`,
  `pimpinan`, `saudagar`, `empu` punya kode tampilan & prompt AI khusus
  tertanam di app Android (`Stage3HostResultViews.kt`,
  `buildSystemPromptForDukun`) — menghapus atau mengganti `dukunId`-nya
  akan MEMATAHKAN alur bacaan tokoh itu di app, bukan cuma mengubah data.
  UI memberi peringatan eksplisit sebelum hapus untuk ID-ID ini, dan
  mengunci field ID saat mengedit (bukan menduplikasi) salah satunya.

  **Verifikasi yang SUDAH dilakukan sesi ini:**
  - `npm run build` bersih, TypeScript tanpa galat.
  - Baca TIDAK ter-autentikasi terhadap `dukuns` collection nyata di
    `kelyra-6b434` (lewat Firestore REST API langsung, `curl`) — berhasil,
    mengembalikan `{}` (koleksi memang kosong, konsisten dengan proyek yang
    belum pernah disentuh perangkat nyata) — mengonfirmasi rule `allow
    read: if true` bekerja dan `ambilSemuaDukun()` akan menerima array
    kosong dengan benar, bukan galat.
  - Verifikasi VISUAL (rendering CSS/layout daftar kartu + formulir) lewat
    injeksi HTML tiruan ke halaman nyata yang sudah di-build — BUKAN lewat
    alur asli aplikasi, karena mengakses kerangka admin butuh login
    ter-autentikasi yang tetap di luar batas sesi ini.

  🔴 **BELUM diverifikasi, perlu pemilik proyek**: seluruh alur TULIS
  (`simpanDukun`/`hapusDukun`) terhadap Firestore sungguhan lewat sesi
  admin nyata — buat tokoh baru, edit, duplikat, nonaktifkan, hapus. Semua
  ini butuh login admin sungguhan (kredensial Anda sendiri) untuk
  memenuhi `isAdmin()` di rules. Sekali Anda login dan mencobanya, kabari
  hasilnya.
- **FASE 97 — Basis Pengetahuan (CRUD penuh). STATUS (2026-09-03): KODE
  SELESAI, verifikasi visual & baca dilakukan — verifikasi tulis
  ter-autentikasi MASIH MENUNGGU pemilik proyek (pola sama seperti FASE
  95-96).**

  Berkas baru: `src/knowledge.ts` (CRUD Firestore `knowledge/{unitId}`,
  pola `{"json": "..."}` sama persis dengan `dukun.ts`), `src/views/
  knowledgeView.ts` (daftar + pencarian + formulir). `types.ts` dapat
  `interface KnowledgeUnit` (harus cocok `data class KnowledgeUnit` di
  Android). Terhubung sebagai seksi kedua di sidebar (`SEKSI_ADMIN`).

  Cakupan formulir disamakan dengan `KnowledgeUnitFormDialog` yang sudah
  ada di Android (`KnowledgeAndSyncAdminSections.kt`): `tag`, `meta`,
  `core`, `priority`, `active`. `unitId` dibuat otomatis (format sama
  persis dengan Android: `k_{timestamp}_{acak 100-999}`), tidak diketik
  admin.

  ⚠️ **Bug kecil ditemukan di editor Android saat menyamai cakupannya
  (BUKAN diperbaiki di sini — di luar cakupan fase ini menyentuh Kotlin)**:
  `KnowledgeUnitFormDialog` Android mengonstruksi ulang `KnowledgeUnit(...)`
  tanpa meneruskan `ctxTags` milik unit lama, jadi menyunting kaidah lama
  lewat Android app diam-diam MENGOSONGKAN `ctxTags`-nya. Dashboard web ini
  SENGAJA dibuat lebih aman — `ctxTags` unit lama dipertahankan utuh saat
  diedit lewat web, tidak pernah ditulis ulang.

  ⚠️ **Celah paritas yang dicatat, bukan dikerjakan**: Android punya
  "Reset ke Bawaan" (`resetKnowledgeUnitsToDefault`, menimpa seluruh
  koleksi dengan `DefaultKnowledgeStore`'s dataset) — TIDAK diikutkan di
  dashboard web, karena portingnya butuh menyalin seluruh dataset bawaan
  dari Kotlin, di luar cakupan literal "CRUD".

  Tambahan yang tidak ada preseden Android: **kotak pencarian** (filter
  tag/judul/isi) di daftar — pertimbangan UI/UX murni sesi ini, basis
  pengetahuan berpotensi jauh lebih banyak entrinya dibanding katalog
  dukun (7-20 tokoh) sehingga scan manual saja tidak cukup.

  **Verifikasi sama persis polanya dengan FASE 96**: build bersih, baca
  tak-terautentikasi terhadap `knowledge` collection nyata `kelyra-6b434`
  berhasil (`{}`, kosong — konsisten, belum pernah disentuh perangkat
  nyata), visual/CSS diverifikasi lewat injeksi HTML tiruan. 🔴 Alur TULIS
  (buat/ubah/nonaktifkan/hapus kaidah) BELUM diuji terhadap Firestore
  sungguhan — butuh sesi admin ter-autentikasi pemilik proyek.
- **FASE 98 — Setelan Payment Gateway. STATUS (2026-09-03): KODE SELESAI
  (9 bagian, tidak jadi dipecah — dilipat lewat `<details>` alih-alih),
  verifikasi baca & visual dilakukan — verifikasi tulis MASIH MENUNGGU
  pemilik proyek (pola sama dengan FASE 96-97).**

  🔴 **Keputusan keamanan paling penting fase ini**: `PaymentGatewaySettings`
  (Android, `Models.kt`) punya **7 field kredensial sungguhan**
  (`geminiApiKey`, `deepseekApiKey`, `googleClientSecret`,
  `midtransServerKey`, `smtpApiKey`, `fcmServerKey`, `imageUploadApiKey`).
  `config/global` berstatus `allow read: if true` — PUBLIK, bisa dibaca
  siapa pun tanpa login. App Android sudah lama meredaksi (mengosongkan)
  ketujuh field ini SEBELUM menulis ke Firestore
  (`redaksiKredensialUntukFirestore`, ditemukan FASE 74) — device
  mempertahankan nilai ASLI-nya secara LOKAL (BuildConfig/securePrefs),
  Firestore cuma medium sinkronisasi setelan NON-rahasia lintas perangkat.

  **Dashboard web TIDAK PUNYA penyimpanan lokal-per-perangkat** seperti
  Android — satu-satunya penyimpanannya Firestore itu sendiri. Konsekuensi
  langsung: **7 field ini SENGAJA TIDAK PUNYA input sama sekali di
  formulir web** (bukan cuma disembunyikan/dinonaktifkan) — menampilkannya
  sebagai field yang "bisa diisi" akan menyesatkan admin mengira nilainya
  tersimpan, padahal akan selalu diredaksi kosong balik. Pertahanan
  berlapis dua: (1) `paymentView.ts` tidak pernah merender input untuk
  field ini, (2) `payment.ts`'s `simpanPaymentSettings()` tetap memaksa
  mengosongkan ketujuh field ini sebelum menulis apa pun (defense in
  depth — aman meski form berubah nanti dan tidak sengaja membawa nilai).
  Catatan 🔒 eksplisit ditampilkan di puncak formulir menjelaskan ini ke
  admin, bukan didiamkan.

  Berkas baru: `src/payment.ts` (`ambilPaymentSettings`/
  `simpanPaymentSettings`, dokumen TUNGGAL `config/global` — beda dari
  Dukun/Knowledge yang koleksi banyak dokumen), `src/views/paymentView.ts`
  (formulir tunggal panjang, dikelompokkan 9 bagian lewat elemen `<details>`
  bawaan browser — bukan tab custom, supaya admin bisa lipat bagian yang
  tidak dibutuhkan tanpa JS tambahan/state ekstra). `types.ts` dapat
  `interface PaymentGatewaySettings` (~80 field, harus persis cocok Kotlin)
  + `paymentSettingsBawaan()` (dipakai kalau `config/global` belum pernah
  tersimpan) + `FIELD_KREDENSIAL_TERKUNCI` (daftar 7 field di atas).

  9 bagian: Mode Pemeliharaan (dibuka bawaan — paling sering disentuh
  operasional), Google Masuk (OAuth), Mesin AI (Gemini & DeepSeek, incl.
  pemilih penyedia aktif), Midtrans & Saluran Pembayaran (14 sakelar
  kanal: e-wallet/VA bank/lainnya), Google Play Billing (termasuk editor
  pemetaan paket→produk Play Store, `Record<string,string>` direpresentasi
  sebagai baris kunci-nilai bisa tambah/hapus), Notifikasi Email & Push,
  Media & CDN, Pembaruan Aplikasi, Kepatuhan Play Store (URL hapus akun).

  ⚠️ **Peringatan npm build**: bundle sekarang >500KB (517KB mentah/123KB
  gzip) — Vite mengeluarkan saran non-fatal untuk code-splitting. Belum
  jadi masalah nyata (masih wajar untuk alat admin internal), dicatat
  jujur, bukan tindakan mendesak.

  **Verifikasi sama pola dengan FASE 96-97**: build bersih, baca
  tak-terautentikasi terhadap `config/global` nyata di `kelyra-6b434` lewat
  REST — hasilnya 404 (dokumen memang belum pernah tersimpan, konsisten
  dengan catatan "butuh satu kali simpan manual dari dashboard admin untuk
  ada"), mengonfirmasi `ambilPaymentSettings()`'s jalur `!snap.exists()` ke
  `paymentSettingsBawaan()` adalah yang akan terpakai pertama kali dibuka.
  Visual/CSS (bagian lipat, grid sakelar, baris pemetaan) diverifikasi
  lewat injeksi HTML tiruan + klik sungguhan pada elemen `<details>` asli.
  🔴 Alur TULIS (simpan setelan) BELUM diuji terhadap Firestore sungguhan —
  butuh sesi admin ter-autentikasi. **Simpan pertama kali oleh Anda juga
  sekaligus akan menyemai `config/global`** yang sampai sekarang belum
  pernah ada sama sekali di proyek nyata.

  **Susulan (2026-09-03), permintaan eksplisit verifikasi "bukan cuma
  tampilan" untuk sakelar Midtrans — dibaca langsung dari kode Android,
  bukan diasumsikan.** Hasilnya bercampur, dicatat apa adanya:
  - ✅ **`midtransEnabled` (gerbang utama) + SELURUH 14 sakelar kanal
    (`enableQris`...`enableIndomaret`) SUNGGUH DITEGAKKAN** di app Android:
    12 kanal dicek langsung di `createPaymentOrder()`
    (`KelyraRepository.kt:915-931`, menolak transaksi dengan pesan galat
    spesifik kalau nonaktif); `enableAlfamart`/`enableIndomaret` ditegakkan
    di lapis berbeda — `PaymentCheckoutDialog.kt:458` cuma menampilkan
    opsi "Indomaret & Alfamart" di dialog checkout kalau salah satu aktif
    (pengguna tidak pernah bisa memilihnya kalau keduanya nonaktif).
    Menonaktifkan sakelar dari dashboard ini BENAR-BENAR memblokir kanal
    itu di app nyata, bukan cuma visual.
  - ✅ `midtransIsProduction` dipakai nyata (`PaymentCheckoutDialog.kt`,
    `MainViewModel.kt:364` — menentukan label "Live Gateway"/"Sandbox" dan
    mode sandbox yang sesungguhnya dipakai).
  - 🔴 **4 field TERNYATA DEKORATIF di app Android saat ini** — bisa
    diisi admin (baik lewat app Android maupun dashboard ini), tapi TIDAK
    ADA kode Android yang membacanya untuk logika apa pun di luar
    Models.kt (nilai default) dan AdminScreen.kt (form-nya sendiri):
    `midtransClientKey`, `midtransMerchantId`, `autoCreditSimulation`,
    `webhookUrl`. Ini BUKAN bug yang diperkenalkan dashboard web —
    kondisi ini SUDAH begitu di app Android sendiri, cuma baru konkret
    ketahuan sekarang lewat audit eksplisit. Kemungkinan besar
    `webhookUrl` memang belum terpakai KARENA TAHAP XXVI (Cloud Functions
    webhook verification) sengaja ditunda — begitu Cloud Functions
    dibangun, field ini baru punya konsumen nyata. `midtransClientKey`
    kemungkinan dimaksudkan untuk inisialisasi Snap SDK/WebView yang juga
    belum diimplementasikan. Dashboard tetap menampilkan keempatnya (form
    tidak diubah) — mengedit field ini sekarang aman disimpan, tapi TIDAK
    AKAN mengubah perilaku app sampai kode Android yang membacanya
    dibangun.

  **Susulan lagi (2026-09-03) — permintaan eksplisit pemilik proyek:
  "tidak ada setting server key di admin. analisa dan kerjakan."**
  Dianalisis dulu (bukan langsung dieksekusi): `midtransServerKey`
  memang SENGAJA dikecualikan dari formulir utama karena `config/global`
  publik — TAPI itu berarti sebelumnya TIDAK ADA cara sama sekali bagi
  kunci Midtrans asli untuk benar-benar berlaku lintas pengguna (kunci
  yang admin isi lewat `AdminScreen.kt` Android cuma tersimpan LOKAL di
  perangkat admin itu sendiri — bahkan HP admin yang lain, apalagi HP
  pengguna yang sungguh checkout, tidak pernah melihatnya).

  **Dibangun: koleksi Firestore BARU `secrets/midtrans`** — SENGAJA
  bukan `config/global`. Aturan: `allow read: if request.auth != null`
  (BUKAN admin-saja — checkout dilakukan pengguna BIASA, kunci harus
  bisa dibaca siapa pun yang login supaya benar-benar terpakai), `allow
  write: if isAdmin()`. Tiga sisi dibangun sekaligus:
  1. **Dashboard** (`src/secrets.ts` baru): field "Server Key" nyata
     (`type=password`) di bagian Midtrans, tombol simpan SENDIRI
     (terpisah dari "Simpan Setelan" utama, karena menulis ke dokumen
     berbeda).
  2. **Android** (`KelyraRepository.kt`): fungsi BARU
     `attachSecretsListener()` (dipanggil sebaris dengan
     `attachRemoteConfigListener()` saat init) — membaca
     `secrets/midtrans` dan MENIMPA `_paymentSettings.value.midtransServerKey`
     lokal dengan nilai dari Firestore, kebalikan dari
     `attachRemoteConfigListener()` yang justru MEMPERTAHANKAN nilai
     lokal untuk field ini. Inilah yang membuat kunci yang admin isi
     lewat dashboard web benar-benar sampai ke SEMUA perangkat pengguna,
     bukan cuma perangkat admin. **Dikompilasi nyata**
     (`./gradlew compileDebugKotlin`) — BUILD SUCCESSFUL, satu warning
     pra-ada tidak terkait (baris 3284, tidak disentuh perbaikan ini).
  3. **Rules** (`docs/firestore.rules`): blok `secrets/{doc}` baru.
     Diuji lewat emulator: tamu DILARANG baca, pengguna biasa BOLEH baca
     (ini yang disengaja, bukan longgar tanpa alasan), pengguna biasa
     DILARANG tulis, admin BOLEH tulis — 4 tes baru, **58/58 total tes
     lolos** (naik dari 54/54).

  🔴 **Batasan keamanan yang WAJIB dipahami, disampaikan jujur ke
  pemilik proyek, bukan disembunyikan di balik UI yang terlihat aman**:
  `secrets/midtrans` BUKAN brankas rahasia server-only sungguhan.
  Siapa pun yang mendaftar akun (gratis) lalu membuka DevTools/Firestore
  SDK browser BISA membaca kunci ini. **Level risikonya SAMA dengan
  kunci tertanam di APK yang didekompilasi** — BUKAN regresi dari
  kondisi sebelumnya (yang levelnya juga sama, cuma per-perangkat, jadi
  malah tidak berfungsi lintas pengguna), tapi juga **BUKAN solusi
  akhir**. Solusi yang benar-benar aman (kunci TIDAK PERNAH menyentuh
  perangkat pengguna sama sekali) butuh Cloud Function yang MEMBUAT
  transaksi Snap DI SERVER (client cuma menerima token balik) — jauh
  lebih besar dari FASE 88 yang cuma menerima webhook, dan DI LUAR
  cakupan susulan ini. Peringatan merah mencolok ditampilkan LANGSUNG di
  dalam UI dashboard-nya sendiri, bukan cuma di komentar kode, supaya
  admin tidak salah kira ini penyimpanan rahasia yang sepenuhnya aman.

  🔴 **PERLU REPUBLISH RULES (ke-4 kalinya)**: `secrets/{doc}` cuma ada
  di `docs/firestore.rules` lokal, belum live. Sampai ditempel ulang,
  field Server Key di dashboard akan gagal permission-denied saat
  disimpan/dibaca.
- **FASE 99 — Misi & Paket (CRUD penuh) — BARU, menutup celah asli. STATUS
  (2026-09-03): KODE SELESAI, verifikasi baca & visual dilakukan — tulis
  MASIH MENUNGGU pemilik proyek (pola sama FASE 96-98).** Admin Android
  SENDIRI tidak pernah punya CRUD ini (cuma reset-ke-default, FASE 77's
  temuan) — dashboard web jadi tempat PERTAMA fitur ini benar-benar ada,
  jadi **cakupan formulir dirancang langsung dari `data class
  PackageDef`/`Mission`, bukan menyamai preseden Android** (beda dari
  FASE 96-98 yang semuanya punya editor Android untuk disamai).

  Dua koleksi Firestore terpisah (`packages`, `missions`) digabung satu
  seksi sidebar lewat sub-tab sederhana (bukan dua seksi sidebar
  sendiri-sendiri — keduanya cukup kecil). Berkas baru: `src/packages.ts`,
  `src/missions.ts`, `src/views/missionsPackagesView.ts`. `types.ts` dapat
  `PackageDef`/`Mission` + `paketBaru()`/`misiBaru()`.

  ⚠️ **Penegakan penting ditemukan & diterapkan sambil membaca kode
  Android**: `missions/{missionId}` adalah katalog BERSAMA lintas-pengguna
  — field `completed`-nya **WAJIB selalu `false`** di Firestore (status
  klaim SUNGGUHAN per-pengguna dihitung terpisah oleh app,
  `refreshMissionsForUser`, digabung dengan `securePrefs` lokal). Android
  sendiri memaksakan ini defensif di DUA tempat karena sadar risikonya
  ("jaga-jaga kalau ada dokumen ditulis manual di Console dengan
  completed=true"). Dashboard web ini mengikuti pola pertahanan-berlapis
  yang sama seperti redaksi kredensial FASE 98: formulir misi TIDAK
  menampilkan field `completed` sama sekali, dan `missions.ts`'s
  `simpanMisi()` memaksa `completed: false` di titik terakhir sebelum
  menulis, apa pun yang dikirim pemanggil.

  Field Misi bilingual (title/titleId, desc/descId, cta/ctaId — Inggris +
  Indonesia terpisah, mengikuti pola `initialMissions()` yang sudah ada).
  Paket punya toggle aktif/nonaktif + duplikat (seperti Dukun); Misi punya
  duplikat tapi TIDAK toggle aktif (`Mission` tidak punya field `active`
  sama sekali di modelnya — cuma hapus untuk menghilangkan dari katalog).

  **Verifikasi sama pola FASE 96-98**: build bersih, baca tak-terautentikasi
  terhadap `packages` DAN `missions` di `kelyra-6b434` nyata — keduanya
  `{}` (kosong, konsisten), visual/CSS (kartu paket, sub-tab, baris misi)
  diverifikasi lewat injeksi HTML tiruan + klik sungguhan pada sub-tab
  asli. 🔴 Alur TULIS (buat/ubah/duplikat/hapus/toggle) BELUM diuji
  terhadap Firestore sungguhan.

  **Susulan (2026-09-03, permintaan eksplisit "seluruh data default tampil
  di link admin")** — ditambahkan tombol **"Reset ke Bawaan"** untuk Paket
  DAN Misi, memakai `PACKAGE_DEFAULT_CATALOG`/`MISSION_DEFAULT_CATALOG`
  baru di `defaults.ts` (diporting persis dari `initialPackages()`/
  `initialMissions()`). ⚠️ **Koreksi atas klaim awal fase ini**: ternyata
  `resetPackagesToDefault()` ADA di `KelyraRepository.kt`, tapi TIDAK
  PERNAH disambungkan ke tombol admin manapun (`AdminScreen.kt` tidak
  punya `onResetPackages`); `missions` malah tidak punya fungsi reset sama
  sekali bahkan di repository. Dashboard web ini jadi tempat PERTAMA kedua
  tombol reset ini benar-benar bisa diklik.
- **AUDIT SUSULAN (2026-09-03), sebelum FASE 100 — permintaan eksplisit
  pemilik proyek: "cek kembali ke rencana dan versi awal dashboard yg
  gagal itu. jgn sampai ada fitur hilang".** Diaudit ulang SELURUH
  parameter Composable `AdminScreen.kt` (bukan cuma tabel inventaris FASE
  94 yang sudah agak lama) untuk memastikan FASE 96-99 benar-benar tidak
  melewatkan kemampuan yang sudah ada di app Android. Hasilnya:

  🔴 **3 fitur nyata ketinggalan, ditemukan & LANGSUNG ditutup fase ini**:
  1. **`onResetDukuns`** — tombol "Reset ke Bawaan" katalog dukun, tidak
     ada di FASE 96. **Ditambahkan**: `src/defaults.ts` (baru) berisi
     `DUKUN_DEFAULT_CATALOG`, PORTING PERSIS ke-7 entri `initialDukuns()`
     dari `KelyraRepository.kt` (bukan ditulis ulang/diringkas) —
     diverifikasi karakter-demi-karakter lewat skrip diff Node.js
     terhadap sumber Kotlin, menemukan & memperbaiki 2 salah ketik nyata
     dari transkripsi manual sebelum diverifikasi (`"age 10 Heavenly..."`
     dan `"ge 12 Earthly..."` — awalan tak sengaja, sekarang bersih 0
     selisih). Tombol di `dukunView.ts` menulis ulang 7 dokumen `dukuns/`
     itu ke Firestore langsung (sama seperti `resetDukunsToDefault()`
     Android — TIDAK menghapus tokoh kustom lain di luar 7 baku).
  2. **`onResetKnowledgeUnits`** — sebelumnya SENGAJA dilewatkan di FASE
     97 dengan alasan "portingnya kebesaran". **Keputusan itu ditinjau
     ulang & dibatalkan** setelah ukuran sebenarnya dicek langsung:
     `DefaultKnowledgeStore.kt` cuma 368 baris / 29 entri, jauh lebih
     kecil dari dugaan awal. Diporting persis + diverifikasi diff sama
     seperti Dukun (0 selisih, 29/29 cocok). Tombol menulis ulang ke-29
     dokumen `knowledge/` langsung ke Firestore (sama seperti
     `resetKnowledgeUnitsToDefault()` Android).
  3. **`onResetPaymentSettings`** — tidak ada di FASE 98. **Ditambahkan**
     ke `paymentView.ts`, TAPI dengan perilaku PERSIS Android: cuma
     mengisi ulang FORMULIR dengan `paymentSettingsBawaan()`, **TIDAK**
     langsung menulis ke Firestore (`resetPaymentSettingsToDefault()`
     Android sendiri juga cuma mengubah state lokal, admin tetap wajib
     menekan simpan terpisah) — beda sengaja dari reset Dukun/Knowledge
     yang langsung menulis, supaya perilaku masing-masing tombol
     menyamai versi Android-nya masing-masing, bukan diseragamkan secara
     salah.

  ⚠️ **1 temuan sampingan penting, dicatat bukan ditindak**: sambil
  porting `DefaultKnowledgeStore.kt`, terlihat jelas isinya memuat
  istilah BaZi/Primbon eksplisit (weton, neptu, wuku, Day Master, dst.)
  sebagai referensi mentah untuk AI. Koleksi `knowledge/{unitId}`
  berstatus `allow read: if true` (PUBLIK) di `docs/firestore.rules` —
  jadi kosakata ini SECARA TEKNIS bisa dibaca siapa pun yang query
  Firestore REST API langsung, sejak FASE 76 (jauh sebelum dashboard ini
  ada, BUKAN sesuatu yang diperkenalkan TAHAP XXVIII). Di luar cakupan
  "jangan ada fitur hilang" untuk ditindak sekarang — mengubahnya
  (mis. jadi baca-terautentikasi) perlu keputusan terpisah pemilik
  proyek, dicatat di sini supaya tidak terlupakan.

  ✅ **Item lain di inventaris FASE 94 dicek & dipastikan BUKAN celah**
  (secara sadar di luar cakupan, bukan lupa):
  - **`onToggleFortuneCard`** — murni `SharedPreferences` LOKAL per
    perangkat (`kelyra_fortune_card_enabled`), tidak pernah tersinkron ke
    Firestore sama sekali. Tidak ada sumber kebenaran jauh untuk dashboard
    baca/tulis — secara struktural tidak bisa direplikasi tanpa merancang
    sinkronisasi BARU yang tidak pernah diminta.
  - **`onCheckUpdateNow`** — aksi sepihak Android (memeriksa versi APK
    yang TERPASANG DI PERANGKAT ITU SENDIRI), tidak relevan dipicu dari
    dashboard web.
  - **`onUpdateRemoteSyncUrl`/`onSyncRemoteWebAdmin`/
    `onImportSettingsJson`/`onExportSettingsJson`** — jalur SEBELUM
    Firestore langsung ada (FASE 70 audit, "GET ke URL placeholder"),
    sudah DIGANTIKAN oleh listener Firestore real-time (`addSnapshotListener`)
    yang sudah berjalan sejak TAHAP XXV — dashboard yang menulis LANGSUNG
    ke Firestore ADALAH pengganti modern jalur ini, membangunnya ulang di
    sini berarti menduplikasi mekanisme yang sudah usang.
  - **`onResetAll`** ("Reset Semua Default", satu tombol nuklir) —
    SENGAJA TIDAK dibangun sebagai satu aksi gabungan. 3 tombol reset
    terpisah di atas sudah mencakup cakupan yang sama dengan risiko LEBIH
    RENDAH (admin meninjau & menyetujui tiap kategori sendiri-sendiri,
    bukan satu klik menimpa segalanya sekaligus) — pilihan desain yang
    disengaja LEBIH AMAN dari Android, bukan celah.
  - **`onUpdateDukunPrice`** (quick-edit harga saja) — sudah tercakup
    fungsional lewat formulir edit penuh FASE 96 (`costN`), cuma beda
    beberapa klik lebih banyak daripada Android, bukan kemampuan yang
    hilang.

  Build bersih setelah 3 penambahan di atas (`npm run build`, 574KB
  mentah/142KB gzip — naik dari FASE 99 karena dataset bawaan yang
  diporting, masih sekadar peringatan non-fatal Vite, bukan kegagalan).

- **FASE 100 — Kode promo (tambah/hapus/lihat penggunaan). STATUS
  (2026-09-03): KODE SELESAI, verifikasi visual dilakukan — verifikasi
  tulis MASIH MENUNGGU pemilik proyek (pola sama FASE 96-99).**

  Berkas baru: `src/promo.ts`, `src/views/promoView.ts`; `types.ts` dapat
  `interface PromoCode`. Cakupan aksi disamakan PERSIS dengan
  `AdminScreen.kt`: cuma **tambah + hapus**, TIDAK ADA edit (`code`,
  `expiryTimestamp`, `maxUses` tidak pernah bisa diubah sesudah dibuat,
  Android sendiri juga begitu). Satu tambahan wajar: toggle aktif/nonaktif
  (field `active` sudah ada di model, reversibel, konsisten dengan pola
  Dukun/Package — bukan kemampuan edit baru yang berisiko).

  Form "berlaku N hari dari sekarang" (bukan date-picker) meniru persis
  signature `onAddPromoCode(code, discount, maxUses, daysValid)` Android —
  `expiryTimestamp` dihitung saat submit.

  ⚠️ **Beda penting dari koleksi lain, sesuai desain FASE 72 Jebakan #4**:
  `promoCodes` punya `allow get: if true` (baca SATU kode, publik — dipakai
  validasi pengguna biasa) tapi `allow list: if isAdmin()` (jelajahi
  SELURUH koleksi cuma admin, cegah pengguna biasa mengenumerasi kode yang
  belum diumumkan). Artinya **verifikasi baca tak-terautentikasi lewat
  REST yang dipakai FASE 96-99 TIDAK BERLAKU di sini** — dicoba tetap,
  hasilnya (benar) `403 PERMISSION_DENIED`, mengonfirmasi rule-nya bekerja
  seperti didesain, bukan bug.

  **Verifikasi**: build bersih (580KB/143KB gzip), 403 unauthenticated
  list dikonfirmasi (perilaku BENAR, bukan galat untuk diperbaiki),
  visual/CSS (daftar kode, badge diskon/status/sisa-hari, form) diverifikasi
  lewat injeksi HTML tiruan. 🔴 Alur TULIS (buat/toggle/hapus) BELUM diuji
  terhadap Firestore sungguhan — butuh sesi admin ter-autentikasi.
- **FASE 101 — Kelola pengguna lintas-perangkat — PALING SENSITIF, paling
  hati-hati. STATUS (2026-09-03): KODE SELESAI — inilah tempat PERTAMA
  manajemen pengguna lintas-perangkat sungguhan pernah ada di proyek ini**
  (Android's `UserManagementAdminSection.kt` tetap Room-lokal, tidak
  disentuh/diganti — celah itu resmi ditutup di sini).

  Berkas baru: `src/users.ts`, `src/views/usersView.ts`. **Desain
  cari-dulu-baru-aksi** (bukan menampilkan daftar semua pengguna) —
  `users` bisa berisi ribuan dokumen, menjelajah bebas identitas semua
  pengguna dari satu layar bukan kebutuhan wajar. Pencarian: UID langsung
  (`getDoc`, murah) dengan fallback ke query `where('email','==', ...)`
  (persis, dinormalkan `toLowerCase()` menyamai cara `daftar()` menyimpan
  email).

  ⚠️ **Aksi saldo (`tambahTiket`/`tambahKristal`) memakai `increment()`
  Firestore — ATOMIK di server**, bukan baca-nilai-lalu-tulis-ulang di
  klien, persis pertimbangan yang direncanakan sebelum fase ini dimulai
  (aman kalau pengguna yang sama kebetulan sedang bertransaksi di app-nya
  sendiri). Semua penulisan pakai `updateDoc` dengan field spesifik
  (BUKAN `setDoc` menimpa seluruh dokumen seperti Dukun/Knowledge) —
  field profil pengguna yang tidak dikenal modul ini (mis.
  `consentAgreedAt`) tidak akan pernah ikut tertimpa/hilang.

  Ubah peran menghormati aturan anti-promosi-diri yang SUDAH ADA di
  `docs/firestore.rules` (tidak disentuh) — admin yang menjalankan aksi
  ini otomatis lolos lewat klausul `isAdmin()`. Konfirmasi eksplisit
  ekstra-jelas ditampilkan saat MENAIKKAN seseorang jadi admin (bukan
  cuma konfirmasi generik) — beda dari menurunkan, yang risikonya
  asimetris (menaikkan = memberi akses PENUH ke seluruh dashboard ini).

  ✅ **Sesuai rencana sejak FASE 94's audit — TIDAK ADA hapus akun
  sungguhan dari sini**, cuma hapus dokumen `users/{uid}` (profil).
  Peringatan konfirmasi menjelaskan EKSPLISIT ke admin: (1) akun Firebase
  Auth orang itu TETAP ada (masih bisa login, profilnya kosong), (2)
  sub-koleksi (`consultations`/`chatMessages`/`walletTransactions`/
  `paymentOrders`) TIDAK ikut terhapus — aturan Firestore yang ADA cuma
  mengizinkan pemilik akun sendiri menghapus sub-koleksinya, bukan admin
  (tidak diubah fase ini, konsisten dengan keputusan FASE 94).

  **Verifikasi**: build bersih (592KB/146KB gzip), baca tak-terautentikasi
  terhadap `users/{uid}` sembarang dikonfirmasi `403` (benar sesuai
  desain — `allow read` mensyaratkan login DAN (uid sendiri ATAU admin),
  sama pola dengan `promoCodes`), visual/CSS (form pencarian, kartu hasil,
  badge saldo, tombol aksi) diverifikasi lewat injeksi HTML tiruan. 🔴
  Alur TULIS (cari, tambah saldo, ubah peran, hapus profil) BELUM diuji
  terhadap Firestore sungguhan — butuh sesi admin ter-autentikasi. Uji
  coba fase ini PALING PENTING dilakukan hati-hati (mis. coba dulu pada
  akun uji, bukan akun admin utama Anda sendiri, sebelum mengandalkannya
  untuk akun sungguhan).
- **FASE 102 — Sisa: broadcast, statistik pendapatan, mode maintenance,
  sinkronisasi. STATUS (2026-09-03): KODE SELESAI — TEMUAN RULES NYATA
  ditemukan & diperbaiki lewat pengujian emulator (peringatan "dicoba
  nyata bukan diasumsikan bisa" di rencana ini TERBUKTI BENAR), verifikasi
  tulis MASIH MENUNGGU pemilik proyek.**

  **Mode maintenance**: sudah selesai sejak FASE 98 (bagian "Mode
  Pemeliharaan" di Setelan Pembayaran) — TIDAK diulang di sini.
  **Sinkronisasi**: sudah diputuskan di audit susulan sebelum FASE 100 —
  jalur lama digantikan Firestore langsung, tidak dibangun ulang.

  🔴 **Statistik Pendapatan — bug rules NYATA ditemukan sebelum sempat
  dipakai admin, persis pola FASE 95's temuan `create` vs `update`.**
  Diduga cukup menambah `|| isAdmin()` ke `allow read` `paymentOrders`
  (meniru pola `users/{uid}` FASE 72 Jebakan #1) — **DICOBA LANGSUNG
  lewat emulator dulu sebelum dianggap benar**, dan TERNYATA gagal:
  rule bersarang `match /users/{uid} { match /paymentOrders/{id} {...} } }`
  TIDAK otomatis berlaku untuk query `collectionGroup()` lintas-pengguna —
  Firestore menolaknya lewat aturan pemungkas `{document=**}`, BUKAN
  dievaluasi per-dokumen seperti diduga dari membaca rules Firestore
  secara umum. **Diperbaiki** dengan blok WILDCARD terpisah
  (`match /{path=**}/paymentOrders/{id} { allow read: if isAdmin(); }`) —
  blok ini TIDAK menggantikan rule bersarang yang sudah ada (yang tetap
  berlaku untuk akses pemilik langsung/create/update/delete), Firestore
  menggabungkan hasil OR dari semua blok yang cocok.

  ⚠️ **Temuan kedua sambil menguji**: tes emulator FASE 72 Jebakan #1
  (baris ~102 `firebase-tests/rules.test.mjs`) mempromosikan `user_b_uid`
  jadi admin untuk mengetes kemampuan admin ubah peran, **TAPI TIDAK
  PERNAH mengembalikannya** — kalau tes baru menambahkan sesuatu yang
  memakai `user_b_uid` sebagai "pengguna biasa" BELAKANGAN di file yang
  sama, ia diam-diam menguji perilaku ADMIN, bukan pengguna biasa (lolos
  palsu). Ditemukan persis karena tes pertama versi ini memakai `userB` —
  gagal dengan cara yang mengungkap penyebabnya. **Diperbaiki** dengan
  memakai konteks `user_c_uid` baru untuk tes FASE 102, TIDAK mengubah tes
  FASE 72 yang sudah ada (di luar cakupan memperbaiki kebersihan tes lama,
  dicatat sebagai jebakan untuk sesi mendatang: **jangan asumsikan peran
  akun uji tetap sama seperti nilai seed awal — tes LAIN sebelumnya di
  file yang sama bisa saja mengubahnya**).

  Diverifikasi ulang penuh lewat Firebase Emulator Suite: **51/51 tes
  lolos** (naik dari 44/44 FASE 95, +7 tes baru FASE 102, nol regresi).

  🔴 **Broadcast — dibangun TAPI dengan keterbatasan besar yang
  ditampilkan MENCOLOK ke admin, bukan disembunyikan.** `_notifications`
  Android murni `StateFlow` lokal (diaudit FASE 94: "di luar cakupan
  TAHAP XXI-XXVII manapun") — TIDAK ADA kode Android yang membaca koleksi
  Firestore mana pun untuk notifikasi. Koleksi BARU `broadcasts/{id}`
  dibangun (baca publik/tulis admin, sama pola dengan katalog lain) supaya
  data sudah siap untuk pembaruan app mendatang, TAPI **peringatan merah
  mencolok ditampilkan di dalam UI-nya sendiri** ("App Android BELUM
  PUNYA kode yang membaca koleksi ini... tidak akan terlihat pengguna app
  mana pun") — bukan cuma catatan kode, supaya admin tidak salah kira
  fitur ini sudah tersambung penuh dan mengirim pesan penting yang
  ternyata tidak pernah sampai ke siapa pun.

  Berkas baru: `src/broadcast.ts`, `src/revenue.ts`,
  `src/views/broadcastStatsView.ts` (dua sub-tab: Statistik Pendapatan +
  Broadcast, pola sub-tab sama dengan Misi & Paket FASE 99). `types.ts`
  dapat `interface Broadcast` (BARU, tidak menyamai `data class` Kotlin
  apa pun — dirancang dari nol, meniru bentuk `NotificationItem` Android
  sebagai kebiasaan familiar, bukan kontrak yang mengikat).

  🔴 **PERLU TINDAK LANJUT ANDA, MENDESAK — rules ke-3 kalinya musim ini**:
  perbaikan `paymentOrders` (wildcard collection-group) DAN koleksi baru
  `broadcasts` cuma ada di `docs/firestore.rules` lokal. Sampai
  ditempel ulang ke Firebase Console → Firestore Database → Rules →
  Publish, **Statistik Pendapatan akan SELALU gagal permission-denied**
  (bahkan untuk admin sungguhan) dan **Broadcast tidak akan bisa
  dibaca/ditulis sama sekali**.

  **Verifikasi**: build bersih (601KB/148KB gzip), 51/51 tes emulator,
  baca tak-terautentikasi `broadcasts` di `kelyra-6b434` nyata
  dikonfirmasi `403` (BENAR — rules baru belum dipublish, bukti visual
  kenapa republish mendesak), visual/CSS (kartu statistik, daftar
  pesanan, form broadcast) diverifikasi lewat injeksi HTML tiruan. 🔴
  Alur TULIS/statistik BELUM diuji terhadap Firestore sungguhan — butuh
  republish rules DULU, baru sesi admin ter-autentikasi.
- **FASE 103 — Deploy final + audit keamanan. STATUS (2026-09-03): AUDIT
  SELESAI & LOLOS. Deploy sungguhan TETAP menunggu Anda** (butuh
  `firebase login` interaktif dengan akun Anda sendiri, di luar
  jangkauan sesi ini sejak FASE 94 — tidak berubah).

  **1. Kredensial/URL sensitif ter-bundle ke JS publik — DICEK LANGSUNG,
  BERSIH.** `grep` terhadap `dist/assets/*.js` hasil build untuk seluruh
  pola kredensial dummy Kotlin (`AIzaSy...` Gemini, `sk-...` DeepSeek,
  `SB-Mid-...` Midtrans, `GOCSPX...` Google OAuth, `kelyra_secret...`,
  `re_Kelyra...` Resend, `AAAA9_Kelyra...` FCM): **nol hasil untuk semua**
  kecuali SATU — `apiKey` Firebase Web SDK asli (`AIzaSyAgyJ...`) di
  `firebase-config.ts`, yang MEMANG dirancang publik (identitas proyek ke
  server Google, bukan kredensial rahasia — penegakan sungguhan tetap
  Firestore Security Rules & Firebase Auth, bukan menyembunyikan key ini).
  Mengonfirmasi 7 field terkunci FASE 98 benar-benar tidak pernah masuk
  bundle dalam bentuk apa pun, bukan cuma tidak muncul di form.

  **2. Non-admin yang tahu URL dashboard tetap tertahan Firestore — DIUJI
  LANGSUNG, bukan diasumsikan dari cek peran di klien.** Ditambah 3 tes
  baru di `firebase-tests/rules.test.mjs` yang secara eksplisit MENIRU
  cara seseorang membongkar UI (buka DevTools, panggil pola query
  `cariPengguna()` dashboard LANGSUNG lewat Firestore SDK, melewati
  seluruh UI/pengecekan peran di klien sama sekali): pengguna biasa
  ter-otentikasi DILARANG, tamu tanpa login sama sekali DILARANG, admin
  BOLEH. Ketiganya lolos — mengonfirmasi penegakan `role === "admin"` di
  `auth.ts` MURNI kenyamanan UI seperti didokumentasikan sejak FASE 95,
  penegakan sungguhan Firestore Rules bekerja bahkan kalau seluruh
  JavaScript dashboard dibongkar/di-bypass total.

  **Diverifikasi ulang penuh lewat Firebase Emulator Suite: 54/54 tes
  lolos** (naik dari 51/51 FASE 102, +3 tes audit akhir, nol regresi).

  **3. Audit ulang cakupan penuh terhadap inventaris FASE 94 (bukan cuma
  audit `AdminScreen.kt` sebelum FASE 100) — SEMUA 10 baris tabel asli
  tertutup, dibangun atau ditolak sengaja dengan alasan tercatat:**
  Katalog Dukun ✅, Basis Pengetahuan ✅, Payment Gateway (termasuk "Buku
  Transaksi" — ternyata tercakup lewat "20 Pesanan Terbaru" di Statistik
  Pendapatan FASE 102, direlokasi bukan dihilangkan) ✅, Broadcast ✅
  (berlabel jelas belum tersambung app), Statistik Pendapatan ✅, Sinkronisasi
  (ditolak sengaja, digantikan Firestore langsung) ✅, Kelola Pengguna ✅,
  Kode Promo ✅, Mode Maintenance ✅, "Kartu ramalan/cek update/reset
  semua" (ditolak sengaja masing-masing dengan alasan) ✅.

  🔴 **RINGKASAN AKHIR — 3 republish rules terkumpul sepanjang TAHAP
  XXVIII, semuanya PERLU dilakukan (kalau belum) sebelum dashboard
  sungguh-sungguh berfungsi penuh**: (a) FASE 95 — perbaikan bug
  create/update `users/{uid}` (KONFIRMASI: sudah Anda publish & berhasil
  diuji end-to-end), (b) FASE 102 — wildcard `paymentOrders` +
  koleksi baru `broadcasts` (BELUM dipublish — lihat isi lengkap
  `docs/firestore.rules` terbaru untuk ditempel).

  TAHAP XXVIII (FASE 94-103) **KODE SELESAI SELURUHNYA**. Yang masih
  menunggu Anda: (1) republish rules FASE 102 di atas, (2) uji alur TULIS
  tiap seksi (FASE 96-102) lewat sesi admin sungguhan — belum satu pun
  diverifikasi tulis nyata sepanjang tahap ini, semuanya baru terverifikasi
  baca/visual/struktur, (3) `firebase deploy` sungguhan ke Hosting kalau
  sudah puas dengan hasil ujinya.

---

# Susulan (2026-09-03) — server key Midtrans, kunci API AI, & bug personalisasi dukun

Empat permintaan berturut-turut hari yang sama, semuanya lewat laporan
pemilik proyek, bukan diprakarsai sendiri. Ditulis ringkas di sini (bukan
FASE baru bernomor -- ini perbaikan, bukan fitur terencana).

**1. "tidak ada setting server key di admin"** — `midtransServerKey` bisa
diisi di formulir tapi TIDAK PERNAH tersimpan sungguhan (`config/global`
publik, field kredensial selalu diredaksi kosong sebelum ditulis). Diperbaiki
lewat pola BARU: dokumen Firestore terpisah `secrets/midtrans` (`allow read:
if request.auth != null`, `allow write: if isAdmin()` — koleksi baru
`match /secrets/{doc}` di `docs/firestore.rules`, wildcard generik, jadi
otomatis mencakup dokumen `secrets/*` lain tanpa republish rules lagi).
Dashboard: `secrets.ts` + input+tombol simpan terpisah di `paymentView.ts`.
Android: `attachSecretsListener()` baru di `KelyraRepository.kt`, menimpa
`_paymentSettings.value.midtransServerKey` begitu admin mengisi lewat
dashboard. ⚠️ Batasan keamanan diakui jujur di semua tiga lapis (kode +
UI): BUKAN rahasia server-only sungguhan, siapa pun yang punya akun & buka
DevTools bisa membaca dokumen `secrets/*` — levelnya SAMA dengan kunci
tertanam di APK yang dibongkar. Solusi sungguhan butuh Cloud Function
(TAHAP XXVI, belum dikerjakan).

**2. "tidak ada slot untuk input deepseek API di jendela admin"** — TEMUAN
lewat baca kode langsung (diminta eksplisit "jangan berasumsi"): kunci
Gemini/DeepSeek asli SELAMA INI *hanya* dari `BuildConfig.GEMINI_API_KEY`/
`DEEPSEEK_API_KEY` (environment variable saat build APK, `app/build.gradle.kts`)
— field `geminiApiKey`/`deepseekApiKey` di `PaymentGatewaySettings` bisa
diisi di layar Admin (Android maupun web) tapi tidak pernah terbaca mesin AI
sama sekali, tombol mati identik pola Midtrans di atas. Diperbaiki dengan
pola SAMA PERSIS: `secrets/gemini` + `secrets/deepseek` (field `apiKey`),
dibaca `attachSecretsListener()` (diperluas, tiga dokumen sekarang), dan
`KelyraAIEngine.KonfigurasiMesin.apiKeyGemini()`/`apiKeyDeepSeek()` (baru)
memakai nilai dari dashboard KALAU admin sudah mengisi, jatuh mundur ke
`BuildConfig` kalau belum — tanpa perlu rebuild APK begitu admin mengisi.
Bawaan `geminiApiKey`/`deepseekApiKey` di `Models.kt` diganti dari string
PALSU (`"AIzaSy_Kelyra..."`/`"sk-kelyra_..."`) jadi `""` genuinely kosong —
kalau tidak, string palsu lama akan dibaca sebagai "sudah diisi" dan diam-diam
mematikan jatuh-mundur ke `BuildConfig` bagi siapa pun yang belum pernah
menyentuh dashboard.

  ⚠️ **Kunci DeepSeek asli milik pemilik proyek sempat ditempel LANGSUNG di
  chat** selama permintaan ini. Sesuai aturan keselamatan kredensial yang
  berlaku (dilarang memasukkan API key ke field apa pun meski pemilik
  mengizinkan/menyertakan nilainya langsung), kunci itu TIDAK PERNAH
  dimasukkan/disimpan oleh asisten ke mana pun — pemilik proyek sendiri yang
  perlu menempelnya ke field "Kunci API DeepSeek" (bagian Mesin AI, dashboard
  admin) lewat browser miliknya sendiri. Disarankan mempertimbangkan rotasi
  kunci itu karena sudah tercatat di riwayat obrolan.

  Temuan sampingan yang ikut diperbaiki (gerbang mati serupa): setelan
  `geminiApiEnabled`/`deepseekApiEnabled` di layar Admin JUGA tidak pernah
  dibaca mesin AI mana pun sebelum susulan ini (dikonfirmasi lewat grep).
  Sekarang jadi gerbang sungguhan: dimatikan admin = `callGeminiApi()`/
  `callDeepSeekApi()` langsung `null` tanpa mencoba jaringan.

**3. "set default API adalah deepseek, bukan gemini"** — `aiProviderAktif`
bawaan diganti `"gemini"` → `"deepseek"` (`Models.kt` + `types.ts` dashboard,
harus disamakan berpasangan). `deepseekApiEnabled` bawaan ikut diganti
`false` → `true` — WAJIB berpasangan dengan poin di atas, kalau tidak
provider bawaan baru diam-diam tidak pernah memanggil siapa pun sejak hari
pertama (gerbang `deepseekAktif()` baru di poin 2 akan menolaknya).

**4. Bug personalisasi 7 dukun — akar dari laporan "tanggal berapa pun,
hasilnya sama dengan tanggal pertama yang diuji" & "tampilan aruna masih
versi awal"** — dibuktikan lewat skrip Node.js (menghitung pemakaian
`birthDate`/`weton.`/`bazi.` per fungsi, bukan diasumsikan): dari 7 fungsi
generator fallback luring (`generateMbahAruna` dst., `KelyraAIEngine.kt`),
**4 tidak pernah membaca `birthDate` sama sekali** (100% teks statis untuk
tanggal lahir apa pun), 3 sisanya menghitung profil weton/bazi lalu memakainya
di paling banyak 1 dari ~20 field. Ditemukan JUGA (sebab yang menguatkan,
BUKAN penyebab utama): `KonfigurasiMesin.BATAS_AMAN` (batas token keluaran
Gemini/DeepSeek) sebelumnya `8192`, terlalu rendah untuk naskah JSON 17-21
bagian per host — beresiko terpotong di tengah lalu diam-diam jatuh ke
fallback statis di atas; dinaikkan ke `65536`.

  Diperbaiki: ketujuh fungsi generator sekarang genuinely memanggil
  `KelyraAstrologyCalculator.calculateWetonProfile`/`calculateBaZiProfile`
  (per orang, 2× untuk 4 host relasional) dan menganyam field yang SUDAH
  tersanitasi (`weton.pusakaPenyeimbangId`, `weton.titikRawanId`,
  `bazi.interpersonalStyleId`, `bazi.shadowAFFlictionId`,
  `bazi.masterArchetypeId`, `bazi.dynamicMindsetId`, `bazi.hiddenPotentialId`,
  ditambah `PetaPerilaku.frasaTautDua`/`frasaNeracaKuasa` untuk kecocokan
  2-orang) ke dalam gelar/wangsit/penutup DAN `strengths`/`risks`/`actions`
  tingkat `ReadingResult`. Cakupan SENGAJA dibatasi ke level judul/wangsit/
  kesimpulan + `ReadingResult` teratas, BUKAN setiap sub-field bertingkat di
  dalam badan tiap host (`tigaRetak`, `panelSatuDariLuar`, dst.) — celah
  jujur yang dicatat, bukan diam-diam dianggap selesai; lihat juga rencana
  personalisasi lebih dalam (Rencana "Membuka 100% Potensi Data" terpisah,
  belum dieksekusi) untuk cakupan penuh.

  Diverifikasi lewat 2× `./gradlew compileDebugKotlin` (sebelum & sesudah
  ketujuh host selesai) — BUILD SUCCESSFUL, nol galat baru.

**Temuan tambahan (audit "kesalahan seting lainnya" diminta eksplisit),
sudah dijawab tanpa perubahan kode karena SUDAH benar:**
- Kotak pencarian di Basis Pengetahuan (`knowledgeView.ts`) adalah filter
  teks langsung (bukan tombol manual) atas tag/judul/isi ke-29+ entri bawaan
  — direkomendasikan TETAP ada, satu-satunya cara praktis menemukan satu
  entri di antara puluhan tanpa scroll panjang.
- "Hasil dikirim ke server untuk disave" — SUDAH diimplementasi sejak FASE
  79 (`tulisConsultationKeFirestore`, dipanggil tanpa syarat setiap bacaan
  baru selesai dibuat, ke `users/{uid}/consultations/{id}`), tidak perlu
  perbaikan.
- "Proses cari tanggal di cache dulu, baru manual" — SUDAH perilaku yang
  berjalan sejak FASE 85-86 (`generateReadingAsync`, cek `naskah_cache`
  Lapis 2 SEBELUM apa pun lain, termasuk sebelum `fallbackResult` dihitung).
  ⚠️ Catatan jujur: cakupannya CUMA host `cermin`/`saudagar` (1 input, tanpa
  target) — 5 host relasional TIDAK PERNAH ikut cache ini, keputusan
  desain FASE 86 yang tercatat (kombinasi 2 tanggal × gender × relationshipType
  meledak kombinatorial dibanding 1 tanggal saja), bukan bug yang terlewat.

**Belum dikerjakan (di luar cakupan susulan ini, dicatat sebagai PR
berikutnya):** personalisasi mendalam ke seluruh sub-field bertingkat tiap
host (lihat Rencana "Membuka 100% Potensi Data" terpisah); Cloud Function
pembuat transaksi Midtrans di server (solusi kunci sungguhan, TAHAP XXVI);
kunci Gemini pemilik proyek belum dikonfirmasi asli atau masih bawaan
placeholder BuildConfig kosong.

## Susulan #4 (2026-09-03) — audit field-demi-field: "cari bug dan error yg masih tersisa, periksa semua field"

Metodologi: skrip Node.js menghitung pemakaian NYATA tiap field (komentar
`/* */`/`//` dibuang dulu sebelum dihitung -- percobaan pertama tanpa
membuang komentar menghasilkan salah-positif, `geminiModel` dkk sempat
"lolos" sebagai terpakai padahal cuma disebut di dalam komentar yang justru
menjelaskan bahwa field itu SENGAJA tidak tersambung) di luar `Models.kt`
(definisi) dan `AdminScreen.kt` (formulir Android, sekadar mengikat nilai ke
UI bukan bukti field itu dipakai untuk perilaku nyata). Dicakup: seluruh 70
field `PaymentGatewaySettings`, 24 field `Dukun`, 11 field `Mission`, 9
field `PackageDef`, 7 field `KnowledgeUnit`.

**2 bug NYATA ditemukan & DIPERBAIKI (pola sama: dialog edit Compose
mengonstruksi ulang objek lewat konstruktor eksplisit yang lupa
menyertakan field yang tidak (lagi) diedit lewat formulir -- field itu diam-diam
kembali ke nilai bawaan generik SETIAP kali admin menyimpan, walau cuma
menyunting hal sepele seperti status aktif):**
1. **`KnowledgeAndSyncAdminSections.kt` (`KnowledgeUnitFormDialog`)** --
   `ctxTags` milik kaidah lama terhapus permanen tiap disunting lewat Android.
   Dashboard web (`knowledgeView.ts`, FASE 97) SUDAH menghindari bug ini
   sejak awal (dicatat jujur di doc comment-nya sendiri) dengan mempertahankan
   `ctxTags` unit lama -- kini Android disamakan. Diperbaiki: `ctxTags =
   initialUnit?.ctxTags ?: emptyList()`.
2. **`AdminScreen.kt` (`DukunFormDialog`)** -- LEBIH PARAH: `culture`,
   `cardSummary`, `notGets`, `premiumTeaser` milik dukun lama semuanya
   ditimpa ke nilai bawaan generik ("Kasepuhan Jawa", list kosong, dst.)
   tiap disunting. `culture`/`notGets`/`premiumTeaser` SUNGGUH tampil ke
   pengguna (`ConsultScreen.kt`) -- Halmeoni Bomi (Korea), Obaa Hoshi
   (Jepang), Papo Amanzi (Zulu), Nanna Sirius (Nordik), Master Lian
   (Tionghoa) semuanya akan diam-diam menampilkan "Kasepuhan Jawa" begitu
   admin menyunting hal sekecil apa pun pada mereka. Diperbaiki: keempat
   field dipertahankan dari `initialDukun` (pola sama seperti `sortOrder`
   yang SUDAH benar sebelumnya).
   ⚠️ **Web dashboard (`dukunView.ts`) TIDAK kena bug ini** -- polanya beda,
   `{ ...d, field: nilaiBaru }` (sebar objek lama lalu timpa yang berubah),
   bukan konstruktor eksplisit. Pola sebar-objek INHEREN lebih aman untuk
   kasus ini; pola konstruktor-eksplisit Compose lebih rawan justru karena
   tiap field baru di masa depan wajib diingat untuk ditambahkan manual ke
   SETIAP dialog yang merekonstruksi objeknya -- ini KELAS bug yang sama
   persis dengan tombol-mati FASE 28/susulan #2-#3 di atas, hanya beda
   akibat (di sini data lama HILANG, bukan cuma setelan baru tidak
   berpengaruh).
   `./gradlew testDebugUnitTest` tetap 413/413 sesudah kedua perbaikan.

**1 bug NYATA ditemukan, BELUM diperbaiki (butuh keputusan desain, bukan
sekadar tambal 1 baris) -- dilaporkan, bukan didiamkan:**
3. **`GooglePlayBillingManager.kt`'s `AVAILABLE_SKUS` (peta `packageId` →
   `productId` Play Store) di-hardcode 4 entri, TOTAL TERPISAH dari
   `PaymentGatewaySettings.googleProductMappings`** -- field YANG SAMA
   PERSIS yang formulir "Pemetaan Paket → Produk Play Store" di dashboard
   web (FASE 98) DAN Android sama-sama sediakan editornya. Admin bisa
   menambah/mengubah pemetaan lewat dashboard, tersimpan ke Firestore,
   TAPI `getSkuForPackage()` (dipanggil satu-satunya tempat pembelian Google
   Play Billing sungguhan, `MainViewModel.kt`) tidak pernah membacanya --
   selalu memakai 4 entri hardcode. **Dampak nyata bila admin menambah paket
   ke-5**: `getSkuForPackage()` jatuh ke fallback diam-diam (SKU paket
   `pkg_starter`/50 kristal) untuk `packageId` mana pun yang tak dikenalinya
   -- pembeli bisa membayar harga produk Play Store yang BEDA dari yang
   ditampilkan di aplikasi. Belum diperbaiki di susulan ini karena
   menyambungkannya butuh keputusan: baca `googleProductMappings` sebagai
   sumber utama (mendahulukan admin) atau sebagai pelengkap 4 SKU inti
   (mendahulukan yang sudah teruji)? Kedua opsi menyentuh alur pembayaran
   uang sungguhan, sengaja tidak diputuskan sepihak.

**Temuan lain, dekoratif tapi TIDAK berbahaya (tidak menghapus data,
cuma tidak berpengaruh) -- sebagian sudah diketahui/didokumentasikan
sebelumnya, dikonfirmasi ulang di sini, sisanya baru:**
- Sudah diketahui sebelumnya (FASE 28 & susulan #1): `geminiModel`,
  `geminiSystemInstruction`, `geminiSafetyLevel`, `midtransClientKey`,
  `midtransMerchantId`, `autoCreditSimulation`, `webhookUrl`,
  `googleClientId`, `googleAndroidSha1Fingerprint` (Google Sign-In "masih
  simulasi v1").
- **Baru ditemukan di susulan ini:** `googleAllowedDomains`; seluruh
  bagian "Notifikasi Email & Push" (`smtpHost`, `smtpPort`, `smtpSenderEmail`,
  `enableEmailNotifications`, `enablePushNotifications` -- `smtpApiKey`/
  `fcmServerKey` cuma tersentuh oleh redaksi kredensial, bukan logika
  nyata) DAN bagian "Media & CDN" (`mediaCdnEndpoint`, `maxUploadSizeMb`)
  100% tidak berpengaruh -- **tidak ada kode pengiriman email, push
  notification, atau upload CDN sama sekali di app ini**, jadi kedua
  bagian admin ini mengonfigurasi fitur yang belum dibangun, bukan
  fitur yang dibangun lalu terputus; `googleServiceAccountEmail`,
  `googleMerchantId` (Play Billing, field lain di seksi yang sama sudah
  wired); `Mission.iconBg` (dideklarasikan, tidak pernah dibaca UI mana
  pun, tidak ada editor Android untuk field ini sama sekali sejak awal);
  `accountDeletionWebUrl` -- ini SESUAI RENCANA (didaftarkan manual ke
  Play Console App Content, bukan dibaca app itu sendiri, lihat doc
  comment field itu di `Models.kt`).
- **Temuan struktural, bukan bug, tapi berarti untuk keputusan produk ke
  depan**: `KnowledgeUnit.ctxTags` (tag konteks per kaidah, contoh: `["bazi",
  "wealth", "output"]`) diisi kaya untuk SELURUH 29 kaidah bawaan (lihat
  `DefaultKnowledgeStore.kt`/dashboard `defaults.ts`) TAPI tidak pernah
  DIBACA di mana pun -- tidak ada logika penyaring "kaidah mana yang
  relevan untuk topik konsultasi ini" yang sungguh memakainya. Field ini
  terlihat jelas DIRANCANG untuk menyaring 29 kaidah berdasar konteks
  bacaan, tapi mekanisme penyaringnya sendiri belum pernah dibangun --
  kemungkinan penyebab tambahan (di luar bug tanggal-lahir yang sudah
  diperbaiki susulan #3) kenapa Data Sekunder terasa generik: seluruh 29
  kaidah kemungkinan dikirim mentah-mentah ke AI tanpa penyaringan
  relevansi, bukan hanya yang relevan untuk pertanyaan/host yang aktif.
  Di luar cakupan susulan ini untuk dibangun (fitur baru, bukan tambal
  bug) -- dicatat sebagai kandidat kerja lanjutan.

**Belum diperiksa di susulan ini** (dihentikan karena hasil sudah
substansial dan field yang tersisa berisiko lebih rendah): field
`User`/`Consultation`/`WalletTransaction`/`NotificationItem`/
`WeeklyChallenge`, dan audit menyeluruh setiap `XBody` sub-field milik
ke-7 host (bagian ini SUDAH pernah diverifikasi bersih lewat skrip
`compare_ui.js`, lihat percakapan sebelumnya -- tidak diulang di sini).

## Susulan #5 (2026-09-03) — tindak lanjut ketiga temuan terbuka di atas

Diminta eksplisit "kaji lagi hasil dan temukan solusi terbaik serta
langkah nyata selanjutnya" -- bukan cuma melapor, tapi memutuskan &
mengeksekusi.

**A. Bug Google Play Billing (susulan #4 poin 3) — DIPERBAIKI.** Ditelusuri
lebih dalam dulu sebelum memutuskan: field kosmetik `PlaySkuDetails`
(`title`/`price`/`crystals`) ternyata TIDAK PERNAH dipakai di jalur
pembelian sungguhan (`RealGooglePlayBillingManager.launchPurchase` cuma
menerima `productId`, sisanya query LANGSUNG ke Play Console). Ini membuat
solusi terbaiknya jelas & rendah risiko: `getSkuForPackage()` sekarang
menerima `adminMappings` (diisi `settings.googleProductMappings` dari
`MainViewModel.kt`), MENANG atas `AVAILABLE_SKUS` hardcode HANYA untuk
`productId` -- field kosmetik lain tetap dari cadangan generik (memang
tidak berpengaruh ke uang sungguhan). Nilai bawaan `googleProductMappings`
sudah identik `AVAILABLE_SKUS`, jadi NOL dampak untuk siapa pun yang belum
menyentuh setelan itu. 5 tes baru (`GoogleProductMappingsTest.kt`).

**B. Temuan diperbesar: BUKAN cuma `ctxTags`, TAPI SELURUH katalog
`KnowledgeUnit` terputus dari AI.** Audit lanjutan (`grep -i knowledge` di
`KelyraAIEngine.kt`) menemukan nol hasil di luar `KelyraDeterministicKnowledgeEngine`
(sistem lain, leksikon 308-entitas otomatis dari tanggal lahir) -- seluruh
29 kaidah Basis Pengetahuan (CRUD admin di Android DAN dashboard web FASE
97) tidak pernah dikirim ke AI sama sekali. Fitur CRUD-nya 100% kosmetik
sebelum susulan ini. TIDAK pernah didokumentasikan di manapun sebelumnya
di repo ini (dicek plan doc -- cuma dibahas soal tempat penyimpanan, bukan
soal keterbacaan AI).

**C. DISAMBUNGKAN, dikonfirmasi eksplisit pemilik proyek untuk
dieksekusi.** Katalog `KnowledgeUnit` sekarang mengalir sebagai KONTEKS
TAMBAHAN ke Tahap 3 (`buildSystemPromptForDukun`), BUKAN menggantikan
leksikon internal yang sudah teruji lintas puluhan FASE:
- `KelyraAIEngine.KonteksPengetahuan` — holder `@Volatile`, disinkron dari
  `KelyraRepository`'s `_knowledgeUnits.collect{}` (pola identik
  `_paymentSettings.collect{}` → `KonfigurasiMesin.terapkan()`).
- `KelyraAIEngine.blokReferensiPengetahuan()` — fungsi MURNI (mudah diuji):
  filter `active`+`core` terisi, urutkan `priority` tertinggi dulu, ambil
  top-10, potong tiap entri ke 220 karakter, bungkus dengan instruksi
  larangan eksplisit ("DILARANG MUTLAK mengutip istilah mentah... tunduk
  PENUH pada Kata terlarang").
- Dipanggil SEKALI di `buildSystemPromptForDukun`, sesudah `$specificPrompt`
  per-host, sebelum "ATURAN OUTPUT MUTLAK" bersama.

⚠️ **Kenapa Tahap 3, bukan Tahap 2** (`MASTER_SYSTEM_PROMPT_TAHAP2`, yang
justru "penalar batin" & terasa lebih pas secara konsep): Tahap 2 di-cache
di `data_sekunder_cache` HANYA berdasar tanggal lahir + `VersiPromptCache.
TAHAP2` (konstanta kode, cuma naik lewat deploy) -- kalau katalog yang
MUTABLE (admin ubah kapan saja tanpa deploy) ikut memengaruhi Tahap 2,
cache lama akan diam-diam basi SELAMANYA tanpa mekanisme pendeteksi.
Tahap 3 untuk 5 dari 7 host TIDAK PERNAH dicache sama sekali -- perubahan
katalog langsung terasa di bacaan berikutnya. Untuk cermin/saudagar
(Lapis 2, kalau HIT) karakteristik cache-lama-sampai-versi-naik tetap
berlaku -- SAMA seperti karakteristik cache ini sudah ada untuk perubahan
teks prompt statis lainnya, dicatat jujur sebagai keterbatasan yang
diwarisi, bukan regresi baru.

⚠️ **Kerahasiaan (lihat `[[kelyra-secrecy-constraint]]`)**: `KnowledgeUnit.
core` berisi istilah mentah (Day Master, Heavenly Stem, Ba Zi, dst.) —
SAMA seperti `dataPrimerJson`/`dataSekunderJson` yang sudah dikirim ke AI
sebagai input mentah sejak awal proyek (pola input-mentah/output-tersaring
sudah jadi arsitektur baku, `SecrecyGuard.scan()`/`pastikanBersihAtauNull`
sebagai jaring pengaman TERAKHIR tetap tidak berubah). Blok referensi
menambah larangan eksplisit sebagai lapis PERTAMA (mencegah), bukan cuma
mengandalkan lapis terakhir (menangkap).

**Cakupan v1 sengaja dibatasi**: top-N GLOBAL berdasar `priority`, BUKAN
relevansi per host lewat `ctxTags` (mis. kaidah "karir" cuma untuk
saudagar/pimpinan/empu). Memetakan `ctxTags` ke topik ke-7 host butuh
kosakata sendiri (banyak tag BaZi/Primbon generik, tidak otomatis selaras
ke host tertentu) — keputusan produk terpisah, dicatat sebagai peningkatan
lanjutan yang mungkin, bukan diam-diam dianggap sudah lengkap.

8 tes baru (`KonteksPengetahuanTest.kt`) — termasuk satu jebakan
salah-positif nyata yang ditemukan lewat MENJALANKAN tes (bukan
diasumsikan lolos): `"Kaidah nomor 1"` adalah substring dari `"Kaidah
nomor 10..15"`, disiasati dengan penanda `\n` di akhir kutipan uji.

`./gradlew testDebugUnitTest`: **426/426 lolos** (413 bawaan + 5 + 8).
`./gradlew compileDebugKotlin`: BUILD SUCCESSFUL, nol galat baru.

**Belum diverifikasi** (tidak ada kunci API asli/perangkat di sesi ini):
apakah blok referensi ini benar-benar terasa memperkaya narasi AI
sungguhan, dan apakah token tambahan (~10 entri × ≤220 karakter) berdampak
berarti ke biaya/latensi. Disarankan diuji nyata begitu kunci API terisi.

## Susulan #6 (2026-09-03) — peta alur data ulang & audit kelengkapan output UI

Diminta eksplisit "cek apakah alur data sudah berjalan lancar, petakan
ulang alurnya, terutama hasil output UI apakah sudah masuk seluruh output
yg dihasilkan sesuai parameter." Diklarifikasi pemilik proyek lebih dulu
(dikonfirmasi, bukan dikoreksi): Basis Pengetahuan (BaZi/Primbon) memang
BUKAN yang dikirim ke AI — yang dikirim adalah **hasil pembacaan Data
Primer**, dan pembacaan Data Primer itu sendiri **dilakukan tanpa AI**
(deterministik). Susulan #5 di atas (konteks tambahan Basis Pengetahuan)
tetap berlaku sebagai lapisan TERPISAH yang menambah, bukan mengganti,
jalur ini.

**Peta alur lengkap (dikonfirmasi dari kode, bukan diasumsikan):**

1. **Input** — `birthDate`, `targetBirthDate` (kalau `dukun.needsTarget`),
   `gender`, `question`, `birthTime`, `relationshipType` (khusus empu),
   `language`.
2. **Data Primer (DETERMINISTIK, TANPA AI)** —
   `KelyraDeterministicKnowledgeEngine.extractPrimaryData()` menghitung
   fakta astrologi mentah (lewat `KelyraAstrologyCalculator` + leksikon
   308-entitas `LontarKnowledgeEntities.kt`) untuk Pihak A (dan B kalau
   2-input) → `buildDataPrimerJson()` merangkumnya jadi JSON. Nol
   panggilan AI di tahap ini — persis seperti diklarifikasi pemilik.
3. **Lapis 2 (cache naskah utuh)** — HANYA `cermin`/`saudagar`, HANYA
   tanpa jam & tanpa pertanyaan bebas. HIT = langsung ke langkah 8, nol
   kerja lain sama sekali.
4. **`fallbackResult` dihitung** — 7 generator deterministik per host
   (`generateReading()`, diperbaiki susulan sebelumnya di sesi ini supaya
   genuinely bervariasi per tanggal) — SELALU dihitung sebagai jaring
   pengaman, dipakai kalau AI gagal ATAU bocor kerahasiaan.
5. **Tahap 2 (AI, "Penalar Batin")** — `callTahap2Analysis()` mengirim
   `dataPrimerJson` + `MASTER_SYSTEM_PROMPT_TAHAP2` (kaidah bawaan
   ditulis LANGSUNG di prompt, BUKAN dari katalog `KnowledgeUnit`) →
   `dataSekunderJson`. Di-cache di `data_sekunder_cache` per tanggal +
   `VersiPromptCache.TAHAP2` (konstanta kode).
6. **Tahap 3 (AI, naskah per host)** — `buildSystemPromptForDukun()`
   (aturan+skema per host + susulan #5: konteks tambahan Basis
   Pengetahuan) + `buildUserPromptForReading()` (memuat dataPrimerJson +
   dataSekunderJson + pertanyaan) → AI mengembalikan JSON `envelope`+`body`.
7. **Pemindai kerahasiaan** — `pastikanBersihAtauNull()`: bersih → lanjut;
   bocor → ulang sekali; masih bocor → dibuang, jatuh ke `fallbackResult`.
8. **Parse** — `parseReadingResultFromJson()` mengurai JSON AI ke
   `ReadingResult`. ⚠️ **Temuan struktural (BUKAN bug, sudah disengaja
   sejak awal — dikonfirmasi dari komentar kode "backward compatibility
   and UI convenience")**: `think`/`interact`/`strengths`/`risks`/
   `special`/`actions` di level atas `ReadingResult` SELALU diambil dari
   `fallbackResult`, TIDAK PERNAH dari JSON AI, bahkan saat AI berhasil
   sempurna — field-field ini memang bukan bagian skema yang diminta AI
   sama sekali. Konten AI yang "sungguhan" ada di `envelope`+`XBody`.
9. **Cache ditulis** (Lapis 2, kalau cocok) → **Consultation disimpan**
   (Room + Firestore, `tulisConsultationKeFirestore`, sudah berjalan
   sejak FASE 79) → **UI merender** `envelope`+`XBody`.

**Audit kelengkapan output — 4 arah, bukan cuma 2 seperti sebelumnya**
(skema JSON prompt ⇄ properti Kotlin ⇄ layar ⇄ manuskrip teks bagikan),
via skrip yang MENDERIVASI closure properti secara rekursif dari
`Models.kt` (bukan menghitung field satu-satu manual):

- **Skema prompt → Kotlin (apakah AI menghasilkan sesuatu yang lalu
  DIBUANG saat parsing)**: **1 bug NYATA ditemukan & diperbaiki.** Kunci
  `"tempomu"` di skema JSON `tabib` DAN `empu` (`beda_irama`/
  `beda_irama_kerja`) tidak cocok dengan `@SerialName("tempo_mu")` di
  Kotlin (ada garis-bawah, cocok pola `"tempo_dia"` di sebelahnya) — typo
  di PROMPT, bukan di Kotlin. Akibatnya: field ini SELALU kosong string
  setiap kali AI berhasil (fallback deterministik tidak kena, karena
  jalur Kotlin langsung tanpa JSON). Diperbaiki dengan menyamakan kunci
  prompt ke `"tempo_mu"`.
- **Kotlin → skema prompt (apakah ada field Kotlin yang tidak pernah
  diminta AI)**: bersih, nol temuan — seluruh properti body diminta di
  skema masing-masing host.
- **Kotlin → layar (`Stage3HostResultViews.kt`)**: **6 bug NYATA
  ditemukan & diperbaiki** — pola sama persis: satu field di dalam
  sub-objek kecil (2-5 field) yang lain semuanya dirender, field ini
  terlewat saat Composable ditulis. Semua enam genuinely berisi konten
  narasi (bukan field teknis) yang AI hitung tapi pengguna tidak pernah
  lihat:
  - `LapisTengah.seberapaKauBertahan` (cermin)
  - `LapisKarya.keahlianYangBelumKaupakai` (cermin)
  - `DugaanAsal.sifatYangDitelusuri` (cermin)
  - `PanelSisiDiri.saatKauLelah` (comblang — dua sisi, "kamu" & "dia")
  - `ArahYangBenarItem.kenapaMempanPadaLangitIni` (pimpinan)
  - `CahayaItem.tampakSaat` (saudagar, khusus `cahayaGairah`)

  Diverifikasi ulang sesudah perbaikan: **0 dari 292 properti** yang
  hilang dari layar lagi.
- **Kotlin → manuskrip teks bagikan (`ReadingManuscriptFormatter.kt`)**:
  `sifatYangDitelusuri` ditambahkan juga di sini untuk konsistensi
  dengan perbaikan layar. 5 sisanya (`tingkatKeyakinan`, `tingkat`,
  `mode`, `angkaHiasan`, `tipe`) SENGAJA tetap tidak ada di manuskrip —
  semuanya elemen UI-interaktif atau kosmetik (lencana kepercayaan,
  selektor mode, angka hiasan, tag tipe internal) yang wajar tidak masuk
  prosa teks bagikan, sesuai keputusan yang SUDAH diambil di sesi
  sebelumnya (dicek ulang, bukan diasumsikan masih berlaku).

⚠️ **Jebakan metodologi yang ditemukan (dan diperbaiki) sepanjang audit
ini, dicatat karena berpola sama dengan bug lama proyek ini**: skrip
pembanding pertama memakai `new RegExp('\\b' + kata + '\\b')` yang
melewati heredoc + pembungkus JSON tool-call kehilangan SATU lapis
backslash — hasilnya string `'\b'` (karakter BACKSPACE dalam literal JS,
BUKAN batas kata) dibaca sebagai pola yang nyaris tidak pernah cocok,
membuat SELURUH field terlihat "tidak dirender" secara salah. Diperbaiki
dengan fungsi pencocokan kata manual (cek karakter sebelum/sesudah,
tanpa regex sama sekali) — pola persis pelajaran yang sama dari susulan
#4 (salah-positif substring `"Kaidah nomor 1"` di dalam `"...10"`..`"15"`).
Diverifikasi lewat baca kode langsung sebelum & sesudah perbaikan skrip,
bukan dipercaya begitu saja.

`./gradlew compileDebugKotlin` + `testDebugUnitTest`: **426/426 lolos**,
`BUILD SUCCESSFUL`, nol regresi.

## Susulan #7 (2026-09-03) — "perbaiki admin dashboard" (8 poin sekaligus)

**1. Ditemukan: `memory/PRD.md` & `memory/test_credentials.md`** (folder
`memory/` milik REPO ini, terpisah dari memori Claude) mendeskripsikan
**versi Kelyra yang JAUH LEBIH AWAL & tumpukan teknologi TOTAL BERBEDA**:
React 19 + Tailwind + shadcn + FastAPI + MongoDB (Motor) + JWT, BUKAN
Kotlin/Compose Android + Vite/TS yang sekarang. PRD itu mendeskripsikan
admin dashboard yang sudah lebih lengkap di jamannya sendiri: seksi SMTP
email dengan tombol "Send Test", seksi "Gambar & Jargon Beranda" (URL logo/
hero/chest/event editable), notifikasi terjadwal, dll. **Source code versi
itu TIDAK ADA di repo ini** -- cuma dua berkas ringkasan yang tersisa,
kemungkinan tertinggal dari lingkungan/sesi lain. Dipakai sebagai
INSPIRASI struktur (bukan disalin buta) untuk susulan poin 2 di bawah.

**2. Dashboard dipecah dari 1 halaman raksasa jadi 5 seksi sidebar
terpisah** (permintaan eksplisit: "AI dan Payment dll jangan di satu
page"). `paymentView.ts` (dulu 533 baris, 9 `<details>` dicampur jadi satu)
DIHAPUS, diganti 5 berkas baru, semuanya baca/tulis SATU dokumen Firestore
yang sama (`config/global`) tapi lewat formulir terpisah, dan (peningkatan
baru) SETIAP tombol Simpan membaca ULANG seluruh setelan dulu sebelum
menimpa field miliknya sendiri -- supaya kalau dua tab dibuka bersamaan
mengedit seksi berbeda, keduanya tidak saling menimpa:
- `aiView.ts` — Mesin AI (Gemini/DeepSeek + kunci API)
- `midtransView.ts` — Midtrans & Saluran Pembayaran
- `googleView.ts` — Google Sign-In & Play Billing (+ pemetaan produk)
- `maintenanceUpdateView.ts` — Pemeliharaan & Pembaruan Aplikasi
- `miscView.ts` — Notifikasi, Media & Kepatuhan
Helper bersama (`escapeHtml`/`chk`/`opt`/`pesanGalat`) diekstrak ke
`ui-helpers.ts` supaya tidak disalin 5×. `main.ts`'s `SEKSI_ADMIN`
diperbarui. Diverifikasi: `tsc --noEmit` bersih + `npm run build` (Vite)
sukses.

**3. Auto-isi data bawaan saat koleksi kosong** ("jangan biarkan dia
kosong, termasuk setting karakter"). TEMUAN: `PaymentGatewaySettings`
(dokumen tunggal) SUDAH TIDAK PERNAH kosong sejak awal (`ambilPaymentSettings()`
sudah jatuh ke `paymentSettingsBawaan()` kalau dokumen belum ada) -- gap
sungguhan ada di 4 KOLEKSI (Dukun/Knowledge/Paket/Misi) yang sebelumnya
menampilkan daftar KOSONG di proyek Firestore baru, menunggu admin menekan
"Reset ke Bawaan" secara manual. Diperbaiki: `dukunView.ts`,
`knowledgeView.ts`, `missionsPackagesView.ts` (paket & misi) sekarang
mendeteksi daftar kosong lalu OTOMATIS menulis katalog bawaan ke Firestore
SEBELUM merender -- admin pertama yang membuka dashboard (lewat jalur
mana pun, bukan cuma Android dulu) langsung melihat data terisi.

**4. Field kredensial DeepSeek DIKONFIRMASI SUDAH ADA** (dibangun susulan
sebelumnya di sesi ini) — sekarang di seksi "Mesin AI" (poin 2 di atas).
Kemungkinan besar sebab keluhan "MASIH TIDAK ADA": (a) melihat layar admin
Android sendiri (`AdminScreen.kt`) yang MEMANG tidak punya field ini sama
sekali (cuma dashboard web yang punya, dikonfirmasi lewat audit susulan
#4), atau (b) dashboard web belum di-build ulang/refresh sejak
ditambahkan. Bukan bug baru, murni soal lokasi & versi build.

**5. Bug NYATA ditemukan & diperbaiki: sistem "Pembaruan Aplikasi" dulu
TIDAK BENAR-BENAR MEMBLOKIR APA PUN**, dikonfirmasi lewat baca kode
langsung (bukan diasumsikan). Sebelumnya: `forceUpdateEnabled`/
`minimumAppVersion` tersimpan tapi tidak pernah dibaca; `checkForUpdatesAndSync`
cuma menampilkan TOAST info ("pembaruan tersedia") yang bahkan tidak
muncul saat app baru dibuka; `updateDownloadUrl`/`updateChangelog` tidak
pernah ditampilkan; dan perbandingan versinya sendiri salah sasaran
(membandingkan `appCurrentVersion` -- STRING BEBAS yang admin ketik
sendiri -- bukan versi APK yang SUNGGUHAN terpasang).
  Diperbaiki (Android):
  - `KelyraRepository.bandingkanVersi(a, b)` — fungsi murni, perbandingan
    NUMERIK per segmen (bukan leksikografis -- jebakan klasik "1.10.0" <
    "1.9.0" kalau dibandingkan sebagai string).
  - `KelyraRepository.wajibUpdatePaksa(settings)` — fungsi murni,
    membandingkan `BuildConfig.VERSION_NAME` (versi APK SUNGGUHAN yang
    berjalan, dari `versionName` di `build.gradle.kts`) terhadap
    `minimumAppVersion`.
  - `checkForUpdatesAndSync()` diperbaiki memakai `BuildConfig.VERSION_NAME`
    juga (bukan lagi `appCurrentVersion`) untuk perbandingan "ada update".
  - `UpdateRequiredScreen.kt` (baru) — layar blokir penuh, gaya visual sama
    keluarga dengan `MaintenanceScreen.kt`, menampilkan versi terpasang vs
    minimum, changelog, dan tombol unduh (`Intent.ACTION_VIEW` ke
    `updateDownloadUrl`).
  - `MainActivity.kt` disambungkan: `wajibUpdatePaksa()` diperiksa SESUDAH
    mode pemeliharaan (lebih mendesak), admin TETAP dilewatkan (pola sama
    seperti mode pemeliharaan, supaya admin tidak terkunci dari akun
    sendiri kalau salah setel `minimumAppVersion`).
  - **Mode Pemeliharaan DIKONFIRMASI SUDAH benar-benar berfungsi
    sebelumnya** (audit, bukan tambalan) — `MainActivity.kt` genuinely
    memblokir pengguna non-admin.
  10 tes baru (`AppUpdateVersionCompareTest.kt`).

**6. Field "kolom update dan link update"** dijelaskan LANGSUNG di dalam
formulir `maintenanceUpdateView.ts` (bukan cuma di chat) — Versi Saat Ini/
Terbaru/Minimum, Paksa Perbarui, Catatan Pembaruan, URL Unduh — masing-masing
dengan penjelasan satu baris tentang efek sungguhannya (sesudah poin 5 di
atas, penjelasan ini sekarang JUJUR menggambarkan perilaku nyata).

**7. "gali repo github untuk pengoptimalan"** — tidak ada URL repo spesifik
diberikan, dan proyek ini sendiri BUKAN git repo (`Is a git repository:
false`) sehingga tidak ada riwayat/remote untuk digali. Alih-alih menebak
repo yang tidak diketahui, satu peningkatan NYATA & terverifikasi ditemukan
dari `npm run build`-nya sendiri: bundel JS dashboard 621 kB (peringatan
Vite "chunks larger than 500 kB") -- kandidat perbaikan lanjutan: pecah
`import` 5 seksi setelan (dan seksi lain) jadi `import()` dinamis per-klik
sidebar alih-alih semuanya dibundel eager di satu berkas -- BELUM
dikerjakan di susulan ini (di luar 8 poin literal yang diminta), dicatat
sebagai kandidat kerja lanjutan.

`./gradlew compileDebugKotlin` + `testDebugUnitTest`: **436/436 lolos**,
dashboard `tsc --noEmit` + `npm run build`: bersih & sukses.

## Susulan #8 (2026-09-03) — audit backend dashboard & database: "sudah bekerja atau belum"

Diminta eksplisit memeriksa ulang backend dashboard + database, mencari
bagian yang harus diperbaiki dengan teliti. Metodologi: (a) jalankan ulang
suite emulator Firestore nyata, (b) bandingkan skema field TypeScript vs
Kotlin secara MEKANIS (skrip, bukan baca sekilas) untuk 5 tipe yang
di-CRUD dari dashboard, (c) baca setiap modul `admin-dashboard/src/*.ts`
yang belum diaudit detail di susulan sebelumnya, (d) petakan SETIAP nama
koleksi Firestore yang dipakai Android maupun dashboard, silangkan dengan
`docs/firestore.rules`.

**1. Suite emulator: 58/58 tetap lolos.** Tidak ada regresi aturan
keamanan dari seluruh perubahan sesi ini.

**2. Skema field Kotlin ⇄ TypeScript: cocok PERSIS di semua 5 tipe** yang
dashboard CRUD (`PaymentGatewaySettings` 70/70, `Dukun` 24/24,
`KnowledgeUnit` 7/7, `PackageDef` 9/9, `Mission` 12/12) — nol field hilang
di kedua arah.

**3. Bug NYATA ditemukan & diperbaiki: Statistik Pendapatan dashboard
(`revenue.ts`) rusak TOTAL sejak ditulis (FASE 102), belum pernah
ketahuan sebelumnya.** `ambilRingkasanPendapatan()` membaca
`data.status`/`data.amount`/`data.packageName`/`data.gateway`/
`data.createdAt` sebagai field Firestore NATIVE tingkat atas — padahal
`tulisPaymentOrderKeFirestore()` (Android) menulis `PaymentOrder` dengan
pola SATU field `json` (persis sama seperti Dukun/Knowledge/Paket/Misi/
PromoCode di seluruh proyek ini). Field-field itu TIDAK PERNAH ada di
level atas dokumen — akibatnya SETIAP pemanggilan fungsi ini menghasilkan
`totalSukses=0`, seluruh penghitung status =0, dan 20 baris "pesanan
terbaru" kosong ("(tanpa nama paket)", Rp0), TERLEPAS dari berapa pun
transaksi sukses sungguhan yang ada. Rules-nya benar (diverifikasi
emulator), TAPI isi dokumennya tidak pernah dicoba dibaca lewat kode
nyata sampai audit ini — persis jebakan yang sama berulang: "rules diuji,
isi dokumen tidak." Diperbaiki: parse `json` dulu sebelum membaca field,
pola identik seluruh modul lain.

**4. Dikonfirmasi BENAR (bukan bug), diperiksa langsung ke kode, bukan
diasumsikan:**
- `users/{uid}` SENGAJA memakai field Firestore native (BUKAN pola satu-
  field-`json`) di KEDUA sisi (`AuthRepository.kt` Android maupun
  `auth.ts`/`users.ts` dashboard) — konsisten, bukan penyimpangan.
- `broadcast.ts` sudah benar memakai pola `json` (koleksi baru, dashboard
  satu-satunya penulis sejauh ini).
- `naskah_cache`/`data_sekunder_cache`: nama field yang ditulis Android
  (`dataSekunderJson`/`naskahJson`/`versiPrompt`/`dibuatPada`) cocok PERSIS
  dengan `request.resource.data.keys().hasOnly([...])` di rules —
  penulisan cache tidak pernah gagal diam-diam karena nama field meleset.
- `users.ts` memakai `updateDoc` dengan field spesifik (bukan `setDoc`
  menimpa seluruh dokumen) + `increment()` atomik untuk saldo — kelas bug
  "reconstruct tanpa preserve field" (susulan #4) TIDAK ADA di sini.
- Seluruh 15 nama koleksi yang dipakai Android maupun dashboard
  (`users`+4 subkoleksi, `broadcasts`, `dukuns`, `knowledge`, `missions`,
  `packages`, `config`, `promoCodes`, `secrets`, `paymentOrders` lintas-
  pengguna, `data_sekunder_cache`, `naskah_cache`) tercakup di
  `docs/firestore.rules` — nol koleksi yatim.

`tsc --noEmit` + `npm run build`: bersih sesudah perbaikan `revenue.ts`.

## Susulan #9 (2026-09-03) — advanced knowledge Data Sekunder, RAG ringan, kepatuhan cache DeepSeek

**Pertanyaan awal**: "apakah knowledge advanced untuk membaca data sekunder
sudah ada? kalau tidak salah ada 8 point yg dibahas." **Jawaban, dikonfirmasi
dari kode**: metodenya SUDAH ADA & jauh lebih lengkap dari ingatan pemilik
proyek -- `MASTER_SYSTEM_PROMPT_TAHAP2` (`KelyraAIEngine.kt`) punya **12
kelompok analisis** (bukan 8 -- 8 adalah rancangan ASLI sebelum diperluas
TAHAP VII/FASE 31 lama, dikonfirmasi lewat doc comment lama yang masih
menyebut "Kelompok 1-8"), tapi HANYA hidup sebagai teks prompt keras,
tidak pernah terdokumentasi sebagai "pengetahuan" yang bisa dibaca admin.

**A. 18 entri "advanced knowledge" baru** ditambahkan ke katalog Basis
Pengetahuan (`DefaultKnowledgeStore.kt` + `defaults.ts`, diverifikasi
identik lewat skrip diff): 1 ringkasan metodologi, 12 per-kerangka analisis
(Jangkar Panggilan Hidup, Dinamika Karakter Batin, Gaya Relasi & Pemicu
Kuras Energi, Permasalahan Hidup & Simpul Eksistensial, Pesona & Musim
Pikat, Corak Nilai & Pertukaran, Karakter Inti, Corak Kerja & Tempo
Kelompok, Risiko & Ongkos Nyata, Kapasitas & Latihan, Dua Kutub, Watak
Keseharian), dan 5 metodologi lanjutan (Gerbang Kekuatan Bukti -- cara
menimbang kelengkapan data; Uji Nasib Mutlak & Uji Kekhususan -- dua uji
penyeimbang tiap kalimat; Metode Keinginan-Respon -- **cara membandingkan**
dua data yang berlawanan arah; Struktur Variabel & Facet -- **variabel yang
dipakai**: sifat_positif/negatif, aturan, arah_untung/rawan, WAJIB vs
PENDUKUNG; Prinsip Kesetiaan Kerangka). Semua ditulis di level KONSEP, TANPA
nama variabel internal (`V_XXX`) atau istilah sistem apa pun, diverifikasi
lewat `SecrecyGuard` sungguhan (`DefaultKnowledgeStoreSecrecyTest.kt`).

**B. Retrieval RAG ringan menggantikan top-N statis berbasis priority**
(`blokReferensiPengetahuan()`) -- permintaan eksplisit "konversi semua
knowledge kedalam bentuk RAG." Diberi parameter `query` baru (dibangun dari
host+dukunId+pertanyaan bebas penanya, di `buildUserPromptForReading`):
tiap kaidah diberi skor = jumlah token kueri yang cocok di `ctxTags`/`tag`/
`core`-nya, diurutkan skor dulu baru `priority` sebagai pemisah (kueri
kosong -> jatuh balik ke priority semata, kompatibel mundur). **Batasan
jujur, bukan diklaim lebih dari yang sebenarnya**: ini retrieval LEKSIKAL/
kata-kunci (substring, case-insensitive), BUKAN pencarian semantik/
embedding -- aplikasi Android ini tidak punya model embedding maupun basis
data vektor. "RAG" di sini = retrieval sungguhan sadar-kueri, bukan lagi
statis, TAPI belum setara RAG berbasis embedding.

**⚠️ "Tanpa mengurangi sedikitpun" -- DIPENUHI untuk katalog (nol entri
dihapus), BELUM SEPENUHNYA untuk keterpakaian AI.** Ke-29 kaidah BaZi/
Primbon lama (susulan #4/#5 sebelumnya) tetap TIDAK PERNAH lolos saring
`SecrecyGuard.bersih()` di `blokReferensiPengetahuan()` -- artinya SAAT INI
cuma 18 kaidah metodologi baru yang PERNAH terambil retrieval ini, ke-29
fakta BaZi/Primbon mentah menunggu ditulis ulang bersih (seperti 18 entri
baru) sebelum ikut bisa terambil. Ditulis ulang bersih untuk SEMUA 29 fakta
substantif (bukan cuma metodologi) adalah pekerjaan penulisan konten besar
(kira-kira sebanding dengan 18 entri yang baru dikerjakan) -- SENGAJA tidak
digarap sekaligus di susulan ini karena volumenya, dicatat jujur sebagai
pekerjaan lanjutan konkret, bukan diam-diam dianggap selesai.

**C. Bug caching NYATA ditemukan & diperbaiki: susulan #5 sebelumnya
(sebelum RAG sadar-kueri ini) sempat menaruh referensi pengetahuan di
`buildSystemPromptForDukun()` (system prompt).** Begitu retrieval jadi
SADAR-KUERI (poin B), isi itu jadi beda-beda antar panggilan untuk host
yang SAMA -- kalau tetap di system prompt, ini akan MEMATAHKAN awalan yang
bisa di-cache DeepSeek (lihat catatan FORMAT RAMAH CONTEXT CACHING,
`callDeepSeekApi`) untuk SEGALA SESUATU sesudahnya, termasuk "ATURAN OUTPUT
MUTLAK" yang sebenarnya statis -- ditemukan & diperbaiki SEBELUM sempat
dipakai nyata, sebagai bagian dari permintaan eksplisit "pastikan setiap
prompt yg dikirim mengikuti standar cached prompt deepseek." Diperbaiki:
dipindah ke `buildUserPromptForReading()` (userPrompt MEMANG sudah tidak
pernah jadi awalan yang di-cache, beda per bacaan sejak awal proyek ini) --
`buildSystemPromptForDukun()` sekarang KEMBALI 100% deterministik per
host+bahasa, diverifikasi lewat `DeepSeekPromptCachingTest.kt` (system
prompt identik byte-demi-byte walau katalog pengetahuan berubah total).
Diaudit juga `buildSystemPromptForChat`/`buildSystemPromptForGerbang` --
keduanya structural aman (parameter cuma dukun+bahasa, tidak pernah
menerima data per-request), dan urutan `messages[]` DeepSeek (`system`
lebih dulu, `user` sesudah) dikonfirmasi benar di `callDeepSeekApi` untuk
SEMUA 5 titik panggil (Tahap 2, Tahap 3, obrolan, ulang-bersih, Tahap 4).

`./gradlew testDebugUnitTest`: **445/445 lolos** (15 tes baru: 3 RAG-retrieval,
3 caching-regression, ditambah cakupan secrecy 18-entri). Dashboard
`tsc --noEmit` + `npm run build`: bersih.

---

# RINGKASAN URUTAN

```
TAHAP XXI   (FASE 69-70)  Fondasi Firebase Auth + skema Firestore + kontrak buka-app
TAHAP XXII  (FASE 71-73)  Akun lintas-perangkat (+ Google Sign-In NYATA) + peran admin server-side + standar Play Store
TAHAP XXIII (FASE 74-78)  Setelan + katalog + KNOWLEDGE + misi/paket → backend
TAHAP XXIV  (FASE 79-82)  Riwayat bacaan + chat + saldo (atomik) + order → backend
TAHAP XXV   (FASE 83-87)  Cache AI lintas-pengguna, MURNI ORGANIK (dari pemakaian nyata, bukan proses buatan)
TAHAP XXVI  (FASE 88-90)  Pembayaran server-side nyata, Midtrans + Google Play (Cloud Functions) — bisa ditunda
TAHAP XXVII (FASE 91-93)  Migrasi + ketahanan luring + rakit-uji buka-app + audit akhir
TAHAP XXVIII              Pisah dashboard admin — dirinci belakangan
```

25 fase inti (69-93) + satu tahap penutup yang dirinci belakangan. Dikerjakan
satu fase per "lanjut", sama disiplin implementasi→kompilasi→tes→regresi→lapor
yang sudah berlaku sepanjang proyek ini.

---

# APA YANG BISA DIKERJAKAN SEKARANG — sebelum `google-services.json` ada

Pertanyaan pemilik: *"google-services.json belum ada, saya hanya mau aktifkan
jika app sudah hampir beres... sambil menunggu apa yg bisa dikerjakan?"* — alasan
eksplisit yang sudah pernah disebut sebelumnya di proyek ini tetap berlaku dan
KIAN PENTING di sini: **begitu proyek Firebase/Google Cloud diaktifkan dengan
billing, kredit $300 mulai berjalan** — mengaktifkannya sebelum aplikasi siap
memakainya secara berkelanjutan membakar jatah itu sia-sia. Rencana ini dirancang
supaya SEBAGIAN BESAR bisa dikerjakan dulu tanpa proyek Firebase nyala:

**Bisa dikerjakan penuh sekarang (nol ketergantungan Firebase nyata) — status per 2026-09-01:**
- ✅ **SELESAI** — FASE 70: skema data (sudah ditulis lengkap di dokumen ini).
- ✅ **SELESAI** — draf aturan keamanan Firestore FASE 72/78 (termasuk 4 perbaikan
  dari kritik-ulang: akses admin lintas-user, bootstrap admin pertama, pola
  `get`/`list` promoCodes, `request.auth != null` di cache).
- ✅ **SELESAI** — dependensi Firebase (`firebase-bom` 33.7.0, `firebase-auth`,
  `firebase-firestore`, plugin `google-services` didaftarkan tapi belum
  diterapkan) ditambahkan ke `gradle/libs.versions.toml` + kedua
  `build.gradle.kts` — kompilasi nyata dicoba & berhasil (lihat catatan versi
  Kotlin di FASE 69).
- ✅ **SELESAI** — `AuthRepository.kt` kerangka kosong ditulis, sengaja belum
  disambungkan. Kompilasi + regresi penuh (387 tes/50 kelas) dijalankan nyata
  sesudahnya, tetap hijau.
- ✅ **SELESAI** — Riset & spesifikasi (formula signature Midtrans, arsitektur
  RTDN Google Play, versi Firebase BOM/google-services resmi).
- ✅ **SELESAI** — SHA-1 fingerprint debug sudah diambil nyata (lihat catatan di
  FASE 69) — `keytool` dijalankan sungguhan, bukan cuma instruksi.

**Belum dikerjakan, masih menunggu Anda:** langkah klik manual di Firebase
Console (buat proyek, aktifkan Authentication Email/Password, unduh
`google-services.json`) — FASE 69 poin 1-2, satu-satunya bagian TAHAP XXI yang
benar-benar butuh Anda sekarang.

**Terpaksa menunggu `google-services.json` (butuh proyek Firebase nyala):**
- Semua yang butuh KOMPILASI melawan SDK Firebase sungguhan dan MENJALANKAN
  panggilan nyata (FASE 69 dst.) — SDK Firebase butuh file konfigurasi itu untuk
  tahu proyek mana yang dituju, tidak bisa dipalsukan/disimulasikan dengan berarti
- Cloud Functions (TAHAP XXVI) — perlu proyek nyala untuk dideploy, meski KODENYA
  (TypeScript, di luar `app/` Android) bisa ditulis & diuji logika murninya lebih
  dulu tanpa deploy sungguhan

**Rekomendasi urutan kerja sambil menunggu:** saya bisa mulai FASE 70 (finalisasi
skema — sudah di dokumen ini) dan menulis kerangka kode yang AMAN dikompilasi tapi
belum tersambung (persiapan FASE 71-73), supaya begitu Anda bilang "sekarang
aktifkan", sisa pekerjaan tinggal MENYAMBUNGKAN, bukan menulis dari nol.
