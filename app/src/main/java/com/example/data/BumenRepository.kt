package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BumenRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    companion object {
        const val DEFAULT_PAGE_SIZE = 20L
        const val ADMIN_PAGE_SIZE = 25L
        const val USERS_PAGE_SIZE = 30L
        const val AVAILABLE_DRIVERS_LIMIT = 30L
        const val ALL_DRIVERS_LIMIT = 50L
        const val WHITELIST_LIMIT = 100L
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> Flow<T>.logOnError(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- PRICING (Public, NO PII) ---

    fun observePricing(): Flow<PricingConfig> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("pricing").document("current")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(PricingConfig::class.java, estimate) ?: PricingConfig()
            }
            .logOnError(uid, OperationType.GET, "pricing/current")
    }

    suspend fun savePricing(config: PricingConfig): Result<Unit> {
        val path = "pricing/current"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "pricePerLiter" to config.pricePerLiter.coerceIn(1000L, 500_000L),
                "pricePerJerigen" to config.pricePerJerigen.coerceIn(10_000L, 5_000_000L),
                "litersPerJerigen" to config.litersPerJerigen.coerceIn(1L, 200L),
                "minJerigen" to config.minJerigen.coerceIn(1L, 100L),
                "minLiters" to config.minLiters.coerceIn(1L, 10_000L),
                "promoBannerTitle" to config.promoBannerTitle.trim().take(120),
                "promoBannerSubtitle" to config.promoBannerSubtitle.trim().take(240),
                "adminWhatsapp" to normalizeWhatsappDigits(config.adminWhatsapp).take(32),
                "updatedBy" to (auth.currentUser?.email ?: uid).take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("pricing").document("current").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PRIVATE DRIVER WHITELIST (Replaces driverEmails PII in pricing/current) ---

    fun observeDriverWhitelist(): Flow<List<DriverWhitelistEntry>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("driver_whitelist")
            .limit(WHITELIST_LIMIT)
            .snapshots()
            .map { snap -> snap.toObjects(DriverWhitelistEntry::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "driver_whitelist")
    }

    suspend fun syncDriverWhitelist(emailsCsv: String): Result<Unit> {
        val path = "driver_whitelist"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val desired = emailsCsv.split(",", ";", "\n")
                .map { it.trim().lowercase() }
                .filter { it.length >= 3 && it.contains("@") && it.contains(".") }
                .distinct()
                .take(100)
                .associateBy { toEmailWhitelistKey(it) }

            val existingSnap = db.collection("driver_whitelist").limit(WHITELIST_LIMIT).get().await()
            val existingIds = existingSnap.documents.map { it.id }.toSet()

            val batch = db.batch()
            // Remove entries no longer listed
            (existingIds - desired.keys).forEach { removedKey ->
                batch.delete(db.collection("driver_whitelist").document(removedKey))
            }
            // Add or refresh listed entries
            desired.forEach { (key, normalizedEmail) ->
                if (key !in existingIds) {
                    batch.set(
                        db.collection("driver_whitelist").document(key),
                        mapOf(
                            "email" to normalizedEmail.take(128),
                            "updatedBy" to adminLabel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- USER PROFILES ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, estimate) }
            .logOnError(uid, OperationType.GET, "users/$uid")

    fun observeAllUsers(limit: Long = USERS_PAGE_SIZE): Flow<List<UserProfile>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("users")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "users")
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?,
        requestedRole: AppRole
    ): Result<UserProfile> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun berubah." }
            val ref = db.collection("users").document(uid)
            val normalizedEmail = email.trim().lowercase()
            val canCheckWhitelist = auth.currentUser?.isEmailVerified == true &&
                normalizedEmail.contains("@") && normalizedEmail.contains(".")

            // Fetch user doc and private driver whitelist check in parallel
            val (snap, isRegisteredDriver) = coroutineScope {
                val userDeferred = async { ref.get().await() }
                val whitelistDeferred = async {
                    if (canCheckWhitelist) {
                        try {
                            db.collection("driver_whitelist")
                                .document(toEmailWhitelistKey(normalizedEmail))
                                .get()
                                .await()
                                .exists()
                        } catch (_: Exception) {
                            false
                        }
                    } else false
                }
                userDeferred.await() to whitelistDeferred.await()
            }

            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, estimate) ?: UserProfile(uid = uid)
                val targetRole = when {
                    isCurrentUserAdmin() -> AppRole.ADMIN.raw
                    isRegisteredDriver -> AppRole.DRIVER.raw
                    existing.appRole == AppRole.ADMIN -> AppRole.ADMIN.raw
                    existing.appRole == AppRole.DRIVER && requestedRole == AppRole.CUSTOMER -> AppRole.DRIVER.raw
                    requestedRole == AppRole.ADMIN -> existing.role
                    requestedRole == AppRole.DRIVER && !isRegisteredDriver -> existing.role
                    else -> requestedRole.raw
                }
                if (existing.role != targetRole) {
                    ref.update(
                        mapOf(
                            "role" to targetRole,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    return Result.success(existing.copy(role = targetRole))
                }
                return Result.success(existing)
            }

            val safeRole = when {
                isCurrentUserAdmin() -> AppRole.ADMIN.raw
                isRegisteredDriver -> AppRole.DRIVER.raw
                else -> AppRole.CUSTOMER.raw
            }
            val cleanName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Pengguna BBJ" } }.take(80)
            val payload = mutableMapOf<String, Any?>(
                "uid" to uid,
                "displayName" to cleanName,
                "email" to email.take(128),
                "photoUrl" to photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                "phone" to "",
                "role" to safeRole,
                "vehiclePlate" to "",
                "vehicleType" to "",
                "bankName" to "",
                "bankAccount" to "",
                "balance" to 0L,
                "driverAvailable" to false,
                "currentLat" to DEFAULT_LAT,
                "currentLng" to DEFAULT_LNG,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            ref.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    uid = uid,
                    displayName = cleanName,
                    email = email.take(128),
                    photoUrl = photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    role = safeRole
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        displayName: String,
        phone: String,
        bankName: String,
        bankAccount: String,
        vehiclePlate: String,
        vehicleType: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid || isCurrentUserAdmin()) { "Tidak diizinkan memperbarui profil ini." }
            val cleanName = displayName.trim().ifBlank { "Pengguna BBJ" }.take(80)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(30),
                    "bankName" to bankName.trim().take(40),
                    "bankAccount" to bankAccount.trim().take(60),
                    "vehiclePlate" to vehiclePlate.trim().uppercase().take(30),
                    "vehicleType" to vehicleType.trim().take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchUserRole(uid: String, targetRole: AppRole): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun tidak cocok." }
            if (targetRole == AppRole.ADMIN && !isCurrentUserAdmin()) {
                return Result.failure(IllegalStateException("Akun Anda bukan admin terdaftar."))
            }
            if (targetRole == AppRole.DRIVER && !isCurrentUserAdmin()) {
                val email = auth.currentUser?.email.orEmpty().trim().lowercase()
                val verified = auth.currentUser?.isEmailVerified == true
                val allowed = verified && email.contains("@") && email.contains(".") &&
                    db.collection("driver_whitelist")
                        .document(toEmailWhitelistKey(email))
                        .get()
                        .await()
                        .exists()
                if (!allowed) {
                    return Result.failure(
                        IllegalStateException("Email Anda belum didaftarkan sebagai driver oleh Admin.")
                    )
                }
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "role" to targetRole.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DRIVER PRESENCE (Atomic Batch Writes, Zero Redundant Reads on GPS Ticks) ---

    fun observeAvailableDrivers(limit: Long = AVAILABLE_DRIVERS_LIMIT): Flow<List<DriverPresence>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("drivers")
            .whereEqualTo("driverAvailable", true)
            .limit(limit)
            .snapshots()
            .map { it.toObjects(DriverPresence::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "drivers")
    }

    fun observeAllDrivers(limit: Long = ALL_DRIVERS_LIMIT): Flow<List<DriverPresence>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("drivers")
            .limit(limit)
            .snapshots()
            .map { it.toObjects(DriverPresence::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "drivers")
    }

    fun observeDriverPresence(driverId: String): Flow<DriverPresence?> =
        db.collection("drivers").document(driverId)
            .snapshots()
            .map { it.toObject(DriverPresence::class.java, estimate) }
            .logOnError(driverId, OperationType.GET, "drivers/$driverId")

    /**
     * Atomically updates both users/{uid} and drivers/{uid} in a single WriteBatch.
     */
    suspend fun saveDriverFleetAndPresence(
        profile: UserProfile,
        displayName: String,
        phone: String,
        vehiclePlate: String,
        vehicleType: String,
        available: Boolean,
        lat: Double,
        lng: Double,
        isKnownExistingPresence: Boolean
    ): Result<Unit> {
        val uid = profile.uid
        val path = "drivers/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi driver tidak cocok." }
            val driverRef = db.collection("drivers").document(uid)
            val userRef = db.collection("users").document(uid)
            val exists = if (isKnownExistingPresence) true else driverRef.get().await().exists()

            val safeLat = lat.coerceIn(-90.0, 90.0)
            val safeLng = lng.coerceIn(-180.0, 180.0)
            val cleanName = displayName.trim().ifBlank { "Driver BBJ" }.take(80)
            val cleanPhone = phone.trim().take(30)
            val cleanPlate = vehiclePlate.trim().uppercase().ifBlank { "B 0000 BBJ" }.take(30)
            val cleanVehicle = vehicleType.trim().ifBlank { "Motor Box" }.take(50)

            val batch = db.batch()
            if (exists) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to cleanName,
                    "photoUrl" to profile.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "vehiclePlate" to cleanPlate,
                    "vehicleType" to cleanVehicle,
                    "driverAvailable" to available,
                    "currentLat" to safeLat,
                    "currentLng" to safeLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.update(driverRef, updates)
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "driverId" to uid,
                    "displayName" to cleanName,
                    "photoUrl" to profile.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "vehiclePlate" to cleanPlate,
                    "vehicleType" to cleanVehicle,
                    "driverAvailable" to available,
                    "currentLat" to safeLat,
                    "currentLng" to safeLng,
                    "completedPickups" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(driverRef, payload)
            }
            batch.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "phone" to cleanPhone,
                    "vehiclePlate" to cleanPlate,
                    "vehicleType" to cleanVehicle,
                    "driverAvailable" to available,
                    "currentLat" to safeLat,
                    "currentLng" to safeLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertDriverPresence(
        profile: UserProfile,
        available: Boolean,
        lat: Double,
        lng: Double,
        isKnownExisting: Boolean = false
    ): Result<Unit> {
        val uid = profile.uid
        val path = "drivers/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi driver tidak cocok." }
            val ref = db.collection("drivers").document(uid)
            val userRef = db.collection("users").document(uid)
            val exists = if (isKnownExisting) true else ref.get().await().exists()

            val safeLat = lat.coerceIn(-90.0, 90.0)
            val safeLng = lng.coerceIn(-180.0, 180.0)
            val cleanName = profile.displayName.ifBlank { "Driver BBJ" }.take(80)
            val cleanPlate = profile.vehiclePlate.ifBlank { "B 0000 BBJ" }.take(30)
            val cleanVehicle = profile.vehicleType.ifBlank { "Motor Box" }.take(50)

            val batch = db.batch()
            if (exists) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to cleanName,
                    "photoUrl" to profile.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "vehiclePlate" to cleanPlate,
                    "vehicleType" to cleanVehicle,
                    "driverAvailable" to available,
                    "currentLat" to safeLat,
                    "currentLng" to safeLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.update(ref, updates)
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "driverId" to uid,
                    "displayName" to cleanName,
                    "photoUrl" to profile.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "vehiclePlate" to cleanPlate,
                    "vehicleType" to cleanVehicle,
                    "driverAvailable" to available,
                    "currentLat" to safeLat,
                    "currentLng" to safeLng,
                    "completedPickups" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(ref, payload)
            }
            batch.update(
                userRef,
                mapOf(
                    "driverAvailable" to available,
                    "currentLat" to safeLat,
                    "currentLng" to safeLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS (Server-ordered + Paginated via Composite Indexes) ---

    fun observeCustomerOrders(customerId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<PickupOrder>> =
        db.collection("orders")
            .whereEqualTo("customerId", customerId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PickupOrder::class.java, estimate) }
            .logOnError(customerId, OperationType.LIST, "orders")

    fun observeDriverAssignedOrders(driverId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<PickupOrder>> =
        db.collection("orders")
            .whereEqualTo("driverId", driverId)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PickupOrder::class.java, estimate) }
            .logOnError(driverId, OperationType.LIST, "orders")

    fun observeSearchingOrders(driverId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<PickupOrder>> =
        db.collection("orders")
            .whereEqualTo("status", OrderStatus.SEARCHING.raw)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PickupOrder::class.java, estimate) }
            .logOnError(driverId, OperationType.LIST, "orders")

    fun observeAllOrders(limit: Long = ADMIN_PAGE_SIZE): Flow<List<PickupOrder>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PickupOrder::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "orders")
    }

    /**
     * Lazy-loads any proof photo from /orders/{orderId}/proofs/{proofId}
     * Valid proofIds: jerigen, oil_transparent, location_front, oil_extra, weigh, driver_location, driver_oil
     */
    suspend fun fetchOrderProof(orderId: String, proofId: String): String? {
        if (orderId.isBlank() || proofId.isBlank()) return null
        return try {
            val snap = db.collection("orders")
                .document(orderId)
                .collection("proofs")
                .document(proofId)
                .get()
                .await()
            snap.getString("imageBase64")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "orders/$orderId/proofs/$proofId")
            null
        }
    }

    suspend fun fetchWeighProof(orderId: String): String? = fetchOrderProof(orderId, "weigh")

    fun observeOrderAuditLogs(orderId: String, limit: Long = 30L): Flow<List<OrderAuditLog>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("orders")
            .document(orderId)
            .collection("audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(OrderAuditLog::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "orders/$orderId/audit_logs")
    }

    private fun auditLogPayload(
        action: String,
        actorId: String,
        actorRole: String,
        actorName: String,
        note: String
    ): Map<String, Any> = mapOf(
        "action" to action.take(60),
        "actorId" to actorId.take(128),
        "actorRole" to actorRole.take(20),
        "actorName" to actorName.ifBlank { "Petugas BBJ" }.take(80),
        "note" to note.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp()
    )

    suspend fun createVerifiedOrder(
        profile: UserProfile,
        pricing: PricingConfig,
        input: VerifiedBookingInput,
        evaluation: FraudEvaluation
    ): Result<String> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            check(uid == profile.uid) { "Sesi akun berubah." }
            val cleanName = input.fullName.trim()
            require(cleanName.length >= 3) { "Nama lengkap wajib diisi minimal 3 karakter." }
            require(isValidIndonesianPhone(input.whatsappNumber)) { "Nomor WhatsApp aktif tidak valid." }
            val cleanAddr = input.pickupAddress.trim()
            require(cleanAddr.length >= 8) { "Alamat lengkap minimal 8 karakter." }
            require(input.recipientName.trim().length >= 2) { "Nama penerima di lokasi wajib diisi." }
            require(input.locationLandmark.trim().length >= 3) { "Patokan lokasi wajib diisi." }
            require(input.consentAccepted) { "Anda wajib menyetujui pernyataan kebenaran data dan penimbangan aktual." }
            require(input.photoJerigenBase64.isNotBlank() && input.photoJerigenBase64.length <= 249_000) {
                "Foto seluruh jerigen wajib diunggah."
            }
            require(input.photoOilTransparentBase64.isNotBlank() && input.photoOilTransparentBase64.length <= 249_000) {
                "Foto kondisi minyak dalam wadah transparan wajib diunggah."
            }
            require(input.photoLocationFrontBase64.isNotBlank() && input.photoLocationFrontBase64.length <= 249_000) {
                "Foto depan lokasi penjemputan wajib diunggah."
            }
            val minJ = pricing.minJerigen.coerceAtLeast(5L)
            val minL = pricing.minLiters.coerceAtLeast(100L)
            require(input.estimatedJerigen >= minJ || input.estimatedLiters >= minL) {
                "Minimum penjemputan adalah $minJ jerigen atau $minL liter."
            }

            val safeLiters = input.estimatedLiters.coerceIn(0L, 100_000L)
            val safeJerigen = input.estimatedJerigen.coerceIn(0L, 10_000L)
            val estTotal = calculateEstimatedPrice(pricing, input.pricingUnit, safeJerigen, safeLiters)
            val docRef = db.collection("orders").document()
            path = docRef.path
            val orderCode = generateOrderCode()
            val validExtra = input.photoExtraBase64?.takeIf { it.isNotBlank() && it.length <= 249_000 }
            val initialStatus = if (evaluation.requiresAdminReview || evaluation.riskLevel != RiskLevel.LOW) {
                OrderStatus.PENDING_VERIFICATION.raw
            } else {
                OrderStatus.SEARCHING.raw
            }

            val payload = mapOf(
                "orderCode" to orderCode,
                "customerId" to uid,
                "customerName" to cleanName.take(80),
                "customerPhone" to normalizeCustomerPhone(input.whatsappNumber).take(30),
                "customerType" to input.customerType.raw,
                "phoneOtpVerified" to input.phoneOtpVerified,
                "pickupAddress" to cleanAddr.take(300),
                "pickupLat" to input.pickupLat.coerceIn(-90.0, 90.0),
                "pickupLng" to input.pickupLng.coerceIn(-180.0, 180.0),
                "locationLandmark" to input.locationLandmark.trim().take(200),
                "recipientName" to input.recipientName.trim().take(80),
                "gpsDriftKm" to input.gpsDriftKm.coerceIn(0.0, 5000.0),
                "gpsDriftConfirmed" to input.gpsDriftConfirmed,
                "estimatedLiters" to safeLiters,
                "estimatedJerigen" to safeJerigen,
                "jerigenSizeLiters" to input.jerigenSizeLiters.coerceIn(1L, 200L),
                "containerType" to input.containerType.trim().ifBlank { "Jerigen Plastik" }.take(60),
                "oilCondition" to input.oilCondition.raw,
                "isFiltered" to input.isFiltered,
                "isMixedWithOther" to input.isMixedWithOther,
                "pricingUnit" to input.pricingUnit.raw,
                "appliedPricePerLiter" to pricing.pricePerLiter,
                "appliedPricePerJerigen" to pricing.pricePerJerigen,
                "estimatedTotal" to estTotal,
                "scheduleLabel" to input.scheduleLabel.ifBlank { "Lusa (H+2)" }.take(80),
                "preferredTimeSlot" to input.preferredTimeSlot.ifBlank { "09.00 – 12.00 WIB" }.take(50),
                "personAvailable" to input.personAvailable,
                "vehicleAccess" to input.vehicleAccess.raw,
                "oilReadiness" to input.oilReadiness.raw,
                "notes" to input.notes.trim().take(500),
                "hasWeighProof" to false,
                "hasBookingProofs" to true,
                "hasExtraProof" to (validExtra != null),
                "hasDriverPhotos" to false,
                "customerApprovedWeigh" to false,
                "consentAccepted" to true,
                "deviceInfo" to evaluation.deviceInfo.take(120),
                "riskLevel" to evaluation.riskLevel.raw,
                "riskScore" to evaluation.score.coerceIn(0L, 100L),
                "riskReasons" to evaluation.reasons.take(12).map { it.take(180) },
                "requiresAdminReview" to evaluation.requiresAdminReview,
                "isFirstOrder" to evaluation.isFirstOrder,
                "flagProblematicHistory" to evaluation.flagProblematicHistory,
                "verificationNote" to "",
                "rejectionReason" to "",
                "verifiedBy" to "",
                "payoutMethod" to input.payoutMethod.ifBlank { profile.payoutSummary }.take(100),
                "status" to initialStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(docRef, payload)

            fun stageProof(proofId: String, imageBase64: String) {
                batch.set(
                    docRef.collection("proofs").document(proofId),
                    mapOf(
                        "customerId" to uid,
                        "driverId" to "",
                        "imageBase64" to imageBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            stageProof("jerigen", input.photoJerigenBase64)
            stageProof("oil_transparent", input.photoOilTransparentBase64)
            stageProof("location_front", input.photoLocationFrontBase64)
            if (validExtra != null) {
                stageProof("oil_extra", validExtra)
            }

            val logRef = docRef.collection("audit_logs").document()
            batch.set(
                logRef,
                auditLogPayload(
                    action = "order_created",
                    actorId = uid,
                    actorRole = "customer",
                    actorName = cleanName,
                    note = "Pesanan dibuat · Risiko ${evaluation.riskLevel.label} (${evaluation.score}) · ${evaluation.deviceInfo}"
                )
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resubmitOrderInfoByCustomer(order: PickupOrder, note: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val cleanNote = note.trim().take(400)
            require(cleanNote.length >= 3) { "Mohon tulis informasi tambahan yang diminta admin." }
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "notes" to (if (order.notes.isBlank()) cleanNote else "${order.notes}\n[Info Tambahan]: $cleanNote").take(500),
                    "status" to OrderStatus.PENDING_VERIFICATION.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "customer_info_submitted",
                    actorId = uid,
                    actorRole = "customer",
                    actorName = order.customerName,
                    note = cleanNote
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val orderRef = db.collection("orders").document(orderId)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.CANCELLED.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "order_cancelled",
                    actorId = uid,
                    actorRole = "customer",
                    actorName = auth.currentUser?.displayName ?: "Pelanggan",
                    note = "Pesanan dibatalkan oleh pelanggan."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveWeighingByCustomer(orderId: String, payoutMethod: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val orderRef = db.collection("orders").document(orderId)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "customerApprovedWeigh" to true,
                    "payoutMethod" to payoutMethod.ifBlank { "Transfer Bank" }.take(100),
                    "status" to OrderStatus.PAYMENT_PROCESSING.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "customer_approved_weigh",
                    actorId = uid,
                    actorRole = "customer",
                    actorName = auth.currentUser?.displayName ?: "Pelanggan",
                    note = "Pelanggan menyetujui hasil timbangan aktual."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN VERIFICATION ACTIONS ---

    suspend fun approveOrderByAdmin(order: PickupOrder, note: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val cleanNote = note.trim().ifBlank { "Disetujui admin dan siap dijadwalkan ke driver." }.take(300)
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.SEARCHING.raw,
                    "verificationNote" to cleanNote,
                    "verifiedBy" to adminLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "admin_approved",
                    actorId = uid,
                    actorRole = "admin",
                    actorName = adminLabel,
                    note = cleanNote
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestOrderInfoByAdmin(order: PickupOrder, note: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val cleanNote = note.trim()
            require(cleanNote.length >= 5) { "Tuliskan informasi tambahan yang dibutuhkan dari pelanggan." }
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.INFO_REQUESTED.raw,
                    "verificationNote" to cleanNote.take(300),
                    "verifiedBy" to adminLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "admin_requested_info",
                    actorId = uid,
                    actorRole = "admin",
                    actorName = adminLabel,
                    note = cleanNote
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rescheduleOrderByAdmin(
        order: PickupOrder,
        newScheduleLabel: String,
        newTimeSlot: String,
        note: String
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val cleanNote = note.trim().ifBlank { "Jadwal disesuaikan ke $newScheduleLabel ($newTimeSlot)." }.take(300)
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "scheduleLabel" to newScheduleLabel.trim().take(80),
                    "preferredTimeSlot" to newTimeSlot.trim().take(50),
                    "verificationNote" to cleanNote,
                    "verifiedBy" to adminLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "admin_rescheduled",
                    actorId = uid,
                    actorRole = "admin",
                    actorName = adminLabel,
                    note = cleanNote
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectOrderByAdmin(order: PickupOrder, reason: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val cleanReason = reason.trim()
            require(cleanReason.length >= 5) { "Alasan penolakan wajib diisi minimal 5 karakter." }
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.REJECTED.raw,
                    "rejectionReason" to cleanReason.take(300),
                    "flagProblematicHistory" to true,
                    "verifiedBy" to adminLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "admin_rejected",
                    actorId = uid,
                    actorRole = "admin",
                    actorName = adminLabel,
                    note = cleanReason
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptOrderByDriver(
        order: PickupOrder,
        driver: DriverPresence
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == driver.driverId) { "Sesi driver tidak cocok." }
            require(order.orderStatus == OrderStatus.SEARCHING) {
                "Pesanan belum disetujui admin untuk penjemputan."
            }
            val distKm = calculateDistanceKm(driver.currentLat, driver.currentLng, order.pickupLat, order.pickupLng)
            val eta = estimateEtaMinutes(distKm)
            val updates = mutableMapOf<String, Any?>(
                "driverId" to driver.driverId,
                "driverName" to driver.displayName.take(80),
                "driverPhotoUrl" to driver.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                "driverPlate" to driver.vehiclePlate.take(30),
                "driverVehicle" to driver.vehicleType.take(50),
                "driverLat" to driver.currentLat.coerceIn(-90.0, 90.0),
                "driverLng" to driver.currentLng.coerceIn(-180.0, 180.0),
                "etaMinutes" to eta,
                "status" to OrderStatus.DRIVER_FOUND.raw,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(orderRef, updates)
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "driver_accepted",
                    actorId = uid,
                    actorRole = "driver",
                    actorName = driver.displayName,
                    note = "Driver menerima pesanan (${driver.vehicleType} · ${driver.vehiclePlate})."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignDriverByAdmin(
        order: PickupOrder,
        driver: DriverPresence
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            require(order.orderStatus == OrderStatus.SEARCHING || order.orderStatus == OrderStatus.DRIVER_FOUND) {
                "Setujui pesanan terlebih dahulu sebelum menugaskan driver."
            }
            val distKm = calculateDistanceKm(driver.currentLat, driver.currentLng, order.pickupLat, order.pickupLng)
            val eta = estimateEtaMinutes(distKm)
            val updates = mutableMapOf<String, Any?>(
                "driverId" to driver.driverId,
                "driverName" to driver.displayName.take(80),
                "driverPhotoUrl" to driver.photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                "driverPlate" to driver.vehiclePlate.take(30),
                "driverVehicle" to driver.vehicleType.take(50),
                "driverLat" to driver.currentLat.coerceIn(-90.0, 90.0),
                "driverLng" to driver.currentLng.coerceIn(-180.0, 180.0),
                "etaMinutes" to eta,
                "status" to OrderStatus.DRIVER_FOUND.raw,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(orderRef, updates)
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "admin_assigned_driver",
                    actorId = uid,
                    actorRole = "admin",
                    actorName = adminLabel,
                    note = "Menugaskan driver ${driver.displayName} (${driver.vehiclePlate})."
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusByDriver(
        order: PickupOrder,
        nextStatus: OrderStatus,
        driverLat: Double,
        driverLng: Double
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val distKm = calculateDistanceKm(driverLat, driverLng, order.pickupLat, order.pickupLng)
            val eta = if (nextStatus == OrderStatus.ARRIVED || nextStatus == OrderStatus.PICKING_UP) 0L
            else estimateEtaMinutes(distKm)
            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to nextStatus.raw,
                    "driverLat" to driverLat.coerceIn(-90.0, 90.0),
                    "driverLng" to driverLng.coerceIn(-180.0, 180.0),
                    "etaMinutes" to eta,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "driver_status_${nextStatus.raw}",
                    actorId = uid,
                    actorRole = "driver",
                    actorName = order.driverName ?: "Driver",
                    note = "Status diubah ke: ${nextStatus.label}"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderDriverLocation(
        order: PickupOrder,
        lat: Double,
        lng: Double
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val distKm = calculateDistanceKm(lat, lng, order.pickupLat, order.pickupLng)
            val eta = estimateEtaMinutes(distKm)
            db.collection("orders").document(order.id).update(
                mapOf(
                    "driverLat" to lat.coerceIn(-90.0, 90.0),
                    "driverLng" to lng.coerceIn(-180.0, 180.0),
                    "etaMinutes" to eta,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically writes weighing metrics, observed oil condition, and all 3 mandatory driver photos
     * (weigh, driver_location, driver_oil) into /orders/{id}/proofs/{proofId} + audit log.
     */
    suspend fun submitWeighingByDriver(
        order: PickupOrder,
        actualLiters: Long,
        actualJerigen: Long,
        driverOilCondition: OilCondition,
        driverNotes: String,
        weighProofBase64: String?,
        locationPhotoBase64: String?,
        oilPhotoBase64: String?
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val safeLiters = actualLiters.coerceIn(0L, 100_000L)
            val safeJerigen = actualJerigen.coerceIn(0L, 10_000L)
            require(safeLiters > 0L || safeJerigen > 0L) { "Masukkan jumlah jerigen atau liter aktual." }

            val total = calculateActualPrice(
                order.appliedPricePerLiter,
                order.appliedPricePerJerigen,
                order.unit,
                safeJerigen,
                safeLiters
            ).coerceIn(0L, 10_000_000_000L)
            val validWeigh = weighProofBase64?.takeIf { it.isNotBlank() && it.length <= 249_000 }
            val validLoc = locationPhotoBase64?.takeIf { it.isNotBlank() && it.length <= 249_000 }
            val validOil = oilPhotoBase64?.takeIf { it.isNotBlank() && it.length <= 249_000 }
            val hasWeigh = validWeigh != null || order.hasWeighProof || !order.weighProofBase64.isNullOrBlank()
            val hasDriverPhotos = (validLoc != null && validOil != null) || order.hasDriverPhotos

            require(hasWeigh) { "Foto timbangan wajib diunggah oleh driver." }
            require(hasDriverPhotos) { "Foto lokasi dan foto kondisi minyak wajib diunggah oleh driver." }

            val orderRef = db.collection("orders").document(order.id)
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "actualLiters" to safeLiters,
                    "actualJerigen" to safeJerigen,
                    "actualTotal" to total,
                    "driverOilCondition" to driverOilCondition.raw,
                    "driverNotes" to driverNotes.trim().take(300),
                    "hasWeighProof" to hasWeigh,
                    "hasDriverPhotos" to hasDriverPhotos,
                    "status" to OrderStatus.WEIGHED.raw,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            fun stageDriverProof(proofId: String, img: String) {
                batch.set(
                    orderRef.collection("proofs").document(proofId),
                    mapOf(
                        "customerId" to order.customerId,
                        "driverId" to uid,
                        "imageBase64" to img,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (validWeigh != null) stageDriverProof("weigh", validWeigh)
            if (validLoc != null) stageDriverProof("driver_location", validLoc)
            if (validOil != null) stageDriverProof("driver_oil", validOil)

            batch.set(
                orderRef.collection("audit_logs").document(),
                auditLogPayload(
                    action = "driver_submitted_weighing",
                    actorId = uid,
                    actorRole = "driver",
                    actorName = order.driverName ?: "Driver",
                    note = "Aktual: $safeJerigen jrg / $safeLiters L · Kondisi: ${driverOilCondition.label}"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Strict 5-gate atomic transaction preventing payout before:
     * 1. Pickup & weighing recorded (actualLiters/actualJerigen > 0)
     * 2. Proof photos saved (hasWeighProof == true)
     * 3. Customer approved weighing (customerApprovedWeigh == true & PAYMENT_PROCESSING)
     * 4. Admin approval & payout proof recorded
     * 5. Immutable transaction & audit log persisted
     */
    suspend fun completePaymentByAdmin(
        order: PickupOrder,
        payoutProofRef: String,
        overrideAmount: Long?
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val finalAmount = (overrideAmount ?: order.actualTotal ?: order.estimatedTotal)
                .coerceIn(0L, 10_000_000_000L)
            val proof = payoutProofRef.trim().ifBlank { generateTxCode() }.take(120)
            val actualLiters = (order.actualLiters ?: 0L).coerceAtLeast(0L)
            val actualJerigen = (order.actualJerigen ?: 0L).coerceAtLeast(0L)

            val orderRef = db.collection("orders").document(order.id)
            val txRef = db.collection("transactions").document()
            val auditRef = orderRef.collection("audit_logs").document()
            val customerRef = db.collection("users").document(order.customerId)
            val driverId = order.driverId.orEmpty()
            val driverRef = if (driverId.isNotBlank()) db.collection("drivers").document(driverId) else null

            db.runTransaction { transaction ->
                val orderSnap = transaction.get(orderRef)
                val statusNow = orderSnap.getString("status").orEmpty()
                if (statusNow == OrderStatus.COMPLETED.raw || statusNow == OrderStatus.CANCELLED.raw || statusNow == OrderStatus.REJECTED.raw) {
                    throw IllegalStateException("Pesanan ini sudah selesai, ditolak, atau dibatalkan.")
                }
                if (statusNow != OrderStatus.PAYMENT_PROCESSING.raw) {
                    throw IllegalStateException("Pembayaran ditahan: pelanggan belum menyetujui hasil timbangan.")
                }
                val approvedWeigh = orderSnap.getBoolean("customerApprovedWeigh") == true
                if (!approvedWeigh) {
                    throw IllegalStateException("Pembayaran ditahan: persetujuan timbang pelanggan belum tercatat.")
                }
                val recordedLiters = orderSnap.getLong("actualLiters") ?: 0L
                val recordedJerigen = orderSnap.getLong("actualJerigen") ?: 0L
                if (recordedLiters <= 0L && recordedJerigen <= 0L) {
                    throw IllegalStateException("Pembayaran ditahan: hasil timbangan aktual belum tercatat.")
                }
                val hasProof = orderSnap.getBoolean("hasWeighProof") == true ||
                    !orderSnap.getString("weighProofBase64").isNullOrBlank()
                if (!hasProof) {
                    throw IllegalStateException("Pembayaran ditahan: foto bukti timbangan belum tersedia.")
                }

                val customerSnap = transaction.get(customerRef)
                val driverSnap = driverRef?.let { transaction.get(it) }

                val finalLiters = if (recordedLiters > 0L) recordedLiters else actualLiters
                val finalJerigen = if (recordedJerigen > 0L) recordedJerigen else actualJerigen

                transaction.update(
                    orderRef,
                    mapOf(
                        "status" to OrderStatus.COMPLETED.raw,
                        "actualTotal" to finalAmount,
                        "actualLiters" to finalLiters,
                        "actualJerigen" to finalJerigen,
                        "payoutProofRef" to proof,
                        "verifiedBy" to adminLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "txCode" to generateTxCode(),
                        "orderId" to order.id,
                        "orderCode" to order.orderCode,
                        "customerId" to order.customerId,
                        "customerName" to order.customerName.take(80),
                        "driverId" to driverId.take(128),
                        "driverName" to (order.driverName ?: "-").take(80),
                        "actualLiters" to finalLiters,
                        "actualJerigen" to finalJerigen,
                        "amount" to finalAmount,
                        "payoutMethod" to order.payoutMethod.ifBlank { "Transfer Bank" }.take(100),
                        "payoutProofRef" to proof,
                        "verifiedBy" to adminLabel,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    auditRef,
                    auditLogPayload(
                        action = "admin_payment_completed",
                        actorId = uid,
                        actorRole = "admin",
                        actorName = adminLabel,
                        note = "Pembayaran lunas Rp$finalAmount · Ref: $proof"
                    )
                )
                if (customerSnap.exists()) {
                    transaction.update(
                        customerRef,
                        mapOf(
                            "balance" to FieldValue.increment(finalAmount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (driverRef != null && driverSnap?.exists() == true) {
                    transaction.update(
                        driverRef,
                        mapOf(
                            "completedPickups" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- TRANSACTIONS (Server-ordered + Paginated) ---

    fun observeCustomerTransactions(customerId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<PaymentTransaction>> =
        db.collection("transactions")
            .whereEqualTo("customerId", customerId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PaymentTransaction::class.java, estimate) }
            .logOnError(customerId, OperationType.LIST, "transactions")

    fun observeDriverTransactions(driverId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<PaymentTransaction>> =
        db.collection("transactions")
            .whereEqualTo("driverId", driverId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PaymentTransaction::class.java, estimate) }
            .logOnError(driverId, OperationType.LIST, "transactions")

    fun observeAllTransactions(limit: Long = ADMIN_PAGE_SIZE): Flow<List<PaymentTransaction>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(PaymentTransaction::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "transactions")
    }

    // --- WITHDRAWALS (TARIK UANG — Server-ordered + Paginated + Atomic Transaction) ---

    fun observeCustomerWithdrawals(customerId: String, limit: Long = DEFAULT_PAGE_SIZE): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("customerId", customerId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(WithdrawalRequest::class.java, estimate) }
            .logOnError(customerId, OperationType.LIST, "withdrawals")

    fun observeAllWithdrawals(limit: Long = ADMIN_PAGE_SIZE): Flow<List<WithdrawalRequest>> {
        val uid = auth.currentUser?.uid.orEmpty()
        return db.collection("withdrawals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snap -> snap.toObjects(WithdrawalRequest::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "withdrawals")
    }

    suspend fun createWithdrawalRequest(
        profile: UserProfile,
        amount: Long,
        payoutMethod: String
    ): Result<Unit> {
        val path = "withdrawals"
        return try {
            val uid = requireUserId()
            if (amount < 10_000L) {
                return Result.failure(IllegalArgumentException("Minimal penarikan saldo adalah Rp10.000."))
            }
            if (amount > profile.balance) {
                return Result.failure(IllegalArgumentException("Saldo tidak mencukupi untuk penarikan tersebut."))
            }
            val cleanMethod = payoutMethod.trim().take(120)
            if (cleanMethod.length < 3) {
                return Result.failure(IllegalArgumentException("Lengkapi rekening atau e-wallet tujuan penarikan."))
            }
            val ref = db.collection("withdrawals").document()
            ref.set(
                mapOf(
                    "reqCode" to generateWithdrawalCode(),
                    "customerId" to uid,
                    "customerName" to profile.displayName.ifBlank { "Pelanggan BBJ" }.take(80),
                    "amount" to amount,
                    "payoutMethod" to cleanMethod,
                    "status" to "pending",
                    "proofRef" to "",
                    "verifiedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic transaction ensuring withdrawals transition strictly pending -> approved|rejected
     * and checking live user balance before deducting.
     */
    suspend fun processWithdrawalByAdmin(
        request: WithdrawalRequest,
        approve: Boolean,
        proofRef: String
    ): Result<Unit> {
        val path = "withdrawals/${request.id}"
        return try {
            val uid = requireUserId()
            val adminLabel = (auth.currentUser?.email ?: uid).take(128)
            val reqRef = db.collection("withdrawals").document(request.id)
            val userRef = db.collection("users").document(request.customerId)

            db.runTransaction { transaction ->
                val reqSnap = transaction.get(reqRef)
                val statusNow = reqSnap.getString("status").orEmpty()
                if (statusNow != "pending") {
                    throw IllegalStateException("Permintaan penarikan ini sudah diproses.")
                }
                val userSnap = transaction.get(userRef)
                if (approve) {
                    val currentBalance = userSnap.getLong("balance") ?: 0L
                    if (!userSnap.exists() || currentBalance < request.amount) {
                        throw IllegalStateException("Saldo pelanggan tidak mencukupi untuk disetujui.")
                    }
                }
                transaction.update(
                    reqRef,
                    mapOf(
                        "status" to if (approve) "approved" else "rejected",
                        "proofRef" to proofRef.trim().ifBlank { if (approve) generateTxCode() else "Ditolak admin" }.take(120),
                        "verifiedBy" to adminLabel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (approve) {
                    transaction.update(
                        userRef,
                        mapOf(
                            "balance" to FieldValue.increment(-request.amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SAVED PICKUP ADDRESSES (Owner-only subcollection /users/{uid}/addresses) ---

    fun observeSavedAddresses(uid: String): Flow<List<SavedAddress>> =
        db.collection("users").document(uid).collection("addresses")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snap -> snap.toObjects(SavedAddress::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "users/$uid/addresses")

    suspend fun saveAddress(
        uid: String,
        address: SavedAddress,
        existingAddresses: List<SavedAddress>
    ): Result<Unit> {
        val path = "users/$uid/addresses"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun tidak cocok." }
            val cleanLabel = address.label.trim().take(40)
            val cleanAddr = address.fullAddress.trim().take(240)
            require(cleanLabel.isNotEmpty()) { "Label alamat wajib diisi." }
            require(cleanAddr.length >= 5) { "Alamat lengkap minimal 5 karakter." }

            val col = db.collection("users").document(uid).collection("addresses")
            val docRef = if (address.id.isNotBlank()) col.document(address.id) else col.document()
            val batch = db.batch()
            if (address.isPrimary) {
                existingAddresses.filter { it.id != docRef.id && it.isPrimary }.forEach { other ->
                    batch.update(
                        col.document(other.id),
                        mapOf(
                            "isPrimary" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            val payload = mapOf(
                "userId" to uid,
                "label" to cleanLabel,
                "category" to address.categoryEnum.raw,
                "fullAddress" to cleanAddr,
                "landmark" to address.landmark.trim().take(120),
                "recipientName" to address.recipientName.trim().take(80),
                "lat" to address.lat.coerceIn(-90.0, 90.0),
                "lng" to address.lng.coerceIn(-180.0, 180.0),
                "isPrimary" to address.isPrimary,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(docRef, payload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(uid: String, addressId: String): Result<Unit> {
        val path = "users/$uid/addresses/$addressId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun tidak cocok." }
            db.collection("users").document(uid).collection("addresses").document(addressId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SUPPORT REPORTS (Owner create/read subcollection /users/{uid}/support_reports) ---

    fun observeSupportReports(uid: String): Flow<List<SupportReport>> =
        db.collection("users").document(uid).collection("support_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snap -> snap.toObjects(SupportReport::class.java, estimate) }
            .logOnError(uid, OperationType.LIST, "users/$uid/support_reports")

    suspend fun submitSupportReport(
        uid: String,
        category: String,
        subject: String,
        message: String
    ): Result<Unit> {
        val path = "users/$uid/support_reports"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun tidak cocok." }
            val cleanSubject = subject.trim().take(100)
            val cleanMessage = message.trim().take(1000)
            require(cleanSubject.length >= 3) { "Judul laporan minimal 3 karakter." }
            require(cleanMessage.length >= 5) { "Isi laporan minimal 5 karakter." }
            db.collection("users").document(uid).collection("support_reports")
                .document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.trim().ifBlank { "Umum" }.take(40),
                        "subject" to cleanSubject,
                        "message" to cleanMessage,
                        "status" to "open",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
