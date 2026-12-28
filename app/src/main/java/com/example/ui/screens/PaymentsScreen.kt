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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.PaymentEntity
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.MonoAmountText
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters
import com.example.util.PdfAndShareHelper

@Composable
fun PaymentsScreen(
    settings: BusinessSettingsEntity,
    payments: List<PaymentEntity>,
    customers: List<CustomerEntity>,
    preselectedCustomerId: Long? = null,
    onBack: () -> Unit,
    onRecordPayment: (
        customerId: Long?,
        customerName: String,
        invoiceId: Long?,
        amount: Double,
        paymentMode: String,
        referenceNo: String,
        paymentDate: Long,
        notes: String
    ) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val s = LocalStrings.current
    var showForm by remember { mutableStateOf(preselectedCustomerId != null) }

    val totalCollected = remember(payments) { payments.sumOf { it.amount } }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.payments, onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showForm = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Record Payment") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("payments_fab_add")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PaidGreenContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Payments Collected", style = MaterialTheme.typography.titleSmall, color = PaidGreen)
                    MonoAmountText(Formatters.formatCurrencyCompact(totalCollected), color = PaidGreen, style = MaterialTheme.typography.titleLarge)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (payments.isEmpty()) {
                EmptyLedgerState(
                    title = s.noDataYet,
                    subtitle = "Record Cash, UPI, or Bank Transfer payments and generate receipts.",
                    actionLabel = "Record Payment",
                    onAction = { showForm = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(payments, key = { it.id }) { pay ->
                        val custBal = customers.find { it.id == pay.customerId }?.currentBalance
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pay.customerName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${pay.receiptNumber} • ${Formatters.formatDate(pay.paymentDate)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill(pay.paymentMode, PaidGreenContainer, PaidGreen)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    MonoAmountText(Formatters.formatCurrencyCompact(pay.amount), color = PaidGreen)
                                    Row {
                                        IconButton(onClick = {
                                            val pdf = PdfAndShareHelper.generateReceiptPdf(context, settings, pay, custBal)
                                            PdfAndShareHelper.printPdfFile(context, pdf, "Receipt_${pay.receiptNumber}")
                                        }) {
                                            Icon(Icons.Outlined.Print, contentDescription = "Print Receipt")
                                        }
                                        IconButton(onClick = {
                                            val pdf = PdfAndShareHelper.generateReceiptPdf(context, settings, pay, custBal)
                                            PdfAndShareHelper.shareFile(
                                                context, pdf, "application/pdf", "Payment Receipt ${pay.receiptNumber}",
                                                "Payment received: ${Formatters.formatCurrency(pay.amount)} (${pay.paymentMode}) from ${pay.customerName}. Receipt: ${pay.receiptNumber}",
                                                preferWhatsApp = true
                                            )
                                        }) {
                                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Share PDF Receipt")
                                        }
                                        IconButton(onClick = { onDeletePayment(pay) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = DueCrimson)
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

    if (showForm) {
        RecordPaymentDialog(
            customers = customers,
            preselectedCustomerId = preselectedCustomerId,
            onDismiss = { showForm = false },
            onSave = { cid, cname, amt, mode, ref, date, notes ->
                onRecordPayment(cid, cname, null, amt, mode, ref, date, notes)
                showForm = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordPaymentDialog(
    customers: List<CustomerEntity>,
    preselectedCustomerId: Long?,
    onDismiss: () -> Unit,
    onSave: (Long?, String, Double, String, String, Long, String) -> Unit
) {
    val initialCust = customers.find { it.id == preselectedCustomerId }
    var selectedCustomer by remember { mutableStateOf(initialCust) }
    var customerName by remember { mutableStateOf(initialCust?.name ?: "") }
    var expanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf(if ((initialCust?.currentBalance ?: 0.0) > 0) String.format("%.2f", initialCust!!.currentBalance) else "") }
    var paymentMode by remember { mutableStateOf("CASH") }
    var refNo by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (customers.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = selectedCustomer?.name ?: "Select Customer (Optional)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} (Due: ${Formatters.formatCurrencyCompact(c.currentBalance)})") },
                                    onClick = {
                                        selectedCustomer = c
                                        customerName = c.name
                                        if (c.currentBalance > 0 && amountText.isBlank()) {
                                            amountText = String.format("%.2f", c.currentBalance)
                                        }
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("Payer / Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText, onValueChange = { amountText = it },
                    label = { Text("Amount Received (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH", "UPI", "BANK").forEach { mode ->
                        FilterChip(selected = paymentMode == mode, onClick = { paymentMode = mode }, label = { Text(mode) })
                    }
                }
                OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("UPI / Bank Ref No. (Opt)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DateSelectorField(label = "Date", dateMillis = dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                when {
                    customerName.isBlank() -> err = "Customer name required"
                    amt <= 0.0 -> err = "Enter valid amount > 0"
                    else -> onSave(selectedCustomer?.id, customerName.trim(), amt, paymentMode, refNo.trim(), dateMillis, notes.trim())
                }
            }) { Text("Save Receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
