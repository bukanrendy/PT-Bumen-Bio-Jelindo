package com.example.ui.customer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AppRole
import com.example.data.DEFAULT_LAT
import com.example.data.DEFAULT_LNG
import com.example.data.OrderStatus
import com.example.data.PaymentTransaction
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.fetchCurrentLocation
import com.example.data.formatRupiah
import com.example.data.formatTimestamp
import com.example.data.hasLocationPermission
import com.example.ui.components.AppearanceSettingCard
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.BumenCard
import com.example.ui.components.EcoHeroLoadingInline
import com.example.ui.components.EmptyStateView
import com.example.ui.components.OrderStatusStepper
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeighProofImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.PAYOUT_DISCLAIMER
import com.example.data.SavedAddress
import com.example.data.SupportReport
import com.example.data.ThemePreferences
import com.example.data.WithdrawalRequest
import com.example.ui.components.AiChatBottomSheet
import com.example.ui.components.FloatingAiChatBubble
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandNavySoft
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LeafLime
import com.example.ui.theme.MintSoft
import com.example.ui.theme.OilGold
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import kotlinx.coroutines.launch

@Composable
fun CustomerScreen(
    viewModel: CustomerViewModel,
    fallbackProfile: UserProfile,
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val pricingState by viewModel.pricingState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val ordersLimit by viewModel.ordersLimit.collectAsStateWithLifecycle()
    val txState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val txLimit by viewModel.transactionsLimit.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val wdLimit by viewModel.withdrawalsLimit.collectAsStateWithLifecycle()
    val savedAddressesState by viewModel.savedAddressesState.collectAsStateWithLifecycle()
    val supportReportsState by viewModel.supportReportsState.collectAsStateWithLifecycle()
    val proofCache by viewModel.proofCache.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val pricing = (pricingState as? UiState.Success)?.data ?: PricingConfig()
    val profile = fallbackProfile
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
    val savedAddresses = (savedAddressesState as? UiState.Success)?.data ?: emptyList()
    val supportReports = (supportReportsState as? UiState.Success)?.data ?: emptyList()

    val activeOrder = remember(orders) { orders.firstOrNull { it.orderStatus.isActive } }
    val completedOrders = remember(orders) { orders.filter { it.orderStatus == OrderStatus.COMPLETED } }
    val hasProfileAlert = remember(profile.phone, orders) {
        profile.phone.isBlank() || orders.any {
            it.orderStatus == OrderStatus.INFO_REQUESTED || it.orderStatus == OrderStatus.PENDING_VERIFICATION
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var profileSubPage by remember { mutableStateOf(ProfileSubPage.NONE) }
    var bankEwalletMode by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showBooking by remember { mutableStateOf(false) }
    var bookingInitialUnit by remember { mutableStateOf(com.example.data.PricingUnit.JERIGEN) }
    var bookingInitialQty by remember { mutableStateOf<Long?>(null) }
    var showWallet by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showAiChat by remember { mutableStateOf(false) }
    var selectedTier by remember { mutableStateOf<com.example.ui.components.BumenServiceTier?>(null) }
    var selectedOrderId by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { ThemePreferences(context.applicationContext) }
    val orderNotifEnabled by prefs.orderNotificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val promoNotifEnabled by prefs.promoNotificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val languageCode by prefs.languageCode.collectAsStateWithLifecycle(initialValue = "id")
    var customerLat by remember { mutableDoubleStateOf(profile.currentLat.takeIf { it != 0.0 } ?: DEFAULT_LAT) }
    var customerLng by remember { mutableDoubleStateOf(profile.currentLng.takeIf { it != 0.0 } ?: DEFAULT_LNG) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val locPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            scope.launch {
                fetchCurrentLocation(context)?.let {
                    customerLat = it.lat
                    customerLng = it.lng
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (context.hasLocationPermission()) {
            fetchCurrentLocation(context)?.let {
                customerLat = it.lat
                customerLng = it.lng
            }
        }
    }

    // Sub-screen: Booking flow (Screen 5 + Screen 6 aesthetic)
    if (showBooking) {
        CustomerBookingScreen(
            profile = profile,
            pricing = pricing,
            existingOrders = orders,
            initialLat = customerLat,
            initialLng = customerLng,
            initialUnit = bookingInitialUnit,
            initialQty = bookingInitialQty,
            isBusy = isBusy,
            onBack = {
                showBooking = false
                bookingInitialQty = null
            },
            onSubmit = { verifiedInput ->
                viewModel.submitVerifiedOrder(
                    profile = profile,
                    pricing = pricing,
                    input = verifiedInput,
                    onSuccess = { orderId ->
                        showBooking = false
                        bookingInitialQty = null
                        selectedTier = null
                        selectedOrderId = orderId
                        selectedTab = 2
                    }
                )
            }
        )
        return
    }

    // Sub-screen: Service Detail (Screen 4 aesthetic)
    val activeTier = selectedTier
    if (activeTier != null) {
        ServiceDetailScreen(
            tier = activeTier,
            pricing = pricing,
            onBack = { selectedTier = null },
            onContinueToBooking = { unit, qty ->
                bookingInitialUnit = unit
                bookingInitialQty = qty
                selectedTier = null
                showBooking = true
            },
            onSelectOtherTier = { selectedTier = it }
        )
        return
    }

    // Sub-screen: Wallet & Payment Proof History
    if (showWallet) {
        BackHandler { showWallet = false }
        if (showWithdrawDialog) {
            WithdrawBottomSheet(
                profile = profile,
                isBusy = isBusy,
                onDismiss = { showWithdrawDialog = false },
                onSubmit = { amount, method ->
                    viewModel.requestWithdrawal(profile, amount, method) {
                        showWithdrawDialog = false
                    }
                }
            )
        }
        Scaffold(
            topBar = {
                BrandHeaderBar(
                    role = AppRole.CUSTOMER,
                    trailing = {
                        IconButton(onClick = { showWallet = false }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali")
                        }
                    }
                )
            }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
                CustomerWalletTab(
                    profile = profile,
                    transactions = transactions,
                    withdrawals = withdrawals,
                    canLoadMoreTransactions = transactions.size >= txLimit,
                    canLoadMoreWithdrawals = withdrawals.size >= wdLimit,
                    onLoadMoreTransactions = { viewModel.loadMoreTransactions() },
                    onLoadMoreWithdrawals = { viewModel.loadMoreWithdrawals() },
                    onOpenWithdraw = { showWithdrawDialog = true },
                    onEditBank = {
                        showWallet = false
                        bankEwalletMode = false
                        profileSubPage = ProfileSubPage.BANK_SETTINGS
                    }
                )
            }
        }
        return
    }

    // Sub-screen: Profile & Account Settings sub-pages
    if (profileSubPage != ProfileSubPage.NONE) {
        when (profileSubPage) {
            ProfileSubPage.EDIT_PROFILE -> EditProfileSubScreen(
                profile = profile,
                isBusy = isBusy,
                onBack = { profileSubPage = ProfileSubPage.NONE },
                onSave = { name, phone ->
                    viewModel.saveProfile(name, phone, profile.bankName, profile.bankAccount, profile)
                    profileSubPage = ProfileSubPage.NONE
                }
            )
            ProfileSubPage.BANK_SETTINGS -> BankAccountSubScreen(
                profile = profile,
                pricing = pricing,
                isBusy = isBusy,
                initialEwalletMode = bankEwalletMode,
                onBack = { profileSubPage = ProfileSubPage.NONE },
                onSaveBank = { bankName, accountNo ->
                    viewModel.saveProfile(profile.displayName, profile.phone, bankName, accountNo, profile)
                    profileSubPage = ProfileSubPage.NONE
                }
            )
            ProfileSubPage.SAVED_ADDRESSES -> SavedAddressesSubScreen(
                addresses = savedAddresses,
                customerLat = customerLat,
                customerLng = customerLng,
                isBusy = isBusy,
                onBack = { profileSubPage = ProfileSubPage.NONE },
                onSaveAddress = { addr -> viewModel.saveAddress(addr, savedAddresses) },
                onDeleteAddress = { id -> viewModel.deleteAddress(id) }
            )
            ProfileSubPage.SECURITY -> AccountSecuritySubScreen(
                profile = profile,
                pricing = pricing,
                onBack = { profileSubPage = ProfileSubPage.NONE },
                onSignOut = onSignOut
            )
            ProfileSubPage.APP_SETTINGS -> AppSettingsSubScreen(
                isDarkTheme = isDarkTheme,
                orderNotifEnabled = orderNotifEnabled,
                promoNotifEnabled = promoNotifEnabled,
                languageCode = languageCode,
                onBack = { profileSubPage = ProfileSubPage.NONE },
                onToggleDarkTheme = onToggleDarkTheme,
                onToggleOrderNotif = { enabled -> scope.launch { prefs.setOrderNotifications(enabled) } },
                onTogglePromoNotif = { enabled -> scope.launch { prefs.setPromoNotifications(enabled) } },
                onChangeLanguage = { code -> scope.launch { prefs.setLanguageCode(code) } },
                onOpenPrivacyPolicy = { showPrivacyDialog = true }
            )
            ProfileSubPage.HELP_SUPPORT -> HelpSupportSubScreen(
                reports = supportReports,
                isBusy = isBusy,
                onBack = { profileSubPage = ProfileSubPage.NONE },
                onOpenChatCs = { showAiChat = true },
                onSubmitReport = { cat, subj, msg -> viewModel.submitSupportReport(cat, subj, msg) }
            )
            ProfileSubPage.NONE -> Unit
        }
        if (showPrivacyDialog) {
            PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
        }
        if (showAiChat) {
            AiChatBottomSheet(
                pricing = pricing,
                customerName = profile.displayName,
                onDismiss = { showAiChat = false }
            )
        }
        return
    }

    // Sub-screen: Order Detail / Live Tracking
    val detailOrder = orders.firstOrNull { it.id == selectedOrderId }
    if (detailOrder != null) {
        OrderTrackingDetailScreen(
            order = detailOrder,
            loadedProofBase64 = detailOrder.weighProofBase64 ?: proofCache[detailOrder.id],
            onRequestProof = { viewModel.loadWeighProof(detailOrder) },
            onResubmitInfo = { note -> viewModel.resubmitOrderInfo(detailOrder, note) {} },
            profile = profile,
            isBusy = isBusy,
            onBack = { selectedOrderId = null },
            onCancel = { viewModel.cancelOrder(detailOrder.id) },
            onApproveWeighing = { method -> viewModel.approveWeighing(detailOrder.id, method) }
        )
        return
    }

    val activeOrdersCount = remember(orders) { orders.count { it.orderStatus.isActive } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> CustomerHomeTab(
                    profile = profile,
                    pricing = pricing,
                    activeOrder = activeOrder,
                    completedOrders = completedOrders,
                    recentOrders = orders.take(3),
                    onRecenterGps = {
                        if (context.hasLocationPermission()) {
                            scope.launch {
                                fetchCurrentLocation(context)?.let {
                                    customerLat = it.lat
                                    customerLng = it.lng
                                }
                            }
                        } else {
                            locPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onBookPickup = { unit, qty ->
                        bookingInitialUnit = unit
                        bookingInitialQty = qty
                        showBooking = true
                    },
                    onOpenCatalog = { selectedTab = 1 },
                    onOpenWallet = { showWallet = true },
                    onOpenWithdraw = { showWithdrawDialog = true },
                    onOpenTier = { selectedTier = it },
                    onOpenOrder = { selectedOrderId = it.id }
                )

                1 -> LayananScreen(
                    pricing = pricing,
                    customerLat = customerLat,
                    customerLng = customerLng,
                    onCheckGps = {
                        if (context.hasLocationPermission()) {
                            scope.launch {
                                fetchCurrentLocation(context)?.let {
                                    customerLat = it.lat
                                    customerLng = it.lng
                                }
                            }
                        } else {
                            locPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onBookPickup = {
                        bookingInitialUnit = com.example.data.PricingUnit.JERIGEN
                        bookingInitialQty = null
                        showBooking = true
                    },
                    onBookBusiness = {
                        selectedTier = com.example.ui.components.buildBumenServiceTiers(pricing).lastOrNull()
                    },
                    onBookScheduled = {
                        bookingInitialUnit = com.example.data.PricingUnit.LITER
                        bookingInitialQty = null
                        showBooking = true
                    },
                    onOpenWallet = { showWallet = true },
                    onOpenSupportChat = { showAiChat = true }
                )

                2 -> Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(bottom = 76.dp)) {
                    CustomerOrdersTab(
                        ordersState = ordersState,
                        canLoadMore = orders.size >= ordersLimit,
                        onLoadMore = { viewModel.loadMoreOrders() },
                        onOpenOrder = { selectedOrderId = it.id },
                        onBookPickup = { showBooking = true }
                    )
                }

                3 -> Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(bottom = 76.dp)) {
                    CustomerWalletTab(
                        profile = profile,
                        transactions = transactions,
                        withdrawals = withdrawals,
                        canLoadMoreTransactions = transactions.size >= txLimit,
                        canLoadMoreWithdrawals = withdrawals.size >= wdLimit,
                        onLoadMoreTransactions = { viewModel.loadMoreTransactions() },
                        onLoadMoreWithdrawals = { viewModel.loadMoreWithdrawals() },
                        onOpenWithdraw = { showWithdrawDialog = true },
                        onEditBank = {
                            bankEwalletMode = false
                            profileSubPage = ProfileSubPage.BANK_SETTINGS
                        }
                    )
                }

                4 -> CustomerProfileScreen(
                    profile = profile,
                    orders = orders,
                    transactions = transactions,
                    isDarkTheme = isDarkTheme,
                    hasSecurityAlert = hasProfileAlert,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onMenuAction = { action ->
                        when (action) {
                            ProfileAction.EDIT_PROFILE,
                            ProfileAction.EDIT_PHONE_NAME,
                            ProfileAction.PROFILE_PHOTO -> profileSubPage = ProfileSubPage.EDIT_PROFILE
                            ProfileAction.SAVED_ADDRESSES,
                            ProfileAction.FAVORITE_LOCATIONS -> profileSubPage = ProfileSubPage.SAVED_ADDRESSES
                            ProfileAction.BANK_ACCOUNT -> {
                                bankEwalletMode = false
                                profileSubPage = ProfileSubPage.BANK_SETTINGS
                            }
                            ProfileAction.EWALLET -> {
                                bankEwalletMode = true
                                profileSubPage = ProfileSubPage.BANK_SETTINGS
                            }
                            ProfileAction.PAYMENT_HISTORY,
                            ProfileAction.EARNINGS_HISTORY -> showWallet = true
                            ProfileAction.PICKUP_HISTORY,
                            ProfileAction.ACTIVE_ORDERS,
                            ProfileAction.CANCELLED_HISTORY,
                            ProfileAction.RECEIPTS -> selectedTab = 2
                            ProfileAction.APPEARANCE -> onToggleDarkTheme(!isDarkTheme)
                            ProfileAction.NOTIFICATIONS,
                            ProfileAction.LANGUAGE,
                            ProfileAction.PRIVACY -> profileSubPage = ProfileSubPage.APP_SETTINGS
                            ProfileAction.CHANGE_PASSWORD,
                            ProfileAction.OTP_VERIFICATION,
                            ProfileAction.SECURITY_SETTINGS -> profileSubPage = ProfileSubPage.SECURITY
                            ProfileAction.HELP_CENTER,
                            ProfileAction.FAQ,
                            ProfileAction.REPORT_ISSUE -> profileSubPage = ProfileSubPage.HELP_SUPPORT
                            ProfileAction.CONTACT_CS -> showAiChat = true
                            ProfileAction.PRIVACY_POLICY -> showPrivacyDialog = true
                        }
                    },
                    onSwitchToDriver = { viewModel.switchRole(AppRole.DRIVER) },
                    onSignOut = onSignOut
                )
            }
        }

        // Withdraw Dialog accessible directly from Home
        if (showWithdrawDialog) {
            WithdrawBottomSheet(
                profile = profile,
                isBusy = isBusy,
                onDismiss = { showWithdrawDialog = false },
                onSubmit = { amount, method ->
                    viewModel.requestWithdrawal(profile, amount, method) {
                        showWithdrawDialog = false
                        showWallet = true
                    }
                }
            )
        }

        // Customer Service Live Chat & WhatsApp Admin Sheet
        if (showAiChat) {
            AiChatBottomSheet(
                pricing = pricing,
                customerName = profile.displayName,
                onDismiss = { showAiChat = false }
            )
        }

        // Snackbar above floating bottom bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp, start = 16.dp, end = 16.dp)
        )

        // Floating Customer Service icon bubble
        FloatingAiChatBubble(
            onClick = { showAiChat = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 94.dp)
        )

        // Privacy Policy Dialog
        if (showPrivacyDialog) {
            PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
        }

        // 5-tab Gojek/Grab-style bottom navigation: Beranda | Layanan | Pesanan | Aktivitas | Profil
        com.example.ui.components.BumenFloatingBottomBar(
            selectedTab = selectedTab,
            activeOrdersCount = activeOrdersCount,
            hasProfileNotification = hasProfileAlert,
            onSelectTab = { selectedTab = it },
            onCenterBookClick = {
                bookingInitialUnit = com.example.data.PricingUnit.JERIGEN
                bookingInitialQty = null
                showBooking = true
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// CustomerHomeTab moved to CustomerHomeView.kt for clean modular architecture

@Composable
private fun CustomerOrdersTab(
    ordersState: UiState<List<PickupOrder>>,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
    onOpenOrder: (PickupOrder) -> Unit,
    onBookPickup: () -> Unit
) {
    when (ordersState) {
        is UiState.Loading -> EcoHeroLoadingInline(message = "Memuat pesanan penjemputan Anda...")

        is UiState.Error -> EmptyStateView(
            icon = Icons.Rounded.LocalShipping,
            title = "Gagal memuat pesanan",
            subtitle = ordersState.message
        )

        is UiState.Success -> {
            val orders = ordersState.data
            if (orders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.LocalShipping,
                        title = "Belum ada penjemputan",
                        subtitle = "Pesan penjemputan jelantah pertama Anda dan lacak posisi driver secara real-time."
                    )
                    Button(
                        onClick = onBookPickup,
                        colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Pesan Penjemputan", color = PureWhite)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Pesanan & Riwayat", style = MaterialTheme.typography.headlineSmall)
                    }
                    items(orders, key = { it.id }) { order ->
                        CustomerOrderRow(order = order, onClick = { onOpenOrder(order) })
                    }
                    if (canLoadMore) {
                        item(key = "load_more_orders") {
                            OutlinedButton(
                                onClick = onLoadMore,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("customer_load_more_orders"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Muat Lebih Banyak")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomerOrderRow(order: PickupOrder, onClick: () -> Unit) {
    BumenCard(modifier = Modifier.clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.orderCode,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMono,
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                StatusBadge(order.orderStatus)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocationOn, null, tint = BioGreen, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = order.pickupAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.actualJerigen ?: order.estimatedJerigen} jerigen · ${order.actualLiters ?: order.estimatedLiters} L · ${order.scheduleLabel}",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Text(
                    text = formatRupiah(order.actualTotal ?: order.estimatedTotal),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMono,
                        color = BioGreen
                    )
                )
            }
        }
    }
}

@Composable
private fun OrderTrackingDetailScreen(
    order: PickupOrder,
    loadedProofBase64: String?,
    onRequestProof: () -> Unit,
    onResubmitInfo: (String) -> Unit,
    profile: UserProfile,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCancel: () -> Unit,
    onApproveWeighing: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    LaunchedEffect(order.id, order.hasWeighProof) {
        if (order.hasWeighProof && loadedProofBase64.isNullOrBlank()) {
            onRequestProof()
        }
    }
    var extraInfoText by remember(order.id) { mutableStateOf("") }
    var showCancelDialog by remember { mutableStateOf(false) }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Batalkan Pesanan?") },
            text = { Text("Pesanan ${order.orderCode} akan dibatalkan dan tidak lagi dikirimkan ke driver.") },
            confirmButton = {
                Button(
                    onClick = { showCancelDialog = false; onCancel() },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("Ya, Batalkan", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Kembali") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tracking_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pelacakan ${order.orderCode}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatTimestamp(order.createdAt),
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
                StatusBadge(order.orderStatus, modifier = Modifier.padding(end = 8.dp))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Verification & Anti-Fraud Status Banner
            if (order.orderStatus == OrderStatus.PENDING_VERIFICATION) {
                item {
                    BumenCard(borderColor = OilGold) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Menunggu Verifikasi Admin", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                com.example.ui.components.RiskBadge(order.risk, order.riskScore)
                            }
                            Text(
                                "Driver belum dikirim sebelum pesanan disetujui sistem atau admin PT Bumen Bio Jelindo.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                }
            }
            if (order.orderStatus == OrderStatus.INFO_REQUESTED) {
                item {
                    BumenCard(borderColor = OilGoldDeep) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Admin Meminta Informasi Tambahan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            if (order.verificationNote.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = OilGoldLight) {
                                    Text(
                                        order.verificationNote,
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        style = MaterialTheme.typography.bodySmall.copy(color = OilGoldDeep)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = extraInfoText,
                                onValueChange = { extraInfoText = it },
                                label = { Text("Tulis jawaban / informasi tambahan") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("customer_resubmit_info_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    onResubmitInfo(extraInfoText.trim())
                                    extraInfoText = ""
                                },
                                enabled = !isBusy && extraInfoText.trim().length >= 3,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                            ) {
                                Text("Kirim Informasi Tambahan", color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (order.orderStatus == OrderStatus.REJECTED) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = StatusErrorBg, border = BorderStroke(1.dp, StatusError.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pesanan Ditolak Admin", style = MaterialTheme.typography.titleSmall.copy(color = StatusError, fontWeight = FontWeight.Bold))
                            Text(
                                order.rejectionReason.ifBlank { "Pesanan tidak memenuhi kriteria verifikasi." },
                                style = MaterialTheme.typography.bodySmall.copy(color = StatusError)
                            )
                        }
                    }
                }
            }

            // Driver Card
            if (order.driverName != null) {
                item {
                    BumenCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DriverAvatar(order.driverPhotoUrl, order.driverName, size = 50.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.driverName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${order.driverVehicle ?: "Driver"} · ${order.driverPlate ?: "-"}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMono,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            if (order.etaMinutes != null && order.orderStatus.isActive) {
                                Surface(shape = RoundedCornerShape(12.dp), color = BioGreenLight) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("ETA", style = MaterialTheme.typography.labelSmall.copy(color = BioGreen))
                                        Text(
                                            "${order.etaMinutes} mnt",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMono,
                                                color = BrandNavy,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Weighing result approval card
            if (order.actualTotal != null) {
                item {
                    BumenCard(borderColor = if (order.orderStatus == OrderStatus.WEIGHED) OilGold else BioGreen) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Hasil Penimbangan Aktual", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Volume aktual", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${order.actualLiters ?: 0} L (${order.actualJerigen ?: 0} jerigen)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total dibayarkan", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatRupiah(order.actualTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMono,
                                        color = BioGreen
                                    )
                                )
                            }
                            if (!loadedProofBase64.isNullOrBlank()) {
                                WeighProofImage(loadedProofBase64)
                            }
                            if (order.orderStatus == OrderStatus.WEIGHED) {
                                Surface(shape = RoundedCornerShape(10.dp), color = OilGoldLight) {
                                    Text(
                                        text = PAYOUT_DISCLAIMER,
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep)
                                    )
                                }
                                Button(
                                    onClick = {
                                        onApproveWeighing(order.payoutMethod.ifBlank { profile.payoutSummary })
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("approve_weigh_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = PureWhite)
                                    Spacer(Modifier.width(8.dp))
                                    Text("SETUJUI HASIL TIMBANGAN", color = PureWhite)
                                }
                            }
                            if (!order.payoutProofRef.isNullOrBlank()) {
                                Surface(shape = RoundedCornerShape(12.dp), color = BioGreenLight) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            "Bukti Pembayaran Tersimpan",
                                            style = MaterialTheme.typography.labelMedium.copy(color = BioGreen)
                                        )
                                        Text(
                                            "Ref: ${order.payoutProofRef} · ${order.payoutMethod}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMono,
                                                color = BrandNavy
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Step live status timeline
            if (order.orderStatus != OrderStatus.CANCELLED && order.orderStatus != OrderStatus.REJECTED) {
                item {
                    BumenCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Status Perjalanan", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            OrderStatusStepper(order.orderStatus)
                        }
                    }
                }
            }

            // Order Details
            item {
                BumenCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Detail Penjemputan", style = MaterialTheme.typography.titleMedium)
                        DetailLine("Kategori", order.customerCategory.label)
                        if (order.recipientName.isNotBlank()) DetailLine("Penerima", order.recipientName)
                        DetailLine("Alamat", order.pickupAddress)
                        if (order.locationLandmark.isNotBlank()) DetailLine("Patokan", order.locationLandmark)
                        DetailLine("Estimasi", "${order.estimatedJerigen} jerigen · ${order.estimatedLiters} liter")
                        DetailLine("Kondisi Minyak", order.oilCond.label)
                        DetailLine("Estimasi Harga", formatRupiah(order.estimatedTotal))
                        DetailLine("Jadwal", "${order.scheduleLabel} (${order.preferredTimeSlot})")
                        DetailLine("Kesiapan & Akses", "${order.readiness.label} · ${order.access.label}")
                        DetailLine("Pembayaran ke", order.payoutMethod)
                        if (order.notes.isNotBlank()) DetailLine("Catatan", order.notes)
                        Text(
                            com.example.data.FINAL_PRICE_DISCLAIMER,
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }

            if (order.orderStatus in listOf(OrderStatus.PENDING_VERIFICATION, OrderStatus.INFO_REQUESTED, OrderStatus.SEARCHING, OrderStatus.DRIVER_FOUND)) {
                item {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cancel_order_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusError)
                    ) {
                        Text("Batalkan Pesanan", color = StatusError)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerWalletTab(
    profile: UserProfile,
    transactions: List<PaymentTransaction>,
    withdrawals: List<WithdrawalRequest>,
    canLoadMoreTransactions: Boolean,
    canLoadMoreWithdrawals: Boolean,
    onLoadMoreTransactions: () -> Unit,
    onLoadMoreWithdrawals: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onEditBank: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = BrandNavy
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(BrandNavy, BrandNavySoft, BioGreen)))
                        .padding(22.dp)
                ) {
                    Text(
                        "Saldo & Pembayaran",
                        style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.85f))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = formatRupiah(profile.balance),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMono,
                            color = PureWhite
                        )
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rekening: ${profile.payoutSummary}",
                            style = MaterialTheme.typography.bodySmall.copy(color = MintSoft),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            onClick = onEditBank,
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhite.copy(alpha = 0.18f)
                        ) {
                            Text(
                                "Ubah",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenWithdraw,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wallet_withdraw_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhite)
                    ) {
                        Icon(Icons.Rounded.Payments, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("TARIK UANG", color = BioGreen, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(12.dp), color = OilGoldLight) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = OilGoldDeep, modifier = Modifier.size(18.dp))
                    Text(PAYOUT_DISCLAIMER, style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep))
                }
            }
        }

        if (withdrawals.isNotEmpty()) {
            item {
                Text("Riwayat Tarik Uang", style = MaterialTheme.typography.titleMedium)
            }
            items(withdrawals, key = { it.id }) { wd ->
                val statusLabel = when (wd.status) {
                    "approved" -> "DISETUJUI"
                    "rejected" -> "DITOLAK"
                    else -> "MENUNGGU VERIFIKASI"
                }
                val statusColor = when (wd.status) {
                    "approved" -> BioGreen
                    "rejected" -> StatusError
                    else -> OilGoldDeep
                }
                BumenCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(wd.reqCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                            Text(formatRupiah(wd.amount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, color = BrandNavy))
                        }
                        Text("${wd.payoutMethod} · $statusLabel", style = MaterialTheme.typography.bodySmall.copy(color = statusColor, fontWeight = FontWeight.SemiBold))
                        if (wd.proofRef.isNotBlank()) {
                            Text("Ref: ${wd.proofRef}", style = MaterialTheme.typography.labelSmall.copy(color = BrandNavy))
                        }
                        Text(formatTimestamp(wd.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
            if (canLoadMoreWithdrawals) {
                item(key = "load_more_wd") {
                    OutlinedButton(
                        onClick = onLoadMoreWithdrawals,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Muat Lebih Banyak Penarikan")
                    }
                }
            }
        }

        item {
            Text("Bukti Pembayaran Digital", style = MaterialTheme.typography.titleMedium)
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Belum ada transaksi selesai",
                    subtitle = "Bukti transfer/tunai dari admin akan tersimpan otomatis di sini."
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                BumenCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tx.txCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                            Text(
                                formatRupiah(tx.amount),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    color = BioGreen
                                )
                            )
                        }
                        Text(
                            "Order ${tx.orderCode} · ${tx.actualLiters} L (${tx.actualJerigen} jerigen)",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Text(
                            "Ref: ${tx.payoutProofRef} · ${tx.payoutMethod}",
                            style = MaterialTheme.typography.bodySmall.copy(color = BrandNavy)
                        )
                        Text(
                            formatTimestamp(tx.createdAt),
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }
            if (canLoadMoreTransactions) {
                item(key = "load_more_tx") {
                    OutlinedButton(
                        onClick = onLoadMoreTransactions,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Muat Lebih Banyak Transaksi")
                    }
                }
            }
        }
    }
}

@Composable
fun DriverAvatar(photoUrl: String?, name: String, size: androidx.compose.ui.unit.Dp) {
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = "Foto $name",
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(ForestGreen),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase().ifBlank { "B" },
                style = MaterialTheme.typography.titleMedium.copy(
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(0.62f)
        )
    }
}
