package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DraftInvoiceItem
import com.example.data.InvoiceCalculator
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.ui.components.DateSelectorField
import com.example.ui.components.MonoAmountText
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.util.Formatters

private val UNITS = listOf("KG", "GM", "PCS", "BOX", "LTR")
private val GST_RATES = listOf(0.0, 5.0, 12.0, 18.0, 28.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceBuilderScreen(
    settings: BusinessSettingsEntity,
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    onBack: () -> Unit,
    onCreateInvoice: (
        invoiceDate: Long,
        customerId: Long?,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        customerGstin: String,
        supplyType: String,
        items: List<DraftInvoiceItem>,
        amountReceived: Double,
        paymentMode: String,
        notes: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current

    var invoiceDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerAddress by remember { mutableStateOf("") }
    var customerGstin by remember { mutableStateOf("") }
    var previousDue by remember { mutableStateOf(0.0) }
    var supplyType by remember { mutableStateOf("INTRA_STATE") }
    var paymentMode by remember { mutableStateOf("CASH") }
    var receivedText by remember { mutableStateOf("") }
    var receivedEdited by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var nextKey by remember { mutableLongStateOf(1L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val items = remember { mutableStateListOf<DraftInvoiceItem>() }
    val totals = InvoiceCalculator.compute(items, supplyType)
    val effectiveReceived = if (receivedEdited) (receivedText.toDoubleOrNull() ?: 0.0) else totals.grandTotal
    val remaining = (totals.grandTotal - effectiveReceived).coerceAtLeast(0.0)
    val previewInvoiceNo = "${settings.invoicePrefix.ifBlank { "JBL" }}/${Formatters.currentYear()}/${settings.nextInvoiceNumber.toString().padStart(4, '0')}"

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = s.newInvoice,
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Invoice No & Date
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Invoice No.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(previewInvoiceNo, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.primary)
                            }
                            DateSelectorField(label = "Date", dateMillis = invoiceDate, onDateSelected = { invoiceDate = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = supplyType == "INTRA_STATE",
                                onClick = { supplyType = "INTRA_STATE" },
                                label = { Text("CGST + SGST") }
                            )
                            FilterChip(
                                selected = supplyType == "INTER_STATE",
                                onClick = { supplyType = "INTER_STATE" },
                                label = { Text("IGST") }
                            )
                        }
                    }
                }
            }

            // Customer Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (s.isBengali) "কাস্টমারের তথ্য" else "Customer Details", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showCustomerPicker = true }) {
                                Icon(Icons.Outlined.PersonSearch, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (s.isBengali) "তালিকা" else "Select")
                            }
                        }
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = {
                                customerName = it
                                if (selectedCustomerId != null) {
                                    selectedCustomerId = null
                                    previousDue = 0.0
                                }
                            },
                            label = { Text("Customer Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("invoice_customer_name")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it },
                                label = { Text("Mobile") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customerGstin,
                                onValueChange = { customerGstin = it },
                                label = { Text("GSTIN (Opt)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = customerAddress,
                            onValueChange = { customerAddress = it },
                            label = { Text("Address") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (previousDue > 0.0) {
                            Text(
                                text = "${s.previousDue}: ${Formatters.formatCurrency(previousDue)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DueCrimson
                            )
                        }
                    }
                }
            }

            // Items Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (s.isBengali) "পণ্যের তালিকা (${items.size})" else "Line Items (${items.size})", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (products.isNotEmpty()) {
                            OutlinedButton(onClick = { showProductPicker = true }) {
                                Text(if (s.isBengali) "স্টক থেকে" else "From Stock")
                            }
                        }
                        Button(
                            onClick = {
                                items.add(DraftInvoiceItem(localKey = nextKey++))
                            },
                            modifier = Modifier.testTag("invoice_add_item_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (s.isBengali) "নতুন" else "Add")
                        }
                    }
                }
            }

            items(items, key = { it.localKey }) { item ->
                val idx = items.indexOfFirst { it.localKey == item.localKey }
                if (idx >= 0) {
                    DraftItemCard(
                        item = item,
                        supplyType = supplyType,
                        onUpdate = { updated -> items[idx] = updated },
                        onRemove = { items.removeAt(idx) }
                    )
                }
            }

            // Summary & Payment Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SummaryRow("Subtotal", Formatters.formatCurrency(totals.subtotal))
                        if (totals.totalDiscount > 0.0) {
                            SummaryRow("Discount", "-${Formatters.formatCurrency(totals.totalDiscount)}")
                        }
                        SummaryRow("Taxable Value", Formatters.formatCurrency(totals.totalTaxable))
                        if (supplyType == "INTER_STATE") {
                            SummaryRow("IGST", Formatters.formatCurrency(totals.igstAmount))
                        } else {
                            SummaryRow("CGST", Formatters.formatCurrency(totals.cgstAmount))
                            SummaryRow("SGST", Formatters.formatCurrency(totals.sgstAmount))
                        }
                        if (totals.roundOff != 0.0) {
                            SummaryRow("Round Off", String.format("%+.2f", totals.roundOff))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.grandTotal, style = MaterialTheme.typography.titleLarge)
                            MonoAmountText(
                                text = Formatters.formatCurrency(totals.grandTotal),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Text(
                            text = Formatters.amountInWords(totals.grandTotal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(if (s.isBengali) "পেমেন্ট মাধ্যম" else "Payment Mode", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("CASH", "UPI", "BANK", "CREDIT").forEach { mode ->
                                FilterChip(
                                    selected = paymentMode == mode,
                                    onClick = {
                                        paymentMode = mode
                                        if (mode == "CREDIT") {
                                            receivedEdited = true
                                            receivedText = "0"
                                        } else if (receivedEdited && receivedText == "0") {
                                            receivedEdited = false
                                            receivedText = ""
                                        }
                                    },
                                    label = { Text(mode) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = if (receivedEdited) receivedText else if (totals.grandTotal > 0) String.format("%.2f", totals.grandTotal) else "",
                            onValueChange = {
                                receivedEdited = true
                                receivedText = it
                            },
                            label = { Text("${s.amountReceived} (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("invoice_amount_received")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.remainingBalance, style = MaterialTheme.typography.titleSmall)
                            MonoAmountText(
                                text = Formatters.formatCurrency(remaining),
                                color = if (remaining > 0.01) DueCrimson else MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes (optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            errorMsg?.let { msg ->
                item {
                    Text(msg, color = DueCrimson, style = MaterialTheme.typography.bodyMedium)
                }
            }

            item {
                Button(
                    onClick = {
                        when {
                            customerName.isBlank() -> errorMsg = "Please enter or select a customer name."
                            items.isEmpty() -> errorMsg = "Please add at least one product item."
                            items.any { it.productName.isBlank() || it.qty <= 0 } -> errorMsg = "Each item needs a name and quantity > 0."
                            else -> {
                                errorMsg = null
                                onCreateInvoice(
                                    invoiceDate,
                                    selectedCustomerId,
                                    customerName,
                                    customerPhone,
                                    customerAddress,
                                    customerGstin,
                                    supplyType,
                                    items.toList(),
                                    effectiveReceived,
                                    paymentMode,
                                    notes
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_invoice_button")
                ) {
                    Text(
                        text = if (s.isBengali) "বিল সেভ ও প্রিন্ট করুন" else "Save Invoice & Open A4 Preview",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("Select Customer") },
            text = {
                if (customers.isEmpty()) {
                    Text("No saved customers yet. You can type a walk-in name directly.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(customers, key = { it.id }) { cust ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomerId = cust.id
                                        customerName = cust.name
                                        customerPhone = cust.phone
                                        customerAddress = cust.address
                                        customerGstin = cust.gstin
                                        previousDue = cust.currentBalance
                                        supplyType = if (cust.stateName.isNotBlank() && !cust.stateName.equals(settings.stateName, ignoreCase = true)) {
                                            "INTER_STATE"
                                        } else "INTRA_STATE"
                                        showCustomerPicker = false
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(cust.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${cust.phone.ifBlank { "No phone" }} • Due: ${Formatters.formatCurrencyCompact(cust.currentBalance)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("Close") }
            }
        )
    }

    if (showProductPicker) {
        AlertDialog(
            onDismissRequest = { showProductPicker = false },
            title = { Text("Add Product from Stock") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(products, key = { it.id }) { prod ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    items.add(
                                        DraftInvoiceItem(
                                            localKey = nextKey++,
                                            productId = prod.id,
                                            productName = prod.name,
                                            hsnCode = prod.hsnCode,
                                            qty = 1.0,
                                            unit = prod.unit,
                                            rate = prod.sellingPrice,
                                            purchaseCost = prod.purchasePrice,
                                            gstRate = prod.gstRate
                                        )
                                    )
                                    showProductPicker = false
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Stock: ${Formatters.formatQty(prod.stockQty)} ${prod.unit} • GST ${Formatters.formatQty(prod.gstRate)}%",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                MonoAmountText(Formatters.formatCurrencyCompact(prod.sellingPrice), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProductPicker = false }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DraftItemCard(
    item: DraftInvoiceItem,
    supplyType: String,
    onUpdate: (DraftInvoiceItem) -> Unit,
    onRemove: () -> Unit
) {
    var qtyText by remember(item.localKey) { mutableStateOf(Formatters.formatQty(item.qty)) }
    var rateText by remember(item.localKey) { mutableStateOf(if (item.rate > 0) String.format("%.2f", item.rate) else "") }
    var discText by remember(item.localKey) { mutableStateOf(if (item.discountPercent > 0) Formatters.formatQty(item.discountPercent) else "") }
    var unitExpanded by remember { mutableStateOf(false) }
    var gstExpanded by remember { mutableStateOf(false) }

    val line = InvoiceCalculator.compute(listOf(item), supplyType).lines.first()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = item.productName,
                    onValueChange = { onUpdate(item.copy(productName = it)) },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Remove item", tint = DueCrimson)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = item.hsnCode,
                    onValueChange = { onUpdate(item.copy(hsnCode = it)) },
                    label = { Text("HSN") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = it },
                    modifier = Modifier.weight(0.9f)
                ) {
                    OutlinedTextField(
                        value = item.unit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(unitExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = unitExpanded, onDismissRequest = { unitExpanded = false }) {
                        UNITS.forEach { u ->
                            DropdownMenuItem(text = { Text(u) }, onClick = {
                                onUpdate(item.copy(unit = u))
                                unitExpanded = false
                            })
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = gstExpanded,
                    onExpandedChange = { gstExpanded = it },
                    modifier = Modifier.weight(0.9f)
                ) {
                    OutlinedTextField(
                        value = "${Formatters.formatQty(item.gstRate)}%",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("GST") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(gstExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = gstExpanded, onDismissRequest = { gstExpanded = false }) {
                        GST_RATES.forEach { g ->
                            DropdownMenuItem(text = { Text("${Formatters.formatQty(g)}%") }, onClick = {
                                onUpdate(item.copy(gstRate = g))
                                gstExpanded = false
                            })
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = {
                        qtyText = it
                        onUpdate(item.copy(qty = it.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = {
                        rateText = it
                        onUpdate(item.copy(rate = it.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Rate ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = discText,
                    onValueChange = {
                        discText = it
                        onUpdate(item.copy(discountPercent = it.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Disc %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Taxable: ${Formatters.formatCurrencyCompact(line.taxableAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MonoAmountText(
                    "Line: ${Formatters.formatCurrency(line.lineTotal)}",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MonoAmountText(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
