package com.example.kelyra.data.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Susulan 2026-09-03 — audit "cari bug dan error yg masih tersisa, periksa semua field"
 * menemukan `GooglePlayBillingManager.getSkuForPackage()` sepenuhnya mengabaikan
 * `PaymentGatewaySettings.googleProductMappings` (field yang SAMA PERSIS yang formulir
 * "Pemetaan Paket → Produk Play Store" di dashboard web (FASE 98) DAN Android sama-sama
 * sediakan editornya) — perubahan admin lewat kedua editor itu tidak pernah berpengaruh
 * ke `productId` yang benar-benar dikirim ke pembelian Google Play sungguhan. Diperbaiki
 * dengan menambah parameter `adminMappings`, prioritas: pemetaan admin MENANG atas
 * `AVAILABLE_SKUS` hardcode, yang tetap jadi cadangan kalau admin belum mengisinya.
 *
 * Cakupan tes: murni logika Kotlin di [GooglePlayBillingManager.getSkuForPackage] — TIDAK
 * menyentuh `BillingClient`/Firestore sama sekali, jadi bisa diuji langsung tanpa mock,
 * konsisten dengan disiplin proyek ini (ekstrak logika murni, uji terpisah dari yang
 * bergantung Firestore/Android runtime).
 */
class GoogleProductMappingsTest {

    @Test
    fun `tanpa pemetaan admin, hasil identik AVAILABLE_SKUS hardcode -- nol dampak untuk yang belum menyentuh setelan`() {
        val sku = GooglePlayBillingManager.getSkuForPackage("pkg_starter", emptyMap())
        assertEquals("com.kelyra.crystals.50", sku.productId)
        assertEquals(50, sku.crystals)
    }

    @Test
    fun `pemetaan admin MENANG atas AVAILABLE_SKUS hardcode`() {
        val pemetaanAdmin = mapOf("pkg_starter" to "com.kelyra.crystals.50.v2_repriced")
        val sku = GooglePlayBillingManager.getSkuForPackage("pkg_starter", pemetaanAdmin)
        assertEquals(
            "Admin sudah mengubah pemetaan lewat dashboard -- productId yang benar-benar " +
                "dikirim ke pembelian sungguhan wajib ikut berubah, bukan diam-diam tetap " +
                "memakai nilai hardcode lama",
            "com.kelyra.crystals.50.v2_repriced", sku.productId
        )
    }

    @Test
    fun `pemetaan admin kosong atau blank diabaikan, jatuh ke hardcode`() {
        val skuKosong = GooglePlayBillingManager.getSkuForPackage("pkg_medium", mapOf("pkg_medium" to ""))
        assertEquals("com.kelyra.crystals.120", skuKosong.productId)

        val skuSpasi = GooglePlayBillingManager.getSkuForPackage("pkg_medium", mapOf("pkg_medium" to "   "))
        assertEquals("com.kelyra.crystals.120", skuSpasi.productId)
    }

    @Test
    fun `paket baru yang admin tambahkan lewat dashboard (tidak ada di AVAILABLE_SKUS) tetap terpetakan benar`() {
        // Skenario nyata: admin menambah paket ke-5 lewat dashboard ("+ Tambah Pemetaan")
        // dan memetakannya ke produk Play Store baru. Sebelum perbaikan ini, packageId
        // yang tidak dikenal SELALU jatuh ke SKU pkg_starter (50 kristal) -- silently
        // menagih produk yang salah. Sesudah perbaikan: productId ikut pemetaan admin,
        // walau field kosmetik (title/crystals) tetap dari cadangan generik (TIDAK
        // dipakai jalur pembelian sungguhan, lihat doc comment getSkuForPackage()).
        val pemetaanAdmin = mapOf("pkg_mega99" to "com.kelyra.crystals.9999")
        val sku = GooglePlayBillingManager.getSkuForPackage("pkg_mega99", pemetaanAdmin)
        assertEquals("com.kelyra.crystals.9999", sku.productId)
        assertNotEquals(
            "productId TIDAK BOLEH diam-diam jatuh ke SKU pkg_starter ketika admin " +
                "sudah menyediakan pemetaan eksplisit untuk packageId ini",
            "com.kelyra.crystals.50", sku.productId
        )
    }

    @Test
    fun `paket yang benar-benar tak dikenal DAN tak ada pemetaan admin -- perilaku lama dipertahankan, bukan galat baru`() {
        val sku = GooglePlayBillingManager.getSkuForPackage("pkg_tidak_pernah_ada", emptyMap())
        assertEquals(
            "Cadangan generik lama (pkg_starter/50 kristal) tetap berlaku untuk kasus " +
                "ini -- risiko yang sudah ada sebelum susulan ini, sengaja tidak diubah " +
                "jadi galat baru di susulan ini (lihat doc comment getSkuForPackage())",
            "com.kelyra.crystals.50", sku.productId
        )
    }
}
