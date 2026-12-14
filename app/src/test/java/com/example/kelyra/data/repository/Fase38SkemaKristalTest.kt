package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * FASE 38 (TAHAP XIV) — arsitektur harga: tiket & kristal bernilai sama per unit dan
 * satu tagihan boleh dibayar campuran (arahan pemilik, 2026-08-31: "tiket = kristal
 * ... tiket dan kristal bisa di mix"). Harga per fitur (dukun.costN, gerbang.kristal)
 * sengaja tidak diubah/dipatok di sini -- itu tetap admin-configurable (pemilik:
 * "harga bisa diatur dan dirubah admin. jgn dipersoalkan").
 *
 * Cakupan tes ini mengikuti batas yang sama seperti FASE 37: `hitungRincianDebit`/
 * `RincianDebit` sengaja diletakkan sebagai fungsi top-level murni (bukan method di
 * dalam `KelyraRepository`, yang konstruktornya `private` dan tidak pernah diuji unit
 * langsung di proyek ini) supaya logika pembagian tiket/kristal ini punya cakupan tes
 * nyata tanpa perlu mocking jaringan/DB. `performConsultation`/`unlockFollowupChatQuota`/
 * `bukaGerbangTerkunci` sendiri (yang MEMANGGIL fungsi ini) tetap di luar cakupan unit
 * test, konsisten dengan seluruh proyek.
 */
class Fase38SkemaKristalTest {

    // ======================= Sumber tunggal =======================

    @Test
    fun `tiket saja cukup -- seluruh biaya dari tiket, tanpa menyentuh kristal`() {
        val r = hitungRincianDebit(tiketTersedia = 5, kristalTersedia = 10, biaya = 3)
        assertEquals(RincianDebit(3, 0), r)
        assertEquals("tiket", r!!.label)
    }

    @Test
    fun `tiket kosong, kristal cukup -- seluruh biaya dari kristal`() {
        val r = hitungRincianDebit(tiketTersedia = 0, kristalTersedia = 10, biaya = 8)
        assertEquals(RincianDebit(0, 8), r)
        assertEquals("kristal", r!!.label)
    }

    // ======================= Campuran =======================

    @Test
    fun `tiket tidak cukup sendirian -- sisanya diambil dari kristal, berlabel campuran`() {
        val r = hitungRincianDebit(tiketTersedia = 2, kristalTersedia = 10, biaya = 5)
        assertEquals(RincianDebit(2, 3), r)
        assertEquals("campuran", r!!.label)
    }

    @Test
    fun `tepat pas -- gabungan tiket dan kristal persis menutup biaya`() {
        val r = hitungRincianDebit(tiketTersedia = 2, kristalTersedia = 3, biaya = 5)
        assertEquals(RincianDebit(2, 3), r)
    }

    // ======================= Gagal =======================

    @Test
    fun `gabungan tidak cukup -- null, tidak boleh mendebit sebagian`() {
        val r = hitungRincianDebit(tiketTersedia = 1, kristalTersedia = 1, biaya = 5)
        assertNull(r)
    }

    @Test
    fun `saldo negatif (rusak) tidak pernah dianggap valid`() {
        assertNull(hitungRincianDebit(tiketTersedia = -1, kristalTersedia = 10, biaya = 1))
        assertNull(hitungRincianDebit(tiketTersedia = 10, kristalTersedia = -1, biaya = 1))
    }

    // ======================= Kasus tepi =======================

    @Test
    fun `biaya nol -- tidak mendebit siapa pun, tetap sukses`() {
        val r = hitungRincianDebit(tiketTersedia = 0, kristalTersedia = 0, biaya = 0)
        assertEquals(RincianDebit(0, 0), r)
        assertEquals("tiket", r!!.label) // (0,0) dihitung sbg "tiket" -- tak ada yg dibelanjakan
    }

    @Test
    fun `biaya negatif diperlakukan sama seperti nol -- tidak pernah mendebit`() {
        val r = hitungRincianDebit(tiketTersedia = 5, kristalTersedia = 5, biaya = -3)
        assertEquals(RincianDebit(0, 0), r)
    }

    // ======================= Label =======================

    @Test
    fun `label campuran hanya saat KEDUA sumber sungguh terpakai`() {
        assertEquals("tiket", RincianDebit(4, 0).label)
        assertEquals("kristal", RincianDebit(0, 4).label)
        assertEquals("campuran", RincianDebit(1, 1).label)
    }

    // ======================= Prioritas: tiket (gratis) duluan =======================

    @Test
    fun `tiket gratis selalu dihabiskan lebih dulu, kristal berbayar baru disentuh sisanya`() {
        // Saldo tiket lebih dari cukup, kristal harus tetap 0 -- kristal (berbayar)
        // tidak boleh ikut terpakai kalau tiket (gratis) saja sudah menutup biaya.
        val r = hitungRincianDebit(tiketTersedia = 100, kristalTersedia = 50, biaya = 10)
        assertEquals(0, r!!.kristal)
        assertEquals(10, r.tiket)
    }
}
