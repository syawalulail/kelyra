package com.example.kelyra.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kelyra.ui.theme.*

object KelyraAssetSources {
    const val TITLE_CARD_DRIVE_URL = "https://drive.google.com/file/d/1RdPBnziu6Q3ghMpr7ir3tK3ZlyGCrx-o/view?usp=drive_link"
    const val TITLE_CARD_DIRECT_URL = "https://drive.google.com/uc?export=download&id=1RdPBnziu6Q3ghMpr7ir3tK3ZlyGCrx-o"

    const val LOGO_DRIVE_URL = "https://drive.google.com/file/d/1LmlBe85LZIQIFK0rTWJzJEKtNws2mzKV/view?usp=drive_link"
    const val LOGO_DIRECT_URL = "https://drive.google.com/uc?export=download&id=1LmlBe85LZIQIFK0rTWJzJEKtNws2mzKV"

    const val LOADING_ANIMATION_DRIVE_URL = "https://drive.google.com/file/d/1QuUBHw3ajmCShwEzj3LjQJ_UaLouMkzl/view?usp=drive_link"
    const val LOADING_ANIMATION_DIRECT_URL = "https://drive.google.com/uc?export=download&id=1QuUBHw3ajmCShwEzj3LjQJ_UaLouMkzl"
}

enum class KelyraPillar(
    val title: String,
    val subtitle: String,
    val descId: String,
    val descEn: String,
    val color: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    SELF(
        title = "Kelyra Self",
        subtitle = "Self-Discovery",
        descId = "Mengenal potensi jiwa, rahasia kelahiran, dan takdir sejati dirimu.",
        descEn = "Discover your inner potential, birth alignment, and true life destiny.",
        color = KelyraPlumPurple,
        icon = Icons.Default.Visibility
    ),
    MATCH(
        title = "Kelyra Match",
        subtitle = "Compatibility & Love",
        descId = "Analisis kecocokan energi batin, keharmonisan asmara, dan jodoh.",
        descEn = "Harmonious soulmate matching, love chemistry, and relationship bond.",
        color = KelyraCoralPink,
        icon = Icons.Default.Favorite
    ),
    WORK(
        title = "Kelyra Work",
        subtitle = "Career & Growth",
        descId = "Arah langkah karir, momentum finansial, dan potensi rezeki masa depan.",
        descEn = "Career path guidance, financial momentum, and prosperity cycles.",
        color = KelyraMint,
        icon = Icons.Default.TrendingUp
    ),
    BUSINESS(
        title = "Kelyra Business",
        subtitle = "Strategy & Success",
        descId = "Momentum tepat membuka usaha, strategi hoki, dan perlindungan energi.",
        descEn = "Best timing for ventures, strategic luck, and spiritual clarity.",
        color = KelyraGoldenYellow,
        icon = Icons.Default.Stars
    ),
    SOCIAL(
        title = "Kelyra Social",
        subtitle = "Connections",
        descId = "Memahami aura pertemanan, relasi keluarga, dan dinamika sosial.",
        descEn = "Understanding social aura, family harmony, and meaningful bonds.",
        color = Color(0xFF38BDF8),
        icon = Icons.Default.ChatBubble
    )
}

/**
 * Main Kelyra Logo — official artwork (mascot + "kelyra" wordmark + tagline baked into
 * one image, see res/drawable-nodpi/kelyra_logo_full.png).
 *
 * NOTE: the tagline text is baked into the artwork itself in English ("Know yourself.
 * Connect better.") and is no longer generated from the [tagline] parameter — the old
 * version rendered a separately-coded, localized tagline pill below a mascot-only vector
 * icon. [tagline] is kept as a parameter (used for the image's contentDescription, and
 * still passed a localized string by callers) so this can be re-split into
 * image+translated-caption later if Indonesian-locale users should see a translated
 * tagline instead of the artwork's baked-in English one.
 */
@Composable
fun KelyraMainLogo(
    modifier: Modifier = Modifier,
    tagline: String = "Know yourself. Connect better."
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.example.kelyra.R.drawable.kelyra_logo_full),
            contentDescription = "Kelyra — $tagline",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(503f / 419f) // native aspect ratio of kelyra_logo_full.png
        )
    }
}

/**
 * Rich Animated Character Hero Display (The Oracle Kelyra with glowing crystal ball mascot)
 */
@Composable
fun KelyraCharacterHero(
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    onBallClick: (() -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_anim")

    // Pulsing Crystal Ball Glow & Aura
    val ballPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3B1868),
                        Color(0xFF1F0B3D),
                        Color(0xFF0F0422)
                    )
                )
            )
            .border(2.dp, KelyraGoldenYellow.copy(alpha = glowAlpha), RoundedCornerShape(32.dp))
            .shadow(16.dp, RoundedCornerShape(32.dp), spotColor = KelyraElectricViolet)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        // Glowing Aura Effect behind mascot
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.radialGradient(
                        listOf(
                            KelyraElectricViolet.copy(alpha = 0.35f * ballPulse),
                            Color.Transparent
                        )
                    )
                )
        )

        // Mascot Official Image
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.example.kelyra.R.drawable.kelyra_mascot_icon),
            contentDescription = "Eyang Kelyra Official Mascot Logo",
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
        )
    }
}

private fun drawSparkleStar(drawScope: DrawScope, center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        quadraticTo(center.x, center.y, center.x + size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + size)
        quadraticTo(center.x, center.y, center.x - size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - size)
        close()
    }
    drawScope.drawPath(path, color)
}

private fun drawHeartConstellation(drawScope: DrawScope, center: Offset, size: Float, color: Color) {
    // 5 connected star points forming a glowing heart inside the crystal ball
    val p1 = Offset(center.x, center.y + size * 0.8f) // bottom tip
    val p2 = Offset(center.x - size, center.y)       // left lobe
    val p3 = Offset(center.x - size * 0.5f, center.y - size * 0.7f) // top left
    val p4 = Offset(center.x, center.y - size * 0.2f) // middle dip
    val p5 = Offset(center.x + size * 0.5f, center.y - size * 0.7f) // top right
    val p6 = Offset(center.x + size, center.y)       // right lobe

    val points = listOf(p1, p2, p3, p4, p5, p6)

    // Lines connecting stars
    drawScope.drawLine(color.copy(alpha = 0.7f), p1, p2, strokeWidth = 2f)
    drawScope.drawLine(color.copy(alpha = 0.7f), p2, p3, strokeWidth = 2f)
    drawScope.drawLine(color.copy(alpha = 0.7f), p3, p4, strokeWidth = 2f)
    drawScope.drawLine(color.copy(alpha = 0.7f), p4, p5, strokeWidth = 2f)
    drawScope.drawLine(color.copy(alpha = 0.7f), p5, p6, strokeWidth = 2f)
    drawScope.drawLine(color.copy(alpha = 0.7f), p6, p1, strokeWidth = 2f)

    // Glowing Star Nodes
    points.forEach { pt ->
        drawScope.drawCircle(color, radius = 3.5f, center = pt)
    }
}
