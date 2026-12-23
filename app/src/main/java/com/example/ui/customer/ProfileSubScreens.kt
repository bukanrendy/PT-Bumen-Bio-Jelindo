package com.example.ui.customer

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AddressCategory
import com.example.data.DEFAULT_LAT
import com.example.data.DEFAULT_LNG
import com.example.data.PricingConfig
import com.example.data.SavedAddress
import com.example.data.SupportReport
import com.example.data.UserProfile
import com.example.data.fetchCurrentLocation
import com.example.data.hasLocationPermission
import com.example.data.isValidIndonesianPhone
import com.example.data.reverseGeocodeAddress
import com.example.ui.components.LivePickupMap
import com.example.ui.components.MapPin
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandNavyDeep
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ProfileSubPage {
    NONE,
    EDIT_PROFILE,
    BANK_SETTINGS,
    SAVED_ADDRESSES,
    SECURITY,
    APP_SETTINGS,
    HELP_SUPPORT
}

@Composable
private fun ProfileSubScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    floatingAction: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = { floatingAction?.invoke() },
        content = content
    )
}

/** 1. Edit Profile / Informasi Pribadi / Foto Profil */
@Composable
fun EditProfileSubScreen(
    profile: UserProfile,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (name: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ProfileSubScaffold(
        title = "Informasi Pribadi",
        subtitle = "ID: BBJ-${profile.uid.take(6).uppercase()}",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DriverAvatar(photoUrl = profile.photoUrl, name = name, size = 84.dp)
                    Text(
                        "Foto profil disinkronkan dari akun Google Anda.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("Nama Lengkap Sesuai Identitas *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_name")
            )
            OutlinedTextField(
                value = profile.email,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text("Email Terdaftar (Tidak dapat diubah)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(16); errorMsg = null },
                label = { Text("Nomor WhatsApp Aktif *") },
                placeholder = { Text("Contoh: 081234567890") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone")
            )

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = StatusError, style = MaterialTheme.typography.labelSmall)
            }

            Button(
                onClick = {
                    when {
                        name.trim().length < 3 -> errorMsg = "Nama lengkap minimal 3 karakter."
                        phone.isNotBlank() && !isValidIndonesianPhone(phone) -> errorMsg = "Nomor WhatsApp Indonesia tidak valid."
                        else -> onSave(name.trim(), phone.trim())
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_customer_profile_button")
            ) {
                Text("Simpan Perubahan Profil", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 2. Bank & E-Wallet Management (with masked display & security confirmation) */
@Composable
fun BankAccountSubScreen(
    profile: UserProfile,
    pricing: PricingConfig,
    isBusy: Boolean,
    initialEwalletMode: Boolean,
    onBack: () -> Unit,
    onSaveBank: (bankName: String, accountNumber: String) -> Unit
) {
    val context = LocalContext.current
    val bankOptions = remember {
        if (initialEwalletMode) listOf("GoPay", "OVO", "DANA", "BCA", "BRI", "Mandiri", "BNI")
        else listOf("BCA", "BRI", "Mandiri", "BNI", "GoPay", "OVO", "DANA")
    }
    var holderName by remember { mutableStateOf(profile.displayName) }
    var selectedBank by remember {
        mutableStateOf(
            profile.bankName.takeIf { it in bankOptions } ?: bankOptions.first()
        )
    }
    var accountNumber by remember { mutableStateOf(profile.bankAccount) }
    var confirmed by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var waRef by remember { mutableStateOf<String?>(null) }

    ProfileSubScaffold(
        title = if (initialEwalletMode) "E-Wallet" else "Rekening Bank & E-Wallet",
        subtitle = "Data terlindungi & disamarkan di tampilan utama",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (profile.bankAccount.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BrandNavyDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Rekening Aktif Saat Ini", style = MaterialTheme.typography.labelSmall.copy(color = BrandGreen))
                        Text(
                            "${profile.bankName.ifBlank { "Bank" }} · ${maskAccountNumber(profile.bankAccount)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            "Atas nama: ${profile.displayName}",
                            style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.8f))
                        )
                    }
                }
            }

            Text("Pilih Bank / E-Wallet", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bankOptions.forEach { bank ->
                    FilterChip(
                        selected = selectedBank == bank,
                        onClick = { selectedBank = bank; errorMsg = null },
                        label = { Text(bank) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BioGreen,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            OutlinedTextField(
                value = holderName,
                onValueChange = { holderName = it; errorMsg = null },
                label = { Text("Nama Pemilik Rekening *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = accountNumber,
                onValueChange = { accountNumber = it.filter(Char::isDigit).take(24); errorMsg = null },
                label = { Text("Nomor Rekening / E-Wallet *") },
                leadingIcon = { Icon(Icons.Rounded.AccountBalance, null, tint = BioGreen) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("bank_account_input")
            )

            // Honest WhatsApp verification option when changing payout account
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BioGreenLight.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, BioGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Verifikasi Keamanan via WhatsApp (Disarankan)",
                        style = MaterialTheme.typography.labelMedium.copy(color = BioGreen, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Kirim konfirmasi perubahan rekening ke admin agar pencairan dana lebih aman.",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    OutlinedButton(
                        onClick = {
                            val ref = waRef ?: generateWhatsAppVerificationRef().also { waRef = it }
                            launchWhatsAppVerificationRequest(
                                context = context,
                                adminWhatsapp = pricing.adminWhatsapp,
                                customerName = holderName,
                                customerWhatsapp = profile.phone.ifBlank { "-" },
                                refCode = "$ref (Ubah Rekening $selectedBank)"
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BioGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Chat, null, tint = BioGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (waRef == null) "Konfirmasi via WhatsApp" else "Ref: $waRef (Buka Ulang)",
                            color = BioGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { confirmed = !confirmed }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = confirmed,
                    onCheckedChange = { confirmed = it },
                    colors = CheckboxDefaults.colors(checkedColor = BioGreen)
                )
                Text(
                    "Saya memastikan nama pemilik dan nomor rekening di atas benar milik saya.",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
                )
            }

            if (errorMsg != null) {
                Surface(shape = RoundedCornerShape(10.dp), color = StatusErrorBg, modifier = Modifier.fillMaxWidth()) {
                    Text(errorMsg.orEmpty(), color = StatusError, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.labelSmall)
                }
            }

            Button(
                onClick = {
                    when {
                        holderName.trim().length < 3 -> errorMsg = "Nama pemilik rekening minimal 3 karakter."
                        accountNumber.trim().length < 6 -> errorMsg = "Nomor rekening / e-wallet minimal 6 digit."
                        !confirmed -> errorMsg = "Centang konfirmasi keamanan terlebih dahulu."
                        else -> onSaveBank(selectedBank, accountNumber.trim())
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_bank_button")
            ) {
                Text("Simpan Rekening Aman", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 3. Saved Pickup Addresses CRUD with Google Maps Pin */
@Composable
fun SavedAddressesSubScreen(
    addresses: List<SavedAddress>,
    customerLat: Double,
    customerLng: Double,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveAddress: (SavedAddress) -> Unit,
    onDeleteAddress: (String) -> Unit
) {
    var editingAddress by remember { mutableStateOf<SavedAddress?>(null) }
    var showForm by remember { mutableStateOf(false) }

    if (showForm) {
        AddressEditorForm(
            existing = editingAddress,
            defaultLat = customerLat,
            defaultLng = customerLng,
            isBusy = isBusy,
            onBack = { showForm = false; editingAddress = null },
            onSave = { saved ->
                onSaveAddress(saved)
                showForm = false
                editingAddress = null
            }
        )
        return
    }

    ProfileSubScaffold(
        title = "Alamat Penjemputan",
        subtitle = "Tersimpan aman & terhubung dengan Google Maps",
        onBack = onBack,
        floatingAction = {
            Button(
                onClick = { editingAddress = null; showForm = true },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                modifier = Modifier.height(50.dp).testTag("add_address_button")
            ) {
                Icon(Icons.Rounded.Add, null, tint = PureWhite)
                Spacer(Modifier.width(6.dp))
                Text("Tambah Alamat", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    ) { padding ->
        if (addresses.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = BioGreen, modifier = Modifier.size(48.dp))
                    Text("Belum Ada Alamat Tersimpan", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "Simpan rumah, toko, restoran, atau gudang agar pemesanan lebih cepat.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(addresses, key = { it.id }) { addr ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (addr.isPrimary) 1.5.dp else 1.dp,
                            color = if (addr.isPrimary) BioGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(addr.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                    Surface(shape = RoundedCornerShape(999.dp), color = BioGreenLight) {
                                        Text(
                                            addr.categoryEnum.label,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(color = BioGreen, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    if (addr.isPrimary) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = BrandNavyDeep) {
                                            Text(
                                                "Utama",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingAddress = addr; showForm = true }) {
                                        Icon(Icons.Rounded.Edit, "Edit", tint = BioGreen)
                                    }
                                    IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = StatusError)
                                    }
                                }
                            }
                            Text(addr.fullAddress, style = MaterialTheme.typography.bodySmall)
                            if (addr.landmark.isNotBlank()) {
                                Text(
                                    "Patokan: ${addr.landmark}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressEditorForm(
    existing: SavedAddress?,
    defaultLat: Double,
    defaultLng: Double,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (SavedAddress) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var label by remember { mutableStateOf(existing?.label.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryEnum ?: AddressCategory.RUMAH) }
    var fullAddress by remember { mutableStateOf(existing?.fullAddress.orEmpty()) }
    var landmark by remember { mutableStateOf(existing?.landmark.orEmpty()) }
    var recipient by remember { mutableStateOf(existing?.recipientName.orEmpty()) }
    var lat by remember { mutableDoubleStateOf(existing?.lat?.takeIf { it != 0.0 } ?: defaultLat.takeIf { it != 0.0 } ?: DEFAULT_LAT) }
    var lng by remember { mutableDoubleStateOf(existing?.lng?.takeIf { it != 0.0 } ?: defaultLng.takeIf { it != 0.0 } ?: DEFAULT_LNG) }
    var isPrimary by remember { mutableStateOf(existing?.isPrimary ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ProfileSubScaffold(
        title = if (existing == null) "Tambah Alamat Baru" else "Edit Alamat",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AddressCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat; if (label.isBlank()) label = cat.label },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BioGreen,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it; errorMsg = null },
                label = { Text("Label Alamat (contoh: Rumah Utama) *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fullAddress,
                onValueChange = { fullAddress = it; errorMsg = null },
                label = { Text("Alamat Lengkap *") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it },
                label = { Text("Patokan Lokasi") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = recipient,
                onValueChange = { recipient = it },
                label = { Text("Nama Penerima di Lokasi") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LivePickupMap(
                centerLat = lat,
                centerLng = lng,
                pins = listOf(
                    MapPin(
                        id = "addr",
                        label = label.ifBlank { "Titik Jemput" },
                        lat = lat,
                        lng = lng,
                        type = MapPin.PinType.CUSTOMER
                    )
                ),
                height = 170.dp,
                onMapClick = { newLat, newLng ->
                    lat = newLat
                    lng = newLng
                    scope.launch {
                        reverseGeocodeAddress(context, newLat, newLng)?.let {
                            if (fullAddress.isBlank()) fullAddress = it
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            )

            OutlinedButton(
                onClick = {
                    if (context.hasLocationPermission()) {
                        scope.launch {
                            fetchCurrentLocation(context)?.let { fix ->
                                lat = fix.lat
                                lng = fix.lng
                                reverseGeocodeAddress(context, fix.lat, fix.lng)?.let { fullAddress = it }
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.MyLocation, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gunakan Titik GPS Saat Ini", color = BioGreen, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jadikan Alamat Utama", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Switch(
                    checked = isPrimary,
                    onCheckedChange = { isPrimary = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = BioGreen)
                )
            }

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), color = StatusError, style = MaterialTheme.typography.labelSmall)
            }

            Button(
                onClick = {
                    when {
                        label.trim().isEmpty() -> errorMsg = "Label alamat wajib diisi."
                        fullAddress.trim().length < 5 -> errorMsg = "Alamat lengkap minimal 5 karakter."
                        else -> onSave(
                            SavedAddress(
                                id = existing?.id.orEmpty(),
                                label = label.trim(),
                                category = category.raw,
                                fullAddress = fullAddress.trim(),
                                landmark = landmark.trim(),
                                recipientName = recipient.trim(),
                                lat = lat,
                                lng = lng,
                                isPrimary = isPrimary
                            )
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Simpan Alamat", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 4. Keamanan Akun (Real FirebaseAuth timestamps, real device info, WA status, password info) */
@Composable
fun AccountSecuritySubScreen(
    profile: UserProfile,
    pricing: PricingConfig,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val authUser = remember { FirebaseAuth.getInstance().currentUser }
    val providers = remember(authUser) { authUser?.providerData?.map { it.providerId }.orEmpty() }
    val isGoogleOnly = providers.contains("google.com") && !providers.contains("password")
    val lastSignIn = remember(authUser) {
        val ts = authUser?.metadata?.lastSignInTimestamp ?: 0L
        if (ts > 0L) SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(ts)) else "Baru saja"
    }
    val deviceText = remember { "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})" }
    var showConfirmLogout by remember { mutableStateOf(false) }
    var passwordInfoMsg by remember { mutableStateOf<String?>(null) }

    if (showConfirmLogout) {
        AlertDialog(
            onDismissRequest = { showConfirmLogout = false },
            title = { Text("Keluar dari Akun?") },
            text = { Text("Sesi pada perangkat ini akan diakhiri. Anda dapat masuk kembali kapan saja dengan akun Google Anda.") },
            confirmButton = {
                Button(
                    onClick = { showConfirmLogout = false; onSignOut() },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) { Text("Keluar", color = PureWhite) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmLogout = false }) { Text("Batal") }
            }
        )
    }

    ProfileSubScaffold(
        title = "Keamanan Akun",
        subtitle = "Pantau verifikasi, perangkat & riwayat login",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SecurityCard(icon = Icons.Rounded.VerifiedUser, title = "Status Verifikasi WhatsApp") {
                Text(
                    text = if (profile.phone.isNotBlank()) "Nomor terdaftar: ${profile.phone}" else "Nomor WhatsApp belum ditambahkan.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = {
                        val ref = generateWhatsAppVerificationRef()
                        launchWhatsAppVerificationRequest(
                            context = context,
                            adminWhatsapp = pricing.adminWhatsapp,
                            customerName = profile.displayName,
                            customerWhatsapp = profile.phone.ifBlank { "-" },
                            refCode = ref
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BioGreen),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Chat, null, tint = BioGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verifikasi Nomor via WhatsApp", color = BioGreen, fontWeight = FontWeight.Bold)
                }
            }

            SecurityCard(icon = Icons.Rounded.Lock, title = "Ubah Password") {
                Text(
                    text = if (isGoogleOnly) {
                        "Akun ini masuk menggunakan Google Sign-In. Keamanan dan kata sandi dikelola langsung oleh Akun Google Anda."
                    } else {
                        "Kami dapat mengirim tautan reset password aman ke email terdaftar Anda."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedButton(
                    onClick = {
                        if (isGoogleOnly) {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security")))
                            } catch (_: Exception) {
                                passwordInfoMsg = "Buka Pengaturan Google > Keamanan untuk mengganti kata sandi."
                            }
                        } else {
                            val email = authUser?.email.orEmpty()
                            if (email.isNotBlank()) {
                                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                                    .addOnSuccessListener { passwordInfoMsg = "Tautan reset password dikirim ke $email." }
                                    .addOnFailureListener { passwordInfoMsg = "Gagal mengirim tautan reset password." }
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (isGoogleOnly) "Buka Keamanan Akun Google" else "Kirim Reset Password", fontWeight = FontWeight.Bold)
                }
                if (passwordInfoMsg != null) {
                    Text(passwordInfoMsg.orEmpty(), style = MaterialTheme.typography.labelSmall.copy(color = BioGreen))
                }
            }

            SecurityCard(icon = Icons.Rounded.Devices, title = "Perangkat & Riwayat Login") {
                DetailLine("Perangkat Aktif", deviceText)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                DetailLine("Login Terakhir", lastSignIn)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                DetailLine("Metode Masuk", if (isGoogleOnly) "Google Sign-In" else providers.joinToString())
            }

            OutlinedButton(
                onClick = { showConfirmLogout = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusError),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = StatusError)
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Perangkat Ini", color = StatusError, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 5. App Settings (Notifikasi, Bahasa, Privasi Akun, Dark Mode) — DataStore persisted */
@Composable
fun AppSettingsSubScreen(
    isDarkTheme: Boolean,
    orderNotifEnabled: Boolean,
    promoNotifEnabled: Boolean,
    languageCode: String,
    onBack: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleOrderNotif: (Boolean) -> Unit,
    onTogglePromoNotif: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    ProfileSubScaffold(
        title = "Pengaturan Aplikasi",
        subtitle = "Preferensi tampilan, notifikasi & bahasa",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecurityCard(icon = Icons.Rounded.Security, title = "Preferensi") {
                SettingsSwitchRow("Tampilan Gelap", "Gunakan tema hijau gelap yang nyaman di mata", isDarkTheme, onToggleDarkTheme)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsSwitchRow("Notifikasi Pesanan", "Info status driver, timbang & pembayaran", orderNotifEnabled, onToggleOrderNotif)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsSwitchRow("Notifikasi Promo & Coin", "Info harga baru & bonus koin", promoNotifEnabled, onTogglePromoNotif)
            }

            SecurityCard(icon = Icons.Rounded.CheckCircle, title = "Bahasa") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = languageCode == "id",
                        onClick = { onChangeLanguage("id") },
                        label = { Text("Bahasa Indonesia") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                    )
                    FilterChip(
                        selected = languageCode == "en",
                        onClick = { onChangeLanguage("en") },
                        label = { Text("English") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenPrivacyPolicy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Baca Kebijakan Privasi & Retensi Data", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 6. Pusat Bantuan, FAQ & Laporkan Masalah (Real Firestore submission) */
@Composable
fun HelpSupportSubScreen(
    reports: List<SupportReport>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onOpenChatCs: () -> Unit,
    onSubmitReport: (category: String, subject: String, message: String) -> Unit
) {
    val faqs = remember {
        listOf(
            "Berapa minimal penjemputan minyak jelantah?" to "Minimal penjemputan adalah 5 jerigen atau 100 liter dengan jadwal penjemputan otomatis H+2 hari kerja.",
            "Kapan pembayaran masuk ke saldo saya?" to "Pembayaran diproses setelah penimbangan aktual selesai, foto bukti tersedia, Anda menyetujui hasil timbang, dan admin menyetujui transaksi.",
            "Bagaimana cara menarik saldo?" to "Buka menu Saldo & Pembayaran lalu tekan Tarik Uang. Anda dapat memilih nominal tertentu atau langsung Tarik Semua."
        )
    }
    var expandedIdx by remember { mutableStateOf<Int?>(0) }
    var category by remember { mutableStateOf("Penjemputan") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    ProfileSubScaffold(
        title = "Pusat Bantuan & FAQ",
        subtitle = "Dukungan resmi PT Bumen Bio Jelindo",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = onOpenChatCs,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.Chat, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Hubungi Customer Service", color = PureWhite, fontWeight = FontWeight.Bold)
            }

            Text("Pertanyaan Umum (FAQ)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            faqs.forEachIndexed { idx, (q, a) ->
                val expanded = expandedIdx == idx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                        expandedIdx = if (expanded) null else idx
                    }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(q, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(
                                a,
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                }
            }

            Text("Laporkan Masalah", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Penjemputan", "Pembayaran", "Aplikasi", "Lainnya").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it; formError = null },
                        label = { Text("Judul Kendala *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it; formError = null },
                        label = { Text("Ceritakan detail masalah Anda *") },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (formError != null) {
                        Text(formError.orEmpty(), color = StatusError, style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = {
                            when {
                                subject.trim().length < 3 -> formError = "Judul minimal 3 karakter."
                                message.trim().length < 5 -> formError = "Isi laporan minimal 5 karakter."
                                else -> {
                                    onSubmitReport(category, subject.trim(), message.trim())
                                    subject = ""
                                    message = ""
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Send, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kirim Laporan", color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (reports.isNotEmpty()) {
                Text("Riwayat Laporan Saya", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                reports.forEach { rep ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(rep.subject, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(rep.status.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = BioGreen, fontWeight = FontWeight.Bold))
                            }
                            Text(rep.message, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kebijakan Privasi & Retensi Data") },
        text = {
            Text(
                "PT Bumen Bio Jelindo hanya menyimpan data identitas, kontak WhatsApp, koordinat lokasi penjemputan, foto bukti minyak/penimbangan, dan informasi rekening untuk keperluan verifikasi pesanan, pencegahan penipuan, dan pencairan dana yang sah. Setiap pengguna hanya dapat mengakses data akunnya sendiri.",
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
            ) { Text("Mengerti", color = PureWhite) }
        }
    )
}

@Composable
private fun SecurityCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(BioGreenLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                }
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = BioGreen)
        )
    }
}
