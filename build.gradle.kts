plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    // TAHAP XXI (FASE 69, docs/RENCANA_BACKEND_UTAMA.md) — dideklarasikan di sini
    // ("apply false" = TIDAK dijalankan sekarang, cuma didaftarkan versinya)
    // supaya aman ditambahkan sebelum google-services.json ada. JANGAN diterapkan
    // (id(...) tanpa "apply false") di app/build.gradle.kts sampai file itu
    // sungguhan ada -- plugin ini GAGAL BUILD kalau filenya tidak ditemukan.
    alias(libs.plugins.google.services) apply false
}
