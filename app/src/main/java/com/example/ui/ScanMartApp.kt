package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AddCustomProductDialog
import com.example.ui.components.ReceiptQrDialog
import com.example.ui.screens.CartScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReceiptsSettingsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.ScanMartTheme
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.IranFormat

private data class NavTabItem(
    val destination: AppDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String,
    val badgeCount: Int = 0,
    val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanMartApp(viewModel: ScanMartViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = uiState.preferences.language
    val strings = remember(language) { AppStrings.forLanguage(language) }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (uiState.currentTab != AppDestination.HOME) {
        BackHandler {
            viewModel.navigateTo(AppDestination.HOME)
        }
    }

    val navItems = remember(strings, uiState.cartBreakdown.totalItemCount) {
        listOf(
            NavTabItem(
                destination = AppDestination.HOME,
                selectedIcon = Icons.Rounded.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                label = strings.navHome,
                testTag = "nav_home",
            ),
            NavTabItem(
                destination = AppDestination.SCAN,
                selectedIcon = Icons.Rounded.QrCodeScanner,
                unselectedIcon = Icons.Outlined.QrCodeScanner,
                label = strings.navScan,
                testTag = "nav_scan",
            ),
            NavTabItem(
                destination = AppDestination.CART,
                selectedIcon = Icons.Rounded.ShoppingCart,
                unselectedIcon = Icons.Outlined.ShoppingCart,
                label = strings.navCart,
                badgeCount = uiState.cartBreakdown.totalItemCount,
                testTag = "nav_cart",
            ),
            NavTabItem(
                destination = AppDestination.RECEIPTS,
                selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
                unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
                label = strings.navReceipts,
                testTag = "nav_receipts",
            ),
        )
    }

    ScanMartTheme(darkTheme = uiState.preferences.darkMode) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCodeScanner,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = strings.appTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = strings.appSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            },
                            actions = {
                                Surface(
                                    onClick = { viewModel.toggleCurrency() },
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_currency_toggle"),
                                ) {
                                    Text(
                                        text = IranFormat.currencyLabel(
                                            uiState.preferences.currency,
                                            language,
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                Spacer(Modifier.size(6.dp))
                                Surface(
                                    onClick = { viewModel.toggleLanguage() },
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_language_toggle"),
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.FA) "EN" else "FA",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            },
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.currentTab == item.destination
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(item.destination) },
                                        modifier = Modifier.testTag(item.testTag),
                                        icon = {
                                            NavIconWithBadge(
                                                item = item,
                                                selected = selected,
                                                usePersianDigits = uiState.preferences.usePersianDigits,
                                            )
                                        },
                                        label = { Text(item.label, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.currentTab == item.destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(item.destination) },
                                        modifier = Modifier.testTag(item.testTag),
                                        icon = {
                                            NavIconWithBadge(
                                                item = item,
                                                selected = selected,
                                                usePersianDigits = uiState.preferences.usePersianDigits,
                                            )
                                        },
                                        label = { Text(item.label, maxLines = 1) },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Crossfade(
                                targetState = uiState.currentTab,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 720.dp),
                                label = "tab_crossfade",
                            ) { tab ->
                                when (tab) {
                                    AppDestination.HOME -> HomeScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectCategory = viewModel::selectCategory,
                                        onAddToCart = viewModel::addToCart,
                                        onOpenScanner = { viewModel.navigateTo(AppDestination.SCAN) },
                                    )

                                    AppDestination.SCAN -> ScannerScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onLookupBarcode = viewModel::lookupBarcode,
                                        onDismissScanResult = viewModel::dismissScanResult,
                                        onAddToCart = viewModel::addToCart,
                                        onRegisterNewProduct = viewModel::openAddProductDialog,
                                    )

                                    AppDestination.CART -> CartScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onQuantityChange = viewModel::updateCartQuantity,
                                        onRemoveItem = viewModel::removeCartItem,
                                        onClearCart = viewModel::clearCart,
                                        onCheckout = viewModel::checkout,
                                        onOpenScanner = { viewModel.navigateTo(AppDestination.SCAN) },
                                    )

                                    AppDestination.RECEIPTS -> ReceiptsSettingsScreen(
                                        uiState = uiState,
                                        strings = strings,
                                        onShowReceiptQr = viewModel::showReceiptDialog,
                                        onDeleteReceipt = viewModel::deleteReceipt,
                                        onSaveStoreProfile = viewModel::updateStoreProfile,
                                        onSetLanguage = viewModel::setLanguage,
                                        onSetCurrency = viewModel::setCurrency,
                                        onSetPersianDigits = viewModel::setPersianDigits,
                                        onSetDarkMode = viewModel::setDarkMode,
                                        onOpenAddProduct = { viewModel.openAddProductDialog("") },
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.activeReceiptDialog?.let { receipt ->
                    ReceiptQrDialog(
                        receipt = receipt,
                        preferences = uiState.preferences,
                        strings = strings,
                        onDismiss = viewModel::dismissReceiptDialog,
                    )
                }

                if (uiState.showAddProductDialog) {
                    AddCustomProductDialog(
                        prefillBarcode = uiState.addProductPrefillBarcode,
                        language = language,
                        strings = strings,
                        onDismiss = viewModel::closeAddProductDialog,
                        onSave = viewModel::saveCustomProduct,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    item: NavTabItem,
    selected: Boolean,
    usePersianDigits: Boolean,
) {
    val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ) {
                    Text(
                        text = IranFormat.formatDigits(
                            item.badgeCount.toString(),
                            usePersianDigits,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = item.label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = item.label)
    }
}
