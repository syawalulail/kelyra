package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * FASE 8/9 — "tiap kategori wajib punya tes yang memanggil fungsi pencarinya dan menegaskan
 * tidak ada yang null" (rencana). `findWukuEntity`/`findPancasudaEntity`/
 * `findWetonGabunganEntity` sendiri `private`, jadi disapu lewat permukaan publiknya:
 * [KelyraDeterministicKnowledgeEngine.extractPrimaryData], persis jalur yang benar-benar
 * dipakai [KelyraDeterministicKnowledgeEngine.buildDataPrimerJson].
 *
 * 210 tanggal berturut-turut disapu sekali jalan karena itu KPK dari siklus dino (7 hari),
 * pasaran (5 hari), DAN wuku (210 hari) — satu sapuan menjamin: tiap dari 35 kombinasi
 * dino+pasaran muncul tepat 6 kali, tiap dari 12 nilai neptu (7-18) muncul berkali-kali, dan
 * tiap dari 30 posisi wuku muncul TEPAT SEKALI.
 */
class LexiconCoverageTest {

    private fun tanggalBerturut(mulai: String, jumlah: Int): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply { time = fmt.parse(mulai)!! }
        return (0 until jumlah).map {
            val s = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            s
        }
    }

    // Satu putaran penuh 210 hari wuku, dimulai dari tanggal netral (bukan tanggal ulang
    // tahun siapa pun yang muncul di sesi ini, supaya jelas ini murni sapuan siklus).
    private val sapuan210 = tanggalBerturut("2024-01-01", 210)

    @Test
    fun `wuku terisi untuk seluruh 30 posisi dalam satu siklus 210 hari`() {
        val posisiTerisi = mutableSetOf<String>()
        for (tgl in sapuan210) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            val entitas = primary.wukuEntity
            assertTrue(
                "wukuEntity null untuk $tgl — seharusnya nol null setelah FASE 8 (30 entri)",
                entitas != null
            )
            posisiTerisi.add(entitas!!.kode)
        }
        // 210 hari / 7 hari per wuku = tepat 30 posisi berbeda yang harus muncul.
        assertEquals(
            "Jumlah posisi wuku unik yang ditemukan tidak sama dengan 30 — ada nama yang " +
                "salah eja di kode sehingga tidak pernah cocok, atau siklus sapuan salah",
            30,
            posisiTerisi.size
        )
    }

    @Test
    fun `pancasuda terisi untuk seluruh nilai neptu 7 sampai 18`() {
        val neptuTerisi = mutableMapOf<Int, Boolean>()
        for (tgl in sapuan210) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            neptuTerisi[primary.neptuTotal] = (primary.pancasudaEntity != null)
        }
        for (neptu in 7..18) {
            assertTrue(
                "Neptu $neptu tidak pernah muncul dalam sapuan 210 hari — perluas sapuan",
                neptuTerisi.containsKey(neptu)
            )
            assertTrue(
                "pancasudaEntity null untuk neptu=$neptu — seharusnya nol null setelah FASE 9 (12 entri)",
                neptuTerisi[neptu] == true
            )
        }
    }

    @Test
    fun `weton gabungan terisi untuk seluruh 35 kombinasi dino dan pasaran, kecuali satu celah jujur`() {
        // FASE 9 menutup 8 dari 9 celah lewat perbaikan typo PAING->PAHING (x7) dan
        // JUMAT_PON->JUM_AT_PON (x1) — kontennya sudah ada di lexicon, cuma salah eja kode.
        // SATU kombinasi (Jum'at Kliwon) TIDAK punya konten sama sekali di dokumen sumber
        // 308-entitas (diverifikasi manual) -> dikosongkan jujur sesuai kaidah rencana,
        // BUKAN dikarang. Uji ini menegaskan itu tetap satu-satunya celah, bukan bertambah.
        val celahDiketahui = setOf("Jum'at" to "Kliwon")
        val kombinasiKosong = mutableSetOf<Pair<String, String>>()
        val kombinasiDitemukan = mutableSetOf<Pair<String, String>>()

        for (tgl in sapuan210) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            val pasangan = primary.dino to primary.pasaran
            kombinasiDitemukan.add(pasangan)
            if (primary.wetonGabunganEntity == null) {
                kombinasiKosong.add(pasangan)
            }
        }

        assertEquals(
            "Tidak semua 35 kombinasi dino x pasaran muncul dalam sapuan — perluas sapuan",
            35,
            kombinasiDitemukan.size
        )
        assertEquals(
            "Celah kosong weton_gabungan berubah dari yang diketahui ($celahDiketahui) -> " +
                "$kombinasiKosong. Kalau BERTAMBAH, ada regresi. Kalau BERKURANG jadi kosong " +
                "total, perbarui tes ini (berarti sumber datanya sudah ditambahkan).",
            celahDiketahui,
            kombinasiKosong
        )
    }

    @Test
    fun `seluruh isi wuku dan pancasuda baru bersih dari istilah terlarang`() {
        for (tgl in sapuan210) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah entri baru ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
