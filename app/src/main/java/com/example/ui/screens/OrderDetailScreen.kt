package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.FinanceEntry
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.util.buildWhatsAppReceiptText
import com.example.util.formatQuantity
import com.example.util.formatRupiah
import com.example.util.formatTimestampShort
import com.example.util.openWhatsAppReceipt
import com.example.util.printReceipt
import com.example.util.sendReceiptPdf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    laundry: Laundry,
    order: LaundryOrder?,
    orderPayments: List<FinanceEntry>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAdvanceStatus: (LaundryOrder) -> Unit,
    onRecordPayment: (LaundryOrder, Long) -> Unit,
    openReceiptOnStart: Boolean = false,
) {
    val context = LocalContext.current
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showReceiptDialog by remember { mutableStateOf(openReceiptOnStart) }

    Scaffold(
        containerColor = OmegaSurface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detail pesanan",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OmegaTeal),
            )
        },
        bottomBar = {
            if (order != null) {
                val nextStatus = order.resolvedStatus().nextStatus()
                val remaining = order.remainingAmount()
                Surface(
                    color = OmegaSurface,
                    shadowElevation = 4.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (nextStatus != null) {
                            Button(
                                onClick = { onAdvanceStatus(order) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("advance_status_button"),
                            ) {
                                Text(
                                    text = "Ubah status ke ${nextStatus.label}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (remaining > 0L) {
                                OutlinedButton(
                                    onClick = { showPaymentDialog = true },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, OmegaTeal),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("record_payment_button"),
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Catat pembayaran", maxLines = 1)
                                }
                            }

                            Button(
                                onClick = { showReceiptDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("send_receipt_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kirim nota", maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (order == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Pesanan tidak ditemukan.", color = OmegaTextSecondary)
            }
            return@Scaffold
        }

        val currentStatus = order.resolvedStatus()
        val remaining = order.remainingAmount()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Customer name & phone (Mockup #4)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OmegaTextPrimary,
                    )
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.labelLarge,
                        color = OmegaTeal,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = order.customerPhone.ifBlank { "Tanpa nomor HP" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = OmegaTextSecondary,
                )
                Text(
                    text = "${formatTimestampShort(order.createdAt)} · Kasir: ${order.createdByName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OmegaTextSecondary,
                )
            }

            // Line items card (Mockup #4)
            OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${item.serviceName} · ${formatQuantity(item.quantity, item.unit)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OmegaTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = formatRupiah(item.subtotal),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = OmegaTextPrimary,
                            )
                        }
                    }
                    if (order.notes.isNotBlank()) {
                        Text(
                            text = "Catatan: ${order.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OmegaTextSecondary,
                        )
                    }
                }
            }

            // Total card (Mockup #4)
            OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OmegaTextPrimary,
                        )
                        Text(
                            text = formatRupiah(order.totalAmount),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OmegaTextPrimary,
                        )
                    }
                    if (order.paidAmount > 0L || remaining > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Sudah dibayar", style = MaterialTheme.typography.bodyMedium, color = OmegaTextSecondary)
                            Text(formatRupiah(order.paidAmount), style = MaterialTheme.typography.bodyMedium, color = OmegaTeal)
                        }
                        if (remaining > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Sisa piutang", style = MaterialTheme.typography.bodyMedium, color = OmegaTextSecondary)
                                Text(
                                    text = formatRupiah(remaining),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            // 4-step Status Stepper (Mockup #4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.bodyLarge,
                    color = OmegaTextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OrderStatus.entries.forEach { step ->
                        val reached = step.ordinal <= currentStatus.ordinal
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) OmegaTeal else Color(0xFFD2D8D7)),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = step.label,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (reached) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (reached) OmegaTeal else OmegaTextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Payment Status Card (Mockup #4)
            OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pembayaran",
                        style = MaterialTheme.typography.titleMedium,
                        color = OmegaTextPrimary,
                    )
                    PaymentStatusPill(status = order.resolvedPaymentStatus())
                }
            }

            if (orderPayments.isNotEmpty()) {
                Text(
                    text = "Riwayat pembayaran",
                    style = MaterialTheme.typography.titleSmall,
                    color = OmegaTextSecondary,
                )
                orderPayments.forEach { pay ->
                    OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.description, style = MaterialTheme.typography.bodyMedium, color = OmegaTextPrimary)
                                Text(
                                    text = "${formatTimestampShort(pay.createdAt)} · ${pay.createdByName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OmegaTextSecondary,
                                )
                            }
                            Text(
                                text = formatRupiah(pay.amount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = OmegaTeal,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReceiptDialog && order != null) {
        ReceiptActionsDialog(
            order = order,
            onDismiss = { showReceiptDialog = false },
            onSendPdfWhatsApp = {
                showReceiptDialog = false
                sendReceiptPdf(context, laundry, order, orderPayments, viaWhatsApp = true)
            },
            onSendTextWhatsApp = {
                showReceiptDialog = false
                openWhatsAppReceipt(context, order.customerPhone, buildWhatsAppReceiptText(laundry.name, order))
            },
            onShareOther = {
                showReceiptDialog = false
                sendReceiptPdf(context, laundry, order, orderPayments, viaWhatsApp = false)
            },
            onPrint = {
                showReceiptDialog = false
                printReceipt(context, laundry, order, orderPayments)
            },
        )
    }

    if (showPaymentDialog && order != null) {
        RecordPaymentDialog(
            remainingAmount = order.remainingAmount(),
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amount ->
                showPaymentDialog = false
                onRecordPayment(order, amount)
            },
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    remainingAmount: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var isFullPay by remember { mutableStateOf(true) }
    var customAmountText by remember { mutableStateOf(remainingAmount.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat pembayaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sisa yang harus dibayar: ${formatRupiah(remainingAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmegaTextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isFullPay,
                        onClick = {
                            isFullPay = true
                            customAmountText = remainingAmount.toString()
                            error = null
                        },
                        label = { Text("Bayar Lunas") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OmegaTealSoft,
                            selectedLabelColor = OmegaTeal,
                        ),
                    )
                    FilterChip(
                        selected = !isFullPay,
                        onClick = {
                            isFullPay = false
                            customAmountText = ""
                            error = null
                        },
                        label = { Text("Sebagian (Cicil)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OmegaTealSoft,
                            selectedLabelColor = OmegaTeal,
                        ),
                    )
                }
                if (!isFullPay) {
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = {
                            customAmountText = it.filter { ch -> ch.isDigit() }
                            error = null
                        },
                        label = { Text("Nominal dibayar (Rp)") },
                        placeholder = { Text("Contoh: 20000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.testTag("payment_partial_amount_input"),
                    )
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = if (isFullPay) {
                        remainingAmount
                    } else {
                        customAmountText.toLongOrNull() ?: 0L
                    }
                    if (amount <= 0L || amount > remainingAmount) {
                        error = "Nominal harus antara Rp 1 dan ${formatRupiah(remainingAmount)}"
                    } else {
                        onConfirm(amount)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                modifier = Modifier.testTag("confirm_payment_button"),
            ) {
                Text("Simpan pembayaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
private fun ReceiptActionsDialog(
    order: LaundryOrder,
    onDismiss: () -> Unit,
    onSendPdfWhatsApp: () -> Unit,
    onSendTextWhatsApp: () -> Unit,
    onShareOther: () -> Unit,
    onPrint: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kirim nota ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (order.customerPhone.isBlank()) {
                        "Pelanggan belum punya nomor HP. Kamu bisa memilih kontak sendiri di WhatsApp."
                    } else {
                        "Dikirim ke ${order.customerName} (${order.customerPhone})"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmegaTextSecondary,
                )
                Button(
                    onClick = onSendPdfWhatsApp,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_pdf_whatsapp_button"),
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kirim nota PDF ke WhatsApp")
                }
                OutlinedButton(
                    onClick = onSendTextWhatsApp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OmegaTeal),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kirim nota teks ke WhatsApp")
                }
                OutlinedButton(
                    onClick = onShareOther,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OmegaTeal),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bagikan PDF ke aplikasi lain")
                }
                OutlinedButton(
                    onClick = onPrint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OmegaTeal),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OmegaTeal),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cetak nota")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
    )
}
