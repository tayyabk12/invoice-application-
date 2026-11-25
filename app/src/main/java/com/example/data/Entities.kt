package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid")
}

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "SENTINEL VISION SECURITY SYSTEMS",
    val tagline: String = "CCTV Camera Installation & Smart Surveillance Solutions",
    val addressLine: String = "MAIN ROAD YAQUTGANJ NEAR AGB BANK 209749",
    val phone: String = "8726098222",
    val email: String = "sentinelvision.cctv@gmail.com",
    val gstin: String = "09BHJPG4749P1ZK",
    val stateName: String = "09-Uttar Pradesh",
    val bankName: String = "STATE BANK OF INDIA, FATEHGARH",
    val accountNumber: String = "43251399665",
    val ifscCode: String = "SBIN0001033",
    val accountHolderName: String = "SENTINEL VISION SECURITY SYSTEMS",
    val upiId: String = "sentinelvision@sbi",
    val nextInvoiceNumber: Int = 642,
    val defaultGstRate: Double = 18.0,
    val logoPath: String? = null,
    val signaturePath: String? = null
)

@Entity(
    tableName = "clients",
    indices = [
        Index(value = ["name"]),
        Index(value = ["phone"])
    ]
)
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val gstin: String = "",
    val stateName: String = "09-Uttar Pradesh",
    val email: String = "",
    val notes: String = "",
    val lastUsedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val warrantyNote: String = "",
    val category: String = "Cameras",
    val hsnSac: String = "",
    val unitPrice: Double,
    val unitName: String = "Nos"
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val invoiceDate: String,
    val invoiceTime: String,
    val poDate: String,
    val clientId: Long? = null,
    val clientName: String,
    val clientAddress: String = "",
    val clientPhone: String = "",
    val clientGstin: String = "",
    val gstEnabled: Boolean = false,
    val gstRate: Double = 18.0,
    val subTotal: Double,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val totalAmount: Double,
    val receivedAmount: Double,
    val balanceAmount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val paymentStatus: PaymentStatus
        get() = when {
            totalAmount > 0.0 && balanceAmount <= 0.01 -> PaymentStatus.PAID
            receivedAmount > 0.0 && balanceAmount > 0.01 -> PaymentStatus.PARTIAL
            else -> PaymentStatus.UNPAID
        }
}

@Entity(
    tableName = "invoice_line_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long = 0,
    val sortOrder: Int = 0,
    val description: String,
    val warrantyNote: String = "",
    val hsnSac: String = "",
    val quantity: Int,
    val unitPrice: Double,
    val amount: Double
)

data class InvoiceWithItems(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceLineItemEntity>
) {
    val sortedItems: List<InvoiceLineItemEntity>
        get() = items.sortedBy { it.sortOrder }

    val totalQuantity: Int
        get() = items.sumOf { it.quantity }
}
