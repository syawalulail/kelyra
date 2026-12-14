package com.example.kelyra.data.repository

import com.example.kelyra.data.astrology.PetaPerilaku
import com.example.kelyra.data.model.Dukun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- varians `empat_lensa`.
 *
 * DITEMUKAN dengan mengukur, bukan membaca: dari 200 tanggal lahir,
 * `yang_kau_tinggalkan` hanya punya **2 nilai berbeda** dan **86,5%** pengguna
 * menerima kalimat cadangan yang sama persis. Itu keluhan "hasil terasa sama"
 * dalam bentuk angka.
 *
 * Sebabnya: sumbernya `pancasudaEntity.sifatPositif.first()`, padahal dari 12
 * entri pancasuda LIMA tidak punya `sifatPositif` sama sekali dan tujuh sisanya
 * cuma memuat dua basa-basi.
 *
 * ⚠️ CELAH TES YANG DITUTUP DI SINI. `LexiconCoverageTest` selama ini lolos
 * karena ia memeriksa **entitasnya ada**, tidak pernah memeriksa entitas itu
 * **berisi**. Entri bisa lengkap 12/12 sambil seluruh isinya kosong, dan tak
 * satu tes pun berbunyi. Tes di bawah menjaga dari sisi KELUARAN -- berapa
 * banyak nilai berbeda yang benar-benar sampai ke pengguna.
 */
class VariansEmpatLensaTest {

    private fun dukun(id: String) = Dukun(
        dukunId = id, host = id, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    /**
     * Langkah 201 hari, bukan 11.
     *
     * Versi pertama tes ini melangkah 11 hari dan GAGAL pada `warisan` -- bukan
     * karena kodenya salah, tapi karena sampelnya cacat: 80 x 11 hari cuma
     * membentang ~2,4 tahun, sementara `warisan` bersumber dari shio TAHUN yang
     * siklusnya 12 tahun. Sampelnya tak pernah sempat melihat variasinya.
     *
     * 201 dipilih karena 201 mod 7 = 5 dan 201 mod 5 = 1 -- keduanya bukan nol,
     * jadi hari dan pasaran tetap ikut tergeser sambil tahunnya membentang ~44
     * tahun (1960-2004), cukup untuk melewati seluruh siklus shio.
     */
    private fun tanggalUji(n: Int): List<String> {
        val mulai = java.time.LocalDate.of(1960, 1, 1)
        return (0 until n).map { mulai.plusDays(201L * it).toString() }
    }

    private val lensa by lazy {
        tanggalUji(80).mapNotNull {
            KelyraAIEngine.generateReading(dukun("cermin"), it, "", "perempuan", "", "id", "")
                .arunaBody?.empatLensa
        }
    }

    private fun jaga(nama: String, nilai: List<String>, minDistinct: Int, maxPangsa: Double) {
        val isi = nilai.filter { it.isNotBlank() }
        assertTrue("$nama: ada nilai kosong (${nilai.size - isi.size} dari ${nilai.size})", isi.size == nilai.size)
        val distinct = isi.distinct().size
        assertTrue(
            "$nama: cuma $distinct nilai berbeda dari ${isi.size} tanggal lahir (minimum $minDistinct)",
            distinct >= minDistinct
        )
        val terbanyak = isi.groupingBy { it }.eachCount().values.maxOrNull() ?: 0
        val pangsa = terbanyak.toDouble() / isi.size
        assertTrue(
            "$nama: ${"%.1f".format(pangsa * 100)}% pengguna menerima kalimat yang sama -- " +
                "batas ${"%.0f".format(maxPangsa * 100)}%",
            pangsa <= maxPangsa
        )
    }

    @Test
    fun `yang_kau_tinggalkan tidak lagi satu kalimat untuk hampir semua orang`() {
        // Sebelum perbaikan: distinct=2, pangsa terbesar 86,5%.
        jaga("yang_kau_tinggalkan", lensa.map { it.yangKauTinggalkan }, minDistinct = 6, maxPangsa = 0.35)
    }

    @Test
    fun `tiga lensa lain tetap punya sebaran yang sehat`() {
        jaga("warisan", lensa.map { it.warisan }, minDistinct = 5, maxPangsa = 0.40)
        jaga("yang_kau_bangun", lensa.map { it.yangKauBangun }, minDistinct = 6, maxPangsa = 0.40)
        jaga("siapa_kau_kini", lensa.map { it.siapaKauKini }, minDistinct = 8, maxPangsa = 0.35)
    }

    @Test
    fun `ketujuh arketipe pancasuda punya kalimat jejaknya sendiri`() {
        val arketipe = listOf(
            "SEGARA_WASESA", "TUNGGAK_SEMI", "SATRIYA_WIBAWA", "SUMUR_SINABA",
            "BUMI_KAPETAK", "SATRIYA_WIRANG", "LEBU_KATIUP_ANGIN"
        )
        val hasil = arketipe.map { a ->
            PetaPerilaku.frasaJejakTinggalan("PANCASUDA_JUMLAH_11_SISA_4_$a")
                ?: throw AssertionError("Arketipe '$a' tidak punya kalimat jejak")
        }
        assertEquals("Ada arketipe yang berbagi kalimat yang sama", 7, hasil.distinct().size)
    }

    @Test
    fun `nama arketipe pancasuda tidak pernah ikut tampil`() {
        // Kaidah kerahasiaan: strukturnya boleh dipakai, namanya tidak boleh bocor.
        val arketipe = listOf(
            "Segara Wasesa", "Tunggak Semi", "Satriya Wibawa", "Sumur Sinaba",
            "Bumi Kapetak", "Satriya Wirang", "Lebu Katiup Angin", "Pancasuda"
        )
        lensa.map { it.yangKauTinggalkan }.distinct().forEach { kalimat ->
            arketipe.forEach {
                assertTrue(
                    "Nama arketipe '$it' bocor ke pengguna lewat yang_kau_tinggalkan",
                    !kalimat.contains(it, ignoreCase = true)
                )
            }
        }
    }

    @Test
    fun `kode pancasuda tak dikenal mengembalikan null, bukan kalimat asal`() {
        assertNotNull(PetaPerilaku.frasaJejakTinggalan("PANCASUDA_JUMLAH_9_SISA_2_TUNGGAK_SEMI"))
        assertEquals(null, PetaPerilaku.frasaJejakTinggalan("WUKU_WUKU_SINTA"))
        assertEquals(null, PetaPerilaku.frasaJejakTinggalan(null))
    }
}
