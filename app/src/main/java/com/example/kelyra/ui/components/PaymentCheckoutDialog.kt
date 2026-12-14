package com.example.kelyra.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.kelyra.data.model.PackageDef
import com.example.kelyra.data.model.PaymentGatewaySettings
import com.example.kelyra.data.model.PaymentOrder
import com.example.kelyra.data.payment.RegionPricing
import com.example.kelyra.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun PaymentCheckoutDialog(
    pkg: PackageDef,
    activeOrder: PaymentOrder?,
    settings: PaymentGatewaySettings,
    isProcessing: Boolean,
    language: String,
    verificationStep: String = "",
    appliedPromo: com.example.kelyra.data.model.PromoCode? = null,
    promoError: String? = null,
    onValidatePromo: (String) -> Unit = {},
    onInitiateOrder: (packageId: String, gateway: String, channel: String) -> Unit,
    onConfirmPayment: (orderId: String) -> Unit,
    onSimulateSandboxPayment: ((orderId: String) -> Unit)? = null,
    isIndonesiaRegion: Boolean = true,
    onDismiss: () -> Unit
) {
    val isId = language == "id"
    val clipboardManager = LocalClipboardManager.current
    // Susulan 2026-09-04 -- gerbang bawaan mengikuti region terdeteksi: MIDTRANS
    // (Rupiah, rel domestik) untuk Indonesia, GOOGLE_PLAY (harga terlokalkan Play
    // sendiri) untuk non-Indonesia -- keduanya tetap bisa dipilih manual, ini cuma
    // bawaan, bukan penguncian.
    var selectedGateway by remember { mutableStateOf(if (isIndonesiaRegion) "MIDTRANS" else "GOOGLE_PLAY") }
    var selectedChannel by remember { mutableStateOf("QRIS") }
    var copiedToast by remember { mutableStateOf(false) }
    var promoInput by remember { mutableStateOf("") }

    // Susulan 2026-09-06 -- BUG NYATA di jalur uang, ditemukan saat audit.
    // Dulu: `remember { 900 }` yang di-reset ke 900 tiap LaunchedEffect lalu
    // dikurangi 1 per detik. Tiga masalah sekaligus:
    //  1. Memutar layar me-reset hitung mundur ke 15:00 -- padahal order-nya
    //     tidak ikut diperpanjang. Timer berbohong ke pengguna.
    //  2. Menutup lalu membuka lagi dialognya juga me-reset ke 15:00.
    //  3. Menghitung mundur di memori, bukan dari waktu order sungguhnya --
    //     app di-background 20 menit lalu dibuka lagi tetap menampilkan sisa
    //     waktu, padahal order-nya sudah kedaluwarsa di sisi gerbang bayar.
    // Sekarang: SELALU diturunkan dari `order.createdAt`, dan detaknya cuma
    // memicu hitung ulang -- bukan menyimpan angkanya. Tahan rotasi & background
    // secara alami karena sumber kebenarannya jam, bukan variabel.
    var detak by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeOrder?.orderId) {
        if (activeOrder != null && activeOrder.status == "PENDING") {
            while (true) {
                delay(1000)
                detak++
            }
        }
    }
    val remainingSeconds = remember(activeOrder?.orderId, detak) {
        sisaDetikPembayaran(activeOrder?.createdAt)
    }

    Dialog(
        onDismissRequest = {
            if (!isProcessing) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalDarkBg),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .border(1.5.dp, MysticGoldAccent.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Bar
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
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MysticGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isId) "Gerbang Pembayaran" else "Payment Gateway",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextCream
                            )
                            Text(
                                text = if (activeOrder != null) "#${activeOrder.orderId}" else if (isId) "Pilih Jalur Transaksi" else "Select Gateway",
                                fontSize = 11.sp,
                                color = MysticPurpleLight
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MysticalSurface)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = TextCream,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Package Details Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MysticPurplePrimary.copy(alpha = 0.15f), MysticGoldAccent.copy(alpha = 0.1f))
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MysticPurpleDeep),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Diamond,
                                        contentDescription = null,
                                        tint = MysticGoldBright,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${pkg.crystals} ${if (isId) "Kristal Wangsit" else "Crystals"}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = TextCream
                                    )
                                    Text(
                                        text = if (pkg.note.isNotBlank()) pkg.note else if (isId) "Tanpa kedaluwarsa" else "No expiry",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                // Susulan 2026-09-04 -- harga mengikuti gerbang terpilih:
                                // MIDTRANS selalu domestik (Rupiah, gateway itu tidak bisa
                                // memproses mata uang lain); GOOGLE_PLAY mengikuti region
                                // terdeteksi. Promo kode (diskon %) SENGAJA tetap dihitung
                                // dari harga domestik & berlabel "Rp" -- kode promo ini
                                // memang khusus jalur Midtrans domestik, di luar cakupan
                                // perubahan ini.
                                val (_, labelGerbang, _) = RegionPricing.hargaUntukGerbang(pkg, isIndonesiaRegion, selectedGateway)
                                val displayPrice = if (appliedPromo != null) {
                                    val discounted = pkg.price * (100 - appliedPromo.discountPct) / 100.0
                                    "Rp ${discounted.toInt()}"
                                } else labelGerbang

                                Text(
                                    text = displayPrice,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (appliedPromo != null) MysticEmerald else MysticGoldAccent
                                )
                                if (appliedPromo != null) {
                                    Text(
                                        text = labelGerbang,
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    )
                                }
                                Text(
                                    text = if (settings.midtransIsProduction) "Live Gateway" else "Sandbox / Uji",
                                    fontSize = 9.sp,
                                    color = if (settings.midtransIsProduction) MysticEmerald else MysticGoldBright
                                )
                            }
                        }
                    }
                }

                // Promo Code Section (Only before order is initiated)
                if (activeOrder == null) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                        modifier = Modifier.fillMaxWidth().border(1.dp, if (promoError != null) MysticCoral.copy(alpha = 0.5f) else MysticalCardBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isId) "Punya Kode Promo?" else "Have a Promo Code?",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextCream
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = promoInput,
                                    onValueChange = { promoInput = it.uppercase() },
                                    placeholder = { Text("CONTOH: SAKTI50", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextCream),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MysticGoldAccent,
                                        unfocusedBorderColor = MysticalCardBorder,
                                        focusedContainerColor = MysticalDarkBg,
                                        unfocusedContainerColor = MysticalDarkBg
                                    ),
                                    enabled = appliedPromo == null
                                )
                                Button(
                                    onClick = { onValidatePromo(promoInput) },
                                    enabled = promoInput.isNotBlank() && appliedPromo == null,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep)
                                ) {
                                    Text(if (isId) "Pasang" else "Apply", fontSize = 12.sp)
                                }
                            }
                            if (appliedPromo != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MysticEmerald, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Potongan ${appliedPromo.discountPct}% aktif!", fontSize = 11.sp, color = MysticEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (promoError != null) {
                                Text(promoError, fontSize = 11.sp, color = MysticCoral)
                            }
                        }
                    }
                }

                // If Order is already in SUCCESS state
                if (activeOrder?.status == "SUCCESS") {
                    SuccessPaymentView(
                        order = activeOrder,
                        isId = isId,
                        onDone = onDismiss
                    )
                } else if (activeOrder == null) {
                    // STEP 1: Select Gateway & Channel
                    GatewaySelectionView(
                        selectedGateway = selectedGateway,
                        selectedChannel = selectedChannel,
                        settings = settings,
                        isId = isId,
                        onSelectGateway = { selectedGateway = it },
                        onSelectChannel = { selectedChannel = it }
                    )

                    Button(
                        onClick = {
                            onInitiateOrder(pkg.packageId, selectedGateway, selectedChannel)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val (_, labelTombol, _) = RegionPricing.hargaUntukGerbang(pkg, isIndonesiaRegion, selectedGateway)
                        Text(
                            text = if (isId) "Lanjutkan ke Pembayaran ($labelTombol)" else "Proceed to Payment ($labelTombol)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticalDarkBg
                        )
                    }
                } else {
                    // STEP 2: Active Order Payment Screen (Midtrans Snap / Google Billing View)
                    val isSandbox = if (activeOrder.gateway == "MIDTRANS") !settings.midtransIsProduction else settings.googleTestSandboxMode
                    ActiveOrderPaymentView(
                        order = activeOrder,
                        remainingSeconds = remainingSeconds,
                        isProcessing = isProcessing,
                        isSandbox = isSandbox,
                        verificationStep = verificationStep,
                        isId = isId,
                        copiedToast = copiedToast,
                        onCopy = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                            copiedToast = true
                        },
                        onCheckStatus = {
                            onConfirmPayment(activeOrder.orderId)
                        },
                        onSimulateSandboxPayment = onSimulateSandboxPayment?.let { cb ->
                            { cb(activeOrder.orderId) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun GatewaySelectionView(
    selectedGateway: String,
    selectedChannel: String,
    settings: PaymentGatewaySettings,
    isId: Boolean,
    onSelectGateway: (String) -> Unit,
    onSelectChannel: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = if (isId) "Pilih Sistem Gerbang Pembayaran:" else "Choose Payment Gateway System:",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TextCream
        )

        // Gateway Tabs (Midtrans vs Google Play)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MysticalSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Midtrans Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selectedGateway == "MIDTRANS") MysticPurpleDeep else Color.Transparent)
                    .clickable { onSelectGateway("MIDTRANS") }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = if (selectedGateway == "MIDTRANS") MysticGoldAccent else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Midtrans Snap",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedGateway == "MIDTRANS") TextCream else TextMuted
                    )
                }
            }

            // Google Play Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selectedGateway == "GOOGLE_PLAY") MysticPurpleDeep else Color.Transparent)
                    .clickable {
                        onSelectGateway("GOOGLE_PLAY")
                        onSelectChannel("GOOGLE_PAY")
                    }
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shop,
                        contentDescription = null,
                        tint = if (selectedGateway == "GOOGLE_PLAY") MysticGoldAccent else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Google Play Billing",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedGateway == "GOOGLE_PLAY") TextCream else TextMuted
                    )
                }
            }
        }

        // Sub-Channels if Midtrans
        if (selectedGateway == "MIDTRANS") {
            Text(
                text = if (isId) "Pilih Saluran / Dompet Digital Aktif:" else "Choose Active Wallet / Channel:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MysticPurpleLight
            )

            val activeChannels = buildList {
                if (settings.enableQris) add(Triple("QRIS", "QRIS (Semua E-Wallet & Mobile Banking)", Icons.Default.QrCode))
                if (settings.enableGopay) add(Triple("GOPAY", "GoPay / GoPay Later", Icons.Default.PhoneAndroid))
                if (settings.enableShopeePay) add(Triple("SHOPEEPAY", "ShopeePay", Icons.Default.ShoppingBag))
                if (settings.enableDana) add(Triple("DANA", "DANA Dompet Digital", Icons.Default.AccountBalanceWallet))
                if (settings.enableOvo) add(Triple("OVO", "OVO Cash", Icons.Default.PhoneIphone))
                if (settings.enableLinkAja) add(Triple("LINKAJA", "LinkAja", Icons.Default.Wallet))
                if (settings.enableBcaVa) add(Triple("BCA_VA", "BCA Virtual Account", Icons.Default.AccountBalance))
                if (settings.enableMandiriVa) add(Triple("MANDIRI_VA", "Mandiri Virtual Account", Icons.Default.AccountBalance))
                if (settings.enableBriVa) add(Triple("BRI_VA", "BRI Virtual Account", Icons.Default.AccountBalance))
                if (settings.enableBniVa) add(Triple("BNI_VA", "BNI Virtual Account", Icons.Default.AccountBalance))
                if (settings.enableCimbVa) add(Triple("CIMB_VA", "CIMB Niaga Virtual Account", Icons.Default.AccountBalance))
                if (settings.enableCreditCard) add(Triple("CREDIT_CARD", "Kartu Kredit / Debit Online", Icons.Default.CreditCard))
                if (settings.enableAlfamart || settings.enableIndomaret) add(Triple("RETAIL", "Indomaret & Alfamart", Icons.Default.Storefront))
            }

            if (activeChannels.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticCoral.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MysticCoral)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isId) "Semua saluran dompet digital sedang dinonaktifkan oleh Sesepuh." else "All wallet channels are currently turned off.",
                            fontSize = 11.sp,
                            color = TextCream
                        )
                    }
                }
            } else {
                LaunchedEffect(activeChannels) {
                    if (activeChannels.none { it.first == selectedChannel }) {
                        onSelectChannel(activeChannels.first().first)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeChannels.forEach { (channelId, label, icon) ->
                        val isSelected = selectedChannel == channelId
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MysticalSurfaceLight else MysticalSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (isSelected) MysticGoldAccent else MysticalCardBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectChannel(channelId) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MysticGoldBright else TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) TextCream else TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelectChannel(channelId) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MysticGoldAccent,
                                        unselectedColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Google Play Billing Info Card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MysticEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isId) "Google Play In-App Purchase" else "Google Play In-App Purchase",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isId)
                            "Pembayaran terintegrasi dengan Google Play Store menggunakan metode resmi Google Pay, Pulsa Operator, Saldo Google Play, atau E-Wallet yang tersimpan di akun Google Anda."
                        else
                            "Integrated seamlessly with Google Play Billing using Google Pay, carrier billing, Google Play balance, or connected payment methods.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveOrderPaymentView(
    order: PaymentOrder,
    remainingSeconds: Int,
    isProcessing: Boolean,
    isSandbox: Boolean = false,
    verificationStep: String = "",
    isId: Boolean,
    copiedToast: Boolean,
    onCopy: (String) -> Unit,
    onCheckStatus: () -> Unit,
    onSimulateSandboxPayment: (() -> Unit)? = null
) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timerText = String.format("%02d:%02d", mins, secs)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Countdown banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MysticPurpleDeep.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MysticGoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isId) "Selesaikan sebelum:" else "Complete before:",
                        fontSize = 11.sp,
                        color = TextCream
                    )
                }
                Text(
                    text = timerText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = MysticGoldAccent
                )
            }
        }

        // Channel Specific Display
        when {
            order.gateway == "GOOGLE_PLAY" -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticEmerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shop,
                            contentDescription = null,
                            tint = MysticEmerald,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Google Play In-App Purchase",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Text(
                            text = "Item: ${order.packageName}",
                            fontSize = 12.sp,
                            color = MysticGoldAccent
                        )
                        Text(
                            text = "SKU: com.kelyra.crystals.${order.crystals}",
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MysticalCardBorder)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Total:", fontSize = 12.sp, color = TextMuted)
                            Text(text = "Rp ${order.amount.toInt()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextCream)
                        }
                    }
                }
            }
            order.channel == "QRIS" -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "QRIS Midtrans Instant Pay",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Pindai kode QRIS menggunakan Gojek, OVO, Dana, ShopeePay, atau Mobile Banking" else "Scan QR code with any supported banking or e-wallet app",
                            fontSize = 11.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Realistic Mock QR Box
                        Box(
                            modifier = Modifier
                                .size(170.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "QRIS Code",
                                    tint = Color.Black,
                                    modifier = Modifier.size(110.dp)
                                )
                                Text(
                                    text = "NMID: ID102009283741",
                                    fontSize = 8.sp,
                                    color = Color.DarkGray,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "KELYRA PADEPOKAN",
                                    fontSize = 7.sp,
                                    color = Color.DarkGray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Total Bayar: Rp ${order.amount.toInt()}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = MysticGoldAccent
                        )
                    }
                }
            }
            order.channel.contains("VA") -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticPurplePrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${order.bankName} Virtual Account",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isId) "Nomor Virtual Account:" else "Virtual Account Number:",
                            fontSize = 11.sp,
                            color = TextMuted
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MysticalDarkBg)
                                .border(1.dp, MysticGoldAccent.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = order.vaNumber,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = MysticGoldBright,
                                letterSpacing = 1.sp
                            )

                            Button(
                                onClick = { onCopy(order.vaNumber) },
                                colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextCream, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = if (copiedToast) "Tersalin!" else "Salin", fontSize = 11.sp, color = TextCream)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isId) "Petunjuk Pembayaran:" else "Payment Guide:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Text(
                            text = if (isId)
                                "1. Buka Mobile Banking / ATM ${order.bankName}\n2. Pilih menu Transfer > Virtual Account\n3. Masukkan nomor VA di atas\n4. Pastikan tagihan sesuai: Rp ${order.amount.toInt()}"
                            else
                                "1. Open ${order.bankName} Mobile Banking or ATM\n2. Select Transfer > Virtual Account\n3. Enter the VA number\n4. Confirm amount: Rp ${order.amount.toInt()}",
                            fontSize = 10.sp,
                            color = TextMuted,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
            else -> {
                // E-Wallet (GoPay / ShopeePay / CC)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MysticPurpleLight,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Midtrans Direct Pay: ${order.channel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isId) "Token Snap telah dibuat. Pembayaran siap diverifikasi otomatis." else "Snap token initialized. Ready for settlement verification.",
                            fontSize = 11.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Action Buttons
        if (isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MysticalSurface)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = MysticGoldAccent,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (verificationStep.isNotBlank()) verificationStep else (if (isId) "Memeriksa status ke server provider..." else "Querying provider API..."),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MysticGoldAccent
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onCheckStatus,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (order.gateway == "GOOGLE_PLAY") MysticEmerald else MysticGoldAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = MysticalDarkBg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isId) "Cek Status Pembayaran (Real API)" else "Check Payment Status (Provider API)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = MysticalDarkBg
                    )
                }

                if (isSandbox && onSimulateSandboxPayment != null) {
                    OutlinedButton(
                        onClick = onSimulateSandboxPayment,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticPurpleLight.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = MysticPurpleLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isId) "[Sandbox Test] Simulasi Bayar Lunas" else "[Sandbox Test] Simulate Settled",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MysticPurpleLight
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SuccessPaymentView(
    order: PaymentOrder,
    isId: Boolean,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MysticEmerald.copy(alpha = 0.2f))
                .border(2.dp, MysticEmerald, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MysticEmerald,
                modifier = Modifier.size(36.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isId) "Pembayaran Berhasil!" else "Payment Successful!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = TextCream
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isId) "Kristal telah berhasil ditambahkan ke saldo dompetmu." else "Crystals have been credited to your mystical wallet.",
                fontSize = 12.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ReceiptRow(label = if (isId) "No. Pesanan" else "Order ID", value = order.orderId)
                ReceiptRow(label = if (isId) "Metode" else "Method", value = "${order.gateway} - ${order.channel}")
                ReceiptRow(label = if (isId) "Total Kristal" else "Crystals Added", value = "+${order.crystals} Kristal", isHighlight = true)
                ReceiptRow(label = if (isId) "Jumlah Bayar" else "Amount Paid", value = "Rp ${order.amount.toInt()}")
                ReceiptRow(label = if (isId) "Waktu" else "Completed At", value = order.completedAt)
            }
        }

        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = if (isId) "Tutup & Gunakan Kristal" else "Close & Use Crystals",
                fontWeight = FontWeight.Bold,
                color = MysticalDarkBg
            )
        }
    }
}

@Composable
fun ReceiptRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 11.sp, color = TextMuted)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = if (isHighlight) FontWeight.Black else FontWeight.SemiBold,
            color = if (isHighlight) MysticGoldAccent else TextCream
        )
    }
}

/**
 * Susulan 2026-09-06 — sisa waktu bayar, diturunkan dari waktu order DIBUAT,
 * bukan dari penghitung yang berjalan di memori.
 *
 * Dipisah jadi fungsi murni supaya bisa diuji langsung di JVM (proyek ini tidak
 * punya Robolectric — lihat fakta baku #5). `now` bisa disuntik untuk pengujian.
 *
 * `createdAt` ditulis `KelyraRepository.createPaymentOrder` dengan pola
 * "yyyy-MM-dd HH:mm" (presisi menit, tanpa detik) — jadi hasilnya bisa meleset
 * sampai 59 detik dari waktu sebenarnya. Untuk hitung mundur 15 menit itu masih
 * dalam batas wajar, DAN selalu meleset ke arah aman (menampilkan sisa waktu
 * yang sama atau lebih sedikit dari kenyataan, tidak pernah lebih banyak).
 *
 * Format tak terbaca / null -> kembalikan durasi penuh, bukan 0: lebih baik
 * memberi pengguna waktu daripada memblokir pembayaran yang sebenarnya sah.
 */
internal fun sisaDetikPembayaran(
    createdAt: String?,
    totalDetik: Int = 900,
    now: Long = System.currentTimeMillis()
): Int {
    if (createdAt.isNullOrBlank()) return totalDetik
    val dibuat = try {
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
            .parse(createdAt)?.time ?: return totalDetik
    } catch (_: Exception) {
        return totalDetik
    }
    val berlalu = ((now - dibuat) / 1000L).toInt()
    if (berlalu < 0) return totalDetik // jam perangkat mundur -- jangan hukum pengguna
    return (totalDetik - berlalu).coerceIn(0, totalDetik)
}
