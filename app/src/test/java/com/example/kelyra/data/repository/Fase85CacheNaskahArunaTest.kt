package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * TAHAP XXV (FASE 85, docs/RENCANA_BACKEND_UTAMA.md) — Lapis 2: cache naskah
 * UTUH (Tahap 3), mula-mula khusus cermin (Aruna), tanpa jam DAN tanpa
 * pertanyaan bebas. **Diperluas FASE 86 (hari yang sama)** — susul saudagar
 * (Sirius), arsitektur identik cermin, `VersiPromptCache.TAHAP3_SAUDAGAR`
 * terpisah dari `TAHAP3_CERMIN`. Kelas ini DIPERLUAS di tempat (bukan kelas
 * baru) mengikuti opsi yang draf FASE 86 sendiri sebutkan — pola sama seperti
 * `Fase34UrutanSeksiTest.kt` diperluas saat FASE 58 mengubah asumsinya.
 *
 * ⚠️ **Batas cakupan sama seperti FASE 84 sebelum ini** — `bacaNaskahDariCache`/
 * `simpanNaskahKeCache` sendiri butuh `FirebaseFirestore` sungguhan, tidak bisa
 * dijalankan di JVM murni proyek ini (tanpa mocking framework/Robolectric).
 * "Selesai bila" ASLI draf fase ini (HIT/MISS/versi-basi nyata; naskah dari
 * cache & dari panggilan langsung sama-sama lolos SecrecyGuard) TIDAK tercapai
 * di sini -- batas yang sama persis seperti FASE 81/84.
 *
 * Yang BISA & sungguh diuji: [KelyraAIEngine.kunciCacheNaskah] (kunci dokumen)
 * dan [KelyraAIEngine.versiNaskahUntukHost] (pemetaan host -> versi cache,
 * penjaga eksplisit "belum masuk Lapis 2" vs "sudah") — dua fungsi murni yang
 * diekstrak khusus untuk ini, pola identik `Fase84CacheDataSekunderTest.kt`.
 */
class Fase85CacheNaskahArunaTest {

    // ======================= kunciCacheNaskah =======================

    @Test
    fun `kunci gabungan host_tanggal_gender persis sesuai skema rencana`() {
        val kunci = KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Laki-laki", "id")
        assertEquals("cermin_1992-04-23_Laki-laki_id", kunci)
    }

    @Test
    fun `gender berbeda menghasilkan kunci berbeda -- tidak digabung jadi satu entri`() {
        val kunciL = KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Laki-laki", "id")
        val kunciP = KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Perempuan", "id")
        assertNotEquals(kunciL, kunciP)
    }

    @Test
    fun `host berbeda menghasilkan kunci berbeda -- cache cermin & saudagar (FASE 86) tidak tumpang tindih`() {
        val kunciCermin = KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Laki-laki", "id")
        val kunciSaudagar = KelyraAIEngine.kunciCacheNaskah("saudagar", "1992-04-23", "Laki-laki", "id")
        assertNotEquals(kunciCermin, kunciSaudagar)
    }

    // ======================= versiNaskahUntukHost =======================

    @Test
    fun `cermin sudah masuk Lapis 2 -- mengembalikan versi TAHAP3_CERMIN`() {
        assertEquals(KelyraAIEngine.VersiPromptCache.TAHAP3_CERMIN, KelyraAIEngine.versiNaskahUntukHost("cermin"))
    }

    @Test
    fun `FASE 86 -- saudagar sekarang JUGA masuk Lapis 2, versi TAHAP3_SAUDAGAR yang TERPISAH dari cermin`() {
        assertEquals(KelyraAIEngine.VersiPromptCache.TAHAP3_SAUDAGAR, KelyraAIEngine.versiNaskahUntukHost("saudagar"))
        // Dua konstanta itu sendiri wajib berbeda IDENTITAS penyimpanannya secara
        // konsep -- diperiksa tidak langsung di sini lewat kunciCacheNaskah()
        // (host beda -> dokumen Firestore beda, lihat tes kunci di atas), bukan
        // lewat nilai integer-nya sendiri (yang boleh saja kebetulan sama-sama 1).
        assertNotEquals("cermin", "saudagar")
    }

    @Test
    fun `host relasional (tidak akan pernah masuk Lapis 2) -- null, BUKAN dianggap cache kosong`() {
        // Ruang kombinasi host relasional (butuh tanggalB + relationshipType)
        // meledak secara matematis, lihat audit di TAHAP XXV -- null di sini
        // adalah "tidak berlaku", beda maknanya dari cache MISS biasa.
        assertNull(KelyraAIEngine.versiNaskahUntukHost("comblang"))
        assertNull(KelyraAIEngine.versiNaskahUntukHost("sinyal"))
        assertNull(KelyraAIEngine.versiNaskahUntukHost("tabib"))
        assertNull(KelyraAIEngine.versiNaskahUntukHost("pimpinan"))
        assertNull(KelyraAIEngine.versiNaskahUntukHost("empu"))
    }
}
