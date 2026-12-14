package com.example.kelyra.data.i18n

import com.example.kelyra.data.model.LanguageOption
import com.example.kelyra.data.model.Mission

object KelyraStrings {

    val supportedLanguages: List<LanguageOption> = listOf(
        LanguageOption(
            code = "id",
            name = "Bahasa Indonesia",
            nativeName = "Bahasa Indonesia",
            flag = "🇮🇩",
            subtitle = "Indonesia (Bawaan / Default)",
            isDefault = true
        ),
        LanguageOption(
            code = "en",
            name = "English",
            nativeName = "English",
            flag = "🇬🇧",
            subtitle = "International / Global",
            isDefault = false
        ),
        LanguageOption(
            code = "zh",
            name = "Chinese",
            nativeName = "中文 (简体)",
            flag = "🇨🇳",
            subtitle = "中国 (China)",
            isDefault = false
        ),
        LanguageOption(
            code = "hi",
            name = "Hindi",
            nativeName = "हिन्दी",
            flag = "🇮🇳",
            subtitle = "भारत (India)",
            isDefault = false
        )
    )

    fun getLanguageOption(code: String): LanguageOption {
        return supportedLanguages.find { it.code.equals(code, ignoreCase = true) }
            ?: supportedLanguages.first()
    }

    fun t(key: String, lang: String = "id"): String {
        val normalizedLang = when (lang.lowercase().take(2)) {
            "zh", "cn" -> "zh"
            // "in" SENGAJA tidak di sini. Itu kode ISO warisan untuk bahasa
            // INDONESIA (yang dikembalikan Locale("id").language di Android),
            // bukan singkatan Hindi -- dulu dipetakan ke "hi" sehingga pengguna
            // Indonesia yang masuk lewat kode warisan akan melihat antarmuka
            // Hindi. Sekarang jatuh ke cabang `else` yang memang "id".
            "hi" -> "hi"
            "en" -> "en"
            else -> "id"
        }

        return when (key) {
            "app_title" -> "Kelyra"
            "home" -> when (normalizedLang) {
                "zh" -> "首页"
                "hi" -> "होम"
                "en" -> "Home"
                else -> "Beranda"
            }
            "tagline" -> when (normalizedLang) {
                "zh" -> "你的专属心灵占卜师"
                "hi" -> "आपका निजी भाग्य वक्ता"
                "en" -> "your private fortune teller"
                else -> "peramal pribadimu"
            }
            "hello" -> when (normalizedLang) {
                "zh" -> "欢迎，求知者。你想拜访哪位占卜大师？"
                "hi" -> "स्वागत है, साधक। आप किस ज्ञानी से मिलना चाहेंगे?"
                "en" -> "Welcome, seeker. Which paranormal shall you meet?"
                else -> "Halo, sang penanya. Siapa paranormal yang mau kamu temui?"
            }
            "select_dukun" -> when (normalizedLang) {
                "zh" -> "点击大师卡片开启你的专属占卜仪式"
                "hi" -> "अपना पठन शुरू करने के लिए किसी ज्ञानी को स्पर्श करें"
                "en" -> "Tap a paranormal to begin your reading"
                else -> "Ketuk salah satu paranormal untuk mulai bacaan"
            }
            "dashboard_language_menu" -> when (normalizedLang) {
                "zh" -> "语言设置 (Language)"
                "hi" -> "भाषा सेटिंग्स (Language)"
                "en" -> "Language Settings"
                else -> "Pengaturan Bahasa"
            }
            "dashboard_language_desc" -> when (normalizedLang) {
                "zh" -> "选择占卜分析、灵视预言及大师对话的首选语言。"
                "hi" -> "पठन, दृष्टियों और ज्ञानी संवाद के लिए अपनी मुख्य भाषा चुनें।"
                "en" -> "Select primary language for all readings, visions, and conversations."
                else -> "Pilih bahasa utama untuk seluruh bacaan, wangsit, dan percakapan paranormal."
            }
            "default_badge" -> when (normalizedLang) {
                "zh" -> "默认"
                "hi" -> "डिफ़ॉल्ट"
                "en" -> "Default"
                else -> "Bawaan"
            }
            "change_language" -> when (normalizedLang) {
                "zh" -> "切换语言"
                "hi" -> "भाषा बदलें"
                "en" -> "Change Language"
                else -> "Ubah Bahasa"
            }
            "select_language_title" -> when (normalizedLang) {
                "zh" -> "选择圣殿语言"
                "hi" -> "पसंदीदा भाषा चुनें"
                "en" -> "Select Sanctuary Language"
                else -> "Pilih Bahasa Pengantar"
            }
            "login" -> when (normalizedLang) {
                "zh" -> "进入圣殿"
                "hi" -> "आश्रम में प्रवेश करें"
                "en" -> "Enter the Padepokan"
                else -> "Masuk Padepokan"
            }
            "register" -> when (normalizedLang) {
                "zh" -> "登记名册"
                "hi" -> "नाम दर्ज करें"
                "en" -> "Sign the Scroll"
                else -> "Daftarkan Diri"
            }
            "email" -> when (normalizedLang) {
                "zh" -> "电子邮箱"
                "hi" -> "ईमेल पता"
                "en" -> "Email"
                else -> "Email"
            }
            "password" -> when (normalizedLang) {
                "zh" -> "密语密码"
                "hi" -> "गुप्त कूट"
                "en" -> "Passphrase"
                else -> "Kata sandi"
            }
            // Susulan 2026-09-04 -- form pendaftaran sebelumnya cuma punya
            // satu kolom kata sandi, tanpa konfirmasi (bukan standar form
            // pendaftaran mana pun) -- ditambahkan bersama kunci galat
            // ketidakcocokannya.
            "confirm_password" -> when (normalizedLang) {
                "zh" -> "确认密语密码"
                "hi" -> "गुप्त कूट की पुष्टि करें"
                "en" -> "Confirm Passphrase"
                else -> "Konfirmasi Kata Sandi"
            }
            "password_mismatch" -> when (normalizedLang) {
                "zh" -> "两次输入的密语密码不一致。"
                "hi" -> "दोनों गुप्त कूट मेल नहीं खाते।"
                "en" -> "Passphrases don't match."
                else -> "Kata sandi dan konfirmasinya belum sama."
            }
            "password_too_short" -> when (normalizedLang) {
                "zh" -> "密语密码至少需要 4 个字符。"
                "hi" -> "गुप्त कूट कम से कम 4 अक्षर का होना चाहिए।"
                "en" -> "Passphrase must be at least 4 characters."
                else -> "Kata sandi minimal 4 karakter."
            }
            // Susulan 2026-09-13 -- contentDescription tombol mata di field kata
            // sandi. Sengaja dipisah show/hide (bukan satu kunci "toggle_password")
            // supaya pembaca layar mengumumkan AKSI yang akan terjadi kalau
            // ditekan, bukan cuma nama tombol -- itu yang diminta panduan
            // accessible-name untuk ikon di dalam kontrol interaktif.
            "show_password" -> when (normalizedLang) {
                "zh" -> "显示密码"
                "hi" -> "पासवर्ड दिखाएं"
                "en" -> "Show password"
                else -> "Tampilkan kata sandi"
            }
            "hide_password" -> when (normalizedLang) {
                "zh" -> "隐藏密码"
                "hi" -> "पासवर्ड छिपाएं"
                "en" -> "Hide password"
                else -> "Sembunyikan kata sandi"
            }
            "name" -> when (normalizedLang) {
                "zh" -> "称呼昵称"
                "hi" -> "पुकारने का नाम"
                "en" -> "Name"
                else -> "Nama panggilan"
            }
            "no_account" -> when (normalizedLang) {
                "zh" -> "尚未在名册中登记？"
                "hi" -> "क्या आपका नाम अभी दर्ज नहीं है?"
                "en" -> "Not yet in the scroll?"
                else -> "Belum tercatat di padepokan?"
            }
            "has_account" -> when (normalizedLang) {
                "zh" -> "已有通行印记？"
                "hi" -> "क्या आप पहले से दर्ज हैं?"
                "en" -> "Already inside?"
                else -> "Sudah tercatat?"
            }
            "agreement_title" -> when (normalizedLang) {
                "zh" -> "圣火前的神圣契约"
                "hi" -> "पवित्र अग्नि के समक्ष वचन"
                "en" -> "Agreement at the hearth"
                else -> "Perjanjian di depan tungku"
            }
            "agree_roleplay" -> when (normalizedLang) {
                "zh" -> "我明白 Kelyra 是一款角色扮演体验。所有解读均来自虚构大师，非真实评估。"
                "hi" -> "मैं समझता हूँ कि केलिरा एक रहस्यमय भूमिका-अभिनय अनुभव है। सभी पठन काल्पनिक हैं।"
                "en" -> "I understand Kelyra is a paranormal role-play experience. All readings are voiced by paranormal characters, not real assessments."
                else -> "Aku paham Kelyra adalah permainan peran paranormal. Semua bacaan disampaikan oleh karakter paranormal, bukan asesmen sungguhan."
            }
            "agree_entertainment" -> when (normalizedLang) {
                "zh" -> "解读结果仅供娱乐与自我反思，不构成医学、心理诊断或专业建议。"
                "hi" -> "पठन केवल मनोरंजन और आत्म-चिंतन के लिए हैं, कोई चिकित्सीय या पेशेवर सलाह नहीं।"
                "en" -> "Readings are for entertainment & self-reflection only, not medical, psychological, or professional advice."
                else -> "Hasil bacaan hanya untuk hiburan & refleksi diri, bukan diagnosis medis, psikologis, atau nasihat profesional."
            }
            "agree_privacy" -> when (normalizedLang) {
                "zh" -> "我同意出生日期在本地安全处理，并依照隐私规则妥善保存。"
                "hi" -> "मैं सहमत हूँ कि मेरी जन्मतिथि स्थानीय रूप से सुरक्षित रूप से संसाधित की जाए।"
                "en" -> "I agree my birth date is processed locally and stored safely per padepokan policy."
                else -> "Aku setuju tanggal lahir dan datanya diolah lokal & disimpan aman sesuai kebijakan padepokan."
            }
            "agree_age" -> when (normalizedLang) {
                "zh" -> "我已年满17岁。"
                "hi" -> "मेरी आयु 17 वर्ष या उससे अधिक है।"
                "en" -> "I am 17 or older."
                else -> "Aku berusia 17 tahun atau lebih."
            }
            "accept_all" -> when (normalizedLang) {
                "zh" -> "我同意以上所有条款"
                "hi" -> "मैं उपरोक्त सभी स्वीकार करता हूँ"
                "en" -> "I accept all above"
                else -> "Aku setujui semua di atas"
            }
            "back" -> when (normalizedLang) {
                "zh" -> "返回"
                "hi" -> "वापस"
                "en" -> "Back"
                else -> "Kembali"
            }
            "birth_label" -> when (normalizedLang) {
                "zh" -> "你的出生日期"
                "hi" -> "आपकी जन्म तिथि"
                "en" -> "Your birth date"
                else -> "Tanggal lahirmu"
            }
            "birth_time_label" -> when (normalizedLang) {
                "zh" -> "出生时间（选填）"
                "hi" -> "जन्म समय (वैकल्पिक)"
                "en" -> "Birth time (Optional)"
                "jv" -> "Tabuh lair (Manawi mangertos)"
                "su" -> "Tabuh gumelar (Upami terang)"
                else -> "Jam lahir (Tidak wajib / Opsional)"
            }
            "birth_time_hint" -> when (normalizedLang) {
                "zh" -> "非必填。仅在您知道确切出生时间时填写，用于精确定位星轨。"
                "hi" -> "वैकल्पिक। केवल तभी भरें जब आपको अपना सटीक जन्म समय पता हो।"
                "en" -> "Optional. Only fill in if you know your exact birth hour for cosmic fine-tuning."
                "jv" -> "Mboten kedah dipunisi. Namung manawi panjenengan mangertos tabuh lair."
                "su" -> "Teu kedah dieusian. Ngan upami anjeun terang tabuh gumelar pasti."
                else -> "Tidak wajib diisi. Hanya diisi jika kamu mengetahui jam lahir pastimu untuk penajaman wanci sukma."
            }
            "target_birth_label" -> when (normalizedLang) {
                "zh" -> "对方的出生日期"
                "hi" -> "उनकी जन्म तिथि"
                "en" -> "Their birth date"
                else -> "Tanggal lahir dia"
            }
            "gender_label" -> when (normalizedLang) {
                "zh" -> "性别"
                "hi" -> "लिंग (Gender)"
                "en" -> "Gender"
                else -> "Jenis Kelamin"
            }
            "begin_ritual" -> when (normalizedLang) {
                "zh" -> "启动占卜仪式"
                "hi" -> "अनुष्ठान आरंभ करें"
                "en" -> "Light the Ritual"
                else -> "Nyalakan Ritual"
            }
            "privacy_note" -> when (normalizedLang) {
                "zh" -> "出生日期在本地加密转为星轨印记，原始数据绝不外泄。"
                "hi" -> "आपकी जन्म तिथि केवल स्थानीय रूप से सांकेतिक रूप में सुरक्षित रहती है।"
                "en" -> "Your birth date becomes a celestial sigil on your device. The raw date remains secure."
                else -> "Tanggal lahirmu diubah jadi sandi batin di perangkat. Angka mentahnya tak pernah bocor."
            }
            "think" -> when (normalizedLang) {
                "zh" -> "思维心智模式"
                "hi" -> "आपकी विचार प्रक्रिया"
                "en" -> "How You Think"
                else -> "Cara Pikirmu"
            }
            "interact" -> when (normalizedLang) {
                "zh" -> "人际共鸣方式"
                "hi" -> "आपका जुड़ाव का तरीका"
                "en" -> "How You Connect"
                else -> "Cara Kamu Terhubung"
            }
            "strengths" -> when (normalizedLang) {
                "zh" -> "内在潜能与优势"
                "hi" -> "आंतरिक शक्तियां"
                "en" -> "Inner Strengths"
                else -> "Kekuatan Batinmu"
            }
            "risks" -> when (normalizedLang) {
                "zh" -> "需警惕的心性盲区"
                "hi" -> "सावधानियां"
                "en" -> "Watch-outs"
                else -> "Yang Perlu Diwaspadai"
            }
            "special" -> when (normalizedLang) {
                "zh" -> "专属灵视箴言"
                "hi" -> "विशेष दृष्टि"
                "en" -> "Special Vision"
                else -> "Wangsit Khusus"
            }
            "actions" -> when (normalizedLang) {
                "zh" -> "实用行动建议"
                "hi" -> "व्यावहारिक कदम"
                "en" -> "Practical Steps"
                else -> "Laku Praktis"
            }
            "conclusion" -> when (normalizedLang) {
                "zh" -> "大师结语印证"
                "hi" -> "ज्ञानी का निष्कर्ष"
                "en" -> "Closing Words"
                else -> "Penutup Sang Paranormal"
            }
            "question" -> when (normalizedLang) {
                "zh" -> "有更具体的问题想要请教吗？（可选）"
                "hi" -> "क्या आपका कोई विशिष्ट प्रश्न है? (वैकल्पिक)"
                "en" -> "Any specific question? (optional)"
                else -> "Ada yang mau ditanyakan lebih spesifik? (opsional)"
            }
            "question_placeholder" -> when (normalizedLang) {
                "zh" -> "例如：我该如何与他/她开启第一次对话？"
                "hi" -> "उदा: मैं उनसे बातचीत कैसे शुरू करूँ?"
                "en" -> "e.g. how do I start a conversation with them?"
                else -> "Contoh: gimana cara mulai obrolan sama dia?"
            }
            "mantra_footer" -> when (normalizedLang) {
                "zh" -> "平心静气，大师正在凝神推演..."
                "hi" -> "गहरी सांस लें, ज्ञानी आपकी ऊर्जा पढ़ रहे हैं..."
                "en" -> "Breathe softly — the paranormal is listening..."
                else -> "Tenangkan napas, sang paranormal sedang membaca..."
            }
            // Susulan 2026-09-04 -- muncul HANYA setelah siklus mantra pertama
            // terlewati (proses lebih lama dari biasanya, lihat MysticalLoadingOverlay
            // & MainViewModel.startRitual()) -- meyakinkan bahwa app masih bekerja,
            // bukan macet, karena naskah yang ditulis memang panjang.
            "mantra_still_working" -> when (normalizedLang) {
                "zh" -> "你的命盘特别丰富，多花一点时间才能写得透彻..."
                "hi" -> "आपकी कुंडली विशेष रूप से गहरी है, इसे पूरी तरह लिखने में थोड़ा और समय लग रहा है..."
                "en" -> "Your reading runs unusually deep — it's taking a little longer to write in full..."
                else -> "Bacaanmu ternyata cukup dalam, butuh sedikit waktu lagi untuk dituliskan tuntas..."
            }
            "wallet" -> when (normalizedLang) {
                "zh" -> "灵石钱囊"
                "hi" -> "दृष्टि बटुआ"
                "en" -> "Vision Wallet"
                else -> "Dompet Wangsit"
            }
            "profile" -> when (normalizedLang) {
                "zh" -> "个人档案"
                "hi" -> "प्रोफ़ाइल"
                "en" -> "Profile"
                else -> "Profil"
            }
            "language" -> when (normalizedLang) {
                "zh" -> "语言选择"
                "hi" -> "भाषा"
                "en" -> "Language"
                else -> "Bahasa"
            }
            "tickets" -> when (normalizedLang) {
                "zh" -> "占卜券"
                "hi" -> "टिकट"
                "en" -> "Tickets"
                else -> "Tiket"
            }
            "crystals" -> when (normalizedLang) {
                "zh" -> "灵晶石"
                "hi" -> "क्रिस्टल"
                "en" -> "Crystals"
                else -> "Kristal"
            }
            "packages" -> when (normalizedLang) {
                "zh" -> "充值灵晶"
                "hi" -> "क्रिस्टल रिचार्ज"
                "en" -> "Refill Crystals"
                else -> "Isi Ulang Kristal"
            }
            "missions" -> when (normalizedLang) {
                "zh" -> "日常修行与任务"
                "hi" -> "अनुष्ठान एवं कार्य"
                "en" -> "Rites & Missions"
                else -> "Laku & Misi"
            }
            "history" -> when (normalizedLang) {
                "zh" -> "历史解读档案"
                "hi" -> "पठन इतिहास"
                "en" -> "Reading History"
                else -> "Riwayat Bacaan"
            }
            "no_history" -> when (normalizedLang) {
                "zh" -> "暂无解读记录，去开启一次仪式吧。"
                "hi" -> "अभी तक कोई पठन नहीं है। एक नया शुरू करें।"
                "en" -> "No readings yet. Begin one."
                else -> "Belum ada bacaan. Yuk mulai satu."
            }
            "admin" -> when (normalizedLang) {
                "zh" -> "长老密室"
                "hi" -> "वरिष्ठ कक्ष"
                "en" -> "Elder Room"
                else -> "Ruang Sesepuh"
            }
            "logout" -> when (normalizedLang) {
                "zh" -> "离开圣殿"
                "hi" -> "आश्रम से बाहर निकलें"
                "en" -> "Leave Padepokan"
                else -> "Keluar Padepokan"
            }
            "send" -> when (normalizedLang) {
                "zh" -> "发送"
                "hi" -> "भेजें"
                "en" -> "Send"
                else -> "Kirim"
            }
            "share" -> when (normalizedLang) {
                "zh" -> "分享"
                "hi" -> "साझा करें"
                "en" -> "Share"
                else -> "Bagikan"
            }
            "copied" -> when (normalizedLang) {
                "zh" -> "灵视内容已复制到剪贴板！"
                "hi" -> "दृष्टि क्लिपबोर्ड पर कॉपी हो गई!"
                "en" -> "Vision copied to clipboard!"
                else -> "Wangsit disalin ke papan klip!"
            }
            "year" -> when (normalizedLang) {
                "zh" -> "年份"
                "hi" -> "वर्ष"
                "en" -> "Year"
                else -> "Tahun"
            }
            "month" -> when (normalizedLang) {
                "zh" -> "月份"
                "hi" -> "माह"
                "en" -> "Month"
                else -> "Bulan"
            }
            "day" -> when (normalizedLang) {
                "zh" -> "日期"
                "hi" -> "दिन"
                "en" -> "Day"
                else -> "Hari"
            }
            "or" -> when (normalizedLang) {
                "zh" -> " 或 "
                "hi" -> " या "
                "en" -> " OR "
                else -> " ATAU "
            }
            "continue_google" -> when (normalizedLang) {
                "zh" -> "使用 Google 登录"
                "hi" -> "Google से जारी रखें"
                "en" -> "Continue with Google"
                else -> "Masuk dengan Google"
            }
            "enter_sanctuary" -> when (normalizedLang) {
                "zh" -> "进入圣殿"
                "hi" -> "आश्रम में प्रवेश करें"
                "en" -> "Enter the Sanctuary"
                else -> "Masuk ke Padepokan"
            }
            "register_and_claim" -> when (normalizedLang) {
                "zh" -> "注册并领取免费占卜券"
                "hi" -> "पंजीकरण करें और निःशुल्क टिकट प्राप्त करें"
                "en" -> "Register & Claim Free Tickets"
                else -> "Daftar & Terima Tiket Gratis"
            }
            "instant_wisdom_ball" -> when (normalizedLang) {
                "zh" -> "轻触水晶球获取今日智慧"
                "hi" -> "त्वरित ज्ञान के लिए क्रिस्टल बॉल स्पर्श करें"
                "en" -> "Tap Crystal Ball for Instant Wisdom"
                else -> "Sentuh Bola Kristal untuk Wangsit Instan"
            }
            "today_wisdom" -> when (normalizedLang) {
                "zh" -> "✨ 今日神圣箴言 ✨"
                "hi" -> "✨ आज का दिव्य ज्ञान ✨"
                "en" -> "✨ Wisdom of the Day ✨"
                else -> "✨ Wangsit Hari Ini ✨"
            }
            "sanctuary_agreement" -> when (normalizedLang) {
                "zh" -> "圣殿契约与条款："
                "hi" -> "आश्रम की शर्तें और समझौता:"
                "en" -> "Sanctuary Terms & Agreement:"
                else -> "Persetujuan Spiritual Padepokan:"
            }
            "weekly_event" -> when (normalizedLang) {
                "zh" -> "本周特惠活动"
                "hi" -> "साप्ताहिक विशेष आयोजन"
                "en" -> "WEEKLY SPECIAL EVENT"
                else -> "EVENT MINGGUAN SPESIAL"
            }
            "login_or_signup" -> when (normalizedLang) {
                "zh" -> "登录 / 注册"
                "hi" -> "लॉगिन / साइन अप"
                "en" -> "Login / Sign Up"
                else -> "Masuk / Daftar Akun"
            }
            "start_spiritual_journey" -> when (normalizedLang) {
                "zh" -> "开启心灵之旅"
                "hi" -> "आध्यात्मिक यात्रा शुरू करें"
                "en" -> "Begin Spiritual Journey"
                else -> "Mulai Perjalanan Spiritual"
            }
            "back_to_front" -> when (normalizedLang) {
                "zh" -> "返回介绍页"
                "hi" -> "परिचय पृष्ठ पर वापस जाएं"
                "en" -> "Back to Overview"
                else -> "Kembali ke Beranda"
            }
            "auth_header_desc" -> when (normalizedLang) {
                "zh" -> "登录以保存您的灵性星盘与占卜记录"
                "hi" -> "अपनी आध्यात्मिक कुंडली और भविष्यवाणियों को सुरक्षित रखने के लिए लॉगिन करें"
                "en" -> "Sign in to preserve your readings, fortune tickets & destiny charts"
                else -> "Masuk untuk menyimpan riwayat konsultasi, tiket spiritual, dan peta takdir Anda"
            }
            "secure_spiritual_auth" -> when (normalizedLang) {
                "zh" -> "🔒 隐私保护与神圣契约安全保障"
                "hi" -> "🔒 सुरक्षित आध्यात्मिक गोपनीयता एवं एन्क्रिप्शन"
                "en" -> "🔒 Secured Sanctuary & Encrypted Soul Privacy"
                else -> "🔒 Keamanan Terenkripsi & Kerahasiaan Spiritual Terjamin"
            }
            else -> key
        }
    }

    // Dynamic localization for Dukun metadata with fallback support for custom dukuns
    fun getDukunHost(dukunId: String, lang: String, fallback: String = "Sang Paranormal"): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "阿鲁娜婆婆 (Mbah Aruna)"
                "hi" -> "म्बा अरुना (Mbah Aruna)"
                "en" -> "Mbah Aruna"
                else -> "Mbah Aruna"
            }
            "comblang" -> when (l) {
                "zh" -> "宝美奶奶 (Halmeoni Bomi)"
                "hi" -> "हाल्मोनी बोमी (Halmeoni Bomi)"
                "en" -> "Halmeoni Bomi"
                else -> "Halmeoni Bomi"
            }
            "sinyal" -> when (l) {
                "zh" -> "星婆婆 (Obaa Hoshi)"
                "hi" -> "ओबा होशी (Obaa Hoshi)"
                "en" -> "Obaa Hoshi"
                else -> "Obaa Hoshi"
            }
            "tabib" -> when (l) {
                "zh" -> "萨比娅·扎赫拉 (Sabia Zahra)"
                "hi" -> "साबिया ज़हरा (Sabia Zahra)"
                "en" -> "Sabia Zahra"
                else -> "Sabia Zahra"
            }
            "pimpinan" -> when (l) {
                "zh" -> "阿曼齐长老 (Papo Amanzi)"
                "hi" -> "पापो अमंज़ी (Papo Amanzi)"
                "en" -> "Papo Amanzi"
                else -> "Papo Amanzi"
            }
            "saudagar" -> when (l) {
                "zh" -> "天狼星纳纳 (Nanna Sirius)"
                "hi" -> "नान्ना सिरियस (Nanna Sirius)"
                "en" -> "Nanna Sirius"
                else -> "Nanna Sirius"
            }
            "empu" -> when (l) {
                "zh" -> "连宗师 (Master Lian)"
                "hi" -> "मास्टर लियान (Master Lian)"
                "en" -> "Master Lian"
                else -> "Master Lian"
            }
            else -> fallback
        }
    }

    fun getDukunTitle(dukunId: String, lang: String, fallback: String = "Sesepuh"): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "心镜破晓引路人"
                "hi" -> "आत्मा का दर्पण पाठक"
                "en" -> "Mirror of the Soul Reader"
                else -> "Pembaca Cermin Sukma"
            }
            "comblang" -> when (l) {
                "zh" -> "红线四重织者"
                "hi" -> "चार फलकों का बुनकर"
                "en" -> "Weaver of Four Panels"
                else -> "Perajut Empat Panel"
            }
            "sinyal" -> when (l) {
                "zh" -> "御神签动作与暗号解读者"
                "hi" -> "संकेत और ओमिकुji विश्लेषक"
                "en" -> "Omikuji Oracle & Signal Tracker"
                else -> "Tabib Omikuji & Radar Sinyal"
            }
            "tabib" -> when (l) {
                "zh" -> "创伤愈合与和解织者"
                "hi" -> "सुलह और घाव निवारक"
                "en" -> "Weaver of Healing & Reconciliation"
                else -> "Penenun Luka & Rekonsiliasi"
            }
            "pimpinan" -> when (l) {
                "zh" -> "职场权威与权力译者"
                "hi" -> "अधिकार और सत्ता विश्लेषक"
                "en" -> "Interpreter of Authority Dynamics"
                else -> "Penerjemah Bahasa Kekuasaan"
            }
            "saudagar" -> when (l) {
                "zh" -> "天象罗盘财运指路人"
                "hi" -> "करियर और समृद्धि मार्गदर्शक"
                "en" -> "Navigator of Calling & Wealth"
                else -> "Penunjuk Arah Rezeki & Karier"
            }
            "empu" -> when (l) {
                "zh" -> "合作盟约与玉算盘权衡者"
                "hi" -> "साझेदारी और निष्ठा पारखी"
                "en" -> "Assayer of Alliances & Sovereignty"
                else -> "Penimbang Kemitraan & Aliansi"
            }
            else -> fallback
        }
    }

    fun getDukunTest(dukunId: String, lang: String, fallback: String = "Konsultasi"): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "个人性格与内在盲点解析"
                "hi" -> "व्यक्तिगत स्वभाव व कमजोरियों का विश्लेषण"
                "en" -> "Self-Character & Weakness Analysis"
                else -> "Analisis Karakter & Titik Lemah Diri"
            }
            "comblang" -> when (l) {
                "zh" -> "双人合盘测试与情感指南"
                "hi" -> "जोड़ी अनुकूलता परीक्षण व प्रेम रणनीति"
                "en" -> "Couple Compatibility & Love Strategy"
                else -> "Tes Kecocokan Pasangan & Tips Asmara"
            }
            "sinyal" -> when (l) {
                "zh" -> "心仪对象信号与言行解读"
                "hi" -> "संकेत व व्यवहार डिकोडर"
                "en" -> "Crush Signals & Chat Decoder"
                else -> "Dekode Sinyal & Sikap Gebetan"
            }
            "tabib" -> when (l) {
                "zh" -> "关系冲突化解与和解话术"
                "hi" -> "विवाद समाधान व सुलह संदेश"
                "en" -> "Conflict Resolution & Reconciliation Message"
                else -> "Solusi Konflik & Draf Pesan Baikan"
            }
            "pimpinan" -> when (l) {
                "zh" -> "上级应对策略与职场进阶"
                "hi" -> "अधिकारी प्रबंधन व करियर रणनीति"
                "en" -> "Boss Navigation & Career Strategy"
                else -> "Strategi Hadapi Atasan & Karier"
            }
            "saudagar" -> when (l) {
                "zh" -> "财运方向与契合职业图谱"
                "hi" -> "धन दिशा व अनुकूल करियर नक्शा"
                "en" -> "Wealth Direction & Career Fit Map"
                else -> "Peta Arah Rezeki & Karier Cocok"
            }
            "empu" -> when (l) {
                "zh" -> "商业合伙评估与权责划分"
                "hi" -> "व्यापार साझेदारी व भूमिका विभाजन"
                "en" -> "Business Partnership & Role Alignment Test"
                else -> "Uji Kemitraan Bisnis & Pembagian Peran"
            }
            else -> fallback
        }
    }

    fun getDukunGreet(dukunId: String, lang: String, fallback: String = "Duduklah, mari kita buka wangsitnya."): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "坐在炉边吧。不必急于整理仪容或戴上面具；这面古镜能看透你对自己隐瞒的真相。深呼吸，茉莉热茶已备好。"
                "hi" -> "अंगीठी के पास बैठें। मुखौटा लगाने की जरूरत नहीं है; यह दर्पण वह पढ़ता है जो आप खुद से भी छिपाते हैं।"
                "en" -> "Sit by the hearth. No need to wear a mask; this mirror reads what you conceal even from yourself. Take a breath, jasmine tea is warm."
                else -> "Duduklah di samping tungku. Jangan buru-buru merapikan rambut atau memasang topeng; cermin ini membaca apa yang kamu sembunyikan bahkan dari dirimu sendiri. Tarik napasmu, Mbah sudah siapkan teh melati hangat."
            }
            "comblang" -> when (l) {
                "zh" -> "把你们两个人的生辰拿过来。不要粉饰，奶奶要看你们真实的红线——纠结在哪、脆弱在哪，最重要的是：还能不能织好。"
                "hi" -> "दोनों जन्मतिथियां लाएं। मैं आपका लाल धागा सच के साथ देखूंगी — कहाँ उलझा है और क्या यह संवर सकता है।"
                "en" -> "Bring both birth dates here. No sugarcoating; Halmeoni wants to see your red thread as it is — where it knots and how to mend it."
                else -> "Bawa dua tanggal lahir itu ke hadapanku. Jangan disaring, jangan dibagus-baguskan. Halmeoni mau lihat benang merah kalian apa adanya — kusut di mana, rapuh di mana, dan yang paling penting: masih bisa dirajut atau tidak."
            }
            "sinyal" -> when (l) {
                "zh" -> "端正坐好。不要急着倾诉一切；先让御神签盒感受你带来的波动。有时候，未说出口的话才是最真实的。"
                "hi" -> "सीधे बैठें। जल्दबाजी न करें; ओमिकुजी बॉक्स को पहले आपकी ऊर्जा महसूस करने दें।"
                "en" -> "Sit upright. Do not rush to explain; let the omikuji box sense your resonance first. Often what remains unspoken is most truthful."
                else -> "Duduklah dengan tegak. Jangan terburu-buru menceritakan semuanya; biarkan kotak omikuji ini merasakan getaran yang kamu bawa terlebih dahulu. Terkadang apa yang tidak diucapkan justru yang paling jujur."
            }
            "tabib" -> when (l) {
                "zh" -> "请进，我的朋友。把内疚与怒火留在门槛外。在这里我们不评判谁对谁错，我们只寻找线头是从哪里开始纠缠的。"
                "hi" -> "अंदर आएं। द्वार पर ही क्रोध और अपराधबोध छोड़ दें। यहाँ हम गलती नहीं, बल्कि उलझी हुई गांठ को सुलझाते हैं।"
                "en" -> "Enter in peace. Leave guilt and anger at the threshold. Here we do not assign blame; we untangle where the thread first knotted."
                else -> "Masuklah, saudaraku. Jangan bawa rasa bersalah atau amarahmu ke ruangan ini — letakkan keduanya di ambang pintu. Di sini, kita tidak mencari siapa yang salah, kita mencari di mana benangnya mulai kusut."
            }
            "pimpinan" -> when (l) {
                "zh" -> "开口前先仰望星空。群星从不急躁，却总能抵达顶点。面对身居高位者亦是如此。请坐。"
                "hi" -> "बोलने से पहले ऊपर देखें। सितारे कभी जल्दबाजी नहीं करते, पर हमेशा शिखर छूते हैं। बैठें।"
                "en" -> "Look up before you speak. The stars never rush, yet always reach their zenith. Such is the art of navigating leaders. Sit with me."
                else -> "Lihat ke atas sebelum kamu bicara. Bintang-bintang tidak pernah terburu-buru, tapi mereka selalu sampai ke titik tertinggi. Begitu juga caramu menghadapi mereka yang duduk di kursi yang lebih tinggi darimu. Duduklah."
            }
            "saudagar" -> when (l) {
                "zh" -> "美索不达米亚的星空早在你出生前就刻下了这份图谱。别问你是否会富有——问问哪片土地准备好迎接你的种子。"
                "hi" -> "मेसोपोटामिया के सितारों ने यह नक्शा सदियों पहले उकेरा था। पूछें कि आपकी फसल किस मिट्टी में फलेगी।"
                "en" -> "The ancient stars mapped this flow millennia ago. Ask not if you will be rich — ask which soil is ready for your seeds. Look at the compass."
                else -> "Bintang-bintang di langit Mesopotamia sudah mencatat peta ini ribuan tahun sebelum kamu lahir. Jangan tanya apakah kamu akan kaya — tanyakan di mana tanah yang siap menerima benihmu. Buka matamu, lihat jarum kompas ini."
            }
            "empu" -> when (l) {
                "zh" -> "在合并资金、签署文书或称呼他人为合伙人之前，先把两份生辰放在玉算盘上。长久的生意始于清醒，而非面子。"
                "hi" -> "साझेदारी शुरू करने से पहले, दोनों जन्मतिथियां इस जेड अबैकस पर रखें। अच्छा व्यापार स्पष्टता से शुरू होता है।"
                "en" -> "Before you pool capital, sign parchment, or call anyone partner — place both birth dates on this jade abacus. Good business starts with clarity."
                else -> "Sebelum kamu mencampur modal, sebelum kamu menandatangani selembar kertas, sebelum kamu menyebut seseorang sebagai 'partner' — letakkan dua tanggal lahir itu di atas sempoa giok ini. Bisnis yang baik dimulai dari kejelasan, bukan dari rasa tidak enakan."
            }
            else -> fallback
        }
    }

    fun getDukunAsk(dukunId: String, lang: String, fallback: String = "Tuliskan tanggal lahirmu..."): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "轻声说出你的出生日期。若知晓出生时间也请告知，这会让明镜更深地照进你的心室..."
                "hi" -> "अपनी जन्मतिथि बताएं। यदि जन्म का समय भी पता हो, तो जरूर साझा करें..."
                "en" -> "Whisper your birth date. If you know the hour, whisper that too — it reveals the inner chamber..."
                else -> "Bisikkan tanggal lahirmu. Kalau kebetulan kamu tahu jamnya, bisikkan juga — jam lahir memberi Mbah sudut pandang yang lebih tajam ke dalam bilik hatimu..."
            }
            "comblang" -> when (l) {
                "zh" -> "先写下你的出生日期，再写对方的。两颗心灵需要两个日期才能在红绸布上交汇..."
                "hi" -> "पहले अपनी जन्मतिथि दर्ज करें, फिर उनकी। दो आत्माओं को मिलने के लिए दोनों तारीखें चाहिए..."
                "en" -> "Enter your birth date first, then theirs. Two souls need two dates to meet on the red silk cloth..."
                else -> "Tuliskan tanggal lahirmu dulu, baru tanggal si dia. Dua jiwa butuh dua nama dan dua tanggal untuk saling bersua di atas kain sutra merah..."
            }
            "sinyal" -> when (l) {
                "zh" -> "输入你的出生日期，以及对方的日期。若只知道大概年龄，可写在备注中..."
                "hi" -> "अपनी जन्मतिथि और उनकी तारीख दर्ज करें। अगर केवल आयु का अनुमान हो, तो नोट में लिखें..."
                "en" -> "Enter your birth date, then theirs if available. If you only know an estimated age, state it in the note..."
                else -> "Ketik tanggal lahirmu, lalu tanggal lahirnya jika ada. Kalau hanya tahu perkiraan usianya, sebutkan di catatan — omikuji tetap bisa membaca arah anginnya..."
            }
            "tabib" -> when (l) {
                "zh" -> "写下你和对方的出生日期。若不知对方日期，请在备注中说明你们的关系与角色..."
                "hi" -> "अपनी और साथी की जन्मतिथि लिखें। यदि अज्ञात हो, तो नोट्स में अपनी भूमिका और स्थिति बताएं..."
                "en" -> "Enter your birth date and the date of the one you are in conflict with. If unknown, describe your roles in the note..."
                else -> "Tuliskan tanggal lahirmu dan tanggal lahir orang yang sedang berselisih denganmu. Jika kamu tidak tahu tanggalnya, tuliskan peran dan hubungan kalian di kolom catatan..."
            }
            "pimpinan" -> when (l) {
                "zh" -> "先输入你的出生日期。若知道上级的日期更好，若不知道可在备注中描述其领导风格..."
                "hi" -> "पहले अपनी जन्मतिथि दर्ज करें। यदि अधिकारी की तारीख नहीं पता, तो नोट में उनकी कार्यशैली बताएं..."
                "en" -> "Enter your birth date first. If you know your leader's date, great; if not, describe their leadership style in the note..."
                else -> "Ketik tanggal lahirmu dulu. Jika kamu tahu tanggal lahir pimpinanmu, itu bagus. Jika tidak, sebutkan gaya kepemimpinannya di catatan — Papo bisa membaca rasi bintangnya dari perilakunya..."
            }
            "saudagar" -> when (l) {
                "zh" -> "输入你的出生日期。若知晓出生具体时间也可输入，这是决定罗盘精度的刻度..."
                "hi" -> "अपनी जन्मतिथि दर्ज करें। यदि समय पता हो तो वह भी जोड़ें — यह कंपास के कोण को सटीक बनाता है..."
                "en" -> "Enter your birth date. If you know your birth time, include it — it calibrates the compass degree..."
                else -> "Ketik tanggal lahirmu. Kalau kamu tahu jam lahirmu, masukkan juga — menit kelahiran adalah derajat kompas yang menentukan ketepatan sudutnya..."
            }
            "empu" -> when (l) {
                "zh" -> "先选择合作类型（合伙人、员工或客户），然后输入双方的出生日期..."
                "hi" -> "पहले साझेदारी का प्रकार चुनें (व्यापार साथी, कर्मचारी, या ग्राहक), फिर जन्मतिथियां दर्ज करें..."
                "en" -> "Select relationship type first (Business Partner, Employee, or Client), then enter both birth dates..."
                else -> "Pilih jenis relasimu dulu (Partner Bisnis, Pegawai, atau Client), lalu masukkan tanggal lahirmu dan tanggal lahir rekannya..."
            }
            else -> fallback
        }
    }

    fun getDukunDesc(dukunId: String, lang: String, fallback: String = "Konsultasi kepribadian & takdir."): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "通过生辰分析找出阻碍你的3大内在盲点、2大天赋优势及3项日常成长行动指南。"
                "hi" -> "जन्म तिथि विश्लेषण से जानें 3 रुकावटें, 2 मुख्य जन्मजात शक्तियां और दैनिक सुधार के 3 व्यावहारिक कदम।"
                "en" -> "Uncover 3 blind spots holding you back, 2 innate core strengths, and 3 daily habits to grow via birth date analysis."
                else -> "Kenali 3 titik lemah yang menghambatmu, 2 bakat utama pembawa sukses, dan 3 aksi harian untuk berkembang lewat analisis tanggal lahir."
            }
            "comblang" -> when (l) {
                "zh" -> "双人生辰合参：获取打动对方芳心的3大秘诀、3大必避冲突雷区及长效维系指南。"
                "hi" -> "दो जन्मतिथियों की अनुकूलता जांचें: 3 दिल जीतने के उपाय, 3 विवाद के कारण और रिश्ते को मजबूत रखने के सूत्र।"
                "en" -> "Check two-birthdate compatibility: get 3 keys to their heart, 3 conflict triggers to avoid, and weekly tips for a lasting bond."
                else -> "Cek kecocokan dua tanggal lahir: dapatkan 3 cara meluluhkan hati pasangan, 3 pantangan pemicu konflik, dan tips menjaga hubungan tetap harmonis."
            }
            "sinyal" -> when (l) {
                "zh" -> "深度解读对方的态度与信息：看清3项真实意图，辨别真伪信号杜绝内耗，获得未来7天安全沟通指南。"
                "hi" -> "उनके संदेशों व व्यवहार का अर्थ समझें: 3 वास्तविक संकेत, असली बनाम दिखावटी पहचानें और 7 दिनों की सुरक्षित दिशा।"
                "en" -> "Decode your crush's behavior and texts: reveal 3 true meanings, stop overthinking real vs fake signals, and get safe 7-day moves."
                else -> "Pahami arti sikap dan chat si dia: bongkar 3 maksud perilakunya, stop overthinking dengan membedakan sinyal asli vs palsu, plus langkah aman 7 hari ke depan."
            }
            "tabib" -> when (l) {
                "zh" -> "化解关系冲突：剖析真正的争吵根源，建立健康心理边界，并获得即发即用的平心静气和解文案。"
                "hi" -> "रिश्तों के विवाद सुलझाएं: वास्तविक कारण जानें, स्वस्थ सीमाएं तय करें और बिना तनाव सुलह के लिए तैयार संदेश पाएं।"
                "en" -> "Resolve relationship conflicts: uncover the root issue, set healthy boundaries, and get a ready-to-send reconciliation message without drama."
                else -> "Selesaikan pertengkaran hubungan: temukan akar masalah sebenarnya, tetapkan batasan sehat, dan dapatkan draf kalimat siap kirim untuk baikan tanpa drama."
            }
            "pimpinan" -> when (l) {
                "zh" -> "职场高效向上管理：精准把握领导风格，掌握3项不碰壁提议技巧，避开3大晋升暗礁，附赠1页纸汇报模板。"
                "hi" -> "बॉस के साथ बेहतर तालमेल: कार्यशैली समझें, बिना टकराव विचार रखने के 3 तरीके, 3 करियर खतरे और 1 पेज का ड्राफ्ट।"
                "en" -> "Navigate your boss smoothly: decode their style, learn 3 safe ways to pitch ideas without friction, avoid 3 career traps, plus get a 1-page pitch template."
                else -> "Taklukkan dinamika kerja dengan bos: kenali karakter pimpinan, pelajari 3 cara aman ajukan ide tanpa ditolak, hindari 3 jebakan karier, plus draf komunikasi 1 halaman."
            }
            "saudagar" -> when (l) {
                "zh" -> "探索最佳财运与事业方向：测定4大内在潜能（热情、使命、财门、天赋），获取契合行业推荐及堵塞漏财漏洞方案。"
                "hi" -> "अपना सर्वश्रेष्ठ करियर व आय पथ जानें: 4 आंतरिक शक्तियां, अनुकूल कार्यक्षेत्र और धन रिसाव रोकने के उपाय।"
                "en" -> "Discover your optimal wealth & career path: assess 4 innate potentials (Passion, Calling, Wealth Gate, Skill), matching job/business sectors, and plug money leaks."
                else -> "Temukan arah karier & rezeki terbaikmu: ketahui 4 potensi bawaan (Gairah, Panggilan, Pintu Cuan, Keahlian), rekomendasi bidang kerja/bisnis yang cocok, dan cara tutup kebocoran uang."
            }
            "empu" -> when (l) {
                "zh" -> "护航商业合作：评估合伙人/员工/客户契合度，明确权责与分工矩阵，识别资金风险并提供3大核心保障条款。"
                "hi" -> "व्यापारिक साझेदारी सुरक्षित करें: अनुकूलता जांचें, भूमिकाएं व अधिकार स्पष्ट करें, वित्तीय जोखिम पहचानें और 3 सुरक्षा शर्तें पाएं।"
                "en" -> "Secure business partnerships: evaluate partner/employee/client fit, clearly divide roles & authority, pinpoint financial risks, and get 3 safety clauses."
                else -> "Amankan kerja sama bisnis: uji kecocokan dengan partner/pegawai/klien, bagi peran & wewenang secara jelas, petakan risiko modal, dan dapatkan 3 poin perjanjian pengaman."
            }
            else -> fallback
        }
    }

    fun getDukunGets(dukunId: String, lang: String, fallback: List<String> = emptyList()): List<String> {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> listOf(
                    "3项最常阻碍你前进的内在盲点与弱点",
                    "2项与生俱来的核心天赋与天然优势",
                    "3项助你每天切实改善与成长的实操指南",
                    "专为你的生辰定制的总结寄语"
                )
                "hi" -> listOf(
                    "3 आंतरिक रुकावटें जो आपकी प्रगति को रोकती हैं",
                    "2 मुख्य जन्मजात शक्तियां जो सफलता दिलाती हैं",
                    "3 व्यावहारिक दैनिक कदम व्यक्तिगत सुधार के लिए",
                    "आपकी जन्मतिथि के अनुसार व्यक्तिगत अंतिम संदेश"
                )
                "en" -> listOf(
                    "3 inner blind spots that most frequently hinder your progress",
                    "2 core innate strengths that bring natural advantage",
                    "3 practical daily action guidelines for personal growth",
                    "A personalized summary decree tailored to your birth date"
                )
                else -> listOf(
                    "3 titik lemah diri yang paling sering menghambat langkahmu",
                    "2 bakat dan kekuatan alami pembawa keberuntungan",
                    "3 panduan aksi nyata harian untuk perbaikan diri",
                    "Pesan kesimpulan personal berdasarkan tanggal lahirmu"
                )
            }
            "comblang" -> when (l) {
                "zh" -> listOf(
                    "双方性格契合度评分与动态解析图谱",
                    "3项能拉近彼此距离、打动对方的有效沟通技巧",
                    "3项最容易引爆激烈争吵的致命雷区",
                    "4项维持感情甜蜜长久的每周行动指南"
                )
                "hi" -> listOf(
                    "दोनों के स्वभाव की अनुकूलता स्कोर और विश्लेषण",
                    "3 प्रभावी उपाय दिल जीतने और भावनात्मक जुड़ाव के लिए",
                    "3 मुख्य कारण जो अक्सर विवाद पैदा करते हैं",
                    "4 साप्ताहिक सुझाव रिश्ते को हमेशा मजबूत रखने के लिए"
                )
                "en" -> listOf(
                    "Compatibility score and dynamic map of both personalities",
                    "3 proven ways to connect deeply with their emotions",
                    "3 fatal relationship triggers that spark frequent arguments",
                    "4 weekly maintenance tips to keep the connection warm and lasting"
                )
                else -> listOf(
                    "Skor dan peta kecocokan karakter kamu dan pasangan",
                    "3 cara ampuh meluluhkan hati dan mendekatkan emosi si dia",
                    "3 pantangan fatal yang paling sering memicu pertengkaran",
                    "4 tips mingguan agar hubungan tetap mesra dan awet"
                )
            }
            "sinyal" -> when (l) {
                "zh" -> listOf(
                    "对方言行举止与聊天风格背后的3项真实意图",
                    "重要释疑：对方的言行绝不代表什么（告别自我内耗）",
                    "未来7天内最适宜主动联系对方的黄金时间段",
                    "1项既不失体面也不显得廉价的安全回应举措"
                )
                "hi" -> listOf(
                    "बातचीत और व्यवहार के पीछे 3 वास्तविक अर्थ",
                    "महत्वपूर्ण स्पष्टीकरण: उनके व्यवहार का क्या अर्थ नहीं है (चिंता मुक्त रहें)",
                    "अगले 7 दिनों में संपर्क करने का सबसे अनुकूल समय",
                    "1 सुरक्षित कदम बिना आत्मसम्मान कम किए"
                )
                "en" -> listOf(
                    "3 true meanings behind their texting habits, gestures, and distance",
                    "Clear filter on what their acts do NOT mean (to stop overthinking)",
                    "The best timing and window to reach out over the next 7 days",
                    "1 safe next move without appearing needy or losing self-respect"
                )
                else -> listOf(
                    "3 arti sebenarnya di balik sikap, tatapan, dan gaya chat si dia",
                    "Klarifikasi apa yang BUKAN maksudnya (agar berhenti overthinking)",
                    "Waktu dan momen terbaik untuk menghubunginya dalam 7 hari ke depan",
                    "1 langkah aman merespons tanpa terlihat agresif atau menurunkan harga diri"
                )
            }
            "tabib" -> when (l) {
                "zh" -> listOf(
                    "引发争吵的核心深层原因（超越表面纠纷）",
                    "双方法均客观存在的3项加剧矛盾的沟通习惯",
                    "必须确立的健康边界以防重蹈覆辙",
                    "1份可直接复制发送的破冰和解暖语文案"
                )
                "hi" -> listOf(
                    "विवाद का वास्तविक गहरा कारण (केवल ऊपरी मुद्दों से परे)",
                    "दोनों पक्षों की 3 आदतें जो तनाव को बढ़ाती हैं",
                    "स्वस्थ भावनात्मक सीमाएं ताकि समस्या दोबारा न हो",
                    "1 तैयार शांति संदेश माहौल शांत करने और सुलह के लिए"
                )
                "en" -> listOf(
                    "The true root cause behind the conflict (beyond surface triggers)",
                    "3 communication habits from both sides escalating the friction",
                    "Healthy emotional boundaries needed to prevent recurring disputes",
                    "1 ready-to-send olive-branch message to de-escalate tension gracefully"
                )
                else -> listOf(
                    "Akar masalah sebenarnya yang memicu pertengkaran (bukan sekadar pemicu di permukaan)",
                    "3 kebiasaan kedua belah pihak yang memperparah suasana secara adil",
                    "Batasan sehat yang perlu disepakati agar masalah tidak terulang",
                    "1 draf kalimat penawar siap kirim untuk mencairkan suasana dan mengajak baikan"
                )
            }
            "pimpinan" -> when (l) {
                "zh" -> listOf(
                    "上级的职场工作风格与最看重的工作成果",
                    "你目前在上级眼中的真实定位（核心骨干、潜在威胁或缺乏存在感）",
                    "3项在不触犯上级威严的情况下有效提出建议的安全策略",
                    "3项可能阻碍晋升与信任的职场致命误区",
                    "1份可直接套用于会议沟通的单页精炼汇报框架"
                )
                "hi" -> listOf(
                    "अधिकारी की कार्यशैली और उनकी मुख्य प्राथमिकताएं",
                    "उनकी नजर में आपकी वर्तमान स्थिति (महत्वपूर्ण संपत्ति, खतरा या अदृश्य)",
                    "अहंकार को ठेस पहुँचाए बिना प्रस्ताव रखने के 3 सुरक्षित तरीके",
                    "3 कार्यस्थल की गलतियां जो पदोन्नति रोक सकती हैं",
                    "1 व्यावहारिक 1-पेज संवाद प्रारूप अगली बैठक के लिए"
                )
                "en" -> listOf(
                    "Workplace style analysis and top priorities of your manager",
                    "Your current standing in their eyes: vital asset, unseen risk, or invisible",
                    "3 safe avenues to pitch ideas and proposals without triggering ego",
                    "3 fatal workplace mistakes that stall promotions and credibility",
                    "1 adaptable 1-page executive communication brief ready for meetings"
                )
                else -> listOf(
                    "Analisis karakter kerja dan hal yang paling diprioritaskan oleh atasanmu",
                    "Posisimu saat ini di mata bos (aset penting, ancaman terselubung, atau belum terlihat)",
                    "3 cara aman menyampaikan usulan dan ide baru tanpa menyinggung egonya",
                    "3 kesalahan fatal di tempat kerja yang bisa menghambat kenaikan jabatan",
                    "1 format draf laporan/percakapan ringkas 1 halaman yang siap kamu gunakan"
                )
            }
            "saudagar" -> when (l) {
                "zh" -> listOf(
                    "4项与生俱来的生财支柱：热情所在、职业使命、财门通道与核心技能",
                    "3个最契合你的能量、最具盈利潜力的行业或创业领域",
                    "当前事业所处的阶段评估：适合沉淀学习、播种布局还是收获成果",
                    "1个常被忽视的最大的隐形漏财盲点",
                    "未来30天内可切实落地以提升收入的3项具体行动"
                )
                "hi" -> listOf(
                    "4 आंतरिक आय स्तंभ: जुनून, जीवन पथ, धन द्वार और कौशल",
                    "3 सबसे लाभकारी व उपयुक्त कार्य या व्यापार क्षेत्र",
                    "वर्तमान करियर का मौसम: सीखने, शुरुआत करने या फल पाने का समय",
                    "1 बड़ा वित्तीय रिसाव जिसे आप अनदेखा करते हैं",
                    "अगले 30 दिनों में आय बढ़ाने के 3 ठोस व्यावहारिक कदम"
                )
                "en" -> listOf(
                    "4 Inherent Abundance Pillars: Soul Passion, Calling, Wealth Gate, and Core Skill",
                    "3 business or career sectors most lucrative and aligned with your energy",
                    "Your current career season: time to learn, sow foundation, or harvest returns",
                    "Your single greatest financial blind spot and hidden leakage",
                    "3 actionable steps to execute over the next 30 days to grow income"
                )
                else -> listOf(
                    "4 Potensi Rezeki Bawaan: Gairah, Panggilan Hidup, Pintu Cuan, dan Keahlian Alami",
                    "3 bidang pekerjaan atau peluang usaha yang paling menghasilkan untuk karaktermu",
                    "Fase kariermu saat ini: apakah waktu yang tepat untuk belajar, merintis, atau memanen",
                    "1 sumber kebocoran finansial terbesar yang sering tidak kamu sadari",
                    "3 langkah konkret dalam 30 hari ke depan untuk melipatgandakan penghasilan"
                )
            }
            "empu" -> when (l) {
                "zh" -> listOf(
                    "权责分配矩阵：明确谁作为核心决策人，谁负责落地执行",
                    "资金与权限敏感点：潜在的利益纠纷隐患与预防策略",
                    "开展合作前必须明确达成的3大核心安全保障条款",
                    "按所选模式定制的实操指南（合伙人权责表、员工带教卡或客户谈判卡）"
                )
                "hi" -> listOf(
                    "भूमिका विभाजन: कौन निर्णय लेगा और कौन संचालन संभालेगा",
                    "वित्तीय व अधिकार जोखिम बिंदु: संभावित विवाद और बचाव के उपाय",
                    "सहयोग शुरू करने से पहले 3 अनिवार्य सुरक्षा शर्तें",
                    "चयनित मोड अनुसार विशेष गाइड (साथी मैट्रिक्स, टीम कार्ड, ग्राहक कार्ड)"
                )
                "en" -> listOf(
                    "Role Allocation Matrix: identifying executive decision-maker vs operational anchor",
                    "Financial & Authority Hotspots: mapping dispute risks and prevention tactics",
                    "3 Core Safety Clauses that must be agreed upon before starting collaboration",
                    "Mode-specific action guide (Authority Matrix for Partner, Team Card for Employee, Pitch Card for Client)"
                )
                else -> listOf(
                    "Matriks Pembagian Peran: siapa pengambil keputusan utama dan siapa pengelola operasional",
                    "Titik Rawan Uang & Wewenang: potensi perselisihan modal dan solusi pencegahannya",
                    "3 Klausul Perjanjian Penting yang wajib disepakati sebelum mulai kerja sama",
                    "Panduan Praktis sesuai mode pilihan (Matriks Wewenang Partner, Kartu Tim Pegawai, atau Tawar Klien)"
                )
            }
            else -> fallback.ifEmpty { listOf("Analisis mendalam", "Langkah praktis", "Pesan kesimpulan") }
        }
    }

    fun getDukunNotGets(dukunId: String, lang: String): List<String> {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> listOf(
                    "晦涩难懂的学术心理学专业名词",
                    "放之四海而皆准的陈词滥调",
                    "脱离实际行动的空洞暴富或速成承诺"
                )
                "en" -> listOf(
                    "Complex or confusing academic personality jargon",
                    "Generic cliché statements that apply to everyone",
                    "Instant miracle promises without real effort"
                )
                else -> listOf(
                    "Istilah psikologi yang rumit dan membingungkan",
                    "Tebakan umum klise yang cocok untuk semua orang",
                    "Janji instan tanpa usaha dan tindakan nyata"
                )
            }
            "comblang" -> when (l) {
                "zh" -> listOf(
                    "让人绝望的“注定无缘/注定分手”宿命论断言",
                    "毫无解释依据的随机百分比数字",
                    "鼓励自我委曲求全或有害关系的负面建议"
                )
                "en" -> listOf(
                    "Fatalistic verdicts like 'destined to fail' that induce despair",
                    "Arbitrary percentage figures without clear explanations",
                    "Harmful advice pushing toxic self-sacrifice"
                )
                else -> listOf(
                    "Vonis mutlak 'pasti putus' atau 'tidak jodoh' yang mematahkan semangat",
                    "Persentase angka acak tanpa penjelasan yang jelas",
                    "Saran yang merugikan atau memaksakan kehendak"
                )
            }
            "sinyal" -> when (l) {
                "zh" -> listOf(
                    "断定对方绝对深爱或绝对厌恶的草率结论",
                    "低级廉价、自我贬低的情感操控技巧",
                    "建议轰炸式发消息或过度冷漠的幼稚游戏"
                )
                "en" -> listOf(
                    "Absolute guarantees of complete devotion or total disinterest",
                    "Cheap manipulative psychological tricks",
                    "Advice to spam messages or play excessive mind games"
                )
                else -> listOf(
                    "Kepastian mutlak dia cinta mati atau benci padamu",
                    "Trik manipulasi psikologi murahan yang merendahkan diri",
                    "Saran spam chat atau bermain tarik-ulur berlebihan"
                )
            }
            "tabib" -> when (l) {
                "zh" -> listOf(
                    "单方面指责谁对谁错的主观道德审判",
                    "采取冷暴力或报复行为的消极建议",
                    "强求在心理尚未准备好时强行原谅对方"
                )
                "en" -> listOf(
                    "One-sided moral blaming or declaring who is right vs wrong",
                    "Advice on toxic silent treatment or petty retaliation",
                    "Demands to force instant forgiveness before you are ready"
                )
                else -> listOf(
                    "Penghakiman sepihak tentang siapa yang paling benar atau salah",
                    "Saran saling mendiamkan (silent treatment) atau membalas dendam",
                    "Paksaan untuk memaafkan jika hatimu belum siap"
                )
            }
            "pimpinan" -> when (l) {
                "zh" -> listOf(
                    "以牺牲人格尊严为代价的低俗阿谀奉承技巧",
                    "缺乏实际业绩支撑的快速升职加薪承诺",
                    "损害职场处境的鲁莽公开冲突对抗建议"
                )
                "en" -> listOf(
                    "Cheap sycophancy or flattering tips compromising your integrity",
                    "Instant promotion promises without real output and execution",
                    "Reckless confrontational advice endangering your current role"
                )
                else -> listOf(
                    "Trik menjilat murahan yang mengorbankan harga diri dan integritasmu",
                    "Janji promosi instan tanpa bukti kinerja yang nyata",
                    "Saran konfrontasi gegabah yang membahayakan posisimu di kantor"
                )
            }
            "saudagar" -> when (l) {
                "zh" -> listOf(
                    "彩票博彩数字或毫无依据的运势猜测",
                    "脱离努力与规划的一夜暴富幻想",
                    "高风险投机性的理财与投资建议"
                )
                "en" -> listOf(
                    "Lottery predictions or lucky gambling numbers",
                    "Get-rich-quick fantasies without structured effort",
                    "High-risk speculative financial recommendations"
                )
                else -> listOf(
                    "Tebakan nomor lotre/judi atau angka keberuntungan instan",
                    "Janji kaya mendadak tanpa kerja keras dan strategi terukur",
                    "Rekomendasi investasi spekulatif berisiko tinggi"
                )
            }
            "empu" -> when (l) {
                "zh" -> listOf(
                    "偏袒某一方的主观不公评判",
                    "正式法律合同公证服务（此为性格与战略推演指南，非律师合同）",
                    "缺乏严密运营纪律也能躺赢的虚假承诺"
                )
                "en" -> listOf(
                    "One-sided biased judgments favoring one party",
                    "Formal legal counsel (this is strategic character guidance, not a notary substitute)",
                    "Promises of risk-free business without disciplined management"
                )
                else -> listOf(
                    "Penilaian sepihak yang memojokkan salah satu pihak",
                    "Nasihat hukum formil (ini panduan karakter & strategi, bukan pengganti notaris)",
                    "Jaminan bisnis bebas rugi tanpa disiplin tata kelola"
                )
            }
            else -> emptyList()
        }
    }

    fun getDukunCardSummary(dukunId: String, lang: String): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "生辰综合解析：剖析3大盲点、2大天赋及3项日常实践。"
                "en" -> "Birth date analysis: uncover 3 blind spots, 2 core talents, and 3 practical daily habits."
                else -> "Analisis tanggal lahir: bedah 3 titik lemah diri, 2 bakat utama, dan 3 aksi nyata harian."
            }
            "comblang" -> when (l) {
                "zh" -> "情侣合盘测试：3大俘获芳心秘诀、3大冲突雷区与长效维系指南。"
                "en" -> "Couple compatibility test: 3 keys to their heart, 3 conflict taboos, and lasting romance tips."
                else -> "Cek kecocokan asmara: 3 cara luluhkan hati pasangan, 3 pantangan konflik, dan tips hubungan awet."
            }
            "sinyal" -> when (l) {
                "zh" -> "解读心仪对象信号：3项真实心理、真诚与客套辨析及7天行动指南。"
                "en" -> "Decode crush signals: 3 true meanings behind their acts, genuine vs fake filter, and 7-day safe moves."
                else -> "Baca sinyal & chat gebetan: 3 arti sikapnya, bedakan tulus vs basa-basi, dan langkah aman 7 hari."
            }
            "tabib" -> when (l) {
                "zh" -> "关系冲突破局：直击问题核心、设定健康边界并附带和解信息草稿。"
                "en" -> "Relationship conflict fix: pinpoint root cause, set healthy boundaries, and get ready-to-send peacemaking text."
                else -> "Solusi konflik hubungan: bongkar akar masalah, pasang batas sehat, dan draf pesan baikan siap kirim."
            }
            "pimpinan" -> when (l) {
                "zh" -> "向上管理攻略：读懂上级喜好、3大安全沟通法、规避晋升雷区及单页文案。"
                "en" -> "Boss strategy: understand their style, 3 safe pitch methods, avoid career traps & 1-page brief."
                else -> "Strategi hadapi atasan: kenali tipe bos, 3 cara ajukan ide, hindari jebakan karier & draf 1 halaman."
            }
            "saudagar" -> when (l) {
                "zh" -> "财运与职业罗盘：4大生财潜能、最匹配行业推荐及财务漏洞检视。"
                "en" -> "Career & wealth map: 4 natural abundance pillars, top matching sectors, and money leak fix."
                else -> "Peta karier & rezeki: 4 potensi uang alami, bidang usaha paling cocok, dan evaluasi kebocoran dana."
            }
            "empu" -> when (l) {
                "zh" -> "商业合作试金石（合伙人、员工、客户）：分工矩阵、资金风险防范及保障条款。"
                "en" -> "Business alliance test (Partner, Team, Client): role division, money conflict prevention & safety covenants."
                else -> "Uji kerja sama bisnis (Partner, Pegawai, Klien): pembagian tugas, cegah sengketa modal & klausul aman."
            }
            else -> ""
        }
    }

    fun getDukunCulture(dukunId: String, lang: String): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "爪哇古典秘术"
                "hi" -> "जावानीस प्राचीन परंपरा"
                "en" -> "Ancient Javanese Kejawen"
                else -> "Kasepuhan Jawa"
            }
            "comblang" -> when (l) {
                "zh" -> "古高丽四柱婚配"
                "hi" -> "प्राचीन कोरियाई साजू"
                "en" -> "Ancient Korean Saju"
                else -> "Koreana Kuno (Saju Honin)"
            }
            "sinyal" -> when (l) {
                "zh" -> "日本古典阴阳道"
                "hi" -> "शास्त्रीय जापानी ओनम्योडो"
                "en" -> "Classical Japanese Onmyōdō"
                else -> "Jepang Klasik (Onmyōdō)"
            }
            "tabib" -> when (l) {
                "zh" -> "中东古典苏菲智慧"
                "hi" -> "मध्य पूर्वी प्राचीन सूफी विद्या"
                "en" -> "Levantine Sufi Wisdom"
                else -> "Timur Tengah / Levantine"
            }
            "pimpinan" -> when (l) {
                "zh" -> "祖鲁星宿先祖智慧"
                "hi" -> "ज़ुलु स्टार इन्यांगा"
                "en" -> "Zulu Ancestral Star Lore"
                else -> "Afrika Selatan / Zulu"
            }
            "saudagar" -> when (l) {
                "zh" -> "苏美尔星象秘术"
                "hi" -> "प्राचीन सुमेरियन ज्योतिष"
                "en" -> "Ancient Sumerian Astrolabe"
                else -> "Mesopotamia / Sumeria Kuno"
            }
            "empu" -> when (l) {
                "zh" -> "华夏古典风水八字商道"
                "hi" -> "चीनी फेंगशुई व बाज़ी"
                "en" -> "Classical Chinese Ba Zi Commerce"
                else -> "Tiongkok Klasik (Feng Shui & Ba Zi)"
            }
            else -> "Tradisi Padepokan"
        }
    }

    fun getDukunPremiumTeaser(dukunId: String, lang: String): String {
        val l = lang.lowercase().take(2)
        return when (dukunId) {
            "cermin" -> when (l) {
                "zh" -> "若想深入解读出生时间至第四支柱，或提出深藏心底的特定困惑——阿鲁娜婆婆的密室永远向你敞开。"
                "en" -> "To delve into your birth hour down to the fourth pillar or ask a specific burning question — the inner chamber is open."
                else -> "Jika kamu ingin mendalami jam lahirmu sampai ke pilar keempat, atau menanyakan satu hal spesifik yang sedang mengganjal hatimu — bilik konsultasi Mbah selalu terbuka."
            }
            "comblang" -> when (l) {
                "zh" -> "对TA最近的举动有疑问？宝美奶奶可以开启第五面板——解读当月动态的秘密面板。"
                "en" -> "Curious about their recent shifts? Halmeoni can open the fifth panel — a secret panel reading this month's dynamics."
                else -> "Ada satu pertanyaan spesifik tentang sikapnya akhir-akhir ini? Halmeoni bisa buka panel kelima — panel rahasia yang membaca dinamika bulan berjalan."
            }
            "sinyal" -> when (l) {
                "zh" -> "若有最新对话截图或想剖析某个困扰你的具体情境——星婆婆可为你抽取一支特别御神签。"
                "en" -> "Have a recent chat snippet or need to dissect a puzzling situation? Obaa Hoshi can draw a special dedicated omikuji."
                else -> "Jika kamu punya screenshot percakapan terakhir atau ingin membedah satu situasi spesifik yang bikin bingung — Obaa Hoshi bisa menarik satu batang omikuji khusus."
            }
            "tabib" -> when (l) {
                "zh" -> "若误会已持续多年或牵涉更多人——萨比娅可提供阶段性对话指引的深度织梦专场。"
                "en" -> "If this conflict is longstanding or involves extended circles — Sabia Zahra offers an in-depth restorative dialogue series."
                else -> "Jika perselisihan ini sudah menahun atau melibatkan keluarga besar — Sabia Zahra menyediakan sesi tenun mendalam dengan panduan dialog bertahap."
            }
            "pimpinan" -> when (l) {
                "zh" -> "面临年度考评、升职谈判或复杂的职场环境？阿曼齐长老可为你定制未来30天的战略航道。"
                "en" -> "Facing annual reviews, promotion talks, or intricate dynamics? Papo Amanzi can craft a 30-day navigation strategy."
                else -> "Menghadapi evaluasi tahunan, negosiasi promosi, atau situasi politik kantor yang rumit? Papo Amanzi bisa menyusun strategi navigasi 30 hari ke depan."
            }
            "saudagar" -> when (l) {
                "zh" -> "正处于换工作、创业或转行的重大职业十字路口？天狼星纳纳可为你深度剖析两大抉择的利弊天平。"
                "en" -> "At a major career crossroads — shifting jobs, launching a venture, or pivoting? Nanna Sirius can weigh both paths in depth."
                else -> "Sedang di persimpangan karier besar — pindah kerja, mulai usaha baru, atau beralih profesi? Nanna Sirius bisa membedah perbandingan dua pilihan secara mendalam."
            }
            "empu" -> when (l) {
                "zh" -> "需要更详尽的条款草案或正面临收益分配纠纷？连宗师可为你制定调解与职能重组指南。"
                "en" -> "Need detailed contract clause drafts or resolving a profit dispute? Master Lian can prepare a strategic mediation brief."
                else -> "Butuh draf klausul kesepakatan yang lebih detail atau sedang menghadapi sengketa pembagian hasil? Master Lian bisa menyusun panduan mediasi dan restrukturisasi peran."
            }
            else -> ""
        }
    }

    fun loadingMantras(lang: String): List<String> {
        val l = lang.lowercase().take(2)
        return when (l) {
            "zh" -> listOf(
                "点燃命盘星火之灯...",
                "叩开远古秘典之门...",
                "感应星辰流转与天地征兆...",
                "编织灵视命运丝线...",
                "显化属于你的深层命运解读..."
            )
            "hi" -> listOf(
                "पवित्र ऊर्जा का दीपक प्रज्वलित हो रहा है...",
                "रहस्यमयी ग्रंथों के द्वार खुल रहे हैं...",
                "आपके नाम पर ब्रह्मांडीय संकेतों का पठन...",
                "दिव्य दृष्टि के धागे पिरोए जा रहे हैं...",
                "धीमे प्रवाह से ज्ञान प्रगट हो रहा है..."
            )
            "en" -> listOf(
                "Lighting the sacred inner lantern...",
                "Knocking on the secret scrolls...",
                "Reading omens on your behalf...",
                "Weaving strands of vision...",
                "Delivering a reading that arrives softly..."
            )
            else -> listOf(
                "Menyalakan pelita jagad sukma...",
                "Mengetuk pintu naskah rahasia...",
                "Membaca isyarat semesta atas namamu...",
                "Merangkai benang wangsit...",
                "Menyampaikan bacaan yang datang perlahan..."
            )
        }
    }

    fun getMissionTitle(mission: Mission, lang: String): String {
        val l = lang.lowercase().take(2)
        return when (mission.missionId) {
            "share" -> when (l) {
                "zh" -> "分享命盘解读至社交媒体"
                "hi" -> "सोशल मीडिया पर परिणाम साझा करें"
                "en" -> "Share Reading to Social Media"
                else -> "Bagikan Hasil Konsultasi"
            }
            "weekly" -> when (l) {
                "zh" -> "领取每周占卜券"
                "hi" -> "साप्ताहिक टिकट प्राप्त करें"
                "en" -> "Weekly Ticket"
                else -> "Ambil Tiket Mingguan"
            }
            "ritual" -> when (l) {
                "zh" -> "完成初次占卜仪式"
                "hi" -> "पहला अनुष्ठान पूर्ण करें"
                "en" -> "Complete First Ritual"
                else -> "Selesaikan Ritual Pertamamu"
            }
            else -> if (l == "id") mission.titleId else mission.title
        }
    }

    fun getMissionDesc(mission: Mission, lang: String): String {
        val l = lang.lowercase().take(2)
        return when (mission.missionId) {
            "share" -> when (l) {
                "zh" -> "将您的占卜或命盘解读分享至社交平台（WhatsApp、IG、TikTok、X等）。每月限领1次。"
                "hi" -> "अपने परामर्श परिणाम को सोशल मीडिया (व्हाट्सएप, आईजी, टिकटॉक, एक्स) पर साझा करें। प्रति माह 1 बार मान्य।"
                "en" -> "Share your reading result to social media (WhatsApp, IG, TikTok, X, etc). Valid 1x per month."
                else -> "Bagikan hasil konsultasi primbonmu ke medsos (WhatsApp, IG, TikTok, X). Berlaku 1x per bulan."
            }
            "weekly" -> when (l) {
                "zh" -> "每周可免费领取一张占卜券，逾期将重置。"
                "hi" -> "हर सप्ताह एक टिकट — समाप्त होने से पहले लें।"
                "en" -> "One ticket per week — claim before expiry."
                else -> "Satu tiket tiap minggu — hangus kalau tidak diambil."
            }
            "ritual" -> when (l) {
                "zh" -> "拜访圣殿七位大师中的任意一位。"
                "hi" -> "हमारे सात ज्ञानियों में से किसी से भी मिलें।"
                "en" -> "Visit any of our seven experts."
                else -> "Temui salah satu dari tujuh paranormal kami."
            }
            else -> if (l == "id") mission.descId else mission.desc
        }
    }

    fun getMissionCta(mission: Mission, lang: String): String {
        val l = lang.lowercase().take(2)
        return when (l) {
            "zh" -> if (mission.completed) "已完成" else "领取"
            "hi" -> if (mission.completed) "पूर्ण" else "प्राप्त करें"
            "en" -> if (mission.completed) "Claimed" else mission.cta
            else -> if (mission.completed) "Sudah Diambil" else mission.ctaId
        }
    }
}
