package com.example

import com.example.data.local.IranCatalogSeed
import com.example.util.BarcodeValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidatorTest {
    @Test
    fun `every seeded barcode starts with GS1 internal-use 200-299 range and passes EAN-13 check digit`() {
        val products = IranCatalogSeed.initialProducts()
        assertEquals(20, products.size)
        products.forEach { product ->
            assertTrue(
                "Invalid EAN-13 check digit for ${product.nameEn}: ${product.barcode}",
                BarcodeValidator.isValidEan13(product.barcode),
            )
            val prefix = product.barcode.take(3).toIntOrNull() ?: -1
            assertTrue(
                "Seeded barcode ${product.barcode} must be in GS1 internal-use range 200-299",
                prefix in 200..299,
            )
            assertTrue(product.isSampleData)
        }
    }

    @Test
    fun `validator rejects mutated check digits and accepts Persian numeral input`() {
        assertTrue(BarcodeValidator.isValidEan13("2000001000014"))
        assertTrue(BarcodeValidator.isValidEan13("۲۰۰۰۰۰۱۰۰۰۰۱۴"))
        assertFalse(BarcodeValidator.isValidEan13("2000001000019"))
        assertFalse(BarcodeValidator.isValidRetailBarcode("12345678"))
        assertTrue(BarcodeValidator.isValidEan8("96385074"))
    }
}
