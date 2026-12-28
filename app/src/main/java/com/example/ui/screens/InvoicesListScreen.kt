package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceWithItems
import com.example.ui.components.EmptyLedgerState
import com.example.ui.i18n.LocalStrings

@Composable
fun InvoicesListScreen(
    invoices: List<InvoiceWithItems>,
    onNewInvoice: () -> Unit,
    onOpenInvoice: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") } // ALL, PAID, DUE

    val filtered = remember(invoices, query, filter) {
        invoices.filter { iwi ->
            val inv = iwi.invoice
            val matchesQuery = query.isBlank() ||
                inv.invoiceNumber.contains(query, ignoreCase = true) ||
                inv.customerName.contains(query, ignoreCase = true) ||
                inv.customerPhone.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                "PAID" -> inv.remainingBalance <= 0.01
                "DUE" -> inv.remainingBalance > 0.01
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewInvoice,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(s.newInvoice) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("invoices_fab_new")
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
            Text(s.invoices, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.search) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invoices_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == "ALL",
                    onClick = { filter = "ALL" },
                    label = { Text(if (s.isBengali) "সব (${invoices.size})" else "All (${invoices.size})") }
                )
                FilterChip(
                    selected = filter == "PAID",
                    onClick = { filter = "PAID" },
                    label = { Text(s.paid) }
                )
                FilterChip(
                    selected = filter == "DUE",
                    onClick = { filter = "DUE" },
                    label = { Text(s.due) }
                )
            }
            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) {
                EmptyLedgerState(
                    title = s.noDataYet,
                    subtitle = if (s.isBengali) "নতুন GST বিল বা ক্যাশ মেমো তৈরি করুন।" else "Tap New Invoice to create a GST tax invoice or cash memo.",
                    actionLabel = s.newInvoice,
                    onAction = onNewInvoice
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.invoice.id }) { iwi ->
                        InvoiceSummaryCard(
                            invoiceWithItems = iwi,
                            onClick = { onOpenInvoice(iwi.invoice.id) }
                        )
                    }
                }
            }
        }
    }
}
