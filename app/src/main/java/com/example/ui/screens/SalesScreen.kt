package com.example.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.PersianDateUtils
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.data.model.Product
import com.example.data.model.SaleInvoice
import com.example.data.model.SaleLineItem
import com.example.data.model.SalePaymentMethod
import com.example.pdf.InvoicePdfGenerator
import com.example.ui.theme.RateDownColor
import com.example.ui.theme.RateUpColor
import com.example.ui.viewmodel.StoreDashboardData
import kotlinx.coroutines.launch

@Composable
fun SalesScreen(
    data: StoreDashboardData,
    isSaving: Boolean,
    scannedBarcodeForSale: String?,
    onClearScannedBarcodeForSale: () -> Unit,
    onRequestScanBarcodeForSale: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectPaymentFilter: (SalePaymentMethod?) -> Unit,
    onSaveSale: (
        editingSaleId: String?,
        buyerName: String,
        buyerPhone: String,
        items: List<SaleLineItem>,
        paymentMethod: SalePaymentMethod,
        checkNumber: String,
        checkBankName: String,
        checkDueDateEpochMillis: Long,
        checkDueDateLabel: String,
        checkAlertDaysBefore: Long,
        saleDateEpochMillis: Long,
        note: String,
        deductStock: Boolean,
        onSaved: (SaleInvoice) -> Unit,
    ) -> Unit,
    onDeleteSale: (sale: SaleInvoice, deleteLinkedCheck: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSaleSheet by remember { mutableStateOf(false) }
    var editingSale by remember { mutableStateOf<SaleInvoice?>(null) }
    var previewSale by remember { mutableStateOf<SaleInvoice?>(null) }
    var deletingSale by remember { mutableStateOf<SaleInvoice?>(null) }

    val totalCashSalesRial = remember(data.allSales) {
        data.allSales
            .filter { it.resolvedPaymentMethod() == SalePaymentMethod.CASH }
            .sumOf { it.totalRial }
    }
    val totalCheckSalesRial = remember(data.allSales) {
        data.allSales
            .filter { it.resolvedPaymentMethod() == SalePaymentMethod.CHECK }
            .sumOf { it.totalRial }
    }

    val recentBuyers = remember(data.allSales) {
        data.allSales
            .filter { it.buyerName.isNotBlank() }
            .distinctBy { it.buyerName.trim() }
            .take(6)
            .map { it.buyerName to it.buyerPhone }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "sales_summary") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "فروش نقدی (${PersianFormat.formatCode(data.allSales.count { it.resolvedPaymentMethod() == SalePaymentMethod.CASH }.toLong())} فاکتور)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = PersianFormat.formatRial(totalCashSalesRial),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "فروش چکی (${PersianFormat.formatCode(data.allSales.count { it.resolvedPaymentMethod() == SalePaymentMethod.CHECK }.toLong())} فاکتور)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = PersianFormat.formatRial(totalCheckSalesRial),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            item(key = "sales_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            editingSale = null
                            showSaleSheet = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("add_sale_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت فروش و صدور فاکتور", fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = data.salesSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("جستجو با نام خریدار، شماره موبایل یا شماره فاکتور...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (data.salesSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "پاک کردن جستجو")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sales_search_input"),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = data.salesPaymentFilter == null,
                            onClick = { onSelectPaymentFilter(null) },
                            label = { Text("همه (${PersianFormat.formatCode(data.allSales.size.toLong())})") },
                        )
                        SalePaymentMethod.entries.forEach { method ->
                            val count = data.allSales.count { it.resolvedPaymentMethod() == method }
                            FilterChip(
                                selected = data.salesPaymentFilter == method,
                                onClick = {
                                    onSelectPaymentFilter(
                                        if (data.salesPaymentFilter == method) null else method
                                    )
                                },
                                label = { Text("${method.labelFa} (${PersianFormat.formatCode(count.toLong())})") },
                            )
                        }
                    }
                }
            }

            if (data.filteredSales.isEmpty()) {
                item(key = "empty_sales") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp),
                            )
                            Text(
                                text = if (data.allSales.isEmpty()) "هنوز فروشی ثبت نشده است" else "فاکتوری با این جستجو پیدا نشد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "مشخصات خریدار و کالاها را ثبت کنید؛ تسویه نقدی به نام خریدار ذخیره می‌شود و در تسویه چکی، چک به صورت خودکار در دفتر چک ثبت و یادآوری می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = data.filteredSales,
                    key = { it.id },
                ) { sale ->
                    SaleInvoiceCard(
                        sale = sale,
                        onOpenInvoicePdf = { previewSale = sale },
                        onEdit = {
                            editingSale = sale
                            showSaleSheet = true
                        },
                        onDelete = { deletingSale = sale },
                    )
                }
            }
        }
    }

    if (showSaleSheet) {
        SaleEditorSheet(
            editingSale = editingSale,
            allProducts = data.allProducts,
            recentBuyers = recentBuyers,
            currentUsdRateRial = data.settings.currentUsdRateRial,
            roundingStepRial = data.settings.roundingStepRial,
            isSaving = isSaving,
            scannedBarcodeForSale = scannedBarcodeForSale,
            onClearScannedBarcode = onClearScannedBarcodeForSale,
            onRequestScanBarcode = onRequestScanBarcodeForSale,
            onDismiss = {
                showSaleSheet = false
                editingSale = null
                onClearScannedBarcodeForSale()
            },
            onShowMessage = onShowMessage,
            onSubmit = { buyerName, buyerPhone, items, paymentMethod, checkNumber, checkBankName, checkDueMillis, checkDueLabel, alertDays, saleDateMillis, note, deductStock ->
                onSaveSale(
                    editingSale?.id,
                    buyerName,
                    buyerPhone,
                    items,
                    paymentMethod,
                    checkNumber,
                    checkBankName,
                    checkDueMillis,
                    checkDueLabel,
                    alertDays,
                    saleDateMillis,
                    note,
                    deductStock,
                ) { savedInvoice ->
                    showSaleSheet = false
                    editingSale = null
                    onClearScannedBarcodeForSale()
                    previewSale = savedInvoice
                }
            },
        )
    }

    val activePreview = previewSale
    if (activePreview != null) {
        InvoicePreviewDialog(
            storeName = data.settings.storeName,
            sale = activePreview,
            onDismiss = { previewSale = null },
            onShowMessage = onShowMessage,
        )
    }

    val activeDeleting = deletingSale
    if (activeDeleting != null) {
        DeleteSaleConfirmDialog(
            sale = activeDeleting,
            onDismiss = { deletingSale = null },
            onConfirmDelete = { deleteLinkedCheck ->
                onDeleteSale(activeDeleting, deleteLinkedCheck)
                deletingSale = null
            },
        )
    }
}

@Composable
private fun SaleInvoiceCard(
    sale: SaleInvoice,
    onOpenInvoicePdf: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val method = sale.resolvedPaymentMethod()
    val dateLabel = remember(sale.saleDateEpochMillis) {
        if (sale.saleDateEpochMillis > 0L) {
            PersianDateUtils.toJalaliDateTime(sale.saleDateEpochMillis)
        } else {
            "ثبت جدید"
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sale_card_${sale.invoiceNumber}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "فاکتور #${PersianFormat.formatCode(sale.invoiceNumber)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = if (method == SalePaymentMethod.CHECK) {
                            RateUpColor.copy(alpha = 0.16f)
                        } else {
                            RateDownColor.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = method.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (method == SalePaymentMethod.CHECK) RateUpColor else RateDownColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sale.buyerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (sale.buyerPhone.isNotBlank()) {
                        Text(
                            text = "موبایل: ${PersianFormat.toPersianDigits(sale.buyerPhone)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = PersianFormat.formatRial(sale.totalRial),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = PersianFormat.formatToman(sale.totalRial),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (method == SalePaymentMethod.CHECK) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val bankPart = if (sale.checkBankName.isNotBlank()) " • بانک ${sale.checkBankName}" else ""
                    Text(
                        text = "چک شماره ${PersianFormat.toPersianDigits(sale.checkNumber)}$bankPart • سررسید: ${sale.checkDueDateLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            val itemsPreview = remember(sale.items) {
                val names = sale.items.take(3).joinToString("، ") {
                    "${it.productName} (${PersianFormat.formatCode(it.quantity)})"
                }
                val extra = if (sale.items.size > 3) " و ${PersianFormat.formatCode((sale.items.size - 3).toLong())} قلم دیگر" else ""
                "${PersianFormat.formatCode(sale.items.size.toLong())} قلم کالا: $names$extra"
            }
            Text(
                text = itemsPreview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (sale.note.isNotBlank()) {
                Text(
                    text = "یادداشت: ${sale.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onOpenInvoicePdf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("sale_pdf_${sale.invoiceNumber}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فاکتور و PDF")
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_sale_${sale.invoiceNumber}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "ویرایش فاکتور",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_sale_${sale.invoiceNumber}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف فاکتور",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaleEditorSheet(
    editingSale: SaleInvoice?,
    allProducts: List<Product>,
    recentBuyers: List<Pair<String, String>>,
    currentUsdRateRial: Long,
    roundingStepRial: Long,
    isSaving: Boolean,
    scannedBarcodeForSale: String?,
    onClearScannedBarcode: () -> Unit,
    onRequestScanBarcode: () -> Unit,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSubmit: (
        buyerName: String,
        buyerPhone: String,
        items: List<SaleLineItem>,
        paymentMethod: SalePaymentMethod,
        checkNumber: String,
        checkBankName: String,
        checkDueDateEpochMillis: Long,
        checkDueDateLabel: String,
        alertDaysBefore: Long,
        saleDateEpochMillis: Long,
        note: String,
        deductStock: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var buyerName by remember(editingSale) { mutableStateOf(editingSale?.buyerName ?: "") }
    var buyerPhone by remember(editingSale) { mutableStateOf(editingSale?.buyerPhone ?: "") }
    var lineItems by remember(editingSale) {
        mutableStateOf(editingSale?.items ?: emptyList())
    }
    var paymentMethod by remember(editingSale) {
        mutableStateOf(editingSale?.resolvedPaymentMethod() ?: SalePaymentMethod.CASH)
    }
    var checkNumber by remember(editingSale) { mutableStateOf(editingSale?.checkNumber ?: "") }
    var checkBankName by remember(editingSale) { mutableStateOf(editingSale?.checkBankName ?: "") }
    var checkDueMillis by remember(editingSale) {
        mutableLongStateOf(
            editingSale?.checkDueDateEpochMillis?.takeIf { it > 0L }
                ?: PersianDateUtils.addDaysAtHour(daysFromNow = 15, hourOfDay = 9)
        )
    }
    var alertDaysBefore by remember { mutableLongStateOf(2L) }
    var note by remember(editingSale) { mutableStateOf(editingSale?.note ?: "") }
    var deductStock by remember(editingSale) { mutableStateOf(editingSale == null) }

    var productQuery by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }

    fun addProductToInvoice(product: Product) {
        val livePrice = PricingCalculator.computeRialPrice(
            usdValue = product.usdValue,
            currentUsdRateRial = currentUsdRateRial,
            roundingStepRial = roundingStepRial,
        ).coerceAtLeast(1L)

        val existingIndex = lineItems.indexOfFirst {
            (product.id.isNotBlank() && it.productId == product.id) ||
                (it.productCode == product.code && it.productName == product.name)
        }
        lineItems = if (existingIndex >= 0) {
            lineItems.mapIndexed { idx, item ->
                if (idx == existingIndex) {
                    val newQty = (item.quantity + 1L).coerceAtMost(10_000_000L)
                    item.copy(quantity = newQty, lineTotalRial = newQty * item.unitPriceRial)
                } else item
            }
        } else {
            lineItems + SaleLineItem(
                productId = product.id,
                productCode = product.code,
                productName = product.name,
                quantity = 1L,
                unitPriceRial = livePrice,
                lineTotalRial = livePrice,
            )
        }
    }

    LaunchedEffect(scannedBarcodeForSale) {
        val code = scannedBarcodeForSale?.trim().orEmpty()
        if (code.isNotEmpty()) {
            val matched = allProducts.firstOrNull {
                it.barcode.equals(code, ignoreCase = true) || it.code.toString() == code
            }
            if (matched != null) {
                addProductToInvoice(matched)
                onShowMessage("«${matched.name}» به فاکتور اضافه شد.")
            } else {
                productQuery = code
                onShowMessage("محصولی با بارکد $code پیدا نشد.")
            }
            onClearScannedBarcode()
        }
    }

    val matchingProducts = remember(allProducts, productQuery) {
        val trimmed = productQuery.trim()
        val normalized = PricingCalculator.normalizeDigits(trimmed).removePrefix("#")
        if (trimmed.isEmpty()) {
            allProducts.take(12)
        } else {
            allProducts.filter { p ->
                p.name.contains(trimmed, ignoreCase = true) ||
                    p.code.toString() == normalized ||
                    p.code.toString().contains(normalized) ||
                    (p.barcode.isNotBlank() && p.barcode.contains(normalized, ignoreCase = true))
            }.take(12)
        }
    }

    val invoiceTotalRial = remember(lineItems) {
        lineItems.sumOf { it.lineTotalRial.coerceAtLeast(0L) }
    }
    val checkDueLabel = remember(checkDueMillis) {
        PersianDateUtils.toJalaliFriendlyDate(checkDueMillis)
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingSale == null) "ثبت فروش و صدور فاکتور" else "ویرایش فاکتور #${PersianFormat.formatCode(editingSale.invoiceNumber)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Recent buyers quick selection
            if (editingSale == null && recentBuyers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    recentBuyers.forEach { (name, phone) ->
                        FilterChip(
                            selected = buyerName.trim() == name.trim(),
                            onClick = {
                                buyerName = name
                                buyerPhone = phone
                            },
                            label = { Text(name) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = buyerName,
                onValueChange = { buyerName = it.take(100) },
                label = { Text("نام و نام خانوادگی خریدار") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_buyer_name_input"),
            )

            OutlinedTextField(
                value = buyerPhone,
                onValueChange = { buyerPhone = it.take(30) },
                label = { Text("شماره موبایل خریدار") },
                placeholder = { Text("مثلاً ۰۹۱۲۳۴۵۶۷۸۹") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_buyer_phone_input"),
            )

            HorizontalDivider()

            // Catalog product picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "انتخاب کالاهای فاکتور",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = { showCustomItemDialog = true },
                    modifier = Modifier.testTag("add_custom_sale_item_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ردیف دلخواه")
                }
            }

            OutlinedTextField(
                value = productQuery,
                onValueChange = { productQuery = it },
                placeholder = { Text("جستجوی کالا یا کد یا اسکن بارکد...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = onRequestScanBarcode,
                        modifier = Modifier.testTag("scan_sale_barcode_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "اسکن بارکد کالا",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_product_picker_search"),
            )

            if (matchingProducts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    matchingProducts.forEach { product ->
                        val unitPrice = PricingCalculator.computeRialPrice(
                            usdValue = product.usdValue,
                            currentUsdRateRial = currentUsdRateRial,
                            roundingStepRial = roundingStepRial,
                        )
                        Surface(
                            onClick = { addProductToInvoice(product) },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("pick_sale_product_${product.code}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "${PersianFormat.formatCode(product.code)} • ${product.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${PersianFormat.formatRial(unitPrice)} (${PersianFormat.formatCode(product.stockQuantity)} عدد)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = if (allProducts.isEmpty()) "کالایی در لیست ثبت نشده؛ از «ردیف دلخواه» استفاده کنید." else "کالایی با این نام پیدا نشد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Selected line items
            if (lineItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lineItems.forEachIndexed { index, item ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (item.productCode > 0L) {
                                            "کد ${PersianFormat.formatCode(item.productCode)} • ${item.productName}"
                                        } else {
                                            item.productName
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            lineItems = lineItems.filterIndexed { idx, _ -> idx != index }
                                        },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "حذف ردیف",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (item.quantity > 1L) {
                                                    val nextQty = item.quantity - 1L
                                                    lineItems = lineItems.mapIndexed { idx, it ->
                                                        if (idx == index) {
                                                            it.copy(
                                                                quantity = nextQty,
                                                                lineTotalRial = nextQty * it.unitPriceRial,
                                                            )
                                                        } else it
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "کاهش تعداد")
                                        }
                                        Text(
                                            text = "${PersianFormat.formatCode(item.quantity)} عدد",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        IconButton(
                                            onClick = {
                                                val nextQty = (item.quantity + 1L).coerceAtMost(10_000_000L)
                                                lineItems = lineItems.mapIndexed { idx, it ->
                                                    if (idx == index) {
                                                        it.copy(
                                                            quantity = nextQty,
                                                            lineTotalRial = nextQty * it.unitPriceRial,
                                                        )
                                                    } else it
                                                }
                                            },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "افزایش تعداد")
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "فی: ${PersianFormat.formatRial(item.unitPriceRial)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = PersianFormat.formatRial(item.lineTotalRial),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (editingSale == null && lineItems.any { it.productId.isNotBlank() }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "کسر خودکار تعداد فروخته‌شده از موجودی انبار",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = deductStock,
                        onCheckedChange = { deductStock = it },
                    )
                }
            }

            HorizontalDivider()

            // Payment method section (CASH vs CHECK)
            Text(
                text = "نحوه تسویه حساب",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sale_payment_toggle"),
            ) {
                SalePaymentMethod.entries.forEachIndexed { index, method ->
                    SegmentedButton(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = SalePaymentMethod.entries.size,
                        ),
                    ) {
                        Text(
                            if (method == SalePaymentMethod.CASH) "نقدی" else "چکی (ثبت چک)"
                        )
                    }
                }
            }

            if (paymentMethod == SalePaymentMethod.CASH) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "پرداخت نقدی به نام و شماره موبایل خریدار در تاریخچه فروش ذخیره می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "مشخصات چک دریافتی (ثبت خودکار در دفتر چک)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedTextField(
                            value = checkNumber,
                            onValueChange = { checkNumber = it.take(40) },
                            label = { Text("شماره چک / صیادی") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sale_check_number_input"),
                        )

                        OutlinedTextField(
                            value = checkBankName,
                            onValueChange = { checkBankName = it.take(60) },
                            label = { Text("نام بانک (اختیاری)") },
                            leadingIcon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sale_check_due_button"),
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تاریخ سررسید چک: $checkDueLabel", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(0 to "امروز", 7 to "۷ روز", 15 to "۱۵ روز", 30 to "۱ ماه", 60 to "۲ ماه").forEach { (days, label) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { checkDueMillis = PersianDateUtils.addDaysAtHour(days, 9) },
                                    label = { Text(label) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(0L to "هشدار همان روز", 1L to "۱ روز قبل", 2L to "۲ روز قبل", 3L to "۳ روز قبل").forEach { (days, label) ->
                                FilterChip(
                                    selected = alertDaysBefore == days,
                                    onClick = { alertDaysBefore = days },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("توضیحات فاکتور (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (invoiceTotalRial > 0L) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "جمع کل فاکتور: ${PersianFormat.formatRial(invoiceTotalRial)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "معادل ${PersianFormat.formatToman(invoiceTotalRial)} • ${PersianFormat.formatCode(lineItems.sumOf { it.quantity })} عدد کالا",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                        )
                    }
                }
            }

            val canSubmit = !isSaving &&
                buyerName.trim().isNotEmpty() &&
                lineItems.isNotEmpty() &&
                invoiceTotalRial > 0L &&
                (paymentMethod == SalePaymentMethod.CASH || checkNumber.trim().isNotEmpty())

            Button(
                onClick = {
                    onSubmit(
                        buyerName,
                        buyerPhone,
                        lineItems,
                        paymentMethod,
                        checkNumber,
                        checkBankName,
                        checkDueMillis,
                        checkDueLabel,
                        alertDaysBefore,
                        editingSale?.saleDateEpochMillis?.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        note,
                        deductStock,
                    )
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_sale_button"),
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
                        text = if (editingSale == null) "ثبت فروش و صدور فاکتور" else "ذخیره تغییرات فاکتور",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = PersianDateUtils.localEpochToUtcDatePickerMillis(checkDueMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            checkDueMillis = PersianDateUtils.utcDatePickerMillisToLocalEpoch(utc, hourOfDay = 9)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("تایید")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("انصراف")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCustomItemDialog) {
        CustomSaleItemDialog(
            onDismiss = { showCustomItemDialog = false },
            onAdd = { itemName, qty, unitPrice ->
                val newItem = SaleLineItem(
                    productId = "",
                    productCode = 0L,
                    productName = itemName,
                    quantity = qty,
                    unitPriceRial = unitPrice,
                    lineTotalRial = qty * unitPrice,
                )
                lineItems = lineItems + newItem
                showCustomItemDialog = false
            },
        )
    }
}

@Composable
private fun CustomSaleItemDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, quantity: Long, unitPriceRial: Long) -> Unit,
) {
    var itemName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var unitPriceText by remember { mutableStateOf("") }

    val parsedQty = PricingCalculator.normalizeDigits(qtyText).replace(",", "").trim().toLongOrNull() ?: 0L
    val parsedPrice = PricingCalculator.normalizeDigits(unitPriceText).replace(",", "").trim().toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن ردیف دلخواه", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it.take(120) },
                    label = { Text("نام کالا یا خدمات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("تعداد") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("قیمت واحد (ریال)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(itemName.trim(), parsedQty, parsedPrice) },
                enabled = itemName.trim().isNotEmpty() && parsedQty > 0L && parsedPrice > 0L,
            ) {
                Text("افزودن به فاکتور")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        },
    )
}

@Composable
private fun InvoicePreviewDialog(
    storeName: String,
    sale: SaleInvoice,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { targetUri ->
        if (targetUri != null) {
            scope.launch {
                isWorking = true
                val res = InvoicePdfGenerator.writePdfToUri(context, storeName, sale, targetUri)
                isWorking = false
                res.onSuccess {
                    onShowMessage("فاکتور PDF در مسیر انتخاب‌شده ذخیره شد.")
                }.onFailure { err ->
                    onShowMessage(err.localizedMessage ?: "خطا در ذخیره فایل PDF")
                }
            }
        }
    }

    val method = sale.resolvedPaymentMethod()
    val dateStr = remember(sale.saleDateEpochMillis) {
        PersianDateUtils.toJalaliDateTime(
            sale.saleDateEpochMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = storeName.ifBlank { "فروشگاه من" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "فاکتور فروش شماره ${PersianFormat.formatCode(sale.invoiceNumber)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن پیش‌نمایش")
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "خریدار: ${sale.buyerName}" +
                                if (sale.buyerPhone.isNotBlank()) " • ${PersianFormat.toPersianDigits(sale.buyerPhone)}" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "تاریخ صدور: $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (method == SalePaymentMethod.CHECK) {
                                "تسویه: چکی • شماره چک ${PersianFormat.toPersianDigits(sale.checkNumber)} • سررسید: ${sale.checkDueDateLabel}"
                            } else {
                                "تسویه: نقدی (ذخیره‌شده به نام خریدار)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sale.items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${PersianFormat.formatCode((idx + 1).toLong())}. ${item.productName} × ${PersianFormat.formatCode(item.quantity)}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = PersianFormat.formatRial(item.lineTotalRial),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (idx < sale.items.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "جمع کل قابل پرداخت:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = PersianFormat.formatRial(sale.totalRial),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = PersianFormat.formatToman(sale.totalRial),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                if (sale.note.isNotBlank()) {
                    Text(
                        text = "توضیحات: ${sale.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            scope.launch {
                                isWorking = true
                                val res = InvoicePdfGenerator.savePdfToDownloads(context, storeName, sale)
                                isWorking = false
                                res.onSuccess {
                                    onShowMessage("فاکتور PDF در پوشه Downloads/Nerkhyar ذخیره شد.")
                                }.onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: "خطا در ذخیره PDF")
                                }
                            }
                        } else {
                            createPdfLauncher.launch(InvoicePdfGenerator.suggestedFileName(sale))
                        }
                    },
                    enabled = !isWorking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_invoice_pdf_button"),
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ذخیره فایل PDF فاکتور", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isWorking = true
                                val res = InvoicePdfGenerator.createShareablePdfUri(context, storeName, sale)
                                isWorking = false
                                res.onSuccess { uri ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            "فاکتور شماره ${sale.invoiceNumber} - ${sale.buyerName}",
                                        )
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "ارسال فایل PDF فاکتور")
                                        )
                                    }.onFailure {
                                        onShowMessage("برنامه‌ای برای اشتراک‌گذاری یافت نشد.")
                                    }
                                }.onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: "خطا در ساخت فایل PDF")
                                }
                            }
                        },
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_invoice_pdf_button"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اشتراک‌گذاری PDF")
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isWorking = true
                                val res = InvoicePdfGenerator.createShareablePdfUri(context, storeName, sale)
                                isWorking = false
                                res.onSuccess { uri ->
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(viewIntent)
                                    }.onFailure {
                                        onShowMessage("برنامه نمایش PDF روی گوشی یافت نشد؛ از دکمه ذخیره یا اشتراک استفاده کنید.")
                                    }
                                }.onFailure { err ->
                                    onShowMessage(err.localizedMessage ?: "خطا در باز کردن PDF")
                                }
                            }
                        },
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("باز کردن PDF")
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteSaleConfirmDialog(
    sale: SaleInvoice,
    onDismiss: () -> Unit,
    onConfirmDelete: (deleteLinkedCheck: Boolean) -> Unit,
) {
    val hasLinkedCheck = sale.resolvedPaymentMethod() == SalePaymentMethod.CHECK && sale.linkedCheckId.isNotBlank()
    var deleteCheckAlso by remember(sale.id) { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "حذف فاکتور #${PersianFormat.formatCode(sale.invoiceNumber)}",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("آیا از حذف فاکتور خریدار «${sale.buyerName}» مطمئن هستید؟")
                if (hasLinkedCheck) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = deleteCheckAlso,
                            onCheckedChange = { deleteCheckAlso = it },
                        )
                        Text(
                            text = "چک ثبت‌شده مرتبط (شماره ${PersianFormat.toPersianDigits(sale.checkNumber)}) نیز از دفتر چک‌ها حذف شود",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDelete(hasLinkedCheck && deleteCheckAlso) },
            ) {
                Text("حذف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        },
    )
}
