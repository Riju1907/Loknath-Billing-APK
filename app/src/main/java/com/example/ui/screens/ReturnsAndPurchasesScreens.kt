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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.ReturnEntity
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.MonoAmountText
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun ReturnsScreen(
    returns: List<ReturnEntity>,
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    onBack: () -> Unit,
    onRecordReturn: (
        customerId: Long?,
        customerName: String,
        productId: Long?,
        productName: String,
        returnType: String,
        qty: Double,
        unit: String,
        unitRate: Double,
        amount: Double,
        adjustStock: Boolean,
        reason: String,
        returnDate: Long
    ) -> Unit,
    onDeleteReturn: (ReturnEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.returns, onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showForm = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Return") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        if (returns.isEmpty()) {
            EmptyLedgerState(
                title = s.noDataYet,
                subtitle = "Log product returns, damaged goods, or box/container returns with automatic stock and ledger adjustments.",
                actionLabel = "Add Return",
                onAction = { showForm = true },
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(returns, key = { it.id }) { ret ->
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
                                Text(ret.productName, style = MaterialTheme.typography.titleMedium)
                                Text("${ret.customerName} • ${Formatters.formatDate(ret.returnDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        label = ret.returnType.replace("_", " "),
                                        containerColor = if (ret.returnType == "DAMAGED") AlertAmberContainer else PaidGreenContainer,
                                        contentColor = if (ret.returnType == "DAMAGED") AlertAmber else PaidGreen
                                    )
                                    StatusPill(
                                        label = "${Formatters.formatQty(ret.qty)} ${ret.unit}",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MonoAmountText(Formatters.formatCurrencyCompact(ret.amount), color = DueCrimson)
                                IconButton(onClick = { onDeleteReturn(ret) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = DueCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ReturnFormDialog(
            customers = customers,
            products = products,
            onDismiss = { showForm = false },
            onSave = { cid, cname, pid, pname, type, qty, unit, rate, amt, adjStock, reason, date ->
                onRecordReturn(cid, cname, pid, pname, type, qty, unit, rate, amt, adjStock, reason, date)
                showForm = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReturnFormDialog(
    customers: List<CustomerEntity>,
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onSave: (Long?, String, Long?, String, String, Double, String, Double, Double, Boolean, String, Long) -> Unit
) {
    var selCust by remember { mutableStateOf<CustomerEntity?>(null) }
    var custName by remember { mutableStateOf("") }
    var selProd by remember { mutableStateOf<ProductEntity?>(null) }
    var prodName by remember { mutableStateOf("") }
    var returnType by remember { mutableStateOf("PRODUCT") }
    var qtyText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("PCS") }
    var rateText by remember { mutableStateOf("0") }
    var adjustStock by remember { mutableStateOf(true) }
    var reason by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var custExp by remember { mutableStateOf(false) }
    var prodExp by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val total = (qtyText.toDoubleOrNull() ?: 0.0) * (rateText.toDoubleOrNull() ?: 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Return") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PRODUCT" to "Product", "DAMAGED" to "Damaged", "BOX_CONTAINER" to "Box/Jar").forEach { (key, lbl) ->
                        FilterChip(
                            selected = returnType == key,
                            onClick = {
                                returnType = key
                                adjustStock = key != "DAMAGED"
                            },
                            label = { Text(lbl) }
                        )
                    }
                }
                if (customers.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = custExp, onExpandedChange = { custExp = it }) {
                        OutlinedTextField(
                            value = selCust?.name ?: "Select Customer",
                            onValueChange = {}, readOnly = true, label = { Text("Customer") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(custExp) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = custExp, onDismissRequest = { custExp = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = { selCust = c; custName = c.name; custExp = false })
                            }
                        }
                    }
                }
                OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (products.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = prodExp, onExpandedChange = { prodExp = it }) {
                        OutlinedTextField(
                            value = selProd?.name ?: "Select Product",
                            onValueChange = {}, readOnly = true, label = { Text("Product") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prodExp) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = prodExp, onDismissRequest = { prodExp = false }) {
                            products.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = {
                                    selProd = p; prodName = p.name; unit = p.unit; rateText = p.sellingPrice.toString(); prodExp = false
                                })
                            }
                        }
                    }
                }
                OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("Item / Box Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rateText, onValueChange = { rateText = it }, label = { Text("Rate ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Return Credit Amount: ${Formatters.formatCurrency(total)}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = adjustStock, onCheckedChange = { adjustStock = it })
                    Text("Add returned quantity back to stock", style = MaterialTheme.typography.bodySmall)
                }
                DateSelectorField(label = "Date", dateMillis = dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason / Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = qtyText.toDoubleOrNull() ?: 0.0
                val rate = rateText.toDoubleOrNull() ?: 0.0
                when {
                    custName.isBlank() || prodName.isBlank() -> err = "Customer and item name required"
                    qty <= 0 -> err = "Quantity must be > 0"
                    else -> onSave(selCust?.id, custName.trim(), selProd?.id, prodName.trim(), returnType, qty, unit, rate, qty * rate, adjustStock, reason.trim(), dateMillis)
                }
            }) { Text("Save Return") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PurchasesScreen(
    purchases: List<PurchaseEntity>,
    products: List<ProductEntity>,
    onBack: () -> Unit,
    onRecordPurchase: (
        vendorName: String,
        invoiceRef: String,
        productId: Long?,
        productName: String,
        qty: Double,
        unit: String,
        unitCost: Double,
        purchaseDate: Long,
        notes: String
    ) -> Unit,
    onDeletePurchase: (PurchaseEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    var showForm by remember { mutableStateOf(false) }
    val total = remember(purchases) { purchases.sumOf { it.totalAmount } }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.purchases, onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showForm = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Purchase") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.totalPurchases, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    MonoAmountText(Formatters.formatCurrencyCompact(total), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.titleLarge)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (purchases.isEmpty()) {
                EmptyLedgerState(
                    title = s.noDataYet,
                    subtitle = "Record raw material or supplier stock purchases to auto-increase inventory.",
                    actionLabel = "Add Purchase",
                    onAction = { showForm = true }
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(purchases, key = { it.id }) { p ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.productName, style = MaterialTheme.typography.titleMedium)
                                    Text("${p.vendorName} • ${Formatters.formatQty(p.qty)} ${p.unit} × ₹${p.unitCost}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Formatters.formatDate(p.purchaseDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                MonoAmountText(Formatters.formatCurrencyCompact(p.totalAmount))
                                IconButton(onClick = { onDeletePurchase(p) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = DueCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        PurchaseFormDialog(
            products = products,
            onDismiss = { showForm = false },
            onSave = { v, ref, pid, pname, qty, unit, cost, date, notes ->
                onRecordPurchase(v, ref, pid, pname, qty, unit, cost, date, notes)
                showForm = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseFormDialog(
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, Long?, String, Double, String, Double, Long, String) -> Unit
) {
    var vendor by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var selProd by remember { mutableStateOf<ProductEntity?>(null) }
    var prodName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("KG") }
    var costText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var prodExp by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Purchase (Stock In)") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = vendor, onValueChange = { vendor = it }, label = { Text("Supplier / Vendor *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Supplier Bill No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (products.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = prodExp, onExpandedChange = { prodExp = it }) {
                        OutlinedTextField(
                            value = selProd?.name ?: "Link to Product (Optional)",
                            onValueChange = {}, readOnly = true, label = { Text("Product") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prodExp) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = prodExp, onDismissRequest = { prodExp = false }) {
                            products.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = {
                                    selProd = p; prodName = p.name; unit = p.unit
                                    if (p.purchasePrice > 0) costText = p.purchasePrice.toString()
                                    prodExp = false
                                })
                            }
                        }
                    }
                }
                OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("Item Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Unit Cost ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                DateSelectorField(label = "Date", dateMillis = dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qtyText.toDoubleOrNull() ?: 0.0
                val c = costText.toDoubleOrNull() ?: 0.0
                when {
                    vendor.isBlank() || prodName.isBlank() -> err = "Vendor and product name required"
                    q <= 0 -> err = "Qty must be > 0"
                    else -> onSave(vendor.trim(), ref.trim(), selProd?.id, prodName.trim(), q, unit, c, dateMillis, notes.trim())
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
