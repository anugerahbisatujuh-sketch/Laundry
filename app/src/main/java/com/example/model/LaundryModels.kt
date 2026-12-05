package com.example.model


sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val labelId: String) {
    OWNER("Pemilik"),
    EMPLOYEE("Karyawan");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: EMPLOYEE
    }
}

enum class OrderStatus(val label: String) {
    RECEIVED("Diterima"),
    PROCESSING("Diproses"),
    READY("Selesai"),
    PICKED_UP("Diambil");

    fun nextStatus(): OrderStatus? = when (this) {
        RECEIVED -> PROCESSING
        PROCESSING -> READY
        READY -> PICKED_UP
        PICKED_UP -> null
    }

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: RECEIVED
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Belum lunas"),
    PARTIAL("Sebagian"),
    PAID("Lunas");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class FinanceType(val label: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran");

    companion object {
        fun fromRaw(raw: String?): FinanceType =
            entries.firstOrNull { it.name == raw } ?: INCOME
    }
}

enum class FinanceSource(val label: String) {
    ORDER_PAYMENT("Pembayaran Pesanan"),
    OTHER_INCOME("Pemasukan Lain"),
    EXPENSE("Pengeluaran");

    companion object {
        fun fromRaw(raw: String?): FinanceSource =
            entries.firstOrNull { it.name == raw } ?: OTHER_INCOME
    }
}

/** Waktu dalam milidetik, pengganti Timestamp milik Firebase. */
data class Timestamp(val millis: Long) {
    val seconds: Long get() = millis / 1000
    fun toDate(): java.util.Date = java.util.Date(millis)
}

data class Laundry(
    val id: String = "",
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val ownerUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val createdByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class LaundryService(
    val id: String = "",
    val laundryId: String = "",
    val name: String = "",
    val price: Long = 0L,
    val unit: String = "kg",
    val active: Boolean = true,
    val memberUids: List<String> = emptyList(),
    val ownerUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class Customer(
    val id: String = "",
    val laundryId: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val memberUids: List<String> = emptyList(),
    val ownerUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class OrderLineItem(
    val serviceId: String = "",
    val serviceName: String = "",
    val unit: String = "kg",
    val unitPrice: Long = 0L,
    val quantity: Double = 1.0,
    val subtotal: Long = 0L,
)

data class LaundryOrder(
    val id: String = "",
    val laundryId: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val itemsSummary: String = "",
    val notes: String = "",
    val totalAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val status: String = OrderStatus.RECEIVED.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val orderDateKey: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val memberUids: List<String> = emptyList(),
    val ownerUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun resolvedStatus(): OrderStatus = OrderStatus.fromRaw(status)
    fun resolvedPaymentStatus(): PaymentStatus = PaymentStatus.fromRaw(paymentStatus)
    fun remainingAmount(): Long = (totalAmount - paidAmount).coerceAtLeast(0L)
}

data class FinanceEntry(
    val id: String = "",
    val laundryId: String = "",
    val type: String = FinanceType.INCOME.name,
    val source: String = FinanceSource.ORDER_PAYMENT.name,
    val amount: Long = 0L,
    val description: String = "",
    val dateKey: String = "",
    val orderId: String? = null,
    val orderNumber: String? = null,
    val customerName: String? = null,
    val orderCreatedByUid: String? = null,
    val createdByUid: String = "",
    val createdByName: String = "",
    val ownerUids: List<String> = emptyList(),
    val visibleToUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun resolvedType(): FinanceType = FinanceType.fromRaw(type)
    fun resolvedSource(): FinanceSource = FinanceSource.fromRaw(source)
}
