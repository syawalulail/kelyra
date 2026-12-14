package com.example.kelyra.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.kelyra.data.model.Consultation
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.User
import com.example.kelyra.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

@Composable
fun FortuneCardDialog(
    consultation: Consultation,
    dukun: Dukun,
    currentUser: User?,
    onDismiss: () -> Unit,
    onShareTriggered: ((platform: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    var selectedTheme by remember { mutableStateOf(FortuneCardTheme.OBSIDIAN_GOLD) }
    var selectedFormat by remember { mutableStateOf(FortuneCardFormat.STORY) }
    val result = consultation.result
    var customArchetypeTitle by remember { mutableStateOf(result.title) }
    var isProcessingShare by remember { mutableStateOf(false) }
    var isProcessingSave by remember { mutableStateOf(false) }

    // FASE 7 (TAHAP III) — kalimat yang AI sendiri sudah nominasikan sebagai intisari naskah
    // (envelope.sorotan, field tersembunyi yang tidak pernah tampil di layar konsultasi).
    // Ini menggantikan default lama (result.summary, dipotong paksa smartTruncateQuote()) yang
    // sering menghasilkan kutipan yang bukan intisari — keluhan aslinya: "quote yg di generate
    // card berisi bullshit tidak jelas dari hasil ramalan, bukan intisari". Bacaan lama dari DB
    // yang belum punya sorotan (atau layakDibagikan=false) jatuh persis ke urutan lama di bawah.
    val sorotanLayak = result.envelope?.sorotan?.takeIf { it.layakDibagikan }

    // Insight highlight options - intelligently picks the most relatable and high-value analytical results
    val quoteOptions = remember(result) {
        val list = mutableListOf<Pair<String, String>>()
        if (!sorotanLayak?.kalimatUtama.isNullOrBlank()) {
            list.add("Sorotan Pilihan" to sorotanLayak!!.kalimatUtama)
        }
        if (result.summary.isNotBlank()) {
            list.add("Esensi Karakter" to result.summary)
        }
        if (result.think.isNotBlank()) {
            list.add("Pola Pikir & Perspektif" to result.think)
        }
        if (result.interact.isNotBlank()) {
            list.add("Dinamika Energi Relasi" to result.interact)
        }
        if (result.conclusion.isNotBlank()) {
            list.add("Refleksi & Esensi Jiwa" to result.conclusion)
        }
        if (list.isEmpty()) {
            list.add("Hasil Wangsit" to result.title)
        }
        list
    }
    var selectedQuoteIndex by remember { mutableStateOf(0) }
    val currentHighlightQuote = quoteOptions.getOrNull(selectedQuoteIndex)?.second ?: result.summary

    fun buildShareCaption(): String {
        return buildString {
            appendLine("✨ KARTU PETA BATIN & WANGSIT KELYRA ✨")
            appendLine("✦ JULUKAN ARKETIPE: ${customArchetypeTitle.uppercase()} ✦")
            appendLine()
            appendLine("“$currentHighlightQuote”")
            if (result.strengths.isNotEmpty()) {
                appendLine()
                appendLine("✨ Karunia & Kekuatan: ${result.strengths.take(3).joinToString(" • ")}")
            }
            val lifeDirection = result.actions.firstOrNull() ?: result.conclusion
            if (lifeDirection.isNotBlank()) {
                appendLine()
                appendLine("🧭 Arah Langkah: $lifeDirection")
            }
            appendLine()
            appendLine("— Penyingkap Peta Batin & Arketipe Diri")
            appendLine("#Kelyra #ArketipeBatin #PetaBatin #SpiritualInsight #SelfDiscovery")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalDarkBg),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.94f)
                .border(1.5.dp, KelyraElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🎴", fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "RACIK KARTU WANGSIT",
                                style = MaterialTheme.typography.titleMedium,
                                color = KelyraWarmCream,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Render & bagikan kartu gambar estetik ke medsos",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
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

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. LIVE PREVIEW CONTAINER WITH ISOLATED GRAPHICS LAYER CAPTURE
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Susulan Fase 1 -- ditulis eksplisit per format (bukan if/else
                            // biner) sejak PORTRAIT_POST ditambahkan, supaya format baru
                            // tidak diam-diam jatuh ke angka yang salah lewat cabang "else".
                            .height(
                                when (selectedFormat) {
                                    FortuneCardFormat.STORY -> 420.dp
                                    FortuneCardFormat.PORTRAIT_POST -> 380.dp
                                    FortuneCardFormat.FEED -> 320.dp
                                }
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF090412))
                            .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(selectedFormat.aspectRatio)
                                .clip(RoundedCornerShape(22.dp))
                                .drawWithContent {
                                    graphicsLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    drawLayer(graphicsLayer)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ShareableFortuneCard(
                                consultation = consultation,
                                dukun = dukun,
                                archetypeTitle = customArchetypeTitle,
                                theme = selectedTheme,
                                format = selectedFormat,
                                highlightText = currentHighlightQuote,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. FORMAT SELECTOR (Story vs Feed)
                    Text(
                        text = "📐 Pilih Rasio Kartu:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = KelyraGoldenYellow,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FortuneCardFormat.values().forEach { fmt ->
                            val isSelected = selectedFormat == fmt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) KelyraElectricViolet else MysticalSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) KelyraGoldenYellow else MysticalCardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedFormat = fmt }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = fmt.icon, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = fmt.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) KelyraWarmCream else TextMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3. THEME SELECTOR CHIPS
                    Text(
                        text = "🎨 Pilih Gaya & Warna Aura:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = KelyraGoldenYellow,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FortuneCardTheme.values().forEach { th ->
                            val isSelected = selectedTheme == th
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isSelected) MysticalSurfaceLight else MysticalSurface)
                                    .border(
                                        1.5.dp,
                                        if (isSelected) th.primaryAccent else MysticalCardBorder,
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { selectedTheme = th }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(th.primaryAccent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = th.title,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                                    color = if (isSelected) KelyraWarmCream else TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4. HIGHLIGHT INSIGHT PICKER
                    Text(
                        text = "✍️ Pilih Analisis / Esensi Batin yang Ditonjolkan:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = KelyraGoldenYellow,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quoteOptions.forEachIndexed { idx, (label, _) ->
                            val isSelected = selectedQuoteIndex == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) KelyraPlumPurple else MysticalSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) KelyraGoldenYellow else MysticalCardBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedQuoteIndex = idx }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) KelyraWarmCream else TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 5. ARCHETYPE TITLE FIELD
                    OutlinedTextField(
                        value = customArchetypeTitle,
                        onValueChange = { customArchetypeTitle = it },
                        label = { Text("Gelar / Julukan Arketipe di Kartu") },
                        leadingIcon = { Text(text = "👑", fontSize = 14.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite,
                            focusedContainerColor = InputContainerFocusedColor,
                            unfocusedContainerColor = InputContainerColor,
                            focusedBorderColor = KelyraGoldenYellow,
                            unfocusedBorderColor = KelyraElectricViolet.copy(alpha = 0.5f),
                            cursorColor = KelyraGoldenYellow
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // PRIMARY ACTION: Save Image to Device Gallery (Requested by user)
                    Button(
                        onClick = {
                            if (isProcessingSave) return@Button
                            coroutineScope.launch {
                                isProcessingSave = true
                                try {
                                    val imageBitmap = graphicsLayer.toImageBitmap()
                                    val bitmap = imageBitmap.asAndroidBitmap()

                                    var savedPathString: String? = null
                                    withContext(Dispatchers.IO) {
                                        val filename = "Kelyra_Wangsit_${System.currentTimeMillis()}.png"
                                        val fos: OutputStream?
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            val contentValues = ContentValues().apply {
                                                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                                                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                                                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Kelyra")
                                                put(MediaStore.MediaColumns.IS_PENDING, 1)
                                            }
                                            val imageUri = context.contentResolver.insert(
                                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                                                contentValues
                                            )
                                            fos = imageUri?.let { context.contentResolver.openOutputStream(it) }
                                            fos?.use {
                                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                                            }
                                            if (imageUri != null) {
                                                contentValues.clear()
                                                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                                                context.contentResolver.update(imageUri, contentValues, null, null)
                                            }
                                            savedPathString = "Galeri Foto (Pictures/Kelyra)"
                                        } else {
                                            val imagesDir = File(
                                                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                                                "Kelyra"
                                            ).apply { if (!exists()) mkdirs() }
                                            val image = File(imagesDir, filename)
                                            FileOutputStream(image).use { out ->
                                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                            }
                                            MediaScannerConnection.scanFile(
                                                context,
                                                arrayOf(image.absolutePath),
                                                arrayOf("image/png"),
                                                null
                                            )
                                            savedPathString = image.absolutePath
                                        }
                                    }
                                    Toast.makeText(
                                        context,
                                        "✨ Kartu berhasil disimpan ke Galeri HP!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Gagal menyimpan kartu: ${e.localizedMessage}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } finally {
                                    isProcessingSave = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(8.dp, RoundedCornerShape(14.dp), spotColor = KelyraGoldenYellow)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFB45309), Color(0xFFD97706), KelyraGoldenYellow)
                                ),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isProcessingSave) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color(0xFF0F0A1C),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Menyimpan ke Galeri...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F0A1C)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = Color(0xFF0F0A1C),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Simpan Gambar Kartu ke HP",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF0F0A1C)
                                )
                            }
                        }
                    }

                    // SECONDARY ACTIONS: Share Image (PNG) & Copy Text
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Share Image Direct Button
                        Button(
                            onClick = {
                                if (isProcessingShare) return@Button
                                coroutineScope.launch {
                                    isProcessingShare = true
                                    try {
                                        val imageBitmap = graphicsLayer.toImageBitmap()
                                        val bitmap = imageBitmap.asAndroidBitmap()
                                        val shareCaption = buildShareCaption()

                                        withContext(Dispatchers.IO) {
                                            val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
                                            val imageFile = File(imagesDir, "kartu_wangsit_kelyra.png")
                                            FileOutputStream(imageFile).use { out ->
                                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                            }

                                            val contentUri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                imageFile
                                            )

                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, contentUri)
                                                putExtra(Intent.EXTRA_TEXT, shareCaption)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            val chooser = Intent.createChooser(sendIntent, "Bagikan Gambar Kartu Wangsit").apply {
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(chooser)
                                            withContext(Dispatchers.Main) {
                                                onShareTriggered?.invoke("Kartu Estetik")
                                            }
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Gagal membagikan gambar: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isProcessingShare = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(KelyraPlumPurple, KelyraElectricViolet)
                                    ),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            if (isProcessingShare) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = KelyraWarmCream, strokeWidth = 2.dp)
                            } else {
                                Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = KelyraWarmCream, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Bagikan (PNG)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                        }

                        // Copy Formatted Text Button
                        OutlinedButton(
                            onClick = {
                                val shareText = buildShareCaption()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Wangsit Kelyra", shareText))
                                Toast.makeText(context, "Teks wangsit disalin ke papan klip!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KelyraWarmCream),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Salin Teks", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

