package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.model.Laundry
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Membuat laporan PDF ukuran A4. Halaman baru dibuat otomatis bila isi melebihi satu halaman. */
object ReportPdf {
    private const val W = 595
    private const val H = 842
    private const val M = 36f
    private const val BOTTOM = H - 48f

    private val teal = Color.parseColor("#0B7A70")
    private val grey = Color.parseColor("#5D6D6B")
    private val ink = Color.parseColor("#142120")
    private val red = Color.parseColor("#B3261E")
    private val softBg = Color.parseColor("#E3F4F0")

    private fun paint(size: Float, bold: Boolean = false, color: Int = ink) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    private val body = paint(10f)
    private val bodyBold = paint(10f, bold = true)
    private val muted = paint(9f, color = grey)
    private val h1 = paint(18f, bold = true, color = teal)
    private val h2 = paint(12f, bold = true, color = teal)

    private class Writer(private val doc: PdfDocument, private val footer: String) {
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = M

        init {
            newPage()
        }

        private fun newPage() {
            finishPage()
            pageNumber += 1
            val p = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNumber).create())
            page = p
            canvas = p.canvas
            y = M
        }

        private fun finishPage() {
            val p = page ?: return
            val c = canvas
            if (c != null) {
                val f = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 8f
                    color = Color.parseColor("#5D6D6B")
                }
                c.drawText(footer, M, H - 24f, f)
                val label = "Halaman $pageNumber"
                c.drawText(label, W - M - f.measureText(label), H - 24f, f)
            }
            doc.finishPage(p)
            page = null
            canvas = null
        }

        fun ensure(space: Float) {
            if (y + space > BOTTOM) newPage()
        }

        fun close() {
            finishPage()
        }
    }

    fun create(context: Context, laundry: Laundry, report: ReportData): File {
        val doc = PdfDocument()
        val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date())
        val w = Writer(doc, "${laundry.name} - dicetak $stamp")
        try {
            draw(w, laundry, report)
        } finally {
            w.close()
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(dir, "Laporan_${report.period.name}_$fileStamp.pdf")
        try {
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }

    private fun Writer.text(s: String, p: Paint, x: Float = M, advance: Float = p.textSize + 5f) {
        ensure(advance)
        canvas?.drawText(s, x, y + p.textSize, p)
        y += advance
    }

    private fun Writer.right(s: String, p: Paint, rightEdge: Float, baseY: Float) {
        canvas?.drawText(s, rightEdge - p.measureText(s), baseY, p)
    }

    private fun Writer.rule() {
        canvas?.drawLine(
            M, y, W - M, y,
            Paint().apply {
                color = Color.parseColor("#D5DEDC")
                strokeWidth = 0.8f
            },
        )
        y += 6f
    }

    private fun Writer.section(title: String) {
        ensure(60f)
        y += 10f
        text(title, h2, advance = 20f)
        rule()
    }

    private fun Writer.kv(label: String, value: String, valuePaint: Paint = bodyBold) {
        ensure(18f)
        val base = y + body.textSize
        canvas?.drawText(label, M, base, body)
        right(value, valuePaint, W - M, base)
        y += 18f
    }

    /** Baris tabel dengan kolom kiri berupa teks dan kolom lain rata kanan. */
    private fun Writer.tableRow(cells: List<String>, rightEdges: List<Float>, p: Paint, firstWidth: Float) {
        ensure(16f)
        val base = y + p.textSize
        val first = fit(cells[0], p, firstWidth)
        canvas?.drawText(first, M, base, p)
        for (i in 1 until cells.size) {
            right(cells[i], p, rightEdges[i - 1], base)
        }
        y += 16f
    }

    private fun fit(s: String, p: Paint, width: Float): String {
        if (p.measureText(s) <= width) return s
        var cut = s.length
        while (cut > 1 && p.measureText(s.substring(0, cut) + "...") > width) cut--
        return s.substring(0, cut) + "..."
    }

    private fun draw(w: Writer, laundry: Laundry, r: ReportData) {
        w.text(laundry.name.uppercase(Locale.ROOT), h1, advance = 24f)
        if (laundry.address.isNotBlank()) w.text(laundry.address, muted)
        if (laundry.phone.isNotBlank()) w.text("Telp/WA: ${laundry.phone}", muted)
        w.y += 6f
        w.text("LAPORAN KEUANGAN & PESANAN", paint(13f, bold = true), advance = 20f)
        w.text("Periode: ${r.period.label} (${r.rangeLabel})", body)
        w.rule()

        // Ringkasan
        w.section("Ringkasan")
        w.kv("Jumlah pesanan", r.orderCount.toString())
        w.kv("Nilai pesanan (omzet)", formatRupiah(r.orderValue))
        w.kv("Uang masuk dari pembayaran pesanan", formatRupiah(r.cashInFromOrders))
        w.kv("Pemasukan lain", formatRupiah(r.cashInOther))
        w.kv("Total uang masuk", formatRupiah(r.cashIn))
        w.kv("Total pengeluaran", formatRupiah(r.cashOut), paint(10f, bold = true, color = red))
        w.ensure(30f)
        w.canvas?.drawRect(
            M, w.y, W - M, w.y + 26f,
            Paint().apply { color = softBg },
        )
        val base = w.y + 17f
        w.canvas?.drawText("LABA BERSIH (uang masuk - pengeluaran)", M + 8f, base, bodyBold)
        val netPaint = paint(11f, bold = true, color = if (r.netProfit >= 0) teal else red)
        w.right(formatRupiah(r.netProfit), netPaint, W - M - 8f, base)
        w.y += 32f
        w.kv("Piutang belum lunas (sampai hari ini)", "${formatRupiah(r.receivableTotal)} (${r.receivables.size} nota)", paint(10f, bold = true, color = red))

        // Per layanan
        if (r.byService.isNotEmpty()) {
            w.section("Rincian per layanan")
            val edges = listOf(W - M - 110f, W - M)
            w.tableRow(listOf("Layanan", "Jumlah", "Nilai"), edges, bodyBold, 260f)
            r.byService.forEach {
                w.tableRow(
                    listOf(it.name, formatQuantity(it.quantity, it.unit), formatRupiah(it.revenue)),
                    edges, body, 260f,
                )
            }
        }

        // Per hari
        if (r.byDay.isNotEmpty()) {
            w.section("Rincian per hari")
            val edges = listOf(W - M - 250f, W - M - 120f, W - M)
            w.tableRow(listOf("Tanggal", "Pesanan", "Uang masuk", "Pengeluaran"), edges, bodyBold, 120f)
            r.byDay.forEach {
                w.tableRow(
                    listOf(formatDateKey(it.dateKey), it.orderCount.toString(), formatRupiah(it.income), formatRupiah(it.expense)),
                    edges, body, 120f,
                )
            }
        }

        // Pelanggan teratas
        if (r.topCustomers.isNotEmpty()) {
            w.section("Pelanggan teratas")
            val edges = listOf(W - M - 110f, W - M)
            w.tableRow(listOf("Pelanggan", "Pesanan", "Total belanja"), edges, bodyBold, 260f)
            r.topCustomers.forEach {
                w.tableRow(
                    listOf(it.name, it.orderCount.toString(), formatRupiah(it.total)),
                    edges, body, 260f,
                )
            }
        }

        // Pengeluaran
        if (r.expenses.isNotEmpty()) {
            w.section("Daftar pengeluaran")
            val edges = listOf(W - M)
            w.tableRow(listOf("Keterangan", "Nominal"), edges, bodyBold, 380f)
            r.expenses.forEach {
                w.tableRow(
                    listOf("${formatDateKey(it.dateKey)} - ${it.description}", formatRupiah(it.amount)),
                    edges, body, 380f,
                )
            }
        }

        // Piutang
        if (r.receivables.isNotEmpty()) {
            w.section("Piutang belum lunas")
            val edges = listOf(W - M - 100f, W - M)
            w.tableRow(listOf("Nota / Pelanggan", "Total", "Sisa"), edges, bodyBold, 280f)
            r.receivables.forEach {
                w.tableRow(
                    listOf(
                        "${it.orderNumber} - ${it.customerName} (${formatDateKey(it.dateKey)})",
                        formatRupiah(it.total),
                        formatRupiah(it.remaining),
                    ),
                    edges, body, 280f,
                )
            }
        }
    }
}
