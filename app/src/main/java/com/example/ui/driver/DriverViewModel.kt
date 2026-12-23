package com.example.ui.driver

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRole
import com.example.data.BumenRepository
import com.example.data.DriverPresence
import com.example.data.OrderStatus
import com.example.data.PaymentTransaction
import com.example.data.PickupOrder
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DriverViewModel(
    private val repository: BumenRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("DriverVM", "Error in $tag", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _assignedLimit = MutableStateFlow(BumenRepository.DEFAULT_PAGE_SIZE)
    val assignedLimit: StateFlow<Long> = _assignedLimit.asStateFlow()

    val driverPresenceState: StateFlow<UiState<DriverPresence?>> =
        repository.observeDriverPresence(currentUserId).toUiState("driverPresence")

    val assignedOrdersState: StateFlow<UiState<List<PickupOrder>>> =
        _assignedLimit.flatMapLatest { limit ->
            repository.observeDriverAssignedOrders(currentUserId, limit)
        }.toUiState("assignedOrders")

    // Only subscribe to 'searching' orders once /drivers/{uid} exists (matches Firestore rule!)
    val searchingOrdersState: StateFlow<UiState<List<PickupOrder>>> =
        driverPresenceState.flatMapLatest { state ->
            val presence = (state as? UiState.Success)?.data
            if (presence != null) {
                repository.observeSearchingOrders(currentUserId)
                    .map<List<PickupOrder>, UiState<List<PickupOrder>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w("DriverVM", "Error in searchingOrders", root)
                        emit(UiState.Error(friendlyFirestoreMessage(root)))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        repository.observeDriverTransactions(currentUserId).toUiState("transactions")

    private val _proofCache = MutableStateFlow<Map<String, String>>(emptyMap())
    val proofCache: StateFlow<Map<String, String>> = _proofCache.asStateFlow()

    private val _declinedOrderIds = MutableStateFlow<Set<String>>(emptySet())
    val declinedOrderIds: StateFlow<Set<String>> = _declinedOrderIds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private fun hasKnownPresence(): Boolean =
        (driverPresenceState.value as? UiState.Success)?.data != null

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun loadMoreAssignedOrders() {
        _assignedLimit.value += BumenRepository.DEFAULT_PAGE_SIZE
    }

    fun loadOrderProof(orderId: String, proofId: String) {
        val key = "${orderId}_$proofId"
        if (_proofCache.value.containsKey(key)) return
        viewModelScope.launch {
            val base64 = repository.fetchOrderProof(orderId, proofId)
            if (!base64.isNullOrBlank()) {
                _proofCache.value = _proofCache.value + (key to base64)
            }
        }
    }

    fun loadWeighProof(order: PickupOrder) {
        if (!order.hasWeighProof && order.weighProofBase64.isNullOrBlank()) return
        if (!order.weighProofBase64.isNullOrBlank()) return
        if (_proofCache.value.containsKey(order.id)) return
        viewModelScope.launch {
            val base64 = repository.fetchWeighProof(order.id)
            if (!base64.isNullOrBlank()) {
                _proofCache.value = _proofCache.value + (order.id to base64)
            }
        }
    }

    fun declineOrder(orderId: String) {
        _declinedOrderIds.value = _declinedOrderIds.value + orderId
        _feedbackMessage.value = "Order dilewati."
    }

    fun registerOrUpdateFleet(
        profile: UserProfile,
        displayName: String,
        phone: String,
        vehiclePlate: String,
        vehicleType: String,
        available: Boolean,
        lat: Double,
        lng: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val drvRes = repository.saveDriverFleetAndPresence(
                profile = profile,
                displayName = displayName,
                phone = phone,
                vehiclePlate = vehiclePlate,
                vehicleType = vehicleType,
                available = available,
                lat = lat,
                lng = lng,
                isKnownExistingPresence = hasKnownPresence()
            )
            _isBusy.value = false
            drvRes.onSuccess {
                _feedbackMessage.value = if (available) "Status ONLINE! Anda siap menerima order." else "Data armada diperbarui."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal memperbarui status driver.")
            }
        }
    }

    fun setAvailability(profile: UserProfile, available: Boolean, lat: Double, lng: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertDriverPresence(
                profile = profile,
                available = available,
                lat = lat,
                lng = lng,
                isKnownExisting = hasKnownPresence()
            )
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (available) "Anda sekarang ONLINE" else "Anda sekarang OFFLINE"
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal mengubah status online.")
            }
        }
    }

    fun broadcastLocation(
        profile: UserProfile,
        available: Boolean,
        activeOrder: PickupOrder?,
        lat: Double,
        lng: Double
    ) {
        viewModelScope.launch {
            repository.upsertDriverPresence(
                profile = profile,
                available = available,
                lat = lat,
                lng = lng,
                isKnownExisting = hasKnownPresence()
            )
            if (activeOrder != null && activeOrder.orderStatus != OrderStatus.PAYMENT_PROCESSING && activeOrder.orderStatus.isActive) {
                repository.updateOrderDriverLocation(activeOrder, lat, lng)
            }
        }
    }

    fun acceptOrder(order: PickupOrder, driver: DriverPresence, onAccepted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.acceptOrderByDriver(order, driver)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Order ${order.orderCode} diterima! Segera menuju lokasi."
                onAccepted()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Order mungkin sudah diambil driver lain.")
            }
        }
    }

    fun advanceStatus(order: PickupOrder, nextStatus: OrderStatus, lat: Double, lng: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateOrderStatusByDriver(order, nextStatus, lat, lng)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Status diperbarui: ${nextStatus.label}"
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal memperbarui status.")
            }
        }
    }

    fun submitWeighing(
        order: PickupOrder,
        actualLiters: Long,
        actualJerigen: Long,
        oilCondition: com.example.data.OilCondition,
        driverNotes: String,
        weighProofBase64: String?,
        locationPhotoBase64: String?,
        oilPhotoBase64: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitWeighingByDriver(
                order = order,
                actualLiters = actualLiters,
                actualJerigen = actualJerigen,
                driverOilCondition = oilCondition,
                driverNotes = driverNotes,
                weighProofBase64 = weighProofBase64,
                locationPhotoBase64 = locationPhotoBase64,
                oilPhotoBase64 = oilPhotoBase64
            )
            _isBusy.value = false
            res.onSuccess {
                val updates = buildMap {
                    if (!weighProofBase64.isNullOrBlank()) {
                        put(order.id, weighProofBase64)
                        put("${order.id}_weigh", weighProofBase64)
                    }
                    if (!locationPhotoBase64.isNullOrBlank()) put("${order.id}_driver_location", locationPhotoBase64)
                    if (!oilPhotoBase64.isNullOrBlank()) put("${order.id}_driver_oil", oilPhotoBase64)
                }
                if (updates.isNotEmpty()) _proofCache.value = _proofCache.value + updates
                _feedbackMessage.value = "Hasil timbangan & 3 foto bukti terkirim ke pelanggan!"
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal mengirim hasil penimbangan.")
            }
        }
    }

    fun switchRole(targetRole: AppRole) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.switchUserRole(currentUserId, targetRole)
            _isBusy.value = false
            res.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal beralih mode.")
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
