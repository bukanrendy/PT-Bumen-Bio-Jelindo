package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.OrderStatus
import com.example.data.PaymentTransaction
import com.example.data.PickupOrder
import com.example.data.UserProfile
import com.example.data.formatRupiah
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandLime
import com.example.ui.theme.BrandNavyDeep
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError

enum class ProfileAction {
    EDIT_PROFILE,
    EDIT_PHONE_NAME,
    SAVED_ADDRESSES,
    FAVORITE_LOCATIONS,
    PROFILE_PHOTO,
    BANK_ACCOUNT,
    EWALLET,
    PAYMENT_HISTORY,
    EARNINGS_HISTORY,
    PICKUP_HISTORY,
    ACTIVE_ORDERS,
    CANCELLED_HISTORY,
    RECEIPTS,
    APPEARANCE,
    NOTIFICATIONS,
    LANGUAGE,
    PRIVACY,
    CHANGE_PASSWORD,
    OTP_VERIFICATION,
    SECURITY_SETTINGS,
    HELP_CENTER,
    CONTACT_CS,
    FAQ,
    REPORT_ISSUE,
    PRIVACY_POLICY
}

@Composable
fun CustomerProfileScreen(
    profile: UserProfile,
    orders: List<PickupOrder>,
    transactions: List<PaymentTransaction>,
    isDarkTheme: Boolean,
    hasSecurityAlert: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onMenuAction: (ProfileAction) -> Unit,
    onSwitchToDriver: () -> Unit,
    onSignOut: () -> Unit
) {
    val completedOrders = remember(orders) { orders.filter { it.orderStatus == OrderStatus.COMPLETED } }
    val totalTransactions = remember(transactions, completedOrders) {
        transactions.size.coerceAtLeast(completedOrders.size)
    }
    val totalLiters = remember(completedOrders) {
        completedOrders.sumOf { order ->
            val actual = order.actualLiters ?: 0L
            if (actual > 0L) actual else order.estimatedLiters
        }
    }
    val totalEarnings = remember(transactions, completedOrders) {
        val txSum = transactions.sumOf { it.amount }
        if (txSum > 0L) txSum else completedOrders.sumOf { it.actualTotal ?: 0L }
    }
    val customerIdDisplay = remember(profile.uid) {
        "BBJ-" + profile.uid.take(6).uppercase().ifBlank { "MEMBER" }
    }
    val badgeLabel = remember(completedOrders.size, profile.phone) {
        when {
            completedOrders.size >= 5 -> "Mitra Aktif"
            profile.phone.isNotBlank() -> "Verified"
            else -> "Member"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Elegant Green-Lime-Navy Header Profile
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 6.dp,
                color = BrandNavyDeep
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BrandNavyDeep, BioGreen, BrandGreen)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_bumen_mark),
                                    contentDescription = "Logo PT Bumen Bio Jelindo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(PureWhite)
                                        .padding(2.dp)
                                )
                                Text(
                                    text = "BUMEN BIO JELINDO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BrandLime,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = BrandLime
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Verified, null, tint = BrandNavyDeep, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = BrandNavyDeep,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, BrandLime, CircleShape)
                                    .clickable { onMenuAction(ProfileAction.PROFILE_PHOTO) }
                            ) {
                                DriverAvatar(
                                    photoUrl = profile.photoUrl,
                                    name = profile.displayName,
                                    size = 72.dp
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = profile.displayName.ifBlank { "Pelanggan BBJ" },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (profile.phone.isNotBlank()) profile.phone else "Nomor WhatsApp belum diisi",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = PureWhite.copy(alpha = 0.88f)
                                    )
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PureWhite.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "ID: $customerIdDisplay",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMono,
                                                color = BrandLime,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    if (hasSecurityAlert) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StatusError.copy(alpha = 0.85f)
                                        ) {
                                            Text(
                                                text = "Perlu Verifikasi",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = PureWhite,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { onMenuAction(ProfileAction.EDIT_PROFILE) },
                            shape = RoundedCornerShape(14.dp),
                            color = PureWhite.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_edit_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Edit, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Edit Profil",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Real-Database Activity Stats (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Ringkasan Aktivitas",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileStatCard(
                        title = "Total Transaksi",
                        value = totalTransactions.toString(),
                        icon = Icons.Rounded.ReceiptLong,
                        accent = BrandNavyDeep,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatCard(
                        title = "Total Liter Terjual",
                        value = "$totalLiters L",
                        icon = Icons.Rounded.WaterDrop,
                        accent = BrandGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileStatCard(
                        title = "Total Penghasilan",
                        value = formatRupiah(totalEarnings),
                        icon = Icons.Rounded.Payments,
                        accent = BioGreen,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatCard(
                        title = "Jumlah Penjemputan",
                        value = completedOrders.size.toString(),
                        icon = Icons.Rounded.LocalShipping,
                        accent = BrandNavyDeep,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Grouped Menus
        item {
            ProfileMenuSection(
                title = "AKUN SAYA",
                items = listOf(
                    ProfileMenuRowData(Icons.Rounded.Badge, "Informasi Pribadi", "Nama, email & ID pelanggan") {
                        onMenuAction(ProfileAction.EDIT_PROFILE)
                    },
                    ProfileMenuRowData(Icons.Rounded.Person, "Edit Nama dan Nomor HP", profile.phone.ifBlank { "Tambahkan nomor WA" }) {
                        onMenuAction(ProfileAction.EDIT_PHONE_NAME)
                    },
                    ProfileMenuRowData(Icons.Rounded.LocationOn, "Alamat Penjemputan", "Kelola titik jemput Google Maps") {
                        onMenuAction(ProfileAction.SAVED_ADDRESSES)
                    },
                    ProfileMenuRowData(Icons.Rounded.BookmarkBorder, "Lokasi Favorit", "Rumah, toko, restoran & gudang") {
                        onMenuAction(ProfileAction.FAVORITE_LOCATIONS)
                    },
                    ProfileMenuRowData(Icons.Rounded.PhotoCamera, "Foto Profil", "Info avatar akun Google Anda") {
                        onMenuAction(ProfileAction.PROFILE_PHOTO)
                    }
                )
            )
        }

        item {
            val masked = maskAccountNumber(profile.bankAccount)
            ProfileMenuSection(
                title = "KEUANGAN",
                items = listOf(
                    ProfileMenuRowData(Icons.Rounded.AccountBalance, "Rekening Bank", if (masked.isNotBlank()) "${profile.bankName} · $masked" else "Belum diatur") {
                        onMenuAction(ProfileAction.BANK_ACCOUNT)
                    },
                    ProfileMenuRowData(Icons.Rounded.Wallet, "E-Wallet", "GoPay, OVO, DANA") {
                        onMenuAction(ProfileAction.EWALLET)
                    },
                    ProfileMenuRowData(Icons.Rounded.AccountBalanceWallet, "Riwayat Pembayaran", "Status transfer & penarikan") {
                        onMenuAction(ProfileAction.PAYMENT_HISTORY)
                    },
                    ProfileMenuRowData(Icons.Rounded.TrendingUp, "Riwayat Penghasilan", "Total ${formatRupiah(totalEarnings)}") {
                        onMenuAction(ProfileAction.EARNINGS_HISTORY)
                    }
                )
            )
        }

        item {
            ProfileMenuSection(
                title = "AKTIVITAS",
                items = listOf(
                    ProfileMenuRowData(Icons.Rounded.History, "Riwayat Penjemputan", "${completedOrders.size} selesai") {
                        onMenuAction(ProfileAction.PICKUP_HISTORY)
                    },
                    ProfileMenuRowData(Icons.Rounded.LocalShipping, "Pesanan Aktif", "${orders.count { it.orderStatus.isActive }} berjalan") {
                        onMenuAction(ProfileAction.ACTIVE_ORDERS)
                    },
                    ProfileMenuRowData(Icons.Rounded.Cancel, "Riwayat Pembatalan", "${orders.count { it.orderStatus == OrderStatus.CANCELLED || it.orderStatus == OrderStatus.REJECTED }} batal/ditolak") {
                        onMenuAction(ProfileAction.CANCELLED_HISTORY)
                    },
                    ProfileMenuRowData(Icons.Rounded.ReceiptLong, "Bukti Transaksi", "Foto timbang & bukti bayar") {
                        onMenuAction(ProfileAction.RECEIPTS)
                    }
                )
            )
        }

        item {
            ProfileMenuSection(
                title = "PENGATURAN",
                items = listOf(
                    ProfileMenuRowData(
                        Icons.Rounded.DarkMode,
                        "Tampilan Gelap",
                        if (isDarkTheme) "Mode Gelap aktif" else "Mode Terang aktif"
                    ) {
                        onToggleDarkTheme(!isDarkTheme)
                    },
                    ProfileMenuRowData(Icons.Rounded.Notifications, "Notifikasi", "Status pesanan & promo") {
                        onMenuAction(ProfileAction.NOTIFICATIONS)
                    },
                    ProfileMenuRowData(Icons.Rounded.Language, "Bahasa", "Bahasa Indonesia / English") {
                        onMenuAction(ProfileAction.LANGUAGE)
                    },
                    ProfileMenuRowData(Icons.Rounded.PrivacyTip, "Privasi Akun", "Perlindungan data pribadi") {
                        onMenuAction(ProfileAction.PRIVACY)
                    },
                    ProfileMenuRowData(Icons.Rounded.Lock, "Ubah Password", "Kelola sandi akun") {
                        onMenuAction(ProfileAction.CHANGE_PASSWORD)
                    },
                    ProfileMenuRowData(
                        Icons.Rounded.VerifiedUser,
                        "Verifikasi OTP",
                        if (hasSecurityAlert) "Perlu verifikasi nomor WA" else "Status nomor WhatsApp",
                        showAlertDot = hasSecurityAlert
                    ) {
                        onMenuAction(ProfileAction.OTP_VERIFICATION)
                    },
                    ProfileMenuRowData(Icons.Rounded.Security, "Pengaturan Keamanan", "Riwayat login & perangkat") {
                        onMenuAction(ProfileAction.SECURITY_SETTINGS)
                    }
                )
            )
        }

        item {
            ProfileMenuSection(
                title = "BANTUAN",
                items = listOf(
                    ProfileMenuRowData(Icons.AutoMirrored.Rounded.HelpOutline, "Pusat Bantuan", "Panduan pemesanan & penjemputan") {
                        onMenuAction(ProfileAction.HELP_CENTER)
                    },
                    ProfileMenuRowData(Icons.Rounded.Chat, "Hubungi Customer Service", "Live chat & WhatsApp Admin") {
                        onMenuAction(ProfileAction.CONTACT_CS)
                    },
                    ProfileMenuRowData(Icons.Rounded.QuestionAnswer, "FAQ", "Pertanyaan yang sering diajukan") {
                        onMenuAction(ProfileAction.FAQ)
                    },
                    ProfileMenuRowData(Icons.Rounded.ReportProblem, "Laporkan Masalah", "Kirim kendala ke tim BBJ") {
                        onMenuAction(ProfileAction.REPORT_ISSUE)
                    }
                )
            )
        }

        // Role switch & Sign out
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSwitchToDriver,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Beralih ke Mode Driver", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("customer_sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusError)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = StatusError)
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar Akun", color = StatusError, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Official Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "PT Bumen Bio Jelindo",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    "Jelantah Jadi Cuan",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = BrandGreen,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    "Karangsatria, Tambun Utara, Kab. Bekasi.",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    "Nomor WhatsApp: 0856-9753-9072",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JetBrainsMono
                    )
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Versi 1.0",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text("•", color = MaterialTheme.colorScheme.outline)
                    Text(
                        "Kebijakan Privasi",
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onMenuAction(ProfileAction.PRIVACY_POLICY) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BioGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class ProfileMenuRowData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val showAlertDot: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun ProfileMenuSection(
    title: String,
    items: List<ProfileMenuRowData>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            ),
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        ) {
            Column {
                items.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = row.onClick)
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BioGreenLight.copy(alpha = 0.8f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(row.icon, contentDescription = null, tint = BioGreen, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = row.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                if (row.showAlertDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(StatusError)
                                    )
                                }
                            }
                            Text(
                                text = row.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (idx < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 64.dp, end = 14.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

fun maskAccountNumber(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.length <= 4) "••••" else "•••• ${trimmed.takeLast(4)}"
}
