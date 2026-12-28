package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.InvoiceWithItems
import com.example.ui.DashboardMetrics
import com.example.ui.components.BrandBannerHeader
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.MetricCard
import com.example.ui.components.MonoAmountText
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.DueCrimsonContainer
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    settings: BusinessSettingsEntity,
    metrics: DashboardMetrics,
    onToggleLanguage: () -> Unit,
    onNewInvoice: () -> Unit,
    onOpenInvoices: () -> Unit,
    onOpenInvoiceDetail: (Long) -> Unit,
    onOpenPayments: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenPurchases: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenReturns: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BrandBannerHeader(
                businessName = settings.businessName,
                tagline = settings.tagline.ifBlank { "Quality Food Products & Wholesale Supply" },
                isBengali = s.isBengali,
                onToggleLanguage = onToggleLanguage
            )
        }

        // Primary CTA Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNewInvoice,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(52.dp)
                        .testTag("dashboard_new_invoice_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.newInvoice, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenPayments,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("dashboard_receive_payment_button")
                ) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.addPayment, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Low stock alert banner
        if (metrics.lowStockProducts.isNotEmpty()) {
            item {
                Card(
                    onClick = onOpenProducts,
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AlertAmberContainer),
                    border = BorderStroke(1.dp, AlertAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.WarningAmber,
                            contentDescription = s.lowStockAlerts,
                            tint = AlertAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${s.lowStockAlerts} (${metrics.lowStockProducts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF5C3400)
                            )
                            Text(
                                text = metrics.lowStockProducts.take(3).joinToString(", ") {
                                    "${it.name} (${Formatters.formatQty(it.stockQty)} ${it.unit})"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF784500),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid (2 columns x 3 rows)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = s.todaySales,
                    value = Formatters.formatCurrencyCompact(metrics.todaySales),
                    icon = Icons.Outlined.CurrencyRupee,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenInvoices
                )
                MetricCard(
                    title = s.monthlySales,
                    value = Formatters.formatCurrencyCompact(metrics.monthlySales),
                    icon = Icons.Outlined.TrendingUp,
                    tint = MaterialTheme.colorScheme.tertiary,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReports
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = s.customerDue,
                    value = Formatters.formatCurrencyCompact(metrics.customerOutstanding),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    tint = DueCrimson,
                    containerColor = DueCrimsonContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCustomers
                )
                MetricCard(
                    title = s.todayProfit,
                    value = Formatters.formatCurrencyCompact(metrics.todayProfit),
                    icon = Icons.Outlined.TrendingUp,
                    tint = if (metrics.todayProfit >= 0) PaidGreen else DueCrimson,
                    containerColor = if (metrics.todayProfit >= 0) PaidGreenContainer else DueCrimsonContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReports
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard(
                    title = s.totalPurchases,
                    value = Formatters.formatCurrencyCompact(metrics.totalPurchases),
                    icon = Icons.Outlined.AddShoppingCart,
                    tint = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPurchases
                )
                MetricCard(
                    title = s.totalExpenses,
                    value = Formatters.formatCurrencyCompact(metrics.totalExpenses),
                    icon = Icons.Outlined.Receipt,
                    tint = Color(0xFF6D28D9),
                    containerColor = Color(0xFFEDE9FE),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenExpenses
                )
            }
        }

        // Quick Actions strip
        item {
            Text(
                text = s.quickActions,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item { QuickActionChip(s.addProduct, Icons.Outlined.Inventory2, onOpenProducts) }
                item { QuickActionChip(s.addCustomer, Icons.Outlined.PersonAdd, onOpenCustomers) }
                item { QuickActionChip(s.addPurchase, Icons.Outlined.AddShoppingCart, onOpenPurchases) }
                item { QuickActionChip(s.addExpense, Icons.Outlined.Receipt, onOpenExpenses) }
                item { QuickActionChip(s.addReturn, Icons.Outlined.AssignmentReturn, onOpenReturns) }
            }
        }

        // Recent Invoices Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.recentInvoices, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenInvoices) {
                    Text(s.viewAll)
                }
            }
        }

        if (metrics.recentInvoices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    EmptyLedgerState(
                        title = s.noDataYet,
                        subtitle = if (s.isBengali) "প্রথম GST বিল তৈরি করতে নিচের বাটনে ট্যাপ করুন।" else "Create your first GST invoice or cash memo to see daily sales and profit.",
                        actionLabel = s.newInvoice,
                        onAction = onNewInvoice
                    )
                }
            }
        } else {
            items(metrics.recentInvoices, key = { it.invoice.id }) { iwi ->
                InvoiceSummaryCard(
                    invoiceWithItems = iwi,
                    onClick = { onOpenInvoiceDetail(iwi.invoice.id) }
                )
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .width(86.dp)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InvoiceSummaryCard(
    invoiceWithItems: InvoiceWithItems,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inv = invoiceWithItems.invoice
    val s = LocalStrings.current
    val (statusLabel, bg, fg) = when {
        inv.remainingBalance <= 0.01 -> Triple(s.paid, PaidGreenContainer, PaidGreen)
        inv.amountReceived > 0.0 -> Triple(s.partial, AlertAmberContainer, AlertAmber)
        else -> Triple(s.due, DueCrimsonContainer, DueCrimson)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("invoice_card_${inv.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = inv.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = inv.invoiceNumber,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• ${Formatters.formatDate(inv.invoiceDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                MonoAmountText(
                    text = Formatters.formatCurrencyCompact(inv.grandTotal),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                StatusPill(label = statusLabel, containerColor = bg, contentColor = fg)
            }
        }
    }
}
