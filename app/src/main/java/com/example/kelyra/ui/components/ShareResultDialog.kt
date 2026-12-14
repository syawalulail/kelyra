package com.example.kelyra.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.ReadingResult
import com.example.kelyra.data.model.formatFullReadingManuscript
import com.example.kelyra.ui.theme.*

@Composable
fun ShareResultDialog(
    dukun: Dukun,
    result: ReadingResult,
    isClaimedThisMonth: Boolean,
    birthDate: String = "",
    targetBirthDate: String = "",
    gender: String = "",
    onDismiss: () -> Unit,
    onShareTriggered: (platform: String) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var isCopied by remember { mutableStateOf(false) }

    // Generate complete, comprehensive reading manuscript text
    val fullManuscript = remember(dukun, result, birthDate, targetBirthDate, gender) {
        formatFullReadingManuscript(
            dukun = dukun,
            result = result,
            birthDate = birthDate,
            targetBirthDate = targetBirthDate,
            gender = gender
        )
    }

    fun executeCopyFullText() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Naskah Ramalan Kelyra", fullManuscript)
        clipboard.setPrimaryClip(clip)
        isCopied = true
        onShareTriggered("Salin Seluruh Naskah")
        Toast.makeText(context, "Seluruh naskah ramalan berhasil disalin ke papan klip!", Toast.LENGTH_SHORT).show()
    }

    fun executeNativeShare() {
        onShareTriggered("Bagikan Naskah")
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Peta Batin & Wangsit Padepokan Kelyra - ${result.title}")
            putExtra(Intent.EXTRA_TEXT, fullManuscript)
        }
        val shareIntent = Intent.createChooser(sendIntent, "Bagikan Seluruh Naskah Ramalan")
        context.startActivity(shareIntent)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.verticalGradient(
                            listOf(KelyraGoldenYellow, KelyraElectricViolet, KelyraCoralPink)
                        )
                    ),
                    RoundedCornerShape(26.dp)
                )
                .shadow(24.dp, spotColor = KelyraElectricViolet)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(scrollState)
            ) {
                // Header with Title & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bagikan Seluruh Naskah",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = KelyraWarmCream
                        )
                        Text(
                            text = "Naskah lengkap hasil ramalan siap disalin atau dibagikan",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MysticalSurfaceLight)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = KelyraWarmCream,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Monthly Bonus Ticket Indicator Banner
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isClaimedThisMonth) Color(0xFF1E1435) else Color(0xFF132D25)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isClaimedThisMonth) KelyraElectricViolet.copy(alpha = 0.5f) else KelyraMint.copy(alpha = 0.8f),
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isClaimedThisMonth) "✅" else "🎁",
                            fontSize = 22.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isClaimedThisMonth) "Hadiah Bulan Ini Sudah Diambil" else "Misi Bulanan: +1 Tiket Gratis",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isClaimedThisMonth) KelyraGoldenYellow else KelyraMint
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "1x / Bulan",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraWarmCream
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isClaimedThisMonth)
                                    "Kamu sudah klaim bonus tiket bulan ini. Tersedia kembali awal bulan depan!"
                                else
                                    "Salin atau bagikan seluruh naskah ramalan ini untuk klaim 1 tiket gratis!",
                                fontSize = 11.sp,
                                color = KelyraWarmCream.copy(alpha = 0.85f),
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Action 1: SHARE BUTTON (Native Android Share Chooser)
                Button(
                    onClick = { executeNativeShare() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(10.dp, RoundedCornerShape(16.dp), spotColor = KelyraMint)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0F766E), Color(0xFF059669), Color(0xFF10B981))
                            ),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Bagikan",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Bagikan Naskah Ramalan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Primary Action 2: COPY ALL RESULTS BUTTON (Papan Klip)
                OutlinedButton(
                    onClick = { executeCopyFullText() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isCopied) KelyraMint.copy(alpha = 0.15f) else MysticalSurfaceLight,
                        contentColor = if (isCopied) KelyraMint else KelyraGoldenYellow
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (isCopied) KelyraMint else KelyraGoldenYellow.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                            contentDescription = "Salin",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isCopied) "Seluruh Naskah Berhasil Disalin!" else "Salin Seluruh Naskah Ramalan",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Full Manuscript Text Preview Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📜 Pratinjau Seluruh Naskah:",
                        style = MaterialTheme.typography.titleSmall,
                        color = KelyraGoldenYellow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${fullManuscript.lines().size} Baris Naskah Lengkap",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0D0618),
                    border = BorderStroke(1.dp, MysticalCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = fullManuscript,
                            fontSize = 11.sp,
                            color = KelyraWarmCream.copy(alpha = 0.85f),
                            lineHeight = 16.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Naskah mencakup seluruh rincian analisis, sapaan pembuka, lapis batin, arahan langkah, kartu POV, dan maklumat.",
                    fontSize = 11.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
