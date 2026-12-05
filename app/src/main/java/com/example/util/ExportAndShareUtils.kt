package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.FinanceEntry
import com.example.model.LaundryOrder
import com.example.model.Timestamp
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val indonesiaLocale = Locale.forLanguageTag("id-ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getIntegerInstance(indonesiaLocale)
    return "Rp ${formatter.format(amount)}"
}

fun formatQuantity(qty: Double, unit: String): String {
    val qtyText = if (qty % 1.0 == 0.0) {
        qty.toLong().toString()
    } else {
        String.format(indonesiaLocale, "%.1f", qty)
    }
    return "$qtyText $unit"
}

fun todayDateKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun currentMonthPrefix(): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
    return sdf.format(Date())
}

fun formatTimestampShort(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesiaLocale)
    return sdf.format(date)
}

fun formatTimestampDate(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy", indonesiaLocale)
    return sdf.format(date)
}

fun normalizeIndonesianPhoneForWa(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    if (digits.isBlank()) return ""
    return when {
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.startsWith("62") -> digits
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
}

fun buildWhatsAppReceiptText(laundryName: String, order: LaundryOrder): String {
    val sb = StringBuilder()
    sb.appendLine("*${laundryName.uppercase()}*")
    sb.appendLine("Nota Pesanan: ${order.orderNumber}")
    sb.appendLine("Tanggal: ${formatTimestampShort(order.createdAt)}")
    sb.appendLine("Pelanggan: ${order.customerName}")
    if (order.customerPhone.isNotBlank()) {
        sb.appendLine("No. HP: ${order.customerPhone}")
    }
    sb.appendLine("--------------------")
    order.items.forEach { item ->
        sb.appendLine("- ${item.serviceName} (${formatQuantity(item.quantity, item.unit)} x ${formatRupiah(item.unitPrice)}) = ${formatRupiah(item.subtotal)}")
    }
    sb.appendLine("--------------------")
    sb.appendLine("*Total: ${formatRupiah(order.totalAmount)}*")
    sb.appendLine("Dibayar: ${formatRupiah(order.paidAmount)}")
    val remaining = order.remainingAmount()
    if (remaining > 0L) {
        sb.appendLine("*Sisa Piutang: ${formatRupiah(remaining)}*")
    }
    sb.appendLine("Status Pesanan: ${order.resolvedStatus().label}")
    sb.appendLine("Status Bayar: ${order.resolvedPaymentStatus().label}")
    if (order.notes.isNotBlank()) {
        sb.appendLine("Catatan: ${order.notes}")
    }
    sb.appendLine()
    sb.append("Terima kasih telah mencuci di $laundryName!")
    return sb.toString()
}

fun openWhatsAppReceipt(context: Context, phone: String, receiptText: String) {
    val normalized = normalizeIndonesianPhoneForWa(phone)
    if (normalized.isNotBlank()) {
        val url = "https://wa.me/$normalized?text=${Uri.encode(receiptText)}"
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(waIntent)
            return
        } catch (_: Exception) {
            // Fall through to generic share sheet
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, receiptText)
    }
    val chooser = Intent.createChooser(sendIntent, "Kirim nota ke WhatsApp")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(chooser)
    } catch (_: Exception) {
        Toast.makeText(context, "Tidak dapat membuka WhatsApp atau aplikasi berbagi.", Toast.LENGTH_SHORT).show()
    }
}

private fun escapeCsv(value: String): String {
    val cleaned = value.replace("\r\n", " ").replace("\n", " ")
    return if (cleaned.contains(',') || cleaned.contains('"') || cleaned.contains(';')) {
        "\"${cleaned.replace("\"", "\"\"")}\""
    } else {
        cleaned
    }
}

fun buildSpreadsheetCsv(
    laundryName: String,
    orders: List<LaundryOrder>,
    financeEntries: List<FinanceEntry>,
    periodLabel: String,
): String {
    val sb = StringBuilder()
    // UTF-8 BOM for Google Sheets & Excel compatibility
    sb.append('\uFEFF')

    val totalIncome = financeEntries.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = financeEntries.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val balance = totalIncome - totalExpense
    val totalReceivable = orders.sumOf { it.remainingAmount() }

    sb.appendLine("LAPORAN KEUANGAN & PESANAN - ${escapeCsv(laundryName)}")
    sb.appendLine("Periode,${escapeCsv(periodLabel)}")
    sb.appendLine("Diekspor pada,${escapeCsv(SimpleDateFormat("dd/MM/yyyy HH:mm", indonesiaLocale).format(Date()))}")
    sb.appendLine()
    sb.appendLine("RINGKASAN")
    sb.appendLine("Total Pemasukan,$totalIncome")
    sb.appendLine("Total Pengeluaran,$totalExpense")
    sb.appendLine("Selisih (Laba Bersih),$balance")
    sb.appendLine("Total Piutang Belum Lunas,$totalReceivable")
    sb.appendLine()
    sb.appendLine("CATATAN KEUANGAN")
    sb.appendLine("Tanggal,Jenis,Sumber,Keterangan,Nomor Pesanan,Pelanggan,Dicatat Oleh,Nominal (Rp)")
    financeEntries.forEach { entry ->
        sb.appendLine(
            listOf(
                escapeCsv(entry.dateKey),
                escapeCsv(entry.resolvedType().label),
                escapeCsv(entry.resolvedSource().label),
                escapeCsv(entry.description),
                escapeCsv(entry.orderNumber ?: "-"),
                escapeCsv(entry.customerName ?: "-"),
                escapeCsv(entry.createdByName),
                entry.amount.toString(),
            ).joinToString(",")
        )
    }
    sb.appendLine()
    sb.appendLine("DAFTAR PESANAN & PIUTANG")
    sb.appendLine("Tanggal,No. Pesanan,Pelanggan,No. HP,Layanan,Status Pesanan,Status Bayar,Total (Rp),Dibayar (Rp),Sisa Piutang (Rp),Kasir")
    orders.forEach { order ->
        sb.appendLine(
            listOf(
                escapeCsv(order.orderDateKey),
                escapeCsv(order.orderNumber),
                escapeCsv(order.customerName),
                escapeCsv(order.customerPhone),
                escapeCsv(order.itemsSummary),
                escapeCsv(order.resolvedStatus().label),
                escapeCsv(order.resolvedPaymentStatus().label),
                order.totalAmount.toString(),
                order.paidAmount.toString(),
                order.remainingAmount().toString(),
                escapeCsv(order.createdByName),
            ).joinToString(",")
        )
    }
    return sb.toString()
}

fun buildSpreadsheetTsv(
    laundryName: String,
    orders: List<LaundryOrder>,
    financeEntries: List<FinanceEntry>,
    periodLabel: String,
): String {
    val sb = StringBuilder()
    sb.appendLine("LAPORAN $laundryName\t$periodLabel")
    sb.appendLine("Tanggal\tJenis\tSumber\tKeterangan\tNominal")
    financeEntries.forEach { e ->
        sb.appendLine("${e.dateKey}\t${e.resolvedType().label}\t${e.resolvedSource().label}\t${e.description.replace("\t", " ")}\t${e.amount}")
    }
    sb.appendLine()
    sb.appendLine("No. Pesanan\tTanggal\tPelanggan\tLayanan\tStatus\tTotal\tDibayar\tPiutang")
    orders.forEach { o ->
        sb.appendLine("${o.orderNumber}\t${o.orderDateKey}\t${o.customerName}\t${o.itemsSummary}\t${o.resolvedStatus().label}\t${o.totalAmount}\t${o.paidAmount}\t${o.remainingAmount()}")
    }
    return sb.toString()
}

fun exportCsvToGoogleSheets(
    context: Context,
    laundryName: String,
    orders: List<LaundryOrder>,
    financeEntries: List<FinanceEntry>,
    periodLabel: String,
    preferGoogleSheetsApp: Boolean = true,
) {
    val csv = buildSpreadsheetCsv(laundryName, orders, financeEntries, periodLabel)
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val file = File(exportDir, "Laporan_Omega_Laundry_$stamp.csv")
    file.writeText(csv, Charsets.UTF_8)

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    if (preferGoogleSheetsApp) {
        val sheetsIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/csv")
            setPackage("com.google.android.apps.docs.editors.sheets")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(sheetsIntent)
            return
        } catch (_: Exception) {
            // Fall through to share sheet chooser
        }
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Laporan $laundryName ($periodLabel)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Buka / Ekspor ke Google Sheets")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(chooser)
    } catch (_: Exception) {
        Toast.makeText(context, "Tidak ada aplikasi spreadsheet ditemukan. Gunakan Salin Tabel.", Toast.LENGTH_LONG).show()
    }
}

fun copyReportForGoogleSheets(
    context: Context,
    laundryName: String,
    orders: List<LaundryOrder>,
    financeEntries: List<FinanceEntry>,
    periodLabel: String,
) {
    val tsv = buildSpreadsheetTsv(laundryName, orders, financeEntries, periodLabel)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Laporan $laundryName", tsv))
    Toast.makeText(context, "Data tabel disalin! Tempel (Paste) langsung di Google Sheets.", Toast.LENGTH_LONG).show()
}
