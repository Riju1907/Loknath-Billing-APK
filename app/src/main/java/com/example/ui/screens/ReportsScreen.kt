package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.InvoiceWithItems
import com.example.data.local.PaymentEntity
import com.example.data.local.ReturnEntity
import com.example.ui.components.MonoAmountText
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.PaidGreen
import com.example.util.Formatters
import com.example.util.PdfAndShareHelper

private enum class ReportTab(val label: String) {
    DAILY("Daily Sales"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    GST("GST Report"),
    PROFIT_LOSS("Profit & Loss"),
    OUTSTANDING("Customer Due"),
    PRODUCT_SALES("Product Sales"),
    PAYMENTS("Collections")
}

@Composable
fun ReportsScreen(
    settings: BusinessSettingsEntity,
    invoices: List<InvoiceWithItems>,
    customers: List<CustomerEntity>,
    payments: List<PaymentEntity>,
    returns: List<ReturnEntity>,
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalStrings.current
    var activeTab by remember { mutableStateOf(ReportTab.DAILY) }

    val reportData = remember(activeTab, invoices, customers, payments, returns, expenses) {
        buildReportRows(activeTab, invoices, customers, payments, returns, expenses)
    }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.reports, onBack = onBack) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val pdf = PdfAndShareHelper.generateReportPdf(
                            context = context,
                            title = "${activeTab.label} Report",
                            subtitle = "Generated on ${Formatters.formatDateTime(System.currentTimeMillis())}",
                            businessName = settings.businessName,
                            rows = reportData.rows
                        )
                        PdfAndShareHelper.shareFile(context, pdf, "application/pdf", "${activeTab.label} Report", "${activeTab.label} Report from ${settings.businessName}")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("Item,Value")
                            reportData.rows.forEach { (k, v) ->
                                appendLine("${Formatters.escapeCsv(k)},${Formatters.escapeCsv(v)}")
                            }
                        }
                        val file = PdfAndShareHelper.saveCsvCacheFile(context, "Loknath_${activeTab.name}.csv", csv)
                        PdfAndShareHelper.shareFile(context, file, "text/csv", "${activeTab.label} CSV (Excel)", "Excel-compatible CSV report")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(s.exportExcelCsv)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(reportData.summaryLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.height(4.dp))
                            MonoAmountText(
                                text = reportData.summaryValue,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                    }
                }
                items(reportData.rows) { (label, value) ->
                    val isTotal = label.startsWith("TOTAL") || label.startsWith("NET ")
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isTotal) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = if (isTotal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            MonoAmountText(
                                text = value,
                                color = when {
                                    label.contains("Loss") || value.startsWith("-") -> DueCrimson
                                    isTotal -> PaidGreen
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ReportData(
    val summaryLabel: String,
    val summaryValue: String,
    val rows: List<Pair<String, String>>
)

private fun buildReportRows(
    tab: ReportTab,
    invoices: List<InvoiceWithItems>,
    customers: List<CustomerEntity>,
    payments: List<PaymentEntity>,
    returns: List<ReturnEntity>,
    expenses: List<ExpenseEntity>
): ReportData {
    return when (tab) {
        ReportTab.DAILY -> {
            val today = Formatters.startOfDayMillis()
            val list = invoices.filter { it.invoice.invoiceDate >= today }
            val total = list.sumOf { it.invoice.grandTotal }
            val rows = list.map { "${it.invoice.invoiceNumber} — ${it.invoice.customerName}" to Formatters.formatCurrency(it.invoice.grandTotal) } +
                listOf("TOTAL TODAY SALES (${list.size} bills)" to Formatters.formatCurrency(total))
            ReportData("Today's Sales (${Formatters.formatDate(today)})", Formatters.formatCurrency(total), rows)
        }
        ReportTab.MONTHLY -> {
            val start = Formatters.startOfMonthMillis()
            val list = invoices.filter { it.invoice.invoiceDate >= start }
            val total = list.sumOf { it.invoice.grandTotal }
            val grouped = list.groupBy { Formatters.formatDate(it.invoice.invoiceDate) }
                .map { (d, items) -> "$d (${items.size} bills)" to Formatters.formatCurrency(items.sumOf { it.invoice.grandTotal }) }
            ReportData("Monthly Sales (${Formatters.formatMonthYear(start)})", Formatters.formatCurrency(total), grouped + ("TOTAL MONTHLY SALES" to Formatters.formatCurrency(total)))
        }
        ReportTab.YEARLY -> {
            val start = Formatters.startOfYearMillis()
            val list = invoices.filter { it.invoice.invoiceDate >= start }
            val total = list.sumOf { it.invoice.grandTotal }
            val grouped = list.groupBy { Formatters.formatMonthYear(it.invoice.invoiceDate) }
                .map { (m, items) -> "$m (${items.size} bills)" to Formatters.formatCurrency(items.sumOf { it.invoice.grandTotal }) }
            ReportData("Yearly Sales (${Formatters.currentYear()})", Formatters.formatCurrency(total), grouped + ("TOTAL YEARLY SALES" to Formatters.formatCurrency(total)))
        }
        ReportTab.GST -> {
            val taxable = invoices.sumOf { it.invoice.totalTaxable }
            val cgst = invoices.sumOf { it.invoice.cgstAmount }
            val sgst = invoices.sumOf { it.invoice.sgstAmount }
            val igst = invoices.sumOf { it.invoice.igstAmount }
            val totalTax = cgst + sgst + igst
            val byRate = invoices.flatMap { it.items }
                .groupBy { it.gstRate }
                .toSortedMap()
                .map { (rate, items) ->
                    "GST ${Formatters.formatQty(rate)}% (Taxable ${Formatters.formatCurrencyCompact(items.sumOf { it.taxableAmount })})" to
                        Formatters.formatCurrency(items.sumOf { it.cgstAmount + it.sgstAmount + it.igstAmount })
                }
            ReportData(
                "Total Output GST Liability",
                Formatters.formatCurrency(totalTax),
                listOf(
                    "Total Taxable Sales" to Formatters.formatCurrency(taxable),
                    "Total CGST" to Formatters.formatCurrency(cgst),
                    "Total SGST" to Formatters.formatCurrency(sgst),
                    "Total IGST" to Formatters.formatCurrency(igst)
                ) + byRate + ("TOTAL GST" to Formatters.formatCurrency(totalTax))
            )
        }
        ReportTab.PROFIT_LOSS -> {
            val sales = invoices.sumOf { it.invoice.totalTaxable }
            val cogs = invoices.sumOf { iwi -> iwi.items.sumOf { it.qty * it.purchaseCost } }
            val retAmt = returns.sumOf { it.amount }
            val expAmt = expenses.sumOf { it.amount }
            val grossProfit = sales - cogs - retAmt
            val netProfit = grossProfit - expAmt
            ReportData(
                if (netProfit >= 0) "Net Profit" else "Net Loss",
                Formatters.formatCurrency(netProfit),
                listOf(
                    "Taxable Sales Revenue" to Formatters.formatCurrency(sales),
                    "Cost of Goods Sold (COGS)" to "-${Formatters.formatCurrency(cogs)}",
                    "Returns Adjusted" to "-${Formatters.formatCurrency(retAmt)}",
                    "Gross Profit" to Formatters.formatCurrency(grossProfit),
                    "Business Expenses" to "-${Formatters.formatCurrency(expAmt)}",
                    "NET ${if (netProfit >= 0) "PROFIT" else "LOSS"}" to Formatters.formatCurrency(netProfit)
                )
            )
        }
        ReportTab.OUTSTANDING -> {
            val dueList = customers.filter { it.currentBalance > 0.01 }.sortedByDescending { it.currentBalance }
            val total = dueList.sumOf { it.currentBalance }
            val rows = dueList.map { "${it.name}${if (it.phone.isNotBlank()) " (${it.phone})" else ""}" to Formatters.formatCurrency(it.currentBalance) } +
                ("TOTAL OUTSTANDING DUE" to Formatters.formatCurrency(total))
            ReportData("Total Customer Outstanding", Formatters.formatCurrency(total), rows)
        }
        ReportTab.PRODUCT_SALES -> {
            val allItems = invoices.flatMap { it.items }
            val grouped = allItems.groupBy { it.productName }
                .map { (name, list) ->
                    val qty = list.sumOf { it.qty }
                    val rev = list.sumOf { it.lineTotal }
                    Pair("$name (${Formatters.formatQty(qty)} ${list.first().unit})", rev)
                }
                .sortedByDescending { it.second }
            val total = grouped.sumOf { it.second }
            val rows = grouped.map { it.first to Formatters.formatCurrency(it.second) } + ("TOTAL PRODUCT SALES" to Formatters.formatCurrency(total))
            ReportData("Product-wise Revenue", Formatters.formatCurrency(total), rows)
        }
        ReportTab.PAYMENTS -> {
            val total = payments.sumOf { it.amount }
            val byMode = payments.groupBy { it.paymentMode }
                .map { (mode, list) -> "Mode: $mode (${list.size})" to Formatters.formatCurrency(list.sumOf { it.amount }) }
            val recent = payments.take(25).map { "${it.receiptNumber} — ${it.customerName}" to Formatters.formatCurrency(it.amount) }
            ReportData("Total Payments Collected", Formatters.formatCurrency(total), byMode + recent + ("TOTAL COLLECTIONS" to Formatters.formatCurrency(total)))
        }
    }
}
