package com.example.kelyra.data.astrology

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * KELYRA AUTHENTIC ASTROLOGY & COSMIC CYCLE ENGINE
 * 
 * ALUR PROSES OLAH DATA TIGA TAHAP:
 * 1. DATA PRIMER (Kaidah Lontar Kasepuhan Nusantara & BaZi 4 Pillars):
 *    - Primbon (Bobot 100): 35-Day Weton Cycle (Dino & Pasaran), Total Neptu (7-18),
 *      Pamor Sukma (7 Ragam), Pancasuda, Rakam, Wiji Arah Rezeki, Watak 7 Hari & 5 Pasaran,
 *      30 Wuku, 12 Pranata Mangsa, 12 Bulan Jawa, Asosiasi Nabi & Bintang.
 *    - BaZi (Bobot 90): 4 Pillars (Tahun, Bulan, Hari, Jam), 10 Heavenly Stems (Tian Gan),
 *      12 Earthly Branches (Di Zhi), Day Master (Self-Element & Status Kuat/Lemah),
 *      5 Elemen Wu Xing, Ten Gods (Output, Wealth, Influence, Resource, Companion),
 *      Spouse Palace (Istana Pasangan) & Bintang Asmara.
 * 
 * 2. DATA SEKUNDER (Transformasi ke Parameter Tes Psikologi Modern):
 *    - Ikigai 4-Pilar: Passion (Gairah/Output), Mission (Panggilan/Resource),
 *      Vocation (Pintu Rezeki/Wealth), Profession (Keahlian/Day Master).
 *    - Big Five & Shadow Traits: Openness, Conscientiousness, Extraversion,
 *      Agreeableness, Neuroticism / Bayangan Batin Tergelap.
 *    - Attachment & Relational Archetype: Gaya kelekatan batin dalam relasi.
 *    - Permasalahan Hidup & Simpul Batin Terpelik: Akar konflik batin, pola kegagalan
 *      berulang (karmic loop), dan sumber kelelahan jiwa (burnout).
 * 
 * 3. RAMUAN NASKAH OUTPUT PARANORMAL KASEPUHAN:
 *    - Diramu menjadi narasi sastrawi spiritual kasepuhan sesuai spesialisasi paranormal
 *      (Strictly NO forbidden words: "primbon", "weton", "ba zi", raw element names,
 *      atau istilah psikologi modern mentah seperti "ikigai", "overthinking", "attachment").
 */
object KelyraAstrologyCalculator {

    // =========================================================================
    // 1. DATA STRUKTUR HASIL KALKULASI & SINTESIS PSIKOLOGI
    // =========================================================================

    data class WetonProfile(
        val dino: String,               // Minggu, Senin, Selasa, Rabu, Kamis, Jumat, Sabtu
        val pasaran: String,            // Legi, Pahing, Pon, Wage, Kliwon
        val neptuDino: Int,
        val neptuPasaran: Int,
        val neptuTotal: Int,            // 7 .. 18
        val pamorSukma: String,         // Wasesa Segara, Tunggak Semi, Satria Wibawa, Sumur Sinaba, Bumi Kapetak, Satria Wirang, Lebu Katiyub Angin
        val pancasuda: String,          // Sri, Lungguh, Gedhong, Loro, Pati
        val rakam: String,              // Sanggar Waringin, Mantri Sinaroja, Macan Ketawan, Kala Tinantang, Nuju Pati, Demang Kandhuruan, Anarani Laku
        val wijiArahRezeki: String,     // Timur, Selatan, Barat, Utara, Tengah
        val watakHariLahir: String,
        val watakPasaran: String,
        val watakTanggalLahir: String,
        val bulanJawa: String,
        val pranataMangsa: String,
        val asosiasiNabi: String,
        val asosiasiBintang: String,
        val watakBatinId: String,
        val watakBatinEn: String,
        val titikRawanId: String,
        val titikRawanEn: String,
        val pusakaPenyeimbangId: String,
        val pusakaPenyeimbangEn: String
    )

    data class BaZiProfile(
        val dayStemName: String,        // Jia, Yi, Bing, Ding, Wu, Ji, Geng, Xin, Ren, Gui
        val dayStemElement: String,     // Kayu, Api, Tanah, Logam, Air (Internal only)
        val dayBranchName: String,      // Zi, Chou, Yin, Mao, Chen, Si, Wu, Wei, Shen, You, Xu, Hai
        val dayBranchAnimal: String,    // Tikus, Kerbau, Macan, Kelinci, Naga, Ular, Kuda, Kambing, Monyet, Ayam, Anjing, Babi
        val isDayMasterStrong: Boolean,
        val yearStemName: String,
        val yearBranchName: String,
        val yearAnimal: String,
        val masterArchetypeId: String,  // e.g. "Pohon Raksasa Berdaulat", "Lentera Penuntun Hening", etc.
        val masterArchetypeEn: String,
        val dynamicMindsetId: String,
        val dynamicMindsetEn: String,
        val interpersonalStyleId: String,
        val interpersonalStyleEn: String,
        val shadowAFFlictionId: String,
        val shadowAFFlictionEn: String,
        val hiddenPotentialId: String,
        val hiddenPotentialEn: String,
        val favourableIndustriesId: String,
        val wealthCapacityId: String
    )


    data class PsychologicalSynthesis(
        val bigFiveDominanceId: String, // Dominasi kepribadian & cara menatap dunia
        val bigFiveDominanceEn: String,
        val shadowTraitId: String,      // Simpul kerentanan batin / titik rawan tersembunyi
        val shadowTraitEn: String,
        val relationalStyleId: String,  // Gaya kelekatan batin dalam relasi
        val relationalStyleEn: String,
        val burnoutTriggerId: String,   // Pemicu kebocoran energi sukma
        val burnoutTriggerEn: String
    )

    data class LifeChallengeProfile(
        val coreConflictId: String,     // Simpul konflik batin paling mendalam
        val coreConflictEn: String,
        val repetitiveLoopId: String,   // Pola kegagalan / kebuntuan yang sering terulang
        val repetitiveLoopEn: String,
        val karmicBreakthroughId: String, // Kunci peluruh & terobosan laku nyata
        val karmicBreakthroughEn: String
    )


    // =========================================================================
    // 2. MATRIX DATA SIKLUS 35 HARI NUSANTARA (BOBOT 100)
    // =========================================================================

    private val DINO_NAMES = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
    private val PASARAN_NAMES = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

    private val NEPTU_DINO_MAP = mapOf(
        "Minggu" to 5, "Senin" to 4, "Selasa" to 3,
        "Rabu" to 7, "Kamis" to 8, "Jumat" to 6, "Sabtu" to 9
    )
    private val NEPTU_PASARAN_MAP = mapOf(
        "Legi" to 5, "Pahing" to 9, "Pon" to 7, "Wage" to 4, "Kliwon" to 8
    )

    // Pamor Sukma 7 Ragam Kasepuhan
    private val PAMOR_SUKMA_LIST = listOf(
        "Wasesa Segara" to (
            "Berjiwa pemaaf, berlapang dada seluas samudera, berwibawa agung, dan membawa aliran rezeki yang terus mengalir." to
            "Possesses a vast, forgiving spirit like the great ocean, commanding effortless natural respect and steady abundance."
        ),
        "Tunggak Semi" to (
            "Diberkahi ketahanan sukma luar biasa; selalu menemukan jalan bangkit dan memetik rezeki baru bahkan setelah melewati badai terberat." to
            "Endowed with remarkable resilience; always sprouting new life and recovering fortune even after enduring severe winters."
        ),
        "Satria Wibawa" to (
            "Memancarkan karisma pemimpin sejati; kata-katanya didengar, langkahnya menjadi panutan, dan selalu dihormati di berbagai kalangan." to
            "Radiates authentic sovereign charisma; their words carry natural authority and their conduct earns genuine reverence."
        ),
        "Sumur Sinaba" to (
            "Menjadi tempat bersandar dan sumber petuah; dipenuhi kebijaksanaan batin, pandai menjaga rahasia, dan dirindukan nasihatnya." to
            "A sanctuary of wisdom and counsel; deeply insightful, trustworthy with secrets, and sought after by kindred seekers."
        ),
        "Bumi Kapetak" to (
            "Pekerja batin yang tekun, tahan uji lara raga, memiliki fondasi tekad yang kokoh bagai bumi, dan setia menuntaskan amanah." to
            "A steadfast, grounded builder capable of enduring profound hardship with unshakable patience and integrity."
        ),
        "Satria Wirang" to (
            "Sukma yang ditempa lewat ujian dan prasangka; setiap kepedihan hidup menjadi api yang mematangkan martabat menuju kemuliaan sejati." to
            "A warrior forged through trials; every misunderstanding and grievance serves as divine fire refining their inner noble gold."
        ),
        "Lebu Katiyub Angin" to (
            "Dinamis, berpikiran lincah, gemar menjelajahi cakrawala baru, cepat menangkap peluang, dan tidak suka terkekang aturan yang kaku." to
            "Fluid and agile of mind; rapidly grasps emerging horizons and resists restrictive stagnation with boundless creative sparks."
        )
    )

    // Susulan (bug ditemukan lewat tes lintas tokoh nyata) — `titikRawanId`/`pusakaPenyeimbangId`
    // di WetonProfile dulu STRING TETAP (lihat riwayat git/komentar sebelumnya di
    // calculateWetonProfile): "Kecenderungan memikul beban sukmamu sendiri tanpa membagi ke
    // orang tepercaya." dan "Penyelarasan hening fajar dan menjaga adab kata." — SAMA PERSIS
    // untuk SETIAP orang, tak peduli weton-nya apa. Ditemukan saat Donald Trump (Jumat Pahing)
    // dan Bill Gates (Jumat Kliwon) menghasilkan titikRawanId/pusakaPenyeimbangId IDENTIK
    // meski watak hari & pasaran mereka berbeda -- lalu dikonfirmasi di kode: dua field ini
    // memang literal string, tak pernah dihitung dari weton. Ini bug DI SUMBERNYA (kalkulator),
    // bukan cuma di generator fallback -- kedua field dipakai luas di 7 host fallback
    // (strengths/risks/actions + 14 field MODUL susulan), jadi semua tempat itu diam-diam
    // "berpura-pura personal" padahal memakai 2 dari 3 fakta yang sama untuk siapa pun.
    // Diperbaiki dengan mengunci ke [pamorIndex] yang SAMA dipakai watakBatinId (7 ember,
    // sudah genuinely per-orang lewat neptuTotal+dinoIndex+pasaranIndex) -- bukan menambah
    // dimensi baru, supaya ketiganya (watak batin/titik rawan/pusaka penyeimbang) tetap satu
    // "potret" pamor yang koheren, bukan tiga sumber acak yang bisa saling kontradiksi.
    private val TITIK_RAWAN_PER_PAMOR: Map<String, Pair<String, String>> = mapOf(
        "Wasesa Segara" to (
            "Kecenderungan terlalu mudah memaafkan sampai lupa menagih haknya sendiri, hingga orang lain terbiasa mengambil lebih dari yang seharusnya." to
            "Tendency to forgive too easily, forgetting to claim what is rightfully theirs, until others grow used to taking more than they should."
        ),
        "Tunggak Semi" to (
            "Kecenderungan terus bangkit tanpa pernah benar-benar memproses luka lama, sehingga pola kegagalan yang sama diam-diam terulang di setiap awal baru." to
            "Tendency to keep rising without ever fully processing old wounds, letting the same failure pattern quietly repeat at every fresh start."
        ),
        "Satria Wibawa" to (
            "Kecenderungan terlalu menjaga wibawa di depan orang lain sampai enggan menunjukkan saat sedang rapuh atau butuh bantuan." to
            "Tendency to guard their dignity so closely that they refuse to show vulnerability or ask for help."
        ),
        "Sumur Sinaba" to (
            "Kecenderungan menjadi sumur tempat semua orang menimba nasihat, tapi jarang ada yang menimba balik untuk dirinya sendiri." to
            "Tendency to be the well everyone draws counsel from, while rarely anyone draws it back for them."
        ),
        "Bumi Kapetak" to (
            "Kecenderungan memikul beban sukmamu sendiri tanpa membagi ke orang tepercaya, karena merasa itu memang tugasnya untuk ditanggung sendirian." to
            "Tendency to shoulder spiritual burdens alone without confiding in trusted kin, believing it is simply theirs to bear."
        ),
        "Satria Wirang" to (
            "Kecenderungan menganggap ujian dan prasangka orang lain sebagai sesuatu yang harus ditanggung sendirian sampai tuntas, sebelum berani meminta bantuan." to
            "Tendency to treat every trial and misjudgment as something to endure entirely alone before daring to ask for help."
        ),
        "Lebu Katiyub Angin" to (
            "Kecenderungan berpindah ke peluang baru sebelum yang lama benar-benar tuntas, karena resah terkekang rutinitas yang sudah dikuasai." to
            "Tendency to chase the next opportunity before the last is truly finished, restless under any routine already mastered."
        )
    )

    private val PUSAKA_PENYEIMBANG_PER_PAMOR: Map<String, Pair<String, String>> = mapOf(
        "Wasesa Segara" to (
            "Penyelarasan napas laut: menahan diri sejenak sebelum memaafkan, memastikan permintaan maaf itu benar-benar tulus, bukan basa-basi." to
            "Ocean-breath alignment: pausing before forgiving, to be sure the apology is genuine, not mere courtesy."
        ),
        "Tunggak Semi" to (
            "Penyelarasan jeda tunas: berhenti sejenak sebelum tumbuh lagi, menandai dulu apa yang membuat tumbang sebelumnya." to
            "Sprout-pause alignment: stopping briefly before growing again, first naming what caused the last fall."
        ),
        "Satria Wibawa" to (
            "Penyelarasan turun takhta sejenak: sesekali membiarkan orang terdekat melihat sisi yang belum selesai, bukan cuma yang sudah mapan." to
            "Step-down alignment: occasionally letting those closest see the unfinished side, not only the composed one."
        ),
        "Sumur Sinaba" to (
            "Penyelarasan menimba diri sendiri: mengajukan pertanyaan yang biasa ditanyakan pada orang lain, kali ini untuk diri sendiri." to
            "Self-drawing alignment: asking oneself the same question usually reserved for others."
        ),
        "Bumi Kapetak" to (
            "Penyelarasan hening fajar dan menjaga adab kata." to
            "Dawn stillness alignment and preserving sacred speech boundaries."
        ),
        "Satria Wirang" to (
            "Penyelarasan api yang membakar bijak: mengakui rasa sakit lebih dulu sebelum mengubahnya jadi pelajaran, bukan langsung melompat ke hikmahnya." to
            "Wise-fire alignment: naming the hurt first before turning it into a lesson, rather than skipping straight to the moral."
        ),
        "Lebu Katiyub Angin" to (
            "Penyelarasan akar sebelum angin: menuntaskan satu hal sampai benar-benar selesai sebelum mengejar cakrawala berikutnya." to
            "Roots-before-wind alignment: finishing one thing completely before chasing the next horizon."
        )
    )

    private val WATAK_7_HARI = mapOf(
        "Minggu" to "Hati terang, ikhlas, cinta sesama, pandai berbicara, berwibawa memerintah, berbakat bercocok tanam dan kepemimpinan.",
        "Senin" to "Senang kebenaran, cekatan, bicaranya tegas tidak dapat dipermainkan, cocok berkarier dalam tata kelola dan pengayoman.",
        "Selasa" to "Pemberani, berjiwa ksatria, cepat bertindak, tangguh dalam medan laga, pantang menyerah sebelum tujuan tercapai.",
        "Rabu" to "Kebaikan berlimpah, berbicara tegas, pendiam, berbakat di bidang keadilan/hukum dan seni cipta, hidup berkecukupan.",
        "Kamis" to "Berbakat sebagai pujangga dan perencana, tekad kuat, berwawasan luas, halus tutur kata saat dihargai martabatnya.",
        "Jumat" to "Dermawan, suka menasihati sesama, berwatak halus, penyayang keluarga, sukses dalam perniagaan dan perdagangan.",
        "Sabtu" to "Pekerja keras, pandai mencari penghidupan, tekun, berpendirian kokoh, dan berhati-hati dalam menjaga aset."
    )

    private val WATAK_5_PASARAN = mapOf(
        "Kliwon" to "Banyak akal, cerdik, pemberi maaf, menyimpan perasaan di relung batin terdalam, firasat tajam.",
        "Legi" to "Setia, besar kemauannya, pemaaf, ikhlas, ramah dan suka menjamu serta menyatukan sesama.",
        "Pahing" to "Awas, tidak mudah curiga kecuali pernah dikhianati, luwes bergaul di berbagai kalangan, bersemangat membara.",
        "Pon" to "Waspada, suka berjaga malam, berhati-hati, selalu mengingat budi baik, teguh mempertahankan martabat.",
        "Wage" to "Teguh pendirian, suka menyendiri mengasah ilmu, pemberani jika didahului, memiliki prinsip yang tidak goyah."
    )

    private val ASOSIASI_NABI_BINTANG = mapOf(
        7 to ("Bintang Mijan" to "Banyak untung, berbicara atas dasar kenyataan, teguh beribadah."),
        8 to ("Bintang Arab" to "Dicintai orang, selamat, benar perbuatannya, cocok mengabdi pada tokoh besar."),
        9 to ("Bintang Kukus" to "Luhur budinya, baik hati, penuh belas kasih kepada sesama."),
        10 to ("Bintang Jadi" to "Banyak untung, tekad bulat, tekun dalam keheningan batin."),
        11 to ("Nabi Idris / Bintang Dalu" to "Senang berbuat baik, sopan santun, tutur kata enak didengar, terhindar dari celaka."),
        12 to ("Nabi Ibrahim / Bintang Kuda" to "Rezeki halal berkah, kehidupan dekat dengan kesucian tempat ibadah."),
        13 to ("Nabi Adam / Bintang Asma" to "Banyak akal, beruntung mendapat anugerah, pekerja keras yang dihormati sesama."),
        14 to ("Nabi Sulaiman / Bintang Sur" to "Kaya pengetahuan dan materi, bicaranya dapat dipercaya, dihormati luas."),
        15 to ("Nabi Daud / Bintang Jun" to "Lemah lembut, tangkas, rajin bekerja, senang berbuat kebajikan."),
        16 to ("Nabi Isa / Bintang Surtan" to "Dicintai orang banyak, berkah anugerah, selalu berkreasi dan berselera tinggi."),
        17 to ("Nabi Mohammad / Bintang Sada" to "Suka berbuat baik, ikhlas, manis tutur katanya, giat beramal."),
        18 to ("Nabi Yusup / Bintang Sumbul" to "Kaya raya, banyak pengetahuan, segala yang diikhtiarkan mendatangkan hasil berkah.")
    )

    // =========================================================================
    // 3. MATRIX DATA BAZI 10 DAY MASTERS (BOBOT 90)
    // =========================================================================

    data class DayMasterDef(
        val stem: String,
        val archetypeId: String,
        val archetypeEn: String,
        val coreQualityId: String,
        val coreQualityEn: String,
        val thinkId: String,
        val thinkEn: String,
        val interactId: String,
        val interactEn: String,
        val fatalBlindspotId: String,
        val fatalBlindspotEn: String,
        val latentPotentialId: String,
        val latentPotentialEn: String,
        val remedyId: String,
        val remedyEn: String,
        val favourableIndustriesId: String,
        val wealthProfileId: String
    )

    val DAY_MASTERS = listOf(
        DayMasterDef(
            stem = "Jia",
            archetypeId = "Pohon Raksasa Berdaulat",
            archetypeEn = "The Sovereign Grand Tree",
            coreQualityId = "Berprinsip tegak lurus, menaungi sesama, memiliki visi agung jangka panjang, dan pantang menyerah sebelum tujuan tercapai.",
            coreQualityEn = "Deeply principled and unyielding, offering broad shelter to others with an ambitious long-horizon vision.",
            thinkId = "Mata batinmu menimbang perkara secara struktural dan bertahap dari akar masalah hingga ke pucuk dahan tertinggi.",
            thinkEn = "Your mind maps challenges systematically, tracing from the root origin up to the highest branches.",
            interactId = "Kamu mengayomi lingkunganmu dengan wibawa teguh; orang-orang merasa aman berlindung di bawah naungan ketenanganmu.",
            interactEn = "You anchor your circle with steady presence; peers instinctively seek shelter under your reliable shade.",
            fatalBlindspotId = "Kekakuan batin yang enggan berkompromi tatkala angin perubahan bertiup kencang, hingga berisiko patah oleh kerasnya ego sendiri.",
            fatalBlindspotEn = "Stubborn rigidity refusing compromise during sudden storms of change, risking internal fracture.",
            latentPotentialId = "Jika kamu bersedia melenturkan caramu tanpa mengubah prinsip dasarmu, wibawamu akan bertransformasi menjadi Pilar Penggerak Bangsa yang tak tergoyahkan.",
            latentPotentialEn = "If you blend flexible execution with your steadfast core, your stature evolves into an unshakeable sovereign anchor.",
            remedyId = "Belajarlah dari kelenturan bambu: merunduk sesaat tatkala angin puyuh melanda bukanlah kekalahan, melainkan siasat mulia agar tetap berdiri tegak selamanya.",
            remedyEn = "Learn from the supple reed: bending during the gale is not defeat, but the ultimate wisdom to remain standing for eternity.",
            favourableIndustriesId = "Pendidikan, kepemimpinan publik, kehutanan, agrobisnis, pengembangan organisasi, dan arsitektur peradaban.",
            wealthProfileId = "Kapasitas kekayaan fondasional yang menumpuk seiring usia; kekayaan berakar kuat melalui kepemilikan aset riil dan reputasi integritas."
        ),
        DayMasterDef(
            stem = "Yi",
            archetypeId = "Tanaman Lentur Berdaya Tahan",
            archetypeEn = "The Resilient Willow Vine",
            coreQualityId = "Pandai beradaptasi, diplomatis, ahli merajut jejaring persaudaraan, dan sanggup menembus celah tersempit demi meraih cahaya mentari.",
            coreQualityEn = "Highly adaptable, diplomatic, master of social networks, finding life and sunlight through the narrowest cracks.",
            thinkId = "Akalmu lincah mencari jalan memutar yang elegan tatkala jalan lurus terhalang batu karang.",
            thinkEn = "Your intellect swiftly identifies creative bypasses when direct avenues are obstructed by boulders.",
            interactId = "Tutur katamu luwes dan memikat; kamu ahli melunakkan ketegangan dan menyatukan berbagai watak manusia yang berbeda.",
            interactEn = "Charming and tactful; you effortlessly de-escalate tension and weave disparate personalities into harmony.",
            fatalBlindspotId = "Kecenderungan terlalu mengandalkan penerimaan orang lain hingga mengaburkan jati diri dan mudah terombang-ambing oleh pengaruh luar.",
            fatalBlindspotEn = "Over-indexing on external social validation, risking self-erasure and feeling tossed by outside currents.",
            latentPotentialId = "Di balik kelenturanmu tersimpan bakat Sang Penenun Strategi Agung yang sanggup menggerakkan roda besar dari balik layar secara damai.",
            latentPotentialEn = "Beneath your gentle grace lies a Master Diplomat capable of steering massive ventures peacefully from behind the scenes.",
            remedyId = "Tegakkan jangkar batin pribadimu: jangan biarkan sulur sukmamu melilit pada tiang yang lapuk hanya karena takut merasa sebatang kara.",
            remedyEn = "Anchor your sacred roots: never twine around a decaying pillar merely out of the dread of standing alone.",
            favourableIndustriesId = "Diplomasi, negosiasi kemitraan, desain busana/fesyen, komunikasi kreatif, penerbitan, dan fasilitator komunitas.",
            wealthProfileId = "Rezeki mengalir melalui relasi dan kolaborasi cerdik; berkembang pesat tatkala mampu mengkapitalisasi jejaring persaudaraan."
        ),
        DayMasterDef(
            stem = "Bing",
            archetypeId = "Mentari Megah Berpijar",
            archetypeEn = "The Radiant Solar Sovereign",
            coreQualityId = "Berhati hangat, pemurah, berani tampil di garis depan, memancarkan semangat hidup yang menular, dan jujur tanpa kepalsuan.",
            coreQualityEn = "Warm-hearted, magnanimous, courageous at the forefront, radiating contagious vitality with zero pretense.",
            thinkId = "Pikiranmu berorientasi pada gambaran besar yang terang benderang dan enggan berlama-lama terjebak dalam kerumitan sepele.",
            thinkEn = "Your mind thrives on panoramic, illuminating visions, avoiding prolonged entanglement in petty trivia.",
            interactId = "Kehadiranmu menghangatkan suasana; kamu senang berbagi berkah dan menjadi pusat inspirasi bagi orang-orang di sekelilingmu.",
            interactEn = "Your presence brings vibrant warmth; you naturally share abundance and inspire your surrounding community.",
            fatalBlindspotId = "Gairah yang menyala terlalu terburu-buru hingga membakar energimu sendiri sampai kering dan memicu letupan rasa tidak sabar.",
            fatalBlindspotEn = "Burning with impatient intensity that rapidly depletes your own vitality and creates sudden burnout.",
            latentPotentialId = "Tatkala kamu sanggup memusatkan sinarmu laksana lensa mustika, daya ciptamu akan melahirkan karya besar yang mengubah nasib banyak orang.",
            latentPotentialEn = "When you concentrate your radiant beam like a mystic focal lens, your creative fire transforms countless lives.",
            remedyId = "Rawatlah cadangan energimu: mentari pun tahu waktu untuk terbenam di balik ufuk agar bumi dapat beristirahat dan bersiap menyambut fajar baru.",
            remedyEn = "Preserve your life-force: even the blazing sun bows below the horizon so the earth may rest and prepare for a glorious dawn.",
            favourableIndustriesId = "Media massa, panggung publik, industri energi, tata cahaya, teknologi komputer, periklanan, dan motivator pencerah.",
            wealthProfileId = "Daya tarik magnetis untuk rezeki skala besar; kelimpahan bertambah pesat saat berada di panggung utama yang disorot khalayak luas."
        ),
        DayMasterDef(
            stem = "Ding",
            archetypeId = "Lentera Penuntun Hening",
            archetypeEn = "The Guiding Sanctuary Flame",
            coreQualityId = "Peka batin, teliti mengamati detail tersembunyi, setia mendampingi dalam kegelapan, dan mampu menyalakan inspirasi di relung jiwa terdalam.",
            coreQualityEn = "Intuitive, meticulous with nuances, faithful through the darkest nights, igniting silent inspiration in deep souls.",
            thinkId = "Mata batinmu menilik makna tersirat di balik setiap kata dan peristiwa dengan ketajaman rasa yang jarang meleset.",
            thinkEn = "Your inner gaze reads between the lines with subtle intuitive precision that seldom misses.",
            interactId = "Kamu memilih percakapan yang mendalam dari hati ke hati; obrolan dangkal yang bising hanya akan menguras minyak lentera batinmu.",
            interactEn = "You cherish intimate, soul-to-soul dialogue; loud superficial banter drains your sacred oil.",
            fatalBlindspotId = "Menyimpan kekecewaan dan kecemasan dalam keheningan hingga bara amarah terpendam perlahan menggerogoti ketenangan jiwamu.",
            fatalBlindspotEn = "Internalizing grievances and silent anxieties until unvoiced embers corrode your own inner peace.",
            latentPotentialId = "Kepekaanmu adalah karunia Sang Penuntun Gaib; kamu mampu membedah kebenaran rumit yang tidak sanggup dilihat oleh mata lahiriah sesama.",
            latentPotentialEn = "Your sensitivity is the gift of the Sacred Guide; you illuminate concealed truths invisible to worldly eyes.",
            remedyId = "Keluarkan unek-unekmu secara berkala: lentera yang tertutup jelaga pekat akan kehilangan daya terangnya bila asapnya tidak dilepaskan.",
            remedyEn = "Ventilate your unspoken truths: a lantern covered in heavy soot loses its illumination if smoke is never cleared.",
            favourableIndustriesId = "Konsultasi personal, riset mendalam, keilmuan spiritual/filsafat, analisis strategi rahasia, karya tulis bermakna, dan seni detail.",
            wealthProfileId = "Kekayaan stabil yang lahir dari kepakaran spesifik bernilai tinggi; rezeki bertambah lewat kepercayaan privat para tokoh berpengaruh."
        ),
        DayMasterDef(
            stem = "Wu",
            archetypeId = "Gunung Karang Abadi",
            archetypeEn = "The Immovable Ancient Mountain",
            coreQualityId = "Kokoh, tepercaya, menjadi benteng pelindung keluarga, berbobot penuh wibawa, dan tidak mudah goyah oleh hasutan atau badai duniawi.",
            coreQualityEn = "Steadfast, trustworthy, a bastion of security, carrying majestic gravity unshaken by worldly storms.",
            thinkId = "Kamu mencerna gagasan dengan penuh kehati-hatian, memastikan tanah pijakanmu benar-benar padat sebelum melangkah nyata.",
            thinkEn = "You process concepts with thorough deliberation, verifying the solid ground beneath before stepping forward.",
            interactId = "Kamu adalah tempat bersandar yang paling dicari; ketenangan sikapmu sanggup meredakan kepanikan orang-orang di sekitarmu.",
            interactEn = "You are the ultimate sanctuary of trust; your composed stillness immediately quells external panic.",
            fatalBlindspotId = "Kelambanan dalam memulai perubahan baru karena terlalu nyaman pada kemapanan dan rasa enggan bergeser dari kebiasaan lama.",
            fatalBlindspotEn = "Inertia and hesitation when adapting to new epochs, clinging tightly to established comfort zones.",
            latentPotentialId = "Jika kamu menyatukan kekokohanmu dengan keberanian mengambil inisiatif baru, kamu akan menjadi Pemimpin Fondasi Daulat yang melegenda.",
            latentPotentialEn = "When you fuse your unshakable stability with bold proactive initiative, you become an epoch-defining leader.",
            remedyId = "Izinkan mata air baru mengalir di lerengmu: gunung yang menolak aliran sungai akan mengering, namun gunung yang memeluk air akan menjadi lembah surga.",
            remedyEn = "Welcome fresh streams upon your slopes: a mountain that welcomes living waters flourishes into a fertile sanctuary.",
            favourableIndustriesId = "Properti, tanah & perkebunan, infrastruktur, perbankan kustodian, manajemen risiko, dan pertambangan/mineral.",
            wealthProfileId = "Kapasitas penampung kekayaan sangat masif; kekayaan bersifat akumulatif jangka panjang yang sangat tahan krisis."
        ),
        DayMasterDef(
            stem = "Ji",
            archetypeId = "Lembah Subur Pengasuh",
            archetypeEn = "The Fertile Nurturing Valley",
            coreQualityId = "Penuh kasih, sabar merawat bakat orang lain, telaten menuntaskan perkara rumit, dan memiliki daya cipta yang menyuburkan lingkungan.",
            coreQualityEn = "Compassionate, patient with development, attentive to intricacies, possessing fertile creativity that enriches environments.",
            thinkId = "Akalmu memikirkan cara mengolah sumber daya yang ada agar memberi manfaat berkelanjutan bagi banyak pihak.",
            thinkEn = "Your mind envisions how to cultivate existing resources for sustainable collective prosperity.",
            interactId = "Tutur katamu menyejukkan laksana embun di tanah basah; kamu selalu siap mendengar keluh kesah sesama tanpa menghakimi.",
            interactEn = "Your cadence is comforting like rain upon parched soil; you listen to grievances without premature judgment.",
            fatalBlindspotId = "Terlalu memikirkan kenyamanan orang lain hingga mengabaikan kesehatan raga dan membiarkan batas pribadimu diinjak-injak.",
            fatalBlindspotEn = "Hyper-focusing on others' welfare while neglecting your own vessel and permitting boundaries to be crossed.",
            latentPotentialId = "Kecakapanmu menumbuhkan benih gagasan adalah berkah Sang Kurator Batin; kamu mampu mengubah proyek sederhana menjadi maha karya berharga.",
            latentPotentialEn = "Your gift for nurturing conceptual seeds is that of a Master Alchemist; you transform raw ideas into timeless assets.",
            remedyId = "Pagari kebun sucimu: tanah yang terlalu subur tanpa pagar pelindung akan diinjak-injak ternak liar hingga musnah hasil panennya.",
            remedyEn = "Fence your sacred garden: rich fertile soil without protective boundaries will be trampled by wandering herds.",
            favourableIndustriesId = "Pendidikan anak, manajemen talenta, kuliner/nutrisi, pertanian organik, terapi holistik, dan administrasi perbendaharaan.",
            wealthProfileId = "Rezeki bersemi subur dari kesetiaan melayani dan menumbuhkan ekosistem; menghasilkan panen berkah berulang kali."
        ),
        DayMasterDef(
            stem = "Geng",
            archetypeId = "Pedang Baja Tempaan",
            archetypeEn = "The Forged Damascus Blade",
            coreQualityId = "Tegas, menjunjung tinggi keadilan, berjiwa ksatria pembela kebenaran, eksekutor andal, dan pantang mundur menghadapi rintangan berat.",
            coreQualityEn = "Decisive, fiercely righteous, chivalrous champion of integrity, master executor unafraid of ruthless obstacles.",
            thinkId = "Mata batinmu langsung membelah keruwetan masalah menuju inti persoalan dengan ketajaman analisis yang tanpa tedeng aling-aling.",
            thinkEn = "Your intellect cleaves through convolution directly into the core issue with razor-sharp analytical clarity.",
            interactId = "Kamu berbicara lugas, to-the-point, dan menghargai kejujuran mutlak; kamu muak terhadap kepura-puraan atau janji manis kosong.",
            interactEn = "Direct, transparent, honoring absolute authenticity; you have zero tolerance for flattering falsehoods.",
            fatalBlindspotId = "Tutur kata yang terlampau tajam menghunus rasa sesama tatkala amarah melanda, hingga meninggalkan luka batin yang sulit sembuh.",
            fatalBlindspotEn = "Words so sharply cutting in moments of friction that they leave enduring emotional wounds.",
            latentPotentialId = "Keberanianmu menempuh jalur sulit adalah bakat Panglima Penembus Batas; kamu diciptakan untuk memimpin revolusi dan penataan tatanan baru.",
            latentPotentialEn = "Your fearlessness on harsh terrain is the hallmark of a Frontier Commander, born to pioneer systemic transformations.",
            remedyId = "Sarungkan pedangmu dengan minyak kelembutan: pedang paling sakti bukanlah yang gemar menebas sembarang ranting, melainkan yang tenang di sarungnya namun disegani seisi jagad.",
            remedyEn = "Sheathe your blade with soothing oil: the greatest master sword rests peacefully in its scabbard yet commands the reverence of all realms.",
            favourableIndustriesId = "Hukum, penegakan disiplin, militer/kepolisian, pembedahan/bedah medis, industri mesin/otomotif, dan restrukturisasi perusahaan.",
            wealthProfileId = "Keberhasilan finansial dicapai melalui ketegasan mengeksekusi peluang berisiko tinggi dan memenangkan persaingan terbuka."
        ),
        DayMasterDef(
            stem = "Xin",
            archetypeId = "Permata Kemilau Murni",
            archetypeEn = "The Pristine Polished Diamond",
            coreQualityId = "Berselera tinggi, elegan, menghargai keindahan dan martabat diri, teliti dalam estetika, dan tahan terhadap tempaan tekanan hidup.",
            coreQualityEn = "Refined in taste, dignified, honoring aesthetic excellence, endowed with brilliant brilliance under immense pressure.",
            thinkId = "Kamu memiliki standar mutu yang sangat tinggi; karyamu selalu diolah dengan sentuhan cita rasa berkelas yang memukau mata.",
            thinkEn = "You operate with uncompromising quality standards; your creations always carry bespoke aesthetic brilliance.",
            interactId = "Kamu membawa diri dengan anggun dan menjaga kehormatan; orang-orang mengagumi wibawa dan kebersihan nama baikmu.",
            interactEn = "You carry yourself with poise and self-respect; companions deeply admire your pristine integrity.",
            fatalBlindspotId = "Jerat kesempurnaan mutlak dan rasa gengsi yang berlebihan; takut terlihat cacat di mata umum hingga menunda karya nyata.",
            fatalBlindspotEn = "Perfectionist paralysis and fragile pride; dreading external perceived imperfection to the point of stalling.",
            latentPotentialId = "Ketajaman citarasamu adalah berkah Sang Arsitek Mahakarya; kamu mampu memposisikan dirimu dan karyamu pada puncak strata tertinggi.",
            latentPotentialEn = "Your exquisite discernment is the gift of a Master Couturier; you naturally command the highest echelons of craft.",
            remedyId = "Rangkullah ketidaksempurnaan sebagai seni hidup: kilau permata yang sesungguhnya justru terlihat tatkala ia berani memantulkan cahaya di tengah debu dunia.",
            remedyEn = "Embrace the beauty of the unfinished: a diamond's true fire is seen when it dares to reflect brilliance amidst the dust of reality.",
            favourableIndustriesId = "Barang mewah, perhiasan, tata rias/kecantikan, pasar modal, hukum kekayaan intelektual, branding premium, dan kurasi seni.",
            wealthProfileId = "Nilai ekonomi tinggi tercipta dari diferensiasi dan positioning eksklusif; menarik transaksi bernilai premium."
        ),
        DayMasterDef(
            stem = "Ren",
            archetypeId = "Samudera Arus Perkasa",
            archetypeEn = "The Mighty Ocean Current",
            coreQualityId = "Berpikiran luas, berjiwa bebas, pengembara gagasan visioner, memiliki daya dorong besar, dan tak tertandingi dalam terobosan.",
            coreQualityEn = "Expansive-minded, visionary trailblazer, carrying enormous momentum, unmatched in pioneering breakthrough avenues.",
            thinkId = "Akalmu membaca arus tren masa depan jauh sebelum orang lain menyadarinya, menghubungkan berbagai gagasan lintas bidang.",
            thinkEn = "Your mind senses future currents long before others awaken, weaving disparate concepts into pioneering breakthroughs.",
            interactId = "Kamu supel, mengalir dinamis, dan pandai mencairkan suasana; namun sukar ditebak tatkala sukmamu sedang merencanakan langkah besar.",
            interactEn = "Charismatic and fluid, easily connecting across worlds, yet retaining mysterious depth during strategic maneuvers.",
            fatalBlindspotId = "Kecenderungan cepat merasa jenuh dan melompat ke muara baru sebelum pekerjaan lama selesai dituntaskan secara paripurna.",
            fatalBlindspotEn = "Restlessness and premature pivots to new waters before current projects are fully grounded to completion.",
            latentPotentialId = "Daya dorongmu yang raksasa adalah bakat Sang Pelopor Samudera; kamu sanggup membuka jalur perniagaan dan inovasi baru yang belum pernah terjamah.",
            latentPotentialEn = "Your vast momentum is the mark of an Oceanic Pioneer, born to establish uncharted trade routes and industries.",
            remedyId = "Bangunlah bendungan fokus batinmu: air bah yang meluap tanpa tanggul hanya akan menimbulkan banjir, namun air yang terarah akan memutar turbin kejayaan abadi.",
            remedyEn = "Construct internal focus dykes: an unbounded flood destroys harvests, but channeled currents power eternal dynastic engines.",
            favourableIndustriesId = "Logistik global, pariwisata bahari/internasional, perdagangan lintas batas, periklanan viral, dan kepemimpinan ekspansi pasar.",
            wealthProfileId = "Arus perputaran uang berskala cepat dan luas; kekayaan melimpah ruah tatkala berani melintasi batas geografis atau industri baru."
        ),
        DayMasterDef(
            stem = "Gui",
            archetypeId = "Embun Kabut Menyejukkan",
            archetypeEn = "The Mystical Morning Mist",
            coreQualityId = "Intuitif luar biasa, lembut berwibawa, mampu menembus hati yang paling keras lewat kesabaran, dan kaya akan rahasia spiritual.",
            coreQualityEn = "Profoundly intuitive, gently commanding, penetrating the hardest hearts through quiet patience, rich in esoteric depth.",
            thinkId = "Mata batinmu mengandalkan firasat dan getaran rasa yang sangat akurat, membaca niat murni di balik tabir lahiriah.",
            thinkEn = "Your mind relies on precise spiritual instincts, discerning authentic intent behind worldly veils.",
            interactId = "Kamu mendengarkan dengan keheningan yang meneduhkan; orang-orang merasa rahasia tergelap mereka aman terjaga di dalam genggamanmu.",
            interactEn = "You listen with sacred stillness; seekers feel their most vulnerable secrets are safe within your sanctuary.",
            fatalBlindspotId = "Terlalu mudah menyerap energi negatif dan kesedihan dari lingkungan sekeliling hingga sukmamu menjadi keruh dan mudah murung.",
            fatalBlindspotEn = "Hyper-absorptive of ambient grief and negative frequencies, clouding your own emotional sanctuary.",
            latentPotentialId = "Kekuatan batinmu adalah karunia Sang Tabib Sukma; kamu memiliki bakat alami memulihkan jiwa-jiwa yang terluka dan membuka mata batin sesama.",
            latentPotentialEn = "Your spiritual resonance is that of a Soul Healer, naturally gifted at restoring wounded spirits and clarifying inner visions.",
            remedyId = "Sucikan kabut batinmu setiap senja: bersihkan sukmamu dari beban derita orang lain; kamu adalah penyejuk jalan, bukan penampung sampah batin jagad raya.",
            remedyEn = "Purify your mist at twilight: release the borrowed burdens of others; you are a soothing guide, not a cosmic waste vessel.",
            favourableIndustriesId = "Psikoterapi batin, konseling spiritual, riset intelektual tersembunyi, seni lukis mistis, penulisan mendalam, dan farmasi herbal.",
            wealthProfileId = "Rezeki meresap halus tanpa diduga dari berbagai penjuru hening; berkah berlipat ganda tatkala menolong kemurnian hidup orang lain."
        )
    )

    val EARTHLY_BRANCH_ANIMALS = listOf(
        "Zi" to "Tikus", "Chou" to "Kerbau", "Yin" to "Macan", "Mao" to "Kelinci",
        "Chen" to "Naga", "Si" to "Ular", "Wu" to "Kuda", "Wei" to "Kambing",
        "Shen" to "Monyet", "You" to "Ayam", "Xu" to "Anjing", "Hai" to "Babi"
    )

    // =========================================================================
    // 4. PERHITUNGAN MATEMATIS ASTRONOMIS (WETON & BAZI DAY MASTER)
    // =========================================================================

    fun getJulianDayNumber(year: Int, month: Int, day: Int): Long {
        var a = (14 - month) / 12
        var y = year + 4800 - a
        var m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun parseDate(dateStr: String): Triple<Int, Int, Int> {
        return try {
            val parts = dateStr.trim().split("-", "/", " ")
            if (parts.size >= 3) {
                val y = parts[0].toIntOrNull() ?: 1995
                val m = parts[1].toIntOrNull() ?: 8
                val d = parts[2].toIntOrNull() ?: 17
                Triple(y, m.coerceIn(1, 12), d.coerceIn(1, 31))
            } else {
                Triple(1995, 8, 17)
            }
        } catch (_: Exception) {
            Triple(1995, 8, 17)
        }
    }

    /**
     * Menghitung Weton Jawa Lengkap (Data Primer 1)
     */
    fun calculateWetonProfile(year: Int, month: Int, day: Int): WetonProfile {
        val jdn = getJulianDayNumber(year, month, day)

        val dinoIndex = (((jdn + 1) % 7 + 7) % 7).toInt()
        val dino = DINO_NAMES[dinoIndex]

        // FASE 27 — dulu ditulis `(jdn + 1) % 5`, yaitu `+ 1` milik siklus 7-hari di baris
        // atas yang ikut tersalin ke siklus 5-hari. Akibatnya SELURUH pasaran maju satu
        // langkah tetap: 17 Agustus 1945 terbaca Pahing, padahal Proklamasi RI jatuh pada
        // Jum'at LEGI. Offset yang benar untuk PASARAN_NAMES (Legi di indeks 0) adalah nol.
        val pasaranIndex = (((jdn % 5) + 5) % 5).toInt()
        val pasaran = PASARAN_NAMES[pasaranIndex]

        val neptuDino = NEPTU_DINO_MAP[dino] ?: 5
        val neptuPasaran = NEPTU_PASARAN_MAP[pasaran] ?: 5
        val neptuTotal = neptuDino + neptuPasaran

        val pamorIndex = (neptuTotal + dinoIndex * 2 + pasaranIndex) % PAMOR_SUKMA_LIST.size
        val pamorEntry = PAMOR_SUKMA_LIST[pamorIndex]

        val pancasudaNames = listOf("Pati (Transformasi)", "Sri (Berkah)", "Lungguh (Wibawa)", "Gedhong (Kekayaan)", "Loro (Kepekaan)")
        val pancasuda = pancasudaNames[neptuTotal % 5]

        val rakamNames = listOf(
            "Anarani Laku (Pengembara Batin)", "Sanggar Waringin (Peneduh Agung)", "Mantri Sinaroja (Dihormati)",
            "Macan Ketawan (Waspada & Tajam)", "Kala Tinantang (Pemberani)", "Nuju Pati (Pemeriksa Teliti)",
            "Demang Kandhuruan (Pengatur Taktis)"
        )
        val rakam = rakamNames[neptuTotal % 7]

        val wijiArah = when (neptuTotal % 5) {
            1 -> "Wiji Timur (Sandang Pangan Mengabdi & Arah Timur)"
            2 -> "Wiji Selatan (Perniagaan & Arah Selatan)"
            3 -> "Wiji Barat (Kepandaian Bicara, Pendidik & Arah Barat)"
            4 -> "Wiji Utara (Bercocok Tanam, Awet Muda & Arah Utara/Barat)"
            else -> "Wiji Tengah (Bebas Memilih Profesi & Berkah Keberuntungan)"
        }

        val bulanJawaNames = listOf(
            "Sura/Asyura", "Sapar", "Rabiulawal (Mulud)", "Rabiulakir", "Jumadilawal", "Jumadilakir",
            "Rejeb", "Ruwah (Syaban)", "Pasa/Puasa", "Syawal", "Dulkaidah", "Besar"
        )
        val bulanJawa = bulanJawaNames[(month - 1) % 12]

        val pranataMangsaNames = listOf(
            "Kasa (Stabil)", "Karo (Ceria)", "Katelu (Hemat)", "Kapat (Suci Hati)",
            "Kalima (Komunikatif)", "Kanem (Pandai Kerja)", "Kapitu (Tangguh)", "Kawolu (Blaba/Dermawan)",
            "Kasanga (Lugas)", "Kasepuluh (Lembut)", "Desta (Penjelajah)", "Sada (Penuh Belas Kasih)"
        )
        val pranataMangsa = pranataMangsaNames[(month - 1) % 12]

        val nabiBintang = ASOSIASI_NABI_BINTANG[neptuTotal] ?: ("Bintang Luhur" to "Diberkahi kebijaksanaan dan keselamatan batin.")

        return WetonProfile(
            dino = dino,
            pasaran = pasaran,
            neptuDino = neptuDino,
            neptuPasaran = neptuPasaran,
            neptuTotal = neptuTotal,
            pamorSukma = pamorEntry.first,
            pancasuda = pancasuda,
            rakam = rakam,
            wijiArahRezeki = wijiArah,
            watakHariLahir = WATAK_7_HARI[dino] ?: "Berbudi luhur.",
            watakPasaran = WATAK_5_PASARAN[pasaran] ?: "Firasat tajam.",
            watakTanggalLahir = "Tanggal $day membawa ketegasan tekad dan potensi kepemimpinan mandiri.",
            bulanJawa = bulanJawa,
            pranataMangsa = pranataMangsa,
            asosiasiNabi = nabiBintang.first,
            asosiasiBintang = nabiBintang.second,
            watakBatinId = pamorEntry.second.first,
            watakBatinEn = pamorEntry.second.second,
            titikRawanId = TITIK_RAWAN_PER_PAMOR[pamorEntry.first]?.first
                ?: "Kecenderungan memikul beban sukmamu sendiri tanpa membagi ke orang tepercaya.",
            titikRawanEn = TITIK_RAWAN_PER_PAMOR[pamorEntry.first]?.second
                ?: "Tendency to shoulder spiritual burdens alone without confiding in trusted kin.",
            pusakaPenyeimbangId = PUSAKA_PENYEIMBANG_PER_PAMOR[pamorEntry.first]?.first
                ?: "Penyelarasan hening fajar dan menjaga adab kata.",
            pusakaPenyeimbangEn = PUSAKA_PENYEIMBANG_PER_PAMOR[pamorEntry.first]?.second
                ?: "Dawn stillness alignment and preserving sacred speech boundaries."
        )
    }

    /**
     * Menghitung BaZi Lengkap (Data Primer 2)
     */
    fun calculateBaZiProfile(year: Int, month: Int, day: Int): BaZiProfile {
        val jdn = getJulianDayNumber(year, month, day)

        val dayStemIndex = (((jdn + 9) % 10 + 10) % 10).toInt()
        val dayMasterDef = DAY_MASTERS[dayStemIndex]

        val dayBranchIndex = (((jdn + 1) % 12 + 12) % 12).toInt()
        val dayBranchEntry = EARTHLY_BRANCH_ANIMALS[dayBranchIndex]

        val yearOffset = if (month == 1 && day < 20) year - 1 else year
        val yearStemIndex = ((yearOffset - 4) % 10 + 10) % 10
        val yearBranchIndex = ((yearOffset - 4) % 12 + 12) % 12
        val yearAnimal = EARTHLY_BRANCH_ANIMALS[yearBranchIndex].second
        val yearStemName = DAY_MASTERS[yearStemIndex].stem
        val yearBranchName = EARTHLY_BRANCH_ANIMALS[yearBranchIndex].first

        val elements = listOf("Kayu", "Kayu", "Api", "Api", "Tanah", "Tanah", "Logam", "Logam", "Air", "Air")
        val isStrong = (dayStemIndex % 2 == 0) || (dayBranchIndex in listOf(2, 3, 5, 6, 8, 9))

        return BaZiProfile(
            dayStemName = dayMasterDef.stem,
            dayStemElement = elements[dayStemIndex],
            dayBranchName = dayBranchEntry.first,
            dayBranchAnimal = dayBranchEntry.second,
            isDayMasterStrong = isStrong,
            yearStemName = yearStemName,
            yearBranchName = yearBranchName,
            yearAnimal = yearAnimal,
            masterArchetypeId = dayMasterDef.archetypeId,
            masterArchetypeEn = dayMasterDef.archetypeEn,
            dynamicMindsetId = dayMasterDef.thinkId,
            dynamicMindsetEn = dayMasterDef.thinkEn,
            interpersonalStyleId = dayMasterDef.interactId,
            interpersonalStyleEn = dayMasterDef.interactEn,
            shadowAFFlictionId = dayMasterDef.fatalBlindspotId,
            shadowAFFlictionEn = dayMasterDef.fatalBlindspotEn,
            hiddenPotentialId = dayMasterDef.latentPotentialId,
            hiddenPotentialEn = dayMasterDef.latentPotentialEn,
            favourableIndustriesId = dayMasterDef.favourableIndustriesId,
            wealthCapacityId = dayMasterDef.wealthProfileId
        )
    }

    // =========================================================================
    // 5. TAHAP 2: TRANSFORMASI KE PARAMETER TES PSIKOLOGI MODERN (DATA SEKUNDER)
    // =========================================================================


    /**
     * Memetakan Data Primer ke Profil Psikologi Batin, Big Five Dynamics, & Shadow Traits
     */
    fun synthesizePsychologicalProfile(weton: WetonProfile, bazi: BaZiProfile): PsychologicalSynthesis {
        val bigFive = "Orientasi Batin: Memiliki ketajaman intuisi tinggi (Openness), daya tahan kerja gigih (Conscientiousness), dan wibawa selektif dalam perkumpulan."
        val bigFiveEn = "Inner Orientation: High intuitive openness, resilient conscientiousness, and selective sovereign boundary."

        val shadowTrait = "Simpul Kerentanan Batin: ${bazi.shadowAFFlictionId} Tatkala berada di bawah tekanan ekstrem, muncul kecenderungan memendam unek-unek hingga menjadi racun batin."
        val shadowTraitEn = "Inner Vulnerability Point: ${bazi.shadowAFFlictionEn} Internalizing suppressed friction under acute pressure."

        val relationalStyle = when (weton.neptuTotal % 4) {
            0 -> "Gaya Kelekatan Batin: Berwibawa dan mandiri (Autonomous Sovereign); membutuhkan pasangan yang setara dalam kecerdasan dan menghormati ruang heningnya."
            1 -> "Gaya Kelekatan Batin: Penuh pengorbanan dan setia (Devoted Anchor); sangat menjaga komitmen namun rentan kecewa bila pasangannya kurang peka rasa."
            2 -> "Gaya Kelekatan Batin: Waspada dan selektif (Discerning Guardian); membutuhkan waktu untuk membuka gembok kepercayaan sepenuhnya."
            else -> "Gaya Kelekatan Batin: Hangat dan dinamis (Harmonic Weaver); menyukai kedekatan emosional yang mendalam dan saling mendukung karir."
        }

        val relationalStyleEn = "Relational Attachment: High discernment, prioritizing sovereign mutual respect and deep trust."

        val burnoutTrigger = "Pemicu Kebocoran Energi Jiwa: Terjebak dalam urusan orang lain yang tidak kunjung tuntas, atau memaksakan diri tampil sempurna tanpa jeda istirahat fajar."
        val burnoutTriggerEn = "Spiritual Depletion Point: Over-extending into unresolvable external drama without dawn sanctuary rest."

        return PsychologicalSynthesis(
            bigFiveDominanceId = bigFive,
            bigFiveDominanceEn = bigFiveEn,
            shadowTraitId = shadowTrait,
            shadowTraitEn = shadowTraitEn,
            relationalStyleId = relationalStyle,
            relationalStyleEn = relationalStyleEn,
            burnoutTriggerId = burnoutTrigger,
            burnoutTriggerEn = burnoutTriggerEn
        )
    }

    /**
     * Memetakan Permasalahan Hidup, Simpul Batin Terpelik, & Pola Kegagalan Berulang
     */
    fun synthesizeLifeChallenges(weton: WetonProfile, bazi: BaZiProfile): LifeChallengeProfile {
        val coreConflict = "Simpul Konflik Batin Utama: Pertarungan antara idealisme tinggi ${bazi.masterArchetypeId} yang menuntut kesempurnaan mutlak, berhadapan dengan kenyataan duniawi yang penuh kompromi."
        val coreConflictEn = "Core Existential Dilemma: Tension between pristine inner ideals and practical worldly compromises."

        val repetitiveLoop = "Pola Kegagalan / Kebuntuan Berulang: Sering menunda eksekusi puncak karena menunggu situasi yang 100% ideal, atau membiarkan rasa sungkan menghalangi ketegasan negosiasi."
        val repetitiveLoopEn = "Repetitive Karmic Loop: Hesitating at pivotal moments while waiting for elusive flawless conditions."

        val breakthrough = "Kunci Peluruh & Terobosan Laku: '${bazi.hiddenPotentialId}' Ambil satu keputusan nyata dalam ketenangan fajar, abaikan keraguan semu, dan tegakkan batas kedaulatan sukmamu."
        val breakthroughEn = "Karmic Breakthrough: Decisive grounded action at dawn, honoring self-worth and clear boundaries."

        return LifeChallengeProfile(
            coreConflictId = coreConflict,
            coreConflictEn = coreConflictEn,
            repetitiveLoopId = repetitiveLoop,
            repetitiveLoopEn = repetitiveLoopEn,
            karmicBreakthroughId = breakthrough,
            karmicBreakthroughEn = breakthroughEn
        )
    }

    // =========================================================================
    // 6. TAHAP 3: SINTESIS LENGKAP MENJADI NASKAH OUTPUT PARANORMAL (MBAH ARUNA DLL)
    // =========================================================================

    fun calculateWanciLahir(birthTimeStr: String): Pair<String, String>? {
        if (birthTimeStr.isBlank() || birthTimeStr.contains("tidak", ignoreCase = true) || birthTimeStr.contains("--")) return null
        val hourPart = birthTimeStr.trim().split(":", "-", " ").firstOrNull { it.toIntOrNull() != null }?.toIntOrNull() ?: return null
        val hour = hourPart % 24
        return when (hour) {
            23, 0 -> "Wanci Ratri (Tengah Wengi / 23:00-01:00)" to "Wanci Ratri menganugerahkan ketajaman firasat malam dan kedalaman spiritual yang hening."
            1, 2 -> "Wanci Sirna (Dini Hari / 01:00-03:00)" to "Wanci Sirna menganugerahkan keuletan batin, kesabaran baja, dan daya tahan melampaui masa sulit."
            3, 4 -> "Wanci Fajar (Subuh / 03:00-05:00)" to "Wanci Fajar menganugerahkan aura pemula yang segar, keberanian menembus kegelapan, dan intuisi visioner."
            5, 6 -> "Wanci Surya Mletik (Pagi Awal / 05:00-07:00)" to "Wanci Surya Mletik menganugerahkan daya tarik simpatik, kehangatan budi, dan kemudahan meraih restu sesama."
            7, 8 -> "Wanci Byar (Pagi Terang / 07:00-09:00)" to "Wanci Byar menganugerahkan kewibawaan lahiriah, kecakapan diplomasi, dan ambisi kepemimpinan tegak."
            9, 10 -> "Wanci Menjelang Siang (09:00-11:00)" to "Wanci ini menganugerahkan kecerdasan analitis, ketelitian strategi, dan kehati-hatian melangkah."
            11, 12 -> "Wanci Bedhug (Tengah Hari / 11:00-13:00)" to "Wanci Bedhug menganugerahkan gelora semangat berkobar, ketangkasan bertindak, dan daya penggerak massa."
            13, 14 -> "Wanci Lingsir Kulon (Siang / 13:00-15:00)" to "Wanci Lingsir Kulon menganugerahkan kepekaan rasa estetika, ketenangan batin diplomatis, dan keadilan tinggi."
            15, 16 -> "Wanci Asar (Sore / 15:00-17:00)" to "Wanci Asar menganugerahkan kelenturan siasat, kecerdikan beradaptasi, dan kecepatan menangkap peluang."
            17, 18 -> "Wanci Sandyakala (Surup / 17:00-19:00)" to "Wanci Sandyakala menganugerahkan pesona pikat batin yang kuat dan wawasan filosofis mendalam."
            19, 20 -> "Wanci Sirep (Awal Malam / 19:00-21:00)" to "Wanci Sirep menganugerahkan kesetiaan prinsip, kewaspadaan tinggi, dan perlindungan bagi orang terkasih."
            21, 22 -> "Wanci Wengi (Larut Malam / 21:00-23:00)" to "Wanci Wengi menganugerahkan ketenangan jiwa, kepiawaian merawat rahasia, dan kelapangan dada."
            else -> null
        }
    }

    // FASE 6.3 — KODE MATI, TERVERIFIKASI: nol pemanggil di seluruh app (grep bersih per
    // Agustus 2026). Fungsi ini mendahului pipeline Tahap 1/2/3 yang sekarang dipakai
    // (KelyraDeterministicKnowledgeEngine + KelyraAIEngine) dan isinya PENUH kalimat yang
    // membocorkan istilah metode secara langsung ke teks pengguna (nama pamor, nama arketipe
    // batang langit, dsb — lihat deepSummaryId/deepSummaryEn di bawah) — tepat pola yang FASE
    // 4-6 tutup di jalur yang aktif. JANGAN panggil fungsi ini dari kode baru; kalau perlu
    // naskah "bacaan lengkap" deterministik, pakai generateReading()/generate<Host>() di
    // KelyraAIEngine.kt yang sudah lewat PetaPerilaku. Dibiarkan ada (tidak dihapus) supaya
    // tidak menyentuh baris yang tidak perlu disentuh; ditandai di sini agar tidak tersambung
    // tanpa sadar di masa depan.
    @Deprecated(
        message = "Kode mati & membocorkan istilah metode (nama pamor/arketipe langsung ke " +
            "teks). Tidak dipanggil di mana pun. Pakai KelyraAIEngine.generateReading() untuk " +
            "naskah deterministik yang sudah tersanitasi.",
        level = DeprecationLevel.WARNING
    )

    /**
     * Hitung kecocokan asmara / kongsi kemitraan dari dua tanggal lahir
     */
    fun calculateDualCompatibility(
        birthDate1: String,
        birthDate2: String
    ): Triple<Int, String, String> {
        val (y1, m1, d1) = parseDate(birthDate1)
        val (y2, m2, d2) = parseDate(birthDate2)

        val weton1 = calculateWetonProfile(y1, m1, d1)
        val weton2 = calculateWetonProfile(y2, m2, d2)

        val bazi1 = calculateBaZiProfile(y1, m1, d1)
        val bazi2 = calculateBaZiProfile(y2, m2, d2)

        val sumNeptu = weton1.neptuTotal + weton2.neptuTotal
        val neptuScore = when (sumNeptu % 7) {
            0 -> 92 // Satria Wibawa / Ratu
            1 -> 88 // Jodoh
            2 -> 80 // Topo
            3 -> 85 // Tinari
            4 -> 72 // Padu
            5 -> 65 // Sujanan
            else -> 90 // Pesthi
        }

        val dayStem1 = bazi1.dayStemName
        val dayStem2 = bazi2.dayStemName

        val isHarmonious = (dayStem1 == "Jia" && dayStem2 == "Ji") || (dayStem1 == "Ji" && dayStem2 == "Jia") ||
                           (dayStem1 == "Yi" && dayStem2 == "Geng") || (dayStem1 == "Geng" && dayStem2 == "Yi") ||
                           (dayStem1 == "Bing" && dayStem2 == "Xin") || (dayStem1 == "Xin" && dayStem2 == "Bing") ||
                           (dayStem1 == "Ding" && dayStem2 == "Ren") || (dayStem1 == "Ren" && dayStem2 == "Ding") ||
                           (dayStem1 == "Wu" && dayStem2 == "Gui") || (dayStem1 == "Gui" && dayStem2 == "Wu")

        val finalScore = if (isHarmonious) (neptuScore + 8).coerceAtMost(98) else neptuScore

        val statusId = when {
            finalScore >= 88 -> "Selaras Agung & Berkah Melimpah ($finalScore%)"
            finalScore >= 78 -> "Bisa Menyatu & Saling Mengisi ($finalScore%)"
            else -> "Butuh Tempaan Kesabaran & Komunikasi ($finalScore%)"
        }

        val statusEn = when {
            finalScore >= 88 -> "Sacred Harmonic Alignment ($finalScore%)"
            finalScore >= 78 -> "Complementary Synergy ($finalScore%)"
            else -> "Demands Conscious Patience & Communication ($finalScore%)"
        }

        return Triple(finalScore, statusId, statusEn)
    }
}
