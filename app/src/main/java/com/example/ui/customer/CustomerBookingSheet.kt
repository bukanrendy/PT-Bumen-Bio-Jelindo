package com.example.ui.customer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BOOKING_CONSENT_STATEMENT
import com.example.data.CustomerType
import com.example.data.DEFAULT_LAT
import com.example.data.DEFAULT_LNG
import com.example.data.FINAL_PRICE_DISCLAIMER
import com.example.data.GPS_DRIFT_THRESHOLD_KM
import com.example.data.LARGE_VOLUME_JERIGEN_THRESHOLD
import com.example.data.LARGE_VOLUME_LITERS_THRESHOLD
import com.example.data.OilCondition
import com.example.data.OilReadiness
import com.example.data.PAYOUT_DISCLAIMER
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.PricingUnit
import com.example.data.RiskLevel
import com.example.data.UserProfile
import com.example.data.VehicleAccess
import com.example.data.VerifiedBookingInput
import com.example.data.buildHPlus2WorkingDaySchedules
import com.example.data.calculateDistanceKm
import com.example.data.calculateEstimatedPrice
import com.example.data.compressUriToBase64
import com.example.data.evaluateOrderRisk
import com.example.data.fetchCurrentLocation
import com.example.data.formatRupiah
import com.example.data.hasLocationPermission
import com.example.data.isValidIndonesianPhone
import com.example.data.normalizeCustomerPhone
import com.example.data.reverseGeocodeAddress
import com.example.ui.components.EmeraldArrowPillButton
import com.example.ui.components.LivePickupMap
import com.example.ui.components.MapPin
import com.example.ui.components.RiskBadge
import com.example.ui.components.SoftEcoBadge
import com.example.ui.components.SoftStepperControl
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import kotlinx.coroutines.launch

val PAYOUT_PROVIDERS = listOf("Cash (Tunai)", "BCA", "BRI", "Mandiri", "BNI", "GoPay", "OVO", "DANA")
private val JERIGEN_SIZES = listOf(18L, 20L, 25L, 30L, 200L)
private val CONTAINER_TYPES = listOf("Jerigen Plastik", "Jerigen Tebal", "Drum Besar", "Tangki IBC")
val PICKUP_TIME_SLOTS = listOf("08.00 – 11.00 WIB", "11.00 – 14.00 WIB", "14.00 – 17.00 WIB")
private val STEP_LABELS = listOf("Identitas", "Minyak", "Lokasi", "Konfirmasi")

@Composable
fun CustomerBookingScreen(
    profile: UserProfile,
    pricing: PricingConfig,
    existingOrders: List<PickupOrder>,
    initialLat: Double,
    initialLng: Double,
    initialUnit: PricingUnit = PricingUnit.LITER,
    initialQty: Long? = null,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (VerifiedBookingInput) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    BackHandler { if (step > 0) step -= 1 else onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheduleOptions = remember { buildHPlus2WorkingDaySchedules(count = 5) }

    // Step 1: Identity & OTP
    var fullName by remember { mutableStateOf(profile.displayName) }
    var whatsapp by remember { mutableStateOf(profile.phone) }
    var customerType by remember { mutableStateOf(CustomerType.RUMAH_TANGGA) }
    var phoneOtpVerified by remember { mutableStateOf(false) }
    var otpVerificationId by remember { mutableStateOf<String?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var isSendingOtp by remember { mutableStateOf(false) }
    var waRefCode by remember { mutableStateOf<String?>(null) }
    var otpServiceUnavailable by remember { mutableStateOf(isPhoneAuthUnavailable()) }
    var otpStatusMessage by remember {
        mutableStateOf(if (isPhoneAuthUnavailable()) OTP_UNAVAILABLE_MESSAGE else null)
    }

    // Step 2: Oil details & mandatory photos
    val minJerigen = pricing.minJerigen.coerceAtLeast(5L)
    val minLiters = pricing.minLiters.coerceAtLeast(100L)
    var pricingUnit by remember { mutableStateOf(initialUnit) }
    var jerigenSize by remember { mutableLongStateOf(pricing.litersPerJerigen.coerceAtLeast(18L)) }
    var jerigenCount by remember {
        mutableLongStateOf(
            if (initialUnit == PricingUnit.JERIGEN && initialQty != null) initialQty.coerceAtLeast(minJerigen)
            else minJerigen
        )
    }
    var litersCount by remember {
        mutableLongStateOf(
            if (initialUnit == PricingUnit.LITER && initialQty != null) initialQty.coerceAtLeast(minLiters)
            else maxOf(minLiters, jerigenCount * jerigenSize)
        )
    }
    var containerType by remember { mutableStateOf(CONTAINER_TYPES.first()) }
    var oilCondition by remember { mutableStateOf(OilCondition.MURNI) }
    var isFiltered by remember { mutableStateOf(true) }
    var isMixedWithOther by remember { mutableStateOf(false) }
    var photoJerigen by remember { mutableStateOf<String?>(null) }
    var photoOilTransparent by remember { mutableStateOf<String?>(null) }
    var photoExtra by remember { mutableStateOf<String?>(null) }
    var compressingSlot by remember { mutableStateOf<String?>(null) }

    // Step 3: Location, GPS drift check, schedule, readiness & payout
    var gpsLat by remember { mutableDoubleStateOf(if (initialLat != 0.0) initialLat else DEFAULT_LAT) }
    var gpsLng by remember { mutableDoubleStateOf(if (initialLng != 0.0) initialLng else DEFAULT_LNG) }
    var hasLiveGpsFix by remember { mutableStateOf(false) }
    var pinLat by remember { mutableDoubleStateOf(if (initialLat != 0.0) initialLat else DEFAULT_LAT) }
    var pinLng by remember { mutableDoubleStateOf(if (initialLng != 0.0) initialLng else DEFAULT_LNG) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var address by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf(profile.displayName) }
    var photoLocationFront by remember { mutableStateOf<String?>(null) }
    var gpsDriftConfirmed by remember { mutableStateOf(false) }

    var selectedSchedule by remember { mutableStateOf(scheduleOptions.first().label) }
    var selectedTimeSlot by remember { mutableStateOf(PICKUP_TIME_SLOTS.first()) }
    var personAvailable by remember { mutableStateOf(true) }
    var vehicleAccess by remember { mutableStateOf(VehicleAccess.MOTOR_BOX) }
    var oilReadiness by remember { mutableStateOf(OilReadiness.READY) }
    var notes by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf(profile.bankName.takeIf { it.isNotBlank() } ?: PAYOUT_PROVIDERS.first()) }
    var accountNumber by remember { mutableStateOf(profile.bankAccount) }

    // Step 4: Consent & Errors
    var consentAccepted by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val isCash = selectedProvider.startsWith("Cash", ignoreCase = true)
    val isLargeVolume = litersCount >= LARGE_VOLUME_LITERS_THRESHOLD || jerigenCount >= LARGE_VOLUME_JERIGEN_THRESHOLD
    val gpsDriftKm = remember(hasLiveGpsFix, gpsLat, gpsLng, pinLat, pinLng) {
        if (hasLiveGpsFix) calculateDistanceKm(gpsLat, gpsLng, pinLat, pinLng) else 0.0
    }
    val hasSuspiciousDrift = hasLiveGpsFix && gpsDriftKm > GPS_DRIFT_THRESHOLD_KM

    val estimatedTotal = calculateEstimatedPrice(pricing, pricingUnit, jerigenCount, litersCount)

    // Live phone history detection
    val phoneNormalized = normalizeCustomerPhone(whatsapp)
    val historyWarnings = remember(phoneNormalized, existingOrders) {
        if (phoneNormalized.length < 10) emptyList()
        else buildList {
            val active = existingOrders.count { it.orderStatus.isActive && normalizeCustomerPhone(it.customerPhone) == phoneNormalized }
            val cancelled = existingOrders.count {
                (it.orderStatus == com.example.data.OrderStatus.CANCELLED || it.orderStatus == com.example.data.OrderStatus.REJECTED) &&
                    normalizeCustomerPhone(it.customerPhone) == phoneNormalized
            }
            if (active > 0) add("Nomor ini masih memiliki $active pesanan aktif. Pesanan baru akan melalui pemeriksaan admin.")
            if (cancelled >= 2) add("Riwayat pembatalan/penolakan terdeteksi ($cancelled kali). Pesanan akan ditinjau manual oleh admin.")
        }
    }

    val liveEvaluation = remember(
        whatsapp, phoneOtpVerified, address, litersCount, jerigenCount,
        gpsDriftKm, oilCondition, isMixedWithOther, oilReadiness, existingOrders
    ) {
        evaluateOrderRisk(
            whatsappNumber = whatsapp,
            phoneOtpVerified = phoneOtpVerified,
            pickupAddress = address,
            estimatedLiters = litersCount,
            estimatedJerigen = jerigenCount,
            gpsDriftKm = gpsDriftKm,
            oilCondition = oilCondition,
            isMixedWithOther = isMixedWithOther,
            oilReadiness = oilReadiness,
            customerOrders = existingOrders
        )
    }

    fun pickPhotoInto(slot: String, uri: android.net.Uri?) {
        if (uri == null) return
        scope.launch {
            compressingSlot = slot
            val encoded = compressUriToBase64(context, uri)
            compressingSlot = null
            if (encoded == null) {
                formError = "Foto terlalu besar atau gagal dibaca. Pilih foto lain."
                return@launch
            }
            formError = null
            when (slot) {
                "jerigen" -> photoJerigen = encoded
                "oil_transparent" -> photoOilTransparent = encoded
                "location_front" -> photoLocationFront = encoded
                "oil_extra" -> photoExtra = encoded
            }
        }
    }

    val jerigenPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pickPhotoInto("jerigen", it) }
    val oilPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pickPhotoInto("oil_transparent", it) }
    val locPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pickPhotoInto("location_front", it) }
    val extraPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pickPhotoInto("oil_extra", it) }

    fun triggerGpsFetch() {
        scope.launch {
            isFetchingGps = true
            gpsStatus = "Mengambil koordinat GPS..."
            val loc = fetchCurrentLocation(context)
            isFetchingGps = false
            if (loc != null) {
                gpsLat = loc.lat
                gpsLng = loc.lng
                pinLat = loc.lat
                pinLng = loc.lng
                hasLiveGpsFix = true
                gpsDriftConfirmed = false
                val resolved = reverseGeocodeAddress(context, loc.lat, loc.lng)
                if (!resolved.isNullOrBlank() && address.isBlank()) address = resolved
                gpsStatus = "Titik GPS otomatis aktif & terverifikasi"
            } else {
                gpsStatus = "GPS belum aktif — geser pin peta atau isi alamat lengkap"
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) triggerGpsFetch()
        else gpsStatus = "Izin lokasi ditolak. Isi alamat & patokan lengkap."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (step > 0) step -= 1 else onBack() },
                        modifier = Modifier.testTag("booking_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pesan Penjemputan Terverifikasi",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "Langkah ${step + 1}/4 · ${STEP_LABELS[step]}",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    SoftEcoBadge(
                        text = "${step + 1}/4",
                        bg = BioGreenLight,
                        fg = BioGreen,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
                BookingStepIndicatorBar(currentStep = step, labels = STEP_LABELS)
                Spacer(Modifier.height(6.dp))
            }
        }

        AnimatedContent(targetState = step, modifier = Modifier.weight(1f), label = "booking4Step") { s ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (s) {
                    0 -> {
                        BookingStepCard(
                            title = "1. Verifikasi Identitas Pelanggan",
                            subtitle = "Data wajib sesuai identitas untuk melindungi transaksi Anda dan PT Bumen Bio Jelindo."
                        ) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it; formError = null },
                                label = { Text("Nama Lengkap Sesuai Identitas *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("booking_fullname_input")
                            )

                            BookingOtpSection(
                                whatsapp = whatsapp,
                                isOtpVerified = phoneOtpVerified,
                                waRefCode = waRefCode,
                                verificationId = otpVerificationId,
                                otpCode = otpCode,
                                isSendingOtp = isSendingOtp,
                                isOtpServiceUnavailable = otpServiceUnavailable,
                                otpStatusMessage = otpStatusMessage,
                                onWhatsappChange = {
                                    whatsapp = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16)
                                    phoneOtpVerified = false
                                    otpVerificationId = null
                                    waRefCode = null
                                    if (!otpServiceUnavailable) {
                                        otpStatusMessage = null
                                    }
                                    formError = null
                                },
                                onOtpCodeChange = { otpCode = it },
                                onVerifyViaWhatsApp = {
                                    if (!isValidIndonesianPhone(whatsapp)) {
                                        otpStatusMessage = "Masukkan nomor WhatsApp Indonesia aktif (contoh: 081234567890)."
                                    } else {
                                        val ref = waRefCode ?: generateWhatsAppVerificationRef().also { waRefCode = it }
                                        val opened = launchWhatsAppVerificationRequest(
                                            context = context,
                                            adminWhatsapp = pricing.adminWhatsapp,
                                            customerName = fullName,
                                            customerWhatsapp = whatsapp,
                                            refCode = ref
                                        )
                                        otpStatusMessage = if (opened) {
                                            "WhatsApp dibuka dengan Kode Ref $ref. Kirim pesan tersebut agar admin memverifikasi nomor Anda. Anda dapat langsung melanjutkan pesanan."
                                        } else {
                                            "WhatsApp tidak ditemukan di perangkat ini. Kode Ref $ref tetap dicatat untuk verifikasi manual admin."
                                        }
                                    }
                                },
                                onSendOtp = {
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        otpStatusMessage = "Tidak dapat membuka verifikasi OTP di layar ini. Pesanan akan diverifikasi manual admin."
                                    } else {
                                        isSendingOtp = true
                                        otpStatusMessage = null
                                        sendPhoneOtp(
                                            activity = activity,
                                            rawWhatsapp = whatsapp,
                                            onCodeSent = { vId ->
                                                isSendingOtp = false
                                                otpVerificationId = vId
                                                otpStatusMessage = "Kode OTP SMS dikirim. Masukkan 6 digit kode di atas."
                                            },
                                            onAutoVerified = {
                                                isSendingOtp = false
                                                phoneOtpVerified = true
                                                otpStatusMessage = "Nomor WhatsApp otomatis terverifikasi!"
                                            },
                                            onError = { msg, unavailable ->
                                                isSendingOtp = false
                                                if (unavailable) {
                                                    otpServiceUnavailable = true
                                                }
                                                otpStatusMessage = msg
                                            }
                                        )
                                    }
                                },
                                onVerifyOtp = {
                                    val vId = otpVerificationId ?: return@BookingOtpSection
                                    verifyPhoneOtpCode(vId, otpCode) { ok, msg ->
                                        phoneOtpVerified = ok
                                        otpStatusMessage = msg
                                    }
                                }
                            )

                            historyWarnings.forEach { warn ->
                                BookingWarningBox(warn)
                            }

                            CustomerTypeSelector(selected = customerType, onSelect = { customerType = it })

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Security, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                                    Text(
                                        "Waktu pemesanan & perangkat Anda dicatat otomatis untuk keamanan anti-penipuan.",
                                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        BookingStepCard(
                            title = "2. Detail Minyak Jelantah",
                            subtitle = "Minimum penjemputan $minJerigen jerigen atau $minLiters liter."
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PricingUnit.entries.forEach { u ->
                                    val selected = pricingUnit == u
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { pricingUnit = u }
                                            .testTag("booking_unit_${u.raw}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) BioGreen else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (u == PricingUnit.LITER) "Hitung Liter (${formatRupiah(pricing.pricePerLiter)}/L)"
                                                else "Hitung Jerigen (${formatRupiah(pricing.pricePerJerigen)})",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Jumlah Jerigen", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("Min. $minJerigen jerigen", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                }
                                SoftStepperControl(
                                    valueText = jerigenCount.toString(),
                                    onDecrement = {
                                        val next = (jerigenCount - 1L).coerceAtLeast(minJerigen)
                                        jerigenCount = next
                                        litersCount = maxOf(minLiters, next * jerigenSize)
                                    },
                                    onIncrement = {
                                        val next = (jerigenCount + 1L).coerceAtMost(500L)
                                        jerigenCount = next
                                        litersCount = next * jerigenSize
                                    },
                                    minusTag = "booking_jerigen_minus",
                                    plusTag = "booking_jerigen_plus"
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Estimasi Liter", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("Min. $minLiters liter", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                }
                                SoftStepperControl(
                                    valueText = litersCount.toString(),
                                    onDecrement = {
                                        val next = (litersCount - 10L).coerceAtLeast(minLiters)
                                        litersCount = next
                                    },
                                    onIncrement = {
                                        val next = (litersCount + 10L).coerceAtMost(20_000L)
                                        litersCount = next
                                    },
                                    minusTag = "booking_liter_minus",
                                    plusTag = "booking_liter_plus"
                                )
                            }

                            Text("Ukuran Jerigen / Wadah (L)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JERIGEN_SIZES.forEach { sz ->
                                    FilterChip(
                                        selected = jerigenSize == sz,
                                        onClick = {
                                            jerigenSize = sz
                                            litersCount = maxOf(minLiters, jerigenCount * sz)
                                        },
                                        label = { Text(if (sz == 200L) "Drum 200L" else "${sz}L") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                    )
                                }
                            }

                            Text("Jenis Wadah", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CONTAINER_TYPES.forEach { type ->
                                    FilterChip(
                                        selected = containerType == type,
                                        onClick = { containerType = type },
                                        label = { Text(type) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                    )
                                }
                            }

                            BookingDivider()
                            OilConditionSelector(selected = oilCondition, onSelect = { oilCondition = it })
                            YesNoSwitchRow(
                                title = "Apakah minyak sudah disaring?",
                                subtitle = "Bebas ampas gorengan/sisa makanan kasar",
                                checked = isFiltered,
                                testTag = "booking_filtered_switch",
                                onCheckedChange = { isFiltered = it }
                            )
                            YesNoSwitchRow(
                                title = "Apakah minyak tercampur air atau bahan lain?",
                                subtitle = "Wajib jujur agar pemeriksaan lapangan lancar",
                                checked = isMixedWithOther,
                                testTag = "booking_mixed_switch",
                                onCheckedChange = { isMixedWithOther = it }
                            )
                        }

                        BookingStepCard(
                            title = "Bukti Foto Minyak (Min. 2 Foto Wajib)",
                            subtitle = "Diunggah aman tanpa akses galeri penuh."
                        ) {
                            BookingPhotoPickerCard(
                                title = "Foto 1 · Seluruh Jerigen / Wadah",
                                helper = "Pastikan seluruh jumlah jerigen terlihat jelas dalam 1 foto.",
                                base64Image = photoJerigen,
                                isRequired = true,
                                isCompressing = compressingSlot == "jerigen",
                                testTag = "pick_photo_jerigen",
                                onPickClick = { jerigenPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                            BookingPhotoPickerCard(
                                title = "Foto 2 · Kondisi Minyak (Wadah Transparan)",
                                helper = "Foto jarak dekat warna & kejernihan minyak dalam gelas/botol bening.",
                                base64Image = photoOilTransparent,
                                isRequired = true,
                                isCompressing = compressingSlot == "oil_transparent",
                                testTag = "pick_photo_oil_transparent",
                                onPickClick = { oilPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                            if (isLargeVolume) {
                                BookingWarningBox("Volume besar terdeteksi ($litersCount L / $jerigenCount jerigen). Sangat disarankan menambahkan foto sudut lain dan pesanan wajib diverifikasi admin.")
                            }
                            BookingPhotoPickerCard(
                                title = if (isLargeVolume) "Foto 3 · Tambahan Volume Besar" else "Foto 3 · Tambahan",
                                helper = "Foto tumpukan drum/gudang atau sudut tambahan.",
                                base64Image = photoExtra,
                                isRequired = false,
                                isCompressing = compressingSlot == "oil_extra",
                                testTag = "pick_photo_extra",
                                onPickClick = { extraPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                        }
                    }

                    2 -> {
                        BookingStepCard(
                            title = "3. Verifikasi Lokasi Penjemputan",
                            subtitle = "Pin lokasi GPS akurat membantu driver tiba lebih cepat & mencegah lokasi fiktif."
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pin Peta & GPS", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Surface(
                                    onClick = {
                                        if (context.hasLocationPermission()) triggerGpsFetch()
                                        else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = BioGreenLight,
                                    modifier = Modifier.testTag("booking_gps_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isFetchingGps) CircularProgressIndicator(Modifier.size(14.dp), BioGreen, strokeWidth = 2.dp)
                                        else Icon(Icons.Rounded.MyLocation, null, tint = BioGreen, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Ambil GPS", style = MaterialTheme.typography.labelSmall.copy(color = BioGreen, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            LivePickupMap(
                                centerLat = pinLat,
                                centerLng = pinLng,
                                pins = listOf(MapPin("me", "Pin Jemput", pinLat, pinLng, MapPin.PinType.CUSTOMER)),
                                height = 170.dp,
                                onRecenter = {
                                    if (context.hasLocationPermission()) triggerGpsFetch()
                                    else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                },
                                onMapClick = { tLat, tLng ->
                                    pinLat = tLat
                                    pinLng = tLng
                                    gpsDriftConfirmed = false
                                    scope.launch {
                                        reverseGeocodeAddress(context, tLat, tLng)?.let {
                                            if (it.isNotBlank()) address = it
                                        }
                                    }
                                }
                            )

                            if (!gpsStatus.isNullOrBlank()) {
                                Text(gpsStatus.orEmpty(), style = MaterialTheme.typography.labelSmall.copy(color = BioGreen))
                            }

                            if (hasSuspiciousDrift) {
                                BookingWarningBox("Pin lokasi berbeda %.1f km dari titik GPS otomatis Anda.".format(gpsDriftKm))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { gpsDriftConfirmed = !gpsDriftConfirmed }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = gpsDriftConfirmed,
                                        onCheckedChange = { gpsDriftConfirmed = it },
                                        colors = CheckboxDefaults.colors(checkedColor = BioGreen),
                                        modifier = Modifier.testTag("booking_gps_drift_confirm")
                                    )
                                    Text(
                                        "Saya memastikan pin berbeda dari posisi saya saat ini karena penjemputan dilakukan di lokasi tersebut.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it; formError = null },
                                label = { Text("Alamat Lengkap Penjemputan *") },
                                placeholder = { Text("Jalan, Nomor, RT/RW, Kel/Kec, Kota") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("booking_address_input")
                            )
                            OutlinedTextField(
                                value = landmark,
                                onValueChange = { landmark = it; formError = null },
                                label = { Text("Patokan Lokasi *") },
                                placeholder = { Text("Contoh: Depan Masjid Al-Ikhlas, pagar hitam") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("booking_landmark_input")
                            )
                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = { recipientName = it; formError = null },
                                label = { Text("Nama Penerima di Lokasi *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("booking_recipient_input")
                            )

                            BookingPhotoPickerCard(
                                title = "Foto Depan Lokasi / Tempat Penjemputan",
                                helper = "Membantu driver mengenali rumah, ruko, atau gudang Anda.",
                                base64Image = photoLocationFront,
                                isRequired = true,
                                isCompressing = compressingSlot == "location_front",
                                testTag = "pick_photo_location_front",
                                onPickClick = { locPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                        }

                        BookingStepCard(
                            title = "4. Jadwal & Kesiapan Penjemputan"
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pilih Tanggal (Otomatis H+2 Hari Kerja)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                scheduleOptions.forEach { opt ->
                                    val selected = selectedSchedule == opt.label
                                    Surface(
                                        modifier = Modifier
                                            .width(188.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedSchedule = opt.label },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) BioGreen else MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                null,
                                                tint = if (selected) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(opt.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }

                            Text("Jam yang Diinginkan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PICKUP_TIME_SLOTS.forEach { slot ->
                                    FilterChip(
                                        selected = selectedTimeSlot == slot,
                                        onClick = { selectedTimeSlot = slot },
                                        label = { Text(slot) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                    )
                                }
                            }

                            YesNoSwitchRow(
                                title = "Ada orang di lokasi saat penjemputan?",
                                checked = personAvailable,
                                testTag = "booking_person_available_switch",
                                onCheckedChange = { personAvailable = it }
                            )

                            Text("Akses Kendaraan ke Lokasi", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VehicleAccess.entries.forEach { va ->
                                    FilterChip(
                                        selected = vehicleAccess == va,
                                        onClick = { vehicleAccess = va },
                                        label = { Text(va.label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                    )
                                }
                            }

                            Text("Apakah minyak sudah siap saat driver tiba? *", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OilReadiness.entries.forEach { r ->
                                    val selected = oilReadiness == r
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { oilReadiness = r }
                                            .testTag("oil_readiness_${r.raw}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) BioGreen else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                r.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Catatan Tambahan (Opsional)") },
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        BookingStepCard(title = "Metode Pencairan Dana") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cash / Rekening Bank / E-Wallet", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PAYOUT_PROVIDERS.forEach { p ->
                                    FilterChip(
                                        selected = selectedProvider == p,
                                        onClick = { selectedProvider = p; formError = null },
                                        label = { Text(p) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                    )
                                }
                            }
                            if (!isCash) {
                                OutlinedTextField(
                                    value = accountNumber,
                                    onValueChange = { accountNumber = it; formError = null },
                                    label = { Text("Nomor Rekening / No. HP E-Wallet *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("booking_account_input")
                                )
                            }
                            BookingWarningBox(PAYOUT_DISCLAIMER)
                        }
                    }

                    3 -> {
                        BookingStepCard(
                            title = "5. Ringkasan & Estimasi Harga",
                            subtitle = "Periksa kembali seluruh data sebelum mengirim pesanan."
                        ) {
                            BookingSummaryLine("Identitas", "${fullName.trim()} (${customerType.label})")
                            BookingSummaryLine(
                                "No. WhatsApp",
                                "$whatsapp ${if (phoneOtpVerified) "✓ OTP" else "(Verifikasi manual)"}"
                            )
                            BookingSummaryLine("Lokasi", address.trim())
                            BookingSummaryLine("Patokan / Penerima", "${landmark.trim()} · ${recipientName.trim()}")
                            BookingSummaryLine("Jumlah & Wadah", "$jerigenCount jerigen (${jerigenSize}L) · $containerType", mono = true)
                            BookingSummaryLine("Estimasi Volume", "$litersCount liter", mono = true)
                            BookingSummaryLine("Kondisi Minyak", "${oilCondition.label} · ${if (isFiltered) "Disaring" else "Belum disaring"}")
                            BookingSummaryLine("Jadwal", "$selectedSchedule ($selectedTimeSlot)")
                            BookingSummaryLine("Kesiapan & Akses", "${oilReadiness.label} · ${vehicleAccess.label}")
                            BookingSummaryLine("Metode Pembayaran", if (isCash) "Cash (Tunai)" else "$selectedProvider · ${accountNumber.trim()}")
                            BookingDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Estimasi Pembayaran", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    formatRupiah(estimatedTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMono,
                                        color = BioGreen,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                            BookingWarningBox(FINAL_PRICE_DISCLAIMER)
                        }

                        // Live Anti-Fraud Risk Preview
                        BookingStepCard(
                            title = "Status Pemeriksaan Keamanan",
                            subtitle = liveEvaluation.riskLevel.description
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Tingkat Risiko", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                RiskBadge(level = liveEvaluation.riskLevel, score = liveEvaluation.score)
                            }
                            if (liveEvaluation.requiresAdminReview) {
                                Surface(shape = RoundedCornerShape(12.dp), color = OilGoldLight) {
                                    Text(
                                        text = "Driver baru dikirim setelah pesanan disetujui oleh admin PT Bumen Bio Jelindo.",
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep, fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                            if (liveEvaluation.reasons.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    liveEvaluation.reasons.forEach { reason ->
                                        Text(
                                            "• $reason",
                                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                    }
                                }
                            }
                        }

                        BookingStepCard(title = "6. Persetujuan Pelanggan") {
                            BookingConsentCheckbox(
                                statement = BOOKING_CONSENT_STATEMENT,
                                checked = consentAccepted,
                                testTag = "booking_consent_checkbox",
                                onCheckedChange = { consentAccepted = it; formError = null }
                            )
                            Text(
                                "Saya juga menyetujui bahwa harga akhir mengikuti hasil penimbangan aktual dan pemeriksaan kualitas oleh petugas.",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                }

                if (formError != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = StatusErrorBg) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = StatusError, modifier = Modifier.size(18.dp))
                            Text(formError.orEmpty(), style = MaterialTheme.typography.bodySmall.copy(color = StatusError))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // Bottom CTA
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .widthIn(max = 620.dp)
            ) {
                if (step < 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estimasi (${litersCount}L · ${jerigenCount} jrg)", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        Text(formatRupiah(estimatedTotal), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, color = BioGreen, fontWeight = FontWeight.Bold))
                    }
                }
                EmeraldArrowPillButton(
                    text = when (step) {
                        0 -> "Lanjut Detail Minyak"
                        1 -> "Lanjut Lokasi & Jadwal"
                        2 -> "Lihat Ringkasan"
                        else -> "Kirim Pesanan Terverifikasi"
                    },
                    fillWidth = true,
                    isBusy = isBusy,
                    modifier = Modifier.testTag(if (step < 3) "booking_next_step_button" else "confirm_booking_button"),
                    onClick = {
                        when (step) {
                            0 -> when {
                                fullName.trim().length < 3 -> formError = "Nama lengkap sesuai identitas minimal 3 karakter."
                                !isValidIndonesianPhone(whatsapp) -> formError = "Masukkan nomor WhatsApp Indonesia aktif (contoh: 081234567890)."
                                else -> { formError = null; step = 1 }
                            }
                            1 -> when {
                                jerigenCount < minJerigen && litersCount < minLiters ->
                                    formError = "Minimum penjemputan $minJerigen jerigen atau $minLiters liter."
                                photoJerigen.isNullOrBlank() -> formError = "Wajib unggah Foto 1: seluruh jerigen/wadah."
                                photoOilTransparent.isNullOrBlank() -> formError = "Wajib unggah Foto 2: kondisi minyak dalam wadah transparan."
                                else -> { formError = null; step = 2 }
                            }
                            2 -> when {
                                address.trim().length < 8 -> formError = "Alamat lengkap minimal 8 karakter."
                                landmark.trim().length < 3 -> formError = "Patokan lokasi wajib diisi."
                                recipientName.trim().length < 2 -> formError = "Nama penerima di lokasi wajib diisi."
                                photoLocationFront.isNullOrBlank() -> formError = "Wajib unggah foto depan lokasi penjemputan."
                                hasSuspiciousDrift && !gpsDriftConfirmed -> formError = "Konfirmasikan perbedaan pin lokasi dengan titik GPS otomatis."
                                !isCash && accountNumber.trim().length < 5 -> formError = "Nomor rekening / e-wallet tidak valid."
                                else -> { formError = null; step = 3 }
                            }
                            else -> when {
                                !consentAccepted -> formError = "Centang pernyataan kebenaran data dan persetujuan penimbangan aktual terlebih dahulu."
                                else -> {
                                    formError = null
                                    val payout = if (isCash) "Cash (Tunai)" else "$selectedProvider · ${accountNumber.trim()}"
                                    val mergedNotes = buildString {
                                        if (waRefCode != null && !phoneOtpVerified) {
                                            append("[Ref WA: $waRefCode]")
                                        }
                                        val cleanNotes = notes.trim()
                                        if (cleanNotes.isNotEmpty()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(cleanNotes)
                                        }
                                    }
                                    onSubmit(
                                        VerifiedBookingInput(
                                            fullName = fullName.trim(),
                                            whatsappNumber = whatsapp.trim(),
                                            phoneOtpVerified = phoneOtpVerified,
                                            customerType = customerType,
                                            pickupAddress = address.trim(),
                                            pickupLat = pinLat,
                                            pickupLng = pinLng,
                                            locationLandmark = landmark.trim(),
                                            recipientName = recipientName.trim(),
                                            gpsDriftKm = gpsDriftKm,
                                            gpsDriftConfirmed = gpsDriftConfirmed,
                                            estimatedLiters = litersCount,
                                            estimatedJerigen = jerigenCount,
                                            jerigenSizeLiters = jerigenSize,
                                            containerType = containerType,
                                            oilCondition = oilCondition,
                                            isFiltered = isFiltered,
                                            isMixedWithOther = isMixedWithOther,
                                            pricingUnit = pricingUnit,
                                            scheduleLabel = selectedSchedule,
                                            preferredTimeSlot = selectedTimeSlot,
                                            personAvailable = personAvailable,
                                            vehicleAccess = vehicleAccess,
                                            oilReadiness = oilReadiness,
                                            notes = mergedNotes,
                                            payoutMethod = payout,
                                            consentAccepted = consentAccepted,
                                            photoJerigenBase64 = photoJerigen.orEmpty(),
                                            photoOilTransparentBase64 = photoOilTransparent.orEmpty(),
                                            photoLocationFrontBase64 = photoLocationFront.orEmpty(),
                                            photoExtraBase64 = photoExtra
                                        )
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}
