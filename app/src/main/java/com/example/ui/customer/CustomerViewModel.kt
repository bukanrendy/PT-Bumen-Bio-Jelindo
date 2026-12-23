package com.example.ui.customer

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRole
import com.example.data.BumenRepository
import com.example.data.DriverPresence
import com.example.data.PaymentTransaction
import com.example.data.PickupOrder
import com.example.data.PricingConfig
import com.example.data.PricingUnit
import com.example.data.SavedAddress
import com.example.data.SupportReport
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerViewModel(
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
                Log.w("CustomerVM", "Error in $tag", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _ordersLimit = MutableStateFlow(BumenRepository.DEFAULT_PAGE_SIZE)
    val ordersLimit: StateFlow<Long> = _ordersLimit.asStateFlow()

    private val _transactionsLimit = MutableStateFlow(BumenRepository.DEFAULT_PAGE_SIZE)
    val transactionsLimit: StateFlow<Long> = _transactionsLimit.asStateFlow()

    private val _withdrawalsLimit = MutableStateFlow(BumenRepository.DEFAULT_PAGE_SIZE)
    val withdrawalsLimit: StateFlow<Long> = _withdrawalsLimit.asStateFlow()

    val pricingState: StateFlow<UiState<PricingConfig>> =
        repository.observePricing().toUiState("pricing")

    val availableDriversState: StateFlow<UiState<List<DriverPresence>>> =
        repository.observeAvailableDrivers().toUiState("drivers")

    val ordersState: StateFlow<UiState<List<PickupOrder>>> =
        _ordersLimit.flatMapLatest { limit ->
            repository.observeCustomerOrders(currentUserId, limit)
        }.toUiState("orders")

    val transactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        _transactionsLimit.flatMapLatest { limit ->
            repository.observeCustomerTransactions(currentUserId, limit)
        }.toUiState("transactions")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        _withdrawalsLimit.flatMapLatest { limit ->
            repository.observeCustomerWithdrawals(currentUserId, limit)
        }.toUiState("withdrawals")

    val savedAddressesState: StateFlow<UiState<List<SavedAddress>>> =
        repository.observeSavedAddresses(currentUserId).toUiState("saved_addresses")

    val supportReportsState: StateFlow<UiState<List<SupportReport>>> =
        repository.observeSupportReports(currentUserId).toUiState("support_reports")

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
        _ordersLimit.value += BumenRepository.DEFAULT_PAGE_SIZE
    }

    fun loadMoreTransactions() {
        _transactionsLimit.value += BumenRepository.DEFAULT_PAGE_SIZE
    }

    fun loadMoreWithdrawals() {
        _withdrawalsLimit.value += BumenRepository.DEFAULT_PAGE_SIZE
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

    fun submitVerifiedOrder(
        profile: UserProfile,
        pricing: PricingConfig,
        input: com.example.data.VerifiedBookingInput,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            val history = (ordersState.value as? UiState.Success)?.data ?: emptyList()
            val evaluation = com.example.data.evaluateOrderRisk(
                whatsappNumber = input.whatsappNumber,
                phoneOtpVerified = input.phoneOtpVerified,
                pickupAddress = input.pickupAddress,
                estimatedLiters = input.estimatedLiters,
                estimatedJerigen = input.estimatedJerigen,
                gpsDriftKm = input.gpsDriftKm,
                oilCondition = input.oilCondition,
                isMixedWithOther = input.isMixedWithOther,
                oilReadiness = input.oilReadiness,
                customerOrders = history
            )
            if (evaluation.spamCooldownRemainingSec > 0L) {
                _feedbackMessage.value =
                    "Mohon tunggu ${evaluation.spamCooldownRemainingSec} detik sebelum membuat pesanan baru (perlindungan anti-spam)."
                return@launch
            }
            if (evaluation.activeOrdersSamePhone > 0 && evaluation.duplicateDetected) {
                _feedbackMessage.value =
                    "Nomor WhatsApp ini masih memiliki pesanan aktif serupa. Tunggu verifikasi admin atau ubah pesanan aktif Anda."
                return@launch
            }

            _isBusy.value = true
            val result = repository.createVerifiedOrder(
                profile = profile,
                pricing = pricing,
                input = input,
                evaluation = evaluation
            )
            _isBusy.value = false
            result.onSuccess { orderId ->
                _feedbackMessage.value = if (evaluation.requiresAdminReview || evaluation.riskLevel != com.example.data.RiskLevel.LOW) {
                    "Pesanan dikirim! Menunggu verifikasi admin (${evaluation.riskLevel.label})."
                } else {
                    "Pesanan terverifikasi! Sedang mencari driver terdekat..."
                }
                onSuccess(orderId)
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal mengirim pesanan.")
            }
        }
    }

    fun resubmitOrderInfo(order: PickupOrder, note: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.resubmitOrderInfoByCustomer(order, note)
            _isBusy.value = false
            res.onSuccess {
                _feedbackMessage.value = "Informasi tambahan dikirim kembali untuk verifikasi admin."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal mengirim informasi tambahan.")
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.cancelOrderByCustomer(orderId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Pesanan berhasil dibatalkan."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal membatalkan pesanan.")
            }
        }
    }

    fun approveWeighing(orderId: String, payoutMethod: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approveWeighingByCustomer(orderId, payoutMethod)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Hasil timbangan disetujui. Pembayaran sedang diproses admin."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menyetujui hasil timbangan.")
            }
        }
    }

    fun saveProfile(
        displayName: String,
        phone: String,
        bankName: String,
        bankAccount: String,
        currentProfile: UserProfile
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserProfile(
                uid = currentUserId,
                displayName = displayName,
                phone = phone,
                bankName = bankName,
                bankAccount = bankAccount,
                vehiclePlate = currentProfile.vehiclePlate,
                vehicleType = currentProfile.vehicleType
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Profil dan rekening pembayaran berhasil disimpan."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menyimpan profil.")
            }
        }
    }

    fun requestWithdrawal(
        profile: UserProfile,
        amount: Long,
        payoutMethod: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createWithdrawalRequest(
                profile = profile,
                amount = amount,
                payoutMethod = payoutMethod
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Permintaan tarik uang terkirim. Menunggu verifikasi admin."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal mengajukan penarikan saldo.")
            }
        }
    }

    fun saveAddress(
        address: SavedAddress,
        existingAddresses: List<SavedAddress>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveAddress(currentUserId, address, existingAddresses)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Alamat penjemputan berhasil disimpan."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menyimpan alamat.")
            }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAddress(currentUserId, addressId)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Alamat berhasil dihapus."
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal menghapus alamat.")
            }
        }
    }

    fun submitSupportReport(
        category: String,
        subject: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitSupportReport(currentUserId, category, subject, message)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Laporan masalah terkirim. Tim kami akan segera menindaklanjuti."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Gagal mengirim laporan.")
            }
        }
    }

    fun switchRole(targetRole: AppRole) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.switchUserRole(currentUserId, targetRole)
            _isBusy.value = false
            result.onFailure { err ->
                _feedbackMessage.value = friendlyFirestoreMessage(err, "Tidak dapat beralih peran.")
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
