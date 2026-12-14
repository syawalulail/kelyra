package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TAHAP XXV (FASE 84, docs/RENCANA_BACKEND_UTAMA.md) — Lapis 1: cache Data
 * Sekunder (Tahap 2), lintas semua 7 host, kunci `(tanggalA, tanggalB?)`
 * tanpa jam.
 *
 * ⚠️ **Batas cakupan, sama jujurnya seperti FASE 81 (`Fase81TransaksiAtomikTest.kt`)
 * sebelum ini**: "Selesai bila" ASLI draf fase ini (cache MISS pada tanggal
 * baru lalu HIT pada tanggal sama; MISS lagi kalau `versiPrompt` dinaikkan;
 * dilewati total kalau `jamAda == true`; kegagalan Firestore disimulasikan
 * tidak pernah melempar exception) TIDAK BISA dijalankan nyata di sini —
 * `bacaDataSekunderDariCache`/`simpanDataSekunderKeCache`/`callTahap2Analysis`
 * sendiri butuh `FirebaseFirestore` sungguhan (kelas SDK Android), proyek ini
 * tanpa mocking framework/Robolectric — batas yang sama persis seperti
 * `debitSaldoAtomik` FASE 81 dan seluruh logika jaringan/uang lain
 * `KelyraRepository` sejak sebelum sesi ini.
 *
 * Yang BISA & sungguh diuji nyata: [KelyraAIEngine.kunciCacheDataSekunder]
 * dan [KelyraAIEngine.cacheDataSekunderMasihValid] — dua fungsi MURNI
 * (tanpa jaringan/DB) yang diekstrak KHUSUS supaya logika kunci cache & deteksi
 * cache-basi ini punya cakupan tes nyata, bukan cuma terkubur di dalam fungsi
 * yang tidak bisa dipanggil di JVM murni. Bug pancasuda musim lalu (indeks
 * perbandingan meleset satu, lolos bertahun-tahun) adalah alasan langsung
 * kenapa perbandingan versi ini diuji eksplisit, bukan dipercaya begitu saja.
 */
class Fase84CacheDataSekunderTest {

    // ======================= kunciCacheDataSekunder =======================

    @Test
    fun `satu tanggal saja -- kunci persis tanggalA, tanpa akhiran apa pun`() {
        val kunci = KelyraAIEngine.kunciCacheDataSekunder("1992-04-23", null)
        assertEquals("1992-04-23", kunci)
    }

    @Test
    fun `tanggalB null vs kosong -- keduanya diperlakukan sebagai satu-orang`() {
        assertEquals("1992-04-23", KelyraAIEngine.kunciCacheDataSekunder("1992-04-23", null))
        assertEquals("1992-04-23", KelyraAIEngine.kunciCacheDataSekunder("1992-04-23", ""))
    }

    @Test
    fun `dua tanggal -- kunci gabungan dengan pemisah ganda-garis-bawah`() {
        val kunci = KelyraAIEngine.kunciCacheDataSekunder("1992-04-23", "1995-08-17")
        assertEquals("1992-04-23__1995-08-17", kunci)
    }

    @Test
    fun `urutan A-B dipertahankan apa adanya, tidak dinormalisasi ulang`() {
        // (A, B) dan (B, A) SENGAJA menghasilkan kunci BERBEDA -- Data Sekunder
        // dua orang punya makna terarah (pihak_a vs pihak_b), bukan simetris.
        val kunciAB = KelyraAIEngine.kunciCacheDataSekunder("1992-04-23", "1995-08-17")
        val kunciBA = KelyraAIEngine.kunciCacheDataSekunder("1995-08-17", "1992-04-23")
        assertTrue(kunciAB != kunciBA)
    }

    // ======================= cacheDataSekunderMasihValid =======================

    @Test
    fun `versi persis sama dengan versi berjalan -- valid, HIT`() {
        assertTrue(KelyraAIEngine.cacheDataSekunderMasihValid(KelyraAIEngine.VersiPromptCache.TAHAP2))
    }

    @Test
    fun `versi lebih rendah (prompt lama) -- basi, diperlakukan sebagai MISS`() {
        assertFalse(KelyraAIEngine.cacheDataSekunderMasihValid(KelyraAIEngine.VersiPromptCache.TAHAP2 - 1))
    }

    @Test
    fun `versi lebih tinggi (seharusnya tidak pernah terjadi, tapi tidak boleh salah dianggap valid)`() {
        assertFalse(KelyraAIEngine.cacheDataSekunderMasihValid(KelyraAIEngine.VersiPromptCache.TAHAP2 + 1))
    }

    @Test
    fun `dokumen tanpa versiPrompt (default -1 di bacaDataSekunderDariCache) -- basi`() {
        assertFalse(KelyraAIEngine.cacheDataSekunderMasihValid(-1))
    }
}
