package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.RectF
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.R
import com.example.model.FinanceEntry
import com.example.model.Laundry
import com.example.model.LaundryOrder
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PAGE_WIDTH = 226
private const val MARGIN = 12f
private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN

/** Penggambar sederhana. Bila canvas null, hanya menghitung tinggi. */
private class ReceiptPen(val canvas: Canvas?) {
    var y = 14f

    fun center(text: String, p: Paint) {
        y += p.textSize
        canvas?.drawText(text, (PAGE_WIDTH - p.measureText(text)) / 2f, y, p)
        y += 3f
    }

    fun left(text: String, p: Paint) {
        y += p.textSize
        canvas?.drawText(text, MARGIN, y, p)
        y += 3f
    }

    fun wrapped(text: String, p: Paint, centered: Boolean = false) {
        wrapText(text, p, CONTENT_WIDTH).forEach { if (centered) center(it, p) else left(it, p) }
    }

    fun row(left: String, right: String, p: Paint) {
        y += p.textSize
        canvas?.drawText(left, MARGIN, y, p)
        canvas?.drawText(right, PAGE_WIDTH - MARGIN - p.measureText(right), y, p)
        y += 3f
    }

    fun line() {
        y += 2f
        canvas?.drawLine(
            MARGIN, y, PAGE_WIDTH - MARGIN, y,
            Paint().apply {
                color = Color.parseColor("#B8C4C2")
                strokeWidth = 0.6f
                pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)
            },
        )
        y += 5f
    }

    fun gap(h: Float) {
        y += h
    }
}

internal fun wrapText(text: String, p: Paint, maxWidth: Float): List<String> {
    val result = mutableListOf<String>()
    var current = ""
    for (word in text.split(' ').filter { it.isNotEmpty() }) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (p.measureText(candidate) <= maxWidth) {
            current = candidate
        } else {
            if (current.isNotEmpty()) result += current
            var rest = word
            // Kata yang lebih panjang dari satu baris dipotong paksa.
            while (p.measureText(rest) > maxWidth && rest.length > 1) {
                var cut = rest.length - 1
                while (cut > 1 && p.measureText(rest.substring(0, cut)) > maxWidth) cut--
                result += rest.substring(0, cut)
                rest = rest.substring(cut)
            }
            current = rest
        }
    }
    if (current.isNotEmpty()) result += current
    return if (result.isEmpty()) listOf("") else result
}

/**
 * Membuat nota berbentuk PDF selebar kertas struk 80 mm (226 pt).
 * Tinggi halaman mengikuti isi nota, jadi tidak ada ruang kosong.
 */
object ReceiptPdf {

    private val teal = Color.parseColor("#0B7A70")
    private val grey = Color.parseColor("#5D6D6B")
    private val ink = Color.parseColor("#142120")

    private fun paint(size: Float, bold: Boolean = false, color: Int = ink) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private val normal = paint(8.5f)
    private val small = paint(7.5f, color = grey)
    private val bold = paint(8.5f, bold = true)
    private val title = paint(11f, bold = true, color = teal)
    private val big = paint(10.5f, bold = true)

    fun create(
        context: Context,
        laundry: Laundry,
        order: LaundryOrder,
        payments: List<FinanceEntry>,
    ): File {
        val logo: Bitmap? = runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeResource(context.resources, R.drawable.omega_logo, opts)
        }.getOrNull()

        val measurePen = ReceiptPen(null)
        render(measurePen, laundry, order, payments, logo, logo != null)
        val height = (measurePen.y + 16f).toInt()

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, height, 1).create())
        render(ReceiptPen(page.canvas), laundry, order, payments, logo, logo != null)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "Nota_${order.orderNumber}.pdf")
        try {
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }

    private fun render(
        pen: ReceiptPen,
        laundry: Laundry,
        order: LaundryOrder,
        payments: List<FinanceEntry>,
        logo: Bitmap?,
        hasLogo: Boolean,
    ) {
        if (logo != null) {
            val h = 52f
            val w = h * logo.width / logo.height
            val left = (PAGE_WIDTH - w) / 2f
            pen.canvas?.drawBitmap(
                logo,
                null,
                RectF(left, pen.y, left + w, pen.y + h),
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
            )
            pen.gap(h + 4f)
        }
        if (!hasLogo || !laundry.name.equals("Omega Laundry Express", ignoreCase = true)) {
            pen.wrapped(laundry.name.uppercase(Locale.ROOT), title, centered = true)
        }
        if (laundry.address.isNotBlank()) pen.wrapped(laundry.address, small, centered = true)
        if (laundry.phone.isNotBlank()) pen.center("Telp/WA: ${laundry.phone}", small)
        pen.gap(2f)
        pen.line()

        pen.row("No. Nota", order.orderNumber, bold)
        pen.row("Tanggal", formatTimestampShort(order.createdAt), normal)
        pen.row("Kasir", order.createdByName.ifBlank { "-" }, normal)
        pen.row("Pelanggan", order.customerName.take(26), normal)
        if (order.customerPhone.isNotBlank()) pen.row("No. HP", order.customerPhone, normal)
        pen.line()

        order.items.forEach { item ->
            pen.wrapped(item.serviceName, bold)
            pen.row(
                "${formatQuantity(item.quantity, item.unit)} x ${formatRupiah(item.unitPrice)}",
                formatRupiah(item.subtotal),
                normal,
            )
            pen.gap(2f)
        }
        pen.line()

        pen.row("TOTAL", formatRupiah(order.totalAmount), big)
        pen.gap(2f)
        val history = payments.sortedBy { it.createdAt?.millis ?: 0L }
        history.forEach { pay ->
            val label = pay.description.substringBefore(' ').ifBlank { "Bayar" }
            pen.row("$label (${formatTimestampDate(pay.createdAt)})", formatRupiah(pay.amount), normal)
        }
        if (history.isEmpty() && order.paidAmount > 0L) {
            pen.row("Dibayar", formatRupiah(order.paidAmount), normal)
        }
        val remaining = order.remainingAmount()
        if (remaining > 0L) {
            pen.row("SISA BAYAR", formatRupiah(remaining), big)
        } else {
            pen.center("*** LUNAS ***", big)
        }
        pen.line()

        pen.row("Status cucian", order.resolvedStatus().label, normal)
        pen.row("Status bayar", order.resolvedPaymentStatus().label, normal)
        if (order.notes.isNotBlank()) {
            pen.gap(2f)
            pen.wrapped("Catatan: ${order.notes}", small)
        }
        pen.line()
        pen.center("Terima kasih telah mencuci di", small)
        pen.center(laundry.name, bold)
        pen.gap(2f)
        pen.center("Dicetak ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date())}", small)
    }
}
