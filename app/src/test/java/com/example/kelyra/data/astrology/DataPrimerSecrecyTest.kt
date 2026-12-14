package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 4/6 — memverifikasi bahwa `DATA_PRIMER` yang benar-benar dikirim ke Gemini (lewat
 * [KelyraDeterministicKnowledgeEngine.buildDataPrimerJson]) tidak lagi memuat istilah metode
 * (Day Master, nama batang/cabang/shio, Weton, Pahing, dsb) untuk rentang tanggal lahir yang
 * mewakili seluruh kombinasi Day Master (10 batang) dan pasaran (5 hari pasaran).
 *
 * Ini bukan tes terhadap keluaran AI (yang tidak bisa dijalankan tanpa API key) — ini tes
 * terhadap INPUT yang dikirim ke AI. Kalau input sudah bersih, AI tidak punya bahan untuk
 * membocorkannya lewat panggilan JSON tersebut, terlepas dari seberapa taat model pada
 * larangan di system prompt.
 */
class DataPrimerSecrecyTest {

    // Sepuluh tanggal berturut-turut menyapu seluruh 10 Day Master (siklus batang = 10 hari
    // Julian) dan pasaran (siklus 5 hari) sekaligus, plus 23 April 1992 (Kamis Pahing, sudah
    // diverifikasi silang manual sesi sebelumnya) dan satu tanggal dengan jam lahir terisi.
    private val tanggalUji = listOf(
        "1990-01-01" to "",
        "1990-01-02" to "",
        "1990-01-03" to "",
        "1990-01-04" to "",
        "1990-01-05" to "",
        "1990-01-06" to "",
        "1990-01-07" to "",
        "1990-01-08" to "",
        "1990-01-09" to "",
        "1990-01-10" to "",
        "1992-04-23" to "02:00",
        "2000-12-31" to "23:30",
        "2015-06-15" to "14:00"
    )

    @Test
    fun `data primer satu orang bersih dari istilah metode untuk seluruh siklus day master`() {
        for ((tanggal, jam) in tanggalUji) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tanggal, jam)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)

            // DATA_PRIMER adalah payload JSON internal server->Gemini, bukan teks yang pernah
            // dibaca pengguna — kuncinya SELALU berbentuk "V_xxx" by design (mis. sekarang
            // "V_LINGKAR_HARI_A"), jadi pola "kunci variabel internal" pasti selalu menyala di
            // sini dan bukan itu yang dites. Yang dites: TIDAK ADA LAGI istilah lama yang
            // pernah bocor (Day Master, Pilar Tahun/Shio, weton/pahing/pancasuda/wuku sebagai
            // KATA, dst) — persis kriteria "selesai" TAHAP II di rencana. Kebocoran nama kunci
            // ke NASKAH yang dibaca pengguna diuji terpisah lewat SorotanKartu/naskah (TAHAP
            // III+), bukan di sini.
            val temuan = SecrecyGuard.istilahBocor(json)
                .filterNot { it == "kunci variabel internal" }
            assertTrue(
                "Data Primer ($tanggal, jam=$jam) masih bocor: $temuan\n$json",
                temuan.isEmpty()
            )
        }
    }

    @Test
    fun `data primer dua orang bersih termasuk variabel silang`() {
        val pasangan = listOf(
            Triple("1992-04-23", "02:00", "1995-08-17"),
            Triple("1988-11-11", "", "1990-05-05"),
            Triple("2001-02-28", "09:00", "1999-07-07")
        )
        for ((tglA, jamA, tglB) in pasangan) {
            val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, jamA, tglB)
            val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

            // DATA_PRIMER adalah payload JSON internal server->Gemini, bukan teks yang pernah
            // dibaca pengguna — kuncinya SELALU berbentuk "V_xxx" by design (mis. sekarang
            // "V_LINGKAR_HARI_A"), jadi pola "kunci variabel internal" pasti selalu menyala di
            // sini dan bukan itu yang dites. Yang dites: TIDAK ADA LAGI istilah lama yang
            // pernah bocor (Day Master, Pilar Tahun/Shio, weton/pahing/pancasuda/wuku sebagai
            // KATA, dst) — persis kriteria "selesai" TAHAP II di rencana. Kebocoran nama kunci
            // ke NASKAH yang dibaca pengguna diuji terpisah lewat SorotanKartu/naskah (TAHAP
            // III+), bukan di sini.
            val temuan = SecrecyGuard.istilahBocor(json)
                .filterNot { it == "kunci variabel internal" }
            assertTrue(
                "Data Primer dua orang ($tglA + $tglB) masih bocor: $temuan\n$json",
                temuan.isEmpty()
            )
            // Kaidah keadilan 1:1 tidak diuji di sini (itu urusan FASE 14) — cukup pastikan
            // kunci variabel _A dan _B sama-sama ada, sebagai jaring pengaman dini.
            assertTrue(json.contains("V_POROS_BATIN_A"))
            assertTrue(json.contains("V_POROS_BATIN_B"))
        }
    }

    @Test
    fun `PetaPerilaku frasaPorosDiri mencakup seluruh sepuluh day master tanpa bocor`() {
        val stemSemua = listOf("Jia", "Yi", "Bing", "Ding", "Wu", "Ji", "Geng", "Xin", "Ren", "Gui")
        for (stem in stemSemua) {
            val frasa = PetaPerilaku.frasaPorosDiri(stem)
            assertTrue(
                "frasaPorosDiri(\"$stem\") bocor: ${SecrecyGuard.istilahBocor(frasa)} -> \"$frasa\"",
                SecrecyGuard.bersih(frasa)
            )
        }
        // stem tak dikenal / null wajib tetap aman (fallback)
        assertTrue(SecrecyGuard.bersih(PetaPerilaku.frasaPorosDiri(null)))
        assertTrue(SecrecyGuard.bersih(PetaPerilaku.frasaPorosDiri("tidak-dikenal")))
    }

    @Test
    fun `PetaPerilaku frasaElemenMenguntungkan tidak pernah menyebut nama elemen`() {
        val hasil = PetaPerilaku.frasaElemenMenguntungkan(listOf("Kayu", "Api", "Tanah", "Logam", "Air"))
        assertTrue(hasil.size == 5)
        hasil.forEach { frasa ->
            assertTrue(
                "frasaElemenMenguntungkan bocor pada \"$frasa\": ${SecrecyGuard.istilahBocor(frasa)}",
                SecrecyGuard.bersih(frasa)
            )
        }
    }
}
