package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.LakuHarian
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- `laku_harian`, satu kebiasaan kecil per host.
 *
 * Menggantikan ritual ad-hoc yang bentuknya berbeda-beda tiap host: `laku_merajut`
 * menaruh WAKTU di slot `caranya`, `menenun_ulang` punya `kapan` tapi tanpa cara,
 * `naskah_satu_halaman`/`naskah_siap_pakai` sebenarnya DOKUMEN bukan kebiasaan,
 * dan saudagar tidak punya ritual sama sekali.
 *
 * Yang paling dijaga di sini adalah ANTI-NORAK. Permintaan eksplisit pemilik
 * proyek: laku ini tidak boleh terkesan norak, "apalagi versi bahasa Inggrisnya".
 * Kiasan Nusantara yang berwibawa dalam bahasa Indonesia berubah jadi murahan
 * begitu diterjemahkan kata per kata jadi "The X Ritual".
 */
class LakuHarianTest {

    private fun dukun(id: String, host: String, butuhTarget: Boolean = true) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = butuhTarget
    )

    /** Enam host non-cermin. Cermin sengaja TIDAK ikut: `laku_fajar` miliknya sudah
     *  punya bentuk pemicu+cara+tanda sejak awal, dan jadi acuan bentuk ini. */
    private fun lakuUntuk(hostId: String): LakuHarian? {
        val d = dukun(hostId, hostId, butuhTarget = hostId != "saudagar")
        val r = KelyraAIEngine.generateReading(d, "1992-04-23", "1995-08-17", "perempuan", "", "id", "")
        return when (hostId) {
            "comblang" -> r.bomiBody?.lakuHarian
            "sinyal" -> r.hoshiBody?.lakuHarian
            "tabib" -> r.zahraBody?.lakuHarian
            "pimpinan" -> r.amanziBody?.lakuHarian
            "saudagar" -> r.siriusBody?.lakuHarian
            "empu" -> r.lianBody?.lakuHarian
            else -> null
        }
    }

    private val enamHost = listOf("comblang", "sinyal", "tabib", "pimpinan", "saudagar", "empu")

    private fun sumber(rel: String): String {
        val kandidat = listOf(File(rel), File("app/$rel"), File("../$rel"))
        return (kandidat.firstOrNull { it.exists() }
            ?: throw AssertionError("Tak ditemukan: ${kandidat.map { it.path }}")).readText()
    }

    // ===================== Terisi di jalur luring =====================

    @Test
    fun `keenam host mengisi seluruh slot laku harian saat fallback aktif`() {
        enamHost.forEach { id ->
            val l = lakuUntuk(id) ?: throw AssertionError("'$id': lakuHarian null di fallback")
            listOf(
                "nama" to l.nama, "pemicu" to l.pemicu, "laku_dua_menit" to l.lakuDuaMenit,
                "laku_penuh" to l.lakuPenuh, "tanda" to l.tanda, "kalau_terlewat" to l.kalauTerlewat
            ).forEach { (slot, isi) ->
                assertTrue("'$id': slot '$slot' kosong", isi.isNotBlank())
            }
        }
    }

    // ===================== Anti-norak =====================

    @Test
    fun `nama laku menyebut perbuatannya, bukan kiasan yang dibesar-besarkan`() {
        // Kata-kata yang membuat tindakan kecil terdengar seperti upacara. Jarak antara
        // kemegahan nama dan kesederhanaan tindakan itulah yang bikin memalukan dibaca
        // ulang seminggu kemudian -- dan pembaca yang merasa dibodohi tidak kembali.
        val terlarang = listOf(
            "ritual", "upacara", "sakral", "agung", "suci", "mantra", "rapalan",
            "pusaka", "azimat", "jimat", "semedi", "bertapa"
        )
        enamHost.forEach { id ->
            val nama = lakuUntuk(id)!!.nama
            val kecil = nama.lowercase()
            terlarang.forEach {
                assertFalse("'$id': nama laku '$nama' memakai kata megah '$it'", kecil.contains(it))
            }
            assertTrue(
                "'$id': nama laku '$nama' terlalu panjang -- nama laku menyebut perbuatan, bukan kalimat",
                nama.trim().split(Regex("\\s+")).size <= 6
            )
        }
    }

    @Test
    fun `pemicu ditempelkan pada rutinitas yang sudah berjalan, bukan pada jam`() {
        val penanda = listOf("setelah", "saat", "begitu", "sebelum")
        enamHost.forEach { id ->
            val p = lakuUntuk(id)!!.pemicu.lowercase()
            assertTrue(
                "'$id': pemicu '$p' tidak menempel pada rutinitas -- jam menuntut ingatan, " +
                    "rutinitas sudah berjalan sendiri",
                penanda.any { p.contains(it) }
            )
            assertFalse("'$id': pemicu memakai jam dinding", Regex("""\d{1,2}[.:]\d{2}""").containsMatchIn(p))
        }
    }

    @Test
    fun `kalau terlewat memberi izin bolong sekali dan melarang dua kali berturut`() {
        enamHost.forEach { id ->
            val t = lakuUntuk(id)!!.kalauTerlewat.lowercase()
            assertTrue("'$id': aturan pulih tidak menyebut 'dua'", t.contains("dua"))
        }
    }

    // ===================== Aturan hidup di prompt =====================

    @Test
    fun `aturan laku harian ada di MASTER_SYSTEM_PROMPT sehingga diwarisi ketujuh host`() {
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        assertTrue("Seksi ATURAN LAKU HARIAN hilang", s.contains("ATURAN LAKU HARIAN"))
        val master = s.substringAfter("const val MASTER_SYSTEM_PROMPT = \"\"\"")
            .substringBefore("const val MASTER_SYSTEM_PROMPT_TAHAP2")
        assertTrue(
            "ATURAN LAKU HARIAN tidak berada di MASTER_SYSTEM_PROMPT -- host lain tak mewarisinya",
            master.contains("ATURAN LAKU HARIAN")
        )
    }

    @Test
    fun `aturan bahasa Inggris-bukan-terjemahan-harfiah tercantum eksplisit`() {
        // Ini permintaan eksplisit pemilik proyek dan aturan paling mudah luntur saat
        // prompt disunting ulang -- dikunci supaya tidak diam-diam hilang.
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        val blok = s.substringAfter("ATURAN LAKU HARIAN").substringBefore("ATURAN KHUSUS UNTUK KARAKTER 2 INPUT")
        assertTrue("Larangan terjemahan harfiah hilang", blok.contains("BUKAN TERJEMAHAN HARFIAH"))
        assertTrue(
            "Contoh pola terlarang (The X Practice/Ritual/Rite/Way) hilang",
            blok.contains("The X Practice/Ritual/Rite/Way")
        )
        assertTrue("Contoh BENAR bahasa Inggris hilang", blok.contains("the ten-minute wait"))
    }

    @Test
    fun `laku wajib bisa dijalankan sendirian -- tidak menggantung pada orang lain`() {
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        val blok = s.substringAfter("ATURAN LAKU HARIAN").substringBefore("ATURAN KHUSUS UNTUK KARAKTER 2 INPUT")
        assertTrue(
            "Aturan 'bisa dijalankan sendirian' hilang -- laku yang butuh pasangan ikut serta " +
                "membuat pembaca merasa gagal atas hal yang bukan kendalinya",
            blok.contains("DIJALANKAN SENDIRIAN")
        )
    }

    // ===================== Enam titik sentuh =====================

    @Test
    fun `skema laku_harian ada di keenam blok prompt host, dan TIDAK di cermin`() {
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        assertTrue(
            "Skema laku_harian harus muncul 6x (satu per host non-cermin)",
            Regex("\"laku_harian\": \\{").findAll(s).count() == 6
        )
    }

    @Test
    fun `dirender di UI dan dicetak di manuskrip untuk keenam host`() {
        val views = sumber("src/main/java/com/example/kelyra/ui/components/Stage3HostResultViews.kt")
        enamHost.forEach {
            assertTrue(
                "'$it': LakuHarianCard tidak dirender -- field terisi tapi tak pernah tampil",
                views.contains("LakuHarianCard(dukunId = \"$it\", laku = body.lakuHarian)")
            )
        }
        val manuskrip = sumber("src/main/java/com/example/kelyra/data/model/ReadingManuscriptFormatter.kt")
        assertTrue(
            "appendLakuHarian harus dipanggil 6x di manuskrip",
            Regex("appendLakuHarian\\(b\\.lakuHarian\\)").findAll(manuskrip).count() == 6
        )
    }
}
