package com.example

import com.example.data.local.IranCatalogSeed
import com.example.util.BarcodeValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {
    @Test
    fun `every seeded barcode in IranCatalogSeed passes EAN-13 check digit validation`() {
        val products = IranCatalogSeed.initialProducts()
        assertEquals(20, products.size)
        products.forEach { product ->
            assertTrue(
                "Invalid EAN-13 check digit for ${product.nameEn}: ${product.barcode}",
                BarcodeValidator.isValidEan13(product.barcode),
            )
            assertTrue(product.isSampleData)
        }
    }

    @Test
    fun `validator rejects mutated check digits and accepts Persian numeral input`() {
        assertTrue(BarcodeValidator.isValidEan13("6260152011024"))
        assertTrue(BarcodeValidator.isValidEan13("۶۲۶۰۱۵۲۰۱۱۰۲۴"))
        assertFalse(BarcodeValidator.isValidEan13("6260152011028"))
        assertFalse(BarcodeValidator.isValidRetailBarcode("12345678"))
        assertTrue(BarcodeValidator.isValidEan8("96385074"))
    }
}
