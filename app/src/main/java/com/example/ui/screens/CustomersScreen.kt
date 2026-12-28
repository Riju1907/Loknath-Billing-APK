package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.CustomerEntity
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.MonoAmountText
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.ui.theme.DueCrimsonContainer
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenContainer
import com.example.util.Formatters

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    onSaveCustomer: (CustomerEntity, () -> Unit) -> Unit,
    onOpenLedger: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var withDueOnly by remember { mutableStateOf(false) }
    var showForm by remember { mutableStateOf(false) }

    val filtered = remember(customers, query, withDueOnly) {
        customers.filter { c ->
            val matchQ = query.isBlank() ||
                c.name.contains(query, ignoreCase = true) ||
                c.phone.contains(query, ignoreCase = true) ||
                c.address.contains(query, ignoreCase = true)
            val matchDue = !withDueOnly || c.currentBalance > 0.01
            matchQ && matchDue
        }
    }
    val totalDue = remember(customers) { customers.filter { it.currentBalance > 0 }.sumOf { it.currentBalance } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showForm = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(s.addCustomer) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("customers_fab_add")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(s.customers, style = MaterialTheme.typography.headlineMedium)
                MonoAmountText(
                    text = Formatters.formatCurrencyCompact(totalDue),
                    color = DueCrimson,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.search) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("customers_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !withDueOnly,
                    onClick = { withDueOnly = false },
                    label = { Text("All (${customers.size})") }
                )
                FilterChip(
                    selected = withDueOnly,
                    onClick = { withDueOnly = true },
                    label = { Text("${s.due} (${customers.count { it.currentBalance > 0.01 }})") }
                )
            }
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyLedgerState(
                    title = s.noDataYet,
                    subtitle = if (s.isBengali) "কাস্টমার যোগ করুন ও লেজার ট্র্যাক করুন।" else "Add wholesale or retail customers to track purchases, dues, and payment history.",
                    actionLabel = s.addCustomer,
                    onAction = { showForm = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { cust ->
                        val hasDue = cust.currentBalance > 0.01
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLedger(cust.id) }
                                .testTag("customer_card_${cust.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cust.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            cust.phone.takeIf { it.isNotBlank() },
                                            cust.address.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ").ifBlank { "No contact details" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Sales: ${Formatters.formatCurrencyCompact(cust.totalPurchases)}  •  Paid: ${Formatters.formatCurrencyCompact(cust.totalPaid)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    MonoAmountText(
                                        text = Formatters.formatCurrencyCompact(cust.currentBalance),
                                        color = if (hasDue) DueCrimson else PaidGreen,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill(
                                        label = if (hasDue) s.due else s.paid,
                                        containerColor = if (hasDue) DueCrimsonContainer else PaidGreenContainer,
                                        contentColor = if (hasDue) DueCrimson else PaidGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        CustomerFormDialog(
            initial = null,
            onDismiss = { showForm = false },
            onSave = { cust -> onSaveCustomer(cust) { showForm = false } }
        )
    }
}

@Composable
fun CustomerFormDialog(
    initial: CustomerEntity?,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var gstin by remember { mutableStateOf(initial?.gstin ?: "") }
    var stateName by remember { mutableStateOf(initial?.stateName ?: "West Bengal") }
    var openingDue by remember { mutableStateOf(if ((initial?.openingDue ?: 0.0) != 0.0) initial!!.openingDue.toString() else "0") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Customer" else "Edit Customer") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text("Mobile Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("GSTIN (Opt)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = openingDue, onValueChange = { openingDue = it },
                    label = { Text("Opening Due (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) {
                    err = "Customer name is required"
                } else {
                    onSave(
                        CustomerEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            gstin = gstin.trim(),
                            stateName = stateName.trim().ifBlank { "West Bengal" },
                            openingDue = openingDue.toDoubleOrNull() ?: 0.0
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
