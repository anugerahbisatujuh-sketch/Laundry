package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Customer
import com.example.model.LaundryService
import com.example.model.OrderLineItem
import com.example.model.PaymentStatus
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.util.formatQuantity
import com.example.util.formatRupiah
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewOrderScreen(
    customers: List<Customer>,
    services: List<LaundryService>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveCustomer: suspend (name: String, phone: String, notes: String) -> Result<String>,
    onCreateOrder: suspend (
        customer: Customer,
        items: List<OrderLineItem>,
        notes: String,
        initialPaidAmount: Long,
    ) -> Result<String>,
    onOrderCreated: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val activeServices = remember(services) { services.filter { it.active } }

    var customerQuery by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }

    var selectedService by remember(activeServices) {
        mutableStateOf(activeServices.firstOrNull())
    }
    var showServiceDropdown by remember { mutableStateOf(false) }
    var quantity by remember { mutableDoubleStateOf(3.0) }
    var showEditQtyDialog by remember { mutableStateOf(false) }

    val extraItems = remember { mutableStateListOf<OrderLineItem>() }
    var notes by remember { mutableStateOf("") }

    var initialPaymentMode by remember { mutableStateOf(PaymentStatus.UNPAID) }
    var partialAmountText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val currentItem = selectedService?.let { svc ->
        OrderLineItem(
            serviceId = svc.id,
            serviceName = svc.name,
            unit = svc.unit,
            unitPrice = svc.price,
            quantity = quantity,
            subtotal = (svc.price * quantity).roundToLong().coerceAtLeast(1L),
        )
    }

    val allItems = remember(currentItem, extraItems.toList()) {
        buildList {
            addAll(extraItems)
            if (currentItem != null) add(currentItem)
        }
    }
    val totalAmount = allItems.sumOf { it.subtotal }

    Scaffold(
        containerColor = OmegaSurface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pesanan baru",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("new_order_back_button")) {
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
            Surface(
                color = OmegaSurface,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    HorizontalDivider(color = OmegaCardBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.titleMedium,
                                color = OmegaTextSecondary,
                            )
                            Text(
                                text = formatRupiah(totalAmount),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = OmegaTextPrimary,
                                modifier = Modifier.testTag("new_order_total_text"),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val cust = selectedCustomer
                                if (cust == null) {
                                    validationError = "Pilih atau tambah pelanggan terlebih dahulu."
                                    return@Button
                                }
                                if (allItems.isEmpty() || totalAmount <= 0L) {
                                    validationError = "Pilih layanan dan jumlah minimal 1."
                                    return@Button
                                }
                                val initialPaid = when (initialPaymentMode) {
                                    PaymentStatus.UNPAID -> 0L
                                    PaymentStatus.PAID -> totalAmount
                                    PaymentStatus.PARTIAL -> {
                                        val parsed = partialAmountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
                                        if (parsed <= 0L || parsed >= totalAmount) {
                                            validationError = "Nominal DP harus lebih dari Rp 0 dan kurang dari total."
                                            return@Button
                                        }
                                        parsed
                                    }
                                }
                                validationError = null
                                scope.launch {
                                    val res = onCreateOrder(cust, allItems, notes, initialPaid)
                                    res.onSuccess { orderId -> onOrderCreated(orderId) }
                                        .onFailure { validationError = it.localizedMessage ?: "Gagal menyimpan pesanan" }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_order_button"),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = "Simpan pesanan",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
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
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // 1. Pelanggan (Mockup #3)
            Text(
                text = "Pelanggan",
                style = MaterialTheme.typography.bodyLarge,
                color = OmegaTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedCustomer?.let { "${it.name}${if (it.phone.isNotBlank()) " · ${it.phone}" else ""}" } ?: customerQuery,
                    onValueChange = {
                        selectedCustomer = null
                        customerQuery = it
                        showCustomerPicker = true
                    },
                    placeholder = { Text("Cari atau pilih pelanggan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OmegaTeal,
                        unfocusedBorderColor = OmegaCardBorder,
                    ),
                    trailingIcon = {
                        if (selectedCustomer != null) {
                            IconButton(onClick = {
                                selectedCustomer = null
                                customerQuery = ""
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus pilihan")
                            }
                        } else {
                            IconButton(onClick = { showCustomerPicker = !showCustomerPicker }) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Pilih pelanggan")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_search_input"),
                )

                val filteredCustomers = remember(customers, customerQuery) {
                    val q = customerQuery.trim().lowercase()
                    if (q.isBlank()) customers.take(8)
                    else customers.filter {
                        it.name.lowercase().contains(q) || it.phone.contains(q)
                    }.take(8)
                }

                DropdownMenu(
                    expanded = showCustomerPicker && filteredCustomers.isNotEmpty(),
                    onDismissRequest = { showCustomerPicker = false },
                    modifier = Modifier.fillMaxWidth(0.88f),
                ) {
                    filteredCustomers.forEach { customer ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(customer.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    if (customer.phone.isNotBlank()) {
                                        Text(customer.phone, style = MaterialTheme.typography.bodySmall, color = OmegaTextSecondary)
                                    }
                                }
                            },
                            onClick = {
                                selectedCustomer = customer
                                customerQuery = customer.name
                                showCustomerPicker = false
                            },
                        )
                    }
                }
            }

            TextButton(
                onClick = { showAddCustomerDialog = true },
                modifier = Modifier.testTag("add_new_customer_link"),
            ) {
                Text(
                    text = "+ Tambah pelanggan baru",
                    style = MaterialTheme.typography.titleSmall,
                    color = OmegaTeal,
                )
            }

            Spacer(Modifier.height(6.dp))

            // Extra added items list (if multi-item)
            if (extraItems.isNotEmpty()) {
                extraItems.forEachIndexed { idx, item ->
                    OutlinedOmegaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${item.serviceName} · ${formatQuantity(item.quantity, item.unit)} = ${formatRupiah(item.subtotal)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OmegaTextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { extraItems.removeAt(idx) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus layanan", tint = OmegaTextSecondary)
                            }
                        }
                    }
                }
            }

            // 2. Layanan Dropdown (Mockup #3)
            Text(
                text = "Layanan",
                style = MaterialTheme.typography.bodyLarge,
                color = OmegaTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OmegaSurface,
                    border = BorderStroke(1.dp, OmegaCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable { showServiceDropdown = true }
                        .testTag("service_picker_box"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = selectedService?.let { "${it.name} · ${formatRupiah(it.price)}/${it.unit}" }
                                ?: "Pilih layanan",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedService == null) OmegaTextSecondary else OmegaTextPrimary,
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Pilih layanan",
                            tint = OmegaTextSecondary,
                        )
                    }
                }

                DropdownMenu(
                    expanded = showServiceDropdown,
                    onDismissRequest = { showServiceDropdown = false },
                    modifier = Modifier.fillMaxWidth(0.88f),
                ) {
                    if (activeServices.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Belum ada layanan aktif") },
                            onClick = { showServiceDropdown = false },
                        )
                    } else {
                        activeServices.forEach { svc ->
                            DropdownMenuItem(
                                text = {
                                    Text("${svc.name} · ${formatRupiah(svc.price)}/${svc.unit}")
                                },
                                onClick = {
                                    selectedService = svc
                                    showServiceDropdown = false
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 3. Berat atau jumlah Stepper (Mockup #3)
            Text(
                text = "Berat atau jumlah",
                style = MaterialTheme.typography.bodyLarge,
                color = OmegaTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OmegaSurface,
                border = BorderStroke(1.dp, OmegaCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (quantity > 0.5) {
                                quantity = (quantity - 0.5).coerceAtLeast(0.5)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("qty_minus_button"),
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Kurangi", tint = OmegaTeal)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEditQtyDialog = true }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = formatQuantity(quantity, selectedService?.unit ?: "kg"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                            color = OmegaTextPrimary,
                            modifier = Modifier.testTag("qty_value_text"),
                        )
                    }

                    IconButton(
                        onClick = { quantity += 0.5 },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("qty_plus_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah", tint = OmegaTeal)
                    }
                }
            }

            if (currentItem != null) {
                TextButton(
                    onClick = {
                        extraItems.add(currentItem)
                        quantity = 1.0
                    },
                ) {
                    Text("+ Tambah layanan lain ke pesanan ini", color = OmegaTeal)
                }
            }

            Spacer(Modifier.height(8.dp))

            // 4. Catatan (opsional)
            Text(
                text = "Catatan (opsional)",
                style = MaterialTheme.typography.bodyLarge,
                color = OmegaTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                placeholder = { Text("Tulis catatan") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OmegaTeal,
                    unfocusedBorderColor = OmegaCardBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_notes_input"),
            )

            Spacer(Modifier.height(16.dp))

            // 5. Pembayaran awal (mendukung sebagian / piutang langsung saat input)
            Text(
                text = "Pembayaran awal",
                style = MaterialTheme.typography.bodyLarge,
                color = OmegaTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    PaymentStatus.UNPAID to "Belum lunas",
                    PaymentStatus.PARTIAL to "Sebagian (DP)",
                    PaymentStatus.PAID to "Lunas",
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = initialPaymentMode == mode,
                        onClick = { initialPaymentMode = mode },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OmegaTealSoft,
                            selectedLabelColor = OmegaTeal,
                        ),
                    )
                }
            }

            if (initialPaymentMode == PaymentStatus.PARTIAL) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = partialAmountText,
                    onValueChange = { partialAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal dibayar di awal (Rp)") },
                    placeholder = { Text("Contoh: 20000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OmegaTeal,
                        unfocusedBorderColor = OmegaCardBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partial_dp_input"),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showAddCustomerDialog) {
        QuickAddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { name, phone, custNotes ->
                scope.launch {
                    val res = onSaveCustomer(name, phone, custNotes)
                    res.onSuccess { newId ->
                        selectedCustomer = Customer(
                            id = newId,
                            name = name.trim(),
                            phone = phone.filter { it.isDigit() || it == '+' },
                            notes = custNotes.trim(),
                        )
                        customerQuery = name.trim()
                        showAddCustomerDialog = false
                    }
                }
            },
        )
    }

    if (showEditQtyDialog) {
        var qtyInput by remember { mutableStateOf(quantity.toString()) }
        AlertDialog(
            onDismissRequest = { showEditQtyDialog = false },
            title = { Text("Ubah berat / jumlah") },
            text = {
                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it },
                    label = { Text("Jumlah (${selectedService?.unit ?: "kg"})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = qtyInput.replace(",", ".").toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            quantity = parsed
                        }
                        showEditQtyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                ) {
                    Text("Pakai")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditQtyDialog = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
fun QuickAddCustomerDialog(
    initialCustomer: Customer? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, notes: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var notes by remember { mutableStateOf(initialCustomer?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialCustomer == null) "Tambah pelanggan baru" else "Ubah data pelanggan")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama pelanggan *") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_customer_name"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' } },
                    label = { Text("Nomor HP / WhatsApp") },
                    placeholder = { Text("0812...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_customer_phone"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text("Catatan (opsional)") },
                    modifier = Modifier.testTag("dialog_customer_notes"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Nama pelanggan wajib diisi."
                    } else {
                        onConfirm(name.trim(), phone.trim(), notes.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                modifier = Modifier.testTag("dialog_customer_save"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
