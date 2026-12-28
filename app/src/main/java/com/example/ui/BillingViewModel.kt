package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BillingRepository
import com.example.data.DraftInvoiceItem
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CommunicationLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.InvoiceWithItems
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.ReturnEntity
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val todaySales: Double = 0.0,
    val monthlySales: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val customerOutstanding: Double = 0.0,
    val todayProfit: Double = 0.0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val recentInvoices: List<InvoiceWithItems> = emptyList()
)

class BillingViewModel(private val repo: BillingRepository) : ViewModel() {

    val settings: StateFlow<BusinessSettingsEntity> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessSettingsEntity())

    val products: StateFlow<List<ProductEntity>> = repo.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repo.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<InvoiceWithItems>> = repo.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repo.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val returns: StateFlow<List<ReturnEntity>> = repo.returns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repo.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseEntity>> = repo.purchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communicationLogs: StateFlow<List<CommunicationLogEntity>> = repo.communicationLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        invoices,
        purchases,
        expenses,
        customers,
        products
    ) { invList, purList, expList, custList, prodList ->
        val todayStart = Formatters.startOfDayMillis()
        val monthStart = Formatters.startOfMonthMillis()

        val todayInvs = invList.filter { it.invoice.invoiceDate >= todayStart }
        val monthInvs = invList.filter { it.invoice.invoiceDate >= monthStart }

        val todaySales = todayInvs.sumOf { it.invoice.grandTotal }
        val todayTaxableSales = todayInvs.sumOf { it.invoice.totalTaxable }
        val todayCogs = todayInvs.sumOf { iwi ->
            iwi.items.sumOf { it.qty * it.purchaseCost }
        }
        val todayExpenses = expList.filter { it.expenseDate >= todayStart }.sumOf { it.amount }
        val todayProfit = todayTaxableSales - todayCogs - todayExpenses

        val monthlySales = monthInvs.sumOf { it.invoice.grandTotal }
        val totalPurchases = purList.sumOf { it.totalAmount }
        val totalExpenses = expList.sumOf { it.amount }
        val outstanding = custList.filter { it.currentBalance > 0 }.sumOf { it.currentBalance }
        val lowStock = prodList.filter { it.stockQty <= it.lowStockThreshold }

        DashboardMetrics(
            todaySales = todaySales,
            monthlySales = monthlySales,
            totalPurchases = totalPurchases,
            totalExpenses = totalExpenses,
            customerOutstanding = outstanding,
            todayProfit = todayProfit,
            lowStockProducts = lowStock,
            recentInvoices = invList.take(5)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()

    private val _pinUnlocked = MutableStateFlow(false)
    val pinUnlocked: StateFlow<Boolean> = _pinUnlocked.asStateFlow()

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            val s = repo.ensureDefaultSettings()
            _pinUnlocked.value = !s.pinEnabled
            _settingsLoaded.value = true
        }
    }

    fun emitMessage(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    fun unlockWithPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.verifyPin(pin)
            if (ok) _pinUnlocked.value = true
            onResult(ok)
        }
    }

    fun lockApp() {
        if (settings.value.pinEnabled) {
            _pinUnlocked.value = false
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val cur = repo.ensureDefaultSettings()
            val next = if (cur.language == "EN") "BN" else "EN"
            repo.saveSettings(cur.copy(language = next))
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            val cur = repo.ensureDefaultSettings()
            repo.saveSettings(cur.copy(darkMode = !cur.darkMode))
        }
    }

    fun saveSettings(updated: BusinessSettingsEntity) {
        viewModelScope.launch {
            repo.saveSettings(updated)
            emitMessage("Business settings saved")
        }
    }

    fun enablePin(pin: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            repo.setPin(pin)
                .onSuccess {
                    _pinUnlocked.value = true
                    emitMessage("PIN lock enabled")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.message ?: "Failed to set PIN")
                    onDone(false)
                }
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            repo.disablePin()
            _pinUnlocked.value = true
            emitMessage("PIN lock disabled")
        }
    }

    // Products
    fun saveProduct(product: ProductEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveProduct(product)
                .onSuccess {
                    emitMessage("Product saved")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not save product") }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repo.deleteProduct(product)
                .onSuccess { emitMessage("Product deleted") }
                .onFailure { emitMessage(it.message ?: "Could not delete product") }
        }
    }

    fun adjustStock(productId: Long, delta: Double) {
        viewModelScope.launch {
            repo.adjustStock(productId, delta)
                .onSuccess { emitMessage("Stock updated") }
                .onFailure { emitMessage(it.message ?: "Stock update failed") }
        }
    }

    // Customers
    fun saveCustomer(customer: CustomerEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveCustomer(customer)
                .onSuccess {
                    emitMessage("Customer saved")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not save customer") }
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repo.deleteCustomer(customer)
                .onSuccess { emitMessage("Customer deleted") }
                .onFailure { emitMessage(it.message ?: "Could not delete customer") }
        }
    }

    // Invoices
    fun createInvoice(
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
        notes: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            repo.createInvoice(
                invoiceDate = invoiceDate,
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                customerAddress = customerAddress,
                customerGstin = customerGstin,
                supplyType = supplyType,
                items = items,
                amountReceived = amountReceived,
                paymentMode = paymentMode,
                notes = notes
            ).onSuccess { newId ->
                emitMessage("Invoice created & stock updated")
                onCreated(newId)
            }.onFailure {
                emitMessage(it.message ?: "Failed to create invoice")
            }
        }
    }

    fun deleteInvoice(iwi: InvoiceWithItems, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteInvoice(iwi)
                .onSuccess {
                    emitMessage("Invoice deleted & stock restored")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not delete invoice") }
        }
    }

    // Payments
    fun recordPayment(
        customerId: Long?,
        customerName: String,
        invoiceId: Long?,
        amount: Double,
        paymentMode: String,
        referenceNo: String,
        paymentDate: Long,
        notes: String,
        onDone: (PaymentEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.recordPayment(customerId, customerName, invoiceId, amount, paymentMode, referenceNo, paymentDate, notes)
                .onSuccess {
                    emitMessage("Payment recorded (${it.receiptNumber})")
                    onDone(it)
                }
                .onFailure { emitMessage(it.message ?: "Could not record payment") }
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repo.deletePayment(payment)
                .onSuccess { emitMessage("Payment reversed") }
                .onFailure { emitMessage(it.message ?: "Could not delete payment") }
        }
    }

    // Returns
    fun recordReturn(
        invoiceId: Long?,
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
        returnDate: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.recordReturn(
                invoiceId, customerId, customerName, productId, productName,
                returnType, qty, unit, unitRate, amount, adjustStock, reason, returnDate
            ).onSuccess {
                emitMessage("Return recorded & ledger adjusted")
                onDone()
            }.onFailure { emitMessage(it.message ?: "Could not record return") }
        }
    }

    fun deleteReturn(entity: ReturnEntity) {
        viewModelScope.launch {
            repo.deleteReturn(entity)
                .onSuccess { emitMessage("Return reversed") }
                .onFailure { emitMessage(it.message ?: "Could not delete return") }
        }
    }

    // Expenses
    fun saveExpense(expense: ExpenseEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveExpense(expense)
                .onSuccess {
                    emitMessage("Expense saved")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not save expense") }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repo.deleteExpense(expense)
                .onSuccess { emitMessage("Expense deleted") }
                .onFailure { emitMessage(it.message ?: "Could not delete expense") }
        }
    }

    // Purchases
    fun recordPurchase(
        vendorName: String,
        invoiceRef: String,
        productId: Long?,
        productName: String,
        qty: Double,
        unit: String,
        unitCost: Double,
        purchaseDate: Long,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.recordPurchase(vendorName, invoiceRef, productId, productName, qty, unit, unitCost, purchaseDate, notes)
                .onSuccess {
                    emitMessage("Purchase saved & stock increased")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Could not record purchase") }
        }
    }

    fun deletePurchase(purchase: PurchaseEntity) {
        viewModelScope.launch {
            repo.deletePurchase(purchase)
                .onSuccess { emitMessage("Purchase removed & stock adjusted") }
                .onFailure { emitMessage(it.message ?: "Could not delete purchase") }
        }
    }

    // Communication Logs & SMS Gateway
    fun logComm(
        customerId: Long?,
        customerName: String,
        customerPhone: String,
        channel: String,
        messageType: String,
        messageBody: String,
        status: String = "OPENED"
    ) {
        viewModelScope.launch {
            repo.logCommunication(customerId, customerName, customerPhone, channel, messageType, messageBody, status)
        }
    }

    fun sendSmsGateway(
        phone: String,
        message: String,
        customerId: Long?,
        customerName: String,
        messageType: String
    ) {
        viewModelScope.launch {
            repo.sendViaSmsGateway(phone, message, customerId, customerName, messageType)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage("SMS Gateway error: ${it.message}") }
        }
    }

    // Backup & Restore
    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            repo.importBackupJson(json)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage("Restore failed: ${it.message}") }
        }
    }
}
