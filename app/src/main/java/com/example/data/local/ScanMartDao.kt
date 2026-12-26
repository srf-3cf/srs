package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.example.data.CartPricingBreakdown
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class CartItemWithProduct(
    @Embedded val cartItem: CartItemEntity,
    @Relation(
        parentColumn = "barcode",
        entityColumn = "barcode",
    )
    val product: ProductEntity,
)

@Dao
interface ScanMartDao {
    @Query("SELECT * FROM products ORDER BY isCustom DESC, nameFa ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Transaction
    @Query("SELECT * FROM cart_items ORDER BY addedAtMillis DESC")
    fun observeCartItems(): Flow<List<CartItemWithProduct>>

    @Query("SELECT * FROM cart_items WHERE barcode = :barcode LIMIT 1")
    suspend fun getCartItem(barcode: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE barcode = :barcode")
    suspend fun deleteCartItem(barcode: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT * FROM receipts ORDER BY timestampMillis DESC, id DESC")
    fun observeReceipts(): Flow<List<ReceiptEntity>>

    @Query("SELECT * FROM receipt_lines WHERE receiptId = :receiptId ORDER BY id ASC")
    suspend fun getReceiptLines(receiptId: Long): List<ReceiptLineEntity>

    @Query("SELECT lastReceiptNumber FROM store_counters WHERE storeId = :storeId LIMIT 1")
    suspend fun getLastReceiptNumber(storeId: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoreCounter(counter: StoreCounterEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceipt(receipt: ReceiptEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceiptLines(lines: List<ReceiptLineEntity>)

    @Query("DELETE FROM receipts WHERE id = :id")
    suspend fun deleteReceipt(id: Long)

    @Transaction
    suspend fun issueReceiptAtomic(
        storeId: String,
        storeName: String,
        breakdown: CartPricingBreakdown,
        timestampMillis: Long = System.currentTimeMillis(),
        receiptUuid: String = UUID.randomUUID().toString(),
    ): ReceiptEntity {
        val currentSeq = getLastReceiptNumber(storeId) ?: 0L
        val nextSeq = currentSeq + 1L
        upsertStoreCounter(StoreCounterEntity(storeId = storeId, lastReceiptNumber = nextSeq))

        val trackingCode = "SM-${nextSeq.toString().padStart(6, '0')}"
        val summary = breakdown.lines.joinToString(separator = "\n") {
            "${it.nameFa} × ${it.quantity} — ${it.lineTotalToman}"
        }
        val qrPayload = buildString {
            append("SCANMART-IR|")
            append("UUID=$receiptUuid|")
            append("SEQ=$nextSeq|")
            append("CODE=$trackingCode|")
            append("STORE=${storeId.uppercase()}|")
            append("ITEMS=${breakdown.totalItemCount}|")
            append("TOTAL_TOMAN=${breakdown.payableTotalToman}|")
            append("VAT=${breakdown.vatToman}|")
            append("TS=$timestampMillis")
        }

        val draft = ReceiptEntity(
            receiptUuid = receiptUuid,
            sequenceNumber = nextSeq,
            trackingCode = trackingCode,
            storeId = storeId,
            storeName = storeName,
            timestampMillis = timestampMillis,
            itemCount = breakdown.totalItemCount,
            subtotalToman = breakdown.subtotalToman,
            discountToman = breakdown.discountToman,
            vatToman = breakdown.vatToman,
            totalToman = breakdown.payableTotalToman,
            itemsSummaryJson = summary,
            qrPayload = qrPayload,
        )
        val receiptId = insertReceipt(draft)
        val lineEntities = breakdown.lines.map { line ->
            ReceiptLineEntity(
                receiptId = receiptId,
                barcode = line.barcode,
                nameFa = line.nameFa,
                nameEn = line.nameEn,
                unitPriceToman = line.unitPriceToman,
                quantity = line.quantity,
                discountPercent = line.discountPercent,
                taxRatePercent = line.taxRatePercent,
                grossToman = line.grossToman,
                discountToman = line.discountToman,
                vatToman = line.vatToman,
                lineTotalToman = line.lineTotalToman,
            )
        }
        insertReceiptLines(lineEntities)
        clearCart()
        return draft.copy(id = receiptId)
    }
}
