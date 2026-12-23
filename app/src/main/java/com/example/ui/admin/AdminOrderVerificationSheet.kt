package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OrderAuditLog
import com.example.data.OrderStatus
import com.example.data.PickupOrder
import com.example.data.buildHPlus2WorkingDaySchedules
import com.example.data.formatRupiah
import com.example.data.formatTimestamp
import com.example.ui.components.BumenCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.WeighProofImage
import com.example.ui.customer.DetailLine
import com.example.ui.customer.PICKUP_TIME_SLOTS
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg

@Composable
fun AdminOrderVerificationScreen(
    order: PickupOrder,
    allOrders: List<PickupOrder>,
    proofCache: Map<String, String>,
    auditLogs: List<OrderAuditLog>,
    isBusy: Boolean,
    onRequestProof: (proofId: String) -> Unit,
    onApprove: (note: String) -> Unit,
    onRequestInfo: (note: String) -> Unit,
    onReschedule: (dateLabel: String, timeSlot: String, note: String) -> Unit,
    onReject: (reason: String) -> Unit,
    onAssignDriver: () -> Unit,
    onVerifyAndPay: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    LaunchedEffect(order.id, order.hasBookingProofs, order.hasExtraProof, order.hasWeighProof, order.hasDriverPhotos) {
        if (order.hasBookingProofs) {
            onRequestProof("jerigen")
            onRequestProof("oil_transparent")
            onRequestProof("location_front")
        }
        if (order.hasExtraProof) onRequestProof("oil_extra")
        if (order.hasWeighProof) onRequestProof("weigh")
        if (order.hasDriverPhotos) {
            onRequestProof("driver_location")
            onRequestProof("driver_oil")
        }
    }

    val customerHistory = remember(order.customerId, allOrders) {
        val mine = allOrders.filter { it.customerId == order.customerId }
        Triple(
            mine.count { it.orderStatus == OrderStatus.COMPLETED },
            mine.count { it.orderStatus == OrderStatus.CANCELLED },
            mine.count { it.orderStatus == OrderStatus.REJECTED }
        )
    }

    var actionDialog by remember { mutableStateOf<String?>(null) } // "info" | "reschedule" | "reject" | "approve"
    var dialogNote by remember { mutableStateOf("") }
    val schedules = remember { buildHPlus2WorkingDaySchedules(count = 5) }
    var pickedDate by remember { mutableStateOf(order.scheduleLabel.ifBlank { schedules.first().label }) }
    var pickedSlot by remember { mutableStateOf(order.preferredTimeSlot.ifBlank { PICKUP_TIME_SLOTS.first() }) }

    if (actionDialog != null) {
        val mode = actionDialog!!
        AlertDialog(
            onDismissRequest = { actionDialog = null },
            title = {
                Text(
                    when (mode) {
                        "approve" -> "Setujui Pesanan"
                        "info" -> "Minta Informasi Tambahan"
                        "reschedule" -> "Jadwalkan Ulang"
                        else -> "Tolak Pesanan"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (mode == "reschedule") {
                        Text("Tanggal Baru", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            schedules.forEach { opt ->
                                FilterChip(
                                    selected = pickedDate == opt.label,
                                    onClick = { pickedDate = opt.label },
                                    label = { Text(opt.label) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                )
                            }
                        }
                        Text("Slot Jam", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PICKUP_TIME_SLOTS.forEach { slot ->
                                FilterChip(
                                    selected = pickedSlot == slot,
                                    onClick = { pickedSlot = slot },
                                    label = { Text(slot) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BioGreen, selectedLabelColor = PureWhite)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = dialogNote,
                        onValueChange = { dialogNote = it },
                        label = {
                            Text(
                                when (mode) {
                                    "reject" -> "Alasan Penolakan (wajib) *"
                                    "info" -> "Informasi yang Diminta (wajib) *"
                                    else -> "Catatan Verifikasi (opsional)"
                                }
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("admin_verify_note_input")
                    )
                }
            },
            confirmButton = {
                val requiresText = mode == "reject" || mode == "info"
                Button(
                    onClick = {
                        when (mode) {
                            "approve" -> onApprove(dialogNote)
                            "info" -> onRequestInfo(dialogNote)
                            "reschedule" -> onReschedule(pickedDate, pickedSlot, dialogNote)
                            "reject" -> onReject(dialogNote)
                        }
                        dialogNote = ""
                        actionDialog = null
                    },
                    enabled = !isBusy && (!requiresText || dialogNote.trim().length >= 5),
                    colors = ButtonDefaults.buttonColors(containerColor = if (mode == "reject") StatusError else BioGreen)
                ) {
                    Text(
                        when (mode) {
                            "approve" -> "Setujui & Buka ke Driver"
                            "info" -> "Kirim Permintaan"
                            "reschedule" -> "Simpan Jadwal"
                            else -> "Tolak Pesanan"
                        },
                        color = PureWhite
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { actionDialog = null; dialogNote = "" }) { Text("Batal") }
            }
        )
    }

    val all5PayoutGatesPass = order.orderStatus == OrderStatus.PAYMENT_PROCESSING &&
        order.customerApprovedWeigh &&
        ((order.actualLiters ?: 0L) > 0L || (order.actualJerigen ?: 0L) > 0L) &&
        (order.hasWeighProof || !order.weighProofBase64.isNullOrBlank())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_verify_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pemeriksaan ${order.orderCode}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                    Text(formatTimestamp(order.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                }
                StatusBadge(order.orderStatus, modifier = Modifier.padding(end = 8.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Risk & History Card
            item {
                BumenCard(
                    borderColor = when (order.risk) {
                        com.example.data.RiskLevel.HIGH -> StatusError
                        com.example.data.RiskLevel.MEDIUM -> Color(0xFF9A5B00)
                        com.example.data.RiskLevel.LOW -> BioGreen
                    }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Analisis Risiko & Keamanan", style = MaterialTheme.typography.titleMedium)
                            RiskBadge(order.risk, order.riskScore)
                        }
                        DetailLine("Status OTP", if (order.phoneOtpVerified) "Terverifikasi OTP SMS ✓" else "Belum OTP (verifikasi manual)")
                        DetailLine("Riwayat Akun", "${customerHistory.first} selesai · ${customerHistory.second} batal · ${customerHistory.third} ditolak")
                        DetailLine("Selisih GPS", if (order.gpsDriftKm > 0.05) "%.1f km (Konfirmasi: ${if (order.gpsDriftConfirmed) "Ya" else "Tidak"})".format(order.gpsDriftKm) else "Sesuai GPS (< 0.1 km)")
                        if (order.deviceInfo.isNotBlank()) DetailLine("Perangkat", order.deviceInfo)
                        if (order.riskReasons.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = OilGoldLight) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Indikator Terdeteksi:", style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep, fontWeight = FontWeight.Bold))
                                    order.riskReasons.forEach { r ->
                                        Text("• $r", style = MaterialTheme.typography.labelSmall.copy(color = OilGoldDeep))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Customer & Oil Info
            item {
                BumenCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Data Pelanggan & Minyak", style = MaterialTheme.typography.titleMedium)
                        DetailLine("Nama Lengkap", order.customerName)
                        DetailLine("Jenis Pelanggan", order.customerCategory.label)
                        DetailLine("WhatsApp", order.customerPhone.ifBlank { "-" })
                        DetailLine("Penerima", order.recipientName.ifBlank { "-" })
                        DetailLine("Alamat", order.pickupAddress)
                        DetailLine("Patokan", order.locationLandmark.ifBlank { "-" })
                        DetailLine("Estimasi", "${order.estimatedJerigen} jrg (${order.jerigenSizeLiters}L) · ${order.estimatedLiters} L")
                        DetailLine("Wadah & Kondisi", "${order.containerType} · ${order.oilCond.label}")
                        DetailLine("Saring / Campur", "${if (order.isFiltered) "Sudah disaring" else "Belum disaring"} · ${if (order.isMixedWithOther) "Ada campuran" else "Tidak campur"}")
                        DetailLine("Jadwal", "${order.scheduleLabel} (${order.preferredTimeSlot})")
                        DetailLine("Kesiapan & Akses", "${order.readiness.label} · ${order.access.label}")
                        DetailLine("Estimasi Nilai", formatRupiah(order.estimatedTotal))
                        if (order.actualTotal != null) {
                            DetailLine("Aktual Driver", "${order.actualJerigen ?: 0} jrg · ${order.actualLiters ?: 0} L · ${formatRupiah(order.actualTotal)}")
                            DetailLine("Persetujuan Timbang", if (order.customerApprovedWeigh) "Disetujui pelanggan ✓" else "Menunggu pelanggan")
                        }
                        if (order.verificationNote.isNotBlank()) DetailLine("Catatan Admin", order.verificationNote)
                        if (order.rejectionReason.isNotBlank()) DetailLine("Alasan Tolak", order.rejectionReason)
                    }
                }
            }

            // Photos Section
            item {
                BumenCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Bukti Foto Pelanggan & Driver", style = MaterialTheme.typography.titleMedium)
                        ProofSlot("Foto Jerigen (Pelanggan)", proofCache["${order.id}_jerigen"])
                        ProofSlot("Foto Minyak Transparan (Pelanggan)", proofCache["${order.id}_oil_transparent"])
                        ProofSlot("Foto Depan Lokasi (Pelanggan)", proofCache["${order.id}_location_front"])
                        if (order.hasExtraProof) ProofSlot("Foto Tambahan (Pelanggan)", proofCache["${order.id}_oil_extra"])
                        if (order.hasDriverPhotos || order.hasWeighProof) {
                            ProofSlot("Foto Lokasi (Driver)", proofCache["${order.id}_driver_location"])
                            ProofSlot("Foto Kondisi Minyak (Driver)", proofCache["${order.id}_driver_oil"])
                            ProofSlot("Foto Timbangan (Driver)", order.weighProofBase64 ?: proofCache["${order.id}_weigh"] ?: proofCache[order.id])
                        }
                    }
                }
            }

            // Admin Actions
            if (!order.orderStatus.isTerminal) {
                item {
                    BumenCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Keputusan Verifikasi Admin", style = MaterialTheme.typography.titleMedium)
                            if (order.orderStatus == OrderStatus.PENDING_VERIFICATION || order.orderStatus == OrderStatus.INFO_REQUESTED) {
                                Button(
                                    onClick = { actionDialog = "approve" },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_approve_order_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Setujui & Rilis ke Driver", color = PureWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { actionDialog = "info" },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_request_info_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Minta Info")
                                }
                                OutlinedButton(
                                    onClick = { actionDialog = "reschedule" },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_reschedule_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Jadwal Ulang")
                                }
                            }
                            if (order.orderStatus == OrderStatus.SEARCHING || order.orderStatus == OrderStatus.DRIVER_FOUND) {
                                OutlinedButton(
                                    onClick = onAssignDriver,
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tugaskan Driver", color = BioGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = onVerifyAndPay,
                                enabled = !isBusy && all5PayoutGatesPass,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_payout_gated_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = BioGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    if (all5PayoutGatesPass) "Verifikasi & Cairkan Pembayaran"
                                    else "Pembayaran Terkunci (Tunggu 5 Syarat)",
                                    color = PureWhite
                                )
                            }
                            OutlinedButton(
                                onClick = { actionDialog = "reject" },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_reject_order_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusError)
                            ) {
                                Icon(Icons.Rounded.Block, null, tint = StatusError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tolak Pesanan (Wajib Alasan)", color = StatusError, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Immutable Audit Log
            item {
                BumenCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, null, tint = BioGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Riwayat Audit Permanen", style = MaterialTheme.typography.titleMedium)
                        }
                        if (auditLogs.isEmpty()) {
                            Text("Belum ada catatan audit tambahan.", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                        } else {
                            auditLogs.forEach { log ->
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                        }
                                        Text(log.note, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProofSlot(label: String, base64: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        if (!base64.isNullOrBlank()) {
            WeighProofImage(base64)
        } else {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                Text(
                    "Foto sedang dimuat / belum diunggah.",
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}
