package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Customer
import com.example.model.LaundryOrder
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.util.formatRupiah
import com.example.util.formatTimestampShort
import kotlinx.coroutines.launch

enum class OrderFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Belum selesai"),
    RECEIVABLE("Piutang"),
    PAID("Lunas"),
}

@Composable
fun OrdersListScreen(
    orders: List<LaundryOrder>,
    onOrderClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(OrderFilter.ALL) }

    val filtered = remember(orders, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        orders.filter { order ->
            val matchesFilter = when (selectedFilter) {
                OrderFilter.ALL -> true
                OrderFilter.ACTIVE -> order.resolvedStatus() != OrderStatus.PICKED_UP
                OrderFilter.RECEIVABLE -> order.resolvedPaymentStatus() != PaymentStatus.PAID
                OrderFilter.PAID -> order.resolvedPaymentStatus() == PaymentStatus.PAID
            }
            val matchesQuery = q.isBlank() ||
                order.customerName.lowercase().contains(q) ||
                order.orderNumber.lowercase().contains(q) ||
                order.itemsSummary.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OmegaSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = "Daftar pesanan",
                style = MaterialTheme.typography.headlineMedium,
                color = OmegaTextPrimary,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama pelanggan atau nomor nota") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OmegaTeal,
                    unfocusedBorderColor = OmegaCardBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("orders_search_input"),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OrderFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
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
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = "Belum ada pesanan",
                        subtitle = "Pesanan yang sesuai filter akan tampil di sini.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { order ->
                    OutlinedOmegaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_list_card_${order.id}"),
                        onClick = { onOrderClick(order.id) },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${order.customerName} · ${order.orderNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OmegaTextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.width(8.dp))
                                OrderStatusPill(status = order.resolvedStatus())
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = order.itemsSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OmegaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = formatRupiah(order.totalAmount),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OmegaTextPrimary,
                                    )
                                    Text(
                                        text = formatTimestampShort(order.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OmegaTextSecondary,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    PaymentStatusPill(status = order.resolvedPaymentStatus())
                                    if (order.remainingAmount() > 0L) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Sisa ${formatRupiah(order.remainingAmount())}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OmegaTextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    onSaveCustomer: suspend (customerId: String?, name: String, phone: String, notes: String) -> Result<String>,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) customers
        else customers.filter {
            it.name.lowercase().contains(q) || it.phone.contains(q)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = OmegaSurface,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showDialog = true
                },
                containerColor = OmegaTeal,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_customer_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah pelanggan")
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
                Text(
                    text = "Pelanggan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OmegaTextPrimary,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama atau nomor HP") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OmegaTeal,
                        unfocusedBorderColor = OmegaCardBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customers_search_input"),
                )
            }
            HorizontalDivider(color = OmegaCardBorder)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.People,
                            title = "Belum ada pelanggan",
                            subtitle = "Ketuk tombol + untuk menambah data pelanggan.",
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { customer ->
                        OutlinedOmegaCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                editingCustomer = customer
                                showDialog = true
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OmegaTextPrimary,
                                    )
                                    Text(
                                        text = customer.phone.ifBlank { "Tanpa nomor HP" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OmegaTextSecondary,
                                    )
                                    if (customer.notes.isNotBlank()) {
                                        Text(
                                            text = customer.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OmegaTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    editingCustomer = customer
                                    showDialog = true
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Ubah pelanggan",
                                        tint = OmegaTeal,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        QuickAddCustomerDialog(
            initialCustomer = editingCustomer,
            onDismiss = { showDialog = false },
            onConfirm = { name, phone, notes ->
                scope.launch {
                    val res = onSaveCustomer(editingCustomer?.id, name, phone, notes)
                    if (res.isSuccess) showDialog = false
                }
            },
        )
    }
}
