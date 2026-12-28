package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BillingDao {

    // Settings
    @Query("SELECT * FROM business_settings WHERE id = 1")
    fun observeSettings(): Flow<BusinessSettingsEntity?>

    @Query("SELECT * FROM business_settings WHERE id = 1")
    suspend fun getSettingsSync(): BusinessSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: BusinessSettingsEntity)

    // Products
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllProductsSync(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET stockQty = stockQty + :delta, updatedAt = :timestamp WHERE id = :productId")
    suspend fun adjustProductStock(productId: Long, delta: Double, timestamp: Long = System.currentTimeMillis())

    // Customers
    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllCustomersSync(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query(
        "UPDATE customers SET totalPurchases = totalPurchases + :purchaseDelta, " +
            "totalPaid = totalPaid + :paidDelta, " +
            "currentBalance = currentBalance + :balanceDelta WHERE id = :customerId"
    )
    suspend fun updateCustomerTotals(
        customerId: Long,
        purchaseDelta: Double,
        paidDelta: Double,
        balanceDelta: Double
    )

    // Invoices
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, id DESC")
    fun observeInvoicesWithItems(): Flow<List<InvoiceWithItems>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getInvoiceWithItemsById(invoiceId: Long): InvoiceWithItems?

    @Transaction
    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, id DESC")
    suspend fun getAllInvoicesWithItemsSync(): List<InvoiceWithItems>

    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getInvoiceById(invoiceId: Long): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoiceItems(items: List<InvoiceItemEntity>)

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun getInvoiceItemsSync(invoiceId: Long): List<InvoiceItemEntity>

    @Query("SELECT * FROM invoice_items")
    suspend fun getAllInvoiceItemsSync(): List<InvoiceItemEntity>

    // Payments
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, id DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC, id DESC")
    suspend fun getAllPaymentsSync(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    // Returns
    @Query("SELECT * FROM returns ORDER BY returnDate DESC, id DESC")
    fun observeReturns(): Flow<List<ReturnEntity>>

    @Query("SELECT * FROM returns ORDER BY returnDate DESC, id DESC")
    suspend fun getAllReturnsSync(): List<ReturnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturn(returnEntity: ReturnEntity): Long

    @Delete
    suspend fun deleteReturn(returnEntity: ReturnEntity)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, id DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, id DESC")
    suspend fun getAllExpensesSync(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    // Purchases
    @Query("SELECT * FROM purchases ORDER BY purchaseDate DESC, id DESC")
    fun observePurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases ORDER BY purchaseDate DESC, id DESC")
    suspend fun getAllPurchasesSync(): List<PurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: PurchaseEntity): Long

    @Delete
    suspend fun deletePurchase(purchase: PurchaseEntity)

    // Communication logs
    @Query("SELECT * FROM communication_logs ORDER BY sentAt DESC, id DESC")
    fun observeCommunicationLogs(): Flow<List<CommunicationLogEntity>>

    @Query("SELECT * FROM communication_logs ORDER BY sentAt DESC, id DESC")
    suspend fun getAllCommunicationLogsSync(): List<CommunicationLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunicationLog(log: CommunicationLogEntity): Long

    // Clear all for restore
    @Query("DELETE FROM invoice_items")
    suspend fun clearInvoiceItems()

    @Query("DELETE FROM invoices")
    suspend fun clearInvoices()

    @Query("DELETE FROM payments")
    suspend fun clearPayments()

    @Query("DELETE FROM returns")
    suspend fun clearReturns()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM purchases")
    suspend fun clearPurchases()

    @Query("DELETE FROM communication_logs")
    suspend fun clearCommunicationLogs()

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Query("DELETE FROM products")
    suspend fun clearProducts()
}
