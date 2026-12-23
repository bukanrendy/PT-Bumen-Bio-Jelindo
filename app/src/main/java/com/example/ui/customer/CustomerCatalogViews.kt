package com.example.ui.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PricingConfig
import com.example.data.PricingUnit
import com.example.data.formatRupiah
import com.example.ui.components.BumenPromoBannerCard
import com.example.ui.components.BumenServiceTier
import com.example.ui.components.SoftEcoBadge
import com.example.ui.components.SoftStepperControl
import com.example.ui.components.buildBumenServiceTiers
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CreamCanvas
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintMist
import com.example.ui.theme.MintSoft
import com.example.ui.theme.OilGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageMuted

/**
 * Screen 3 (Categories -> Layanan Penjemputan):
 * Warm promo banner + clean vertical cards with 3D jerrycan icon, rate, and chevron.
 */
@Composable
fun CustomerCatalogTab(
    pricing: PricingConfig,
    onSelectTier: (BumenServiceTier) -> Unit,
    onBookNow: () -> Unit
) {
    val tiers = remember(pricing) { buildBumenServiceTiers(pricing) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Layanan Penjemputan",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = ForestGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Text(
                    text = "Pilih paket jemput minyak jelantah sesuai volume Anda",
                    style = MaterialTheme.typography.bodySmall.copy(color = SageMuted)
                )
            }
        }

        item {
            BumenPromoBannerCard(
                title = pricing.promoBannerTitle,
                subtitle = "Gratis biaya jemput · Pembayaran cepat & transparan",
                ctaLabel = "Pesan Sekarang",
                onCtaClick = onBookNow
            )
        }

        items(tiers, key = { it.id }) { tier ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectTier(tier) }
                    .testTag("catalog_tier_${tier.id}"),
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderLight.copy(alpha = 0.8f)),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tier.tintBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_jerigen_card),
                            contentDescription = tier.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = ForestGreen,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tier.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(color = SageMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tier.priceCaption(pricing),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    color = EmeraldPill,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            SoftEcoBadge(
                                text = tier.tag,
                                bg = tier.tintBg,
                                fg = tier.tintFg
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SageMuted
                    )
                }
            }
        }
    }
}

/**
 * Screen 4 (Product Details -> Detail Layanan Jelantah):
 * Mint hero showcase with 3D jerrycan, rating chip, transparent pricing, stepper, and related tiers.
 */
@Composable
fun ServiceDetailScreen(
    tier: BumenServiceTier,
    pricing: PricingConfig,
    onBack: () -> Unit,
    onContinueToBooking: (PricingUnit, Long) -> Unit,
    onSelectOtherTier: (BumenServiceTier) -> Unit
) {
    BackHandler(onBack = onBack)
    var qty by remember(tier.id) { mutableLongStateOf(tier.defaultQty) }
    val otherTiers = remember(pricing, tier.id) {
        buildBumenServiceTiers(pricing).filter { it.id != tier.id }
    }
    val step = if (tier.unit == PricingUnit.JERIGEN) 1L else 10L
    val minQty = if (tier.unit == PricingUnit.JERIGEN) pricing.minJerigen else pricing.minLiters
    val unitPrice = tier.pricePerUnit(pricing)
    val subtotal = unitPrice * qty

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamCanvas)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // Soft Mint Hero Showcase with back button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(MintSoft, MintMist, CreamCanvas)
                        )
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.img_jerigen_card),
                    contentDescription = tier.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 28.dp)
                        .size(210.dp)
                        .clip(RoundedCornerShape(32.dp))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite,
                        shadowElevation = 2.dp
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = ForestGreen)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PureWhite,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = OilGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                tier.rating,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            // Detail Copy Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tier.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = ForestGreen,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    SoftEcoBadge(text = "GRATIS JEMPUT", bg = MintMist, fg = EmeraldPill)
                }

                Text(
                    text = tier.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = SageMuted)
                )

                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = formatRupiah(unitPrice),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMono,
                            color = EmeraldPill,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Text(
                        text = if (tier.unit == PricingUnit.JERIGEN) "/ jerigen (${pricing.litersPerJerigen}L)" else "/ liter",
                        style = MaterialTheme.typography.bodySmall.copy(color = SageMuted),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                Text(
                    text = tier.description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SageMuted,
                        lineHeight = 22.sp
                    )
                )

                // Quality Checklist Pill
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QualityBullet("Bebas air, endapan berat & bahan kimia")
                        QualityBullet("Ditimbang digital di hadapan pelanggan")
                        QualityBullet("Transfer cepat ke rekening atau e-wallet")
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Quantity Stepper + Primary Action matching Screen 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SoftStepperControl(
                        valueText = "$qty ${if (tier.unit == PricingUnit.JERIGEN) "Jrgn" else "L"}",
                        onDecrement = { qty = (qty - step).coerceAtLeast(minQty) },
                        onIncrement = { qty = (qty + step).coerceAtMost(if (tier.unit == PricingUnit.JERIGEN) 500L else 10000L) },
                        minusTag = "detail_qty_minus",
                        plusTag = "detail_qty_plus"
                    )
                    Button(
                        onClick = { onContinueToBooking(tier.unit, qty) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("detail_book_button"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPill)
                    ) {
                        Text(
                            text = "Pesan · ${formatRupiah(subtotal)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Pilihan Layanan Lainnya",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.navigationBarsPadding()
            ) {
                items(otherTiers, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectOtherTier(item) },
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CreamCanvas),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_jerigen_card),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatRupiah(item.pricePerUnit(pricing)),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMono,
                                        color = EmeraldPill,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = PureWhite, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QualityBullet(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPill, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall.copy(color = ForestGreen))
    }
}
