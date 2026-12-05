package com.example.data

import android.content.Context
import com.example.model.Customer
import com.example.model.FinanceEntry
import com.example.model.FinanceSource
import com.example.model.FinanceType
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.model.LaundryService
import com.example.model.OrderLineItem
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.model.Timestamp
import com.example.util.formatRupiah
import com.example.util.todayDateKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class LaundryRepository(
    private val store: LocalStore,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    constructor(context: Context) : this(sharedStore(context))

    fun observeLaundry(): Flow<Laundry?> = store.data.map { it.laundry }.distinctUntilChanged()

    fun observeServices(): Flow<List<LaundryService>> =
        store.data.map { d -> d.services.sortedBy { it.name.lowercase() } }.distinctUntilChanged()

    fun observeCustomers(): Flow<List<Customer>> =
        store.data.map { d -> d.customers.sortedBy { it.name.lowercase() } }.distinctUntilChanged()

    fun observeOrders(): Flow<List<LaundryOrder>> =
        store.data.map { d -> d.orders.sortedByDescending { it.createdAt?.millis ?: 0L } }.distinctUntilChanged()

    fun observeFinanceEntries(): Flow<List<FinanceEntry>> =
        store.data.map { d -> d.finance.sortedByDescending { it.createdAt?.millis ?: 0L } }.distinctUntilChanged()

    /** Membaca data. Saat pertama dipakai, membuat usaha laundry beserta layanan awal. */
    suspend fun initialize(): Result<Unit> = safely {
        store.load()
        if (store.data.value.laundry == null) {
            store.update { data ->
                val laundryId = newId("lnd")
                val starter = listOf(
                    Triple("Cuci kiloan", 7000L, "kg"),
                    Triple("Cuci + Setrika", 10000L, "kg"),
                    Triple("Setrika", 6000L, "kg"),
                    Triple("Bed cover", 25000L, "pcs"),
                ).map { (name, price, unit) ->
                    LaundryService(
                        id = newId("svc"), laundryId = laundryId, name = name,
                        price = price, unit = unit, createdAt = now(),
                    )
                }
                data.copy(
                    laundry = Laundry(id = laundryId, name = "Omega Laundry Express", createdAt = now()),
                    services = starter,
                ) to Unit
            }
        }
    }

    suspend fun exportBackup(): Result<String> = safely {
        store.load()
        BackupCodec.encode(store.data.value)
    }

    suspend fun importBackup(content: String): Result<Unit> = safely {
        store.replaceAll(BackupCodec.decode(content))
    }

    suspend fun updateLaundryProfile(newName: String, address: String, phone: String): Result<Unit> = safely {
        val cleanName = newName.trim().take(80)
        require(cleanName.isNotBlank()) { "Nama laundry wajib diisi" }
        val cleanAddress = address.trim().take(160)
        val cleanPhone = phone.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.trim().take(25)
        store.update { data ->
            val laundry = checkNotNull(data.laundry) { "Laundry belum aktif" }
            data.copy(laundry = laundry.copy(name = cleanName, address = cleanAddress, phone = cleanPhone)) to Unit
        }
    }

    suspend fun saveService(
        serviceId: String?,
        name: String,
        price: Long,
        unit: String,
        active: Boolean = true,
    ): Result<Unit> = safely {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotBlank()) { "Nama layanan wajib diisi" }
        require(price > 0L) { "Harga layanan harus lebih dari 0" }
        require(unit == "kg" || unit == "pcs") { "Satuan harus kg atau pcs" }
        store.update { data ->
            val services = if (serviceId.isNullOrBlank()) {
                data.services + LaundryService(
                    id = newId("svc"), laundryId = data.laundry?.id.orEmpty(), name = cleanName,
                    price = price, unit = unit, active = active, createdAt = now(),
                )
            } else {
                require(data.services.any { it.id == serviceId }) { "Layanan tidak ditemukan" }
                data.services.map {
                    if (it.id == serviceId) it.copy(name = cleanName, price = price, unit = unit, active = active) else it
                }
            }
            data.copy(services = services) to Unit
        }
    }

    suspend fun toggleServiceActive(serviceId: String, active: Boolean): Result<Unit> = safely {
        store.update { data ->
            require(data.services.any { it.id == serviceId }) { "Layanan tidak ditemukan" }
            data.copy(
                services = data.services.map { if (it.id == serviceId) it.copy(active = active) else it },
            ) to Unit
        }
    }

    suspend fun saveCustomer(
        customerId: String?,
        name: String,
        phone: String,
        notes: String,
    ): Result<String> = safely {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.filter { it.isDigit() || it == '+' }.take(25)
        val cleanNotes = notes.trim().take(200)
        require(cleanName.isNotBlank()) { "Nama pelanggan wajib diisi" }
        store.update { data ->
            if (customerId.isNullOrBlank()) {
                val customer = Customer(
                    id = newId("cst"), laundryId = data.laundry?.id.orEmpty(), name = cleanName,
                    phone = cleanPhone, notes = cleanNotes, createdAt = now(),
                )
                data.copy(customers = data.customers + customer) to customer.id
            } else {
                require(data.customers.any { it.id == customerId }) { "Pelanggan tidak ditemukan" }
                data.copy(
                    customers = data.customers.map {
                        if (it.id == customerId) it.copy(name = cleanName, phone = cleanPhone, notes = cleanNotes) else it
                    },
                ) to customerId
            }
        }
    }

    suspend fun createOrder(
        customer: Customer,
        items: List<OrderLineItem>,
        notes: String,
        initialPaidAmount: Long,
        createdByName: String,
    ): Result<String> = safely {
        require(items.isNotEmpty()) { "Minimal pilih 1 layanan" }
        val totalAmount = items.sumOf { it.subtotal }
        require(totalAmount > 0L) { "Total pesanan harus lebih dari 0" }
        val paid = initialPaidAmount.coerceIn(0L, totalAmount)
        val paymentStatus = when {
            paid <= 0L -> PaymentStatus.UNPAID.name
            paid < totalAmount -> PaymentStatus.PARTIAL.name
            else -> PaymentStatus.PAID.name
        }
        val summary = items.joinToString(", ") { item ->
            val qty = if (item.quantity % 1.0 == 0.0) "${item.quantity.toLong()}" else "${item.quantity}"
            "${item.serviceName} · $qty ${item.unit}"
        }.take(200)

        store.update { data ->
            val number = data.lastOrderNumber + 1
            val orderNumber = "OMG-" + number.toString().padStart(5, '0')
            val order = LaundryOrder(
                id = newId("ord"), laundryId = data.laundry?.id.orEmpty(), orderNumber = orderNumber,
                customerId = customer.id, customerName = customer.name.take(80),
                customerPhone = customer.phone.take(25), items = items, itemsSummary = summary,
                notes = notes.trim().take(300), totalAmount = totalAmount, paidAmount = paid,
                status = OrderStatus.RECEIVED.name, paymentStatus = paymentStatus,
                orderDateKey = todayDateKey(), createdByUid = LOCAL_USER_ID,
                createdByName = createdByName, createdAt = now(),
            )
            val finance = if (paid > 0L) {
                val label = if (paid >= totalAmount) "Lunas" else "DP"
                data.finance + paymentEntry(order, paid, label, createdByName)
            } else {
                data.finance
            }
            data.copy(orders = data.orders + order, finance = finance, lastOrderNumber = number) to order.id
        }
    }

    suspend fun advanceOrderStatus(orderId: String, nextStatus: OrderStatus): Result<Unit> = safely {
        store.update { data ->
            require(data.orders.any { it.id == orderId }) { "Pesanan tidak ditemukan" }
            data.copy(
                orders = data.orders.map { if (it.id == orderId) it.copy(status = nextStatus.name) else it },
            ) to Unit
        }
    }

    suspend fun recordOrderPayment(
        orderId: String,
        paymentAmount: Long,
        recordedByName: String,
    ): Result<Unit> = safely {
        store.update { data ->
            val order = requireNotNull(data.orders.firstOrNull { it.id == orderId }) { "Pesanan tidak ditemukan" }
            val remaining = order.remainingAmount()
            require(remaining > 0L) { "Pesanan ini sudah lunas." }
            require(paymentAmount in 1L..remaining) {
                "Nominal bayar harus antara Rp 1 dan ${formatRupiah(remaining)}"
            }
            val newPaid = order.paidAmount + paymentAmount
            val done = newPaid >= order.totalAmount
            val updated = order.copy(
                paidAmount = newPaid,
                paymentStatus = if (done) PaymentStatus.PAID.name else PaymentStatus.PARTIAL.name,
            )
            val label = if (done) "Pelunasan" else "Cicilan"
            data.copy(
                orders = data.orders.map { if (it.id == orderId) updated else it },
                finance = data.finance + paymentEntry(order, paymentAmount, label, recordedByName),
            ) to Unit
        }
    }

    suspend fun addManualFinanceEntry(
        type: FinanceType,
        amount: Long,
        description: String,
        dateKey: String,
        createdByName: String,
    ): Result<Unit> = safely {
        require(amount > 0L) { "Nominal harus lebih dari 0" }
        val cleanDesc = description.trim().take(200)
        require(cleanDesc.isNotBlank()) { "Keterangan wajib diisi" }
        val source = if (type == FinanceType.EXPENSE) FinanceSource.EXPENSE else FinanceSource.OTHER_INCOME
        store.update { data ->
            data.copy(
                finance = data.finance + FinanceEntry(
                    id = newId("fin"), laundryId = data.laundry?.id.orEmpty(), type = type.name,
                    source = source.name, amount = amount, description = cleanDesc, dateKey = dateKey,
                    createdByUid = LOCAL_USER_ID, createdByName = createdByName, createdAt = now(),
                ),
            ) to Unit
        }
    }

    private fun paymentEntry(order: LaundryOrder, amount: Long, label: String, by: String) = FinanceEntry(
        id = newId("fin"), laundryId = order.laundryId, type = FinanceType.INCOME.name,
        source = FinanceSource.ORDER_PAYMENT.name, amount = amount,
        description = "$label ${order.orderNumber} (${order.customerName})".take(200),
        dateKey = todayDateKey(), orderId = order.id, orderNumber = order.orderNumber,
        customerName = order.customerName, orderCreatedByUid = order.createdByUid,
        createdByUid = LOCAL_USER_ID, createdByName = by, createdAt = now(),
    )

    private suspend fun <T> safely(block: () -> T): Result<T> = withContext(io) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun newId(prefix: String) = "${prefix}_${UUID.randomUUID().toString().replace("-", "")}"

    private fun now() = Timestamp(System.currentTimeMillis())

    companion object {
        const val LOCAL_USER_ID = "lokal"

        @Volatile
        private var instance: LocalStore? = null

        private fun sharedStore(context: Context): LocalStore =
            instance ?: synchronized(this) {
                instance ?: LocalStore(File(context.applicationContext.filesDir, "kasir-data.json"))
                    .also { instance = it }
            }
    }
}
