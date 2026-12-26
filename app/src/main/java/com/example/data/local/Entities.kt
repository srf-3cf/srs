package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val barcode: String,
    val nameFa: String,
    val nameEn: String,
    val brandFa: String,
    val brandEn: String,
    val categoryId: String,
    val unitFa: String,
    val unitEn: String,
    val unitPriceToman: Long,
    val discountPercent: Int = 0,
    val taxRatePercent: Int = 10,
    val isSampleData: Boolean = false,
    val isCustom: Boolean = false,
)

@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["barcode"],
            childColumns = ["barcode"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("barcode")],
)
data class CartItemEntity(
    @PrimaryKey val barcode: String,
    val quantity: Int,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "store_counters")
data class StoreCounterEntity(
    @PrimaryKey val storeId: String,
    val lastReceiptNumber: Long = 0L,
)

@Entity(
    tableName = "receipts",
    indices = [
        Index(value = ["storeId", "sequenceNumber"], unique = true),
        Index(value = ["receiptUuid"], unique = true),
    ],
)
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptUuid: String,
    val sequenceNumber: Long,
    val trackingCode: String,
    val storeId: String,
    val storeName: String,
    val timestampMillis: Long,
    val itemCount: Int,
    val subtotalToman: Long,
    val discountToman: Long,
    val vatToman: Long,
    val totalToman: Long,
    val itemsSummaryJson: String,
    val qrPayload: String,
)

@Entity(
    tableName = "receipt_lines",
    foreignKeys = [
        ForeignKey(
            entity = ReceiptEntity::class,
            parentColumns = ["id"],
            childColumns = ["receiptId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("receiptId")],
)
data class ReceiptLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptId: Long,
    val barcode: String,
    val nameFa: String,
    val nameEn: String,
    val unitPriceToman: Long,
    val quantity: Int,
    val discountPercent: Int,
    val taxRatePercent: Int,
    val grossToman: Long,
    val discountToman: Long,
    val vatToman: Long,
    val lineTotalToman: Long,
)
