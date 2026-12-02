package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MovementType
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.data.model.Product
import com.example.data.model.StoreSettings
import kotlin.math.roundToLong

private val defaultCategories = listOf(
    "عمومی",
    "پوشاک",
    "دیجیتال",
    "لوازم خانگی",
    "خوراکی",
    "آرایشی و بهداشتی",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorSheet(
    editingProduct: Product?,
    prefillBarcode: String?,
    scannedBarcodeOverride: String?,
    settings: StoreSettings,
    isSaving: Boolean,
    onRequestScanBarcode: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: String,
        priceInput: String,
        isUsdInput: Boolean,
        barcode: String,
        stockQuantity: Long,
        minStockThreshold: Long,
        stockAlertEnabled: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingProduct) { mutableStateOf(editingProduct?.name ?: "") }
    var category by remember(editingProduct) { mutableStateOf(editingProduct?.category ?: "عمومی") }
    var isUsdInput by remember(editingProduct) { mutableStateOf(false) }
    var barcode by remember(editingProduct, prefillBarcode) {
        mutableStateOf(editingProduct?.barcode ?: prefillBarcode.orEmpty())
    }
    var stockQtyText by remember(editingProduct) {
        mutableStateOf((editingProduct?.stockQuantity ?: 0L).toString())
    }
    var stockAlertEnabled by remember(editingProduct) {
        mutableStateOf(editingProduct?.stockAlertEnabled ?: true)
    }
    var minThresholdText by remember(editingProduct) {
        mutableStateOf((editingProduct?.minStockThreshold ?: 3L).toString())
    }

    LaunchedEffect(scannedBarcodeOverride) {
        if (!scannedBarcodeOverride.isNullOrBlank()) {
            barcode = scannedBarcodeOverride
        }
    }

    val initialLiveRial = remember(editingProduct, settings) {
        editingProduct?.let {
            PricingCalculator.computeRialPrice(
                usdValue = it.usdValue,
                currentUsdRateRial = settings.currentUsdRateRial,
                roundingStepRial = 1L,
            ).toString()
        } ?: ""
    }
    var priceInput by remember(editingProduct) { mutableStateOf(initialLiveRial) }

    val parsedNumber = remember(priceInput) {
        PricingCalculator.normalizeDigits(priceInput)
            .replace(",", "")
            .replace("_", "")
            .trim()
            .toDoubleOrNull()
    }

    val parsedStock = remember(stockQtyText) {
        PricingCalculator.normalizeDigits(stockQtyText)
            .replace(",", "")
            .trim()
            .toLongOrNull()
            ?.coerceIn(0L, 10_000_000L) ?: 0L
    }

    val parsedThreshold = remember(minThresholdText) {
        PricingCalculator.normalizeDigits(minThresholdText)
            .replace(",", "")
            .trim()
            .toLongOrNull()
            ?.coerceIn(0L, 10_000_000L) ?: 0L
    }

    val previewUsd = remember(parsedNumber, isUsdInput, settings.currentUsdRateRial) {
        if (parsedNumber == null || parsedNumber <= 0.0) 0.0
        else if (isUsdInput) parsedNumber
        else PricingCalculator.computeUsdFromRial(parsedNumber.roundToLong(), settings.currentUsdRateRial)
    }

    val previewRial = remember(previewUsd, settings.currentUsdRateRial, settings.roundingStepRial) {
        PricingCalculator.computeRialPrice(
            usdValue = previewUsd,
            currentUsdRateRial = settings.currentUsdRateRial,
            roundingStepRial = settings.roundingStepRial,
        )
    }

    val previewThreePercentRial = remember(previewUsd, settings.currentUsdRateRial, settings.roundingStepRial) {
        val bumpedRate = PricingCalculator.applyPercentToRate(settings.currentUsdRateRial, 3.0)
        PricingCalculator.computeRialPrice(
            usdValue = previewUsd,
            currentUsdRateRial = bumpedRate,
            roundingStepRial = settings.roundingStepRial,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingProduct == null) "افزودن محصول جدید" else "ویرایش محصول",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    val codeDisplay = editingProduct?.code ?: settings.nextProductCode
                    Text(
                        text = "کد ${PersianFormat.formatCode(codeDisplay)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("نام محصول") },
                placeholder = { Text("مثلاً: کفش ورزشی نایک") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input"),
            )

            // Barcode field + camera scanner button
            OutlinedTextField(
                value = barcode,
                onValueChange = { barcode = it.take(64) },
                label = { Text("بارکد محصول (اختیاری)") },
                placeholder = { Text("اسکن با دوربین یا ورود دستی") },
                trailingIcon = {
                    IconButton(
                        onClick = onRequestScanBarcode,
                        modifier = Modifier.testTag("scan_editor_barcode_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "اسکن بارکد با دوربین",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_barcode_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "دسته‌بندی",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    defaultCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("یا عنوان دسته دلخواه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ورود قیمت بر اساس",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("price_mode_toggle"),
                ) {
                    SegmentedButton(
                        selected = !isUsdInput,
                        onClick = { isUsdInput = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) {
                        Text("ریال ایران")
                    }
                    SegmentedButton(
                        selected = isUsdInput,
                        onClick = { isUsdInput = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) {
                        Text("دلار آمریکا ($)")
                    }
                }
            }

            OutlinedTextField(
                value = priceInput,
                onValueChange = { priceInput = it },
                label = {
                    Text(
                        if (isUsdInput) "قیمت به دلار (مثلاً 10.5)"
                        else "قیمت امروز به ریال (مثلاً 1000000)"
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isUsdInput) KeyboardType.Decimal else KeyboardType.Number
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_price_input"),
            )

            // Inventory & Out-of-Stock Alert Settings
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Inventory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "موجودی انبار و هشدار اتمام کالا",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedTextField(
                        value = stockQtyText,
                        onValueChange = { stockQtyText = it },
                        label = {
                            Text(if (editingProduct == null) "موجودی اولیه (تعداد)" else "موجودی فعلی (تعداد)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_stock_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "هشدار عدم موجودی و کمبود کالا",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Switch(
                            checked = stockAlertEnabled,
                            onCheckedChange = { stockAlertEnabled = it },
                            modifier = Modifier.testTag("product_stock_alert_switch"),
                        )
                    }

                    if (stockAlertEnabled) {
                        OutlinedTextField(
                            value = minThresholdText,
                            onValueChange = { minThresholdText = it },
                            label = { Text("حداقل موجودی هشدار (مثلاً ۳ عدد)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_min_stock_input"),
                        )
                    }
                }
            }

            if (previewUsd > 0.0) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "محاسبه خودکار با نرخ دلار ${PersianFormat.formatRial(settings.currentUsdRateRial)}:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "قیمت روز: ${PersianFormat.formatRial(previewRial)} (${PersianFormat.formatToman(previewRial)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "ارزش پایه دلاری: ${PersianFormat.formatUsd(previewUsd)}  •  با +۳٪ رشد دلار: ${PersianFormat.formatRial(previewThreePercentRial)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        name,
                        category,
                        priceInput,
                        isUsdInput,
                        barcode,
                        parsedStock,
                        parsedThreshold,
                        stockAlertEnabled,
                    )
                },
                enabled = !isSaving && name.trim().isNotEmpty() && (parsedNumber ?: 0.0) > 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (editingProduct == null) "ثبت محصول و دریافت کد" else "ذخیره تغییرات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockMovementSheet(
    product: Product,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmitMovement: (movementType: MovementType, quantity: Long, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var movementType by remember(product.id) { mutableStateOf(MovementType.IN) }
    var quantityText by remember(product.id) { mutableStateOf("1") }
    var note by remember(product.id) { mutableStateOf("") }

    val parsedQty = remember(quantityText) {
        PricingCalculator.normalizeDigits(quantityText)
            .replace(",", "")
            .trim()
            .toLongOrNull() ?: 0L
    }

    val projectedStock = remember(product.stockQuantity, movementType, parsedQty) {
        when (movementType) {
            MovementType.IN -> product.stockQuantity + parsedQty.coerceAtLeast(0L)
            MovementType.OUT -> product.stockQuantity - parsedQty.coerceAtLeast(0L)
            MovementType.ADJUST -> parsedQty.coerceAtLeast(0L)
        }
    }
    val isOutInsufficient = movementType == MovementType.OUT && parsedQty > product.stockQuantity

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ثبت ورود و خروج کالا",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "کد ${PersianFormat.formatCode(product.code)} • ${product.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "موجودی: ${PersianFormat.formatCode(product.stockQuantity)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_movement_type_toggle"),
            ) {
                MovementType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = movementType == type,
                        onClick = { movementType = type },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = MovementType.entries.size,
                        ),
                    ) {
                        Text(type.labelFa)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1L, 2L, 5L, 10L, 25L, 50L).forEach { preset ->
                    FilterChip(
                        selected = parsedQty == preset,
                        onClick = { quantityText = preset.toString() },
                        label = { Text("${PersianFormat.formatCode(preset)} عدد") },
                    )
                }
            }

            OutlinedTextField(
                value = quantityText,
                onValueChange = { quantityText = it },
                label = {
                    Text(
                        if (movementType == MovementType.ADJUST) "موجودی جدید انبار (تعداد)"
                        else "تعداد (${movementType.labelFa})"
                    )
                },
                leadingIcon = { Icon(Icons.Filled.SwapVert, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = isOutInsufficient,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_movement_qty_input"),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                label = { Text("توضیح اختیاری (مثلاً فاکتور فروش یا خرید جدید)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                color = if (isOutInsufficient) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isOutInsufficient) {
                        "موجودی فعلی (${PersianFormat.formatCode(product.stockQuantity)} عدد) برای خروج ${PersianFormat.formatCode(parsedQty)} عدد کافی نیست."
                    } else {
                        "موجودی انبار پس از ثبت: ${PersianFormat.formatCode(projectedStock)} عدد"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isOutInsufficient) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(14.dp),
                )
            }

            Button(
                onClick = { onSubmitMovement(movementType, parsedQty, note) },
                enabled = !isSaving && parsedQty > 0L && !isOutInsufficient,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_stock_movement_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ثبت ${movementType.labelFa}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickRateUpdateSheet(
    settings: StoreSettings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onApplyNewRate: (newRateRial: Long, note: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var usePercentMode by remember { mutableStateOf(true) }
    var percentText by remember { mutableStateOf("3") }
    var directRateText by remember { mutableStateOf(settings.currentUsdRateRial.toString()) }
    var note by remember { mutableStateOf("") }

    val computedNewRate = remember(usePercentMode, percentText, directRateText, settings.currentUsdRateRial) {
        if (usePercentMode) {
            val pct = PricingCalculator.normalizeDigits(percentText).replace(",", "").toDoubleOrNull()
            if (pct != null && pct > -99.0 && pct <= 5000.0) {
                PricingCalculator.applyPercentToRate(settings.currentUsdRateRial, pct)
            } else {
                settings.currentUsdRateRial
            }
        } else {
            PricingCalculator.normalizeDigits(directRateText)
                .replace(",", "")
                .replace("_", "")
                .toLongOrNull()
                ?.coerceIn(1L, 1_000_000_000L)
                ?: settings.currentUsdRateRial
        }
    }

    val deltaPercent = PricingCalculator.computeRateChangePercent(
        settings.currentUsdRateRial,
        computedNewRate,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "به‌روزرسانی نرخ روز دلار",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = "نرخ فعلی: ${PersianFormat.formatRial(settings.currentUsdRateRial)} (${PersianFormat.formatToman(settings.currentUsdRateRial)})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = usePercentMode,
                    onClick = { usePercentMode = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("تغییر درصدی (٪)")
                }
                SegmentedButton(
                    selected = !usePercentMode,
                    onClick = { usePercentMode = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("نرخ جدید (ریال)")
                }
            }

            if (usePercentMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("-3", "-1", "1", "2", "3", "5", "10").forEach { pct ->
                        val label = if (pct.startsWith("-")) "${PersianFormat.toPersianDigits(pct)}٪"
                        else "+${PersianFormat.toPersianDigits(pct)}٪"
                        FilterChip(
                            selected = PricingCalculator.normalizeDigits(percentText).trim() == pct,
                            onClick = { percentText = pct },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = { Text("درصد تغییر دلار (مثلاً 3 یا -2.5)") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_rate_percent_input"),
                )
            } else {
                OutlinedTextField(
                    value = directRateText,
                    onValueChange = { directRateText = it },
                    label = { Text("نرخ جدید هر دلار به ریال") },
                    leadingIcon = { Icon(Icons.Filled.AttachMoney, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_rate_rial_input"),
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیح اختیاری (مثلاً نرخ امروز بازار)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "نرخ جدید: ${PersianFormat.formatRial(computedNewRate)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = "تغییر روی کل محصولات: ${PersianFormat.formatPercentDelta(deltaPercent)}  •  معادل ${PersianFormat.formatToman(computedNewRate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            Button(
                onClick = {
                    val autoNote = note.trim().ifBlank {
                        "تغییر ${PersianFormat.formatPercentDelta(deltaPercent)} نرخ دلار"
                    }
                    onApplyNewRate(computedNewRate, autoNote)
                },
                enabled = !isSaving && computedNewRate > 0L,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_quick_rate_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = "اعمال روی تمام محصولات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private const val DEVELOPER_NAME = "گروه نرم‌افزاری Core Tech"
private const val DEVELOPER_PHONE_FA = "۰۹۱۲۳۵۷۲۱۸۸"
private const val DEVELOPER_PHONE_RAW = "09123572188"

private val fullAppFeatures = listOf(
    "کددهی خودکار محصولات از شماره ۱ به بالا و ورود گروهی لیست",
    "تغییر خودکار قیمت ریالی کالاها با نوسان نرخ روز دلار (ریالی یا درصدی)",
    "ثبت چک (پرداختی و دریافتی) همراه با هشدار خودکار سررسید چک",
    "ثبت تعداد ورود و خروج کالا و محاسبه لحظه‌ای موجودی انبار",
    "هشدار عدم موجودی و کمبود کالا با اعلان هوشمند",
    "بارکدخوان واقعی با دوربین گوشی برای جستجو و ثبت سریع کالا",
    "یادآوری در روز و ساعت خاص با اعلان زمان‌بندی‌شده",
    "همگام‌سازی ابری امن با حساب گوگل و کپی لیست قیمت",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppSheet(
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            AboutAppContent(onShowMessage = onShowMessage)
        }
    }
}

@Composable
fun AboutAppContent(
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "معرفی نرم‌افزار و سازنده",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "نسخه کامل",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "سازنده: $DEVELOPER_NAME",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "شماره تماس: $DEVELOPER_PHONE_FA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "امکانات نسخه کامل:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            fullAppFeatures.forEach { feature ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = feature,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        HorizontalDivider()

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "پشتیبانی و سفارشی‌سازی فروشگاه: $DEVELOPER_NAME",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "برای مشاوره، پشتیبانی یا سفارش امکانات اختصاصی تماس بگیرید: $DEVELOPER_PHONE_FA",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val dialIntent = Intent(
                                Intent.ACTION_DIAL,
                                Uri.parse("tel:$DEVELOPER_PHONE_RAW"),
                            )
                            try {
                                context.startActivity(dialIntent)
                            } catch (_: Exception) {
                                onShowMessage("شماره تماس: $DEVELOPER_PHONE_FA")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_developer_button"),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تماس با سازنده", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("شماره تماس سازنده", DEVELOPER_PHONE_RAW))
                            onShowMessage("شماره تماس $DEVELOPER_PHONE_FA کپی شد.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("copy_developer_phone_button"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "کپی شماره تماس", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("کپی شماره")
                    }
                }
            }
        }
    }
}
