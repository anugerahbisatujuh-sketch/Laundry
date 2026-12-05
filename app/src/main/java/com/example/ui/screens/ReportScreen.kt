package com.example.ui.screens

import android.print.PrintDocumentInfo
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FinanceEntry
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.OmegaDanger
import com.example.ui.theme.OmegaDangerContainer
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.util.ReportPeriod
import com.example.util.buildReport
import com.example.util.buildReportSummaryText
import com.example.util.exportCsvToGoogleSheets
import com.example.util.formatDateKey
import com.example.util.formatQuantity
import com.example.util.formatRupiah
import com.example.util.printPdfFile
import com.example.util.sendReportPdf
import com.example.util.shareText
import com.example.util.ReportPdf

private const val MAX_ROWS = 10

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    laundry: Laundry,
    orders: List<LaundryOrder>,
    financeEntries: List<FinanceEntry>,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(ReportPeriod.THIS_MONTH) }
    val report = remember(period, orders, financeEntries) { buildReport(period, orders, financeEntries) }

    Scaffold(
        containerColor = OmegaSurface,
        topBar = {
            TopAppBar(
                title = { Text("Laporan", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("report_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OmegaTeal),
            )
        },
        bottomBar = {
            Surface(color = OmegaSurface, shadowElevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { sendReportPdf(context, laundry, report) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_report_pdf_button"),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bagikan laporan PDF")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { shareText(context, buildReportSummaryText(laundry.name, report), "Kirim ringkasan") },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, OmegaTeal),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ringkasan", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    val file = ReportPdf.create(context, laundry, report)
                                    printPdfFile(context, file, "Laporan ${laundry.name}", pageCount = PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Gagal mencetak: ${e.localizedMessage}",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, OmegaTeal),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cetak", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val range = period.range()
                                val inRange = { key: String -> range == null || (key >= range.first && key <= range.second) }
                                exportCsvToGoogleSheets(
                                    context = context,
                                    laundryName = laundry.name,
                                    orders = orders.filter { inRange(it.orderDateKey) },
                                    financeEntries = financeEntries.filter { inRange(it.dateKey) },
                                    periodLabel = period.label,
                                    preferGoogleSheetsApp = false,
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, OmegaTeal),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV", maxLines = 1)
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReportPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OmegaTealSoft,
                            selectedLabelColor = OmegaTeal,
                        ),
                    )
                }
            }
            Text(
                text = report.rangeLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = OmegaTextSecondary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    label = "Pesanan",
                    value = report.orderCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                SummaryMetricCard(
                    label = "Nilai pesanan",
                    value = formatRupiah(report.orderValue),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard(
                    label = "Uang masuk",
                    value = formatRupiah(report.cashIn),
                    modifier = Modifier.weight(1f),
                )
                SummaryMetricCard(
                    label = "Pengeluaran",
                    value = formatRupiah(report.cashOut),
                    containerColor = OmegaDangerContainer,
                    valueColor = OmegaDanger,
                    modifier = Modifier.weight(1f),
                )
            }
            SummaryMetricCard(
                label = "Laba bersih (uang masuk - pengeluaran)",
                value = formatRupiah(report.netProfit),
                valueColor = if (report.netProfit >= 0) OmegaTeal else OmegaDanger,
                modifier = Modifier.fillMaxWidth(),
            )
            SummaryMetricCard(
                label = "Piutang belum lunas (${report.receivables.size} nota)",
                value = formatRupiah(report.receivableTotal),
                containerColor = OmegaDangerContainer,
                valueColor = OmegaDanger,
                modifier = Modifier.fillMaxWidth(),
            )

            if (report.orderCount == 0 && report.cashIn == 0L && report.cashOut == 0L) {
                EmptyStateCard(
                    icon = Icons.Default.TableChart,
                    title = "Belum ada data pada periode ini",
                    subtitle = "Coba pilih periode lain, misalnya Bulan ini atau Semua.",
                )
            }

            if (report.byService.isNotEmpty()) {
                SectionTitle("Rincian per layanan")
                OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        report.byService.take(MAX_ROWS).forEach { s ->
                            LineRow(
                                title = s.name,
                                subtitle = formatQuantity(s.quantity, s.unit),
                                value = formatRupiah(s.revenue),
                            )
                        }
                        MoreNote(report.byService.size)
                    }
                }
            }

            if (report.byDay.isNotEmpty()) {
                SectionTitle("Per hari")
                val maxIncome = (report.byDay.maxOfOrNull { it.income } ?: 0L).coerceAtLeast(1L)
                OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        report.byDay.take(31).forEach { d ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = formatDateKey(d.dateKey),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OmegaTextPrimary,
                                    )
                                    Text(
                                        text = formatRupiah(d.income),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = OmegaTeal,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .background(OmegaTealSoft, RoundedCornerShape(3.dp)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((d.income.toFloat() / maxIncome).coerceIn(0f, 1f))
                                            .height(6.dp)
                                            .background(OmegaTeal, RoundedCornerShape(3.dp)),
                                    )
                                }
                                Text(
                                    text = "${d.orderCount} pesanan" +
                                        if (d.expense > 0L) " · keluar ${formatRupiah(d.expense)}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OmegaTextSecondary,
                                )
                            }
                        }
                        if (report.byDay.size > 31) {
                            Text(
                                text = "+${report.byDay.size - 31} hari lainnya ada di PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = OmegaTextSecondary,
                            )
                        }
                    }
                }
            }

            if (report.topCustomers.isNotEmpty()) {
                SectionTitle("Pelanggan teratas")
                OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        report.topCustomers.take(5).forEach { c ->
                            LineRow(
                                title = c.name,
                                subtitle = "${c.orderCount} pesanan",
                                value = formatRupiah(c.total),
                            )
                        }
                    }
                }
            }

            if (report.receivables.isNotEmpty()) {
                SectionTitle("Piutang belum lunas")
                OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        report.receivables.take(MAX_ROWS).forEach { r ->
                            LineRow(
                                title = "${r.customerName} · ${r.orderNumber}",
                                subtitle = formatDateKey(r.dateKey),
                                value = formatRupiah(r.remaining),
                                valueColor = OmegaDanger,
                            )
                        }
                        MoreNote(report.receivables.size)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = OmegaTextSecondary,
    )
}

@Composable
private fun MoreNote(total: Int) {
    if (total > MAX_ROWS) {
        Text(
            text = "+${total - MAX_ROWS} lainnya ada di PDF",
            style = MaterialTheme.typography.bodySmall,
            color = OmegaTextSecondary,
        )
    }
}

@Composable
private fun LineRow(
    title: String,
    subtitle: String,
    value: String,
    valueColor: Color = OmegaTextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = OmegaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OmegaTextSecondary,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
    }
}
