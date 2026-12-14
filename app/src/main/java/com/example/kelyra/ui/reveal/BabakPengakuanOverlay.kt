package com.example.kelyra.ui.reveal

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.ui.components.KelyraIconRegistry
import com.example.kelyra.ui.theme.MysticGoldAccent
import com.example.kelyra.ui.theme.MysticalDarkBg
import com.example.kelyra.ui.theme.TextCream
import com.example.kelyra.ui.theme.TextMuted
import kotlin.math.sin

/**
 * Susulan 2026-09-06 — Babak Pengakuan, adegan 1 & 2.
 *
 * Keputusan APA yang tampil ada di [RencanaPengakuan] (murni & teruji);
 * berkas ini cuma menggambarnya. Empat penyempurnaan tinjauan ulang yang
 * bersifat interaksi diterjemahkan di sini:
 *
 * - **(4) Tidak pernah maju sendiri.** Perpindahan antar adegan HANYA lewat
 *   ketukan. Batas waktu yang tidak bisa dikendalikan pengguna melanggar
 *   WCAG 2.2.1/2.2.2, dan yang paling dirugikan justru pembaca lambat —
 *   di kalimat paling penting dalam bacaan yang sudah mereka bayar.
 *   Animasi DI DALAM satu adegan (pudar masuk) tetap boleh, itu bukan
 *   batas waktu: tidak ada yang hilang kalau dilewatkan.
 * - **(5) Bisa dijangkau pembaca layar & terlihat mata.** Area ketuk
 *   selayar penuh tanpa elemen nyata tidak diumumkan TalkBack sama sekali,
 *   dan pengguna awas pun tidak tahu layarnya bisa diketuk. Jadi: satu
 *   simpul semantik dengan deskripsi + label aksi, PLUS petunjuk teks
 *   yang benar-benar terlihat.
 * - **(6) Ini hasil yang mulai tampil, bukan gerbang sebelum hasil.**
 *   Muncul seketika begitu hasil ada, dan naskah lengkap selalu tercapai
 *   dalam maksimal dua ketukan.
 * - **(8) Kontras teks dijamin oleh kode, bukan keberuntungan ilustrasi.**
 *   Lapisan gelap bergradasi selalu dipasang di belakang teks, apa pun
 *   terang-gelapnya potret yang dipakai.
 *
 * Menghormati setelan "hapus animasi" perangkat lewat `ANIMATOR_DURATION_SCALE`
 * (cara baku Android, berlaku di semua level API).
 */
@Composable
fun BabakPengakuanOverlay(
    rencana: RencanaPengakuan,
    dukun: Dukun,
    isId: Boolean,
    onSelesai: () -> Unit
) {
    if (rencana.langsungKeNaskah) return

    // rememberSaveable, BUKAN remember: memutar layar di tengah adegan tidak
    // boleh melempar pengguna kembali ke adegan pertama.
    var adegan by rememberSaveable { mutableIntStateOf(1) }

    val context = LocalContext.current
    val skalaAnimasi = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val durasiPudar = if (skalaAnimasi == 0f) 0 else 420

    // Susulan Fase 4 -- 3 lapis latar (jauh/tengah/dekat) hanyut lambat di
    // belakang potret. BUKAN scroll-parallax (layar ini tap-untuk-lanjut, tak
    // ada gesture scroll) -- gerakannya dari waktu, teknik yang sama seperti
    // partikel loading (Fase 3): satu jam animasi dibaca lewat `graphicsLayer`
    // per lapis (bukan `by`-destructure di scope composable) supaya update
    // per-frame cuma memicu draw ulang, bukan rekomposisi seluruh pohon.
    // `kurangiGerak` memakai skalaAnimasi yang SUDAH dihitung di atas -- satu
    // sumber kebenaran, bukan pemeriksaan kedua yang bisa diam-diam menyimpang.
    val kurangiGerak = skalaAnimasi == 0f
    val waktuLatar: State<Float> = if (kurangiGerak) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val transisiLatar = rememberInfiniteTransition(label = "latar_waktu")
        transisiLatar.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(26000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waktu_latar"
        )
    }

    val lanjut = {
        val adaAdegan2 = rencana.tampilkanAdegan2
        when {
            adegan == 1 && adaAdegan2 -> adegan = 2
            else -> onSelesai()
        }
    }

    val petunjuk = if (isId) "Ketuk untuk lanjut" else "Tap to continue"
    val deskripsiLayar = if (isId) {
        "Bagian pembuka bacaan. Ketuk di mana saja untuk lanjut."
    } else {
        "Opening passage of your reading. Tap anywhere to continue."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
            // (5) satu simpul semantik yang benar-benar diumumkan + label aksi,
            // menggantikan area ketuk tak terlihat yang senyap bagi TalkBack.
            .semantics(mergeDescendants = true) {
                contentDescription = deskripsiLayar
                onClick(label = petunjuk) { lanjut(); true }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = lanjut
            )
    ) {
        // Susulan Fase 4 -- 3 lapis latar, SEBELUM potret (jadi tergambar di
        // belakangnya). Urutan jauh->tengah->dekat, makin ke depan makin besar
        // amplitudo hanyutnya (kesan kedalaman) tapi semuanya tetap sangat
        // halus -- brief katalog eksplisit melarang latar menarik perhatian
        // lebih dari wajah dukun. `null` (dukunId tak dikenal, mis. entri admin
        // custom) -> lapis itu dilewati diam-diam, potret tetap tampil normal
        // di atas latar gelap polos seperti sebelum fase ini.
        KelyraIconRegistry.latarJauh(dukun.dukunId)?.let { id ->
            Image(
                painter = painterResource(id = id),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { translationY = 5.dp.toPx() * sin(waktuLatar.value * 0.5f) }
            )
        }
        KelyraIconRegistry.latarTengah(dukun.dukunId)?.let { id ->
            Image(
                painter = painterResource(id = id),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { translationY = 9.dp.toPx() * sin(waktuLatar.value * 0.75f + 1.4f) }
            )
        }
        KelyraIconRegistry.latarDekat(dukun.dukunId)?.let { id ->
            Image(
                painter = painterResource(id = id),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.72f)
                    .align(Alignment.TopCenter)
                    .alpha(0.7f)
                    .graphicsLayer { translationY = 14.dp.toPx() * sin(waktuLatar.value * 1.1f + 3.0f) }
            )
        }

        // Susulan 2026-09-17 -- potret 1440x1920 sudah tersedia (drawable-nodpi
        // <id>_portrait.png), jadi tidak lagi memakai avatar sebagai placeholder.
        // Diturunkan dari dukun.img (bukan field baru) supaya skema Dukun/Firestore
        // tidak perlu disentuh -- resource avatar & portrait sengaja diberi nama
        // paralel (<id>_avatar / <id>_portrait) persis untuk substitusi string ini.
        AsyncImage(
            model = dukun.img.replace("_avatar", "_portrait"),
            contentDescription = null, // dekoratif: maknanya sudah di simpul semantik induk
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .align(Alignment.TopCenter)
                .alpha(0.55f)
        )

        // (8) Scrim wajib -- kontras teks tidak boleh bergantung pada seberapa
        // gelap ilustrasi yang kebetulan dipakai.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to MysticalDarkBg.copy(alpha = 0.35f),
                        0.45f to MysticalDarkBg.copy(alpha = 0.82f),
                        1f to MysticalDarkBg
                    )
                )
        )

        val alphaTeks by animateFloatAsState(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durasiPudar, easing = LinearEasing),
            label = "pudar-teks-adegan-$adegan"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start
        ) {
            if (adegan == 1) {
                Text(
                    text = rencana.kalimatAdegan1,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextCream,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 34.sp,
                    modifier = Modifier.alpha(alphaTeks)
                )
            } else {
                rencana.serpihAdegan2.forEachIndexed { i, serpih ->
                    if (i > 0) Spacer(modifier = Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .size(5.dp)
                                .background(MysticGoldAccent, androidx.compose.foundation.shape.CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = serpih,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextCream,
                            lineHeight = 26.sp,
                            modifier = Modifier.alpha(alphaTeks)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // (5) petunjuk yang BENAR-BENAR terlihat -- bukan cuma untuk pembaca
            // layar. Tanpa ini, pengguna awas pun tidak tahu layarnya bisa diketuk.
            Text(
                text = petunjuk,
                fontSize = 12.sp,
                color = TextMuted,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
