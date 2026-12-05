package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FinanceEntry
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.model.LaundryService
import com.example.model.UserRole
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaDanger
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.ui.theme.StatusPickedUpBg
import com.example.ui.theme.StatusPickedUpText
import com.example.util.exportCsvToGoogleSheets
import com.example.util.formatRupiah

@Composable
fun MoreMenuScreen(
    laundry: Laundry?,
    role: UserRole,
    orders: List<LaundryOrder>,
    financeEntries: List<FinanceEntry>,
    onOpenServices: () -> Unit,
    onOpenReport: () -> Unit,
    onUpdateLaundryProfile: (name: String, address: String, phone: String) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showEditLaundryDialog by remember { mutableStateOf(false) }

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
                text = "Lainnya",
                style = MaterialTheme.typography.headlineMedium,
                color = OmegaTextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Versi lokal · data tersimpan di HP ini",
                style = MaterialTheme.typography.bodySmall,
                color = OmegaTextSecondary,
            )
        }
        HorizontalDivider(color = OmegaCardBorder)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                MenuActionCard(
                    icon = Icons.Default.LocalOffer,
                    title = "Layanan & Harga",
                    subtitle = if (role == UserRole.OWNER) "Tambah, ubah, atau nonaktifkan layanan" else "Lihat daftar layanan dan tarif",
                    onClick = onOpenServices,
                    testTag = "menu_services",
                )
            }
            if (role == UserRole.OWNER) {
                item {
                    MenuActionCard(
                        icon = Icons.Default.Assessment,
                        title = "Laporan",
                        subtitle = "Ringkasan penjualan, laba, piutang. Bagikan sebagai PDF",
                        onClick = onOpenReport,
                        testTag = "menu_report",
                    )
                }
                item {
                    MenuActionCard(
                        icon = Icons.Default.Storefront,
                        title = "Profil Laundry",
                        subtitle = laundry?.let { l ->
                            listOf(l.name, l.address, l.phone).filter { it.isNotBlank() }.joinToString(" · ")
                        } ?: "Kasir Omega",
                        onClick = { showEditLaundryDialog = true },
                        testTag = "menu_laundry_name",
                    )
                }
                item {
                    MenuActionCard(
                        icon = Icons.Default.TableChart,
                        title = "Ekspor ke Google Sheets",
                        subtitle = "Unduh / buka semua laporan keuangan & pesanan",
                        onClick = {
                            exportCsvToGoogleSheets(
                                context = context,
                                laundryName = laundry?.name ?: "Kasir Omega",
                                orders = orders,
                                financeEntries = financeEntries,
                                periodLabel = "Semua",
                                preferGoogleSheetsApp = true,
                            )
                        },
                        testTag = "menu_export_sheets",
                    )
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                MenuActionCard(
                    icon = Icons.Default.Save,
                    title = "Cadangkan Data",
                    subtitle = "Simpan semua data ke sebuah file",
                    onClick = onBackup,
                    testTag = "menu_backup",
                )
            }
            item {
                MenuActionCard(
                    icon = Icons.Default.Restore,
                    title = "Pulihkan Data",
                    subtitle = "Ganti data di HP ini dengan isi file cadangan",
                    tint = OmegaDanger,
                    onClick = onRestore,
                    testTag = "menu_restore",
                )
            }
        }
    }

    if (showEditLaundryDialog) {
        var name by remember { mutableStateOf(laundry?.name ?: "") }
        var address by remember { mutableStateOf(laundry?.address ?: "") }
        var phone by remember { mutableStateOf(laundry?.phone ?: "") }
        AlertDialog(
            onDismissRequest = { showEditLaundryDialog = false },
            title = { Text("Profil laundry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Dicetak di bagian atas nota dan laporan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OmegaTextSecondary,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text("Nama laundry *") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it.take(160) },
                        label = { Text("Alamat") },
                        maxLines = 3,
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' }.take(25) },
                        label = { Text("No. telepon / WhatsApp") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateLaundryProfile(name.trim(), address.trim(), phone.trim())
                            showEditLaundryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showEditLaundryDialog = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun MenuActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    tint: Color = OmegaTeal,
) {
    OutlinedOmegaCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (tint == OmegaDanger) OmegaDanger else OmegaTextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OmegaTextSecondary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = OmegaTextSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    services: List<LaundryService>,
    canEdit: Boolean,
    onBack: () -> Unit,
    onSaveService: (serviceId: String?, name: String, price: Long, unit: String, active: Boolean) -> Unit,
    onToggleActive: (LaundryService) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<LaundryService?>(null) }

    Scaffold(
        containerColor = OmegaSurface,
        topBar = {
            TopAppBar(
                title = { Text("Layanan & Harga", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OmegaTeal),
            )
        },
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = {
                        editingService = null
                        showDialog = true
                    },
                    containerColor = OmegaTeal,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_service_fab"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah layanan")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(services, key = { it.id }) { svc ->
                OutlinedOmegaCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = svc.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (svc.active) OmegaTextPrimary else OmegaTextSecondary,
                            )
                            Text(
                                text = "${formatRupiah(svc.price)} / ${svc.unit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OmegaTeal,
                            )
                            if (!svc.active) {
                                Text("Nonaktif", style = MaterialTheme.typography.bodySmall, color = OmegaDanger)
                            }
                        }
                        if (canEdit) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = svc.active,
                                    onCheckedChange = { onToggleActive(svc) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = OmegaTeal),
                                )
                                IconButton(onClick = {
                                    editingService = svc
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Ubah layanan", tint = OmegaTeal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editingService?.name ?: "") }
        var priceText by remember { mutableStateOf(editingService?.price?.toString() ?: "") }
        var unit by remember { mutableStateOf(editingService?.unit ?: "kg") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingService == null) "Tambah layanan" else "Ubah layanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text("Nama layanan *") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Harga (Rp) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("kg", "pcs").forEach { u ->
                            FilterChip(
                                selected = unit == u,
                                onClick = { unit = u },
                                label = { Text("Per $u") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OmegaTealSoft,
                                    selectedLabelColor = OmegaTeal,
                                ),
                            )
                        }
                    }
                    if (error != null) {
                        Text(error!!, color = OmegaDanger, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = priceText.toLongOrNull() ?: 0L
                        when {
                            name.isBlank() -> error = "Nama layanan wajib diisi."
                            price <= 0L -> error = "Harga harus lebih dari 0."
                            else -> {
                                onSaveService(editingService?.id, name.trim(), price, unit, editingService?.active ?: true)
                                showDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Batal") }
            },
        )
    }
}
