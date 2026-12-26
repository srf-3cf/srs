package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.displayBrand
import com.example.data.displayName
import com.example.data.displayUnit
import com.example.data.local.CartItemWithProduct
import com.example.ui.ScanMartUiState
import com.example.ui.components.OriginBadge
import com.example.ui.components.SummaryLine
import com.example.util.AppStrings
import com.example.util.IranFormat

@Composable
fun CartScreen(
    uiState: ScanMartUiState,
    strings: AppStrings,
    onQuantityChange: (barcode: String, delta: Int) -> Unit,
    onRemoveItem: (barcode: String) -> Unit,
    onClearCart: () -> Unit,
    onCheckout: () -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.cartItems.isEmpty()) {
        EmptyCartView(
            strings = strings,
            onOpenScanner = onOpenScanner,
            modifier = modifier,
        )
        return
    }

    val breakdown = uiState.cartBreakdown

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = strings.cartTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${uiState.preferences.storeProfile.displayFullName(uiState.preferences.language)} • ${
                            IranFormat.formatDigits(
                                breakdown.totalItemCount.toString(),
                                uiState.preferences.usePersianDigits,
                            )
                        } ${strings.itemsCountSuffix}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onClearCart,
                    modifier = Modifier.testTag("clear_cart_button"),
                ) {
                    Text(
                        text = strings.clearCart,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        items(uiState.cartItems, key = { it.cartItem.barcode }) { entry ->
            CartItemCard(
                entry = entry,
                uiState = uiState,
                strings = strings,
                onQuantityChange = { delta -> onQuantityChange(entry.cartItem.barcode, delta) },
                onRemove = { onRemoveItem(entry.cartItem.barcode) },
            )
        }

        item(key = "summary_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SummaryLine(
                        label = strings.subtotalLabel,
                        value = IranFormat.formatPrice(
                            breakdown.subtotalToman,
                            uiState.preferences.currency,
                            uiState.preferences.language,
                            uiState.preferences.usePersianDigits,
                        ),
                    )
                    if (breakdown.discountToman > 0) {
                        SummaryLine(
                            label = strings.discountLabel,
                            value = "- ${
                                IranFormat.formatPrice(
                                    breakdown.discountToman,
                                    uiState.preferences.currency,
                                    uiState.preferences.language,
                                    uiState.preferences.usePersianDigits,
                                )
                            }",
                            valueColor = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    SummaryLine(
                        label = strings.vatRateLabel,
                        value = IranFormat.formatPrice(
                            breakdown.vatToman,
                            uiState.preferences.currency,
                            uiState.preferences.language,
                            uiState.preferences.usePersianDigits,
                        ),
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SummaryLine(
                        label = strings.payableTotalLabel,
                        value = IranFormat.formatPrice(
                            breakdown.payableTotalToman,
                            uiState.preferences.currency,
                            uiState.preferences.language,
                            uiState.preferences.usePersianDigits,
                        ),
                        emphasize = true,
                    )

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onCheckout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("checkout_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.checkoutCta,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    entry: CartItemWithProduct,
    uiState: ScanMartUiState,
    strings: AppStrings,
    onQuantityChange: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val product = entry.product
    val lineCalc = com.example.data.TaxCalculator.calculateLine(
        barcode = product.barcode,
        nameFa = product.nameFa,
        nameEn = product.nameEn,
        unitPriceToman = product.unitPriceToman,
        quantity = entry.cartItem.quantity,
        discountPercent = product.discountPercent,
        taxRatePercent = product.taxRatePercent,
    )
    val lineTotal = lineCalc.lineTotalToman

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${product.barcode}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OriginBadge(
                        barcode = product.barcode,
                        language = uiState.preferences.language,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = product.displayName(uiState.preferences.language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${product.displayBrand(uiState.preferences.language)} • ${
                            product.displayUnit(uiState.preferences.language)
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_cart_item_${product.barcode}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.remove,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onQuantityChange(-1) },
                            modifier = Modifier.testTag("dec_qty_${product.barcode}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "-",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = IranFormat.formatDigits(
                                entry.cartItem.quantity.toString(),
                                uiState.preferences.usePersianDigits,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        IconButton(
                            onClick = { onQuantityChange(1) },
                            modifier = Modifier.testTag("inc_qty_${product.barcode}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "+",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = IranFormat.formatPrice(
                            lineTotal,
                            uiState.preferences.currency,
                            uiState.preferences.language,
                            uiState.preferences.usePersianDigits,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (product.taxRatePercent == 0) {
                            strings.vatExemptLabel
                        } else {
                            "${strings.vatRateLabel} ${
                                IranFormat.formatDigits(
                                    product.taxRatePercent.toString(),
                                    uiState.preferences.usePersianDigits,
                                )
                            }% (+${
                                IranFormat.formatPriceNumberOnly(
                                    lineCalc.vatToman,
                                    uiState.preferences.currency,
                                    uiState.preferences.usePersianDigits,
                                )
                            })"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCartView(
    strings: AppStrings,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_cart)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_cart,
                contentDescription = stringResource(R.string.content_desc_empty_cart),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(28.dp)),
            )
            Text(
                text = strings.cartEmptyTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.cartEmptyDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onOpenScanner,
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_cart_scan_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.startScanningCta)
            }
        }
    }
}
