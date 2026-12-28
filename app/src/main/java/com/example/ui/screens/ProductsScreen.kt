package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.MonoAmountText
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertAmberContainer
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

private val PRODUCT_UNITS = listOf("KG", "GM", "PCS", "BOX", "LTR")
private val PRODUCT_GST_RATES = listOf(0.0, 5.0, 12.0, 18.0, 28.0)

@Composable
fun ProductsScreen(
    products: List<ProductEntity>,
    onSaveProduct: (ProductEntity, () -> Unit) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onAdjustStock: (Long, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ProductEntity?>(null) }

    val filtered = remember(products, query, lowStockOnly) {
        products.filter { p ->
            val matchQ = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                p.sku.contains(query, ignoreCase = true) ||
                p.hsnCode.contains(query, ignoreCase = true) ||
                p.category.contains(query, ignoreCase = true)
            val matchStock = !lowStockOnly || p.stockQty <= p.lowStockThreshold
            matchQ && matchStock
        }
    }
    val lowCount = remember(products) { products.count { it.stockQty <= it.lowStockThreshold } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingProduct = null
                    showForm = true
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(s.addProduct) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("products_fab_add")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(s.products, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.search) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("products_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !lowStockOnly,
                    onClick = { lowStockOnly = false },
                    label = { Text("All (${products.size})") }
                )
                FilterChip(
                    selected = lowStockOnly,
                    onClick = { lowStockOnly = true },
                    label = { Text("${s.lowStockAlerts} ($lowCount)") }
                )
            }
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyLedgerState(
                    title = s.noDataYet,
                    subtitle = if (s.isBengali) "পণ্য যোগ করুন যাতে স্টক ও GST স্বয়ংক্রিয়ভাবে হিসাব হয়।" else "Add your food products with HSN, GST rate, and opening stock.",
                    actionLabel = s.addProduct,
                    onAction = {
                        editingProduct = null
                        showForm = true
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val isLow = prod.stockQty <= prod.lowStockThreshold
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isLow) AlertAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                prod.category.takeIf { it.isNotBlank() },
                                                prod.hsnCode.takeIf { it.isNotBlank() }?.let { "HSN: $it" },
                                                "GST ${Formatters.formatQty(prod.gstRate)}%"
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        label = "${Formatters.formatQty(prod.stockQty)} ${prod.unit}",
                                        containerColor = if (isLow) AlertAmberContainer else PaidGreenContainer,
                                        contentColor = if (isLow) AlertAmber else PaidGreen
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Column {
                                            Text("Buy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            MonoAmountText(Formatters.formatCurrencyCompact(prod.purchasePrice), style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Column {
                                            Text("Sell", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            MonoAmountText(
                                                Formatters.formatCurrencyCompact(prod.sellingPrice),
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { onAdjustStock(prod.id, -1.0) }) { Text("-1") }
                                        TextButton(onClick = { onAdjustStock(prod.id, 1.0) }) { Text("+1") }
                                        IconButton(onClick = {
                                            editingProduct = prod
                                            showForm = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = s.edit)
                                        }
                                        IconButton(onClick = { deleteCandidate = prod }) {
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
        ProductFormDialog(
            initial = editingProduct,
            onDismiss = { showForm = false },
            onSave = { prod -> onSaveProduct(prod) { showForm = false } }
        )
    }

    deleteCandidate?.let { prod ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Product?") },
            text = { Text("Delete ${prod.name} from inventory? Past invoices will keep their saved line items.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProduct(prod)
                    deleteCandidate = null
                }) { Text(s.delete, color = DueCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(s.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormDialog(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var sku by remember { mutableStateOf(initial?.sku ?: "") }
    var hsn by remember { mutableStateOf(initial?.hsnCode ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Food Grains") }
    var purchasePrice by remember { mutableStateOf(if ((initial?.purchasePrice ?: 0.0) > 0) initial!!.purchasePrice.toString() else "") }
    var sellingPrice by remember { mutableStateOf(if ((initial?.sellingPrice ?: 0.0) > 0) initial!!.sellingPrice.toString() else "") }
    var gstRate by remember { mutableStateOf(initial?.gstRate ?: 5.0) }
    var unit by remember { mutableStateOf(initial?.unit ?: "KG") }
    var stockQty by remember { mutableStateOf(if ((initial?.stockQty ?: 0.0) != 0.0) Formatters.formatQty(initial!!.stockQty) else "0") }
    var lowThreshold by remember { mutableStateOf(Formatters.formatQty(initial?.lowStockThreshold ?: 10.0)) }
    var unitExpanded by remember { mutableStateOf(false) }
    var gstExpanded by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hsn, onValueChange = { hsn = it }, label = { Text("HSN Code") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePrice, onValueChange = { purchasePrice = it },
                        label = { Text("Purchase ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellingPrice, onValueChange = { sellingPrice = it },
                        label = { Text("Selling ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = unitExpanded, onExpandedChange = { unitExpanded = it }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = unit, onValueChange = {}, readOnly = true, label = { Text("Unit") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(unitExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = unitExpanded, onDismissRequest = { unitExpanded = false }) {
                            PRODUCT_UNITS.forEach { u ->
                                DropdownMenuItem(text = { Text(u) }, onClick = { unit = u; unitExpanded = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(expanded = gstExpanded, onExpandedChange = { gstExpanded = it }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = "${Formatters.formatQty(gstRate)}%", onValueChange = {}, readOnly = true, label = { Text("GST %") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(gstExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = gstExpanded, onDismissRequest = { gstExpanded = false }) {
                            PRODUCT_GST_RATES.forEach { g ->
                                DropdownMenuItem(text = { Text("${Formatters.formatQty(g)}%") }, onClick = { gstRate = g; gstExpanded = false })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQty, onValueChange = { stockQty = it },
                        label = { Text("Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowThreshold, onValueChange = { lowThreshold = it },
                        label = { Text("Low Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) {
                    err = "Product name is required"
                } else {
                    onSave(
                        ProductEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            sku = sku.trim(),
                            hsnCode = hsn.trim(),
                            category = category.trim().ifBlank { "General" },
                            purchasePrice = purchasePrice.toDoubleOrNull() ?: 0.0,
                            sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                            gstRate = gstRate,
                            unit = unit,
                            stockQty = stockQty.toDoubleOrNull() ?: 0.0,
                            lowStockThreshold = lowThreshold.toDoubleOrNull() ?: 10.0
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
