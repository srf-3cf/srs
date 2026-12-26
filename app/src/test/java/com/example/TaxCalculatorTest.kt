package com.example

import com.example.data.TaxCalculator
import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemWithProduct
import com.example.data.local.ProductEntity
import com.example.data.model.StoreProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class TaxCalculatorTest {

    @Test
    fun `discount is applied strictly before VAT per line item`() {
        // 100,000 Toman item with 20% discount and 10% VAT:
        // Gross = 100,000; Discount = 20,000; Taxable = 80,000; VAT = 8,000; Total = 88,000
        // (If VAT were applied before discount, VAT would wrongly be 10,000)
        val line = TaxCalculator.calculateLine(
            barcode = "6260290012310",
            nameFa = "کالای تست",
            nameEn = "Test Item",
            unitPriceToman = 100_000L,
            quantity = 1,
            discountPercent = 20,
            taxRatePercent = 10,
        )
        assertEquals(100_000L, line.grossToman)
        assertEquals(20_000L, line.discountToman)
        assertEquals(80_000L, line.taxableBaseToman)
        assertEquals(8_000L, line.vatToman)
        assertEquals(88_000L, line.lineTotalToman)
    }

    @Test
    fun `mixed exempt and taxable cart computes integer VAT per line with zero rounding drift`() {
        val exemptMilk = ProductEntity(
            barcode = "6260152011024",
            nameFa = "شیر (نمونه)",
            nameEn = "Milk (Sample)",
            brandFa = "نمونه",
            brandEn = "Sample",
            categoryId = "dairy",
            unitFa = "۱ لیتر",
            unitEn = "1 L",
            unitPriceToman = 48_000L,
            discountPercent = 0,
            taxRatePercent = 0,
            isSampleData = true,
        )
        val taxablePasta = ProductEntity(
            barcode = "6260290012310",
            nameFa = "ماکارونی (نمونه)",
            nameEn = "Pasta (Sample)",
            brandFa = "نمونه",
            brandEn = "Sample",
            categoryId = "staples",
            unitFa = "۵۰۰ گرم",
            unitEn = "500 g",
            unitPriceToman = 36_005L, // odd value to exercise half-up integer rounding
            discountPercent = 10,
            taxRatePercent = 10,
            isSampleData = true,
        )

        val breakdown = TaxCalculator.calculateCart(
            items = listOf(
                CartItemWithProduct(CartItemEntity(exemptMilk.barcode, quantity = 2), exemptMilk),
                CartItemWithProduct(CartItemEntity(taxablePasta.barcode, quantity = 1), taxablePasta),
            ),
            storeProfile = StoreProfile(),
        )

        // Milk: 2 * 48,000 = 96,000, VAT = 0, LineTotal = 96,000
        // Pasta: 36,005; Discount 10% = roundHalfUp(360,050 / 100) = 3,601;
        // Taxable = 32,404; VAT 10% = roundHalfUp(324,040 / 100) = 3,240; LineTotal = 35,644
        assertEquals(3, breakdown.totalItemCount)
        assertEquals(132_005L, breakdown.subtotalToman)
        assertEquals(3_601L, breakdown.discountToman)
        assertEquals(3_240L, breakdown.vatToman)
        assertEquals(131_644L, breakdown.payableTotalToman)

        // Invariant: cart total == exact sum of line totals
        assertEquals(breakdown.payableTotalToman, breakdown.lines.sumOf { it.lineTotalToman })
    }
}
