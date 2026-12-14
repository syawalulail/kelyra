# Kelyra — Rencana TAHAP XV–XVIII (draf 2, rinci per fase)
## Sensor vs Data · Database Hasil Jadi · Sifat Asli sebagai Ujian · Kalibrasi Usia Pembaca

Lanjutan dari TAHAP XI-XIV (FASE 1-35, TUNTAS) + perbaikan model Gemini di luar rencana.
Dokumen ini menjawab lima permintaan pemilik dalam satu pesan. **Belum ada kode yang
ditulis untuk dokumen ini** — ini murni rencana, sesuai permintaan ("susun masalah ini
dan buat plan penyelesaian"). Kejujuran dulu, baru rencana: beberapa dari lima permintaan
**sudah selesai**, satu **infrastruktur sama sekali baru**, dan satu **butuh riset
lanjutan yang saya kerjakan di sini**.

---

# RINGKASAN JUJUR — mana yang sudah, mana yang baru

| # | Permintaan pemilik | Status nyata |
|---|---|---|
| 1 | Sensor hanya di naskah, Data Primer/Sekunder jujur apa adanya | **SUDAH SELESAI sejak FASE 29-31** — lihat TAHAP XV, ini audit-lock, bukan pekerjaan baru |
| 2-5 | Database hasil jadi (cache lintas pengguna) | **BELUM ADA SAMA SEKALI** — aplikasi ini 100% tanpa backend hari ini. Proyek infra baru, TAHAP XVI |
| Sifat asli sebagai ujian + ritual 66 hari lewat BMAP/Atomic Habits | **RITUAL 66 HARI SUDAH ADA**, generik ke 7 host, BUKAN khusus Aruna seperti diasumsikan. Yang BENAR-BENAR baru: "reveal lalu jalan mengubah" sebagai struktur wajib. TAHAP XVII |
| Usia anak/remaja/dewasa | **GENUINELY BARU**, tidak ada fondasi apa pun sebelumnya. TAHAP XVIII |

Detail tiap baris ada di bawah.

---

# KEPUTUSAN — terkunci, draf 2

1. **Platform database Lapis 1/2 (TAHAP XVI): Firestore.**
2. **Cakupan usia-anak (TAHAP XVIII): lantai keselamatan berlaku ke-7 host sekaligus
   sejak FASE 48**, konten istimewa (FASE 49) tetap dipilot cermin dulu.
3. **Sirius (TAHAP XVI): diserahkan ke saya ("tentukan yg terbaik") — keputusan: SUSUL
   SEGERA, TIDAK dibundel.** Alasannya: Lapis 2 adalah kali pertama aplikasi ini
   menyajikan naskah AI dari cache lintas-pengguna (bukan panggilan langsung) — pola
   yang sudah terbukti berkali-kali di proyek ini (FASE 20-21 lalu 22-26; FASE 33
   cermin-only) adalah buktikan mekanismenya di SATU permukaan dulu sebelum
   menggandakannya, supaya kalau ada cacat desain (kunci cache salah, syarat skip
   keliru, dst) hanya satu host yang perlu diperbaiki, bukan dua sekaligus. TAPI
   membundel keduanya dari awal juga bukan pilihan gegabah — cukup berisiko. Jalan
   tengah yang saya pilih: Aruna dulu (FASE 43), Sirius **LANGSUNG SESUDAHNYA** (FASE
   44, bukan "kapan-kapan nanti") karena keduanya secara arsitektur identik (1-input,
   tanpa target) — begitu mekanisme Aruna terbukti jalan, memindahkannya ke Sirius
   nyaris murni salin-pola, tidak ada alasan menunda lama.

---

# TAHAP XV — Sensor Hanya di Naskah (audit-lock, BUKAN pekerjaan baru)

## Temuan

Baca `MASTER_SYSTEM_PROMPT_TAHAP2` di [KelyraAIEngine.kt:819](../app/src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt:819) — persis ini sudah tertulis di sana sejak FASE 29:

> "CATATAN PENTING — daftar 'label menghakimi' DIHAPUS dari sini. Dulu baris ini
> melarang mutlak kata malas, licik, bodoh, pemarah, tidak setia, jahat, berbahaya...
> Yang berlaku sekarang: sifat apa pun boleh disimpulkan SELAMA ada facet yang
> mendukungnya. Cara menuliskannya diatur di TINGKAT PELEMBUTAN pada prompt Tahap 3,
> bukan dengan melarang katanya di sini."

Plus **UJI KEKHUSUSAN** (penyeimbang UJI NASIB MUTLAK, FASE 29) dan **PERIKSA SEBELUM
KELUAR butir 18**: *"Adakah kesimpulan yang kau kaburkan supaya terdengar aman, padahal
datanya menunjuk sesuatu yang tidak sedap? Kembalikan apa adanya."*

Ini **persis** permintaan Anda. Dua mekanisme yang TERLIHAT seperti sensor tapi
**BUKAN** sensor konten — jangan ikut dibongkar:
- **GERBANG KEKUATAN BUKTI** — menolak kesimpulan tanpa facet pendukung. Ini anti-karangan, bukan anti-kejujuran.
- **UJI NASIB MUTLAK** — menolak klaim kepastian nasib ("pasti bangkrut"). Membiarkannya justru TIDAK jujur — tidak ada bagan yang bisa menjamin kepastian mutlak.

Data Primer (Tahap 1) juga sudah bersih dengan cara yang benar: FASE 4/TAHAP II
menerjemahkan istilah sumber (weton/BaZi) ke bahasa perilaku, itu **penyamaran
metode**, bukan **penghalusan isi** — fakta yang sama, kosakata beda. Tidak melanggar
"jujur apa adanya".

## Celah yang saya temukan: aturan ini cuma hidup di komentar prosa, tidak dijaga tes

Tidak ada satu test pun yang menegaskan "kata sifat mentah TIDAK disensor di Tahap 2".
Kalau fase mendatang tanpa sadar menambah larangan kata baru di `MASTER_SYSTEM_PROMPT_TAHAP2`
(pola yang sudah pernah terjadi — larangan lama itu sendiri baru dicabut FASE 29), tidak
ada apa pun yang akan menangkapnya.

## FASE 40 — Kunci regresi sensor-hanya-di-naskah

Berkas: tes baru saja, `Fase40SensorHanyaDiNaskahTest.kt`. Tidak ada perubahan produksi.

- Uji: `MASTER_SYSTEM_PROMPT_TAHAP2` TIDAK melarang kata sifat generik (pemarah, malas,
  licik, dst) — hanya melarang nama metode/kerangka (weton, BaZi, DISC, dst).
- Uji: `MASTER_SYSTEM_PROMPT` (Tahap 3) yang MEMEGANG larangan/pelembutan kata sifat —
  bukan Tahap 2.
- Uji: CATATAN PENTING dan UJI KEKHUSUSAN tetap ada verbatim (regresi kalau nanti
  terhapus tanpa sadar).

**Selesai bila:** tes ini jadi jaring permanen — fase mendatang yang diam-diam
menyensor Data Sekunder akan gagal tes, bukan lolos tanpa disadari.

---

# TAHAP XVI — Database Hasil Jadi (proyek infrastruktur baru)

## Realita saat ini, jujur

**Aplikasi ini TIDAK PUNYA backend sama sekali.** Dicek `build.gradle.kts`: tidak ada
Firebase, tidak ada Supabase, tidak ada Retrofit/Ktor untuk API kustom. Satu-satunya
penyimpanan adalah **Room** (SQLite lokal per-perangkat) dan panggilan langsung dari
klien ke `generativelanguage.googleapis.com`. "Database di sisi server, terus
terupdate" yang Anda gambarkan **tidak ada bagian yang bisa dipakai ulang** — ini bukan
menyalakan tombol mati, ini membangun dari nol.

## Desain: DUA lapis cache, bukan satu

Membaca ulang permintaan Anda ("data sekunder hasil aruna akan berguna untuk ke 6
lainnya") — ini sebenarnya menyingkap DUA kebutuhan cache yang granularitasnya beda,
dan keduanya harus dipisah supaya yang satu tidak salah dipakai untuk yang lain:

### Lapis 1 — Cache Data Sekunder (Tahap 2), lintas SEMUA host
Data Sekunder Tahap 2 **hanya bergantung pada** `(tanggal_lahir, jam_lahir_ada_atau_tidak,
tanggal_lahir_target)` — sudah dicek di `extractPrimaryData()`, TIDAK ADA parameter host
atau gender sama sekali. Artinya: dua pengguna beda dengan tanggal lahir sama yang
memilih host BERBEDA (satu pilih cermin, satu pilih pimpinan) **sama-sama bisa memakai
Data Sekunder yang identik** — inilah makna sebenarnya "berguna untuk ke 6 lainnya".
Bukan karena datanya "milik Aruna", tapi karena Data Sekunder itu sendiri tidak pernah
tahu host mana yang bertanya.

Kunci cache: `tanggal_lahir` (+ `tanggal_lahir_target` bila dua orang). **Tanpa jam.**
Menghemat panggilan Tahap 2 (system prompt 40.287 karakter — bagian TERBESAR dari COGS
per bacaan, lihat estimasi FASE 36) untuk SETIAP kombinasi tanggal yang berulang,
apa pun host yang dipilih.

### Lapis 2 — Cache naskah utuh (Tahap 3), HANYA host 1-input, HANYA tanpa jam, HANYA tanpa pertanyaan bebas
Ini yang Anda maksud "khusus di Aruna". Tapi saya perlu jujur soal batasnya:

- **Hanya aman untuk host 1-input tanpa target**: cermin (Aruna) dan saudagar (Sirius).
  Kelima host relasional (comblang/sinyal/tabib/pimpinan/empu) butuh `tanggal_lahir_B`
  DAN `relationshipType` sebagai bagian kunci — ruang kombinasinya meledak (≈36.500 ×
  36.500 × beberapa mode), peluang cache HIT-nya mendekati nol secara praktis. Cache
  naskah utuh untuk host relasional bukan "belum waktunya", tapi **tidak masuk akal
  secara matematis** dengan cara kerja saat ini. Saya tetap scope ke Aruna dulu sesuai
  permintaan Anda; Sirius jadi susulan wajar (sama-sama 1-input) tapi TIDAK saya
  bundel otomatis — biar Anda yang putuskan (lihat pertanyaan di akhir dokumen).
- **Temuan yang belum Anda sebut, saya tambahkan sebagai syarat baru**: `buildUserPromptForReading`
  menyisipkan `question` (pertanyaan bebas pengguna) ke prompt Tahap 3 — kalau field
  itu terisi, naskahnya BISA dipengaruhi pertanyaan spesifik itu. Menyajikan cache
  buta tanpa peduli pertanyaan berarti pengguna yang benar-benar bertanya sesuatu
  spesifik diam-diam dapat jawaban generik yang tidak menjawab pertanyaannya, tanpa ia
  tahu. **Syarat skip cache jadi DUA, bukan satu**: `jam_lahir` kosong DAN `pertanyaan`
  kosong. Poin 4 permintaan Anda ("lewatkan saving jika user isi jam") saya luaskan
  jadi dua syarat.
- **Gender**: `extractPrimaryData` tidak memakainya, tapi prompt Tahap 3 tetap
  menyisipkan "Jenis Kelamin: $gender" sebagai konteks mentah ke AI — belum terverifikasi
  betul-betul nol pengaruh ke naskah. Untuk aman, gender ikut masuk kunci cache
  (ruang kuncinya tetap kecil, cuma menambah 2-3x, bukan meledak).

Kunci cache Lapis 2: `(host_id, tanggal_lahir, gender)` — HANYA saat jam kosong DAN
pertanyaan kosong.

## Mekanisme yang Anda sebutkan tapi belum ditulis eksplisit — saya lengkapi

Poin 3 Anda bilang "jika tidak ditemukan, lakukan seperti sekarang" — tapi tidak
menyebut apa yang terjadi SETELAHNYA. Supaya Lapis 1/2 benar-benar terisi (poin 5:
"terus terupdate setiap detik"), alurnya HARUS:

```
permintaan baru masuk
  -> jam kosong? --tidak--> (lewati cache sepenuhnya) proses penuh seperti sekarang
       |ya
  -> cek Lapis 1 (Data Sekunder) by tanggal
       HIT -> pakai, lewati panggilan Tahap 2
       MISS -> panggil Tahap 2 seperti sekarang -> SIMPAN hasilnya ke Lapis 1
  -> (khusus cermin/saudagar) pertanyaan kosong? --tidak--> lewati Lapis 2, proses Tahap 3 penuh
       |ya
  -> cek Lapis 2 (naskah utuh) by (host, tanggal, gender)
       HIT -> salin-tempel, SELESAI, tidak ada panggilan AI sama sekali
       MISS -> panggil Tahap 3 seperti sekarang -> SIMPAN hasilnya ke Lapis 2
```

## Risiko nyata yang harus disampaikan sebelum ini dibangun

1. **Basi/kedaluwarsa akibat versi prompt.** Proyek ini mengubah prompt Tahap 2/3
   HAMPIR SETIAP FASE (35 fase, hampir semua menyentuh prompt). Tanpa penanda versi,
   hasil cache dari sebelum FASE 34 (urutan seksi lama) akan terus disajikan ke
   pengguna baru SETELAH FASE 34 dirilis, tanpa siapa pun sadar itu naskah versi lama.
   **Wajib**: tiap entri cache menyimpan `versi_prompt` (bisa nomor fase terakhir yang
   menyentuh prompt terkait); pembacaan cache menolak entri yang versinya bukan versi
   berjalan. Ini menambah kerja tiap fase mendatang yang menyentuh prompt (naikkan
   nomor versi), tapi tanpa ini seluruh cache jadi utang teknis diam-diam.
2. **Cold start.** Cache kosong di hari pertama — TIDAK ada penghematan sampai
   database terisi secara organik. Kurva yang Anda gambarkan ("eksponensial lalu turun
   drastis setelah puncak") perlu saya koreksi sedikit: yang lebih akurat adalah rasio
   HIT naik BERTAHAP mendekati asimtot tinggi (bukan turun setelah puncak) seiring
   ruang ~36.500 tanggal (100 tahun × 365 hari) makin jenuh terisi — makin banyak
   pengguna, makin besar peluang STATISTIK tanggal yang sama sudah pernah masuk. Tidak
   ada fase "turun drastis"; yang ada plateau tinggi setelah cukup banyak tanggal unik
   terisi. Koreksi ini penting supaya ekspektasi hasilnya tidak meleset.
3. **Biaya baru yang belum ada di model biaya manapun.** Firestore (rekomendasi saya,
   lihat di bawah) bukan gratis di skala besar — murah per operasi (jauh di bawah biaya
   token Gemini), tapi ini LINI BIAYA BARU yang belum pernah dihitung di estimasi FASE 36.
4. **Privasi tetap aman** (konsisten dengan keputusan awal proyek soal fitur "membaca
   orang lain": tanggal lahir kosong tanpa nama tidak berarti apa pun secara hukum) —
   TAPI ini kali pertama data lintas-pengguna disimpan di tempat yang bisa diakses
   ulang oleh pengguna LAIN (sebelumnya tiap hasil hanya tersimpan di Room milik
   perangkat masing-masing). Bukan pelanggaran privasi, tapi perubahan sifat data yang
   layak dicatat sadar-sadar.

## Pilihan platform: Firestore (rekomendasi, bukan keputusan final)

Karena aplikasi ini nol-backend hari ini, opsi paling murah-usaha adalah **Firebase
Firestore**: SDK klien bicara langsung ke database terkelola Google tanpa kode server
sendiri yang perlu dihosting/dirawat, mendukung "terus terupdate" secara alami
(listener real-time), ekosistem sama dengan penyedia Gemini API, tingkat gratisnya
cukup lapang untuk tahap awal. Alternatif (Supabase/backend kustom) butuh hosting +
kode server yang harus dirawat sendiri — biaya usaha lebih tinggi untuk manfaat yang
sama di skala proyek ini. **Ini rekomendasi, saya tandai sebagai keputusan yang perlu
konfirmasi Anda di akhir dokumen** karena artinya menambah dependensi cloud baru +
kemungkinan perlu kartu pembayaran attached ke proyek Firebase (tingkat gratis Firestore
cukup besar tapi bukan tanpa batas).

## FASE 41 — Setup Firestore

Berkas: `app/build.gradle.kts`, `build.gradle.kts` (root), berkas baru `google-services.json`
(root `app/`), `data/repository/CacheHasilJadiRepository.kt` (baru, kerangka kosong dulu).

**Prasyarat dari Anda, BUKAN sesuatu yang bisa saya kerjakan sendiri**: buat proyek
Firebase di [console.firebase.google.com](https://console.firebase.google.com), tambahkan
aplikasi Android dengan package name aplikasi ini, unduh `google-services.json`, taruh di
`app/`. Saya tidak punya akses ke akun Google Anda untuk melakukan ini — kalau dipaksakan
lewat automasi browser, itu justru action berisiko (membuat proyek cloud + kemungkinan
tagihan atas nama Anda) yang harus Anda sendiri yang klik, bukan saya.

Langkah kode (setelah `google-services.json` ada):
1. Tambah plugin `com.google.gms.google-services` ke root `build.gradle.kts` dan terapkan di `app/build.gradle.kts`.
2. Tambah dependensi `firebase-bom` + `firebase-firestore-ktx`.
3. Tulis **security rules** Firestore: baca publik untuk 2 koleksi cache (`data_sekunder_cache`, `naskah_cache`), tulis HANYA bila bentuk dokumen cocok skema yang diharapkan (field wajib ada, tipe benar) — bukan App Check penuh (di luar cakupan draf ini, saya tandai sebagai penyederhanaan yang disengaja, bukan lupa: cache ini bukan data bernilai-uang atau PII, jadi risiko penyalahgunaan rendah, App Check bisa menyusul kalau nanti terbukti perlu).
4. `CacheHasilJadiRepository.kt`: kerangka kosong (constructor + instance Firestore), belum ada fungsi baca/tulis — itu FASE 42/43.

⚠️ **Jangan letakkan `google-services.json` di tempat yang sembarangan ter-share** — bukan rahasia sekritis API key (isinya per-app identifier publik, bukan credential rahasia), tapi tetap bukan berkas yang perlu disebar bebas.

**Selesai bila:** aplikasi tetap compile & seluruh 201 tes lama tetap hijau (belum ada
perubahan perilaku — fase ini murni pemasangan pipa, belum ada yang memakainya).

## FASE 42 — Lapis 1: cache Data Sekunder, lintas 7 host

Berkas: `CacheHasilJadiRepository.kt`, `KelyraAIEngine.kt` (`callTahap2Analysis`).

1. `internal object VersiPromptCache { const val TAHAP2 = 1 }` di `KelyraAIEngine.kt` — dinaikkan MANUAL tiap kali `MASTER_SYSTEM_PROMPT_TAHAP2` berubah maknanya (bukan tiap edit kosmetik). Dari sini seterusnya, **setiap fase mendatang yang menyentuh Tahap 2 wajib menaikkan angka ini** — tambahkan ke daftar "REGRESI WAJIB" proyek.
2. `CacheHasilJadiRepository.bacaDataSekunder(tanggalA, jamAda, tanggalB?): String?` — kunci dokumen `"$tanggalA"` atau `"${tanggalA}__$tanggalB"`, kembalikan null kalau tidak ada ATAU `versiPrompt` tersimpan != `VersiPromptCache.TAHAP2` saat ini (cache basi, perlakukan sebagai MISS, bukan error).
3. `CacheHasilJadiRepository.simpanDataSekunder(...)` — tulis fire-and-forget (tidak memblokir alur pengguna kalau tulisannya lambat/gagal).
4. `callTahap2Analysis`: cek cache dulu (HANYA bila `jamAda == false`, sesuai poin 4 permintaan Anda) sebelum memanggil API; hasil panggilan API (kalau MISS) disimpan ke cache setelah sukses parse.

⚠️ **Seluruh pemanggilan Firestore WAJIB dibungkus try/catch, gagal diam-diam ->
lanjut ke jalur lama** (panggil API seperti biasa) — sama persis disiplin `catatPemakaianToken`
FASE 28: pencatatan/caching tidak boleh pernah menjatuhkan bacaan pengguna.
⚠️ Data Sekunder yang di-cache HARUS persis JSON yang sama yang selama ini dikirim ke
Tahap 3 (`pangkasVariabelDipakaiDariJangkar` sudah terpisah, jangan sampai cache
menyimpan versi SEBELUM pemangkasan lalu terpakai tanpa dipangkas).

**Selesai bila:** tes baru `Fase42CacheDataSekunderTest.kt` — cache MISS pada tanggal baru lalu HIT pada tanggal sama; cache MISS lagi kalau `versiPrompt` dinaikkan manual di tes; cache dilewati total kalau `jamAda == true`; kegagalan Firestore (disimulasikan) tidak pernah melempar exception ke pemanggil.

## FASE 43 — Lapis 2: cache naskah utuh, Aruna (cermin)

Berkas: `CacheHasilJadiRepository.kt`, `KelyraAIEngine.kt` (`generateReadingAsync`).

1. `internal object VersiPromptCache { ...; const val TAHAP3_CERMIN = 1 }` — naik tiap `buildSystemPromptForDukun` ATAU `ArunaBody`/skema cermin berubah maknanya.
2. Syarat masuk jalur cache (SEBELUM memanggil `buildSystemPromptForDukun`/`buildUserPromptForReading` sama sekali): `dukun.dukunId == "cermin"` DAN `birthTime.isBlank()` DAN `question.isBlank()`.
3. Kunci dokumen Lapis 2: `"cermin_${birthDate}_${gender}"`.
4. HIT -> deserialisasi `ReadingResult` tersimpan, kembalikan LANGSUNG, **nol panggilan API** (bukan cuma Tahap 3 — Tahap 2 juga dilewati total, karena naskah lengkap sudah jadi; ini beda dari Lapis 1 yang cuma menghemat SATU panggilan).
5. MISS -> jalur lama SEPENUHNYA (termasuk Lapis 1 di dalamnya, tidak dilewati) -> simpan `ReadingResult` yang berhasil ke Lapis 2 sebelum dikembalikan ke pemanggil.

⚠️ **Hanya cache hasil yang LOLOS `SecrecyGuard.scan()`** (pemeriksaan yang sudah ada di alur normal) — kalau sebuah bacaan sempat bocor istilah lalu jatuh ke fallback deterministik, JANGAN simpan fallback itu sebagai "hasil jadi" permanen untuk semua pengguna tanggal itu selamanya. Cache hanya menyimpan hasil AI yang benar-benar bersih.
⚠️ Kartu ramalan (`sorotan`) dan manuskrip bagikan (`ReadingManuscriptFormatter`) memakai `ReadingResult` yang sama — pastikan serialisasi cache menangkap SELURUH struktur (`envelope` + `arunaBody`), bukan cuma field yang tampak di layar utama, supaya kartu ramalan dari hasil cache tetap lengkap sama seperti hasil panggilan langsung.

**Selesai bila:** tes baru `Fase43CacheNaskahArunaTest.kt` — HIT/MISS/versi-basi seperti FASE 42; DILARANG cache dipakai kalau `birthTime` ATAU `question` terisi (dua tes terpisah); hasil dari cache dan hasil dari panggilan langsung sama-sama lolos `SecrecyGuard`.

## FASE 44 — Susul segera: Sirius (saudagar) ke Lapis 2

Berkas: sama seperti FASE 43, generalisasi `dukun.dukunId == "cermin"` jadi
`dukun.dukunId in setOf("cermin", "saudagar")`, `VersiPromptCache.TAHAP3_SAUDAGAR` terpisah dari `TAHAP3_CERMIN` (basi salah satu tidak ikut membasikan yang lain).

⚠️ Sirius (`saudagar`) punya skema body (`SiriusBody`) berbeda dari `ArunaBody` — pastikan serialisasi Lapis 2 generik terhadap `ReadingResult` secara keseluruhan (sudah begitu sejak FASE 43 kalau didesain benar), bukan ditulis khusus untuk bentuk `ArunaBody`.

**Selesai bila:** tes `Fase43CacheNaskahArunaTest.kt` diperluas (atau kelas baru serupa) mencakup saudagar dengan pola tes yang identik.

## FASE 45 — Verifikasi ketahanan luring/offline (Lapis 1 + Lapis 2 sekaligus)

Berkas: tes baru saja `Fase45KetahananCacheLuringTest.kt`. Tidak ada perubahan produksi
kecuali kalau tes ini menemukan celah try/catch yang bocor.

Simulasikan Firestore tidak terjangkau (mis. mock yang selalu melempar exception) di
titik baca DAN titik tulis, untuk Lapis 1 dan Lapis 2, untuk cermin dan saudagar — pastikan
di semua kombinasi itu aplikasi tetap mengembalikan bacaan yang valid lewat jalur lama,
tidak pernah crash atau mengembalikan null yang tidak tertangani.

**Selesai bila:** regresi wajib proyek (poin 1, "Luring") ikut mencakup Firestore mati,
bukan cuma jaringan Gemini mati seperti sebelumnya.

---

# TAHAP XVII — Sifat Asli sebagai Ujian yang Bisa Dilewati

## Temuan penting: ritual 66 hari SUDAH ADA, generik — bukan permintaan baru

Baca `buildSystemPromptForChat`/`buildUserPromptForChat` di
[KelyraAIEngine.kt:2413-2525](../app/src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt:2413) —
**"TIRAKAT LAKU SPIRITUAL 66 HARI"** tiga babak (hari 1-21/22-44/45-66) yang eksplisit
dirancang dari **prinsip BMAP dan Atomic Habits**, dengan larangan tegas menyebut nama
kerangka itu ("DILARANG KERAS menyebutkan... Atomic Habits, BMAP, BJ Fogg...") —
persis mekanisme yang Anda minta, **sudah berjalan untuk SEMUA 7 host**, bukan cuma
Aruna. Ini bukan pekerjaan baru; ini pekerjaan yang sudah selesai entah di fase
sebelumnya dalam sejarah proyek ini yang tidak masuk 35-FASE terakhir yang saya kerjakan.

## Yang BENAR-BENAR baru: "reveal lalu jalan mengubah" sebagai struktur WAJIB

Ritual 66 hari yang ada sekarang aktif **reaktif** — muncul kalau pengguna bertanya/
mengeluh di chat. Permintaan Anda lebih besar: sifat asli negatif harus DIPERLAKUKAN
sebagai ujian sejak naskah UTAMA (bukan cuma chat lanjutan), dengan titik berat ganda —
mengungkap (reveal) DAN jalan mengubahnya — sebagai satu paket, bukan reveal-saja.

Field `nasihat_meletup` (Kelompok 12, FASE 31) sudah menyentuh arah ini untuk SATU
sifat (pola meletup) di SATU host (cermin) — tapi tidak ada aturan yang memaksa pola
"reveal -> jalan mengubah" berlaku KONSISTEN di semua tempat sifat negatif muncul
(watak_kesehariaan, sifat_yang_disimpan, dugaan_asal, dan padanannya di 6 host lain).

## FASE 46 — Rumus REVEAL + JALAN, dipasang di MASTER_SYSTEM_PROMPT (semua host)

Berkas: `KelyraAIEngine.kt` (`MASTER_SYSTEM_PROMPT`, Tahap 3, shared).

Tambahkan satu kaidah baru setara UJI RELATE & RUMUS KEMAMPUAN: setiap kali field
menyimpulkan sifat negatif Pihak A, WAJIB berbentuk dua-bagian bukan satu — pengungkapan
sekaligus arah yang bisa dilangkah. Bentuknya: **[SIFATNYA APA ADANYA] + [INI UJIAN
YANG BISA DILEWATI, BUKAN VONIS TETAP] + [SATU LANGKAH KONKRET AWAL]**. Beda dengan
RUMUS KEMAMPUAN (khusus Pihak B, mengubah label jadi kecakapan) — ini untuk Pihak A,
TIDAK mengubah labelnya (tetap "apa adanya" sesuai TAHAP XV), hanya WAJIB memberi
pintu keluar dalam kalimat yang sama atau kalimat berikutnya.

1. Seksi baru "RUMUS REVEAL + JALAN" ditambahkan setelah "TINGKAT PELEMBUTAN", sebelum
   "ATURAN SOROTAN" — posisi ini dipilih supaya dua kaidah yang saling terkait
   (seberapa keras diungkap, lalu apa yang menyusul setelah diungkap) berdekatan.
2. Contoh WAJIB disertakan (pola yang sudah terbukti efektif di UJI RELATE & RUMUS
   KEMAMPUAN — kaidah tanpa contoh cenderung diinterpretasikan longgar oleh AI).
3. Tambahkan ke `ATURAN OUTPUT MUTLAK` trailer tiap host (`buildSystemPromptForDukun`)
   sebagai butir baru (jadi butir ke-7), sejajar UJI RELATE/TINGKAT PELEMBUTAN/RUMUS
   KEMAMPUAN yang sudah ada di sana.

⚠️ **Jangan sampai kaidah ini bentrok dengan UJI NASIB MUTLAK** — "jalan keluar" yang
disebut TIDAK BOLEH berbunyi seperti janji pasti berhasil ("lakukan X maka Y pasti
teratasi"), harus tetap berkondisi, sama seperti seluruh kaidah lain di prompt ini.
⚠️ Field yang SIFATNYA netral/positif TIDAK wajib memakai rumus ini — ini KHUSUS sifat
negatif Pihak A, jangan sampai AI memaksakannya ke semua field sehingga naskah terasa
berulang-ulang.

**Selesai bila:** tes baru `Fase46RevealJalanTest.kt` — seksi baru ada verbatim dengan
contoh; trailer tiap host memuat rujukannya; bersih `SecrecyGuard`; regresi FASE
29-35 (UJI RELATE, RUMUS KEMAMPUAN, dugaan_asal, dst) tetap hijau tanpa berubah bentuk.

## FASE 47 — Sambungkan reveal+jalan ke ritual 66 hari yang sudah ada

Berkas: `KelyraAIEngine.kt` (`buildSystemPromptForChat`, `buildUserPromptForChat`,
`formatSecondaryDataForChat`).

Saat ini `buildUserPromptForChat` menyimpulkan "akar problem" dari histori obrolan +
data sekunder secara umum (instruksi generik "Gabungkan data sekunder... simpulkan akar
problem"). Perkuat instruksinya supaya SECARA EKSPLISIT menarik dari
`watak_kesehariaan`/`sifat_yang_disimpan`/`cara_kau_meletup`/`dugaan_asal` (cermin) dan
padanan field negatif tiap host lain (`luka_yang_kau_bawa_sendiri` Zahra, `tanda_awal_retak`
Lian, `sisi_menutup_diri`-setara di host lain — inventarisasi persis field mana per host
jadi langkah pertama fase ini) sebagai sumber utama "problem" yang dipecahkan ritual 66
hari — menutup lingkaran dari reveal di naskah utama ke jalan keluar di chat lanjutan.

1. Inventarisasi: untuk tiap 7 host, field mana di skema Tahap 3 masing-masing yang
   berisi sifat/pola negatif Pihak A (bukan Pihak B, dan bukan field relasional silang).
2. `formatSecondaryDataForChat` (yang membangun konteks chat dari `consultation`
   tersimpan) dipastikan MENYERTAKAN field-field itu apa adanya ke konteks chat — cek
   dulu apakah sudah tersertakan (kemungkinan sudah, karena field ini prinsipnya
   bagian dari "Hasil Pembacaan Naskah" yang disebut `buildSystemPromptForChat` poin 1;
   BUKAN diasumsikan, harus diverifikasi baris per baris).
3. `buildUserPromptForChat` instruksi poin 1 diperkuat: "Prioritaskan field [daftar per
   host] sebagai sumber utama akar problem, BILA relevan dengan curahan/pertanyaan
   penanya saat ini" — bukan menggantikan penyimpulan dari histori obrolan, melengkapi.

**Berlaku untuk 7 host** sesuai permintaan Anda ("tujuannya 1: mengubah kondisi saat
ini") — bukan cuma Aruna.

⚠️ Jangan jadikan ini WAJIB MUTLAK (memaksa tiap jawaban chat menyeret sifat negatif
walau penanya bertanya hal lain sama sekali) — kata kuncinya "BILA relevan", supaya
`buildSystemPromptForChat`'s logika "jawab dulu, tawarkan ritual belakangan" (poin 4,
sudah ada) tidak rusak jadi memaksakan topik.

**Selesai bila:** tes baru `Fase47SumberProblemRitualTest.kt` — instruksi field-per-host
ada di `buildUserPromptForChat` untuk ke-7 host; kata "BILA relevan" (atau padanannya)
ada supaya tidak memaksa; regresi ritual 66 hari yang sudah ada (kalau ada tes lama untuk
`buildSystemPromptForChat`, jalankan ulang) tetap hijau.

---

# TAHAP XVIII — Kalibrasi Usia Pembaca

## Prinsip yang saya pegang ketat (sesuai instruksi eksplisit Anda)

**Tidak ada perubahan pada Data Primer/Sekunder** kecuali SATU field baru (`usia`) yang
murni informasi, bukan pengubah metode. Perubahan HANYA di cara penyampaian Tahap 3.

## Klarifikasi penting: field `usia` baru ini BUKAN pelanggaran larangan lama

Prompt sekarang punya larangan keras "DILARANG menyebut usia atau tanggal kalender" di
beberapa tempat (`tangga_latihan`, `tanda_pemulihan_bertahap`, dst) — **larangan itu
tentang KLAIM WAKTU DI MASA DEPAN** ("di usia 33-48 kau akan...", ramalan bertitimangsa
yang tidak bisa dipertanggungjawabkan). Field `usia` yang saya usulkan di sini punya
tujuan BERBEDA TOTAL: bukan isi ramalan, melainkan **sinyal internal ke sistem** untuk
memilih gaya penyampaian yang mana. AI tidak diinstruksikan untuk MENYEBUT usia
pembaca di naskah — hanya memakainya diam-diam untuk memilih di antara 3 gaya. Saya
akan menulis instruksi ini secara eksplisit di prompt supaya AI tidak salah paham
menyamakan dua hal ini.

## V_USIA — variabel baru di Data Primer

`usia = tahun_berjalan - tahun_lahir` (perhitungan sederhana, tidak butuh presisi hari/
bulan untuk keperluan tiering ini). Ditambahkan sebagai facet baru, TIDAK memengaruhi
perhitungan sifat/rumah/dsb sama sekali — murni angka informasi yang dibaca Tahap 3
untuk memilih tier di bawah.

**Tidak ada gerbang akses berbasis usia** (sesuai catatan Anda: orang tua boleh iseng
menguji anaknya) — usia hanya masuk sebagai data, tidak pernah membatasi siapa yang
boleh memakai aplikasi.

**Suara tetap netral pihak ketiga** — AI TIDAK diinstruksikan berbicara seolah sedang
bicara ke orang tua ("anak Anda..."), juga tidak berasumsi siapa yang membaca. Naskah
ditulis seolah ditujukan ke sosok itu sendiri (konsisten dengan gaya "kau" yang sudah
dipakai di semua host), hanya kedalaman/kerangka argumennya yang menyesuaikan usia.

## Cakupan host — koreksi dari draf pertama ("tandai jika anak! berlaku di semua")

Draf awal saya menempatkan Tingkat Anak sebagai pilot 1-host (cermin), mengikuti pola
dugaan_asal/Kelompok 12 (FASE 31/33). **Itu keliru untuk bagian ini secara spesifik.**
Pemilik menegaskan: deteksi usia-anak WAJIB berlaku di ke-7 host sejak awal, bukan
dipilot bertahap — karena tidak ada gerbang akses berbasis usia, orang tua bisa saja
menguji anaknya lewat host MANA PUN (saudagar/karier, pimpinan/hierarki, dst — bukan
cuma cermin). Pola pilot-1-host cocok untuk fitur PENINGKATAN MUTU (di mana host lain
tetap baik-baik saja tanpa fitur itu), tapi TIDAK cocok untuk fitur PENCEGAHAN BAHAYA —
membiarkan 6 host lain terus mengeluarkan naskah gaya dewasa (P1 mentah, vonis "apa
adanya" tanpa bingkai) ke bacaan bayi/anak selama fitur ini "menunggu giliran rollout"
berarti membiarkan persis skenario yang dikhawatirkan pemilik (ibu baru kaget membaca
vonis mentah) tetap terjadi di 6 dari 7 pintu masuk aplikasi.

**Pembagian dua lapis, bukan satu, supaya "berlaku di semua" tetap bisa dikerjakan
secara realistis:**
- **Lantai keselamatan (WAJIB, ke-7 host, FASE 48, TIDAK ditunda):** begitu `usia < 10`
  terdeteksi, di HOST MANA PUN — TINGKAT PELEMBUTAN dipaksa naik ke P3 (lantai
  tertinggi, tidak pernah P1/P2 mentah) DAN rumus REVEAL+JALAN (FASE 46) jadi wajib
  terisi di setiap field sifat negatif. Ini generik, tidak butuh konten baru per host —
  hanya menaikkan lantai pelembutan yang SUDAH ADA di seluruh 7 host sekaligus.
- **Konten istimewa (peningkatan mutu, FASE 49, pilot cermin dulu):** field prospektif
  `sifat_yang_dipantau`/`kondisi_yang_menguatkan`/`kondisi_yang_meredakan` yang
  membalik `dugaan_asal` — ini KONTEN BARU yang butuh dirancang & diuji hati-hati
  (bukan cuma menaikkan angka lantai), jadi tetap masuk akal dipilot di cermin dulu
  SETELAH lantai keselamatan FASE 48 sudah menjaga 6 host lainnya secara umum. Susulan
  ke 6 host lain jadi fase terpisah, sama seperti pola TAHAP VIII->IX.

Susunan ini saya pilih supaya "berlaku di semua" benar-benar berarti hari pertama fitur
ini aktif — bukan janji rollout yang baru lengkap beberapa fase kemudian.

## Tingkat 1 — Anak (usia < 10 tahun)

**Masalah inti yang Anda gambarkan, saya setujui sepenuhnya**: metode ini
birthdate-invariant — bacaan bayi umur 1 hari akan bilang hal sama dengan bacaan orang
dewasa dari tanggal lahir sama. Itu justru **keunikan bernilai** (data dini untuk
intervensi dini) TAPI mengungkap "bayi ini berpotensi pemarah dan haus pujian" secara
langsung ke pembaca yang mungkin ibu baru akan terasa seperti tuduhan pada makhluk yang
belum berbuat apa-apa — reaksinya bisa syok, cemas, resistan, uninstall, atau menggugat
buta, persis yang Anda khawatirkan.

**Desain: balik arah dugaan_asal (FASE 33), dari retrospektif jadi prospektif.**

Mekanisme `dugaan_asal`/`PETA_ASAL_SIFAT` (FASE 33) SUDAH punya persis alat yang
dibutuhkan: metafora "rumah" (lingkungan/konteks pembentuk, sengaja abstrak, DILARANG
MUTLAK menyebut peran keluarga spesifik seperti ayah/ibu). Untuk dewasa dipakai
retrospektif ("dari rumah mana sifat ini kemungkinan berasal"). Untuk tingkat Anak, saya
usulkan dipakai **prospektif**: bukan "dari mana sifat ini datang", tapi **"rumah/kondisi
seperti apa yang berpotensi MENGUATKAN sifat ini bila terus berulang, dan rumah seperti
apa yang berpotensi meredakannya"** — dua kutub, bukan tebakan asal-usul. Sifat intinya
(dari V_SIFAT_ASLI) tetap sama disebutkan APA ADANYA (tidak melanggar TAHAP XV), tapi
posisinya digeser jadi **AKIBAT** dari sebuah kondisi yang BELUM TENTU terjadi — bukan
label yang sudah menempel pada anak itu.

Bentuk konkret yang saya usulkan:
- `sifat_yang_dipantau` — nama sifat dari V_SIFAT_ASLI, ditulis netral ("kecenderungan pemarah", bukan "anak ini pemarah")
- `kondisi_yang_menguatkan` — 1-2 kalimat gambaran situasi/pola (BUKAN peran keluarga spesifik, sama seperti aturan dugaan_asal yang sudah ada) yang BILA BERULANG cenderung menebalkan sifat itu
- `kondisi_yang_meredakan` — pasangannya, situasi yang cenderung melunakkan
- `bingkai_wajib` — kalimat pembuka yang SELALU menyertakan makna "ini kecenderungan bawaan yang arahnya masih bisa dibentuk, bukan vonis" (mengikat UJI NASIB MUTLAK yang sudah ada — kecenderungan ANAK KECIL paling rentan disalahartikan sebagai vonis mutlak dibanding pembaca dewasa, jadi kaidah ini butuh ditegaskan lebih keras khusus di tier ini)

Field ini TETAP hasil MEMILIH dari peta yang sudah dikurasi (seperti dugaan_asal),
BUKAN karangan bebas — mewarisi seluruh pagar FASE 33 (DILARANG istilah klinis, DILARANG
peran keluarga spesifik, dst).

## Tingkat 2 — Remaja (usia 10-20 tahun), skema yang Anda minta

Remaja BUKAN "anak kecil versi lebih besar" maupun "dewasa versi lebih kecil" — beda
kebutuhan psikologisnya: sudah cukup sadar diri untuk memahami sifat sendiri secara
langsung (tidak perlu dibalik jadi prospektif seperti tier Anak), TAPI identitas masih
terbentuk, jadi label yang KAKU/PERMANEN berisiko jadi ramalan yang menggenapi diri
sendiri (self-fulfilling) dengan cara yang lebih kuat dibanding pembaca dewasa yang
sudah lebih mapan konsep dirinya.

Usulan: **pakai TINGKAT PELEMBUTAN yang sudah ada (P1/P2/P3), tapi naikkan lantai
minimalnya**. Untuk dewasa, P1 boleh "nyaris apa adanya". Untuk remaja, saya usulkan
lantai minimal jadi setara P2 (selalu lewat suara host + pasangan penyeimbang) — TIDAK
PERNAH P1 mentah, walau sifatnya netral/lembut. Bahasanya sendiri **tidak berubah** dari
kosakata yang sudah ada (tidak perlu kosakata "anak-anak"), hanya frekuensi pembungkusnya
dinaikkan. Tambahan: field reveal+jalan dari TAHAP XVII (FASE 46) WAJIB selalu terisi di
tier ini (tidak boleh reveal tanpa jalan, sama sekali, tanpa pengecualian). Karena
TINGKAT PELEMBUTAN dan FASE 46 sama-sama hidup di `MASTER_SYSTEM_PROMPT` yang dipakai
bersama, **tier ini otomatis berlaku ke ke-7 host sejak FASE 48** — sama seperti lantai
keselamatan Tingkat Anak, bukan konten istimewa yang perlu dipilot.

## Tingkat 3 — Dewasa (usia > 20 tahun)

**Tidak ada perubahan.** Ini gaya yang sudah dipakai sekarang di seluruh 35 fase
sebelumnya. Baseline.

## FASE 48 — V_USIA + lantai keselamatan Anak/Remaja, ke-7 host sekaligus

Berkas: `KelyraDeterministicKnowledgeEngine.kt` (`extractPrimaryData`/`buildDataPrimerJson`),
`KelyraAIEngine.kt` (`MASTER_SYSTEM_PROMPT_TAHAP2`, `MASTER_SYSTEM_PROMPT`).

1. `V_USIA` — facet baru murni informasi: `{"usia": <Int>}`, dihitung dari
   `tahun_berjalan - tahun_lahir` di `extractPrimaryData`. TIDAK memengaruhi pencarian
   entitas/sifat apa pun — literal cuma angka yang dilewatkan ke Data Primer JSON.
2. `MASTER_SYSTEM_PROMPT_TAHAP2`: tambah catatan V_USIA di DAFTAR VARIABEL, dengan
   penjelasan tegas: field ini HANYA dipakai Tahap 3 untuk memilih gaya penyampaian,
   BUKAN bahan kesimpulan sifat/kelompok apa pun — supaya Tahap 2 tidak salah paham
   mencoba "menyimpulkan sesuatu" dari usia.
3. `MASTER_SYSTEM_PROMPT` (Tahap 3): seksi baru "KALIBRASI USIA PEMBACA" — definisi 3
   tingkat (Anak <10, Remaja 10-20, Dewasa >20 — TIDAK memakai kata "anak-anak"/"bocah"
   di ISI naskah, istilah ini cuma untuk instruksi internal), dengan **klarifikasi
   eksplisit** yang memisahkan field ini dari larangan usia lama (supaya AI tidak
   menyamakan "pakai V_USIA untuk gaya" dengan "DILARANG menyebut usia" yang sudah ada
   di seksi lain — dua aturan ini HARUS berdampingan tanpa saling meniadakan).
4. Kaidah lantai wajib (berlaku SEMUA host lewat prompt bersama):
   - Anak: TINGKAT PELEMBUTAN dipaksa P3 untuk SELURUH field sifat negatif (bukan
     dipilih AI per-kasus seperti biasa), DAN rumus REVEAL+JALAN (FASE 46) wajib
     terisi tanpa pengecualian, DAN UJI NASIB MUTLAK ditegaskan ulang lebih keras
     khusus tier ini (lihat `bingkai_wajib` di TAHAP XVIII bagian Tingkat Anak).
   - Remaja: TINGKAT PELEMBUTAN lantai minimal P2 (tidak pernah P1 mentah), rumus
     REVEAL+JALAN wajib terisi tanpa pengecualian.
   - Dewasa: TIDAK ADA perubahan, ini baseline yang sudah berjalan.
5. `buildSystemPromptForDukun` trailer (ATURAN OUTPUT MUTLAK) tiap host: tambah butir
   yang merujuk seksi KALIBRASI USIA PEMBACA, sejajar butir REVEAL+JALAN dari FASE 46.

⚠️ **Ini fase yang paling rawan bentrok dengan larangan usia lama** — uji secara
eksplisit bahwa `V_USIA` tidak pernah bocor jadi kalimat "kau berusia X tahun" atau
klaim linimasa apa pun di naskah keluaran; field ini murni switch internal.
⚠️ Data Primer untuk bacaan DUA orang: `usia` dihitung untuk Pihak A saja secara wajar
(Pihak B cuma tanggal lahir tanpa konteks "siapa yang membaca"), JANGAN sampai
kalibrasi tingkat usia diterapkan berdasar usia Pihak B — yang membaca naskahnya
selalu Pihak A.

**Selesai bila:** tes baru `Fase48KalibrasiUsiaTest.kt` — `V_USIA` terbit benar untuk
beberapa tahun lahir uji; seksi KALIBRASI USIA PEMBACA ada dengan 3 tingkat + klarifikasi
eksplisit vs larangan lama; lantai P3/P2 tertulis wajib untuk Anak/Remaja di MASTER_SYSTEM_PROMPT;
trailer ke-7 host merujuknya; bersih `SecrecyGuard`; regresi penuh 35+ fase sebelumnya hijau.

## FASE 49 — Konten istimewa Tingkat Anak: pembalikan dugaan_asal, pilot cermin

Berkas: `KelyraDeterministicKnowledgeEngine.kt` (`PETA_ASAL_SIFAT`, fungsi baru
`dugaanPencegahanUntuk`), `Models.kt` (`ArunaBody` + kelas baru), `KelyraAIEngine.kt`
(skema cermin), `Stage3HostResultViews.kt`, `ReadingManuscriptFormatter.kt`.

1. Fungsi baru `internal fun dugaanPencegahanUntuk(sifat: String): RumahPencegahan?` di
   samping `dugaanAsalUntuk` yang sudah ada (FASE 33) — **memakai peta yang SAMA**
   (`PETA_ASAL_SIFAT`), TIDAK membuat peta kedua terpisah (satu sumber kebenaran, dua
   cara membaca: retrospektif untuk dewasa, prospektif untuk anak). Bentuk hasil beda:
   `RumahPencegahan(kondisiMenguatkan: String, kondisiMeredakan: String)` — bukan
   daftar 2-3 kandidat seperti `dugaanAsalUntuk`, karena di sini TIDAK ada percabangan
   "yang mana benar" (itu konsep retrospektif) — yang ada cuma dua kutub (menguatkan vs
   meredakan) untuk SATU sifat yang sama.
2. `V_ASAL_SIFAT` di Data Primer: bercabang menurut `V_USIA` — kalau `usia < 10`,
   kirim bentuk pencegahan (`kondisi_menguatkan`/`kondisi_meredakan`) BUKAN bentuk asal
   (`gambaran`/`yang_kau_pelajari_di_sana`). Field JSON-nya sendiri tetap `V_ASAL_SIFAT`
   (satu variabel, dua bentuk tergantung usia) — TIDAK menambah variabel baru di Data
   Primer, cukup mencabangkan isinya.
3. `ArunaBody.dugaanAsal` — perluas jadi bisa menampung bentuk pencegahan (properti
   opsional baru `bentukPencegahan: BentukPencegahanAnak?`, TIDAK menghapus properti
   lama, supaya bacaan lama dewasa yang tersimpan tetap terbaca dari DB).
4. Prompt Tahap 2/3 cermin: instruksi baru KHUSUS saat `usia < 10` — pembuka WAJIB
   `bingkai_wajib` (lihat desain di atas), field `sifat_yang_dipantau`/
   `kondisi_yang_menguatkan`/`kondisi_yang_meredakan`, DILARANG MUTLAK peran keluarga
   spesifik (warisan dari FASE 33), DILARANG istilah klinis (warisan dari FASE 33).
5. UI (`ArunaResultView`) + manuskrip: render bentuk pencegahan kalau ada, bentuk asal
   kalau tidak (mutually exclusive per bacaan, ditentukan `usia` saat bacaan dibuat).

⚠️ **Uji lolosnya sama seperti UJI RELATE**: buang `bingkai_wajib`, baca ulang
`kondisi_menguatkan` sendirian — kalau terasa seperti vonis tetap tanpa itu, pembukanya
belum cukup kuat, tulis ulang. Ini tier PALING RENTAN disalahartikan sebagai vonis
mutlak (bayi tidak bisa membantah, tidak bisa "tumbuh dan membuktikan sebaliknya" di
mata pembaca yang cemas) — UJI NASIB MUTLAK harus dijalankan LEBIH KETAT di sini
dibanding tier lain, bukan standar yang sama.
⚠️ **Jangan biarkan mekanisme ini terasa seperti kuisioner "gaya parenting yang benar"**
— ini tetap bacaan reflektif seperti host lain, bukan artikel psikologi parenting.
Suara host (Mbah Aruna) tetap dipertahankan.

**Selesai bila:** tes baru `Fase49PencegahanAnakTest.kt` — `dugaanPencegahanUntuk`
menghasilkan dua kutub untuk sifat yang sama yang diuji `dugaanAsalUntuk` (memakai peta
sama, verifikasi silang); percabangan usia<10 di Data Primer teruji; skema cermin
menerima bentuk baru; bacaan lama (dewasa, bentuk asal) tetap ter-decode utuh (kompatibilitas
mundur, pola yang sama seperti FASE 33's `ArunaBody bentuk lama tetap ter-decode`);
bersih `SecrecyGuard`; DILARANG peran keluarga spesifik & istilah klinis tetap diuji.

## FASE 50-51 — dikerjakan lalu direvisi. FASE 52-55 — slotnya terbuka lagi, isinya belum ditentukan.

**Koreksi dari pemilik (penting, saya sempat salah menafsirkan cakupannya):** perintah
*"dugaan rumah hanya ada di ARUNA, tidak ada di yang lain"* adalah **HANYA tentang satu
fitur** (`dugaan_asal`) — **BUKAN perintah membatalkan FASE 50-55 sebagai nomor fase**,
dan bukan perintah menghentikan pekerjaan rollout host secara umum. Draf sebelumnya di
bagian ini menulis "DIBATALKAN... tidak akan dikerjakan... jangan dibuka kembali" —
itu **melebih-lebihkan** instruksi aslinya. Diperbaiki di sini.

**Yang sebenarnya terjadi:** rencana semula FASE 50-55 adalah merollout `dugaan_asal`
ke 6 host tersisa satu-per-satu. **FASE 50 (saudagar) dan FASE 51 (comblang) sempat
benar-benar dikerjakan** — kode, skema prompt, model, UI, manuskrip, tes, semuanya
sempat ada dan lolos regresi penuh. Setelah itu pemilik meminta `dugaan_asal` ditarik
kembali ke cermin saja. Kedua fase itu **DICABUT SELURUHNYA** (khusus bagian
`dugaan_asal`-nya):
- `Models.kt`: `dugaanAsal` dihapus dari `SiriusBody` dan `BomiBody`. Tetap ADA (tidak
  disentuh) di `ArunaBody` -- itu satu-satunya tempat yang sah.
- `KelyraAIEngine.kt`: seksi `ATURAN MODUL BARU ... dugaan_asal` dan skema JSON
  `"dugaan_asal": {...}` dihapus dari blok `specificPrompt` saudagar dan comblang,
  diganti satu baris CATATAN eksplisit "SENGAJA TIDAK ADA di host ini" supaya tidak
  diam-diam ditambahkan lagi tanpa sadar.
- `Stage3HostResultViews.kt` & `ReadingManuscriptFormatter.kt`: blok render dugaan_asal
  dihapus dari `SiriusResultView`/`BomiResultView` dan blok manuskrip saudagar/comblang.
- Tes: `Fase50DugaanAsalSaudagarTest.kt` dihapus total (isinya murni soal dugaan_asal,
  tidak ada sisa yang relevan). `Fase51ComblangTest.kt` ditulis ulang -- tes
  `corak_benang_jodoh` (fitur TERPISAH, TIDAK disinggung perintah pencabutan) tetap
  utuh; tes dugaan_asal dibuang, diganti satu tes yang justru menegaskan dugaan_asal
  TIDAK ADA di skema comblang.
- Tes penjaga baru: `DugaanAsalEksklusifCerminTest.kt` -- mengunci permanen bahwa
  HANYA cermin yang boleh meminta `dugaan_asal`, memindai ke-6 host lain eksplisit.
  Ini yang mencegah FASE 52-55 (atau fase mana pun di masa depan) diam-diam mengulang
  kesalahan yang sama.

**`corak_benang_jodoh` di comblang TIDAK ikut dicabut** -- perintah pemilik spesifik
menyebut "dugaan rumah", bukan menyinggung sistem kecocokan itu sama sekali. Keduanya
fitur berbeda yang kebetulan sama-sama ditambahkan di FASE 51.

**FASE 52-55, sebagai rollout `dugaan_asal` ke sinyal/tabib/pimpinan/empu: TIDAK
DIKERJAKAN** — itu bagian yang memang terkena batasan permanen (dijaga
`DugaanAsalEksklusifCerminTest.kt`), `dugaan_asal` sendiri tidak akan pernah keluar
dari cermin. **Tapi nomor fase 52-55 itu sendiri
TIDAK gugur** — kalau pemilik mau lanjut mengembangkan sinyal/tabib/pimpinan/empu
lebih dalam (mis. field baru yang lain, atau `corak_benang_jodoh`-style matching
untuk host yang relevan), itu bisa dipakai lagi untuk isi lain. Belum ada isi baru
yang ditentukan untuk slot ini -- perlu digali dulu bersama pemilik, sama seperti
fase-fase lain sebelum dikerjakan.

---

# TAHAP XIX — MUTU BACA: ALUR, PENGULANGAN, JUDUL, BAHASA

Isi untuk slot FASE 52+ (lihat catatan di atas; slot semula bernomor 52-55, diperluas
jadi 52-60 setelah arahan pemilik memecah pekerjaan per-host — lihat RANCANGAN di
bawah). Dipicu oleh audit pemilik atas
[Dua Bara Satu Sumbu](https://claude.ai/code/artifact/2dd7b9cd-92b2-4798-a5ce-f87cbaa9cf52)
(simulasi comblang) yang menemukan empat masalah. Sebelum menulis rencana, tiap
masalah diverifikasi dulu supaya BUKAN sekadar dibenarkan mentah-mentah -- diperiksa
apakah akarnya cuma di satu naskah simulasi itu, atau sungguh sistemik di ke-7 host.

## TEMUAN -- keempatnya sistemik, bukan cuma di satu naskah

**M1. Tidak ada alur cerita.** ± 20 bagian tiap bacaan 2-orang dirender dalam urutan
apa pun composable-nya dipanggil di kode -- bukan urutan yang dipikirkan sebagai
busur cerita. FASE 34 dulu cuma menata level makro (Kelompok 12 -> dugaan asal ->
"bagian inti lama" -> modul TAHAP VIII/IX -> laku -> penutup); DI DALAM "bagian inti
lama" dan "modul TAHAP VIII/IX" -- tempat mayoritas ~20 bagian itu sebenarnya hidup
-- urutannya tidak pernah dipikirkan ulang. Akibatnya pembaca lompat dari sisi ke
sisi tanpa pernah merasa cerita itu *membangun* ke suatu tempat.

**M2. Pengulangan.** Diperiksa `PERIKSA SEBELUM KELUAR` yang sudah ada: butir 9 (UJI
TUMPANG TINDIH) memang ada, tapi itu HANYA mengecek pasangan field yang namanya
disebut eksplisit (mis. `corak_di_bawah_tekanan` vs `corak_dalam_kelompok`) --
bukan pemeriksaan lintas SELURUH ~20 field satu bacaan. Contoh nyata dari naskah
Bomi: fakta "sumbu pendek Pihak A/gampang tersulut" jadi tumpuan di sedikitnya 5
bagian berbeda (Dari Luar & Sebenarnya, Irama Harian, Pantangan Maut, Risiko Bila
Dibiarkan, Dugaan Asal) -- masing-masing ditulis ulang dengan kata beda, tapi fakta
yang sama. Tidak ada instruksi yang menyuruh AI melacak fakta apa yang SUDAH dipakai
sebelum menulis field berikutnya.

**M3. Judul bagian membingungkan.** Diaudit SELURUH pemanggilan `SectionCard(judul =
...)` di `Stage3HostResultViews.kt` (semua 7 host) -- setiap judul adalah string
literal yang ditulis ad hoc saat field itu ditambahkan (lintas puluhan fase berbeda,
oleh saya), TANPA aturan kejelasan yang mengikat. Contoh nyata yang ditemukan (bukan
cuma dari Bomi):
| Judul sekarang | Masalahnya |
|---|---|
| "DUA SISI, DIJAGA ADIL" | menjelaskan ATURAN PENULISAN (kaidah 1:1), bukan ISI bagian |
| "KUNCI PENAKLUK" | "penakluk" (conqueror) terdengar agresif, salah konteks utk bacaan asmara |
| "PANTANGAN MAUT" | "maut" (deadly) berlebihan, terdengar menakut-nakuti |
| "LAKU MERAJUT" / "MENENUN ULANG HUBUNGAN" | metafora tenun host, tak instan dipahami pembaca baru |
| "PETA DUA SUMBU" | **tabrakan makna**: "sumbu" dipakai bermakna TEMPO/ARAH di sini, tapi bermakna WATAK PEMARAH ("sumbu pendek") di bagian lain naskah yang SAMA |
| "AMBANG MENGEJARMU" / "SIMPUL TERTUA" / "PANTULAN KALIAN BERDUA" | abstrak, perlu baca isi dulu baru paham judulnya soal apa |
Pola ini muncul di ke-7 host, bukan cuma comblang.

**M4. Bahasa rancu.** Ditelusuri ke RUMUS KEMAMPUAN (FASE 32): rumus [KEMAMPUAN] +
["terutama jika ..."] + [KONSEKUENSI] WAJIB dipakai utuh untuk SETIAP sifat Pihak B,
tapi tidak ada batas berapa kali frasa sambung yang SAMA boleh dipakai literal dalam
satu bacaan. Di naskah Bomi, klausa "terutama jika" muncul persis 3x hanya di SATU
bagian (Dua Sisi) untuk Pihak B -- pola kalimatnya jadi terasa seperti cetakan yang
sama ditempel berulang, bukan tulisan yang mengalir. Ditambah kebiasaan menumpuk
banyak anak kalimat dengan tanda pisah (—) dalam satu kalimat panjang, alih-alih dua
kalimat pendek yang lebih mudah dicerna.

> CATATAN KEJUJURAN: naskah Bomi yang diaudit ini ditulis TANGAN mengikuti persis
> aturan prompt yang berlaku (bukan keluaran API sungguhan, API belum aktif -- lihat
> [[kelyra-project-status]]). Kalau seorang penulis yang sadar sedang mengikuti aturan
> sudah menghasilkan pengulangan sebanyak ini, AI yang mencocokkan pola tanpa
> kesadaran itu SAMA ATAU LEBIH rawan melakukannya. Temuan M2 & M4 karena itu tetap
> sinyal sah soal celah di ATURAN prompt, bukan cuma soal satu naskah simulasi.

## RANCANGAN — direvisi setelah arahan pemilik

**Koreksi dari pemilik (dua hal):**
1. *"di split dan kerjakan satu satu agar maksimal"* — M1 (alur) dan M3 (judul)
   semula dirancang sebagai DUA fase lintas-7-host (satu fase judul untuk semua host,
   satu fase alur untuk semua host). Digabung jadi **satu fase per host** (judul +
   alur dikerjakan bersamaan per host, karena keduanya saling bergantung — judul
   tidak bisa final sebelum alurnya final) dan dipecah jadi 7 fase terpisah, satu per
   host, supaya tiap host dapat perhatian penuh, bukan disapu rata dalam satu
   pengeditan besar yang tergesa.
2. *"format output setiap dukun beda, tidak dibangun di format atau alur yg sama.
   melainkan sesuai topiknya masing masing"* — busur 5-babak generik yang sebelumnya
   dirancang di sini (Kilas Awal → Mengenal Lebih Dalam → Titik Gesek → Jalan Keluar
   → Penutup) **DICABUT sebagai template wajib seragam**. Setiap host punya topik
   yang genuinely beda (cermin = introspeksi diri, saudagar = karier, comblang =
   kecocokan pasangan yang sudah serius, sinyal = membaca sinyal PDKT tahap awal,
   tabib = pemulihan setelah luka, pimpinan = kepemimpinan & pola warisan, empu =
   kesiapan kongsi/bisnis) — busur ceritanya harus ditemukan dari topik itu sendiri,
   bukan dipaksa masuk cetakan yang sama. Konsep arah per host (BUKAN spek final —
   itu kerja fase-nya masing-masing) untuk orientasi urutan pengerjaan:

| Host | Topik | Arah busur (indikatif, difinalkan di fase host itu) |
|---|---|---|
| comblang | kecocokan pasangan serius | citra di luar → sisi asli tiap orang → gesekan → cara rukun & bertumbuh |
| saudagar | karier & rezeki | modal alami → yang mentok/plafon → risiko dibiarkan → yang belum dijual → langkah |
| sinyal | membaca sinyal PDKT | skor/radar duluan → cara ia menunjukkan & menutup diri → risiko salah baca → latihan diri |
| tabib | pemulihan hubungan terluka | akar masalah gamblang → luka siapa punya siapa → pantulan hubungan → langkah menenun ulang → tanda pulih |
| pimpinan | kepemimpinan & pola warisan | dilihat dari luar → pola berulang & sebabnya → kapasitas yg perlu dibangun → arah |
| empu | kesiapan kongsi/bisnis | kecocokan mode kerja → dinamika kongsi → risiko/tanda retak → klausul & langkah konkret |
| cermin | introspeksi diri | citra luar vs dalam → dugaan asal satu sifat → pola harian → kapasitas kosong → laku |

M1+M3 (per host, di atas) TIDAK menyentuh prompt/AI sama sekali — murni UI, nol
risiko regresi konten, terverifikasi penuh tanpa API key. M2+M4 (FASE 59-60, di
bawah) tetap LINTAS-HOST karena keduanya aturan penulisan generik (anti-pengulangan,
variasi kalimat) yang sifatnya sama pentingnya di topik apa pun — bukan sesuatu yang
perlu berbeda per topik seperti M1/M3.

**Urutan pengerjaan 7 fase host** (comblang duluan karena sudah terdiagnosis
lengkap dari naskah yang diaudit; cermin terakhir karena itu host andalan/paling
mapan — pelajaran dari 6 host lain baru diterapkan ke situ):
**FASE 52 comblang (SELESAI) → FASE 53 saudagar (SELESAI) → FASE 54 sinyal (SELESAI)
→ FASE 55 tabib (SELESAI) → FASE 56 pimpinan (SELESAI) → FASE 57 empu (SELESAI) →
FASE 58 cermin (SELESAI)**. **TAHAP XIX SELESAI, 7/7 host.**

**FASE 58 (cermin) — ringkasan hasil:** busur final 5 babak — Kilas Cermin (tiga
retak, lapis permukaan) → Watak Keseharian & Dugaan Asal (watak keseharian, sifat
yang disimpan, cara kau meletup, nasihat meletup, dugaan asal) → Lapisan Lebih Dalam
(lapis tengah, lapis karya, lapis dasar, dua kutub, ambang negosiasi, risiko
dibiarkan, tanda mundur, pantulan utuh) → Laku & Langkah (laku fajar, tangga
latihan, yang kosong dalam dirimu, empat lensa) → Refleksi Penutup. **Cuma 1 dari
21 judul diganti** (`cermin_pertanyaan` → `PERTANYAAN UNTUK DIRENUNGKAN`, konsisten
lintas host) — TERENDAH dari ke-7 host, bahkan lebih rendah dari saudagar (1/19).
Cermin adalah host paling matang/paling lama diiterasi ("Pembaca Cermin Sukma"),
judulnya sudah punya kualifier jelas sejak awal. **dugaan_asal TIDAK diubah
strukturnya** -- hanya posisi relatifnya berubah (tetap menutup Babak 2, konsisten
dengan urutan makro FASE 34 lama, cuma sekarang granular per-field). Nol duplikat
sejak-definisi (M2) -- cermin cuma 1 orang, tidak punya field dua-orang yang jadi
sumber duplikat di comblang/tabib/empu.

**Efek samping penting:** rework ini membalik SEBAGIAN urutan makro FASE 34 lama --
"Kilas Cermin" (tiga retak) sekarang MEMBUKA naskah, mendahului Kelompok 12 (dulu
sebaliknya); "Pantulan Utuh" sekarang menutup Babak 3, BUKAN lagi penutup paling
akhir naskah (peran itu sekarang dipegang "Pertanyaan untuk Direnungkan"). Ini
evolusi arsitektur yang disengaja (busur granular FASE 58 menggantikan urutan makro
FASE 34), bukan regresi. `Fase34UrutanSeksiTest.kt` (guard regresi permanen dari
FASE 34) diperbarui isinya untuk memverifikasi urutan FASE 58 yang berlaku sekarang
-- didokumentasikan eksplisit di komentar tesnya sendiri kenapa berubah, kriteria
"tidak ada bagian yang hilang" tetap dipegang teguh. Diverifikasi via
`Fase58CerminBusurTest.kt` (8 tes) + `Fase34UrutanSeksiTest.kt` yang diperbarui
(6 tes, semua lolos).

**FASE 57 (empu) — ringkasan hasil:** busur final 5 babak — Kecocokan Awal (ragam
persekutuan, kesan awal vs kenyataan) → Neraca Kongsi (pos menguatkan/membebani,
intisari dia, siapa lebih banyak berkontribusi) → Titik Rawan (beda irama kerja,
pola kongsi berulang, tanda awal retak, beda arah & prioritas, menemukan jalan
tengah, risiko dibiarkan, garis bawah/putusan) → Klausul & Langkah (lakukan,
hindari, klausul yang perlu ditulis, naskah siap pakai, empat lensa) → Refleksi
Penutup. **6 dari 20 judul diganti.** Temuan penting: host ini punya **DUA**
duplikat sejak-definisi sekaligus (baru pertama kali dua sekaligus di satu host) —
(1) `neraca_kontribusi` ≡ `neraca_memberi` comblang/`neraca_luka` tabib, kode bahkan
sudah mengaku via komentar "dipinjam dari Bomi, konsep sama"; (2) `beda_irama_kerja`
vs `peta_dua_sumbu`, pola sama seperti `irama_harian`/`peta_dua_sumbu` di comblang.
Kedua kasus direkomendasikan ke FASE 59 untuk dibedakan fokusnya di instruksi Tahap
3. Ditemukan juga SATU kebocoran bahasa internal-authoring nyata: judul lama
menyebut nama host sendiri ("PENIMBANGAN AWAL MASTER LIAN") — pola yang sama dengan
"PANEL SATU" (comblang, FASE 52) — dibersihkan jadi "KESAN AWAL VS KENYATAAN".
Sebagian besar judul lain sudah lugas (bahasa bisnis/kontrak). Diverifikasi via
`Fase57EmpuBusurTest.kt` (7 tes).

**FASE 56 (pimpinan) — ringkasan hasil:** busur final 5 babak — Bagaimana Kau Dilihat
(posisimu, dirimu dilihat dari atas) → Mengenal Sang Pemimpin (rasi atasan, yang
ditakutkan pemimpinmu) → Pola yang Terus Berulang (pola berulang, kenapa selalu
begini, jebakan tersembunyi, batas toleransimu, beda arah & prioritas, menemukan
jalan tengah, tanda mundur) → Arah yang Benar (siasat yang mempan, kemampuan yang
perlu dibangun, naskah 1 halaman, tangga latihan, empat lensa) → Refleksi Penutup.
**8 dari 18 judul diganti** — MEMPERHALUS pola dari FASE 52-55: bukan murni "romantis
vs analitis". Pimpinan bertopik kerja/hierarki (mirip saudagar) tapi tetap butuh
banyak perbaikan karena memakai metafora ALAM/TUBUH yang tidak instan dipahami
("ARAH ANGIN", "PUSARAN", "KARANG TERSEMBUNYI", "DAGU") — beda dari saudagar yang
bahasanya langsung ("MEDAN KERJA", "TITIK KURAS"). Pola yang lebih akurat: bukan
topik host yang menentukan, tapi KECENDERUNGAN METAFORA yang dipakai saat field itu
ditulis. `peta_dua_sumbu` (tipe sama dgn comblang/tabib) disamakan lagi jadi "BEDA
ARAH & PRIORITAS" untuk konsistensi. Diverifikasi via `Fase56PimpinanBusurTest.kt`
(7 tes; satu tes awal gagal karena kesalahan tes sendiri — mengecek "TINGKAT
KEYAKINAN" sebagai literal padahal dipanggil tanpa parameter judul eksplisit,
sehingga stringnya cuma ada di definisi fungsi bersama, bukan di call site — bukan
bug kode, diperbaiki dengan menghapus pengecekan itu dari tes).

**FASE 55 (tabib) — ringkasan hasil:** busur final 5 babak — Potret Kalian Saat Ini
(benang kamu/dia, gambaran hubungan kalian) → Di Mana Lukanya Bermula (titik silang,
beda irama, akar yang sebenarnya, pola lama yang terus berulang) → Luka Siapa Punya
Siapa (dua jenis luka, siapa merasa lebih banyak memberi, pola jalinan kalian, dua
sisi bergantian, tanda mundur, risiko dibiarkan) → Jalan Menenun Ulang (menenun
ulang, bahasa minta maaf, kalimat penawar, tanda pemulihan bertahap) → Refleksi
Penutup. **6 dari 19 judul diganti** — mendukung pola dari FASE 52-54: host
"romantis-matang" (comblang, tabib) lebih rawan judul abstrak dibanding host
"analitis" (saudagar, sinyal). Ditemukan juga: `neraca_luka` tabib memakai KONSEP
YANG SAMA PERSIS dengan `neraca_memberi` comblang (cuma diberi nama "luka"),
judulnya kini disamakan gayanya (`SIAPA MERASA LEBIH BANYAK MEMBERI`) supaya jujur
soal isinya. Metafora benang/tenun ("BENANG KAMU/DIA", "MENENUN ULANG HUBUNGAN")
dipertahankan karena MAPAN di dalam host ini sendiri (dipakai berulang & konsisten)
— beda dengan "SIMPUL TERTUA"/"DUA TENUN"/"PANTULAN KALIAN BERDUA" yang tetap gagal
uji tebak-isi-sebelum-baca walau ikut kosakata benang yang sama. Diverifikasi via
`Fase55TabibBusurTest.kt` (7 tes).

**FASE 54 (sinyal) — ringkasan hasil:** busur final 5 babak — Skor & Radar (tera
utama, tera ranah) → Membaca Dia (pamor, topeng & isi, gerak terbaca, pola
ketertarikanmu) → Risiko Salah Baca (dua tempo kalian, cermin silang, dua kutub,
ambang mengejarmu, risiko dibiarkan, tanda mundur) → Latihan & Langkah (latihan diri,
laku tujuh hari, kalimat pemantik, yang kosong dalam dirimu) → Refleksi Penutup.
**Temuan lagi-lagi berbeda dari comblang:** cuma 3 dari 18 judul diganti (`AMBANG
MENGEJARMU` → `KAPAN SAATNYA BERHENTI`, abstrak per audit awal; `CERMIN SILANG` →
`MENEMUKAN JALAN TENGAH`, modul generik sama seperti comblang/saudagar; `CERMIN
PERTANYAAN` → `PERTANYAAN UNTUK DIRENUNGKAN`, konsisten lintas host) — sinyal
bahkan sudah punya kualifier yang comblang tadinya HILANG ("DUA KUTUB DALAM DIRIMU"
vs comblang punya "DUA KUTUB" bare). "dua_tempo_kalian" memakai tipe `PetaDuaSumbu`
yang sama dengan "peta_dua_sumbu" comblang, tapi judulnya di sini tidak pernah
memakai kata "sumbu" — nol tabrakan makna. Diverifikasi via
`Fase54SinyalBusurTest.kt` (7 tes).

**Pola yang mulai terlihat lintas 3 fase pertama:** host-host yang topiknya lebih
"analitis/langsung" (karier, PDKT-radar) sudah punya judul yang cukup lugas sejak
lama; host yang topiknya lebih "romantis-matang" (comblang, kemungkinan tabib) lebih
rawan metafora berlebihan/dramatis. Ini pola awal, bukan kesimpulan final — 3 fase
tersisa (tabib, pimpinan, empu) akan menguji apakah pola ini bertahan.

**FASE 53 (saudagar) — ringkasan hasil:** busur final 5 babak — Modal Alami (empat
cahaya, cahaya paling redup, benang merah karier) → Cara Kau Bekerja (medan kerja,
daya tahan, cara menakar diri) → Titik Mentok (titik kuras, simpul arah, kapasitas vs
ambisi, plafon & pengungkitnya, tanda mundur) → Yang Belum Dijual & Langkah Maju
(keahlian belum terjual, arah rezeki, kunci pergeseran, yang kosong dalam dirimu,
tangga latihan, empat lensa) → Refleksi Penutup (tingkat keyakinan, cermin
pertanyaan). **Temuan berbeda dari comblang:** judul saudagar TERNYATA sudah lugas
sejak awal (bahasa karier langsung, bukan metafora romantis) — cuma 1 dari 19 judul
diganti (`CERMIN PERTANYAAN` → `PERTANYAAN UNTUK DIRENUNGKAN`, konsisten dengan
comblang, karena masalahnya generik lintas host bukan spesifik satu host). Diperiksa
juga untuk duplikat sejak-definisi seperti irama_harian/peta_dua_sumbu di comblang —
**tidak ditemukan** di saudagar (titik_kuras/simpul_arah/plafon/kapasitas_vs_ambisi
semuanya diagnosis berbeda meski bertema sama "kenapa belum maju"). "Medan Kerja" &
"Titik Kuras" yang sebelumnya berdampingan (Row 2 kolom) sekarang dipisah ke babak
berbeda (2 vs 3) sesuai busur baru — dikonversi dari Card manual ke SectionCard.
Diverifikasi via `Fase53SaudagarBusurTest.kt` (7 tes).

**FASE 52 (comblang) — ringkasan hasil:** busur final 5 babak — Citra di Luar (panel
dari-luar) → Sisi Asli Kalian Berdua (sisi kamu/dia, hal tak terucap) → Titik Gesek
(irama harian, peta dua sumbu→"beda arah & prioritas", neraca kuasa, neraca memberi,
dua kutub, tanda mundur, risiko dibiarkan) → Jalan Rukun & Bertumbuh (cermin silang,
kunci/pantangan, laku merajut, tangga latihan, bahasa kasih, pertumbuhan bersama,
corak benang jodoh) → Refleksi Penutup (tingkat keyakinan, cermin pertanyaan). 12
dari 21 judul ditulis ulang; 9 dibiarkan (sudah cukup jelas). Temuan dicatat, BUKAN
diperbaiki di fase ini (di luar cakupan UI-only): `irama_harian` dan `peta_dua_sumbu`
sama-sama berinti "tempo A vs B + titik benturan" sejak definisi skemanya — sementara
ditempatkan berjauhan + judul tak lagi berbagi kata "sumbu", tapi instruksi Tahap 3
yang membedakan fokus keduanya secara eksplisit direkomendasikan masuk FASE 59.
`ModulCerminSilang`/`ModulTingkatKeyakinan`/`ModulCerminPertanyaan` (dipakai lintas
host) diberi parameter `judul` opsional (default = judul lama) supaya comblang bisa
dikustomisasi tanpa mengubah host lain. Diverifikasi via `Fase52ComblangBusurTest.kt`
(8 tes: kelengkapan 21 field, urutan 5 babak, judul baru ada, judul lama tak lagi
dipakai, nol kata "sumbu" di string judul, sinkron dengan `ReadingManuscriptFormatter`).

## Pola tiap fase host (berlaku FASE 52-58, isi topik menyesuaikan tabel di atas)

**Koreksi tambahan dari pemilik:** (a) busur baru WAJIB menampung SEMUA output yang
sudah direncanakan untuk host itu saat ini — tidak boleh ada field yang diam-diam
hilang karena tidak muat di busur baru; (b) prinsip anti-pengulangan diperjelas —
*"memention diperbolehkan, tapi mengulang suatu hal sebagai inti yang sama tidak
boleh"*. Artinya field boleh MENYINGGUNG sekilas fakta yang sudah muncul di bagian
lain (mis. "...seperti sudah disebut di atas, saat sumbunya tersulut...", sebagai
konteks penyambung), tapi field itu sendiri harus punya INTI/fokus yang beda dari
field lain — bukan menjadikan fakta yang sama sebagai pusat pembahasannya untuk
kedua/ketiga kali. Ini prinsip yang sama dengan FASE 59 (M2) di bawah, tapi berlaku
juga di tahap PERANCANGAN busur (FASE 52-58), bukan cuma nanti di instruksi AI —
kalau saat memetakan field ke busur ketemu dua field yang intinya sama sejak dari
definisinya (bukan cuma berpotensi ditulis AI secara repetitif), itu tandanya
definisi field-nya sendiri perlu dipertajam bedanya, dicatat sebagai temuan di fase
itu, bukan dibiarkan.

Per host: (0) **inventarisasi WAJIB** — daftar SEMUA field yang ada di body class
host itu (`Models.kt`) + skema prompt-nya, jadi checklist; (1) petakan tiap field di
checklist itu ke sebuah busur bertema topiknya sendiri (bukan tabel indikatif di atas
mentah-mentah — itu titik berangkat, bukan jawaban akhir) — checklist harus TERPAKAI
HABIS, bukan sebagian; (2) tulis ulang SEMUA `judul` host itu supaya bahasa
sederhana, bisa ditebak isinya sebelum dibaca, tidak ada tabrakan kata kunci bermakna
ganda dalam host yang sama, dan metafora (kalau dipakai) instan dipahami; (3) reorder
pemanggilan `SectionCard`/composable di `XResultView` DAN label di
`ReadingManuscriptFormatter` supaya sinkron dengan busur baru.

⚠️ Ini kerja EDITORIAL per host, bukan aturan yang ditulis sekali lalu berlaku
otomatis ke host lain — busur & judul comblang TIDAK disalin ke saudagar dsb.
⚠️ Ganti judul/urutan TIDAK mengubah field JSON/Kotlin di baliknya — nol risiko ke
skema, DB, atau tes lapisan model.
⚠️ Field yang TIDAK ADA di host tertentu (kelas body-nya memang tidak punya field
itu) dilewati, bukan dipaksa ada supaya busurnya "lengkap" — beda dengan field yang
ADA tapi lupa dipetakan, itu yang dicegah oleh checklist di langkah (0).

**Selesai bila (per fase host):** checklist langkah (0) semua tercentang di busur
baru (nol field hilang diam-diam); busur host itu punya alasan yang jelas terhubung
ke topiknya (bisa dijelaskan dalam satu kalimat kenapa bagian X ada sebelum Y); tiap
judul bisa ditebak isinya sebelum dibaca; nol tabrakan kata kunci; nol dua field yang
intinya sama sejak definisi (atau, kalau ketemu, sudah dicatat & dipertajam bedanya);
label `ReadingManuscriptFormatter` sinkron; regresi FASE 34 (jumlah bagian tak
berkurang) tetap lolos; kartu berjudul tanpa isi tetap nol.

## FASE 59 — Anti-pengulangan lintas-bagian (M2, lintas 7 host)
Berkas: `KelyraAIEngine.kt` (`MASTER_SYSTEM_PROMPT`, seksi baru + `PERIKSA SEBELUM
KELUAR` butir baru).

Instruksi baru, berlaku SEMUA field Tahap 3 di ke-7 host — memakai istilah pemilik
langsung (*"memention diperbolehkan, tapi mengulang suatu hal sebagai inti yang sama
tidak boleh"*) supaya jelas ini BUKAN larangan menyebut fakta yang sama sama sekali:
> Sebelum menuliskan sebuah field, tandai fakta INTI yang mau dipakai sebagai
> TUMPUAN/FOKUS UTAMA field itu. MENYINGGUNG SEKILAS fakta yang sudah jadi tumpuan
> field lain BOLEH — sebagai konteks penyambung kalimat, bukan sebagai isi utama.
> Yang DILARANG: menjadikan fakta yang SAMA sebagai tumpuan/fokus utama DUA field
> atau lebih dalam satu bacaan (walau kalimatnya ditulis beda kata). Kalau fakta itu
> sudah jadi fokus utama field sebelumnya, field ini WAJIB salah satu dari: (a) pilih
> fakta lain dari data yang tersedia sebagai fokus utamanya, atau (b) kalau field ini
> memang secara struktural harus menyambung fakta itu (mis. "laku" wajar menyambung
> "pantangan"), fokus utamanya WAJIB pindah ke sesuatu yang BELUM jadi fokus field
> mana pun sebelumnya -- konsekuensi baru, konteks baru, atau langkah konkret baru,
> bukan fakta itu sendiri diulang dengan kata lain.

Ditambahkan sebagai butir baru di `PERIKSA SEBELUM KELUAR` (menyusul butir 9 UJI
TUMPANG TINDIH yang sudah ada, tapi cakupannya SELURUH field bukan cuma pasangan
bernama): "Adakah field yang FOKUS UTAMAnya (bukan singgungan sekilasnya) sama
persis dengan field sebelumnya, tanpa fokus baru? Tulis ulang atau ganti fokusnya."

⚠️ Instruksi teksnya bisa diuji ADA (pola tes yang sudah mapan di proyek ini), tapi
KETAATAN AI padanya baru bisa diverifikasi setelah API key aktif -- dicatat jujur di
laporan fase, bukan diklaim "sudah teruji" begitu instruksi ditulis.

**Selesai bila:** instruksi baru ada di `MASTER_SYSTEM_PROMPT` dan berlaku ke-7 host
(diuji lewat trailer/pemanggilan seperti butir-butir lain); `SecrecyGuard` bersih;
regresi penuh hijau.

**SELESAI.** Instruksi ditulis sebagai seksi baru "UJI PENGULANGAN — SATU FAKTA, SATU
FOKUS UTAMA" di `MASTER_SYSTEM_PROMPT`, tepat setelah UJI RELATE & DAYA SINGGUNG
(bukan sebagai butir `PERIKSA SEBELUM KELUAR` -- ternyata checklist itu HANYA ada di
`MASTER_SYSTEM_PROMPT_TAHAP2`, bukan di prompt Tahap 3 ini; pola yang lebih cocok di
Tahap 3 adalah seksi "UJI ..." mandiri dengan pemeriksaan tertanam di dalamnya sendiri,
persis seperti UJI RELATE & DAYA SINGGUNG sudah melakukannya).

**Klarifikasi cakupan temuan M2 (penting):** dari 3 "duplikat" yang tercatat di
FASE 52-57, ternyata cuma **2 yang benar-benar pengulangan DALAM SATU naskah**
(comblang: `irama_harian`/`peta_dua_sumbu`; empu: `beda_irama_kerja`/`peta_dua_sumbu`)
-- keduanya kini diberi catatan pembeda fokus eksplisit langsung di instruksi
host masing-masing (irama_harian/beda_irama_kerja = tempo HARIAN/OPERASIONAL;
peta_dua_sumbu = tempo & FOKUS ARAH JANGKA PANJANG). Yang ketiga (tabib
`neraca_luka` ≡ comblang `neraca_memberi` ≡ empu `neraca_kontribusi`, sama-sama
memakai tipe `NeracaMemberi`) BUKAN pengulangan dalam-satu-naskah -- ketiganya
berasal dari HOST BERBEDA yang dokumennya tidak pernah muncul bersamaan ke satu
pembaca. Ini reklasifikasi jujur: temuan itu tetap sah dicatat sebagai indikasi
penulisan skema yang agak generik/dipinjam mentah (bukan salah), tapi BUKAN target
aturan anti-pengulangan FASE 59 (yang khusus soal repetisi dalam satu bacaan) --
tidak diberi perbaikan di sini karena tidak ada yang perlu diperbaiki dari sisi
pembaca.

Diverifikasi via `Fase59AntiPengulanganTest.kt` (8 tes): seksi ada & berisi aturan
inti, diwarisi ke-7 host, bersih `SecrecyGuard`, catatan pembeda comblang & empu ada
dan spesifik, pimpinan (yang tidak punya field tempo ganda) TIDAK ikut kebocoran
catatan itu.

⚠️ Sama seperti dicatat di rencana: teks instruksinya SUDAH ada & teruji sebagai
string, tapi KETAATAN AI terhadapnya (apakah naskah sungguhan jadi lebih sedikit
mengulang) baru bisa dipastikan setelah API key aktif -- bukan diklaim "terbukti
berhasil" hanya karena instruksinya tertulis.

## FASE 60 — Variasi kalimat & konektor RUMUS KEMAMPUAN (M4, lintas 7 host)
Berkas: `KelyraAIEngine.kt` (Sumbu 2 / RUMUS KEMAMPUAN, sekitar deklarasi FASE 32).

1. Ganti mandat "gunakan frasa 'terutama jika'" jadi memilih dari SET konektor:
   {"terutama jika", "apalagi kalau", "khususnya saat", "paling kentara waktu",
   "gampang muncul kalau"} -- WAJIB tidak memakai konektor yang SAMA dua kali dalam
   satu bacaan.
2. Aturan baru "batasi klausa bertumpuk": kalau satu kalimat sudah punya 2 tanda
   pisah (—) atau lebih, WAJIB dipecah jadi 2 kalimat pendek pada revisi berikutnya.

**Selesai bila:** instruksi baru ada & tercakup di trailer 7 host; `SecrecyGuard`
bersih; regresi penuh hijau. (Ketaatan AI: sama seperti FASE 54, baru terverifikasi
penuh setelah API aktif.)

**SELESAI.** Dua perubahan:
1. RUMUS KEMAMPUAN butir 2 diganti nama dari "TERUTAMA JIKA" (frasa tunggal wajib)
   jadi "KLAUSA KONDISI" + seksi VARIASI KONEKTOR (5 pilihan, dilarang sama dua kali
   dalam satu bacaan). Contoh di prompt sendiri diperbarui memakai DUA konektor
   berbeda (bukan "terutama jika" dua kali) — demonstrasi langsung, bukan cuma perintah.
2. **Koreksi cakupan saat implementasi:** aturan "batasi klausa bertumpuk" TIDAK
   ditaruh di dalam RUMUS KEMAMPUAN seperti rencana awal (yang menyiratkan ini
   khusus Pihak B) — dicek ulang temuan aslinya (naskah Bomi) dan kalimat
   bertumpuk-tanda-pisah itu justru dari field Pihak A ("Batas Yang Dijaga"), bukan
   dari kalimat RUMUS KEMAMPUAN. Ditulis sebagai seksi UNIVERSAL terpisah ("BATASI
   KLAUSA BERTUMPUK"), berlaku field apa pun milik Pihak A maupun B, ditaruh
   berdekatan dengan UJI PENGULANGAN (FASE 59) karena keduanya sama-sama
   pemeriksaan-sebelum-keluar.

Dua tes lama ikut diperbarui (bukan cuma ditambah tes baru) karena FASE 60 mengubah
teks yang sudah dikunci `Fase32RumusKemampuanTest.kt` (FASE 32): label "TERUTAMA
JIKA" → "KLAUSA KONDISI" di rumus & UJI LOLOSNYA — diperbaiki dengan catatan
supersede di doc comment kelasnya, pola yang sama seperti `Fase34UrutanSeksiTest.kt`
di FASE 58. Diverifikasi via `Fase60VariasiKalimatTest.kt` (7 tes baru) +
`Fase32RumusKemampuanTest.kt` yang diperbarui (masih 8 tes, semua lolos).

---

# TAHAP XIX — SELESAI SEPENUHNYA (FASE 52-60)

Seluruh 4 masalah mutu-baca (M1 alur, M2 pengulangan, M3 judul, M4 bahasa) yang
memicu tahap ini sudah ditangani: 7/7 host punya busur topik sendiri + judul
diperbaiki sesuai kebutuhan masing-masing (FASE 52-58), instruksi anti-pengulangan
lintas-bagian berlaku universal (FASE 59), variasi kalimat & konektor RUMUS
KEMAMPUAN + batasan klausa bertumpuk berlaku universal (FASE 60). Regresi penuh
terakhir: **359 tes, 45 kelas, 0 gagal**.

Yang TIDAK bisa diklaim selesai: KETAATAN AI terhadap instruksi FASE 59 & 60 (naskah
sungguhan benar-benar kurang mengulang / kalimatnya lebih bervariasi) -- itu baru
bisa diverifikasi dengan panggilan API sungguhan, yang sekarang SUDAH tersedia
(kunci diuji manual 2026-08-31, berhasil) tapi belum diaktifkan untuk audit
sistematis (keputusan pemilik, terkait masa berlaku kredit).
