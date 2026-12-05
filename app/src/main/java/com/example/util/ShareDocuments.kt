package com.example.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.FinanceEntry
import com.example.model.Laundry
import com.example.model.LaundryOrder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

private val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

/**
 * Mengirim file PDF. Bila [whatsAppPhone] diisi, WhatsApp dibuka langsung ke chat nomor itu
 * dengan file terlampir. Jika WhatsApp tidak ada, daftar aplikasi berbagi ditampilkan.
 */
fun sharePdfFile(
    context: Context,
    file: File,
    subject: String,
    caption: String,
    whatsAppPhone: String? = null,
    preferWhatsApp: Boolean = false,
) {
    val uri = try {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (e: Exception) {
        toast(context, "File tidak bisa dibagikan: ${e.localizedMessage}")
        return
    }
    val base = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    if (preferWhatsApp) {
        val number = whatsAppPhone?.let { normalizeIndonesianPhoneForWa(it) }.orEmpty()
        for (pkg in whatsAppPackages) {
            val direct = Intent(base).apply {
                setPackage(pkg)
                if (number.isNotBlank()) putExtra("jid", "$number@s.whatsapp.net")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(direct)
                return
            } catch (_: Exception) {
                // Coba WhatsApp Business, lalu daftar aplikasi berbagi.
            }
        }
    }

    val chooser = Intent.createChooser(base, "Kirim PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chooser)
    } catch (_: Exception) {
        toast(context, "Tidak ada aplikasi untuk membagikan file.")
    }
}

fun shareText(context: Context, text: String, title: String = "Bagikan") {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, title).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chooser)
    } catch (_: Exception) {
        toast(context, "Tidak ada aplikasi untuk berbagi.")
    }
}

/** Mencetak file PDF lewat layanan cetak Android (printer WiFi, Bluetooth, atau simpan sebagai PDF). */
fun printPdfFile(context: Context, file: File, jobName: String, pageCount: Int = 1) {
    val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (manager == null) {
        toast(context, "Layanan cetak tidak tersedia di HP ini.")
        return
    }
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback,
        ) {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        input.copyTo(output)
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.localizedMessage)
            }
        }
    }
    manager.print(jobName, adapter, null)
}

// ---- Nota -----------------------------------------------------------------

/** Membuat PDF nota. Mengembalikan null (dan menampilkan pesan) bila gagal. */
fun buildReceiptFile(
    context: Context,
    laundry: Laundry,
    order: LaundryOrder,
    payments: List<FinanceEntry>,
): File? = try {
    ReceiptPdf.create(context, laundry, order, payments)
} catch (e: Exception) {
    toast(context, "Gagal membuat nota: ${e.localizedMessage}")
    null
}

fun sendReceiptPdf(
    context: Context,
    laundry: Laundry,
    order: LaundryOrder,
    payments: List<FinanceEntry>,
    viaWhatsApp: Boolean,
) {
    val file = buildReceiptFile(context, laundry, order, payments) ?: return
    sharePdfFile(
        context = context,
        file = file,
        subject = "Nota ${order.orderNumber} - ${laundry.name}",
        caption = "Nota ${order.orderNumber} dari ${laundry.name}. Terima kasih!",
        whatsAppPhone = order.customerPhone,
        preferWhatsApp = viaWhatsApp,
    )
}

fun printReceipt(
    context: Context,
    laundry: Laundry,
    order: LaundryOrder,
    payments: List<FinanceEntry>,
) {
    val file = buildReceiptFile(context, laundry, order, payments) ?: return
    printPdfFile(context, file, "Nota ${order.orderNumber}", pageCount = 1)
}

// ---- Laporan --------------------------------------------------------------

fun sendReportPdf(context: Context, laundry: Laundry, report: ReportData) {
    val file = try {
        ReportPdf.create(context, laundry, report)
    } catch (e: Exception) {
        toast(context, "Gagal membuat laporan: ${e.localizedMessage}")
        return
    }
    sharePdfFile(
        context = context,
        file = file,
        subject = "Laporan ${laundry.name} (${report.period.label})",
        caption = "Laporan ${laundry.name} - ${report.period.label} (${report.rangeLabel})",
        preferWhatsApp = false,
    )
}
