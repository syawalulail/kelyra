package com.example.kelyra.data.astrology

import java.util.Calendar
import java.util.Date
import kotlin.math.abs

/**
 * Engine Knowledge Deterministik 100% Offline & Rule-Based.
 * Mengolah input user (tanggal lahir, jam, target) menjadi Data Primer terstruktur
 * berdasarkan kumpulan dataset Lontar Kasepuhan yang telah disaring.
 */
object KelyraDeterministicKnowledgeEngine {

    private val knowledgeList: List<LontarEntity> by lazy {
        loadKnowledgeBase()
    }

    private val knowledgeByCode: Map<String, LontarEntity> by lazy {
        knowledgeList.associateBy { it.kode }
    }

    fun getAllEntities(): List<LontarEntity> = knowledgeList

    fun getEntityByCode(code: String): LontarEntity? = knowledgeByCode[code]

    /**
     * FASE 27 — Julian Day Number untuk 1 Januari 1900, jangkar siklus 5 pasaran.
     *
     * Jangkarnya SENDIRI tidak berubah dari sebelumnya (kode lama juga memakai 1 Jan 1900 =
     * Senin Pahing, dan itu memang benar — terverifikasi silang dengan 17 Agustus 1945 =
     * Jum'at Legi). Yang berubah hanya CARA menghitung jaraknya: dari selisih milidetik
     * [Calendar] menjadi selisih JDN. Lihat catatan bug lengkap di [extractPrimaryData].
     */
    private const val JDN_JANGKAR_PASARAN = 2415021L

    // =========================================================================
    // FASE 30 (TAHAP XII) — INFRASTRUKTUR SIFAT ASLI
    //
    // Dipicu oleh audit: 15 dari 28 variabel Data Primer (V_HARI, V_TANGGAL, V_BULAN,
    // V_RANAH_1..4, dst) diperintahkan ABAIKAN di Tahap 2 -- dan justru variabel itu yang
    // memuat sifat paling personal ("Humoris", "Pandai bicara", "Rentan cemburu"). FASE 31
    // mencabut perintah ABAIKAN itu; fase ini menyiapkan datanya supaya layak dibuka.
    //
    // Dipakai di DUA tempat sekaligus (makanya diletakkan di sini, bukan di dalam salah satu
    // fungsi): perbaikan V_AGREGAT_* yang sudah ada (dedup per-sumber di extractPrimaryData,
    // normalisasi tampilan di appendFrekuensi), dan V_SIFAT_ASLI yang baru di
    // buildDataPrimerJson. V_SIFAT_ASLI mendapat perbaikan LENGKAP (source-aware sejak lahir);
    // V_AGREGAT_* yang lama hanya diwarisi normalisasinya -- membongkar bentuk datanya
    // (List<String> datar) demi keadilan round-robin penuh berarti mengubah tipe
    // PrimaryDeterministicReading yang sudah dipakai luas, risiko yang tidak sepadan untuk
    // mekanisme yang sudah digantikan V_SIFAT_ASLI secara fungsi.
    // =========================================================================

    /** Kata pembuka pengisi yang dibuang HANYA dari kunci pembanding, bukan dari label yang
     *  ditampilkan -- daftar TERTUTUP, sengaja pendek supaya tidak menelan makna. */
    private val KATA_PEMBUKA_PENGISI = listOf(
        "hatinya", "sifatnya", "jika", "orangnya", "dirinya", "biasanya"
    )

    /**
     * Kunci pembanding untuk mengelompokkan sifat yang maknanya sama tapi ditulis beda
     * ("lekas panas" vs "Hatinya lekas panas", "pemarah" vs "Pemarah"). TIDAK memakai
     * pencocokan substring -- itu jebakan tersendiri ("tepat" ada di dalam "tidak tepat"
     * padahal artinya berlawanan). Yang dilakukan di sini murni: huruf kecil, spasi rapi,
     * titik akhir dibuang, dan SATU kata pembuka pengisi di awal kalimat dibuang bila ada.
     */
    internal fun kunciNormalisasi(sifat: String): String {
        var s = sifat.trim().lowercase().trimEnd('.', ' ')
        for (kata in KATA_PEMBUKA_PENGISI) {
            if (s.startsWith("$kata ")) {
                s = s.removePrefix("$kata ").trim()
                break
            }
        }
        return s.replace(Regex("\\s+"), " ")
    }

    /** Satu sumber (satu entitas leksikon) dengan seluruh sifatnya sendiri sudah dilebur
     *  dari entity + varian-nya -- lihat [entitasKeSumberSifat]. */
    internal data class SumberSifat(val idSumber: String, val sifat: List<String>)

    /**
     * Melebur SATU entitas (+ seluruh variannya) jadi satu [SumberSifat], dengan sifat yang
     * bermakna sama di dalam entitas ini sendiri sudah digabung jadi satu (dipilih label
     * terpanjang). Ini yang membuat "per SUMBER, bukan per baris" di [kelompokkanBerjenjang]
     * benar-benar berarti -- tanpa ini, satu entitas gemuk yang menyebut sinonim yang sama
     * berkali-kali di variannya sendiri bisa lolos seolah "banyak sumber independen".
     */
    internal fun entitasKeSumberSifat(idSumber: String, entity: LontarEntity?): SumberSifat {
        if (entity == null) return SumberSifat(idSumber, emptyList())
        val semua = (
            entity.sifatPositif + entity.sifatNegatif +
                entity.varian.flatMap { it.sifatPositif + it.sifatNegatif }
            )
        val dilihat = mutableSetOf<String>()
        val hasil = mutableListOf<String>()
        for (sifat in semua) {
            val kunci = kunciNormalisasi(sifat)
            if (kunci.isBlank() || kunci in dilihat) continue
            dilihat.add(kunci)
            hasil.add(sifat)
        }
        return SumberSifat(idSumber, hasil)
    }

    /**
     * Mengelompokkan sifat lintas sumber dengan kuota BERJENJANG, menggantikan pola lama
     * `sortedByDescending{...}.take(N)` yang buntu di sumber pertama begitu semua nilainya
     * kebetulan 1 (urutan `sortedByDescending` stabil, jadi `take` menghabiskan diri di
     * entitas yang datang paling awal).
     *
     * Urutan kerjanya:
     *  1. Sifat yang bermakna sama DI DALAM satu sumber sudah dilebur oleh
     *     [entitasKeSumberSifat] sebelum sampai di sini.
     *  2. Sifat dengan `dari >= 2` (muncul di >= 2 sumber independen) WAJIB masuk semua --
     *     itu bukti terkuat di seluruh bagan, tidak boleh kalah oleh kebetulan urutan.
     *  3. Sisa kuota diisi sifat singleton (`dari == 1`) BERGILIRAN antar sumber
     *     (round-robin), bukan berurutan sumber pertama duluan.
     */
    internal fun kelompokkanBerjenjang(sumberSumber: List<SumberSifat>, kuota: Int): List<Pair<String, Int>> {
        data class Agregat(var labelTerpanjang: String, val sumberSet: MutableSet<String> = mutableSetOf())

        val peta = LinkedHashMap<String, Agregat>()
        val urutanSumber = mutableListOf<String>()
        for (sumber in sumberSumber) {
            if (sumber.sifat.isEmpty()) continue
            urutanSumber.add(sumber.idSumber)
            for (sifat in sumber.sifat) {
                val kunci = kunciNormalisasi(sifat)
                if (kunci.isBlank()) continue
                val agregat = peta.getOrPut(kunci) { Agregat(sifat) }
                if (sifat.length > agregat.labelTerpanjang.length) agregat.labelTerpanjang = sifat
                agregat.sumberSet.add(sumber.idSumber)
            }
        }

        val wajib = peta.values.filter { it.sumberSet.size >= 2 }
            .map { it.labelTerpanjang to it.sumberSet.size }
        if (wajib.size >= kuota) return wajib.take(kuota)

        val sudahDipakai = wajib.map { it.first }.toSet()
        val singletonPerSumber = urutanSumber.distinct().associateWith { idSumber ->
            peta.values.filter {
                it.sumberSet.size == 1 && it.sumberSet.first() == idSumber && it.labelTerpanjang !in sudahDipakai
            }.map { it.labelTerpanjang }.toMutableList()
        }

        val hasilSingleton = mutableListOf<Pair<String, Int>>()
        val sisaKuota = kuota - wajib.size
        var masihAda = true
        while (hasilSingleton.size < sisaKuota && masihAda) {
            masihAda = false
            for (idSumber in urutanSumber.distinct()) {
                val daftar = singletonPerSumber[idSumber] ?: continue
                if (daftar.isNotEmpty()) {
                    hasilSingleton.add(daftar.removeAt(0) to 1)
                    masihAda = true
                    if (hasilSingleton.size >= sisaKuota) break
                }
            }
        }
        return wajib + hasilSingleton
    }

    /** Satu pasangan konsep berlawanan, dikenali lewat kata kunci -- BUKAN dikarang AI. */
    private data class PasanganLawan(val kataKunciA: List<String>, val kataKunciB: List<String>)

    /**
     * Peta konsep berlawanan terkurasi, dipakai [temukanPasanganBerlawanan] untuk
     * V_SIFAT_ASLI.yang_menyalakan/yang_memadamkan. Sengaja pendek dan sengaja tidak
     * menyebut nama sistem sumber apa pun -- murni kata sifat harian.
     */
    private val PETA_LAWAN_KATA = listOf(
        PasanganLawan(
            listOf("marah", "panas", "meletup", "emosi", "murka"),
            listOf("tenang", "reda", "sabar", "damai", "teduh")
        ),
        PasanganLawan(
            listOf("cepat", "tangkas", "gesit", "tergesa", "sigap"),
            listOf("lambat", "perlahan", "hati-hati", "cermat")
        ),
        PasanganLawan(
            listOf("terbuka", "blak-blakan", "gamblang", "pandai bicara", "banyak bicara"),
            listOf("tertutup", "menyimpan", "pendiam", "rahasia", "diam")
        ),
        PasanganLawan(
            listOf("berani", "nekat", "gagah", "pemberani"),
            listOf("ragu", "waspada", "was-was", "khawatir")
        ),
        PasanganLawan(
            listOf("boros", "royal", "menghambur"),
            listOf("hemat", "berhitung", "teliti", "irit")
        )
    )

    /** Kata negasi yang membatalkan kecocokan kata kunci -- "tidak berani" bukan "berani". */
    private val KATA_NEGASI = listOf("tidak", "bukan", "jangan", "kurang", "tanpa")

    private fun cocokKataKunci(sifat: String, kataKunci: List<String>): Boolean {
        val bawah = sifat.lowercase()
        return kataKunci.any { kata ->
            val idx = bawah.indexOf(kata)
            if (idx < 0) return@any false
            val sebelum = bawah.substring(0, idx).trimEnd()
            KATA_NEGASI.none { negasi -> sebelum.endsWith(negasi) }
        }
    }

    /**
     * Mencari pasangan sifat berlawanan yang MASING-MASING SISINYA berasal dari sumber
     * berbeda. Syarat sumber-berbeda ini yang membedakannya dari facet "berselisih" milik
     * appendVar (yang menandai perlawanan DI DALAM satu entitas) -- ini justru mensyaratkan
     * dua entitas independen yang kebetulan saling melengkapi, bukti yang lebih kuat karena
     * datang dari dua arah perhitungan yang terpisah.
     */
    internal fun temukanPasanganBerlawanan(semuaSumber: List<SumberSifat>): Pair<List<String>, List<String>> {
        val menyalakan = mutableListOf<String>()
        val memadamkan = mutableListOf<String>()
        for (pasangan in PETA_LAWAN_KATA) {
            var kandidatA: Pair<String, String>? = null
            for (sumber in semuaSumber) {
                val sifat = sumber.sifat.firstOrNull { cocokKataKunci(it, pasangan.kataKunciA) }
                if (sifat != null) { kandidatA = sumber.idSumber to sifat; break }
            }
            var kandidatB: Pair<String, String>? = null
            for (sumber in semuaSumber) {
                val sifat = sumber.sifat.firstOrNull { cocokKataKunci(it, pasangan.kataKunciB) }
                if (sifat != null) { kandidatB = sumber.idSumber to sifat; break }
            }
            if (kandidatA != null && kandidatB != null && kandidatA.first != kandidatB.first) {
                menyalakan.add(kandidatA.second)
                memadamkan.add(kandidatB.second)
            }
        }
        return menyalakan to memadamkan
    }

    /** Satu kemungkinan asal ("rumah") untuk satu sifat -- lihat [PETA_ASAL_SIFAT]. */
    internal data class RumahAsal(val gambaran: String, val yangDipelajari: String)

    /**
     * FASE 49 (TAHAP XVIII) — pembalikan PROSPEKTIF dari [RumahAsal], khusus Tingkat Anak
     * (V_USIA < 10). [RumahAsal] menjawab "dari mana sifat ini KEMUNGKINAN berasal"
     * (retrospektif, dewasa). Ini menjawab pertanyaan berbeda: "kondisi seperti apa yang
     * berpotensi MENGUATKAN sifat ini bila terus berulang, dan kondisi seperti apa yang
     * berpotensi MEREDAKANNYA" -- dua kutub untuk SATU sifat yang sama, bukan percabangan
     * "yang mana benar" seperti [RumahAsal] (itu konsep retrospektif, tidak berlaku di sini).
     */
    internal data class RumahPencegahan(val kondisiMenguatkan: String, val kondisiMeredakan: String)

    private data class PolaAsalSifat(
        val kataKunci: List<String>,
        val rumah: List<RumahAsal>,
        val pencegahan: RumahPencegahan
    )

    /**
     * FASE 33 (TAHAP XIII) — peta terkurasi sifat -> 2 kemungkinan asal ("rumah"), BUKAN
     * karangan AI. Alasannya sama seperti PETA_LAWAN_KATA: kalau AI bebas mengarang
     * asal-usul, ia akan mengarang juga untuk sifat yang tidak punya dasar apa pun.
     *
     * SENGAJA PENDEK (delapan sifat) -- hanya untuk sifat yang punya dasar pola populasi
     * yang cukup dikenal untuk dipertanggungjawabkan. Sifat tanpa dasar (humoris, banyak
     * akal, menawan, dst) SENGAJA TIDAK diberi entri di sini; [dugaanAsalUntuk] akan
     * mengembalikan null untuknya, dan itu WAJAR -- bukan kekurangan yang perlu ditambal.
     *
     * Tiap rumah adalah SATU kemungkinan lingkungan asal, ditulis sebagai POLA TINGKAT
     * POPULASI ("orang dengan pola ini biasanya tumbuh di rumah semacam ini"), BUKAN
     * riwayat personal orang ini -- mesin ini tidak tahu riwayat siapa pun. "Rumah" dipakai
     * sebagai kiasan netral yang sengaja TIDAK menyebut peran keluarga spesifik (ayah/ibu/
     * guru/mantan), supaya tidak menuding satu orang tertentu sebagai penyebab.
     */
    private val PETA_ASAL_SIFAT: List<PolaAsalSifat> = listOf(
        PolaAsalSifat(
            kataKunci = listOf("haus pujian", "senang pujian", "senang sanjungan", "suka disanjung", "senang dipuji"),
            rumah = listOf(
                RumahAsal("rumah yang pujiannya jarang keluar", "kau belajar bahwa dilihat itu harus diusahakan"),
                RumahAsal("rumah yang pujiannya berlimpah lalu tiba-tiba berhenti", "kau masih mencari ke mana perginya")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana pengakuan datang jarang atau berhenti tiba-tiba, sehingga rasa dilihat harus terus diusahakan atau dicari-cari.",
                kondisiMeredakan = "Kondisi di mana pengakuan diberikan wajar dan teratur, tanpa harus diperjuangkan atau menunggu diperhatikan lebih dulu."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("lekas panas", "pemarah", "sumbu pendek", "mudah marah", "hatinya lekas panas"),
            rumah = listOf(
                RumahAsal("rumah yang marahnya besar tapi jarang didengar", "kau belajar bahwa suara harus dikeraskan dulu baru ditanggapi"),
                RumahAsal("rumah yang tenang di permukaan tapi tegang di bawahnya", "kau belajar membaca ketegangan sebelum sempat diucapkan siapa pun")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana kekesalan kecil jarang benar-benar ditanggapi sampai suaranya dikeraskan, atau ketegangan dipendam sampai tiba-tiba meledak.",
                kondisiMeredakan = "Kondisi di mana kekesalan kecil boleh disuarakan sewajarnya dan segera ditanggapi, sebelum sempat menumpuk."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("menyimpan rahasia", "tertutup", "pendiam", "banyak menyimpan"),
            rumah = listOf(
                RumahAsal("rumah yang isi hatinya jarang ditanya", "kau belajar menyimpan sendiri karena memang tidak ada yang bertanya"),
                RumahAsal("rumah yang keterbukaan pernah dibalas dengan penilaian", "kau belajar bahwa aman itu berarti diam")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana isi hati jarang ditanya, atau keterbukaan pernah dibalas dengan penilaian.",
                kondisiMeredakan = "Kondisi di mana bercerita disambut tanpa dihakimi, dan ditanya lebih dulu tanpa harus menunggu diminta."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("rentan cemburu", "mudah cemburu", "cemburuan"),
            rumah = listOf(
                RumahAsal("rumah yang perhatian terasa terbatas dan harus diperebutkan", "kau belajar was-was begitu perhatian itu terasa terbagi"),
                RumahAsal("rumah yang seseorang penting pernah pergi tanpa penjelasan", "kau belajar mencari tanda-tanda kepergian sebelum sempat terjadi lagi")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana perhatian terasa terbatas dan harus diperebutkan, atau kepergian seseorang penting pernah terjadi tanpa penjelasan.",
                kondisiMeredakan = "Kondisi di mana perhatian terasa cukup dan konsisten, serta ketidakhadiran selalu disertai penjelasan yang jelas."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("sulit menerima kalah", "tidak senang ada yang melebihi", "gengsi tinggi"),
            rumah = listOf(
                RumahAsal("rumah yang penghargaan hanya datang untuk yang nomor satu", "kau belajar bahwa kalah berarti tidak terlihat sama sekali"),
                RumahAsal("rumah yang penuh perbandingan antar sesama", "kau belajar mengukur dirimu lewat siapa yang di depanmu")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana penghargaan hanya datang untuk yang nomor satu, atau perbandingan antar sesama jadi kebiasaan sehari-hari.",
                kondisiMeredakan = "Kondisi di mana usaha dihargai terlepas dari hasil akhirnya, dan perbandingan dengan orang lain jarang dipakai sebagai ukuran."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("gampang meremehkan", "kritis mencela", "suka mencela"),
            rumah = listOf(
                RumahAsal("rumah yang standar tingginya dipakai untuk semua orang, termasuk dirimu sendiri", "kau belajar menilai cepat sebagai cara melindungi diri dari kecewa"),
                RumahAsal("rumah yang penilaian tajam adalah bahasa kasih sayangnya", "kau belajar bahwa mengomentari berarti peduli, bukan menyerang")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana standar tinggi dipakai untuk menilai semua orang termasuk diri sendiri, atau penilaian tajam jadi cara menunjukkan peduli.",
                kondisiMeredakan = "Kondisi di mana kekurangan ditanggapi dengan sabar, dan kepedulian ditunjukkan tanpa perlu mengomentari kekurangan orang lain."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("terlalu mengalah", "over-kompromistis", "kekurangan ketegasan", "sulit menolak"),
            rumah = listOf(
                RumahAsal("rumah yang damai lebih dihargai daripada benar", "kau belajar mengalah lebih dulu sebelum sempat berselisih"),
                RumahAsal("rumah yang menyuarakan keberatan pernah dibalas dengan penolakan", "kau belajar menyimpan keberatanmu sendiri supaya tetap diterima")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana damai lebih dihargai daripada benar, atau menyuarakan keberatan pernah dibalas dengan penolakan.",
                kondisiMeredakan = "Kondisi di mana keberatan boleh disuarakan tanpa risiko ditolak, dan perbedaan pendapat dianggap wajar."
            )
        ),
        PolaAsalSifat(
            kataKunci = listOf("sulit meminta tolong", "menahan lelah sendiri", "menanggung sendirian"),
            rumah = listOf(
                RumahAsal("rumah yang meminta tolong dibaca sebagai gagal mengurus diri", "kau belajar menanggung dulu sebelum sempat mengeluh"),
                RumahAsal("rumah yang bantuan datang lebih cepat kalau kau tidak memintanya", "kau belajar diam-diam menunggu, bukan menyuarakan kebutuhan")
            ),
            pencegahan = RumahPencegahan(
                kondisiMenguatkan = "Kondisi di mana meminta tolong dibaca sebagai gagal mengurus diri, atau bantuan baru datang setelah diam-diam menunggu cukup lama.",
                kondisiMeredakan = "Kondisi di mana meminta tolong dianggap wajar dan segera direspons, tanpa harus menunggu atau memendam dulu."
            )
        )
    )

    /**
     * Mencari dugaan asal untuk SATU sifat, lewat pencocokan kata kunci (bukan kecocokan
     * persis) -- supaya varian frasa leksikon ("Senang pujian" vs "senang sanjungan") tetap
     * tertangkap sebagai konsep yang sama. Pakai [cocokKataKunci] yang sama dengan
     * PETA_LAWAN_KATA, termasuk penjaga negasinya.
     */
    internal fun dugaanAsalUntuk(sifat: String): List<RumahAsal>? =
        PETA_ASAL_SIFAT.firstOrNull { cocokKataKunci(sifat, it.kataKunci) }?.rumah

    /**
     * FASE 49 (TAHAP XVIII) — pembalikan PROSPEKTIF [dugaanAsalUntuk], khusus Tingkat Anak
     * (V_USIA < 10). Memakai PETA yang SAMA (kata kunci & pencocokan identik) -- satu
     * sumber kebenaran, dua cara membaca. Mengembalikan null untuk sifat yang sama persis
     * dengan [dugaanAsalUntuk] (peta sengaja pendek, delapan sifat).
     */
    internal fun dugaanPencegahanUntuk(sifat: String): RumahPencegahan? =
        PETA_ASAL_SIFAT.firstOrNull { cocokKataKunci(sifat, it.kataKunci) }?.pencegahan

    // =========================================================================
    // PARSER & EKSTRAKTOR DATA PRIMER DETERMINISTIK
    // =========================================================================

    fun extractPrimaryData(
        birthDateStr: String,
        birthTimeStr: String = "",
        targetBirthDateStr: String = ""
    ): PrimaryDeterministicReading {
        val (year, month, day) = parseDate(birthDateStr)
        val cal = Calendar.getInstance().apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Hitung Hari & Pasaran
        val dayOfWeekIndex = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sunday, 2 = Monday, ...
        val dinoNames = listOf("Ahad", "Senin", "Selasa", "Rabu", "Kamis", "Jum'at", "Sabtu")
        val dinoNeptuValues = listOf(5, 4, 3, 7, 8, 6, 9)
        val dinoIndex = (dayOfWeekIndex - 1 + 7) % 7
        val dino = dinoNames[dinoIndex]
        val neptuDino = dinoNeptuValues[dinoIndex]

        // Siklus 5 Pasaran — dihitung dari Julian Day Number, BUKAN selisih milidetik Calendar.
        //
        // BUG LAMA (diperbaiki di FASE 27). Sebelumnya jaraknya dihitung begini:
        //     val baseCal = ... set(1900, 0, 1, 12, 0, 0)   // 1 Jan 1900 = Senin Pahing
        //     val diffDays = (cal.timeInMillis - baseCal.timeInMillis) / (24*60*60*1000L)
        // Selisih antara dua "pukul 12.00 waktu lokal" TIDAK selalu kelipatan bulat 24 jam:
        // begitu offset zona kedua tanggal berbeda, sisanya 1 jam (atau 7-20 menit) lalu
        // pembagian bulat memangkasnya menjadi kurang satu hari. Akibatnya pasaran meleset
        // satu langkah — dan melesetnya BERPINDAH-PINDAH, bukan konstan:
        //   - Zona Asia/Jakarta: salah untuk kelahiran 1924-01-01 s/d 1963-12-31 (dua kali
        //     Indonesia mengubah offsetnya, +07:07 -> +07:20 -> +07:00).
        //   - Zona ber-DST (mis. Eropa/Amerika): salah untuk tanggal mana pun yang jatuh di
        //     musim DST, termasuk tanggal masa kini — sehingga tanggal lahir yang sama bisa
        //     memberi hasil berbeda di dua perangkat.
        // Terverifikasi: 17 Agustus 1945 seharusnya Jum'at LEGI (Proklamasi RI), kode lama
        // menghasilkan Jum'at Kliwon.
        //
        // JDN adalah nomor hari kalender murni — tanpa jam, tanpa zona, tanpa DST. JANGAN
        // dikembalikan ke Calendar. Jangkarnya tidak berubah: [JDN_JANGKAR_PASARAN] = JDN
        // 1 Jan 1900, jadi indeks 0 tetap "Pahing" persis seperti semula.
        val jdn = KelyraAstrologyCalculator.getJulianDayNumber(year, month, day)
        // Pengganti langsung `diffDays` yang lama: jumlah hari sejak jangkar, tapi dihitung
        // benar. Dipakai juga oleh siklus wuku di bawah, yang dulu ikut memakai `diffDays`
        // dan karenanya ikut mengidap bug yang sama.
        val hariSejakJangkar = (jdn - JDN_JANGKAR_PASARAN).toInt()
        val pasaranNames = listOf("Pahing", "Pon", "Wage", "Kliwon", "Legi")
        val pasaranNeptuValues = listOf(9, 7, 4, 8, 5)
        val pasaranIdx = ((hariSejakJangkar % 5) + 5) % 5
        val pasaran = pasaranNames[pasaranIdx]
        val neptuPasaran = pasaranNeptuValues[pasaranIdx]

        val neptuTotal = neptuDino + neptuPasaran

        // Entitas Terkait
        val hariEntity = findHariEntity(dino)
        val pasaranEntity = findPasaranEntity(pasaran)
        val wetonGabunganEntity = findWetonGabunganEntity(dino, pasaran)
        val neptuTotalEntity = getEntityByCode("NEPTU_TOTAL_JUMLAH_NEPTU_$neptuTotal")
        val watakNeptuEntity = getEntityByCode("WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_$neptuTotal")
        val bintangNeptuEntity = getEntityByCode("BINTANG_NEPTU_JUMLAH_NEPTU_$neptuTotal")
        
        // Wiji Arah (Sisa Neptu % 5)
        val wijiSisa = when (val s = neptuTotal % 5) {
            0 -> 5
            else -> s
        }
        val wijiArahEntity = findWijiArahEntity(wijiSisa)

        // Pancasuda (Neptu % 7)
        val pancasudaSisa = when (val s = neptuTotal % 7) {
            0 -> 7
            else -> s
        }
        val pancasudaEntity = findPancasudaEntity(neptuTotal, pancasudaSisa)

        // Tanggal Lahir (1-30)
        val safeDay = if (day in 1..30) day else 30
        val tanggalEntity = getEntityByCode("TANGGAL_TANGGAL_$safeDay")

        // Bulan Jawa / Mangsa
        val bulanJawaEntity = findBulanJawaEntity(month)

        // Wuku (Siklus 210 Hari, 30 Wuku)
        //
        // FASE 27 — dulu memakai `diffDays` (selisih milidetik Calendar), jadi ikut kena bug
        // zona waktu yang sama seperti pasaran; kini memakai `hariSejakJangkar` yang dihitung
        // dari JDN. JANGKARNYA SENDIRI TIDAK DIUBAH — perilaku untuk tanggal yang dulu sudah
        // benar tetap sama persis.
        //
        // CATATAN TERBUKA (di luar cakupan FASE 27, belum diverifikasi, sengaja TIDAK
        // disentuh): jangkar ini membuat tiap wuku berganti pada hari SENIN, karena 1 Jan
        // 1900 jatuh hari Senin. Dalam pawukon, satu wuku lazimnya berjalan Minggu (Redite)
        // sampai Sabtu. Kalau kaidah itu yang dipakai, jangkarnya masih meleset. Memperbaiki
        // ini butuh satu tanggal rujukan wuku yang benar-benar tepercaya lebih dulu —
        // menebaknya justru berisiko menukar satu kesalahan dengan kesalahan lain.
        val wukuIndex = ((hariSejakJangkar % 210) + 210) % 210 / 7
        val wukuEntity = findWukuEntity(wukuIndex)

        // Bintang & Nabi berdasar Neptu
        val bintangEntity = findBintangEntity(neptuTotal)
        val nabiEntity = findNabiEntity(neptuTotal)

        // Jam Lahir
        val jamEntity = findJamLahirEntity(dino, birthTimeStr)

        // Data Jodoh (jika target terisi)
        var neptuJodohEntity: LontarEntity? = null
        var neptuJodohBagi5Entity: LontarEntity? = null
        var totalNeptuJodoh = 0
        if (targetBirthDateStr.isNotBlank()) {
            val (ty, tm, td) = parseDate(targetBirthDateStr)
            val tCal = Calendar.getInstance().apply {
                set(ty, tm - 1, td, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val tDayIndex = (tCal.get(Calendar.DAY_OF_WEEK) - 1 + 7) % 7
            val tNeptuDino = dinoNeptuValues[tDayIndex]
            // FASE 27 — bug & perbaikan yang sama persis seperti Pihak A di atas. Pihak B
            // dulu memakai selisih milidetik dari jangkar yang sama, jadi ikut meleset.
            val tJdn = KelyraAstrologyCalculator.getJulianDayNumber(ty, tm, td)
            val tPasaranIdx = (((tJdn - JDN_JANGKAR_PASARAN) % 5 + 5) % 5).toInt()
            val tNeptuPasaran = pasaranNeptuValues[tPasaranIdx]
            val tNeptuTotal = tNeptuDino + tNeptuPasaran

            totalNeptuJodoh = neptuTotal + tNeptuTotal
            val sisa7 = when (val s = totalNeptuJodoh % 7) {
                0 -> 7
                else -> s
            }
            val sisa5 = when (val s = totalNeptuJodoh % 5) {
                0 -> 5
                else -> s
            }
            neptuJodohEntity = findNeptuJodohSisa7(sisa7)
            neptuJodohBagi5Entity = findNeptuJodohSisa5(sisa5)
        }

        // =====================================================================
        // HITUNG DATA PRIMER 2: BAZI 4 PILAR LENGKAP (FOUR PILLARS OF DESTINY)
        // =====================================================================
        val baziProfile = KelyraAstrologyCalculator.calculateBaZiProfile(year, month, day)
        // `jdn` kini dihitung sekali di blok pasaran di atas (FASE 27) — nilainya sama persis,
        // deklarasi ganda di sini dihapus supaya tidak ada dua sumber untuk angka yang sama.
        val dayStemIndex = (((jdn + 9) % 10 + 10) % 10).toInt()
        val dayBranchIndex = (((jdn + 1) % 12 + 12) % 12).toInt()
        val dayStemDef = KelyraAstrologyCalculator.DAY_MASTERS[dayStemIndex]
        val dayBranchEntry = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[dayBranchIndex]
        val stemElements = listOf("Kayu", "Kayu", "Api", "Api", "Tanah", "Tanah", "Logam", "Logam", "Air", "Air")
        val stemPolarities = listOf("Yang (+)", "Yin (-)", "Yang (+)", "Yin (-)", "Yang (+)", "Yin (-)", "Yang (+)", "Yin (-)", "Yang (+)", "Yin (-)")
        val branchElements = listOf("Air", "Tanah", "Kayu", "Kayu", "Tanah", "Api", "Api", "Tanah", "Logam", "Logam", "Tanah", "Air")

        val dayPillarData = BaZiPillarData(
            stemName = dayStemDef.stem,
            stemElement = stemElements[dayStemIndex],
            stemYinYang = stemPolarities[dayStemIndex],
            branchName = dayBranchEntry.first,
            branchAnimal = dayBranchEntry.second,
            branchElement = branchElements[dayBranchIndex],
            naYin = "Poros Diri Sejati (Day Master)"
        )

        val yearOffset = if (month == 1 && day < 20) year - 1 else year
        val yearStemIndex = ((yearOffset - 4) % 10 + 10) % 10
        val yearBranchIndex = ((yearOffset - 4) % 12 + 12) % 12
        val yearPillarData = BaZiPillarData(
            stemName = KelyraAstrologyCalculator.DAY_MASTERS[yearStemIndex].stem,
            stemElement = stemElements[yearStemIndex],
            stemYinYang = stemPolarities[yearStemIndex],
            branchName = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[yearBranchIndex].first,
            branchAnimal = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[yearBranchIndex].second,
            branchElement = branchElements[yearBranchIndex],
            naYin = "Pondasi Leluhur & Karakter Awal"
        )

        val monthBranchIndex = ((month + 1) % 12)
        val monthStemIndex = ((yearStemIndex % 5) * 2 + (month + 1)) % 10
        val monthPillarData = BaZiPillarData(
            stemName = KelyraAstrologyCalculator.DAY_MASTERS[monthStemIndex].stem,
            stemElement = stemElements[monthStemIndex],
            stemYinYang = stemPolarities[monthStemIndex],
            branchName = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[monthBranchIndex].first,
            branchAnimal = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[monthBranchIndex].second,
            branchElement = branchElements[monthBranchIndex],
            naYin = "Pertumbuhan, Karir & Potensi Sosial"
        )

        val hourPillarData: BaZiPillarData? = run {
            if (birthTimeStr.isBlank() || birthTimeStr.contains("tidak", ignoreCase = true) || birthTimeStr.contains("--")) null
            else {
                val hour = birthTimeStr.trim().split(":", "-", " ").firstOrNull()?.toIntOrNull()
                if (hour != null) {
                    val hBranchIndex = ((hour + 1) / 2) % 12
                    val hStemIndex = ((dayStemIndex % 5) * 2 + hBranchIndex) % 10
                    BaZiPillarData(
                        stemName = KelyraAstrologyCalculator.DAY_MASTERS[hStemIndex].stem,
                        stemElement = stemElements[hStemIndex],
                        stemYinYang = stemPolarities[hStemIndex],
                        branchName = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[hBranchIndex].first,
                        branchAnimal = KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS[hBranchIndex].second,
                        branchElement = branchElements[hBranchIndex],
                        naYin = "Karya Puncak & Buah Hasil Kehidupan"
                    )
                } else null
            }
        }

        val isStrong = (dayStemIndex % 2 == 0) || (dayBranchIndex in listOf(2, 3, 5, 6, 8, 9))
        val dayMasterStrength = if (isStrong) "Kuat (Strong Qi)" else "Seimbang / Lentur"
        val favourableElements = if (isStrong) {
            when (stemElements[dayStemIndex]) {
                "Kayu" -> listOf("Api", "Tanah", "Logam")
                "Api" -> listOf("Tanah", "Logam", "Air")
                "Tanah" -> listOf("Logam", "Air", "Kayu")
                "Logam" -> listOf("Air", "Kayu", "Api")
                else -> listOf("Kayu", "Api", "Tanah")
            }
        } else {
            when (stemElements[dayStemIndex]) {
                "Kayu" -> listOf("Air", "Kayu")
                "Api" -> listOf("Kayu", "Api")
                "Tanah" -> listOf("Api", "Tanah")
                "Logam" -> listOf("Tanah", "Logam")
                else -> listOf("Logam", "Air")
            }
        }

        val baziCalculated = BaZiCalculatedData(
            yearPillar = yearPillarData,
            monthPillar = monthPillarData,
            dayPillar = dayPillarData,
            hourPillar = hourPillarData,
            dayMasterStem = dayStemDef.stem,
            dayMasterElement = stemElements[dayStemIndex],
            dayMasterYinYang = stemPolarities[dayStemIndex],
            dayMasterArchetype = dayStemDef.archetypeId,
            dayMasterStrength = dayMasterStrength,
            spousePalaceBranch = dayBranchEntry.first,
            spousePalaceAnimal = dayBranchEntry.second,
            spousePalaceDynamic = "Istana Pasangan bernanung di ${dayBranchEntry.first} (${dayBranchEntry.second}), mencerminkan relasi yang harmonis dan setia.",
            tenGodsDominance = "Dinamika Output (Bakat) & Wealth (Pintu Rezeki)",
            favourableElements = favourableElements,
            wealthCapacityDescription = dayStemDef.wealthProfileId,
            careerSectorsDescription = dayStemDef.favourableIndustriesId
        )

        // Entitas BaZi Lontar
        val dayMasterEntity = findDayMasterEntity(dayStemDef.stem)
        val shioTahunEntity = findShioCabangBumiEntity(yearPillarData.branchName, yearPillarData.branchAnimal)
        val wuXingEntity = findWuXingEntity(stemElements[dayStemIndex])
        val tenGodsEntity = findTenGodsEntity("OUTPUT")
        val spousePalaceEntity = findSpousePalaceEntity()
        val pilarTahunEntity = findBaZiPillarEntity("TAHUN")
        val pilarBulanEntity = findBaZiPillarEntity("BULAN")
        val pilarHariEntity = findBaZiPillarEntity("HARI")
        val pilarJamEntity = if (hourPillarData != null) findBaZiPillarEntity("JAM") else null

        // Agregasi Karakter Positif & Negatif (Primbon + BaZi)
        val allEntities = listOfNotNull(
            hariEntity, pasaranEntity, wetonGabunganEntity, neptuTotalEntity,
            watakNeptuEntity, bintangNeptuEntity, wijiArahEntity, pancasudaEntity,
            tanggalEntity, bulanJawaEntity, wukuEntity, bintangEntity, nabiEntity,
            jamEntity, neptuJodohEntity, neptuJodohBagi5Entity,
            dayMasterEntity, shioTahunEntity, wuXingEntity, tenGodsEntity,
            spousePalaceEntity, pilarTahunEntity, pilarBulanEntity, pilarHariEntity, pilarJamEntity
        )

        val posList = mutableListOf<String>()
        val negList = mutableListOf<String>()
        val untungList = mutableListOf<String>()
        val rawanList = mutableListOf<String>()

        // FASE 30 — dedup PER ENTITAS sebelum diratakan ke daftar gabungan. Sebelumnya satu
        // entitas gemuk (mis. hariEntity dengan 5 varian) bisa menyumbang sinonim yang sama
        // persis berkali-kali ("lekas panas" + "Hatinya lekas panas" + dst), membuat
        // appendFrekuensi() salah menganggap itu "banyak bukti independen" padahal cuma satu
        // entitas bicara berulang. Sekarang tiap entitas menyumbang tiap sifat MAKSIMAL
        // sekali (dipilih frasa terpanjangnya), jadi hitungan frekuensi di appendFrekuensi
        // benar-benar mewakili "berapa entitas berbeda", bukan "berapa baris teks".
        fun sifatUnikEntitas(pos: List<String>, neg: List<String>): Pair<List<String>, List<String>> {
            val dilihat = mutableSetOf<String>()
            val posUnik = mutableListOf<String>()
            val negUnik = mutableListOf<String>()
            for (s in pos) {
                val k = kunciNormalisasi(s)
                if (k.isBlank() || k in dilihat) continue
                dilihat.add(k); posUnik.add(s)
            }
            for (s in neg) {
                val k = kunciNormalisasi(s)
                if (k.isBlank() || k in dilihat) continue
                dilihat.add(k); negUnik.add(s)
            }
            return posUnik to negUnik
        }

        for (e in allEntities) {
            val posGabung = e.sifatPositif + e.varian.flatMap { it.sifatPositif }
            val negGabung = e.sifatNegatif + e.varian.flatMap { it.sifatNegatif }
            val (posUnik, negUnik) = sifatUnikEntitas(posGabung, negGabung)
            posList.addAll(posUnik)
            negList.addAll(negUnik)
            e.arahUntung?.let { untungList.add(it) }
            e.arahRawan?.let { rawanList.add(it) }
            for (v in e.varian) {
                v.arahUntung?.let { untungList.add(it) }
                v.arahRawan?.let { rawanList.add(it) }
            }
        }

        return PrimaryDeterministicReading(
            birthDate = birthDateStr,
            birthTime = birthTimeStr,
            dino = dino,
            pasaran = pasaran,
            neptuDino = neptuDino,
            neptuPasaran = neptuPasaran,
            neptuTotal = neptuTotal,
            dayNumber = day,
            monthNumber = month,
            yearNumber = year,
            hariEntity = hariEntity,
            pasaranEntity = pasaranEntity,
            wetonGabunganEntity = wetonGabunganEntity,
            neptuTotalEntity = neptuTotalEntity,
            watakNeptuEntity = watakNeptuEntity,
            bintangNeptuEntity = bintangNeptuEntity,
            wijiArahEntity = wijiArahEntity,
            pancasudaEntity = pancasudaEntity,
            tanggalEntity = tanggalEntity,
            bulanJawaEntity = bulanJawaEntity,
            wukuEntity = wukuEntity,
            bintangEntity = bintangEntity,
            nabiEntity = nabiEntity,
            jamKelahiranEntity = jamEntity,
            targetBirthDate = targetBirthDateStr,
            neptuJodohEntity = neptuJodohEntity,
            neptuJodohBagi5Entity = neptuJodohBagi5Entity,
            totalNeptuJodoh = totalNeptuJodoh,
            baziData = baziCalculated,
            baziProfile = baziProfile,
            dayMasterEntity = dayMasterEntity,
            shioTahunEntity = shioTahunEntity,
            baziWuXingEntity = wuXingEntity,
            baziTenGodsEntity = tenGodsEntity,
            baziSpousePalaceEntity = spousePalaceEntity,
            baziPillarTahunEntity = pilarTahunEntity,
            baziPillarBulanEntity = pilarBulanEntity,
            baziPillarHariEntity = pilarHariEntity,
            baziPillarJamEntity = pilarJamEntity,
            // FASE 12 — .distinct() dibuang: kalau satu sifat muncul dari 5 entitas berbeda
            // (mis. "Ihlas" muncul di HARI_AHAD, PASARAN_LEGI, dan seterusnya), pengulangan
            // itu SENDIRI adalah bobot bukti yang gratis -- .distinct() dulu membuang
            // informasi itu sebelum sempat dipakai. buildDataPrimerJson() yang menghitung
            // frekuensinya (lihat appendFrekuensi), bukan di sini.
            agregatSifatPositif = posList,
            agregatSifatNegatif = negList,
            agregatArahUntung = untungList,
            agregatArahRawan = rawanList
        )
    }

    /**
     * Membangun format DATA_PRIMER JSON murni sesuai spesifikasi KELYRA Tahap 2 v3
     * Menggabungkan Primbon Nusantara (Bobot 100) + BaZi 4 Pilar (Bobot 90)
     */
    /**
     * Susulan 2026-09-22 -- DATA_PRIMER wajib menaati aturan yang dipaksakan
     * promptnya sendiri.
     *
     * TEMUAN, diukur dari 120 tanggal lahir: 94 di antaranya (78%) menyuapkan ke
     * AI nilai yang memuat kata yang DILARANG oleh UJI NASIB MUTLAK di
     * `MASTER_SYSTEM_PROMPT_TAHAP2` -- "Selalu mengingat budi baik", "Selalu
     * menemukan kemudahan dan kemuliaan hidup", "Selalu salah", "Selalu
     * selamat.", "cita-cita yang tak pernah padam". Modelnya diperintahkan
     * jangan pernah menulis vonis mutlak, lalu diberi bahan mentah berisi vonis
     * mutlak. Ia harus memilih: menulis ulang (kerja tambahan, berisiko
     * menggeser makna) atau menggemakannya (melanggar aturan).
     *
     * Dilunakkan di SATU titik -- [appendVar], satu-satunya pintu keluar nilai ke
     * JSON -- supaya tak ada jalur yang terlewat.
     *
     * ⚠️ Batas kata WAJIB. Versi pertama pengukuran saya memakai `contains`
     * biasa dan menandai "kepastian" sebagai pelanggaran karena memuat "pasti";
     * kalau itu ikut diganti, hasilnya "dermaga kebesar kemungkinanan".
     */
    private val POLA_MUTLAK: List<Pair<Regex, String>> = listOf(
        Regex("\\btidak pernah\\b", RegexOption.IGNORE_CASE) to "jarang",
        Regex("\\btak pernah\\b", RegexOption.IGNORE_CASE) to "jarang",
        Regex("\\bselalu\\b", RegexOption.IGNORE_CASE) to "cenderung",
        Regex("\\bpasti\\b", RegexOption.IGNORE_CASE) to "besar kemungkinan"
    )

    internal fun lunakkanMutlak(teks: String): String {
        var hasil = teks
        POLA_MUTLAK.forEach { (pola, ganti) ->
            hasil = pola.replace(hasil) { m ->
                // Pertahankan huruf kapital awal kalau aslinya kapital.
                if (m.value.firstOrNull()?.isUpperCase() == true) ganti.replaceFirstChar { it.uppercase() }
                else ganti
            }
        }
        return hasil
    }

    fun buildDataPrimerJson(
        primaryA: PrimaryDeterministicReading,
        primaryB: PrimaryDeterministicReading? = null,
        activeOptionalGroups: List<String> = listOf("kelompok_5", "kelompok_6", "kelompok_8")
    ): String {
        val isTwoPeople = primaryB != null && primaryA.targetBirthDate.isNotBlank()
        val sb = StringBuilder()
        sb.append("{\n")

        // FASE 11 — sebelumnya appendVar hanya membaca field TINGKAT ATAS entity, dan
        // 28 entitas (56 varian) yang seluruh wataknya ada di dalam entity.varian[] (mis.
        // HARI_AHAD, semua LAINNYA_*_PAHING) menyumbang NOL ke Data Primer. Sekarang varian
        // digabung ke sifat/arah tingkat atas. Bila satu frasa muncul sebagai sifat_positif
        // pada satu sumber (top-level atau salah satu varian) DAN sifat_negatif pada sumber
        // lain milik entitas yang SAMA, itu bukan kesalahan data untuk diratakan diam-diam —
        // ditandai "berselisih": true, bahan sah untuk Tahap 2 menulis field sebagai
        // "butuh_kondisi_pemisah" (dua sisi + kondisi pemisahnya), bukan kesimpulan tunggal.
        fun appendVar(name: String, entity: LontarEntity?, rules: String? = null, pos: List<String>? = null, neg: List<String>? = null, arahUntung: String? = null, arahRawan: String? = null, isLast: Boolean = false) {
            val posDariVarian = entity?.varian?.flatMap { it.sifatPositif } ?: emptyList()
            val negDariVarian = entity?.varian?.flatMap { it.sifatNegatif } ?: emptyList()
            val untungDariVarian = entity?.varian?.mapNotNull { it.arahUntung } ?: emptyList()
            val rawanDariVarian = entity?.varian?.mapNotNull { it.arahRawan } ?: emptyList()

            val pList = (pos ?: ((entity?.sifatPositif ?: emptyList()) + posDariVarian).distinct()).map { lunakkanMutlak(it) }
            val nList = (neg ?: ((entity?.sifatNegatif ?: emptyList()) + negDariVarian).distinct()).map { lunakkanMutlak(it) }
            val ruleStr = (rules ?: entity?.aturan)?.let { lunakkanMutlak(it) }
            val untungStr = (arahUntung ?: (listOfNotNull(entity?.arahUntung) + untungDariVarian).firstOrNull())?.let { lunakkanMutlak(it) }
            val rawanStr = (arahRawan ?: (listOfNotNull(entity?.arahRawan) + rawanDariVarian).firstOrNull())?.let { lunakkanMutlak(it) }

            // Perselisihan hanya bermakna bila appendVar benar-benar menggabungkan dari
            // entity (pos/neg TIDAK dioverride manual oleh pemanggil) — kalau pemanggil
            // sudah menentukan pos/neg sendiri, itu bukan gabungan varian lagi.
            val berselisih = pos == null && neg == null && pList.any { it in nList }

            sb.append("  \"$name\": {\n")
            sb.append("    \"sifat_positif\": ${if (pList.isNotEmpty()) pList.joinToString(prefix = "[\"", separator = "\", \"", postfix = "\"]") else "null"},\n")
            sb.append("    \"sifat_negatif\": ${if (nList.isNotEmpty()) nList.joinToString(prefix = "[\"", separator = "\", \"", postfix = "\"]") else "null"},\n")
            sb.append("    \"aturan\": ${if (!ruleStr.isNullOrBlank()) "\"${ruleStr.replace("\"", "\\\"")}\"" else "null"},\n")
            sb.append("    \"arah_untung\": ${if (!untungStr.isNullOrBlank()) "\"${untungStr.replace("\"", "\\\"")}\"" else "null"},\n")
            sb.append("    \"arah_rawan\": ${if (!rawanStr.isNullOrBlank()) "\"${rawanStr.replace("\"", "\\\"")}\"" else "null"}")
            if (berselisih) {
                sb.append(",\n    \"berselisih\": true\n")
            } else {
                sb.append("\n")
            }
            sb.append("  }${if (!isLast) "," else ""}\n")
        }

        val suffixA = if (isTwoPeople) "_A" else ""
        val baziA = primaryA.baziData

        // FASE 48 (TAHAP XVIII) — dihitung di sini (bukan di dekat penutup JSON) supaya
        // appendAsalSifat() di bawah bisa membaca usia Pihak A untuk mencabangkan bentuk
        // V_ASAL_SIFAT (asal vs pencegahan, FASE 49) SEBELUM field itu ditulis.
        val usiaPihakA = Calendar.getInstance().get(Calendar.YEAR) - primaryA.yearNumber

        // FASE 4 — entitas ranah per pilar (bukan entitas generik BAZI_PILAR_*, yang tidak
        // punya sifat sama sekali) sehingga V_RANAH_1/BULAN/HARI/JAM benar-benar berisi
        // sifat yang personal, tanpa perlu menyebut nama batang/cabang/shio-nya.
        fun entitasRanah(pilar: BaZiPillarData?): LontarEntity? =
            pilar?.let { findShioCabangBumiEntity(it.branchName, it.branchAnimal) }

        // FASE 12 — ringkasan frekuensi. Sifat yang muncul dari BANYAK entitas berbeda
        // (hari, pasaran, wuku, poros diri, dst -- semuanya independen satu sama lain)
        // adalah bobot bukti alami yang sudah gratis tersedia, dulu dibuang oleh
        // .distinct() sebelum sempat dipakai. "muncul_dari" = berapa entitas berbeda yang
        // menyebut sifat ini; TIDAK menyebut nama entitasnya (itu bagian dari metode yang
        // dirahasiakan) -- cuma angkanya.
        //
        // FASE 30 — dikelompokkan lewat kunci ternormalisasi (lihat kunciNormalisasi), bukan
        // string apa adanya. Dulu "pemarah" dan "Pemarah" dihitung sebagai dua sifat
        // berbeda, jadi tidak pernah mencapai muncul_dari=2 walau maknanya identik. Label
        // yang ditampilkan tetap varian terpanjang yang pernah muncul, bukan kunci
        // ternormalisasinya sendiri. Dedup DI DALAM satu entitas sudah dikerjakan lebih dulu
        // di extractPrimaryData() (lihat sifatUnikEntitas), jadi angka di sini sudah benar
        // mewakili jumlah entitas, bukan jumlah baris teks.
        fun appendFrekuensi(nama: String, daftar: List<String>, ambilTerbanyak: Int = 6, isLast: Boolean = false) {
            data class Agregat(var labelTerpanjang: String, var hitung: Int = 0)
            val peta = LinkedHashMap<String, Agregat>()
            for (sifat in daftar) {
                val kunci = kunciNormalisasi(sifat)
                if (kunci.isBlank()) continue
                val agregat = peta.getOrPut(kunci) { Agregat(sifat) }
                if (sifat.length > agregat.labelTerpanjang.length) agregat.labelTerpanjang = sifat
                agregat.hitung++
            }
            val terhitung = peta.values
                .sortedByDescending { it.hitung }
                .take(ambilTerbanyak)

            sb.append("  \"$nama\": ")
            if (terhitung.isEmpty()) {
                sb.append("null")
            } else {
                sb.append("[\n")
                terhitung.forEachIndexed { i, agregat ->
                    val koma = if (i < terhitung.size - 1) "," else ""
                    val sifatAman = agregat.labelTerpanjang.replace("\"", "\\\"")
                    sb.append("    {\"sifat\": \"$sifatAman\", \"muncul_dari\": ${agregat.hitung}}$koma\n")
                }
                sb.append("  ]")
            }
            sb.append(if (!isLast) ",\n" else "\n")
        }

        // FASE 30 — V_SIFAT_ASLI: dua laci (kentara/tersimpan) memakai kelompokkanBerjenjang
        // di atas (source-aware sejak lahir, kuota berjenjang penuh -- lihat catatan di
        // definisi fungsinya), plus pasangan berlawanan lintas sumber. Ditulis sebagai
        // closure lokal (bukan fungsi top-level) karena butuh akses langsung ke `sb`, sama
        // seperti appendVar/appendFrekuensi di atas.
        val KUOTA_SIFAT_ASLI = 6
        // FASE 33 — sekarang MENGEMBALIKAN gabungan label kentara+tersimpan, supaya
        // appendAsalSifat() di bawah bisa memakainya sebagai daftar kandidat tanpa
        // menghitung ulang kelompokkanBerjenjang() (fungsi murni, tapi tak perlu dipanggil
        // dua kali untuk hasil yang sama persis).
        fun appendSifatAsli(nama: String, kentaraSumber: List<SumberSifat>, tersimpanSumber: List<SumberSifat>, isLast: Boolean = false): List<String> {
            val kentara = kelompokkanBerjenjang(kentaraSumber, KUOTA_SIFAT_ASLI)
            val tersimpan = kelompokkanBerjenjang(tersimpanSumber, KUOTA_SIFAT_ASLI)
            val (menyalakan, memadamkan) = temukanPasanganBerlawanan(kentaraSumber + tersimpanSumber)

            fun tulisSifatDari(daftar: List<Pair<String, Int>>): String {
                if (daftar.isEmpty()) return "null"
                return daftar.joinToString(prefix = "[\n", separator = ",\n", postfix = "\n    ]") { (sifat, dari) ->
                    "      {\"sifat\": \"${sifat.replace("\"", "\\\"")}\", \"dari\": $dari}"
                }
            }
            fun tulisTeks(daftar: List<String>): String {
                if (daftar.isEmpty()) return "null"
                return daftar.joinToString(prefix = "[", separator = ", ", postfix = "]") { "\"${it.replace("\"", "\\\"")}\"" }
            }

            val semuaKosong = kentara.isEmpty() && tersimpan.isEmpty() && menyalakan.isEmpty() && memadamkan.isEmpty()
            sb.append("  \"$nama\": ")
            if (semuaKosong) {
                sb.append("null")
            } else {
                sb.append("{\n")
                sb.append("    \"kentara\": ${tulisSifatDari(kentara)},\n")
                sb.append("    \"tersimpan\": ${tulisSifatDari(tersimpan)},\n")
                sb.append("    \"yang_menyalakan\": ${tulisTeks(menyalakan)},\n")
                sb.append("    \"yang_memadamkan\": ${tulisTeks(memadamkan)}\n")
                sb.append("  }")
            }
            sb.append(if (!isLast) ",\n" else "\n")
            return kentara.map { it.first } + tersimpan.map { it.first }
        }

        // FASE 33 — V_ASAL_SIFAT. HANYA untuk Pihak A (lihat catatan panjang di
        // PETA_ASAL_SIFAT & dugaanAsalUntuk): menebak asal-usul orang yang tidak hadir dan
        // tidak bisa membantah melewati batas yang sama dijaga RUMUS KEMAMPUAN (FASE 32).
        // Sengaja TIDAK ada versi "$suffixB" -- bukan kelalaian, keputusan sadar.
        //
        // Kandidat dibatasi 3 supaya Tahap 2 punya ruang MEMILIH (bukan cuma menerima satu-
        // satunya opsi) -- lihat instruksi Kelompok 12 di MASTER_SYSTEM_PROMPT_TAHAP2 soal
        // kriteria pemilihannya.
        // FASE 49 (TAHAP XVIII) — bercabang menurut usiaPihakA: Tingkat Anak (< 10) dapat
        // bentuk PENCEGAHAN (prospektif, kondisi_menguatkan/kondisi_meredakan), tingkat
        // lain tetap bentuk ASAL (retrospektif, rumah). Field JSON-nya tetap SATU nama
        // ("V_ASAL_SIFAT"/"$nama") -- dua bentuk tergantung usia, bukan variabel baru.
        fun appendAsalSifat(nama: String, kandidatSifat: List<String>, isLast: Boolean = false) {
            sb.append("  \"$nama\": ")
            if (usiaPihakA < 10) {
                val kandidat = kandidatSifat
                    .mapNotNull { sifat -> dugaanPencegahanUntuk(sifat)?.let { sifat to it } }
                    .distinctBy { it.first }
                    .take(3)
                if (kandidat.isEmpty()) {
                    sb.append("null")
                } else {
                    sb.append("[\n")
                    kandidat.forEachIndexed { i, (sifat, pencegahan) ->
                        val koma = if (i < kandidat.size - 1) "," else ""
                        val sifatAman = sifat.replace("\"", "\\\"")
                        val menguatkanAman = pencegahan.kondisiMenguatkan.replace("\"", "\\\"")
                        val meredakanAman = pencegahan.kondisiMeredakan.replace("\"", "\\\"")
                        sb.append("    {\"sifat\": \"$sifatAman\", \"kondisi_menguatkan\": \"$menguatkanAman\", \"kondisi_meredakan\": \"$meredakanAman\"}$koma\n")
                    }
                    sb.append("  ]")
                }
            } else {
                val kandidat = kandidatSifat
                    .mapNotNull { sifat -> dugaanAsalUntuk(sifat)?.let { sifat to it } }
                    .distinctBy { it.first }
                    .take(3)
                if (kandidat.isEmpty()) {
                    sb.append("null")
                } else {
                    sb.append("[\n")
                    kandidat.forEachIndexed { i, (sifat, rumahList) ->
                        val koma = if (i < kandidat.size - 1) "," else ""
                        sb.append("    {\"sifat\": \"${sifat.replace("\"", "\\\"")}\", \"rumah\": [\n")
                        rumahList.forEachIndexed { j, rumah ->
                            val komaRumah = if (j < rumahList.size - 1) "," else ""
                            val gambaranAman = rumah.gambaran.replace("\"", "\\\"")
                            val dipelajariAman = rumah.yangDipelajari.replace("\"", "\\\"")
                            sb.append("      {\"gambaran\": \"$gambaranAman\", \"yang_kau_pelajari_di_sana\": \"$dipelajariAman\"}$komaRumah\n")
                        }
                        sb.append("    ]}$koma\n")
                    }
                    sb.append("  ]")
                }
            }
            sb.append(if (!isLast) ",\n" else "\n")
        }

        // 1. Primbon Variables
        appendVar("V_LINGKAR_HARI$suffixA", primaryA.wetonGabunganEntity, arahUntung = primaryA.wetonGabunganEntity?.arahUntung ?: primaryA.bintangNeptuEntity?.arahUntung, arahRawan = primaryA.wetonGabunganEntity?.arahRawan ?: primaryA.watakNeptuEntity?.arahRawan)
        appendVar("V_TEGAK_LAKU$suffixA", primaryA.pancasudaEntity)
        appendVar("V_CORAK_REZEKI$suffixA", primaryA.bintangNeptuEntity, arahUntung = primaryA.bintangNeptuEntity?.arahUntung ?: "Arah kelimpahan rezeki terbuka luas melalui ketulusan dan ketekunan")
        appendVar("V_PUTARAN_PANJANG$suffixA", primaryA.wukuEntity)

        // FASE 11 — enam variabel yang SUDAH dihitung sejak awal di extractPrimaryData()
        // tapi tidak pernah dikirim ke Tahap 2. "Ranah warisan" (shio tahun) SENGAJA tidak
        // ditambahkan lagi di sini -- FASE 4 sudah mengarahkan V_RANAH_1 ke entitas cabang
        // bumi tahun yang sama persis (findShioCabangBumiEntity atas yearPillar), jadi
        // menambah variabel terpisah untuknya hanya akan mengirim data yang identik dua kali.
        appendVar("V_HARI$suffixA", primaryA.hariEntity)
        appendVar("V_PASARAN$suffixA", primaryA.pasaranEntity)
        appendVar("V_ARAH_REZEKI$suffixA", primaryA.wijiArahEntity)
        appendVar("V_JAM_UMUM$suffixA", primaryA.jamKelahiranEntity)
        appendVar("V_TANGGAL$suffixA", primaryA.tanggalEntity)
        appendVar("V_BULAN$suffixA", primaryA.bulanJawaEntity)

        // FASE 15 (TAHAP VI, butir "Wanci 12 laras") — V_WANCI di atas cuma bucket kasar
        // siang/malam (2 pilihan, dari leksikon JAM_KELAHIRAN_*). calculateWanciLahir() sudah
        // punya 12 jendela 2-jam dengan deskripsi asli sejak lama, cuma tak pernah dikirim --
        // ketajaman waktu naik 6x lipat tanpa data baru sama sekali, murni memakai yang sudah
        // ada.
        frasaWanciLaras(primaryA.birthTime)?.let {
            appendVar("V_JAM_RINCI$suffixA", null, pos = listOf(it))
        }

        // FASE 12 — ringkasan frekuensi Pihak A (lihat appendFrekuensi di atas).
        appendFrekuensi("V_AGREGAT_POSITIF$suffixA", primaryA.agregatSifatPositif)
        appendFrekuensi("V_AGREGAT_NEGATIF$suffixA", primaryA.agregatSifatNegatif)
        appendFrekuensi("V_AGREGAT_UNTUNG$suffixA", primaryA.agregatArahUntung)
        appendFrekuensi("V_AGREGAT_RAWAN$suffixA", primaryA.agregatArahRawan)

        // 2. BaZi 4 Pilar Variables (Bobot 90)
        // FASE 4 — seluruh rules/pos di bawah lewat PetaPerilaku: tak ada lagi nama batang,
        // elemen, shio, atau istilah "Day Master"/"Wealth"/"Qi" yang mengalir ke Gemini.
        appendVar(
            "V_POROS_BATIN$suffixA",
            primaryA.dayMasterEntity,
            rules = PetaPerilaku.frasaPorosDiri(baziA?.dayMasterStem),
            arahUntung = "Bidang selaras: ${baziA?.careerSectorsDescription ?: ""}",
            arahRawan = "Dinamika batin: ${PetaPerilaku.frasaKekuatanPoros(baziA?.dayMasterStrength ?: "")}"
        )
        appendVar(
            "V_KEKUATAN_POROS$suffixA",
            primaryA.baziWuXingEntity,
            rules = if (baziA?.dayMasterStrength?.contains("Kuat") == true) "Seimbang lewat kontrol, dikontrol, atau memproduksi karya" else "Seimbang lewat asupan ilmu, ketenangan, dan dukungan sesama",
            arahUntung = baziA?.wealthCapacityDescription,
            arahRawan = if (baziA?.dayMasterStrength?.contains("Kuat") == true) "Sangat pantang berebut dominasi dengan sesama yang setara" else "Rentan kehabisan energi bila dipaksa bertarung di garis depan tanpa perlindungan"
        )
        // FASE 13 — aturan diisi (dulu selalu null, mematikan cakrawala_batin/K2 untuk
        // 100% pengguna karena itu satu-satunya facet WAJIB-nya).
        appendVar(
            "V_ELEMEN_MENGUNTUNGKAN$suffixA",
            null,
            pos = PetaPerilaku.frasaElemenMenguntungkan(baziA?.favourableElements ?: listOf("Kayu", "Api")),
            rules = PetaPerilaku.aturanCakrawala(baziA?.dayMasterStrength?.contains("Kuat") == true),
            arahUntung = PetaPerilaku.frasaUntungElemen(baziA?.favourableElements?.firstOrNull()),
            arahRawan = "Kondisi terdesak tanpa keselarasan ritme batin"
        )
        // FASE 15 (TAHAP VI butir 1 & 2) — Neraca Lima Daya: elemen terbanyak = modal
        // alami, elemen nol = kapasitas yang belum diasah (kode baru, bukan pengisian
        // data -- lihat neracaLimaDaya()).
        val neracaA = neracaLimaDaya(baziA)
        if (neracaA.isNotEmpty()) {
            val terkuatA = neracaA.entries.maxByOrNull { it.value }?.key
            appendVar(
                "V_MODAL_ALAMI$suffixA",
                null,
                pos = listOf(PetaPerilaku.frasaModalAlami(terkuatA))
            )
            val kosongA = neracaA.filterValues { it == 0 }.keys.toList()
            if (kosongA.isNotEmpty()) {
                appendVar(
                    "V_DAYA_KOSONG$suffixA",
                    null,
                    pos = kosongA.map { PetaPerilaku.frasaDayaKosong(it) }
                )
            }
            // FASE 15 (butir "Kontradiksi Internal") — hanya dikirim kalau elemen terbanyak
            // BUKAN elemen yang benar-benar menguntungkan poros. Kalau keduanya sama, tidak
            // ada kontradiksi yang jujur untuk dilaporkan -- dibiarkan tidak terkirim.
            val butuhA = baziA?.favourableElements?.firstOrNull()
            if (terkuatA != null && butuhA != null && terkuatA != butuhA) {
                appendVar(
                    "V_KUTUB_DIRI$suffixA",
                    null,
                    pos = listOf(PetaPerilaku.frasaModalAlami(terkuatA)),
                    rules = PetaPerilaku.ATURAN_KUTUB_DIRI,
                    arahUntung = PetaPerilaku.frasaElemenMenguntungkan(listOf(butuhA)).firstOrNull(),
                    arahRawan = PetaPerilaku.RAWAN_KUTUB_DIRI
                )
            }
        }
        // FASE 13 — Ten Gods asli: faktorDominanAsli() menghitung dari bagan orang ini
        // sendiri, bukan findTenGodsEntity("OUTPUT") yang dipatok sama untuk semua orang.
        val (entitasFaktorA, namaFaktorA) = faktorDominanAsli(baziA)
        appendVar(
            "V_FAKTOR_DOMINAN$suffixA",
            entitasFaktorA,
            rules = PetaPerilaku.frasaDinamikaFaktor(namaFaktorA),
            arahUntung = "Membuka mata air rezeki lewat karya mandiri dan kepiawaian bertukar nilai",
            arahRawan = "Keras kepala dan enggan mengalah pada tekanan eksternal"
        )
        // FASE 13 — hardcode dibuang: sifat_positif sekarang mengalir dari bintangEntity
        // sendiri (12 varian nyata per neptu), bukan dua kalimat generik yang sama untuk
        // semua orang.
        appendVar(
            "V_BINTANG_PIKAT$suffixA",
            primaryA.bintangEntity,
            arahRawan = primaryA.bintangEntity?.arahRawan ?: "Ego dan keengganan membuka ruang rentan di depan umum"
        )
        appendVar(
            "V_BINTANG_PENOLONG$suffixA",
            primaryA.nabiEntity,
            arahUntung = primaryA.nabiEntity?.arahUntung ?: "Koneksi dengan mentor bijak dan sosok pelindung tak terduga"
        )
        // FASE 13 — dulu HANYA dikirim pada bacaan dua orang (lihat blok cross-variable di
        // bawah), jadi gaya_kelekatan (Kelompok 3) selalu null di Aruna & Sirius. Entitasnya
        // sudah dihitung sejak awal terlepas dari isTwoPeople -- tinggal dikirim.
        appendVar(
            "V_RUANG_PASANGAN$suffixA",
            primaryA.baziSpousePalaceEntity,
            rules = PetaPerilaku.FRASA_RUANG_PASANGAN_TUNGGAL
        )

        // 3. 4 Pilar BaZi Eksplisit
        // FASE 4 — entitas diganti ke entitasRanah() (sifat asli per cabang bumi), rules
        // diganti label ranah generik. Sebelumnya rules literal menyebut batang+cabang+shio,
        // dan entitas generik BAZI_PILAR_* tidak punya sifat sama sekali (bandingkan T1: pilar
        // sebelumnya nyaris tak menyumbang sinyal apa pun selain label yang bocor).
        appendVar(
            "V_RANAH_1$suffixA",
            entitasRanah(baziA?.yearPillar),
            rules = PetaPerilaku.RANAH_TAHUN,
            arahUntung = "Fondasi leluhur dan citra sosial awal di mata masyarakat"
        )
        appendVar(
            "V_RANAH_2$suffixA",
            entitasRanah(baziA?.monthPillar),
            rules = PetaPerilaku.RANAH_BULAN,
            arahUntung = "Kapasitas pertumbuhan karir, etos kerja, dan relasi sosial"
        )
        appendVar(
            "V_RANAH_3$suffixA",
            entitasRanah(baziA?.dayPillar),
            rules = PetaPerilaku.RANAH_HARI,
            arahUntung = "Karakter inti diri sejati dan dinamika relasi asmara terdalam"
        )
        if (baziA?.hourPillar != null) {
            appendVar(
                "V_RANAH_4$suffixA",
                entitasRanah(baziA.hourPillar),
                rules = PetaPerilaku.RANAH_JAM,
                arahUntung = "Karya puncak, harapan masa depan, dan buah pemikiran"
            )
        }

        // FASE 30 — V_SIFAT_ASLI Pihak A. "kentara" = sumber permukaan (hari/pasaran/
        // tanggal/bulan/jam kasar); "tersimpan" = sumber dalam (empat ranah + poros diri).
        // V_JAM_RINCI SENGAJA tidak ikut -- ia cuma satu kalimat gabungan tanpa entitas
        // leksikon terpisah (lihat frasaWanciLaras), tidak bisa dipecah jadi sifat diskret
        // tanpa mengarang. Dikosongkan jujur, sama seperti "dikosongkan jujur" di TAHAP IV.
        val sifatAsliA = appendSifatAsli(
            "V_SIFAT_ASLI$suffixA",
            kentaraSumber = listOf(
                entitasKeSumberSifat("hari", primaryA.hariEntity),
                entitasKeSumberSifat("pasaran", primaryA.pasaranEntity),
                entitasKeSumberSifat("tanggal", primaryA.tanggalEntity),
                entitasKeSumberSifat("bulan", primaryA.bulanJawaEntity),
                entitasKeSumberSifat("jam_umum", primaryA.jamKelahiranEntity)
            ),
            tersimpanSumber = listOf(
                entitasKeSumberSifat("ranah_1", entitasRanah(baziA?.yearPillar)),
                entitasKeSumberSifat("ranah_2", entitasRanah(baziA?.monthPillar)),
                entitasKeSumberSifat("ranah_3", entitasRanah(baziA?.dayPillar)),
                entitasKeSumberSifat("ranah_4", baziA?.hourPillar?.let { entitasRanah(it) }),
                entitasKeSumberSifat("poros_batin", primaryA.dayMasterEntity)
            )
        )
        appendAsalSifat("V_ASAL_SIFAT$suffixA", sifatAsliA)

        // Variabel Pihak B (jika 2 orang)
        if (isTwoPeople && primaryB != null) {
            val suffixB = "_B"
            val baziB = primaryB.baziData

            appendVar("V_LINGKAR_HARI$suffixB", primaryB.wetonGabunganEntity, arahUntung = primaryB.wetonGabunganEntity?.arahUntung ?: primaryB.bintangNeptuEntity?.arahUntung, arahRawan = primaryB.wetonGabunganEntity?.arahRawan ?: primaryB.watakNeptuEntity?.arahRawan)
            appendVar("V_TEGAK_LAKU$suffixB", primaryB.pancasudaEntity)
            // FASE 14 — teks cadangan disamakan dengan A (dulu B tidak punya, jadi bisa
            // null padahal A tidak pernah null di variabel yang sama).
            appendVar("V_CORAK_REZEKI$suffixB", primaryB.bintangNeptuEntity, arahUntung = primaryB.bintangNeptuEntity?.arahUntung ?: "Arah kelimpahan rezeki terbuka luas melalui ketulusan dan ketekunan")
            appendVar("V_PUTARAN_PANJANG$suffixB", primaryB.wukuEntity)

            // FASE 11 — sama seperti Pihak A: enam variabel yang sudah dihitung, dulu tak
            // pernah dikirim untuk B sama sekali.
            appendVar("V_HARI$suffixB", primaryB.hariEntity)
            appendVar("V_PASARAN$suffixB", primaryB.pasaranEntity)
            appendVar("V_ARAH_REZEKI$suffixB", primaryB.wijiArahEntity)
            appendVar("V_JAM_UMUM$suffixB", primaryB.jamKelahiranEntity)
            appendVar("V_TANGGAL$suffixB", primaryB.tanggalEntity)
            appendVar("V_BULAN$suffixB", primaryB.bulanJawaEntity)
            // FASE 15 — sepasang dengan Pihak A. Jarang terisi untuk B (jam lahir target
            // biasanya tak dikumpulkan) -- itu wajar, bukan bug.
            frasaWanciLaras(primaryB.birthTime)?.let {
                appendVar("V_JAM_RINCI$suffixB", null, pos = listOf(it))
            }

            // FASE 14 — V_AGREGAT_* (FASE 12) sempat cuma ditambahkan untuk A; disamakan
            // di sini supaya B tidak diam-diam kehilangan bobot bukti frekuensinya sendiri.
            appendFrekuensi("V_AGREGAT_POSITIF$suffixB", primaryB.agregatSifatPositif)
            appendFrekuensi("V_AGREGAT_NEGATIF$suffixB", primaryB.agregatSifatNegatif)
            appendFrekuensi("V_AGREGAT_UNTUNG$suffixB", primaryB.agregatArahUntung)
            appendFrekuensi("V_AGREGAT_RAWAN$suffixB", primaryB.agregatArahRawan)

            appendVar(
                "V_POROS_BATIN$suffixB",
                primaryB.dayMasterEntity,
                rules = PetaPerilaku.frasaPorosDiri(baziB?.dayMasterStem),
                arahUntung = "Bidang selaras: ${baziB?.careerSectorsDescription ?: ""}",
                arahRawan = "Dinamika batin: ${PetaPerilaku.frasaKekuatanPoros(baziB?.dayMasterStrength ?: "")}"
            )
            // FASE 14 — arahRawan ditambahkan (dulu tidak pernah dikirim untuk B sama
            // sekali di keempat variabel BaZi berikut, walau A selalu mendapatkannya).
            appendVar(
                "V_KEKUATAN_POROS$suffixB",
                primaryB.baziWuXingEntity,
                rules = if (baziB?.dayMasterStrength?.contains("Kuat") == true) "Seimbang lewat kontrol, dikontrol, atau memproduksi karya" else "Seimbang lewat asupan ilmu, ketenangan, dan dukungan sesama",
                arahUntung = baziB?.wealthCapacityDescription,
                arahRawan = if (baziB?.dayMasterStrength?.contains("Kuat") == true) "Sangat pantang berebut dominasi dengan sesama yang setara" else "Rentan kehabisan energi bila dipaksa bertarung di garis depan tanpa perlindungan"
            )
            // FASE 13 — perbaikan yang sama seperti Pihak A: aturan cakrawala diisi, Ten
            // Gods dihitung asli (bukan dipatok), hardcode V_BINTANG_PIKAT dibuang.
            // FASE 14 — arahUntung/arahRawan disamakan dengan A (dulu B hanya dapat pos+rules).
            appendVar(
                "V_ELEMEN_MENGUNTUNGKAN$suffixB",
                null,
                pos = PetaPerilaku.frasaElemenMenguntungkan(baziB?.favourableElements ?: listOf("Logam", "Air")),
                rules = PetaPerilaku.aturanCakrawala(baziB?.dayMasterStrength?.contains("Kuat") == true),
                arahUntung = PetaPerilaku.frasaUntungElemen(baziB?.favourableElements?.firstOrNull()),
                arahRawan = "Kondisi terdesak tanpa keselarasan ritme batin"
            )
            // FASE 15 — sepasang dengan Pihak A (lihat komentar di blok A).
            val neracaB = neracaLimaDaya(baziB)
            if (neracaB.isNotEmpty()) {
                val terkuatB = neracaB.entries.maxByOrNull { it.value }?.key
                appendVar(
                    "V_MODAL_ALAMI$suffixB",
                    null,
                    pos = listOf(PetaPerilaku.frasaModalAlami(terkuatB))
                )
                val kosongB = neracaB.filterValues { it == 0 }.keys.toList()
                if (kosongB.isNotEmpty()) {
                    appendVar(
                        "V_DAYA_KOSONG$suffixB",
                        null,
                        pos = kosongB.map { PetaPerilaku.frasaDayaKosong(it) }
                    )
                }
                val butuhB = baziB?.favourableElements?.firstOrNull()
                if (terkuatB != null && butuhB != null && terkuatB != butuhB) {
                    appendVar(
                        "V_KUTUB_DIRI$suffixB",
                        null,
                        pos = listOf(PetaPerilaku.frasaModalAlami(terkuatB)),
                        rules = PetaPerilaku.ATURAN_KUTUB_DIRI,
                        arahUntung = PetaPerilaku.frasaElemenMenguntungkan(listOf(butuhB)).firstOrNull(),
                        arahRawan = PetaPerilaku.RAWAN_KUTUB_DIRI
                    )
                }
            }
            val (entitasFaktorB, namaFaktorB) = faktorDominanAsli(baziB)
            appendVar(
                "V_FAKTOR_DOMINAN$suffixB",
                entitasFaktorB,
                rules = PetaPerilaku.frasaDinamikaFaktor(namaFaktorB),
                arahUntung = "Membuka mata air rezeki lewat karya mandiri dan kepiawaian bertukar nilai",
                arahRawan = "Keras kepala dan enggan mengalah pada tekanan eksternal"
            )
            appendVar(
                "V_BINTANG_PIKAT$suffixB",
                primaryB.bintangEntity,
                arahRawan = primaryB.bintangEntity?.arahRawan ?: "Ego dan keengganan membuka ruang rentan di depan umum"
            )
            appendVar(
                "V_BINTANG_PENOLONG$suffixB",
                primaryB.nabiEntity,
                arahUntung = primaryB.nabiEntity?.arahUntung ?: "Koneksi dengan mentor bijak dan sosok pelindung tak terduga"
            )
            // FASE 14 — sepasang dengan V_RUANG_PASANGAN_A (FASE 13): dulu B tidak pernah
            // mendapat versi personalnya sendiri, hanya ikut di variabel silang tanpa akhiran.
            appendVar(
                "V_RUANG_PASANGAN$suffixB",
                primaryB.baziSpousePalaceEntity,
                rules = PetaPerilaku.FRASA_RUANG_PASANGAN_TUNGGAL
            )

            // FASE 14 — 4 Pilar BaZi Eksplisit untuk B: sebelumnya NOL Pilar dikirim untuk
            // Pihak B sama sekali (V_RANAH_1..4 hanya pernah ada untuk A) -- celah terbesar
            // yang diidentifikasi T3 "Pihak B kelaparan data". Pola identik dengan A (FASE 4).
            appendVar(
                "V_RANAH_1$suffixB",
                entitasRanah(baziB?.yearPillar),
                rules = PetaPerilaku.RANAH_TAHUN,
                arahUntung = "Fondasi leluhur dan citra sosial awal di mata masyarakat"
            )
            appendVar(
                "V_RANAH_2$suffixB",
                entitasRanah(baziB?.monthPillar),
                rules = PetaPerilaku.RANAH_BULAN,
                arahUntung = "Kapasitas pertumbuhan karir, etos kerja, dan relasi sosial"
            )
            appendVar(
                "V_RANAH_3$suffixB",
                entitasRanah(baziB?.dayPillar),
                rules = PetaPerilaku.RANAH_HARI,
                arahUntung = "Karakter inti diri sejati dan dinamika relasi asmara terdalam"
            )
            if (baziB?.hourPillar != null) {
                appendVar(
                    "V_RANAH_4$suffixB",
                    entitasRanah(baziB.hourPillar),
                    rules = PetaPerilaku.RANAH_JAM,
                    arahUntung = "Karya puncak, harapan masa depan, dan buah pemikiran"
                )
            }

            // FASE 30 — V_SIFAT_ASLI Pihak B, sepasang dengan Pihak A di atas. Sama seperti
            // V_RANAH_1..4_B (FASE 14): B sebelumnya tidak pernah mendapat versinya sendiri.
            appendSifatAsli(
                "V_SIFAT_ASLI$suffixB",
                kentaraSumber = listOf(
                    entitasKeSumberSifat("hari", primaryB.hariEntity),
                    entitasKeSumberSifat("pasaran", primaryB.pasaranEntity),
                    entitasKeSumberSifat("tanggal", primaryB.tanggalEntity),
                    entitasKeSumberSifat("bulan", primaryB.bulanJawaEntity),
                    entitasKeSumberSifat("jam_umum", primaryB.jamKelahiranEntity)
                ),
                tersimpanSumber = listOf(
                    entitasKeSumberSifat("ranah_1", entitasRanah(baziB?.yearPillar)),
                    entitasKeSumberSifat("ranah_2", entitasRanah(baziB?.monthPillar)),
                    entitasKeSumberSifat("ranah_3", entitasRanah(baziB?.dayPillar)),
                    entitasKeSumberSifat("ranah_4", baziB?.hourPillar?.let { entitasRanah(it) }),
                    entitasKeSumberSifat("poros_batin", primaryB.dayMasterEntity)
                )
            )
            // FASE 33 — SENGAJA TIDAK ADA appendAsalSifat() untuk Pihak B di sini. Menebak
            // asal-usul orang yang tidak hadir dan tidak bisa membantah melewati batas yang
            // sama dijaga RUMUS KEMAMPUAN (FASE 32) -- V_ASAL_SIFAT HANYA untuk Pihak A.

            // Cross-variables (tanpa akhiran)
            // FASE 4 — rules generik menggantikan interpolasi nama cabang/pamor mentah;
            // sifat asli tetap mengalir lewat entitasnya masing-masing (tidak diubah).
            appendVar(
                "V_RUANG_PASANGAN",
                primaryA.baziSpousePalaceEntity,
                rules = PetaPerilaku.FRASA_RUANG_PASANGAN,
                arahUntung = "Kesepakatan saling menjaga ruang pribadi dan komunikasi terbuka",
                arahRawan = "Ketegangan bila salah satu pihak memaksakan ritme tanpa jeda"
            )
            appendVar(
                "V_TAUT_DUA",
                primaryA.neptuJodohEntity,
                rules = PetaPerilaku.FRASA_COROK_KESERASIAN,
                arahUntung = primaryA.neptuJodohEntity?.arahUntung ?: "Lumbung rezeki berlipat jika saling menjaga amanah",
                arahRawan = primaryA.neptuJodohEntity?.arahRawan ?: "Perlu meredam ego saat menghadapi ujian finansial bersama"
            )
            appendVar(
                "V_FAKTOR_SILANG",
                null,
                rules = PetaPerilaku.FRASA_PERTEMUAN_DUA_POROS,
                arahUntung = "Saling melengkapi kelemahan: satu sebagai arsitek penentu arah, satu sebagai penjaga kestabilan laku",
                arahRawan = "Gesekan tempo kerja jika tidak ada pembagian peran yang jelas"
            )

            // FASE 16 (TAHAP VI, butir "Taut Dua Orang mod 8") — corak keserasian klasik
            // sisa-bagi-8 (Pegat/Ratu/Jodoh/Topo/Tinari/Padu/Sujanan/Pesthi), yang sekarang
            // cuma sistem sisa-bagi-7 & sisa-bagi-5 (V_TAUT_DUA) yang terpakai. Namanya
            // SENGAJA tidak pernah dikirim -- hanya sifatnya (lihat PetaPerilaku).
            val sisa8 = ((primaryA.neptuTotal + primaryB.neptuTotal) % 8 + 8) % 8
            appendVar(
                "V_KESERASIAN_8",
                null,
                pos = listOf(PetaPerilaku.frasaTautDua(sisa8))
            )

            // FASE 16, butir "Selisih Bobot A-B" — neraca kuasa dari besar-kecilnya selisih.
            val selisihBobot = kotlin.math.abs(primaryA.neptuTotal - primaryB.neptuTotal)
            appendVar(
                "V_NERACA_KUASA",
                null,
                pos = listOf(PetaPerilaku.frasaNeracaKuasa(selisihBobot))
            )

            // FASE 16, butir "Resonansi" — titik kemiripan yang terasa nyata saat hari atau
            // pasaran kelahiran kebetulan sama. Hanya dikirim kalau memang ada, tidak
            // dipaksakan.
            val kemiripan = mutableListOf<String>()
            if (primaryA.dino.equals(primaryB.dino, ignoreCase = true)) {
                kemiripan.add(PetaPerilaku.FRASA_RESONANSI_HARI)
            }
            if (primaryA.pasaran.equals(primaryB.pasaran, ignoreCase = true)) {
                kemiripan.add(PetaPerilaku.FRASA_RESONANSI_PASARAN)
            }
            if (kemiripan.isNotEmpty()) {
                appendVar("V_RESONANSI", null, pos = kemiripan)
            }

            // FASE 16, butir "Benturan & Gabungan Cabang" -- antar ranah-diri A vs B (ranah
            // hari, yang paling mewakili poros diri masing-masing). Isinya HANYA muncul kalau
            // relasi terdeteksi; kalau tidak berbentur maupun bergabung, tidak dikirim sama
            // sekali (bukan dipaksakan jadi "netral").
            val ranahHariA = baziA?.dayPillar
            val ranahHariB = baziB?.dayPillar
            if (ranahHariA != null && ranahHariB != null) {
                val relasiLintas = relasiCabang(ranahHariA.branchName, ranahHariB.branchName)
                if (relasiLintas != null) {
                    val entitasA = findShioCabangBumiEntity(ranahHariA.branchName, ranahHariA.branchAnimal)
                    val entitasB = findShioCabangBumiEntity(ranahHariB.branchName, ranahHariB.branchAnimal)
                    val gabunganPositif = (entitasA?.sifatPositif ?: emptyList()) + (entitasB?.sifatPositif ?: emptyList())
                    val gabunganNegatif = (entitasA?.sifatNegatif ?: emptyList()) + (entitasB?.sifatNegatif ?: emptyList())
                    appendVar(
                        "V_RANAH_LINTAS",
                        null,
                        pos = if (relasiLintas == "GABUNGAN") gabunganPositif.ifEmpty { null } else null,
                        neg = if (relasiLintas == "BENTURAN") gabunganNegatif.ifEmpty { null } else null,
                        rules = if (relasiLintas == "GABUNGAN") {
                            "Ranah inti kalian berdua saling melengkapi secara alami, seperti dua bagian yang memang dirancang bertemu"
                        } else {
                            "Ranah inti kalian berdua menarik ke arah berlawanan, berpotensi jadi gesekan nyata kalau tidak disadari"
                        }
                    )
                }
            }
        }

        // FASE 48 (TAHAP XVIII) — V_USIA: murni informasi, dipakai HANYA Tahap 3 untuk
        // memilih gaya penyampaian (anak/remaja/dewasa, lihat KALIBRASI USIA PEMBACA di
        // MASTER_SYSTEM_PROMPT). TIDAK memengaruhi pencarian entitas/sifat apa pun --
        // beda TOTAL dari larangan "DILARANG menyebut usia" yang sudah ada di tempat
        // lain (itu soal klaim linimasa masa depan di ISI naskah, bukan soal field ini).
        // Dihitung HANYA untuk Pihak A (lihat deklarasi usiaPihakA di atas, dekat suffixA)
        // -- yang membaca naskah selalu Pihak A, Pihak B tidak punya "usia pembaca" yang
        // relevan di sini.
        sb.append("  \"V_USIA\": $usiaPihakA,\n")

        // Active Optional Groups & Flags
        sb.append("  \"kelompok_opsional_aktif\": [${activeOptionalGroups.joinToString(prefix = "\"", separator = "\", \"", postfix = "\"")}],\n")
        sb.append("  \"dua_orang\": $isTwoPeople\n")
        sb.append("}")

        // Pelunakan vonis mutlak dijalankan SEKALI di sini, atas seluruh dokumen.
        // Menambalnya per-nilai tidak cukup: nilai masuk ke JSON lewat ENAM helper
        // berbeda (appendVar, appendFrekuensi, appendSifatAsli, tulisSifatDari,
        // tulisTeks, appendAsalSifat), dan menambal appendVar saja hanya menurunkan
        // pelanggaran dari 191 jadi 47 -- diukur, bukan diperkirakan.
        // Aman dilakukan atas seluruh dokumen: tak satu pun kunci/token struktur JSON
        // (V_*, sifat_positif, arah_untung, dst) memuat kata yang dilunakkan.
        return lunakkanMutlak(sb.toString())
    }

    private fun parseDate(dateStr: String): Triple<Int, Int, Int> {
        val parts = dateStr.trim().split("-", "/", " ").mapNotNull { it.toIntOrNull() }
        return if (parts.size >= 3) {
            if (parts[0] > 31) Triple(parts[0], parts[1], parts[2]) // YYYY-MM-DD
            else Triple(parts[2], parts[1], parts[0]) // DD-MM-YYYY
        } else {
            Triple(1995, 1, 1)
        }
    }

    // =========================================================================
    // PENCARIAN ENTITAS DETERMINISTIK
    // =========================================================================

    private fun findHariEntity(dino: String): LontarEntity? {
        val slug = when (dino.lowercase()) {
            "minggu", "ahad" -> "AHAD"
            "senin" -> "SENIN"
            "selasa" -> "SELASA"
            "rabu" -> "RABU"
            "kamis" -> "KAMIS"
            "jum'at", "jumat" -> "JUM_AT"
            "sabtu" -> "SABTU"
            else -> "AHAD"
        }
        return getEntityByCode("HARI_$slug") ?: getEntityByCode("HARI_HARI_$slug")
    }

    private fun findPasaranEntity(pasaran: String): LontarEntity? {
        val slug = when (pasaran.lowercase()) {
            "legi" -> "LEGI"
            "pahing", "paing" -> "PAHING"
            "pon" -> "PON"
            "wage" -> "WAGE"
            "kliwon" -> "KLIWON"
            else -> "LEGI"
        }
        return getEntityByCode("PASARAN_$slug")
    }

    private fun findWetonGabunganEntity(dino: String, pasaran: String): LontarEntity? {
        val d = when (dino.lowercase()) {
            "minggu", "ahad" -> "AHAD"
            "senin" -> "SENIN"
            "selasa" -> "SELASA"
            "rabu" -> "RABU"
            "kamis" -> "KAMIS"
            "jum'at", "jumat" -> "JUM_AT"
            "sabtu" -> "SABTU"
            else -> "AHAD"
        }
        val p = when (pasaran.lowercase()) {
            "legi" -> "LEGI"
            "pahing", "paing" -> "PAHING"
            "pon" -> "PON"
            "wage" -> "WAGE"
            "kliwon" -> "KLIWON"
            else -> "LEGI"
        }
        val code1 = "WETON_GABUNGAN_${d}_$p"
        val code2 = "LAINNYA_${d}_$p"
        return getEntityByCode(code1) ?: getEntityByCode(code2)
    }

    private fun findWijiArahEntity(sisa: Int): LontarEntity? {
        val slug = when (sisa) {
            1 -> "WIJI_TIMUR_SISA_NEPTU_1"
            2 -> "WIJI_SELATAN_SISA_NEPTU_2"
            3 -> "WIJI_BARAT_SISA_NEPTU_3"
            4 -> "WIJI_UTARA_SISA_NEPTU_4"
            else -> "WIJI_TENGAH_SISA_NEPTU_5"
        }
        return getEntityByCode("WIJI_ARAH_$slug")
    }

    private fun findPancasudaEntity(neptu: Int, sisa: Int): LontarEntity? {
        val code = when (sisa) {
            1 -> "PANCASUDA_JUMLAH_${neptu}_SISA_1_SEGARA_WASESA"
            2 -> "PANCASUDA_JUMLAH_${neptu}_SISA_2_TUNGGAK_SEMI"
            3 -> "PANCASUDA_JUMLAH_${neptu}_SISA_3_SATRIYA_WIBAWA"
            4 -> "PANCASUDA_JUMLAH_${neptu}_SISA_4_SUMUR_SINABA"
            5 -> "PANCASUDA_JUMLAH_${neptu}_SISA_5_BUMI_KAPETAK"
            6 -> "PANCASUDA_JUMLAH_${neptu}_SISA_6_SATRIYA_WIRANG"
            else -> "PANCASUDA_JUMLAH_${neptu}_SISA_7_LEBU_KATIUP_ANGIN"
        }
        return getEntityByCode(code) ?: getEntityByCode("LAINNYA_SISA_${sisa}_" + when (sisa) {
            1 -> "SEGARA_WASESA"
            2 -> "TUNGGAK_SEMI"
            3 -> "SATRIYA_WIBAWA"
            4 -> "SUMUR_SINABA"
            5 -> "BUMI_KAPETAK"
            6 -> "SATRIYA_WIRANG"
            else -> "LEBU_KATIUP_ANGIN"
        })
    }

    private fun findBulanJawaEntity(month: Int): LontarEntity? {
        val names = listOf(
            "ASYURA", "SAPAR", "RABIULAWAL", "RABIULAKIR",
            "JUMADILAWAL", "JUMADILAKIR", "REJEB", "RUWAH",
            "PUASA", "SYAWAL", "DULKAIDAH", "BESAR"
        )
        val name = names[(month - 1).coerceIn(0, 11)]
        return getEntityByCode("BULAN_JAWA_$name") ?: getEntityByCode("LAINNYA_BULAN_$name")
    }

    private fun findWukuEntity(wukuIdx: Int): LontarEntity? {
        val names = listOf(
            "SINTA", "LANDEP", "WUKIR", "KURANTIL", "TOLU", "GUMBREK", "WARIGALIT", "WARIGAGUNG",
            "JULUNGWANGI", "SUNGSANG", "GALUNGAN", "KUNINGAN", "LANGKIR", "MONDASIA", "JULUNGPUJUD",
            "PAHANG", "KURUWELUT", "MARAKEH", "TAMBIR", "MADANGKUNGAN", "MAKTAL", "WUYE", "MANAIL",
            "PRANGBAKAT", "BALA", "WUGU", "WAYANG", "KULAWU", "DUKUT", "WATUGUNUNG"
        )
        val name = names[wukuIdx.coerceIn(0, 29)]
        return getEntityByCode("WUKU_WUKU_$name")
    }

    private fun findBintangEntity(neptu: Int): LontarEntity? {
        val names = mapOf(
            7 to "MIJAN", 8 to "ARAB", 9 to "KUKUS", 10 to "JADI",
            11 to "DALU", 12 to "KUDA", 13 to "ASMA", 14 to "SUR",
            15 to "JUN", 16 to "SURTAN", 17 to "SADA", 18 to "SUMBUL"
        )
        val name = names[neptu] ?: "MIJAN"
        return getEntityByCode("BINTANG_BINTANG_${name}_JUMLAH_NEPTU_$neptu")
    }

    private fun findNabiEntity(neptu: Int): LontarEntity? {
        val names = mapOf(
            11 to "IDRIS", 12 to "IBRAHIM", 13 to "ADAM", 14 to "SULAIMAN",
            15 to "DAUD", 16 to "ISA", 17 to "MOHAMMAD", 18 to "YUSUP"
        )
        val name = names[neptu] ?: return null
        return getEntityByCode("NABI_NABI_${name}_JUMLAH_NEPTU_$neptu")
    }

    private fun findJamLahirEntity(dino: String, birthTimeStr: String): LontarEntity? {
        if (birthTimeStr.isBlank() || birthTimeStr.contains("tidak", ignoreCase = true) || birthTimeStr.contains("--")) return null
        val hour = birthTimeStr.trim().split(":", "-", " ").firstOrNull()?.toIntOrNull() ?: return null
        val d = when (dino.lowercase()) {
            "minggu", "ahad" -> "AHAD"
            "senin" -> "SENIN"
            "selasa" -> "SELASA"
            "rabu" -> "RABU"
            "kamis" -> "KAMIS"
            "jum'at", "jumat" -> "JUM_AT"
            "sabtu" -> "SABTU"
            else -> "AHAD"
        }
        val jamBucket = if (hour in 6..17) "JAM_1" else "JAM_2"
        return getEntityByCode("JAM_KELAHIRAN_${d}_$jamBucket")
    }

    private fun findNeptuJodohSisa7(sisa: Int): LontarEntity? {
        val names = mapOf(
            1 to "WASESA_SEGARA", 2 to "TUNGGAK_SEMI", 3 to "SATRIYA_WIBAWA",
            4 to "SUMUR_SINABA", 5 to "SATRIYA_WIRANG", 6 to "BUMI_KAPETAK", 7 to "LEBU_KATIUP_ANGIN"
        )
        val name = names[sisa] ?: "WASESA_SEGARA"
        return getEntityByCode("NEPTU_JODOH_NEPTU_JODOH_SISA_${sisa}_$name")
    }

    private fun findNeptuJodohSisa5(sisa: Int): LontarEntity? {
        val names = mapOf(
            1 to "SRI", 2 to "LUNGGUH", 3 to "GEDHONG", 4 to "LARA", 5 to "PATI"
        )
        val name = names[sisa] ?: "SRI"
        return getEntityByCode("NEPTU_JODOH_NEPTU_JODOH_SISA_BAGI_5_$name")
    }

    private fun findDayMasterEntity(stemName: String): LontarEntity? {
        val clean = stemName.trim().uppercase()
        return getEntityByCode("BAZI_DAY_MASTER_$clean") ?: knowledgeList.find {
            it.kategori == "bazi_day_master" && it.kode.contains(clean)
        }
    }

    private fun findShioCabangBumiEntity(branchName: String, animalName: String): LontarEntity? {
        val b = branchName.trim().uppercase()
        val a = animalName.trim().uppercase()
        return getEntityByCode("BAZI_CABANG_BUMI_${b}_$a") ?: knowledgeList.find {
            it.kategori == "bazi_shio" && (it.kode.contains(b) || it.kode.contains(a))
        }
    }

    private fun findWuXingEntity(elementName: String): LontarEntity? {
        val e = elementName.trim().uppercase()
        return getEntityByCode("BAZI_WU_XING_$e") ?: knowledgeList.find {
            it.kategori == "bazi_wu_xing" && it.kode.contains(e)
        }
    }

    private fun findTenGodsEntity(factorName: String): LontarEntity? {
        val f = factorName.trim().uppercase()
        return getEntityByCode("BAZI_FAKTOR_$f") ?: knowledgeList.find {
            it.kategori == "bazi_ten_gods" && it.kode.contains(f)
        }
    }

    // Urutan siklus mencipta Wu Xing: tiap elemen menciptakan elemen berikutnya dalam daftar
    // (melingkar). Dipakai murni sebagai indeks matematis internal -- TIDAK PERNAH dikirim
    // atau dimunculkan di teks yang dibaca pengguna (lihat PetaPerilaku untuk terjemahannya).
    private val URUTAN_SIKLUS_ELEMEN = listOf("Kayu", "Api", "Tanah", "Logam", "Air")

    /**
     * FASE 13 — klasifikasi lima faktor BaZi (Ten Gods, disederhanakan jadi 5 kelompok induk
     * sesuai lima entitas BAZI_FAKTOR_* yang memang tersedia di leksikon) dari relasi dua
     * elemen. [elemenPoros] = elemen Day Master, [elemenLain] = elemen batang lain yang
     * dibandingkan terhadapnya.
     */
    private fun klasifikasiFaktor(elemenPoros: String, elemenLain: String): String {
        if (elemenLain == elemenPoros) return "COMPANION"
        val iPoros = URUTAN_SIKLUS_ELEMEN.indexOf(elemenPoros)
        val iLain = URUTAN_SIKLUS_ELEMEN.indexOf(elemenLain)
        if (iPoros < 0 || iLain < 0) return "COMPANION"
        val n = URUTAN_SIKLUS_ELEMEN.size
        return when {
            (iPoros + 1) % n == iLain -> "OUTPUT"     // poros menciptakan lain
            (iLain + 1) % n == iPoros -> "RESOURCE"   // lain menciptakan poros
            (iPoros + 2) % n == iLain -> "WEALTH"     // poros mengendalikan lain
            (iLain + 2) % n == iPoros -> "INFLUENCE"  // lain mengendalikan poros
            else -> "COMPANION"
        }
    }

    /**
     * FASE 13 — Ten Gods ASLI: dihitung dari relasi elemen batang tahun/bulan/jam terhadap
     * elemen poros hari (Day Master), lalu diambil yang paling sering muncul. Sebelumnya
     * `findTenGodsEntity("OUTPUT")` DIPATOK sama untuk semua orang tanpa kecuali -- setiap
     * pengguna mendapat faktor dominan yang identik, tidak peduli bagan kelahirannya.
     */
    private fun faktorDominanAsli(bazi: BaZiCalculatedData?): Pair<LontarEntity?, String> {
        if (bazi == null) return findTenGodsEntity("OUTPUT") to "OUTPUT"
        val elemenPoros = bazi.dayMasterElement
        val kandidat = listOfNotNull(
            bazi.yearPillar.stemElement,
            bazi.monthPillar.stemElement,
            bazi.hourPillar?.stemElement
        )
        if (kandidat.isEmpty()) return findTenGodsEntity("OUTPUT") to "OUTPUT"
        val dominan = kandidat.map { klasifikasiFaktor(elemenPoros, it) }
            .groupingBy { it }.eachCount()
            .entries.maxByOrNull { it.value }?.key ?: "OUTPUT"
        return findTenGodsEntity(dominan) to dominan
    }

    /**
     * FASE 15 (TAHAP VI, butir 1 & 2) — "Neraca Lima Daya": menghitung kemunculan tiap
     * elemen di antara 8 karakter bagan (batang+cabang tahun/bulan/hari/jam -- jam
     * dilewati kalau tak tersedia). Elemen dengan hitungan TERBANYAK = modal alami; elemen
     * dengan hitungan NOL = kapasitas yang belum diasah (dasar MODUL H, TAHAP VIII).
     */
    // Susulan (perkaya generator fallback) -- visibilitas dinaikkan private->internal supaya
    // KelyraAIEngine.kt (modul sama) bisa memakai perhitungan modal-alami/daya-kosong yang
    // SAMA PERSIS dengan yang dipakai Tahap 2 asli, bukan menduplikasi logikanya. Tidak ada
    // perubahan perilaku pada pemanggil yang sudah ada.
    internal fun neracaLimaDaya(bazi: BaZiCalculatedData?): Map<String, Int> {
        if (bazi == null) return emptyMap()
        val karakter = listOfNotNull(
            bazi.yearPillar.stemElement, bazi.yearPillar.branchElement,
            bazi.monthPillar.stemElement, bazi.monthPillar.branchElement,
            bazi.dayPillar.stemElement, bazi.dayPillar.branchElement,
            bazi.hourPillar?.stemElement, bazi.hourPillar?.branchElement
        )
        // Pastikan kelima elemen selalu punya entri (0 kalau memang tidak muncul), supaya
        // "daya kosong" bisa dibaca langsung dari peta ini tanpa perbandingan tambahan.
        val hitung = URUTAN_SIKLUS_ELEMEN.associateWith { 0 }.toMutableMap()
        for (elemen in karakter) {
            hitung[elemen] = (hitung[elemen] ?: 0) + 1
        }
        return hitung
    }

    /**
     * FASE 15 (TAHAP VI, butir "Wanci 12 laras") — mengambil deskripsi jendela 2-jam dari
     * [KelyraAstrologyCalculator.calculateWanciLahir] dan MELUCUTI nama larasnya ("Wanci
     * Sirna menganugerahkan..." -> "..."), karena nama laras itu sendiri bagian dari metode
     * yang dirahasiakan (lihat SecrecyGuard). Kalimatnya sendiri sudah murni perilaku, tidak
     * perlu diterjemahkan lagi lewat PetaPerilaku.
     */
    private fun frasaWanciLaras(birthTimeStr: String): String? {
        val (_, deskripsi) = KelyraAstrologyCalculator.calculateWanciLahir(birthTimeStr) ?: return null
        val tanpaLabel = deskripsi.substringAfter("menganugerahkan ", deskripsi).trim()
        return tanpaLabel.ifBlank { null }
    }

    /**
     * FASE 16 (TAHAP VI, butir "Benturan & Gabungan Cabang") — dua cabang bumi yang posisinya
     * persis berseberangan dalam siklus 12 (selisih indeks 6) secara tradisional BERBENTUR;
     * dua yang posisinya (13 - indeks) BERGABUNG. Nama cabangnya sendiri tidak pernah keluar
     * (dipakai murni sebagai indeks matematis internal) -- yang keluar hanya sifat asli dari
     * entitas yang terlibat, sudah tersanitasi sejak TAHAP II.
     */
    private fun indeksCabang(namaCabang: String): Int =
        KelyraAstrologyCalculator.EARTHLY_BRANCH_ANIMALS.indexOfFirst { it.first == namaCabang }

    private fun relasiCabang(cabangA: String, cabangB: String): String? {
        val iA = indeksCabang(cabangA)
        val iB = indeksCabang(cabangB)
        if (iA < 0 || iB < 0) return null
        return when {
            (iA + 6) % 12 == iB -> "BENTURAN"
            (13 - iA) % 12 == iB -> "GABUNGAN"
            else -> null
        }
    }

    private fun findBaZiPillarEntity(pillarType: String): LontarEntity? {
        val p = pillarType.trim().uppercase()
        return getEntityByCode("BAZI_PILAR_$p")
    }

    private fun findSpousePalaceEntity(): LontarEntity? {
        return getEntityByCode("BAZI_ISTANA_PASANGAN")
    }

    /**
     * Sintesis Cetak Biru Lontar & Rajah Batin (Data Primer Tahap 1)
     * Mengolah Data Primer (Primbon + BaZi) menjadi cetak biru batin murni tanpa AI.
     */
    fun synthesizeShadowTestResult(
        consultationId: String,
        primaryData: PrimaryDeterministicReading,
        question: String = ""
    ): ShadowTestResult {
        val wetonName = "${primaryData.dino} ${primaryData.pasaran}"
        val neptu = primaryData.neptuTotal
        val bazi = primaryData.baziData

        val coreDiag = buildString {
            append("Pamong Batin: $wetonName (Neptu $neptu). ")
            primaryData.watakNeptuEntity?.namaAsli?.let { append("Watak: $it. ") }
            bazi?.let {
                append("Day Master: ${it.dayMasterStem} (${it.dayMasterElement} ${it.dayMasterYinYang}, ${it.dayMasterStrength}). ")
                append("Pilar Hari: ${it.dayPillar.stemName} ${it.dayPillar.branchName} (${it.dayPillar.branchAnimal}). ")
            }
            if (question.isNotBlank()) {
                append("Fokus Perkara: \"$question\".")
            }
        }

        val latentPot = buildString {
            primaryData.pancasudaEntity?.namaAsli?.let { append("Naungan Pancasuda: $it. ") }
            primaryData.bintangNeptuEntity?.arahUntung?.let { append("Kejayaan: $it. ") }
            bazi?.let {
                append("Potensi Utama: ${it.dayMasterArchetype}. ")
                append("Elemen Penyelaras: ${it.favourableElements.joinToString(", ")}. ")
            }
        }

        val shadow = buildString {
            // FASE 12 — agregatSifatNegatif/agregatArahRawan tidak lagi di-.distinct() di
            // sumbernya (frekuensi kini dikirim ke Tahap 2 lewat V_AGREGAT_*), jadi
            // .distinct() dipindah ke sini supaya panel Admin ini tetap tidak menampilkan
            // frasa yang sama berulang-ulang.
            if (primaryData.agregatSifatNegatif.isNotEmpty()) {
                append("Titik Rawan Batin: ")
                append(primaryData.agregatSifatNegatif.distinct().take(4).joinToString(", "))
                append(". ")
            }
            if (primaryData.agregatArahRawan.isNotEmpty()) {
                append("Pemicu Kebocoran Energi: ")
                append(primaryData.agregatArahRawan.distinct().take(2).joinToString("; "))
                append(".")
            }
        }

        val careerWealth = buildString {
            bazi?.let {
                append("Kapasitas Finansial: ${it.wealthCapacityDescription}. ")
                append("Sektor Selaras: ${it.careerSectorsDescription}. ")
            }
            primaryData.wijiArahEntity?.arahUntung?.let { append("Arah Rezeki: $it.") }
        }

        val relational = buildString {
            bazi?.let { append("${it.spousePalaceDynamic} ") }
            if (primaryData.targetBirthDate.isNotBlank()) {
                primaryData.neptuJodohEntity?.let { append("Kecocokan Sisa 7: ${it.namaAsli} (${it.arahUntung ?: ""}). ") }
                primaryData.neptuJodohBagi5Entity?.let { append("Kecocokan Sisa 5: ${it.namaAsli} (${it.arahUntung ?: ""}).") }
            } else {
                append("Relasi berakar pada kematangan komunikasi dan penjagaan batas ruang sukma.")
            }
        }

        val existential = buildString {
            append("Tantangan eksistensial utama terletak pada penyelarasan ego batiniah dengan hukum keseimbangan kosmis. ")
            if (primaryData.agregatSifatNegatif.isNotEmpty()) {
                append("Melatih kesabaran terhadap kecenderungan: ${primaryData.agregatSifatNegatif.firstOrNull() ?: "kegelisahan rasa"}.")
            }
        }

        val actions = mutableListOf<String>()
        primaryData.agregatArahUntung.firstOrNull()?.let { actions.add("Optimalkan potensi: $it") }
        bazi?.let { actions.add("Perkuat elemen penolong (${it.favourableElements.joinToString("/")}) melalui ketenangan cipta.") }
        actions.add("Jaga hening fajar dan mawas diri sebelum mengambil keputusan krusial.")

        return ShadowTestResult(
            consultationId = consultationId,
            timestamp = System.currentTimeMillis(),
            primaryData = primaryData,
            coreDiagnosis = coreDiag,
            latentPotential = latentPot,
            shadowTraits = shadow,
            careerWealthPath = careerWealth,
            relationalDynamics = relational,
            existentialChallenge = existential,
            sacredActionBlueprint = actions
        )
    }

    // =========================================================================
    // DATA BASE PENGETAHUAN LONTAR (DARI DATASET TERFILTER)
    // =========================================================================

    private fun loadKnowledgeBase(): List<LontarEntity> {
        return listOf(
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_1_WASESA_SEGARA",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 1 (Wasesa Segara)",
                sifatPositif = listOf("sudi memberi maaf", "baik budi", "besar pribadinya", "berwibawa", "lapang dada"),
                arahUntung = "Memiliki kewibawaan tinggi dan kehidupan pribadi yang besar"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_2_TUNGGAK_SEMI",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 2 (Tunggak Semi)",
                arahUntung = "Mendapatkan kelapangan rezeki dan kemudahan penghidupan"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_3_SATRIYA_WIBAWA",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 3 (Satriya Wibawa)",
                sifatPositif = listOf("mulia", "luhur"),
                arahUntung = "Memperoleh kemuliaan serta keluhuran dalam hidup"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_4_SUMUR_SINABA",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 4 (Sumur Sinaba)",
                sifatPositif = listOf("berwawasan luas", "bijaksana"),
                arahUntung = "Menjadi sumber pengetahuan atau tempat bertanya bagi orang lain"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_5_SATRIYA_WIRANG",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 5 (Satriya Wirang)",
                arahUntung = "Menuntut kehati-hatian batin dan keteguhan menghadapi ujian rasa",
                arahRawan = "Rentan mengalami ujian kehormatan atau rasa malu jika tidak mawas diri"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_6_BUMI_KAPETAK",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 6 (Bumi Kapetak)",
                sifatPositif = listOf("rajin bekerja", "tahan menderita", "selalu menjaga kebersihan"),
                sifatNegatif = listOf("hatinya kalut"),
                arahUntung = "Kehidupan dipenuhi kerja keras dan tahan banting terhadap sengsara",
                arahRawan = "Hati sering kalut tatkala beban menumpuk"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_7_LEBU_KATIUP_ANGIN",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa 7 (Lebu Katiup Angin)",
                arahUntung = "Dinamika perjalanan hidup yang dinamis berpindah tempat dan membutuhkan jangkar ketenangan",
                arahRawan = "Rentan goyah bila keinginan belum terkabul seketika"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_BAGI_5_SRI",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa Bagi 5 (Sri)",
                arahUntung = "Selamat dan rejekinya selalu berganti-ganti diperoleh dengan berkah"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_BAGI_5_LUNGGUH",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa Bagi 5 (Lungguh)",
                arahUntung = "Akan mendapatkan pangkat, kehormatan, atau kedudukan tinggi"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_BAGI_5_GEDHONG",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa Bagi 5 (Gedhong)",
                arahUntung = "Mencapai kelapangan materi dan kecukupan sandang pangan papan"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_BAGI_5_LARA",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa Bagi 5 (Lara)",
                arahUntung = "Menguji ketabahan bersama melampaui masa prihatin",
                arahRawan = "Perlu menjaga kesehatan raga dan kesabaran emosi"
            ),
            LontarEntity(
                kode = "NEPTU_JODOH_NEPTU_JODOH_SISA_BAGI_5_PATI",
                kategori = "neptu_jodoh",
                namaAsli = "Neptu Jodoh Sisa Bagi 5 (Pati)",
                arahUntung = "Memerlukan laku prihatin dan peleburan ego kedua belah pihak",
                arahRawan = "Rentan gesekan jika memaksakan kehendak masing-masing"
            ),
            // FASE 10 -- HARI_HARI_X dan HARI_X dulu ada BERPASANGAN untuk tiap hari (14 entri
            // total). findHariEntity() selalu menemukan "HARI_X" lebih dulu, jadi "HARI_HARI_X"
            // TIDAK PERNAH terbaca -- dan ironisnya "HARI_X" yang menang itu isinya kosong di
            // tingkat atas (semua watak ada di varian[], yang appendVar belum baca sampai FASE
            // 11). Hasilnya: hariEntity efektif kosong untuk semua orang. Digabung jadi SATU
            // entri per hari: watak "HARI_HARI_X" naik ke tingkat atas (langsung terbaca
            // sekarang), varian "HARI_X" dipertahankan (siap dipakai begitu FASE 11 selesai).
            // Nol watak yang hilang, cuma disatukan.
            LontarEntity(
                kode = "HARI_AHAD",
                kategori = "hari",
                namaAsli = "Ahad",
                sifatPositif = listOf("hatinya terang", "ihlas", "cinta sesama", "suci", "pandai berbicara"),
                sifatNegatif = listOf("keras budi"),
                arahUntung = "Bakat pada bidang bercocok tanam dan bertukang, serta memiliki wibawa memimpin",
                arahRawan = "Watak keras saat mempertahankan prinsip",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Ihlas dalam segala hal", "Cinta terhadap sesama", "Suci", "Pandai berbicara", "Dapat memerintah"),
                        sifatNegatif = listOf("Keras budinya"),
                        arahUntung = "Hatinya terang dan berpandangan luas"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Baik budi"),
                        sifatNegatif = listOf("Suka bimbang", "Tidak tetap pendiriannya"),
                        arahUntung = "Kebaikan budi yang membutuhkan ketetapan hati"
                    )
                )
            ),
            LontarEntity(
                kode = "HARI_SENIN",
                kategori = "hari",
                namaAsli = "Senin",
                sifatPositif = listOf("senang kebenaran", "ihlas", "cekatan"),
                arahUntung = "Sangat cocok berkarir bekerja pada pemerintahan atau organisasi besar",
                arahRawan = "Bicaranya lugas dan tidak dapat dipermainkan",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Senang pada kebenaran", "Ihlas", "Cekatan dalam segala hal"),
                        arahUntung = "Bicaranya berwibawa dan tidak dapat dipermainkan"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Segala tingkah lakunya serba pantas dan memuaskan"),
                        arahUntung = "Perilaku yang selalu pantas dan membawa ketenangan"
                    )
                )
            ),
            LontarEntity(
                kode = "HARI_SELASA",
                kategori = "hari",
                namaAsli = "Selasa",
                sifatNegatif = listOf("pembosan", "mudah curiga"),
                arahUntung = "Bakat keprajuritan, maritim, atau penegakan hukum",
                arahRawan = "Cepat meninggalkan pekerjaan bila merasa bosan",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatNegatif = listOf("Pembosan", "Cepat meninggalkan tugas"),
                        arahUntung = "Daya gerak cepat dalam situasi genting"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatNegatif = listOf("Mudah curiga", "Cemburu", "Sulit percaya orang"),
                        arahUntung = "Kewaspadaan tinggi dalam menjaga benteng diri"
                    )
                )
            ),
            LontarEntity(
                kode = "HARI_RABU",
                kategori = "hari",
                namaAsli = "Rabu",
                sifatPositif = listOf("kebaikan berlebihan", "berbicara tegas", "pendiam"),
                sifatNegatif = listOf("jarang memikirkan akibat"),
                arahUntung = "Cocok berkarir di bidang hukum, komunikasi, atau seni, hidup berkecukupan",
                arahRawan = "Tindakan spontan tanpa perhitungan risiko matang",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Kebaikan berlimpah", "Berbicara tegas", "Pendiam"),
                        sifatNegatif = listOf("Jarang memikirkan akibat"),
                        arahUntung = "Hidup berkecukupan dan tenang"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Bertanggungjawab", "Serba pantas", "Suka bergurau"),
                        sifatNegatif = listOf("Kadang sembrono"),
                        arahUntung = "Kombinasi tanggung jawab, kesopanan, dan selera humor"
                    )
                )
            ),
            LontarEntity(
                kode = "HARI_KAMIS",
                kategori = "hari",
                namaAsli = "Kamis",
                sifatNegatif = listOf("lekas panas", "pemarah", "senang sanjungan"),
                arahUntung = "Memiliki jalur karir sebagai pemikir, pujangga, dan pembina",
                arahRawan = "Mudah terpancing emosi bila diremehkan",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatNegatif = listOf("Hatinya lekas panas", "Pemarah", "Senang pujian"),
                        arahUntung = "Bicaranya menakutkan lawan dan berwibawa"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Sangat ahli mengartikan sesuatu"),
                        sifatNegatif = listOf("Kritis mencela", "Tidak senang ada yang melebihi"),
                        arahUntung = "Keahlian analisis tajam dan standar keunggulan tinggi"
                    )
                )
            ),
            LontarEntity(
                kode = "HARI_JUM_AT",
                kategori = "hari",
                namaAsli = "Jumat",
                sifatPositif = listOf("suka menasihati", "dermawan", "suka mencari kepandaian", "watak halus", "penyayang keluarga"),
                arahUntung = "Mata pencaharian dominan di bidang perniagaan, jasa, dan edukasi",
                arahRawan = "Rentan boros karena terlampau dermawan",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Suka menasihati", "Suka memberi", "Senang mencari kepandaian", "Wataknya halus", "Penyayang kerabat"),
                        arahUntung = "Banyak sahabat yang mencintainya dan hidup berkah"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatNegatif = listOf("Perfeksionis kebersihan", "Tuntutan tinggi pada citra diri"),
                        arahUntung = "Ketelitian pada kerapian dan kesucian raga"
                    )
                )
            ),
            LontarEntity(
                kode = "HARI_SABTU",
                kategori = "hari",
                namaAsli = "Sabtu",
                sifatPositif = listOf("pekerja keras", "pandai berdagang", "Pandai mencari penghidupan (berdagang)"),
                arahUntung = "Bakat sebagai arsitek, pujangga, dan perniagaan, sangat tekun mencari nafkah",
                arahRawan = "Rentan persaingan atau rasa iri dari lingkungan sekitar"
            ),
            LontarEntity(
                kode = "PASARAN_KLIWON",
                kategori = "pasaran",
                namaAsli = "Kliwon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Banyak akal", "Pemberani"),
                        sifatNegatif = listOf("Sukar didekati", "Kadang mempermainkan orang"),
                        arahUntung = "Kecerdikan batin dan kelihaian siasat"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Pandai bicara", "Dapat mengarang bahasa", "Pemberi maaf"),
                        sifatNegatif = listOf("Menyimpan perasaan dalam hati"),
                        arahUntung = "Kemampuan komunikasi dan kelapangan dada"
                    )
                )
            ),
            LontarEntity(
                kode = "PASARAN_LEGI",
                kategori = "pasaran",
                namaAsli = "Legi",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Setia pada prinsip", "Besar kemauannya"),
                        arahUntung = "Sering selamat karena loyalitas dan ketulusan"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Pemaaf", "Sanggup berkorban", "Ihlas", "Suka menjamu orang dengan ramah"),
                        arahUntung = "Sifat pemaaf, ikhlas, dan keramahan yang tinggi"
                    )
                )
            ),
            LontarEntity(
                kode = "PASARAN_PAHING",
                kategori = "pasaran",
                namaAsli = "Pahing",
                sifatPositif = listOf("Awas", "Jinak budi"),
                sifatNegatif = listOf("Sukar menaruh curiga sebelum terbukti"),
                arahUntung = "Dapat bergaul luwes dengan berbagai kalangan",
                arahRawan = "Rentan bila diserang kabar miring"
            ),
            LontarEntity(
                kode = "PASARAN_PON",
                kategori = "pasaran",
                namaAsli = "Pon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Waspada", "Awas", "Berhati-hati", "Selalu mengingat budi baik"),
                        sifatNegatif = listOf("Kadang bingung"),
                        arahUntung = "Besar kebahagiaannya jika waspada",
                        arahRawan = "Bicaranya tajam bila tersinggung"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatNegatif = listOf("Suka memperlihatkan pencapaian", "Bangga diri"),
                        arahUntung = "Daya tarik kepemilikan dan kepercayaan diri"
                    )
                )
            ),
            LontarEntity(
                kode = "PASARAN_WAGE",
                kategori = "pasaran",
                namaAsli = "Wage",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatNegatif = listOf("Suka menyendiri", "Tertutup", "Keras pendirian"),
                        arahUntung = "Mandiri dan tidak bergantung pada belas kasih sesama"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Teguh pendiriannya"),
                        sifatNegatif = listOf("Keras hatinya", "Bicaranya tidak berubah"),
                        arahUntung = "Keteguhan pendirian dan integritas baja"
                    )
                )
            ),
            LontarEntity(
                kode = "WIJI_ARAH_WIJI_TIMUR_SISA_NEPTU_1",
                kategori = "wiji_arah",
                namaAsli = "Wiji Timur / Sisa Neptu 1",
                arahUntung = "Sandang pangan bersumber dari pengabdian karir, pegawai pemerintah, atau kepemimpinan resmi"
            ),
            LontarEntity(
                kode = "WIJI_ARAH_WIJI_SELATAN_SISA_NEPTU_2",
                kategori = "wiji_arah",
                namaAsli = "Wiji Selatan / Sisa Neptu 2",
                sifatPositif = listOf("telaten mencari rezeki"),
                arahUntung = "Sangat cocok berdagang dan mengelola niaga untuk kelapangan sandang pangan"
            ),
            LontarEntity(
                kode = "WIJI_ARAH_WIJI_BARAT_SISA_NEPTU_3",
                kategori = "wiji_arah",
                namaAsli = "Wiji Barat / Sisa Neptu 3",
                sifatPositif = listOf("tutur kata menyejukkan"),
                arahUntung = "Rezeki bersumber dari kepandaian berbicara, cocok menjadi pendidik, penasihat, atau guru"
            ),
            LontarEntity(
                kode = "WIJI_ARAH_WIJI_UTARA_SISA_NEPTU_4",
                kategori = "wiji_arah",
                namaAsli = "Wiji Utara / Sisa Neptu 4",
                sifatPositif = listOf("jujur", "awet muda"),
                arahUntung = "Jalan kebahagiaan dan rezeki berasal dari agraris, properti, atau pengelolaan bumi"
            ),
            LontarEntity(
                kode = "WIJI_ARAH_WIJI_TENGAH_SISA_NEPTU_5",
                kategori = "wiji_arah",
                namaAsli = "Wiji Tengah / Sisa Neptu 5",
                sifatPositif = listOf("disukai banyak orang"),
                arahUntung = "Luwes memilih berbagai bidang pekerjaan, selalu dipenuhi kebahagiaan dan keberuntungan"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_7",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 7",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Utara atau Timur"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_7",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 7",
                sifatPositif = listOf("Narima", "Suka berlaku seperti pertapa bijak"),
                sifatNegatif = listOf("Tidak mau kalah bicara", "Suka bepergian jauh")
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_8",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 8",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Timur"
            ),
            LontarEntity(
                kode = "NEPTU_TOTAL_JUMLAH_NEPTU_8",
                kategori = "neptu_total",
                namaAsli = "Jumlah Neptu 8",
                sifatNegatif = listOf("Pemarah", "Cepat panas hati", "Kurang sabar"),
                arahUntung = "Banyak orang terpukau oleh ketegasannya",
                arahRawan = "Marah berbahaya bila tidak dikendalikan"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_9",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 9",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Selatan"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_9",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 9",
                sifatNegatif = listOf("Baranjalan (tidak tetap pendirian)"),
                arahUntung = "Sering berpindah tempat atau berhasil di perantauan"
            ),
            LontarEntity(
                kode = "NEPTU_TOTAL_JUMLAH_NEPTU_10",
                kategori = "neptu_total",
                namaAsli = "Jumlah Neptu 10",
                sifatPositif = listOf("Pendiam", "Cerdas", "Serba pantas", "Sabar", "Sayang saudara"),
                sifatNegatif = listOf("Tidak senang ditanya saat fokus", "Banyak bicara pada tempatnya"),
                arahUntung = "Cocok menjadi konsultan, penasehat batin, atau ahli strategi"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_11",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 11",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Barat"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_11",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 11",
                sifatPositif = listOf("Sederhana", "Berani", "Percaya diri", "Suka memberi", "Ihlas")
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_12",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 12",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Utara atau Barat"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_12",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 12",
                sifatNegatif = listOf("Merasa belum puas", "Hati-hati bergaul"),
                arahUntung = "Mudah mendapat rejeki, banyak relasi yang menyenangi"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_13",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 13",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Timur"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_13",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 13",
                sifatPositif = listOf("Baik hati", "Rukun dengan saudara", "Pandai dagang"),
                sifatNegatif = listOf("Senang dipuji", "Suka terjaga malam"),
                arahUntung = "Pekerjaan niaga dilakukan sepenuh hati membawa hasil besar"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_14",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 14",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Selatan"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_14",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 14",
                sifatPositif = listOf("Cepat pandai", "Suka memperhatikan penjelasan", "Baik hati"),
                arahUntung = "Segala jenis pekerjaan dapat dikerjakan dengan cepat"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_15",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 15",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Barat"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_15",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 15",
                sifatPositif = listOf("Dapat memerintah", "Keras", "Tegas"),
                sifatNegatif = listOf("Suka mempertahankan argumen etika"),
                arahUntung = "Cukup usahanya, rejeki berkecukupan, banyak sahabat"
            ),
            LontarEntity(
                kode = "NEPTU_TOTAL_JUMLAH_NEPTU_16",
                kategori = "neptu_total",
                namaAsli = "Jumlah Neptu 16",
                sifatPositif = listOf("Sedap silakrama", "Banyak bicara", "Selalu berkreasi"),
                arahUntung = "Memiliki potensi kelapangan rezeki dan kemakmuran tinggi"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_17",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 17",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Utara atau Barat"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_17",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 17",
                sifatNegatif = listOf("Diam", "Cepat pesimis bila ditekan", "Menuntut keunikan diri"),
                arahUntung = "Membutuhkan ketelitian ekstra dalam memilih rekan kerja"
            ),
            LontarEntity(
                kode = "BINTANG_NEPTU_JUMLAH_NEPTU_18",
                kategori = "bintang_neptu",
                namaAsli = "Jumlah Neptu 18",
                arahUntung = "Arah tempat kejayaan dan kelancaran rezeki berada di Timur"
            ),
            LontarEntity(
                kode = "WATAK_NEPTU_TOTAL_JUMLAH_NEPTU_18",
                kategori = "watak_neptu_total",
                namaAsli = "Jumlah Neptu 18",
                sifatPositif = listOf("Berani", "Jiwa ksatria"),
                sifatNegatif = listOf("Kurang hati-hati", "Bicara seenaknya")
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_AHAD_JAM_2",
                kategori = "jam_kelahiran",
                namaAsli = "Ahad Jam 2",
                sifatPositif = listOf("kebenaran", "sabdaning nyata", "Bertindak atas dasar kebenaran"),
                arahUntung = "Menjadi figur bijak yang perkataannya terbukti dan disegani"
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_SENIN_JAM_1",
                kategori = "jam_kelahiran",
                namaAsli = "Senin Jam 1",
                sifatNegatif = listOf("rentan tergelincir janji"),
                arahUntung = "Menuntut integritas tinggi dan keterbukaan dalam berjanji"
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_SELASA_JAM_2",
                kategori = "jam_kelahiran",
                namaAsli = "Selasa Jam 2",
                arahUntung = "Menuntut perawatan stamina raga dan laku hening menjaga vitalitas"
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_RABU_JAM_2",
                kategori = "jam_kelahiran",
                namaAsli = "Rabu Jam 2",
                arahUntung = "Ratu wibawa mukti, memperoleh kebahagiaan dan kemuliaan hidup"
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_KAMIS_JAM_2",
                kategori = "jam_kelahiran",
                namaAsli = "Kamis Jam 2",
                sifatPositif = listOf("Penuh kasih sayang"),
                arahUntung = "Membawa daya pengasihan dan keteduhan batin yang kuat"
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_JUM_AT_JAM_2",
                kategori = "jam_kelahiran",
                namaAsli = "Jum'at Jam 2",
                sifatNegatif = listOf("Rentan godaan asmara"),
                arahUntung = "Daya pikat tinggi yang memerlukan benteng kesetiaan"
            ),
            LontarEntity(
                kode = "JAM_KELAHIRAN_SABTU_JAM_1",
                kategori = "jam_kelahiran",
                namaAsli = "Sabtu Jam 1",
                arahUntung = "Memerlukan pola hidup seimbang untuk menjaga kesegaran batin"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SABTU_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Sabtu Legi",
                sifatPositif = listOf("Kokoh pendapatnya", "Pandai mencari harta serta kaya", "Dermawan"),
                arahUntung = "Pandai mencari harta serta kaya dan dermawan"
            ),
            LontarEntity(
                kode = "LAINNYA_AHAD_PAHING",
                kategori = "lainnya",
                namaAsli = "Ahad Pahing",
                sifatPositif = listOf("Pandai", "Banyak akalnya", "Berhati-hati", "Perasaannya halus"),
                sifatNegatif = listOf("Nampaknya angkuh"),
                arahUntung = "Memiliki kelebihan dalam kecerdasan dan kelihaian strategi"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SENIN_PON",
                kategori = "weton_gabungan",
                namaAsli = "Senin Pon",
                sifatPositif = listOf("Manis pembicaraannya", "Pandai mengambil hati orang lain"),
                arahUntung = "Dapat mencari rejeki dengan diplomasi yang memikat"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SELASA_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Selasa Wage",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatNegatif = listOf("Tidak suka diatur", "Pembicaraan lugas"),
                        arahUntung = "Kemandirian tinggi dalam berkarya"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Banyak rejeki dan sahabat"),
                        arahUntung = "Banyak rejeki dan relasi luas"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_RABU_KLIWON",
                kategori = "weton_gabungan",
                namaAsli = "Rabu Kliwon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Pandai berbicara"),
                        sifatNegatif = listOf("Fokus perhatian mudah terpecah"),
                        arahUntung = "Kemampuan komunikasi lisan yang meyakinkan"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatNegatif = listOf("Perlu memelihara ketekunan"),
                        arahUntung = "Kreativitas tinggi dalam mencari jalan keluar"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_KAMIS_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Kamis Legi",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Luas pandangannya", "Ksatria"),
                        sifatNegatif = listOf("Tidak suka diremehkan"),
                        arahUntung = "Keluasan wawasan kepemimpinan"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatNegatif = listOf("Sangat cemburuan"),
                        arahUntung = "Kepekaan rasa dalam merawat komitmen"
                    )
                )
            ),
            LontarEntity(
                kode = "LAINNYA_JUM_AT_PAHING",
                kategori = "lainnya",
                namaAsli = "Jum'at Pahing",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Pendiam", "Pandai sekali"),
                        arahUntung = "Menjadi teladan banyak orang dan memiliki wawasan luas"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        arahUntung = "Keberanian menembus batasan tradisi"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SABTU_PON",
                kategori = "weton_gabungan",
                namaAsli = "Sabtu Pon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        arahUntung = "Keahlian di bidang teknik atau kepandaian mencari rejeki"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Banyak rejeki", "Berhati-hati"),
                        sifatNegatif = listOf("Hemat ketat"),
                        arahUntung = "Kondisi finansial yang terjaga rapi"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_AHAD_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Ahad Wage",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Mempunyai kemauan besar"),
                        arahUntung = "Tekad kokoh yang sulit dihalangi rintangan"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Suci segalanya", "Menolak barang haram"),
                        arahUntung = "Kehidupan rumah tangga yang baik, bersih, dan jujur"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SENIN_KLIWON",
                kategori = "weton_gabungan",
                namaAsli = "Senin Kliwon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Berfikirnya tenang", "Makin matang makin bijak"),
                        arahUntung = "Kematangan berpikir seiring bertambahnya usia"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        arahUntung = "Kelapangan rezeki penikmat kehidupan"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SELASA_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Selasa Legi",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Pendiam", "Banyak akal", "Buah fikirnya baik"),
                        arahUntung = "Selamat dan membawa keteduhan nalar"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Penuh cinta", "Berhati lapang"),
                        sifatNegatif = listOf("Keras bila ditekan"),
                        arahUntung = "Kelapangan dada yang kokoh"
                    )
                )
            ),
            LontarEntity(
                kode = "LAINNYA_RABU_PAHING",
                kategori = "lainnya",
                namaAsli = "Rabu Pahing",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatNegatif = listOf("Sedikit angkuh", "Tidak senang disaingi"),
                        arahUntung = "Mudah mendapatkan kecocokan bila dihargai kemampuannya"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        arahUntung = "Sensitivitas emosi yang tinggi terhadap rasa keadilan"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_KAMIS_PON",
                kategori = "weton_gabungan",
                namaAsli = "Kamis Pon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Hemat", "Tenang"),
                        sifatNegatif = listOf("Angkuh", "Pendiam", "Pikiran sulit ditebak"),
                        arahUntung = "Kepribadian berwibawa, rapi, dan cermat mengelola aset"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Pandai mengambil hati", "Banyak rejeki"),
                        arahUntung = "Kelapangan finansial melalui kecerdasan sosial"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_JUM_AT_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Jum'at Wage",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Tepat pembicaraannya", "Ihlas", "Terang", "Selalu berhati-hati"),
                        arahUntung = "Keteguhan menghadapi rintangan dengan kepala dingin"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Banyak rejeki", "Dapat menjadi kaya"),
                        arahUntung = "Potensi keberlimpahan materi yang tinggi"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SABTU_KLIWON",
                kategori = "weton_gabungan",
                namaAsli = "Sabtu Kliwon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Memiliki kesungguhan hati"),
                        arahUntung = "Kesungguhan hati menembus cita-cita"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        arahUntung = "Daya tahan batin dalam dinamika pergaulan"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_AHAD_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Ahad Legi",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        arahUntung = "Daya cipta nalar yang memerlukan penyaluran karya nyata"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Banyak untung", "Dapat membantu sesama"),
                        arahUntung = "Keberuntungan finansial dan suportif dalam keluarga"
                    )
                )
            ),
            LontarEntity(
                kode = "LAINNYA_SENIN_PAHING",
                kategori = "lainnya",
                namaAsli = "Senin Pahing",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatNegatif = listOf("Ambisi besar"),
                        arahUntung = "Kinerja stabil dan kemampuan menggapai target"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        arahUntung = "Kekuatan bertahan dalam kesendirian"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SELASA_PON",
                kategori = "weton_gabungan",
                namaAsli = "Selasa Pon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Tidak senang membesarkan masalah"),
                        arahUntung = "Ketenangan menghadapi sengketa rasa"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Waspada", "Banyak untung"),
                        arahUntung = "Keberuntungan finansial dan kewaspadaan tinggi"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_RABU_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Rabu Wage",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        arahUntung = "Pikiran cukupan, lapangan pekerjaan terus maju"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Ikhlas", "Hangat dalam berkasih-kasihan"),
                        arahUntung = "Kehangatan asmara dan ketulusan batin"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_KAMIS_KLIWON",
                kategori = "weton_gabungan",
                namaAsli = "Kamis Kliwon",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        sifatPositif = listOf("Bekerja bersungguh-sungguh"),
                        arahUntung = "Ketekunan kerja nyata"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Pandai", "Suka menuntut ilmu", "Pendiam"),
                        arahUntung = "Pencari ilmu yang cerdik dan mendalam"
                    )
                )
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_JUM_AT_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Jum'at Legi",
                varian = listOf(
                    LontarVarian(
                        sumber = "varian_a",
                        arahUntung = "Kritisisme nalar yang tinggi terhadap ketidakadilan"
                    ),
                    LontarVarian(
                        sumber = "varian_b",
                        sifatPositif = listOf("Ikhlas", "Suka mendermakan hartanya"),
                        arahUntung = "Kedermawanan finansial dan berkah sosial"
                    )
                )
            ),
            LontarEntity(
                kode = "LAINNYA_SABTU_PAHING",
                kategori = "lainnya",
                namaAsli = "Sabtu Pahing",
                sifatPositif = listOf("Dapat mencari keuntungan", "Memegang rahasia"),
                arahUntung = "Keberhasilan finansial dan dapat dipercaya menjaga rahasia besar"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_AHAD_PON",
                kategori = "weton_gabungan",
                namaAsli = "Ahad Pon",
                sifatPositif = listOf("Percaya pada kebaikan orang lain"),
                arahUntung = "Kemampuan menyimpan dan mengelola harta keluarga"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SENIN_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Senin Wage",
                sifatPositif = listOf("Berani", "Tahan menderita"),
                arahUntung = "Ketabahan melampaui masa sulit"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SELASA_KLIWON",
                kategori = "weton_gabungan",
                namaAsli = "Selasa Kliwon",
                arahUntung = "Bakat menjadi sastrawan, cendekiawan, atau tokoh panutan"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_RABU_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Rabu Legi",
                sifatPositif = listOf("Sederhana", "Mau memberi dan menerima"),
                arahUntung = "Keseimbangan dalam memberi dan menerima rezeki"
            ),
            LontarEntity(
                kode = "LAINNYA_KAMIS_PAHING",
                kategori = "lainnya",
                namaAsli = "Kamis Pahing",
                sifatPositif = listOf("Pendiam", "Bekerja bersungguh-sungguh"),
                arahUntung = "Mendapat kehormatan, dicintai kalangan terpandang"
            ),
            LontarEntity(
                kode = "LAINNYA_JUM_AT_PON",
                kategori = "lainnya",
                namaAsli = "Jum'at Pon",
                sifatPositif = listOf("Banyak akal fikirnya"),
                arahUntung = "Keputusan pergaulan yang tegas dan penuh prinsip"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SABTU_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Sabtu Wage",
                sifatNegatif = listOf("Kaku wataknya", "Pemarah sebentar"),
                arahUntung = "Keteguhan tekad yang cepat melupakan amarah"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_AHAD_KLIWON",
                kategori = "weton_gabungan",
                namaAsli = "Ahad Kliwon",
                sifatNegatif = listOf("Banyak keinginan"),
                arahUntung = "Daya dorong cita-cita yang tak pernah padam"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_SENIN_LEGI",
                kategori = "weton_gabungan",
                namaAsli = "Senin Legi",
                sifatPositif = listOf("Pendiam", "Tenang berfikirnya"),
                arahUntung = "Ketenangan dalam bekerja dan hasil kerja rapi"
            ),
            LontarEntity(
                kode = "LAINNYA_SELASA_PAHING",
                kategori = "lainnya",
                namaAsli = "Selasa Pahing",
                sifatNegatif = listOf("Pemalu", "Kaku hatinya"),
                arahUntung = "Ketaatan pada komitmen dan kesetiaan luhur"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_RABU_PON",
                kategori = "weton_gabungan",
                namaAsli = "Rabu Pon",
                sifatPositif = listOf("Berfikir kuat", "Suka bekerja", "Pendirian tetap"),
                arahUntung = "Kekuatan nalar dan etos kerja yang kokoh"
            ),
            LontarEntity(
                kode = "WETON_GABUNGAN_KAMIS_WAGE",
                kategori = "weton_gabungan",
                namaAsli = "Kamis Wage",
                sifatPositif = listOf("Bertanggung jawab", "Tahan menderita"),
                sifatNegatif = listOf("Keras budinya"),
                arahUntung = "Rasa tanggung jawab tinggi dalam memikul beban"
            ),
            // FASE 9 — sebelumnya cuma 7 entri (neptu 7-13) dan indeksnya SALAH: kode
            // mem-pasangkan "JUMLAH_N" dengan "SISA_(N-6)", padahal findPancasudaEntity()
            // mencari berdasar neptu % 7 (0->7). Akibatnya tak satu pun pernah cocok — bug
            // ini bahkan sudah ada di dokumen sumber 308-entitas, bukan cuma salah transkrip.
            // Sekarang 12 entri (neptu 7-18), kode dipasangkan ke sisa yang BENAR; isi/nada
            // tiap pamor TIDAK diubah (sudah melalui proses "_saring" bias/fatalisme
            // sebelumnya) — cuma diulang pada neptu lain yang berbagi sisa yang sama.
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_7_SISA_7_LEBU_KATIUP_ANGIN",
                kategori = "pancasuda",
                namaAsli = "Jumlah 7 (Sisa 7 Lebu/Katiup Angin)",
                arahUntung = "Fleksibilitas berpindah tempat dan membuka jalan di tanah rantau"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_8_SISA_1_SEGARA_WASESA",
                kategori = "pancasuda",
                namaAsli = "Jumlah 8 (Sisa 1 Segara Wasesa)",
                sifatPositif = listOf("Segala perbuatannya baik"),
                arahUntung = "Banyak rejeki dan lapang dada"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_9_SISA_2_TUNGGAK_SEMI",
                kategori = "pancasuda",
                namaAsli = "Jumlah 9 (Sisa 2 Tunggak Semi)",
                arahUntung = "Selalu mempunyai rejeki yang terus bertunas"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_10_SISA_3_SATRIYA_WIBAWA",
                kategori = "pancasuda",
                namaAsli = "Jumlah 10 (Sisa 3 Satriya Wibawa)",
                arahUntung = "Selalu menemukan kemudahan dan kemuliaan hidup"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_11_SISA_4_SUMUR_SINABA",
                kategori = "pancasuda",
                namaAsli = "Jumlah 11 (Sisa 4 Sumur Sinaba)",
                arahUntung = "Dapat menjadi tempat pengungsian dan rujukan ilmu bagi sesama"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_12_SISA_5_BUMI_KAPETAK",
                kategori = "pancasuda",
                namaAsli = "Jumlah 12 (Sisa 5 Bumi Kapetak)",
                arahUntung = "Dapat mengelola bumi dan tahan banting bekerja keras"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_13_SISA_6_SATRIYA_WIRANG",
                kategori = "pancasuda",
                namaAsli = "Jumlah 13 (Sisa 6 Satriya Wirang)",
                arahUntung = "Ditempa oleh rintangan hidup menjadi pribadi yang tahan uji"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_14_SISA_7_LEBU_KATIUP_ANGIN",
                kategori = "pancasuda",
                namaAsli = "Jumlah 14 (Sisa 7 Lebu/Katiup Angin)",
                arahUntung = "Fleksibilitas berpindah tempat dan membuka jalan di tanah rantau"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_15_SISA_1_SEGARA_WASESA",
                kategori = "pancasuda",
                namaAsli = "Jumlah 15 (Sisa 1 Segara Wasesa)",
                sifatPositif = listOf("Segala perbuatannya baik"),
                arahUntung = "Banyak rejeki dan lapang dada"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_16_SISA_2_TUNGGAK_SEMI",
                kategori = "pancasuda",
                namaAsli = "Jumlah 16 (Sisa 2 Tunggak Semi)",
                arahUntung = "Selalu mempunyai rejeki yang terus bertunas"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_17_SISA_3_SATRIYA_WIBAWA",
                kategori = "pancasuda",
                namaAsli = "Jumlah 17 (Sisa 3 Satriya Wibawa)",
                arahUntung = "Selalu menemukan kemudahan dan kemuliaan hidup"
            ),
            LontarEntity(
                kode = "PANCASUDA_JUMLAH_18_SISA_4_SUMUR_SINABA",
                kategori = "pancasuda",
                namaAsli = "Jumlah 18 (Sisa 4 Sumur Sinaba)",
                arahUntung = "Dapat menjadi tempat pengungsian dan rujukan ilmu bagi sesama"
            ),
            LontarEntity(
                kode = "NABI_NABI_IDRIS_JUMLAH_NEPTU_11",
                kategori = "nabi",
                namaAsli = "Nabi Idris (Jumlah Neptu 11)",
                sifatPositif = listOf("Senang berbuat baik"),
                arahUntung = "Jauh dari marabahaya dan tekun menuntut ilmu"
            ),
            LontarEntity(
                kode = "NABI_NABI_IBRAHIM_JUMLAH_NEPTU_12",
                kategori = "nabi",
                namaAsli = "Nabi Ibrahim (Jumlah Neptu 12)",
                sifatPositif = listOf("Integritas rezeki halal"),
                arahUntung = "Kehidupannya senantiasa terpaut pada tempat ibadah dan kesucian"
            ),
            LontarEntity(
                kode = "NABI_NABI_ADAM_JUMLAH_NEPTU_13",
                kategori = "nabi",
                namaAsli = "Nabi Adam (Jumlah Neptu 13)",
                sifatPositif = listOf("Banyak akal"),
                arahUntung = "Beruntung, mendapat anugerah dan jalan keluar"
            ),
            LontarEntity(
                kode = "NABI_NABI_SULAIMAN_JUMLAH_NEPTU_14",
                kategori = "nabi",
                namaAsli = "Nabi Sulaiman (Jumlah Neptu 14)",
                sifatPositif = listOf("Kaya materi dan pengetahuan", "Disukai dan dihormati"),
                arahUntung = "Kewibawaan kepemimpinan yang luas"
            ),
            LontarEntity(
                kode = "NABI_NABI_DAUD_JUMLAH_NEPTU_15",
                kategori = "nabi",
                namaAsli = "Nabi Daud (Jumlah Neptu 15)",
                sifatPositif = listOf("Penyayang keluarga", "Suara berwibawa"),
                arahUntung = "Kekuatan seni dan kebahagiaan bersama keluarga"
            ),
            LontarEntity(
                kode = "NABI_NABI_ISA_JUMLAH_NEPTU_16",
                kategori = "nabi",
                namaAsli = "Nabi Isa (Jumlah Neptu 16)",
                sifatPositif = listOf("Dicintai orang"),
                arahUntung = "Mendapat anugerah keteduhan dan berkah penyembuh batin"
            ),
            LontarEntity(
                kode = "NABI_NABI_MOHAMMAD_JUMLAH_NEPTU_17",
                kategori = "nabi",
                namaAsli = "Nabi Mohammad (Jumlah Neptu 17)",
                sifatPositif = listOf("Suka berbuat baik", "Amanah"),
                arahUntung = "Anugerah keluhuran budi dan perlindungan batin yang kuat"
            ),
            LontarEntity(
                kode = "NABI_NABI_YUSUP_JUMLAH_NEPTU_18",
                kategori = "nabi",
                namaAsli = "Nabi Yusup (Jumlah Neptu 18)",
                arahUntung = "Daya pikat tinggi, keberuntungan rezeki, dan kebijaksanaan menata zaman"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_MIJAN_JUMLAH_NEPTU_7",
                kategori = "bintang",
                namaAsli = "Bintang Mijan (Jumlah Neptu 7)",
                sifatPositif = listOf("Banyak untung", "Berbicara atas dasar kenyataan"),
                arahUntung = "Dapat dipercaya perkataannya"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_ARAB_JUMLAH_NEPTU_8",
                kategori = "bintang",
                namaAsli = "Bintang Arab (Jumlah Neptu 8)",
                sifatPositif = listOf("Dicintai orang", "Selamat", "Benar perbuatannya", "Dihormati"),
                arahUntung = "Cocok mengabdi pada tokoh besar, kelapangan rezeki"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_KUKUS_JUMLAH_NEPTU_9",
                kategori = "bintang",
                namaAsli = "Bintang Kukus (Jumlah Neptu 9)",
                sifatPositif = listOf("Luhur budinya", "Baik hati", "Memiliki rasa kasih sayang"),
                arahUntung = "Dicintai kalangan terhormat, keluarga sentosa"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_JADI_JUMLAH_NEPTU_10",
                kategori = "bintang",
                namaAsli = "Bintang Jadi (Jumlah Neptu 10)",
                sifatNegatif = listOf("Keras hati"),
                arahUntung = "Banyak untung dan berhasil dalam cita-cita"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_DALU_JUMLAH_NEPTU_11",
                kategori = "bintang",
                namaAsli = "Bintang Dalu (Jumlah Neptu 11)",
                sifatPositif = listOf("Sopan santun", "Enak bicaranya"),
                arahUntung = "Mendapatkan kemudahan jalan rezeki tak terduga"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_KUDA_JUMLAH_NEPTU_12",
                kategori = "bintang",
                namaAsli = "Bintang Kuda (Jumlah Neptu 12)",
                sifatNegatif = listOf("Pemarah", "Pencemburu", "Keras hati"),
                arahUntung = "Kelapangan rezeki dan mobilitas tinggi"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_ASMA_JUMLAH_NEPTU_13",
                kategori = "bintang",
                namaAsli = "Bintang Asma (Jumlah Neptu 13)",
                sifatPositif = listOf("Pekerja keras", "Disenangi sesamanya", "Pemalu"),
                arahUntung = "Dihormati dan disenangi lingkungan pergaulan"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_SUR_JUMLAH_NEPTU_14",
                kategori = "bintang",
                namaAsli = "Bintang Sur (Jumlah Neptu 14)",
                sifatPositif = listOf("Bicaranya dapat dipercaya", "Hasil kerjanya sangat baik"),
                arahUntung = "Dihormati dan mandiri dalam bekerja"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_JUN_JUMLAH_NEPTU_15",
                kategori = "bintang",
                namaAsli = "Bintang Jun (Jumlah Neptu 15)",
                sifatPositif = listOf("Lemah lembut", "Tangkas", "Rajin bekerja", "Senang berbuat baik"),
                arahUntung = "Ketangkasan berbuat kebaikan"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_SURTAN_JUMLAH_NEPTU_16",
                kategori = "bintang",
                namaAsli = "Bintang Surtan (Jumlah Neptu 16)",
                sifatNegatif = listOf("Cemburuan", "Tegas bicaranya"),
                arahUntung = "Ketegasan bicaranya disegani"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_SADA_JUMLAH_NEPTU_17",
                kategori = "bintang",
                namaAsli = "Bintang Sada (Jumlah Neptu 17)",
                sifatPositif = listOf("Sopan santun", "Sabar", "Ikhlas", "Manis tutur katanya", "Giat bekerja"),
                arahUntung = "Keluhuran budi dan ketabahan kerja"
            ),
            LontarEntity(
                kode = "BINTANG_BINTANG_SUMBUL_JUMLAH_NEPTU_18",
                kategori = "bintang",
                namaAsli = "Bintang Sumbul (Jumlah Neptu 18)",
                sifatPositif = listOf("Banyak pengetahuannya"),
                arahUntung = "Kaya wawasan, segala yang ditanam mendatangkan hasil"
            ),

            // =================================================================
            // 🔮 BAZI DAY MASTER (10 BATANG LANGIT / TIAN GAN - BOBOT 90)
            // =================================================================
            LontarEntity(
                kode = "BAZI_DAY_MASTER_JIA",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Jia (Kayu Yang - Pohon Raksasa)",
                sifatPositif = listOf("Kokoh pendirian", "Berjiwa pemimpin luhur", "Lurus dan jujur", "Pantang menyerah"),
                sifatNegatif = listOf("Keras kepala", "Kaku menghadapi perubahan tiba-tiba", "Sulit berkompromi"),
                arahUntung = "Kepemimpinan visioner, industri pendidikan, kehutanan, inovasi",
                arahRawan = "Keengganan melentur memicu keretakan saat badai ego melanda"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_YI",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Yi (Kayu Yin - Tanaman Menjalar & Bunga)",
                sifatPositif = listOf("Sangat adaptif", "Diplomatis luwes", "Kreatif", "Penuh daya lentur batin"),
                sifatNegatif = listOf("Mudah terombang-ambing", "Bergantung pada sosok pelindung", "Rentan ragu"),
                arahUntung = "Diplomasi, seni kreatif, desain, hubungan masyarakat, periklanan",
                arahRawan = "Kehilangan jati diri bila terlalu memaksakan menyesuaikan kehendak orang lain"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_BING",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Bing (Api Yang - Mentari Agung)",
                sifatPositif = listOf("Hangat bersinar", "Karismatik", "Murah hati", "Menyinari lingkungan"),
                sifatNegatif = listOf("Mudah terbakar emosi", "Terlalu blak-blakan", "Cepat bosan"),
                arahUntung = "Publik speaking, kepemimpinan publik, media, teknologi energi, hiburan",
                arahRawan = "Kelelahan batin akibat selalu menjadi sumber tenaga bagi orang lain"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_DING",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Ding (Api Yin - Cahaya Lilin & Bintang)",
                sifatPositif = listOf("Fokus mendalam", "Penuh inspirasi", "Intuitif tajam", "Teliti"),
                sifatNegatif = listOf("Sensitif perasa", "Menyimpan dendam dingin", "Mudah cemas"),
                arahUntung = "Riset filosofis, strategi rahasia, konsultan batin, teknologi canggih",
                arahRawan = "Api batin rentan padam tertiup angin cibiran orang luar"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_WU",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Wu (Tanah Yang - Gunung Karang)",
                sifatPositif = listOf("Sangat stabil", "Dapat diandalkan mutlak", "Pelindung setia", "Sabar"),
                sifatNegatif = listOf("Lambat bergerak", "Sulit diajak berubah", "Memendam beban diam-diam"),
                arahUntung = "Properti, perbankan, fondasi infrastruktur, tata kelola aset besar",
                arahRawan = "Keterlambatan merespon peluang akibat kalkulasi berlebihan"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_JI",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Ji (Tanah Yin - Tanah Taman Subur)",
                sifatPositif = listOf("Pengayom telaten", "Mendukung sesama", "Penuh toleransi", "Subur ide"),
                sifatNegatif = listOf("Mudah terpengaruh lingkungan kotor", "Over-kompromistis", "Kekurangan ketegasan"),
                arahUntung = "Pendidikan pengasuhan, agribisnis, hospitality, konseling",
                arahRawan = "Terhisap energinya oleh pihak-pihak parasit"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_GENG",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Geng (Logam Yang - Pedang Ksatria)",
                sifatPositif = listOf("Tegas berani", "Berprinsip keadilan tinggi", "Tahan banting", "Penegas aturan"),
                sifatNegatif = listOf("Terlalu keras memotong", "Dingin tanpa tedeng aling-aling", "Keras hati"),
                arahUntung = "Hukum, militer, industri manufaktur, eksekusi bisnis bertempo cepat",
                arahRawan = "Konflik terbuka yang melukai hubungan batin terdekat"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_XIN",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Xin (Logam Yin - Permata Mulia)",
                sifatPositif = listOf("Penuh keanggunan", "Menghargai kualitas", "Cerdas estetik", "Berwibawa halus"),
                sifatNegatif = listOf("Perfeksionis berlebih", "Gengsi tinggi", "Rentan tersinggung"),
                arahUntung = "Industri perhiasan, fesyen luxury, branding, diplomasi tingkat tinggi",
                arahRawan = "Rasa kecewa mendalam saat kenyataan tidak seindah standar idealnya"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_REN",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Ren (Air Yang - Samudra Luas)",
                sifatPositif = listOf("Berwawasan samudra", "Dinamis tak terbendung", "Cepat belajar", "Konektor ulung"),
                sifatNegatif = listOf("Gelisah tak menentu", "Sulit diikat aturan", "Dapat menenggelamkan"),
                arahUntung = "Ekspedisi logistik, perdagangan global, diplomasi internasional, riset makro",
                arahRawan = "Arus pikiran yang bergejolak tanpa dermaga kepastian"
            ),
            LontarEntity(
                kode = "BAZI_DAY_MASTER_GUI",
                kategori = "bazi_day_master",
                namaAsli = "Day Master Gui (Air Yin - Kabut & Awan Hujan)",
                sifatPositif = listOf("Misterius mendalam", "Imajinatif tinggi", "Penyelusup batin halus", "Empati tinggi"),
                sifatNegatif = listOf("Moody labil", "Rentan berprasangka", "Sulit ditebak"),
                arahUntung = "Spiritualitas kasepuhan, psikologi, seni sastra mistis, perancangan ide",
                arahRawan = "Tenggelam dalam ilusi dan kekhawatiran yang diciptakan sendiri"
            ),

            // =================================================================
            // 🔮 BAZI 12 CABANG BUMI (DI ZHI) & SHIO
            // =================================================================
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_ZI_TIKUS",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Zi (Shio Tikus - Air Yang)",
                sifatPositif = listOf("Sangat cerdik", "Peluang cepat terbaca", "Lincah berhemat"),
                sifatNegatif = listOf("Mudah curiga", "Kekurangan ketenangan"),
                arahUntung = "Arah Utara, strategi akumulasi aset dan kecerdikan negosiasi"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_CHOU_KERBAU",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Chou (Shio Kerbau - Tanah Yin)",
                sifatPositif = listOf("Ulet tekun", "Pekerja keras setia", "Metodis"),
                sifatNegatif = listOf("Keras kepala lambat beradaptasi"),
                arahUntung = "Arah Timur Laut, manajemen aset jangka panjang dan ketekunan"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_YIN_MACAN",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Yin (Shio Macan - Kayu Yang)",
                sifatPositif = listOf("Pemberani", "Berwibawa memimpin", "Bebas berdaulat"),
                sifatNegatif = listOf("Impulsif terburu-buru", "Enggan dikritik"),
                arahUntung = "Arah Timur Laut-Timur, inisiasi proyek besar dan terobosan"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_MAO_KELINCI",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Mao (Shio Kelinci - Kayu Yin)",
                sifatPositif = listOf("Lemah lembut beradab", "Diplomatis", "Berjiwa damai"),
                sifatNegatif = listOf("Menghindari konflik sampai lari dari tanggung jawab"),
                arahUntung = "Arah Timur, negosiasi damai, seni, dan kemitraan"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_CHEN_NAGA",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Chen (Shio Naga - Tanah Yang)",
                sifatPositif = listOf("Visioner agung", "Karisma memukau", "Ambisius positif"),
                sifatNegatif = listOf("Angkuh saat di puncak", "Idealisme berlebih"),
                arahUntung = "Arah Tenggara-Timur, kepemimpinan besar dan transformasi"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_SI_ULAR",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Si (Shio Ular - Api Yin)",
                sifatPositif = listOf("Intuitif tajam", "Perencana cermat", "Menawan elegan"),
                sifatNegatif = listOf("Menyimpan rahasia berlebihan", "Rentan cemburu"),
                arahUntung = "Arah Tenggara-Selatan, riset investigatif dan intuisi batin"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_WU_KUDA",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Wu (Shio Kuda - Api Yang)",
                sifatPositif = listOf("Energik mandiri", "Optimis membara", "Gerak cepat"),
                sifatNegatif = listOf("Cepat bosan tidak sabaran", "Boros energi"),
                arahUntung = "Arah Selatan, ekspansi bisnis cepat dan mobilitas tinggi"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_WEI_KAMBING",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Wei (Shio Kambing - Tanah Yin)",
                sifatPositif = listOf("Empati tulus", "Citarasa seni tinggi", "Penuh kasih"),
                sifatNegatif = listOf("Rentan overthinking", "Pasif menunggu"),
                arahUntung = "Arah Barat Daya-Selatan, industri kreatif dan kepedulian sosial"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_SHEN_MONYET",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Shen (Shio Monyet - Logam Yang)",
                sifatPositif = listOf("Solutif improvisasi", "Multi-talenta cerdas", "Humoris"),
                sifatNegatif = listOf("Kekurangan fokus panjang", "Gampang meremehkan"),
                arahUntung = "Arah Barat Daya-Barat, pemecahan masalah rumit dan teknologi"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_YOU_AYAM",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi You (Shio Ayam - Logam Yin)",
                sifatPositif = listOf("Teliti presisi", "Disiplin tepat waktu", "Komunikatif"),
                sifatNegatif = listOf("Kritis tajam tanpa sensor", "Perfeksionis"),
                arahUntung = "Arah Barat, audit kualitas, komunikasi, dan perbankan"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_XU_ANJING",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Xu (Shio Anjing - Tanah Yang)",
                sifatPositif = listOf("Loyalitas mutlak", "Prinsip keadilan", "Penjaga amanah"),
                sifatNegatif = listOf("Sinis terhadap orang baru", "Keras pendirian"),
                arahUntung = "Arah Barat Laut-Barat, keamanan, perlindungan aset, dan hukum"
            ),
            LontarEntity(
                kode = "BAZI_CABANG_BUMI_HAI_BABI",
                kategori = "bazi_shio",
                namaAsli = "Cabang Bumi Hai (Shio Babi - Air Yin)",
                sifatPositif = listOf("Tulus ramah", "Murah rezeki", "Menikmati harmoni"),
                sifatNegatif = listOf("Terlalu polos mudah percaya", "Manja"),
                arahUntung = "Arah Barat Laut-Utara, hospitality, kuliner, dan hubungan sosial"
            ),

            // =================================================================
            // 🔮 BAZI WU XING & TEN GODS
            // =================================================================
            LontarEntity(
                kode = "BAZI_WU_XING_KAYU",
                kategori = "bazi_wu_xing",
                namaAsli = "Elemen Wu Xing: Kayu (Pertumbuhan & Visi)",
                sifatPositif = listOf("Kreatif bertumbuh", "Berjiwa kemanusiaan"),
                sifatNegatif = listOf("Mudah marah bila terhambat"),
                arahUntung = "Sektor pendidikan, kehutanan, fesyen, desain"
            ),
            LontarEntity(
                kode = "BAZI_WU_XING_API",
                kategori = "bazi_wu_xing",
                namaAsli = "Elemen Wu Xing: Api (Gairah & Kejelasan)",
                sifatPositif = listOf("Penuh semangat", "Menginspirasi banyak jiwa"),
                sifatNegatif = listOf("Cepat membakar diri sendiri"),
                arahUntung = "Sektor teknologi informasi, media, kecantikan, penerangan"
            ),
            LontarEntity(
                kode = "BAZI_WU_XING_TANAH",
                kategori = "bazi_wu_xing",
                namaAsli = "Elemen Wu Xing: Tanah (Stabilitas & Amanah)",
                sifatPositif = listOf("Menjaga fondasi", "Pengayom terpercaya"),
                sifatNegatif = listOf("Lambat mengambil momentum"),
                arahUntung = "Sektor properti, pergudangan, material alam, asuransi"
            ),
            LontarEntity(
                kode = "BAZI_WU_XING_LOGAM",
                kategori = "bazi_wu_xing",
                namaAsli = "Elemen Wu Xing: Logam (Presisi & Wibawa)",
                sifatPositif = listOf("Tegas adil", "Eksekusi akurat"),
                sifatNegatif = listOf("Kaku dan dingin"),
                arahUntung = "Sektor hukum, perbankan, manufaktur, teknik mesin"
            ),
            LontarEntity(
                kode = "BAZI_WU_XING_AIR",
                kategori = "bazi_wu_xing",
                namaAsli = "Elemen Wu Xing: Air (Kecerdasan & Keluwesan)",
                sifatPositif = listOf("Bijak fleksibel", "Konektivitas luas"),
                sifatNegatif = listOf("Emosi tidak menentu"),
                arahUntung = "Sektor logistik, pariwisata, perdagangan, riset analitis"
            ),

            LontarEntity(
                kode = "BAZI_FAKTOR_OUTPUT",
                kategori = "bazi_ten_gods",
                namaAsli = "Ten Gods: Faktor Output (Gairah Kreatif & Bakat)",
                sifatPositif = listOf("Kreatif melahirkan karya", "Bakat ekspresi tajam"),
                arahUntung = "Membuka mata air rezeki melalui karya dan inovasi mandiri"
            ),
            LontarEntity(
                kode = "BAZI_FAKTOR_WEALTH",
                kategori = "bazi_ten_gods",
                namaAsli = "Ten Gods: Faktor Wealth (Kapasitas Finansial & Aset)",
                sifatPositif = listOf("Peka perniagaan", "Manajemen sumber daya"),
                arahUntung = "Kemampuan memutar modal dan menangkap peluang komersial"
            ),
            LontarEntity(
                kode = "BAZI_FAKTOR_INFLUENCE",
                kategori = "bazi_ten_gods",
                namaAsli = "Ten Gods: Faktor Influence (Otoritas & Kedisiplinan)",
                sifatPositif = listOf("Wibawa memimpin", "Kepatuhan tata aturan"),
                arahUntung = "Mendapat restu penguasa dan kenaikan jenjang kedudukan"
            ),
            LontarEntity(
                kode = "BAZI_FAKTOR_RESOURCE",
                kategori = "bazi_ten_gods",
                namaAsli = "Ten Gods: Faktor Resource (Daya Dukung & Keilmuan)",
                sifatPositif = listOf("Dukungan mentor", "Kedalaman ilmu dan batin"),
                arahUntung = "Perlindungan dalam kesulitan dan reputasi terhormat"
            ),
            LontarEntity(
                kode = "BAZI_FAKTOR_COMPANION",
                kategori = "bazi_ten_gods",
                namaAsli = "Ten Gods: Faktor Companion (Mitra & Jejaring)",
                sifatPositif = listOf("Kekuatan jejaring", "Solidaritas pertemanan"),
                arahUntung = "Kolaborasi memperbesar skala pencapaian hidup"
            ),

            LontarEntity(
                kode = "BAZI_ISTANA_PASANGAN",
                kategori = "bazi_istana_pasangan",
                namaAsli = "Istana Pasangan (Spouse Palace - Pilar Hari)",
                sifatPositif = listOf("Keharmonisan relasi batin", "Dukungan tulus pasangan"),
                arahUntung = "Penjagaan komunikasi dan saling menghargai ruang batin pasangan"
            ),
            LontarEntity(
                kode = "BAZI_PILAR_TAHUN",
                kategori = "bazi_pilar",
                namaAsli = "Pilar Tahun (Year Pillar - Akar & Lingkungan Luar)",
                arahUntung = "Mencerminkan warisan leluhur dan citra awal di mata publik"
            ),
            LontarEntity(
                kode = "BAZI_PILAR_BULAN",
                kategori = "bazi_pilar",
                namaAsli = "Pilar Bulan (Month Pillar - Karir & Potensi Sosial)",
                arahUntung = "Mencerminkan etos kerja, ambisi karir, dan hubungan keluarga dekat"
            ),
            LontarEntity(
                kode = "BAZI_PILAR_HARI",
                kategori = "bazi_pilar",
                namaAsli = "Pilar Hari (Day Pillar - Poros Diri & Asmara)",
                arahUntung = "Mencerminkan jati diri sejati dan dinamika hubungan pasangan"
            ),
            // FASE 8 -- 30 entri wuku baru, diambil dari dokumen sumber 13_lontar_FINAL_308entitas.json.
            // Sebelumnya kategori 'wuku' NOL entri sama sekali -> V_PUTARAN_PANJANG (dulu V_WUKU) null
            // untuk 100% pengguna, memutus K1 (panggilan_hidup) dan K2 (bayangan_batin) Tahap 2.
            LontarEntity(
                kode = "WUKU_WUKU_BALA",
                kategori = "wuku",
                namaAsli = "Wuku Bala",
                sifatNegatif = listOf("Senang berbicara / ngobrol", "Angkuh", "Perbuatannya jelek", "Tidak mengenal takut", "Acapkali membuat huru-hara"),
                arahUntung = "Disayangi bangsawan.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_DUKUT",
                kategori = "wuku",
                namaAsli = "Wuku Dukut",
                sifatPositif = listOf("Menerima takdir Dewa"),
                sifatNegatif = listOf("Banyak keinginan", "Kikir"),
                arahUntung = "Disayangi bangsawan.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_GALUNGAN",
                kategori = "wuku",
                namaAsli = "Wuku Galungan",
                sifatPositif = listOf("Dermawan"),
                sifatNegatif = listOf("Keras hatinya", "Menyukai miliknya sendiri walau buruk", "Boros", "Tidak mempunyai pendirian yang tetap"),
                arahRawan = "Celakanya berkelahi",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_GUMBREK",
                kategori = "wuku",
                namaAsli = "Wuku Gumbrek",
                sifatPositif = listOf("Ihlas"),
                arahUntung = "Disayangi bangsawan, orang takut membantah perintahnya.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_JULUNGPUJUD",
                kategori = "wuku",
                namaAsli = "Wuku Julungpujud",
                sifatPositif = listOf("Menyenangkan hati orang"),
                arahUntung = "Beruntung, jadi bahan pembicaraan yang baik, sering dicari orang.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_JULUNGWANGI",
                kategori = "wuku",
                namaAsli = "Wuku Julungwangi",
                sifatPositif = listOf("Pandai berbicara", "Ihlas memberikan hartanya", "Baik hati"),
                sifatNegatif = listOf("Tak suka menyimpan harta benda"),
                arahUntung = "Banyak yang menyenangi, disayangi bangsawan.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_KULAWU",
                kategori = "wuku",
                namaAsli = "Wuku Kulawu",
                sifatPositif = listOf("Ihlas", "Berwibawa", "Berhati lapang", "Dapat menyesuaikan diri"),
                arahUntung = "Panjang usianya.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_KUNINGAN",
                kategori = "wuku",
                namaAsli = "Wuku Kuningan",
                sifatPositif = listOf("Wajahnya menarik", "Berhati selamat"),
                sifatNegatif = listOf("Kikir"),
            ),
            LontarEntity(
                kode = "WUKU_WUKU_KURANTIL",
                kategori = "wuku",
                namaAsli = "Wuku Kurantil",
                sifatNegatif = listOf("Hatinya cepat panas tetapi sebentar", "Tak suka berdiam diri", "Suka menghamburkan uang", "Boros", "Suka serong", "Pendiriannya tidak tetap"),
                arahUntung = "Mempunyai kehormatan/kemuliaan.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_KURUWELUT",
                kategori = "wuku",
                namaAsli = "Wuku Kuruwelut",
                sifatPositif = listOf("Halus budinya"),
                sifatNegatif = listOf("Selalu salah", "Selalu bersedih"),
                arahUntung = "Selalu selamat.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_LANDEP",
                kategori = "wuku",
                namaAsli = "Wuku Landep",
                arahUntung = "Sering bekerja pada orang, membuat terang hati manusia.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_LANGKIR",
                kategori = "wuku",
                namaAsli = "Wuku Langkir",
                sifatNegatif = listOf("Sangat panas", "Lancang", "Berani", "Tingkah lakunya buruk tak dapat dipercaya", "Tidak memperdulikan nasihat yang baik"),
                arahRawan = "Celakanya jika kecurian dan berkelahi",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_MADANGKUNGAN",
                kategori = "wuku",
                namaAsli = "Wuku Madangkungan",
                sifatPositif = listOf("Berbudi baik", "Pasrah akan takdir/Ihlas"),
                sifatNegatif = listOf("Senang berbicara banyak"),
                arahUntung = "Mata pencahariannya di laut.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_MAKTAL",
                kategori = "wuku",
                namaAsli = "Wuku Maktal",
                sifatPositif = listOf("Manis tutur katanya", "Berhati lapang"),
                arahUntung = "Disenangi orang banyak, pengabdiannya diterima, kekayaan dan pangkat/derajat datangnya bersamaan.",
                arahRawan = "Celakanya jika berkelahi",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_MANAIL",
                kategori = "wuku",
                namaAsli = "Wuku Manail",
                sifatPositif = listOf("Firasatnya tajam"),
                sifatNegatif = listOf("Selalu curiga"),
            ),
            LontarEntity(
                kode = "WUKU_WUKU_MARAKEH",
                kategori = "wuku",
                namaAsli = "Wuku Marakeh",
                sifatPositif = listOf("Kebaikan hati", "Selalu ingat"),
            ),
            LontarEntity(
                kode = "WUKU_WUKU_MONDASIA",
                kategori = "wuku",
                namaAsli = "Wuku Mondasia",
                sifatPositif = listOf("Kuat bekerja", "Hemat"),
                sifatNegatif = listOf("Gila hormat"),
                arahRawan = "Tidak dapat akur dengan saudara",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_PAHANG",
                kategori = "wuku",
                namaAsli = "Wuku Pahang",
                sifatPositif = listOf("Ihlas akan hartanya"),
                sifatNegatif = listOf("Mudah mengeluarkan perkataan", "Ucapannya memanaskan yang mendengarkan", "Serong", "Iri hati"),
                arahUntung = "Mempunyai kedudukan/jabatan.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_PRANGBAKAT",
                kategori = "wuku",
                namaAsli = "Wuku Prangbakat",
                sifatPositif = listOf("Tangkas"),
                sifatNegatif = listOf("Angkuh", "Kaku hatinya"),
                arahUntung = "Panjang usia, banyak rejeki.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_SINTA",
                kategori = "wuku",
                namaAsli = "Wuku Sinta",
                sifatPositif = listOf("Mengerti akan wahyu"),
                sifatNegatif = listOf("Hatinya tidak tenteram"),
                arahUntung = "Menjadi pelindung orang sakit, memiliki kemuliaan, segala sesuatu mendapatkan rintangan.",
                arahRawan = "Perlu kewaspadaan ekstra saat memasuki fase hidup yang baru",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_SUNGSANG",
                kategori = "wuku",
                namaAsli = "Wuku Sungsang",
                sifatPositif = listOf("Ihlas jika hartanya diminta"),
                sifatNegatif = listOf("Boros", "Selalu tidak merasa bahagia", "Tamak", "Berhati gelap"),
                arahUntung = "Selalu menggunakan tangannya untuk mengerjakan sesuatu.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_TAMBIR",
                kategori = "wuku",
                namaAsli = "Wuku Tambir",
                sifatNegatif = listOf("Besar kemauannya", "Di batinnya selalu mengharapkan hasil", "Suka memuji diri sendiri", "Tidak berbudi / tidak baik budinya"),
                arahRawan = "Celakanya jika difitnah orang",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_TOLU",
                kategori = "wuku",
                namaAsli = "Wuku Tolu",
                sifatNegatif = listOf("Tidak tenang", "Angkuh"),
                arahUntung = "Kemuliaannya di hari kemudian.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WARIGAGUNG",
                kategori = "wuku",
                namaAsli = "Wuku Warigagung",
                sifatPositif = listOf("Hemat"),
                sifatNegatif = listOf("Sangat ramai jika berbicara", "Angkuh", "Suka berbuat buruk"),
                arahUntung = "Kemuliaannya dikemudian hari, orang yang memperhatikan sekali kehidupannya.",
                arahRawan = "Celakanya dibuat oleh sahabatnya",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WARIGALIT",
                kategori = "wuku",
                namaAsli = "Wuku Warigalit",
                sifatNegatif = listOf("Cemburuan", "Selalu bersusah hati"),
                arahRawan = "Rentan merasa berkekurangan meski usaha sudah maksimal",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WATUGUNUNG",
                kategori = "wuku",
                namaAsli = "Wuku Watugunung",
                sifatPositif = listOf("Menyenangi ketenangan"),
                sifatNegatif = listOf("Banyak tingkah lakunya"),
                arahUntung = "Bersikap seperti pendeta.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WAYANG",
                kategori = "wuku",
                namaAsli = "Wuku Wayang",
                sifatPositif = listOf("Ihlas", "Berbakti", "Berhati tenteram"),
                sifatNegatif = listOf("Akhirnya ruwet"),
                arahUntung = "Banyak yang menyukai, pengaruhnya besar, disayangi bangsawan, mulia.",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WUGU",
                kategori = "wuku",
                namaAsli = "Wuku Wugu",
                sifatPositif = listOf("Hatinya terbuka"),
                sifatNegatif = listOf("Cemburuan", "Kurang pergaulan", "Kikir"),
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WUKIR",
                kategori = "wuku",
                namaAsli = "Wuku Wukir",
                sifatPositif = listOf("Prihatin", "Sopan santun budinya"),
                sifatNegatif = listOf("Tidak senang jika ada yang melebihi dirinya", "Budinya tidak dapat dipercaya"),
                arahUntung = "Selalu memerintah dimanapun berada.",
                arahRawan = "Celakanya difitnah",
            ),
            LontarEntity(
                kode = "WUKU_WUKU_WUYE",
                kategori = "wuku",
                namaAsli = "Wuku Wuye",
                sifatPositif = listOf("Ihlas", "Menyenangkan sesamanya", "Mengerti akan segala kebaikan"),
                sifatNegatif = listOf("Cemburuan", "Lekas putus asa"),
                arahUntung = "Panjang usianya.",
            ),
            LontarEntity(
                kode = "BAZI_PILAR_JAM",
                kategori = "bazi_pilar",
                namaAsli = "Pilar Jam (Hour Pillar - Karya Akhir & Harapan)",
                arahUntung = "Mencerminkan buah karya masa tua dan hubungan dengan generasi penerus"
            ),
            // FASE 10 -- 30 entri tanggal baru (kategori sebelumnya nol entri sama sekali).
            LontarEntity(
                kode = "TANGGAL_TANGGAL_1",
                kategori = "tanggal",
                namaAsli = "Tanggal 1",
                sifatNegatif = listOf("Angkuh", "Besar kemauannya", "Jika maksudnya tidak tercapai lalu berputus asa dan tidak dapat diperbaiki oleh orang lain", "Berputus asa"),
                arahUntung = "Menjadi urusan orang jika maksud tak tercapai.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_10",
                kategori = "tanggal",
                namaAsli = "Tanggal 10",
                sifatPositif = listOf("Pandai"),
                sifatNegatif = listOf("Pepet sumber", "Pelupa", "Suka menceritakan baik/buruknya orang", "Suka menceritakan orang"),
                arahUntung = "Kepandaian yang tertutupi oleh sifat pelupa dan suka bergosip.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_11",
                kategori = "tanggal",
                namaAsli = "Tanggal 11",
                sifatPositif = listOf("Berfikirnya luas", "Tahu sopan santun", "Berfikir luas"),
                sifatNegatif = listOf("Berlagak dan mengaku pandai", "Berlagak pandai"),
                arahUntung = "Kecerdasan luas dengan kecenderungan sombong.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_12",
                kategori = "tanggal",
                namaAsli = "Tanggal 12",
                sifatPositif = listOf("Berbicara tepat", "Dapat menyelesaikan sesuatu"),
                sifatNegatif = listOf("Jika diam kurang menyenangkan", "Suka mempunyai niat yang tersembunyi", "Diam kurang menyenangkan", "Punya niat tersembunyi"),
                arahUntung = "Kemampuan menyelesaikan masalah yang diiringi niat tersembunyi.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_13",
                kategori = "tanggal",
                namaAsli = "Tanggal 13",
                sifatPositif = listOf("Pandai berbicara", "Tepat", "Banyak akalnya", "Banyak akal"),
                sifatNegatif = listOf("Keras hatinya tetapi hanya sebentar", "Suka marah tetapi juga cepat hilang", "Keras hati sebentar", "Suka marah cepat hilang"),
                arahUntung = "Kecerdasan komunikasi dengan emosi yang fluktuatif.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_14",
                kategori = "tanggal",
                namaAsli = "Tanggal 14",
                sifatPositif = listOf("Percaya pada diri sendiri", "Suka bicara yang baik", "Tahu akan perbuatan yang suci lahir dan batin", "Percaya diri", "Suka bicara baik", "Suci lahir batin"),
                arahUntung = "Kepercayaan diri, tutur kata baik, dan kesucian hati.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_15",
                kategori = "tanggal",
                namaAsli = "Tanggal 15",
                sifatPositif = listOf("Terang", "Banyak bicara yang suci", "Banyak bicara suci"),
                arahUntung = "Berfikirnya cukupan, berpotensi menjadi sastrawan.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_16",
                kategori = "tanggal",
                namaAsli = "Tanggal 16",
                sifatNegatif = listOf("Ceroboh", "Malu bekerja", "Pelupa", "Jelek"),
                arahUntung = "Karakter negatif secara umum.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_17",
                kategori = "tanggal",
                namaAsli = "Tanggal 17",
                sifatPositif = listOf("Banyak sahabatnya yang menyetujui pendapatnya", "Baik", "Suci", "Sering memperhitungkan baik/buruk", "Sering memperhitungkan"),
                arahUntung = "Dukungan sosial yang kuat dan kebijaksanaan.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_18",
                kategori = "tanggal",
                namaAsli = "Tanggal 18",
                sifatPositif = listOf("Banyak akal", "Pandai bicara"),
                arahUntung = "Kecerdikan dan kepandaian bicara yang menonjol.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_19",
                kategori = "tanggal",
                namaAsli = "Tanggal 19",
                sifatPositif = listOf("Suka menyumbangkan fikiran, makan, uang kepada orang", "Suka menyumbang"),
                sifatNegatif = listOf("Keras hatinya", "Sering marah tetapi hanya sebentar", "Sering marah sebentar"),
                arahUntung = "Kedermawanan yang diwarnai sifat keras hati.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_2",
                kategori = "tanggal",
                namaAsli = "Tanggal 2",
                sifatPositif = listOf("Banyak anak dan sahabat", "Banyak anak", "Banyak sahabat"),
                sifatNegatif = listOf("Tidak semuanya disayanginya", "Pelupa", "Cepat putus asa"),
                arahUntung = "Kondisi pertemanan dan keluarga yang tidak merata kasih sayangnya.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_20",
                kategori = "tanggal",
                namaAsli = "Tanggal 20",
                sifatNegatif = listOf("Pelupa", "Tak suka berfikir", "Senang menerima pengaduan orang tentang hal baik dan buruk", "Senang menerima pengaduan"),
                arahUntung = "Karakter yang mudah terpengaruh dan pasif dalam berpikir.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_21",
                kategori = "tanggal",
                namaAsli = "Tanggal 21",
                sifatPositif = listOf("Luas fikirannya", "Sopan santun", "Tahu tabiat baik/jelek", "Tahu tabiat"),
                sifatNegatif = listOf("Suka berlagak dan mengaku pandai", "Suka berlagak pandai"),
                arahUntung = "Pengetahuan luas dengan kecenderungan sombong.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_22",
                kategori = "tanggal",
                namaAsli = "Tanggal 22",
                sifatPositif = listOf("Suka berfikir", "Jika pendiam baik", "Jika banyak bicara perkataannya banyak tepat dan pengetahuannya benar", "Pendiam baik", "Bicara tepat", "Pengetahuan benar"),
                arahUntung = "Kebijaksanaan baik saat berbicara maupun diam.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_23",
                kategori = "tanggal",
                namaAsli = "Tanggal 23",
                sifatPositif = listOf("Pandai bicara", "Tepat", "Banyak akal", "Cepat kembali tenang"),
                sifatNegatif = listOf("Pemarah tetapi hanya sebentar kembali berfikir tenang", "Pemarah sebentar"),
                arahUntung = "Kemampuan komunikasi dan akal dengan amarah sesaat.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_24",
                kategori = "tanggal",
                namaAsli = "Tanggal 24",
                sifatPositif = listOf("Suci hati, lahir batin", "Bicaranya banyak yang baik", "Luas pengetahuannya", "Suci hati", "Lahir batin", "Bicara baik", "Luas pengetahuan"),
                arahUntung = "Karakter yang bersih, luas pengetahuan, dan bertutur kata baik.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_25",
                kategori = "tanggal",
                namaAsli = "Tanggal 25",
                sifatPositif = listOf("Bicaranya banyak yang suci", "Bicara suci"),
                arahUntung = "Pengetahuannya sedang, berpotensi menjadi sastrawan dan segala sesuatunya terang.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_26",
                kategori = "tanggal",
                namaAsli = "Tanggal 26",
                sifatNegatif = listOf("Jelek", "Pelupa", "Berfikirnya ceroboh", "Pemalas", "Hatinya buruk", "Berfikir ceroboh", "Hati buruk"),
                arahUntung = "Karakter dan pemikiran negatif secara keseluruhan.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_27",
                kategori = "tanggal",
                namaAsli = "Tanggal 27",
                sifatPositif = listOf("Banyak famili/ sanak saudara", "Suka bersatu dalam bekerja", "Selalu memperhitungkan baik/buruk", "Selalu memperhitungkan"),
                arahUntung = "Hubungan kekeluargaan kuat, kolaboratif, dan hati-hati.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_28",
                kategori = "tanggal",
                namaAsli = "Tanggal 28",
                sifatNegatif = listOf("Perkataannya tak menyenangkan", "Banyak bicara"),
                arahUntung = "Cara berkomunikasi yang kurang menyenangkan bagi lawan bicara.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_29",
                kategori = "tanggal",
                namaAsli = "Tanggal 29",
                sifatPositif = listOf("Lekas tenang", "Suka memberi uang/makanan kepada orang", "Suka memberi"),
                sifatNegatif = listOf("Keras hatinya", "Pemarah"),
                arahUntung = "Sifat keras hati yang disertai kedermawanan.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_3",
                kategori = "tanggal",
                namaAsli = "Tanggal 3",
                sifatPositif = listOf("Sederhana", "Mukanya manis", "Mencintai/mudah menyayangi", "Mencintai"),
                sifatNegatif = listOf("Hatinya keras"),
                arahUntung = "Kombinasi antara kesederhanaan, kekerasan hati, dan kasih sayang.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_30",
                kategori = "tanggal",
                namaAsli = "Tanggal 30",
                sifatNegatif = listOf("Angkuh"),
                arahUntung = "Banyak untungnya, mampu mengatasi rintangan besar.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_4",
                kategori = "tanggal",
                namaAsli = "Tanggal 4",
                sifatPositif = listOf("Ingatannya kuat", "Pandai berbicara", "Banyak berfikir tentang hal yang baik", "Banyak berfikir hal baik"),
                arahUntung = "Kecerdasan, kemampuan komunikasi, dan fokus pada kebaikan.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_5",
                kategori = "tanggal",
                namaAsli = "Tanggal 5",
                sifatPositif = listOf("Pandai berbicara", "Suka memberi uang/makanan kepada orang", "Suci", "Tak suka boros", "Suka memberi"),
                sifatNegatif = listOf("Suka menyakiti", "Pemarah"),
                arahUntung = "Kemampuan komunikasi dan kedermawanan yang diwarnai sifat menyakiti dan pemarah.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_6",
                kategori = "tanggal",
                namaAsli = "Tanggal 6",
                sifatNegatif = listOf("Bodoh", "Pelupa", "Ceroboh", "Malas"),
                arahUntung = "Kondisi mental dan sikap kerja yang negatif.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_7",
                kategori = "tanggal",
                namaAsli = "Tanggal 7",
                sifatPositif = listOf("Pandai berbicara"),
                arahUntung = "Kemampuan komunikasi yang menonjol.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_8",
                kategori = "tanggal",
                namaAsli = "Tanggal 8",
                sifatPositif = listOf("Jalan fikirannya/buah fikirannya baik", "Banyak sahabat", "Berhati-hati/menghitung baik/buruk", "Fikirannya baik", "Berhati-hati"),
                arahUntung = "Kebijaksanaan, kehati-hatian, dan hubungan sosial yang baik.",
            ),
            LontarEntity(
                kode = "TANGGAL_TANGGAL_9",
                kategori = "tanggal",
                namaAsli = "Tanggal 9",
                sifatPositif = listOf("Cepat tenang kembali", "Ihlas jika barangnya diminta", "Ihlas"),
                sifatNegatif = listOf("Keras hati", "Pemarah"),
                arahUntung = "Kekerasan hati dan amarah yang cepat mereda, serta keikhlasan.",
            ),
            // FASE 10 -- 11 dari 12 entri bulan_jawa (kategori sebelumnya nol entri). DULKAIDAH tidak ada di dokumen sumber 308-entitas -- dikosongkan jujur, bukan dikarang.
            LontarEntity(
                kode = "BULAN_JAWA_ASYURA",
                kategori = "bulan_jawa",
                namaAsli = "Asyura",
                sifatPositif = listOf("Jika pandai pandai sekali", "Jika bodoh juga bodoh sekali"),
                sifatNegatif = listOf("Pendiam"),
                arahUntung = "Angan-angannya tinggi.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_BESAR",
                kategori = "bulan_jawa",
                namaAsli = "Besar",
                sifatPositif = listOf("Jika baik kebaikannya melebihi"),
                sifatNegatif = listOf("Demikian juga kalau buruk", "Sering mencelakakan"),
                arahUntung = "Kecenderungan ekstrem baik dalam kebaikan maupun keburukan.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_JUMADILAKIR",
                kategori = "bulan_jawa",
                namaAsli = "Jumadilakir",
                sifatPositif = listOf("Berani", "Sopan santun", "Pandai"),
                arahUntung = "Kombinasi keberanian, kesopanan, dan kepintaran.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_JUMADILAWAL",
                kategori = "bulan_jawa",
                namaAsli = "Jumadilawal",
                sifatPositif = listOf("Setia", "Percaya diri sendiri"),
                sifatNegatif = listOf("Bodoh"),
                arahUntung = "Keterbatasan intelek diimbangi kesetiaan dan kepercayaan diri.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_PUASA",
                kategori = "bulan_jawa",
                namaAsli = "Puasa",
                sifatPositif = listOf("Baik hati"),
                sifatNegatif = listOf("Pendiam"),
                arahUntung = "Kebaikan hati dalam kesunyian.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_RABIULAKIR",
                kategori = "bulan_jawa",
                namaAsli = "Rabiulakir",
                sifatPositif = listOf("Sifatnya luas segala baik dan buruk dapat ditampung", "Tangkas"),
                sifatNegatif = listOf("Jika marah menghawatirkan"),
                arahUntung = "Kapasitas adaptasi besar dengan potensi marah yang menakutkan.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_RABIULAWAL",
                kategori = "bulan_jawa",
                namaAsli = "Rabiulawal",
                sifatPositif = listOf("Suka memberi nasihat yang baik"),
                sifatNegatif = listOf("Keras dalam segalanya"),
                arahUntung = "Dapat menjadi priyayi, kaya.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_REJEB",
                kategori = "bulan_jawa",
                namaAsli = "Rejeb",
                sifatPositif = listOf("Batinnya pandai melebihi sesamanya"),
                sifatNegatif = listOf("Lahirnya bodoh"),
                arahUntung = "Kepintaran batin yang tersembunyi.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_RUWAH",
                kategori = "bulan_jawa",
                namaAsli = "Ruwah",
                sifatPositif = listOf("Jika berbicara tepat"),
                sifatNegatif = listOf("Pendiam"),
                arahUntung = "Dipuja oleh sesamanya.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_SAPAR",
                kategori = "bulan_jawa",
                namaAsli = "Sapar",
                sifatPositif = listOf("Tingkah lakunya serba tenang"),
                sifatNegatif = listOf("Pemarah", "Dalam bekerja selalu tergesa-gesa"),
                arahUntung = "Kontradiksi antara tindakan dan ketenangan tingkah laku.",
            ),
            LontarEntity(
                kode = "BULAN_JAWA_SYAWAL",
                kategori = "bulan_jawa",
                namaAsli = "Syawal",
                sifatNegatif = listOf("Keras budinya", "Kemauannya tidak dapat dibelokkan oleh siapapun"),
                arahUntung = "Sifat keras kepala dan tekad kuat.",
            )
        )
    }
}
