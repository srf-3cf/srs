package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartPricingBreakdown
import com.example.data.ScanMartRepository
import com.example.data.displayName
import com.example.data.local.CartItemWithProduct
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProductEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.ScanMartDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.ProductCategory
import com.example.data.model.StoreProfile
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.BarcodeValidator
import com.example.util.CurrencyUnit
import com.example.util.IranFormat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppDestination(val route: String) {
    HOME("home"),
    SCAN("scan"),
    CART("cart"),
    RECEIPTS("receipts"),
}

sealed interface ScanResultState {
    data object Idle : ScanResultState
    data class Found(val product: ProductEntity) : ScanResultState
    data class NotFound(val barcode: String) : ScanResultState
}

data class ScanMartUiState(
    val currentTab: AppDestination = AppDestination.HOME,
    val preferences: UserPreferences = UserPreferences(),
    val products: List<ProductEntity> = emptyList(),
    val filteredProducts: List<ProductEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ProductCategory = ProductCategory.ALL,
    val cartItems: List<CartItemWithProduct> = emptyList(),
    val cartBreakdown: CartPricingBreakdown = CartPricingBreakdown(
        storeProfile = StoreProfile(),
        lines = emptyList(),
        totalItemCount = 0,
        subtotalToman = 0,
        discountToman = 0,
        vatToman = 0,
        payableTotalToman = 0,
    ),
    val receipts: List<ReceiptEntity> = emptyList(),
    val scanResult: ScanResultState = ScanResultState.Idle,
    val activeReceiptDialog: ReceiptEntity? = null,
    val showAddProductDialog: Boolean = false,
    val addProductPrefillBarcode: String = "",
    val isLoading: Boolean = true,
)

private data class LocalUiFlags(
    val currentTab: AppDestination = AppDestination.HOME,
    val searchQuery: String = "",
    val selectedCategory: ProductCategory = ProductCategory.ALL,
    val scanResult: ScanResultState = ScanResultState.Idle,
    val activeReceiptDialog: ReceiptEntity? = null,
    val showAddProductDialog: Boolean = false,
    val addProductPrefillBarcode: String = "",
)

class ScanMartViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ScanMartRepository

    private val localFlags = MutableStateFlow(LocalUiFlags())
    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        val db = ScanMartDatabase.getInstance(application)
        val prefs = PreferencesRepository(application)
        repository = ScanMartRepository(db.scanMartDao(), prefs)
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<ScanMartUiState> = combine(
        repository.preferences,
        repository.products,
        repository.cartItems,
        repository.receipts,
        localFlags,
    ) { prefs, products, cartItems, receipts, flags ->
        val query = flags.searchQuery.trim().lowercase()
        val latinQuery = IranFormat.toLatinDigits(query)
        val filtered = products.filter { product ->
            val categoryMatch = flags.selectedCategory == ProductCategory.ALL ||
                product.categoryId == flags.selectedCategory.id
            val queryMatch = query.isEmpty() ||
                product.nameFa.lowercase().contains(query) ||
                product.nameEn.lowercase().contains(query) ||
                product.brandFa.lowercase().contains(query) ||
                product.brandEn.lowercase().contains(query) ||
                product.barcode.contains(latinQuery)
            categoryMatch && queryMatch
        }
        val breakdown = ScanMartRepository.calculateBreakdown(cartItems, prefs.storeProfile)

        ScanMartUiState(
            currentTab = flags.currentTab,
            preferences = prefs,
            products = products,
            filteredProducts = filtered,
            searchQuery = flags.searchQuery,
            selectedCategory = flags.selectedCategory,
            cartItems = cartItems,
            cartBreakdown = breakdown,
            receipts = receipts,
            scanResult = flags.scanResult,
            activeReceiptDialog = flags.activeReceiptDialog,
            showAddProductDialog = flags.showAddProductDialog,
            addProductPrefillBarcode = flags.addProductPrefillBarcode,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ScanMartUiState(),
    )

    private fun strings(): AppStrings = AppStrings.forLanguage(uiState.value.preferences.language)

    fun navigateTo(destination: AppDestination) {
        localFlags.value = localFlags.value.copy(currentTab = destination)
    }

    fun updateSearchQuery(query: String) {
        localFlags.value = localFlags.value.copy(searchQuery = query)
    }

    fun selectCategory(category: ProductCategory) {
        localFlags.value = localFlags.value.copy(selectedCategory = category)
    }

    fun updateStoreProfile(name: String, branch: String) {
        val lang = uiState.value.preferences.language
        viewModelScope.launch {
            repository.setStoreProfile(name, branch, lang)
            _events.emit(strings().storeProfileSaved)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.preferences.language == AppLanguage.FA) {
            AppLanguage.EN
        } else {
            AppLanguage.FA
        }
        viewModelScope.launch { repository.setLanguage(next) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun toggleCurrency() {
        val next = if (uiState.value.preferences.currency == CurrencyUnit.TOMAN) {
            CurrencyUnit.RIAL
        } else {
            CurrencyUnit.TOMAN
        }
        viewModelScope.launch { repository.setCurrency(next) }
    }

    fun setCurrency(currency: CurrencyUnit) {
        viewModelScope.launch { repository.setCurrency(currency) }
    }

    fun setPersianDigits(enabled: Boolean) {
        viewModelScope.launch { repository.setPersianDigits(enabled) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun addToCart(product: ProductEntity) {
        viewModelScope.launch {
            repository.addToCart(product.barcode)
            val lang = uiState.value.preferences.language
            _events.emit("${product.displayName(lang)} — ${strings().addedToCart}")
        }
    }

    fun updateCartQuantity(barcode: String, delta: Int) {
        viewModelScope.launch {
            repository.updateQuantity(barcode, delta)
        }
    }

    fun removeCartItem(barcode: String) {
        viewModelScope.launch {
            repository.removeFromCart(barcode)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }

    fun lookupBarcode(rawBarcode: String) {
        val cleaned = BarcodeValidator.normalizeDigits(rawBarcode)
        if (!BarcodeValidator.isValidRetailBarcode(cleaned)) {
            viewModelScope.launch { _events.emit(strings().invalidBarcodeError) }
            return
        }
        viewModelScope.launch {
            val found = repository.findProductByBarcode(cleaned)
            localFlags.value = localFlags.value.copy(
                scanResult = if (found != null) {
                    ScanResultState.Found(found)
                } else {
                    ScanResultState.NotFound(cleaned)
                }
            )
        }
    }

    fun dismissScanResult() {
        localFlags.value = localFlags.value.copy(scanResult = ScanResultState.Idle)
    }

    fun openAddProductDialog(prefillBarcode: String = "") {
        localFlags.value = localFlags.value.copy(
            showAddProductDialog = true,
            addProductPrefillBarcode = prefillBarcode,
            scanResult = ScanResultState.Idle,
        )
    }

    fun closeAddProductDialog() {
        localFlags.value = localFlags.value.copy(showAddProductDialog = false)
    }

    fun saveCustomProduct(
        barcode: String,
        name: String,
        brand: String,
        priceToman: Long,
        unit: String,
        category: ProductCategory,
        taxRatePercent: Int,
    ) {
        viewModelScope.launch {
            val saved = repository.addCustomProduct(
                rawBarcode = barcode,
                name = name,
                brand = brand,
                unitPriceToman = priceToman,
                unit = unit,
                categoryId = category.id,
                taxRatePercent = taxRatePercent,
            )
            localFlags.value = localFlags.value.copy(
                showAddProductDialog = false,
                addProductPrefillBarcode = "",
                scanResult = ScanResultState.Found(saved),
            )
            _events.emit(strings().productSaved)
        }
    }

    fun checkout() {
        val items = uiState.value.cartItems
        val profile = uiState.value.preferences.storeProfile
        val language = uiState.value.preferences.language
        if (items.isEmpty()) return
        viewModelScope.launch {
            val receipt = repository.checkout(items, profile, language)
            if (receipt != null) {
                localFlags.value = localFlags.value.copy(activeReceiptDialog = receipt)
                _events.emit(strings().cartCheckoutSuccess)
            }
        }
    }

    fun showReceiptDialog(receipt: ReceiptEntity) {
        localFlags.value = localFlags.value.copy(activeReceiptDialog = receipt)
    }

    fun dismissReceiptDialog() {
        localFlags.value = localFlags.value.copy(activeReceiptDialog = null)
    }

    fun deleteReceipt(receipt: ReceiptEntity) {
        viewModelScope.launch {
            repository.deleteReceipt(receipt.id)
        }
    }
}
