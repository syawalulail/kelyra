package com.example.kelyra.data.repository

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TAHAP VII (FASE 17-19) — perluasan MASTER_SYSTEM_PROMPT_TAHAP2 dengan Kelompok 9
 * (Risiko & Ongkos), Kelompok 10 (Kapasitas & Latihan), Kelompok 11 (Dua Kutub), dan
 * silang 2->10 field. Aditif murni -- prompt Tahap 2 tidak pernah dieksekusi lewat AI
 * sungguhan di lingkungan tes ini, jadi yang diuji adalah: (1) skema & instruksinya
 * benar-benar ada dan konsisten di string prompt, (2) fungsi Kotlin baru
 * (pemangkas _jangkar) yang MEMANG dijalankan lokal, bukan cuma dikirim ke AI.
 */
class Fase1719Tahap2PerluasanTest {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2

    @Test
    fun `ketiga kelompok baru punya seksi lengkap di prompt`() {
        for (judul in listOf("KELOMPOK 9", "KELOMPOK 10", "KELOMPOK 11")) {
            assertTrue("Seksi $judul tidak ditemukan di MASTER_SYSTEM_PROMPT_TAHAP2", prompt.contains(judul))
        }
    }

    @Test
    fun `risiko_bila_dibiarkan wajib punya aturan penghenti mutlak`() {
        assertTrue(prompt.contains("risiko_bila_dibiarkan"))
        assertTrue(prompt.contains("mekanisme"))
        assertTrue(prompt.contains("ongkos"))
        assertTrue(prompt.contains("penghenti"))
        assertTrue(
            "Aturan 'kalau penghenti tidak ada, SELURUH field null' tidak ditemukan -- ini " +
                "pagar anti-vonis-tanpa-solusi yang wajib ada untuk Kelompok 9",
            prompt.contains("ATURAN MUTLAK") && prompt.contains("SELURUH risiko_bila_dibiarkan = null")
        )
    }

    @Test
    fun `tangga_latihan melarang klaim usia atau tanggal kalender`() {
        assertTrue(prompt.contains("tangga_latihan"))
        assertTrue(
            "tangga_latihan tidak melarang usia/tanggal kalender secara eksplisit",
            prompt.contains("DILARANG menyebut usia atau tanggal kalender")
        )
    }

    @Test
    fun `dua_kutub mewajibkan kondisi_pemisah diisi`() {
        assertTrue(prompt.contains("dua_kutub"))
        assertTrue(prompt.contains("kondisi_pemisah"))
        assertTrue(prompt.contains("kondisi_pemisah WAJIB DIISI"))
    }

    @Test
    fun `sebelas field silang lengkap disebut di METODE DUA ORANG dan skema JSON`() {
        // FASE 51 (TAHAP XVIII) menambah field ke-11 (corak_benang_jodoh) -- daftar dan
        // judul tes ini diperbarui mengikuti kenyataan baru, bukan melemahkan cakupannya
        // (sepuluh field lama tetap seluruhnya diuji, ditambah satu yang baru).
        val sebelasField = listOf(
            "titik_temu", "titik_gesek", "jarak_tempo", "jarak_fokus",
            "yang_dicari_b", "yang_dibawa_a_tanpa_sadar", "yang_bisa_dilenturkan",
            "yang_harus_diterima", "neraca_kuasa", "yang_kalian_ajarkan_satu_sama_lain",
            "corak_benang_jodoh"
        )
        for (field in sebelasField) {
            assertTrue("Field silang '$field' tidak disebut di prompt sama sekali", prompt.contains(field))
        }
        // Pastikan juga benar-benar ada di blok skema keluaran "silang", bukan cuma di teks
        // penjelasan -- cari potongan objek "silang": { ... } dan cek isinya.
        val awalSilang = prompt.indexOf("\"silang\": {")
        assertTrue("Blok skema \"silang\" tidak ditemukan di BENTUK KELUARAN", awalSilang >= 0)
        val blokSilang = prompt.substring(awalSilang, prompt.indexOf("\n}", awalSilang).let { if (it < 0) prompt.length else it })
        for (field in sebelasField) {
            assertTrue("Field silang '$field' tidak ada di skema JSON blok \"silang\"", blokSilang.contains("\"$field\""))
        }
    }

    @Test
    fun `pihak_a dan pihak_b skema JSON memuat lima field baru K9-K11`() {
        val fieldBaru = listOf(
            "risiko_bila_dibiarkan", "kapasitas_kosong", "tangga_latihan",
            "tanda_kau_mundur", "dua_kutub"
        )
        val awalPihakA = prompt.indexOf("\"pihak_a\": {")
        assertTrue("Blok skema \"pihak_a\" tidak ditemukan", awalPihakA >= 0)
        for (field in fieldBaru) {
            assertTrue(
                "Field '$field' tidak ada di skema JSON pihak_a",
                prompt.indexOf("\"$field\"", awalPihakA) in awalPihakA..prompt.indexOf("\"pihak_b\":")
            )
        }
    }

    @Test
    fun `urutan kerja wajib dan periksa sebelum keluar sudah mencakup kelompok baru`() {
        assertTrue(prompt.contains("Kelompok 9 -> 10 -> 11"))
        assertTrue(prompt.contains("13. risiko_bila_dibiarkan"))
        assertTrue(prompt.contains("14. tangga_latihan"))
        assertTrue(prompt.contains("15. dua_kutub"))
        assertTrue(prompt.contains("16. (dua orang) sebelas field silang")) // FASE 51: 10 -> 11
    }

    @Test
    fun `prompt Tahap 2 sendiri tetap bersih dari istilah terlarang di luar daftar BAHASA AMAN`() {
        // BAHASA AMAN sengaja MENYEBUT istilah terlarang (memberitahu AI utk tidak
        // memakainya) -- itu satu-satunya tempat yang boleh. Potong seksi itu, baru pindai
        // sisa prompt (termasuk 3 seksi baru K9-K11) dengan SecrecyGuard.
        val awalBahasaAman = prompt.indexOf("BAHASA AMAN")
        val awalPeriksa = prompt.indexOf("PERIKSA SEBELUM KELUAR")
        assertTrue(awalBahasaAman in 1 until awalPeriksa)
        val tanpaBahasaAman = prompt.substring(0, awalBahasaAman) + prompt.substring(awalPeriksa)
        val temuanKeras = SecrecyGuard.scan(tanpaBahasaAman)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            // Dua pengecualian struktural: nama V_XXX di contoh skema (disengaja & dijelaskan
            // sbg internal), dan penanda meta seperti "_jangkar"/"pihak_a"/"DATA_PRIMER" --
            // itu MEMANG nama kunci skema Tahap 2 sendiri, wajib disebut supaya AI tahu
            // bentuk keluarannya. SecrecyGuard dirancang memindai NASKAH JADI (Tahap 3),
            // bukan system prompt Tahap 2 yang menjelaskan skemanya sendiri.
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertTrue(
            "Prompt Tahap 2 (di luar BAHASA AMAN) bocor istilah KERAS: ${temuanKeras.map { it.istilah }}",
            temuanKeras.isEmpty()
        )
    }

    // ======================= pangkasVariabelDipakaiDariJangkar =======================

    private val contohMentah = """
        {
          "pihak_a": {
            "gairah_jiwa": "contoh isi",
            "_jangkar": [
              {"field": "gairah_jiwa", "variabel_dipakai": ["V_FAKTOR_DOMINAN:sifat_positif"], "bukti": "kuat"},
              {"field": "risiko_bila_dibiarkan", "variabel_dipakai": ["V_TEGAK_LAKU"], "bukti": "sedang"}
            ],
            "_catatan_kekosongan": ["pesona_dasar tidak tersedia"]
          },
          "pihak_b": {
            "gairah_jiwa": "isi B",
            "_jangkar": [
              {"field": "gairah_jiwa", "variabel_dipakai": ["V_FAKTOR_DOMINAN_B:sifat_positif"], "bukti": "kuat"}
            ]
          },
          "silang": {
            "titik_temu": "isi silang",
            "_jangkar": [
              {"pasangan": "titik_temu", "variabel_dipakai": ["V_TAUT_DUA"], "bukti": "kuat"}
            ]
          }
        }
    """.trimIndent()

    @Test
    fun `pangkas menghapus variabel_dipakai di pihak_a, pihak_b, dan silang sekaligus`() {
        val hasil = KelyraAIEngine.pangkasVariabelDipakaiDariJangkar(contohMentah)
        assertFalse("Masih ada 'variabel_dipakai' setelah dipangkas", hasil.contains("variabel_dipakai"))
        // Isi field+bukti yang memang harus dipertahankan Tahap 3 tetap ada.
        assertTrue(hasil.contains("\"field\":\"gairah_jiwa\"") || hasil.contains("\"field\": \"gairah_jiwa\""))
        assertTrue(hasil.contains("\"bukti\":\"kuat\"") || hasil.contains("\"bukti\": \"kuat\""))
        assertTrue(hasil.contains("gairah_jiwa"))
        assertTrue(hasil.contains("titik_temu"))
        assertTrue(hasil.contains("pasangan"))
    }

    @Test
    fun `pangkas tetap valid untuk bacaan satu orang tanpa pihak_b dan silang`() {
        val satuOrang = """
            {
              "pihak_a": {
                "gairah_jiwa": "contoh",
                "_jangkar": [
                  {"field": "gairah_jiwa", "variabel_dipakai": ["V_X"], "bukti": "kuat"}
                ]
              }
            }
        """.trimIndent()
        val hasil = KelyraAIEngine.pangkasVariabelDipakaiDariJangkar(satuOrang)
        assertFalse(hasil.contains("variabel_dipakai"))
        assertTrue(hasil.contains("gairah_jiwa"))
        assertFalse("pihak_b tidak boleh ditambahkan sendiri oleh fungsi pemangkas", hasil.contains("pihak_b"))
    }

    @Test
    fun `pangkas menangani bungkus markdown code fence dari Gemini`() {
        val terbungkus = "```json\n$contohMentah\n```"
        val hasil = KelyraAIEngine.pangkasVariabelDipakaiDariJangkar(terbungkus)
        assertFalse(hasil.contains("variabel_dipakai"))
        assertTrue(hasil.contains("gairah_jiwa"))
    }

    @Test
    fun `pangkas mengembalikan teks asli apa adanya kalau bukan JSON valid`() {
        val rusak = "ini bukan JSON sama sekali { { { rusak"
        val hasil = KelyraAIEngine.pangkasVariabelDipakaiDariJangkar(rusak)
        assertEquals(rusak, hasil)
    }

    @Test
    fun `pangkas idempoten kalau memang sudah tidak ada variabel_dipakai`() {
        val sudahBersih = """{"pihak_a": {"gairah_jiwa": "x", "_jangkar": [{"field": "gairah_jiwa", "bukti": "kuat"}]}}"""
        val hasil = KelyraAIEngine.pangkasVariabelDipakaiDariJangkar(sudahBersih)
        assertFalse(hasil.contains("variabel_dipakai"))
        assertTrue(hasil.contains("gairah_jiwa"))
    }
}
