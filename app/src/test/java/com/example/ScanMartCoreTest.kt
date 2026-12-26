package com.example

import com.example.data.ScanMartRepository
import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemWithProduct
import com.example.data.local.IranCatalogSeed
import com.example.data.local.ReceiptEntity
import com.example.data.local.UserPreferences
import com.example.data.model.StoreProfile
import com.example.ui.components.buildReceiptExportText
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.CurrencyUnit
import com.example.util.IranFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanMartCoreTest {
    @Test
    fun `persian digits and currency formatting work for Toman and Rial`() {
        assertEquals(
            "۴۸,۰۰۰ تومان",
            IranFormat.formatPrice(48000L, CurrencyUnit.TOMAN, AppLanguage.FA, usePersianDigits = true),
        )
        assertEquals(
            "480,000 Rial",
            IranFormat.formatPrice(48000L, CurrencyUnit.RIAL, AppLanguage.EN, usePersianDigits = false),
        )
    }

    @Test
    fun `gregorian to jalali conversion matches expected Shamsi date`() {
        val (jy, jm, jd) = IranFormat.gregorianToJalali(2026, 12, 25)
        assertEquals(1405, jy)
        assertEquals(10, jm)
        assertEquals(4, jd)
    }

    @Test
    fun `barcode origin detects Iran 626 and foreign prefixes`() {
        val ir = IranFormat.detectBarcodeOrigin("6260152011028")
        assertTrue(ir.isIranian)
        assertEquals("626", ir.prefix)

        val tr = IranFormat.detectBarcodeOrigin("8690504012345")
        assertFalse(tr.isIranian)
        assertEquals("Turkey", tr.countryEn)
    }

    @Test
    fun `seed catalog products are explicitly marked as sample data with zero invented discount`() {
        val seeded = IranCatalogSeed.initialProducts()
        assertTrue(seeded.isNotEmpty())
        assertTrue(seeded.all { it.isSampleData })
        assertTrue(seeded.all { it.discountPercent == 0 })
    }

    @Test
    fun `cart breakdown uses single store profile with zero invented club discount`() {
        val milk = IranCatalogSeed.initialProducts().first()
        val items = listOf(
            CartItemWithProduct(
                cartItem = CartItemEntity(barcode = milk.barcode, quantity = 2),
                product = milk,
            )
        )
        val breakdown = ScanMartRepository.calculateBreakdown(items, StoreProfile())
        assertEquals(2, breakdown.totalItemCount)
        assertEquals(96000L, breakdown.subtotalToman)
        assertEquals(0L, breakdown.discountToman)
        assertEquals(0L, breakdown.vatToman)
        assertEquals(96000L, breakdown.payableTotalToman)
    }

    @Test
    fun `exported receipt text includes non-official sample invoice notice`() {
        val notice = "Sample receipt — this is not an official invoice."
        val receipt = ReceiptEntity(
            id = 1L,
            receiptUuid = "test-uuid",
            sequenceNumber = 1L,
            trackingCode = "SM-000001",
            storeId = "local_sample_store",
            storeName = "Sample Store",
            timestampMillis = 1_700_000_000_000L,
            itemCount = 1,
            subtotalToman = 48000L,
            discountToman = 0L,
            vatToman = 0L,
            totalToman = 48000L,
            itemsSummaryJson = "Milk × 1 — 48000",
            qrPayload = "SCANMART-IR|UUID=test-uuid|SEQ=1",
        )
        val exported = buildReceiptExportText(
            receipt = receipt,
            preferences = UserPreferences(language = AppLanguage.EN, usePersianDigits = false),
            strings = AppStrings.forLanguage(AppLanguage.EN),
            sampleNotice = notice,
        )
        assertTrue(exported.startsWith(notice))
        assertTrue(exported.endsWith(notice))
        assertTrue(exported.contains("SM-000001"))
    }
}
