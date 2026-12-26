package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.TaxCalculator
import com.example.data.local.CartItemEntity
import com.example.data.local.IranCatalogSeed
import com.example.data.local.ScanMartDao
import com.example.data.local.ScanMartDatabase
import com.example.data.model.StoreProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReceiptSequenceTest {

    private lateinit var db: ScanMartDatabase
    private lateinit var dao: ScanMartDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ScanMartDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.scanMartDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `atomic checkout issues gap-free sequential receipt numbers per store with unique UUIDs`() = runTest {
        val products = IranCatalogSeed.initialProducts()
        dao.insertProducts(products)
        val milk = products[0]
        val pasta = products[6]

        val storeA = StoreProfile(id = "store_a", nameFa = "فروشگاه الف", nameEn = "Store A")
        val storeB = StoreProfile(id = "store_b", nameFa = "فروشگاه ب", nameEn = "Store B")

        // Checkout #1 for Store A
        dao.upsertCartItem(CartItemEntity(milk.barcode, quantity = 1))
        dao.upsertCartItem(CartItemEntity(pasta.barcode, quantity = 2))
        val cart1 = dao.observeCartItems().first()
        val receipt1 = dao.issueReceiptAtomic(
            storeId = storeA.id,
            storeName = storeA.nameEn,
            breakdown = TaxCalculator.calculateCart(cart1, storeA),
            timestampMillis = 1_700_000_000_000L,
        )

        // Checkout #2 for Store A at exact same timestamp to prove no timestamp collision
        dao.upsertCartItem(CartItemEntity(pasta.barcode, quantity = 1))
        val cart2 = dao.observeCartItems().first()
        val receipt2 = dao.issueReceiptAtomic(
            storeId = storeA.id,
            storeName = storeA.nameEn,
            breakdown = TaxCalculator.calculateCart(cart2, storeA),
            timestampMillis = 1_700_000_000_000L,
        )

        // Checkout #1 for Store B starts its own independent sequence at 1
        dao.upsertCartItem(CartItemEntity(milk.barcode, quantity = 1))
        val cart3 = dao.observeCartItems().first()
        val receiptB1 = dao.issueReceiptAtomic(
            storeId = storeB.id,
            storeName = storeB.nameEn,
            breakdown = TaxCalculator.calculateCart(cart3, storeB),
            timestampMillis = 1_700_000_000_000L,
        )

        assertEquals(1L, receipt1.sequenceNumber)
        assertEquals("SM-000001", receipt1.trackingCode)
        assertEquals(2L, receipt2.sequenceNumber)
        assertEquals("SM-000002", receipt2.trackingCode)
        assertEquals(1L, receiptB1.sequenceNumber)
        assertEquals("SM-000001", receiptB1.trackingCode)

        assertNotEquals(receipt1.receiptUuid, receipt2.receiptUuid)
        assertNotEquals(receipt1.receiptUuid, receiptB1.receiptUuid)
        assertTrue(receipt1.qrPayload.contains("UUID=${receipt1.receiptUuid}"))
        assertTrue(receipt2.qrPayload.contains("SEQ=2"))

        // Cart must be empty after atomic checkout
        assertTrue(dao.observeCartItems().first().isEmpty())

        // Receipt total must equal sum of persisted receipt_lines
        val lines1 = dao.getReceiptLines(receipt1.id)
        assertEquals(2, lines1.size)
        assertEquals(receipt1.totalToman, lines1.sumOf { it.lineTotalToman })
    }
}
