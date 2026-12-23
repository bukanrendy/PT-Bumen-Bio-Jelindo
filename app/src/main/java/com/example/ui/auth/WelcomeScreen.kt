package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.components.EmeraldArrowPillButton
import com.example.ui.theme.CreamCanvas
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LeafLime
import com.example.ui.theme.MintMist
import com.example.ui.theme.MintSoft
import com.example.ui.theme.OilGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SageMuted

/**
 * Welcome / Onboarding screen modeled after the airy mint-cream hero reference,
 * tailored with PT Bumen Bio Jelindo branding and 3D eco cooking oil crate art.
 */
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MintSoft, MintMist, CreamCanvas)
                )
            )
    ) {
        // Full-bleed 3D eco crate hero art decoded off the main thread via Coil
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(R.drawable.img_hero_onboarding)
                .crossfade(true)
                .build(),
            contentDescription = "Ilustrasi kotak penjemputan minyak jelantah PT Bumen Bio Jelindo",
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle top mint wash so dark forest-green headline is razor sharp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MintSoft.copy(alpha = 0.96f),
                            MintMist.copy(alpha = 0.88f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top section: Logo badge, display headline, copy, pill CTA
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.5.dp, LeafLime.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_bumen_mark),
                                contentDescription = "Logo PT Bumen Bio Jelindo",
                                modifier = Modifier.size(32.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "PT Bumen Bio Jelindo",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = ForestGreen,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "Layanan Jelantah Digital",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = SageMuted
                            )
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "Jelantah Dijemput\nLangsung dari\nDapur Anda",
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = ForestGreen,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 40.sp,
                        fontSize = 33.sp
                    )
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Harga transparan, armada cepat & timbangan digital langsung cair ke rekening Anda.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = SageMuted,
                        lineHeight = 22.sp
                    ),
                    modifier = Modifier.fillMaxWidth(0.9f)
                )

                Spacer(Modifier.height(22.dp))

                EmeraldArrowPillButton(
                    text = "Mulai Sekarang",
                    onClick = onGetStarted,
                    modifier = Modifier
                        .widthIn(min = 224.dp)
                        .testTag("welcome_get_started")
                )
            }

            // Bottom social proof pill matching the reference card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(999.dp),
                color = PureWhite.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, PureWhite),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Dipercaya 5.000+ Mitra Dapur & Resto",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = ForestGreen,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.width(68.dp).height(28.dp)) {
                        MiniBadgeCircle(
                            icon = Icons.Rounded.Eco,
                            bg = LeafLime,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                        MiniBadgeCircle(
                            icon = Icons.Rounded.LocalShipping,
                            bg = EmeraldPill,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = 20.dp)
                        )
                        MiniBadgeCircle(
                            icon = Icons.Rounded.Verified,
                            bg = OilGold,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = 40.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBadgeCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(PureWhite)
            .padding(2.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
    }
}
