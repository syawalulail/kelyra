package com.example.kelyra.data.astrology

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Susulan 2026-09-03 — pemilik proyek eksplisit meminta uji nyata untuk tanggal
 * 23-04-1992 ("test jalankan prompt, cek hasil untuk 23 04 1992"). Tanggal ini
 * SAMA PERSIS dengan yang dulu dicatat di rencana lama (TAHAP X · FASE 27 --
 * BUG WETON, `radiant-spinning-hennessy.md`) sebagai kasus uji silang untuk bug
 * `KelyraAstrologyCalculator` vs `KelyraDeterministicKnowledgeEngine` yang dulu
 * menghasilkan pasaran BERBEDA untuk tanggal yang sama (Pon vs Pahing).
 *
 * Tes ini menjalankan KEDUA mesin sungguhan (bukan simulasi manual) untuk
 * tanggal ini dan membuktikan langsung apakah bug itu masih ada atau sudah
 * (ternyata sudah, lihat komentar FASE 27 di kedua berkas) diperbaiki --
 * dijalankan nyata, bukan diasumsikan dari membaca komentar semata.
 */
class Verifikasi23April1992Test {

    @Test
    fun `kedua mesin sepakat soal dino dan pasaran untuk 23-04-1992`() {
        val weton = KelyraAstrologyCalculator.calculateWetonProfile(1992, 4, 23)
        val primer = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23")

        println("=== KelyraAstrologyCalculator ===")
        println("dino=${weton.dino} pasaran=${weton.pasaran} neptuTotal=${weton.neptuTotal}")
        println("=== KelyraDeterministicKnowledgeEngine ===")
        println("dino=${primer.dino} pasaran=${primer.pasaran} neptuTotal=${primer.neptuTotal}")

        assertEquals(
            "Dino (hari) WAJIB sama antara kedua mesin untuk tanggal yang sama",
            weton.dino, primer.dino
        )
        assertEquals(
            "Pasaran WAJIB sama antara kedua mesin -- ini persis bug TAHAP X/FASE 27 " +
                "lama (Pon vs Pahing) yang sedang diuji ulang di sini",
            weton.pasaran, primer.pasaran
        )
        assertEquals(
            "Neptu total (jumlah neptu dino + pasaran) WAJIB sama",
            weton.neptuTotal, primer.neptuTotal
        )
    }

    @Test
    fun `jangkar historis 17 Agustus 1945 tetap Jumat Legi (Proklamasi RI)`() {
        // Verifikasi silang independen yang SUDAH dipakai proyek ini sendiri sebagai
        // bukti (lihat komentar FASE 27) -- diuji ulang di sini sebagai jangkar
        // kepercayaan sebelum menilai tanggal 1992-04-23 di atas.
        val weton = KelyraAstrologyCalculator.calculateWetonProfile(1945, 8, 17)
        println("17 Agustus 1945 -> dino=${weton.dino} pasaran=${weton.pasaran}")
        assertEquals("Jumat", weton.dino)
        assertEquals("Legi", weton.pasaran)
    }
}
