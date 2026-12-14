package com.example.kelyra.ui.screens.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.data.astrology.KelyraDeterministicKnowledgeEngine
import com.example.kelyra.data.astrology.PrimaryDeterministicReading
import com.example.kelyra.data.astrology.ShadowTestResult
import com.example.kelyra.data.model.KnowledgeUnit
import com.example.kelyra.ui.theme.*

@Composable
fun KnowledgeBaseSection(
    knowledgeUnits: List<KnowledgeUnit>,
    onAddKnowledgeUnit: (KnowledgeUnit) -> Unit,
    onUpdateKnowledgeUnit: (KnowledgeUnit) -> Unit,
    onDeleteKnowledgeUnit: (String) -> Unit,
    onToggleActive: (String) -> Unit,
    onResetToDefault: () -> Unit,
    adminFieldColors: TextFieldColors,
    adminTextStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var unitBeingEdited by remember { mutableStateOf<KnowledgeUnit?>(null) }
    var unitToDelete by remember { mutableStateOf<KnowledgeUnit?>(null) }

    val allTags = remember(knowledgeUnits) {
        listOf("Semua") + knowledgeUnits.map { it.tag }.distinct().sorted()
    }

    val filteredList = remember(knowledgeUnits, searchQuery, selectedTagFilter) {
        knowledgeUnits.filter { unit ->
            val matchesTag = selectedTagFilter == null || selectedTagFilter == "Semua" || unit.tag.equals(selectedTagFilter, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                    unit.tag.contains(searchQuery, ignoreCase = true) ||
                    unit.core.contains(searchQuery, ignoreCase = true) ||
                    unit.meta.contains(searchQuery, ignoreCase = true)
            matchesTag && matchesQuery
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Interactive Tester: Simulasi Kompilasi Otomatis Data Primer (Primbon & BaZi)
        AutomaticCompilationTesterCard(adminFieldColors = adminFieldColors, adminTextStyle = adminTextStyle)

        // 1. Header Card with Add and Reset actions
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MysticGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Basis Pengetahuan Primbon & BaZi",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextCream
                            )
                        }
                        Text(
                            text = "Kelola ${knowledgeUnits.size} kaidah spiritual (Primbon Bobot 100, BaZi Bobot 90). Menjadi pedoman utama kompilasi deterministik tanpa AI.",
                            fontSize = 11.sp,
                            color = MysticPurpleLight
                        )
                    }

                    OutlinedButton(
                        onClick = onResetToDefault,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Reset Default", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Add Knowledge Entry Button
                Button(
                    onClick = {
                        unitBeingEdited = null
                        showAddEditDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = null,
                        tint = MysticGoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "+ Tambah Kaidah Pengetahuan Baru",
                        fontWeight = FontWeight.Bold,
                        color = TextCream,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 2. Search & Tag Filter
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(12.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari weton, neptu, jodoh, cakra, khodam...", fontSize = 11.sp, color = TextMuted) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(16.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    textStyle = adminTextStyle.copy(fontSize = 12.sp),
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Tags Horizontal Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allTags.take(5).forEach { tag ->
                        val isSelected = (selectedTagFilter == tag) || (selectedTagFilter == null && tag == "Semua")
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) MysticPurplePrimary else MysticPurpleDeep.copy(alpha = 0.5f))
                                .border(1.dp, if (isSelected) MysticGoldAccent else MysticalCardBorder, RoundedCornerShape(6.dp))
                                .clickable { selectedTagFilter = if (tag == "Semua") null else tag }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) TextCream else TextMuted
                            )
                        }
                    }
                }
            }
        }

        // 3. Knowledge Items List
        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "Belum ada kaidah pengetahuan tersimpan." else "Tidak ada kaidah pengetahuan yang sesuai.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        } else {
            filteredList.forEach { unit ->
                KnowledgeUnitCard(
                    unit = unit,
                    onEdit = {
                        unitBeingEdited = unit
                        showAddEditDialog = true
                    },
                    onDelete = { unitToDelete = unit },
                    onToggleActive = { onToggleActive(unit.unitId) }
                )
            }
        }
    }

    // Dialog: Add / Edit Knowledge Unit
    if (showAddEditDialog) {
        KnowledgeUnitFormDialog(
            initialUnit = unitBeingEdited,
            onDismiss = { showAddEditDialog = false },
            onSave = { savedUnit, isNew ->
                if (isNew) onAddKnowledgeUnit(savedUnit) else onUpdateKnowledgeUnit(savedUnit)
                showAddEditDialog = false
            },
            adminFieldColors = adminFieldColors,
            adminTextStyle = adminTextStyle
        )
    }

    // Dialog: Delete Confirmation
    unitToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { unitToDelete = null },
            title = {
                Text("Hapus Kaidah Pengetahuan?", color = TextCream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            },
            text = {
                Text(
                    "Apakah Anda yakin ingin menghapus kaidah '${target.tag}' (${target.meta}) dari basis pengetahuan padepokan?",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteKnowledgeUnit(target.unitId)
                        unitToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MysticCoral)
                ) {
                    Text("Ya, Hapus", fontWeight = FontWeight.Bold, color = TextCream, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { unitToDelete = null }) {
                    Text("Batal", color = TextCream, fontSize = 12.sp)
                }
            },
            containerColor = MysticalSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }
}

@Composable
fun KnowledgeUnitCard(
    unit: KnowledgeUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleActive: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unit.active) MysticalSurface else MysticalSurface.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (unit.active) MysticPurpleDeep else MysticalCardBorder,
                RoundedCornerShape(12.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Tag, Priority, and Active Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MysticPurpleDeep)
                            .border(1.dp, MysticGoldAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = unit.tag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticGoldBright
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Prioritas: ${unit.priority}",
                        fontSize = 9.sp,
                        color = TextMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (unit.active) "Aktif" else "Nonaktif",
                        fontSize = 10.sp,
                        color = if (unit.active) MysticEmerald else TextMuted
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = unit.active,
                        onCheckedChange = { onToggleActive() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MysticGoldAccent,
                            checkedTrackColor = MysticPurplePrimary,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = MysticalDarkBg
                        ),
                        modifier = Modifier.height(24.dp)
                    )
                }
            }

            // Meta description
            if (unit.meta.isNotBlank()) {
                Text(
                    text = unit.meta,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextCream
                )
            }

            // Core Rules Content
            Text(
                text = unit.core,
                fontSize = 11.sp,
                color = TextCream.copy(alpha = 0.9f),
                lineHeight = 16.sp
            )

            HorizontalDivider(color = MysticalCardBorder, modifier = Modifier.padding(vertical = 2.dp))

            // Action Buttons (Edit & Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sunting Kaidah", fontSize = 11.sp, color = MysticGoldAccent)
                }

                Spacer(modifier = Modifier.width(6.dp))

                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MysticCoral, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus", fontSize = 11.sp, color = MysticCoral)
                }
            }
        }
    }
}

@Composable
fun KnowledgeUnitFormDialog(
    initialUnit: KnowledgeUnit?,
    onDismiss: () -> Unit,
    onSave: (KnowledgeUnit, Boolean) -> Unit,
    adminFieldColors: TextFieldColors,
    adminTextStyle: TextStyle
) {
    val isNew = initialUnit == null
    var tag by remember { mutableStateOf(initialUnit?.tag ?: "Primbon Jawa") }
    var meta by remember { mutableStateOf(initialUnit?.meta ?: "") }
    var core by remember { mutableStateOf(initialUnit?.core ?: "") }
    var priorityStr by remember { mutableStateOf(initialUnit?.priority?.toString() ?: "80") }
    var active by remember { mutableStateOf(initialUnit?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isNew) "Tambah Kaidah Pengetahuan Baru" else "Sunting Kaidah Pengetahuan",
                color = TextCream,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Kategori / Tag (contoh: Weton, Jodoh, Khodam, Cakra)", fontSize = 10.sp) },
                    textStyle = adminTextStyle,
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = meta,
                    onValueChange = { meta = it },
                    label = { Text("Judul Ringkas / Pedoman Inti", fontSize = 10.sp) },
                    textStyle = adminTextStyle,
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = core,
                    onValueChange = { core = it },
                    label = { Text("Isi Kaidah Pengetahuan & Aturan Primbon", fontSize = 10.sp) },
                    textStyle = adminTextStyle,
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = priorityStr,
                        onValueChange = { priorityStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Prioritas (1-100)", fontSize = 10.sp) },
                        textStyle = adminTextStyle,
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text("Status Aktif", fontSize = 11.sp, color = TextCream)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MysticGoldAccent,
                                checkedTrackColor = MysticPurplePrimary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (core.isNotBlank()) {
                        val unit = KnowledgeUnit(
                            unitId = initialUnit?.unitId ?: "k_${System.currentTimeMillis()}_${(100..999).random()}",
                            tag = tag.ifBlank { "Umum" },
                            core = core,
                            meta = meta.ifBlank { tag },
                            // Susulan 2026-09-03 -- bug NYATA ditemukan (dan sebelumnya sudah
                            // diketahui & dihindari di sisi dashboard web, lihat doc comment
                            // knowledgeView.ts): dialog ini tidak punya editor untuk `ctxTags`,
                            // tapi sebelum baris ini ditambahkan, menyimpan (bahkan sekadar
                            // toggle status aktif) SELALU mengonstruksi ulang KnowledgeUnit
                            // tanpa meneruskan ctxTags milik unit lama -- diam-diam
                            // mengosongkannya permanen begitu tersimpan ke Firestore. Sekarang
                            // dipertahankan dari initialUnit saat mengedit (unit baru tetap
                            // emptyList(), tidak ada ctxTags lama untuk dipertahankan).
                            ctxTags = initialUnit?.ctxTags ?: emptyList(),
                            priority = priorityStr.toIntOrNull() ?: 50,
                            active = active
                        )
                        onSave(unit, isNew)
                    }
                },
                enabled = core.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary)
            ) {
                Text(
                    text = if (isNew) "Simpan Kaidah" else "Perbarui Kaidah",
                    fontWeight = FontWeight.Bold,
                    color = MysticalDarkBg,
                    fontSize = 12.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TextCream, fontSize = 12.sp)
            }
        },
        containerColor = MysticalSurface,
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
fun WebAdminSyncSection(
    remoteSyncUrl: String,
    lastSyncTimestamp: String,
    onUpdateSyncUrl: (String) -> Unit,
    onSyncNow: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onExportJson: () -> String,
    adminFieldColors: TextFieldColors,
    adminTextStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    var endpointUrl by remember(remoteSyncUrl) { mutableStateOf(remoteSyncUrl) }
    var jsonInputText by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedJsonString by remember { mutableStateOf("") }
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Main Sync Card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = MysticGoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Sinkronisasi Web Admin & Seluruh Aplikasi",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Text(
                            text = "Pembaruan yang dilakukan di Web Admin akan otomatis disinkronkan ke seluruh aplikasi yang terpasang.",
                            fontSize = 11.sp,
                            color = MysticPurpleLight
                        )
                    }
                }

                // Sync Status Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MysticPurpleDeep.copy(alpha = 0.6f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (lastSyncTimestamp.isNotBlank()) MysticEmerald else MysticGoldAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Status Sinkronisasi:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                    }
                    Text(
                        text = if (lastSyncTimestamp.isNotBlank()) "Terakhir: $lastSyncTimestamp" else "Belum tersinkron",
                        fontSize = 11.sp,
                        color = if (lastSyncTimestamp.isNotBlank()) MysticEmerald else TextMuted
                    )
                }

                // Endpoint URL Input
                OutlinedTextField(
                    value = endpointUrl,
                    onValueChange = { endpointUrl = it },
                    label = { Text("URL Endpoint Server / Web Admin Sync API", fontSize = 10.sp) },
                    textStyle = adminTextStyle.copy(fontSize = 11.sp),
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onUpdateSyncUrl(endpointUrl) }) {
                            Icon(Icons.Default.Save, contentDescription = "Simpan URL", tint = MysticGoldAccent, modifier = Modifier.size(16.dp))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Live Sync Button
                Button(
                    onClick = {
                        onUpdateSyncUrl(endpointUrl)
                        onSyncNow(endpointUrl)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = MysticalDarkBg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tarik Pembaruan dari Web Admin Sekarang",
                        fontWeight = FontWeight.Bold,
                        color = MysticalDarkBg,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Direct JSON Sync / Bridge Card (Untuk integrasi instan tanpa server internet)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Transfer Konfigurasi Langsung (JSON Bridge)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextCream
                )
                Text(
                    text = "Salin konfigurasi dari Web Admin dan tempelkan ke aplikasi untuk sinkronisasi seketika, atau ekspor konfigurasi aplikasi ini ke Web Admin.",
                    fontSize = 11.sp,
                    color = MysticPurpleLight
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Import Button
                    Button(
                        onClick = {
                            jsonInputText = ""
                            showImportDialog = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, MysticGoldAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Impor JSON", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.Bold)
                    }

                    // Export Button
                    Button(
                        onClick = {
                            exportedJsonString = onExportJson()
                            showExportDialog = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MysticalDarkBg),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, MysticalCardBorder, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = MysticEmerald, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ekspor JSON", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Dialog: Import JSON
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = {
                Text("Impor Konfigurasi dari Web Admin", color = TextCream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Tempelkan kode JSON hasil ekspor dari Dashboard Web Admin:",
                        fontSize = 11.sp,
                        color = TextMuted
                    )

                    OutlinedTextField(
                        value = jsonInputText,
                        onValueChange = { jsonInputText = it },
                        placeholder = { Text("{\"knowledge\": [...], \"dukuns\": [...]}", fontSize = 10.sp, color = TextMuted) },
                        textStyle = adminTextStyle.copy(fontSize = 10.sp),
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(8.dp),
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Paste from clipboard button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                try {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = clipboard?.primaryClip
                                    if (clip != null && clip.itemCount > 0) {
                                        jsonInputText = clip.getItemAt(0).text.toString()
                                    }
                                } catch (_: Exception) {}
                            }
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tempel dari Clipboard", fontSize = 10.sp, color = MysticGoldAccent)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (jsonInputText.isNotBlank()) {
                            val ok = onImportJson(jsonInputText)
                            if (ok) showImportDialog = false
                        }
                    },
                    enabled = jsonInputText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary)
                ) {
                    Text("Terapkan Konfigurasi", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Batal", color = TextCream, fontSize = 12.sp)
                }
            },
            containerColor = MysticalSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }

    // Dialog: Export JSON
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text("Ekspor Konfigurasi ke Web Admin", color = TextCream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Salin teks JSON di bawah ini untuk dimasukkan ke Web Admin:",
                        fontSize = 11.sp,
                        color = TextMuted
                    )

                    OutlinedTextField(
                        value = exportedJsonString,
                        onValueChange = {},
                        readOnly = true,
                        textStyle = adminTextStyle.copy(fontSize = 10.sp),
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(8.dp),
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                try {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = ClipData.newPlainText("KelyraConfig", exportedJsonString)
                                    clipboard?.setPrimaryClip(clip)
                                } catch (_: Exception) {}
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Salin ke Clipboard", fontSize = 10.sp, color = TextCream)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showExportDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary)
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 12.sp)
                }
            },
            containerColor = MysticalSurface,
            shape = RoundedCornerShape(14.dp)
        )
    }
}

@Composable
fun AutomaticCompilationTesterCard(
    adminFieldColors: TextFieldColors,
    adminTextStyle: TextStyle
) {
    var isExpanded by remember { mutableStateOf(false) }
    var birthDateInput by remember { mutableStateOf("1998-08-15") }
    var birthTimeInput by remember { mutableStateOf("14:30") }
    var targetDateInput by remember { mutableStateOf("1999-11-22") }
    var questionInput by remember { mutableStateOf("Bagaimana prospek rezeki dan kecocokan batiniah saya?") }
    
    var compiledReading by remember { mutableStateOf<PrimaryDeterministicReading?>(null) }
    var shadowResult by remember { mutableStateOf<ShadowTestResult?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, MysticGoldAccent.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MysticPurpleDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🧪", fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Uji Kompilasi Otomatis (Tanpa AI)",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = MysticGoldBright
                        )
                        Text(
                            text = "Kompilasi Data Primer: Primbon Nusantara (Bobot 100) + BaZi 4 Pilar (Bobot 90)",
                            fontSize = 10.sp,
                            color = MysticPurpleLight
                        )
                    }
                }

                IconButton(onClick = { isExpanded = !isExpanded }) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle",
                        tint = MysticGoldAccent
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MysticalCardBorder)

                    // Inputs Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = birthDateInput,
                            onValueChange = { birthDateInput = it },
                            label = { Text("Tgl Lahir (YYYY-MM-DD)", fontSize = 10.sp) },
                            textStyle = adminTextStyle.copy(fontSize = 11.sp),
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = birthTimeInput,
                            onValueChange = { birthTimeInput = it },
                            label = { Text("Jam (Opsional)", fontSize = 10.sp) },
                            textStyle = adminTextStyle.copy(fontSize = 11.sp),
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = targetDateInput,
                            onValueChange = { targetDateInput = it },
                            label = { Text("Tgl Pasangan", fontSize = 10.sp) },
                            textStyle = adminTextStyle.copy(fontSize = 11.sp),
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                    }

                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        label = { Text("Pertanyaan Spesifik / Fokus Ujian (Opsional)", fontSize = 10.sp) },
                        textStyle = adminTextStyle.copy(fontSize = 11.sp),
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Compile Button
                    Button(
                        onClick = {
                            val reading = KelyraDeterministicKnowledgeEngine.extractPrimaryData(
                                birthDateStr = birthDateInput,
                                birthTimeStr = birthTimeInput,
                                targetBirthDateStr = targetDateInput
                            )
                            val shadow = KelyraDeterministicKnowledgeEngine.synthesizeShadowTestResult(
                                consultationId = "TEST-${System.currentTimeMillis()}",
                                primaryData = reading,
                                question = questionInput
                            )
                            compiledReading = reading
                            shadowResult = shadow
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MysticGoldAccent, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MysticGoldBright, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Jalankan Kompilasi Otomatis (Tanpa AI)",
                            fontWeight = FontWeight.Bold,
                            color = TextCream,
                            fontSize = 12.sp
                        )
                    }

                    // Display Compilation Results
                    compiledReading?.let { reading ->
                        val bazi = reading.baziData
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MysticalSurfaceLight)
                                .border(1.dp, MysticPurplePrimary, RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Section Header
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "📜", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "1. HASIL KOMPILASI PRIMBON NUSANTARA (BOBOT 100)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MysticGoldAccent
                                )
                            }

                            Text(
                                text = "• Hari & Pasaran: ${reading.dino} ${reading.pasaran} (Neptu ${reading.neptuTotal})\n" +
                                        "• Weton Gabungan: ${reading.wetonGabunganEntity?.namaAsli ?: "-"}\n" +
                                        "• Watak Neptu: ${reading.watakNeptuEntity?.namaAsli ?: "-"}\n" +
                                        "• Bintang Neptu: ${reading.bintangNeptuEntity?.namaAsli ?: "-"} (${reading.bintangNeptuEntity?.arahUntung ?: ""})\n" +
                                        "• Wiji Arah: ${reading.wijiArahEntity?.namaAsli ?: "-"}\n" +
                                        "• Pancasuda: ${reading.pancasudaEntity?.namaAsli ?: "-"}\n" +
                                        "• Bulan Jawa: ${reading.bulanJawaEntity?.namaAsli ?: "-"}\n" +
                                        "• Wuku: ${reading.wukuEntity?.namaAsli ?: "-"}\n" +
                                        "• Jam Kelahiran: ${reading.jamKelahiranEntity?.namaAsli ?: "Umum"}" +
                                        (if (reading.targetBirthDate.isNotBlank()) "\n• Neptu Jodoh Sisa 7: ${reading.neptuJodohEntity?.namaAsli ?: "-"} | Sisa 5: ${reading.neptuJodohBagi5Entity?.namaAsli ?: "-"}" else ""),
                                fontSize = 10.sp,
                                color = TextCream,
                                lineHeight = 16.sp
                            )

                            HorizontalDivider(color = MysticalCardBorder)

                            // Section BaZi
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🔮", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "2. HASIL KOMPILASI BAZI 4 PILAR (BOBOT 90)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MysticGoldBright
                                )
                            }

                            if (bazi != null) {
                                Text(
                                    text = "• 4 Pilar BaZi (Four Pillars):\n" +
                                            "   - Pilar Tahun: ${bazi.yearPillar.stemName} (${bazi.yearPillar.stemElement} ${bazi.yearPillar.stemYinYang}) + ${bazi.yearPillar.branchName} (${bazi.yearPillar.branchAnimal})\n" +
                                            "   - Pilar Bulan: ${bazi.monthPillar.stemName} (${bazi.monthPillar.stemElement} ${bazi.monthPillar.stemYinYang}) + ${bazi.monthPillar.branchName} (${bazi.monthPillar.branchAnimal})\n" +
                                            "   - Pilar Hari (Day Master): ${bazi.dayPillar.stemName} (${bazi.dayPillar.stemElement} ${bazi.dayPillar.stemYinYang}) + ${bazi.dayPillar.branchName} (${bazi.dayPillar.branchAnimal})\n" +
                                            "   - Pilar Jam: ${bazi.hourPillar?.let { "${it.stemName} ${it.branchName} (${it.branchAnimal})" } ?: "Tidak diinput"}\n" +
                                            "• Day Master (Batang Langit): ${bazi.dayMasterStem} (${bazi.dayMasterElement} ${bazi.dayMasterYinYang}) - ${bazi.dayMasterStrength}\n" +
                                            "• Shio Utama: ${bazi.yearPillar.branchAnimal} (${bazi.yearPillar.branchName})\n" +
                                            "• Arketipe BaZi: ${bazi.dayMasterArchetype}\n" +
                                            "• Elemen Penolong (Favourable): ${bazi.favourableElements.joinToString(", ")}\n" +
                                            "• Istana Pasangan (Spouse Palace): ${bazi.spousePalaceBranch} (${bazi.spousePalaceAnimal}) - ${bazi.spousePalaceDynamic}\n" +
                                            "• Kapasitas Finansial (Wealth): ${bazi.wealthCapacityDescription}\n" +
                                            "• Sektor Industri Selaras: ${bazi.careerSectorsDescription}",
                                    fontSize = 10.sp,
                                    color = TextCream,
                                    lineHeight = 16.sp
                                )
                            } else {
                                Text(text = "Data BaZi sedang dikalkulasi...", fontSize = 10.sp, color = TextMuted)
                            }

                            // Section Shadow Result
                            shadowResult?.let { shadow ->
                                HorizontalDivider(color = MysticalCardBorder)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🌌", fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "3. CETAK BIRU LONTAR & RAJAH BATIN (CACHE TAHAP 1)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MysticMint
                                    )
                                }
                                Text(
                                    text = "• Inti Diagnosis: ${shadow.coreDiagnosis}\n" +
                                            "• Potensi Laten: ${shadow.latentPotential}\n" +
                                            "• Titik Rawan: ${shadow.shadowTraits}\n" +
                                            "• Jalur Karir & Rezeki: ${shadow.careerWealthPath}\n" +
                                            "• Relasi Batin: ${shadow.relationalDynamics}\n" +
                                            "• Tindakan Suci: ${shadow.sacredActionBlueprint.joinToString(" | ")}",
                                    fontSize = 10.sp,
                                    color = MysticPurpleLight,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
