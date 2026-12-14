package com.example.kelyra.data.astrology

/**
 * FASE 4 — SATU-SATUNYA tempat yang menerjemahkan istilah mesin (Day Master, elemen Wu Xing,
 * Ten Gods, nama pilar/shio) menjadi deskripsi perilaku murni, tanpa nama sistem apa pun.
 *
 * Kenapa perlu: [KelyraDeterministicKnowledgeEngine.buildDataPrimerJson] dulu mengirim string
 * seperti `"Day Master: Ji (Tanah Yin) - Arketipe: Lembah Subur Pengasuh"` dan
 * `["Logam","Air","Kayu"]` langsung ke Gemini sebagai isi variabel. Itu bukan cuma risiko
 * kebocoran metode — `V_ELEMEN_MENGUNTUNGKAN` bahkan mengirim nama elemen sebagai SATU-SATUNYA
 * isinya, padahal BAHASA AMAN di kedua prompt (Tahap 2 & Tahap 3) melarang model memakai kata
 * itu. Akibatnya AI diminta menyimpulkan corak kerja dari kata yang dilarang ia pakai dan tanpa
 * makna perilaku apa pun — itu sebab langsung Kelompok 8 terasa generik.
 *
 * Semua terjemahan disengaja dikumpulkan di SATU berkas ini (bukan tersebar di titik
 * pemakaiannya) supaya tidak ada dua terjemahan berbeda untuk hal yang sama.
 */
internal object PetaPerilaku {

    /**
     * Sepuluh Day Master (Jia..Gui) -> tiga frasa pendek pemisah titik-koma: watak inti,
     * kecenderungan tempo, kebiasaan bawah sadar. Tidak pernah menyebut nama batang, elemen,
     * atau nama arketipe puitisnya (Pohon Raksasa Berdaulat, dst) — murni perilaku.
     */
    private val FRASA_POROS_DIRI: Map<String, String> = mapOf(
        "Jia" to "Poros: tegak pada prinsip; menaungi orang di sekelilingnya; enggan melentur saat keadaan berubah cepat",
        "Yi" to "Poros: luwes menyesuaikan keadaan; pandai merajut hubungan; mudah kehilangan arah tanpa pengakuan dari sekitarnya",
        "Bing" to "Poros: hangat dan terbuka; senang tampil di depan; cepat kehabisan tenaga bila dipaksa terus menyala",
        "Ding" to "Poros: peka pada detail tersembunyi; setia mendampingi diam-diam; memendam kekecewaan alih-alih menyuarakannya",
        "Wu" to "Poros: kokoh dan tepercaya; jadi sandaran orang sekitar; lamban bergerak saat harus berubah haluan",
        "Ji" to "Poros: pengasuh telaten; tumbuh perlahan; menampung sebelum memutus",
        "Geng" to "Poros: tegas dan lugas; bergerak cepat mengeksekusi; kata-katanya menajam saat tersulut",
        "Xin" to "Poros: cermat pada mutu dan rasa; menjaga wibawa penampilan; menunda langkah karena takut terlihat cacat",
        "Ren" to "Poros: berpikir luas dan visioner; menembus rintangan dengan momentum besar; cepat bosan sebelum satu urusan tuntas",
        "Gui" to "Poros: intuitif dan lembut berwibawa; sabar menembus hati yang tertutup; menyerap kesedihan orang lain tanpa disadari"
    )

    /** Fallback bila stem tidak dikenali/null — tetap aman, tetap tanpa nama sistem. */
    private const val FRASA_POROS_DIRI_BAWAAN =
        "Poros: menimbang dulu sebelum bergerak; menjaga arah yang sudah diyakini; menahan diri saat tekanan datang"

    fun frasaPorosDiri(stem: String?): String =
        FRASA_POROS_DIRI[stem?.trim()] ?: FRASA_POROS_DIRI_BAWAAN

    /**
     * Lima elemen Wu Xing -> lingkungan/kondisi yang menguntungkan. Dipakai untuk
     * `V_ELEMEN_MENGUNTUNGKAN.sifat_positif`, mengganti daftar nama elemen mentah.
     */
    private val FRASA_ELEMEN: Map<String, String> = mapOf(
        "Kayu" to "suasana yang tumbuh & memberi ruang berkembang",
        "Api" to "suasana yang hangat & memacu semangat tampil",
        "Tanah" to "pijakan yang stabil & bisa diandalkan jangka panjang",
        "Logam" to "lingkungan beraturan jelas & bermutu terukur",
        "Air" to "ruang yang mengalir & luwes"
    )

    fun frasaElemenMenguntungkan(elemen: List<String>): List<String> =
        elemen.mapNotNull { FRASA_ELEMEN[it.trim()] }.ifEmpty {
            listOf("kondisi yang tenang & tidak terburu-buru")
        }

    /**
     * Menerjemahkan label kekuatan poros ("Kuat (Strong Qi)" / "Seimbang / Lentur") — yang
     * bahkan sempat menyisipkan istilah "Qi" — jadi murni perilaku.
     */
    fun frasaKekuatanPoros(labelAsli: String): String =
        if (labelAsli.contains("Kuat", ignoreCase = true)) {
            "Kukuh, menahan tekanan dari pusat dirinya sendiri"
        } else {
            "Lentur, menyerap kekuatan dari dukungan sekitarnya"
        }

    /**
     * FASE 13 — dulu `tenGodsDominance` SELALU "Dinamika Output (Bakat) & Wealth (Pintu
     * Rezeki)" untuk semua orang (dipatok, bukan dihitung). Sekarang faktor dominan asli
     * dihitung per orang (lihat `KelyraDeterministicKnowledgeEngine.faktorDominanAsli`), jadi
     * frasa penjelasnya pun WAJIB ikut berbeda — kalau tidak, sifat_positif/negatif akan
     * benar bervariasi tapi frasa "aturan"-nya tetap seragam, kontradiktif dan membingungkan.
     */
    private val FRASA_FAKTOR: Map<String, String> = mapOf(
        "OUTPUT" to "Dorongan utama: melahirkan karya sendiri, lalu menukarnya jadi penghidupan",
        "WEALTH" to "Dorongan utama: menguasai dan mengelola sumber daya nyata di sekitarnya",
        "INFLUENCE" to "Dorongan utama: menjawab tuntutan otoritas dan aturan yang mengikatnya",
        "RESOURCE" to "Dorongan utama: menyerap dukungan dan ilmu sebelum bertindak",
        "COMPANION" to "Dorongan utama: bergerak berdampingan, mengandalkan jejaring yang sepadan"
    )

    /** Dipertahankan sebagai nilai bawaan bila faktor tidak berhasil dihitung (bazi null). */
    const val FRASA_DINAMIKA_FAKTOR =
        "Dorongan utama: melahirkan karya sendiri, lalu menukarnya jadi penghidupan"

    fun frasaDinamikaFaktor(faktor: String?): String =
        FRASA_FAKTOR[faktor?.trim()?.uppercase()] ?: FRASA_DINAMIKA_FAKTOR

    /**
     * FASE 13 — mengisi `aturan` pada V_ELEMEN_MENGUNTUNGKAN, yang sebelumnya SELALU null
     * (tak pernah diberi nilai sama sekali) padahal itu facet WAJIB untuk `cakrawala_batin`
     * (Kelompok 2) — akibatnya field itu mati permanen untuk 100% pengguna. Dasarnya sama
     * dengan [frasaKekuatanPoros]: poros yang kukuh cenderung nyaman pada yang sudah dikenal
     * dan dikuasainya sendiri; poros yang lentur cenderung terbuka menjajaki hal baru.
     */
    fun aturanCakrawala(kuat: Boolean): String =
        if (kuat) {
            "Cenderung nyaman berpegang pada yang sudah dikenal dan dikuasai sendiri"
        } else {
            "Cenderung terbuka menjajaki hal baru dan menyerap dari luar dirinya"
        }

    /** Label empat ranah pilar — tanpa nama batang/cabang/shio. */
    const val RANAH_TAHUN = "Ranah warisan & citra awal di mata orang lain"
    const val RANAH_BULAN = "Ranah pertumbuhan karier & etos kerja"
    const val RANAH_HARI = "Ranah jati diri & ikatan terdekat"
    const val RANAH_JAM = "Ranah karya puncak & warisan yang ditinggalkan"

    /** Pengganti generik untuk deskripsi ruang pasangan lintas dua pihak. */
    const val FRASA_RUANG_PASANGAN =
        "Ruang berbagi hidup jangka panjang, dibandingkan gaya masing-masing pihak"

    /**
     * FASE 13 — versi tanpa perbandingan, dipakai saat V_RUANG_PASANGAN dikirim untuk bacaan
     * SATU orang (dulu field ini hanya dikirim pada bacaan dua orang, jadi gaya_kelekatan
     * selalu null di Aruna & Sirius). [FRASA_RUANG_PASANGAN] tidak cocok di sini karena
     * secara harfiah menyebut "dibandingkan gaya masing-masing pihak" — pihak kedua tidak ada.
     */
    const val FRASA_RUANG_PASANGAN_TUNGGAL =
        "Ruang batin yang disediakan untuk kedekatan jangka panjang dengan orang lain"

    /** Pengganti generik untuk pertemuan dua poros diri (dipakai di V_FAKTOR_SILANG). */
    const val FRASA_PERTEMUAN_DUA_POROS =
        "Pertemuan dua pola inti yang saling memengaruhi arah keputusan bersama"

    /** Pengganti generik untuk label taut/jodoh, menggantikan "Sisa Bagi N: <nama pamor>". */
    const val FRASA_COROK_KESERASIAN =
        "Corak keserasian jangka panjang antara dua pihak"

    /**
     * FASE 15 (TAHAP VI, butir 1) — "Neraca Lima Daya": elemen yang PALING SERING muncul di
     * antara 8 karakter bagan (4 batang + 4 cabang) = modal bawaan yang sudah kokoh. Ini
     * BEDA dari [frasaElemenMenguntungkan] (yang menjawab "lingkungan macam apa yang
     * membantu", relevan juga saat elemen itu justru LANGKA di bagan) — di sini menjawab
     * "apa yang sudah dimiliki dalam jumlah banyak sejak lahir".
     */
    private val FRASA_MODAL_ALAMI: Map<String, String> = mapOf(
        "Kayu" to "modal bawaan: dorongan tumbuh dan merintis arah baru",
        "Api" to "modal bawaan: sorotan dan kehangatan yang menggerakkan orang lain",
        "Tanah" to "modal bawaan: kestabilan dan daya tampung yang besar",
        "Logam" to "modal bawaan: ketegasan dan kemampuan memutuskan dengan tajam",
        "Air" to "modal bawaan: kelenturan dan kepekaan membaca keadaan"
    )

    fun frasaModalAlami(elemen: String?): String =
        FRASA_MODAL_ALAMI[elemen?.trim()] ?: "modal bawaan: daya tahan menghadapi keadaan yang berubah-ubah"

    /**
     * FASE 15 (TAHAP VI, butir 2) — "Daya yang Kosong": elemen yang NOL kemunculan di antara
     * 8 karakter bagan. Dasar MODUL H (TAHAP VIII): kapasitas yang harus DIBANGUN SENGAJA,
     * BUKAN cacat bawaan -- karena itu frasanya sengaja berbunyi "belum diasah", bukan
     * "kurang" atau "lemah".
     */
    private val FRASA_DAYA_KOSONG: Map<String, String> = mapOf(
        "Kayu" to "kapasitas tumbuh dan merintis arah baru yang belum diasah",
        "Api" to "kapasitas tampil dan menghangatkan suasana yang belum diasah",
        "Tanah" to "kapasitas menjaga kestabilan dan daya tampung yang belum diasah",
        "Logam" to "kapasitas bersikap tegas dan memutuskan dengan cepat yang belum diasah",
        "Air" to "kapasitas melentur dan membaca keadaan yang belum diasah"
    )

    fun frasaDayaKosong(elemen: String?): String =
        FRASA_DAYA_KOSONG[elemen?.trim()] ?: "kapasitas yang belum sempat diasah dari pengalaman langsung"

    /**
     * FASE 15 (TAHAP VI, butir "Kontradiksi Internal") — dasar MODUL G (Dua Kutub, TAHAP
     * VIII): kutub yang PALING SERING dipakai (modal alami) belum tentu kutub yang PALING
     * MENYEIMBANGKAN (elemen menguntungkan). Kalau keduanya beda elemen, itu benturan
     * struktural yang sah -- bukan pencocokan string kebetulan.
     */
    /**
     * Susulan 2026-09-22 -- pengganti [ATURAN_KUTUB_DIRI] sebagai isi
     * `kondisi_pemisah` yang TAMPIL ke pengguna.
     *
     * Cacatnya: UI melabeli field itu "Kapan Tiap Sisi Muncul:" tapi diisi
     * [ATURAN_KUTUB_DIRI] -- sebuah maksim ("kutub yang paling sering dipakai
     * belum tentu kutub yang paling menyeimbangkan diri") yang sama sekali tidak
     * menjawab "kapan", DAN identik untuk setiap pengguna di tiga host sekaligus.
     *
     * [ATURAN_KUTUB_DIRI] sendiri TETAP dipakai di tempat asalnya
     * ([KelyraDeterministicKnowledgeEngine], sebagai `rules` yang dikirim ke AI
     * untuk dinalar) -- di sana ia memang kaidah, bukan jawaban.
     */
    private val FRASA_PEMICU_KUTUB: Map<String, String> = mapOf(
        "Kayu" to "begitu ada sesuatu yang perlu dimulai",
        "Api" to "begitu suasana terasa perlu dihidupkan",
        "Tanah" to "begitu ada beban yang perlu ditahan",
        "Logam" to "begitu ada yang harus diputuskan cepat",
        "Air" to "begitu keadaan belum jelas arahnya"
    )

    fun frasaPemisahKutub(elemenTerkuat: String?): String {
        val pemicu = FRASA_PEMICU_KUTUB[elemenTerkuat?.trim()]
            ?: "begitu keadaan menuntut respons cepat"
        return "Kutub pertama menyala sendiri $pemicu. Kutub kedua tidak pernah " +
            "muncul sendiri -- ia baru hadir kalau kau memanggilnya sengaja."
    }

    /**
     * Susulan 2026-09-22 -- `empat_lensa.yang_kau_tinggalkan`.
     *
     * DIUKUR dari 200 tanggal lahir: field itu hanya punya **2 nilai berbeda**,
     * dan 86,5% pengguna menerima kalimat cadangan yang sama persis. Sebabnya
     * sumbernya `pancasudaEntity.sifatPositif.first()`, sementara dari 12 entri
     * pancasuda: LIMA tidak punya `sifatPositif` sama sekali, dan tujuh sisanya
     * cuma memuat dua basa-basi ("Segala perbuatannya baik" / "Senang berbuat
     * baik") yang tidak menjawab "apa yang kau tinggalkan".
     *
     * `LexiconCoverageTest` lolos selama ini karena ia memeriksa ENTITASNYA ADA,
     * tidak pernah memeriksa entitas itu BERISI -- celah tes yang kini ditutup.
     *
     * Yang dipakai di sini bukan `sifatPositif` yang kosong itu, melainkan tujuh
     * arketipe pancasuda yang SUDAH ada di `namaAsli` tiap entri dan belum pernah
     * dipakai. Namanya sendiri TIDAK PERNAH ditampilkan (kaidah kerahasiaan) --
     * yang dirender cuma bentuk jejaknya, persis pola [frasaModalAlami] dkk.
     */
    private val FRASA_JEJAK_TINGGALAN: Map<String, String> = mapOf(
        "SEGARA_WASESA" to "Kesan bahwa perkara berat aman di tanganmu -- orang mengingatmu sebagai tempat masalah besar dititipkan.",
        "TUNGGAK_SEMI" to "Hal-hal yang kau mulai ternyata tumbuh lagi setelah kau tinggalkan, sering tanpa namamu menempel di situ.",
        "SATRIYA_WIBAWA" to "Standar yang diam-diam dipakai orang lain sebagai ukuran, lama setelah kau tak lagi mengawasi.",
        "SUMUR_SINABA" to "Orang masih datang menanyakan pendapatmu untuk urusan yang sudah lama bukan urusanmu lagi.",
        "BUMI_KAPETAK" to "Kerja yang hasilnya terlihat sementara prosesnya tidak -- dan kau memang lebih memilih begitu.",
        "SATRIYA_WIRANG" to "Pelajaran yang kau bayar mahal, lalu kau berikan cuma-cuma supaya orang lain tak perlu membayarnya.",
        "LEBU_KATIUP_ANGIN" to "Pengaruh yang menyebar jauh lebih luas daripada yang bisa kau lacak balik."
    )

    /** [kodePancasuda] berbentuk `PANCASUDA_JUMLAH_{neptu}_SISA_{sisa}_{ARKETIPE}`. */
    fun frasaJejakTinggalan(kodePancasuda: String?): String? {
        val kode = kodePancasuda?.trim().orEmpty()
        return FRASA_JEJAK_TINGGALAN.entries.firstOrNull { kode.endsWith(it.key) }?.value
    }

    /**
     * Susulan 2026-09-22 -- `empat_lensa.warisan`.
     *
     * Sebelumnya field ini diisi `shioTahunEntity.sifatPositif.first()`, yang
     * berupa LABEL TELANJANG: "Loyalitas mutlak", "Empati tulus", "Sangat
     * cerdik", "Visioner agung". Variansnya sehat (8 nilai dari 200 tanggal)
     * tapi bacanya seperti tag, bukan pengamatan -- dan "warisan" seharusnya
     * menjawab APA YANG SUDAH ADA SEBELUM KAU, bukan menempelkan kata sifat.
     *
     * Dikunci pada kode entitas (12 cabang bumi), BUKAN pada labelnya, supaya
     * pemetaannya stabil walau teks leksikonnya kelak disunting.
     *
     * ⚠️ Nama hewan & cabangnya TIDAK PERNAH ikut tampil -- itu istilah yang
     * dilarang bocor. Yang dirender cuma bentuk warisannya.
     */
    private val FRASA_WARISAN_BAWAAN: Map<String, String> = mapOf(
        "ZI" to "Kewaspadaan yang menyala lebih dulu daripada pikiranmu -- sudah terpasang sebelum kau sempat mempelajarinya.",
        "CHOU" to "Ketahanan yang tidak kau rasa sebagai ketahanan, karena di tempatmu tumbuh bertahan memang dianggap wajar.",
        "YIN" to "Keberanian memulai yang datang lebih cepat daripada perhitungan -- kau mewarisinya, bukan melatihnya.",
        "MAO" to "Kehalusan membaca suasana yang sudah terpasang sejak sebelum kau punya kata untuk menyebutnya.",
        "CHEN" to "Kebiasaan membayangkan yang lebih besar dari keadaan sekarang -- itu warisan, bukan ambisi yang kau bangun sendiri.",
        "SI" to "Kemampuan menyimpan yang tak perlu diucapkan -- di tempatmu tumbuh itu dianggap kesopanan, bukan tertutup.",
        "WU" to "Kebutuhan bergerak yang tak pernah kau pilih -- diam terlalu lama terasa salah sebelum kau tahu alasannya.",
        "WEI" to "Kepekaan pada suasana orang lain yang sudah ada sebelum kau punya nama untuk perasaan itu.",
        "SHEN" to "Kecepatan mencari jalan lain yang kau kira kecerdikanmu sendiri -- itu bekal turunan, bukan hasil belajar.",
        "YOU" to "Kebutuhan pada yang tertata rapi, yang di rumahmu dulu dianggap wajar, bukan rewel.",
        "XU" to "Kesetiaan yang tidak kau tawar, karena di tempat kau tumbuh setia memang bukan sesuatu yang ditawar.",
        "HAI" to "Ketulusan memberi lebih dulu yang kau kira sifat bawaanmu, padahal itu kebiasaan yang diwariskan."
    )

    /** [kodeShio] berbentuk `BAZI_CABANG_BUMI_{cabang}_{hewan}`. */
    fun frasaWarisanBawaan(kodeShio: String?): String? {
        val bagian = kodeShio?.trim()?.uppercase()?.split("_") ?: return null
        val cabang = bagian.getOrNull(3) ?: return null
        return FRASA_WARISAN_BAWAAN[cabang]
    }

    /**
     * Susulan 2026-09-22 -- komposisi PEMBUKAAN (efek Barnum) yang TIDAK TETAP.
     *
     * Versi pertama `pembukaan` di generator fallback memakai kalimat hardcode
     * per host: satu sapaan, satu keperluan, dan dua dari tiga resonansi. Artinya
     * setiap pembaca host yang sama membaca pembuka yang sama persis -- persis
     * yang dilarang pemilik proyek ("TIDAK DITULIS DENGAN KALIMAT YG FIXED").
     *
     * Sekarang tiap slot ditarik dari kolam yang dikunci pada data nyata pembaca:
     *   sapaan       <- pasaran      (5 varian)
     *   resonansi[0] <- arketipe poros (sudah ada sebelumnya)
     *   resonansi[1] <- hari lahir   (7 varian)
     *   resonansi[2] <- neptu mod 7  (7 varian)
     * Sekitar 5 x 7 x 7 = 245 kombinasi sebelum menghitung arketipe.
     *
     * ⚠️ Nilai kuncinya (nama pasaran & hari) adalah istilah terlarang. Ia dipakai
     * HANYA sebagai kunci peta, tidak pernah ikut dirender -- sama seperti
     * [frasaWarisanBawaan] memakai kode cabang bumi tanpa menyebut hewannya.
     *
     * KOMPOSISI COPY-nya disengaja, bukan kalimat cantik acak. Tiap butir
     * resonansi berbentuk **pengakuan luas + klausa yang mempersempit**, sesuai
     * UJI LOLOS di ATURAN PEMBUKAAN: buang klausa syaratnya, dan kalau sisanya
     * masih benar untuk hampir semua orang, butir itu belum layak. Sengaja tidak
     * ada pujian telanjang -- yang memikat justru kalimat yang terasa tahu
     * sesuatu yang belum pernah pembaca ucapkan.
     */
    private val KOLAM_SAPAAN: List<String> = listOf(
        "Kau datang dengan sesuatu yang sudah lama ingin disebut, tapi belum menemukan kalimatnya.",
        "Kau datang bukan dalam keadaan bingung -- kau datang dalam keadaan sudah tahu, dan itu yang lebih melelahkan.",
        "Kau datang membawa satu hal yang terlalu sering kau jelaskan ke orang lain, dan belum pernah ke dirimu sendiri.",
        "Kau datang di saat yang tidak betul-betul kebetulan. Ada yang sudah lama menunggu ditengok.",
        "Kau datang dengan sesuatu yang belum berbentuk -- dan justru itu yang membuatnya sulit ditinggalkan."
    )

    private val KOLAM_POTENSI_TERPENDAM: List<String> = listOf(
        "Ada sisi dirimu yang belum pernah dipakai serius -- ia baru muncul saat tak ada lagi yang bisa kau andalkan.",
        "Kau bisa jauh lebih tegas daripada sekarang, tapi hanya di perkara yang bukan milikmu sendiri.",
        "Kau membaca orang lebih tajam daripada yang kau akui, terutama saat kau tidak sedang berusaha membacanya.",
        "Kau sanggup menahan jauh lebih lama daripada dugaan siapa pun, asal kau tahu kapan tahan itu berakhir.",
        "Kau lebih cepat memutuskan saat tak ada yang mengawasi daripada saat ada yang menunggu.",
        "Ada kemampuan yang orang lain lihat padamu jauh lebih jelas daripada kau sendiri.",
        "Kau bekerja paling baik justru di keadaan yang bukan kau yang memilihnya."
    )

    private val KOLAM_YANG_KAU_SIMPAN: List<String> = listOf(
        "Orang menitipkan perkara berat padamu -- dan jarang ada yang bertanya kau menitipkannya ke siapa.",
        "Kau sudah beberapa kali memulai ulang, dan tidak semua orang tahu berapa kali.",
        "Kau menjaga cara orang memandangmu jauh lebih ketat daripada yang kau akui.",
        "Kau lebih sering jadi tempat bertanya daripada yang bertanya -- dan lama-lama itu terasa sepi.",
        "Sebagian kerjamu tidak pernah terlihat, dan kau sendiri yang memilih begitu -- sampai pada satu titik.",
        "Ada satu hal yang kau bayar mahal dan jarang kau ceritakan utuh.",
        "Pengaruhmu lebih luas daripada yang kau sadari, tapi kau jarang menerima kabarnya."
    )

    // Kunci sengaja BILANGAN neptu, bukan nama hari/pasaran yang di-hash.
    // Versi pertama memakai `hashCode() % ukuranKolam` dan terbukti memborosi
    // kolamnya: lima pasaran berbeda jatuh ke hanya TIGA kalimat, karena hash dua
    // kunci berbeda bisa sekongruen. Indeks eksplisit di bawah menjamin tiap
    // kunci mendapat kalimatnya sendiri, dan tidak bergantung pada hashCode yang
    // bukan kontrak stabil antar-versi.
    private val NEPTU_PASARAN_URUT = listOf(4, 5, 7, 8, 9)   // lima pasaran
    private val NEPTU_DINO_URUT = listOf(4, 5, 6, 7, 8, 9)   // tujuh hari, enam nilai neptu

    fun frasaSapaanPembuka(neptuPasaran: Int): String {
        val i = NEPTU_PASARAN_URUT.indexOf(neptuPasaran)
        return KOLAM_SAPAAN[if (i >= 0) i else Math.floorMod(neptuPasaran, KOLAM_SAPAAN.size)]
    }

    fun frasaPotensiTerpendam(neptuDino: Int): String {
        val i = NEPTU_DINO_URUT.indexOf(neptuDino)
        return KOLAM_POTENSI_TERPENDAM[if (i >= 0) i else Math.floorMod(neptuDino, KOLAM_POTENSI_TERPENDAM.size)]
    }

    fun frasaYangKauSimpan(neptuTotal: Int): String =
        KOLAM_YANG_KAU_SIMPAN[Math.floorMod(neptuTotal, KOLAM_YANG_KAU_SIMPAN.size)]

    /**
     * Susulan 2026-09-22 (kedua) -- sapaan pembuka yang SADAR HOST.
     *
     * Versi sebelumnya memakai satu kolam berisi lima kalimat generik yang
     * dipakai BERSAMA oleh ketujuh host: pembaca tabib yang sedang terluka dan
     * pembaca saudagar yang sedang menghitung margin disapa dengan kalimat yang
     * sama persis. Bervariasi antar-pembaca, tapi tetap buta terhadap keperluan
     * host -- dan itu bukan yang diminta.
     *
     * ⚠️ BATAS JUJUR JALUR INI. Permintaannya adalah sapaan disusun dari
     * **Data Sekunder**. Generator fallback TIDAK MENERIMA Data Sekunder sama
     * sekali -- ia cuma dapat tanggal lahir, gender, pertanyaan, dan bahasa
     * (diperiksa: nol rujukan `dataSekunder` di seluruh generator). Data Sekunder
     * adalah keluaran Tahap 2 yang hanya ada di jalur AI.
     *
     * Jadi yang BENAR-BENAR memenuhi permintaan itu adalah ATURAN PEMBUKAAN
     * butir 1 di [MASTER_SYSTEM_PROMPT] -- di sana modelnya memang memegang Data
     * Sekunder dan diwajibkan memilih temuan terkuat sesuai keperluan host, lalu
     * mengamankannya dengan bentuk Barnum. Kolam di bawah adalah jaring pengaman
     * untuk saat jalur AI gagal: sedekat mungkin dengan maksud itu memakai bahan
     * yang benar-benar tersedia di sini.
     *
     * Tiap kalimat tetap berbentuk Barnum: pengakuan yang terasa privat + klausa
     * yang mempersempit, sehingga tetap terasa benar walau tebakannya meleset.
     */
    private val KOLAM_SAPAAN_HOST: Map<String, List<String>> = mapOf(
        "cermin" to listOf(
            "Kau datang bukan karena tak tahu jawabannya, tapi karena jawaban itu menuntut sesuatu yang belum siap kau bayar.",
            "Ada satu hal tentang dirimu yang sudah lama kau tahu, dan justru karena itu kau menunda menatapnya.",
            "Kau lebih mudah menjelaskan dirimu kepada orang lain daripada kepada cermin -- dan kau menyadarinya.",
            "Yang kau bawa ke sini bukan pertanyaan baru. Ini pertanyaan lama yang kembali dengan suara lebih keras.",
            "Kau sanggup menerangkan seluruh hidupmu dengan rapi, kecuali satu bagian yang selalu kau lewati."
        ),
        "saudagar" to listOf(
            "Kau bukan kekurangan peluang. Kau kekurangan alasan yang cukup kuat untuk menolak yang keliru.",
            "Yang menahanmu bukan pasar -- dan kau mulai curiga begitu. Itu sebabnya kau di sini.",
            "Kau tahu kerjamu bernilai lebih. Yang belum kau punya adalah cara menyebut angkanya tanpa gemetar.",
            "Penghasilanmu berhenti di garis yang sama berulang kali, dan garis itu bukan kebetulan.",
            "Kau sudah bekerja lebih keras daripada tahun lalu. Hasilnya belum ikut pindah."
        ),
        "comblang" to listOf(
            "Kau tidak sedang mencari kepastian. Kau sedang mencari izin untuk berhenti menebak.",
            "Ada yang kau rasakan tapi belum berani kau sebut sebagai alasan -- itu yang membawamu ke sini.",
            "Kau sudah membaca semua tandanya. Yang belum kau punya adalah orang kedua yang ikut membacanya.",
            "Kau bertanya soal dia, padahal separuh jawabannya ada pada caramu sendiri mendekat.",
            "Kau ingin tahu ini akan ke mana, dan sedikit takut kalau jawabannya ternyata sudah jelas."
        ),
        "sinyal" to listOf(
            "Kau sudah membaca pesannya berkali-kali. Maknanya tidak berubah, tapi kau tetap membacanya lagi.",
            "Kau datang bukan untuk diyakinkan, tapi supaya berhenti menebak sendirian.",
            "Kau tahu persis kapan terakhir dia membalas. Itu sendiri sudah menjelaskan sesuatu.",
            "Ada jeda yang kau baca sebagai jawaban, dan kau ingin tahu apakah bacaanmu benar.",
            "Kau lelah bukan karena menunggunya, melainkan karena menebak sambil menunggu."
        ),
        "tabib" to listOf(
            "Kau masih di sini, dan itu sendiri sudah menjawab sebagian pertanyaanmu.",
            "Kau datang bukan untuk mencari siapa yang salah -- kau sudah lelah dengan pertanyaan itu.",
            "Ada percakapan yang kalian ulang terus, dan tak satu pun benar-benar selesai.",
            "Yang paling melelahkan bukan pertengkarannya, melainkan jeda sesudahnya.",
            "Kau ingin tahu bagian mana yang masih bisa diperbaiki, karena tidak semuanya harus."
        ),
        "pimpinan" to listOf(
            "Kau bukan tidak bekerja keras. Kau bekerja keras di bagian yang tidak sedang dinilai.",
            "Pola yang sama kembali lagi, dan kau mulai curiga ini bukan soal keberuntungan.",
            "Kau datang bukan untuk mengeluh -- kau datang karena mengeluh ternyata tak mengubah apa pun.",
            "Ada jarak antara kerjamu dan cara kerjamu dibaca dari atas.",
            "Kau tahu apa yang perlu dikerjakan. Yang belum jelas adalah siapa yang perlu tahu."
        ),
        "empu" to listOf(
            "Kau tidak sedang mencari alasan untuk percaya. Kau sedang mencari apa yang belum tertulis.",
            "Semuanya terdengar sepakat, dan justru itu yang membuatmu ingin memeriksanya sekali lagi.",
            "Kau datang bukan untuk ditenangkan, tapi untuk tahu di mana persisnya ini bisa retak.",
            "Yang kalian ucapkan sudah jelas. Yang kalian anggap sudah jelas -- itu yang belum.",
            "Kau sanggup menanggung risiko, asal kau tahu persis risiko yang mana."
        )
    )

    /** Indeks dari neptu total (9..18) -- tersebar rata ke lima varian. */
    fun frasaSapaanHost(hostId: String, neptuTotal: Int): String? {
        val kolam = KOLAM_SAPAAN_HOST[hostId.trim().lowercase()] ?: return null
        return kolam[Math.floorMod(neptuTotal, kolam.size)]
    }

    /**
     * Susulan 2026-09-22 -- memutus duplikasi `arah_untung`.
     *
     * DIUKUR: `V_POROS_BATIN.arah_untung` dan `V_ELEMEN_MENGUNTUNGKAN.arah_untung`
     * berisi hal yang SAMA PERSIS di 120/120 bacaan -- keduanya menyisipkan
     * `careerSectorsDescription`, cuma beda awalan ("Bidang selaras:" vs
     * "Sektor harmonis:"). Itu merusak KELOMPOK 1, yang metodenya mengambil
     * IRISAN empat lingkaran: kalau dua sumbernya memuat isi yang sama,
     * irisannya tidak memilah apa pun.
     *
     * Keputusan pemilik proyek: daftar bidang dipegang V_POROS_BATIN. Variabel
     * ini lalu mengisi `arah_untung`-nya dengan hal yang memang jadi maknanya --
     * bukan DI MANA orangnya cocok bekerja, melainkan DALAM KEADAAN APA
     * kemajuannya mengalir. `sifat_positif`-nya sudah berisi keadaan itu; ini
     * menyebut akibatnya.
     */
    private val FRASA_UNTUNG_ELEMEN: Map<String, String> = mapOf(
        "Kayu" to "Kemajuan datang saat ada ruang untuk merintis, dan melambat di tempat yang segalanya sudah ditetapkan orang lain.",
        "Api" to "Kemajuan datang saat kehadiranmu terlihat, dan melambat saat kau harus bekerja tanpa seorang pun tahu.",
        "Tanah" to "Kemajuan datang saat pijakannya jelas dan tidak berubah-ubah, dan melambat di keadaan yang terus digeser.",
        "Logam" to "Kemajuan datang saat ukurannya tegas dan mutunya dinilai, dan melambat di tempat yang serba kira-kira.",
        "Air" to "Kemajuan datang saat kau boleh menyesuaikan cara, dan melambat begitu prosedurnya dikunci rapat."
    )

    fun frasaUntungElemen(elemenUtama: String?): String =
        FRASA_UNTUNG_ELEMEN[elemenUtama?.trim()]
            ?: "Kemajuanmu mengikuti keadaan sekitar lebih daripada besarnya usaha -- di keadaan yang cocok, hasil datang tanpa perlu dipaksa."

    /**
     * Susulan 2026-09-22 -- `envelope.sorotan`, isi KARTU BAGIKAN.
     *
     * DIUKUR: `sorotan.kalimat_utama` dan `sorotan.serpih[]` TETAP di ketujuh
     * host -- setiap pengguna membagikan kalimat yang sama persis. Untuk
     * saluran yang justru jadi mesin distribusi produk ini, itu cacat paling
     * mahal dari 12 jalur tetap yang ditemukan audit.
     *
     * Perbaikannya mengikuti aturan promptnya sendiri (ATURAN SOROTAN butir 1:
     * "MEMILIH, BUKAN MENGARANG"): kalimat utama diambil dari butir resonansi
     * pembukaan yang SUDAH bervariasi per pembaca -- bukan kalimat baru. Serpih
     * dibangun pendek karena dirender sebagai badge di [FortuneCardTemplate];
     * batas 12 kata di ATURAN SOROTAN bukan gaya, melainkan tata letak.
     *
     * Dipilih yang aman dibagikan: menyebut kekuatan yang spesifik, bukan pujian
     * kosong, dan tak satu pun memalukan pemiliknya bila terbaca orang lain.
     */
    private val KOLAM_SERPIH_DAYA: List<String> = listOf(
        "Tahan di tekanan panjang",
        "Cepat membaca ruangan",
        "Tegas saat perlu memutus",
        "Luwes menyesuaikan cara",
        "Telaten merawat yang tumbuh",
        "Berani memulai lebih dulu"
    )

    private val KOLAM_SERPIH_LAKU: List<String> = listOf(
        "Menyimpan lebih dari yang terlihat",
        "Dipercaya membawa perkara berat",
        "Menyelesaikan tanpa kegaduhan",
        "Memberi lebih dulu",
        "Bertahan lebih lama dari dugaan"
    )

    /** Tepat 3 serpih, sesuai ATURAN SOROTAN. Butir pertama memakai arketipe
     *  poros yang memang sudah pendek & tanpa titik penutup. */
    fun frasaSerpihKartu(arketipe: String?, neptuDino: Int, neptuPasaran: Int): List<String> {
        val pertama = arketipe?.trim()?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() }
            ?: "Poros yang menampung sebelum memutus"
        return listOf(
            pertama,
            KOLAM_SERPIH_DAYA[Math.floorMod(neptuDino, KOLAM_SERPIH_DAYA.size)],
            KOLAM_SERPIH_LAKU[Math.floorMod(neptuPasaran, KOLAM_SERPIH_LAKU.size)]
        )
    }

    /**
     * Susulan 2026-09-22 (kedua) -- kartu bagikan yang SADAR HOST.
     *
     * Perbaikan pertama membuat kartunya berubah per pembaca, tapi menyisakan
     * cacat yang baru kelihatan setelah dicetak: kartunya IDENTIK lintas host.
     * Pembeli bacaan tabib (pemulihan hubungan) membagikan kalimat yang sama
     * persis dengan pembeli bacaan saudagar (penghasilan). Kartu itu artefak
     * dari bacaan tertentu -- ia harus mewakili apa yang orang itu beli.
     *
     * Tiap kalimat dijaga di bawah 18 kata (ATURAN SOROTAN) dan dipilih yang
     * aman diunggah: tak satu pun memalukan pemiliknya, menyudutkan pihak lain,
     * atau menakut-nakuti tanpa jalan keluar.
     */
    private val KOLAM_KARTU_HOST: Map<String, List<String>> = mapOf(
        "cermin" to listOf(
            "Kau lebih sering jadi tempat bertanya daripada yang bertanya -- dan lama-lama itu terasa sepi.",
            "Ada bagian dirimu yang kau jelaskan ke semua orang, kecuali ke dirimu sendiri.",
            "Kau menjaga cara orang memandangmu jauh lebih ketat daripada yang kau akui.",
            "Yang melelahkan bukan bebannya, melainkan menahan diri untuk tidak menyebutnya berat.",
            "Kau sanggup menerangkan seluruh hidupmu dengan rapi, kecuali satu bagian yang selalu kau lewati.",
            "Orang menitipkan perkara berat padamu, dan jarang ada yang bertanya kau menitipkannya ke siapa."
        ),
        "saudagar" to listOf(
            "Kau tahu kerjamu bernilai lebih -- yang belum kau punya cara menyebut angkanya tanpa gemetar.",
            "Kau jarang kekurangan peluang; yang lebih sering habis adalah kesabaran menunggu yang tepat.",
            "Penghasilanmu berhenti di garis yang sama berulang kali, dan garis itu bukan kebetulan.",
            "Kau bekerja lebih keras daripada tahun lalu. Hasilnya belum ikut pindah.",
            "Kau menolak pekerjaan yang keliru terlalu lambat, dan menawar harga terlalu cepat.",
            "Yang menahanmu bukan pasar, dan diam-diam kau sudah lama menduga begitu."
        ),
        "comblang" to listOf(
            "Kau bukan tak bisa membaca orang -- kau cuma terlalu cepat memaafkan apa yang sudah kau baca.",
            "Kau memberi lebih dulu lalu menunggu, dan menganggap menunggu itu sendiri bentuk memberi.",
            "Yang kau sebut tidak cocok, sering kali cuma belum pernah dibicarakan.",
            "Kau sudah membaca semua tandanya. Yang belum ada: orang kedua yang ikut membacanya.",
            "Kau ingin tahu ini akan ke mana, dan sedikit takut kalau jawabannya sudah jelas.",
            "Kau bertanya soal dia, padahal separuh jawabannya ada pada caramu sendiri mendekat."
        ),
        "sinyal" to listOf(
            "Kau tidak kurang peka -- kau terlalu peka pada tanda yang belum tentu sedang dikirim.",
            "Diamnya kau baca sebagai jawaban, padahal sering kali itu cuma jeda.",
            "Kau lelah bukan karena menunggu, melainkan karena menebak sambil menunggu.",
            "Kau bisa menunggu dengan tenang, asal bukan kau satu-satunya yang tahu sedang menunggu.",
            "Kau tahu persis kapan terakhir dia membalas, dan itu sendiri sudah menjelaskan sesuatu.",
            "Kau membaca ulang percakapan lama untuk mencari makna yang mungkin tak pernah ada."
        ),
        "tabib" to listOf(
            "Kau masih bertahan bukan karena tidak terluka, tapi karena belum selesai memutuskan luka siapa.",
            "Kau sanggup memaafkan cepat -- yang jauh lebih lama adalah percaya lagi.",
            "Yang paling melelahkan bukan pertengkarannya, melainkan jeda sesudahnya.",
            "Ada percakapan yang kalian ulang terus, dan tak satu pun benar-benar selesai.",
            "Kau ingin tahu bagian mana yang masih bisa diperbaiki, karena tidak semuanya harus.",
            "Kau lebih dulu lelah menjelaskan daripada lelah bertengkar."
        ),
        "pimpinan" to listOf(
            "Kau bukan tidak terlihat -- kau terlihat di bagian yang bukan bagian yang dinilai.",
            "Kau menunggu diminta sebelum melapor, lalu dianggap lambat oleh yang tak pernah meminta.",
            "Pola yang sama kembali lagi, dan kau mulai curiga ini bukan soal keberuntungan.",
            "Yang terasa tidak adil sering kali cuma belum pernah dikatakan.",
            "Kau tahu apa yang perlu dikerjakan; yang belum jelas adalah siapa yang perlu tahu.",
            "Kau menahan kabar buruk karena takut disalahkan, bukan karena belum waktunya."
        ),
        "empu" to listOf(
            "Kau tidak curiga tanpa alasan -- kau cuma belum menemukan tempat menuliskan alasannya.",
            "Yang kalian ucapkan sudah jelas. Yang kalian anggap sudah jelas -- itu yang belum.",
            "Kau sanggup menanggung risiko, asal kau tahu persis risiko yang mana.",
            "Semuanya terdengar sepakat, dan justru itu yang membuatmu ingin memeriksanya sekali lagi.",
            "Kau mencatat semuanya rapi, kecuali bagian yang paling perlu dicatat.",
            "Kesepakatan yang tak tertulis selalu terdengar adil sampai salah satu berubah pikiran."
        )
    )

    fun frasaSorotanKartu(hostId: String, neptuTotal: Int): String? {
        val kolam = KOLAM_KARTU_HOST[hostId.trim().lowercase()] ?: return null
        return kolam[Math.floorMod(neptuTotal, kolam.size)]
    }

    const val ATURAN_KUTUB_DIRI =
        "Kutub yang paling sering dipakai belum tentu kutub yang paling menyeimbangkan diri"
    const val RAWAN_KUTUB_DIRI =
        "Terlalu mengandalkan yang sudah kuat, sambil mengabaikan yang sebenarnya menyeimbangkan"

    /**
     * FASE 16 (TAHAP VI, butir "Taut Dua Orang mod 8") — delapan corak keserasian klasik
     * (petung jodoh sisa-bagi-8), NAMANYA SENGAJA TIDAK PERNAH dikirim (lihat rencana:
     * "namanya tetap rahasia, kirim sifatnya saja") — cuma kecenderungan perilakunya.
     * Kategori "Sujanan" tradisional bicara ttg risiko perselingkuhan; diperhalus jadi pola
     * KOMUNIKASI yang bisa dijaga/diperbaiki, bukan tuduhan atau ramalan pasti terhadap
     * pasangan siapa pun (konsisten dengan larangan vonis mutlak & kaidah anti-halusinasi).
     */
    private val FRASA_TAUT_DUA: Map<Int, String> = mapOf(
        1 to "kecenderungan sama-sama butuh ruang terpisah yang cukup besar; kalau tak dikelola sengaja, ruang itu bisa melebar jadi jarak",
        2 to "kecenderungan saling menghormati secara alami, sering jadi rujukan bagi pasangan lain",
        3 to "kecenderungan menemukan ritme yang pas tanpa banyak penyesuaian",
        4 to "kecenderungan melalui masa sulit lebih dulu sebelum menemukan kenyamanan bersama",
        5 to "kecenderungan rezeki dan kemudahan mengalir lancar saat berjalan bersama",
        6 to "kecenderungan lebih sering berselisih pendapat, tapi biasanya cepat pulih",
        7 to "kecenderungan rentan cemburu atau curiga bila komunikasi tidak dijaga tetap terbuka",
        0 to "kecenderungan bertahan lama dengan ketenangan yang konsisten"
    )

    fun frasaTautDua(sisaMod8: Int): String =
        FRASA_TAUT_DUA[sisaMod8] ?: "corak keserasian yang belum terbaca jelas dari data yang ada"

    /** FASE 16, butir "Selisih Bobot A-B" — neraca kuasa dari besar-kecilnya selisih. */
    fun frasaNeracaKuasa(selisih: Int): String = when {
        selisih <= 2 -> "Neraca kuasa antara kalian relatif seimbang, tak ada pihak yang jauh lebih dominan"
        selisih <= 5 -> "Neraca kuasa antara kalian sedikit berat sebelah, satu pihak cenderung lebih memegang kendali"
        else -> "Neraca kuasa antara kalian cukup timpang, satu pihak cenderung jauh lebih memegang kendali dari yang lain"
    }

    /** FASE 16, butir "Resonansi" — titik kemiripan hari/pasaran kelahiran yang sama. */
    const val FRASA_RESONANSI_HARI =
        "Kalian lahir di putaran hari yang sama -- ada satu ritme dasar yang terasa akrab sejak awal"
    const val FRASA_RESONANSI_PASARAN =
        "Kalian berbagi pasaran kelahiran yang sama -- ada satu getaran dasar yang terasa saling mengenali"
}
