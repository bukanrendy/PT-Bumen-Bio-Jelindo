package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

private val indonesianLocale = Locale.forLanguageTag("id-ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(indonesianLocale)
    return "Rp${formatter.format(amount)}"
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date: Date = (timestamp ?: Timestamp.now()).toDate()
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesianLocale)
    return sdf.format(date)
}

fun formatShortTime(timestamp: Timestamp?): String {
    val date: Date = (timestamp ?: Timestamp.now()).toDate()
    val sdf = SimpleDateFormat("HH:mm", indonesianLocale)
    return sdf.format(date)
}

fun generateOrderCode(): String {
    val datePart = SimpleDateFormat("yyMMdd", indonesianLocale).format(Date())
    val suffix = (100..999).random()
    return "BBJ-$datePart-$suffix"
}

fun generateTxCode(): String {
    val datePart = SimpleDateFormat("yyMMdd", indonesianLocale).format(Date())
    val suffix = (1000..9999).random()
    return "PAY-$datePart-$suffix"
}

fun generateWithdrawalCode(): String {
    val datePart = SimpleDateFormat("yyMMdd", indonesianLocale).format(Date())
    val suffix = (1000..9999).random()
    return "WD-$datePart-$suffix"
}

data class PickupScheduleOption(
    val label: String,
    val subtitle: String,
    val dateKey: String
)

/**
 * Generates real H+2 working-day pickup options (skipping Sundays).
 */
fun buildHPlus2WorkingDaySchedules(count: Int = 5): List<PickupScheduleOption> {
    val cal = java.util.Calendar.getInstance()
    var addedWorkingDays = 0
    while (addedWorkingDays < 2) {
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        if (cal.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.SUNDAY) {
            addedWorkingDays++
        }
    }
    val dayFmt = SimpleDateFormat("EEE, dd MMM", indonesianLocale)
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", indonesianLocale)
    val results = mutableListOf<PickupScheduleOption>()
    var idx = 0
    while (results.size < count) {
        if (cal.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.SUNDAY) {
            val dateText = dayFmt.format(cal.time)
            val prefix = when (idx) {
                0 -> "Lusa (H+2)"
                1 -> "H+3"
                else -> "H+${idx + 2}"
            }
            results.add(
                PickupScheduleOption(
                    label = "$prefix · $dateText",
                    subtitle = "Penjemputan terjadwal",
                    dateKey = keyFmt.format(cal.time)
                )
            )
            idx++
        }
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
    }
    return results
}

fun normalizeWhatsappDigits(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val normalized = when {
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.startsWith("62") -> digits
        digits.isNotBlank() -> "62$digits"
        else -> DEFAULT_ADMIN_WHATSAPP
    }
    return if (normalized == "6281234567890") DEFAULT_ADMIN_WHATSAPP else normalized
}

fun sanitizePromoSubtitle(raw: String): String {
    val cleaned = raw
        .replace(Regex("""\s*Min\.\s*H\+2[^.!]*[.!]?""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*,?\s*berangkat\s*0?8[.:]30[^.!]*[.!]?""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*0?8[.:]30(\s*WIB)?""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*mulai\s*\d+\s*jerigen[^.!]*[.!]?""", RegexOption.IGNORE_CASE), ".")
        .replace(Regex("""\s*minimal\s*(penjemputan\s*)?\d+\s*(jerigen|liter)[^.!]*[.!]?""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*\.\s*\."""), ".")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
        .trimStart('.', ',')
        .trim()
    return cleaned.ifBlank { "1 Jerigen = 100 Coin · 1 Liter = 5 Coin. Gratis jemput!" }
}

fun formatDisplayWhatsapp(raw: String): String {
    val digits = normalizeWhatsappDigits(raw)
    return "+$digits"
}

fun buildWhatsAppUrl(rawNumber: String, message: String): String {
    val digits = normalizeWhatsappDigits(rawNumber)
    val encoded = android.net.Uri.encode(message)
    return "https://wa.me/$digits?text=$encoded"
}

fun calculateDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return earthRadiusKm * c
}

fun estimateEtaMinutes(distanceKm: Double): Long {
    // Average urban pickup speed ~22 km/h + 2 min prep
    if (distanceKm < 0.15) return 1L
    return max(2L, ((distanceKm / 22.0) * 60.0 + 2.0).roundToLong()).coerceAtMost(120L)
}

fun calculateEstimatedPrice(
    pricing: PricingConfig,
    unit: PricingUnit,
    jerigenCount: Long,
    litersCount: Long
): Long {
    return when (unit) {
        PricingUnit.JERIGEN -> jerigenCount.coerceAtLeast(0L) * pricing.pricePerJerigen
        PricingUnit.LITER -> litersCount.coerceAtLeast(0L) * pricing.pricePerLiter
    }
}

fun calculateActualPrice(
    appliedPricePerLiter: Long,
    appliedPricePerJerigen: Long,
    unit: PricingUnit,
    actualJerigen: Long,
    actualLiters: Long
): Long {
    return when {
        unit == PricingUnit.JERIGEN && actualJerigen > 0L -> actualJerigen * appliedPricePerJerigen
        actualLiters > 0L -> actualLiters * appliedPricePerLiter
        actualJerigen > 0L -> actualJerigen * appliedPricePerJerigen
        else -> 0L
    }
}

suspend fun compressUriToBase64(context: Context, uri: Uri, maxDim: Int = 640, maxBytes: Int = 140_000): String? =
    withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val ratio = minOf(
                maxDim.toFloat() / decoded.width.coerceAtLeast(1),
                maxDim.toFloat() / decoded.height.coerceAtLeast(1),
                1f
            )
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else decoded

            var quality = 78
            val baos = ByteArrayOutputStream()
            do {
                baos.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                quality -= 12
            } while (baos.size() > maxBytes && quality >= 30)

            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= 240_000) encoded else null
        } catch (_: Exception) {
            null
        }
    }

fun decodeBase64ToBitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
