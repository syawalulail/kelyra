package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 39 (TAHAP XIV) — pintu palsu "Bedah Dia" (uji kesediaan bayar, bukan fitur
 * nyata). Satu-satunya bagian yang bisa diuji unit adalah [variantBedahDia] -- fungsi
 * murni yang menentukan varian harga. `BedahDiaPintuPalsuCard` sendiri (Compose UI,
 * memanggil Toast) di luar cakupan test unit proyek ini, konsisten dengan seluruh
 * berkas `ui/components` yang memang tidak pernah diuji unit langsung.
 */
class Fase39BedahDiaTest {

    private val duaVarian = setOf(16_500, 26_400)

    @Test
    fun `hasil selalu salah satu dari dua varian yang ditentukan`() {
        for (i in 0 until 50) {
            val harga = variantBedahDia("user_$i")
            assertTrue("Harga $harga bukan salah satu dari $duaVarian", harga in duaVarian)
        }
    }

    @Test
    fun `stabil -- id pengguna yang sama selalu menghasilkan harga yang sama`() {
        val id = "u_abcdef123"
        val hasil = (1..5).map { variantBedahDia(id) }
        assertTrue("Harga berubah-ubah untuk id yang sama: $hasil", hasil.distinct().size == 1)
    }

    @Test
    fun `kedua varian sungguh tercapai, bukan selalu jatuh ke satu cabang`() {
        val hasilnya = (0 until 100).map { variantBedahDia("pengguna_$it") }.toSet()
        assertEquals(duaVarian, hasilnya)
    }

    @Test
    fun `id dengan hashCode negatif tidak menghasilkan pengecualian atau nilai di luar varian`() {
        // Cari string yang hashCode()-nya negatif secara langsung -- lebih jujur ketimbang
        // mengandalkan satu string tertentu yang kebetulan negatif hari ini.
        var idBerhashNegatif: String? = null
        var n = 0
        while (idBerhashNegatif == null && n < 10_000) {
            val kandidat = "id_$n"
            if (kandidat.hashCode() < 0) idBerhashNegatif = kandidat
            n++
        }
        assertTrue("Tidak ketemu id ber-hashCode negatif dalam 10.000 percobaan -- tes tidak menguji apa pun", idBerhashNegatif != null)
        val harga = variantBedahDia(idBerhashNegatif!!)
        assertTrue(harga in duaVarian)
    }

    @Test
    fun `id kosong tidak menyebabkan pengecualian`() {
        val harga = variantBedahDia("")
        assertTrue(harga in duaVarian)
    }
}
