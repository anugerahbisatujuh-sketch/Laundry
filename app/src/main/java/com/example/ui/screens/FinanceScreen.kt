package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FinanceEntry
import com.example.model.FinanceType
import com.example.model.LaundryOrder
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaDanger
import com.example.ui.theme.OmegaDangerContainer
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.PaymentPaidBg
import com.example.ui.theme.PaymentPaidText
import com.example.util.copyReportForGoogleSheets
import com.example.util.currentMonthPrefix
import com.example.util.exportCsvToGoogleSheets
import com.example.util.formatRupiah
import com.example.util.formatTimestampShort
import com.example.util.todayDateKey

enum class FinancePeriod(val label: String) {
    TODAY("Hari ini"),
    THIS_MONTH("Bulan ini"),
    ALL("Semua"),
}

@Composable
fun FinanceScreen(
    laundryName: String,
    financeEntries: List<FinanceEntry>,
    orders: List<LaundryOrder>,
    onAddManualEntry: (type: FinanceType, amount: Long, description: String) -> Unit,
    onOpenReport: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(FinancePeriod.TODAY) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val todayKey = remember { todayDateKey() }
    val monthPrefix = remember { currentMonthPrefix() }

    val filteredEntries = remember(financeEntries, selectedPeriod, todayKey, monthPrefix) {
        when (selectedPeriod) {
            FinancePeriod.TODAY -> financeEntries.filter { it.dateKey == todayKey }
            FinancePeriod.THIS_MONTH -> financeEntries.filter { it.dateKey.startsWith(monthPrefix) }
            FinancePeriod.ALL -> financeEntries
        }
    }
    val filteredOrders = remember(orders, selectedPeriod, todayKey, monthPrefix) {
        when (selectedPeriod) {
            FinancePeriod.TODAY -> orders.filter { it.orderDateKey == todayKey }
            FinancePeriod.THIS_MONTH -> orders.filter { it.orderDateKey.startsWith(monthPrefix) }
            FinancePeriod.ALL -> orders
        }
    }

    val totalIncome = filteredEntries.filter { it.type == FinanceType.INCOME.name }.sumOf { it.amount }
    val totalExpense = filteredEntries.filter { it.type == FinanceType.EXPENSE.name }.sumOf { it.amount }
    val balance = totalIncome - totalExpense

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = OmegaSurface,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = OmegaTeal,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_finance_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Catat keuangan")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Keuangan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OmegaTextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenReport,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                            modifier = Modifier.testTag("open_report_button"),
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Laporan")
                        }
                        OutlinedButton(
                            onClick = { showExportDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OmegaTeal),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                            modifier = Modifier.testTag("export_sheets_button"),
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sheets")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinancePeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OmegaTealSoft,
                                selectedLabelColor = OmegaTeal,
                            ),
                        )
                    }
                }
            }
            HorizontalDivider(color = OmegaCardBorder)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryMetricCard(
                            label = "Pemasukan",
                            value = formatRupiah(totalIncome),
                            modifier = Modifier.weight(1f),
                        )
                        SummaryMetricCard(
                            label = "Pengeluaran",
                            value = formatRupiah(totalExpense),
                            containerColor = OmegaDangerContainer,
                            valueColor = OmegaDanger,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SummaryMetricCard(
                        label = "Selisih (${selectedPeriod.label})",
                        value = formatRupiah(balance),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Riwayat transaksi",
                        style = MaterialTheme.typography.titleMedium,
                        color = OmegaTextSecondary,
                    )
                }

                if (filteredEntries.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = "Belum ada catatan keuangan",
                            subtitle = "Pembayaran pesanan otomatis tercatat di sini. Ketuk + untuk menambah pengeluaran atau pemasukan lain.",
                        )
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val isIncome = entry.type == FinanceType.INCOME.name
                        OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.description,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = OmegaTextPrimary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        StatusBadge(
                                            text = entry.resolvedSource().label,
                                            backgroundColor = if (isIncome) PaymentPaidBg else OmegaDangerContainer,
                                            textColor = if (isIncome) PaymentPaidText else OmegaDanger,
                                        )
                                        Text(
                                            text = formatTimestampShort(entry.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OmegaTextSecondary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${if (isIncome) "+" else "-"}${formatRupiah(entry.amount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isIncome) OmegaTeal else OmegaDanger,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddFinanceDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { type, amount, desc ->
                showAddDialog = false
                onAddManualEntry(type, amount, desc)
            },
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Ekspor ke Google Sheets") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Periode: ${selectedPeriod.label} (${filteredEntries.size} transaksi, ${filteredOrders.size} pesanan)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OmegaTextSecondary,
                    )
                    Button(
                        onClick = {
                            showExportDialog = false
                            exportCsvToGoogleSheets(
                                context = context,
                                laundryName = laundryName,
                                orders = filteredOrders,
                                financeEntries = filteredEntries,
                                periodLabel = selectedPeriod.label,
                                preferGoogleSheetsApp = true,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_google_sheets_button"),
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buka langsung di Google Sheets")
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            exportCsvToGoogleSheets(
                                context = context,
                                laundryName = laundryName,
                                orders = filteredOrders,
                                financeEntries = filteredEntries,
                                periodLabel = selectedPeriod.label,
                                preferGoogleSheetsApp = false,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OmegaTeal),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Bagikan file CSV / Simpan ke Drive")
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            copyReportForGoogleSheets(
                                context = context,
                                laundryName = laundryName,
                                orders = filteredOrders,
                                financeEntries = filteredEntries,
                                periodLabel = selectedPeriod.label,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OmegaCardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Salin tabel untuk ditempel di Sheets")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Tutup") }
            },
        )
    }
}

@Composable
private fun AddFinanceDialog(
    onDismiss: () -> Unit,
    onConfirm: (FinanceType, Long, String) -> Unit,
) {
    var selectedType by remember { mutableStateOf(FinanceType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat keuangan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == FinanceType.EXPENSE,
                        onClick = { selectedType = FinanceType.EXPENSE },
                        label = { Text("Pengeluaran") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OmegaDangerContainer,
                            selectedLabelColor = OmegaDanger,
                        ),
                    )
                    FilterChip(
                        selected = selectedType == FinanceType.INCOME,
                        onClick = { selectedType = FinanceType.INCOME },
                        label = { Text("Pemasukan lain") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OmegaTealSoft,
                            selectedLabelColor = OmegaTeal,
                        ),
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { ch -> ch.isDigit() }
                        error = null
                    },
                    label = { Text("Nominal (Rp) *") },
                    placeholder = { Text("Contoh: 50000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.testTag("finance_amount_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it.take(200)
                        error = null
                    },
                    label = { Text("Keterangan *") },
                    placeholder = { Text("Contoh: Beli deterjen & pewangi") },
                    modifier = Modifier.testTag("finance_desc_input"),
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    when {
                        amount <= 0L -> error = "Nominal harus lebih dari 0."
                        description.isBlank() -> error = "Keterangan wajib diisi."
                        else -> onConfirm(selectedType, amount, description.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                modifier = Modifier.testTag("finance_save_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
