package com.example.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRole
import com.example.data.BumenRepository
import com.example.data.DriverPresence
import com.example.data.DriverWhitelistEntry
import com.example.data.PaymentTransaction
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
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
class AdminViewModel(
    private val repository: BumenRepository,
    private val currentUserId: String,
    val isAuthorizedAdmin: Boolean
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("AdminVM", "Error in $tag", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _ordersLimit = MutableStateFlow(BumenRepository.ADMIN_PAGE_SIZE)
    val ordersLimit: StateFlow<Long> = _ordersLimit.asStateFlow()

    private val _transactionsLimit = MutableStateFlow(BumenRepository.ADMIN_PAGE_SIZE)
    val transactionsLimit: StateFlow<Long> = _transactionsLimit.asStateFlow()

    private val _withdrawalsLimit = MutableStateFlow(BumenRepository.ADMIN_PAGE_SIZE)
    val withdrawalsLimit: StateFlow<Long> = _withdrawalsLimit.asStateFlow()

    private val _usersLimit = MutableStateFlow(BumenRepository.USERS_PAGE_SIZE)
    val usersLimit: StateFlow<Long> = _usersLimit.asStateFlow()

    val pricingState: StateFlow<UiState<PricingConfig>> =
        repository.observePricing().toUiState("pricing")

    val driverWhitelistState: StateFlow<UiState<List<DriverWhitelistEntry>>> =
        if (isAuthorizedAdmin) repository.observeDriverWhitelist().toUiState("driverWhitelist")
        else flowOf(emptyList<DriverWhitelistEntry>()).toUiState("driverWhitelist")

    val ordersState: StateFlow<UiState<List<PickupOrder>>> =
        if (isAuthorizedAdmin) {
            _ordersLimit.flatMapLatest { limit -> repository.observeAllOrders(limit) }.toUiState("orders")
        } else flowOf(emptyList<PickupOrder>()).toUiState("orders")

    val driversState: StateFlow<UiState<List<DriverPresence>>> =
        if (isAuthorizedAdmin) repository.observeAllDrivers().toUiState("drivers")
        else flowOf(emptyList<DriverPresence>()).toUiState("drivers")

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAuthorizedAdmin) {
            _usersLimit.flatMapLatest { limit -> repository.observeAllUsers(limit) }.toUiState("users")
        } else flowOf(emptyList<UserProfile>()).toUiState("users")

    val transactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        if (isAuthorizedAdmin) {
            _transactionsLimit.flatMapLatest { limit -> repository.observeAllTransactions(limit) }.toUiState("transactions")
        } else flowOf(emptyList<PaymentTransaction>()).toUiState("transactions")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        if (isAuthorizedAdmin) {
            _withdrawalsLimit.flatMapLatest { limit -> repository.observeAllWithdrawals(limit) }.toUiState("withdrawals")
        } else flowOf(emptyList<WithdrawalRequest>()).toUiState("withdrawals")

    private val _proofCache = MutableStateFlow<Map<String, String>>(emptyMap())
    val proofCache: StateFlow<Map<String, String>> = _proofCache.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun loadMoreOrders() {
        _ordersLimit.value += BumenRepository.ADMIN_PAGE_SIZE
    }

    fun loadMoreTransactions() {
        _transactionsLimit.value += BumenRepository.ADMIN_PAGE_SIZE
    }

    fun loadMoreWithdrawals() {
        _withdrawalsLimit.value += BumenRepository.ADMIN_PAGE_SIZE
    }

    fun loadMoreUsers() {
        _usersLimit.value += BumenRepository.USERS_PAGE_SIZE
    }

    private val _selectedAuditOrderId = MutableStateFlow<String?>(null)
    val selectedOrderAuditLogs: StateFlow<List<com.example.data.OrderAuditLog>> =
        _selectedAuditOrderId.flatMapLatest { orderId ->
            if (isAuthorizedAdmin && !orderId.isNullOrBlank()) {
                repository.observeOrderAuditLogs(orderId)
            } else flowOf(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    fun selectOrderForAudit(orderId: String?) {
        _selectedAuditOrderId.value = orderId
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

    fun approveOrder(order: PickupOrder, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.approveOrderByAdmin(order, note)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Pesanan ${order.orderCode} disetujui & dibuka untuk driver!"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menyetujui pesanan.")
            }
        }
    }

    fun requestOrderInfo(order: PickupOrder, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.requestOrderInfoByAdmin(order, note)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Permintaan info tambahan dikirim ke pelanggan."
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal meminta info tambahan.")
            }
        }
    }

    fun rescheduleOrder(order: PickupOrder, newDate: String, newTimeSlot: String, note: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.rescheduleOrderByAdmin(order, newDate, newTimeSlot, note)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Jadwal pesanan ${order.orderCode} diperbarui!"
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menjadwalkan ulang.")
            }
        }
    }

    fun rejectOrder(order: PickupOrder, reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.rejectOrderByAdmin(order, reason)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Pesanan ${order.orderCode} ditolak dengan alasan tercatat."
                onDone()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menolak pesanan.")
            }
        }
    }

    fun assignDriver(order: PickupOrder, driver: DriverPresence) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.assignDriverByAdmin(order, driver)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Driver ${driver.displayName} ditugaskan ke ${order.orderCode}."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menugaskan driver.")
            }
        }
    }

    fun completePayment(order: PickupOrder, proofRef: String, overrideAmount: Long?) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.completePaymentByAdmin(order, proofRef, overrideAmount)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Pembayaran ${order.orderCode} diverifikasi & bukti tersimpan!"
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal memverifikasi pembayaran.")
            }
        }
    }

    fun savePricingAndWhitelist(config: PricingConfig, driverEmailsCsv: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val priceRes = repository.savePricing(config)
            val wlRes = if (priceRes.isSuccess) repository.syncDriverWhitelist(driverEmailsCsv) else priceRes
            _isBusy.value = false
            if (priceRes.isSuccess && wlRes.isSuccess) {
                _feedbackMessage.value = "Harga, WA Admin & daftar driver aman diperbarui!"
            } else {
                val err = priceRes.exceptionOrNull() ?: wlRes.exceptionOrNull()
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menyimpan pengaturan.")
            }
        }
    }

    fun processWithdrawal(request: WithdrawalRequest, approve: Boolean, proofRef: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.processWithdrawalByAdmin(request, approve, proofRef)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = if (approve) {
                    "Penarikan ${request.reqCode} disetujui & saldo dipotong otomatis!"
                } else {
                    "Penarikan ${request.reqCode} ditolak."
                }
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal memproses penarikan.")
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
