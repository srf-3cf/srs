package com.example.data

import com.example.data.local.CartItemWithProduct
import com.example.data.model.StoreProfile

data class LineItemTaxCalculation(
    val barcode: String,
    val nameFa: String,
    val nameEn: String,
    val unitPriceToman: Long,
    val quantity: Int,
    val discountPercent: Int,
    val taxRatePercent: Int,
    val grossToman: Long,
    val discountToman: Long,
    val taxableBaseToman: Long,
    val vatToman: Long,
    val lineTotalToman: Long,
)

data class CartPricingBreakdown(
    val storeProfile: StoreProfile,
    val lines: List<LineItemTaxCalculation>,
    val totalItemCount: Int,
    val subtotalToman: Long,
    val discountToman: Long,
    val vatToman: Long,
    val payableTotalToman: Long,
)

/**
 * Pure integer monetary and VAT calculator (in Toman).
 * Order of operations per line item is explicit and deterministic:
 *   1. gross = unitPrice * quantity
 *   2. discount = roundHalfUp(gross * discountPercent / 100)
 *   3. taxableBase = gross - discount  (discount applied BEFORE VAT)
 *   4. vat = roundHalfUp(taxableBase * taxRatePercent / 100)
 *   5. lineTotal = taxableBase + vat
 */
object TaxCalculator {

    fun roundHalfUpPercent(amount: Long, percent: Int): Long {
        if (amount <= 0L || percent <= 0) return 0L
        val numerator = amount * percent.toLong()
        return (numerator + 50L) / 100L
    }

    fun calculateLine(
        barcode: String,
        nameFa: String,
        nameEn: String,
        unitPriceToman: Long,
        quantity: Int,
        discountPercent: Int,
        taxRatePercent: Int,
    ): LineItemTaxCalculation {
        val safePrice = unitPriceToman.coerceAtLeast(0L)
        val safeQty = quantity.coerceAtLeast(0)
        val safeDiscountPct = discountPercent.coerceIn(0, 100)
        val safeTaxPct = taxRatePercent.coerceIn(0, 100)

        val gross = safePrice * safeQty.toLong()
        val discount = roundHalfUpPercent(gross, safeDiscountPct)
        val taxableBase = (gross - discount).coerceAtLeast(0L)
        val vat = roundHalfUpPercent(taxableBase, safeTaxPct)
        val lineTotal = taxableBase + vat

        return LineItemTaxCalculation(
            barcode = barcode,
            nameFa = nameFa,
            nameEn = nameEn,
            unitPriceToman = safePrice,
            quantity = safeQty,
            discountPercent = safeDiscountPct,
            taxRatePercent = safeTaxPct,
            grossToman = gross,
            discountToman = discount,
            taxableBaseToman = taxableBase,
            vatToman = vat,
            lineTotalToman = lineTotal,
        )
    }

    fun calculateCart(
        items: List<CartItemWithProduct>,
        storeProfile: StoreProfile,
    ): CartPricingBreakdown {
        val lines = items.map { entry ->
            calculateLine(
                barcode = entry.product.barcode,
                nameFa = entry.product.nameFa,
                nameEn = entry.product.nameEn,
                unitPriceToman = entry.product.unitPriceToman,
                quantity = entry.cartItem.quantity,
                discountPercent = entry.product.discountPercent,
                taxRatePercent = entry.product.taxRatePercent,
            )
        }
        return CartPricingBreakdown(
            storeProfile = storeProfile,
            lines = lines,
            totalItemCount = lines.sumOf { it.quantity },
            subtotalToman = lines.sumOf { it.grossToman },
            discountToman = lines.sumOf { it.discountToman },
            vatToman = lines.sumOf { it.vatToman },
            payableTotalToman = lines.sumOf { it.lineTotalToman },
        )
    }
}
