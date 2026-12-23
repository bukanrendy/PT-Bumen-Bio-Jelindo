package com.example.ui.customer

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.DEFAULT_ADMIN_WHATSAPP
import com.example.data.OFFICE_ADDRESS
import com.example.data.OFFICE_FACEBOOK_URL
import com.example.data.OFFICE_HOURS
import com.example.data.OFFICE_INSTAGRAM_URL
import com.example.data.OFFICE_MAPS_URL
import com.example.data.OFFICE_TIKTOK_URL
import com.example.data.OFFICE_WEBSITE_URL
import com.example.data.OrderStatus
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.PricingUnit
import com.example.data.UserProfile
import com.example.data.buildWhatsAppUrl
import com.example.data.calculateEstimatedPrice
import com.example.data.formatRupiah
import com.example.data.sanitizePromoSubtitle
import com.example.ui.components.BumenCard
import com.example.ui.components.BumenPromoBannerCard
import com.example.ui.components.BumenServiceTier
import com.example.ui.components.SoftStepperControl
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintMist
import com.example.ui.theme.MintSoft
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageMuted

/**
 * Simplified, high-clarity Customer Home screen:
 * 1. Compact location header
 * 2. Prominent big "JEMPUT SEKARANG" button
 * 3. Large Saldo & Pembayaran card with "Tarik Uang" & "Riwayat"
 * 4. Interactive Simulasi Harga widget (Jerigen 18L / Liter toggle + slider/stepper)
 * 5. Promo, Coin Reward & Office Info cards (Maps, Hours, Social Media, WhatsApp)
 * 6. Active order card (if any) and recent transactions
 */
@Composable
fun CustomerHomeTab(
    profile: UserProfile,
    pricing: PricingConfig,
    activeOrder: PickupOrder?,
    completedOrders: List<PickupOrder>,
    recentOrders: List<PickupOrder>,
    onRecenterGps: () -> Unit,
    onBookPickup: (PricingUnit, Long?) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onOpenTier: (BumenServiceTier) -> Unit,
    onOpenOrder: (PickupOrder) -> Unit
) {
    val autoMinJerigen = pricing.minJerigen.coerceAtLeast(5L)
    val autoMinLiters = pricing.minLiters.coerceAtLeast(100L)
    var simUnit by remember { mutableStateOf(PricingUnit.JERIGEN) }
    var simJerigen by remember(autoMinJerigen) { mutableLongStateOf(autoMinJerigen) }
    var simLiters by remember(autoMinLiters) { mutableLongStateOf(autoMinLiters) }

    val simEstimated = remember(pricing, simUnit, simJerigen, simLiters) {
        calculateEstimatedPrice(pricing, simUnit, simJerigen, simLiters)
    }
    val simQty = if (simUnit == PricingUnit.JERIGEN) simJerigen else simLiters

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Curved Emerald Hero Header + Floating White Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ForestGreen, BioGreen, EmeraldPill)
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.08f),
                            radius = size.width * 0.42f,
                            center = Offset(size.width * 0.92f, size.height * 0.08f)
                        )
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.06f),
                            radius = size.width * 0.30f,
                            center = Offset(size.width * 0.06f, size.height * 0.85f)
                        )
                    }
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onRecenterGps)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.LocationOn, null, tint = PureWhite, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Halo, ${profile.displayName.substringBefore(" ").ifBlank { "Mitra" }}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4ADE80))
                                    )
                                    Text(
                                        text = "Driver sedang online",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFFDCFCE7),
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { activeOrder?.let(onOpenOrder) ?: onOpenCatalog() },
                            shape = CircleShape,
                            color = PureWhite.copy(alpha = 0.18f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_notif_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.NotificationsNone, "Notifikasi pesanan", tint = PureWhite, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    // Floating Saldo & Pembayaran Card (adapts cleanly to Light/Dark theme)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_wallet_card")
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, null, tint = EmeraldPill, modifier = Modifier.size(17.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Saldo & Pembayaran",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = profile.payoutSummary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = formatRupiah(profile.balance),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = onOpenWithdraw,
                                    shape = RoundedCornerShape(14.dp),
                                    color = BioGreen,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_withdraw_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Payments, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "TARIK UANG",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = PureWhite,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenWallet,
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_wallet_history_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ReceiptLong, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Riwayat & Bukti",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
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
        }

        // 2. GIANT "JEMPUT SEKARANG" Hero Action Button with confirmation animation
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                JemputSekarangHeroButton(
                    onConfirmedClick = { onBookPickup(simUnit, null) }
                )
            }
        }

        // Quick green-and-white price & free-pickup highlight strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeQuickInfoPill(
                    label = "Per Liter",
                    value = formatRupiah(pricing.pricePerLiter),
                    modifier = Modifier.weight(1f)
                )
                HomeQuickInfoPill(
                    label = "Jerigen ${pricing.litersPerJerigen}L",
                    value = formatRupiah(pricing.pricePerJerigen),
                    modifier = Modifier.weight(1f)
                )
                HomeQuickInfoPill(
                    label = "Biaya Jemput",
                    value = "Gratis",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Order Live Tracking Banner (if active)
        if (activeOrder != null) {
            item {
                BumenCard(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenOrder(activeOrder) }
                        .testTag("active_order_card"),
                    borderColor = EmeraldPill
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pesanan Aktif · ${activeOrder.orderCode}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            StatusBadge(activeOrder.orderStatus)
                        }
                        Text(
                            text = "${activeOrder.scheduleLabel} · ${activeOrder.pickupAddress}",
                            style = MaterialTheme.typography.bodySmall.copy(color = SageMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeOrder.orderStatus == OrderStatus.WEIGHED) {
                            Surface(shape = RoundedCornerShape(10.dp), color = OilGoldLight) {
                                Text(
                                    text = "Timbangan selesai! Ketuk untuk menyetujui & proses pembayaran.",
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // (Balance card now featured inside the curved emerald hero header)

        // 4. Interactive Simulasi Harga Card
        item {
            BumenCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EmeraldPill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Calculate, null, tint = PureWhite, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Simulasi Harga Jelantah",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Text(
                                    text = "Rp${pricing.pricePerLiter}/L · ${formatRupiah(pricing.pricePerJerigen)}/jrgn ${pricing.litersPerJerigen}L",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }

                    // Toggle Jerigen / Liter (white text on green selected pill, crisp neutral border when unselected)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PricingUnit.entries.forEach { u ->
                            val selected = simUnit == u
                            Surface(
                                onClick = { simUnit = u },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) EmeraldPill else MaterialTheme.colorScheme.surface,
                                border = if (selected) null else BorderStroke(1.dp, EmeraldPill.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sim_unit_${u.raw}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (u == PricingUnit.JERIGEN) "Jerigen (${pricing.litersPerJerigen}L)" else "Literan",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Qty Stepper + Slider (auto-starts & floors at 5 jerigen / 100 liter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (simUnit == PricingUnit.JERIGEN) {
                                "$simJerigen jerigen (≈ ${simJerigen * pricing.litersPerJerigen} L)"
                            } else {
                                "$simLiters liter (≈ ${simLiters / pricing.litersPerJerigen.coerceAtLeast(1L)} jrgn)"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        val delta = if (simUnit == PricingUnit.JERIGEN) 1L else 10L
                        SoftStepperControl(
                            valueText = simQty.toString(),
                            onDecrement = {
                                if (simUnit == PricingUnit.JERIGEN) simJerigen = (simJerigen - delta).coerceAtLeast(autoMinJerigen)
                                else simLiters = (simLiters - delta).coerceAtLeast(autoMinLiters)
                            },
                            onIncrement = {
                                if (simUnit == PricingUnit.JERIGEN) simJerigen = (simJerigen + delta).coerceAtMost(100L)
                                else simLiters = (simLiters + delta).coerceAtMost(1000L)
                            },
                            minusTag = "sim_qty_minus",
                            plusTag = "sim_qty_plus"
                        )
                    }

                    if (simUnit == PricingUnit.JERIGEN) {
                        Slider(
                            value = simJerigen.toFloat(),
                            onValueChange = { simJerigen = it.toLong().coerceIn(autoMinJerigen, 50L) },
                            valueRange = autoMinJerigen.toFloat()..50f,
                            colors = SliderDefaults.colors(thumbColor = EmeraldPill, activeTrackColor = EmeraldPill)
                        )
                    } else {
                        Slider(
                            value = simLiters.toFloat(),
                            onValueChange = { simLiters = ((it.toLong() / 10L) * 10L).coerceIn(autoMinLiters, 1000L) },
                            valueRange = autoMinLiters.toFloat()..1000f,
                            colors = SliderDefaults.colors(thumbColor = EmeraldPill, activeTrackColor = EmeraldPill)
                        )
                    }

                    // Estimate Result Bar: Green background with PURE WHITE font + inverted white CTA pill
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldPill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ForestGreen, BioGreen, EmeraldPill)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Estimasi Uang Diterima",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = PureWhite.copy(alpha = 0.92f)
                                    )
                                )
                                Text(
                                    text = formatRupiah(simEstimated),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMono,
                                        color = PureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                            Surface(
                                onClick = { onBookPickup(simUnit, simQty) },
                                shape = RoundedCornerShape(999.dp),
                                color = PureWhite,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sim_book_cta")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Pesan Ini",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = ForestGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = ForestGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Promo Banner (strips any legacy 08.30 & min pickup text from stored Firestore docs)
        item {
            BumenPromoBannerCard(
                title = pricing.promoBannerTitle,
                subtitle = sanitizePromoSubtitle(pricing.promoBannerSubtitle),
                ctaLabel = "Pesan Jadwal",
                onCtaClick = { onBookPickup(simUnit, null) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 6. Live Coin Promo Reward Card (computed from real completed orders)
        item {
            CustomerRewardCoinCard(
                completedOrders = completedOrders,
                pricing = pricing,
                customerName = profile.displayName,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Kantor, Jam Operasional & Sosial Media Card (langsung terkoneksi Google Maps)
        item {
            OfficeAndSocialCard(modifier = Modifier.padding(horizontal = 16.dp))
        }

        // Recent Orders
        if (recentOrders.isNotEmpty()) {
            item {
                Text(
                    text = "Riwayat Terbaru",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }
            items(recentOrders, key = { it.id }) { order ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    CustomerOrderRow(order = order, onClick = { onOpenOrder(order) })
                }
            }
        }
    }
}

@Composable
private fun HomeQuickInfoPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMono,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun JemputSekarangHeroButton(
    onConfirmedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var isConfirming by remember { mutableStateOf(false) }
    val pulseProgress = remember { Animatable(0f) }
    val confirmBounce = remember { Animatable(1f) }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "jemput_press_scale"
    )

    val combinedScale = pressScale * confirmBounce.value

    Surface(
        onClick = {
            if (isConfirming) return@Surface
            isConfirming = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                pulseProgress.snapTo(0f)
                launch {
                    pulseProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    confirmBounce.snapTo(0.95f)
                    confirmBounce.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.45f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                delay(420L)
                onConfirmedClick()
                delay(150L)
                isConfirming = false
                pulseProgress.snapTo(0f)
            }
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(24.dp),
        color = EmeraldPill,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .shadow(
                elevation = if (isConfirming) 14.dp else 10.dp,
                shape = RoundedCornerShape(24.dp),
                spotColor = EmeraldPill.copy(alpha = if (isConfirming) 0.55f else 0.35f)
            )
            .testTag("home_jemput_sekarang_button")
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = if (isConfirming) {
                            listOf(ForestGreen, Color(0xFF1E8E5A), Color(0xFF39C17D))
                        } else {
                            listOf(ForestGreen, EmeraldPill, Color(0xFF2FA36B))
                        }
                    )
                )
                .drawWithContent {
                    drawContent()
                    val p = pulseProgress.value
                    if (p > 0f && p < 1f) {
                        val radius = size.width * (0.15f + 0.95f * p)
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - p) * 0.28f),
                            radius = radius,
                            center = Offset(size.width * 0.18f, size.height * 0.5f)
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PureWhite.copy(alpha = if (isConfirming) 0.28f else 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isConfirming,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(150))) togetherWith
                                (scaleOut(tween(120)) + fadeOut(tween(120)))
                        },
                        label = "jemput_leading_icon"
                    ) { confirming ->
                        Icon(
                            imageVector = if (confirming) Icons.Rounded.CheckCircle else Icons.Rounded.LocalShipping,
                            contentDescription = if (confirming) "Penjemputan dikonfirmasi" else "Jemput sekarang",
                            tint = PureWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                AnimatedContent(
                    targetState = isConfirming,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    label = "jemput_label_copy"
                ) { confirming ->
                    Column {
                        Text(
                            text = if (confirming) "SIAP DIJEMPUT!" else "JEMPUT SEKARANG",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        )
                        if (confirming) {
                            Text(
                                text = "Membuka formulir penjemputan...",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PureWhite.copy(alpha = 0.92f)
                                )
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PureWhite),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isConfirming,
                    transitionSpec = {
                        (scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(150))) togetherWith
                            (scaleOut(tween(100)) + fadeOut(tween(100)))
                    },
                    label = "jemput_trailing_icon"
                ) { confirming ->
                    Icon(
                        imageVector = if (confirming) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = ForestGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficeAndSocialCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    fun openExternalUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            // Gracefully ignore if no browser/maps app is installed
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_office_info_card")
    ) {
        Column {
            // Attractive green header bar with verified company badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ForestGreen, BioGreen, EmeraldPill)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PureWhite.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apartment,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "PT Bumen Bio Jelindo",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "Pusat Layanan & Penjemputan Resmi",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PureWhite.copy(alpha = 0.88f)
                            )
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "Terverifikasi",
                    tint = Color(0xFF8BE28E),
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Address info box (clickable directly to Google Maps)
                Surface(
                    onClick = { openExternalUrl(OFFICE_MAPS_URL) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("office_open_maps_button")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldPill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "Alamat kantor",
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Alamat Kantor",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Text(
                                    text = OFFICE_ADDRESS,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 18.sp
                                    )
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BioGreen,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Buka Lokasi di Google Maps",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // Operational Hours styled card with icon chips
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldPill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Jam operasional",
                                    tint = PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Jam Operasional",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1.35f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.AccessTime, null, tint = EmeraldPill, modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(
                                            text = "Senin – Sabtu",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "08.00 – 17.00 WIB",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 10.5.sp
                                            )
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(0.95f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.EventBusy, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Column {
                                        Text(
                                            text = "Minggu",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "Tutup",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 10.5.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Social Media & Website Links Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ikuti & Hubungi Kami",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SocialLinkChip(
                            label = "Website",
                            icon = Icons.Rounded.Language,
                            onClick = { openExternalUrl(OFFICE_WEBSITE_URL) },
                            testTag = "social_website_button",
                            modifier = Modifier.weight(1f)
                        )
                        SocialLinkChip(
                            label = "Instagram",
                            icon = Icons.Rounded.PhotoCamera,
                            onClick = { openExternalUrl(OFFICE_INSTAGRAM_URL) },
                            testTag = "social_instagram_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SocialLinkChip(
                            label = "TikTok",
                            icon = Icons.Rounded.PlayCircleOutline,
                            onClick = { openExternalUrl(OFFICE_TIKTOK_URL) },
                            testTag = "social_tiktok_button",
                            modifier = Modifier.weight(1f)
                        )
                        SocialLinkChip(
                            label = "Facebook",
                            icon = Icons.Rounded.Public,
                            onClick = { openExternalUrl(OFFICE_FACEBOOK_URL) },
                            testTag = "social_facebook_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Prominent WhatsApp Admin button WITHOUT displaying any phone number
                    Surface(
                        onClick = {
                            openExternalUrl(
                                buildWhatsAppUrl(
                                    DEFAULT_ADMIN_WHATSAPP,
                                    "Halo Admin PT Bumen Bio Jelindo, saya ingin bertanya tentang penjemputan minyak jelantah."
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldPill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("office_whatsapp_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ForestGreen, BioGreen, EmeraldPill)
                                    )
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PureWhite.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = "WhatsApp Admin",
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "WhatsApp Admin",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = PureWhite,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                    Text(
                                        text = "Chat langsung tim kami",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = PureWhite.copy(alpha = 0.88f)
                                        )
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialLinkChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .height(50.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = EmeraldPill, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


