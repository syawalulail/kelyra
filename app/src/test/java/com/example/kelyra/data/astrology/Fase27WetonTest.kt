package com.example.kelyra.data.astrology

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

/**
 * FASE 27 (TAHAP X) — mengunci perbaikan dua bug pasaran yang lama tersembunyi.
 *
 * Kebenarannya TIDAK ditentukan oleh salah satu mesin, melainkan oleh dua fakta di luar
 * kode yang saling menguatkan:
 *   1. 17 Agustus 1945 = Jum'at LEGI (hari Proklamasi RI).
 *   2. 1 Januari 1900 = Senin PAHING (jangkar yang sejak awal tertulis di kode).
 * Keduanya terpisah 45 tahun dan cocok dengan satu rumus yang sama.
 *
 * Dua bug yang diperbaiki:
 *   - [KelyraDeterministicKnowledgeEngine]: jarak hari dihitung dari selisih milidetik
 *     Calendar antara dua "pukul 12.00 waktu lokal". Begitu offset zona kedua tanggal
 *     berbeda, pembagian bulat memangkasnya jadi kurang satu hari.
 *   - [KelyraAstrologyCalculator]: `(jdn + 1) % 5`, yaitu `+ 1` milik siklus 7-hari yang
 *     ikut tersalin ke siklus 5-hari.
 */
class Fase27WetonTest {

    /**
     * Nilai yang BENAR, ditulis tetap (bukan dihitung ulang dengan rumus yang sama seperti
     * kode yang diuji — kalau dihitung ulang, tesnya cuma mengulang asumsi yang sama).
     */
    private val kebenaran = listOf(
        Triple("1900-01-01", "Senin", "Pahing"),   // jangkar di kode
        Triple("1920-06-15", "Selasa", "Pahing"),
        Triple("1942-03-08", "Ahad", "Pon"),
        Triple("1945-08-17", "Jum'at", "Legi"),    // Proklamasi RI
        Triple("1950-06-01", "Kamis", "Kliwon"),
        Triple("1960-11-20", "Ahad", "Kliwon"),
        Triple("1963-12-31", "Selasa", "Legi"),
        Triple("1964-01-01", "Rabu", "Pahing"),
        Triple("1970-01-01", "Kamis", "Wage"),
        Triple("1988-11-11", "Jum'at", "Pon"),
        Triple("1990-05-05", "Sabtu", "Pon"),
        Triple("1992-04-23", "Kamis", "Pahing"),
        Triple("1995-08-17", "Kamis", "Pon"),
        Triple("2001-02-28", "Rabu", "Kliwon"),
        Triple("2010-07-04", "Ahad", "Pon"),
        Triple("2024-01-01", "Senin", "Pahing"),
        Triple("2026-08-28", "Jum'at", "Pahing")
    )

    @Test
    fun `mesin deterministik menghasilkan weton yang benar lintas 126 tahun`() {
        for ((tgl, dinoBenar, pasaranBenar) in kebenaran) {
            val hasil = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            assertEquals("Dino salah untuk $tgl", dinoBenar, hasil.dino)
            assertEquals("Pasaran salah untuk $tgl", pasaranBenar, hasil.pasaran)
        }
    }

    @Test
    fun `jangkar Proklamasi RI 17 Agustus 1945 adalah Jum'at Legi`() {
        val hasil = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1945-08-17")
        assertEquals("Jum'at", hasil.dino)
        assertEquals("Legi", hasil.pasaran)
        // Neptu Jum'at (6) + Legi (5) = 11. Ikut dikunci supaya rantai turunannya
        // (weton gabungan, watak neptu, wiji arah, pancasuda) tidak diam-diam bergeser.
        assertEquals(11, hasil.neptuTotal)
    }

    @Test
    fun `rentang 1924-1963 yang dulu meleset kini benar`() {
        // Jendela ini dulu salah SATU LANGKAH pada zona Asia/Jakarta, karena Indonesia
        // mengubah offset zonanya pada 1924 dan 1964.
        val didalamJendela = kebenaran.filter { it.first >= "1924" && it.first < "1964" }
        assertEquals("Sampel uji di dalam jendela rusak terlalu sedikit", 5, didalamJendela.size)
        for ((tgl, _, pasaranBenar) in didalamJendela) {
            assertEquals(
                "Pasaran $tgl masih meleset — bug jendela 1924-1963 kembali",
                pasaranBenar,
                KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl).pasaran
            )
        }
    }

    @Test
    fun `kalkulator astrologi kini sepakat dengan mesin deterministik`() {
        for ((tgl, _, pasaranBenar) in kebenaran) {
            val (y, m, d) = KelyraAstrologyCalculator.parseDate(tgl)
            val ast = KelyraAstrologyCalculator.calculateWetonProfile(y, m, d)
            val det = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            assertEquals("Pasaran kalkulator astrologi salah untuk $tgl", pasaranBenar, ast.pasaran)
            assertEquals("Dua mesin tidak sepakat pasaran untuk $tgl", det.pasaran, ast.pasaran)
            assertEquals("Dua mesin tidak sepakat neptu total untuk $tgl", det.neptuTotal, ast.neptuTotal)
        }
    }

    @Test
    fun `hasil tidak berubah walau zona waktu perangkat berbeda`() {
        // Akar bug lama adalah zona waktu, jadi inilah tes yang mencegahnya kembali:
        // tanggal lahir yang sama WAJIB memberi hasil sama di perangkat mana pun.
        val zonaUji = listOf(
            "Asia/Jakarta", "UTC", "America/New_York", "Asia/Tokyo",
            "Europe/London", "Australia/Sydney", "America/Sao_Paulo"
        )
        val zonaAsli = TimeZone.getDefault()
        try {
            for ((tgl, dinoBenar, pasaranBenar) in kebenaran) {
                for (zona in zonaUji) {
                    TimeZone.setDefault(TimeZone.getTimeZone(zona))
                    val hasil = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
                    assertEquals("Dino $tgl berubah di zona $zona", dinoBenar, hasil.dino)
                    assertEquals("Pasaran $tgl berubah di zona $zona", pasaranBenar, hasil.pasaran)
                }
            }
        } finally {
            TimeZone.setDefault(zonaAsli)
        }
    }

    @Test
    fun `wuku juga kebal zona waktu setelah lepas dari Calendar`() {
        // Wuku dulu ikut memakai selisih milidetik yang sama, jadi ikut goyah antar zona.
        // Jangkar wuku-nya sendiri sengaja TIDAK diubah di fase ini (lihat catatan terbuka
        // di kode) — yang dikunci di sini murni: hasilnya tidak lagi bergantung perangkat.
        val zonaUji = listOf("Asia/Jakarta", "UTC", "America/New_York", "Europe/London")
        val zonaAsli = TimeZone.getDefault()
        try {
            for ((tgl, _, _) in kebenaran) {
                val acuan = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl).wukuEntity?.kode
                for (zona in zonaUji) {
                    TimeZone.setDefault(TimeZone.getTimeZone(zona))
                    val hasil = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl).wukuEntity?.kode
                    assertEquals("Wuku $tgl berubah di zona $zona", acuan, hasil)
                }
            }
        } finally {
            TimeZone.setDefault(zonaAsli)
        }
    }

    @Test
    fun `pasaran Pihak B ikut benar, bukan cuma Pihak A`() {
        // Pihak B dulu memakai jangkar & pola hitung yang sama, jadi ikut meleset. Diuji
        // lewat jalur dua orang: pasaran Pihak B dihitung di dalam extractPrimaryData(A).
        for ((tglB, _, pasaranBenarB) in kebenaran) {
            val hanyaB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
            assertEquals(
                "Pasaran $tglB salah saat dibaca sebagai pihak tunggal",
                pasaranBenarB, hanyaB.pasaran
            )
            // Neptu jodoh dihitung dari neptu total kedua pihak; kalau pasaran B meleset,
            // total ini ikut meleset dan seluruh Kelompok "taut dua" jadi salah.
            val berpasangan = KelyraDeterministicKnowledgeEngine.extractPrimaryData(
                "1992-04-23", "", tglB
            )
            val totalDiharapkan = 17 + hanyaB.neptuTotal // 17 = neptu Kamis Pahing (8 + 9)
            assertEquals(
                "Total neptu jodoh (A=1992-04-23, B=$tglB) meleset — pasaran Pihak B salah",
                totalDiharapkan, berpasangan.totalNeptuJodoh
            )
        }
    }
}
