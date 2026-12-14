package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-04 — pemilik proyek melampirkan naskah SUNGGUHAN (bukan simulasi)
 * dari device dan meminta perbaikan atas pengulangan nyata yang ditemukan di
 * dalamnya: fakta "menahan lalu meledak saat diremehkan" jadi fokus utama ENAM
 * field berbeda, dan saran "catat dulu sebelum bicara" muncul di EMPAT field
 * terpisah — pelanggaran nyata atas UJI PENGULANGAN yang sudah ada di
 * MASTER_SYSTEM_PROMPT sejak FASE 59. Tes ini memakai TEKS ASLI dari naskah itu
 * (bukan contoh karangan) untuk membuktikan [KelyraAIEngine.deteksiFokusBerulang]
 * genuinely menangkap kasus nyata yang memicu permintaan perbaikan ini, dan TIDAK
 * salah-tangkap pasangan field yang genuinely berbeda topik dari naskah yang sama.
 *
 * Ambang (0.22) dikalibrasi lewat skrip terpisah (Node.js, scratchpad sesi ini)
 * memakai teks yang SAMA seperti di sini -- pasangan berulang skor 0.30-0.80,
 * pasangan berbeda topik skor 0.00-0.04, jarak amannya besar.
 */
class DeteksiFokusBerulangTest {

    // ======================= Teks asli dari naskah yang dilampirkan =======================

    private val polaBerulang =
        "Pola yang berulang: kau menahan lebih dulu—menampung, mengalah, menghindari pertarungan. " +
            "Bila terus diremehkan, kau berbalik menjadi kaku, enggan dibelokkan, dan bisa meledak " +
            "singkat sebelum kembali tenang. Ini paling sering terjadi ketika posisimu ditantang " +
            "oleh orang yang kau anggap sederajat."

    private val risikoMekanisme =
        "Pola yang sudah berjalan: kau menahan dan menampung lebih dulu, menghindari pertarungan, " +
            "lalu jika terus diremehkan berubah kaku dan meledak singkat sebelum kembali tenang."

    private val dugaanAsalLangkah =
        "Di tengah percakapan yang mulai memanas, ucapkan 'sebentar, biar kucatat dulu' lalu tulis " +
            "pokok masalahnya; kebiasaan ini bisa langsung terlihat oleh orang lain dan memberimu " +
            "jeda sebelum suaramu naik."

    private val lakuFajarCara =
        "Saat percakapan mulai memanas, ucapkan 'sebentar, biar kucatat dulu' lalu tulis pokok " +
            "masalahnya. Ini memberimu jeda sebelum suaramu naik."

    private val tanggaLatihanLaku =
        "Saat percakapan mulai memanas, ucapkan 'sebentar, biar kucatat dulu' lalu tulis pokok masalahnya."

    private val lapisKaryaPanggilan =
        "Panggilan yang terasa paling masuk akal bagimu adalah menjadi tempat orang menitipkan: " +
            "amanah, suka berbuat baik, dan hadirnya memberi rasa selamat. Kau paling dicari ketika " +
            "ada kebutuhan yang harus diurus dengan hati-hati dan tanpa ribut."

    private val ambangNegosiasi =
        "Kau bisa luwes menawar dan mengalah, tetapi titik berhentimu ada di kesetiaan: jika " +
            "tawaran mengharuskannya meninggalkan orang yang kau lindungi atau mengkhianati " +
            "kepercayaan, kau memilih mundur, bukan menang."

    private val empatLensaWarisan =
        "Kau mewarisi citra awal yang ramah, tenang, dan suka melayani—sering dikira cocok bekerja " +
            "di bidang pendidikan atau administrasi. Kesan ini melekat dan memengaruhi cara orang " +
            "mendekatimu."

    private val sifatYangDisimpan =
        "Setelah lekat, yang tersimpan baru terlihat: intuitif tajam, perencana cermat, menawan " +
            "elegan—sekaligus rentan cemburu, suka menyimpan rahasia berlebihan, dan diam-diam " +
            "solutif saat keadaan mendadak butuh jalan keluar."

    // ======================= similaritasJaccard -- kalibrasi =======================

    @Test
    fun `pasangan yang genuinely berulang -- similarity jauh di atas ambang`() {
        val s1 = KelyraAIEngine.similaritasJaccard(polaBerulang, risikoMekanisme)
        val s2 = KelyraAIEngine.similaritasJaccard(dugaanAsalLangkah, lakuFajarCara)
        val s3 = KelyraAIEngine.similaritasJaccard(lakuFajarCara, tanggaLatihanLaku)
        println("pola_berulang vs risiko.mekanisme: $s1")
        println("dugaan_asal vs laku_fajar: $s2")
        println("laku_fajar vs tangga_latihan: $s3")
        assertTrue("pola_berulang vs risiko.mekanisme wajib >= 0.22, dapat $s1", s1 >= 0.22)
        assertTrue("dugaan_asal vs laku_fajar wajib >= 0.22, dapat $s2", s2 >= 0.22)
        assertTrue("laku_fajar vs tangga_latihan wajib >= 0.22, dapat $s3", s3 >= 0.22)
    }

    @Test
    fun `pasangan yang genuinely berbeda topik -- similarity jauh di bawah ambang`() {
        val s1 = KelyraAIEngine.similaritasJaccard(lapisKaryaPanggilan, ambangNegosiasi)
        val s2 = KelyraAIEngine.similaritasJaccard(empatLensaWarisan, sifatYangDisimpan)
        println("lapis_karya.panggilan vs ambang_negosiasi: $s1")
        println("empat_lensa.warisan vs sifat_yang_disimpan: $s2")
        assertTrue("lapis_karya.panggilan vs ambang_negosiasi wajib < 0.22, dapat $s1", s1 < 0.22)
        assertTrue("empat_lensa.warisan vs sifat_yang_disimpan wajib < 0.22, dapat $s2", s2 < 0.22)
    }

    // ======================= deteksiFokusBerulang -- pada JSON body sungguhan =======================

    /** Potongan JSON body ArunaBody, dibangun dari teks ASLI di atas -- cukup untuk menguji
     *  deteksi lintas field bertipe berbeda (string biasa, string di dalam objek bersarang,
     *  string di dalam elemen array). */
    private fun bodyJsonUji(): String = """
        {
          "envelope": {
            "wangsit": "$dugaanAsalLangkah"
          },
          "body": {
            "lapis_dasar": {
              "putaran_berulang": "$polaBerulang"
            },
            "risiko_bila_dibiarkan": {
              "mekanisme": "$risikoMekanisme"
            },
            "dugaan_asal": {
              "yang_bisa_kau_lakukan_sekarang": "$dugaanAsalLangkah"
            },
            "laku_fajar": [
              {"caranya": "$lakuFajarCara"}
            ],
            "tangga_latihan": [
              {"laku": "$tanggaLatihanLaku"}
            ],
            "lapis_karya": {
              "panggilan": "$lapisKaryaPanggilan"
            },
            "ambang_nego": "$ambangNegosiasi",
            "empat_lensa": {
              "warisan": "$empatLensaWarisan"
            },
            "sifat_yang_disimpan": "$sifatYangDisimpan"
          }
        }
    """.trimIndent()

    @Test
    fun `deteksi menangkap ketiga pasangan berulang nyata dari naskah yang dilampirkan`() {
        val hasil = KelyraAIEngine.deteksiFokusBerulang(bodyJsonUji())
        println("Pasangan terdeteksi: ${hasil.map { "${it.pathA} <-> ${it.pathB} (${it.skor})" }}")

        fun adaPasangan(a: String, b: String) = hasil.any {
            (it.pathA.endsWith(a) && it.pathB.endsWith(b)) || (it.pathA.endsWith(b) && it.pathB.endsWith(a))
        }

        assertTrue(
            "lapis_dasar.putaran_berulang <-> risiko_bila_dibiarkan.mekanisme wajib terdeteksi",
            adaPasangan("putaran_berulang", "mekanisme")
        )
        assertTrue(
            "dugaan_asal.yang_bisa_kau_lakukan_sekarang <-> laku_fajar[0].caranya wajib terdeteksi",
            adaPasangan("yang_bisa_kau_lakukan_sekarang", "caranya")
        )
        assertTrue(
            "laku_fajar[0].caranya <-> tangga_latihan[0].laku wajib terdeteksi",
            adaPasangan("caranya", "laku")
        )
    }

    @Test
    fun `deteksi TIDAK salah-tangkap pasangan yang genuinely berbeda topik`() {
        val hasil = KelyraAIEngine.deteksiFokusBerulang(bodyJsonUji())
        val salahTangkap = hasil.filter {
            (it.pathA.endsWith("panggilan") && it.pathB.contains("ambang_nego")) ||
                (it.pathB.endsWith("panggilan") && it.pathA.contains("ambang_nego")) ||
                (it.pathA.endsWith("warisan") && it.pathB.endsWith("sifat_yang_disimpan")) ||
                (it.pathB.endsWith("warisan") && it.pathA.endsWith("sifat_yang_disimpan"))
        }
        assertTrue("Pasangan berbeda topik semestinya TIDAK terdeteksi: $salahTangkap", salahTangkap.isEmpty())
    }

    @Test
    fun `envelope DIKECUALIKAN dari pemindaian -- tidak ada path yang dilaporkan berasal dari envelope`() {
        // envelope.wangsit di JSON uji SENGAJA disamakan dengan dugaan_asal.yang_bisa_kau_lakukan_sekarang
        // (meniru perilaku sorotan/kartu_bagikan yang MEMANG DIRANCANG mengutip body) -- pastikan
        // itu tidak pernah muncul sebagai salah satu sisi pasangan yang dilaporkan.
        val hasil = KelyraAIEngine.deteksiFokusBerulang(bodyJsonUji())
        val adaEnvelope = hasil.any { it.pathA.startsWith("envelope") || it.pathB.startsWith("envelope") }
        assertTrue("Tidak boleh ada path berawalan \"envelope\" di hasil deteksi", !adaEnvelope)
        assertTrue("Semua path hasil deteksi wajib berawalan \"body\"", hasil.all { it.pathA.startsWith("body") && it.pathB.startsWith("body") })
    }

    @Test
    fun `field pendek di bawah panjang minimum tidak ikut dibandingkan walau identik`() {
        val json = """
            {"body": {"a": "tegas", "b": "tegas", "c": "tegas juga sama sekali"}}
        """.trimIndent()
        val hasil = KelyraAIEngine.deteksiFokusBerulang(json, panjangMinimum = 40)
        assertTrue("Field super pendek (di bawah panjangMinimum) semestinya tidak ikut dibandingkan", hasil.isEmpty())
    }

    @Test
    fun `json tanpa kunci body mengembalikan daftar kosong, bukan melempar exception`() {
        assertEquals(emptyList<KelyraAIEngine.PasanganBerulang>(), KelyraAIEngine.deteksiFokusBerulang("""{"envelope": {}}"""))
    }

    @Test
    fun `json rusak mengembalikan daftar kosong, bukan melempar exception`() {
        assertEquals(emptyList<KelyraAIEngine.PasanganBerulang>(), KelyraAIEngine.deteksiFokusBerulang("bukan json sama sekali {{{"))
    }

    @Test
    fun `naskah tanpa pengulangan sama sekali menghasilkan daftar kosong`() {
        val json = """
            {"body": {"lapis_karya": {"panggilan": "$lapisKaryaPanggilan"}, "ambang_nego": "$ambangNegosiasi"}}
        """.trimIndent()
        assertTrue(KelyraAIEngine.deteksiFokusBerulang(json).isEmpty())
    }
}
