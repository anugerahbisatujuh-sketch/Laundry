package com.example.util

import com.example.model.FinanceEntry
import com.example.model.FinanceSource
import com.example.model.FinanceType
import com.example.model.LaundryOrder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ReportPeriod(val label: String) {
    TODAY("Hari ini"),
    YESTERDAY("Kemarin"),
    LAST_7_DAYS("7 hari"),
    THIS_MONTH("Bulan ini"),
    LAST_MONTH("Bulan lalu"),
    ALL("Semua");

    /** Rentang tanggal (yyyy-MM-dd, keduanya termasuk). Null berarti tanpa batas. */
    fun range(): Pair<String, String>? {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        return when (this) {
            TODAY -> fmt.format(cal.time).let { it to it }
            YESTERDAY -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                fmt.format(cal.time).let { it to it }
            }
            LAST_7_DAYS -> {
                val end = fmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                fmt.format(cal.time) to end
            }
            THIS_MONTH -> {
                val end = fmt.format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                fmt.format(cal.time) to end
            }
            LAST_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.DAY_OF_MONTH, -1)
                val end = fmt.format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                fmt.format(cal.time) to end
            }
            ALL -> null
        }
    }
}

data class ReportDayRow(
    val dateKey: String,
    val orderCount: Int,
    val income: Long,
    val expense: Long,
)

data class ReportServiceRow(
    val name: String,
    val unit: String,
    val quantity: Double,
    val revenue: Long,
)

data class ReportCustomerRow(
    val name: String,
    val orderCount: Int,
    val total: Long,
)

data class ReportReceivableRow(
    val orderNumber: String,
    val customerName: String,
    val phone: String,
    val dateKey: String,
    val total: Long,
    val remaining: Long,
)

data class ReportData(
    val period: ReportPeriod,
    val rangeLabel: String,
    /** Jumlah pesanan yang dibuat pada periode. */
    val orderCount: Int,
    /** Nilai seluruh pesanan yang dibuat pada periode (omzet). */
    val orderValue: Long,
    /** Uang yang benar-benar masuk pada periode. */
    val cashIn: Long,
    val cashInFromOrders: Long,
    val cashInOther: Long,
    val cashOut: Long,
    val netProfit: Long,
    val byDay: List<ReportDayRow>,
    val byService: List<ReportServiceRow>,
    val topCustomers: List<ReportCustomerRow>,
    val expenses: List<FinanceEntry>,
    /** Semua pesanan yang belum lunas sampai hari ini, bukan hanya pada periode. */
    val receivables: List<ReportReceivableRow>,
    val receivableTotal: Long,
)

private val reportLocale: Locale = Locale.forLanguageTag("id-ID")

/** Mengubah "2026-12-05" menjadi "05 Des 2026". */
fun formatDateKey(key: String): String {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key) ?: return key
        SimpleDateFormat("dd MMM yyyy", reportLocale).format(parsed)
    } catch (_: Exception) {
        key
    }
}

fun buildReport(
    period: ReportPeriod,
    orders: List<LaundryOrder>,
    finance: List<FinanceEntry>,
): ReportData {
    val range = period.range()
    fun inRange(key: String) = range == null || (key >= range.first && key <= range.second)

    val periodOrders = orders.filter { inRange(it.orderDateKey) }
    val periodFinance = finance.filter { inRange(it.dateKey) }

    val incomes = periodFinance.filter { it.type == FinanceType.INCOME.name }
    val expenses = periodFinance.filter { it.type == FinanceType.EXPENSE.name }
    val cashIn = incomes.sumOf { it.amount }
    val cashInFromOrders = incomes.filter { it.source == FinanceSource.ORDER_PAYMENT.name }.sumOf { it.amount }
    val cashOut = expenses.sumOf { it.amount }

    val days = (periodOrders.map { it.orderDateKey } + periodFinance.map { it.dateKey })
        .filter { it.isNotBlank() }
        .distinct()
        .sortedDescending()
    val byDay = days.map { day ->
        ReportDayRow(
            dateKey = day,
            orderCount = periodOrders.count { it.orderDateKey == day },
            income = incomes.filter { it.dateKey == day }.sumOf { it.amount },
            expense = expenses.filter { it.dateKey == day }.sumOf { it.amount },
        )
    }

    val byService = periodOrders
        .flatMap { it.items }
        .groupBy { it.serviceName to it.unit }
        .map { (key, items) ->
            ReportServiceRow(
                name = key.first,
                unit = key.second,
                quantity = items.sumOf { it.quantity },
                revenue = items.sumOf { it.subtotal },
            )
        }
        .sortedByDescending { it.revenue }

    val topCustomers = periodOrders
        .groupBy { it.customerId.ifBlank { it.customerName } }
        .map { (_, list) ->
            ReportCustomerRow(
                name = list.first().customerName,
                orderCount = list.size,
                total = list.sumOf { it.totalAmount },
            )
        }
        .sortedByDescending { it.total }
        .take(10)

    val receivables = orders
        .filter { it.remainingAmount() > 0L }
        .sortedBy { it.orderDateKey }
        .map {
            ReportReceivableRow(
                orderNumber = it.orderNumber,
                customerName = it.customerName,
                phone = it.customerPhone,
                dateKey = it.orderDateKey,
                total = it.totalAmount,
                remaining = it.remainingAmount(),
            )
        }

    val rangeLabel = if (range == null) {
        "Semua waktu"
    } else if (range.first == range.second) {
        formatDateKey(range.first)
    } else {
        "${formatDateKey(range.first)} - ${formatDateKey(range.second)}"
    }

    return ReportData(
        period = period,
        rangeLabel = rangeLabel,
        orderCount = periodOrders.size,
        orderValue = periodOrders.sumOf { it.totalAmount },
        cashIn = cashIn,
        cashInFromOrders = cashInFromOrders,
        cashInOther = cashIn - cashInFromOrders,
        cashOut = cashOut,
        netProfit = cashIn - cashOut,
        byDay = byDay,
        byService = byService,
        topCustomers = topCustomers,
        expenses = expenses.sortedByDescending { it.createdAt?.millis ?: 0L },
        receivables = receivables,
        receivableTotal = receivables.sumOf { it.remaining },
    )
}

/** Ringkasan teks untuk dikirim lewat WhatsApp. */
fun buildReportSummaryText(laundryName: String, report: ReportData): String {
    val sb = StringBuilder()
    sb.appendLine("*LAPORAN ${laundryName.uppercase(Locale.ROOT)}*")
    sb.appendLine("Periode: ${report.period.label} (${report.rangeLabel})")
    sb.appendLine("--------------------")
    sb.appendLine("Jumlah pesanan: ${report.orderCount}")
    sb.appendLine("Nilai pesanan: ${formatRupiah(report.orderValue)}")
    sb.appendLine("Uang masuk: ${formatRupiah(report.cashIn)}")
    sb.appendLine("Pengeluaran: ${formatRupiah(report.cashOut)}")
    sb.appendLine("*Laba bersih: ${formatRupiah(report.netProfit)}*")
    sb.appendLine("--------------------")
    sb.appendLine("Piutang belum lunas: ${formatRupiah(report.receivableTotal)} (${report.receivables.size} nota)")
    if (report.byService.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("*Layanan terlaris*")
        report.byService.take(5).forEach {
            sb.appendLine("- ${it.name}: ${formatQuantity(it.quantity, it.unit)} = ${formatRupiah(it.revenue)}")
        }
    }
    return sb.toString().trimEnd()
}
