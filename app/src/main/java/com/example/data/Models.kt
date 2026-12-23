package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "bukanrendy@gmail.com"
const val DEFAULT_ADMIN_WHATSAPP = "6285697539072"
const val OFFICE_ADDRESS = "Karangsatria, Tambun Utara, Kabupaten Bekasi, Jawa Barat."
const val OFFICE_MAPS_URL =
    "https://www.google.com/maps/search/?api=1&query=PT+Bumen+Bio+Jelindo+Karangsatria+Bekasi"
const val OFFICE_HOURS = "Senin – Sabtu, 08.00 – 17.00 WIB\nMinggu & Libur Nasional: Tutup"
const val OFFICE_WEBSITE_URL = "https://www.bumenbiojelindo.com/"
const val OFFICE_INSTAGRAM_URL = "https://www.instagram.com/bumenbiojelindo/"
const val OFFICE_TIKTOK_URL = "https://www.tiktok.com/search?q=bumenbiojelindo"
const val OFFICE_FACEBOOK_URL = "https://www.facebook.com/share/1APWtdmEPU/"
const val PAYOUT_DISCLAIMER =
    "*Kesalahan transfer atau penginputan nomor rekening bukan tanggung jawab kami. Pastikan data rekening/e-wallet sudah benar."
const val DEFAULT_LAT = -6.2088
const val DEFAULT_LNG = 106.8456

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppRole(val raw: String, val label: String) {
    CUSTOMER("customer", "Pelanggan"),
    DRIVER("driver", "Driver"),
    ADMIN("admin", "Admin");

    companion object {
        fun fromRaw(raw: String?): AppRole =
            entries.firstOrNull { it.raw == raw } ?: CUSTOMER
    }
}

enum class PricingUnit(val raw: String, val label: String) {
    JERIGEN("jerigen", "Jerigen (18L)"),
    LITER("liter", "Liter");

    companion object {
        fun fromRaw(raw: String?): PricingUnit =
            entries.firstOrNull { it.raw == raw } ?: JERIGEN
    }
}

const val BOOKING_CONSENT_STATEMENT =
    "Saya menyatakan bahwa data, jumlah minyak, lokasi, dan foto yang saya berikan adalah benar. Saya bersedia menerima pemeriksaan dan penimbangan aktual oleh petugas Bumen Bio Jelindo."
const val FINAL_PRICE_DISCLAIMER =
    "Harga akhir mengikuti hasil penimbangan aktual dan pemeriksaan kualitas minyak di lokasi."
const val LARGE_VOLUME_LITERS_THRESHOLD = 300L
const val LARGE_VOLUME_JERIGEN_THRESHOLD = 15L
const val GPS_DRIFT_THRESHOLD_KM = 1.0
const val ORDER_SPAM_COOLDOWN_MS = 3 * 60 * 1000L // 3 minutes between new orders

enum class OrderStatus(val raw: String, val label: String, val stepIndex: Int) {
    PENDING_VERIFICATION("pending_verification", "Menunggu verifikasi", 0),
    INFO_REQUESTED("info_requested", "Perlu info tambahan", 0),
    SEARCHING("searching", "Mencari driver", 1),
    DRIVER_FOUND("driver_found", "Driver ditemukan", 2),
    EN_ROUTE("en_route", "Driver menuju lokasi", 3),
    ARRIVED("arrived", "Driver tiba", 4),
    PICKING_UP("picking_up", "Proses penjemputan", 5),
    WEIGHED("weighed", "Penimbangan selesai", 6),
    PAYMENT_PROCESSING("payment_processing", "Pembayaran diproses", 7),
    COMPLETED("completed", "Pesanan selesai", 8),
    REJECTED("rejected", "Ditolak", -1),
    CANCELLED("cancelled", "Dibatalkan", -1);

    val isTerminal: Boolean get() = this == COMPLETED || this == CANCELLED || this == REJECTED
    val isActive: Boolean get() = !isTerminal
    val isDriverEligible: Boolean get() = this == SEARCHING

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.raw == raw } ?: SEARCHING

        val trackingSteps: List<OrderStatus> = listOf(
            PENDING_VERIFICATION,
            SEARCHING,
            DRIVER_FOUND,
            EN_ROUTE,
            ARRIVED,
            PICKING_UP,
            WEIGHED,
            PAYMENT_PROCESSING,
            COMPLETED
        )
    }
}

enum class CustomerType(val raw: String, val label: String) {
    RUMAH_TANGGA("rumah_tangga", "Rumah Tangga"),
    UMKM("umkm", "UMKM"),
    RESTORAN("restoran", "Restoran"),
    CATERING("catering", "Catering"),
    SUPPLIER("supplier", "Supplier"),
    PENGEPUL("pengepul", "Pengepul");

    companion object {
        fun fromRaw(raw: String?): CustomerType =
            entries.firstOrNull { it.raw == raw } ?: RUMAH_TANGGA
    }
}

enum class OilCondition(val raw: String, val label: String, val riskPenalty: Int) {
    MURNI("murni", "Minyak jelantah murni", 0),
    AGAK_KOTOR("agak_kotor", "Minyak agak kotor", 5),
    TERCAMPUR_AIR("tercampur_air", "Minyak tercampur air", 15),
    BAHAN_LAIN("bahan_lain", "Minyak bercampur bahan lain", 20);

    companion object {
        fun fromRaw(raw: String?): OilCondition =
            entries.firstOrNull { it.raw == raw } ?: MURNI
    }
}

enum class OilReadiness(val raw: String, val label: String) {
    READY("ready", "Sudah siap"),
    PREPARING("preparing", "Sedang dipersiapkan");

    companion object {
        fun fromRaw(raw: String?): OilReadiness =
            entries.firstOrNull { it.raw == raw } ?: READY
    }
}

enum class RiskLevel(val raw: String, val label: String, val description: String) {
    LOW("LOW", "LOW RISK", "Pesanan normal"),
    MEDIUM("MEDIUM", "MEDIUM RISK", "Perlu konfirmasi tambahan"),
    HIGH("HIGH", "HIGH RISK", "Ditahan untuk pemeriksaan admin");

    companion object {
        fun fromRaw(raw: String?): RiskLevel =
            entries.firstOrNull { it.raw == raw } ?: LOW
    }
}

enum class VehicleAccess(val raw: String, val label: String) {
    MOTOR_BOX("motor_box", "Motor Box"),
    MOBIL_PICKUP("mobil_pickup", "Mobil Pickup"),
    BLIND_VAN("blind_van", "Blind Van"),
    TRUK_ENGKEL("truk_engkel", "Truk Engkel");

    companion object {
        fun fromRaw(raw: String?): VehicleAccess =
            entries.firstOrNull { it.raw == raw } ?: MOTOR_BOX
    }
}

@Keep
@IgnoreExtraProperties
data class PricingConfig(
    val pricePerLiter: Long = 8500L,
    val pricePerJerigen: Long = 155000L,
    val litersPerJerigen: Long = 18L,
    val minJerigen: Long = 5L,
    val minLiters: Long = 100L,
    val promoBannerTitle: String = "Tukar Jelantah Jadi Cuan!",
    val promoBannerSubtitle: String = "1 Jerigen = 100 Coin · 1 Liter = 5 Coin. Gratis jemput!",
    val adminWhatsapp: String = DEFAULT_ADMIN_WHATSAPP,
    val updatedBy: String = "system",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun toEmailWhitelistKey(email: String): String =
    email.trim().lowercase().replace("@", "_at_").replace(".", "_dot_")

@Keep
@IgnoreExtraProperties
data class DriverWhitelistEntry(
    @DocumentId val id: String = "",
    val email: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String = "",
    val role: String = AppRole.CUSTOMER.raw,
    val vehiclePlate: String = "",
    val vehicleType: String = "",
    val bankName: String = "",
    val bankAccount: String = "",
    val balance: Long = 0L,
    val driverAvailable: Boolean = false,
    val currentLat: Double = DEFAULT_LAT,
    val currentLng: Double = DEFAULT_LNG,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val appRole: AppRole get() = AppRole.fromRaw(role)
    val payoutSummary: String
        get() = if (bankName.isNotBlank() && bankAccount.isNotBlank()) "$bankName · $bankAccount"
        else "Belum diatur"
}

@Keep
@IgnoreExtraProperties
data class DriverPresence(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val vehiclePlate: String = "",
    val vehicleType: String = "",
    val driverAvailable: Boolean = false,
    val currentLat: Double = DEFAULT_LAT,
    val currentLng: Double = DEFAULT_LNG,
    val completedPickups: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PickupOrder(
    @DocumentId val id: String = "",
    val orderCode: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerType: String = CustomerType.RUMAH_TANGGA.raw,
    val phoneOtpVerified: Boolean = false,
    val driverId: String? = null,
    val driverName: String? = null,
    val driverPhotoUrl: String? = null,
    val driverPlate: String? = null,
    val driverVehicle: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val etaMinutes: Long? = null,
    val pickupAddress: String = "",
    val pickupLat: Double = DEFAULT_LAT,
    val pickupLng: Double = DEFAULT_LNG,
    val locationLandmark: String = "",
    val recipientName: String = "",
    val gpsDriftKm: Double = 0.0,
    val gpsDriftConfirmed: Boolean = false,
    val estimatedLiters: Long = 0L,
    val estimatedJerigen: Long = 0L,
    val jerigenSizeLiters: Long = 18L,
    val containerType: String = "Jerigen Plastik",
    val oilCondition: String = OilCondition.MURNI.raw,
    val isFiltered: Boolean = false,
    val isMixedWithOther: Boolean = false,
    val pricingUnit: String = PricingUnit.LITER.raw,
    val appliedPricePerLiter: Long = 8500L,
    val appliedPricePerJerigen: Long = 155000L,
    val estimatedTotal: Long = 0L,
    val scheduleLabel: String = "Lusa (H+2)",
    val preferredTimeSlot: String = "09.00 – 12.00 WIB",
    val personAvailable: Boolean = true,
    val vehicleAccess: String = VehicleAccess.MOTOR_BOX.raw,
    val oilReadiness: String = OilReadiness.READY.raw,
    val notes: String = "",
    val actualLiters: Long? = null,
    val actualJerigen: Long? = null,
    val actualTotal: Long? = null,
    val driverOilCondition: String? = null,
    val driverNotes: String? = null,
    val weighProofBase64: String? = null, // Legacy inline fallback only; new proofs live in /orders/{id}/proofs/*
    val hasWeighProof: Boolean = false,
    val hasBookingProofs: Boolean = false,
    val hasExtraProof: Boolean = false,
    val hasDriverPhotos: Boolean = false,
    val customerApprovedWeigh: Boolean = false,
    val consentAccepted: Boolean = false,
    val deviceInfo: String = "",
    val riskLevel: String = RiskLevel.LOW.raw,
    val riskScore: Long = 0L,
    val riskReasons: List<String> = emptyList(),
    val requiresAdminReview: Boolean = false,
    val isFirstOrder: Boolean = false,
    val flagProblematicHistory: Boolean = false,
    val verificationNote: String = "",
    val rejectionReason: String = "",
    val verifiedBy: String = "",
    val payoutMethod: String = "",
    val payoutProofRef: String? = null,
    val status: String = OrderStatus.PENDING_VERIFICATION.raw,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val unit: PricingUnit get() = PricingUnit.fromRaw(pricingUnit)
    val risk: RiskLevel get() = RiskLevel.fromRaw(riskLevel)
    val customerCategory: CustomerType get() = CustomerType.fromRaw(customerType)
    val oilCond: OilCondition get() = OilCondition.fromRaw(oilCondition)
    val readiness: OilReadiness get() = OilReadiness.fromRaw(oilReadiness)
    val access: VehicleAccess get() = VehicleAccess.fromRaw(vehicleAccess)
}

@Keep
@IgnoreExtraProperties
data class OrderAuditLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val actorId: String = "",
    val actorRole: String = "",
    val actorName: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class VerifiedBookingInput(
    val fullName: String,
    val whatsappNumber: String,
    val phoneOtpVerified: Boolean,
    val customerType: CustomerType,
    val pickupAddress: String,
    val pickupLat: Double,
    val pickupLng: Double,
    val locationLandmark: String,
    val recipientName: String,
    val gpsDriftKm: Double,
    val gpsDriftConfirmed: Boolean,
    val estimatedLiters: Long,
    val estimatedJerigen: Long,
    val jerigenSizeLiters: Long,
    val containerType: String,
    val oilCondition: OilCondition,
    val isFiltered: Boolean,
    val isMixedWithOther: Boolean,
    val pricingUnit: PricingUnit,
    val scheduleLabel: String,
    val preferredTimeSlot: String,
    val personAvailable: Boolean,
    val vehicleAccess: VehicleAccess,
    val oilReadiness: OilReadiness,
    val notes: String,
    val payoutMethod: String,
    val consentAccepted: Boolean,
    val photoJerigenBase64: String,
    val photoOilTransparentBase64: String,
    val photoLocationFrontBase64: String,
    val photoExtraBase64: String? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val txCode: String = "",
    val orderId: String = "",
    val orderCode: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val actualLiters: Long = 0L,
    val actualJerigen: Long = 0L,
    val amount: Long = 0L,
    val payoutMethod: String = "",
    val payoutProofRef: String = "",
    val verifiedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val reqCode: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Long = 0L,
    val payoutMethod: String = "",
    val status: String = "pending", // pending, approved, rejected
    val proofRef: String = "",
    val verifiedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AddressCategory(val raw: String, val label: String) {
    RUMAH("rumah", "Rumah"),
    TOKO("toko", "Toko"),
    RESTORAN("restoran", "Restoran"),
    GUDANG("gudang", "Gudang"),
    LAINNYA("lainnya", "Lainnya");

    companion object {
        fun fromRaw(raw: String?): AddressCategory =
            entries.firstOrNull { it.raw == raw } ?: RUMAH
    }
}

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val category: String = AddressCategory.RUMAH.raw,
    val fullAddress: String = "",
    val landmark: String = "",
    val recipientName: String = "",
    val lat: Double = DEFAULT_LAT,
    val lng: Double = DEFAULT_LNG,
    val isPrimary: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: AddressCategory get() = AddressCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class SupportReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Umum",
    val subject: String = "",
    val message: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null
)

