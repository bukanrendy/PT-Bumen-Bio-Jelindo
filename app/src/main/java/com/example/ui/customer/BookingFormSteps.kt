package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomerType
import com.example.data.OilCondition
import com.example.data.decodeBase64ToBitmap
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg

@Composable
fun BookingStepCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun BookingPhotoPickerCard(
    title: String,
    helper: String,
    base64Image: String?,
    isRequired: Boolean,
    isCompressing: Boolean,
    testTag: String,
    onPickClick: () -> Unit
) {
    val bitmap = remember(base64Image) { decodeBase64ToBitmap(base64Image) }
    val hasPhoto = bitmap != null
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (hasPhoto) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasPhoto) BioGreen.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title + if (isRequired) " *" else " (Opsional)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = helper,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                if (hasPhoto) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Foto terunggah",
                        tint = BioGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            OutlinedButton(
                onClick = onPickClick,
                enabled = !isCompressing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (hasPhoto) BioGreen else MaterialTheme.colorScheme.outline)
            ) {
                if (isCompressing) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = BioGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Mengompres foto...")
                } else {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hasPhoto) "Ganti Foto" else "Pilih Foto",
                        color = BioGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun BookingOtpSection(
    whatsapp: String,
    isOtpVerified: Boolean,
    waRefCode: String? = null,
    verificationId: String?,
    otpCode: String,
    isSendingOtp: Boolean,
    isOtpServiceUnavailable: Boolean = false,
    otpStatusMessage: String?,
    onWhatsappChange: (String) -> Unit,
    onOtpCodeChange: (String) -> Unit,
    onVerifyViaWhatsApp: () -> Unit = {},
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit
) {
    val hasValidLength = whatsapp.filter(Char::isDigit).length >= 9
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = whatsapp,
            onValueChange = onWhatsappChange,
            label = { Text("Nomor WhatsApp Aktif *") },
            placeholder = { Text("Contoh: 081234567890") },
            leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, tint = BioGreen) },
            trailingIcon = {
                if (isOtpVerified) {
                    Icon(Icons.Rounded.VerifiedUser, "Terverifikasi", tint = BioGreen)
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_whatsapp_input")
        )

        if (!isOtpVerified) {
            Button(
                onClick = onVerifyViaWhatsApp,
                enabled = hasValidLength,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("booking_verify_whatsapp_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
            ) {
                Icon(Icons.Rounded.Chat, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (waRefCode == null) "Verifikasi OTP via WhatsApp" else "Buka Ulang Chat WhatsApp",
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!isOtpServiceUnavailable) {
                OutlinedButton(
                    onClick = onSendOtp,
                    enabled = !isSendingOtp && hasValidLength,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("booking_send_otp_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BioGreen.copy(alpha = 0.5f))
                ) {
                    if (isSendingOtp) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = BioGreen, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (verificationId == null) "Atau Kirim OTP SMS" else "Kirim Ulang OTP SMS",
                        color = BioGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (waRefCode != null && !isOtpVerified) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BioGreenLight.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, BioGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Kode Referensi WhatsApp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = BioGreen,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            "Otomatis dilampirkan ke pesanan untuk dicocokkan admin.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BioGreen.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = waRefCode,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMono,
                                color = BioGreen,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }
        }

        if (verificationId != null && !isOtpVerified) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { onOtpCodeChange(it.filter(Char::isDigit).take(6)) },
                    label = { Text("Kode OTP (6 digit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("booking_otp_code_input")
                )
                Button(
                    onClick = onVerifyOtp,
                    enabled = otpCode.length == 6,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("booking_verify_otp_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen)
                ) {
                    Text("Verifikasi", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!otpStatusMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isOtpVerified) BioGreenLight else Color(0xFFFFF4E5),
                border = BorderStroke(
                    1.dp,
                    if (isOtpVerified) BioGreen.copy(alpha = 0.35f) else Color(0xFF9A5B00).copy(alpha = 0.25f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOtpVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (isOtpVerified) BioGreen else Color(0xFF9A5B00),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = otpStatusMessage,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isOtpVerified) BioGreen else Color(0xFF7A4700),
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerTypeSelector(
    selected: CustomerType,
    onSelect: (CustomerType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Jenis Pelanggan *",
            style = MaterialTheme.typography.labelLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CustomerType.entries.forEach { type ->
                val isSelected = selected == type
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(type) },
                    label = { Text(type.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BioGreen,
                        selectedLabelColor = PureWhite
                    ),
                    modifier = Modifier.testTag("customer_type_${type.raw}")
                )
            }
        }
    }
}

@Composable
fun OilConditionSelector(
    selected: OilCondition,
    onSelect: (OilCondition) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Kondisi Minyak Jelantah *",
            style = MaterialTheme.typography.labelLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        )
        OilCondition.entries.forEach { cond ->
            val isSelected = selected == cond
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(cond) }
                    .testTag("oil_condition_${cond.raw}"),
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(
                    if (isSelected) 1.5.dp else 1.dp,
                    if (isSelected) BioGreen else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = cond.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun YesNoSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = BioGreen),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun BookingConsentCheckbox(
    statement: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) },
        shape = RoundedCornerShape(14.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (checked) BioGreen else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = BioGreen),
                modifier = Modifier.testTag(testTag)
            )
            Text(
                text = statement,
                modifier = Modifier.padding(top = 10.dp, end = 8.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
fun BookingSummaryLine(
    label: String,
    value: String,
    mono: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.weight(0.9f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = if (mono) JetBrainsMono else MaterialTheme.typography.bodySmall.fontFamily,
                color = valueColor,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
fun BookingWarningBox(text: String, isError: Boolean = false) {
    val bg = if (isError) StatusErrorBg else Color(0xFFFFF4E5)
    val fg = if (isError) StatusError else Color(0xFF8A4F00)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.WarningAmber, null, tint = fg, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = fg,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
fun BookingStepIndicatorBar(currentStep: Int, labels: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val active = idx == currentStep
            val done = idx < currentStep
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                done || active -> BioGreen
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            }
                        )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (active || done) BioGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BookingDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}
