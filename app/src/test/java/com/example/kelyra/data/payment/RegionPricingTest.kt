package com.example.kelyra.data.payment

import com.example.kelyra.data.model.PackageDef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-04 — "bisakah harga tiket diatur per regional? indonesia dan non
 * indonesia" (permintaan pemilik). Cakupan tes: murni logika [RegionPricing] — TIDAK
 * menyentuh `Locale`/Android sama sekali (kecuali [RegionPricing.regionSaatIni] yang
 * sengaja tidak diuji di sini, cukup [RegionPricing.apakahIndonesia] yang jadi inti
 * logikanya), konsisten dengan disiplin proyek ini.
 */
class RegionPricingTest {

    private fun paketContoh(
        priceIntl: Double = 0.0,
        priceLabelIntl: String = ""
    ) = PackageDef(
        packageId = "starter5",
        crystals = 5,
        price = 14900.0,
        priceLabel = "Rp14.900",
        note = "Starter pack",
        currency = "IDR",
        priceIntl = priceIntl,
        priceLabelIntl = priceLabelIntl,
        currencyIntl = "USD"
    )

    @Test
    fun `apakahIndonesia -- kode ID (huruf besar maupun kecil) dianggap Indonesia`() {
        assertTrue(RegionPricing.apakahIndonesia("ID"))
        assertTrue(RegionPricing.apakahIndonesia("id"))
        assertTrue(RegionPricing.apakahIndonesia(" Id "))
    }

    @Test
    fun `apakahIndonesia -- kode negara lain atau kosong dianggap BUKAN Indonesia`() {
        assertFalse(RegionPricing.apakahIndonesia("US"))
        assertFalse(RegionPricing.apakahIndonesia("SG"))
        assertFalse(RegionPricing.apakahIndonesia(""))
    }

    @Test
    fun `hargaRegional -- Indonesia selalu dapat harga domestik walau priceIntl terisi`() {
        val pkg = paketContoh(priceIntl = 1.0, priceLabelIntl = "\$1")
        val (harga, label, mataUang) = RegionPricing.hargaRegional(pkg, indonesia = true)
        assertEquals(14900.0, harga, 0.0)
        assertEquals("Rp14.900", label)
        assertEquals("IDR", mataUang)
    }

    @Test
    fun `hargaRegional -- non-Indonesia dapat harga intl kalau sudah diisi admin`() {
        val pkg = paketContoh(priceIntl = 1.0, priceLabelIntl = "\$1")
        val (harga, label, mataUang) = RegionPricing.hargaRegional(pkg, indonesia = false)
        assertEquals(1.0, harga, 0.0)
        assertEquals("\$1", label)
        assertEquals("USD", mataUang)
    }

    @Test
    fun `hargaRegional -- non-Indonesia TAPI priceIntl belum diisi admin -- jatuh balik ke domestik, tidak pernah tampil dollar nol`() {
        val pkgBelumDiisi = paketContoh() // priceIntl=0.0, priceLabelIntl="" (bawaan)
        val (harga, label, mataUang) = RegionPricing.hargaRegional(pkgBelumDiisi, indonesia = false)
        assertEquals(14900.0, harga, 0.0)
        assertEquals("Rp14.900", label)
        assertEquals("IDR", mataUang)
    }

    @Test
    fun `hargaRegional -- priceIntl terisi tapi priceLabelIntl kosong -- tetap jatuh balik (label kosong tidak layak tampil)`() {
        val pkg = paketContoh(priceIntl = 1.0, priceLabelIntl = "")
        val (_, label, _) = RegionPricing.hargaRegional(pkg, indonesia = false)
        assertEquals("Rp14.900", label)
    }

    @Test
    fun `hargaUntukGerbang -- MIDTRANS selalu domestik apa pun region, bahkan saat priceIntl terisi & region non-Indonesia`() {
        val pkg = paketContoh(priceIntl = 1.0, priceLabelIntl = "\$1")
        val hasilId = RegionPricing.hargaUntukGerbang(pkg, indonesia = true, gateway = "MIDTRANS")
        val hasilNonId = RegionPricing.hargaUntukGerbang(pkg, indonesia = false, gateway = "MIDTRANS")
        assertEquals(Triple(14900.0, "Rp14.900", "IDR"), hasilId)
        assertEquals(Triple(14900.0, "Rp14.900", "IDR"), hasilNonId)
    }

    @Test
    fun `hargaUntukGerbang -- MIDTRANS tidak case-sensitive pada nama gateway`() {
        val pkg = paketContoh(priceIntl = 1.0, priceLabelIntl = "\$1")
        val hasil = RegionPricing.hargaUntukGerbang(pkg, indonesia = false, gateway = "midtrans")
        assertEquals("IDR", hasil.third)
    }

    @Test
    fun `hargaUntukGerbang -- GOOGLE_PLAY mengikuti region terdeteksi, sama seperti hargaRegional`() {
        val pkg = paketContoh(priceIntl = 1.0, priceLabelIntl = "\$1")
        val hasilId = RegionPricing.hargaUntukGerbang(pkg, indonesia = true, gateway = "GOOGLE_PLAY")
        val hasilNonId = RegionPricing.hargaUntukGerbang(pkg, indonesia = false, gateway = "GOOGLE_PLAY")
        assertEquals(Triple(14900.0, "Rp14.900", "IDR"), hasilId)
        assertEquals(Triple(1.0, "\$1", "USD"), hasilNonId)
    }

    @Test
    fun `bahasaBawaanDariNegara -- ID Hindi Mandarin & bawaan Inggris untuk negara lain`() {
        assertEquals("id", RegionPricing.bahasaBawaanDariNegara("ID"))
        assertEquals("hi", RegionPricing.bahasaBawaanDariNegara("IN"))
        assertEquals("zh", RegionPricing.bahasaBawaanDariNegara("CN"))
        assertEquals("en", RegionPricing.bahasaBawaanDariNegara("US"))
        assertEquals("en", RegionPricing.bahasaBawaanDariNegara("SG"))
        assertEquals("en", RegionPricing.bahasaBawaanDariNegara(""))
    }

    @Test
    fun `bahasaBawaanDariNegara -- tidak case-sensitive & mengabaikan spasi`() {
        assertEquals("hi", RegionPricing.bahasaBawaanDariNegara("in"))
        assertEquals("zh", RegionPricing.bahasaBawaanDariNegara(" cn "))
        assertEquals("id", RegionPricing.bahasaBawaanDariNegara("id"))
    }

    @Test
    fun `bahasaBawaanDariNegara -- TIDAK memengaruhi apakahIndonesia -- dua pemetaan independen`() {
        // India & Cina dapat bahasa sendiri, TAPI tetap dianggap "bukan Indonesia"
        // untuk keperluan harga regional -- dua hal yang sengaja terpisah.
        assertEquals("hi", RegionPricing.bahasaBawaanDariNegara("IN"))
        assertFalse(RegionPricing.apakahIndonesia("IN"))
        assertEquals("zh", RegionPricing.bahasaBawaanDariNegara("CN"))
        assertFalse(RegionPricing.apakahIndonesia("CN"))
    }

    @Test
    fun `paket lama tanpa priceIntl (default PackageDef) tidak pernah berubah tampilan di region manapun -- nol dampak mundur`() {
        val pkgLama = PackageDef(
            packageId = "promo3",
            crystals = 3,
            price = 9900.0,
            priceLabel = "Rp9.900",
            note = "First-time deal!",
            currency = "IDR"
            // priceIntl/priceLabelIntl/currencyIntl sengaja tidak diisi -- persis paket
            // yang sudah ada di Firestore sebelum fase ini.
        )
        assertEquals(Triple(9900.0, "Rp9.900", "IDR"), RegionPricing.hargaRegional(pkgLama, indonesia = true))
        assertEquals(Triple(9900.0, "Rp9.900", "IDR"), RegionPricing.hargaRegional(pkgLama, indonesia = false))
        assertEquals(Triple(9900.0, "Rp9.900", "IDR"), RegionPricing.hargaUntukGerbang(pkgLama, indonesia = false, gateway = "GOOGLE_PLAY"))
    }
}
