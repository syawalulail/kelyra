package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bukan fase bernomor -- perbaikan darurat di luar rencana, diminta pengguna sendiri setelah
 * temuan sampingan FASE 36: model yang dipakai aplikasi ("gemini-2.5-flash", dengan cadangan
 * "gemini-1.5-flash"/"gemini-2.0-flash") berisiko atau sudah pensiun. "gemini-2.0-flash"
 * dikonfirmasi berhenti 1 Juni 2026 lewat halaman resmi ai.google.dev/gemini-api/docs/
 * deprecations; "gemini-1.5-flash" sudah tidak tercantum sama sekali di halaman model resmi.
 *
 * PERINGATAN: perubahan model ini TIDAK PERNAH diuji lewat panggilan API sungguhan -- tidak
 * ada kunci API di repo ini. Tes ini hanya menjaga KONSTANTANYA (tidak ada model mati yang
 * kembali, tidak ada duplikat, urutan cadangan wajar) -- bukan bukti bahwa modelnya benar-benar
 * bisa dipanggil atau kompatibel dengan mode JSON aplikasi ini.
 */
class ModelGeminiMigrasiTest {

    @Test
    fun `model utama bukan lagi salah satu yang sudah pensiun`() {
        val modelMati = setOf("gemini-1.5-flash", "gemini-2.0-flash", "gemini-2.0-flash-lite")
        assertFalse(
            "Model utama masih memakai model yang sudah dikonfirmasi pensiun: ${KelyraAIEngine.ModelGemini.UTAMA}",
            KelyraAIEngine.ModelGemini.UTAMA in modelMati
        )
        for (cadangan in KelyraAIEngine.ModelGemini.CADANGAN) {
            assertFalse(
                "Cadangan masih memakai model yang sudah dikonfirmasi pensiun: $cadangan",
                cadangan in modelMati
            )
        }
    }

    @Test
    fun `model utama berlabel Stable, bukan model 'New Stable' paling baru`() {
        // Permintaan eksplisit pemilik: "ganti pake model aman dan stabil" -- prioritas
        // teruji di lapangan, bukan paling mutakhir. "gemini-3.7-flash" (label resmi
        // "New Stable") sengaja TIDAK dipakai di sini walau lebih baru.
        assertEquals("gemini-3.6-flash", KelyraAIEngine.ModelGemini.UTAMA)
    }

    @Test
    fun `cadangan tidak kosong dan tidak duplikat dengan utama`() {
        assertTrue("Cadangan tidak boleh kosong -- utama butuh jalan mundur", KelyraAIEngine.ModelGemini.CADANGAN.isNotEmpty())
        assertFalse(
            "Cadangan tidak boleh mengandung model utama sendiri (percuma dicoba dua kali)",
            KelyraAIEngine.ModelGemini.UTAMA in KelyraAIEngine.ModelGemini.CADANGAN
        )
        assertEquals(
            "Cadangan mengandung duplikat",
            KelyraAIEngine.ModelGemini.CADANGAN.size, KelyraAIEngine.ModelGemini.CADANGAN.distinct().size
        )
    }

    @Test
    fun `seluruh nama model berformat wajar (tidak kosong, prefiks gemini-)`() {
        for (nama in listOf(KelyraAIEngine.ModelGemini.UTAMA) + KelyraAIEngine.ModelGemini.CADANGAN) {
            assertTrue("Nama model '$nama' tidak berprefiks 'gemini-'", nama.startsWith("gemini-"))
            assertTrue("Nama model '$nama' kosong/blank", nama.isNotBlank())
        }
    }
}
