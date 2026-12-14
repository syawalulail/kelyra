package com.example.kelyra.data.safety

/**
 * FASE 0.3 — PEMINDAI KERAHASIAAN METODE.
 *
 * Pengguna TIDAK BOLEH melihat jejak mesin perhitungan yang sebenarnya (kaidah lontar
 * kasepuhan & empat pilar). Yang mereka baca harus terasa sebagai "metode" milik masing-masing
 * host. Prompt sudah melarang istilah-istilah itu, tapi larangan prompt bersifat imbauan —
 * modelnya bisa saja lolos. Berkas ini adalah lapis terakhir: memeriksa teks yang SUDAH jadi,
 * tepat sebelum ditampilkan atau disimpan.
 *
 * DUA TINGKAT, sengaja dibedakan:
 *
 *  - [Tingkat.KERAS]  istilah yang tidak punya makna lain dalam bahasa Indonesia sehari-hari.
 *                     Kemunculannya = kebocoran. Inilah yang memicu pengulangan/penolakan.
 *
 *  - [Tingkat.LUNAK]  kata yang KEBETULAN juga kata Indonesia biasa ("api", "air", "tanah",
 *                     "pilar", "unsur"). Tidak boleh memblokir, karena "air mata" dan "tanah air"
 *                     itu wajar. Dicatat untuk ditinjau manusia, bukan untuk menghentikan alur.
 *
 * Nama-nama cabang bumi (Zi, Si, Wu, Wei, You, Hai, Yin...) SENGAJA TIDAK dicari satu per satu:
 * "si", "you", "hai", dan terutama "yang" adalah kata yang terlalu umum — mencarinya akan
 * melumpuhkan pemindai dengan positif palsu. Kebocoran semacam itu ditangkap lewat [POLA_KERAS]
 * yang mencari bentuk gabungannya ("cabang bumi ...", "naungan Ular", "Yin (-)").
 *
 * Dipakai di FASE 6. Di FASE 0 berkas ini hanya dibuat & diuji.
 */
object SecrecyGuard {

    enum class Tingkat { KERAS, LUNAK }

    data class Temuan(
        val istilah: String,
        val tingkat: Tingkat,
        val posisi: Int,
        val kutipan: String
    )

    // =====================================================================================
    // 1. ISTILAH TINGKAT KERAS — kemunculannya selalu berarti bocor
    // =====================================================================================

    private val ISTILAH_KERAS: List<String> = listOf(
        // -- nama sistem & istilah teknisnya
        "primbon", "weton", "neptu", "wuku", "pancasuda", "pranata mangsa", "rakam",
        "wiji arah", "dino pasaran", "kalender jawa", "penanggalan jawa",
        "ba zi", "bazi", "four pillars", "empat pilar", "day master", "daymaster",
        "heavenly stem", "earthly branch", "tian gan", "di zhi", "wu xing", "wuxing",
        "ten gods", "na yin", "nayin", "shio", "zodiak cina", "zodiak tionghoa",
        "astrologi tiongkok", "batang langit", "cabang bumi", "istana pasangan",

        // -- lima nama pasaran (inti kebocoran paling sering)
        "legi", "pahing", "paing", "pon", "wage", "kliwon",

        // -- tujuh nama pamor sukma
        "wasesa segara", "segara wasesa", "tunggak semi", "satria wibawa", "satriya wibawa",
        "sumur sinaba", "bumi kapetak", "satria wirang", "satriya wirang",
        "lebu katiyub angin", "lebu katiup angin", "pamor sukma",

        // -- nama pancasuda / rakam yang khas
        "sanggar waringin", "mantri sinaroja", "macan ketawan", "kala tinantang",
        "nuju pati", "demang kandhuruan", "anarani laku",

        // -- nama wuku yang khas (yang ambigu ada di daftar LUNAK)
        "landep", "wukir", "kurantil", "gumbreg", "gumbrek", "warigalit", "warigagung",
        "julungwangi", "sungsang", "langkir", "mondasia", "julungpujud", "kuruwelut",
        "marakeh", "tambir", "madangkungan", "maktal", "wuye", "manail", "prangbakat",
        "wugu", "kulawu", "dukut", "watugunung",

        // -- sepuluh nama batang langit
        "jia", "bing", "geng", "xin", "gui",

        // -- nama hitungan jodoh
        "sujanan", "pesthi", "tinari", "topo", "pegat",

        // -- sisa istilah teknis yang sempat muncul di pipa data
        "sisa bagi", "jumlah neptu", "spouse palace", "strong qi",

        // -- FASE 15: istilah wanci (12 laras jam kelahiran). Hanya nama laras yang
        // DISTINGTIF ditambahkan di sini -- "Fajar", "Asar", "Sirep", "Wengi", "Ratri",
        // "Sirna", "Bedhug", "Byar" adalah kata Indonesia/Jawa umum sehari-hari (risiko
        // positif-palsu terlalu tinggi kalau diblokir keras) dan sengaja DILEWATKAN,
        // sama seperti nama wuku yang ambigu di atas.
        "wanci", "sandyakala", "lingsir kulon", "surya mletik"
    )

    // =====================================================================================
    // 2. ISTILAH TINGKAT LUNAK — kata Indonesia biasa; hanya dicatat, tidak memblokir
    // =====================================================================================

    private val ISTILAH_LUNAK: List<String> = listOf(
        "elemen", "unsur", "pilar",
        "kayu", "api", "tanah", "logam", "air",
        // nama wuku yang juga kata/nama umum
        "sinta", "tolu", "galungan", "kuningan", "pahang", "bala", "wayang",
        // batang langit yang bentuknya terlalu pendek/umum
        "yi", "ding", "ren"
    )

    // =====================================================================================
    // 3. FRASA WAJAR — dikecualikan sebelum istilah LUNAK dicari
    //    (dimasker lebih dulu, sehingga "air" di dalam "air mata" tidak pernah terlihat)
    // =====================================================================================

    private val FRASA_DIKECUALIKAN: List<String> = listOf(
        "air mata", "air mawar", "air muka", "air jernih", "air bersih", "air tenang",
        "air bah", "air surut", "air pasang", "mata air", "tanah air", "seperti air",
        "bagai air", "aliran air",
        "tanah lapang", "tanah rantau", "menapak tanah", "kaki di tanah", "membumi",
        "api semangat", "api asmara", "api cemburu", "bara api", "membakar api",
        "kayu bakar", "kayu jati", "pilar utama", "pilar penyangga", "pilar hidup",
        "unsur kejutan", "unsur baru", "elemen kejutan"
    )

    // =====================================================================================
    // 4. POLA KERAS — bentuk gabungan yang tidak tertangkap pencarian kata tunggal
    // =====================================================================================

    private val POLA_KERAS: List<Pair<String, Regex>> = listOf(
        "shio <hewan>" to Regex("""\bshio\s+\p{L}+""", RegexOption.IGNORE_CASE),
        "naungan <hewan zodiak>" to Regex(
            """\b(naungan|bernaung|bernanung|lahir\s+tahun)\s+(tikus|kerbau|macan|kelinci|naga|ular|kuda|kambing|monyet|ayam|anjing|babi)\b""",
            RegexOption.IGNORE_CASE
        ),
        "pilar tahun/bulan/hari/jam" to Regex(
            """\bpilar\s+(tahun|bulan|hari|jam)\b""", RegexOption.IGNORE_CASE
        ),
        "yin/yang sebagai kutub" to Regex(
            """\byin\s*[-(–]|\byin\s+dan\s+yang\b|\byin-?yang\b|\byang\s*\(\s*\+\s*\)""",
            RegexOption.IGNORE_CASE
        ),
        "elemen/unsur + nama unsur" to Regex(
            """\b(elemen|unsur)\s+(kayu|api|tanah|logam|air)\b""", RegexOption.IGNORE_CASE
        ),
        "hari + pasaran" to Regex(
            """\b(minggu|ahad|senin|selasa|rabu|kamis|jumat|jum'at|sabtu)\s+(legi|pahing|paing|pon|wage|kliwon)\b""",
            RegexOption.IGNORE_CASE
        ),
        // kunci variabel internal yang tidak boleh pernah ikut keluar
        "kunci variabel internal" to Regex("""\bV_[A-Z][A-Z0-9_]{2,}\b"""),
        // penanda meta Tahap 2
        "penanda meta tahap 2" to Regex("""_jangkar|_catatan_kekosongan|pihak_[ab]\b|DATA_(PRIMER|SEKUNDER)""")
    )

    // =====================================================================================
    // 5. MESIN PEMINDAI
    // =====================================================================================

    private const val KARAKTER_MASKER = '#'

    private val REGEX_KERAS: List<Pair<String, Regex>> by lazy {
        ISTILAH_KERAS.map { it to bangunRegexKata(it) }
    }
    private val REGEX_LUNAK: List<Pair<String, Regex>> by lazy {
        ISTILAH_LUNAK.map { it to bangunRegexKata(it) }
    }
    private val REGEX_PENGECUALIAN: List<Regex> by lazy {
        FRASA_DIKECUALIKAN.map { bangunRegexKata(it, izinkanKlitik = true) }
    }

    /**
     * Membangun regex batas-kata yang toleran terhadap jumlah spasi di antara suku katanya.
     *
     * [izinkanKlitik] dipakai KHUSUS untuk frasa pengecualian. Dalam bahasa Indonesia, klitik
     * kepemilikan menempel langsung pada kata bendanya: "air mata" -> "air mata**nya**",
     * "api semangat" -> "api semangat**nya**". Tanpa toleransi ini, batas kata di ujung frasa
     * gagal, maskernya tidak menyala, dan kata umum seperti "air" ikut tertuduh bocor — persis
     * kegagalan yang tertangkap uji `frasa wajar berunsur kata umum tidak dianggap temuan`.
     *
     * Sengaja TIDAK dipakai pada daftar istilah terlarang: di sana batas kata yang ketat justru
     * yang mencegah "tetapi"/"apinya"/"ponsel" tertangkap sebagai "api"/"pon".
     */
    private fun bangunRegexKata(istilah: String, izinkanKlitik: Boolean = false): Regex {
        val inti = istilah.trim().split(Regex("\\s+")).joinToString("""\s+""") { Regex.escape(it) }
        val ekor = if (izinkanKlitik) """(?:nya|mu|ku|lah|kah|pun)?""" else ""
        return Regex("""(?<!\p{L})$inti$ekor(?!\p{L})""", RegexOption.IGNORE_CASE)
    }

    /**
     * Memindai satu teks. Mengembalikan seluruh temuan, KERAS lebih dulu.
     *
     * Istilah LUNAK dicari pada salinan teks yang frasa wajarnya sudah dimasker, sehingga
     * "air" di dalam "air mata" tidak pernah dianggap temuan.
     */
    fun scan(teks: String?): List<Temuan> {
        if (teks.isNullOrBlank()) return emptyList()
        val temuan = mutableListOf<Temuan>()

        for ((istilah, regex) in REGEX_KERAS) {
            regex.findAll(teks).forEach {
                temuan += Temuan(istilah, Tingkat.KERAS, it.range.first, kutip(teks, it.range.first))
            }
        }
        for ((nama, regex) in POLA_KERAS) {
            regex.findAll(teks).forEach {
                temuan += Temuan(nama, Tingkat.KERAS, it.range.first, kutip(teks, it.range.first))
            }
        }

        val termasker = maskerFrasaWajar(teks)
        for ((istilah, regex) in REGEX_LUNAK) {
            regex.findAll(termasker).forEach {
                temuan += Temuan(istilah, Tingkat.LUNAK, it.range.first, kutip(teks, it.range.first))
            }
        }

        return temuan.sortedWith(compareBy({ it.tingkat.ordinal }, { it.posisi }))
    }

    /** Memindai banyak potongan teks sekaligus (envelope, body, sorotan, dst). */
    fun scanSemua(vararg teks: String?): List<Temuan> = teks.flatMap { scan(it) }

    /**
     * Penilaian akhir untuk alur otomatis: hanya temuan KERAS yang dianggap kebocoran.
     * Temuan LUNAK sengaja tidak memblokir — memblokir kata "api" akan melumpuhkan naskah wajar.
     */
    fun bersih(teks: String?): Boolean = scan(teks).none { it.tingkat == Tingkat.KERAS }

    /** Daftar istilah KERAS yang bocor — dipakai untuk menyusun peringatan saat mengulang ke AI. */
    fun istilahBocor(teks: String?): List<String> =
        scan(teks).filter { it.tingkat == Tingkat.KERAS }.map { it.istilah }.distinct()

    private fun maskerFrasaWajar(teks: String): String {
        var hasil = teks
        for (regex in REGEX_PENGECUALIAN) {
            hasil = regex.replace(hasil) { m -> KARAKTER_MASKER.toString().repeat(m.value.length) }
        }
        return hasil
    }

    private fun kutip(teks: String, posisi: Int, radius: Int = 30): String {
        val awal = (posisi - radius).coerceAtLeast(0)
        val akhir = (posisi + radius).coerceAtMost(teks.length)
        val prefiks = if (awal > 0) "…" else ""
        val sufiks = if (akhir < teks.length) "…" else ""
        return prefiks + teks.substring(awal, akhir).replace('\n', ' ').trim() + sufiks
    }
}
