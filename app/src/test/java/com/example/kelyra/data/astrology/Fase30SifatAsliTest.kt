package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 30 (TAHAP XII) — V_SIFAT_ASLI + perbaikan agregat lama.
 *
 * Dipicu audit: 15 dari 28 variabel Data Primer diperintahkan ABAIKAN di Tahap 2, dan
 * justru variabel itu (V_HARI, V_TANGGAL, V_BULAN, V_RANAH_1..4) yang memuat sifat paling
 * personal. Fase ini menyiapkan datanya, TIDAK mencabut ABAIKAN-nya sendiri (itu FASE 31).
 *
 * Bug lama yang diuji di sini secara langsung: seluruh `muncul_dari` di keempat agregat
 * bernilai 1 untuk bagan uji nyata (1992-04-23), karena hariEntity (urutan pertama di
 * allEntities) sendirian menghabiskan `.take(6)` sebelum sumber lain sempat dihitung, dan
 * variasi huruf besar/kecil ("pemarah" vs "Pemarah") mencegah penggabungan.
 */
class Fase30SifatAsliTest {

    // ======================= kunciNormalisasi =======================

    @Test
    fun `normalisasi menyamakan huruf besar-kecil, spasi, dan titik akhir`() {
        assertEquals(
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("pemarah"),
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("Pemarah")
        )
        assertEquals(
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("lekas panas"),
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("Lekas   panas.")
        )
    }

    @Test
    fun `normalisasi membuang kata pembuka pengisi tapi tidak menyentuh isi`() {
        assertEquals(
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("lekas panas"),
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("Hatinya lekas panas")
        )
        // "tepat" tidak boleh cocok dengan "tidak tepat" -- itu jebakan substring yang
        // eksplisit diperingatkan di rencana. kunciNormalisasi TIDAK memangkas kata "tidak"
        // di tengah kalimat, cuma kata pembuka pengisi di awal.
        assertFalse(
            KelyraDeterministicKnowledgeEngine.kunciNormalisasi("tepat") ==
                KelyraDeterministicKnowledgeEngine.kunciNormalisasi("tidak tepat")
        )
    }

    // ======================= entitasKeSumberSifat =======================

    @Test
    fun `satu entitas menyumbang tiap sifat maksimal sekali walau variannya mengulang`() {
        val entity = LontarEntity(
            kode = "UJI_1", kategori = "lainnya", namaAsli = "uji",
            sifatPositif = listOf("Pandai bicara"),
            sifatNegatif = listOf("lekas panas"),
            varian = listOf(
                LontarVarian(sumber = "v1", sifatNegatif = listOf("Hatinya lekas panas")),
                LontarVarian(sumber = "v2", sifatNegatif = listOf("LEKAS PANAS."))
            )
        )
        val sumber = KelyraDeterministicKnowledgeEngine.entitasKeSumberSifat("uji", entity)
        val kunciUnik = sumber.sifat.map { KelyraDeterministicKnowledgeEngine.kunciNormalisasi(it) }.toSet()
        assertEquals(
            "Tiga variasi 'lekas panas' yang sama maknanya harus melebur jadi satu entri",
            2, kunciUnik.size // "pandai bicara" + "lekas panas"
        )
    }

    // ======================= kelompokkanBerjenjang =======================

    @Test
    fun `sifat dengan dari lebih dari sama dengan 2 wajib masuk, tidak boleh kalah oleh kuota`() {
        val sumber = listOf(
            KelyraDeterministicKnowledgeEngine.SumberSifat("s1", listOf("Rentan cemburu", "A1", "A2", "A3")),
            KelyraDeterministicKnowledgeEngine.SumberSifat("s2", listOf("Rentan cemburu", "B1", "B2", "B3")),
            KelyraDeterministicKnowledgeEngine.SumberSifat("s3", listOf("C1", "C2", "C3"))
        )
        val hasil = KelyraDeterministicKnowledgeEngine.kelompokkanBerjenjang(sumber, kuota = 3)
        assertTrue(
            "Sifat dua-sumber harus selalu ada walau kuota sempit",
            hasil.any { it.first == "Rentan cemburu" && it.second == 2 }
        )
    }

    @Test
    fun `singleton diisi bergiliran antar sumber, bukan berurutan sumber pertama duluan`() {
        // Sumber pertama sengaja dibuat GEMUK (8 singleton) seperti hariEntity pada bagan
        // uji nyata. Sebelum FASE 30, take(6) akan habis di sumber ini saja.
        val sumber = listOf(
            KelyraDeterministicKnowledgeEngine.SumberSifat(
                "gemuk", (1..8).map { "GemukSifat$it" }
            ),
            KelyraDeterministicKnowledgeEngine.SumberSifat("kurus1", listOf("KurusSifatA")),
            KelyraDeterministicKnowledgeEngine.SumberSifat("kurus2", listOf("KurusSifatB"))
        )
        val hasil = KelyraDeterministicKnowledgeEngine.kelompokkanBerjenjang(sumber, kuota = 3)
        val label = hasil.map { it.first }
        assertTrue(
            "Sumber kurus tidak boleh tersingkir total oleh sumber gemuk: $label",
            label.contains("KurusSifatA") && label.contains("KurusSifatB")
        )
    }

    @Test
    fun `kuota dihormati persis, tidak lebih tidak kurang saat data cukup`() {
        val sumber = listOf(
            KelyraDeterministicKnowledgeEngine.SumberSifat("s1", listOf("A", "B", "C", "D")),
            KelyraDeterministicKnowledgeEngine.SumberSifat("s2", listOf("E", "F", "G", "H"))
        )
        val hasil = KelyraDeterministicKnowledgeEngine.kelompokkanBerjenjang(sumber, kuota = 6)
        assertEquals(6, hasil.size)
    }

    // ======================= temukanPasanganBerlawanan =======================

    @Test
    fun `pasangan berlawanan hanya diterbitkan bila kedua sisi dari sumber berbeda`() {
        val sumberBeda = listOf(
            KelyraDeterministicKnowledgeEngine.SumberSifat("s1", listOf("lekas panas dan pemarah")),
            KelyraDeterministicKnowledgeEngine.SumberSifat("s2", listOf("cepat kembali tenang"))
        )
        val (menyalakan, memadamkan) = KelyraDeterministicKnowledgeEngine.temukanPasanganBerlawanan(sumberBeda)
        assertTrue(menyalakan.isNotEmpty())
        assertTrue(memadamkan.isNotEmpty())

        val sumberSama = listOf(
            KelyraDeterministicKnowledgeEngine.SumberSifat(
                "s1", listOf("lekas panas dan pemarah", "namun cepat kembali tenang")
            )
        )
        val (menyalakanSama, memadamkanSama) = KelyraDeterministicKnowledgeEngine.temukanPasanganBerlawanan(sumberSama)
        assertTrue(
            "Dua sisi dari SATU sumber yang sama tidak boleh diterbitkan sebagai pasangan berlawanan",
            menyalakanSama.isEmpty() && memadamkanSama.isEmpty()
        )
    }

    @Test
    fun `kata negasi membatalkan kecocokan kata kunci`() {
        val sumber = listOf(
            KelyraDeterministicKnowledgeEngine.SumberSifat("s1", listOf("tidak berani mengambil risiko")),
            KelyraDeterministicKnowledgeEngine.SumberSifat("s2", listOf("penuh keraguan"))
        )
        val (menyalakan, _) = KelyraDeterministicKnowledgeEngine.temukanPasanganBerlawanan(sumber)
        assertTrue(
            "\"tidak berani\" semestinya TIDAK cocok dengan kata kunci 'berani'",
            menyalakan.none { it.contains("tidak berani") }
        )
    }

    // ======================= Integrasi: buildDataPrimerJson =======================

    @Test
    fun `V_SIFAT_ASLI terbit untuk 1992-04-23 dengan keempat facet`() {
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
        assertTrue("V_SIFAT_ASLI tidak ditemukan di Data Primer", json.contains("\"V_SIFAT_ASLI\":"))
        val awal = json.indexOf("\"V_SIFAT_ASLI\":")
        val akhir = json.indexOf("\n  }", awal)
        val blok = json.substring(awal, akhir)
        for (facet in listOf("kentara", "tersimpan", "yang_menyalakan", "yang_memadamkan")) {
            assertTrue("Facet '$facet' tidak ada di V_SIFAT_ASLI", blok.contains("\"$facet\""))
        }
    }

    @Test
    fun `V_SIFAT_ASLI juga terbit untuk Pihak B pada bacaan dua orang`() {
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00", "1995-08-17")
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1995-08-17")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)
        assertTrue(json.contains("\"V_SIFAT_ASLI_A\":"))
        assertTrue(
            "V_SIFAT_ASLI_B tidak ditemukan -- Pihak B masih kelaparan data (pola T3 lama)",
            json.contains("\"V_SIFAT_ASLI_B\":")
        )
    }

    @Test
    fun `bug asli teratasi -- V_SIFAT_ASLI 1992-04-23 menangkap Rentan cemburu dari dua ranah`() {
        // KOREKSI: draf pertama tes ini keliru memeriksa V_AGREGAT_NEGATIF (mekanisme LAMA,
        // menggabung ~25 entitas datar) padahal kriteria "selesai bila" di rencana menunjuk
        // V_SIFAT_ASLI (mekanisme BARU, source-aware). Untuk 1992-04-23, sifatNegatif
        // hariEntity kebetulan tidak tumpang tindih entitas lain -- itu fakta struktural
        // bagan ini, bukan bug. Bukti silang-sumber yang NYATA ada di tempat lain: dari
        // bacaan langsung sebelumnya, "Rentan cemburu" muncul IDENTIK di V_RANAH_2 dan
        // V_RANAH_3 -- persis kasus yang harus tertangkap kelompokkanBerjenjang().
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
        val awal = json.indexOf("\"V_SIFAT_ASLI\":")
        val akhirBlok = json.indexOf("\n  }", awal)
        val blok = json.substring(awal, akhirBlok)
        val awalTersimpan = blok.indexOf("\"tersimpan\":")
        val akhirTersimpan = blok.indexOf("],", awalTersimpan).let { if (it < 0) blok.indexOf("]", awalTersimpan) else it }
        val blokTersimpan = blok.substring(awalTersimpan, akhirTersimpan)
        assertTrue(
            "\"Rentan cemburu\" (muncul di V_RANAH_2 dan V_RANAH_3 pada tanggal ini) " +
                "semestinya tertangkap dengan dari>=2 di V_SIFAT_ASLI.tersimpan. Isi: $blokTersimpan",
            Regex("\"sifat\":\\s*\"Rentan cemburu\",\\s*\"dari\":\\s*2").containsMatchIn(blokTersimpan)
        )
    }

    // ======================= Regresi =======================

    @Test
    fun `Data Primer dengan V_SIFAT_ASLI tetap bersih dari istilah terlarang`() {
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah V_SIFAT_ASLI ditambahkan: $temuan", temuan.isEmpty())
        }
    }

    @Test
    fun `V_SIFAT_ASLI tidak pernah menyebut nama sistem sumber di peta lawan kata`() {
        // Jaring pengaman langsung atas PETA_LAWAN_KATA itu sendiri, bukan cuma hasil akhir.
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28", "1995-08-17")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "14:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val awal = json.indexOf("\"V_SIFAT_ASLI\":")
            if (awal < 0) continue
            val akhir = json.indexOf("\n  }", awal)
            val blok = json.substring(awal, akhir)
            val temuan = SecrecyGuard.scan(blok)
                .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
                .filterNot { it.istilah == "kunci variabel internal" } // "V_SIFAT_ASLI" sendiri adalah kunci variabel, sengaja & dijelaskan
            assertTrue("V_SIFAT_ASLI ($tgl) bocor: ${temuan.map { it.istilah }}", temuan.isEmpty())
        }
    }
}
