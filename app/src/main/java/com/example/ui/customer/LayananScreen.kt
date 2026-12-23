package com.example.ui.customer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FINAL_PRICE_DISCLAIMER
import com.example.data.PricingConfig
import com.example.data.calculateDistanceKm
import com.example.data.formatRupiah
import com.example.ui.components.LivePickupMap
import com.example.ui.components.MapPin
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandLime
import com.example.ui.theme.BrandNavyDeep
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite

// PT Bumen Bio Jelindo HQ — Karangsatria, Tambun Utara, Kab. Bekasi
private const val HQ_LAT = -6.2215
private const val HQ_LNG = 107.0561
private const val SERVICE_RADIUS_KM = 60.0

private val COVERAGE_REGIONS = listOf(
    "Kab. Bekasi",
    "Kota Bekasi",
    "Tambun Utara",
    "Cikarang",
    "Jakarta Timur",
    "Jakarta Utara",
    "Jakarta Pusat",
    "Jakarta Selatan",
    "Depok",
    "Karawang",
    "Bogor"
)

private data class LayananCardData(
    val id: String,
    val title: String,
    val description: String,
    val cta: String,
    val icon: ImageVector,
    val accent: Color,
    val badge: String = "Tersedia",
    val onClick: () -> Unit
)

@Composable
fun LayananScreen(
    pricing: PricingConfig,
    customerLat: Double,
    customerLng: Double,
    onCheckGps: () -> Unit,
    onBookPickup: () -> Unit,
    onBookBusiness: () -> Unit,
    onBookScheduled: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenSupportChat: () -> Unit
) {
    var showPriceCalculator by remember { mutableStateOf(false) }
    var areaCheckMessage by remember { mutableStateOf<String?>(null) }
    var areaInside by remember { mutableStateOf<Boolean?>(null) }

    val cards = remember(pricing) {
        listOf(
            LayananCardData(
                id = "jemput",
                title = "Jemput Minyak Jelantah",
                description = "Jual minyak jelantah tanpa keluar rumah. Tim kami datang langsung ke lokasi.",
                cta = "Pesan Penjemputan",
                icon = Icons.Rounded.LocalShipping,
                accent = BrandGreen,
                onClick = onBookPickup
            ),
            LayananCardData(
                id = "usaha",
                title = "Jual untuk Usaha & Restoran",
                description = "Pengumpulan rutin untuk restoran, catering, UMKM, dan usaha kuliner.",
                cta = "Daftar Sebagai Mitra",
                icon = Icons.Rounded.Storefront,
                accent = BioGreen,
                onClick = onBookBusiness
            ),
            LayananCardData(
                id = "rutin",
                title = "Jadwal Penjemputan Rutin",
                description = "Atur jadwal berkala agar minyak jelantah tidak menumpuk di lokasi.",
                cta = "Atur Jadwal",
                icon = Icons.Rounded.CalendarMonth,
                accent = BrandNavyDeep,
                onClick = onBookScheduled
            ),
            LayananCardData(
                id = "harga",
                title = "Cek Harga Minyak Jelantah",
                description = "Lihat harga terbaru (${formatRupiah(pricing.pricePerLiter)}/L) & hitung estimasi penghasilan.",
                cta = "Cek Harga",
                icon = Icons.Rounded.TrendingUp,
                accent = BrandGreen,
                onClick = { showPriceCalculator = true }
            ),
            LayananCardData(
                id = "riwayat",
                title = "Riwayat & Pembayaran",
                description = "Pantau hasil penjualan, transaksi, dan status pencairan dalam satu tempat.",
                cta = "Lihat Transaksi",
                icon = Icons.Rounded.AccountBalanceWallet,
                accent = BioGreen,
                onClick = onOpenWallet
            ),
            LayananCardData(
                id = "kerjasama",
                title = "Layanan Kerja Sama",
                description = "Kemitraan pengumpulan untuk supplier, komunitas, dan perusahaan.",
                cta = "Hubungi Kami",
                icon = Icons.Rounded.Handshake,
                accent = BrandNavyDeep,
                onClick = onOpenSupportChat
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .widthIn(max = 960.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header Layanan
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Layanan Kami",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BrandLime.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = "BBJ",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandNavyDeep
                            )
                        )
                    }
                }
                Text(
                    text = "Pilih layanan yang kamu butuhkan. Kami siap membantu mengubah limbah menjadi nilai ekonomi.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }

        // Hero Visual Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onBookPickup)
                    .testTag("layanan_hero_banner"),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                color = BrandNavyDeep
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(R.drawable.img_layanan_hero_1798020152726),
                        contentDescription = "Ilustrasi layanan penjemputan minyak jelantah PT Bumen Bio Jelindo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        BrandNavyDeep.copy(alpha = 0.94f),
                                        BrandNavyDeep.copy(alpha = 0.72f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandLime.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BrandLime.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Recycling, null, tint = BrandLime, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Gratis Jemput · Bayar Cepat",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BrandLime,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(0.68f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Ubah Jelantah Jadi Penghasilan Nyata",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 26.sp
                                )
                            )
                            Text(
                                text = "Harga mulai ${formatRupiah(pricing.pricePerLiter)}/liter",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = PureWhite.copy(alpha = 0.85f)
                                )
                            )
                        }

                        Button(
                            onClick = onBookPickup,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandLime,
                                contentColor = BrandNavyDeep
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("layanan_hero_cta")
                        ) {
                            Text("Mulai Pesan", fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 2. Responsive Grid: 2 columns on mobile, 3 columns on tablet/desktop
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 680.dp) 3 else 2
                val rows = remember(cards, columns) { cards.chunked(columns) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { card ->
                                LayananServiceCard(
                                    card = card,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size < columns) {
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Banner Promo: "JELANTAH JADI CUAN!"
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = BrandGreen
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BrandLime
                        ) {
                            Text(
                                text = "PROMO AKTIF · COIN REWARD",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BrandNavyDeep,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        Text(
                            text = "JELANTAH JADI CUAN!",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "Jangan biarkan minyak bekas terbuang sia-sia. Kumpulkan dan jual kepada Bumen Bio Jelindo.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = PureWhite.copy(alpha = 0.9f)
                            )
                        )
                        Button(
                            onClick = onBookPickup,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhite,
                                contentColor = BrandNavyDeep
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("layanan_promo_cta")
                        ) {
                            Text("Pesan Sekarang", fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 4. Cara Kerja — 4 Steps with Connecting Line
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Cara Kerja",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HowItWorksStep(
                        stepNumber = 1,
                        title = "PESAN",
                        description = "Masukkan lokasi dan jumlah minyak jelantah.",
                        icon = Icons.Rounded.LocationOn,
                        showConnector = true
                    )
                    HowItWorksStep(
                        stepNumber = 2,
                        title = "JEMPUT",
                        description = "Driver kami datang langsung ke lokasi Anda.",
                        icon = Icons.Rounded.LocalShipping,
                        showConnector = true
                    )
                    HowItWorksStep(
                        stepNumber = 3,
                        title = "TIMBANG",
                        description = "Minyak ditimbang secara transparan di hadapan Anda.",
                        icon = Icons.Rounded.Scale,
                        showConnector = true
                    )
                    HowItWorksStep(
                        stepNumber = 4,
                        title = "BAYAR",
                        description = "Pembayaran dikirim aman setelah persetujuan timbang.",
                        icon = Icons.Rounded.Payments,
                        showConnector = false
                    )
                }
            }
        }

        // 5. Area Layanan with Google Maps & Real GPS Coverage Check
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Area Layanan",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "Operasional utama: Karangsatria, Tambun Utara, Kab. Bekasi",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = BioGreenLight,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Business, null, tint = BioGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    LivePickupMap(
                        centerLat = HQ_LAT,
                        centerLng = HQ_LNG,
                        pins = listOf(
                            MapPin(
                                id = "hq",
                                label = "PT Bumen Bio Jelindo",
                                lat = HQ_LAT,
                                lng = HQ_LNG,
                                type = MapPin.PinType.DRIVER
                            ),
                            MapPin(
                                id = "user",
                                label = "Lokasi Anda",
                                lat = customerLat,
                                lng = customerLng,
                                type = MapPin.PinType.CUSTOMER
                            )
                        ),
                        height = 180.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        COVERAGE_REGIONS.forEach { region ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = region,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BioGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onCheckGps()
                            val dist = calculateDistanceKm(HQ_LAT, HQ_LNG, customerLat, customerLng)
                            val covered = dist <= SERVICE_RADIUS_KM
                            areaInside = covered
                            areaCheckMessage = if (covered) {
                                "Lokasi Anda berada sekitar ${"%.1f".format(dist)} km dari pusat layanan — MASUK area penjemputan!"
                            } else {
                                "Lokasi Anda sekitar ${"%.1f".format(dist)} km dari Bekasi. Hubungi admin untuk penjemputan volume besar."
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BioGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("layanan_check_area_button")
                    ) {
                        Icon(Icons.Rounded.MyLocation, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cek Apakah Lokasi Saya Terjangkau", color = BioGreen, fontWeight = FontWeight.Bold)
                    }

                    AnimatedVisibility(visible = areaCheckMessage != null) {
                        val ok = areaInside == true
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (ok) BioGreenLight else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (ok) BrandGreen else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Rounded.Verified else Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = if (ok) BioGreen else BrandNavyDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = areaCheckMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPriceCalculator) {
        PriceEstimatorSheet(
            pricing = pricing,
            onDismiss = { showPriceCalculator = false },
            onBookNow = {
                showPriceCalculator = false
                onBookPickup()
            }
        )
    }
}

@Composable
private fun LayananServiceCard(
    card: LayananCardData,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = card.onClick)
            .testTag("layanan_card_${card.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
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
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(card.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = card.icon,
                        contentDescription = card.title,
                        tint = card.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BioGreenLight
                ) {
                    Text(
                        text = card.badge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BioGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Text(
                text = card.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = card.description,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = card.accent.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.cta,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = card.accent,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = card.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HowItWorksStep(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    showConnector: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(BrandGreen, BioGreen))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = PureWhite, modifier = Modifier.size(20.dp))
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(30.dp)
                        .background(BrandLime.copy(alpha = 0.7f))
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "0$stepNumber",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        color = BrandGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriceEstimatorSheet(
    pricing: PricingConfig,
    onDismiss: () -> Unit,
    onBookNow: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var litersFloat by remember { mutableFloatStateOf(pricing.minLiters.coerceAtLeast(100L).toFloat()) }
    val liters = litersFloat.toLong()
    val estPayout = liters * pricing.pricePerLiter
    val estCoins = liters * 5L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Cek Harga & Estimasi Cuan",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Tutup")
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BrandNavyDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Harga Beli Saat Ini",
                        style = MaterialTheme.typography.labelMedium.copy(color = BrandLime)
                    )
                    Text(
                        "${formatRupiah(pricing.pricePerLiter)} / liter",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMono,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        "Estimasi $liters liter = ${formatRupiah(estPayout)} + $estCoins Coin",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Jumlah Estimasi", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "$liters Liter",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMono,
                            color = BioGreen,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                Slider(
                    value = litersFloat,
                    onValueChange = { litersFloat = it },
                    valueRange = 100f..1000f,
                    steps = 17,
                    colors = SliderDefaults.colors(
                        thumbColor = BrandGreen,
                        activeTrackColor = BrandGreen
                    )
                )
            }

            Text(
                FINAL_PRICE_DISCLAIMER,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )

            Button(
                onClick = onBookNow,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pesan Penjemputan Sekarang", color = PureWhite, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
