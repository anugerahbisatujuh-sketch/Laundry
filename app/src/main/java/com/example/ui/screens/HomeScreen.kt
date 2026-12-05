package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.OutlinedOmegaCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.OmegaSurface
import com.example.ui.theme.OmegaTealAccent
import com.example.ui.theme.OmegaTextPrimary
import com.example.ui.theme.OmegaTextSecondary
import com.example.viewmodel.DailySummary
import com.example.util.formatRupiah

@Composable
fun HomeScreen(
    laundry: Laundry?,
    role: UserRole,
    summary: DailySummary,
    orders: List<LaundryOrder>,
    onOrderClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeOrders = orders.filter { it.resolvedStatus() != OrderStatus.PICKED_UP }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(OmegaSurface),
    ) {
        // Header matching Mockup #2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.omega_logo),
                contentDescription = "Omega Laundry",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(48.dp),
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Halo, ${role.labelId.lowercase()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmegaTextSecondary,
                )
                Text(
                    text = laundry?.name ?: "Kasir Omega",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OmegaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(thickness = 2.dp, color = OmegaTealAccent)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Hari ini",
                    style = MaterialTheme.typography.titleMedium,
                    color = OmegaTextSecondary,
                )
                Spacer(Modifier.height(10.dp))

                if (role == UserRole.OWNER) {
                    // 2x2 Grid matching Mockup #2 for Pemilik
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SummaryMetricCard(
                                label = "Pesanan",
                                value = summary.orderCount.toString(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_metric_orders"),
                            )
                            SummaryMetricCard(
                                label = "Pemasukan",
                                value = formatRupiah(summary.totalIncome),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_metric_income"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SummaryMetricCard(
                                label = "Pengeluaran",
                                value = formatRupiah(summary.totalExpense),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_metric_expense"),
                            )
                            SummaryMetricCard(
                                label = "Selisih",
                                value = formatRupiah(summary.netBalance),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_metric_balance"),
                            )
                        }
                    }
                } else {
                    // Karyawan: sees ONLY their own recorded orders & income from orders they created
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SummaryMetricCard(
                                label = "Pesanan saya",
                                value = summary.employeeOwnOrderCount.toString(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_metric_emp_orders"),
                            )
                            SummaryMetricCard(
                                label = "Pemasukan saya",
                                value = formatRupiah(summary.employeeOwnOrderIncome),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_metric_emp_income"),
                            )
                        }
                        Text(
                            text = "Khusus pemasukan dari pesanan yang Anda catat hari ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OmegaTextSecondary,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Belum selesai",
                    style = MaterialTheme.typography.titleMedium,
                    color = OmegaTextSecondary,
                )
            }

            if (activeOrders.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.LocalLaundryService,
                        title = "Belum ada pesanan aktif",
                        subtitle = "Ketuk + Pesanan baru di kanan bawah untuk mulai mencatat.",
                    )
                }
            } else {
                items(activeOrders, key = { it.id }) { order ->
                    OutlinedOmegaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_order_card_${order.id}"),
                        onClick = { onOrderClick(order.id) },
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
                                    text = "${order.customerName} · ${order.itemsSummary}",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = OmegaTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (order.resolvedPaymentStatus() != PaymentStatus.PAID) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${order.resolvedPaymentStatus().label} · Sisa ${formatRupiah(order.remainingAmount())}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OmegaTextSecondary,
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                OrderStatusPill(status = order.resolvedStatus())
                                if (order.resolvedPaymentStatus() == PaymentStatus.PARTIAL) {
                                    Spacer(Modifier.height(4.dp))
                                    PaymentStatusPill(status = PaymentStatus.PARTIAL)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
