package com.example.kelyra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.ui.theme.*
import kotlinx.coroutines.launch

data class PolicySection(
    val id: Int,
    val title: String,
    val icon: ImageVector,
    val summary: String,
    val content: List<PolicyContentBlock>
)

sealed class PolicyContentBlock {
    data class Paragraph(val text: String) : PolicyContentBlock()
    data class SubHeading(val title: String) : PolicyContentBlock()
    data class BulletItem(val prefix: String, val body: String) : PolicyContentBlock()
    data class WarningBox(val title: String, val message: String) : PolicyContentBlock()
    data class HighlightBox(val title: String, val items: List<String>) : PolicyContentBlock()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    language: String = "id",
    onBack: () -> Unit,
    onAcceptAndReturn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isId = language.lowercase().take(2) == "id"
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var selectedQuickNav by remember { mutableStateOf<Int?>(null) }

    val sections = remember {
        listOf(
            PolicySection(
                id = 1,
                title = "1. PENDAHULUAN",
                icon = Icons.Default.Info,
                summary = "Komitmen Kelyra melindungi privasi dan data pribadi Anda.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Selamat datang di Kelyra (\"Aplikasi\", \"Kami\", \"Milik Kami\"). Kami sangat menghargai privasi Anda (\"Pengguna\", \"Anda\") dan berkomitmen penuh untuk melindungi data pribadi yang Anda bagikan saat menggunakan layanan kami. Kebijakan Privasi ini menjelaskan secara rinci bagaimana kami mengumpulkan, menggunakan, memproses, menyimpan, dan membagikan informasi Anda saat Anda menggunakan aplikasi Kelyra, termasuk fitur konsultasi spiritual interaktif berbasis Kecerdasan Buatan (AI) kami."
                    ),
                    PolicyContentBlock.Paragraph(
                        "Dengan mengunduh, mengakses, atau menggunakan Aplikasi Kelyra, Anda secara tegas menyetujui praktik pengumpulan dan penggunaan data sebagaimana diuraikan dalam Kebijakan Privasi ini. Jika Anda tidak setuju dengan kebijakan ini, mohon untuk tidak menggunakan Aplikasi Kelyra."
                    )
                )
            ),
            PolicySection(
                id = 2,
                title = "2. INFORMASI YANG KAMI KUMPULKAN",
                icon = Icons.Default.FolderShared,
                summary = "Data langsung, otomatis, dan transaksi keuangan yang diproses.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Untuk memberikan pengalaman yang dipersonalisasi dan menjalankan fungsi inti Aplikasi, kami mengumpulkan beberapa jenis informasi:"
                    ),
                    PolicyContentBlock.SubHeading("A. Informasi yang Anda Berikan Secara Langsung"),
                    PolicyContentBlock.BulletItem(
                        "Data Pembuatan Akun:",
                        "Alamat email, nama pengguna (username), dan kata sandi (password) jika Anda membuat akun untuk menyimpan riwayat tiket dan konsultasi."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Data Profil Konsultasi:",
                        "Tanggal lahir (hari, bulan, tahun) dan jenis kelamin Anda yang digunakan sebagai dasar kalkulasi pembacaan arketipe karakter batin dan keselarasan energi."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Data Target/Pasangan:",
                        "Tanggal lahir pihak ketiga (target) yang Anda masukkan secara sukarela saat menggunakan fitur pembacaan relasi (misalnya: Halmeoni Bomi, Sabia Zahra, Obaa Hoshi)."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Teks Keluhan dan Obrolan (Chat):",
                        "Teks, pertanyaan, keluhan spesifik, atau curhatan yang Anda ketikkan di kolom input atau ruang obrolan lanjutan (Sesi Tanya Jawab) bersama karakter AI kami."
                    ),
                    PolicyContentBlock.SubHeading("B. Informasi yang Dikumpulkan Secara Otomatis"),
                    PolicyContentBlock.BulletItem(
                        "Data Perangkat:",
                        "Model perangkat keras, sistem operasi (OS) dan versinya, pengidentifikasi perangkat unik (IMEI/MAC Address/Android ID), dan informasi jaringan seluler."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Data Log dan Penggunaan:",
                        "Detail tentang bagaimana Anda menggunakan Aplikasi, seperti fitur yang sering dikunjungi (karakter dukun yang dipilih), waktu interaksi, durasi sesi, jumlah tiket (CostN) yang dihabiskan, dan laporan kerusakan (crash reports)."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Alamat IP:",
                        "Alamat Protokol Internet yang digunakan untuk menghubungkan perangkat Anda ke server kami."
                    ),
                    PolicyContentBlock.SubHeading("C. Informasi Transaksi Keuangan"),
                    PolicyContentBlock.Paragraph(
                        "Kami tidak menyimpan nomor kartu kredit atau detail perbankan Anda secara langsung. Semua pembelian \"Tiket Konsultasi\" diproses melalui penyedia layanan pembayaran pihak ketiga yang aman (seperti Google Play Billing atau Apple In-App Purchases). Kami hanya menyimpan data riwayat transaksi dan saldo tiket Anda."
                    )
                )
            ),
            PolicySection(
                id = 3,
                title = "3. BAGAIMANA KAMI MENGGUNAKAN INFORMASI ANDA",
                icon = Icons.Default.AutoGraph,
                summary = "Penyediaan layanan spiritual, personalisasi, peningkatan sistem, dan proteksi keselamatan.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Kami menggunakan informasi yang dikumpulkan untuk tujuan berikut:"
                    ),
                    PolicyContentBlock.BulletItem(
                        "Penyediaan Layanan Inti:",
                        "Memproses tanggal lahir dan teks keluhan Anda melalui algoritma Kecerdasan Buatan (AI) untuk menghasilkan narasi pembacaan, analisis karakter, dan saran (Ritual 66 Hari) yang dipersonalisasi."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Personalisasi Pengalaman:",
                        "Menyesuaikan gaya komunikasi, sapaan, dan hasil bacaan dari masing-masing tokoh spiritual (Mbah Aruna, Halmeoni Bomi, Obaa Hoshi, dll.) berdasarkan profil Anda."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Pemeliharaan dan Peningkatan Aplikasi:",
                        "Menganalisis tren penggunaan untuk mendeteksi bug, memperbaiki kinerja sistem, dan mengembangkan fitur baru."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Keamanan dan Pencegahan Penipuan:",
                        "Memantau aktivitas yang mencurigakan, mencegah pelanggaran Syarat dan Ketentuan, serta memastikan keselamatan Pengguna (termasuk penerapan \"Kondisi Darurat\" untuk memblokir input yang mengindikasikan tindakan berbahaya atau krisis kesehatan mental)."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Dukungan Pelanggan:",
                        "Menanggapi pertanyaan, umpan balik, atau masalah teknis yang Anda laporkan."
                    )
                )
            ),
            PolicySection(
                id = 4,
                title = "4. PENGOLAHAN DATA OLEH KECERDASAN BUATAN (AI)",
                icon = Icons.Default.Psychology,
                summary = "Transmisi aman melalui AI API, anonimisasi identitas, dan jaminan no model training.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Karena Kelyra sangat bergantung pada teknologi AI:"
                    ),
                    PolicyContentBlock.HighlightBox(
                        title = "Prinsip Keamanan AI Kelyra",
                        items = listOf(
                            "Transmisi Data ke Pihak Ketiga: Input teks Anda (keluhan/chat) dan tanggal lahir akan dikirimkan melalui API (Application Programming Interface) ke penyedia model bahasa besar (Large Language Model / LLM) pihak ketiga untuk diproses.",
                            "Anonimisasi: Kami berusaha sebaik mungkin untuk melakukan transmisi data tanpa menyertakan identitas langsung Anda (seperti alamat email atau nama lengkap) ke penyedia AI, melainkan hanya variabel yang diperlukan untuk pembacaan.",
                            "Pelatihan Model (Model Training): Berdasarkan perjanjian kami dengan penyedia API AI pihak ketiga, data input Anda tidak akan digunakan oleh mereka untuk melatih model AI publik mereka."
                        )
                    )
                )
            ),
            PolicySection(
                id = 5,
                title = "5. PEMBAGIAN DAN PENGUNGKAPAN INFORMASI",
                icon = Icons.Default.Share,
                summary = "Tidak ada penjualan data komersial; hanya dibagikan ke penyedia hosting/analitik terikat kerahasiaan.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Kami tidak akan menjual, menyewakan, atau menukar data pribadi Anda kepada pihak ketiga untuk tujuan pemasaran komersial mereka. Data Anda hanya dibagikan dalam kondisi berikut:"
                    ),
                    PolicyContentBlock.BulletItem(
                        "Penyedia Layanan (Service Providers):",
                        "Kami bekerja sama dengan pihak ketiga yang menyediakan layanan hosting server, database, analitik (seperti Google Analytics/Firebase), dan pemrosesan AI. Mereka terikat kewajiban kerahasiaan untuk melindungi data Anda."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Kepatuhan Hukum:",
                        "Kami dapat mengungkapkan informasi Anda jika diwajibkan oleh hukum, panggilan pengadilan, atau proses hukum yang sah, atau untuk melindungi hak, properti, dan keselamatan Kelyra, pengguna kami, atau masyarakat umum."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Pengalihan Bisnis:",
                        "Jika Kelyra terlibat dalam merger, akuisisi, atau penjualan aset, data pengguna mungkin menjadi salah satu aset yang dialihkan. Anda akan diberi tahu sebelum data Anda dipindahkan dan tunduk pada Kebijakan Privasi yang baru."
                    )
                )
            ),
            PolicySection(
                id = 6,
                title = "6. PENYIMPANAN DAN KEAMANAN DATA",
                icon = Icons.Default.Security,
                summary = "Enkripsi end-to-end transmisi dan kebijakan retensi terstruktur.",
                content = listOf(
                    PolicyContentBlock.BulletItem(
                        "Keamanan:",
                        "Kami menerapkan langkah-langkah keamanan teknis dan administratif yang wajar (termasuk enkripsi data selama transmisi) untuk melindungi informasi Anda dari akses, penggunaan, atau pengungkapan yang tidak sah. Namun, tidak ada sistem transmisi internet yang 100% aman; karenanya, kami tidak dapat menjamin keamanan absolut."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Retensi Data:",
                        "Kami akan menyimpan informasi pribadi Anda selama akun Anda aktif atau selama diperlukan untuk menyediakan layanan kepada Anda. Teks obrolan/konsultasi dapat dihapus secara otomatis dari server kami setelah periode tertentu atau setelah sesi berakhir, tergantung pada arsitektur database kami."
                    )
                )
            ),
            PolicySection(
                id = 7,
                title = "7. DATA SENSITIF (PERINGATAN KERAS)",
                icon = Icons.Default.Warning,
                summary = "Platform hiburan & refleksi diri semata; larangan keras memasukkan data medis klinis.",
                content = listOf(
                    PolicyContentBlock.WarningBox(
                        title = "PERINGATAN KERAS & BATASAN MEDIS",
                        message = "Aplikasi Kelyra adalah platform hiburan dan refleksi. Anda DILARANG KERAS memasukkan Data Sensitif (seperti riwayat medis klinis, diagnosis penyakit kejiwaan, nomor identitas resmi, atau informasi keuangan) ke dalam kolom keluhan atau ruang obrolan. Jika algoritma kami mendeteksi indikasi krisis medis atau kedaruratan, sistem berhak menghentikan layanan dan menyarankan Anda mencari bantuan profesional, namun kami tidak bertanggung jawab atas pengawasan kondisi medis Anda."
                    )
                )
            ),
            PolicySection(
                id = 8,
                title = "8. HAK-HAK PENGGUNA (KENDALI ATAS DATA ANDA)",
                icon = Icons.Default.ManageAccounts,
                summary = "Hak Akses, Hak Koreksi, Hak Penghapusan Akun (Right to be Forgotten), & Pencabutan.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Tergantung pada yurisdiksi tempat Anda tinggal, Anda memiliki hak-hak berikut terkait data Anda:"
                    ),
                    PolicyContentBlock.BulletItem(
                        "Hak Akses:",
                        "Meminta salinan data pribadi yang kami simpan tentang Anda."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Hak Koreksi:",
                        "Memperbarui atau memperbaiki informasi yang tidak akurat pada profil Anda."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Hak Penghapusan (\"Right to be Forgotten\"):",
                        "Anda dapat meminta kami untuk menghapus akun dan data pribadi Anda dari sistem kami dengan menghubungi layanan dukungan. Setelah penghapusan, Anda mungkin kehilangan riwayat konsultasi dan tiket yang tersisa."
                    ),
                    PolicyContentBlock.BulletItem(
                        "Pencabutan Persetujuan:",
                        "Anda dapat mencabut persetujuan penggunaan data kapan saja dengan berhenti menggunakan dan menghapus Aplikasi dari perangkat Anda."
                    )
                )
            ),
            PolicySection(
                id = 9,
                title = "9. PRIVASI ANAK-ANAK",
                icon = Icons.Default.EscalatorWarning,
                summary = "Layanan hanya untuk usia 18 tahun ke atas.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Aplikasi Kelyra tidak ditujukan untuk anak-anak di bawah usia 18 tahun. Kami tidak secara sadar mengumpulkan informasi pribadi dari siapa pun yang berusia di bawah 18 tahun. Jika kami mengetahui bahwa kami telah mengumpulkan data dari pengguna di bawah batas usia ini tanpa persetujuan orang tua/wali yang sah, kami akan mengambil langkah untuk menghapus informasi tersebut sesegera mungkin."
                    )
                )
            ),
            PolicySection(
                id = 10,
                title = "10. PERUBAHAN PADA KEBIJAKAN PRIVASI INI",
                icon = Icons.Default.Update,
                summary = "Pemberitahuan perubahan berkala di dalam aplikasi dan email.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Kami berhak untuk memperbarui atau memodifikasi Kebijakan Privasi ini kapan saja untuk mencerminkan perubahan pada praktik data kami atau kepatuhan terhadap hukum baru. Kami akan memberi tahu Anda mengenai perubahan material melalui pemberitahuan di dalam Aplikasi atau melalui email (jika tersedia). Penggunaan berkelanjutan atas Aplikasi setelah perubahan tersebut merupakan bentuk persetujuan Anda terhadap Kebijakan Privasi yang direvisi."
                    )
                )
            ),
            PolicySection(
                id = 11,
                title = "11. HUBUNGI KAMI",
                icon = Icons.Default.ContactSupport,
                summary = "Saluran bantuan, email perwakilan, dan pusat keluhan padepokan.",
                content = listOf(
                    PolicyContentBlock.Paragraph(
                        "Jika Anda memiliki pertanyaan, kekhawatiran, atau keluhan terkait Kebijakan Privasi ini atau cara kami menangani data Anda, silakan hubungi Tim Dukungan kami:"
                    ),
                    PolicyContentBlock.HighlightBox(
                        title = "Saluran Bantuan Resmi Kelyra",
                        items = listOf(
                            "Email Dukungan: support@kelyra.app / oracle@kelyra.com",
                            "Layanan Bantuan Padepokan: Pusat Bantuan Terpadu Kelyra App",
                            "Tanggapan: Tim kami meninjau setiap permohonan dalam waktu 1x24 jam kerja."
                        )
                    )
                )
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isId) "Kebijakan Privasi & Ketentuan" else "Privacy Policy & Terms",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Text(
                            text = "Dokumen Resmi Padepokan Kelyra",
                            fontSize = 11.sp,
                            color = MysticGoldAccent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = KelyraGoldenYellow
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MysticalSurface
                )
            )
        },
        bottomBar = {
            if (onAcceptAndReturn != null) {
                Surface(
                    color = MysticalSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MysticalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Kembali", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = onAcceptAndReturn,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KelyraPlumPurple),
                            modifier = Modifier
                                .weight(2f)
                                .border(1.dp, KelyraGoldenYellow, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = KelyraGoldenYellow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Setujui & Lanjutkan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextCream
                            )
                        }
                    }
                }
            }
        },
        containerColor = MysticalDarkBg
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HEADER BANNER
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = KelyraPlumPurple.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, KelyraGoldenYellow.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(KelyraGoldenYellow.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = KelyraGoldenYellow,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "KEBIJAKAN PRIVASI (PRIVACY POLICY) KELYRA",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = KelyraGoldenYellow
                                )
                                Text(
                                    text = "Perlindungan Data Spiritual & Tata Tertib Peziarah",
                                    fontSize = 11.sp,
                                    color = TextCream
                                )
                            }
                        }

                        HorizontalDivider(
                            color = KelyraGoldenYellow.copy(alpha = 0.3f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Tanggal Efektif:",
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                                Text(
                                    text = "21 Agustus 2026",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticGoldAccent
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Terakhir Diperbarui:",
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                                Text(
                                    text = "21 Agustus 2026",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticGoldAccent
                                )
                            }
                        }
                    }
                }
            }

            // QUICK JUMP NAV ROW
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Lompat Cepat ke Bagian Pasal:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MysticPurpleLight
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sections) { sec ->
                            val isSelected = selectedQuickNav == sec.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedQuickNav = sec.id
                                    coroutineScope.launch {
                                        // Index 0: Header, 1: Quick Jump, 2 onwards: Sections
                                        val targetIndex = 2 + (sec.id - 1)
                                        listState.animateScrollToItem(targetIndex)
                                    }
                                },
                                label = {
                                    Text(
                                        text = "Bab ${sec.id}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = sec.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MysticalSurface,
                                    labelColor = TextCream,
                                    iconColor = MysticGoldAccent,
                                    selectedContainerColor = KelyraPlumPurple,
                                    selectedLabelColor = KelyraGoldenYellow,
                                    selectedLeadingIconColor = KelyraGoldenYellow
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = if (isSelected) KelyraGoldenYellow else MysticalCardBorder,
                                    selectedBorderColor = KelyraGoldenYellow,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.5.dp,
                                    enabled = true,
                                    selected = isSelected
                                )
                            )
                        }
                    }
                }
            }

            // SECTIONS LIST
            items(sections, key = { it.id }) { sec ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            if (sec.id == 7) 1.5.dp else 1.dp,
                            if (sec.id == 7) MysticCoral.copy(alpha = 0.8f) else MysticalCardBorder,
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (sec.id == 7) MysticCoral.copy(alpha = 0.2f)
                                        else MysticPurpleDeep
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = sec.icon,
                                    contentDescription = null,
                                    tint = if (sec.id == 7) MysticCoral else MysticGoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sec.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sec.id == 7) MysticCoral else KelyraGoldenYellow
                                )
                                Text(
                                    text = sec.summary,
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MysticalCardBorder.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )

                        // Section Content Blocks
                        sec.content.forEach { block ->
                            when (block) {
                                is PolicyContentBlock.Paragraph -> {
                                    Text(
                                        text = block.text,
                                        fontSize = 12.sp,
                                        color = TextCream,
                                        lineHeight = 18.sp
                                    )
                                }
                                is PolicyContentBlock.SubHeading -> {
                                    Text(
                                        text = block.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MysticGoldBright,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                is PolicyContentBlock.BulletItem -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "• ",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = KelyraGoldenYellow
                                        )
                                        Column {
                                            if (block.prefix.isNotBlank()) {
                                                Text(
                                                    text = block.prefix,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MysticGoldAccent
                                                )
                                            }
                                            Text(
                                                text = block.body,
                                                fontSize = 12.sp,
                                                color = TextCream,
                                                lineHeight = 17.sp
                                            )
                                        }
                                    }
                                }
                                is PolicyContentBlock.WarningBox -> {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MysticCoral.copy(alpha = 0.15f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, MysticCoral, RoundedCornerShape(12.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ReportProblem,
                                                    contentDescription = null,
                                                    tint = MysticCoral,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = block.title,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = MysticCoral
                                                )
                                            }
                                            Text(
                                                text = block.message,
                                                fontSize = 11.sp,
                                                color = TextCream,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                                is PolicyContentBlock.HighlightBox -> {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MysticPurpleDeep.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, MysticGoldAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = block.title,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = KelyraGoldenYellow
                                            )
                                            block.items.forEach { item ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MysticGoldAccent,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .padding(top = 2.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = item,
                                                        fontSize = 11.sp,
                                                        color = TextCream,
                                                        lineHeight = 16.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // FOOTER SIGN OFF
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Padepokan Spiritual Kelyra © 2026",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MysticPurpleLight
                    )
                    Text(
                        text = "Semua Hak Dilindungi Undang-Undang",
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
