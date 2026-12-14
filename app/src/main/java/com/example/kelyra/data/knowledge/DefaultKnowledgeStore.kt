package com.example.kelyra.data.knowledge

import com.example.kelyra.data.model.KnowledgeUnit

object DefaultKnowledgeStore {

    fun getDefaultKnowledgeUnits(): List<KnowledgeUnit> {
        val list = mutableListOf<KnowledgeUnit>()

        // =========================================================================
        // 🔮 BAGIAN 1: KNOWLEDGE DASAR BAZI (FOUR PILLARS OF DESTINY & FIVE ELEMENTS)
        // =========================================================================

        list.add(
            KnowledgeUnit(
                unitId = "bazi_konversi_dasar",
                tag = "Ba Zi - Konversi Dasar",
                core = "Panduan Konversi Tanggal Lahir ke Format Ba Zi: Informasi waktu kelahiran yang terdiri dari Tahun, Bulan, Hari, dan Jam diterjemahkan menjadi 4 pasang karakter (Four Pillars). Setiap pasang (Pilar) memuat satu Heavenly Stem (Karakter Atas / Batang Langit) dan satu Earthly Branch (Karakter Bawah / Cabang Bumi), membentuk total Delapan Karakter (Ba Zi). Cetak biru (Destiny Code) dari 8 karakter ini memetakan jalan hidup, potensi batin, serta dinamika pasang-surut nasib seseorang sejak lahir.",
                meta = "Four Pillars & Destiny Blueprint",
                ctxTags = listOf("bazi", "four pillars", "pilar", "kelahiran", "karakter"),
                priority = 95,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_cosmic_trinity",
                tag = "Ba Zi - Cosmic Trinity",
                core = "Cosmic Trinity (Tiga Faktor Utama Kehidupan): Kehidupan dikendalikan oleh tiga kekuatan yang masing-masing berpengaruh 33%: 1) Heaven Luck (Takdir bawaan lahir yang statis dan tak bisa diubah), 2) Earth Luck (Pengaruh geografi dan lingkungan/Feng Shui), dan 3) Man Luck (Tindakan, keputusan, pikiran, dan moralitas manusia). Man Luck memungkinkan seseorang dengan takdir terbatas mencapai keberhasilan melalui kerja keras dan sikap mental positif. Destiny (Ming) menetapkan batas maksimal pencapaian (statis), sementara Luck/Fortunes (Yun) mewakili jalan yang bisa memuluskan atau mempersulit pencapaian tersebut secara dinamis.",
                meta = "Heaven Luck, Earth Luck, & Man Luck",
                ctxTags = listOf("bazi", "cosmic trinity", "takdir", "ikhtiar", "feng shui"),
                priority = 92,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_lima_elemen_wuxing",
                tag = "Ba Zi - Lima Elemen (Wu Xing)",
                core = "Sistem Ba Zi (Five Elements Yin & Yang): Delapan Karakter tersusun dari polaritas Yin dan Yang dari Lima Elemen (Kayu, Api, Tanah, Logam, dan Air). Analisis dilakukan dengan memeriksa kompatibilitas, benturan (clash), kombinasi, dan interaksi antar karakter. Mampu mengidentifikasi bakat bawaan, potensi tersembunyi, serta karakter sejati seseorang secara presisi untuk membaca prospek karir, kemampuan mengelola kekayaan, kualitas hubungan asmara, hingga siklus peruntungan 10-tahunan.",
                meta = "Keseimbangan Lima Elemen Yin-Yang",
                ctxTags = listOf("bazi", "elemen", "wu xing", "kayu", "api", "tanah", "logam", "air"),
                priority = 90,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_struktur_four_pillars",
                tag = "Ba Zi - Struktur 4 Pilar",
                core = "Struktur Ba Zi (Four Pillars): Terdiri dari 4 pilar utama (Tahun, Bulan, Hari, Jam) di mana setiap pilar memiliki karakter atas (Heavenly Stem) dan karakter bawah (Earthly Branch) yang merepresentasikan kombinasi Lima Elemen. Mampu memprediksi kapasitas hidup, bakat terpendam, hubungan keluarga/sosial, kemampuan mengumpulkan kekayaan, prospek karir, dan siklus keberuntungan seseorang secara presisi.",
                meta = "Pilar Tahun, Bulan, Hari, & Jam",
                ctxTags = listOf("bazi", "struktur", "four pillars", "pilar"),
                priority = 88,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_heavenly_stems_10",
                tag = "Ba Zi - 10 Heavenly Stems (Tian Gan)",
                core = "10 Heavenly Stems (Batang Langit) merepresentasikan energi permukaan (Prevailing Qi / Surface Qi) yang mudah terlihat di dunia luar: 1) Jia (Yang Wood): Kokoh & kuat laksana pohon Jati/Oak, pantang menyerah namun kaku. 2) Yi (Yin Wood): Fleksibel & luwes laksana tanaman rambat/bunga. 3) Bing (Yang Fire): Hangat, cerah, pemberi kehidupan laksana matahari. 4) Ding (Yin Fire): Fokus menerangi dalam gelap laksana nyala api lilin. 5) Wu (Yang Earth): Sangat solid & stabil laksana batu karang besar. 6) Ji (Yin Earth): Lembut, mudah beradaptasi laksana partikel pasir subur. 7) Geng (Yang Metal): Kuat & tangguh laksana pedang/besi mentah. 8) Xin (Yin Metal): Glamor & berkilau laksana permata cincin. 9) Ren (Yang Water): Bertenaga deras laksana samudra ombak. 10) Gui (Yin Water): Dinamis, meresap perlahan laksana kabut & awan hujan.",
                meta = "10 Batang Langit & Karakteristik Permukaan",
                ctxTags = listOf("bazi", "heavenly stems", "jia", "yi", "bing", "ding", "wu", "ji", "geng", "xin", "ren", "gui"),
                priority = 88,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_earthly_branches_12",
                tag = "Ba Zi - 12 Earthly Branches (Di Zhi)",
                core = "12 Earthly Branches (Cabang Bumi) adalah fondasi dan akar pembawa Qi utama serta representasi musim: 1) Zi (Rat - Air Yang), 2) Chou (Ox - Tanah Yin / Dingin), 3) Yin (Tiger - Kayu Yang / Awal Semi), 4) Mao (Rabbit - Kayu Yin / Puncak Semi), 5) Chen (Dragon - Tanah Yang), 6) Si (Snake - Api Yin / Awal Panas), 7) Wu (Horse - Api Yang / Puncak Panas), 8) Wei (Goat - Tanah Yin), 9) Shen (Monkey - Logam Yang / Awal Gugur), 10) You (Rooster - Logam Yin / Puncak Gugur), 11) Xu (Dog - Tanah Yang), 12) Hai (Pig - Air Yin / Awal Dingin). Rumus klasik: Satu elemen di Cabang Bumi lebih kokoh dan berbobot daripada tiga elemen di Batang Langit.",
                meta = "12 Cabang Bumi & Kekuatan Fondasi",
                ctxTags = listOf("bazi", "earthly branches", "di zhi", "shio", "musim", "cabang bumi"),
                priority = 87,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_day_master_self",
                tag = "Ba Zi - Day Master (Self Element)",
                core = "Day Master (Self Element): Heavenly Stem yang terletak di Pilar Hari (Day Pillar) adalah titik referensi mutlak pembacaan Ba Zi. Menunjukkan kapasitas sejati, sifat dasar, dan bagaimana seseorang berinteraksi dengan elemen lainnya. Jika Day Master Kuat (Strong), ia membutuhkan elemen Output (Karya), Wealth (Kekayaan), atau Influence (Disiplin/Aturan) untuk menyeimbangkannya. Jika Day Master Lemah (Weak), ia mutlak membutuhkan elemen Resource (Ilmu/Pendukung) dan Companion (Rekan/Mitra) untuk mendapat sokongan kekuatan.",
                meta = "Inti Diri & Day Master Analysis",
                ctxTags = listOf("bazi", "day master", "self element", "strong", "weak"),
                priority = 90,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_ten_gods_lima_faktor",
                tag = "Ba Zi - Ten Gods (5 Faktor Hidup)",
                core = "Ten Gods (5 Faktor Kehidupan): 1) Wealth (Kekayaan / Yang Dikontrol): Kapasitas finansial, aset, dan Bintang Istri bagi pria. 2) Output (Karya / Yang Dihasilkan): Kreativitas, ekspresi, bakat bicara, Hurting Officer (Shang Guan). 3) Influence (Pengaruh & Aturan / Yang Mengontrol): Status, wibawa, disiplin hukum, Seven Killings (Qi Sha), dan Bintang Suami bagi wanita. 4) Resource (Sumber Daya & Ilmu / Yang Menghasilkan): Pembelajaran, ketenangan, mentor, perlindungan. 5) Companion (Rekan & Pesaing / Elemen Sejenis): Jejaring sosial, kemitraan bisnis (Bi Jian Fen Cai).",
                meta = "Ten Gods: Wealth, Output, Influence, Resource, Companion",
                ctxTags = listOf("bazi", "ten gods", "wealth", "output", "influence", "resource", "companion"),
                priority = 86,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_industri_karir_5_elemen",
                tag = "Ba Zi - Karir & Industri 5 Elemen",
                core = "Pemilihan Karir Berdasarkan Elemen Menguntungkan (Favourable Elements): 1) Industri Api: Kosmetik, kecantikan, penerbangan, komputer, teknologi informasi, lampu/tata cahaya, perminyakan. 2) Industri Air: Transportasi, ekspedisi/kurir, pariwisata, perencana strategis, riset analitis, higienitas. 3) Industri Tanah: Properti/real estate, material bangunan, batu pualam, barang antik, asuransi (menjual rasa aman), terapi penyembuhan. 4) Industri Logam: Militer, aparat hukum, advokat, pandai besi/emas, otomotif, perbankan, pasar modal. 5) Industri Kayu: Pendidikan/akademisi, perkebunan, perkayuan, furnitur, busana fesyen, desain kreatif.",
                meta = "Panduan Penyelarasan Karir Sesuai Elemen",
                ctxTags = listOf("bazi", "karir", "industri", "profesi", "usaha", "pekerjaan"),
                priority = 85,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_keuangan_wealth_capacity",
                tag = "Ba Zi - Kapasitas Kekayaan (Wealth)",
                core = "Kapasitas Kekayaan (Wealth Capacity): Kekayaan sejati diukur dari kemampuan Day Master mengendalikan Elemen Kekayaan serta keberadaan Elemen Output sebagai sumber mata air kekayaan yang berkelanjutan (Continuous Source of Wealth). Elemen Kekayaan di Batang Langit menandakan profil kekayaan yang terekspos/terbuka, sedangkan di Cabang Bumi menandakan kekayaan tersimpan yang bersahaja. Jika Elemen Kekayaan berakar (Rooted) dan tidak terkena Benturan (Clash), potensi finansial sangat masif dan tahan lama.",
                meta = "Kapasitas Finansial, Akar Aset, & Kemitraan",
                ctxTags = listOf("bazi", "kekayaan", "wealth", "rezeki", "investasi", "aset"),
                priority = 85,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_istana_pasangan_asmara",
                tag = "Ba Zi - Istana Pasangan & Jodoh",
                core = "Evaluasi Asmara & Pernikahan (Spouse Palace): Terletak di Cabang Bumi pada Pilar Hari (Day Pillar). Elemen Favourable di Istana Pasangan menandakan keharmonisan, kesetiaan, dan dukungan tulus pasangan. Kehadiran Bintang Bunga Persik (Peach Blossom) meningkatkan karisma dan daya pikat asmara, namun bila berlebihan di semua pilar dapat memicu cobaan rumah tangga. Jika terjadi Benturan (Six Clashes) pada Istana Pasangan, solusinya adalah Fulfilling the Clash melalui aksi sadar seperti toleransi tinggi atau pemisahan fisik sementara demi karir/studi.",
                meta = "Spouse Palace, Peach Blossom, & Harmoni Cinta",
                ctxTags = listOf("bazi", "jodoh", "asmara", "pernikahan", "istana pasangan", "peach blossom"),
                priority = 85,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_kesehatan_5_organ",
                tag = "Ba Zi - Kesehatan & Lima Organ",
                core = "Diagnosis Organ Tubuh (Korelasi Lima Elemen & Ji Shen): Ketidakseimbangan elemen mengindikasikan kerentanan fisik: 1) Api: Jantung, pembuluh darah, kesehatan mata. 2) Tanah: Lambung, sistem pencernaan, sel dan otot. 3) Logam: Paru-paru, saluran pernapasan, usus besar. 4) Air: Ginjal, kandung kemih, sistem reproduksi, sirkulasi darah. 5) Kayu: Hati (liver), urat saraf, ligamen, anggota gerak tubuh. Pencegahan sejak dini melalui gaya hidup dan nutrisi menyeimbangkan elemen Ji Shen.",
                meta = "Pemetaan Organ Tubuh & Pencegahan Penyakit",
                ctxTags = listOf("bazi", "kesehatan", "organ", "penyakit", "tubuh"),
                priority = 84,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_palace_method_4_fase",
                tag = "Ba Zi - Metode Istana (4 Fase Hidup)",
                core = "Metode Istana 4 Pilar Kehidupan: 1) Pilar Tahun (Usia 0-17): Kakek-nenek, masa kecil, pondasi leluhur. 2) Pilar Bulan (Usia 17-35): Orang tua, mentor, karier masa muda. 3) Pilar Hari (Usia 36-60): Diri sendiri, pasangan, rumah tangga, kematangan hidup. 4) Pilar Jam (Usia 60 ke atas): Anak, murid/bawahan, hari tua, hasil panen kehidupan. Kehadiran elemen Favourable di Pilar Hari dan Jam menjanjikan masa tua yang sejahtera, damai, dan diberkahi (Bitter first, sweet later).",
                meta = "Peta Dekade Usia & Hubungan Keluarga",
                ctxTags = listOf("bazi", "palace method", "fase hidup", "usia", "masa depan"),
                priority = 83,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "bazi_action_is_the_cure",
                tag = "Ba Zi - Action is the Cure & Tiao Hao",
                core = "Prinsip Aksi Spiritual Ba Zi (Action is the Cure): Solusi atas ketidakseimbangan chart adalah melalui perbaikan tindakan nyata, moralitas, dan penataan sikap (Man Luck), bukan sekadar mengandalkan jimat atau manipulasi benda mati. Tiao Hao (Pengaturan Suhu Chart) mengajarkan bahwa chart yang terlalu dingin (lahir musim dingin) membutuhkan kehangatan Api dan antusiasme, sedangkan chart yang terlalu panas membutuhkan ketenangan elemen Air dan kejernihan batin.",
                meta = "Man Luck & Penyeimbangan Suhu Takdir",
                ctxTags = listOf("bazi", "solusi", "tiao hao", "man luck", "ikhtiar"),
                priority = 82,
                active = true
            )
        )

        // =========================================================================
        // 🔮 BAGIAN 2: KNOWLEDGE DASAR PRIMBON JAWA KUNO LENGKAP
        // =========================================================================

        list.add(
            KnowledgeUnit(
                unitId = "primbon_neptu_jodoh_sisa_7",
                tag = "Primbon - Neptu Jodoh Sisa 7",
                core = "Perhitungan Neptu Jodoh Pembagian 7 (Petung Salaki Rabi): Sisa 1 (Wasesa Segara): Berwibawa tinggi, lapang dada, sudi memberi maaf, besar pribadinya, rezeki luas. Sisa 2 (Tunggak Semi): Mudah dan banyak rezeki, rezekinya selalu tumbuh bersemi. Sisa 3 (Satriya Wibawa): Memperoleh kemuliaan, keluhuran, dan kehormatan hidup. Sisa 4 (Sumur Sinaba): Berwawasan luas, bijaksana, menjadi tempat pengungsian dan sumber bertanya bagi sesama. Sisa 5 (Satriya Wirang): Sering menanggung kesusahan, malu, perlu ritual kesabaran batin. Sisa 6 (Bumi Kapetak): Rajin bekerja, tahan menderita, tekun menjaga kebersihan, tahan banting. Sisa 7 (Lebu Katiup Angin): Sering berpindah, keinginan sukar terwujud, butuh peneguhan komitmen.",
                meta = "7 Kategori Petung Jodoh Primbon Kuno",
                ctxTags = listOf("primbon", "jodoh", "neptu", "sisa 7", "wasesa segara", "satriya wibawa"),
                priority = 94,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_neptu_jodoh_sisa_5",
                tag = "Primbon - Neptu Jodoh Sisa 5",
                core = "Perhitungan Neptu Jodoh Pembagian 5 (Panca Sudha Jodoh): 1) Sri: Selamat dan rezekinya selalu berganti-ganti diperoleh dengan berkah. 2) Lungguh: Memperoleh pangkat, derajat, kedudukan tinggi, dan dihormati di masyarakat. 3) Gedhong: Mencapai kekayaan materi yang berlimpah dan kemakmuran rumah tangga. 4) Lara: Diuji kesukaran atau penyakit, butuh saling menguatkan dan laku tirakat. 5) Pati: Hidup sengsara atau rentan perpisahan, dianjurkan ruwatan doa dan sedekah.",
                meta = "Panca Sudha: Sri, Lungguh, Gedhong, Lara, Pati",
                ctxTags = listOf("primbon", "jodoh", "sisa 5", "sri", "lungguh", "gedhong", "lara", "pati"),
                priority = 93,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_karakter_7_hari",
                tag = "Primbon - Watak 7 Hari",
                core = "Watak Bawaan 7 Hari Lahir (Saptawara): 1) Ahad: Hati terang, ikhlas, cinta sesama, suci, pandai bicara, berbakat bercocok tanam/bertukang, wibawa memerintah, keras budi. 2) Senin: Senang kebenaran, ikhlas, cekatan, cocok berkarir di pemerintahan, bicaranya tegas tak bisa dipermainkan. 3) Selasa: Bakat tentara/pelaut, cepat bosan, pertemanan singkat jika bertentangan. 4) Rabu: Kebaikan berlimpah, berbicara tegas, pendiam, cocok di bidang hukum/peradilan atau seni suara, hidup berkecukupan. 5) Kamis: Berbakat sebagai pujangga atau bertani, batin lekas panas, senang pujian, mudah terharu kata halus. 6) Jum'at: Suka menasihati, dermawan, mencari kepandaian, watak halus, penyayang keluarga, sukses berdagang. 7) Sabtu: Pekerja keras, pandai berdagang, tekun mencari penghidupan, watak kokoh dan disegani.",
                meta = "Watak, Bakat, & Karir 7 Hari Lahir",
                ctxTags = listOf("primbon", "hari lahir", "ahad", "senin", "selasa", "rabu", "kamis", "jumat", "sabtu"),
                priority = 91,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_pancawara_pasaran",
                tag = "Primbon - Karakter 5 Pasaran (Pancawara)",
                core = "Karakteristik 5 Pasaran Jawa: 1) Kliwon: Galak, banyak akal, cerdik, pemberi maaf, menyimpan perasaan di dalam batin. 2) Legi: Setia pada pemimpin, besar kemauannya, pemaaf, ikhlas, ramah dan suka menjamu tamu. 3) Pahing: Awas, jinak, tidak mudah curiga kecuali pernah difitnah, bergaul luwes dengan berbagai kalangan. 4) Pon: Waspada, suka berjaga malam, berhati-hati, selalu mengingat budi baik dan buruk. 5) Wage: Teguh pendirian, suka menyendiri, pemberani jika didahului, memiliki pendirian tegak.",
                meta = "Kliwon, Legi, Pahing, Pon, Wage",
                ctxTags = listOf("primbon", "pasaran", "kliwon", "legi", "pahing", "pon", "wage"),
                priority = 90,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_wiji_arah_rezeki",
                tag = "Primbon - Wiji & Arah Kejayaan Neptu",
                core = "Wiji Arah Mata Angin & Arah Kejayaan Rezeki: 1) Sisa Neptu 1 (Wiji Timur): Sandang pangan cocok sebagai pegawai/abdi atasan. Arah kejayaan Neptu 13 & 18 di Timur. 2) Sisa Neptu 2 (Wiji Selatan): Telaten mencari rezeki, sangat cocok berdagang. Arah kejayaan Neptu 9 & 14 di Selatan. 3) Sisa Neptu 3 (Wiji Barat): Tutur kata menyejukkan, cocok sebagai guru/pendidik. Arah kejayaan Neptu 11 & 15 di Barat. 4) Sisa Neptu 4 (Wiji Utara): Jujur, awet muda, jalan rezeki dari pertanian/alam. Arah kejayaan Neptu 7, 12, & 17 di Utara atau Barat. 5) Sisa Neptu 5 (Wiji Tengah): Disukai banyak orang, bebas memilih berbagai profesi.",
                meta = "Arah Keberuntungan & Wiji Sandang Pangan",
                ctxTags = listOf("primbon", "wiji", "arah rezeki", "utara", "selatan", "timur", "barat"),
                priority = 87,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_karakter_tanggal_1_10",
                tag = "Primbon - Tanggal Lahir 1-10",
                core = "Watak Berdasarkan Tanggal Lahir (1-10): Tgl 1: Angkuh, kemauan besar, mandiri. Tgl 2: Banyak anak dan sahabat, pergaulan luas, pelupa. Tgl 3: Sederhana, manis mukanya, pengasih, berhati keras. Tgl 4: Ingatan tajam, pandai berbicara, fokus pada kebaikan. Tgl 5: Pandai berbicara, dermawan suka memberi makanan, suci hatinya, hemat. Tgl 6: Santai, ceroboh jika tergesa-gesa, butuh pembimbing. Tgl 7: Komunikatif, pandai menarik simpati lawan jenis. Tgl 8: Buah pikiran bijaksana, banyak kawan, penuh kehati-hatian. Tgl 9: Ikhlas berkorban, cepat reda amarahnya, tegas. Tgl 10: Pandai dan berilmu, pelupa, gemar bercerita.",
                meta = "Karakter Tanggal Lahir 1 hingga 10",
                ctxTags = listOf("primbon", "tanggal lahir", "tgl 1", "tgl 5", "tgl 10"),
                priority = 85,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_karakter_tanggal_11_20",
                tag = "Primbon - Tanggal Lahir 11-20",
                core = "Watak Berdasarkan Tanggal Lahir (11-20): Tgl 11: Berpikiran luas, tahu sopan santun, percaya diri tinggi. Tgl 12: Bicara tepat sasaran, mampu menyelesaikan masalah rumit. Tgl 13: Cerdas tangkas, banyak akal, emosi cepat reda. Tgl 14: Percaya diri, tutur kata baik, suci lahir batin. Tgl 15: Hati terang, gemar ucapan kebajikan, bakat sastra. Tgl 16: Santai, butuh motivasi kerja, peka rasa. Tgl 17: Banyak sahabat sepaham, suci, penuh perhitungan matang. Tgl 18: Banyak akal, pandai berbicara dan memikat relasi. Tgl 19: Suka menyumbang pikiran dan materi, keras tekadnya. Tgl 20: Pendiam, mudah dipengaruhi, penyabar.",
                meta = "Karakter Tanggal Lahir 11 hingga 20",
                ctxTags = listOf("primbon", "tanggal lahir", "tgl 11", "tgl 15", "tgl 20"),
                priority = 85,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_karakter_tanggal_21_30",
                tag = "Primbon - Tanggal Lahir 21-30",
                core = "Watak Berdasarkan Tanggal Lahir (21-30): Tgl 21: Wawasan luas, sopan santun, paham tabiat manusia. Tgl 22: Bijaksana saat diam maupun bicara, pengetahuannya benar. Tgl 23: Pandai bicara, tepat, banyak akal, lekas tenang. Tgl 24: Suci lahir batin, tutur kata santun, ilmu luas. Tgl 25: Tutur kata suci, berjiwa sastrawan, jalan hidup terang. Tgl 26: Bersahaja, perlu disiplin fokus. Tgl 27: Kuat rasa kekeluargaan, gemar kerja sama, berhati-hati. Tgl 28: Kritis berbicara, tegas dalam pergaulan. Tgl 29: Dermawan, lekas tenang kembali, berjiwa penolong. Tgl 30: Beruntung besar, sanggup mengatasi berbagai rintangan.",
                meta = "Karakter Tanggal Lahir 21 hingga 30",
                ctxTags = listOf("primbon", "tanggal lahir", "tgl 21", "tgl 25", "tgl 30"),
                priority = 85,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_12_bulan_jawa",
                tag = "Primbon - 12 Bulan Jawa / Hijriah",
                core = "Karakter Berdasarkan Bulan Kelahiran Jawa: 1) Sura/Asyura: Cita-cita tinggi, pandai luar biasa, pendiam. 2) Sapar: Tingkah laku tenang namun gesit bertindak. 3) Rabiulawal (Maulud): Suka memberi nasihat baik, bakat terhormat & kaya. 4) Rabiulakir (Bakda Maulud): Berjiwa lapang, tangkas, mampu menampung keluh kesah. 5) Jumadilawal: Setia, percaya diri, berhati lurus. 6) Jumadilakir: Berani, sopan santun, cerdas. 7) Rejeb: Kepintaran batin tersembunyi, tajam rasa. 8) Ruwah (Syaban): Tepat bicaranya, dihormati sesama. 9) Pasa/Puasa (Ramadhan): Kebaikan hati dalam keheningan, tekun tirakat. 10) Syawal: Bertekad kuat, tak mudah goyah oleh rayuan. 11) Dulkaidah (Sela): Senantiasa berorientasi pada kebajikan. 12) Besar (Dzulhijjah): Sangat dermawan, ekstrem dalam memperjuangkan prinsip.",
                meta = "Karakter 12 Bulan Kelahiran Jawa",
                ctxTags = listOf("primbon", "bulan jawa", "sura", "sapar", "mulud", "rejeb", "ruwah", "puasa", "syawal", "besar"),
                priority = 84,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_pranata_mangsa_12",
                tag = "Primbon - 12 Pranata Mangsa",
                core = "12 Pranata Mangsa (Musim Alam Kuno): 1) Kasa (22 Jun - 1 Aug): Watak di tengah-tengah, stabil. 2) Karo (2 Aug - 24 Aug): Ceria, bersahaja. 3) Katelu (25 Aug - 17 Sep): Hemat dan cermat menjaga aset. 4) Kapat (18 Sep - 12 Oct): Suci hati, sejuk perilakunya. 5) Kalima (13 Oct - 8 Nov): Komunikatif, suka bertukar cerita. 6) Kanem (9 Nov - 21 Dec): Pandai dalam berbagai jenis pekerjaan. 7) Kapitu (22 Dec - 2 Feb): Kuat fisiknya, tegas. 8) Kawolu (3 Feb - 28 Feb): 'Blaba' — ikhlas memberi apa saja kepada yang membutuhkan. 9) Kasanga (1 Mar - 25 Mar): Kritis, lugas bersuara. 10) Kasepuluh (26 Mar - 18 Apr): Lembut, butuh dorongan semangat. 11) Desta (19 Apr - 11 May): Berjiwa penjelajah. 12) Sada (12 May - 21 Jun): Rasa empati dan belas kasihan sangat tinggi.",
                meta = "Karakter 12 Musim Pranata Mangsa",
                ctxTags = listOf("primbon", "pranata mangsa", "mangsa", "kasa", "kapat", "kanem", "kapitu", "sada"),
                priority = 83,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_pancasuda_sisa_8_9",
                tag = "Primbon - Pancasuda & Petung Sisa 8-9",
                core = "Petung Sisa Pembagian 8 & 9 (Pancasuda Lanjutan): Sisa 1: Dangu Watu (Kebahagiaan besar sampai tua) / Ginuron Keringan (Dihormati & tempat bertanya). Sisa 2: Jagur Macan / Dur Raben Apesan. Sisa 3: Gigis Bumi (Pengaruhnya besar dan disegani orang) / Nglampra Mblaur. Sisa 4: Kerangan Srengenge / Brama Panas. Sisa 5: Nohan Rembulan (Banyak keberuntungan) / Kuat Kemenangan. Sisa 6: Wogan Uler / Cantula. Sisa 7: Tulus Banyu (Segala ikhtiar berhasil baik) / Punjul (Kelebihan dalam segala hal). Sisa 8: Wurung Geni / Ilmu Lantipan (Pandai menguasai berbagai ilmu). Sisa 9: Dadi Kayu (Dicintai bangsawan & beruntung selamanya).",
                meta = "Dangu Watu, Gigis Bumi, Nohan Rembulan, Tulus Banyu, Dadi Kayu",
                ctxTags = listOf("primbon", "pancasuda", "dangu watu", "gigis bumi", "nohan rembulan", "tulus banyu", "dadi kayu"),
                priority = 83,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_bintang_dan_nabi",
                tag = "Primbon - Watak Bintang & Nabi Neptu",
                core = "Asosiasi Nabi & Bintang Berdasarkan Jumlah Neptu: 1) Neptu 7: Bintang Mijan (Banyak untung, bicara atas dasar kenyataan). 2) Neptu 8: Bintang Arab (Dicintai orang, selamat, benar perbuatannya, cocok mengabdi pada tokoh besar). 3) Neptu 9: Bintang Kukus (Luhur budi, penuh belas kasih). 4) Neptu 10: Bintang Jadi (Banyak untung, tekad bulat). 5) Neptu 11: Nabi Idris / Bintang Dalu (Senang berbuat baik, sopan santun, tutur kata enak). 6) Neptu 12: Nabi Ibrahim / Bintang Kuda (Mencari rezeki halal, berkah dekat tempat ibadah). 7) Neptu 13: Nabi Adam / Bintang Asma (Banyak akal, pekerja keras, dihormati sesama). 8) Neptu 14: Nabi Sulaiman / Bintang Sur (Kaya pengetahuan, bicaranya dapat dipercaya). 9) Neptu 15: Nabi Daud / Bintang Jun (Lemah lembut, tangkas, rajin, senang kebajikan). 10) Neptu 16: Nabi Isa / Bintang Surtan (Dicintai orang banyak, berkah anugerah). 11) Neptu 17: Nabi Mohammad / Bintang Sada (Suka berbuat baik, ikhlas, manis tutur kata). 12) Neptu 18: Nabi Yusup / Bintang Sumbul (Kaya raya, banyak pengetahuan, segala yang ditanam mendatangkan hasil).",
                meta = "Asosiasi 8 Nabi & 12 Bintang Menurut Jumlah Neptu",
                ctxTags = listOf("primbon", "nabi", "bintang", "neptu 11", "neptu 12", "neptu 13", "neptu 14", "neptu 18"),
                priority = 82,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_30_wuku_lengkap",
                tag = "Primbon - 30 Wuku Lengkap",
                core = "30 Wuku Siklus Pawukon (210 Hari): 1) Sinta: Memahami wahyu, pelindung orang sakit, mulia. 2) Landep: Membuat terang hati sesama, tekun bekerja. 3) Wukir: Prihatin, sopan santun, berjiwa pemimpin. 4) Kurantil: Terhormat, dermawan. 5) Tolu: Mulia di kemudian hari. 6) Gumbrek: Disayangi bangsawan, disegani. 7) Warigalit: Sederhana, tekun. 8) Warigagung: Hemat, berwibawa. 9) Julungwangi: Pandai bicara, ikhlas, dicintai sesama. 10) Sungsang: Ikhlas berkorban, terampil tangan. 11) Galungan: Dermawan, berprinsip. 12) Kuningan: Menarik wajahnya, selamat batin. 13) Langkir: Pemberani, tangguh. 14) Mondasia: Kuat bekerja, hemat. 15) Julungpujud: Menyenangkan hati orang, sering dicari sesama. 16) Pahang: Memiliki kedudukan/jabatan. 17) Kuruwelut: Halus budi pekertinya. 18) Marakeh: Baik hati, selalu ingat budi. 19) Tambir: Kemauan besar. 20) Madangkungan: Pasrah tawakal, berbudi baik. 21) Maktal: Manis tutur kata, lapang dada, kekayaan & derajat seiring. 22) Wuye: Ikhlas, mengerti kebajikan, panjang usia. 23) Manail: Firasat tajam, awas. 24) Prangbakat: Tangkas, banyak rezeki. 25) Bala: Berani, disegani. 26) Wugu: Hati terbuka. 27) Wayang: Ikhlas, berbakti, tenteram, mulia. 28) Kulawu: Berwibawa, lapang hati, adaptif. 29) Dukut: Menerima takdir dewa, disayangi. 30) Watugunung: Menyenangi ketenangan laksana pendeta.",
                meta = "Siklus 30 Wuku Pawukon Jawa Kuno",
                ctxTags = listOf("primbon", "wuku", "pawukon", "sinta", "landep", "wukir", "julungwangi", "maktal", "wayang", "watugunung"),
                priority = 81,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_weton_khusus_pernikahan",
                tag = "Primbon - Watak Weton Khusus Pasangan",
                core = "Karakteristik Khusus Weton dalam Hubungan & Pasangan: • Ahad Paing: Cerdas, berhati-hati, perasaannya halus (pandai memutar roda kehidupan). • Ahad Wage: Kemauan besar, jujur, setia pada janji suci. • Ahad Legi: Memahami kehendak pasangan, pembawa rezeki. • Senin Pon: Manis pembicaraannya, pandai mengambil hati pasangan, rezeki lancar. • Senin Kliwon: Berpikir tenang, seiring bertambahnya usia semakin bijaksana. • Selasa Legi: Banyak akal, buah pikir baik, lapang dada. • Selasa Pon: Waspada, ikhlas berbakti, pembawa berkah rumah tangga. • Rabu Wage: Ikhlas, berbakti, romantis dan penuh kasih sayang. • Rabu Pon: Berpikir kuat, suka bekerja, hemat dan teguh pendirian. • Kamis Legi: Berpandangan luas, mandiri. • Kamis Kliwon: Bersungguh-sungguh dalam ikhtiar, cerdik, mengerti kebutuhan pasangan. • Kamis Pon: Tenang, hemat, pandai mengambil hati pasangan. • Jum'at Wage: Berhati-hati, ikhlas, pembawa kelapangan rezeki. • Jum'at Legi: Suka menolong, dermawan mendermakan kebaikan. • Jum'at Paing: Banyak pengetahuan, menjadi teladan sesama. • Sabtu Pon: Terampil di bidang teknik/usaha, pandai mengelola uang. • Sabtu Legi: Kokoh pendirian, dermawan, pandai menghimpun rezeki halal. • Sabtu Paing: Pandai mencari keuntungan, dapat dipercaya menjaga rahasia rumah tangga.",
                meta = "Kaidah Kompatibilitas Weton Spesifik Pasangan",
                ctxTags = listOf("primbon", "weton", "jodoh", "pasangan", "ahad paing", "senin pon", "rabu wage", "sabtu legi"),
                priority = 80,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "primbon_hewan_hari_1_30",
                tag = "Primbon - Simbol 30 Hewan Hari",
                core = "Simbol Hewan 30 Hari Lahir Kuno: Hari 1 (Kuda - Watak baik, segala ikhtiar baik), Hari 2 (Kijang - Cocok bertani, dagang, bepergian), Hari 4 (Kucing - Berbakti pada orang tua), Hari 6 (Kerbau - Berbakti & sangat baik), Hari 7 (Tikus - Berwatak baik & tekun bercocok tanam), Hari 8 (Lembuwana/Rusa - Banyak untung, dicintai orang besar), Hari 10 (Naga - Tindakannya dapat dipercaya), Hari 11 (Kambing - Banyak berkah daulat & panjang usia), Hari 12 (Mayang - Sejuk & baik), Hari 14 (Singa - Baik dalam segalanya), Hari 15 (Ikan - Berbakti pada pemimpin), Hari 17 (Burung Elang - Tindakan berani & sukses berdagang), Hari 20 (Antu - Suka menderma, banyak rezeki), Hari 22 (Udang - Watak baik & cocok berdagang), Hari 26 (Kala - Berbakti), Hari 27 (Ular - Berbakti & perbuatannya dihargai), Hari 28 (Padi - Sangat baik, segala perbuatannya berkah).",
                meta = "30 Lambang Hewan Tanggal Kelahiran",
                ctxTags = listOf("primbon", "simbol hewan", "kuda", "kijang", "naga", "kambing", "elang", "padi"),
                priority = 78,
                active = true
            )
        )

        // =========================================================================
        // 🧭 BAGIAN 3: METODOLOGI ANALISIS -- DARI DATA PRIMER KE DATA SEKUNDER
        // =========================================================================
        // Susulan 2026-09-03 -- "apakah knowledge advanced untuk membaca data
        // sekunder sudah ada... kalau tidak salah ada 8 point yg dibahas."
        // TEMUAN: kerangka penalarannya SUDAH ADA & jauh lebih lengkap dari
        // ingatan pemilik proyek (12 kelompok, bukan 8 -- 8 adalah rancangan
        // ASLI sebelum diperluas TAHAP VII/FASE 31 lama), tapi HANYA hidup
        // sebagai teks prompt keras di `MASTER_SYSTEM_PROMPT_TAHAP2`
        // (`KelyraAIEngine.kt`) -- tidak pernah terdokumentasi sebagai
        // "pengetahuan" yang bisa dibaca admin atau dirujuk balik. 13 entri di
        // bawah (1 ringkasan + 12 per-kerangka) SENGAJA ditulis ulang di level
        // KONSEP, TANPA menyalin nama variabel internal (V_LINGKAR_HARI dst.)
        // atau istilah sistem apa pun -- konsisten dengan seluruh 40 entri
        // lain di berkas ini yang sudah aman sejak lahir. Prioritas SENGAJA
        // di bawah kelompok Ba Zi/Primbon di atas (45-55, bukan 78-95) supaya
        // TIDAK menggeser entri fakta baku itu dari slot referensi tambahan
        // Tahap 3 (lihat `KelyraAIEngine.KonteksPengetahuan`, top-10 berdasar
        // priority) -- nilai utama 13 entri ini adalah DOKUMENTASI yang bisa
        // dibaca admin, bukan bahan utama penalaran AI (penalarannya sendiri
        // tetap dari `MASTER_SYSTEM_PROMPT_TAHAP2`, TIDAK diganti/diduplikasi).
        //
        // Susulan 2026-09-03 (lanjutan) -- pemilik proyek bertanya apakah 29
        // entri `bazi_*`/`primbon_*` di atas (Bagian 1 & 2) bisa "disiasati":
        // bahasanya disaring tapi isinya tetap dikirim ke AI, alih-alih
        // dikeluarkan total oleh `SecrecyGuard` seperti sekarang. DIPUTUSKAN
        // TIDAK PERLU, setelah diverifikasi langsung ke kode (bukan asumsi):
        // hampir seluruh substansi 29 entri itu SUDAH py kembaran di leksikon
        // 308-entitas `LontarEntity` (`KelyraDeterministicKnowledgeEngine.kt`,
        // kode `PASARAN_*`/`HARI_*`/`WUKU_WUKU_*`/`PANCASUDA_*`/`NEPTU_JODOH_*`/
        // `WIJI_ARAH_*`/`TANGGAL_TANGGAL_*`/`BULAN_JAWA_*`/`NABI_*`/Ten-Gods),
        // dan kembaran itu SUDAH mengalir ke AI di SETIAP bacaan lewat
        // `buildDataPrimerJson()` -- personal (khusus pasaran/wuku/dst. orang
        // itu, bukan daftar generik), dan sudah aman-sejak-lahir (`appendVar`
        // sengaja TIDAK PERNAH mencetak nama/kode entitas, cuma sifatnya).
        // Jalur ini lebih baik daripada apa pun yang bisa diberikan katalog
        // statis ini lewat filter bahasa. Dua entri (`bazi_kesehatan_5_organ`,
        // `bazi_palace_method_4_fase`) malah harus TETAP tersaring terlepas
        // dari bahasanya -- isinya (klaim organ/penyakit, klaim rentang usia
        // mutlak) melanggar UJI NASIB MUTLAK di `MASTER_SYSTEM_PROMPT_TAHAP2`,
        // bukan cuma soal istilah. KESIMPULAN: 29 entri lama TETAP dibiarkan
        // sebagai referensi mentah untuk admin (nilainya di situ), dan TETAP
        // tersaring keluar dari jalur AI oleh `SecrecyGuard` -- bukan bug,
        // bukan kekurangan, sudah dikonfirmasi pemilik proyek untuk ditutup.

        list.add(
            KnowledgeUnit(
                unitId = "metodologi_data_primer_ke_sekunder",
                tag = "Metodologi - Dari Data Mentah ke Kesimpulan",
                core = "Setiap pembacaan berjalan dua tahap. Tahap pertama menghasilkan Data Primer: fakta mentah hasil kalkulasi dari waktu kelahiran, sudah pasti benar, belum berupa kesimpulan tentang wataknya. Tahap kedua adalah Penalar Batin: mengubah Data Primer itu menjadi Data Sekunder, yaitu kesimpulan tentang cara seseorang berpikir, bekerja, dan berelasi. Penalar Batin tidak menebak bebas -- ia memakai dua belas kerangka analisis baku, masing-masing dengan dasar metode sendiri (Jangkar Panggilan Hidup, Dinamika Karakter Batin, Gaya Relasi & Pemicu Kuras Energi, Permasalahan Hidup & Simpul Eksistensial, Pesona & Musim Pikat, Corak Nilai & Pertukaran, Karakter Inti, Corak Kerja & Tempo Kelompok, Risiko & Ongkos Nyata, Kapasitas & Latihan, Dua Kutub, dan Watak Keseharian). Data yang tidak tersedia untuk seseorang dibiarkan kosong, tidak pernah ditambal dengan tebakan -- kekosongan itu bagian sah dari hasil, bukan kegagalan.",
                meta = "Dua Tahap: Data Primer (fakta) -> Data Sekunder (kesimpulan lewat 12 kerangka)",
                ctxTags = listOf("metodologi", "data primer", "data sekunder", "penalaran", "kerangka analisis"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_jangkar_panggilan_hidup",
                tag = "Kerangka Analisis - Jangkar Panggilan Hidup",
                core = "Salah satu dari dua belas kerangka analisis memakai diagram empat lingkaran yang saling beririsan: Suka, Piawai, Dibutuhkan, dan Dibayar. Kesimpulan yang dihasilkan bukan dari salah satu lingkaran berdiri sendiri, melainkan dari IRISAN dua lingkaran sekaligus -- misalnya perpaduan antara apa yang disukai dan apa yang dikuasai, atau antara apa yang dibutuhkan orang lain dan apa yang menghasilkan penghidupan. Kalau data pendukung untuk irisan tertentu tidak lengkap, bagian itu dibiarkan kosong, tidak dipaksakan.",
                meta = "Diagram 4 lingkaran beririsan: Suka, Piawai, Dibutuhkan, Dibayar",
                ctxTags = listOf("metodologi", "kerangka analisis", "panggilan hidup", "karier"),
                priority = 50,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_dinamika_karakter_batin",
                tag = "Kerangka Analisis - Dinamika Karakter Batin",
                core = "Kerangka ini memetakan watak sebagai RENTANG di antara dua kutub, bukan kotak kategori yang tetap -- misalnya rentang antara nyaman pada yang sudah dikenal dan tertarik pada yang baru, atau antara mudah mengalah pada tekanan dan bertahan keras menahannya. Posisi seseorang di sepanjang rentang itulah kesimpulannya, bukan label tunggal. Bagian kedua kerangka ini mengangkat pola yang baru terlihat saat pertahanan diri turun -- ditulis selalu sebagai 'pola yang muncul saat kondisi tertentu', bukan sebagai sifat tetap yang berlaku sepanjang waktu.",
                meta = "Watak sebagai rentang dua kutub, plus pola yang muncul saat pertahanan turun",
                ctxTags = listOf("metodologi", "kerangka analisis", "karakter batin", "watak"),
                priority = 50,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_gaya_relasi_pemicu_kuras_energi",
                tag = "Kerangka Analisis - Gaya Relasi & Pemicu Kuras Energi",
                core = "Bagian pertama kerangka ini memetakan gaya kelekatan lewat dua sumbu independen: kecenderungan menghindari kedekatan, dan kecenderungan cemas kehilangan/butuh kepastian -- keduanya dinilai terpisah, baru digabung jadi satu gambaran pola mendekat dan menjaga jarak. Bagian kedua memakai prinsip Tuntutan vs Sumber Daya: energi terkuras bukan karena satu sifat tetap, melainkan pada KONDISI SPESIFIK ketika tuntutan yang terus aktif tidak diimbangi sumber daya yang tersedia -- ditulis sebagai kondisi, bukan sebagai sifat permanen.",
                meta = "Dua sumbu kelekatan + prinsip Tuntutan vs Sumber Daya untuk titik kuras energi",
                ctxTags = listOf("metodologi", "kerangka analisis", "relasi", "kelekatan", "energi"),
                priority = 50,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_permasalahan_hidup_simpul_eksistensial",
                tag = "Kerangka Analisis - Permasalahan Hidup & Simpul Eksistensial",
                core = "Kerangka ini mengikuti rantai tiga langkah: Keinginan Inti (apa yang sebenarnya paling dituju), Respon yang Diterima (bagaimana dunia luar cenderung merespons saat seseorang menuju keinginannya), dan Respon Diri (bagaimana ia sendiri akhirnya bereaksi berulang sebagai akibat dari respons yang diterima -- inilah pola yang berulang). Kalau Keinginan Inti dan Respon yang Diterima tampak berlawanan arah, kerangka ini TIDAK memutuskan salah satu sebagai yang benar -- ia mencari kondisi pemisah: kepada siapa, dalam keadaan apa, sisi luar atau sisi dalam. Kerangka yang sama juga dipakai sebagai sub-langkah di bagian lain kapan pun ditemukan dua data yang berlawanan arah.",
                meta = "Rantai Keinginan Inti -> Respon Diterima -> Respon Diri, dengan kondisi pemisah saat data berlawanan",
                ctxTags = listOf("metodologi", "kerangka analisis", "permasalahan hidup", "pola berulang"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_pesona_musim_pikat",
                tag = "Kerangka Analisis - Pesona & Musim Pikat",
                core = "Kerangka ini murni turunan dari data siklus waktu kelahiran, bukan kerangka psikologi baku seperti kerangka lainnya. Kalau data siklus keberuntungan tidak tersedia untuk seseorang, seluruh bagian ini dibiarkan kosong -- kapan momen daya tariknya sedang aktif tidak pernah ditebak tanpa dasar data. Bagian kesan pertama di kerangka ini SENGAJA dibedakan dari watak sebenarnya (dibahas di kerangka Dinamika Karakter Batin) -- yang tampak di permukaan boleh berbeda dari yang dijalani sehari-hari.",
                meta = "Turunan data siklus waktu -- daya tarik dasar, musim aktif, kesan pertama",
                ctxTags = listOf("metodologi", "kerangka analisis", "pesona", "daya tarik"),
                priority = 45,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_corak_nilai_pertukaran",
                tag = "Kerangka Analisis - Corak Nilai & Pertukaran",
                core = "Kerangka ini menggabungkan dua ilmu: titik minimal seseorang sebelum memilih berjalan pergi dari sebuah kesepakatan (dari ilmu negosiasi), dan rasio untung-rugi dalam sebuah pertukaran (dari teori pertukaran sosial). Hasilnya adalah gambaran corak seseorang bertukar nilai dengan pihak lain, serta titik di mana ia berani bersikap tegas atau memilih mundur -- bukan sekadar penilaian 'pandai tawar-menawar' yang umum.",
                meta = "Titik minimal sebelum pergi (negosiasi) + rasio untung-rugi (pertukaran sosial)",
                ctxTags = listOf("metodologi", "kerangka analisis", "nilai", "negosiasi", "pertukaran"),
                priority = 45,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_karakter_inti",
                tag = "Kerangka Analisis - Karakter Inti",
                core = "Kerangka ini berangkat dari prinsip bahwa keseluruhan bisa bermakna sesuatu yang tidak muncul hanya dari menjumlahkan bagian-bagiannya. Karena itu, kesimpulan karakter inti SELALU dikerjakan sebagai langkah terpisah, sesudah seluruh kerangka lain selesai -- dengan menyusun dulu sisa data yang belum terpakai di kerangka mana pun, lalu mencari satu benang pengikat yang menyatukan sisa itu menjadi satu pemahaman tentang cara seseorang bergerak di dunia. Kalau sisa datanya tidak cukup untuk membentuk benang yang berarti, kerangka ini sah menghasilkan kesimpulan kosong -- bukan dipaksakan jadi ringkasan ulang dari kerangka lain.",
                meta = "Benang pengikat dari sisa data yang belum terpakai di kerangka lain manapun",
                ctxTags = listOf("metodologi", "kerangka analisis", "karakter inti"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_corak_kerja_tempo_kelompok",
                tag = "Kerangka Analisis - Corak Kerja & Tempo Kelompok",
                core = "Kerangka ini memetakan dua sumbu perilaku kerja: Tempo (dari tenang mengalir hingga cepat mendesak) dan Fokus (dari menjaga keharmonisan orang hingga menuntaskan hasil kerja). Posisi di kedua sumbu itu digabung jadi gambaran cara seseorang berkontribusi dalam kerja sama pada kondisi wajar -- lalu dibandingkan dengan bagaimana tempo dan fokus itu BERUBAH saat berada di bawah tekanan tenggat atau pengawasan ketat. Kalau datanya tidak menunjukkan perubahan berarti, itu juga kesimpulan yang sah: polanya relatif stabil di bawah tekanan. Untuk pembacaan dua orang, kerangka ini juga jadi bahan pendukung memahami bentuk gesekan kerja yang spesifik antara keduanya.",
                meta = "Dua sumbu Tempo & Fokus -- pola kerja wajar vs pola di bawah tekanan",
                ctxTags = listOf("metodologi", "kerangka analisis", "corak kerja", "tempo", "fokus"),
                priority = 45,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_risiko_ongkos_nyata",
                tag = "Kerangka Analisis - Risiko & Ongkos Nyata",
                core = "Kerangka ini tidak mencari pola baru, melainkan menerjemahkan pola yang sudah ditemukan di kerangka Dinamika Karakter Batin dan Permasalahan Hidup menjadi konsekuensi nyata lewat rantai tiga jenjang: mekanisme yang sudah berulang, ongkos nyata kalau mekanisme itu terus dibiarkan, dan syarat konkret yang bisa menghentikannya. Setiap kesimpulan risiko WAJIB disertai penghentinya -- tanpa jalan keluar yang konkret, kesimpulan risiko tidak dituliskan sama sekali.",
                meta = "Rantai tiga jenjang: mekanisme berulang -> ongkos nyata -> syarat penghenti",
                ctxTags = listOf("metodologi", "kerangka analisis", "risiko", "ongkos"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_kapasitas_latihan",
                tag = "Kerangka Analisis - Kapasitas & Latihan",
                core = "Kerangka ini memakai prinsip latihan sengaja (deliberate practice): kapasitas yang belum diasah bukan kekurangan permanen, melainkan sesuatu yang bisa dibangun lewat tangga latihan bertahap -- pendek, menengah, panjang -- dengan tanda yang bisa diamati di tiap anak tangga, bukan sekadar anjuran 'berusaha lebih keras'. Kerangka ini juga mengenali tanda paling awal saat proses latihan mulai mundur atau berhenti, diambil dari pola yang sudah ditemukan di kerangka-kerangka sebelumnya -- ditulis sebagai tanda dini untuk diwaspadai, bukan sebagai tuduhan atau vonis kegagalan.",
                meta = "Latihan sengaja bertahap + tanda paling awal saat proses mulai mundur",
                ctxTags = listOf("metodologi", "kerangka analisis", "kapasitas", "latihan"),
                priority = 50,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_dua_kutub",
                tag = "Kerangka Analisis - Dua Kutub",
                core = "Kerangka ini mengangkat kontradiksi internal yang genuinely ada dalam satu orang yang sama -- dua kecenderungan yang saling bertolak, keduanya benar pada kondisinya masing-masing, bukan tanda orang itu plin-plan atau kesalahan data. Tidak semua orang punya kontradiksi semacam ini di datanya, dan itu wajar. Kalau ditemukan, kerangka ini WAJIB menyertakan kondisi pemisah -- kapan kutub yang satu cenderung muncul, dan kapan kutub yang lain -- dilarang sekadar menyandingkan dua sifat berlawanan tanpa konteks kapan masing-masing berlaku.",
                meta = "Kontradiksi internal genuinely ada -- dua kutub berlawanan, wajib disertai kondisi pemisah",
                ctxTags = listOf("metodologi", "kerangka analisis", "dua kutub", "kontradiksi"),
                priority = 45,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "kerangka_watak_keseharian",
                tag = "Kerangka Analisis - Watak Keseharian",
                core = "Kerangka ini membedakan sifat yang tampak dalam interaksi sehari-hari/perjumpaan singkat (permukaan) dari sifat yang baru terlihat setelah dekat atau lama mengenal seseorang (tersimpan) -- keduanya berasal dari sumber yang sama tapi menjawab pertanyaan berbeda: yang satu soal APA yang tampak, bukan soal KAPAN pertahanan runtuh (itu ranah kerangka Dinamika Karakter Batin). Kerangka ini juga mengangkat satu pola pemicu-reda yang genuinely berulang: sisi yang menyalakan dan sisi yang meredakan, ditulis selalu sebagai dua sisi sekaligus lengkap dengan kondisi pemisahnya -- tidak pernah memilih satu sisi dan membuang sisi lainnya.",
                meta = "Watak permukaan vs watak tersimpan, plus pola pemicu-reda dua sisi",
                ctxTags = listOf("metodologi", "kerangka analisis", "watak keseharian"),
                priority = 45,
                active = true
            )
        )

        // Susulan 2026-09-03 (lanjutan) -- "lengkapi lagi tentang knowledge untuk data
        // sekunder, metodenya, variabel yg dipakai, cara bandingin dll." 5 entri
        // tambahan: bagaimana kekuatan bukti dinilai, dua uji penyeimbang tiap
        // kalimat, metode PEMBANDING saat data berlawanan arah, struktur
        // variabel/facet, dan prinsip kesetiaan kerangka -- semua dari bagian
        // "PRINSIP DASAR"/"GERBANG KEKUATAN BUKTI"/"UJI NASIB MUTLAK"/"UJI
        // KEKHUSUSAN"/"DAFTAR VARIABEL" di MASTER_SYSTEM_PROMPT_TAHAP2, ditulis
        // ulang di level konsep, sama disiplin sanitasi seperti 13 entri di atas.

        list.add(
            KnowledgeUnit(
                unitId = "metodologi_gerbang_kekuatan_bukti",
                tag = "Metodologi - Gerbang Kekuatan Bukti",
                core = "Sebelum menuliskan satu kesimpulan pun, Penalar Batin memeriksa dulu seberapa kuat buktinya. Data pendukung yang wajib untuk suatu kesimpulan dikumpulkan dulu: kalau semuanya tersedia, buktinya PENUH; kalau cuma sebagian, buktinya SEBAGIAN; kalau tidak ada sama sekali, kesimpulan itu dibiarkan kosong dan dicatat sebagai kekosongan data, bukan ditambal tebakan. Langkah berikutnya memeriksa apakah data-data itu SEARAH atau justru BERLAWANAN arah. Searah dengan bukti penuh ditulis tegas (bukti kuat); searah tapi cuma sebagian ditulis berkondisi memakai kata seperti 'cenderung'/'biasanya' (bukti sedang); kalau berlawanan arah, dijalankan metode perbandingan khusus (lihat kerangka Permasalahan Hidup & Simpul Eksistensial) dan hasilnya wajib disertai kondisi pemisah, bukan memilih satu sisi begitu saja.",
                meta = "Empat langkah menimbang bukti sebelum menulis: kumpulkan, nilai kelengkapan, cek arah, baru simpulkan",
                ctxTags = listOf("metodologi", "kekuatan bukti", "evaluasi data"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "metodologi_uji_nasib_mutlak_kekhususan",
                tag = "Metodologi - Dua Uji Penyeimbang Setiap Kalimat",
                core = "Setiap kalimat kesimpulan wajib lolos dua uji yang saling menyeimbangkan, bukan salah satu saja. Uji pertama menahan klaim yang terlalu pasti: kalimat yang menyiratkan kepastian tanpa syarat ('selalu', 'pasti', 'tidak pernah') wajib ditulis ulang jadi kecenderungan berkondisi, kecuali memang ada data lain yang benar-benar mendukung kepastian itu -- dan topik berat seperti renggangnya hubungan, berpisah, penghasilan seret, atau usaha merugi BOLEH disinggung asal berbentuk kecenderungan berkondisi yang disertai mekanisme dan penghentinya -- menghindarinya sama sekali justru membuat naskah kosong; yang tetap tidak pernah disinggung hanyalah kematian, penyakit tertentu, diagnosis medis maupun kejiwaan, dan ramalan kehamilan. Uji kedua justru menarik ke arah sebaliknya: kesimpulan yang aman tapi cocok dipasang ke siapa saja dianggap GAGAL, bukan berhasil. Kalau sebuah kalimat, seandainya dipasang pada orang lain yang datanya sama sekali berbeda, masih terasa pas -- kalimat itu belum benar-benar memakai data orang ini, dan wajib ditulis ulang lebih spesifik. Kedua uji ini wajib dipenuhi sekaligus, bukan salah satu mengalahkan yang lain.",
                meta = "Uji kehati-hatian klaim + uji kekhususan -- dua penyeimbang wajib sekaligus",
                ctxTags = listOf("metodologi", "uji kalimat", "spesifisitas", "kehati-hatian"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "metodologi_metode_keinginan_respon",
                tag = "Metodologi - Cara Membandingkan Data yang Berlawanan Arah",
                core = "Saat dua sumber data yang seharusnya saling mendukung ternyata menunjuk arah berlawanan, Penalar Batin tidak pernah asal memilih salah satu sebagai yang benar dan membuang yang lain. Metode perbandingannya mengikuti tiga langkah: pertama, kenali Keinginan Inti -- apa yang sebenarnya paling dituju seseorang, dari data yang condong ke arah dorongan/kekuatan. Kedua, kenali Respon yang Diterima -- bagaimana dunia luar atau orang lain CENDERUNG merespons saat ia menuju keinginan itu, dari data yang condong ke arah hambatan/pantangan. Ketiga, simpulkan Respon Diri -- bagaimana ia sendiri akhirnya bereaksi berulang sebagai akibat dari respons yang diterima itu; inilah pola yang berulang dalam dirinya. Kalau Keinginan Inti dan Respon yang Diterima memang berlawanan arah, metode ini tidak memutuskan salah satu benar -- ia mencari kondisi pemisah: kepada siapa, dalam keadaan apa, sisi luar atau sisi dalam yang berlaku. Metode yang sama dipakai lagi sebagai langkah sisipan di bagian lain, kapan pun ditemukan dua data yang berlawanan arah.",
                meta = "Tiga langkah: Keinginan Inti -> Respon Diterima -> Respon Diri, dengan kondisi pemisah saat berlawanan",
                ctxTags = listOf("metodologi", "perbandingan data", "data berlawanan", "kondisi pemisah"),
                priority = 55,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "metodologi_struktur_variabel_facet",
                tag = "Metodologi - Struktur Data: Variabel dan Facet",
                core = "Setiap fakta mentah dalam Data Primer disusun sebagai sebuah variabel yang membawa beberapa sisi (facet): sisi positif, sisi negatif, aturan/kondisi pemicu, arah yang menguntungkan, dan arah yang rawan. Sebagian variabel juga membawa penanda 'berselisih' -- tanda bahwa sisi positif dan sisi negatifnya sama-sama memuat kesimpulan serupa dari dua sumber berbeda, bukan kesalahan yang boleh diabaikan, melainkan sinyal untuk menuliskannya sebagai dua sisi sekaligus dengan kondisi pemisah. Tiap kesimpulan Data Sekunder ditugaskan facet WAJIB (harus tersedia untuk kesimpulan itu ditulis) dan facet PENDUKUNG (tambahan, boleh tidak ada). Ada juga dua bentuk variabel yang berbeda dari pola umum ini: satu berbentuk daftar sifat yang masing-masing disertai angka berapa sumber independen yang sama-sama menunjuknya (makin banyak sumber, makin kuat buktinya), dan satu lagi berbentuk sepasang kecenderungan yang saling bertolak dalam diri orang yang sama, lengkap dengan kondisi kapan tiap sisi cenderung muncul.",
                meta = "Variabel membawa facet (positif/negatif/aturan/arah), sebagian wajib sebagian pendukung",
                ctxTags = listOf("metodologi", "struktur data", "variabel", "facet"),
                priority = 50,
                active = true
            )
        )

        list.add(
            KnowledgeUnit(
                unitId = "metodologi_prinsip_kesetiaan_kerangka",
                tag = "Metodologi - Kesetiaan pada Kerangka Analisis",
                core = "Tiap kerangka analisis punya dasar metodenya sendiri, dan kesetiaan padanya berlaku di dua tahap, bukan cuma satu. Tahap pertama adalah proses menyimpulkan: langkah bernalarnya wajib mengikuti kerangka itu, bukan menebak bebas. Tahap kedua, yang sering terlewat, adalah proses MENULISKAN kalimat akhirnya -- kalimat itu wajib TERASA lahir dari cara berpikir kerangka tersebut, bukan kalimat umum yang kebetulan ditempatkan di sana. Ada satu uji sederhana untuk memeriksa ini sebelum kalimat dianggap selesai: seandainya nama kerangkanya ditukar dengan kerangka lain yang sama sekali berbeda, apakah kalimat itu masih masuk akal dipakai di sana? Kalau jawabannya ya, berarti kalimat itu masih terlalu generik dan belum benar-benar mencerminkan logika kerangka aslinya -- wajib ditulis ulang supaya spesifik ke kerangka yang sedang dipakai.",
                meta = "Kesetiaan kerangka berlaku dua tahap: cara menyimpulkan DAN cara menuliskan kalimat akhir",
                ctxTags = listOf("metodologi", "kesetiaan kerangka", "gaya penulisan"),
                priority = 50,
                active = true
            )
        )

        return list
    }
}
