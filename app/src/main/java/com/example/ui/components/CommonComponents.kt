package com.example.ui.components

import android.content.Intent
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.displayBrand
import com.example.data.displayName
import com.example.data.displayUnit
import com.example.data.local.ProductEntity
import com.example.data.local.ReceiptEntity
import com.example.data.local.UserPreferences
import com.example.data.model.ProductCategory
import com.example.data.model.StoreProfile
import com.example.scanner.QrCodeGenerator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.BarcodeValidator
import com.example.util.IranFormat
import java.util.Locale

@Composable
fun localizedStringResource(@StringRes id: Int, language: AppLanguage): String {
    val context = LocalContext.current
    return remember(id, language, context) {
        val config = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language.code))
        }
        context.createConfigurationContext(config).getString(id)
    }
}

@Composable
fun SampleReceiptNoticeBanner(
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val notice = localizedStringResource(R.string.receipt_sample_notice, language)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("receipt_sample_notice_banner"),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = notice,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

fun buildReceiptExportText(
    receipt: ReceiptEntity,
    preferences: UserPreferences,
    strings: AppStrings,
    sampleNotice: String,
): String = buildString {
    appendLine(sampleNotice)
    appendLine("--------------------------------")
    appendLine("${strings.receiptModalTitle} — ${receipt.storeName}")
    appendLine("${strings.trackingCodeLabel}: ${receipt.trackingCode}")
    appendLine(
        IranFormat.formatDateTime(
            receipt.timestampMillis,
            preferences.language,
            preferences.usePersianDigits,
        )
    )
    if (receipt.itemsSummaryJson.isNotBlank()) {
        appendLine()
        appendLine(receipt.itemsSummaryJson)
    }
    appendLine()
    appendLine(
        "${strings.subtotalLabel}: ${
            IranFormat.formatPrice(
                receipt.subtotalToman,
                preferences.currency,
                preferences.language,
                preferences.usePersianDigits,
            )
        }"
    )
    if (receipt.discountToman > 0) {
        appendLine(
            "${strings.discountLabel}: -${
                IranFormat.formatPrice(
                    receipt.discountToman,
                    preferences.currency,
                    preferences.language,
                    preferences.usePersianDigits,
                )
            }"
        )
    }
    appendLine(
        "${strings.vatRateLabel}: ${
            IranFormat.formatPrice(
                receipt.vatToman,
                preferences.currency,
                preferences.language,
                preferences.usePersianDigits,
            )
        }"
    )
    appendLine(
        "${strings.payableTotalLabel}: ${
            IranFormat.formatPrice(
                receipt.totalToman,
                preferences.currency,
                preferences.language,
                preferences.usePersianDigits,
            )
        }"
    )
    appendLine("QR: ${receipt.qrPayload}")
    appendLine("--------------------------------")
    append(sampleNotice)
}

@Composable
fun OriginBadge(
    barcode: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val origin = remember(barcode) { IranFormat.detectBarcodeOrigin(barcode) }
    val bgColor = if (origin.isIranian) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (origin.isIranian) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (origin.isIranian) Icons.Rounded.Verified else Icons.Rounded.Public,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (language == AppLanguage.FA) origin.countryFa else origin.countryEn,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ActiveStoreHeaderCard(
    storeProfile: StoreProfile,
    language: AppLanguage,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.activeStoreLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = storeProfile.displayFullName(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = strings.sampleCatalogBannerTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            Text(
                text = strings.sampleCatalogBannerDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ProductCatalogCard(
    product: ProductEntity,
    preferences: UserPreferences,
    strings: AppStrings,
    onAddToCart: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = remember(product.categoryId) { ProductCategory.fromId(product.categoryId) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.barcode}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = category.label(preferences.language),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = product.displayBrand(preferences.language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (product.isSampleData) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = strings.sampleItemBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            OriginBadge(barcode = product.barcode, language = preferences.language)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = product.displayName(preferences.language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = product.displayUnit(preferences.language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Text(
                            text = IranFormat.formatDigits(
                                product.barcode,
                                preferences.usePersianDigits,
                            ),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = IranFormat.formatPrice(
                            product.unitPriceToman,
                            preferences.currency,
                            preferences.language,
                            preferences.usePersianDigits,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (product.taxRatePercent == 0) {
                            strings.vatExemptLabel
                        } else {
                            "${strings.vatRateLabel}: ${
                                IranFormat.formatDigits(
                                    product.taxRatePercent.toString(),
                                    preferences.usePersianDigits,
                                )
                            }%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onAddToCart,
                    modifier = Modifier.testTag("add_to_cart_${product.barcode}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.addToCart,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun ProductDetailsSummary(
    product: ProductEntity,
    preferences: UserPreferences,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryLine(
                label = strings.activeStoreLabel,
                value = preferences.storeProfile.displayFullName(preferences.language),
            )
            SummaryLine(
                label = strings.barcodeLabel,
                value = IranFormat.formatDigits(product.barcode, preferences.usePersianDigits),
            )
            SummaryLine(
                label = strings.vatRateLabel,
                value = if (product.taxRatePercent == 0) {
                    strings.vatExemptLabel
                } else {
                    "${
                        IranFormat.formatDigits(
                            product.taxRatePercent.toString(),
                            preferences.usePersianDigits,
                        )
                    }%"
                },
            )
            SummaryLine(
                label = strings.payableTotalLabel,
                value = IranFormat.formatPrice(
                    product.unitPriceToman,
                    preferences.currency,
                    preferences.language,
                    preferences.usePersianDigits,
                ),
                emphasize = true,
            )
        }
    }
}

@Composable
fun ReceiptQrDialog(
    receipt: ReceiptEntity,
    preferences: UserPreferences,
    strings: AppStrings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sampleNotice = localizedStringResource(R.string.receipt_sample_notice, preferences.language)
    val exportLabel = localizedStringResource(R.string.receipt_export_button, preferences.language)
    val qrBitmap = remember(receipt.qrPayload) {
        QrCodeGenerator.generateQrBitmap(receipt.qrPayload, 520)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.receiptModalTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_receipt_dialog_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                SampleReceiptNoticeBanner(language = preferences.language)

                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${strings.receiptPaidBadge} • ${receipt.storeName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = stringResource(R.string.content_desc_exit_qr),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(210.dp)
                                .padding(12.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.receiptGateHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.trackingCodeLabel}: ${receipt.trackingCode}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = IranFormat.formatDateTime(
                        receipt.timestampMillis,
                        preferences.language,
                        preferences.usePersianDigits,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))

                SummaryLine(
                    label = strings.subtotalLabel,
                    value = IranFormat.formatPrice(
                        receipt.subtotalToman,
                        preferences.currency,
                        preferences.language,
                        preferences.usePersianDigits,
                    ),
                )
                if (receipt.discountToman > 0) {
                    SummaryLine(
                        label = strings.discountLabel,
                        value = "- ${
                            IranFormat.formatPrice(
                                receipt.discountToman,
                                preferences.currency,
                                preferences.language,
                                preferences.usePersianDigits,
                            )
                        }",
                        valueColor = MaterialTheme.colorScheme.tertiary,
                    )
                }
                SummaryLine(
                    label = strings.vatRateLabel,
                    value = IranFormat.formatPrice(
                        receipt.vatToman,
                        preferences.currency,
                        preferences.language,
                        preferences.usePersianDigits,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                SummaryLine(
                    label = strings.payableTotalLabel,
                    value = IranFormat.formatPrice(
                        receipt.totalToman,
                        preferences.currency,
                        preferences.language,
                        preferences.usePersianDigits,
                    ),
                    emphasize = true,
                )

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val exportText = buildReceiptExportText(
                                receipt = receipt,
                                preferences = preferences,
                                strings = strings,
                                sampleNotice = sampleNotice,
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, receipt.trackingCode)
                                putExtra(Intent.EXTRA_TEXT, exportText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, exportLabel))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_receipt_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(exportLabel, maxLines = 1)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_done_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(strings.close)
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    emphasize: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasize) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            color = if (emphasize) MaterialTheme.colorScheme.primary else valueColor,
        )
    }
}

@Composable
fun AddCustomProductDialog(
    prefillBarcode: String,
    language: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        barcode: String,
        name: String,
        brand: String,
        priceToman: Long,
        unit: String,
        category: ProductCategory,
        taxRatePercent: Int,
    ) -> Unit,
) {
    var barcode by remember(prefillBarcode) { mutableStateOf(prefillBarcode.ifEmpty { "626" }) }
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProductCategory.STAPLES) }
    var selectedTaxRate by remember { mutableStateOf(10) }

    val cleanedBarcode = BarcodeValidator.normalizeDigits(barcode)
    val isBarcodeValid = BarcodeValidator.isValidRetailBarcode(cleanedBarcode)
    val priceToman = IranFormat.toLatinDigits(priceText).filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isValid = isBarcodeValid && name.isNotBlank() && priceToman > 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.addProductTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(strings.addProductBarcode) },
                    isError = cleanedBarcode.length >= 8 && !isBarcodeValid,
                    supportingText = if (cleanedBarcode.length >= 8 && !isBarcodeValid) {
                        { Text(strings.invalidBarcodeError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_product_barcode_input"),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.addProductNameFa) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_product_name_input"),
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(strings.addProductBrand) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(strings.addProductPrice) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_product_price_input"),
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(strings.addProductUnit) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = strings.addProductCategory,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ProductCategory.entries.filter { it != ProductCategory.ALL }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label(language)) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTaxRate == 10,
                        onClick = { selectedTaxRate = 10 },
                        label = { Text("${strings.vatRateLabel} (10%)") },
                    )
                    FilterChip(
                        selected = selectedTaxRate == 0,
                        onClick = { selectedTaxRate = 0 },
                        label = { Text(strings.vatExemptLabel) },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                cleanedBarcode,
                                name,
                                brand,
                                priceToman,
                                unit,
                                selectedCategory,
                                selectedTaxRate,
                            )
                        },
                        enabled = isValid,
                        modifier = Modifier.testTag("save_custom_product_button"),
                    ) {
                        Text(strings.saveProduct)
                    }
                }
            }
        }
    }
}
