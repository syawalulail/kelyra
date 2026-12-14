package com.example.kelyra.ui.components

import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.kelyra.R
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MysticalLoadingOverlay(
    mantraIndex: Int,
    language: String = "id",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mantras = KelyraStrings.loadingMantras(language)
    val currentMantra = if (mantras.isNotEmpty()) {
        mantras[mantraIndex % mantras.size]
    } else {
        "Membaca isyarat semesta..."
    }

    // Susulan Fase 3 (2026-09-17) -- ditemukan sambil memasang partikel ambient:
    // cincin berputar, glow berdenyut, dan pulsa GIF pusat di layar ini SUDAH
    // ADA sejak awal tapi TIDAK PERNAH menghormati "hapus animasi" perangkat --
    // beda dari BabakPengakuanOverlay yang sudah benar. Layar ini justru yang
    // paling lama ditatap diam (proses AI bisa berpuluh detik), jadi paling
    // penting dibenahi. Pola pemeriksaannya disalin persis dari BabakPengakuanOverlay
    // supaya satu konvensi dipakai konsisten di seluruh app, bukan reimplementasi beda.
    val skalaAnimasi = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val kurangiGerak = skalaAnimasi == 0f

    val infiniteTransition = rememberInfiniteTransition(label = "mystic_anim")

    val pulseScale = if (kurangiGerak) 1f else infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    ).value

    val auraAlpha = if (kurangiGerak) 0.65f else infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura"
    ).value

    val rotationAngle = if (kurangiGerak) 0f else infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    ).value

    // Susulan 2026-09-04 -- BUG NYATA dilaporkan: proses AI sungguhan (terutama
    // Tahap 2 dengan mode nalar) sering jauh melewati siklus mantra pertama (dulu
    // 10 detik tetap) -- mantraIndex sekarang TERUS naik tanpa batas selama
    // ritual berlangsung (lihat MainViewModel.startRitual()), bukan berhenti di 4.
    // sedangSiklusPertama membedakan dua rasa: siklus PERTAMA (index < jumlah
    // mantra) masih punya progress DETERMINATE (0->100%, terasa seperti tahapan
    // nyata), siklus KEDUA dst. (proses ternyata butuh lebih lama dari biasanya)
    // beralih ke INDETERMINATE -- pola baku Material Design untuk durasi yang
    // genuinely tidak diketahui, jujur secara visual alih-alih berpura-pura masih
    // "0-100%" padahal sudah lama lewat 100% yang sebenarnya cuma dugaan.
    val jumlahMantra = mantras.size.coerceAtLeast(1)
    val sedangSiklusPertama = mantraIndex < jumlahMantra
    val animatedProgress by animateFloatAsState(
        targetValue = ((mantraIndex % jumlahMantra) + 1) / jumlahMantra.toFloat(),
        animationSpec = tween(1800, easing = FastOutSlowInEasing),
        label = "progress"
    )

    val imageLoader = coil.ImageLoader.Builder(context)
        .components {
            if (Build.VERSION.SDK_INT >= 28) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
        .build()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg.copy(alpha = 0.95f)),
        contentAlignment = Alignment.Center
    ) {
        // Susulan Fase 3 -- partikel ambient, lapisan PALING BELAKANG (di bawah
        // lingkaran mistik & mantra). Layar ini generik (tidak tahu dukun mana
        // yang aktif -- lihat signature fungsi, tak ada parameter dukun), jadi
        // sengaja pakai sprite netral (debu + kabut) yang katalog aset sendiri
        // menandai "dipakai semua dukun, tidak terikat karakter manapun" --
        // bukan pilihan sembarangan.
        AmbientParticles(kurangiGerak = kurangiGerak, waktuTotalMs = 22000)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Mystical Animated Container
            Box(
                modifier = Modifier
                    .size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background radial glow
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .alpha(auraAlpha)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    KelyraElectricViolet.copy(alpha = 0.7f),
                                    KelyraGoldenYellow.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Rotating Sacred Geometry Ring Canvas
                Canvas(modifier = Modifier.size(190.dp).rotate(rotationAngle)) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val radius = size.minDimension / 2 - 8f

                    drawCircle(
                        color = KelyraGoldenYellow.copy(alpha = 0.4f),
                        radius = radius,
                        style = Stroke(width = 2f)
                    )

                    // 8 Celestial Orbit Nodes
                    for (i in 0 until 8) {
                        val angle = (i * Math.PI / 4).toFloat()
                        val nx = center.x + radius * cos(angle)
                        val ny = center.y + radius * sin(angle)
                        drawCircle(
                            color = if (i % 2 == 0) KelyraGoldenYellow else KelyraElectricViolet,
                            radius = if (i % 2 == 0) 4f else 3f,
                            center = Offset(nx, ny)
                        )
                    }
                }

                // Counter-Rotating Inner Ring
                Canvas(modifier = Modifier.size(150.dp).rotate(-rotationAngle * 1.5f)) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val radius = size.minDimension / 2 - 6f
                    drawCircle(
                        color = MysticPurpleLight.copy(alpha = 0.35f),
                        radius = radius,
                        style = Stroke(width = 1.5f)
                    )
                }

                // Official Animated GIF Center
                Card(
                    shape = CircleShape,
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .size((120 * pulseScale).dp)
                        .border(
                            2.dp,
                            Brush.sweepGradient(
                                listOf(
                                    KelyraGoldenYellow,
                                    KelyraElectricViolet,
                                    KelyraMint,
                                    KelyraGoldenYellow
                                )
                            ),
                            CircleShape
                        )
                        .shadow(16.dp, CircleShape, spotColor = KelyraGoldenYellow)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(R.raw.kelyra_loading_center)
                                .crossfade(true)
                                .build(),
                            imageLoader = imageLoader,
                            contentDescription = "Animasi Loading Resmi Kelyra",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Animated Mantra Text with smooth transitions
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(56.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentMantra,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(500)) + slideInVertically { height -> height / 3 })
                            .togetherWith(fadeOut(animationSpec = tween(350)) + slideOutVertically { height -> -height / 3 })
                    },
                    label = "mantra_text_anim"
                ) { mantraText ->
                    Text(
                        text = mantraText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MysticGoldBright,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = KelyraStrings.t("mantra_footer", language),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Susulan 2026-09-04 -- lihat catatan sedangSiklusPertama di atas. Siklus
            // pertama tetap progress bar DETERMINATE lama (0->100%, jeda minimum
            // ~10 detik terasa seperti tahapan nyata). Begitu proses genuinely lebih
            // lama dari itu, beralih ke bentuk INDETERMINATE bawaan Material -- animasi
            // bergerak terus-menerus tanpa pernah "selesai" secara visual, sinyal jujur
            // bahwa app masih bekerja, bukan mengulang 0->100% yang terlihat seperti
            // maju-mundur/rusak kalau progress-nya diulang begitu saja.
            if (sedangSiklusPertama) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = MysticGoldAccent,
                    trackColor = MysticalSurfaceLight,
                    modifier = Modifier
                        .width(200.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = MysticGoldAccent,
                    trackColor = MysticalSurfaceLight,
                    modifier = Modifier
                        .width(200.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = KelyraStrings.t("mantra_still_working", language),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Susulan Fase 3 -- satu partikel, posisi/ukuran/kecepatan ditentukan tangan
 * (bukan acak saat runtime, supaya rendernya konsisten & murah dites) tapi
 * frekuensi & fase SENGAJA beda-beda per partikel -- persis anjuran katalog
 * aset ("duplikat gambar ini enam kali dengan ukuran dan putaran berbeda-beda"),
 * supaya tidak terlihat bergerak serentak/robotik.
 */
private data class SpekPartikel(
    @DrawableRes val drawable: Int,
    val xFrac: Float,      // posisi dasar horizontal, 0..1 dari lebar layar
    val yFrac: Float,      // posisi dasar vertikal, 0..1 dari tinggi layar
    val ukuran: Dp,
    val alphaDasar: Float,
    val frekuensi: Float,  // makin besar makin cepat mengambang naik-turun
    val fase: Float,       // pergeseran awal (radian), mencegah gerak serentak
    val amplitudo: Dp      // seberapa jauh mengambang dari titik dasar
)

// Campuran debu (netral) + kabut (tenang) -- dua-duanya ditandai "dipakai semua
// dukun" di katalog aset. Sengaja TANPA bara (bertema tegang/hangat) -- layar
// tunggu bukan tempat yang tepat untuk kesan tegang.
private val PARTIKEL_LOADING = listOf(
    SpekPartikel(R.drawable.partikel_debu, 0.12f, 0.16f, 30.dp, 0.30f, 1.0f, 0.0f, 14.dp),
    SpekPartikel(R.drawable.partikel_kabut, 0.86f, 0.12f, 70.dp, 0.16f, 0.4f, 1.1f, 10.dp),
    SpekPartikel(R.drawable.partikel_debu, 0.80f, 0.28f, 18.dp, 0.35f, 1.6f, 2.3f, 12.dp),
    SpekPartikel(R.drawable.partikel_debu, 0.18f, 0.78f, 24.dp, 0.28f, 0.8f, 3.7f, 16.dp),
    SpekPartikel(R.drawable.partikel_kabut, 0.14f, 0.88f, 56.dp, 0.14f, 0.35f, 4.4f, 8.dp),
    SpekPartikel(R.drawable.partikel_debu, 0.92f, 0.82f, 16.dp, 0.32f, 1.3f, 5.5f, 18.dp),
    SpekPartikel(R.drawable.partikel_debu, 0.50f, 0.08f, 20.dp, 0.24f, 1.1f, 0.6f, 12.dp),
    SpekPartikel(R.drawable.partikel_kabut, 0.55f, 0.92f, 50.dp, 0.12f, 0.3f, 2.9f, 9.dp)
)

/**
 * Partikel ambient di belakang lingkaran mistik. Satu jam animasi bersama
 * (bukan 8 AnimationState terpisah) -- tiap partikel cuma menurunkan posisinya
 * dari `sin(waktu * frekuensi + fase)` miliknya sendiri, jadi murah dirender
 * walau jumlahnya banyak.
 *
 * `kurangiGerak = true` -> `waktu` dipatok 0f, partikel diam total di posisi
 * dasarnya (bukan dihilangkan -- tetap ada sebagai elemen atmosfer statis,
 * cuma tidak bergerak), konsisten dengan pola yang sama di BabakPengakuanOverlay.
 */
@Composable
private fun AmbientParticles(kurangiGerak: Boolean, waktuTotalMs: Int, modifier: Modifier = Modifier) {
    val waktu = if (kurangiGerak) {
        0f
    } else {
        val transisiPartikel = rememberInfiniteTransition(label = "partikel_waktu")
        transisiPartikel.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(waktuTotalMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waktu"
        ).value
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val lebar = maxWidth
        val tinggi = maxHeight
        PARTIKEL_LOADING.forEach { p ->
            val ambang = sin(waktu * p.frekuensi + p.fase)
            val offsetY = p.amplitudo * ambang
            Image(
                painter = painterResource(id = p.drawable),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = lebar * p.xFrac - p.ukuran / 2,
                        y = tinggi * p.yFrac - p.ukuran / 2 + offsetY
                    )
                    .size(p.ukuran)
                    .alpha(p.alphaDasar)
            )
        }
    }
}
