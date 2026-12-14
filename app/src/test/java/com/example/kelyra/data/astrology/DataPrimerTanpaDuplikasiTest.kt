package com.example.kelyra.data.astrology

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- dua variabel berhenti membawa isi yang sama.
 *
 * DIUKUR sebelum perbaikan: `V_POROS_BATIN.arah_untung` dan
 * `V_ELEMEN_MENGUNTUNGKAN.arah_untung` identik di **120/120** bacaan -- keduanya
 * menyisipkan `careerSectorsDescription`, cuma beda awalan ("Bidang selaras:"
 * vs "Sektor harmonis:").
 *
 * Itu bukan sekadar boros. KELOMPOK 1 di prompt Tahap 2 memakai metode empat
 * lingkaran dan mengambil IRISAN antar-lingkaran; kalau dua sumbernya memuat
 * hal yang sama, irisannya tidak memilah apa pun dan `pintu_rezeki` /
 * `keahlian_bawaan` kehilangan dasarnya.
 *
 * Keputusan pemilik proyek: daftar bidang dipegang V_POROS_BATIN. Prompt ikut
 * diarahkan ulang (`LINGKAR_DIBAYAR <- V_POROS_BATIN:arah_untung`) -- kalau
 * hanya datanya yang dipindah tanpa promptnya, kelompok itu diam-diam jadi
 * null, persis pola bug yang sudah berulang di proyek ini.
 */
class DataPrimerTanpaDuplikasiTest {

    private val KE = KelyraDeterministicKnowledgeEngine

    private fun tanggalUji(n: Int): List<String> =
        (0 until n).map { java.time.LocalDate.of(1958, 6, 2).plusDays(101L * it).toString() }

    private fun arahUntung(json: String, variabel: String): String? =
        Regex("\"$variabel\": \\{[^}]*?\"arah_untung\": \"([^\"]*)\"").find(json)?.groupValues?.get(1)

    @Test
    fun `poros batin dan elemen menguntungkan tidak lagi membawa isi yang sama`() {
        var sama = 0
        val contoh = mutableListOf<String>()
        tanggalUji(120).forEach { t ->
            val j = KE.buildDataPrimerJson(primaryA = KE.extractPrimaryData(t, "", ""), primaryB = null)
            val poros = arahUntung(j, "V_POROS_BATIN")
            val elemen = arahUntung(j, "V_ELEMEN_MENGUNTUNGKAN")
            // dibandingkan SETELAH awalan dibuang -- dulu cuma awalannya yang beda
            val a = poros?.substringAfter(": ", poros)
            val b = elemen?.substringAfter(": ", elemen)
            if (a != null && a == b) {
                sama++
                if (contoh.size < 2) contoh += "$t -> $a"
            }
        }
        assertEquals("Masih identik di $sama bacaan. Contoh: $contoh", 0, sama)
    }

    @Test
    fun `daftar bidang tetap dipegang V_POROS_BATIN`() {
        val j = KE.buildDataPrimerJson(primaryA = KE.extractPrimaryData("1992-04-23", "", ""), primaryB = null)
        val poros = arahUntung(j, "V_POROS_BATIN")
        assertTrue("V_POROS_BATIN kehilangan daftar bidangnya", poros?.startsWith("Bidang selaras:") == true)
        assertTrue("Daftar bidangnya kosong", (poros?.length ?: 0) > 25)
    }

    @Test
    fun `elemen menguntungkan kini menjawab DALAM KEADAAN APA, bukan DI BIDANG APA`() {
        val j = KE.buildDataPrimerJson(primaryA = KE.extractPrimaryData("1992-04-23", "", ""), primaryB = null)
        val elemen = arahUntung(j, "V_ELEMEN_MENGUNTUNGKAN")
        assertTrue("Masih memakai awalan sektor", elemen?.startsWith("Sektor harmonis:") != true)
        assertTrue("Tidak menyebut kondisi kemajuan", elemen?.contains("Kemajuan") == true)
    }

    @Test
    fun `lima daya utama punya kalimat keadaannya sendiri`() {
        val hasil = listOf("Kayu", "Api", "Tanah", "Logam", "Air").map { PetaPerilaku.frasaUntungElemen(it) }
        assertEquals("Ada daya yang berbagi kalimat yang sama", 5, hasil.distinct().size)
        assertTrue("Daya tak dikenal harus tetap dapat kalimat", PetaPerilaku.frasaUntungElemen(null).isNotBlank())
    }

    @Test
    fun `prompt ikut diarahkan ulang -- LINGKAR_DIBAYAR mengikuti daftar bidang`() {
        val f = java.io.File("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
            .let { if (it.exists()) it else java.io.File("app/" + it.path) }
        val s = f.readText()
        assertTrue(
            "LINGKAR_DIBAYAR masih menunjuk variabel yang tak lagi memegang daftar bidang",
            s.contains("LINGKAR_DIBAYAR <- V_POROS_BATIN:arah_untung")
        )
        assertTrue(
            "cara_ia_terlihat_luar masih disuapi daftar bidang industri",
            s.contains("cara_ia_terlihat_luar -> WAJIB[V_RANAH_1:")
        )
        assertNotEquals(
            "Aturan lama masih ada -- dua versi aturan hidup bersamaan",
            true, s.contains("LINGKAR_DIBAYAR <- V_ELEMEN_MENGUNTUNGKAN:arah_untung")
        )
    }
}
