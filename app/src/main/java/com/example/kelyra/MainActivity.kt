package com.example.kelyra

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.ui.components.LanguageSelectionDialog
import com.example.kelyra.ui.components.MysticalHeader
import com.example.kelyra.ui.components.MysticalLoadingOverlay
import com.example.kelyra.data.repository.KelyraRepository
import com.example.kelyra.ui.components.NotificationDialog
import com.example.kelyra.ui.components.PaymentCheckoutDialog
import com.example.kelyra.ui.screens.*
import com.example.kelyra.ui.theme.*
import com.example.kelyra.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // POINT 4: wires up the real Google Play Billing manager once per Activity
        // instance so confirmAndCompletePayment() can launch a real purchase sheet when
        // PaymentGatewaySettings.googleTestSandboxMode is off.
        viewModel.attachBillingContext(this)

        setContent {
            KelyraTheme {
                val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
                val dukuns by viewModel.dukuns.collectAsStateWithLifecycle()
                val packages by viewModel.packages.collectAsStateWithLifecycle()
                val missions by viewModel.missions.collectAsStateWithLifecycle()
                val notifications by viewModel.notifications.collectAsStateWithLifecycle()
                val weeklyChallenge by viewModel.weeklyChallenge.collectAsStateWithLifecycle()
                val consultations by viewModel.consultations.collectAsStateWithLifecycle()
                val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                val chatHistories by viewModel.chatHistories.collectAsStateWithLifecycle()
                val paymentSettings by viewModel.paymentSettings.collectAsStateWithLifecycle()
                val paymentOrders by viewModel.paymentOrders.collectAsStateWithLifecycle()
                val knowledgeUnits by viewModel.knowledgeUnits.collectAsStateWithLifecycle()
                val registeredUsers by viewModel.registeredUsers.collectAsStateWithLifecycle()
                val remoteSyncUrl by viewModel.remoteSyncUrl.collectAsStateWithLifecycle()
                val lastSyncTimestamp by viewModel.lastSyncTimestamp.collectAsStateWithLifecycle()
                val activeCheckoutPackage by viewModel.activeCheckoutPackage.collectAsStateWithLifecycle()
                val activePaymentOrder by viewModel.activePaymentOrder.collectAsStateWithLifecycle()
                val isProcessingPayment by viewModel.isProcessingPayment.collectAsStateWithLifecycle()
                val paymentVerificationStep by viewModel.paymentVerificationStep.collectAsStateWithLifecycle()
                val promoCodes by viewModel.promoCodes.collectAsStateWithLifecycle()
                val revenueStats by viewModel.revenueStats.collectAsStateWithLifecycle()
                val appliedPromo by viewModel.appliedPromo.collectAsStateWithLifecycle()
                val promoError by viewModel.promoError.collectAsStateWithLifecycle()

                val selectedDukun by viewModel.selectedDukun.collectAsStateWithLifecycle()
                val currentConsultation by viewModel.currentConsultation.collectAsStateWithLifecycle()
                val bacaanBaruId by viewModel.bacaanBaruId.collectAsStateWithLifecycle()
                val isConsulting by viewModel.isConsulting.collectAsStateWithLifecycle()
                val loadingMantraIndex by viewModel.loadingMantraIndex.collectAsStateWithLifecycle()
                val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
                val showNotifDialog by viewModel.showNotificationsDialog.collectAsStateWithLifecycle()
                val appTaglineId by viewModel.appTaglineId.collectAsStateWithLifecycle()
                val appTaglineEn by viewModel.appTaglineEn.collectAsStateWithLifecycle()
                val appLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()
                val isFortuneCardEnabled by viewModel.isFortuneCardEnabled.collectAsStateWithLifecycle()
                val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
                val isAuthenticating by viewModel.isAuthenticating.collectAsStateWithLifecycle()
                val isSendingFollowup by viewModel.isSendingFollowup.collectAsStateWithLifecycle()

                var currentTab by remember { mutableStateOf("home") } // "home", "wallet", "profile", "consult", "admin", "privacy_policy"

                // FASE 68 — tombol/gestur back sistem SEBELUM ini tidak pernah ditangkap
                // sama sekali (nol pemakaian BackHandler di seluruh proyek): karena
                // navigasi di sini murni state currentTab di satu Activity (bukan
                // NavController berbasis back stack), tekanan back sistem jatuh ke
                // perilaku bawaan Android -- langsung menutup Activity (app "keluar
                // begitu saja"), persis keluhan pemilik utk "hasil" maupun "mode
                // paranormal" (keduanya adalah currentTab == "consult").
                //
                // Perbaikan meniru PERSIS tujuan tombol back dalam-aplikasi yang sudah
                // ada di tiap layar (bukan menebak baru): consult -> home (onBack di
                // ConsultScreen bawah), privacy_policy & admin -> profile (onBack
                // masing-masing bawah, keduanya dibuka DARI profile). wallet & profile
                // sendiri adalah tab sejajar bottom-nav tanpa tombol back dalam-aplikasi
                // -- balik ke "home" adalah konvensi baku Android utk bottom-nav (bukan
                // langsung keluar). Di "home" sendiri, BackHandler nonaktif -- back di
                // situ tetap keluar aplikasi seperti biasa (perilaku benar utk layar akar).
                BackHandler(enabled = currentTab != "home") {
                    currentTab = when (currentTab) {
                        "privacy_policy", "admin" -> "profile"
                        else -> "home" // consult, wallet, profile
                    }
                }

                val keyboardController = LocalSoftwareKeyboardController.current
                val focusManager = LocalFocusManager.current

                var showLanguageDialog by remember { mutableStateOf(false) }

                // Auto Check for Updates & Sync on App Startup
                LaunchedEffect(Unit) {
                    viewModel.checkForUpdatesAndSync(isInitialLaunch = true)
                }

                // Show toasts if any
                LaunchedEffect(toastMessage) {
                    toastMessage?.let {
                        Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                        viewModel.clearToast()
                    }
                }

                val language = currentUser?.language ?: appLanguage
                val isId = language == "id"
                val unreadNotifs = notifications.count { !it.read }
                val tagline = when (language.lowercase().take(2)) {
                    "zh" -> "你的专属心灵占卜师"
                    "hi" -> "आपका निजी भाग्य वक्ता"
                    "en" -> appTaglineEn
                    else -> appTaglineId
                }

                // If maintenance mode is enabled and user is not admin, show Maintenance screen
                if (paymentSettings.maintenanceModeEnabled && currentUser?.role != "admin" && currentTab != "admin") {
                    MaintenanceScreen(
                        settings = paymentSettings,
                        isChecking = isCheckingUpdates,
                        onRefreshStatus = {
                            viewModel.checkForUpdatesAndSync(isInitialLaunch = false)
                        },
                        onOpenAdminLogin = {
                            currentTab = "admin"
                        },
                        onOpenPrivacyPolicy = {
                            currentTab = "privacy_policy"
                        }
                    )
                    // Susulan 2026-09-03 — audit "pastikan sistem update app... bisa
                    // berjalan, jangan mengarang": forceUpdateEnabled/minimumAppVersion
                    // sebelumnya tersimpan tapi TIDAK PERNAH dibaca untuk memblokir apa
                    // pun. wajibUpdatePaksa() (fungsi murni, KelyraRepository.kt) SEKARANG
                    // genuinely membandingkan BuildConfig.VERSION_NAME (versi APK
                    // SUNGGUHAN yang berjalan) terhadap minimumAppVersion. Diletakkan
                    // SESUDAH mode pemeliharaan (itu lebih mendesak -- "seluruh app
                    // sedang turun" mengalahkan "versi Anda usang"), dan admin TETAP
                    // dilewatkan (pola sama seperti mode pemeliharaan di atas) supaya
                    // admin tidak pernah terkunci dari akun sendiri kalau salah setel
                    // minimumAppVersion lebih tinggi dari versi yang mereka sendiri pasang.
                    // Non-admin diblokir TOTAL -- lihat UpdateRequiredScreen, tidak ada
                    // jalur "lanjut tanpa update" sama sekali, disengaja.
                } else if (KelyraRepository.wajibUpdatePaksa(paymentSettings) && currentUser?.role != "admin" && currentTab != "admin") {
                    UpdateRequiredScreen(settings = paymentSettings)
                } else if (currentUser == null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LoginScreen(
                            language = language,
                            isLoading = isAuthenticating,
                            onLogin = { email, pass ->
                                viewModel.login(email, pass) { currentTab = "home" }
                            },
                            onRegister = { email, pass, name, agree ->
                                viewModel.register(email, pass, name, agree) { currentTab = "home" }
                            },
                            onGoogleLogin = {
                                // this@MainActivity, bukan LocalContext.current -- konsisten
                                // dengan attachBillingContext(this) di onCreate, dan Credential
                                // Manager butuh konteks Activity yang jelas.
                                viewModel.loginWithGoogle(this@MainActivity) { currentTab = "home" }
                            },
                            onLanguageClick = {
                                showLanguageDialog = true
                            }
                        )

                        if (showLanguageDialog) {
                            LanguageSelectionDialog(
                                currentLanguage = language,
                                onLanguageSelected = { lang ->
                                    viewModel.setLanguage(lang)
                                    showLanguageDialog = false
                                },
                                onDismiss = { showLanguageDialog = false }
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            containerColor = MysticalDarkBg,
                            topBar = {
                                Column {
                                    if (currentTab != "consult" && currentTab != "admin") {
                                        MysticalHeader(
                                            user = currentUser,
                                            tagline = tagline,
                                            unreadNotifCount = unreadNotifs,
                                            onNotifClick = { viewModel.setShowNotifications(true) },
                                            onLangClick = { showLanguageDialog = true },
                                            onWalletClick = { currentTab = "wallet" }
                                        )
                                    }
                                    if (paymentSettings.maintenanceModeEnabled && currentUser?.role == "admin" && currentTab != "admin") {
                                        Surface(
                                            color = MysticCoral.copy(alpha = 0.95f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { currentTab = "admin" }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Construction,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Mode Maintenance Aktif (Layar Tamu Ditahan)",
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = "Buka Admin >",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            bottomBar = {
                                if (currentTab != "consult") {
                                    NavigationBar(
                                        containerColor = MysticalSurface,
                                        tonalElevation = 8.dp
                                    ) {
                                        NavigationBarItem(
                                            selected = currentTab == "home",
                                            onClick = {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                currentTab = "home"
                                            },
                                            icon = { Icon(Icons.Default.Home, contentDescription = KelyraStrings.t("home", language)) },
                                            label = { Text(KelyraStrings.t("home", language), fontSize = 11.sp) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MysticGoldBright,
                                                selectedTextColor = MysticGoldBright,
                                                indicatorColor = MysticPurpleDeep,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted
                                            )
                                        )
                                        NavigationBarItem(
                                            selected = currentTab == "wallet",
                                            onClick = {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                currentTab = "wallet"
                                            },
                                            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = KelyraStrings.t("wallet", language)) },
                                            label = { Text(KelyraStrings.t("wallet", language), fontSize = 11.sp) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MysticGoldBright,
                                                selectedTextColor = MysticGoldBright,
                                                indicatorColor = MysticPurpleDeep,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted
                                            )
                                        )
                                        NavigationBarItem(
                                            selected = currentTab == "profile",
                                            onClick = {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                currentTab = "profile"
                                            },
                                            icon = { Icon(Icons.Default.Person, contentDescription = KelyraStrings.t("profile", language)) },
                                            label = { Text(KelyraStrings.t("profile", language), fontSize = 11.sp) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MysticGoldBright,
                                                selectedTextColor = MysticGoldBright,
                                                indicatorColor = MysticPurpleDeep,
                                                unselectedIconColor = TextMuted,
                                                unselectedTextColor = TextMuted
                                            )
                                        )
                                    }
                                }
                            }
                        ) { paddingValues ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(paddingValues)
                            ) {
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(durationMillis = 280)) togetherWith
                                                fadeOut(animationSpec = tween(durationMillis = 180))
                                    },
                                    label = "AppTabTransition",
                                    modifier = Modifier.fillMaxSize()
                                ) { activeTab ->
                                    when (activeTab) {
                                    "home" -> {
                                        HomeScreen(
                                            user = currentUser,
                                            dukuns = dukuns,
                                            weeklyChallenge = weeklyChallenge,
                                            onDukunSelected = { dukun ->
                                                viewModel.selectDukun(dukun)
                                                viewModel.selectConsultation(null)
                                                currentTab = "consult"
                                            },
                                            onWalletClick = { currentTab = "wallet" }
                                        )
                                    }
                                    "wallet" -> {
                                        WalletScreen(
                                            user = currentUser,
                                            packages = packages,
                                            missions = missions,
                                            transactions = transactions,
                                            onClaimMission = { viewModel.claimMission(it) },
                                            onBuyPackage = { viewModel.buyPackage(it) },
                                            isIndonesiaRegion = viewModel.isIndonesiaRegion
                                        )
                                    }
                                    "profile" -> {
                                        ProfileScreen(
                                            user = currentUser,
                                            consultations = consultations,
                                            isFortuneCardEnabled = isFortuneCardEnabled,
                                            onToggleFortuneCard = { viewModel.setFortuneCardEnabled(it) },
                                            onSelectConsultation = { consult ->
                                                val foundDukun = dukuns.find { it.dukunId == consult.dukunId } ?: dukuns.first()
                                                viewModel.selectDukun(foundDukun)
                                                viewModel.selectConsultation(consult)
                                                currentTab = "consult"
                                            },
                                            onToggleLanguage = { showLanguageDialog = true },
                                            onOpenPrivacyPolicy = { currentTab = "privacy_policy" },
                                            onOpenAdminDashboard = { currentTab = "admin" },
                                            onChangePassword = { old, new, onResult -> viewModel.changePassword(old, new, onResult) },
                                            onDeleteAccount = { onResult -> viewModel.deleteAccount(onResult) },
                                            onLogout = { viewModel.logout() }
                                        )
                                    }
                                    "privacy_policy" -> {
                                        PrivacyPolicyScreen(
                                            language = language,
                                            onBack = { currentTab = "profile" }
                                        )
                                    }
                                    "consult" -> {
                                        val dukun = selectedDukun ?: dukuns.first()
                                        val messages = currentConsultation?.let { chatHistories[it.id] } ?: emptyList()

                                        ConsultScreen(
                                            dukun = dukun,
                                            user = currentUser,
                                            consultation = currentConsultation,
                                            chatMessages = messages,
                                            onBack = { currentTab = "home" },
                                            onStartRitual = { birth, target, gender, q, birthTime, relationship ->
                                                viewModel.startRitual(dukun.dukunId, birth, target, gender, q, birthTime, relationship) {}
                                            },
                                            onSendMessage = { msg ->
                                                currentConsultation?.let {
                                                    viewModel.sendFollowupMessage(it.id, msg, dukun.dukunId)
                                                }
                                            },
                                            isSendingReply = isSendingFollowup,
                                            onUnlockChat = { consultId ->
                                                viewModel.unlockFollowupChat(consultId)
                                            },
                                            onNewReading = {
                                                viewModel.selectConsultation(null)
                                            },
                                            onShareResult = { platform ->
                                                viewModel.claimShareResultMission()
                                            },
                                            isShareClaimedThisMonth = viewModel.isShareResultClaimedThisMonth(),
                                            isFortuneCardEnabled = isFortuneCardEnabled,
                                            // Susulan 2026-09-06 -- Babak Pengakuan hanya untuk bacaan
                                            // yang BARU dihasilkan, tidak pernah untuk yang dibuka
                                            // dari riwayat (penyempurnaan no. 7).
                                            bacaanBaru = bacaanBaruId != null &&
                                                bacaanBaruId == currentConsultation?.id,
                                            onPengakuanSelesai = { viewModel.tandaiPengakuanSelesai() }
                                        )
                                    }
                                    "admin" -> {
                                        AdminScreen(
                                            dukuns = dukuns,
                                            totalConsultations = consultations.size,
                                            paymentSettings = paymentSettings,
                                            paymentOrders = paymentOrders,
                                            knowledgeUnits = knowledgeUnits,
                                            users = registeredUsers,
                                            promoCodes = promoCodes,
                                            revenueStats = revenueStats,
                                            remoteSyncUrl = remoteSyncUrl,
                                            lastSyncTimestamp = lastSyncTimestamp,
                                            isFortuneCardEnabled = isFortuneCardEnabled,
                                            onToggleFortuneCard = { viewModel.setFortuneCardEnabled(it) },
                                            onCheckUpdateNow = { viewModel.checkForUpdatesAndSync(isInitialLaunch = false) },
                                            onBack = { currentTab = "profile" },
                                            onUpdateDukunPrice = { dukun, newCost ->
                                                viewModel.updateDukunPrice(dukun, newCost)
                                            },
                                            onToggleDukunActive = { dukun ->
                                                viewModel.toggleDukunActive(dukun)
                                            },
                                            onBroadcast = { title, body ->
                                                viewModel.addBroadcastNotification(title, body)
                                            },
                                            onSavePaymentSettings = { updatedSettings ->
                                                viewModel.updatePaymentSettings(updatedSettings)
                                            },
                                            onResetDukuns = {
                                                viewModel.resetDukunsToDefault()
                                            },
                                            onResetPaymentSettings = {
                                                viewModel.resetPaymentSettingsToDefault()
                                            },
                                            onResetAll = {
                                                viewModel.resetAllSettingsToDefault()
                                            },
                                            onSaveDukun = { dukun, isNew ->
                                                viewModel.saveDukun(dukun, isNew)
                                            },
                                            onDeleteDukun = { dukunId ->
                                                viewModel.deleteDukun(dukunId)
                                            },
                                            onAddKnowledgeUnit = { unit ->
                                                viewModel.saveKnowledgeUnit(unit, isNew = true)
                                            },
                                            onUpdateKnowledgeUnit = { unit ->
                                                viewModel.saveKnowledgeUnit(unit, isNew = false)
                                            },
                                            onDeleteKnowledgeUnit = { unitId ->
                                                viewModel.deleteKnowledgeUnit(unitId)
                                            },
                                            onToggleKnowledgeUnitActive = { unitId ->
                                                viewModel.toggleKnowledgeUnitActive(unitId)
                                            },
                                            onResetKnowledgeUnits = {
                                                viewModel.resetKnowledgeUnitsToDefault()
                                            },
                                            onGrantTickets = { email, tickets, reason ->
                                                viewModel.grantTicketsToUser(email, tickets, reason)
                                            },
                                            onGrantCrystals = { email, crystals, reason ->
                                                viewModel.grantCrystalsToUser(email, crystals, reason)
                                            },
                                            onUpdateUserRole = { email, role ->
                                                viewModel.updateUserRole(email, role)
                                            },
                                            onDeleteUser = { email ->
                                                viewModel.deleteUserAccount(email)
                                            },
                                            onAddPromoCode = { code, disc, max, days ->
                                                viewModel.addPromoCode(code, disc, max, days)
                                            },
                                            onDeletePromoCode = { id ->
                                                viewModel.deletePromoCode(id)
                                            },
                                            onUpdateRemoteSyncUrl = { url ->
                                                viewModel.updateRemoteSyncUrl(url)
                                            },
                                            onSyncRemoteWebAdmin = { url ->
                                                viewModel.syncFromRemoteWebAdmin(url)
                                            },
                                            onImportSettingsJson = { json ->
                                                viewModel.importSettingsJson(json)
                                            },
                                            onExportSettingsJson = {
                                                viewModel.exportSettingsJson()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                        // Payment Checkout Modal (Midtrans Snap & Google Play)
                        activeCheckoutPackage?.let { pkg ->
                            PaymentCheckoutDialog(
                                pkg = pkg,
                                activeOrder = activePaymentOrder,
                                settings = paymentSettings,
                                isProcessing = isProcessingPayment,
                                language = language,
                                verificationStep = paymentVerificationStep,
                                appliedPromo = appliedPromo,
                                promoError = promoError,
                                onValidatePromo = { viewModel.validatePromoCode(it) },
                                onInitiateOrder = { packageId, gateway, channel ->
                                    viewModel.initiatePaymentOrder(packageId, gateway, channel)
                                },
                                onConfirmPayment = { orderId ->
                                    viewModel.confirmAndCompletePayment(orderId, activity = this@MainActivity)
                                },
                                onSimulateSandboxPayment = { orderId ->
                                    viewModel.simulateSandboxPayment(orderId)
                                },
                                isIndonesiaRegion = viewModel.isIndonesiaRegion,
                                onDismiss = { viewModel.closeCheckout() }
                            )
                        }

                        // Language Selection Modal
                        if (showLanguageDialog) {
                            LanguageSelectionDialog(
                                currentLanguage = language,
                                onLanguageSelected = { lang ->
                                    viewModel.setLanguage(lang)
                                    showLanguageDialog = false
                                },
                                onDismiss = { showLanguageDialog = false }
                            )
                        }

                        // Notification Popup Dialog
                        if (showNotifDialog) {
                            NotificationDialog(
                                notifications = notifications,
                                language = language,
                                onDismiss = { viewModel.setShowNotifications(false) },
                                onNotificationClick = { notifId ->
                                    viewModel.markNotificationRead(notifId)
                                }
                            )
                        }

                        // Mystical Loading Overlay
                        if (isConsulting) {
                            MysticalLoadingOverlay(
                                mantraIndex = loadingMantraIndex,
                                language = language
                            )
                        }
                    }
                }
            }
        }
    }
}
