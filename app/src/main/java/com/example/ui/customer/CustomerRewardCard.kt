package com.example.ui.customer

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.PricingUnit
import com.example.data.buildWhatsAppUrl
import com.example.ui.theme.BioGreen
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite

private const val COINS_PER_JERIGEN = 100L
private const val COINS_PER_LITER = 5L

data class CoinRewardTier(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredCoins: Long,
    val icon: ImageVector
)

private val COIN_REWARD_TIERS = listOf(
    CoinRewardTier(
        id = "bonus_10k",
        title = "Bonus Saldo Rp10.000",
        subtitle = "Langsung ditambahkan ke saldo setelah verifikasi",
        requiredCoins = 500L,
        icon = Icons.Rounded.CardGiftcard
    ),
    CoinRewardTier(
        id = "bonus_rate",
        title = "Bonus Harga +Rp200 / Liter",
        subtitle = "Berlaku untuk penjemputan berikutnya",
        requiredCoins = 1000L,
        icon = Icons.Rounded.TrendingUp
    ),
    CoinRewardTier(
        id = "priority_25k",
        title = "Prioritas Jemput + Voucher Rp25.000",
        subtitle = "Jadwal prioritas & tambahan tunai/saldo",
        requiredCoins = 2500L,
        icon = Icons.Rounded.LocalShipping
    )
)

/**
 * Live Coin Promo Reward card derived strictly from the customer's completed pickup orders.
 * Earns 100 Coin per jerigen or 5 Coin per liter. Zero mock/placeholder balances.
 */
@Composable
fun CustomerRewardCoinCard(
    completedOrders: List<PickupOrder>,
    pricing: PricingConfig,
    customerName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalCoins = remember(completedOrders) {
        completedOrders.sumOf { order ->
            if (order.unit == PricingUnit.JERIGEN) {
                (order.actualJerigen ?: order.estimatedJerigen).coerceAtLeast(0L) * COINS_PER_JERIGEN
            } else {
                (order.actualLiters ?: order.estimatedLiters).coerceAtLeast(0L) * COINS_PER_LITER
            }
        }
    }
    val nextTier = remember(totalCoins) {
        COIN_REWARD_TIERS.firstOrNull { totalCoins < it.requiredCoins } ?: COIN_REWARD_TIERS.last()
    }
    val progress = (totalCoins.toFloat() / nextTier.requiredCoins.toFloat()).coerceIn(0f, 1f)
    val coinsNeeded = (nextTier.requiredCoins - totalCoins).coerceAtLeast(0L)

    fun claimRewardViaWhatsApp(tier: CoinRewardTier) {
        val msg = "Halo Admin PT Bumen Bio Jelindo, saya ${customerName.ifBlank { "pelanggan" }} ingin klaim reward '${tier.title}' dengan saldo $totalCoins Coin (${completedOrders.size} pesanan selesai)."
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(buildWhatsAppUrl(pricing.adminWhatsapp, msg))))
        } catch (_: ActivityNotFoundException) {
            // Gracefully ignore when WhatsApp/browser is unavailable
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_reward_coin_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            // Crisp green gradient header with live Coin balance in PureWhite
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(ForestGreen, BioGreen, EmeraldPill)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = "Coin reward",
                                    tint = PureWhite,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Reward & Promo Coin",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Text(
                                    text = "1 Jerigen = 100 Coin · 1 Liter = 5 Coin",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = PureWhite.copy(alpha = 0.92f),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$totalCoins",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Text(
                                text = "COIN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PureWhite.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }
                    }

                    // Progress toward next reward tier
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = PureWhite,
                            trackColor = PureWhite.copy(alpha = 0.26f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (coinsNeeded == 0L) {
                                    "Semua promo terbuka!"
                                } else {
                                    "$coinsNeeded Coin lagi: ${nextTier.title}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PureWhite.copy(alpha = 0.94f),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$totalCoins/${nextTier.requiredCoins}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            // Reward Tiers list
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (completedOrders.isEmpty()) {
                    Text(
                        text = "Selesaikan penjemputan untuk mulai mengumpulkan Coin promo otomatis.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                COIN_REWARD_TIERS.forEach { tier ->
                    val unlocked = totalCoins >= tier.requiredCoins
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (unlocked) EmeraldPill else MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(
                            1.dp,
                            if (unlocked) EmeraldPill else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = unlocked) { claimRewardViaWhatsApp(tier) }
                            .testTag("reward_tier_${tier.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (unlocked) PureWhite.copy(alpha = 0.22f)
                                            else MaterialTheme.colorScheme.surface
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tier.icon,
                                        contentDescription = null,
                                        tint = if (unlocked) PureWhite else EmeraldPill,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tier.title,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (unlocked) PureWhite else MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tier.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (unlocked) PureWhite.copy(alpha = 0.88f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (unlocked) PureWhite else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (unlocked) ForestGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (unlocked) "Klaim" else "${tier.requiredCoins}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = if (unlocked) MaterialTheme.typography.labelSmall.fontFamily else JetBrainsMono,
                                            color = if (unlocked) ForestGreen else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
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
}
