package com.example.ui

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LaundryRepository
import com.example.model.UiState
import com.example.model.UserRole
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.NewOrderScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrdersListScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.theme.OmegaCardBorder
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTeal
import com.example.ui.theme.OmegaTealSoft
import com.example.ui.theme.OmegaTextSecondary
import com.example.util.todayDateKey
import com.example.viewmodel.LaundrySessionViewModel

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_beranda"),
    ORDERS("Pesanan", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_pesanan"),
    CUSTOMERS("Pelanggan", Icons.Filled.People, Icons.Outlined.People, "nav_pelanggan"),
    FINANCE("Keuangan", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_keuangan"),
    MORE("Lainnya", Icons.Filled.Menu, Icons.Outlined.Menu, "nav_lainnya"),
}

private sealed interface SubDestination {
    data object NewOrder : SubDestination
    data class OrderDetail(val orderId: String, val openReceipt: Boolean = false) : SubDestination
    data object Services : SubDestination
    data object Report : SubDestination
}

@Composable
fun AppRoot() {
    val sessionViewModel: LaundrySessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                LaundrySessionViewModel(LaundryRepository(app))
            }
        },
    )
    LocalLaundryApp(viewModel = sessionViewModel)
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun LocalLaundryApp(viewModel: LaundrySessionViewModel) {
    val laundryState by viewModel.laundryState.collectAsStateWithLifecycle()
    val role = UserRole.OWNER
    val services by viewModel.services.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val financeEntries by viewModel.financeEntries.collectAsStateWithLifecycle()
    val dailySummary by viewModel.dailySummary.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val resolver = context.applicationContext.contentResolver
    var confirmRestore by remember { mutableStateOf(false) }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.backup { content ->
                val stream = checkNotNull(resolver.openOutputStream(uri, "wt")) { "File tidak bisa dibuka" }
                stream.bufferedWriter(Charsets.UTF_8).use { it.write(content) }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.restore {
                val stream = checkNotNull(resolver.openInputStream(uri)) { "File tidak bisa dibuka" }
                stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("Pulihkan data?") },
            text = { Text("Semua data di HP ini akan diganti dengan isi file cadangan.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRestore = false
                        restoreLauncher.launch(arrayOf("*/*"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                ) { Text("Pilih file") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text("Batal") }
            },
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var subDestination by remember { mutableStateOf<SubDestination?>(null) }

    when (val lState = laundryState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = OmegaTeal)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(lState.message, color = MaterialTheme.colorScheme.error)
                    Button(
                        onClick = { confirmRestore = true },
                        colors = ButtonDefaults.buttonColors(containerColor = OmegaTeal),
                    ) { Text("Pulihkan dari cadangan") }
                    SnackbarHost(snackbarHostState)
                }
            }
        }
        is UiState.Success -> {
            val laundry = lState.data
            if (laundry != null) {
                // Handle Back navigation on secondary screens
                val currentSub = subDestination
                if (currentSub != null) {
                    BackHandler { subDestination = null }
                }

                when (currentSub) {
                    is SubDestination.NewOrder -> {
                        NewOrderScreen(
                            customers = customers,
                            services = services,
                            isBusy = isBusy,
                            onBack = { subDestination = null },
                            onSaveCustomer = { name, phone, notes ->
                                viewModel.saveCustomer(null, name, phone, notes)
                            },
                            onCreateOrder = { customer, items, notes, initialPaid ->
                                viewModel.createOrder(customer, items, notes, initialPaid)
                            },
                            onOrderCreated = { orderId ->
                                subDestination = SubDestination.OrderDetail(orderId, openReceipt = true)
                            },
                        )
                    }
                    is SubDestination.OrderDetail -> {
                        val order = orders.firstOrNull { it.id == currentSub.orderId }
                        val orderPayments = financeEntries.filter { it.orderId == currentSub.orderId }
                        OrderDetailScreen(
                            laundry = laundry,
                            order = order,
                            orderPayments = orderPayments,
                            isBusy = isBusy,
                            onBack = { subDestination = null },
                            onAdvanceStatus = { o -> viewModel.advanceOrderStatus(o) },
                            onRecordPayment = { o, amount -> viewModel.recordOrderPayment(o, amount) },
                            openReceiptOnStart = currentSub.openReceipt,
                        )
                    }
                    is SubDestination.Report -> {
                        ReportScreen(
                            laundry = laundry,
                            orders = orders,
                            financeEntries = financeEntries,
                            onBack = { subDestination = null },
                        )
                    }
                    is SubDestination.Services -> {
                        ServicesScreen(
                            services = services,
                            canEdit = role == UserRole.OWNER,
                            onBack = { subDestination = null },
                            onSaveService = { id, name, price, unit, active ->
                                viewModel.saveService(id, name, price, unit, active)
                            },
                            onToggleActive = { svc -> viewModel.toggleServiceActive(svc) },
                        )
                    }
                    null -> {
                        val visibleTabs = remember(role) {
                            if (role == UserRole.OWNER) {
                                MainTab.entries
                            } else {
                                listOf(MainTab.HOME, MainTab.ORDERS, MainTab.CUSTOMERS, MainTab.MORE)
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isWide = maxWidth >= 600.dp

                            Scaffold(
                                containerColor = OmegaSurface,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                floatingActionButton = {
                                    if (selectedTab == MainTab.HOME || selectedTab == MainTab.ORDERS) {
                                        ExtendedFloatingActionButton(
                                            onClick = { subDestination = SubDestination.NewOrder },
                                            containerColor = OmegaTeal,
                                            contentColor = Color.White,
                                            shape = RoundedCornerShape(50),
                                            icon = {
                                                Icon(Icons.Default.Add, contentDescription = null)
                                            },
                                            text = {
                                                Text(
                                                    text = "Pesanan baru",
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                            },
                                            modifier = Modifier.testTag("new_order_fab"),
                                        )
                                    }
                                },
                                bottomBar = {
                                    if (!isWide) {
                                        Column(modifier = Modifier.navigationBarsPadding()) {
                                            HorizontalDivider(color = OmegaCardBorder)
                                            NavigationBar(
                                                containerColor = OmegaSurface,
                                                windowInsets = WindowInsets(0, 0, 0, 0),
                                            ) {
                                                visibleTabs.forEach { tab ->
                                                    val selected = selectedTab == tab
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { selectedTab = tab },
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label,
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = tab.label,
                                                                maxLines = 1,
                                                            )
                                                        },
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = OmegaTeal,
                                                            selectedTextColor = OmegaTeal,
                                                            indicatorColor = OmegaTealSoft,
                                                            unselectedIconColor = OmegaTextSecondary,
                                                            unselectedTextColor = OmegaTextSecondary,
                                                        ),
                                                        modifier = Modifier.testTag(tab.testTag),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(innerPadding),
                                ) {
                                    if (isWide) {
                                        NavigationRail(
                                            containerColor = OmegaSurface,
                                            modifier = Modifier.fillMaxHeight(),
                                        ) {
                                            Spacer(Modifier.height(12.dp))
                                            visibleTabs.forEach { tab ->
                                                val selected = selectedTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { selectedTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.label,
                                                        )
                                                    },
                                                    label = { Text(tab.label) },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = OmegaTeal,
                                                        selectedTextColor = OmegaTeal,
                                                        indicatorColor = OmegaTealSoft,
                                                    ),
                                                    modifier = Modifier.testTag(tab.testTag),
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = 720.dp)
                                                .fillMaxSize(),
                                        ) {
                                            when (selectedTab) {
                                                MainTab.HOME -> HomeScreen(
                                                    laundry = laundry,
                                                    role = role,
                                                    summary = dailySummary,
                                                    orders = orders,
                                                    onOrderClick = { id ->
                                                        subDestination = SubDestination.OrderDetail(id)
                                                    },
                                                )
                                                MainTab.ORDERS -> OrdersListScreen(
                                                    orders = orders,
                                                    onOrderClick = { id ->
                                                        subDestination = SubDestination.OrderDetail(id)
                                                    },
                                                )
                                                MainTab.CUSTOMERS -> CustomersScreen(
                                                    customers = customers,
                                                    onSaveCustomer = { id, name, phone, notes ->
                                                        viewModel.saveCustomer(id, name, phone, notes)
                                                    },
                                                )
                                                MainTab.FINANCE -> FinanceScreen(
                                                    laundryName = laundry.name,
                                                    financeEntries = financeEntries,
                                                    orders = orders,
                                                    onAddManualEntry = { type, amount, desc ->
                                                        viewModel.addManualFinanceEntry(type, amount, desc)
                                                    },
                                                    onOpenReport = { subDestination = SubDestination.Report },
                                                )
                                                MainTab.MORE -> MoreMenuScreen(
                                                    laundry = laundry,
                                                    role = role,
                                                    orders = orders,
                                                    financeEntries = financeEntries,
                                                    onOpenServices = { subDestination = SubDestination.Services },
                                                    onOpenReport = { subDestination = SubDestination.Report },
                                                    onUpdateLaundryProfile = { name, address, phone ->
                                                        viewModel.updateLaundryProfile(name, address, phone)
                                                    },
                                                    onBackup = { backupLauncher.launch("cadangan-kasir-omega-${todayDateKey()}.json") },
                                                    onRestore = { confirmRestore = true },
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
    }
}
