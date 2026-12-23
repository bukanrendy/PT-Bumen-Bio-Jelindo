package com.example.ui.customer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PAYOUT_DISCLAIMER
import com.example.data.UserProfile
import com.example.data.formatRupiah
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenDark
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.EmeraldPill
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintSoft
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg

private const val MIN_WITHDRAW_AMOUNT = 10_000L
private val QUICK_WITHDRAW_PRESETS = listOf(25_000L, 50_000L, 100_000L, 250_000L, 500_000L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawBottomSheet(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, payoutMethod: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableBalance = profile.balance.coerceAtLeast(0L)
    val canWithdrawAny = availableBalance >= MIN_WITHDRAW_AMOUNT

    var amountText by remember {
        mutableStateOf(if (canWithdrawAny) availableBalance.toString() else "")
    }
    var selectedProvider by remember {
        mutableStateOf(profile.bankName.ifBlank { PAYOUT_PROVIDERS.first() })
    }
    var accountNumber by remember { mutableStateOf(profile.bankAccount) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val isWithdrawAll = canWithdrawAny && parsedAmount == availableBalance
    val remainingBalance = (availableBalance - parsedAmount).coerceAtLeast(0L)
    val isCash = selectedProvider.startsWith("Cash", ignoreCase = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tarik Saldo",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = "Cairkan hasil penjualan minyak jelantah Anda",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Hero Emerald Balance Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp,
                color = ForestGreen
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ForestGreen, BioGreen, EmeraldPill)
                            )
                        )
                        .drawBehind {
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.08f),
                                radius = size.height * 0.85f,
                                center = Offset(size.width * 0.92f, size.height * 0.15f)
                            )
                            drawCircle(
                                color = MintSoft.copy(alpha = 0.10f),
                                radius = size.height * 0.55f,
                                center = Offset(size.width * 0.12f, size.height * 1.05f)
                            )
                        }
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PureWhite.copy(alpha = 0.18f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = PureWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Saldo Tersedia",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = PureWhite.copy(alpha = 0.9f),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PureWhite.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (canWithdrawAny) "Siap Ditarik" else "Min. Rp10.000",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Text(
                            text = formatRupiah(availableBalance),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                letterSpacing = (-0.5).sp
                            )
                        )

                        Text(
                            text = "Biaya admin gratis · Minimal penarikan Rp10.000",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MintSoft
                            )
                        )
                    }
                }
            }

            // Nominal Input Card + Inline "Tarik Semua" button
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Nominal Penarikan",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isWithdrawAll) 2.dp else 1.dp,
                        color = if (isWithdrawAll) BioGreen else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Rp",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = BioGreen
                            )
                        )
                        val rupiahTransformation = remember { ThousandsSeparatorTransformation() }
                        BasicTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                amountText = raw.filter(Char::isDigit).trimStart('0').take(12)
                                errorMsg = null
                            },
                            singleLine = true,
                            visualTransformation = rupiahTransformation,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMono,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(BioGreen),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (amountText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = TextStyle(
                                                fontFamily = JetBrainsMono,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            )
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("withdraw_amount_input")
                        )

                        // Dedicated "Tarik Semua" button right inside the field
                        val allBg by animateColorAsState(
                            targetValue = if (isWithdrawAll) BioGreen else MaterialTheme.colorScheme.primaryContainer,
                            animationSpec = spring(),
                            label = "withdraw_all_bg"
                        )
                        val allFg by animateColorAsState(
                            targetValue = if (isWithdrawAll) PureWhite else BioGreenDark,
                            animationSpec = spring(),
                            label = "withdraw_all_fg"
                        )
                        Surface(
                            onClick = {
                                if (canWithdrawAny) {
                                    amountText = availableBalance.toString()
                                    errorMsg = null
                                } else {
                                    errorMsg = "Saldo minimal Rp10.000 untuk menarik semua."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = allBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("withdraw_all_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isWithdrawAll) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = allFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Semua",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = allFg,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                        }
                    }
                }

                // Quick Preset Chips (including "Tarik Semua")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAmountChip(
                        label = "Tarik Semua",
                        selected = isWithdrawAll,
                        enabled = canWithdrawAny,
                        isPrimary = true,
                        onClick = {
                            amountText = availableBalance.toString()
                            errorMsg = null
                        }
                    )
                    QUICK_WITHDRAW_PRESETS.forEach { preset ->
                        val fitsBalance = preset <= availableBalance
                        QuickAmountChip(
                            label = formatShortRupiah(preset),
                            selected = parsedAmount == preset && fitsBalance,
                            enabled = fitsBalance,
                            isPrimary = false,
                            onClick = {
                                amountText = preset.toString()
                                errorMsg = null
                            }
                        )
                    }
                }

                // Live Remaining Balance Feedback
                AnimatedVisibility(
                    visible = parsedAmount > 0L && parsedAmount <= availableBalance,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BioGreenLight.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isWithdrawAll) {
                                    "Seluruh saldo akan ditarik sekaligus"
                                } else {
                                    "Sisa saldo setelah penarikan"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BioGreenDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = formatRupiah(remainingBalance),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    color = BioGreenDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                }
            }

            // Payout Destination Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Metode Pencairan",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PAYOUT_PROVIDERS.forEach { provider ->
                        val selected = selectedProvider == provider
                        val bg by animateColorAsState(
                            targetValue = if (selected) BioGreen else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            label = "provider_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                            label = "provider_fg"
                        )
                        Surface(
                            onClick = {
                                selectedProvider = provider
                                errorMsg = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) BioGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = providerIcon(provider),
                                    contentDescription = null,
                                    tint = if (selected) PureWhite else BioGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (provider.startsWith("Cash")) "Cash" else provider,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = fg,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !isCash) {
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it; errorMsg = null },
                        label = { Text("Nomor Rekening / $selectedProvider") },
                        placeholder = { Text("Masukkan nomor tujuan pencairan") },
                        leadingIcon = {
                            Icon(
                                imageVector = providerIcon(selectedProvider),
                                contentDescription = null,
                                tint = BioGreen
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BioGreen,
                            cursorColor = BioGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_account_input")
                    )
                }

                AnimatedVisibility(visible = isCash) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Payments, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Dana tunai (Cash) dapat diambil sesuai koordinasi dengan admin setelah verifikasi.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            // Summary Receipt Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryRow(
                        label = "Nominal Penarikan",
                        value = formatRupiah(parsedAmount)
                    )
                    SummaryRow(
                        label = "Biaya Admin",
                        value = "Gratis",
                        valueColor = BioGreen
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimasi Diterima",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = formatRupiah(parsedAmount),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                color = BioGreen
                            )
                        )
                    }
                }
            }

            // Security / Disclaimer Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OilGoldLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(11.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = OilGoldDeep,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = PAYOUT_DISCLAIMER,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = OilGoldDeep
                        )
                    )
                }
            }

            // Validation Error Banner
            AnimatedVisibility(visible = errorMsg != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusErrorBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(11.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = StatusError,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            // Full-width Primary CTA
            Button(
                onClick = {
                    when {
                        parsedAmount < MIN_WITHDRAW_AMOUNT ->
                            errorMsg = "Minimum penarikan saldo adalah Rp10.000."
                        parsedAmount > availableBalance ->
                            errorMsg = "Saldo Anda belum mencukupi."
                        !isCash && accountNumber.trim().length < 5 ->
                            errorMsg = "Masukkan nomor rekening / e-wallet yang valid."
                        else -> {
                            errorMsg = null
                            val method = if (isCash) "Cash (Tunai)" else "$selectedProvider · ${accountNumber.trim()}"
                            onSubmit(parsedAmount, method)
                        }
                    }
                },
                enabled = !isBusy && canWithdrawAny,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BioGreen,
                    disabledContainerColor = BioGreen.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_withdraw_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PureWhite,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Memproses...", color = PureWhite, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = when {
                            !canWithdrawAny -> "Saldo Belum Cukup (Min. Rp10.000)"
                            isWithdrawAll -> "Tarik Semua • ${formatRupiah(parsedAmount)}"
                            parsedAmount > 0L -> "Ajukan Tarik • ${formatRupiah(parsedAmount)}"
                            else -> "Ajukan Penarikan"
                        },
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (canWithdrawAny) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        selected -> BioGreen
        isPrimary && enabled -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.7f else 0.3f)
    }
    val contentColor = when {
        selected -> PureWhite
        isPrimary && enabled -> BioGreenDark
        enabled -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                selected -> BioGreen
                isPrimary && enabled -> BioGreen.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = contentColor,
                    fontWeight = if (selected || isPrimary) FontWeight.ExtraBold else FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMono,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

private fun providerIcon(provider: String): ImageVector = when {
    provider.startsWith("Cash", ignoreCase = true) -> Icons.Rounded.Payments
    provider in listOf("GoPay", "OVO", "DANA") -> Icons.Rounded.Wallet
    else -> Icons.Rounded.AccountBalance
}

private fun formatShortRupiah(amount: Long): String = when {
    amount >= 1_000_000L -> "Rp${amount / 1_000_000L}Jt"
    amount >= 1_000L -> "Rp${amount / 1_000L}rb"
    else -> "Rp$amount"
}

private class ThousandsSeparatorTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val out = StringBuilder()
        val origToTrans = IntArray(raw.length + 1)
        val transToOrigList = mutableListOf<Int>()

        for (i in raw.indices) {
            if (i > 0 && (raw.length - i) % 3 == 0) {
                out.append('.')
                transToOrigList.add(i)
            }
            origToTrans[i] = out.length
            out.append(raw[i])
            transToOrigList.add(i)
        }
        origToTrans[raw.length] = out.length
        transToOrigList.add(raw.length)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, raw.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrigList[offset.coerceIn(0, transToOrigList.lastIndex)]
        }
        return TransformedText(AnnotatedString(out.toString()), mapping)
    }
}
