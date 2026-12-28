package com.example.data

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.BillingDao
import com.example.data.local.BusinessSettingsEntity
import com.example.data.local.CommunicationLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.InvoiceItemEntity
import com.example.data.local.InvoiceWithItems
import com.example.data.local.PaymentEntity
import com.example.data.local.ProductEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.ReturnEntity
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.math.round

data class DraftInvoiceItem(
    val localKey: Long,
    val productId: Long? = null,
    val productName: String = "",
    val hsnCode: String = "",
    val qty: Double = 1.0,
    val unit: String = "KG",
    val rate: Double = 0.0,
    val purchaseCost: Double = 0.0,
    val discountPercent: Double = 0.0,
    val gstRate: Double = 5.0
)

data class ComputedInvoiceLine(
    val draft: DraftInvoiceItem,
    val gross: Double,
    val discountAmount: Double,
    val taxableAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val lineTotal: Double
)

data class ComputedInvoiceTotals(
    val lines: List<ComputedInvoiceLine>,
    val subtotal: Double,
    val totalDiscount: Double,
    val totalTaxable: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val rawTotal: Double,
    val roundOff: Double,
    val grandTotal: Double
)

object InvoiceCalculator {
    fun compute(items: List<DraftInvoiceItem>, supplyType: String): ComputedInvoiceTotals {
        val isInterState = supplyType == "INTER_STATE"
        val lines = items.map { item ->
            val gross = item.qty * item.rate
            val disc = gross * (item.discountPercent.coerceIn(0.0, 100.0) / 100.0)
            val taxable = (gross - disc).coerceAtLeast(0.0)
            val gstAmt = taxable * (item.gstRate.coerceAtLeast(0.0) / 100.0)
            val cgst = if (isInterState) 0.0 else gstAmt / 2.0
            val sgst = if (isInterState) 0.0 else gstAmt / 2.0
            val igst = if (isInterState) gstAmt else 0.0
            val total = taxable + gstAmt
            ComputedInvoiceLine(
                draft = item,
                gross = gross,
                discountAmount = disc,
                taxableAmount = taxable,
                cgstAmount = cgst,
                sgstAmount = sgst,
                igstAmount = igst,
                lineTotal = total
            )
        }
        val subtotal = lines.sumOf { it.gross }
        val totalDiscount = lines.sumOf { it.discountAmount }
        val totalTaxable = lines.sumOf { it.taxableAmount }
        val cgst = lines.sumOf { it.cgstAmount }
        val sgst = lines.sumOf { it.sgstAmount }
        val igst = lines.sumOf { it.igstAmount }
        val rawTotal = totalTaxable + cgst + sgst + igst
        val rounded = round(rawTotal)
        val roundOff = rounded - rawTotal
        return ComputedInvoiceTotals(
            lines = lines,
            subtotal = subtotal,
            totalDiscount = totalDiscount,
            totalTaxable = totalTaxable,
            cgstAmount = cgst,
            sgstAmount = sgst,
            igstAmount = igst,
            rawTotal = rawTotal,
            roundOff = roundOff,
            grandTotal = rounded
        )
    }
}

class BillingRepository(
    private val db: AppDatabase,
    private val dao: BillingDao = db.billingDao()
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val settings: Flow<BusinessSettingsEntity> = dao.observeSettings().map {
        it ?: BusinessSettingsEntity()
    }
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val customers: Flow<List<CustomerEntity>> = dao.observeCustomers()
    val invoices: Flow<List<InvoiceWithItems>> = dao.observeInvoicesWithItems()
    val payments: Flow<List<PaymentEntity>> = dao.observePayments()
    val returns: Flow<List<ReturnEntity>> = dao.observeReturns()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val purchases: Flow<List<PurchaseEntity>> = dao.observePurchases()
    val communicationLogs: Flow<List<CommunicationLogEntity>> = dao.observeCommunicationLogs()

    suspend fun ensureDefaultSettings(): BusinessSettingsEntity {
        val existing = dao.getSettingsSync()
        if (existing != null) return existing
        val default = BusinessSettingsEntity()
        dao.upsertSettings(default)
        return default
    }

    suspend fun saveSettings(settings: BusinessSettingsEntity) {
        dao.upsertSettings(settings.copy(id = 1))
    }

    // Security PIN hashing (salted SHA-256)
    fun hashPin(pin: String, saltBase64: String? = null): Pair<String, String> {
        val saltBytes = if (saltBase64.isNullOrBlank()) {
            ByteArray(16).also { SecureRandom().nextBytes(it) }
        } else {
            Base64.decode(saltBase64, Base64.NO_WRAP)
        }
        val md = MessageDigest.getInstance("SHA-256")
        md.update(saltBytes)
        val digest = md.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP) to Base64.encodeToString(saltBytes, Base64.NO_WRAP)
    }

    suspend fun setPin(pin: String): Result<Unit> = runCatching {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be 4 digits" }
        val (hash, salt) = hashPin(pin)
        val current = ensureDefaultSettings()
        dao.upsertSettings(current.copy(pinEnabled = true, pinHash = hash, pinSalt = salt))
    }

    suspend fun disablePin() {
        val current = ensureDefaultSettings()
        dao.upsertSettings(current.copy(pinEnabled = false, pinHash = "", pinSalt = ""))
    }

    suspend fun verifyPin(pin: String): Boolean {
        val current = ensureDefaultSettings()
        if (!current.pinEnabled || current.pinHash.isBlank()) return true
        val (computed, _) = hashPin(pin, current.pinSalt)
        return computed == current.pinHash
    }

    // Products
    suspend fun saveProduct(product: ProductEntity): Result<Long> = runCatching {
        require(product.name.isNotBlank()) { "Product name is required" }
        dao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> = runCatching {
        dao.deleteProduct(product)
    }

    suspend fun adjustStock(productId: Long, delta: Double): Result<Unit> = runCatching {
        dao.adjustProductStock(productId, delta)
    }

    // Customers
    suspend fun saveCustomer(customer: CustomerEntity): Result<Long> = runCatching {
        require(customer.name.isNotBlank()) { "Customer name is required" }
        if (customer.id == 0L) {
            dao.insertCustomer(
                customer.copy(
                    currentBalance = customer.openingDue,
                    createdAt = System.currentTimeMillis()
                )
            )
        } else {
            val existing = dao.getCustomerById(customer.id)
            val openingDiff = customer.openingDue - (existing?.openingDue ?: 0.0)
            dao.updateCustomer(
                customer.copy(
                    totalPurchases = existing?.totalPurchases ?: customer.totalPurchases,
                    totalPaid = existing?.totalPaid ?: customer.totalPaid,
                    currentBalance = (existing?.currentBalance ?: customer.currentBalance) + openingDiff
                )
            )
            customer.id
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> = runCatching {
        dao.deleteCustomer(customer)
    }

    // Atomic Invoice Creation
    suspend fun createInvoice(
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
    ): Result<Long> = runCatching {
        require(customerName.isNotBlank()) { "Customer name is required" }
        require(items.isNotEmpty()) { "Add at least one product item" }
        val totals = InvoiceCalculator.compute(items, supplyType)

        db.withTransaction {
            val settings = ensureDefaultSettings()
            val year = Formatters.currentYear()
            val invNo = "${settings.invoicePrefix.ifBlank { "JBL" }}/$year/${settings.nextInvoiceNumber.toString().padStart(4, '0')}"

            val existingCustomer = if (customerId != null) dao.getCustomerById(customerId) else null
            val previousDue = existingCustomer?.currentBalance ?: 0.0
            val received = amountReceived.coerceAtLeast(0.0)
            val remaining = (totals.grandTotal - received).coerceAtLeast(0.0)
            val resolvedMode = when {
                received <= 0.0 -> "CREDIT"
                received < totals.grandTotal -> "PARTIAL"
                else -> paymentMode
            }

            val invoiceId = dao.insertInvoice(
                InvoiceEntity(
                    invoiceNumber = invNo,
                    invoiceDate = invoiceDate,
                    customerId = customerId,
                    customerName = customerName.trim(),
                    customerPhone = customerPhone.trim(),
                    customerAddress = customerAddress.trim(),
                    customerGstin = customerGstin.trim(),
                    supplyType = supplyType,
                    subtotal = totals.subtotal,
                    totalDiscount = totals.totalDiscount,
                    totalTaxable = totals.totalTaxable,
                    cgstAmount = totals.cgstAmount,
                    sgstAmount = totals.sgstAmount,
                    igstAmount = totals.igstAmount,
                    roundOff = totals.roundOff,
                    grandTotal = totals.grandTotal,
                    previousDue = previousDue,
                    amountReceived = received,
                    remainingBalance = remaining,
                    paymentMode = resolvedMode,
                    notes = notes.trim()
                )
            )

            val itemEntities = totals.lines.map { line ->
                InvoiceItemEntity(
                    invoiceId = invoiceId,
                    productId = line.draft.productId,
                    productName = line.draft.productName.trim(),
                    hsnCode = line.draft.hsnCode.trim(),
                    qty = line.draft.qty,
                    unit = line.draft.unit,
                    rate = line.draft.rate,
                    purchaseCost = line.draft.purchaseCost,
                    discountPercent = line.draft.discountPercent,
                    discountAmount = line.discountAmount,
                    taxableAmount = line.taxableAmount,
                    gstRate = line.draft.gstRate,
                    cgstAmount = line.cgstAmount,
                    sgstAmount = line.sgstAmount,
                    igstAmount = line.igstAmount,
                    lineTotal = line.lineTotal
                )
            }
            dao.insertInvoiceItems(itemEntities)

            // Deduct stock automatically
            totals.lines.forEach { line ->
                line.draft.productId?.let { prodId ->
                    dao.adjustProductStock(prodId, -line.draft.qty)
                }
            }

            // Update customer ledger balance
            if (customerId != null) {
                val balanceDelta = totals.grandTotal - received
                dao.updateCustomerTotals(
                    customerId = customerId,
                    purchaseDelta = totals.grandTotal,
                    paidDelta = received,
                    balanceDelta = balanceDelta
                )
            }

            // If payment was received right away, record a receipt entry too
            var nextReceipt = settings.nextReceiptNumber
            if (received > 0.0) {
                val rcpNo = "${settings.receiptPrefix.ifBlank { "RCP" }}/$year/${nextReceipt.toString().padStart(4, '0')}"
                dao.insertPayment(
                    PaymentEntity(
                        receiptNumber = rcpNo,
                        customerId = customerId,
                        customerName = customerName.trim(),
                        invoiceId = invoiceId,
                        amount = received,
                        paymentMode = if (paymentMode == "CREDIT" || paymentMode == "PARTIAL") "CASH" else paymentMode,
                        referenceNo = invNo,
                        paymentDate = invoiceDate,
                        notes = "Payment received with invoice $invNo"
                    )
                )
                nextReceipt++
            }

            dao.upsertSettings(
                settings.copy(
                    nextInvoiceNumber = settings.nextInvoiceNumber + 1,
                    nextReceiptNumber = nextReceipt
                )
            )
            invoiceId
        }
    }

    suspend fun deleteInvoice(invoiceWithItems: InvoiceWithItems): Result<Unit> = runCatching {
        db.withTransaction {
            val inv = invoiceWithItems.invoice
            // Restore stock
            invoiceWithItems.items.forEach { item ->
                item.productId?.let { prodId ->
                    dao.adjustProductStock(prodId, item.qty)
                }
            }
            // Reverse customer totals
            inv.customerId?.let { custId ->
                dao.updateCustomerTotals(
                    customerId = custId,
                    purchaseDelta = -inv.grandTotal,
                    paidDelta = -inv.amountReceived,
                    balanceDelta = -(inv.grandTotal - inv.amountReceived)
                )
            }
            dao.deleteInvoice(inv)
        }
    }

    // Payments
    suspend fun recordPayment(
        customerId: Long?,
        customerName: String,
        invoiceId: Long?,
        amount: Double,
        paymentMode: String,
        referenceNo: String,
        paymentDate: Long,
        notes: String
    ): Result<PaymentEntity> = runCatching {
        require(customerName.isNotBlank()) { "Customer name is required" }
        require(amount > 0.0) { "Amount must be greater than zero" }
        db.withTransaction {
            val settings = ensureDefaultSettings()
            val year = Formatters.currentYear()
            val rcpNo = "${settings.receiptPrefix.ifBlank { "RCP" }}/$year/${settings.nextReceiptNumber.toString().padStart(4, '0')}"

            val payment = PaymentEntity(
                receiptNumber = rcpNo,
                customerId = customerId,
                customerName = customerName.trim(),
                invoiceId = invoiceId,
                amount = amount,
                paymentMode = paymentMode,
                referenceNo = referenceNo.trim(),
                paymentDate = paymentDate,
                notes = notes.trim()
            )
            val id = dao.insertPayment(payment)

            customerId?.let { custId ->
                dao.updateCustomerTotals(
                    customerId = custId,
                    purchaseDelta = 0.0,
                    paidDelta = amount,
                    balanceDelta = -amount
                )
            }

            invoiceId?.let { invId ->
                dao.getInvoiceById(invId)?.let { inv ->
                    val newReceived = inv.amountReceived + amount
                    val newBalance = (inv.grandTotal - newReceived).coerceAtLeast(0.0)
                    dao.updateInvoice(
                        inv.copy(
                            amountReceived = newReceived,
                            remainingBalance = newBalance,
                            paymentMode = if (newBalance <= 0.01) paymentMode else "PARTIAL"
                        )
                    )
                }
            }

            dao.upsertSettings(settings.copy(nextReceiptNumber = settings.nextReceiptNumber + 1))
            payment.copy(id = id)
        }
    }

    suspend fun deletePayment(payment: PaymentEntity): Result<Unit> = runCatching {
        db.withTransaction {
            payment.customerId?.let { custId ->
                dao.updateCustomerTotals(
                    customerId = custId,
                    purchaseDelta = 0.0,
                    paidDelta = -payment.amount,
                    balanceDelta = payment.amount
                )
            }
            payment.invoiceId?.let { invId ->
                dao.getInvoiceById(invId)?.let { inv ->
                    val newReceived = (inv.amountReceived - payment.amount).coerceAtLeast(0.0)
                    val newBalance = (inv.grandTotal - newReceived).coerceAtLeast(0.0)
                    dao.updateInvoice(
                        inv.copy(
                            amountReceived = newReceived,
                            remainingBalance = newBalance
                        )
                    )
                }
            }
            dao.deletePayment(payment)
        }
    }

    // Returns
    suspend fun recordReturn(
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
        returnDate: Long
    ): Result<Long> = runCatching {
        require(customerName.isNotBlank()) { "Customer name is required" }
        require(productName.isNotBlank()) { "Product/item name is required" }
        require(qty > 0.0) { "Return quantity must be greater than zero" }
        db.withTransaction {
            val settings = ensureDefaultSettings()
            val year = Formatters.currentYear()
            val retNo = "${settings.returnPrefix.ifBlank { "RET" }}/$year/${settings.nextReturnNumber.toString().padStart(4, '0')}"

            val id = dao.insertReturn(
                ReturnEntity(
                    returnNumber = retNo,
                    invoiceId = invoiceId,
                    customerId = customerId,
                    customerName = customerName.trim(),
                    productId = productId,
                    productName = productName.trim(),
                    returnType = returnType,
                    qty = qty,
                    unit = unit,
                    unitRate = unitRate,
                    amount = amount,
                    adjustStock = adjustStock,
                    reason = reason.trim(),
                    returnDate = returnDate
                )
            )

            // Adjust stock if requested (good returns and boxes/containers)
            if (adjustStock && productId != null) {
                dao.adjustProductStock(productId, qty)
            }

            // Adjust customer balance downward by return amount
            if (customerId != null && amount > 0.0) {
                dao.updateCustomerTotals(
                    customerId = customerId,
                    purchaseDelta = 0.0,
                    paidDelta = 0.0,
                    balanceDelta = -amount
                )
            }

            dao.upsertSettings(settings.copy(nextReturnNumber = settings.nextReturnNumber + 1))
            id
        }
    }

    suspend fun deleteReturn(entity: ReturnEntity): Result<Unit> = runCatching {
        db.withTransaction {
            if (entity.adjustStock && entity.productId != null) {
                dao.adjustProductStock(entity.productId, -entity.qty)
            }
            if (entity.customerId != null && entity.amount > 0.0) {
                dao.updateCustomerTotals(
                    customerId = entity.customerId,
                    purchaseDelta = 0.0,
                    paidDelta = 0.0,
                    balanceDelta = entity.amount
                )
            }
            dao.deleteReturn(entity)
        }
    }

    // Expenses
    suspend fun saveExpense(expense: ExpenseEntity): Result<Long> = runCatching {
        require(expense.title.isNotBlank()) { "Expense title is required" }
        require(expense.amount > 0.0) { "Amount must be greater than zero" }
        dao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: ExpenseEntity): Result<Unit> = runCatching {
        dao.deleteExpense(expense)
    }

    // Purchases (Stock In)
    suspend fun recordPurchase(
        vendorName: String,
        invoiceRef: String,
        productId: Long?,
        productName: String,
        qty: Double,
        unit: String,
        unitCost: Double,
        purchaseDate: Long,
        notes: String
    ): Result<Long> = runCatching {
        require(vendorName.isNotBlank()) { "Supplier/vendor name is required" }
        require(productName.isNotBlank()) { "Product name is required" }
        require(qty > 0.0) { "Quantity must be greater than zero" }
        val total = qty * unitCost
        db.withTransaction {
            val id = dao.insertPurchase(
                PurchaseEntity(
                    vendorName = vendorName.trim(),
                    invoiceRef = invoiceRef.trim(),
                    productId = productId,
                    productName = productName.trim(),
                    qty = qty,
                    unit = unit,
                    unitCost = unitCost,
                    totalAmount = total,
                    purchaseDate = purchaseDate,
                    notes = notes.trim()
                )
            )
            productId?.let { prodId ->
                dao.adjustProductStock(prodId, qty)
                dao.getProductById(prodId)?.let { prod ->
                    if (unitCost > 0.0) {
                        dao.updateProduct(prod.copy(purchasePrice = unitCost, stockQty = prod.stockQty + qty))
                    }
                }
            }
            id
        }
    }

    suspend fun deletePurchase(purchase: PurchaseEntity): Result<Unit> = runCatching {
        db.withTransaction {
            purchase.productId?.let { prodId ->
                dao.adjustProductStock(prodId, -purchase.qty)
            }
            dao.deletePurchase(purchase)
        }
    }

    // Communication Logs
    suspend fun logCommunication(
        customerId: Long?,
        customerName: String,
        customerPhone: String,
        channel: String,
        messageType: String,
        messageBody: String,
        status: String = "SENT"
    ) {
        dao.insertCommunicationLog(
            CommunicationLogEntity(
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                channel = channel,
                messageType = messageType,
                messageBody = messageBody,
                status = status,
                sentAt = System.currentTimeMillis()
            )
        )
    }

    // Optional real SMS Gateway call via HTTP
    suspend fun sendViaSmsGateway(
        phone: String,
        message: String,
        customerId: Long?,
        customerName: String,
        messageType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = ensureDefaultSettings()
            val urlTemplate = settings.smsGatewayUrl.trim()
            require(urlTemplate.isNotBlank()) { "Configure SMS Gateway URL in Settings first" }
            val encodedPhone = URLEncoder.encode(phone.filter { it.isDigit() || it == '+' }, "UTF-8")
            val encodedMsg = URLEncoder.encode(message, "UTF-8")
            val finalUrl = urlTemplate
                .replace("{apiKey}", URLEncoder.encode(settings.smsApiKey, "UTF-8"))
                .replace("{phone}", encodedPhone)
                .replace("{message}", encodedMsg)

            val request = Request.Builder().url(finalUrl).get().build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Gateway returned HTTP ${resp.code}")
                }
                logCommunication(
                    customerId = customerId,
                    customerName = customerName,
                    customerPhone = phone,
                    channel = "SMS",
                    messageType = messageType,
                    messageBody = message,
                    status = "GATEWAY_OK (${resp.code})"
                )
                "SMS sent via gateway (HTTP ${resp.code})"
            }
        }
    }

    // Full JSON Backup Export
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val settings = ensureDefaultSettings()
        val root = JSONObject()
        root.put("app", "LoknathBilling")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("settings", JSONObject().apply {
            put("businessName", settings.businessName)
            put("tagline", settings.tagline)
            put("address", settings.address)
            put("phone", settings.phone)
            put("email", settings.email)
            put("gstin", settings.gstin)
            put("stateName", settings.stateName)
            put("stateCode", settings.stateCode)
            put("upiId", settings.upiId)
            put("bankDetails", settings.bankDetails)
            put("invoicePrefix", settings.invoicePrefix)
            put("nextInvoiceNumber", settings.nextInvoiceNumber)
            put("receiptPrefix", settings.receiptPrefix)
            put("nextReceiptNumber", settings.nextReceiptNumber)
            put("returnPrefix", settings.returnPrefix)
            put("nextReturnNumber", settings.nextReturnNumber)
            put("termsAndConditions", settings.termsAndConditions)
            put("smsGatewayUrl", settings.smsGatewayUrl)
            put("smsApiKey", settings.smsApiKey)
            put("language", settings.language)
            put("darkMode", settings.darkMode)
        })

        val productsArr = JSONArray()
        dao.getAllProductsSync().forEach { p ->
            productsArr.put(JSONObject().apply {
                put("id", p.id); put("name", p.name); put("sku", p.sku); put("hsnCode", p.hsnCode)
                put("category", p.category); put("purchasePrice", p.purchasePrice); put("sellingPrice", p.sellingPrice)
                put("gstRate", p.gstRate); put("unit", p.unit); put("stockQty", p.stockQty)
                put("lowStockThreshold", p.lowStockThreshold); put("updatedAt", p.updatedAt)
            })
        }
        root.put("products", productsArr)

        val customersArr = JSONArray()
        dao.getAllCustomersSync().forEach { c ->
            customersArr.put(JSONObject().apply {
                put("id", c.id); put("name", c.name); put("phone", c.phone); put("address", c.address)
                put("gstin", c.gstin); put("stateName", c.stateName); put("openingDue", c.openingDue)
                put("totalPurchases", c.totalPurchases); put("totalPaid", c.totalPaid)
                put("currentBalance", c.currentBalance); put("createdAt", c.createdAt)
            })
        }
        root.put("customers", customersArr)

        val invoicesArr = JSONArray()
        dao.getAllInvoicesWithItemsSync().forEach { iwi ->
            val inv = iwi.invoice
            val invObj = JSONObject().apply {
                put("id", inv.id); put("invoiceNumber", inv.invoiceNumber); put("invoiceDate", inv.invoiceDate)
                if (inv.customerId != null) put("customerId", inv.customerId)
                put("customerName", inv.customerName); put("customerPhone", inv.customerPhone)
                put("customerAddress", inv.customerAddress); put("customerGstin", inv.customerGstin)
                put("supplyType", inv.supplyType); put("subtotal", inv.subtotal)
                put("totalDiscount", inv.totalDiscount); put("totalTaxable", inv.totalTaxable)
                put("cgstAmount", inv.cgstAmount); put("sgstAmount", inv.sgstAmount)
                put("igstAmount", inv.igstAmount); put("roundOff", inv.roundOff)
                put("grandTotal", inv.grandTotal); put("previousDue", inv.previousDue)
                put("amountReceived", inv.amountReceived); put("remainingBalance", inv.remainingBalance)
                put("paymentMode", inv.paymentMode); put("notes", inv.notes); put("createdAt", inv.createdAt)
            }
            val itemsArr = JSONArray()
            iwi.items.forEach { it ->
                itemsArr.put(JSONObject().apply {
                    put("id", it.id); put("invoiceId", it.invoiceId)
                    if (it.productId != null) put("productId", it.productId)
                    put("productName", it.productName); put("hsnCode", it.hsnCode)
                    put("qty", it.qty); put("unit", it.unit); put("rate", it.rate)
                    put("purchaseCost", it.purchaseCost); put("discountPercent", it.discountPercent)
                    put("discountAmount", it.discountAmount); put("taxableAmount", it.taxableAmount)
                    put("gstRate", it.gstRate); put("cgstAmount", it.cgstAmount)
                    put("sgstAmount", it.sgstAmount); put("igstAmount", it.igstAmount)
                    put("lineTotal", it.lineTotal)
                })
            }
            invObj.put("items", itemsArr)
            invoicesArr.put(invObj)
        }
        root.put("invoices", invoicesArr)

        val paymentsArr = JSONArray()
        dao.getAllPaymentsSync().forEach { p ->
            paymentsArr.put(JSONObject().apply {
                put("id", p.id); put("receiptNumber", p.receiptNumber)
                if (p.customerId != null) put("customerId", p.customerId)
                put("customerName", p.customerName)
                if (p.invoiceId != null) put("invoiceId", p.invoiceId)
                put("amount", p.amount); put("paymentMode", p.paymentMode)
                put("referenceNo", p.referenceNo); put("paymentDate", p.paymentDate)
                put("notes", p.notes); put("createdAt", p.createdAt)
            })
        }
        root.put("payments", paymentsArr)

        val returnsArr = JSONArray()
        dao.getAllReturnsSync().forEach { r ->
            returnsArr.put(JSONObject().apply {
                put("id", r.id); put("returnNumber", r.returnNumber)
                if (r.invoiceId != null) put("invoiceId", r.invoiceId)
                if (r.customerId != null) put("customerId", r.customerId)
                put("customerName", r.customerName)
                if (r.productId != null) put("productId", r.productId)
                put("productName", r.productName); put("returnType", r.returnType)
                put("qty", r.qty); put("unit", r.unit); put("unitRate", r.unitRate)
                put("amount", r.amount); put("adjustStock", r.adjustStock)
                put("reason", r.reason); put("returnDate", r.returnDate); put("createdAt", r.createdAt)
            })
        }
        root.put("returns", returnsArr)

        val expensesArr = JSONArray()
        dao.getAllExpensesSync().forEach { e ->
            expensesArr.put(JSONObject().apply {
                put("id", e.id); put("category", e.category); put("title", e.title)
                put("amount", e.amount); put("paymentMode", e.paymentMode)
                put("expenseDate", e.expenseDate); put("notes", e.notes); put("createdAt", e.createdAt)
            })
        }
        root.put("expenses", expensesArr)

        val purchasesArr = JSONArray()
        dao.getAllPurchasesSync().forEach { p ->
            purchasesArr.put(JSONObject().apply {
                put("id", p.id); put("vendorName", p.vendorName); put("invoiceRef", p.invoiceRef)
                if (p.productId != null) put("productId", p.productId)
                put("productName", p.productName); put("qty", p.qty); put("unit", p.unit)
                put("unitCost", p.unitCost); put("totalAmount", p.totalAmount)
                put("purchaseDate", p.purchaseDate); put("notes", p.notes); put("createdAt", p.createdAt)
            })
        }
        root.put("purchases", purchasesArr)

        val logsArr = JSONArray()
        dao.getAllCommunicationLogsSync().forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                if (l.customerId != null) put("customerId", l.customerId)
                put("customerName", l.customerName); put("customerPhone", l.customerPhone)
                put("channel", l.channel); put("messageType", l.messageType)
                put("messageBody", l.messageBody); put("status", l.status); put("sentAt", l.sentAt)
            })
        }
        root.put("communicationLogs", logsArr)

        // Record backup timestamp
        dao.upsertSettings(settings.copy(lastBackupAt = System.currentTimeMillis()))
        root.toString(2)
    }

    // Full JSON Backup Restore (Atomic transaction)
    suspend fun importBackupJson(jsonText: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText)
            require(root.optString("app") == "LoknathBilling") { "Invalid backup file format" }

            var restoredInvoices = 0
            var restoredCustomers = 0
            var restoredProducts = 0

            db.withTransaction {
                dao.clearInvoiceItems()
                dao.clearInvoices()
                dao.clearPayments()
                dao.clearReturns()
                dao.clearExpenses()
                dao.clearPurchases()
                dao.clearCommunicationLogs()
                dao.clearCustomers()
                dao.clearProducts()

                val currentSettings = ensureDefaultSettings()
                root.optJSONObject("settings")?.let { s ->
                    dao.upsertSettings(
                        currentSettings.copy(
                            businessName = s.optString("businessName", currentSettings.businessName),
                            tagline = s.optString("tagline", currentSettings.tagline),
                            address = s.optString("address", ""),
                            phone = s.optString("phone", ""),
                            email = s.optString("email", ""),
                            gstin = s.optString("gstin", ""),
                            stateName = s.optString("stateName", "West Bengal"),
                            stateCode = s.optString("stateCode", "19"),
                            upiId = s.optString("upiId", ""),
                            bankDetails = s.optString("bankDetails", ""),
                            invoicePrefix = s.optString("invoicePrefix", "JBL"),
                            nextInvoiceNumber = s.optInt("nextInvoiceNumber", 1),
                            receiptPrefix = s.optString("receiptPrefix", "RCP"),
                            nextReceiptNumber = s.optInt("nextReceiptNumber", 1),
                            returnPrefix = s.optString("returnPrefix", "RET"),
                            nextReturnNumber = s.optInt("nextReturnNumber", 1),
                            termsAndConditions = s.optString("termsAndConditions", currentSettings.termsAndConditions),
                            smsGatewayUrl = s.optString("smsGatewayUrl", ""),
                            smsApiKey = s.optString("smsApiKey", ""),
                            language = s.optString("language", currentSettings.language),
                            darkMode = s.optBoolean("darkMode", currentSettings.darkMode)
                        )
                    )
                }

                root.optJSONArray("products")?.let { arr ->
                    restoredProducts = arr.length()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertProduct(
                            ProductEntity(
                                id = o.optLong("id"), name = o.getString("name"),
                                sku = o.optString("sku"), hsnCode = o.optString("hsnCode"),
                                category = o.optString("category", "General"),
                                purchasePrice = o.optDouble("purchasePrice", 0.0),
                                sellingPrice = o.optDouble("sellingPrice", 0.0),
                                gstRate = o.optDouble("gstRate", 5.0),
                                unit = o.optString("unit", "KG"),
                                stockQty = o.optDouble("stockQty", 0.0),
                                lowStockThreshold = o.optDouble("lowStockThreshold", 10.0),
                                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("customers")?.let { arr ->
                    restoredCustomers = arr.length()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertCustomer(
                            CustomerEntity(
                                id = o.optLong("id"), name = o.getString("name"),
                                phone = o.optString("phone"), address = o.optString("address"),
                                gstin = o.optString("gstin"), stateName = o.optString("stateName", "West Bengal"),
                                openingDue = o.optDouble("openingDue", 0.0),
                                totalPurchases = o.optDouble("totalPurchases", 0.0),
                                totalPaid = o.optDouble("totalPaid", 0.0),
                                currentBalance = o.optDouble("currentBalance", 0.0),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("invoices")?.let { arr ->
                    restoredInvoices = arr.length()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val invId = dao.insertInvoice(
                            InvoiceEntity(
                                id = o.optLong("id"),
                                invoiceNumber = o.getString("invoiceNumber"),
                                invoiceDate = o.optLong("invoiceDate"),
                                customerId = if (o.has("customerId")) o.optLong("customerId") else null,
                                customerName = o.optString("customerName"),
                                customerPhone = o.optString("customerPhone"),
                                customerAddress = o.optString("customerAddress"),
                                customerGstin = o.optString("customerGstin"),
                                supplyType = o.optString("supplyType", "INTRA_STATE"),
                                subtotal = o.optDouble("subtotal", 0.0),
                                totalDiscount = o.optDouble("totalDiscount", 0.0),
                                totalTaxable = o.optDouble("totalTaxable", 0.0),
                                cgstAmount = o.optDouble("cgstAmount", 0.0),
                                sgstAmount = o.optDouble("sgstAmount", 0.0),
                                igstAmount = o.optDouble("igstAmount", 0.0),
                                roundOff = o.optDouble("roundOff", 0.0),
                                grandTotal = o.optDouble("grandTotal", 0.0),
                                previousDue = o.optDouble("previousDue", 0.0),
                                amountReceived = o.optDouble("amountReceived", 0.0),
                                remainingBalance = o.optDouble("remainingBalance", 0.0),
                                paymentMode = o.optString("paymentMode", "CASH"),
                                notes = o.optString("notes"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                        val itemsArr = o.optJSONArray("items") ?: JSONArray()
                        val itemsList = mutableListOf<InvoiceItemEntity>()
                        for (j in 0 until itemsArr.length()) {
                            val io = itemsArr.getJSONObject(j)
                            itemsList.add(
                                InvoiceItemEntity(
                                    id = io.optLong("id"),
                                    invoiceId = invId,
                                    productId = if (io.has("productId")) io.optLong("productId") else null,
                                    productName = io.optString("productName"),
                                    hsnCode = io.optString("hsnCode"),
                                    qty = io.optDouble("qty", 1.0),
                                    unit = io.optString("unit", "PCS"),
                                    rate = io.optDouble("rate", 0.0),
                                    purchaseCost = io.optDouble("purchaseCost", 0.0),
                                    discountPercent = io.optDouble("discountPercent", 0.0),
                                    discountAmount = io.optDouble("discountAmount", 0.0),
                                    taxableAmount = io.optDouble("taxableAmount", 0.0),
                                    gstRate = io.optDouble("gstRate", 0.0),
                                    cgstAmount = io.optDouble("cgstAmount", 0.0),
                                    sgstAmount = io.optDouble("sgstAmount", 0.0),
                                    igstAmount = io.optDouble("igstAmount", 0.0),
                                    lineTotal = io.optDouble("lineTotal", 0.0)
                                )
                            )
                        }
                        if (itemsList.isNotEmpty()) dao.insertInvoiceItems(itemsList)
                    }
                }

                root.optJSONArray("payments")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertPayment(
                            PaymentEntity(
                                id = o.optLong("id"), receiptNumber = o.optString("receiptNumber"),
                                customerId = if (o.has("customerId")) o.optLong("customerId") else null,
                                customerName = o.optString("customerName"),
                                invoiceId = if (o.has("invoiceId")) o.optLong("invoiceId") else null,
                                amount = o.optDouble("amount", 0.0),
                                paymentMode = o.optString("paymentMode", "CASH"),
                                referenceNo = o.optString("referenceNo"),
                                paymentDate = o.optLong("paymentDate"),
                                notes = o.optString("notes"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("returns")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertReturn(
                            ReturnEntity(
                                id = o.optLong("id"), returnNumber = o.optString("returnNumber"),
                                invoiceId = if (o.has("invoiceId")) o.optLong("invoiceId") else null,
                                customerId = if (o.has("customerId")) o.optLong("customerId") else null,
                                customerName = o.optString("customerName"),
                                productId = if (o.has("productId")) o.optLong("productId") else null,
                                productName = o.optString("productName"),
                                returnType = o.optString("returnType", "PRODUCT"),
                                qty = o.optDouble("qty", 0.0), unit = o.optString("unit", "PCS"),
                                unitRate = o.optDouble("unitRate", 0.0), amount = o.optDouble("amount", 0.0),
                                adjustStock = o.optBoolean("adjustStock", true),
                                reason = o.optString("reason"),
                                returnDate = o.optLong("returnDate"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("expenses")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertExpense(
                            ExpenseEntity(
                                id = o.optLong("id"), category = o.optString("category"),
                                title = o.optString("title"), amount = o.optDouble("amount", 0.0),
                                paymentMode = o.optString("paymentMode", "CASH"),
                                expenseDate = o.optLong("expenseDate"), notes = o.optString("notes"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("purchases")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertPurchase(
                            PurchaseEntity(
                                id = o.optLong("id"), vendorName = o.optString("vendorName"),
                                invoiceRef = o.optString("invoiceRef"),
                                productId = if (o.has("productId")) o.optLong("productId") else null,
                                productName = o.optString("productName"),
                                qty = o.optDouble("qty", 0.0), unit = o.optString("unit", "KG"),
                                unitCost = o.optDouble("unitCost", 0.0),
                                totalAmount = o.optDouble("totalAmount", 0.0),
                                purchaseDate = o.optLong("purchaseDate"), notes = o.optString("notes"),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("communicationLogs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.insertCommunicationLog(
                            CommunicationLogEntity(
                                id = o.optLong("id"),
                                customerId = if (o.has("customerId")) o.optLong("customerId") else null,
                                customerName = o.optString("customerName"),
                                customerPhone = o.optString("customerPhone"),
                                channel = o.optString("channel", "WHATSAPP"),
                                messageType = o.optString("messageType", "INVOICE"),
                                messageBody = o.optString("messageBody"),
                                status = o.optString("status", "SENT"),
                                sentAt = o.optLong("sentAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
            "Restored $restoredProducts products, $restoredCustomers customers, $restoredInvoices invoices"
        }
    }
}
