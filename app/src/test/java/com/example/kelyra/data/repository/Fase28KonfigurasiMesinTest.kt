package com.example.kelyra.data.repository

import com.example.kelyra.data.model.PaymentGatewaySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 28 (TAHAP XI) — mengunci jembatan setelan Admin ke mesin AI.
 *
 * Sebelum fase ini, SELURUH tujuh setelan Gemini di layar Admin tidak pernah terbaca mesin:
 * `generationConfig` yang dikirim ke API hanya berisi temperature (dipatok 0.75), topP, dan
 * responseMimeType. Pemilik bisa mengubah setelan, nilainya tersimpan, lalu tidak terjadi
 * apa-apa.
 *
 * Yang paling mudah terlewat dan paling berbahaya adalah pagar warisan: begitu
 * `maxOutputTokens` MULAI benar-benar dikirim, nilai bawaan lama 2048 justru akan MEMOTONG
 * naskah 16-18 seksi yang selama ini keluar utuh. Memperbaiki tombol mati malah merusak
 * keluaran. Tes di bawah menjaga supaya itu tidak pernah terjadi.
 */
class Fase28KonfigurasiMesinTest {

    private val konfigurasi = KelyraAIEngine.KonfigurasiMesin

    @Test
    fun `nilai bawaan lapang, bukan warisan 2048`() {
        // Tanpa siapa pun memanggil terapkan(), mesin harus tetap punya batas yang lapang.
        // Bacaan luring dan bacaan pertama sebelum setelan sempat dimuat lewat jalur ini.
        assertTrue(
            "Batas keluaran bawaan terlalu sempit untuk naskah 16-18 seksi: " +
                konfigurasi.maxOutputTokens(),
            konfigurasi.maxOutputTokens() >= 8192
        )
        assertEquals(0.75, konfigurasi.temperature(), 0.0001)
    }

    @Test
    fun `nilai warisan 2048 DITOLAK, bukan dihormati`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 2048, suhuTersimpan = 0.75)
        assertTrue(
            "2048 tidak pernah berlaku sebelum FASE 28, jadi tidak boleh tiba-tiba " +
                "diberlakukan sekarang -- itu akan memotong naskah yang selama ini utuh",
            konfigurasi.maxOutputTokens() >= 8192
        )
    }

    @Test
    fun `nilai di bawah warisan juga ditolak`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 512, suhuTersimpan = 0.75)
        assertTrue(konfigurasi.maxOutputTokens() >= 8192)
    }

    @Test
    fun `nilai yang dipilih pemilik secara sadar DIHORMATI`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 16384, suhuTersimpan = 0.75)
        assertEquals(
            "Nilai di atas ambang warisan berarti pemilik memang sengaja memilihnya",
            16384, konfigurasi.maxOutputTokens()
        )
        // dikembalikan supaya tidak mengotori tes lain (object bersifat global)
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75)
    }

    @Test
    fun `suhu masuk akal diterima, suhu di luar jangkauan diabaikan`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.9)
        assertEquals(0.9, konfigurasi.temperature(), 0.0001)

        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 99.0)
        assertEquals(
            "Suhu di luar jangkauan wajar harus diabaikan, bukan diteruskan ke API",
            0.9, konfigurasi.temperature(), 0.0001
        )

        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = -1.0)
        assertEquals(0.9, konfigurasi.temperature(), 0.0001)

        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75)
    }

    @Test
    fun `nilai bawaan PaymentGatewaySettings tidak lagi memakai 2048`() {
        // Kalau bawaannya kembali ke 2048, pengguna baru akan menyimpan nilai warisan itu ke
        // basis data dan panel Admin menampilkan angka yang menyesatkan.
        //
        // Susulan 2026-09-03 -- dinaikkan lagi dari 8192 ke 65536 (lihat doc comment
        // KonfigurasiMesin.BATAS_AMAN) supaya naskah JSON 17-21 bagian per host tidak
        // berisiko terpotong di tengah lalu diam-diam jatuh ke fallback statis.
        assertEquals(65536, PaymentGatewaySettings().geminiMaxOutputTokens)
    }
}
