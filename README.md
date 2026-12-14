# Kelyra — Platform Konsultasi & Weton Berbasis AI

**Kelyra** adalah ekosistem aplikasi konsultasi mistis/weton dan refleksi diri yang terdiri dari aplikasi **Android (Kotlin + Jetpack Compose)**, **Web Admin Dashboard (Vite + TypeScript)**, serta **Cloud Firestore Security Rules** dan pengujian emulatornya.

Dokumentasi ini dirancang agar **pengguna/developer** maupun **AI assistant** dapat memahami struktur, alur sistem, cara menjalankan, serta batasan keamanan proyek dengan cepat dan akurat.

---

## 1. Fitur Utama

- **Aplikasi Android (`app/`)**:
  - Konsultasi dengan berbagai karakter/host spesialis (a.l. *Cermin/Aruna*, *Comblang*, *Saudagar*, *Sinyal*, *Tabib*, *Pimpinan*, *Empu*) beserta arsip hasil bacaan.
  - **Kalkulator Weton & Astrologi Deterministik**: Perhitungan Dino, Pasaran, Neptu, serta mesin pengetahuan berbasis aturan lokal.
  - **Mesin AI Hibrida**: Mendukung **Gemini** dan **DeepSeek** dengan fallback deterministik lokal serta cache hasil 2 lapis di Firestore (`data_sekunder_cache` & `naskah_cache`).
  - **Ekonomi Tiket & Kristal**: Misi harian, reward, kode promo, riwayat dompet, serta pembayaran via **Google Play Billing** dan **Midtrans**.
  - **Autentikasi & Keamanan**: Firebase Auth (email/password + Google Sign-In via Credential Manager), Room DB terhubung dengan Firestore, dan `SecrecyGuard` untuk menjaga persona/konsistensi respons.
  - **Multi-bahasa (4 Bahasa)**: Bahasa Indonesia (`id`), English (`en`), 中文简体 (`zh`), dan हिन्दी (`hi`).
- **Web Admin Dashboard (`admin-dashboard/`)**:
  - Konsol web terpisah yang terhubung langsung ke proyek Firebase yang sama (`kelyra-6b434`).
  - Mengelola katalog dukun/host, basis pengetahuan, misi, paket top-up, kode promo, pengguna, statistik pendapatan (`collectionGroup('paymentOrders')`), broadcast, mode maintenance/update aplikasi, serta pengaturan provider AI & Midtrans.

---

## 2. Peta Struktur Repository

| Path | Peran | Penjelasan Singkat |
| --- | --- | --- |
| `app/` | Aplikasi Android | Kode Kotlin/Compose (`com.example.kelyra`, `applicationId: com.aistudio.kelyra.mryqza`). |
| `app/src/main/java/com/example/kelyra/data/` | Layer Data & Mesin | `astrology/`, `db/` (Room), `i18n/`, `knowledge/`, `model/`, `payment/`, `repository/` (`KelyraRepository`, `KelyraAIEngine`, `AuthRepository`), `safety/`, `security/`. |
| `app/src/main/java/com/example/kelyra/ui/` | Layer UI Compose | `screens/`, `screens/admin/`, `components/`, `reveal/`, `theme/`, `viewmodel/`. |
| `app/src/test/` | Unit Test Android | Pengujian JUnit untuk mesin AI, kalkulasi, keamanan, dan komponen UI. |
| `admin-dashboard/` | Web Admin Console | SPA Vite + TypeScript + Firebase Web SDK (`src/views/`, `src/secrets.ts`, `src/firebase-config.ts`). |
| `docs/firestore.rules` | **Single Source of Truth** Rules | Aturan keamanan Cloud Firestore lengkap untuk Android & Admin Dashboard. |
| `docs/` | Rencana & Dokumentasi Teknis | `RENCANA_BACKEND_UTAMA.md`, `RENCANA_TAHAP_XI_XIV.md`, `RENCANA_TAHAP_XV_XVIII.md`, `web/account-deletion.html`. |
| `firebase-tests/` | Pengujian Rules Firestore | Suite uji Node.js (`rules.test.mjs`) menggunakan Firebase Emulator Suite. |
| `memory/PRD.md` | Catatan PRD Lama | Riwayat spesifikasi desain awal (catatan historis prototipe). |
| `AGENTS.md` & `GEMINI.md` | Referensi Aset & Aturan AI | Tautan permanen aset brand resmi Kelyra di Google Drive. |
| `design_guidelines.json` | Panduan Desain | Token/pedoman visual antarmuka Kelyra. |

---

## 3. Arsitektur Singkat

```text
+-----------------------+          +---------------------------+
|   Android App (app/)  |          | Admin Dashboard (Web SPA) |
| Kotlin + Compose +    |          | Vite + TypeScript +       |
| Room DB + Play/Midtrans          | Firebase Web SDK          |
+-----------+-----------+          +-------------+-------------+
            |                                    |
            +-----------------+------------------+
                              |
                              v
             +------------------------------------+
             |   Firebase Project: kelyra-6b434   |
             |  - Firebase Auth                   |
             |  - Cloud Firestore                 |
             |  - Rules: docs/firestore.rules     |
             +------------------------------------+
```

- Kedua klien (**Android** dan **Admin Dashboard**) berbicara ke proyek Firebase yang **sama** dan dijaga oleh `docs/firestore.rules`.
- Kunci API AI (`GEMINI_API_KEY`, `DEEPSEEK_API_KEY`) dapat disuplai lewat **environment variable** saat build APK (`app/build.gradle.kts`) atau diatur admin melalui koleksi Firestore `secrets/*` sehingga menimpa nilai `BuildConfig` tanpa perlu build ulang APK.

---

## 4. Cara Menjalankan & Build

### A. Aplikasi Android (`app/`)
**Prasyarat**: JDK 21 (`gradle.properties`), Android SDK (compileSdk 35, minSdk 26, targetSdk 35).

Opsional — atur API key AI sebelum build agar tertanam di `BuildConfig`:
```powershell
# PowerShell (Windows)
$env:GEMINI_API_KEY="isi_api_key_gemini_anda"
$env:DEEPSEEK_API_KEY="isi_api_key_deepseek_anda"
```

Jalankan build & unit test:
```bash
./gradlew assembleDebug
./gradlew test
```
*(Di Windows gunakan `.\gradlew.bat assembleDebug` dan `.\gradlew.bat test`.)*

### B. Web Admin Dashboard (`admin-dashboard/`)
**Prasyarat**: Node.js + npm.

```bash
cd admin-dashboard
npm install
npm run dev      # Menjalankan dev server lokal (Vite)
npm run build    # Type-check TypeScript + build produksi ke dist/
```

Deploy ke Firebase Hosting (membutuhkan login pemilik proyek Firebase):
```bash
npx firebase-tools login
npx firebase-tools deploy --only hosting
```

> **Catatan Admin Pertama**: Akun demo lokal Room (`admin` / `adminadmin`) **tidak** berlaku di Firebase Auth produksi. Daftar akun lewat app Android/dashboard, lalu ubah field `role` menjadi `"admin"` secara manual pada dokumen `users/{uid}` di Firebase Console.

### C. Pengujian Firestore Security Rules (`firebase-tests/`)
Menyalin otomatis `docs/firestore.rules` ke `firestore.rules.local` dan menjalankannya di Firebase Emulator:
```bash
cd firebase-tests
npm install
npm test
```

---

## 5. Keamanan & Kredensial (Wajib Dibaca)

1. **Tidak ada kunci API AI / keystore produksi di Git**:
   - `GEMINI_API_KEY` dan `DEEPSEEK_API_KEY` dibaca dari environment variable saat build; field default di `Models.kt` bernilai `""`.
   - File `.env`, `local.properties`, `*.jks`, `*.keystore`, `serviceAccount*.json`, dan `memory/test_credentials.md` dikecualikan oleh `.gitignore`.
   - String seperti `SB-Mid-server-kelyra_test_key_9981`, `re_KelyraSpiritual_ResendKey_9981`, `AAAA9_Kelyra_FCM_Server_Key_7718`, dan `kelyra_secret_upload_key` adalah **placeholder simulasi**, bukan kredensial aktif.
2. **File konfigurasi Firebase yang memang ada di repo**:
   - `app/google-services.json`, `admin-dashboard/src/firebase-config.ts`, dan `admin-dashboard/.firebaserc` ikut dilacak agar proyek bisa langsung di-build. API key klien Firebase bersifat publik secara rancangan; keamanannya ditegakkan melalui **Firestore Security Rules** dan pembatasan API key di Google Cloud Console.
3. **Batasan keamanan koleksi `secrets/*`**:
   - Di `docs/firestore.rules`, `match /secrets/{doc}` mengizinkan `allow read: if request.auth != null;` agar aplikasi Android klien dapat membaca konfigurasi key Midtrans/AI saat runtime. Secara arsitektur, pengguna yang login dapat membaca dokumen tersebut melalui SDK. Untuk pengerasan produksi tingkat lanjut, pemanggilan API Midtrans/AI perlu dipindahkan ke backend/Cloud Functions.
4. **Pastikan rules terbaru di-publish**:
   - Setiap perubahan di `docs/firestore.rules` harus diuji dengan `firebase-tests` lalu di-publish manual ke Firebase Console (`Firestore Database -> Rules -> Publish`).

---

## 6. Panduan Konteks untuk AI Assistant

Jika Anda adalah AI coding assistant yang melanjutkan pengembangan repo ini:
1. **Baca dulu aturan & aset permanen**: Periksa `AGENTS.md` dan `GEMINI.md` sebelum mengubah branding/aset visual.
2. **Jaga sinkronisasi lintas klien**: Perubahan struktur dokumen Firestore atau field `PaymentGatewaySettings` harus konsisten antara:
   - `app/src/main/java/com/example/kelyra/data/model/Models.kt`
   - `app/src/main/java/com/example/kelyra/data/repository/KelyraRepository.kt`
   - `admin-dashboard/src/types.ts` (termasuk daftar redaksi field sensitif)
   - `docs/firestore.rules`
3. **Validasi aturan keamanan**: Jangan mengubah `docs/firestore.rules` tanpa menjalankan `npm test` di `firebase-tests/`.
4. **Jangan pernah menuliskan secret nyata**: Gunakan environment variable atau mekanisme `secrets/*`, dan jangan menaruh string berpola kunci asli (`AIza...`, `GOCSPX-...`, `sk-...`, `Mid-server-...`) di dalam kode sumber agar tidak memicu *GitHub Push Protection*.
5. **Konteks rencana backend**: Lihat `docs/RENCANA_BACKEND_UTAMA.md` untuk memahami keputusan arsitektur, histori fase, dan fitur yang masih bersifat placeholder vs produksi.
