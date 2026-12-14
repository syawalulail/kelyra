package com.example.kelyra.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Susulan 2026-09-06 — mengunci perbaikan bug hitung-mundur pembayaran.
 *
 * Bug aslinya: hitung mundur disimpan di `remember { 900 }` lalu dikurangi per
 * detik, jadi rotasi layar / buka-tutup dialog me-resetnya ke 15:00 walau order
 * tidak diperpanjang, dan app yang di-background lama tetap menampilkan sisa
 * waktu untuk order yang sebenarnya sudah kedaluwarsa.
 */
class SisaDetikPembayaranTest {

    private fun capWaktu(offsetDetik: Long, dasar: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(java.util.Date(dasar + offsetDetik * 1000L))

    private val sekarang = 1_700_000_000_000L

    @Test
    fun `order yang baru dibuat mendapat durasi hampir penuh`() {
        val sisa = sisaDetikPembayaran(capWaktu(0, sekarang), now = sekarang)
        // `createdAt` presisinya cuma sampai MENIT, jadi detik-berjalan dalam menit
        // itu (0..59) sudah terhitung berlalu -- selalu meleset ke arah aman.
        assertTrue("sisa=$sisa, harusnya 841..900", sisa in 841..900)
    }

    @Test
    fun `lima menit berlalu menyisakan sekitar sepuluh menit`() {
        val sisa = sisaDetikPembayaran(capWaktu(-300, sekarang), now = sekarang)
        assertTrue("sisa=$sisa, harusnya 541..600", sisa in 541..600)
    }

    @Test
    fun `order kedaluwarsa mengembalikan nol, tidak pernah negatif`() {
        val dibuat = capWaktu(-3600, sekarang) // satu jam lalu
        assertEquals(0, sisaDetikPembayaran(dibuat, now = sekarang))
    }

    @Test
    fun `tepat di batas 15 menit mengembalikan nol`() {
        val dibuat = capWaktu(-900, sekarang)
        assertEquals(0, sisaDetikPembayaran(dibuat, now = sekarang))
    }

    @Test
    fun `createdAt null atau kosong tidak memblokir pembayaran yang sah`() {
        assertEquals(900, sisaDetikPembayaran(null, now = sekarang))
        assertEquals(900, sisaDetikPembayaran("", now = sekarang))
        assertEquals(900, sisaDetikPembayaran("   ", now = sekarang))
    }

    @Test
    fun `format tak terbaca jatuh balik ke durasi penuh, bukan nol`() {
        assertEquals(900, sisaDetikPembayaran("bukan tanggal", now = sekarang))
        assertEquals(900, sisaDetikPembayaran("2026/13/45 99:99", now = sekarang))
    }

    @Test
    fun `jam perangkat mundur tidak menghukum pengguna`() {
        val dibuatDiMasaDepan = capWaktu(600, sekarang)
        assertEquals(900, sisaDetikPembayaran(dibuatDiMasaDepan, now = sekarang))
    }

    @Test
    fun `hasil selalu berada dalam rentang nol sampai total`() {
        listOf(-100000L, -900L, -60L, 0L, 100000L).forEach { offset ->
            val sisa = sisaDetikPembayaran(capWaktu(offset, sekarang), now = sekarang)
            assertTrue("offset=$offset di luar rentang (sisa=$sisa)", sisa in 0..900)
        }
    }
}
