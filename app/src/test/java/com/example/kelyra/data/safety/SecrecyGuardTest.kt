package com.example.kelyra.data.safety

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 0.3 — uji [SecrecyGuard].
 *
 * Dua sisi yang sama pentingnya:
 *  1. KEBOCORAN NYATA tertangkap — memakai potongan string yang benar-benar ada di pipa data
 *     saat ini, bukan contoh karangan.
 *  2. NASKAH WAJAR TIDAK tertuduh — memakai potongan naskah yang benar-benar dihasilkan
 *     generator saat ini. Pemindai yang galak pada "air mata" akan melumpuhkan seluruh alur,
 *     jadi sisi ini justru yang paling menentukan apakah alat ini layak dipasang di FASE 6.
 */
class SecrecyGuardTest {

    // =================================================================================
    // 1. KEBOCORAN NYATA — string ini benar-benar ada di buildDataPrimerJson / fallback
    // =================================================================================

    @Test
    fun `istilah day master tertangkap`() {
        val bocor = "Day Master: Ji (Tanah Yin) - Arketipe: Lembah Subur Pengasuh"
        assertFalse(SecrecyGuard.bersih(bocor))
        assertTrue(SecrecyGuard.istilahBocor(bocor).contains("day master"))
    }

    @Test
    fun `pilar tahun dan shio tertangkap`() {
        val bocor = "Pilar Tahun: Ren Shen (Shio Monyet)"
        val istilah = SecrecyGuard.istilahBocor(bocor)
        assertFalse(SecrecyGuard.bersih(bocor))
        assertTrue(istilah.contains("pilar tahun/bulan/hari/jam"))
        assertTrue(istilah.contains("shio <hewan>"))
    }

    @Test
    fun `istana pasangan dan naungan hewan tertangkap`() {
        val bocor = "Istana Pasangan bernanung di Si (Ular), mencerminkan relasi yang harmonis."
        assertFalse(SecrecyGuard.bersih(bocor))
        assertTrue(SecrecyGuard.istilahBocor(bocor).contains("istana pasangan"))
    }

    @Test
    fun `hari dan pasaran serta neptu tertangkap`() {
        val bocor = "- Dino & Pasaran A: Kamis Pahing (Neptu 17)"
        val istilah = SecrecyGuard.istilahBocor(bocor)
        assertFalse(SecrecyGuard.bersih(bocor))
        assertTrue(istilah.contains("pahing"))
        assertTrue(istilah.contains("neptu"))
        assertTrue(istilah.contains("hari + pasaran"))
    }

    @Test
    fun `nama pamor di pantulanUtuh tertangkap`() {
        // Persis kalimat yang masih ada di generateMbahAruna hari ini — satu-satunya
        // kebocoran yang benar-benar sampai ke layar pengguna. Ditutup di FASE 6.3.
        val bocor = "Sukma Lembah Subur Pengasuh yang membawa berkah Satria Wirang, " +
            "terpanggil menjadi mercusuar yang teduh."
        assertFalse(SecrecyGuard.bersih(bocor))
        assertTrue(SecrecyGuard.istilahBocor(bocor).contains("satria wirang"))
    }

    @Test
    fun `sisa bagi dan nama hitungan jodoh tertangkap`() {
        val bocor = "Sisa Bagi 7: Tunggak Semi | Sisa Bagi 5: Lumbung"
        val istilah = SecrecyGuard.istilahBocor(bocor)
        assertTrue(istilah.contains("sisa bagi"))
        assertTrue(istilah.contains("tunggak semi"))
    }

    @Test
    fun `kunci variabel internal dan penanda meta tertangkap`() {
        assertFalse(SecrecyGuard.bersih("""{"V_POROS_BATIN_A": {"aturan": null}}"""))
        assertFalse(SecrecyGuard.bersih("""kesimpulan pihak_a dari DATA_SEKUNDER"""))
        assertTrue(
            SecrecyGuard.istilahBocor("""{"V_KEKUATAN_POROS": 1}""")
                .contains("kunci variabel internal")
        )
    }

    @Test
    fun `elemen disebut bersama nama unsur tertangkap`() {
        assertFalse(SecrecyGuard.bersih("Elemen Wu Xing: Tanah (Stabilitas & Amanah)"))
        assertFalse(SecrecyGuard.bersih("unsur air yang mengalir bebas"))
    }

    @Test
    fun `nama wuku yang khas tertangkap`() {
        assertFalse(SecrecyGuard.bersih("Kau lahir dalam putaran Kuruwelut."))
        assertFalse(SecrecyGuard.bersih("naungan Watugunung"))
    }

    // =================================================================================
    // 2. NASKAH WAJAR — potongan asli dari generator saat ini, wajib LOLOS
    // =================================================================================

    @Test
    fun `naskah asli generator tidak dianggap bocor`() {
        val naskahAsli = listOf(
            "Kau kerap menjadi tempat bersandar orang lain, namun membeku saat giliran dirimu yang butuh ditopang.",
            "Memilih menelan ganjalan rasa daripada menyulut gesekan di ruang publik.",
            "Duduklah bersila sejenak, anak muda. Basuh wajahmu dengan hening sebelum menatap cermin ini.",
            "Cermin ini tidak memperlihatkan keelokan parasmu, melainkan tiga keretakan batin yang kau sembunyikan.",
            "Ingatlah, meluruhkan beban bukan berarti kau kalah, melainkan memberi ruang bagi sukmamu untuk bernapas kembali.",
            "Bicaralah sejuk bagai air mawar, urai benang kusut tanpa menyalahkan siapa pun.",
            "Jangan menjadi lilin yang menerangi ruang sekitar tetapi leleh hancur oleh apinya sendiri.",
            "Sangat rapat menjaga ruang privat; hanya segelintir orang yang diizinkan masuk.",
            "Katakan 'belum bisa' tanpa menyertakan alasan yang berbelit-belit.",
            "Duduk hening menghadap timur saat fajar, bernapas tanpa memikirkan tugas hari ini."
        )
        naskahAsli.forEach { teks ->
            assertTrue(
                "Naskah wajar salah dituduh bocor: \"$teks\" -> ${SecrecyGuard.istilahBocor(teks)}",
                SecrecyGuard.bersih(teks)
            )
        }
    }

    @Test
    fun `frasa wajar berunsur kata umum tidak dianggap temuan`() {
        // Inti pertahanan terhadap positif palsu. "air"/"tanah"/"api" adalah kata Indonesia
        // biasa; kalau pemindai galak di sini, seluruh naskah sastrawi akan tertolak.
        val frasaWajar = listOf(
            "Air matanya jatuh tanpa suara.",
            "Cintanya pada tanah air tak pernah surut.",
            "Api semangatnya belum padam.",
            "Ia menapak tanah, tidak melayang oleh pujian.",
            "Pilar utama hidupmu adalah kesetiaan pada janji.",
            "Ada unsur kejutan yang belum kau perhitungkan.",
            "Hatimu jernih bagai air tenang di pagi hari.",
            "Mata air kepercayaan itu bisa kering kalau tak dijaga.",
            // Klitik kepemilikan menempel langsung pada kata bendanya. Bentuk inilah yang
            // dulu lolos dan membuat "air" tertuduh bocor.
            "Tanah airnya jauh di seberang lautan.",
            "Mata airku sudah lama mengering.",
            "Pilar utamanya adalah kesabaran, bukan kecepatan."
        )
        frasaWajar.forEach { teks ->
            assertEquals(
                "Frasa wajar menghasilkan temuan: \"$teks\"",
                emptyList<SecrecyGuard.Temuan>(),
                SecrecyGuard.scan(teks)
            )
        }
    }

    @Test
    fun `kata yang paling umum tidak pernah memicu pola yin yang`() {
        // "yang" adalah kata paling sering dalam bahasa Indonesia. Pola kutub hanya boleh
        // menangkap bentuk teknisnya, bukan pemakaian sehari-hari.
        val teks = "Sesuatu yang kau jaga diam-diam adalah hal yang paling menguras tenagamu."
        assertTrue(SecrecyGuard.bersih(teks))
        assertEquals(emptyList<SecrecyGuard.Temuan>(), SecrecyGuard.scan(teks))
    }

    @Test
    fun `kata umum berimbuhan tidak tertangkap karena batas kata`() {
        // "apinya", "tetapi", "mengudara" mengandung potongan istilah tapi bukan istilahnya.
        listOf(
            "Bara apinya menyala pelan.",
            "Ia berusaha, tetapi ragu di saat terakhir.",
            "Namanya melambung, kabarnya mengudara ke mana-mana.",
            "Ponsel itu berdering tengah malam."
        ).forEach { teks ->
            assertTrue(
                "Salah tangkap pada kata berimbuhan: \"$teks\" -> ${SecrecyGuard.scan(teks)}",
                SecrecyGuard.bersih(teks)
            )
        }
    }

    // =================================================================================
    // 3. PERILAKU DASAR
    // =================================================================================

    @Test
    fun `teks kosong atau null selalu bersih`() {
        assertTrue(SecrecyGuard.bersih(null))
        assertTrue(SecrecyGuard.bersih(""))
        assertTrue(SecrecyGuard.bersih("   "))
        assertEquals(emptyList<SecrecyGuard.Temuan>(), SecrecyGuard.scan(null))
    }

    @Test
    fun `temuan keras muncul lebih dulu daripada lunak`() {
        val campuran = "Neptu 17 menuntunmu pada pilar hidup yang kokoh."
        val temuan = SecrecyGuard.scan(campuran)
        assertTrue(temuan.isNotEmpty())
        assertEquals(SecrecyGuard.Tingkat.KERAS, temuan.first().tingkat)
    }

    @Test
    fun `temuan lunak tidak memblokir`() {
        // "elemen" sendirian (tanpa nama unsur di belakangnya) hanya dicatat, tidak memblokir.
        val teks = "Ada elemen yang belum kau perhitungkan dalam rencanamu."
        assertTrue(SecrecyGuard.bersih(teks))
        assertTrue(SecrecyGuard.scan(teks).any { it.tingkat == SecrecyGuard.Tingkat.LUNAK })
    }

    @Test
    fun `scanSemua menggabungkan temuan dari banyak potongan`() {
        val temuan = SecrecyGuard.scanSemua(
            "Naskah ini bersih dan wajar.",
            null,
            "Day Master: Geng",
            "Kalimat penutup yang tenang."
        )
        assertTrue(temuan.any { it.tingkat == SecrecyGuard.Tingkat.KERAS })
    }

    @Test
    fun `kutipan temuan memuat konteks di sekitarnya`() {
        val teks = "Setelah menimbang lama, kau menemukan bahwa neptu itu menentukan arah langkahmu."
        val temuan = SecrecyGuard.scan(teks).first { it.tingkat == SecrecyGuard.Tingkat.KERAS }
        assertTrue(temuan.kutipan.contains("neptu"))
        assertTrue(temuan.kutipan.length > "neptu".length)
    }
}
