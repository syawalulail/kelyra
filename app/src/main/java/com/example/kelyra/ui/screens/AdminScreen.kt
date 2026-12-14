package com.example.kelyra.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.kelyra.data.db.UserEntity
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.KnowledgeUnit
import com.example.kelyra.BuildConfig
import com.example.kelyra.data.model.PaymentGatewaySettings
import com.example.kelyra.data.model.PaymentOrder
import com.example.kelyra.data.payment.MidtransApiClient
import com.example.kelyra.ui.screens.admin.KnowledgeBaseSection
import com.example.kelyra.ui.screens.admin.SystemMaintenanceAdminSection
import com.example.kelyra.ui.screens.admin.UserManagementAdminSection
import com.example.kelyra.ui.screens.admin.WebAdminSyncSection
import com.example.kelyra.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(
    dukuns: List<Dukun>,
    totalConsultations: Int,
    paymentSettings: PaymentGatewaySettings,
    paymentOrders: List<PaymentOrder>,
    knowledgeUnits: List<KnowledgeUnit> = emptyList(),
    users: List<UserEntity> = emptyList(),
    promoCodes: List<com.example.kelyra.data.model.PromoCode> = emptyList(),
    revenueStats: List<com.example.kelyra.data.model.RevenueDataPoint> = emptyList(),
    remoteSyncUrl: String = "",
    lastSyncTimestamp: String = "",
    isFortuneCardEnabled: Boolean = false,
    onToggleFortuneCard: (Boolean) -> Unit = {},
    onCheckUpdateNow: () -> Unit = {},
    onBack: () -> Unit,
    onUpdateDukunPrice: (Dukun, Int) -> Unit,
    onToggleDukunActive: (Dukun) -> Unit,
    onBroadcast: (String, String) -> Unit,
    onSavePaymentSettings: (PaymentGatewaySettings) -> Unit,
    onResetDukuns: () -> Unit = {},
    onResetPaymentSettings: () -> Unit = {},
    onResetAll: () -> Unit = {},
    onSaveDukun: (Dukun, Boolean) -> Unit = { _, _ -> },
    onDeleteDukun: (String) -> Unit = {},
    onAddKnowledgeUnit: (KnowledgeUnit) -> Unit = {},
    onUpdateKnowledgeUnit: (KnowledgeUnit) -> Unit = {},
    onDeleteKnowledgeUnit: (String) -> Unit = {},
    onToggleKnowledgeUnitActive: (String) -> Unit = {},
    onResetKnowledgeUnits: () -> Unit = {},
    onGrantTickets: (String, Int, String) -> Unit = { _, _, _ -> },
    onGrantCrystals: (String, Int, String) -> Unit = { _, _, _ -> },
    onUpdateUserRole: (String, String) -> Unit = { _, _ -> },
    onDeleteUser: (String) -> Unit = {},
    onAddPromoCode: (code: String, discount: Int, maxUses: Int, daysValid: Int) -> Unit = { _, _, _, _ -> },
    onDeletePromoCode: (String) -> Unit = {},
    onUpdateRemoteSyncUrl: (String) -> Unit = {},
    onSyncRemoteWebAdmin: (String) -> Unit = {},
    onImportSettingsJson: (String) -> Boolean = { false },
    onExportSettingsJson: () -> String = { "" },
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0: Paranormals, 1: Knowledge Base, 2: Payments & Gateways, 3: Broadcast, 4: Stats, 5: Web Admin Sync
    var isSidebarOpen by remember { mutableStateOf(false) } // Collapsible sidebar drawer for mobile & tablet
    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastBody by remember { mutableStateOf("") }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Dukun Form Dialog State
    var showDukunFormDialog by remember { mutableStateOf(false) }
    var dukunBeingEdited by remember { mutableStateOf<Dukun?>(null) }
    var isCreatingNewDukun by remember { mutableStateOf(true) }
    var dukunToDelete by remember { mutableStateOf<Dukun?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text(
                    text = "Kembalikan ke Pengaturan Awal (Default)?",
                    color = TextCream,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = "Semua mahar dukun, status aktif, saluran pembayaran dompet, dan konfigurasi API akan di-reset ke nilai default padepokan.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MysticCoral)
                ) {
                    Text("Ya, Reset Semua", fontWeight = FontWeight.Bold, color = TextCream, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Batal", color = TextCream, fontSize = 12.sp)
                }
            },
            containerColor = MysticalSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (dukunToDelete != null) {
        val target = dukunToDelete!!
        AlertDialog(
            onDismissRequest = { dukunToDelete = null },
            title = {
                Text(
                    text = "Hapus Tokoh ${target.host}?",
                    color = TextCream,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    text = "Tokoh ini akan dihapus dari daftar konsultasi dan beranda peziarah. Anda dapat menambahkannya kembali kapan saja atau mereset ke default.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDukun(target.dukunId)
                        dukunToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MysticCoral)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold, color = TextCream, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { dukunToDelete = null }) {
                    Text("Batal", color = TextCream, fontSize = 12.sp)
                }
            },
            containerColor = MysticalSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (showDukunFormDialog) {
        DukunFormDialog(
            initialDukun = dukunBeingEdited,
            isNew = isCreatingNewDukun,
            availableDukuns = dukuns,
            onSave = { savedDukun, isNew ->
                onSaveDukun(savedDukun, isNew)
                showDukunFormDialog = false
            },
            onDismiss = { showDukunFormDialog = false }
        )
    }

    val adminFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPureWhite,
        unfocusedTextColor = TextPureWhite,
        focusedContainerColor = InputContainerFocusedColor,
        unfocusedContainerColor = InputContainerColor,
        focusedBorderColor = MysticGoldAccent,
        unfocusedBorderColor = MysticPurplePrimary.copy(alpha = 0.5f),
        focusedLabelColor = MysticGoldBright,
        unfocusedLabelColor = MysticPurpleLight,
        focusedPlaceholderColor = TextMuted,
        unfocusedPlaceholderColor = TextMuted,
        cursorColor = MysticGoldBright,
        selectionColors = androidx.compose.foundation.text.selection.TextSelectionColors(
            handleColor = MysticGoldBright,
            backgroundColor = MysticPurpleDeep
        )
    )
    val adminTextStyle = androidx.compose.ui.text.TextStyle(
        color = TextPureWhite,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MysticalDarkBg,
                drawerContentColor = TextCream,
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Sidebar Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(KelyraPlumPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MysticGoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Kelyra Admin",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        color = TextCream
                                    )
                                    Text(
                                        text = "Panel Padepokan",
                                        fontSize = 10.sp,
                                        color = MysticPurpleLight
                                    )
                                }
                            }

                            IconButton(onClick = { coroutineScope.launch { drawerState.close() } }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Tutup Sidebar", tint = TextCream)
                            }
                        }

                        HorizontalDivider(color = MysticalCardBorder, modifier = Modifier.padding(vertical = 4.dp))

                        // Navigation Items
                        val navItems = listOf(
                            NavigationDrawerItemData(
                                tabIndex = 0,
                                title = "Paranormal & Mahar",
                                subtitle = "${dukuns.count { it.active }} / ${dukuns.size} Aktif",
                                icon = Icons.Default.People
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 1,
                                title = "Basis Pengetahuan Primbon",
                                subtitle = "${knowledgeUnits.count { it.active }} / ${knowledgeUnits.size} Kaidah Aktif",
                                icon = Icons.Default.MenuBook
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 2,
                                title = "Integrasi API & Gateway",
                                subtitle = "Google Auth, Gemini AI, Midtrans, Play, SMTP",
                                icon = Icons.Default.Api
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 3,
                                title = "Pengguna & Kirim Tiket",
                                subtitle = "${users.size} Peziarah Terdaftar",
                                icon = Icons.Default.SupervisedUserCircle
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 4,
                                title = "Siaran Wangsit",
                                subtitle = "Broadcast Peziarah",
                                icon = Icons.Default.Campaign
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 5,
                                title = "Pemeliharaan & Update",
                                subtitle = if (paymentSettings.maintenanceModeEnabled) "⚠️ Maintenance Aktif" else "Normal & Auto Update",
                                icon = Icons.Default.Construction
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 6,
                                title = "Status & Transaksi",
                                subtitle = "${paymentOrders.count { it.status == "SUCCESS" }} Sukses",
                                icon = Icons.Default.Analytics
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 7,
                                title = "Analisis & Promo",
                                subtitle = "Grafik Pendapatan & Kode Diskon",
                                icon = Icons.Default.BarChart
                            ),
                            NavigationDrawerItemData(
                                tabIndex = 8,
                                title = "Sinkron Web Admin & Cloud",
                                subtitle = if (lastSyncTimestamp.isNotBlank()) "Tersinkron ($lastSyncTimestamp)" else "Mode Offline / Standalone",
                                icon = Icons.Default.CloudSync
                            )
                        )

                        navItems.forEach { item ->
                            val isSelected = activeTab == item.tabIndex
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MysticPurpleDeep else MysticalSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeTab = item.tabIndex
                                        coroutineScope.launch { drawerState.close() }
                                    }
                                    .border(
                                        1.dp,
                                        if (isSelected) MysticGoldAccent.copy(alpha = 0.6f) else MysticalCardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MysticGoldAccent else MysticPurpleLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) TextCream else TextMuted
                                        )
                                        Text(
                                            text = item.subtitle,
                                            fontSize = 9.sp,
                                            color = if (isSelected) MysticEmerald else TextMuted.copy(alpha = 0.7f)
                                        )
                                    }
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MysticGoldAccent)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action in Drawer
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                showResetConfirmDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticCoral),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MysticCoral.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Semua Default", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onBack,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MysticalSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TextCream, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kembali ke Aplikasi", fontSize = 11.sp, color = TextCream)
                        }
                    }
                }
            }
        }
    ) {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MysticalDarkBg)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 85.dp)
        ) {
            // 1. Mobile Optimized Admin Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticalSurface)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = TextCream,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Sidebar Toggle Button
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticalSurface)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Menu Navigasi",
                                tint = MysticGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column {
                            Text(
                                text = "Ruang Sesepuh",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Admin Dashboard",
                                style = MaterialTheme.typography.bodySmall,
                                color = MysticPurpleLight,
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Reset All Button (Compact)
                    OutlinedButton(
                        onClick = { showResetConfirmDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Stats Overview Grid (Optimized for narrow screens)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdminStatCard(
                        title = "Paranormal",
                        value = "${dukuns.count { it.active }}/${dukuns.size}",
                        icon = Icons.Default.People,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        title = "Transaksi",
                        value = "${paymentOrders.count { it.status == "SUCCESS" }} Sukses",
                        icon = Icons.Default.Payments,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        title = "Naskah",
                        value = "$totalConsultations",
                        icon = Icons.Default.AutoAwesome,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            // 3. Admin Responsive Subtab Selector (Horizontally scrollable for small screens)
            item {
                val scrollState = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MysticalSurface)
                        .padding(3.dp)
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        Triple("Paranormal", Icons.Default.People, 0),
                        Triple("Knowledge Base", Icons.Default.MenuBook, 1),
                        Triple("API & Gateway", Icons.Default.Api, 2),
                        Triple("Pengguna & Tiket", Icons.Default.SupervisedUserCircle, 3),
                        Triple("Siarkan", Icons.Default.Campaign, 4),
                        Triple("Pemeliharaan & Update", Icons.Default.Construction, 5),
                        Triple("Status", Icons.Default.Analytics, 6),
                        Triple("Analisis", Icons.Default.BarChart, 7),
                        Triple("Sinkron Web", Icons.Default.CloudSync, 8)
                    )
                    tabs.forEach { (label, icon, index) ->
                        val isSelected = activeTab == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MysticPurpleDeep else Color.Transparent)
                                .clickable { activeTab = index }
                                .padding(vertical = 7.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MysticGoldAccent else TextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) TextCream else TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // 4. Tab Content
            when (activeTab) {
                0 -> {
                    // Paranormals Configuration Header & Add Button
                    item {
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
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kelola Tokoh Paranormal",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextCream
                                        )
                                        Text(
                                            text = "Tambah karakter baru, kloning tokoh, atur mahar & status aktif",
                                            fontSize = 10.sp,
                                            color = MysticPurpleLight
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onResetDukuns,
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

                                // Main Add Dukun Button
                                Button(
                                    onClick = {
                                        dukunBeingEdited = null
                                        isCreatingNewDukun = true
                                        showDukunFormDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MysticPurpleDeep
                                    ),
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
                                        text = "+ Tambah Tokoh Paranormal Baru",
                                        fontWeight = FontWeight.Bold,
                                        color = TextCream,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // Paranormals Configuration List
                    items(dukuns) { dukun ->
                        AdminDukunCard(
                            dukun = dukun,
                            onUpdateDukunPrice = onUpdateDukunPrice,
                            onToggleDukunActive = onToggleDukunActive,
                            onEdit = {
                                dukunBeingEdited = it
                                isCreatingNewDukun = false
                                showDukunFormDialog = true
                            },
                            onDuplicate = {
                                dukunBeingEdited = it
                                isCreatingNewDukun = true
                                showDukunFormDialog = true
                            },
                            onDelete = {
                                dukunToDelete = it
                            }
                        )
                    }
                }
                1 -> {
                    // Knowledge Base Primbon & AI Grounding
                    item {
                        KnowledgeBaseSection(
                            knowledgeUnits = knowledgeUnits,
                            onAddKnowledgeUnit = onAddKnowledgeUnit,
                            onUpdateKnowledgeUnit = onUpdateKnowledgeUnit,
                            onDeleteKnowledgeUnit = onDeleteKnowledgeUnit,
                            onToggleActive = onToggleKnowledgeUnitActive,
                            onResetToDefault = onResetKnowledgeUnits,
                            adminFieldColors = adminFieldColors,
                            adminTextStyle = adminTextStyle
                        )
                    }
                }
                2 -> {
                    // Payment Gateways (Midtrans + Google Play Billing + E-Wallets)
                    item {
                        PaymentSettingsSection(
                            initialSettings = paymentSettings,
                            orders = paymentOrders,
                            adminFieldColors = adminFieldColors,
                            adminTextStyle = adminTextStyle,
                            onSave = onSavePaymentSettings,
                            onResetSettings = onResetPaymentSettings
                        )
                    }
                }
                3 -> {
                    // User Management & Direct Ticket/Crystal Granting (Persistent Database)
                    item {
                        UserManagementAdminSection(
                            users = users,
                            onGrantTickets = onGrantTickets,
                            onGrantCrystals = onGrantCrystals,
                            onUpdateRole = onUpdateUserRole,
                            onDeleteUser = onDeleteUser
                        )
                    }
                }
                4 -> {
                    // Broadcast Wangsit
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Kirim Wangsit Padepokan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = broadcastTitle,
                                    onValueChange = { broadcastTitle = it },
                                    label = { Text("Judul Wangsit") },
                                    textStyle = adminTextStyle,
                                    colors = adminFieldColors,
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = broadcastBody,
                                    onValueChange = { broadcastBody = it },
                                    label = { Text("Isi Pesan") },
                                    textStyle = adminTextStyle,
                                    colors = adminFieldColors,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        if (broadcastTitle.isNotBlank()) {
                                            onBroadcast(broadcastTitle, broadcastBody)
                                            broadcastTitle = ""
                                            broadcastBody = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Siarkan ke Semua Peziarah",
                                        fontWeight = FontWeight.Bold,
                                        color = MysticalDarkBg,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
                5 -> {
                    // System Maintenance, Custom Messages, & Auto-Update Check
                    item {
                        SystemMaintenanceAdminSection(
                            settings = paymentSettings,
                            isFortuneCardEnabled = isFortuneCardEnabled,
                            onToggleFortuneCard = onToggleFortuneCard,
                            onSaveSettings = onSavePaymentSettings,
                            onCheckUpdateNow = onCheckUpdateNow,
                            adminFieldColors = adminFieldColors,
                            adminTextStyle = adminTextStyle
                        )
                    }
                }
                6 -> {
                    // System Status
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Kondisi Sistem & Integrasi API Padepokan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "• Mode Pemeliharaan (Maintenance): ${if (paymentSettings.maintenanceModeEnabled) "AKTIF (Layar Ditahan)" else "STANDBY (Normal)"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (paymentSettings.maintenanceModeEnabled) MysticCoral else MysticEmerald
                                )
                                Text(
                                    text = "• Cek Update Otomatis di Awal: ${if (paymentSettings.autoCheckUpdateOnLaunch) "Aktif (v${paymentSettings.appCurrentVersion})" else "Nonaktif"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MysticEmerald
                                )
                                Text(
                                    text = "• Fitur Kartu Wangsit: ${if (isFortuneCardEnabled) "Aktif" else "Nonaktif (Default)"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (isFortuneCardEnabled) MysticEmerald else TextMuted
                                )
                                Text(
                                    text = "• Google Sign-In (OAuth 2.0): ${if (paymentSettings.googleAuthEnabled) "Aktif (${paymentSettings.googleWelcomeTickets} Tiket Bonus)" else "Nonaktif"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (paymentSettings.googleAuthEnabled) MysticEmerald else MysticCoral
                                )
                                Text(
                                    // TAHAP XX (FASE 63) — ringkasan kini menyebut penyedia AKTIF
                                    // (bisa Gemini atau DeepSeek), bukan menganggap Gemini selalu
                                    // yang dipakai.
                                    text = if (paymentSettings.aiProviderAktif == "deepseek") {
                                        "• Mesin Spiritual DeepSeek AI: ${if (paymentSettings.deepseekApiEnabled) "Aktif (${paymentSettings.deepseekModel})" else "Nonaktif"}"
                                    } else {
                                        "• Mesin Spiritual Gemini AI: ${if (paymentSettings.geminiApiEnabled) "Aktif (${paymentSettings.geminiModel})" else "Nonaktif"}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (
                                        (paymentSettings.aiProviderAktif == "deepseek" && paymentSettings.deepseekApiEnabled) ||
                                        (paymentSettings.aiProviderAktif != "deepseek" && paymentSettings.geminiApiEnabled)
                                    ) MysticEmerald else MysticCoral
                                )
                                Text(
                                    text = "• Basis Pengetahuan Primbon: Aktif (${knowledgeUnits.count { it.active }} kaidah grounding)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MysticEmerald
                                )
                                Text(
                                    text = "• Midtrans Payment Gateway: ${if (paymentSettings.midtransEnabled) "Aktif (${if (paymentSettings.midtransIsProduction) "Production Live" else "Sandbox"})" else "Nonaktif"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (paymentSettings.midtransEnabled) MysticEmerald else MysticCoral
                                )
                                Text(
                                    text = "• Google Play Billing: ${if (paymentSettings.googleBillingEnabled) "Aktif (${if (paymentSettings.googleTestSandboxMode) "Sandbox Tester" else "Live Store"})" else "Nonaktif"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (paymentSettings.googleBillingEnabled) MysticEmerald else MysticCoral
                                )
                                Text(
                                    text = "• Notifikasi SMTP / Resend & FCM: ${if (paymentSettings.enableEmailNotifications || paymentSettings.enablePushNotifications) "Aktif (${paymentSettings.smtpHost})" else "Nonaktif"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = if (paymentSettings.enableEmailNotifications || paymentSettings.enablePushNotifications) MysticEmerald else MysticCoral
                                )
                                Text(
                                    text = "• Sinkronisasi Web Admin: ${if (lastSyncTimestamp.isNotBlank()) "Tersinkron ($lastSyncTimestamp)" else "Siap Disinkronkan"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MysticEmerald
                                )
                                Text(
                                    text = "• Saluran Dompet Digital (14 E-Wallet & Bank VA): Berfungsi Penuh",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = TextCream
                                )
                            }
                        }
                    }
                }
                7 -> {
                    // Revenue Analytics & Promo Codes
                    item {
                        RevenueStatsSection(
                            stats = revenueStats,
                            promos = promoCodes,
                            onAddPromo = onAddPromoCode,
                            onDeletePromo = onDeletePromoCode,
                            adminFieldColors = adminFieldColors,
                            adminTextStyle = adminTextStyle
                        )
                    }
                }
                else -> {
                    // Web Admin & Cloud Sync (Tab 8)
                    item {
                        WebAdminSyncSection(
                            remoteSyncUrl = remoteSyncUrl,
                            lastSyncTimestamp = lastSyncTimestamp,
                            onUpdateSyncUrl = onUpdateRemoteSyncUrl,
                            onSyncNow = onSyncRemoteWebAdmin,
                            onImportJson = onImportSettingsJson,
                            onExportJson = onExportSettingsJson,
                            adminFieldColors = adminFieldColors,
                            adminTextStyle = adminTextStyle
                        )
                    }
                }
            }
        }
    }
}

private data class NavigationDrawerItemData(
    val tabIndex: Int,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun AdminDukunCard(
    dukun: Dukun,
    onUpdateDukunPrice: (Dukun, Int) -> Unit,
    onToggleDukunActive: (Dukun) -> Unit,
    onEdit: (Dukun) -> Unit = {},
    onDuplicate: (Dukun) -> Unit = {},
    onDelete: (Dukun) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ringColor = remember(dukun.ring) {
        try {
            Color(android.graphics.Color.parseColor(dukun.ring))
        } catch (_: Exception) {
            MysticPurplePrimary
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dukun.active) MysticalSurface else MysticalSurface.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (dukun.active) MysticPurpleDeep else MysticalCardBorder,
                RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Dukun avatar + Name + Title + Active Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(2.dp, ringColor, CircleShape)
                            .background(MysticalDarkBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dukun.img.isNotBlank()) {
                            AsyncImage(
                                model = dukun.img,
                                contentDescription = dukun.host,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "✨",
                                fontSize = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dukun.host,
                                fontSize = 14.sp,
                                color = if (dukun.active) TextCream else TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ringColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = dukun.dukunId,
                                    fontSize = 8.sp,
                                    color = ringColor,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Text(
                            text = dukun.test,
                            fontSize = 11.sp,
                            color = if (dukun.active) MysticGoldAccent else TextMuted.copy(alpha = 0.7f),
                            fontWeight = FontWeight.SemiBold
                        )
                        if (dukun.title.isNotBlank()) {
                            Text(
                                text = dukun.title,
                                fontSize = 9.sp,
                                color = MysticPurpleLight.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Status Badge & Switch
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (dukun.active) MysticEmerald.copy(alpha = 0.15f)
                                else MysticCoral.copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (dukun.active) "AKTIF" else "NONAKTIF",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dukun.active) MysticEmerald else MysticCoral
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Switch(
                        checked = dukun.active,
                        onCheckedChange = { onToggleDukunActive(dukun) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MysticEmerald,
                            checkedTrackColor = MysticPurpleDeep,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = MysticalDarkBg
                        ),
                        modifier = Modifier.scale(0.8f)
                    )
                }
            }

            // Middle Description & Artifact Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MysticalDarkBg.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MysticGoldAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Pusaka: ${dukun.artifactName.ifBlank { "Roda Waktu" }}",
                        fontSize = 10.sp,
                        color = TextCream,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                if (dukun.needsTarget) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MysticCoral.copy(alpha = 0.15f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "2 Tanggal (Pasangan)",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticCoral
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MysticEmerald.copy(alpha = 0.15f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "1 Tanggal (Mandiri)",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticEmerald
                        )
                    }
                }
            }

            HorizontalDivider(color = MysticalCardBorder.copy(alpha = 0.5f))

            // Bottom Controls: Action Buttons (Edit, Kloning, Hapus) + Price Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Action Buttons Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Edit Button
                    OutlinedButton(
                        onClick = { onEdit(dukun) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Edit", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }

                    // Clone / Duplicate Button
                    OutlinedButton(
                        onClick = { onDuplicate(dukun) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticPurpleLight),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticPurpleLight.copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Kloning", modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Kloning", fontSize = 9.sp, fontWeight = FontWeight.Medium)
                    }

                    // Delete Button
                    IconButton(
                        onClick = { onDelete(dukun) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Hapus",
                            tint = MysticCoral.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Price Stepper Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MysticalDarkBg)
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                    Text(
                        text = "Mahar:",
                        fontSize = 9.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                    )

                    IconButton(
                        onClick = { if (dukun.costN > 1) onUpdateDukunPrice(dukun, dukun.costN - 1) },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "-", tint = MysticGoldAccent, modifier = Modifier.size(12.dp))
                    }

                    Text(
                        text = "${dukun.costN} Tiket",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = MysticGoldBright,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    IconButton(
                        onClick = { if (dukun.costN < 10) onUpdateDukunPrice(dukun, dukun.costN + 1) },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "+", tint = MysticGoldAccent, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DukunFormDialog(
    initialDukun: Dukun?,
    isNew: Boolean,
    availableDukuns: List<Dukun>,
    onSave: (Dukun, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    // Form States
    var dukunId by remember { mutableStateOf(if (isNew && initialDukun != null) "${initialDukun.dukunId}_klon" else initialDukun?.dukunId ?: "tokoh_${System.currentTimeMillis().toString().takeLast(4)}") }
    var host by remember { mutableStateOf(if (isNew && initialDukun != null) "${initialDukun.host} (Klon)" else initialDukun?.host ?: "") }
    var test by remember { mutableStateOf(initialDukun?.test ?: "") }
    var title by remember { mutableStateOf(initialDukun?.title ?: "The Pattern Reader") }
    var img by remember { mutableStateOf(initialDukun?.img ?: "") }
    var ring by remember { mutableStateOf(initialDukun?.ring ?: "#8B5CF6") }
    var costKind by remember { mutableStateOf(initialDukun?.costKind ?: "tiket") }
    var costN by remember { mutableIntStateOf(initialDukun?.costN ?: 1) }
    var needsTarget by remember { mutableStateOf(initialDukun?.needsTarget ?: false) }
    var energy by remember { mutableStateOf(initialDukun?.energy ?: "Tenang, hangat, penuh wibawa") }
    var trait by remember { mutableStateOf(initialDukun?.trait ?: "Bijak, tajam membaca situasi batin.") }
    var motto by remember { mutableStateOf(initialDukun?.motto ?: "Setiap pola punya cerita, dan setiap cerita punya jalan.") }
    var artifactName by remember { mutableStateOf(initialDukun?.artifactName ?: "Roda Tiga Puluh Lima Hari") }
    var artifactDesc by remember { mutableStateOf(initialDukun?.artifactDesc ?: "Melihat lapisan waktu dan energi yang tersembunyi.") }
    var greet by remember { mutableStateOf(initialDukun?.greet ?: "Duduklah di samping tungku, tenangkan napasmu. Mari kita buka wangsitnya.") }
    var ask by remember { mutableStateOf(initialDukun?.ask ?: "Bisikkan tanggal lahirmu, biar semesta menyelaraskan energimu...") }
    var desc by remember { mutableStateOf(initialDukun?.desc ?: "Bagaimana kecenderunganmu dalam berpikir, berinteraksi, dan merespons tekanan hidup?") }
    var get1 by remember { mutableStateOf(initialDukun?.gets?.getOrNull(0) ?: "Profil Utama & Cara Berpikir") }
    var get2 by remember { mutableStateOf(initialDukun?.gets?.getOrNull(1) ?: "Kekuatan Batin & Titik Rawan") }
    var get3 by remember { mutableStateOf(initialDukun?.gets?.getOrNull(2) ?: "Laku Spiritual & Langkah Praktis") }
    var active by remember { mutableStateOf(initialDukun?.active ?: true) }

    var errorMessage by remember { mutableStateOf("") }

    // Preset Avatars list
    val presetAvatars = emptyList<Pair<String, String>>()

    // Preset Aura Colors
    val presetRings = listOf(
        Pair("Ungu", "#8B5CF6"),
        Pair("Pink", "#FF6B97"),
        Pair("Toska", "#2DD4BF"),
        Pair("Emas", "#F5B759"),
        Pair("Koral", "#FF9A76"),
        Pair("Biru", "#38BDF8"),
        Pair("Mawar", "#F43F5E"),
        Pair("Hijau", "#10B981")
    )

    val formFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPureWhite,
        unfocusedTextColor = TextPureWhite,
        focusedContainerColor = InputContainerFocusedColor,
        unfocusedContainerColor = InputContainerColor,
        focusedBorderColor = MysticGoldAccent,
        unfocusedBorderColor = MysticPurplePrimary.copy(alpha = 0.5f),
        focusedLabelColor = MysticGoldBright,
        unfocusedLabelColor = MysticPurpleLight,
        focusedPlaceholderColor = TextMuted,
        unfocusedPlaceholderColor = TextMuted,
        cursorColor = MysticGoldBright
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(20.dp)),
            color = MysticalDarkBg,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, MysticPurpleDeep)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Modal Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MysticalSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticPurpleDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isNew) Icons.Default.PersonAdd else Icons.Default.Edit,
                                contentDescription = null,
                                tint = MysticGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isNew) "Tambah Tokoh Paranormal" else "Edit Tokoh ${initialDukun?.host}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextCream
                            )
                            Text(
                                text = "Lengkapi formulir untuk menambahkan/mengkloning karakter dukun",
                                fontSize = 10.sp,
                                color = MysticPurpleLight
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextMuted)
                    }
                }

                // Modal Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Template Cloner Selector Section
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MysticPurpleDeep, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kloning Cepat dari Template yang Sudah Ada:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextCream)
                            }
                            Text("Pilih tokoh di bawah untuk mengisi otomatis formulir ini:", fontSize = 10.sp, color = MysticPurpleLight)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableDukuns.forEach { t ->
                                    OutlinedButton(
                                        onClick = {
                                            if (isNew) {
                                                dukunId = "${t.dukunId}_klon"
                                                host = "${t.host} (Klon)"
                                            } else {
                                                host = t.host
                                            }
                                            test = t.test
                                            title = t.title
                                            img = t.img
                                            ring = t.ring
                                            costKind = t.costKind
                                            costN = t.costN
                                            needsTarget = t.needsTarget
                                            energy = t.energy
                                            trait = t.trait
                                            motto = t.motto
                                            artifactName = t.artifactName
                                            artifactDesc = t.artifactDesc
                                            greet = t.greet
                                            ask = t.ask
                                            desc = t.desc
                                            get1 = t.gets.getOrNull(0) ?: ""
                                            get2 = t.gets.getOrNull(1) ?: ""
                                            get3 = t.gets.getOrNull(2) ?: ""
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticPurpleDeep),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("Salin ${t.host}", fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }

                    // Avatar Picker Section
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MysticalCardBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Foto Avatar & Warna Aura Ring", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextCream)

                            // Preset Avatars
                            Text("Pilih Avatar Preset Padepokan:", fontSize = 10.sp, color = MysticPurpleLight)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetAvatars.forEach { (name, url) ->
                                    val isSelected = img == url
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) MysticPurpleDeep else Color.Transparent)
                                            .clickable { img = url }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, if (isSelected) MysticGoldAccent else Color.Transparent, CircleShape)
                                        ) {
                                            AsyncImage(
                                                model = url,
                                                contentDescription = name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(name, fontSize = 8.sp, color = if (isSelected) MysticGoldBright else TextMuted, maxLines = 1)
                                    }
                                }
                            }

                            // Custom Image URL
                            OutlinedTextField(
                                value = img,
                                onValueChange = { img = it },
                                label = { Text("Atau Masukkan URL Gambar Kustom") },
                                textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                                colors = formFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Aura Color Chips
                            Text("Pilih Warna Aura Ring:", fontSize = 10.sp, color = MysticPurpleLight)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetRings.forEach { (colorName, hex) ->
                                    val c = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { MysticPurplePrimary }
                                    val isSelected = ring.equals(hex, ignoreCase = true)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (isSelected) MysticPurpleDeep else MysticalDarkBg)
                                            .border(1.dp, if (isSelected) MysticGoldAccent else MysticalCardBorder, RoundedCornerShape(20.dp))
                                            .clickable { ring = hex }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(colorName, fontSize = 9.sp, color = if (isSelected) TextCream else TextMuted)
                                    }
                                }
                            }
                        }
                    }

                    // Section 1: Identitas Tokoh
                    Text("1. Identitas & Gelar Tokoh", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticGoldAccent)

                    OutlinedTextField(
                        value = dukunId,
                        onValueChange = { dukunId = it.lowercase().replace(" ", "_") },
                        label = { Text("ID Karakter (Slug Unik, cth: cermin, guru_batin)") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 12.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Nama Tokoh / Paranormal (cth: Mbah Aruna, Nyai Ratu)") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 12.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = test,
                            onValueChange = { test = it },
                            label = { Text("Spesialisasi (cth: Pola Utama)") },
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                            colors = formFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Gelar Inggris (cth: The Pattern Reader)") },
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                            colors = formFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Section 2: Pusaka, Energi, & Watak
                    Text("2. Karakter, Energi & Pusaka Keramat", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticGoldAccent)

                    OutlinedTextField(
                        value = energy,
                        onValueChange = { energy = it },
                        label = { Text("Aura & Energi Batin (cth: Tenang, hangat, penuh wibawa)") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = trait,
                        onValueChange = { trait = it },
                        label = { Text("Sifat & Watak (cth: Bijak, tajam membaca situasi)") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = motto,
                        onValueChange = { motto = it },
                        label = { Text("Semboyan / Pepatah Karakter") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = artifactName,
                            onValueChange = { artifactName = it },
                            label = { Text("Nama Pusaka / Artefak") },
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                            colors = formFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = artifactDesc,
                            onValueChange = { artifactDesc = it },
                            label = { Text("Khasiat Pusaka") },
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                            colors = formFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Section 3: Dialog & Konsultasi
                    Text("3. Sapaan, Petunjuk & Deskripsi Konsultasi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticGoldAccent)

                    OutlinedTextField(
                        value = greet,
                        onValueChange = { greet = it },
                        label = { Text("Sapaan Sambutan di Ruang Konsultasi") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    OutlinedTextField(
                        value = ask,
                        onValueChange = { ask = it },
                        label = { Text("Petunjuk Input Tanggal Lahir") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Deskripsi Layanan (Ditampilkan di Kartu Beranda)") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    // 3 Poin Manfaat
                    Text("3 Poin Wangsit yang Didapatkan Peziarah:", fontSize = 10.sp, color = MysticPurpleLight)
                    OutlinedTextField(
                        value = get1,
                        onValueChange = { get1 = it },
                        label = { Text("Poin Manfaat 1") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = get2,
                        onValueChange = { get2 = it },
                        label = { Text("Poin Manfaat 2") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = get3,
                        onValueChange = { get3 = it },
                        label = { Text("Poin Manfaat 3") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPureWhite, fontSize = 11.sp),
                        colors = formFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Section 4: Pengaturan Mahar & Target
                    Text("4. Pengaturan Mahar & Status", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticGoldAccent)

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Needs Target Switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Memerlukan Tanggal Pasangan / Target?", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextCream)
                                    Text(
                                        if (needsTarget) "Meminta 2 tanggal lahir (cth: jodoh, atasan, partner)" else "Hanya 1 tanggal lahir peziarah (mandiri)",
                                        fontSize = 9.sp,
                                        color = MysticPurpleLight
                                    )
                                }
                                Switch(
                                    checked = needsTarget,
                                    onCheckedChange = { needsTarget = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MysticCoral,
                                        checkedTrackColor = MysticPurpleDeep
                                    )
                                )
                            }

                            HorizontalDivider(color = MysticalCardBorder.copy(alpha = 0.5f))

                            // Cost Stepper
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mahar Tiket per Konsultasi:", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (costN > 1) costN-- },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "-", tint = MysticGoldAccent)
                                    }
                                    Text("$costN Tiket", fontSize = 13.sp, fontWeight = FontWeight.Black, color = MysticGoldBright, modifier = Modifier.padding(horizontal = 6.dp))
                                    IconButton(
                                        onClick = { if (costN < 10) costN++ },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "+", tint = MysticGoldAccent)
                                    }
                                }
                            }

                            HorizontalDivider(color = MysticalCardBorder.copy(alpha = 0.5f))

                            // Active Switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Status Tokoh Aktif di Beranda", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = active,
                                    onCheckedChange = { active = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MysticEmerald,
                                        checkedTrackColor = MysticPurpleDeep
                                    )
                                )
                            }
                        }
                    }

                    // Error Message
                    if (errorMessage.isNotBlank()) {
                        Text(
                            text = errorMessage,
                            color = MysticCoral,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Modal Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MysticalSurface)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batalkan", color = TextCream, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            if (dukunId.isBlank()) {
                                errorMessage = "ID Karakter tidak boleh kosong."
                                return@Button
                            }
                            if (host.isBlank()) {
                                errorMessage = "Nama Tokoh tidak boleh kosong."
                                return@Button
                            }
                            if (test.isBlank()) {
                                errorMessage = "Gelar Keahlian tidak boleh kosong."
                                return@Button
                            }

                            val newDukun = Dukun(
                                dukunId = dukunId.trim(),
                                host = host.trim(),
                                test = test.trim(),
                                title = title.trim(),
                                img = img.trim(),
                                ring = ring.trim(),
                                costKind = costKind,
                                costN = costN,
                                needsTarget = needsTarget,
                                energy = energy.trim(),
                                trait = trait.trim(),
                                motto = motto.trim(),
                                artifactName = artifactName.trim(),
                                artifactDesc = artifactDesc.trim(),
                                greet = greet.trim(),
                                ask = ask.trim(),
                                desc = desc.trim(),
                                gets = listOf(get1.trim(), get2.trim(), get3.trim()).filter { it.isNotBlank() },
                                active = active,
                                sortOrder = initialDukun?.sortOrder ?: availableDukuns.size,
                                // Susulan 2026-09-03 -- bug NYATA ditemukan (pola identik yang
                                // baru saja diperbaiki di KnowledgeUnitFormDialog): dialog ini
                                // tidak punya editor untuk culture/cardSummary/notGets/
                                // premiumTeaser, tapi sebelum baris ini ditambahkan, menyimpan
                                // (bahkan sekadar toggle status aktif pada dukun LAMA) SELALU
                                // mengonstruksi ulang Dukun tanpa field-field ini -- diam-diam
                                // menimpanya balik ke nilai bawaan generik begitu tersimpan.
                                // Lebih parah dari kasus KnowledgeUnit: `culture` & `notGets` &
                                // `premiumTeaser` SUNGGUH tampil ke pengguna (ConsultScreen.kt)
                                // -- Halmeoni Bomi (Korea), Obaa Hoshi (Jepang), Papo Amanzi
                                // (Zulu), dst. akan diam-diam menunjukkan "Kasepuhan Jawa"
                                // setelah admin menyunting hal sepele apa pun pada mereka.
                                culture = initialDukun?.culture ?: "Kasepuhan Jawa",
                                cardSummary = initialDukun?.cardSummary ?: "",
                                notGets = initialDukun?.notGets ?: emptyList(),
                                premiumTeaser = initialDukun?.premiumTeaser ?: ""
                            )

                            onSave(newDukun, isNew)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Karakter", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.padding(all = 0.dp)
)

@Composable
fun PaymentSettingsSection(
    initialSettings: PaymentGatewaySettings,
    orders: List<PaymentOrder>,
    adminFieldColors: TextFieldColors,
    adminTextStyle: androidx.compose.ui.text.TextStyle,
    onSave: (PaymentGatewaySettings) -> Unit,
    onResetSettings: () -> Unit = {}
) {
    val clipboardManager = LocalClipboardManager.current
    var subTab by remember { mutableIntStateOf(0) } 
    // 0: Google Sign-In, 1: AI Gemini, 2: Midtrans, 3: 14 E-Wallet & Bank, 4: Google Play, 5: Notif & SMTP, 6: Cloud CDN, 7: Buku Kas

    // 1. Google Auth State
    var googleAuthEnabled by remember(initialSettings) { mutableStateOf(initialSettings.googleAuthEnabled) }
    var googleClientId by remember(initialSettings) { mutableStateOf(initialSettings.googleClientId) }
    var googleClientSecret by remember(initialSettings) { mutableStateOf(initialSettings.googleClientSecret) }
    var googleAndroidSha1Fingerprint by remember(initialSettings) { mutableStateOf(initialSettings.googleAndroidSha1Fingerprint) }
    var showGoogleClientSecret by remember { mutableStateOf(false) }
    var googleWelcomeTickets by remember(initialSettings) { mutableIntStateOf(initialSettings.googleWelcomeTickets) }
    var googleAllowedDomains by remember(initialSettings) { mutableStateOf(initialSettings.googleAllowedDomains) }
    var googleRequireEmailVerification by remember(initialSettings) { mutableStateOf(initialSettings.googleRequireEmailVerification) }

    // 2. Gemini AI State
    var geminiApiEnabled by remember(initialSettings) { mutableStateOf(initialSettings.geminiApiEnabled) }
    var geminiApiKey by remember(initialSettings) { mutableStateOf(initialSettings.geminiApiKey) }
    var geminiModel by remember(initialSettings) { mutableStateOf(initialSettings.geminiModel) }
    var geminiTemperature by remember(initialSettings) { mutableDoubleStateOf(initialSettings.geminiTemperature) }
    var geminiMaxOutputTokens by remember(initialSettings) { mutableIntStateOf(initialSettings.geminiMaxOutputTokens) }
    var geminiSystemInstruction by remember(initialSettings) { mutableStateOf(initialSettings.geminiSystemInstruction) }

    // 2b. TAHAP XX (FASE 63) — Penyedia AI aktif + DeepSeek State. Tidak ada default
    // tersembunyi di kode -- `aiProviderAktif` di sinilah satu-satunya sumber kebenaran
    // penyedia mana yang dipakai (lihat KelyraAIEngine.callAiApi).
    var aiProviderAktif by remember(initialSettings) { mutableStateOf(initialSettings.aiProviderAktif) }
    var deepseekApiEnabled by remember(initialSettings) { mutableStateOf(initialSettings.deepseekApiEnabled) }
    var deepseekApiKey by remember(initialSettings) { mutableStateOf(initialSettings.deepseekApiKey) }
    var deepseekModel by remember(initialSettings) { mutableStateOf(initialSettings.deepseekModel) }
    var deepseekTemperature by remember(initialSettings) { mutableDoubleStateOf(initialSettings.deepseekTemperature) }
    var deepseekMaxOutputTokens by remember(initialSettings) { mutableIntStateOf(initialSettings.deepseekMaxOutputTokens) }

    // 3. Midtrans State
    var midtransEnabled by remember(initialSettings) { mutableStateOf(initialSettings.midtransEnabled) }
    var midtransIsProduction by remember(initialSettings) { mutableStateOf(initialSettings.midtransIsProduction) }
    var midtransServerKey by remember(initialSettings) { mutableStateOf(initialSettings.midtransServerKey) }
    var midtransClientKey by remember(initialSettings) { mutableStateOf(initialSettings.midtransClientKey) }
    var midtransMerchantId by remember(initialSettings) { mutableStateOf(initialSettings.midtransMerchantId) }
    var webhookUrl by remember(initialSettings) { mutableStateOf(initialSettings.webhookUrl) }
    var autoCreditSimulation by remember(initialSettings) { mutableStateOf(initialSettings.autoCreditSimulation) }
    var showMidtransServerKey by remember { mutableStateOf(false) }
    var showFcmKey by remember { mutableStateOf(false) }

    // 4. Wallet ON/OFF States
    var enableQris by remember(initialSettings) { mutableStateOf(initialSettings.enableQris) }
    var enableGopay by remember(initialSettings) { mutableStateOf(initialSettings.enableGopay) }
    var enableShopeePay by remember(initialSettings) { mutableStateOf(initialSettings.enableShopeePay) }
    var enableDana by remember(initialSettings) { mutableStateOf(initialSettings.enableDana) }
    var enableOvo by remember(initialSettings) { mutableStateOf(initialSettings.enableOvo) }
    var enableLinkAja by remember(initialSettings) { mutableStateOf(initialSettings.enableLinkAja) }
    var enableBcaVa by remember(initialSettings) { mutableStateOf(initialSettings.enableBcaVa) }
    var enableMandiriVa by remember(initialSettings) { mutableStateOf(initialSettings.enableMandiriVa) }
    var enableBriVa by remember(initialSettings) { mutableStateOf(initialSettings.enableBriVa) }
    var enableBniVa by remember(initialSettings) { mutableStateOf(initialSettings.enableBniVa) }
    var enableCimbVa by remember(initialSettings) { mutableStateOf(initialSettings.enableCimbVa) }
    var enableCreditCard by remember(initialSettings) { mutableStateOf(initialSettings.enableCreditCard) }
    var enableAlfamart by remember(initialSettings) { mutableStateOf(initialSettings.enableAlfamart) }
    var enableIndomaret by remember(initialSettings) { mutableStateOf(initialSettings.enableIndomaret) }

    // 5. Google Play State
    var googleBillingEnabled by remember(initialSettings) { mutableStateOf(initialSettings.googleBillingEnabled) }
    var googleTestSandboxMode by remember(initialSettings) { mutableStateOf(initialSettings.googleTestSandboxMode) }
    var googleBase64PublicKey by remember(initialSettings) { mutableStateOf(initialSettings.googleBase64PublicKey) }
    var googleServiceAccountEmail by remember(initialSettings) { mutableStateOf(initialSettings.googleServiceAccountEmail) }
    var googleMerchantId by remember(initialSettings) { mutableStateOf(initialSettings.googleMerchantId) }
    var requireServerVerification by remember(initialSettings) { mutableStateOf(initialSettings.requireServerVerification) }

    // 6. SMTP & Notification State
    var smtpHost by remember(initialSettings) { mutableStateOf(initialSettings.smtpHost) }
    var smtpPort by remember(initialSettings) { mutableIntStateOf(initialSettings.smtpPort) }
    var smtpApiKey by remember(initialSettings) { mutableStateOf(initialSettings.smtpApiKey) }
    var smtpSenderEmail by remember(initialSettings) { mutableStateOf(initialSettings.smtpSenderEmail) }
    var fcmServerKey by remember(initialSettings) { mutableStateOf(initialSettings.fcmServerKey) }
    var enableEmailNotifications by remember(initialSettings) { mutableStateOf(initialSettings.enableEmailNotifications) }
    var enablePushNotifications by remember(initialSettings) { mutableStateOf(initialSettings.enablePushNotifications) }

    // 7. Cloud Storage CDN State
    var mediaCdnEndpoint by remember(initialSettings) { mutableStateOf(initialSettings.mediaCdnEndpoint) }
    var imageUploadApiKey by remember(initialSettings) { mutableStateOf(initialSettings.imageUploadApiKey) }
    var maxUploadSizeMb by remember(initialSettings) { mutableIntStateOf(initialSettings.maxUploadSizeMb) }

    fun commitSettings() {
        val updated = initialSettings.copy(
            googleAuthEnabled = googleAuthEnabled,
            googleClientId = googleClientId,
            googleClientSecret = googleClientSecret,
            googleAndroidSha1Fingerprint = googleAndroidSha1Fingerprint,
            googleWelcomeTickets = googleWelcomeTickets,
            googleAllowedDomains = googleAllowedDomains,
            googleRequireEmailVerification = googleRequireEmailVerification,

            geminiApiEnabled = geminiApiEnabled,
            geminiApiKey = geminiApiKey,
            geminiModel = geminiModel,
            geminiTemperature = geminiTemperature,
            geminiMaxOutputTokens = geminiMaxOutputTokens,
            geminiSystemInstruction = geminiSystemInstruction,

            aiProviderAktif = aiProviderAktif,
            deepseekApiEnabled = deepseekApiEnabled,
            deepseekApiKey = deepseekApiKey,
            deepseekModel = deepseekModel,
            deepseekTemperature = deepseekTemperature,
            deepseekMaxOutputTokens = deepseekMaxOutputTokens,

            midtransEnabled = midtransEnabled,
            midtransIsProduction = midtransIsProduction,
            midtransServerKey = midtransServerKey,
            midtransClientKey = midtransClientKey,
            midtransMerchantId = midtransMerchantId,
            webhookUrl = webhookUrl,
            autoCreditSimulation = autoCreditSimulation,

            enableQris = enableQris,
            enableGopay = enableGopay,
            enableShopeePay = enableShopeePay,
            enableDana = enableDana,
            enableOvo = enableOvo,
            enableLinkAja = enableLinkAja,
            enableBcaVa = enableBcaVa,
            enableMandiriVa = enableMandiriVa,
            enableBriVa = enableBriVa,
            enableBniVa = enableBniVa,
            enableCimbVa = enableCimbVa,
            enableCreditCard = enableCreditCard,
            enableAlfamart = enableAlfamart,
            enableIndomaret = enableIndomaret,

            googleBillingEnabled = googleBillingEnabled,
            googleTestSandboxMode = googleTestSandboxMode,
            googleBase64PublicKey = googleBase64PublicKey,
            googleServiceAccountEmail = googleServiceAccountEmail,
            googleMerchantId = googleMerchantId,
            requireServerVerification = requireServerVerification,

            smtpHost = smtpHost,
            smtpPort = smtpPort,
            smtpApiKey = smtpApiKey,
            smtpSenderEmail = smtpSenderEmail,
            fcmServerKey = fcmServerKey,
            enableEmailNotifications = enableEmailNotifications,
            enablePushNotifications = enablePushNotifications,

            mediaCdnEndpoint = mediaCdnEndpoint,
            imageUploadApiKey = imageUploadApiKey,
            maxUploadSizeMb = maxUploadSizeMb
        )
        onSave(updated)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Sub-tabs for All API & Gateway Integrations
        val scrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MysticalSurface)
                .padding(3.dp)
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val subTabsList = listOf(
                "Google Login",
                "Gemini AI",
                "Midtrans API",
                "14 Dompet & Bank",
                "Google Play",
                "Notif & SMTP",
                "Cloud CDN",
                "Buku Transaksi"
            )
            subTabsList.forEachIndexed { index, label ->
                val isSelected = subTab == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MysticPurplePrimary else Color.Transparent)
                        .clickable { subTab = index }
                        .padding(vertical = 6.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MysticalDarkBg else TextCream
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                // 1. GOOGLE AUTH & OAUTH 2.0 API CONFIGURATION
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Google Sign-In & OAuth 2.0",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Autentikasi akun Google peziarah & kuota sambutan",
                                    fontSize = 10.sp,
                                    color = MysticPurpleLight
                                )
                            }
                            Switch(
                                checked = googleAuthEnabled,
                                onCheckedChange = { googleAuthEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        // v1 status banner: credentials below are staged for when real
                        // Google Sign-In gets built (needs the Billing-Library-style SDK
                        // wiring, plus these credentials). Until then, tapping "Login with
                        // Google" in the app creates a simulated identity — see
                        // KelyraRepository.loginWithGoogle().
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MysticPurpleDeep.copy(alpha = 0.35f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MysticGoldBright, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Status v1: login Google di aplikasi masih SIMULASI (identitas acak, bukan akun Google sungguhan). " +
                                    "Kredensial di bawah ini hanya DISIMPAN untuk persiapan — belum dipakai kode manapun. " +
                                    "Saat siap dikembangkan jadi OAuth asli: (1) buat OAuth Client ID bertipe Android di Google Cloud Console " +
                                    "untuk package \"${BuildConfig.APPLICATION_ID}\" + SHA-1 di bawah, (2) isi Client ID/Secret & SHA-1 di sini, " +
                                    "(3) tambahkan Google Sign-In SDK ke kode (belum ada di v1 ini).",
                                fontSize = 9.sp,
                                color = TextCream,
                                lineHeight = 13.sp
                            )
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        // Package name info (read-only) — what you register in Cloud Console.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Package Name:", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = BuildConfig.APPLICATION_ID, fontSize = 10.sp, color = MysticGoldAccent, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(onClick = { clipboardManager.setText(AnnotatedString(BuildConfig.APPLICATION_ID)) }, modifier = Modifier.size(20.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Salin Package Name", tint = MysticGoldAccent, modifier = Modifier.size(13.dp))
                            }
                        }

                        // Google OAuth Client ID
                        OutlinedTextField(
                            value = googleClientId,
                            onValueChange = { googleClientId = it },
                            label = { Text("Web / OAuth 2.0 Client ID") },
                            placeholder = { Text("YOUR_CLIENT_ID.apps.googleusercontent.com") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Google Client Secret — masked, it's a real secret like the
                        // Midtrans/FCM keys.
                        OutlinedTextField(
                            value = googleClientSecret,
                            onValueChange = { googleClientSecret = it },
                            label = { Text("OAuth Client Secret (Server Token)") },
                            placeholder = { Text("GOCSPX-xxxx...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (showGoogleClientSecret) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showGoogleClientSecret = !showGoogleClientSecret }) {
                                    Icon(
                                        imageVector = if (showGoogleClientSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Tampilkan/Sembunyikan Client Secret",
                                        tint = MysticGoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )

                        // Android signing key SHA-1 fingerprint — required to register an
                        // Android-type OAuth client for real Google Sign-In later.
                        OutlinedTextField(
                            value = googleAndroidSha1Fingerprint,
                            onValueChange = { googleAndroidSha1Fingerprint = it },
                            label = { Text("SHA-1 Fingerprint (Signing Key)") },
                            placeholder = { Text("AA:BB:CC:...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Welcome Bonus Tickets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tiket Gratis Sambutan Google User:", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.SemiBold)
                                Text("Diberikan otomatis saat login perdana", fontSize = 9.sp, color = TextMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (googleWelcomeTickets > 0) googleWelcomeTickets-- },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "-", tint = MysticGoldAccent)
                                }
                                Text("$googleWelcomeTickets Tiket", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticGoldBright, modifier = Modifier.padding(horizontal = 4.dp))
                                IconButton(
                                    onClick = { googleWelcomeTickets++ },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "+", tint = MysticGoldAccent)
                                }
                            }
                        }

                        // Allowed Domains
                        OutlinedTextField(
                            value = googleAllowedDomains,
                            onValueChange = { googleAllowedDomains = it },
                            label = { Text("Domain Whitelist (* untuk semua email)") },
                            placeholder = { Text("* atau gmail.com, company.com") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Require Email Verification
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wajibkan Email Terverifikasi Google", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.SemiBold)
                                Text("Tolak akun Google yang email_verified = false", fontSize = 9.sp, color = TextMuted)
                            }
                            Switch(
                                checked = googleRequireEmailVerification,
                                onCheckedChange = { googleRequireEmailVerification = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // POINT 5 pattern applied here too: clears the credential
                            // fields back to blank instead of only offering a reset to
                            // the bundled placeholder values.
                            OutlinedButton(
                                onClick = {
                                    googleClientId = ""
                                    googleClientSecret = ""
                                    googleAndroidSha1Fingerprint = ""
                                    showGoogleClientSecret = false
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticCoral),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticCoral.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Hapus Kunci", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    googleAuthEnabled = true
                                    googleClientId = ""
                                    googleClientSecret = ""
                                    googleAndroidSha1Fingerprint = ""
                                    googleWelcomeTickets = 5
                                    googleAllowedDomains = "*"
                                    googleRequireEmailVerification = true
                                    showGoogleClientSecret = false
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset Default", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { commitSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Simpan Google Auth", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                        }
                    }
                }
            }
            1 -> {
                // 2. GEMINI AI / SPIRITUAL ORACLE ENGINE API
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Mesin Spiritual Gemini AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "AI generative oracle untuk ramalan & naskah weton",
                                    fontSize = 10.sp,
                                    color = MysticEmerald
                                )
                            }
                            Switch(
                                checked = geminiApiEnabled,
                                onCheckedChange = { geminiApiEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        // API Key
                        OutlinedTextField(
                            value = geminiApiKey,
                            onValueChange = { geminiApiKey = it },
                            label = { Text("Google AI / Gemini API Key") },
                            placeholder = { Text("AIzaSy...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Model selection
                        OutlinedTextField(
                            value = geminiModel,
                            onValueChange = { geminiModel = it },
                            label = { Text("Model ID (cth: gemini-2.5-flash / gemini-2.5-pro)") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Max Tokens & Temperature
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = geminiTemperature.toString(),
                                onValueChange = { geminiTemperature = it.toDoubleOrNull() ?: 0.7 },
                                label = { Text("Temperature (0.0 - 1.0)") },
                                textStyle = adminTextStyle,
                                colors = adminFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = geminiMaxOutputTokens.toString(),
                                onValueChange = { geminiMaxOutputTokens = it.toIntOrNull() ?: 8192 },
                                label = { Text("Max Tokens Output") },
                                textStyle = adminTextStyle,
                                colors = adminFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        // System Prompt Persona
                        OutlinedTextField(
                            value = geminiSystemInstruction,
                            onValueChange = { geminiSystemInstruction = it },
                            label = { Text("Prompt Instruksi Persona Dasar Sesepuh") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    geminiApiEnabled = true
                                    geminiApiKey = "AIzaSy_Kelyra_Spiritual_Oracle_Engine_Key"
                                    geminiModel = "gemini-2.5-flash"
                                    geminiTemperature = 0.75
                                    geminiMaxOutputTokens = 8192
                                    geminiSystemInstruction = "Kamu adalah sesepuh peramal bijak Padepokan Kelyra berwibawa, penuh empati, dan mendalam..."
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset AI", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { commitSettings() },
                                colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Simpan Gemini API", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // TAHAP XX (FASE 63) — pemilih penyedia AI aktif. Satu-satunya sumber
                // kebenaran ("tidak ada main AI, main AI adalah AI yg dipilih admin secara
                // manual" -- keputusan eksplisit pemilik). Ditaruh di antara kartu Gemini &
                // kartu DeepSeek supaya jelas ini mengatur KEDUANYA, bukan milik salah satu.
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Penyedia AI Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Seluruh panggilan (Tahap 2, Tahap 3, obrolan lanjutan, gerbang) memakai penyedia ini. Tidak ada gagal-alih otomatis ke penyedia lain.",
                            fontSize = 10.sp,
                            color = MysticGoldAccent
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("gemini" to "Gemini", "deepseek" to "DeepSeek").forEach { (nilai, label) ->
                                val aktif = aiProviderAktif == nilai
                                OutlinedButton(
                                    onClick = { aiProviderAktif = nilai },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = if (aktif) {
                                        ButtonDefaults.outlinedButtonColors(
                                            containerColor = MysticEmerald,
                                            contentColor = MysticalDarkBg
                                        )
                                    } else {
                                        ButtonDefaults.outlinedButtonColors(contentColor = TextCream)
                                    },
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (aktif) MysticEmerald else MysticalCardBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (aktif) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Button(
                            onClick = { commitSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Simpan Penyedia Aktif", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // TAHAP XX (FASE 63) — kartu setelan DeepSeek, sama pola persis dengan
                // kartu Gemini di atas (enabled switch, kunci [dekoratif -- kunci nyata
                // dari DEEPSEEK_API_KEY env var, sama seperti Gemini, lihat KelyraAIEngine.
                // callDeepSeekApi], model, suhu/batas token, reset/simpan).
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Mesin Spiritual DeepSeek AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Penyedia AI alternatif di luar Gemini",
                                    fontSize = 10.sp,
                                    color = MysticEmerald
                                )
                            }
                            Switch(
                                checked = deepseekApiEnabled,
                                onCheckedChange = { deepseekApiEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        OutlinedTextField(
                            value = deepseekApiKey,
                            onValueChange = { deepseekApiKey = it },
                            label = { Text("DeepSeek API Key") },
                            placeholder = { Text("sk-...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = deepseekModel,
                            onValueChange = { deepseekModel = it },
                            label = { Text("Model ID (cth: deepseek-v4-flash / deepseek-v4-pro)") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = deepseekTemperature.toString(),
                                onValueChange = { deepseekTemperature = it.toDoubleOrNull() ?: 0.75 },
                                label = { Text("Temperature (0.0 - 2.0)") },
                                textStyle = adminTextStyle,
                                colors = adminFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = deepseekMaxOutputTokens.toString(),
                                onValueChange = { deepseekMaxOutputTokens = it.toIntOrNull() ?: 8192 },
                                label = { Text("Max Tokens Output") },
                                textStyle = adminTextStyle,
                                colors = adminFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    deepseekApiEnabled = false
                                    deepseekApiKey = "sk-kelyra_deepseek_engine_key"
                                    deepseekModel = "deepseek-v4-flash"
                                    deepseekTemperature = 0.75
                                    deepseekMaxOutputTokens = 8192
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset AI", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { commitSettings() },
                                colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Simpan DeepSeek API", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            2 -> {
                // 3. MIDTRANS CONFIGURATION
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Midtrans Payment Gateway",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "QRIS, VA, GoPay, ShopeePay & Kartu Kredit",
                                    fontSize = 10.sp,
                                    color = MysticPurpleLight
                                )
                            }
                            Switch(
                                checked = midtransEnabled,
                                onCheckedChange = { midtransEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        // Mode switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mode Operasional:",
                                fontSize = 11.sp,
                                color = TextCream,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (midtransIsProduction) "PRODUCTION" else "SANDBOX",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (midtransIsProduction) MysticEmerald else MysticGoldBright
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = midtransIsProduction,
                                    onCheckedChange = { midtransIsProduction = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = MysticGoldAccent, checkedTrackColor = MysticPurpleDeep)
                                )
                            }
                        }

                        // Server Key Input — masked by default (this is a merchant secret,
                        // never render it in the clear unless the admin explicitly asks).
                        OutlinedTextField(
                            value = midtransServerKey,
                            onValueChange = { midtransServerKey = it },
                            label = { Text("Server Key (Midtrans)") },
                            placeholder = { Text("SB-Mid-server-xxxx...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (showMidtransServerKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showMidtransServerKey = !showMidtransServerKey }) {
                                    Icon(
                                        imageVector = if (showMidtransServerKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Tampilkan/Sembunyikan Server Key",
                                        tint = MysticGoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )

                        // SOLUTION FOR POINT 6: surface whether this key will actually hit
                        // real Midtrans, or fall back to the simulated flow — previously
                        // this detection existed deep inside MidtransApiClient but nothing
                        // told the admin (or the checkout screen) which mode was active.
                        val midtransIsDemo = MidtransApiClient.isDemoServerKey(midtransServerKey)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (midtransIsDemo) Icons.Default.Info else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (midtransIsDemo) MysticGoldBright else MysticEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (midtransIsDemo)
                                    "Server Key ini terdeteksi SANDBOX/DEMO — transaksi akan DISIMULASIKAN, bukan pembayaran nyata."
                                else
                                    "Server Key terdeteksi VALID — checkout akan memanggil API Midtrans yang sesungguhnya.",
                                fontSize = 9.sp,
                                color = if (midtransIsDemo) MysticGoldBright else MysticEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Client Key Input
                        OutlinedTextField(
                            value = midtransClientKey,
                            onValueChange = { midtransClientKey = it },
                            label = { Text("Client Key (Snap JS/SDK)") },
                            placeholder = { Text("SB-Mid-client-xxxx...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Merchant ID
                        OutlinedTextField(
                            value = midtransMerchantId,
                            onValueChange = { midtransMerchantId = it },
                            label = { Text("Merchant ID") },
                            placeholder = { Text("G892716301") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Webhook URL
                        OutlinedTextField(
                            value = webhookUrl,
                            onValueChange = { webhookUrl = it },
                            label = { Text("Webhook Notification URL") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    clipboardManager.setText(AnnotatedString(webhookUrl))
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Salin Webhook", tint = MysticGoldAccent, modifier = Modifier.size(16.dp))
                                }
                            },
                            singleLine = true
                        )

                        // Auto credit simulation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Simulasi Pembayaran Interaktif",
                                    fontSize = 11.sp,
                                    color = TextCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Membuka dialog Snap / QRIS saat checkout",
                                    fontSize = 9.sp,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = autoCreditSimulation,
                                onCheckedChange = { autoCreditSimulation = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // POINT 5: delete button — clears the keys back to blank
                            // (blank keys already fall back to the safe simulated flow via
                            // MidtransApiClient.isDemoServerKey) instead of only offering a
                            // "reset to bundled sandbox default" option.
                            OutlinedButton(
                                onClick = {
                                    midtransServerKey = ""
                                    midtransClientKey = ""
                                    showMidtransServerKey = false
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticCoral),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticCoral.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Hapus Kunci", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    midtransEnabled = true
                                    midtransIsProduction = false
                                    midtransServerKey = MidtransApiClient.BUNDLED_SANDBOX_SERVER_KEY
                                    midtransClientKey = "SB-Mid-client-kelyra_pub_2810"
                                    midtransMerchantId = "G892716301"
                                    webhookUrl = "https://kelyra.padepokan.id/api/v1/payment/midtrans/webhook"
                                    autoCreditSimulation = true
                                    showMidtransServerKey = false
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset Midtrans", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { commitSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticGoldAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Simpan Midtrans", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                        }
                    }
                }
            }
            3 -> {
                // 4. 14 DOMPET DIGITAL & VIRTUAL ACCOUNT BANKS
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "14 Saluran Dompet Digital & Bank",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Atur tombol ON/OFF per metode pembayaran",
                                    fontSize = 10.sp,
                                    color = MysticPurpleLight
                                )
                            }
                        }

                        // Batch quick actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    enableQris = true; enableGopay = true; enableShopeePay = true
                                    enableDana = true; enableOvo = true; enableLinkAja = true
                                    enableBcaVa = true; enableMandiriVa = true; enableBriVa = true
                                    enableBniVa = true; enableCimbVa = true; enableCreditCard = true
                                    enableAlfamart = true; enableIndomaret = true
                                    commitSettings()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticEmerald),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(text = "Nyalakan Semua", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    enableQris = true; enableGopay = true; enableShopeePay = true
                                    enableDana = true; enableOvo = true; enableLinkAja = true
                                    enableBcaVa = false; enableMandiriVa = false; enableBriVa = false
                                    enableBniVa = false; enableCimbVa = false; enableCreditCard = false
                                    enableAlfamart = false; enableIndomaret = false
                                    commitSettings()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text(text = "Hanya E-Wallet", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        Text("DOMPET DIGITAL (E-WALLETS)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = MysticGoldAccent)

                        WalletToggleItem("QRIS (Semua Bank & E-Wallet)", "Gojek, OVO, DANA, ShopeePay, BCA", Icons.Default.QrCode, enableQris) { enableQris = it }
                        WalletToggleItem("GoPay & GoPay Later", "Pembayaran instan aplikasi Gojek", Icons.Default.PhoneAndroid, enableGopay) { enableGopay = it }
                        WalletToggleItem("ShopeePay", "Dompet Shopee & SPayLater", Icons.Default.ShoppingBag, enableShopeePay) { enableShopeePay = it }
                        WalletToggleItem("DANA Dompet Digital", "Dompet digital resmi DANA", Icons.Default.AccountBalanceWallet, enableDana) { enableDana = it }
                        WalletToggleItem("OVO Cash & Points", "Pembayaran OVO mobile", Icons.Default.PhoneIphone, enableOvo) { enableOvo = it }
                        WalletToggleItem("LinkAja", "Layanan dompet digital BUMN", Icons.Default.Wallet, enableLinkAja) { enableLinkAja = it }

                        HorizontalDivider(color = MysticalCardBorder)

                        Text("TRANSFER BANK (VIRTUAL ACCOUNT)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = MysticGoldAccent)

                        WalletToggleItem("BCA Virtual Account", "BCA Mobile, myBCA, KlikBCA & ATM", Icons.Default.AccountBalance, enableBcaVa) { enableBcaVa = it }
                        WalletToggleItem("Mandiri Virtual Account", "Livin' by Mandiri & ATM", Icons.Default.AccountBalance, enableMandiriVa) { enableMandiriVa = it }
                        WalletToggleItem("BRI Virtual Account (BRIVA)", "BRImo & ATM Bank BRI", Icons.Default.AccountBalance, enableBriVa) { enableBriVa = it }
                        WalletToggleItem("BNI Virtual Account", "BNI Mobile Banking & ATM", Icons.Default.AccountBalance, enableBniVa) { enableBniVa = it }
                        WalletToggleItem("CIMB Niaga Virtual Account", "OCTO Mobile & OCTO Clicks", Icons.Default.AccountBalance, enableCimbVa) { enableCimbVa = it }

                        HorizontalDivider(color = MysticalCardBorder)

                        Text("KARTU ONLINE & GERAI RETAIL", fontSize = 10.sp, fontWeight = FontWeight.Black, color = MysticGoldAccent)

                        WalletToggleItem("Kartu Kredit / Debit Online", "Visa, Mastercard, JCB 3D-Secure", Icons.Default.CreditCard, enableCreditCard) { enableCreditCard = it }
                        WalletToggleItem("Indomaret / Isaku", "Gerai kasir Indomaret & Ceriamart", Icons.Default.Storefront, enableIndomaret) { enableIndomaret = it }
                        WalletToggleItem("Alfamart / Alfa Group", "Gerai Alfamart, Alfamidi & DanDan", Icons.Default.Storefront, enableAlfamart) { enableAlfamart = it }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = { commitSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Simpan Saluran Pembayaran", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                        }
                    }
                }
            }
            4 -> {
                // 5. GOOGLE PLAY BILLING CONFIGURATION
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Google Play In-App Billing",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Google Pay, Pulsa Operator & Saldo Play",
                                    fontSize = 10.sp,
                                    color = MysticEmerald
                                )
                            }
                            Switch(
                                checked = googleBillingEnabled,
                                onCheckedChange = { googleBillingEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        // POINT 4: this switch now genuinely controls which billing path
                        // runs (see MainViewModel.confirmAndCompletePayment) — ON uses the
                        // local simulator (GooglePlayBillingManager, no real Play dialog,
                        // no real charge), OFF uses the real Billing Library
                        // (RealGooglePlayBillingManager) and opens a real purchase sheet.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode Sandbox / DEMO (bukan pembayaran nyata):",
                                    fontSize = 11.sp,
                                    color = TextCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (googleTestSandboxMode)
                                        "AKTIF — checkout memakai simulator lokal, tidak membuka Google Play sungguhan."
                                    else
                                        "NONAKTIF — checkout akan membuka layar pembayaran Google Play yang sesungguhnya (butuh produk aktif di Play Console).",
                                    fontSize = 9.sp,
                                    color = if (googleTestSandboxMode) MysticGoldBright else MysticEmerald
                                )
                            }
                            Switch(
                                checked = googleTestSandboxMode,
                                onCheckedChange = { googleTestSandboxMode = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        // Google Base64 Public License Key
                        OutlinedTextField(
                            value = googleBase64PublicKey,
                            onValueChange = { googleBase64PublicKey = it },
                            label = { Text("Base64 Public License Key") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )

                        // Google Service Account Email
                        OutlinedTextField(
                            value = googleServiceAccountEmail,
                            onValueChange = { googleServiceAccountEmail = it },
                            label = { Text("Service Account Email") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Google Merchant ID
                        OutlinedTextField(
                            value = googleMerchantId,
                            onValueChange = { googleMerchantId = it },
                            label = { Text("Merchant Account ID") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // SKU Mappings Info
                        Text(
                            text = "Pemetaan SKU Paket Kristal:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticGoldAccent
                        )
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MysticalDarkBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("• Starter (50 Kristal): com.kelyra.crystals.50", fontSize = 9.sp, color = TextCream)
                                Text("• Medium (120 Kristal): com.kelyra.crystals.120", fontSize = 9.sp, color = TextCream)
                                Text("• Super (300 Kristal): com.kelyra.crystals.300", fontSize = 9.sp, color = TextCream)
                                Text("• Fortune (750 Kristal): com.kelyra.crystals.750", fontSize = 9.sp, color = TextCream)
                            }
                        }

                        // Require Server Signature Verification
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Verifikasi RSA Signature Pembelian",
                                    fontSize = 11.sp,
                                    color = TextCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Cegah manipulasi payload lokal",
                                    fontSize = 9.sp,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = requireServerVerification,
                                onCheckedChange = { requireServerVerification = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    googleBillingEnabled = true
                                    googleTestSandboxMode = true
                                    googleBase64PublicKey = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3...kelyra_play_license_key"
                                    googleServiceAccountEmail = "kelyra-play-billing@kelyra-padepokan.iam.gserviceaccount.com"
                                    googleMerchantId = "BCR2DN4TXGABCDE"
                                    requireServerVerification = true
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset Play", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { commitSettings() },
                                colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Simpan Play Store", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            5 -> {
                // 6. NOTIFIKASI & RESEND SMTP GATEWAY API
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Notifikasi & Gateway Email SMTP",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Resend API, SMTP & Firebase Cloud Messaging",
                                    fontSize = 10.sp,
                                    color = MysticPurpleLight
                                )
                            }
                            Switch(
                                checked = enableEmailNotifications,
                                onCheckedChange = { enableEmailNotifications = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        HorizontalDivider(color = MysticalCardBorder)

                        // SMTP Host & Port
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = smtpHost,
                                onValueChange = { smtpHost = it },
                                label = { Text("SMTP Host") },
                                placeholder = { Text("smtp.resend.com") },
                                textStyle = adminTextStyle,
                                colors = adminFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.5f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = smtpPort.toString(),
                                onValueChange = { smtpPort = it.toIntOrNull() ?: 587 },
                                label = { Text("Port") },
                                textStyle = adminTextStyle,
                                colors = adminFieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.7f),
                                singleLine = true
                            )
                        }

                        // Resend / SMTP API Key
                        OutlinedTextField(
                            value = smtpApiKey,
                            onValueChange = { smtpApiKey = it },
                            label = { Text("Resend / SMTP API Key") },
                            placeholder = { Text("re_xxxx...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Sender Email
                        OutlinedTextField(
                            value = smtpSenderEmail,
                            onValueChange = { smtpSenderEmail = it },
                            label = { Text("Pengirim Wangsit Email (From Address)") },
                            placeholder = { Text("wangsit@padepokan.kelyra.app") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // FCM Cloud Messaging Server Key — masked by default, same as Midtrans.
                        OutlinedTextField(
                            value = fcmServerKey,
                            onValueChange = { fcmServerKey = it },
                            label = { Text("Firebase Cloud Messaging (FCM) Key") },
                            placeholder = { Text("AAAA...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (showFcmKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showFcmKey = !showFcmKey }) {
                                    Icon(
                                        imageVector = if (showFcmKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Tampilkan/Sembunyikan FCM Key",
                                        tint = MysticGoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        )

                        // Push Notification Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Aktifkan Push Notifications HP", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.SemiBold)
                                Text("Siaran otomatis ke status bar peziarah", fontSize = 9.sp, color = TextMuted)
                            }
                            Switch(
                                checked = enablePushNotifications,
                                onCheckedChange = { enablePushNotifications = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = MysticEmerald, checkedTrackColor = MysticPurpleDeep)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // POINT 5: delete button, clears just the secret keys (FCM +
                            // SMTP API key) without touching host/sender/toggle settings.
                            OutlinedButton(
                                onClick = {
                                    fcmServerKey = ""
                                    smtpApiKey = ""
                                    showFcmKey = false
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticCoral),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticCoral.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Hapus Kunci", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    smtpHost = "smtp.resend.com"
                                    smtpPort = 587
                                    smtpApiKey = "re_KelyraSpiritual_ResendKey_9981"
                                    smtpSenderEmail = "wangsit@padepokan.kelyra.app"
                                    fcmServerKey = "AAAA9_Kelyra_FCM_Server_Key_7718"
                                    enableEmailNotifications = true
                                    enablePushNotifications = true
                                    showFcmKey = false
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset Notif", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { commitSettings() },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Simpan Gateway Notif", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                        }
                    }
                }
            }
            6 -> {
                // 7. CLOUD STORAGE & CDN MEDIA CONFIGURATION
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Cloud Storage & Media CDN",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hosting foto paranormal, pusaka keramat & kartu weton",
                            fontSize = 10.sp,
                            color = MysticPurpleLight
                        )

                        HorizontalDivider(color = MysticalCardBorder)

                        // Media CDN Endpoint
                        OutlinedTextField(
                            value = mediaCdnEndpoint,
                            onValueChange = { mediaCdnEndpoint = it },
                            label = { Text("Media CDN Endpoint URL") },
                            placeholder = { Text("https://your-cdn.com") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Upload API Secret Key
                        OutlinedTextField(
                            value = imageUploadApiKey,
                            onValueChange = { imageUploadApiKey = it },
                            label = { Text("Image Upload API Secret Key") },
                            placeholder = { Text("kelyra_cdn_secret_upload_key_...") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Max Size MB
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Batas Ukuran Upload Gambar:", fontSize = 11.sp, color = TextCream, fontWeight = FontWeight.SemiBold)
                                Text("Optimasi kompresi otomatis untuk kecepatan muat", fontSize = 9.sp, color = TextMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (maxUploadSizeMb > 1) maxUploadSizeMb-- },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "-", tint = MysticGoldAccent)
                                }
                                Text("$maxUploadSizeMb MB", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MysticGoldBright, modifier = Modifier.padding(horizontal = 4.dp))
                                IconButton(
                                    onClick = { maxUploadSizeMb++ },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "+", tint = MysticGoldAccent)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    mediaCdnEndpoint = ""
                                    imageUploadApiKey = "kelyra_cdn_secret_upload_key_8819"
                                    maxUploadSizeMb = 10
                                    commitSettings()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldAccent),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "Reset CDN", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { commitSettings() },
                                colors = ButtonDefaults.buttonColors(containerColor = MysticEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Simpan Media CDN", fontWeight = FontWeight.Bold, color = MysticalDarkBg, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            7 -> {
                // 8. LIVE TRANSACTION LOGS & CASH BOOK
                if (orders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada pesanan pembayaran yang dibuat.",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        orders.forEach { order ->
                            val isSuccess = order.status == "SUCCESS"
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "#${order.orderId}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextCream
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (order.gateway == "MIDTRANS") MysticPurpleDeep else MysticEmerald.copy(alpha = 0.3f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = order.gateway,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextCream
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${order.packageName} • ${order.channel}",
                                            fontSize = 10.sp,
                                            color = TextMuted
                                        )
                                        Text(
                                            text = order.createdAt,
                                            fontSize = 8.sp,
                                            color = TextMuted
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Rp ${order.amount.toInt()}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MysticGoldAccent
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (isSuccess) MysticEmerald.copy(alpha = 0.2f) else MysticCoral.copy(alpha = 0.2f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = order.status,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSuccess) MysticEmerald else MysticCoral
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
}

@Composable
fun WalletToggleItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isChecked) MysticalSurfaceLight else MysticalSurface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isChecked) MysticEmerald.copy(alpha = 0.4f) else MysticalCardBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable { onCheckedChange(!isChecked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isChecked) MysticEmerald.copy(alpha = 0.15f) else MysticPurpleDeep.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isChecked) MysticEmerald else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isChecked) TextCream else TextMuted
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    color = if (isChecked) MysticPurpleLight else TextMuted.copy(alpha = 0.7f),
                    lineHeight = 11.sp
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MysticEmerald,
                    checkedTrackColor = MysticPurpleDeep,
                    uncheckedThumbColor = TextMuted,
                    uncheckedTrackColor = MysticalDarkBg
                ),
                modifier = Modifier.scale(0.8f)
            )
        }
    }
}

@Composable
fun RevenueStatsSection(
    stats: List<com.example.kelyra.data.model.RevenueDataPoint>,
    promos: List<com.example.kelyra.data.model.PromoCode>,
    onAddPromo: (String, Int, Int, Int) -> Unit,
    onDeletePromo: (String) -> Unit,
    adminFieldColors: TextFieldColors,
    adminTextStyle: androidx.compose.ui.text.TextStyle
) {
    var promoCode by remember { mutableStateOf("") }
    var discountPct by remember { mutableStateOf("50") }
    var maxUses by remember { mutableStateOf("100") }
    var daysValid by remember { mutableStateOf("30") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Revenue Chart Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier.fillMaxWidth().border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Statistik Pendapatan (7 Hari Terakhir)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (stats.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        Text("Belum ada data pendapatan", color = TextMuted, fontSize = 12.sp)
                    }
                } else {
                    RevenueChart(stats = stats)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val totalRev = stats.sumOf { it.totalRevenue }
                    val totalOrd = stats.sumOf { it.orderCount }
                    Column {
                        Text("Total Pendapatan", fontSize = 10.sp, color = TextMuted)
                        Text("Rp ${totalRev.toInt()}", fontSize = 14.sp, fontWeight = FontWeight.Black, color = MysticGoldAccent)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Total Pesanan", fontSize = 10.sp, color = TextMuted)
                        Text("$totalOrd Sukses", fontSize = 14.sp, fontWeight = FontWeight.Black, color = TextCream)
                    }
                }
            }
        }

        // Promo Management Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier.fillMaxWidth().border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Manajemen Kode Promo",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )

                // Add Promo Form
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = promoCode,
                        onValueChange = { promoCode = it.uppercase() },
                        label = { Text("Kode Promo (cth: SAKTI50)") },
                        textStyle = adminTextStyle,
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountPct,
                            onValueChange = { discountPct = it },
                            label = { Text("Diskon %") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxUses,
                            onValueChange = { maxUses = it },
                            label = { Text("Maks Pakai") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = daysValid,
                            onValueChange = { daysValid = it },
                            label = { Text("Berlaku (Hari)") },
                            textStyle = adminTextStyle,
                            colors = adminFieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            if (promoCode.isNotBlank()) {
                                onAddPromo(promoCode, discountPct.toIntOrNull() ?: 0, maxUses.toIntOrNull() ?: 100, daysValid.toIntOrNull() ?: 30)
                                promoCode = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buat Kode Promo", fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MysticalCardBorder)

                // Promo List
                if (promos.isEmpty()) {
                    Text("Belum ada kode promo aktif", color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                } else {
                    promos.forEach { promo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MysticalDarkBg)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(promo.code, fontWeight = FontWeight.Bold, color = MysticGoldBright, fontSize = 14.sp)
                                Text("Diskon ${promo.discountPct}% • Sisa: ${promo.maxUses - promo.currentUses}/${promo.maxUses}", fontSize = 10.sp, color = TextMuted)
                            }
                            IconButton(onClick = { onDeletePromo(promo.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MysticCoral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RevenueChart(stats: List<com.example.kelyra.data.model.RevenueDataPoint>) {
    val maxRevenue = stats.maxOf { it.totalRevenue }.coerceAtLeast(1000.0)
    
    Box(modifier = Modifier.fillMaxWidth().height(160.dp).padding(vertical = 8.dp)) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val barWidth = (width / stats.size) * 0.7f
            val spacing = (width / stats.size) * 0.3f
            
            stats.forEachIndexed { index, dp ->
                val barHeight = (dp.totalRevenue / maxRevenue * height).toFloat()
                val x = index * (barWidth + spacing) + spacing / 2
                
                // Draw bar
                drawRect(
                    brush = Brush.verticalGradient(listOf(MysticPurpleLight, MysticPurpleDeep)),
                    topLeft = androidx.compose.ui.geometry.Offset(x, height - barHeight),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                )
                
                // Draw label placeholder (simplified)
            }
        }
        
        // Overlay labels
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.Bottom) {
            stats.forEach { dp ->
                Text(dp.dateLabel, fontSize = 9.sp, color = TextMuted)
            }
        }
    }
}

@Composable
fun AdminStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
        modifier = modifier.border(1.dp, MysticalCardBorder, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = TextCream)
            Text(text = title, fontSize = 9.sp, color = TextMuted)
        }
    }
}
