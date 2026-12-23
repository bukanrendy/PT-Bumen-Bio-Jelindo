package com.example.data

import android.os.Build
import kotlin.math.abs

data class FraudEvaluation(
    val riskLevel: RiskLevel,
    val score: Long,
    val reasons: List<String>,
    val requiresAdminReview: Boolean,
    val isFirstOrder: Boolean,
    val activeOrdersSamePhone: Int,
    val duplicateDetected: Boolean,
    val spamCooldownRemainingSec: Long,
    val flagProblematicHistory: Boolean,
    val cancelledHistoryCount: Int,
    val deviceInfo: String
)

fun normalizeCustomerPhone(raw: String): String {
    val digits = raw.filter(Char::isDigit)
    return when {
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.startsWith("62") -> digits
        digits.isNotBlank() -> "62$digits"
        else -> ""
    }
}

fun isValidIndonesianPhone(raw: String): Boolean {
    val digits = normalizeCustomerPhone(raw)
    return digits.startsWith("628") && digits.length in 10..15
}

fun currentDeviceInfo(): String {
    val maker = Build.MANUFACTURER.orEmpty().trim()
    val model = Build.MODEL.orEmpty().trim()
    val sdk = Build.VERSION.SDK_INT
    return listOf(maker, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Android" } +
        " (API $sdk)"
}

/**
 * Evaluates real order history and booking inputs to detect duplicate orders,
 * spam attempts, problematic phone history, suspicious GPS drift, large volumes,
 * and first-time customers. Never auto-bans based on a single indicator.
 */
fun evaluateOrderRisk(
    whatsappNumber: String,
    phoneOtpVerified: Boolean,
    pickupAddress: String,
    estimatedLiters: Long,
    estimatedJerigen: Long,
    gpsDriftKm: Double,
    oilCondition: OilCondition,
    isMixedWithOther: Boolean,
    oilReadiness: OilReadiness,
    customerOrders: List<PickupOrder>,
    nowMs: Long = System.currentTimeMillis()
): FraudEvaluation {
    val normalizedPhone = normalizeCustomerPhone(whatsappNumber)
    val reasons = mutableListOf<String>()
    var score = 0L

    val completedCount = customerOrders.count { it.orderStatus == OrderStatus.COMPLETED }
    val isFirstOrder = completedCount == 0

    val activeSamePhone = customerOrders.count {
        it.orderStatus.isActive &&
            normalizedPhone.isNotBlank() &&
            normalizeCustomerPhone(it.customerPhone) == normalizedPhone
    }

    val cancelledCount = customerOrders.count {
        it.orderStatus == OrderStatus.CANCELLED || it.orderStatus == OrderStatus.REJECTED
    }
    val rejectedCount = customerOrders.count { it.orderStatus == OrderStatus.REJECTED }
    val flagProblematicHistory = rejectedCount > 0 || cancelledCount >= 2 ||
        customerOrders.any { it.flagProblematicHistory }

    val cleanAddr = pickupAddress.trim().lowercase()
    val duplicateDetected = customerOrders.any { existing ->
        val ageMs = nowMs - (existing.createdAt?.toDate()?.time ?: 0L)
        val within24h = ageMs in 0..(24 * 60 * 60 * 1000L)
        val samePhone = normalizedPhone.isNotBlank() &&
            normalizeCustomerPhone(existing.customerPhone) == normalizedPhone
        val sameAddr = cleanAddr.length >= 6 &&
            existing.pickupAddress.trim().lowercase() == cleanAddr
        val similarVolume = abs(existing.estimatedLiters - estimatedLiters) <= 10L
        within24h && !existing.orderStatus.isTerminal && (samePhone || sameAddr) && similarVolume
    }

    val latestOrderMs = customerOrders.mapNotNull { it.createdAt?.toDate()?.time }.maxOrNull() ?: 0L
    val elapsedSinceLastMs = nowMs - latestOrderMs
    val spamCooldownRemainingSec = if (latestOrderMs > 0L && elapsedSinceLastMs in 0 until ORDER_SPAM_COOLDOWN_MS) {
        ((ORDER_SPAM_COOLDOWN_MS - elapsedSinceLastMs) / 1000L).coerceAtLeast(1L)
    } else 0L

    if (activeSamePhone > 0) {
        score += 40L
        reasons += "Nomor WA masih memiliki $activeSamePhone pesanan aktif."
    }
    if (duplicateDetected) {
        score += 35L
        reasons += "Terdeteksi indikasi pesanan duplikat dalam 24 jam terakhir."
    }
    if (spamCooldownRemainingSec > 0L) {
        score += 30L
        reasons += "Pemesanan beruntun terlalu cepat (jeda keamanan aktif)."
    }
    if (rejectedCount > 0) {
        score += 35L
        reasons += "Riwayat pesanan sebelumnya pernah ditolak admin ($rejectedCount kali)."
    } else if (cancelledCount >= 2) {
        score += 25L
        reasons += "Riwayat pembatalan berulang ($cancelledCount kali)."
    }
    val isLargeVolume = estimatedLiters >= LARGE_VOLUME_LITERS_THRESHOLD ||
        estimatedJerigen >= LARGE_VOLUME_JERIGEN_THRESHOLD
    if (isLargeVolume) {
        score += 30L
        reasons += "Volume besar ($estimatedLiters L / $estimatedJerigen jerigen) wajib verifikasi admin."
    }
    if (isFirstOrder) {
        score += 20L
        reasons += "Pesanan pertama pelanggan baru wajib diverifikasi."
    }
    if (!phoneOtpVerified) {
        score += 15L
        reasons += "Nomor WhatsApp belum terverifikasi OTP (verifikasi manual)."
    }
    if (gpsDriftKm > GPS_DRIFT_THRESHOLD_KM) {
        score += 20L
        reasons += "Pin lokasi berjarak %.1f km dari titik GPS otomatis.".format(gpsDriftKm)
    }
    if (oilCondition.riskPenalty > 0) {
        score += oilCondition.riskPenalty
        reasons += "Kondisi minyak: ${oilCondition.label}."
    }
    if (isMixedWithOther) {
        score += 15L
        reasons += "Pelanggan menandai minyak tercampur air/bahan lain."
    }
    if (oilReadiness == OilReadiness.PREPARING) {
        score += 5L
        reasons += "Minyak masih dipersiapkan saat pemesanan."
    }

    val riskLevel = when {
        score >= 60L -> RiskLevel.HIGH
        score >= 30L -> RiskLevel.MEDIUM
        else -> RiskLevel.LOW
    }

    // First orders, large volumes, and non-LOW risk orders must always be reviewed by admin
    val requiresAdminReview = isFirstOrder || isLargeVolume || riskLevel != RiskLevel.LOW ||
        activeSamePhone > 0 || duplicateDetected || flagProblematicHistory

    return FraudEvaluation(
        riskLevel = riskLevel,
        score = score.coerceAtMost(100L),
        reasons = reasons,
        requiresAdminReview = requiresAdminReview,
        isFirstOrder = isFirstOrder,
        activeOrdersSamePhone = activeSamePhone,
        duplicateDetected = duplicateDetected,
        spamCooldownRemainingSec = spamCooldownRemainingSec,
        flagProblematicHistory = flagProblematicHistory,
        cancelledHistoryCount = cancelledCount,
        deviceInfo = currentDeviceInfo()
    )
}
