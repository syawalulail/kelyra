package com.example.kelyra.data.astrology

import com.example.kelyra.data.model.ArunaBody
import com.example.kelyra.data.model.BentukPencegahanAnak
import com.example.kelyra.data.model.DugaanAsal
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.RumahAsalItem
import com.example.kelyra.data.repository.KelyraAIEngine
import com.example.kelyra.data.safety.SecrecyGuard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * FASE 49 (TAHAP XVIII) — konten istimewa Tingkat Anak: pembalikan PROSPEKTIF dari
 * dugaan_asal (FASE 33), pilot cermin. Memakai PETA_ASAL_SIFAT yang SAMA -- satu sumber
 * kebenaran, dua cara membaca (retrospektif dewasa, prospektif anak).
 */
class Fase49PencegahanAnakTest {

    private val tahunBerjalan = Calendar.getInstance().get(Calendar.YEAR)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= dugaanPencegahanUntuk: satu peta, dua bacaan =======================

    @Test
    fun `dugaanPencegahanUntuk menghasilkan dua kutub untuk sifat yang sama diuji dugaanAsalUntuk`() {
        for (sifat in listOf("Senang pujian", "lekas panas", "Menyimpan rahasia berlebihan", "Rentan cemburu")) {
            val asal = KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat)
            val pencegahan = KelyraDeterministicKnowledgeEngine.dugaanPencegahanUntuk(sifat)
            assertTrue("'$sifat' semestinya punya entri di kedua bacaan (peta yang sama)", asal != null && pencegahan != null)
            assertTrue("kondisi_menguatkan kosong untuk '$sifat'", pencegahan!!.kondisiMenguatkan.isNotBlank())
            assertTrue("kondisi_meredakan kosong untuk '$sifat'", pencegahan.kondisiMeredakan.isNotBlank())
            assertTrue(
                "Kedua kutub semestinya berbeda isi, bukan sekadar disalin",
                pencegahan.kondisiMenguatkan != pencegahan.kondisiMeredakan
            )
        }
    }

    @Test
    fun `sifat tanpa dasar cukup tetap null di dugaanPencegahanUntuk juga`() {
        for (sifat in listOf("Humoris", "Banyak akal", "Menawan elegan")) {
            assertNull(KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat))
            assertNull(
                "'$sifat' semestinya juga null di bacaan prospektif -- peta yang sama, cakupan yang sama",
                KelyraDeterministicKnowledgeEngine.dugaanPencegahanUntuk(sifat)
            )
        }
    }

    @Test
    fun `varian frasa berbeda tetap tertangkap sebagai konsep sama di dugaanPencegahanUntuk`() {
        val a = KelyraDeterministicKnowledgeEngine.dugaanPencegahanUntuk("Senang pujian")
        val b = KelyraDeterministicKnowledgeEngine.dugaanPencegahanUntuk("senang sanjungan")
        assertTrue(a != null && b != null)
        assertEquals(a, b)
    }

    // ======================= Percabangan usia di Data Primer =======================

    /** Beberapa tanggal uji berbeda -- meniru pola `Fase33DugaanAsalTest`: tidak semua
     *  tanggal menghasilkan V_ASAL_SIFAT berisi (bergantung bagan), jadi diuji beberapa
     *  sekaligus dan dijamin SEDIKITNYA SATU benar-benar berisi (jaring anti-lolos-diam). */
    private val tanggalUjiHari = listOf("01-01", "04-23", "08-17", "11-11", "02-28")

    @Test
    fun `V_ASAL_SIFAT berbentuk kondisi_menguatkan meredakan saat usia kurang dari 10`() {
        var ditemukanIsi = false
        val tahunLahirAnak = tahunBerjalan - 5
        for (tgl in tanggalUjiHari) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunLahirAnak-$tgl", "10:00")
            val jsonPrimer = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val awal = jsonPrimer.indexOf("\"V_ASAL_SIFAT\":")
            val nilaiAwal = awal + "\"V_ASAL_SIFAT\":".length
            if (jsonPrimer.substring(nilaiAwal).trimStart().startsWith("null")) continue
            ditemukanIsi = true
            assertTrue("Bentuk pencegahan semestinya memuat kondisi_menguatkan", jsonPrimer.contains("\"kondisi_menguatkan\""))
            assertTrue("Bentuk pencegahan semestinya memuat kondisi_meredakan", jsonPrimer.contains("\"kondisi_meredakan\""))
            assertTrue("Bentuk pencegahan TIDAK boleh memuat 'rumah' (bentuk dewasa)", !jsonPrimer.contains("\"rumah\""))
        }
        assertTrue("Tidak satu pun dari ${tanggalUjiHari.size} tanggal uji (usia<10) menghasilkan V_ASAL_SIFAT berisi", ditemukanIsi)
    }

    @Test
    fun `V_ASAL_SIFAT tetap berbentuk rumah saat usia 10 ke atas`() {
        var ditemukanIsi = false
        val tahunLahirDewasa = tahunBerjalan - 30
        for (tgl in tanggalUjiHari) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunLahirDewasa-$tgl", "10:00")
            val jsonPrimer = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val awal = jsonPrimer.indexOf("\"V_ASAL_SIFAT\":")
            val nilaiAwal = awal + "\"V_ASAL_SIFAT\":".length
            if (jsonPrimer.substring(nilaiAwal).trimStart().startsWith("null")) continue
            ditemukanIsi = true
            assertTrue("Bentuk dewasa semestinya memuat 'rumah'", jsonPrimer.contains("\"rumah\""))
            assertTrue("Bentuk dewasa TIDAK boleh memuat kondisi_menguatkan (bentuk anak)", !jsonPrimer.contains("\"kondisi_menguatkan\""))
        }
        assertTrue("Tidak satu pun dari ${tanggalUjiHari.size} tanggal uji (usia>=10) menghasilkan V_ASAL_SIFAT berisi", ditemukanIsi)
    }

    @Test
    fun `bayi baru lahir (usia 0) mendapat bentuk pencegahan, bukan bentuk asal`() {
        var ditemukanIsi = false
        for (tgl in tanggalUjiHari) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunBerjalan-$tgl", "05:00")
            val jsonPrimer = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            assertTrue(jsonPrimer.contains("\"V_USIA\": 0"))
            val awal = jsonPrimer.indexOf("\"V_ASAL_SIFAT\":")
            val nilaiAwal = awal + "\"V_ASAL_SIFAT\":".length
            if (jsonPrimer.substring(nilaiAwal).trimStart().startsWith("null")) continue
            ditemukanIsi = true
            assertTrue(jsonPrimer.contains("\"kondisi_menguatkan\""))
        }
        assertTrue("Tidak satu pun dari ${tanggalUjiHari.size} tanggal uji (bayi usia 0) menghasilkan V_ASAL_SIFAT berisi", ditemukanIsi)
    }

    // ======================= Skema Tahap 2/3 cermin =======================

    @Test
    fun `Tahap 2 punya instruksi percabangan usia untuk dugaan_asal`() {
        val prompt2 = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2
        assertTrue(prompt2.contains("BENTUK KANDIDAT BERCABANG MENURUT V_USIA (FASE 49)"))
        assertTrue(prompt2.contains("bentuk_pencegahan"))
        val rapi = prompt2.replace(Regex("\\s+"), " ")
        assertTrue(
            "Penegasan bingkai_wajib wajib terisi tidak ada",
            rapi.contains("TIDAK BOLEH kosong atau dilewati")
        )
    }

    @Test
    fun `skema cermin Tahap 3 memuat bentuk_pencegahan dengan empat field`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true)
        assertTrue(promptHost.contains("\"bentuk_pencegahan\""))
        for (field in listOf("sifat_yang_dipantau", "bingkai_wajib", "kondisi_yang_menguatkan", "kondisi_yang_meredakan")) {
            assertTrue("Field '$field' tidak ada di skema bentuk_pencegahan", promptHost.contains("\"$field\""))
        }
    }

    @Test
    fun `host cermin punya larangan kuisioner parenting dan suara netral pihak ketiga`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true)
        val rapi = promptHost.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("kuisioner \"gaya parenting yang benar\""))
        assertTrue(rapi.contains("netral pihak ketiga"))
    }

    // ======================= Kompatibilitas mundur (Models.kt) =======================

    @Test
    fun `ArunaBody bentuk lama (dugaan_asal rumah, tanpa bentuk_pencegahan) tetap ter-decode utuh`() {
        val lama = """
            {
              "dugaan_asal": {
                "sifat_yang_ditelusuri": "Rentan cemburu",
                "pembuka": "Maafkan bila Mbah keliru.",
                "rumah": [
                  {"gambaran": "rumah A", "yang_kau_pelajari_di_sana": "pelajaran A"},
                  {"gambaran": "rumah B", "yang_kau_pelajari_di_sana": "pelajaran B"}
                ],
                "penutup": "Kau sendiri tahu yang mana rumahmu.",
                "yang_bisa_kau_lakukan_sekarang": "langkah konkret"
              }
            }
        """.trimIndent()
        val body = json.decodeFromString<ArunaBody>(lama)
        assertEquals("Rentan cemburu", body.dugaanAsal?.sifatYangDitelusuri)
        assertEquals(2, body.dugaanAsal?.rumah?.size)
        assertNull("bentuk_pencegahan semestinya null untuk bacaan lama", body.dugaanAsal?.bentukPencegahan)
    }

    @Test
    fun `ArunaBody bentuk baru (bentuk_pencegahan terisi, rumah kosong) ter-decode utuh`() {
        val baru = """
            {
              "dugaan_asal": {
                "sifat_yang_ditelusuri": "lekas panas",
                "penutup": "Kau sendiri yang tahu.",
                "yang_bisa_kau_lakukan_sekarang": "langkah konkret",
                "bentuk_pencegahan": {
                  "sifat_yang_dipantau": "kecenderungan pemarah",
                  "bingkai_wajib": "Ini kecenderungan bawaan, bukan cap yang sudah menempel.",
                  "kondisi_yang_menguatkan": "kondisi X",
                  "kondisi_yang_meredakan": "kondisi Y"
                }
              }
            }
        """.trimIndent()
        val body = json.decodeFromString<ArunaBody>(baru)
        assertEquals(0, body.dugaanAsal?.rumah?.size)
        assertEquals("kecenderungan pemarah", body.dugaanAsal?.bentukPencegahan?.sifatYangDipantau)
        assertEquals("kondisi X", body.dugaanAsal?.bentukPencegahan?.kondisiYangMenguatkan)
    }

    @Test
    fun `DugaanAsal dan BentukPencegahanAnak punya nilai bawaan aman (tidak melempar saat dibuat kosong)`() {
        val kosong = DugaanAsal()
        assertNull(kosong.bentukPencegahan)
        assertEquals(0, kosong.rumah.size)
        val pencegahanKosong = BentukPencegahanAnak()
        assertEquals("", pencegahanKosong.bingkaiWajib)
    }

    // ======================= Kebersihan =======================

    @Test
    fun `seluruh kondisi_menguatkan meredakan bersih dari istilah metode`() {
        val sifatUji = listOf(
            "Senang pujian", "lekas panas", "Menyimpan rahasia berlebihan", "Rentan cemburu",
            "Tidak senang ada yang melebihi", "Kritis mencela", "over-kompromistis", "menahan lelah sendiri"
        )
        for (sifat in sifatUji) {
            val pencegahan = KelyraDeterministicKnowledgeEngine.dugaanPencegahanUntuk(sifat) ?: continue
            val gabungan = "${pencegahan.kondisiMenguatkan} ${pencegahan.kondisiMeredakan}"
            val temuan = SecrecyGuard.scan(gabungan).filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            assertTrue("Bacaan prospektif '$sifat' bocor istilah metode: ${temuan.map { it.istilah }}", temuan.isEmpty())
        }
    }

    @Test
    fun `kondisi_menguatkan meredakan tidak menyebut peran keluarga spesifik`() {
        val kataTerlarang = listOf("ayah", "ibu", "bapak", "mama", "papa", "kakak", "adik", "mantan", "guru")
        val sifatUji = listOf(
            "Senang pujian", "lekas panas", "Menyimpan rahasia berlebihan", "Rentan cemburu",
            "Tidak senang ada yang melebihi", "Kritis mencela", "over-kompromistis", "menahan lelah sendiri"
        )
        for (sifat in sifatUji) {
            val pencegahan = KelyraDeterministicKnowledgeEngine.dugaanPencegahanUntuk(sifat) ?: continue
            val gabungan = "${pencegahan.kondisiMenguatkan} ${pencegahan.kondisiMeredakan}".lowercase()
            for (kata in kataTerlarang) {
                assertTrue(
                    "Bacaan prospektif '$sifat' menyebut '$kata' -- 'kondisi' sengaja jadi kiasan netral",
                    !Regex("\\b$kata\\b").containsMatchIn(gabungan)
                )
            }
        }
    }

    @Test
    fun `Data Primer dengan V_ASAL_SIFAT bentuk pencegahan tetap bersih dari istilah terlarang`() {
        val tahunLahirAnak = tahunBerjalan - 3
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunLahirAnak-01-01", "10:00")
        val jsonPrimer = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
        val temuan = SecrecyGuard.istilahBocor(jsonPrimer).filterNot { it == "kunci variabel internal" }
        assertTrue("Data Primer anak bocor istilah terlarang: $temuan", temuan.isEmpty())
    }
}
