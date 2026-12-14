package com.example.kelyra.data.repository

/**
 * FASE 41 (TAHAP XVI) — kerangka kosong Lapis 1/2 cache hasil jadi. Lihat
 * `docs/RENCANA_TAHAP_XV_XVIII.md` untuk rancangan lengkap.
 *
 * SENGAJA BELUM memakai Firestore SDK sama sekali. Menambah dependensi
 * `firebase-firestore-ktx` DAN menerapkan plugin `com.google.gms.google-services` di
 * `app/build.gradle.kts` TANPA `google-services.json` yang valid akan:
 *  1. Menggagalkan build sepenuhnya (plugin google-services berhenti saat konfigurasi
 *     kalau berkas itu tidak ada) -- ini pasti terjadi dan gampang dilihat.
 *  2. Berisiko crash saat start aplikasi (FirebaseInitProvider auto-init tanpa
 *     konfigurasi valid) -- perilaku ini bergantung versi SDK, tidak bisa dipastikan
 *     aman tanpa diuji langsung terhadap proyek Firebase nyata.
 * Risiko #1 pasti, risiko #2 tidak bisa diverifikasi tanpa `google-services.json`
 * asli. Karena itu berkas ini HANYA kerangka nama fungsi + kontrak, disambungkan ke
 * Firestore sungguhan di FASE 42 setelah `google-services.json` tersedia dan diverifikasi.
 *
 * Kontrak yang akan diisi:
 *  - bacaDataSekunder(tanggalA, jamAda, tanggalB?): String? -- null = MISS, panggil
 *    Tahap 2 seperti biasa (FASE 42).
 *  - simpanDataSekunder(tanggalA, jamAda, tanggalB?, json) -- fire-and-forget, gagal
 *    diam-diam (FASE 42).
 *  - bacaNaskah(hostId, tanggal, gender): String? -- null = MISS, proses penuh seperti
 *    biasa (FASE 43, cermin; FASE 44, +saudagar).
 *  - simpanNaskah(hostId, tanggal, gender, json) -- fire-and-forget, gagal diam-diam,
 *    HANYA dipanggil untuk hasil yang sudah lolos SecrecyGuard.scan() (FASE 43/44).
 */
internal object CacheHasilJadiRepository {

    // TODO(FASE 42): instance FirebaseFirestore, setelah dependensi dipasang.
    // TODO(FASE 42): bacaDataSekunder/simpanDataSekunder.
    // TODO(FASE 43): bacaNaskah/simpanNaskah (cermin).
    // TODO(FASE 44): perluas bacaNaskah/simpanNaskah untuk saudagar.
}
