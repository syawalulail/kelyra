package com.example.kelyra.ui.reveal

import com.example.kelyra.data.model.KelyraEnvelope
import com.example.kelyra.data.model.ReadingResult
import com.example.kelyra.data.model.SorotanKartu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-06 — mengunci kesembilan aturan gerbang Babak Pengakuan.
 * Delapan dari tinjauan design/aksesibilitas, satu (penjagaan sukma) temuan
 * keselamatan yang muncul saat memeriksa daftar nilai `sumberNaskah` sungguhan.
 */
class RencanaPengakuanTest {

    private fun hasil(
        sorotan: SorotanKartu? = SorotanKartu(
            kalimatUtama = "Kau menahan diri dari menuntut, padahal hasilmu sudah lama pantas diakui.",
            serpih = listOf("Serpih satu", "Serpih dua", "Serpih tiga"),
            nada = "tegas",
            layakDibagikan = true
        ),
        wangsit: String = "Jangan gengsi mengaku lelah.",
        adaEnvelope: Boolean = true,
        sumberNaskah: String = "ai"
    ) = ReadingResult(
        title = "Uji",
        summary = "Uji",
        envelope = if (adaEnvelope) KelyraEnvelope(wangsit = wangsit, sorotan = sorotan) else null,
        sumberNaskah = sumberNaskah
    )

    // ---------- (7) riwayat ----------

    @Test
    fun `bacaan dari riwayat tidak pernah memutar ulang reveal`() {
        val r = RencanaPengakuan.dari(hasil(), bacaanBaru = false)
        assertTrue(r.langsungKeNaskah)
        assertFalse(r.tampilkanAdegan1)
    }

    @Test
    fun `bacaan baru yang sehat menampilkan kedua adegan`() {
        val r = RencanaPengakuan.dari(hasil(), bacaanBaru = true)
        assertTrue(r.tampilkanAdegan1)
        assertTrue(r.tampilkanAdegan2)
        assertEquals(3, r.serpihAdegan2.size)
        assertFalse(r.langsungKeNaskah)
    }

    // ---------- (9) keselamatan ----------

    @Test
    fun `penjagaan sukma TIDAK PERNAH dibungkus reveal -- meski sorotan lengkap`() {
        val r = RencanaPengakuan.dari(hasil(sumberNaskah = "penjagaan_sukma"), bacaanBaru = true)
        assertTrue(r.langsungKeNaskah)
        assertEquals("penjagaan sukma", r.alasan)
    }

    @Test
    fun `hasil tanpa envelope sama sekali tidak menampilkan reveal`() {
        val r = RencanaPengakuan.dari(hasil(adaEnvelope = false), bacaanBaru = true)
        assertTrue(r.langsungKeNaskah)
    }

    // ---------- (3) layak dibagikan ----------

    @Test
    fun `sorotan tidak layak dibagikan melewati seluruh reveal`() {
        val sensitif = SorotanKartu(
            kalimatUtama = "Kalimat perkara sensitif.",
            serpih = listOf("a", "b", "c"),
            layakDibagikan = false
        )
        val r = RencanaPengakuan.dari(hasil(sorotan = sensitif), bacaanBaru = true)
        assertTrue(r.langsungKeNaskah)
        assertEquals("tidak layak dibagikan", r.alasan)
    }

    // ---------- (1) sorotan null / bacaan lama ----------

    @Test
    fun `bacaan lama tanpa sorotan jatuh balik ke wangsit, dan adegan 2 dilewati`() {
        val r = RencanaPengakuan.dari(hasil(sorotan = null), bacaanBaru = true)
        assertTrue(r.tampilkanAdegan1)
        assertEquals("Jangan gengsi mengaku lelah.", r.kalimatAdegan1)
        assertFalse("serpih tidak boleh dikarang saat sorotan tidak ada", r.tampilkanAdegan2)
    }

    @Test
    fun `sorotan ada tapi kalimat utamanya kosong juga jatuh balik ke wangsit`() {
        val kosong = SorotanKartu(kalimatUtama = "   ", serpih = listOf("a", "b"), layakDibagikan = true)
        val r = RencanaPengakuan.dari(hasil(sorotan = kosong), bacaanBaru = true)
        assertTrue(r.tampilkanAdegan1)
        assertEquals("Jangan gengsi mengaku lelah.", r.kalimatAdegan1)
        assertFalse(r.tampilkanAdegan2)
    }

    @Test
    fun `tanpa sorotan DAN tanpa wangsit -- tidak ada yang bisa ditampilkan`() {
        val r = RencanaPengakuan.dari(hasil(sorotan = null, wangsit = ""), bacaanBaru = true)
        assertTrue(r.langsungKeNaskah)
        assertEquals("tidak ada kalimat yang layak", r.alasan)
    }

    // ---------- (2) naskah cadangan ----------

    @Test
    fun `naskah cadangan tetap tampilkan adegan 1 tapi LEWATI adegan 2`() {
        val r = RencanaPengakuan.dari(hasil(sumberNaskah = "fallback_panggilan_gagal"), bacaanBaru = true)
        assertTrue("pengguna tetap membayar -- adegan 1 masih layak", r.tampilkanAdegan1)
        assertFalse("serpih cadangan cuma label pujian, bukan pengakuan", r.tampilkanAdegan2)
    }

    @Test
    fun `SEMUA varian sumberNaskah cadangan tertangkap prefiksnya`() {
        listOf(
            "fallback_panggilan_gagal", "fallback_parse_gagal",
            "fallback_exception", "fallback_belum_dicoba", "fallback_bocor_2x"
        ).forEach { sumber ->
            val r = RencanaPengakuan.dari(hasil(sumberNaskah = sumber), bacaanBaru = true)
            assertTrue("$sumber harus tetap punya adegan 1", r.tampilkanAdegan1)
            assertFalse("$sumber harus melewati adegan 2", r.tampilkanAdegan2)
        }
    }

    @Test
    fun `naskah dari cache tetap dianggap AI sungguhan -- kedua adegan tampil`() {
        val r = RencanaPengakuan.dari(hasil(sumberNaskah = "ai_cache"), bacaanBaru = true)
        assertTrue(r.tampilkanAdegan1)
        assertTrue(r.tampilkanAdegan2)
    }

    // ---------- kebersihan data ----------

    @Test
    fun `serpih kosong atau berisi spasi saja tidak menghasilkan adegan 2 kosong`() {
        val sorotan = SorotanKartu(
            kalimatUtama = "Kalimat utama ada.",
            serpih = listOf("  ", "", "   "),
            layakDibagikan = true
        )
        val r = RencanaPengakuan.dari(hasil(sorotan = sorotan), bacaanBaru = true)
        assertTrue(r.tampilkanAdegan1)
        assertFalse(r.tampilkanAdegan2)
    }

    @Test
    fun `serpih sebagian kosong hanya menyisakan yang berisi`() {
        val sorotan = SorotanKartu(
            kalimatUtama = "Kalimat utama ada.",
            serpih = listOf("Serpih nyata", "  ", "Serpih lain"),
            layakDibagikan = true
        )
        val r = RencanaPengakuan.dari(hasil(sorotan = sorotan), bacaanBaru = true)
        assertEquals(listOf("Serpih nyata", "Serpih lain"), r.serpihAdegan2)
    }
}
