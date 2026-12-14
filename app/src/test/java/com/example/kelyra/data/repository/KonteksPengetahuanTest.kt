package com.example.kelyra.data.repository

import com.example.kelyra.data.model.KnowledgeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-03 — audit "cari bug dan error yg masih tersisa, periksa semua
 * field" menemukan katalog `KnowledgeUnit` (Basis Pengetahuan, CRUD penuh lewat
 * dashboard web & Android) tidak pernah dibaca mesin AI sama sekali — fitur CRUD-nya
 * murni kosmetik. Diperbaiki dengan menyambungkannya sebagai konteks tambahan ke
 * Tahap 3 lewat [KelyraAIEngine.blokReferensiPengetahuan] +
 * [KelyraAIEngine.KonteksPengetahuan]. Lihat doc comment lengkap di
 * `KelyraAIEngine.kt` untuk alasan kenapa Tahap 3 (bukan Tahap 2, soal cache) dan
 * batasan kerahasiaan yang dijaga.
 *
 * Cakupan tes: murni fungsi [KelyraAIEngine.blokReferensiPengetahuan] — tidak
 * menyentuh Firestore/state global [KelyraAIEngine.KonteksPengetahuan] sama sekali.
 */
class KonteksPengetahuanTest {

    private fun unit(
        id: String,
        core: String = "Isi kaidah $id.",
        priority: Int = 50,
        active: Boolean = true
    ) = KnowledgeUnit(unitId = id, tag = "Tag $id", core = core, meta = "Meta $id", priority = priority, active = active)

    @Test
    fun `daftar kosong menghasilkan string kosong, bukan blok kosong menggantung`() {
        assertEquals("", KelyraAIEngine.blokReferensiPengetahuan(emptyList()))
    }

    @Test
    fun `hanya seluruhnya nonaktif juga menghasilkan string kosong`() {
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(listOf(unit("a", active = false), unit("b", active = false)))
        assertEquals("", hasil)
    }

    @Test
    fun `kaidah aktif dengan core kosong tetap dikecualikan`() {
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(listOf(unit("a", core = ""), unit("b", core = "  ")))
        assertEquals("", hasil)
    }

    @Test
    fun `kaidah aktif dan core terisi masuk ke blok referensi`() {
        // Sengaja pakai teks contoh yang BERSIH (bukan "Ba Zi" seperti versi
        // lama) -- sejak filter SecrecyGuard.bersih() ditambahkan (susulan
        // berikutnya di sesi yang sama), contoh yang literally memuat istilah
        // terlarang akan disaring keluar, bukan lolos ke hasil. Pengujian
        // KHUSUS untuk penyaringan itu ada di tes terpisah di bawah.
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(listOf(unit("kaidah_dasar", core = "Penjelasan dasar kaidah ini.")))
        assertTrue(hasil.contains("Penjelasan dasar kaidah ini."))
        assertTrue(
            "Instruksi larangan mengutip mentah wajib ikut, bukan cuma daftar isinya",
            hasil.contains("DILARANG MUTLAK mengutip istilah mentah")
        )
    }

    @Test
    fun `diurutkan berdasar priority tertinggi lebih dulu`() {
        val units = listOf(
            unit("rendah", core = "Kaidah prioritas rendah", priority = 10),
            unit("tinggi", core = "Kaidah prioritas tinggi", priority = 90),
            unit("sedang", core = "Kaidah prioritas sedang", priority = 50)
        )
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(units)
        val posisiTinggi = hasil.indexOf("Kaidah prioritas tinggi")
        val posisiSedang = hasil.indexOf("Kaidah prioritas sedang")
        val posisiRendah = hasil.indexOf("Kaidah prioritas rendah")
        assertTrue("Prioritas tinggi wajib muncul lebih dulu dari sedang", posisiTinggi in 0 until posisiSedang)
        assertTrue("Prioritas sedang wajib muncul lebih dulu dari rendah", posisiSedang in 0 until posisiRendah)
    }

    @Test
    fun `dibatasi batasEntri, kelebihan entri prioritas rendah dibuang bukan dipotong asal`() {
        val units = (1..15).map { unit("k$it", core = "Kaidah nomor $it", priority = it) }
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(units, batasEntri = 10)
        // Prioritas tertinggi 15..6 (10 entri) yang wajib lolos; 1..5 wajib terbuang.
        // CATATAN: "Kaidah nomor 1" adalah SUBSTRING dari "Kaidah nomor 10..15" --
        // dicek dulu (ditemukan lewat menjalankan tes ini sungguhan, bukan diasumsikan
        // lolos) jebakan salah-positif yang sama seperti dicatat di memori proyek.
        // Disiasati dengan `\n` di akhir supaya "nomor 1" tidak ikut cocok pada
        // "nomor 10"/"nomor 11"/dst.
        assertTrue(hasil.contains("Kaidah nomor 15\n"))
        assertTrue(hasil.contains("Kaidah nomor 6\n"))
        assertFalse(hasil.contains("Kaidah nomor 5\n"))
        assertFalse(hasil.contains("Kaidah nomor 1\n"))
    }

    @Test
    fun `core yang sangat panjang dipotong sesuai batasKarakterPerEntri, tidak membengkakkan prompt`() {
        val panjang = "x".repeat(500)
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(listOf(unit("panjang", core = panjang)), batasKarakterPerEntri = 50)
        assertFalse(
            "Core 500 karakter wajib terpotong, bukan disalin utuh ke prompt",
            hasil.contains("x".repeat(500))
        )
        assertTrue(hasil.contains("x".repeat(50)))
    }

    @Test
    fun `retrieval sadar-kueri -- kaidah relevan dengan query menang atas kaidah berprioritas tinggi tapi tak relevan`() {
        // Susulan 2026-09-03 -- "konversi semua knowledge kedalam bentuk RAG". Diuji
        // langsung: kaidah yang KATA-KATANYA cocok dengan query WAJIB diprioritaskan
        // di atas kaidah berprioritas statis lebih tinggi tapi tidak nyambung sama
        // sekali dengan yang sedang ditanyakan.
        val units = listOf(
            unit("relevan_karier", core = "Panduan tentang arah karier dan pekerjaan.", priority = 20).let {
                it.copy(ctxTags = listOf("karier", "pekerjaan"))
            },
            unit("tidak_relevan_tapi_prioritas_tinggi", core = "Kaidah umum yang sama sekali lain topik.", priority = 90)
        )
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(units, query = "pertanyaan tentang karier saya", batasEntri = 1)
        assertTrue(
            "Kaidah yang relevan dengan kueri (karier) wajib terpilih walau prioritas " +
                "statisnya jauh lebih rendah -- retrieval, bukan lagi cuma top-priority statis",
            hasil.contains("Panduan tentang arah karier dan pekerjaan.")
        )
    }

    @Test
    fun `retrieval tanpa query jatuh balik ke urutan priority semata -- kompatibel mundur`() {
        val units = listOf(
            unit("prioritas_rendah", core = "Isi kaidah prioritas rendah.", priority = 10),
            unit("prioritas_tinggi", core = "Isi kaidah prioritas tinggi.", priority = 90)
        )
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(units, batasEntri = 1)
        assertTrue(
            "Tanpa query (string kosong bawaan), urutan wajib jatuh balik ke priority " +
                "semata -- pemanggil lama yang belum mengisi query tidak boleh berubah perilaku",
            hasil.contains("Isi kaidah prioritas tinggi.")
        )
    }

    @Test
    fun `kaidah yang bocor istilah rahasia disaring keluar walau prioritasnya tertinggi`() {
        // Susulan 2026-09-03 -- ditemukan lewat DefaultKnowledgeStoreSecrecyTest.kt:
        // ke-29 kaidah BaZi/Primbon bawaan LAMA bocor istilah KERAS besar-besaran.
        // blokReferensiPengetahuan() SEKARANG menyaringnya keluar dengan
        // SecrecyGuard.bersih() SEBELUM masuk prompt AI -- diuji langsung di sini.
        val units = listOf(
            unit("bocor", core = "Penjelasan Ba Zi dan Day Master seseorang.", priority = 99),
            unit("bersih", core = "Kaidah aman tanpa istilah sistem apa pun.", priority = 10)
        )
        val hasil = KelyraAIEngine.blokReferensiPengetahuan(units)
        assertFalse(
            "Kaidah yang bocor istilah rahasia TIDAK BOLEH ikut terkirim ke prompt AI, " +
                "walau prioritasnya jauh lebih tinggi dari kaidah bersih",
            hasil.contains("Ba Zi") || hasil.contains("Day Master")
        )
        assertTrue(
            "Kaidah bersih WAJIB tetap masuk walau prioritasnya rendah -- yang disaring " +
                "cuma yang bocor, bukan seluruh daftar ikut terbuang",
            hasil.contains("Kaidah aman tanpa istilah sistem apa pun.")
        )
    }

    @Test
    fun `KonteksPengetahuan aktif() mengembalikan daftar terbaru setelah terapkan()`() {
        val units = listOf(unit("baru", core = "Kaidah baru dari terapkan()"))
        KelyraAIEngine.KonteksPengetahuan.terapkan(units)
        assertEquals(units, KelyraAIEngine.KonteksPengetahuan.aktif())
        // kembalikan ke bawaan supaya tidak mengotori tes lain (object bersifat global)
        KelyraAIEngine.KonteksPengetahuan.terapkan(emptyList())
    }
}
