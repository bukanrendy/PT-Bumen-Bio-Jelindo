package com.example.ui.driver

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.PickupOrder
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.calculateActualPrice
import com.example.data.compressUriToBase64
import com.example.data.fetchCurrentLocation
import com.example.data.formatRupiah
import com.example.data.formatTimestamp
import com.example.data.hasLocationPermission
import com.example.data.observeDriverGps
import com.example.ui.components.AppearanceSettingCard
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.BumenCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LivePickupMap
import com.example.ui.components.MapPin
import com.example.ui.components.OrderStatusStepper
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeighProofImage
import com.example.ui.customer.DetailLine
import com.example.ui.customer.DriverAvatar
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OilGold
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import kotlinx.coroutines.launch

private val VEHICLE_TYPES = listOf("Motor Box", "Mobil Pickup", "Blind Van", "Truk Engkel")

@Composable
fun DriverScreen(
    viewModel: DriverViewModel,
    fallbackProfile: UserProfile,
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val presenceState by viewModel.driverPresenceState.collectAsStateWithLifecycle()
    val searchingState by viewModel.searchingOrdersState.collectAsStateWithLifecycle()
    val assignedState by viewModel.assignedOrdersState.collectAsStateWithLifecycle()
    val assignedLimit by viewModel.assignedLimit.collectAsStateWithLifecycle()
    val proofCache by viewModel.proofCache.collectAsStateWithLifecycle()
    val declinedIds by viewModel.declinedOrderIds.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val profile = fallbackProfile
    val presence = (presenceState as? UiState.Success)?.data
    val searchingOrders = ((searchingState as? UiState.Success)?.data ?: emptyList())
        .filter { it.id !in declinedIds }
    val assignedOrders = (assignedState as? UiState.Success)?.data ?: emptyList()
    val activeOrder = remember(assignedOrders) { assignedOrders.firstOrNull { it.orderStatus.isActive } }
    val completedOrders = remember(assignedOrders) { assignedOrders.filter { it.orderStatus == OrderStatus.COMPLETED } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isLiveGpsOn by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var driverLat by remember { mutableDoubleStateOf(presence?.currentLat ?: DEFAULT_LAT) }
    var driverLng by remember { mutableDoubleStateOf(presence?.currentLng ?: DEFAULT_LNG) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            isLiveGpsOn = true
            scope.launch {
                fetchCurrentLocation(context)?.let {
                    driverLat = it.lat
                    driverLng = it.lng
                    if (presence != null) {
                        viewModel.broadcastLocation(profile, presence.driverAvailable, activeOrder, it.lat, it.lng)
                    }
                }
            }
        }
    }

    // Stream live GPS updates when driver turns on live tracking
    LaunchedEffect(isLiveGpsOn, activeOrder?.id, presence?.driverAvailable) {
        if (isLiveGpsOn && presence != null && context.hasLocationPermission()) {
            observeDriverGps(context, intervalMs = 5000L).collect { pt ->
                driverLat = pt.lat
                driverLng = pt.lng
                viewModel.broadcastLocation(profile, presence.driverAvailable, activeOrder, pt.lat, pt.lng)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandHeaderBar(
                role = AppRole.DRIVER,
                trailing = {
                    if (presence != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (presence.driverAvailable) "ONLINE" else "OFFLINE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (presence.driverAvailable) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = presence.driverAvailable,
                                onCheckedChange = { online ->
                                    viewModel.setAvailability(profile, online, driverLat, driverLng)
                                    if (online && context.hasLocationPermission()) isLiveGpsOn = true
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = BioGreen),
                                modifier = Modifier.testTag("driver_online_switch")
                            )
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
                    icon = { Icon(if (selectedTab == 0) Icons.Rounded.Inbox else Icons.Outlined.Inbox, "Order Masuk") },
                    label = { Text("Order") },
                    modifier = Modifier.testTag("driver_tab_incoming")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(if (selectedTab == 1) Icons.Rounded.Navigation else Icons.Outlined.Navigation, "Tugas Aktif") },
                    label = { Text("Aktif") },
                    modifier = Modifier.testTag("driver_tab_active")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(if (selectedTab == 2) Icons.Rounded.History else Icons.Outlined.History, "Riwayat") },
                    label = { Text("Riwayat") },
                    modifier = Modifier.testTag("driver_tab_history")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(if (selectedTab == 3) Icons.Rounded.Person else Icons.Outlined.Person, "Armada") },
                    label = { Text("Armada") },
                    modifier = Modifier.testTag("driver_tab_profile")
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
            if (presence == null && presenceState is UiState.Success) {
                DriverOnboardingView(
                    profile = profile,
                    isBusy = isBusy,
                    onRegister = { name, phone, plate, type ->
                        viewModel.registerOrUpdateFleet(profile, name, phone, plate, type, true, driverLat, driverLng)
                    },
                    onSwitchToCustomer = { viewModel.switchRole(AppRole.CUSTOMER) }
                )
            } else {
                when (selectedTab) {
                    0 -> DriverIncomingTab(
                        presence = presence,
                        searchingOrders = searchingOrders,
                        driverLat = driverLat,
                        driverLng = driverLng,
                        isBusy = isBusy,
                        onRecenterGps = {
                            if (context.hasLocationPermission()) {
                                isLiveGpsOn = true
                                scope.launch {
                                    fetchCurrentLocation(context)?.let {
                                        driverLat = it.lat
                                        driverLng = it.lng
                                    }
                                }
                            } else {
                                gpsPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        onAccept = { order ->
                            if (presence != null) {
                                viewModel.acceptOrder(order, presence) { selectedTab = 1 }
                            }
                        },
                        onDecline = { viewModel.declineOrder(it.id) }
                    )

                    1 -> DriverActiveJobTab(
                        activeOrder = activeOrder,
                        proofCache = proofCache,
                        onRequestProof = { orderId, proofId -> viewModel.loadOrderProof(orderId, proofId) },
                        driverLat = driverLat,
                        driverLng = driverLng,
                        isLiveGpsOn = isLiveGpsOn,
                        isBusy = isBusy,
                        onToggleGps = {
                            if (context.hasLocationPermission()) {
                                isLiveGpsOn = !isLiveGpsOn
                            } else {
                                gpsPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        onAdvanceStatus = { order, next ->
                            viewModel.advanceStatus(order, next, driverLat, driverLng)
                        },
                        onSubmitWeighing = { order, liters, jerigen, oilCond, drvNotes, weighImg, locImg, oilImg ->
                            viewModel.submitWeighing(order, liters, jerigen, oilCond, drvNotes, weighImg, locImg, oilImg)
                        }
                    )

                    2 -> DriverHistoryTab(
                        completedOrders = completedOrders,
                        canLoadMore = assignedOrders.size >= assignedLimit,
                        onLoadMore = { viewModel.loadMoreAssignedOrders() }
                    )

                    3 -> DriverProfileTab(
                        profile = profile,
                        presence = presence,
                        isBusy = isBusy,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onSave = { name, phone, plate, type ->
                            viewModel.registerOrUpdateFleet(
                                profile = profile,
                                displayName = name,
                                phone = phone,
                                vehiclePlate = plate,
                                vehicleType = type,
                                available = presence?.driverAvailable ?: true,
                                lat = driverLat,
                                lng = driverLng
                            )
                        },
                        onSwitchToCustomer = { viewModel.switchRole(AppRole.CUSTOMER) },
                        onSignOut = onSignOut
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverOnboardingView(
    profile: UserProfile,
    isBusy: Boolean,
    onRegister: (String, String, String, String) -> Unit,
    onSwitchToCustomer: () -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var plate by remember { mutableStateOf(profile.vehiclePlate) }
    var vehicleType by remember { mutableStateOf(profile.vehicleType.ifBlank { VEHICLE_TYPES.first() }) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BumenCard {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalShipping, null, tint = BioGreen, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Aktivasi Armada Driver", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Lengkapi data kendaraan untuk mulai menerima order penjemputan.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Driver") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("No. Telepon / WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it.uppercase() },
                        label = { Text("Nomor Polisi Kendaraan") },
                        placeholder = { Text("B 1234 BBJ") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("driver_plate_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Text("Jenis Kendaraan", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VEHICLE_TYPES.forEach { t ->
                            FilterChip(
                                selected = vehicleType == t,
                                onClick = { vehicleType = t },
                                label = { Text(t) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BioGreen,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                    Button(
                        onClick = { onRegister(name, phone, plate.ifBlank { "B 0000 BBJ" }, vehicleType) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("activate_driver_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                    ) {
                        if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), PureWhite, strokeWidth = 2.dp)
                        else Text("Aktifkan & Mulai Terima Order", color = PureWhite)
                    }
                    OutlinedButton(
                        onClick = onSwitchToCustomer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Kembali ke Mode Pelanggan")
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverIncomingTab(
    presence: DriverPresence?,
    searchingOrders: List<PickupOrder>,
    driverLat: Double,
    driverLng: Double,
    isBusy: Boolean,
    onRecenterGps: () -> Unit,
    onAccept: (PickupOrder) -> Unit,
    onDecline: (PickupOrder) -> Unit
) {
    val mapPins = remember(searchingOrders, driverLat, driverLng) {
        buildList {
            add(MapPin("me_drv", "Posisi Anda", driverLat, driverLng, MapPin.PinType.DRIVER))
            searchingOrders.forEach { o ->
                add(MapPin(o.id, o.customerName, o.pickupLat, o.pickupLng, MapPin.PinType.ORDER_SEARCHING))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LivePickupMap(
                centerLat = driverLat,
                centerLng = driverLng,
                pins = mapPins,
                height = 200.dp,
                onRecenter = onRecenterGps
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Order Masuk (${searchingOrders.size})", style = MaterialTheme.typography.titleLarge)
                if (presence != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = OilGoldLight) {
                        Text(
                            "${presence.completedPickups} selesai",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                color = OilGoldDeep,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        if (searchingOrders.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Inbox,
                    title = "Belum ada order baru",
                    subtitle = "Pastikan status Anda ONLINE. Pesanan pelanggan akan langsung muncul di sini secara real-time."
                )
            }
        } else {
            items(searchingOrders, key = { it.id }) { order ->
                BumenCard(borderColor = OilGold) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                order.orderCode,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                formatRupiah(order.estimatedTotal),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    color = BioGreen
                                )
                            )
                        }
                        Text(order.customerName, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, null, tint = BioGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(order.pickupAddress, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "Est. ${order.estimatedJerigen} jerigen (${order.estimatedLiters} L) · ${order.scheduleLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        if (order.notes.isNotBlank()) {
                            Text(
                                "Catatan: ${order.notes}",
                                style = MaterialTheme.typography.bodySmall.copy(color = BrandNavy)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onDecline(order) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("decline_order_${order.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Lewati")
                            }
                            Button(
                                onClick = { onAccept(order) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1.6f)
                                    .height(48.dp)
                                    .testTag("accept_order_${order.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("TERIMA ORDER", color = PureWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverActiveJobTab(
    activeOrder: PickupOrder?,
    proofCache: Map<String, String>,
    onRequestProof: (orderId: String, proofId: String) -> Unit,
    driverLat: Double,
    driverLng: Double,
    isLiveGpsOn: Boolean,
    isBusy: Boolean,
    onToggleGps: () -> Unit,
    onAdvanceStatus: (PickupOrder, OrderStatus) -> Unit,
    onSubmitWeighing: (
        PickupOrder,
        Long,
        Long,
        com.example.data.OilCondition,
        String,
        String?,
        String?,
        String?
    ) -> Unit
) {
    if (activeOrder == null) {
        EmptyStateView(
            icon = Icons.Rounded.Navigation,
            title = "Tidak ada tugas aktif",
            subtitle = "Terima order penjemputan dari tab Order untuk memulai navigasi, penimbangan, dan unggah foto bukti."
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var actualLitersText by remember(activeOrder.id) {
        mutableStateOf((activeOrder.actualLiters ?: activeOrder.estimatedLiters).toString())
    }
    var actualJerigenText by remember(activeOrder.id) {
        mutableStateOf((activeOrder.actualJerigen ?: activeOrder.estimatedJerigen).toString())
    }
    var driverOilCondition by remember(activeOrder.id) {
        mutableStateOf(
            activeOrder.driverOilCondition?.let { com.example.data.OilCondition.fromRaw(it) } ?: activeOrder.oilCond
        )
    }
    var driverNotes by remember(activeOrder.id) { mutableStateOf(activeOrder.driverNotes.orEmpty()) }
    var weighBase64 by remember(activeOrder.id) {
        mutableStateOf(activeOrder.weighProofBase64 ?: proofCache["${activeOrder.id}_weigh"] ?: proofCache[activeOrder.id])
    }
    var locPhotoBase64 by remember(activeOrder.id) {
        mutableStateOf(proofCache["${activeOrder.id}_driver_location"])
    }
    var oilPhotoBase64 by remember(activeOrder.id) {
        mutableStateOf(proofCache["${activeOrder.id}_driver_oil"])
    }
    LaunchedEffect(activeOrder.id, activeOrder.hasWeighProof, activeOrder.hasDriverPhotos, proofCache) {
        val w = proofCache["${activeOrder.id}_weigh"] ?: proofCache[activeOrder.id]
        val l = proofCache["${activeOrder.id}_driver_location"]
        val o = proofCache["${activeOrder.id}_driver_oil"]
        if (!w.isNullOrBlank() && weighBase64.isNullOrBlank()) weighBase64 = w
        else if (activeOrder.hasWeighProof && w.isNullOrBlank()) onRequestProof(activeOrder.id, "weigh")
        if (!l.isNullOrBlank() && locPhotoBase64.isNullOrBlank()) locPhotoBase64 = l
        else if (activeOrder.hasDriverPhotos && l.isNullOrBlank()) onRequestProof(activeOrder.id, "driver_location")
        if (!o.isNullOrBlank() && oilPhotoBase64.isNullOrBlank()) oilPhotoBase64 = o
        else if (activeOrder.hasDriverPhotos && o.isNullOrBlank()) onRequestProof(activeOrder.id, "driver_oil")
    }
    var compressingSlot by remember { mutableStateOf<String?>(null) }

    fun handlePick(slot: String, uri: android.net.Uri?) {
        if (uri == null) return
        scope.launch {
            compressingSlot = slot
            val encoded = compressUriToBase64(context, uri)
            compressingSlot = null
            when (slot) {
                "weigh" -> weighBase64 = encoded
                "driver_location" -> locPhotoBase64 = encoded
                "driver_oil" -> oilPhotoBase64 = encoded
            }
        }
    }

    val weighPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handlePick("weigh", it) }
    val locPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handlePick("driver_location", it) }
    val oilPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handlePick("driver_oil", it) }

    val pins = remember(activeOrder, driverLat, driverLng) {
        listOf(
            MapPin("drv", "Anda", driverLat, driverLng, MapPin.PinType.DRIVER),
            MapPin("cust", activeOrder.customerName, activeOrder.pickupLat, activeOrder.pickupLng, MapPin.PinType.CUSTOMER)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LivePickupMap(
                centerLat = driverLat,
                centerLng = driverLng,
                pins = pins,
                routeFrom = driverLat to driverLng,
                routeTo = activeOrder.pickupLat to activeOrder.pickupLng,
                height = 220.dp,
                onRecenter = onToggleGps
            )
        }

        // GPS Broadcast Control
        item {
            BumenCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.GpsFixed,
                            null,
                            tint = if (isLiveGpsOn) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Siaran GPS Live", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (isLiveGpsOn) "Posisi Anda terkirim real-time ke pelanggan" else "Aktifkan agar pelanggan dapat melacak Anda",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                    Switch(
                        checked = isLiveGpsOn,
                        onCheckedChange = { onToggleGps() },
                        colors = SwitchDefaults.colors(checkedTrackColor = BioGreen)
                    )
                }
            }
        }

        // Order Info & Trip Action Button
        item {
            BumenCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeOrder.orderCode, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono))
                        StatusBadge(activeOrder.orderStatus)
                    }
                    DetailLine("Pelanggan", "${activeOrder.customerName} (${activeOrder.customerCategory.label})")
                    if (activeOrder.customerPhone.isNotBlank()) DetailLine("WhatsApp", activeOrder.customerPhone)
                    if (activeOrder.recipientName.isNotBlank()) DetailLine("Penerima", activeOrder.recipientName)
                    DetailLine("Alamat", activeOrder.pickupAddress)
                    if (activeOrder.locationLandmark.isNotBlank()) DetailLine("Patokan", activeOrder.locationLandmark)
                    DetailLine("Estimasi", "${activeOrder.estimatedJerigen} jerigen · ${activeOrder.estimatedLiters} L")
                    DetailLine("Kondisi Minyak", activeOrder.oilCond.label)
                    DetailLine("Kesiapan & Akses", "${activeOrder.readiness.label} · ${activeOrder.access.label}")
                    DetailLine("Jadwal", "${activeOrder.scheduleLabel} (${activeOrder.preferredTimeSlot})")
                    if (activeOrder.notes.isNotBlank()) DetailLine("Catatan", activeOrder.notes)

                    val nextTransition = when (activeOrder.orderStatus) {
                        OrderStatus.DRIVER_FOUND -> OrderStatus.EN_ROUTE to "MULAI MENUJU LOKASI"
                        OrderStatus.EN_ROUTE -> OrderStatus.ARRIVED to "SAYA SUDAH TIBA"
                        OrderStatus.ARRIVED -> OrderStatus.PICKING_UP to "MULAI PENJEMPUTAN"
                        else -> null
                    }
                    if (nextTransition != null) {
                        Button(
                            onClick = { onAdvanceStatus(activeOrder, nextTransition.first) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("driver_advance_status_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                        ) {
                            Text(nextTransition.second, color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Weighing & Photo Proof Submission Form
        if (activeOrder.orderStatus == OrderStatus.PICKING_UP || activeOrder.orderStatus == OrderStatus.WEIGHED) {
            item {
                val parsedLiters = actualLitersText.toLongOrNull() ?: 0L
                val parsedJerigen = actualJerigenText.toLongOrNull() ?: 0L
                val previewTotal = calculateActualPrice(
                    activeOrder.appliedPricePerLiter,
                    activeOrder.appliedPricePerJerigen,
                    activeOrder.unit,
                    parsedJerigen,
                    parsedLiters
                )

                BumenCard(borderColor = OilGold) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Scale, null, tint = OilGoldDeep)
                            Spacer(Modifier.width(8.dp))
                            Text("Input Hasil Penimbangan", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = actualJerigenText,
                                onValueChange = { actualJerigenText = it.filter(Char::isDigit) },
                                label = { Text("Jerigen Aktual") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("driver_actual_jerigen_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = actualLitersText,
                                onValueChange = { actualLitersText = it.filter(Char::isDigit) },
                                label = { Text("Liter Aktual") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("driver_actual_liters_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        Surface(shape = RoundedCornerShape(12.dp), color = BioGreenLight) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Total Aktual", style = MaterialTheme.typography.labelMedium.copy(color = BioGreen))
                                Text(
                                    formatRupiah(previewTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMono,
                                        color = BrandNavy
                                    )
                                )
                            }
                        }

                        if (!locPhotoBase64.isNullOrBlank()) {
                            Text("Foto Lokasi (Driver)", style = MaterialTheme.typography.labelSmall)
                            WeighProofImage(locPhotoBase64)
                        }
                        OutlinedButton(
                            onClick = { locPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = compressingSlot != "driver_location",
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("driver_pick_location_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (compressingSlot == "driver_location") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else {
                                Icon(Icons.Rounded.AddPhotoAlternate, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (locPhotoBase64.isNullOrBlank()) "1. Unggah Foto Lokasi *" else "Ganti Foto Lokasi")
                            }
                        }

                        if (!oilPhotoBase64.isNullOrBlank()) {
                            Text("Foto Kondisi Minyak (Driver)", style = MaterialTheme.typography.labelSmall)
                            WeighProofImage(oilPhotoBase64)
                        }
                        OutlinedButton(
                            onClick = { oilPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = compressingSlot != "driver_oil",
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("driver_pick_oil_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (compressingSlot == "driver_oil") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else {
                                Icon(Icons.Rounded.AddPhotoAlternate, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (oilPhotoBase64.isNullOrBlank()) "2. Unggah Foto Kondisi Minyak *" else "Ganti Foto Minyak")
                            }
                        }

                        if (!weighBase64.isNullOrBlank()) {
                            Text("Foto Timbangan (Driver)", style = MaterialTheme.typography.labelSmall)
                            WeighProofImage(weighBase64)
                        }
                        OutlinedButton(
                            onClick = { weighPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = compressingSlot != "weigh",
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("driver_pick_proof_photo_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (compressingSlot == "weigh") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else {
                                Icon(Icons.Rounded.AddPhotoAlternate, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (weighBase64.isNullOrBlank()) "3. Unggah Foto Timbangan *" else "Ganti Foto Timbangan")
                            }
                        }

                        Text("Kondisi Minyak Hasil Cek Lapangan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.data.OilCondition.entries.forEach { cond ->
                                FilterChip(
                                    selected = driverOilCondition == cond,
                                    onClick = { driverOilCondition = cond },
                                    label = { Text(cond.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = driverNotes,
                            onValueChange = { driverNotes = it },
                            label = { Text("Catatan Petugas / Pemeriksaan") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        val all3PhotosReady = !weighBase64.isNullOrBlank() && !locPhotoBase64.isNullOrBlank() && !oilPhotoBase64.isNullOrBlank()
                        if (!all3PhotosReady) {
                            Text(
                                "Wajib unggah 3 foto bukti (Lokasi, Kondisi Minyak, dan Timbangan) sebelum mengirim hasil ke pelanggan.",
                                style = MaterialTheme.typography.labelSmall.copy(color = StatusError)
                            )
                        }

                        Button(
                            onClick = {
                                onSubmitWeighing(
                                    activeOrder,
                                    parsedLiters,
                                    parsedJerigen,
                                    driverOilCondition,
                                    driverNotes,
                                    weighBase64,
                                    locPhotoBase64,
                                    oilPhotoBase64
                                )
                            },
                            enabled = !isBusy && (parsedLiters > 0 || parsedJerigen > 0) && all3PhotosReady,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("driver_submit_weigh_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                        ) {
                            Text(
                                text = if (activeOrder.orderStatus == OrderStatus.WEIGHED) "PERBARUI VERIFIKASI TIMBANGAN" else "KIRIM & MINTA PERSETUJUAN PELANGGAN",
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (activeOrder.orderStatus == OrderStatus.PAYMENT_PROCESSING) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = BioGreenLight) {
                    Text(
                        text = "Pelanggan sudah menyetujui timbangan! Menunggu verifikasi dan pencairan pembayaran oleh admin.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium.copy(color = BrandNavy)
                    )
                }
            }
        }

        item {
            BumenCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Progres Penjemputan", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OrderStatusStepper(activeOrder.orderStatus)
                }
            }
        }
    }
}

@Composable
private fun DriverHistoryTab(
    completedOrders: List<PickupOrder>,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit
) {
    val totalLiters = remember(completedOrders) { completedOrders.sumOf { it.actualLiters ?: it.estimatedLiters } }
    val totalValue = remember(completedOrders) { completedOrders.sumOf { it.actualTotal ?: it.estimatedTotal } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = BrandNavy
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Total Jemput", style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.78f)))
                        Text(
                            "${completedOrders.size} order",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, color = PureWhite)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = BioGreenLight
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Volume Terangkut", style = MaterialTheme.typography.labelSmall.copy(color = BioGreen))
                        Text(
                            "$totalLiters L",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, color = BrandNavy)
                        )
                    }
                }
            }
        }
        item {
            Text("Nilai Transaksi: ${formatRupiah(totalValue)}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono))
        }
        if (completedOrders.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.History,
                    title = "Belum ada riwayat selesai",
                    subtitle = "Penjemputan yang telah diverifikasi pembayarannya akan muncul di sini."
                )
            }
        } else {
            items(completedOrders, key = { it.id }) { order ->
                BumenCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.orderCode, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono))
                            StatusBadge(order.orderStatus)
                        }
                        Text(order.customerName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${order.actualLiters ?: order.estimatedLiters} L · ${formatRupiah(order.actualTotal ?: order.estimatedTotal)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono, color = BioGreen)
                        )
                        Text(formatTimestamp(order.updatedAt), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
            if (canLoadMore) {
                item(key = "load_more_driver_orders") {
                    OutlinedButton(
                        onClick = onLoadMore,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Muat Lebih Banyak")
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverProfileTab(
    profile: UserProfile,
    presence: DriverPresence?,
    isBusy: Boolean,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSave: (String, String, String, String) -> Unit,
    onSwitchToCustomer: () -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(profile.uid, profile.displayName) { mutableStateOf(profile.displayName) }
    var phone by remember(profile.uid, profile.phone) { mutableStateOf(profile.phone) }
    var plate by remember(profile.uid, profile.vehiclePlate) { mutableStateOf(presence?.vehiclePlate ?: profile.vehiclePlate) }
    var vehicleType by remember(profile.uid, profile.vehicleType) {
        mutableStateOf((presence?.vehicleType ?: profile.vehicleType).ifBlank { VEHICLE_TYPES.first() })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BumenCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DriverAvatar(profile.photoUrl, profile.displayName, size = 54.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                            Text(profile.email, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Driver") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No. WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = plate, onValueChange = { plate = it.uppercase() }, label = { Text("Nomor Kendaraan") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VEHICLE_TYPES.forEach { t ->
                            FilterChip(
                                selected = vehicleType == t,
                                onClick = { vehicleType = t },
                                label = { Text(t) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                    Button(
                        onClick = { onSave(name, phone, plate, vehicleType) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                    ) {
                        Text("Simpan Data Armada", color = PureWhite)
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
        item {
            OutlinedButton(onClick = onSwitchToCustomer, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.SwapHoriz, null)
                Spacer(Modifier.width(8.dp))
                Text("Beralih ke Mode Pelanggan")
            }
        }
        item {
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StatusError)) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = StatusError)
                Spacer(Modifier.width(8.dp))
                Text("Keluar Akun", color = StatusError)
            }
        }
    }
}
