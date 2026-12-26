package com.example.data

import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemWithProduct
import com.example.data.local.IranCatalogSeed
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProductEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.ScanMartDao
import com.example.data.local.UserPreferences
import com.example.data.model.StoreProfile
import com.example.util.AppLanguage
import com.example.util.CurrencyUnit
import com.example.util.IranFormat
import kotlinx.coroutines.flow.Flow

fun ProductEntity.displayName(language: AppLanguage): String =
    if (language == AppLanguage.FA) nameFa else nameEn

fun ProductEntity.displayBrand(language: AppLanguage): String =
    if (language == AppLanguage.FA) brandFa else brandEn

fun ProductEntity.displayUnit(language: AppLanguage): String =
    if (language == AppLanguage.FA) unitFa else unitEn

class ScanMartRepository(
    private val dao: ScanMartDao,
    private val preferencesRepository: PreferencesRepository,
) {
    val products: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val cartItems: Flow<List<CartItemWithProduct>> = dao.observeCartItems()
    val receipts: Flow<List<ReceiptEntity>> = dao.observeReceipts()
    val preferences: Flow<UserPreferences> = preferencesRepository.preferences

    suspend fun ensureSeeded() {
        if (dao.countProducts() == 0) {
            dao.insertProducts(IranCatalogSeed.initialProducts())
        }
    }

    suspend fun findProductByBarcode(rawBarcode: String): ProductEntity? {
        val cleaned = IranFormat.toLatinDigits(rawBarcode).trim()
        return dao.getProductByBarcode(cleaned)
    }

    suspend fun addCustomProduct(
        rawBarcode: String,
        name: String,
        brand: String,
        unitPriceToman: Long,
        unit: String,
        categoryId: String,
        taxRatePercent: Int = 10,
    ): ProductEntity {
        val cleanedBarcode = IranFormat.toLatinDigits(rawBarcode).filter { it.isDigit() }
        val safePrice = unitPriceToman.coerceAtLeast(1000L)
        val product = ProductEntity(
            barcode = cleanedBarcode,
            nameFa = name.trim(),
            nameEn = name.trim(),
            brandFa = brand.trim().ifEmpty { "محلی" },
            brandEn = brand.trim().ifEmpty { "Local" },
            categoryId = categoryId,
            unitFa = unit.trim().ifEmpty { "۱ عدد" },
            unitEn = unit.trim().ifEmpty { "1 pc" },
            unitPriceToman = safePrice,
            discountPercent = 0,
            taxRatePercent = taxRatePercent.coerceIn(0, 100),
            isSampleData = false,
            isCustom = true,
        )
        dao.insertProduct(product)
        return product
    }

    suspend fun addToCart(barcode: String) {
        val existing = dao.getCartItem(barcode)
        val nextQty = (existing?.quantity ?: 0) + 1
        dao.upsertCartItem(
            CartItemEntity(
                barcode = barcode,
                quantity = nextQty,
                addedAtMillis = existing?.addedAtMillis ?: System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateQuantity(barcode: String, delta: Int) {
        val existing = dao.getCartItem(barcode) ?: return
        val next = existing.quantity + delta
        if (next <= 0) {
            dao.deleteCartItem(barcode)
        } else {
            dao.upsertCartItem(existing.copy(quantity = next))
        }
    }

    suspend fun removeFromCart(barcode: String) = dao.deleteCartItem(barcode)

    suspend fun clearCart() = dao.clearCart()

    suspend fun checkout(
        items: List<CartItemWithProduct>,
        storeProfile: StoreProfile,
        language: AppLanguage,
    ): ReceiptEntity? {
        if (items.isEmpty()) return null
        val breakdown = calculateBreakdown(items, storeProfile)
        return dao.issueReceiptAtomic(
            storeId = storeProfile.id,
            storeName = storeProfile.displayFullName(language),
            breakdown = breakdown,
        )
    }

    suspend fun deleteReceipt(id: Long) = dao.deleteReceipt(id)

    suspend fun setLanguage(language: AppLanguage) = preferencesRepository.setLanguage(language)
    suspend fun setCurrency(currency: CurrencyUnit) = preferencesRepository.setCurrency(currency)
    suspend fun setPersianDigits(enabled: Boolean) =
        preferencesRepository.setUsePersianDigits(enabled)

    suspend fun setDarkMode(enabled: Boolean) = preferencesRepository.setDarkMode(enabled)
    suspend fun setStoreProfile(name: String, branch: String, language: AppLanguage) =
        preferencesRepository.setStoreProfile(name, branch, language)

    companion object {
        fun calculateBreakdown(
            items: List<CartItemWithProduct>,
            storeProfile: StoreProfile,
        ): CartPricingBreakdown = TaxCalculator.calculateCart(items, storeProfile)
    }
}
