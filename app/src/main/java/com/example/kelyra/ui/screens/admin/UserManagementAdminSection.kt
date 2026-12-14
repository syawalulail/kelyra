package com.example.kelyra.ui.screens.admin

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.kelyra.data.db.UserEntity
import com.example.kelyra.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementAdminSection(
    users: List<UserEntity>,
    onGrantTickets: (String, Int, String) -> Unit,
    onGrantCrystals: (String, Int, String) -> Unit = { _, _, _ -> },
    onUpdateRole: (String, String) -> Unit = { _, _ -> },
    onDeleteUser: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedUserForGrant by remember { mutableStateOf<UserEntity?>(null) }
    var showGrantDialog by remember { mutableStateOf(false) }
    var showUserDetailDialog by remember { mutableStateOf<UserEntity?>(null) }

    // Grant Ticket form states
    var ticketAmountInput by remember { mutableStateOf("5") }
    var grantReasonInput by remember { mutableStateOf("Berkah Khusus dari Sesepuh Padepokan") }
    var grantCurrencyType by remember { mutableStateOf("tiket") } // "tiket" or "kristal"

    val filteredUsers = remember(users, searchQuery) {
        if (searchQuery.isBlank()) users
        else {
            val q = searchQuery.trim().lowercase()
            users.filter {
                it.name.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.id.lowercase().contains(q)
            }
        }
    }

    val totalTicketsInCirculation = remember(users) { users.sumOf { it.tickets } }
    val totalCrystalsInCirculation = remember(users) { users.sumOf { it.crystals } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Stats & Circulation Summary Header
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticPurpleDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupervisedUserCircle,
                                contentDescription = null,
                                tint = MysticGoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Database Pengguna & Tiket",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextCream
                            )
                            Text(
                                text = "Penyimpanan persisten Room — Saldo aman & tidak hilang saat relogin",
                                fontSize = 11.sp,
                                color = MysticEmerald
                            )
                        }
                    }

                    Button(
                        onClick = {
                            selectedUserForGrant = users.firstOrNull()
                            ticketAmountInput = "5"
                            grantReasonInput = "Berkah Sambutan Khusus Sesepuh"
                            grantCurrencyType = "tiket"
                            showGrantDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MysticGoldAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint = MysticalDarkBg,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Kirim Tiket",
                            color = MysticalDarkBg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = MysticalCardBorder)

                // Circulation Metrics Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MysticalDarkBg)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Total Pengguna", fontSize = 10.sp, color = TextMuted)
                            Text("${users.size} Akun", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextCream)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MysticalDarkBg)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Tiket Beredar", fontSize = 10.sp, color = MysticGoldAccent)
                            Text("$totalTicketsInCirculation Tiket", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MysticGoldBright)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MysticalDarkBg)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Kristal Beredar", fontSize = 10.sp, color = MysticPurpleLight)
                            Text("$totalCrystalsInCirculation Kristal", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MysticPurpleLight)
                        }
                    }
                }
            }
        }

        // 2. Search & Filter Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari berdasarkan Nama, Email, atau ID Pengguna...", fontSize = 12.sp, color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MysticalSurface,
                unfocusedContainerColor = MysticalSurface,
                focusedBorderColor = MysticGoldAccent,
                unfocusedBorderColor = MysticalCardBorder,
                focusedTextColor = TextCream,
                unfocusedTextColor = TextCream
            ),
            singleLine = true
        )

        // 3. User List
        if (filteredUsers.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PersonOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Tidak ada pengguna ditemukan", color = TextCream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Coba gunakan kata kunci pencarian lain.", color = TextMuted, fontSize = 11.sp)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredUsers.forEach { user ->
                    UserRowCard(
                        user = user,
                        onGrantClicked = {
                            selectedUserForGrant = user
                            ticketAmountInput = "5"
                            grantReasonInput = "Hadiah Berkah Sesepuh"
                            grantCurrencyType = "tiket"
                            showGrantDialog = true
                        },
                        onDetailClicked = {
                            showUserDetailDialog = user
                        }
                    )
                }
            }
        }
    }

    // 4. Modal Dialog: Kirim Tiket / Berkah ke Pengguna Tertentu
    if (showGrantDialog && selectedUserForGrant != null) {
        val targetUser = selectedUserForGrant!!
        Dialog(onDismissRequest = { showGrantDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticGoldAccent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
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
                                    .background(MysticGoldAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = MysticGoldBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Kirim Tiket / Berkah",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextCream
                                )
                                Text(
                                    text = "Ditransfer langsung ke saldo akun target",
                                    fontSize = 10.sp,
                                    color = MysticEmerald
                                )
                            }
                        }

                        IconButton(onClick = { showGrantDialog = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    HorizontalDivider(color = MysticalCardBorder)

                    // Target User Badge
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MysticalDarkBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (targetUser.role == "admin") MysticPurpleDeep else MysticalSurfaceLight
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = targetUser.name.take(1).uppercase(),
                                    fontWeight = FontWeight.Black,
                                    color = if (targetUser.role == "admin") MysticGoldAccent else TextCream,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = targetUser.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = TextCream
                                )
                                Text(
                                    text = targetUser.email,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${targetUser.tickets} Tiket",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticGoldAccent
                                )
                                Text(
                                    text = "${targetUser.crystals} Kristal",
                                    fontSize = 10.sp,
                                    color = MysticPurpleLight
                                )
                            }
                        }
                    }

                    // Currency Selector (Tiket vs Kristal)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { grantCurrencyType = "tiket" },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (grantCurrencyType == "tiket") MysticPurpleDeep else MysticalDarkBg
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kirim Tiket", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextCream)
                        }

                        Button(
                            onClick = { grantCurrencyType = "kristal" },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (grantCurrencyType == "kristal") MysticPurpleDeep else MysticalDarkBg
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Diamond, contentDescription = null, tint = MysticPurpleLight, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kirim Kristal", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextCream)
                        }
                    }

                    // Amount Presets
                    Text("Jumlah yang akan dikirim:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextCream)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = if (grantCurrencyType == "tiket") listOf("1", "3", "5", "10", "25", "50") else listOf("10", "25", "50", "100", "250", "500")
                        presets.forEach { preset ->
                            val isSelected = ticketAmountInput == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MysticGoldAccent else MysticalDarkBg)
                                    .clickable { ticketAmountInput = preset }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+$preset",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MysticalDarkBg else TextCream
                                )
                            }
                        }
                    }

                    // Custom Amount Input
                    OutlinedTextField(
                        value = ticketAmountInput,
                        onValueChange = { str ->
                            if (str.all { it.isDigit() }) ticketAmountInput = str
                        },
                        label = { Text("Jumlah Angka Kustom", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(
                                if (grantCurrencyType == "tiket") Icons.Default.ConfirmationNumber else Icons.Default.Diamond,
                                contentDescription = null,
                                tint = if (grantCurrencyType == "tiket") MysticGoldAccent else MysticPurpleLight,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MysticalDarkBg,
                            unfocusedContainerColor = MysticalDarkBg,
                            focusedBorderColor = MysticGoldAccent,
                            unfocusedBorderColor = MysticalCardBorder,
                            focusedTextColor = TextCream,
                            unfocusedTextColor = TextCream
                        ),
                        singleLine = true
                    )

                    // Reason / Note Input
                    OutlinedTextField(
                        value = grantReasonInput,
                        onValueChange = { grantReasonInput = it },
                        label = { Text("Alasan / Catatan Berkah Wangsit", fontSize = 11.sp) },
                        placeholder = { Text("Contoh: Bonus Ritual Khusus / Hadiah Sesepuh", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = MysticPurpleLight, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MysticalDarkBg,
                            unfocusedContainerColor = MysticalDarkBg,
                            focusedBorderColor = MysticGoldAccent,
                            unfocusedBorderColor = MysticalCardBorder,
                            focusedTextColor = TextCream,
                            unfocusedTextColor = TextCream
                        ),
                        singleLine = true
                    )

                    // Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showGrantDialog = false },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextCream)
                        ) {
                            Text("Batal", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                val amount = ticketAmountInput.toIntOrNull() ?: 1
                                if (amount > 0) {
                                    if (grantCurrencyType == "tiket") {
                                        onGrantTickets(targetUser.id, amount, grantReasonInput.ifBlank { "Hadiah Berkah Sesepuh" })
                                    } else {
                                        onGrantCrystals(targetUser.id, amount, grantReasonInput.ifBlank { "Hadiah Berkah Sesepuh" })
                                    }
                                    showGrantDialog = false
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MysticGoldAccent),
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Kirim ${ticketAmountInput} ${if (grantCurrencyType == "tiket") "Tiket" else "Kristal"}",
                                color = MysticalDarkBg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // 5. Modal Dialog: Detail User & Kelola Akun
    if (showUserDetailDialog != null) {
        val user = showUserDetailDialog!!
        val dateFormatted = remember(user.createdAt) {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(user.createdAt))
        }

        Dialog(onDismissRequest = { showUserDetailDialog = null }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profil Detail Pengguna",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextCream
                        )
                        IconButton(onClick = { showUserDetailDialog = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    HorizontalDivider(color = MysticalCardBorder)

                    // User Info Table
                    DetailInfoRow("ID Pengguna", user.id)
                    DetailInfoRow("Nama Lengkap", user.name)
                    DetailInfoRow("Email", user.email)
                    DetailInfoRow("Peran (Role)", user.role.uppercase(), isHighlight = user.role == "admin")
                    DetailInfoRow("Saldo Tiket", "${user.tickets} Tiket")
                    DetailInfoRow("Saldo Kristal", "${user.crystals} Kristal")
                    DetailInfoRow("Bahasa Pilihan", user.language.uppercase())
                    DetailInfoRow("Terdaftar Sejak", dateFormatted)

                    HorizontalDivider(color = MysticalCardBorder)

                    // Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                selectedUserForGrant = user
                                showUserDetailDialog = null
                                showGrantDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MysticGoldAccent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Beri Tiket", color = MysticalDarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        if (user.role != "admin") {
                            OutlinedButton(
                                onClick = {
                                    onUpdateRole(user.id, "admin")
                                    showUserDetailDialog = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticPurpleLight),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Jadikan Admin", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserRowCard(
    user: UserEntity,
    onGrantClicked: () -> Unit,
    onDetailClicked: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (user.role == "admin") MysticGoldAccent.copy(alpha = 0.5f) else MysticalCardBorder, RoundedCornerShape(14.dp))
            .clickable { onDetailClicked() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (user.role == "admin")
                            Brush.linearGradient(listOf(MysticPurpleDeep, KelyraPlumPurple))
                        else
                            Brush.linearGradient(listOf(MysticalSurfaceLight, MysticalDarkBg))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.name.take(1).uppercase(),
                    fontWeight = FontWeight.Black,
                    color = if (user.role == "admin") MysticGoldAccent else TextCream,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Name & Email
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = user.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TextCream
                    )
                    if (user.role == "admin") {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MysticGoldAccent.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("ADMIN", fontSize = 9.sp, fontWeight = FontWeight.Black, color = MysticGoldAccent)
                        }
                    }
                }
                Text(
                    text = user.email,
                    fontSize = 11.sp,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${user.tickets} Tiket", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MysticGoldAccent)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Diamond, contentDescription = null, tint = MysticPurpleLight, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${user.crystals} Kristal", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MysticPurpleLight)
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action Button: Kirim Tiket
            Button(
                onClick = onGrantClicked,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = MysticGoldAccent, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+Tiket", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextCream)
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 11.sp, color = TextMuted)
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isHighlight) MysticGoldAccent else TextCream
        )
    }
}
