package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 13 — "Tes: dua tanggal lahir berbeda -> V_FAKTOR_DOMINAN harus berbeda" (kriteria
 * eksplisit dari rencana), plus dua kaidah lain yang ditutup fase ini: `cakrawala_batin`
 * (K2) dan `gaya_kelekatan` (K3) tidak lagi mati permanen untuk semua/sebagian pengguna.
 */
class Fase13BerhentiMematokTest {

    /** Mengambil isi objek satu variabel dari JSON Data Primer, mentah (belum diparse). */
    private fun blokVariabel(json: String, nama: String): String {
        val awal = json.indexOf("\"$nama\": {")
        if (awal < 0) return ""
        val akhirBlok = json.indexOf("\n  }", awal)
        return if (akhirBlok < 0) "" else json.substring(awal, akhirBlok)
    }

    @Test
    fun `V_FAKTOR_DOMINAN berbeda untuk dua tanggal lahir dengan poros berbeda`() {
        // Dua tanggal dengan Day Master (poros) yang berbeda -- sebelum FASE 13, keduanya
        // akan menghasilkan "OUTPUT" persis sama karena dipatok, terlepas dari bagannya.
        val jsonA = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23")
        )
        val jsonB = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1990-01-01")
        )

        val faktorA = blokVariabel(jsonA, "V_FAKTOR_DOMINAN")
        val faktorB = blokVariabel(jsonB, "V_FAKTOR_DOMINAN")

        assertTrue("Blok V_FAKTOR_DOMINAN tanggal A kosong", faktorA.isNotBlank())
        assertTrue("Blok V_FAKTOR_DOMINAN tanggal B kosong", faktorB.isNotBlank())
        assertNotEquals(
            "V_FAKTOR_DOMINAN identik untuk dua bagan berbeda -- Ten Gods masih dipatok, " +
                "bukan dihitung dari bagan masing-masing orang",
            faktorA,
            faktorB
        )
    }

    @Test
    fun `sapuan tanggal menghasilkan lebih dari satu faktor dominan berbeda`() {
        // Kalau semua tanggal tetap jatuh ke faktor yang sama, klasifikasiFaktor() punya bug
        // sistematis (mis. arah siklus salah) walau sudah tidak dipatok literal.
        val tanggalUji = listOf(
            "1990-01-01", "1990-01-03", "1990-01-05", "1990-01-07", "1990-01-09",
            "1992-04-23", "1988-11-11", "2001-02-28", "1999-07-07", "1985-12-25"
        )
        val faktorDitemukan = tanggalUji.map { tgl ->
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            )
            blokVariabel(json, "V_FAKTOR_DOMINAN")
        }.toSet()

        assertTrue(
            "Sapuan 10 tanggal berbeda hanya menghasilkan ${faktorDitemukan.size} varian " +
                "V_FAKTOR_DOMINAN -- kemungkinan klasifikasiFaktor() punya bug sistematis",
            faktorDitemukan.size > 1
        )
    }

    @Test
    fun `V_ELEMEN_MENGUNTUNGKAN aturan tidak lagi null -- cakrawala_batin bisa hidup`() {
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11")) {
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            )
            val blok = blokVariabel(json, "V_ELEMEN_MENGUNTUNGKAN")
            assertTrue(
                "V_ELEMEN_MENGUNTUNGKAN.aturan masih null untuk $tgl -- cakrawala_batin (K2) " +
                    "masih akan mati permanen karena itu satu-satunya facet WAJIB-nya",
                blok.contains("\"aturan\": \"") // bukan "aturan\": null
            )
        }
    }

    @Test
    fun `V_RUANG_PASANGAN kini terkirim juga pada bacaan satu orang`() {
        // Sebelum FASE 13, variabel ini HANYA muncul pada bacaan dua orang -- gaya_kelekatan
        // (K3, WAJIB[V_RUANG_PASANGAN, ...]) selalu null di Aruna & Sirius (host 1 input).
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23")
        )
        assertTrue(
            "\"dua_orang\": false" in json || "\"dua_orang\":false" in json
        )
        assertTrue(
            "V_RUANG_PASANGAN tidak ditemukan pada bacaan satu orang",
            json.contains("\"V_RUANG_PASANGAN\":")
        )
    }

    @Test
    fun `seluruh perubahan FASE 13 tetap bersih dari istilah terlarang`() {
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah FASE 13: $temuan", temuan.isEmpty())
        }
    }
}
