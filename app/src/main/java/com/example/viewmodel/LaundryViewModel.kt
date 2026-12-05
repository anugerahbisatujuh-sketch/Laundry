package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LaundryRepository
import com.example.model.Customer
import com.example.model.FinanceEntry
import com.example.model.FinanceSource
import com.example.model.FinanceType
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.model.LaundryService
import com.example.model.OrderLineItem
import com.example.model.OrderStatus
import com.example.model.UiState
import com.example.util.todayDateKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

data class DailySummary(
    val orderCount: Int = 0,
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val netBalance: Long = 0L,
    val employeeOwnOrderCount: Int = 0,
    val employeeOwnOrderIncome: Long = 0L,
)

class LaundrySessionViewModel(
    private val repository: LaundryRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val currentUserId = LaundryRepository.LOCAL_USER_ID

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    private val _ready = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.initialize()
                .onSuccess { _ready.value = true }
                .onFailure { _loadError.value = it.localizedMessage ?: "Data tidak bisa dibaca." }
        }
    }

    val laundryState: StateFlow<UiState<Laundry?>> =
        combine(_ready, _loadError, repository.observeLaundry()) { ready, error, laundry ->
            when {
                error != null -> UiState.Error(error)
                ready && laundry != null -> UiState.Success(laundry)
                else -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val activeLaundry: StateFlow<Laundry?> = repository.observeLaundry()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val services: StateFlow<List<LaundryService>> = repository.observeServices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val customers: StateFlow<List<Customer>> = repository.observeCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val orders: StateFlow<List<LaundryOrder>> = repository.observeOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val financeEntries: StateFlow<List<FinanceEntry>> = repository.observeFinanceEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val dailySummary: StateFlow<DailySummary> = combine(orders, financeEntries) { orderList, finList ->
        val today = todayDateKey()
        val todayOrders = orderList.filter { it.orderDateKey == today }
        val todayFinance = finList.filter { it.dateKey == today }

        val totalIncome = todayFinance
            .filter { it.type == FinanceType.INCOME.name }
            .sumOf { it.amount }
        val totalExpense = todayFinance
            .filter { it.type == FinanceType.EXPENSE.name }
            .sumOf { it.amount }

        val myTodayOrders = todayOrders.filter { it.createdByUid == currentUserId }
        val myTodayOrderIncome = todayFinance
            .filter {
                it.type == FinanceType.INCOME.name &&
                    it.source == FinanceSource.ORDER_PAYMENT.name &&
                    it.orderCreatedByUid == currentUserId
            }
            .sumOf { it.amount }

        DailySummary(
            orderCount = todayOrders.size,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netBalance = totalIncome - totalExpense,
            employeeOwnOrderCount = myTodayOrders.size,
            employeeOwnOrderIncome = myTodayOrderIncome,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DailySummary())

    fun backup(write: (String) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
        val content = repository.exportBackup().getOrThrow()
                withContext(ioDispatcher) { write(content) }
            }
            res.onSuccess { _events.tryEmit("Cadangan data tersimpan.") }
                .onFailure { _events.tryEmit("Gagal mencadangkan: ${it.localizedMessage}") }
        }
    }

    fun restore(read: () -> String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = runCatching {
        val content = withContext(ioDispatcher) { read() }
                repository.importBackup(content).getOrThrow()
            }
            _isBusy.value = false
            res.onSuccess {
                _loadError.value = null
                _ready.value = true
                _events.tryEmit("Data berhasil dipulihkan.")
            }.onFailure { _events.tryEmit("Gagal memulihkan: ${it.localizedMessage}") }
        }
    }

    fun updateLaundryProfile(newName: String, address: String, phone: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateLaundryProfile(newName, address, phone)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Profil laundry diperbarui.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal memperbarui profil.") }
        }
    }

    fun saveService(serviceId: String?, name: String, price: Long, unit: String, active: Boolean = true) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveService(serviceId, name, price, unit, active)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Layanan disimpan.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menyimpan layanan.") }
        }
    }

    fun toggleServiceActive(service: LaundryService) {
        viewModelScope.launch {
            repository.toggleServiceActive(service.id, !service.active)
                .onSuccess {
                    _events.tryEmit(if (!service.active) "Layanan diaktifkan." else "Layanan dinonaktifkan.")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal mengubah status layanan.") }
        }
    }

    suspend fun saveCustomer(
        customerId: String?,
        name: String,
        phone: String,
        notes: String,
    ): Result<String> {
        _isBusy.value = true
        val res = repository.saveCustomer(customerId, name, phone, notes)
        _isBusy.value = false
        res.onSuccess { _events.tryEmit("Data pelanggan disimpan.") }
            .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menyimpan pelanggan.") }
        return res
    }

    suspend fun createOrder(
        customer: Customer,
        items: List<OrderLineItem>,
        notes: String,
        initialPaidAmount: Long,
    ): Result<String> {
        val staffName = STAFF_NAME
        _isBusy.value = true
        val res = repository.createOrder(customer, items, notes, initialPaidAmount, staffName)
        _isBusy.value = false
        res.onSuccess { _events.tryEmit("Pesanan berhasil disimpan.") }
            .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menyimpan pesanan.") }
        return res
    }

    fun advanceOrderStatus(order: LaundryOrder) {
        val next = order.resolvedStatus().nextStatus() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.advanceOrderStatus(order.id, next)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Status diubah ke ${next.label}.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal mengubah status.") }
        }
    }

    fun recordOrderPayment(order: LaundryOrder, amount: Long) {
        val staffName = STAFF_NAME
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordOrderPayment(order.id, amount, staffName)
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Pembayaran berhasil dicatat.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal mencatat pembayaran.") }
        }
    }

    fun addManualFinanceEntry(type: FinanceType, amount: Long, description: String) {
        val staffName = STAFF_NAME
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addManualFinanceEntry(
                type = type,
                amount = amount,
                description = description,
                dateKey = todayDateKey(),
                createdByName = staffName,
            )
            _isBusy.value = false
            res.onSuccess { _events.tryEmit("Catatan keuangan ditambahkan.") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Gagal menambah catatan keuangan.") }
        }
    }

    private companion object {
        const val STAFF_NAME = "Kasir"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
