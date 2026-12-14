package com.example.kelyra.data.repository

import com.example.kelyra.data.knowledge.DefaultKnowledgeStore
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-03 — pemilik proyek bertanya "apakah sudah masuk ke proses
 * knowledge ai? sesuai konteks?" Tes ini menjawabnya secara NYATA: memanggil
 * [KelyraAIEngine.blokReferensiPengetahuan] dengan katalog produksi
 * sesungguhnya ([DefaultKnowledgeStore]) dan sebuah kueri realistis, lalu
 * MEMBUKTIKAN lewat assertion bahwa entri yang genuinely relevan naik ke atas
 * (bukan cuma entri berprioritas tertinggi yang selalu menang, seperti mode
 * fallback-nya) -- persis mekanisme yang dipakai `buildUserPromptForReading()`
 * sungguhan lewat `kueriPengetahuan = "${'$'}{dukun.host} ${'$'}{dukun.dukunId} ${'$'}question"`.
 */
class RagRetrievalDemonstrationTest {

    @Test
    fun `kueri realistis tentang pola berulang & kondisi pemisah menaikkan kerangka yang genuinely relevan`() {
        val katalog = DefaultKnowledgeStore.getDefaultKnowledgeUnits()

        // Kueri realistis meniru bentuk sungguhan dari buildUserPromptForReading:
        // "${dukun.host} ${dukun.dukunId} $question"
        val kueri = "Mbah Aruna cermin kenapa aku selalu berulang pola yang sama waktu keinginanku ditolak orang lain"

        val blok = KelyraAIEngine.blokReferensiPengetahuan(katalog, query = kueri, batasEntri = 5)

        println("=== REFERENSI TAMBAHAN untuk kueri: \"$kueri\" ===")
        println(blok)

        assertTrue(
            "Blok referensi wajib tidak kosong untuk kueri yang cocok dengan entri nyata",
            blok.isNotBlank()
        )
        assertTrue(
            "Entri 'kerangka_permasalahan_hidup_simpul_eksistensial' (soal Keinginan Inti -> " +
                "Respon Diterima -> Respon Diri & kondisi pemisah) WAJIB terpilih -- kueri di atas " +
                "secara harfiah menyebut 'pola', 'berulang', 'keinginan' yang jadi kata kunci intinya",
            blok.contains("Keinginan Inti")
        )
    }

    @Test
    fun `kueri berbeda topik menaikkan kerangka lain -- bukan satu daftar statis yang sama untuk semua kueri`() {
        val katalog = DefaultKnowledgeStore.getDefaultKnowledgeUnits()

        val kueriBukti = "cermin gerbang bukti kuat sebelum menyimpulkan searah berlawanan arah"
        val kueriKarakter = "cermin rentang dua kutub watak pertahanan turun"

        val blokBukti = KelyraAIEngine.blokReferensiPengetahuan(katalog, query = kueriBukti, batasEntri = 3)
        val blokKarakter = KelyraAIEngine.blokReferensiPengetahuan(katalog, query = kueriKarakter, batasEntri = 3)

        println("=== Kueri A (bukti): ===\n$blokBukti")
        println("=== Kueri B (karakter): ===\n$blokKarakter")

        assertTrue(
            "Kueri soal 'gerbang bukti' wajib menaikkan entri kekuatan bukti",
            blokBukti.contains("PENUH") || blokBukti.contains("SEBAGIAN")
        )
        assertTrue(
            "Kueri soal 'rentang dua kutub' wajib menaikkan entri dinamika karakter batin",
            blokKarakter.contains("RENTANG") || blokKarakter.contains("kutub")
        )
        assertTrue(
            "Dua kueri berbeda topik WAJIB menghasilkan blok referensi yang genuinely berbeda -- " +
                "kalau sama berarti retrieval-nya diam-diam kembali ke daftar statis, bukan sadar-kueri",
            blokBukti != blokKarakter
        )
    }
}
