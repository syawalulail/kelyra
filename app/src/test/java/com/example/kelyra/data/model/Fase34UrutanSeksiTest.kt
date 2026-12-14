package com.example.kelyra.data.model

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 34 (TAHAP XIII) — "Rombak urutan seksi: yang menampar di depan". Sejak FASE 20-26 tiap
 * bagian baru disisipkan di AKHIR view/manuskrip, jadi naskah membuka dengan bagian generik dan
 * menyimpan yang personal (Kelompok 12 + dugaan_asal, FASE 31/33) di dasar. Fase ini menata
 * ulang urutan untuk host "cermin" secara MAKRO: Kelompok 12 -> dugaan asal -> bagian inti lama
 * -> modul TAHAP VIII/IX -> laku fajar -> penutup (pantulan utuh).
 *
 * SUPERSEDED oleh FASE 58 (TAHAP XIX): urutan makro di atas kemudian ditata ulang lagi jadi
 * busur granular per-field yang dari topik cermin sendiri (introspeksi diri) -- "Kilas Cermin"
 * (tiga retak + lapis permukaan) SEKARANG membuka naskah, mendahului Kelompok 12; "Pantulan
 * Utuh" pindah jadi penutup Babak 3 (bukan lagi penutup paling akhir naskah); "laku fajar"
 * sekarang mendahului pantulan utuh, bukan sebaliknya. Lihat komentar arsitektur lengkap di
 * Stage3HostResultViews.kt::ArunaResultView dan docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX. Tes
 * di bawah ini DIPERBARUI untuk memverifikasi urutan FASE 58 yang berlaku sekarang -- bukan lagi
 * urutan makro FASE 34 yang sudah digantikan. Ini evolusi arsitektur yang disengaja, bukan
 * regresi: syarat "tidak ada bagian yang hilang" dari FASE 34 tetap dipegang teguh di sini.
 *
 * Compose UI (`ArunaResultView`) tidak bisa diuji langsung di modul test JVM-only ini, jadi tes
 * ini menargetkan `formatFullReadingManuscript()` -- string manuskrip yang disusun dari urutan
 * `appendLine` yang SAMA persis dengan urutan blok di `ArunaResultView`.
 */
class Fase34UrutanSeksiTest {

    private fun dukunCermin() = Dukun(
        dukunId = "cermin", host = "cermin", test = "test", img = "",
        greet = "greet", ask = "ask", desc = "desc", needsTarget = false
    )

    /** ArunaBody dengan SEMUA bagian terisi, supaya seluruh section muncul di manuskrip. */
    private fun arunaBodyLengkap() = ArunaBody(
        tigaRetak = listOf(RetakItem(retak = "retak-1", penyingkapan = "singkap-1")),
        lapisPermukaan = LapisPermukaan(yangOrangLihat = "terlihat", yangKauTunjukkanDiKelompok = "ditunjukkan"),
        lapisTengah = LapisTengah(caraKauMemutus = "memutus", seberapaKauBertahan = "bertahan", diManaKauMemasangPagar = "pagar"),
        lapisKarya = LapisKarya(panggilan = "panggilan", pintuRezeki = "pintu", caraMembukanya = "cara", keahlianYangBelumKaupakai = "keahlian", hubunganmuDenganNilai = "nilai"),
        lapisDasar = LapisDasar(namaSimpul = "simpul", akarnya = "akar", putaranBerulang = "putaran", yangKaubayar = "bayar"),
        pantulanUtuh = "pantulan utuh penutup",
        lakuFajar = listOf(LakuFajarItem(laku = "laku-fajar-1", caranya = "cara", waktunya = "waktu", tandaLuruh = "tanda")),
        ambangNego = "ambang nego isi",
        duaKutub = listOf(DuaKutubItem(kutubA = "a", kutubB = "b", kondisiPemisah = "kondisi")),
        yangKosongDalamDirimu = YangKosongDalamDirimu(kapasitasYangBelumDiasah = "kapasitas", caraMeminjamnyaSementara = "pinjam"),
        empatLensa = EmpatLensa(warisan = "warisan", yangKauBangun = "bangun", siapaKauKini = "kini", yangKauTinggalkan = "tinggal"),
        risikoBilaDibiarkan = RisikoBilaDibiarkan(mekanisme = "mekanisme", ongkos = "ongkos", penghenti = "penghenti"),
        tanggaLatihan = listOf(TanggaLatihanItem(jenjang = "7 hari", laku = "laku", tandaBerhasil = "tanda")),
        tandaKauMundur = listOf("tanda mundur 1"),
        tingkatKeyakinan = listOf(LencanaKeyakinanItem(bagian = "bagian", tingkat = "kuat")),
        cerminPertanyaan = listOf("pertanyaan cermin 1"),
        watakKesehariaan = "watak keseharian isi",
        sifatYangDisimpan = "sifat yang disimpan isi",
        caraKauMeletup = CaraKauMeletup(sisiMenyalakan = "menyala", sisiMemadamkan = "padam", kondisiPemisah = "kondisi meletup"),
        nasihatMeletup = "nasihat meletup isi",
        dugaanAsal = DugaanAsal(
            sifatYangDitelusuri = "Rentan cemburu",
            pembuka = "Maafkan bila Mbah keliru.",
            rumah = listOf(
                RumahAsalItem(gambaran = "rumah A", yangKauPelajariDiSana = "pelajaran A"),
                RumahAsalItem(gambaran = "rumah B", yangKauPelajariDiSana = "pelajaran B")
            ),
            penutup = "Kau sendiri tahu yang mana rumahmu.",
            yangBisaKauLakukanSekarang = "langkah konkret"
        )
    )

    private fun manuskripCermin(): String = formatFullReadingManuscript(
        dukun = dukunCermin(),
        result = ReadingResult(title = "Judul", summary = "Ringkasan", arunaBody = arunaBodyLengkap())
    )

    @Test
    fun `Kilas Cermin (tiga retak, lapis permukaan) membuka naskah, sebelum Kelompok 12`() {
        // FASE 58: dibalik dari urutan makro FASE 34 -- hook pembuka sekarang tiga retak +
        // lapis permukaan (Babak 1), bukan watak keseharian.
        val naskah = manuskripCermin()
        val posisiTigaRetak = naskah.indexOf("TIGA RETAK CERMIN")
        val posisiWatak = naskah.indexOf("WATAK KESEHARIAN")
        assertTrue("TIGA RETAK CERMIN tidak ditemukan", posisiTigaRetak >= 0)
        assertTrue("WATAK KESEHARIAN tidak ditemukan", posisiWatak >= 0)
        assertTrue(
            "Kilas Cermin (tiga retak) semestinya membuka naskah, SEBELUM Kelompok 12 " +
                "(watak keseharian) -- busur FASE 58, bukan lagi urutan makro FASE 34",
            posisiTigaRetak < posisiWatak
        )
    }

    @Test
    fun `dugaan asal menutup Babak 2, sesudah Kelompok 12 dan sebelum lapisan lebih dalam`() {
        val naskah = manuskripCermin()
        val posisiNasihatMeletup = naskah.indexOf("NASIHAT MELETUP")
        val posisiDugaanAsal = naskah.indexOf("DUGAAN ASAL")
        val posisiLapisTengah = naskah.indexOf("LAPIS TENGAH")
        assertTrue(posisiNasihatMeletup >= 0 && posisiDugaanAsal >= 0 && posisiLapisTengah >= 0)
        assertTrue(
            "DUGAAN ASAL semestinya muncul setelah Kelompok 12 (nasihat meletup adalah field " +
                "terakhirnya) tapi sebelum Babak 3 (lapisan lebih dalam, dibuka lapis tengah)",
            posisiNasihatMeletup < posisiDugaanAsal && posisiDugaanAsal < posisiLapisTengah
        )
    }

    @Test
    fun `lapis dasar tampil sebelum ambang negosiasi dalam Babak 3 yang sama`() {
        val naskah = manuskripCermin()
        val posisiLapisDasar = naskah.indexOf("LAPIS DASAR")
        val posisiAmbangNego = naskah.indexOf("AMBANG NEGOSIASI")
        assertTrue(posisiLapisDasar >= 0 && posisiAmbangNego >= 0)
        assertTrue(
            "Lapis dasar semestinya muncul sebelum ambang negosiasi -- keduanya di Babak 3 yang sama",
            posisiLapisDasar < posisiAmbangNego
        )
    }

    @Test
    fun `pantulan utuh menutup Babak 3, sebelum laku fajar membuka Babak 4`() {
        // FASE 58: dibalik dari urutan makro FASE 34 -- pantulan utuh sekarang sintesis
        // penutup Babak 3 (lapisan lebih dalam), BUKAN lagi penutup paling akhir naskah.
        val naskah = manuskripCermin()
        val posisiAmbangNego = naskah.indexOf("AMBANG NEGOSIASI")
        val posisiPantulanUtuh = naskah.indexOf("PANTULAN UTUH")
        val posisiLakuFajar = naskah.indexOf("LAKU FAJAR")
        assertTrue(posisiAmbangNego >= 0 && posisiPantulanUtuh >= 0 && posisiLakuFajar >= 0)
        assertTrue(
            "Pantulan utuh semestinya menutup Babak 3 (setelah ambang negosiasi, sebelum laku fajar)",
            posisiAmbangNego < posisiPantulanUtuh && posisiPantulanUtuh < posisiLakuFajar
        )
    }

    @Test
    fun `pertanyaan untuk direnungkan jadi bagian TERAKHIR di seluruh naskah (Babak 5, Refleksi Penutup)`() {
        // FASE 52-58: "CERMIN PERTANYAAN" diganti "PERTANYAAN UNTUK DIRENUNGKAN" (konsisten
        // lintas 7 host) dan sekarang jadi penutup paling akhir naskah, menggantikan peran
        // pantulan utuh yang dulu memegangnya di urutan makro FASE 34.
        val naskah = manuskripCermin()
        val posisiPertanyaan = naskah.indexOf("PERTANYAAN UNTUK DIRENUNGKAN")
        assertTrue("PERTANYAAN UNTUK DIRENUNGKAN tidak ditemukan", posisiPertanyaan >= 0)
        assertTrue(
            "PERTANYAAN UNTUK DIRENUNGKAN semestinya jadi bagian TERAKHIR di antara seluruh " +
                "bagian utama naskah cermin (Babak 5)",
            posisiPertanyaan == naskah.lastIndexOf("PERTANYAAN UNTUK DIRENUNGKAN") &&
                posisiPertanyaan > naskah.indexOf("TIGA RETAK CERMIN") &&
                posisiPertanyaan > naskah.indexOf("PANTULAN UTUH") &&
                posisiPertanyaan > naskah.indexOf("LAKU FAJAR")
        )
    }

    @Test
    fun `tidak ada bagian yang hilang dibanding sebelumnya`() {
        // Selesai bila (kriteria FASE 34, tetap dipegang oleh FASE 58): tidak ada bagian yang
        // hilang dibanding sebelumnya. "CERMIN PERTANYAAN" diperbarui jadi judul FASE 58-nya.
        val naskah = manuskripCermin()
        val judulWajibAda = listOf(
            "TIGA RETAK CERMIN", "LAPIS PERMUKAAN", "LAPIS TENGAH", "LAPIS KARYA & REZEKI",
            "LAPIS DASAR", "PANTULAN UTUH", "LAKU FAJAR", "AMBANG NEGOSIASI", "DUA KUTUB",
            "YANG KOSONG DALAM DIRIMU", "EMPAT LENSA", "RISIKO BILA DIBIARKAN", "TANGGA LATIHAN",
            "TANDA KAU SEDANG MUNDUR", "PERTANYAAN UNTUK DIRENUNGKAN", "WATAK KESEHARIAN",
            "SIFAT YANG DISIMPAN", "CARA KAU MELETUP", "NASIHAT MELETUP", "DUGAAN ASAL"
        )
        for (judul in judulWajibAda) {
            assertTrue("Bagian '$judul' hilang dari manuskrip cermin", naskah.contains(judul))
        }
    }
}
