package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "business_settings")
data class BusinessSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val businessName: String = "JAY BABA LOKNATH FOOD PRODUCTS",
    val tagline: String = "Quality Food Products & Wholesale Supply",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val gstin: String = "",
    val stateName: String = "West Bengal",
    val stateCode: String = "19",
    val upiId: String = "",
    val bankDetails: String = "",
    val invoicePrefix: String = "JBL",
    val nextInvoiceNumber: Int = 1,
    val receiptPrefix: String = "RCP",
    val nextReceiptNumber: Int = 1,
    val returnPrefix: String = "RET",
    val nextReturnNumber: Int = 1,
    val termsAndConditions: String = "Goods once sold will not be taken back without valid bill. Subject to local jurisdiction.",
    val smsGatewayUrl: String = "",
    val smsApiKey: String = "",
    val language: String = "EN", // "EN" or "BN"
    val darkMode: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val lastBackupAt: Long = 0L
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sku: String = "",
    val hsnCode: String = "",
    val category: String = "General",
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val gstRate: Double = 5.0,
    val unit: String = "KG", // KG, GM, PCS, BOX, LTR
    val stockQty: Double = 0.0,
    val lowStockThreshold: Double = 10.0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val gstin: String = "",
    val stateName: String = "West Bengal",
    val openingDue: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalPaid: Double = 0.0,
    val currentBalance: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoices",
    indices = [Index("customerId"), Index("invoiceDate")]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val invoiceDate: Long,
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerGstin: String = "",
    val supplyType: String = "INTRA_STATE", // INTRA_STATE (CGST+SGST) or INTER_STATE (IGST)
    val subtotal: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val totalTaxable: Double = 0.0,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val igstAmount: Double = 0.0,
    val roundOff: Double = 0.0,
    val grandTotal: Double = 0.0,
    val previousDue: Double = 0.0,
    val amountReceived: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val paymentMode: String = "CASH", // CASH, UPI, BANK, CREDIT, PARTIAL
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId"), Index("productId")]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long,
    val productId: Long? = null,
    val productName: String,
    val hsnCode: String = "",
    val qty: Double,
    val unit: String = "PCS",
    val rate: Double,
    val purchaseCost: Double = 0.0,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxableAmount: Double = 0.0,
    val gstRate: Double = 0.0,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val igstAmount: Double = 0.0,
    val lineTotal: Double = 0.0
)

data class InvoiceWithItems(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity>
)

@Entity(
    tableName = "payments",
    indices = [Index("customerId"), Index("paymentDate")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val receiptNumber: String,
    val customerId: Long? = null,
    val customerName: String,
    val invoiceId: Long? = null,
    val amount: Double,
    val paymentMode: String = "CASH", // CASH, UPI, BANK
    val referenceNo: String = "",
    val paymentDate: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "returns",
    indices = [Index("customerId"), Index("returnDate")]
)
data class ReturnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val returnNumber: String,
    val invoiceId: Long? = null,
    val customerId: Long? = null,
    val customerName: String,
    val productId: Long? = null,
    val productName: String,
    val returnType: String = "PRODUCT", // PRODUCT, DAMAGED, BOX_CONTAINER
    val qty: Double,
    val unit: String = "PCS",
    val unitRate: Double = 0.0,
    val amount: Double = 0.0,
    val adjustStock: Boolean = true,
    val reason: String = "",
    val returnDate: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    indices = [Index("expenseDate")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val title: String,
    val amount: Double,
    val paymentMode: String = "CASH",
    val expenseDate: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "purchases",
    indices = [Index("purchaseDate"), Index("productId")]
)
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val vendorName: String,
    val invoiceRef: String = "",
    val productId: Long? = null,
    val productName: String,
    val qty: Double,
    val unit: String = "KG",
    val unitCost: Double,
    val totalAmount: Double,
    val purchaseDate: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "communication_logs",
    indices = [Index("customerId"), Index("sentAt")]
)
data class CommunicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long? = null,
    val customerName: String,
    val customerPhone: String,
    val channel: String, // WHATSAPP, SMS
    val messageType: String, // INVOICE, REMINDER, RECEIPT
    val messageBody: String,
    val status: String = "SENT",
    val sentAt: Long = System.currentTimeMillis()
)
