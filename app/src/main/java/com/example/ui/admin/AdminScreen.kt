package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppRole
import com.example.data.DEFAULT_LAT
import com.example.data.DEFAULT_LNG
import com.example.data.DriverPresence
import com.example.data.OrderStatus
import com.example.data.PaymentTransaction
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatRupiah
import com.example.data.formatTimestamp
import com.example.data.generateTxCode
import com.example.ui.components.AppearanceSettingCard
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.BumenCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LivePickupMap
import com.example.ui.components.MapPin
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeighProofImage
import com.example.ui.customer.DetailLine
import com.example.data.WithdrawalRequest
import com.example.data.generateWithdrawalCode
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError

@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val pricingState by viewModel.pricingState.collectAsStateWithLifecycle()
    val whitelistState by viewModel.driverWhitelistState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val ordersLimit by viewModel.ordersLimit.collectAsStateWithLifecycle()
    val driversState by viewModel.driversState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val usersLimit by viewModel.usersLimit.collectAsStateWithLifecycle()
    val txState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val txLimit by viewModel.transactionsLimit.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val wdLimit by viewModel.withdrawalsLimit.collectAsStateWithLifecycle()
    val proofCache by viewModel.proofCache.collectAsStateWithLifecycle()
    val auditLogs by viewModel.selectedOrderAuditLogs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    if (!viewModel.isAuthorizedAdmin) {
        Scaffold(
            topBar = { BrandHeaderBar(role = AppRole.ADMIN) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Akses Khusus Administrator",
                    subtitle = "Akun Google Anda belum terdaftar sebagai administrator resmi Bumen Bio Jelindo. Silakan beralih ke mode Pelanggan atau Driver."
                )
                Button(
                    onClick = { viewModel.switchRole(AppRole.CUSTOMER) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Masuk sebagai Pelanggan", color = PureWhite)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Ganti Akun Google")
                }
            }
        }
        return
    }

    val pricing = (pricingState as? UiState.Success)?.data ?: PricingConfig()
    val whitelistCsv = remember(whitelistState) {
        (whitelistState as? UiState.Success)?.data?.joinToString(", ") { it.email }.orEmpty()
    }
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val drivers = (driversState as? UiState.Success)?.data ?: emptyList()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }
    var orderForVerify by remember { mutableStateOf<PickupOrder?>(null) }
    var orderForAssign by remember { mutableStateOf<PickupOrder?>(null) }
    var orderForPayout by remember { mutableStateOf<PickupOrder?>(null) }
    var withdrawalToApprove by remember { mutableStateOf<WithdrawalRequest?>(null) }

    val inspectingOrder = orderForVerify?.let { target -> orders.firstOrNull { it.id == target.id } ?: target }
    if (inspectingOrder != null) {
        LaunchedEffect(inspectingOrder.id) { viewModel.selectOrderForAudit(inspectingOrder.id) }
        AdminOrderVerificationScreen(
            order = inspectingOrder,
            allOrders = orders,
            proofCache = proofCache,
            auditLogs = auditLogs,
            isBusy = isBusy,
            onRequestProof = { proofId -> viewModel.loadOrderProof(inspectingOrder.id, proofId) },
            onApprove = { note -> viewModel.approveOrder(inspectingOrder, note) },
            onRequestInfo = { note -> viewModel.requestOrderInfo(inspectingOrder, note) },
            onReschedule = { date, slot, note -> viewModel.rescheduleOrder(inspectingOrder, date, slot, note) },
            onReject = { reason -> viewModel.rejectOrder(inspectingOrder, reason) },
            onAssignDriver = { orderForAssign = inspectingOrder },
            onVerifyAndPay = { orderForPayout = inspectingOrder },
            onBack = {
                viewModel.selectOrderForAudit(null)
                orderForVerify = null
            }
        )
        return
    }

    // Assign Driver Dialog
    if (orderForAssign != null) {
        val target = orderForAssign!!
        AlertDialog(
            onDismissRequest = { orderForAssign = null },
            title = { Text("Tugaskan Driver · ${target.orderCode}") },
            text = {
                if (drivers.isEmpty()) {
                    Text("Belum ada driver terdaftar.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        drivers.forEach { d ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.assignDriver(target, d)
                                        orderForAssign = null
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (d.driverAvailable) BioGreenLight else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(d.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("${d.vehicleType} · ${d.vehiclePlate}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(
                                        if (d.driverAvailable) "ONLINE" else "OFFLINE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (d.driverAvailable) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { orderForAssign = null }) { Text("Tutup") }
            }
        )
    }

    // Verify Weighing & Payout Dialog
    if (orderForPayout != null) {
        val target = orderForPayout!!
        var proofRef by remember(target.id) { mutableStateOf(generateTxCode()) }
        var amountText by remember(target.id) {
            mutableStateOf((target.actualTotal ?: target.estimatedTotal).toString())
        }
        AlertDialog(
            onDismissRequest = { orderForPayout = null },
            title = { Text("Verifikasi & Bayar · ${target.orderCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pelanggan: ${target.customerName}\nTujuan: ${target.payoutMethod}\nVolume: ${target.actualLiters ?: target.estimatedLiters} L (${target.actualJerigen ?: target.estimatedJerigen} jerigen)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("Nominal Dibayarkan (Rp)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = proofRef,
                        onValueChange = { proofRef = it },
                        label = { Text("No. Referensi Transfer / Bukti") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.completePayment(target, proofRef, amountText.toLongOrNull())
                        orderForPayout = null
                    },
                    enabled = !isBusy && proofRef.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                ) {
                    Text("Konfirmasi Lunas", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderForPayout = null }) { Text("Batal") }
            }
        )
    }

    // Approve Withdrawal Dialog
    if (withdrawalToApprove != null) {
        val target = withdrawalToApprove!!
        var proofRef by remember(target.id) { mutableStateOf(generateWithdrawalCode()) }
        AlertDialog(
            onDismissRequest = { withdrawalToApprove = null },
            title = { Text("Verifikasi Tarik Uang · ${target.reqCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pelanggan: ${target.customerName}\nNominal: ${formatRupiah(target.amount)}\nTujuan: ${target.payoutMethod}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = proofRef,
                        onValueChange = { proofRef = it },
                        label = { Text("No. Referensi Transfer / Bukti Cash") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.processWithdrawal(target, approve = true, proofRef = proofRef)
                        withdrawalToApprove = null
                    },
                    enabled = !isBusy && proofRef.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                ) {
                    Text("Setujui & Potong Saldo", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { withdrawalToApprove = null }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandHeaderBar(
                role = AppRole.ADMIN,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.switchRole(AppRole.CUSTOMER) }) {
                            Icon(Icons.Rounded.SwapHoriz, "Beralih ke Pelanggan")
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, "Keluar", tint = StatusError)
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(if (selectedTab == 0) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard, "Ringkasan") },
                    label = { Text("Ringkasan") },
                    modifier = Modifier.testTag("admin_tab_overview")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(if (selectedTab == 1) Icons.Rounded.LocalShipping else Icons.Outlined.LocalShipping, "Pesanan") },
                    label = { Text("Pesanan") },
                    modifier = Modifier.testTag("admin_tab_orders")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(if (selectedTab == 2) Icons.Rounded.PriceChange else Icons.Outlined.PriceChange, "Harga") },
                    label = { Text("Harga") },
                    modifier = Modifier.testTag("admin_tab_pricing")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(if (selectedTab == 3) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong, "Laporan") },
                    label = { Text("Laporan") },
                    modifier = Modifier.testTag("admin_tab_finance")
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> AdminOverviewTab(orders, drivers, users, transactions)
                1 -> AdminOrdersTab(
                    orders = orders,
                    proofCache = proofCache,
                    canLoadMore = orders.size >= ordersLimit,
                    onLoadMore = { viewModel.loadMoreOrders() },
                    onLoadProof = { viewModel.loadWeighProof(it) },
                    onInspectOrder = { orderForVerify = it },
                    onAssignDriver = { orderForAssign = it },
                    onVerifyAndPay = { orderForPayout = it }
                )
                2 -> AdminPricingTab(
                    pricing = pricing,
                    initialDriverEmails = whitelistCsv,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    isBusy = isBusy,
                    onSave = { updatedConfig, emailsCsv ->
                        viewModel.savePricingAndWhitelist(updatedConfig, emailsCsv)
                    }
                )
                3 -> AdminFinanceTab(
                    transactions = transactions,
                    withdrawals = withdrawals,
                    users = users,
                    drivers = drivers,
                    canLoadMoreWithdrawals = withdrawals.size >= wdLimit,
                    canLoadMoreTransactions = transactions.size >= txLimit,
                    canLoadMoreUsers = users.size >= usersLimit,
                    onLoadMoreWithdrawals = { viewModel.loadMoreWithdrawals() },
                    onLoadMoreTransactions = { viewModel.loadMoreTransactions() },
                    onLoadMoreUsers = { viewModel.loadMoreUsers() },
                    isBusy = isBusy,
                    onApproveWithdrawal = { withdrawalToApprove = it },
                    onRejectWithdrawal = { viewModel.processWithdrawal(it, approve = false, proofRef = "") }
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    orders: List<PickupOrder>,
    drivers: List<DriverPresence>,
    users: List<UserProfile>,
    transactions: List<PaymentTransaction>
) {
    val activeOrders = remember(orders) { orders.filter { it.orderStatus.isActive } }
    val pendingPayout = remember(orders) {
        orders.count { it.orderStatus == OrderStatus.WEIGHED || it.orderStatus == OrderStatus.PAYMENT_PROCESSING }
    }
    val totalLiters = remember(transactions) { transactions.sumOf { it.actualLiters } }
    val totalPaid = remember(transactions) { transactions.sumOf { it.amount } }
    val onlineDrivers = remember(drivers) { drivers.count { it.driverAvailable } }

    val mapPins = remember(activeOrders, drivers) {
        buildList {
            drivers.forEach { d ->
                add(MapPin("d_${d.driverId}", d.displayName, d.currentLat, d.currentLng, MapPin.PinType.DRIVER))
            }
            activeOrders.forEach { o ->
                val type = if (o.orderStatus == OrderStatus.SEARCHING) MapPin.PinType.ORDER_SEARCHING else MapPin.PinType.ORDER_ACTIVE
                add(MapPin("o_${o.id}", o.orderCode, o.pickupLat, o.pickupLng, type))
            }
        }
    }
    val mapCenter = mapPins.firstOrNull()?.let { it.lat to it.lng } ?: (DEFAULT_LAT to DEFAULT_LNG)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Monitoring Operasional", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            LivePickupMap(
                centerLat = mapCenter.first,
                centerLng = mapCenter.second,
                pins = mapPins,
                height = 235.dp
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("Order Aktif", "${activeOrders.size}", "$pendingPayout perlu verifikasi", BrandNavy, Modifier.weight(1f))
                AdminKpiCard("Driver Online", "$onlineDrivers / ${drivers.size}", "${users.size} akun terdaftar", BioGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("Total Jelantah", "$totalLiters L", "${transactions.size} transaksi lunas", OilGoldDeep, Modifier.weight(1f))
                AdminKpiCard("Total Payout", formatRupiah(totalPaid), "Terverifikasi", BioGreen, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    BumenCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, color = accent))
            Text(sub, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<PickupOrder>,
    proofCache: Map<String, String>,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
    onLoadProof: (PickupOrder) -> Unit,
    onInspectOrder: (PickupOrder) -> Unit,
    onAssignDriver: (PickupOrder) -> Unit,
    onVerifyAndPay: (PickupOrder) -> Unit
) {
    var filter by remember { mutableStateOf("all") }
    val filters = listOf(
        "all" to "Semua",
        "pending_verify" to "Verifikasi",
        "risk" to "Berisiko",
        "searching" to "Siap Driver",
        "active" to "Aktif",
        "payout" to "Pembayaran",
        "done" to "Selesai"
    )
    val filtered = remember(orders, filter) {
        when (filter) {
            "pending_verify" -> orders.filter { it.orderStatus in listOf(OrderStatus.PENDING_VERIFICATION, OrderStatus.INFO_REQUESTED) }
            "risk" -> orders.filter { it.risk != com.example.data.RiskLevel.LOW || it.flagProblematicHistory }
            "searching" -> orders.filter { it.orderStatus == OrderStatus.SEARCHING }
            "active" -> orders.filter { it.orderStatus in listOf(OrderStatus.DRIVER_FOUND, OrderStatus.EN_ROUTE, OrderStatus.ARRIVED, OrderStatus.PICKING_UP) }
            "payout" -> orders.filter { it.orderStatus in listOf(OrderStatus.WEIGHED, OrderStatus.PAYMENT_PROCESSING) }
            "done" -> orders.filter { it.orderStatus.isTerminal }
            else -> orders
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BioGreen,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.LocalShipping,
                    title = "Tidak ada pesanan",
                    subtitle = "Belum ada pesanan pada kategori filter ini."
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                val payoutReady = order.orderStatus == OrderStatus.PAYMENT_PROCESSING &&
                    order.customerApprovedWeigh &&
                    ((order.actualLiters ?: 0L) > 0L || (order.actualJerigen ?: 0L) > 0L) &&
                    (order.hasWeighProof || !order.weighProofBase64.isNullOrBlank())

                BumenCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(order.orderCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                com.example.ui.components.RiskBadge(order.risk)
                                StatusBadge(order.orderStatus)
                            }
                        }
                        DetailLine("Pelanggan", "${order.customerName} (${order.customerCategory.label})")
                        DetailLine("OTP / Verifikasi", if (order.phoneOtpVerified) "OTP Valid ✓" else "Manual")
                        DetailLine("Driver", order.driverName ?: "Belum ditugaskan")
                        DetailLine("Volume", "${order.actualLiters ?: order.estimatedLiters} L (${order.actualJerigen ?: order.estimatedJerigen} jrg)")
                        DetailLine("Nilai", formatRupiah(order.actualTotal ?: order.estimatedTotal))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onInspectOrder(order) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_inspect_${order.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Periksa")
                            }
                            if (order.orderStatus == OrderStatus.SEARCHING || order.orderStatus == OrderStatus.DRIVER_FOUND) {
                                OutlinedButton(
                                    onClick = { onAssignDriver(order) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_assign_${order.id}"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Driver")
                                }
                            }
                            if (payoutReady) {
                                Button(
                                    onClick = { onVerifyAndPay(order) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_pay_${order.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                                ) {
                                    Icon(Icons.Rounded.Payments, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bayar", color = PureWhite)
                                }
                            }
                        }
                    }
                }
            }
            if (canLoadMore) {
                item(key = "load_more_admin_orders") {
                    OutlinedButton(
                        onClick = onLoadMore,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Muat Lebih Banyak Pesanan")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPricingTab(
    pricing: PricingConfig,
    initialDriverEmails: String,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    isBusy: Boolean,
    onSave: (PricingConfig, String) -> Unit
) {
    var perLiter by remember(pricing.pricePerLiter) { mutableStateOf(pricing.pricePerLiter.toString()) }
    var perJerigen by remember(pricing.pricePerJerigen) { mutableStateOf(pricing.pricePerJerigen.toString()) }
    var litersPerJerigen by remember(pricing.litersPerJerigen) { mutableStateOf(pricing.litersPerJerigen.toString()) }
    var minJerigen by remember(pricing.minJerigen) { mutableStateOf(pricing.minJerigen.toString()) }
    var minLiters by remember(pricing.minLiters) { mutableStateOf(pricing.minLiters.toString()) }
    var promoTitle by remember(pricing.promoBannerTitle) { mutableStateOf(pricing.promoBannerTitle) }
    var promoSubtitle by remember(pricing.promoBannerSubtitle) { mutableStateOf(pricing.promoBannerSubtitle) }
    var adminWhatsapp by remember(pricing.adminWhatsapp) { mutableStateOf(pricing.adminWhatsapp) }
    var driverEmails by remember(initialDriverEmails) { mutableStateOf(initialDriverEmails) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BumenCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pengaturan Harga, Promo & Sistem", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = perLiter, onValueChange = { perLiter = it.filter(Char::isDigit) }, label = { Text("Harga per Liter (Rp)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().testTag("admin_price_liter_input"), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = perJerigen, onValueChange = { perJerigen = it.filter(Char::isDigit) }, label = { Text("Harga per Jerigen (Rp)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().testTag("admin_price_jerigen_input"), shape = RoundedCornerShape(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = litersPerJerigen, onValueChange = { litersPerJerigen = it.filter(Char::isDigit) }, label = { Text("Isi/Jerigen (L)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                        OutlinedTextField(value = minJerigen, onValueChange = { minJerigen = it.filter(Char::isDigit) }, label = { Text("Min. Jerigen") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                        OutlinedTextField(value = minLiters, onValueChange = { minLiters = it.filter(Char::isDigit) }, label = { Text("Min. Liter") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                    }
                    OutlinedTextField(value = promoTitle, onValueChange = { promoTitle = it }, label = { Text("Judul Banner Promo") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = promoSubtitle, onValueChange = { promoSubtitle = it }, label = { Text("Deskripsi Banner Promo") }, maxLines = 3, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(
                        value = adminWhatsapp,
                        onValueChange = { adminWhatsapp = it.filter { ch -> ch.isDigit() || ch == '+' } },
                        label = { Text("Nomor WhatsApp Admin (mis. 62812...)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("admin_whatsapp_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = driverEmails,
                        onValueChange = { driverEmails = it },
                        label = { Text("Email Driver Terdaftar (privat, pisahkan koma)") },
                        placeholder = { Text("driver1@gmail.com, driver2@gmail.com") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("admin_driver_emails_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Text(
                        "Disimpan di koleksi privat driver_whitelist — pelanggan tidak bisa melihat daftar email driver.",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Button(
                        onClick = {
                            onSave(
                                pricing.copy(
                                    pricePerLiter = perLiter.toLongOrNull() ?: pricing.pricePerLiter,
                                    pricePerJerigen = perJerigen.toLongOrNull() ?: pricing.pricePerJerigen,
                                    litersPerJerigen = litersPerJerigen.toLongOrNull() ?: pricing.litersPerJerigen,
                                    minJerigen = minJerigen.toLongOrNull() ?: pricing.minJerigen,
                                    minLiters = minLiters.toLongOrNull() ?: pricing.minLiters,
                                    promoBannerTitle = promoTitle,
                                    promoBannerSubtitle = promoSubtitle,
                                    adminWhatsapp = adminWhatsapp.trim()
                                ),
                                driverEmails.trim()
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_save_pricing_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                    ) {
                        Text("Simpan Pengaturan", color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            AppearanceSettingCard(
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme
            )
        }
    }
}

@Composable
private fun AdminFinanceTab(
    transactions: List<PaymentTransaction>,
    withdrawals: List<WithdrawalRequest>,
    users: List<UserProfile>,
    drivers: List<DriverPresence>,
    canLoadMoreWithdrawals: Boolean,
    canLoadMoreTransactions: Boolean,
    canLoadMoreUsers: Boolean,
    onLoadMoreWithdrawals: () -> Unit,
    onLoadMoreTransactions: () -> Unit,
    onLoadMoreUsers: () -> Unit,
    isBusy: Boolean,
    onApproveWithdrawal: (WithdrawalRequest) -> Unit,
    onRejectWithdrawal: (WithdrawalRequest) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (withdrawals.isNotEmpty()) {
            item {
                Text("Permintaan Tarik Uang (${withdrawals.count { it.status == "pending" }} menunggu)", style = MaterialTheme.typography.titleLarge)
            }
            items(withdrawals, key = { it.id }) { wd ->
                val isPending = wd.status == "pending"
                BumenCard(borderColor = if (isPending) OilGoldDeep else MaterialTheme.colorScheme.outlineVariant) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(wd.reqCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                            Text(formatRupiah(wd.amount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, color = BrandNavy))
                        }
                        Text("${wd.customerName} · ${wd.payoutMethod}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            when (wd.status) {
                                "approved" -> "DISETUJUI · Ref: ${wd.proofRef}"
                                "rejected" -> "DITOLAK"
                                else -> "MENUNGGU VERIFIKASI"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = when (wd.status) {
                                    "approved" -> BioGreen
                                    "rejected" -> StatusError
                                    else -> OilGoldDeep
                                },
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (isPending) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRejectWithdrawal(wd) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, StatusError)
                                ) {
                                    Text("Tolak", color = StatusError)
                                }
                                Button(
                                    onClick = { onApproveWithdrawal(wd) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                                ) {
                                    Text("Setujui", color = PureWhite)
                                }
                            }
                        }
                    }
                }
            }
            if (canLoadMoreWithdrawals) {
                item(key = "load_more_admin_wd") {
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
            Text("Laporan Transaksi (${transactions.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (transactions.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Belum ada pembayaran selesai",
                    subtitle = "Transaksi yang diverifikasi akan tercatat permanen di buku besar ini."
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                BumenCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tx.txCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                            Text(formatRupiah(tx.amount), style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono, color = BioGreen))
                        }
                        Text("${tx.customerName} · Driver: ${tx.driverName}", style = MaterialTheme.typography.bodySmall)
                        Text("Ref: ${tx.payoutProofRef} · ${tx.payoutMethod}", style = MaterialTheme.typography.bodySmall.copy(color = BrandNavy))
                        Text("${tx.actualLiters} L · ${formatTimestamp(tx.createdAt)}", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
            if (canLoadMoreTransactions) {
                item(key = "load_more_admin_tx") {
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
        item {
            Spacer(Modifier.height(6.dp))
            Text("Pengguna & Armada (${users.size} akun · ${drivers.size} driver)", style = MaterialTheme.typography.titleMedium)
        }
        items(users, key = { it.id.ifBlank { it.uid } }) { u ->
            BumenCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(u.email, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        if (u.vehiclePlate.isNotBlank()) {
                            Text("${u.vehicleType} · ${u.vehiclePlate}", style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep))
                        }
                    }
                    RoleBadge(u.appRole)
                }
            }
        }
        if (canLoadMoreUsers) {
            item(key = "load_more_admin_users") {
                OutlinedButton(
                    onClick = onLoadMoreUsers,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Muat Lebih Banyak Akun")
                }
            }
        }
    }
}
