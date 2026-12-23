package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PricingConfig
import com.example.data.PricingUnit
import com.example.data.formatRupiah
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CreamCanvas
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintMist
import com.example.ui.theme.OilGold
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.PeachSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageMuted
import com.example.ui.theme.StatusError

data class BumenServiceTier(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val unit: PricingUnit,
    val defaultQty: Long,
    val icon: ImageVector,
    val tintBg: Color,
    val tintFg: Color,
    val description: String,
    val rating: String
) {
    fun pricePerUnit(pricing: PricingConfig): Long =
        if (unit == PricingUnit.JERIGEN) pricing.pricePerJerigen else pricing.pricePerLiter

    fun priceCaption(pricing: PricingConfig): String =
        if (unit == PricingUnit.JERIGEN) "${formatRupiah(pricing.pricePerJerigen)}/jrgn"
        else "${formatRupiah(pricing.pricePerLiter)}/liter"
}

fun buildBumenServiceTiers(pricing: PricingConfig): List<BumenServiceTier> = listOf(
    BumenServiceTier(
        id = "jerigen_18l",
        title = "Jerigen Standar 18L",
        subtitle = "Rumah tangga, warung & UMKM",
        tag = "Terpopuler",
        unit = PricingUnit.JERIGEN,
        defaultQty = pricing.minJerigen.coerceAtLeast(5L),
        icon = Icons.Rounded.OilBarrel,
        tintBg = MintMist,
        tintFg = EmeraldPill,
        description = "Penjemputan praktis menggunakan jerigen standar ${pricing.litersPerJerigen} liter. Gratis biaya jemput dengan timbangan digital transparan di tempat.",
        rating = "4.9 (1.420)"
    ),
    BumenServiceTier(
        id = "literan_curah",
        title = "Jelantah Literan",
        subtitle = "Hitung akurat per liter bersih",
        tag = "Transparan",
        unit = PricingUnit.LITER,
        defaultQty = pricing.minLiters.coerceAtLeast(100L),
        icon = Icons.Rounded.LocalGasStation,
        tintBg = PeachSoft,
        tintFg = OilGoldDeep,
        description = "Ideal untuk volume fleksibel yang ditimbang langsung dalam satuan liter. Hasil dikalikan harga resmi hari ini.",
        rating = "4.8 (860)"
    ),
    BumenServiceTier(
        id = "resto_kafe",
        title = "Paket Restoran & Kafe",
        subtitle = "Jadwal jemput rutin mingguan",
        tag = "Mitra Rutin",
        unit = PricingUnit.JERIGEN,
        defaultQty = 10L,
        icon = Icons.Rounded.Restaurant,
        tintBg = Color(0xFFE7F3FF),
        tintFg = Color(0xFF1D6FE2),
        description = "Layanan prioritas untuk restoran, katering, dan kafe dengan jadwal penjemputan terjadwal, berita acara digital, serta transfer langsung ke rekening usaha.",
        rating = "5.0 (540)"
    ),
    BumenServiceTier(
        id = "hotel_industri",
        title = "Industri & Hotel",
        subtitle = "Armada box kapasitas besar",
        tag = "Volume Besar",
        unit = PricingUnit.LITER,
        defaultQty = 300L,
        icon = Icons.Rounded.Business,
        tintBg = Color(0xFFECF6DA),
        tintFg = ForestGreen,
        description = "Solusi pengelolaan limbah minyak goreng skala besar untuk hotel, pabrik makanan, dan rumah sakit dengan pelaporan transaksi resmi dan bukti serah terima digital.",
        rating = "4.9 (210)"
    )
)

/**
 * Iconic Emerald pill CTA button with trailing white circular arrow matching Screens 1, 5, and 6.
 */
@Composable
fun EmeraldArrowPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isBusy: Boolean = false,
    fillWidth: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isBusy,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPill,
            contentColor = PureWhite,
            disabledContainerColor = EmeraldPill.copy(alpha = 0.45f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .height(54.dp)
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = PureWhite,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                modifier = if (fillWidth) Modifier.fillMaxWidth().padding(horizontal = 4.dp) else Modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (fillWidth) Arrangement.SpaceBetween else Arrangement.Center
            ) {
                if (fillWidth) Spacer(Modifier.width(34.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(if (fillWidth) 8.dp else 14.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(PureWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = EmeraldPill,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Promo banner card mirroring Screen 2 & Screen 3 warm mint-to-peach banner with 3D jerrycan basket art.
 */
@Composable
fun BumenPromoBannerCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onCtaClick),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, BorderLight.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(R.drawable.img_banner_promo)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize()
            )
            // Strong white-mint left wash so title & subtitle stay crystal clear over image
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to PureWhite.copy(alpha = 0.98f),
                                0.52f to PureWhite.copy(alpha = 0.92f),
                                0.78f to Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .align(Alignment.CenterStart)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ForestGreen,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 20.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = ForestGreen.copy(alpha = 0.85f),
                        lineHeight = 15.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldPill
                ) {
                    Text(
                        text = ctaLabel,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

/**
 * Clean rounded stepper pill (-  5  +) matching Screens 4 & 5 with 48.dp touch targets.
 */
@Composable
fun SoftStepperControl(
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    minusTag: String = "stepper_minus",
    plusTag: String = "stepper_plus"
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDecrement)
                    .testTag(minusTag),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Remove,
                    contentDescription = "Kurangi",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onIncrement)
                    .testTag(plusTag),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Tambah",
                    tint = EmeraldPill,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * 5-tab Gojek/Grab-style bottom navigation bar:
 * 0 = Beranda | 1 = Layanan | 2 = Pesanan | 3 = Aktivitas | 4 = Profil
 */
@Composable
fun BumenFloatingBottomBar(
    selectedTab: Int,
    activeOrdersCount: Int,
    hasProfileNotification: Boolean = false,
    onSelectTab: (Int) -> Unit,
    onCenterBookClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavSlot(
                label = "Beranda",
                icon = if (selectedTab == 0) Icons.Rounded.Home else Icons.Outlined.Home,
                selected = selectedTab == 0,
                testTag = "customer_tab_home",
                onClick = { onSelectTab(0) },
                modifier = Modifier.weight(1f)
            )
            BottomNavSlot(
                label = "Layanan",
                icon = if (selectedTab == 1) Icons.Rounded.GridView else Icons.Outlined.GridView,
                selected = selectedTab == 1,
                testTag = "customer_tab_catalog",
                onClick = { onSelectTab(1) },
                modifier = Modifier.weight(1f)
            )
            BottomNavSlot(
                label = "Pesanan",
                icon = if (selectedTab == 2) Icons.Rounded.LocalShipping else Icons.Outlined.LocalShipping,
                selected = selectedTab == 2,
                badgeCount = activeOrdersCount,
                testTag = "customer_tab_orders",
                onClick = { onSelectTab(2) },
                modifier = Modifier.weight(1f)
            )
            BottomNavSlot(
                label = "Aktivitas",
                icon = if (selectedTab == 3) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong,
                selected = selectedTab == 3,
                testTag = "customer_tab_activity",
                onClick = { onSelectTab(3) },
                modifier = Modifier.weight(1f)
            )
            BottomNavSlot(
                label = "Profil",
                icon = if (selectedTab == 4) Icons.Rounded.Person else Icons.Outlined.Person,
                selected = selectedTab == 4,
                showDot = hasProfileNotification,
                testTag = "customer_tab_profile",
                onClick = { onSelectTab(4) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavSlot(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    showDot: Boolean = false
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) activeColor.copy(alpha = 0.14f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(21.dp))
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = (-2).dp, y = (-2).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(StatusError),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(9).toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    )
                }
            } else if (showDot) {
                Box(
                    modifier = Modifier
                        .offset(x = (-6).dp, y = 2.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(StatusError)
                )
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp
            )
        )
    }
}

/**
 * Tiny pill chip showing OilGold rate or eco status on cards.
 */
@Composable
fun SoftEcoBadge(
    text: String,
    bg: Color = MintMist,
    fg: Color = EmeraldPill,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = fg,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        )
    }
}
