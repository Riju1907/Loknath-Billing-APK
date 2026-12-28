package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CommunicationLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.InvoiceWithItems
import com.example.data.local.PaymentEntity
import com.example.data.local.ReturnEntity
import com.example.ui.components.MonoAmountText
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.DueCrimsonContainer
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters
import com.example.util.PdfAndShareHelper

private data class LedgerEntry(
    val date: Long,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val isCredit: Boolean // true = reduces due (payment/return), false = increases due (invoice)
)

@Composable
fun CustomerLedgerScreen(
    settings: BusinessSettingsEntity,
    customer: CustomerEntity,
    invoices: List<InvoiceWithItems>,
    payments: List<PaymentEntity>,
    returns: List<ReturnEntity>,
    commLogs: List<CommunicationLogEntity>,
    onBack: () -> Unit,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    onCollectPayment: (CustomerEntity) -> Unit,
    onLogComm: (channel: String, type: String, body: String) -> Unit,
    onSendSmsGateway: (phone: String, body: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalStrings.current
    var showEdit by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val custInvoices = remember(invoices, customer.id) { invoices.filter { it.invoice.customerId == customer.id } }
    val custPayments = remember(payments, customer.id) { payments.filter { it.customerId == customer.id } }
    val custReturns = remember(returns, customer.id) { returns.filter { it.customerId == customer.id } }
    val custLogs = remember(commLogs, customer.id) { commLogs.filter { it.customerId == customer.id } }

    val ledgerEntries = remember(custInvoices, custPayments, custReturns) {
        val list = mutableListOf<LedgerEntry>()
        custInvoices.forEach {
            list.add(LedgerEntry(it.invoice.invoiceDate, "Invoice ${it.invoice.invoiceNumber}", it.invoice.paymentMode, it.invoice.grandTotal, isCredit = false))
        }
        custPayments.forEach {
            list.add(LedgerEntry(it.paymentDate, "Payment ${it.receiptNumber}", it.paymentMode, it.amount, isCredit = true))
        }
        custReturns.forEach {
            list.add(LedgerEntry(it.returnDate, "Return ${it.returnNumber}", "${it.productName} (${it.returnType})", it.amount, isCredit = true))
        }
        list.sortedByDescending { it.date }
    }

    val reminderMsg = PdfAndShareHelper.buildReminderMessage(settings, customer.name, customer.currentBalance)

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = customer.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showEdit = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = s.edit)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = DueCrimson)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Balance Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (customer.currentBalance > 0.01) DueCrimsonContainer else PaidGreenContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (customer.currentBalance > 0.01) "Outstanding Balance" else "Account Settled",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (customer.currentBalance > 0.01) DueCrimson else PaidGreen
                        )
                        MonoAmountText(
                            text = Formatters.formatCurrency(customer.currentBalance),
                            color = if (customer.currentBalance > 0.01) DueCrimson else PaidGreen,
                            style = MaterialTheme.typography.displaySmall
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Opening: ${Formatters.formatCurrencyCompact(customer.openingDue)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Purchases: ${Formatters.formatCurrencyCompact(customer.totalPurchases)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Paid: ${Formatters.formatCurrencyCompact(customer.totalPaid)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (customer.phone.isNotBlank() || customer.address.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                listOfNotNull(customer.phone.takeIf { it.isNotBlank() }, customer.address.takeIf { it.isNotBlank() }).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onCollectPayment(customer) }, modifier = Modifier.weight(1.1f)) {
                        Icon(Icons.Outlined.Payments, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Collect Due")
                    }
                    Button(
                        onClick = {
                            PdfAndShareHelper.openWhatsAppMessage(context, customer.phone, reminderMsg)
                            onLogComm("WHATSAPP", "REMINDER", reminderMsg)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Remind")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (settings.smsGatewayUrl.isNotBlank() && customer.phone.isNotBlank()) {
                                onSendSmsGateway(customer.phone, reminderMsg)
                            } else {
                                PdfAndShareHelper.openSmsComposer(context, customer.phone, reminderMsg)
                                onLogComm("SMS", "REMINDER", reminderMsg)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(s.sendSms)
                    }
                    OutlinedButton(
                        onClick = { if (customer.phone.isNotBlank()) PdfAndShareHelper.dialPhone(context, customer.phone) },
                        enabled = customer.phone.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Call")
                    }
                }
            }

            item {
                Text("Ledger History (${ledgerEntries.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (ledgerEntries.isEmpty()) {
                item {
                    Text("No ledger transactions recorded for this customer yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(ledgerEntries) { entry ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, fontWeight = FontWeight.SemiBold)
                                Text("${Formatters.formatDate(entry.date)} • ${entry.subtitle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            MonoAmountText(
                                text = (if (entry.isCredit) "-" else "+") + Formatters.formatCurrencyCompact(entry.amount),
                                color = if (entry.isCredit) PaidGreen else DueCrimson,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }

            if (custInvoices.isNotEmpty()) {
                item { Text("Customer Invoices (${custInvoices.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp)) }
                items(custInvoices, key = { it.invoice.id }) { iwi ->
                    InvoiceSummaryCard(iwi, onClick = { onOpenInvoice(iwi.invoice.id) })
                }
            }

            if (custLogs.isNotEmpty()) {
                item { Text("Communication History (${custLogs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp)) }
                items(custLogs, key = { it.id }) { log ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${log.channel} • ${log.messageType} • ${Formatters.formatDateTime(log.sentAt)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(log.messageBody, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        CustomerFormDialog(
            initial = customer,
            onDismiss = { showEdit = false },
            onSave = {
                onSaveCustomer(it)
                showEdit = false
            }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Customer?") },
            text = { Text("Remove ${customer.name}? Past invoices remain saved.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteCustomer()
                }) { Text(s.delete, color = DueCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
            }
        )
    }
}
