# Kelyra Admin Dashboard

TAHAP XXVIII (`docs/RENCANA_BACKEND_UTAMA.md`) — konsol admin terpisah dari
APK konsumen Android, bicara langsung ke proyek Firebase yang SAMA
(`kelyra-6b434`) lewat Firebase Web SDK. Bukan sistem kedua yang terpisah —
aturan keamanan (`docs/firestore.rules`) yang SAMA menjaga baik app Android
maupun dashboard ini.

## Prasyarat sebelum dashboard ini bisa dipakai (langkah Anda, bukan kode)

1. **Daftarkan app Web baru** di Firebase Console → `kelyra-6b434` → Project
   settings → Your apps → klik `</>` (Add app → Web). Beri nama "Kelyra Admin
   Dashboard". Salin nilai `appId` dari `firebaseConfig` yang ditampilkan ke
   `src/firebase-config.ts` (field lain di sana sudah benar, disalin dari
   `google-services.json`).
2. **Punya akun admin.** Akun demo Room lama (`admin`/`adminadmin`) TIDAK
   bisa dipakai — daftar akun baru lewat app Android, lalu di Firebase
   Console → Firestore → koleksi `users` → cari UID akun itu → ubah field
   `role` jadi `"admin"` manual (bootstrap admin pertama, sama seperti FASE
   72 Jebakan #3 di plan doc).
3. **Login CLI** (sekali saja per mesin): `npx firebase-tools login` — buka
   browser, masuk dengan akun Google pemilik proyek.

## Menjalankan lokal

```bash
npm install
npm run dev
```

## Build & deploy

```bash
npm run build
npx firebase-tools deploy --only hosting
```

`npm run build` menghasilkan `dist/` — bisa diperiksa dulu (`npm run
preview`) sebelum benar-benar deploy. Deploy mempublikasikan halaman ke URL
publik `kelyra-6b434.web.app` — **langkah ini sengaja tidak dijalankan
otomatis**, itu tindakan mempublikasikan konten publik.

## Status

**FASE 94 (kerangka) selesai.** Halaman saat ini murni verifikasi teknis
(Firebase App + Firestore terhubung) — belum ada login maupun fitur admin
apa pun. Lihat `docs/RENCANA_BACKEND_UTAMA.md` TAHAP XXVIII untuk urutan
fase selanjutnya (95: gerbang login, 96+: fitur admin satu per satu).
