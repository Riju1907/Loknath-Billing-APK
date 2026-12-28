package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.ui.components.DateSelectorField
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.MonoAmountText
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenTopBar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DueCrimson
import com.example.util.Formatters

private val EXPENSE_CATEGORIES = listOf(
    "Raw Materials", "Transport & Fuel", "Packaging & Boxes",
    "Electricity & Gas", "Staff Salary", "Shop Rent", "Maintenance", "Other"
)

@Composable
fun ExpensesScreen(
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit,
    onSaveExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    var showForm by remember { mutableStateOf(false) }

    val monthStart = Formatters.startOfMonthMillis()
    val monthlyExpenses = remember(expenses, monthStart) { expenses.filter { it.expenseDate >= monthStart } }
    val monthlyTotal = remember(monthlyExpenses) { monthlyExpenses.sumOf { it.amount } }
    val byCategory = remember(monthlyExpenses) {
        monthlyExpenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
    }

    Scaffold(
        topBar = { SubScreenTopBar(title = s.expenses, onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showForm = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add Expense") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("This Month (${Formatters.formatMonthYear(monthStart)})", style = MaterialTheme.typography.titleSmall)
                            MonoAmountText(Formatters.formatCurrencyCompact(monthlyTotal), color = DueCrimson, style = MaterialTheme.typography.titleLarge)
                        }
                        if (byCategory.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            val maxVal = byCategory.maxOf { it.second }.coerceAtLeast(1.0)
                            val barColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            byCategory.take(5).forEach { (cat, amt) ->
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(cat, style = MaterialTheme.typography.labelMedium)
                                        Text(Formatters.formatCurrencyCompact(amt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                                        drawRoundRect(color = trackColor, size = size, cornerRadius = CornerRadius(4.dp.toPx()))
                                        val w = (amt / maxVal).toFloat().coerceIn(0f, 1f) * size.width
                                        drawRoundRect(color = barColor, size = Size(w, size.height), cornerRadius = CornerRadius(4.dp.toPx()))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (expenses.isEmpty()) {
                item {
                    EmptyLedgerState(
                        title = s.noDataYet,
                        subtitle = "Track daily business expenses by category to calculate accurate profit.",
                        actionLabel = "Add Expense",
                        onAction = { showForm = true }
                    )
                }
            } else {
                items(expenses, key = { it.id }) { exp ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(exp.category, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Formatters.formatDate(exp.expenseDate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            MonoAmountText(Formatters.formatCurrencyCompact(exp.amount), color = DueCrimson)
                            IconButton(onClick = { onDeleteExpense(exp) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = DueCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ExpenseFormDialog(
            onDismiss = { showForm = false },
            onSave = {
                onSaveExpense(it)
                showForm = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormDialog(
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    var category by remember { mutableStateOf(EXPENSE_CATEGORIES.first()) }
    var catExp by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Expense") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = catExp, onExpandedChange = { catExp = it }) {
                    OutlinedTextField(
                        value = category, onValueChange = {}, readOnly = true, label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExp) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = catExp, onDismissRequest = { catExp = false }) {
                        EXPENSE_CATEGORIES.forEach { c ->
                            DropdownMenuItem(text = { Text(c) }, onClick = { category = c; catExp = false })
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description / Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (₹) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                DateSelectorField(label = "Date", dateMillis = dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = DueCrimson, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                when {
                    title.isBlank() -> err = "Title required"
                    amt <= 0 -> err = "Enter valid amount > 0"
                    else -> onSave(ExpenseEntity(category = category, title = title.trim(), amount = amt, expenseDate = dateMillis, notes = notes.trim()))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
