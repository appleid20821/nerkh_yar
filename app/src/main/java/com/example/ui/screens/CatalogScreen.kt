package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PersianFormat
import com.example.data.model.PricingCalculator
import com.example.data.model.Product
import com.example.data.model.ProductSortOption
import com.example.ui.theme.NerkhyarTheme
import com.example.ui.theme.RateDownColor
import com.example.ui.theme.RateUpColor
import com.example.ui.viewmodel.StoreDashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogScreen(
    data: StoreDashboardData,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectSort: (ProductSortOption) -> Unit,
    onOpenQuickRateSheet: () -> Unit,
    onOpenAddProduct: () -> Unit,
    onOpenAddProductWithBarcode: (String) -> Unit,
    onOpenEditProduct: (Product) -> Unit,
    onOpenStockMovement: (Product) -> Unit,
    onOpenBarcodeSearchScanner: () -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onNavigateToBulkImport: () -> Unit,
    onNavigateToChecks: () -> Unit,
    onOpenAboutApp: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val seasonal = NerkhyarTheme.seasonalColors
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var productPendingDelete by remember { mutableStateOf<Product?>(null) }
    var stockAlertFilterOnly by remember { mutableStateOf(false) }

    val displayedProducts = remember(data.filteredProducts, stockAlertFilterOnly) {
        if (stockAlertFilterOnly) data.filteredProducts.filter { it.hasAnyStockAlert() }
        else data.filteredProducts
    }

    val rateDeltaPct = remember(data.settings.currentUsdRateRial, data.settings.previousUsdRateRial) {
        PricingCalculator.computeRateChangePercent(
            data.settings.previousUsdRateRial,
            data.settings.currentUsdRateRial,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Daily USD-to-IRR Hero Card
            item(key = "hero_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(seasonal.heroStart, seasonal.heroEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = data.settings.storeName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Text(
                                    text = "نرخ امروز هر ۱ دلار",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = seasonal.heroAccent,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "کد بعدی: #${PersianFormat.formatCode(data.settings.nextProductCode)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onOpenAboutApp,
                                    modifier = Modifier.testTag("about_app_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "درباره سازنده و امکانات",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = PersianFormat.formatRial(data.settings.currentUsdRateRial),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "معادل ${PersianFormat.formatToman(data.settings.currentUsdRateRial)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }

                            if (kotlin.math.abs(rateDeltaPct) > 0.005) {
                                val badgeBg = if (rateDeltaPct > 0) RateUpColor else RateDownColor
                                Surface(
                                    color = badgeBg,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "${PersianFormat.formatPercentDelta(rateDeltaPct)} نسبت به قبل",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onOpenQuickRateSheet,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = seasonal.heroAccent,
                                    contentColor = seasonal.onHeroAccent,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_change_rate_button"),
                            ) {
                                Icon(
                                    Icons.Filled.CurrencyExchange,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تغییر نرخ دلار",
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            if (data.allProducts.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        copyCatalogToClipboard(context, data)
                                        onShowMessage("لیست کد و قیمت روز در حافظه کپی شد.")
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color.White,
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        Color.White.copy(alpha = 0.4f),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("copy_price_list_button"),
                                ) {
                                    Icon(
                                        Icons.Filled.ContentCopy,
                                        contentDescription = "کپی لیست قیمت",
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("کپی لیست")
                                }
                            }
                        }
                    }
                }
            }

            // 1.5 Active Alerts Banner (Out-of-stock, Low stock, Due checks, Due reminders)
            if (data.totalActiveAlertsCount > 0) {
                item(key = "active_alerts_card") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_alerts_banner"),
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
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = "هشدارهای فعال فروشگاه (${PersianFormat.formatCode(data.totalActiveAlertsCount.toLong())} مورد)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (data.outOfStockProducts.isNotEmpty() || data.lowStockProducts.isNotEmpty()) {
                                    val stockCount = data.outOfStockProducts.size + data.lowStockProducts.size
                                    FilterChip(
                                        selected = stockAlertFilterOnly,
                                        onClick = { stockAlertFilterOnly = !stockAlertFilterOnly },
                                        label = {
                                            Text("اتمام/کمبود موجودی (${PersianFormat.formatCode(stockCount.toLong())})")
                                        },
                                    )
                                }
                                if (data.dueAlertChecks.isNotEmpty()) {
                                    FilterChip(
                                        selected = false,
                                        onClick = onNavigateToChecks,
                                        label = {
                                            Text("چک در آستانه سررسید (${PersianFormat.formatCode(data.dueAlertChecks.size.toLong())})")
                                        },
                                    )
                                }
                                if (data.dueReminders.isNotEmpty()) {
                                    FilterChip(
                                        selected = false,
                                        onClick = onNavigateToChecks,
                                        label = {
                                            Text("یادآور امروز (${PersianFormat.formatCode(data.dueReminders.size.toLong())})")
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Search (with Camera Barcode Scanner), Category & Sort Controls
            item(key = "search_filter_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = data.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("جستجو با کد، نام یا بارکد...") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (data.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchChange("") }) {
                                            Icon(Icons.Filled.Clear, contentDescription = "پاک کردن جستجو")
                                        }
                                    }
                                    IconButton(
                                        onClick = onOpenBarcodeSearchScanner,
                                        modifier = Modifier.testTag("scan_search_barcode_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCodeScanner,
                                            contentDescription = "اسکن بارکد با دوربین",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_products_input"),
                        )

                        Box {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { sortMenuExpanded = true }
                                    .testTag("sort_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "مرتب‌سازی",
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                ProductSortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.labelFa) },
                                        onClick = {
                                            onSelectSort(option)
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (data.allProducts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = data.selectedCategory == null && !stockAlertFilterOnly,
                                onClick = {
                                    onSelectCategory(null)
                                    stockAlertFilterOnly = false
                                },
                                label = {
                                    Text("همه (${PersianFormat.formatCode(data.allProducts.size.toLong())})")
                                },
                            )
                            val lowCount = data.outOfStockProducts.size + data.lowStockProducts.size
                            if (lowCount > 0) {
                                FilterChip(
                                    selected = stockAlertFilterOnly,
                                    onClick = { stockAlertFilterOnly = !stockAlertFilterOnly },
                                    label = {
                                        Text("نیاز به شارژ (${PersianFormat.formatCode(lowCount.toLong())})")
                                    },
                                )
                            }
                            data.categories.forEach { cat ->
                                FilterChip(
                                    selected = data.selectedCategory == cat,
                                    onClick = {
                                        onSelectCategory(if (data.selectedCategory == cat) null else cat)
                                    },
                                    label = { Text(cat) },
                                )
                            }
                        }
                    }
                }
            }

            // 3. Empty State or Product List
            if (data.allProducts.isEmpty()) {
                item(key = "empty_catalog") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_store_banner_1796192728660),
                                contentDescription = "تصویر فهرست خالی فروشگاه",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Text(
                                text = "فهرست محصولات فروشگاه خالی است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "محصولات خود را با بارکد و موجودی انبار ثبت کنید. برنامه از کد ۱ کددهی می‌کند و با تغییر نرخ دلار، قیمت همه کالاها خودکار به‌روز می‌شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onOpenAddProduct,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("empty_add_product_button"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("افزودن محصول")
                                }
                                OutlinedButton(
                                    onClick = onNavigateToBulkImport,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("empty_bulk_import_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ورود گروهی لیست")
                                }
                            }
                        }
                    }
                }
            } else if (displayedProducts.isEmpty()) {
                item(key = "no_search_results") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "محصولی با این جستجو پیدا نشد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (data.searchQuery.isNotBlank()) {
                                Button(
                                    onClick = { onOpenAddProductWithBarcode(data.searchQuery.trim()) },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ثبت کالای جدید با «${data.searchQuery.trim()}»")
                                }
                            }
                            TextButton(onClick = {
                                onSearchChange("")
                                onSelectCategory(null)
                                stockAlertFilterOnly = false
                            }) {
                                Text("نمایش همه محصولات")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = displayedProducts,
                    key = { it.id.ifBlank { it.code.toString() } },
                ) { product ->
                    val currentRial = PricingCalculator.computeRialPrice(
                        usdValue = product.usdValue,
                        currentUsdRateRial = data.settings.currentUsdRateRial,
                        roundingStepRial = data.settings.roundingStepRial,
                    )
                    val changeVsInitial = if (product.initialPriceRial > 0L) {
                        PricingCalculator.computeRateChangePercent(product.initialPriceRial, currentRial)
                    } else 0.0

                    ProductItemCard(
                        product = product,
                        currentPriceRial = currentRial,
                        changeVsInitialPct = changeVsInitial,
                        onEdit = { onOpenEditProduct(product) },
                        onStockMove = { onOpenStockMovement(product) },
                        onDelete = { productPendingDelete = product },
                    )
                }
            }
        }
    }

    if (productPendingDelete != null) {
        val target = productPendingDelete!!
        AlertDialog(
            onDismissRequest = { productPendingDelete = null },
            title = { Text("حذف محصول کد ${PersianFormat.formatCode(target.code)}") },
            text = { Text("آیا از حذف «${target.name}» از فهرست فروشگاه مطمئن هستید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(target)
                        productPendingDelete = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { productPendingDelete = null }) {
                    Text("انصراف")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductItemCard(
    product: Product,
    currentPriceRial: Long,
    changeVsInitialPct: Double,
    onEdit: () -> Unit,
    onStockMove: () -> Unit,
    onDelete: () -> Unit,
) {
    val isOut = product.isOutOfStockAlertActive()
    val isLow = product.isLowStockAlertActive()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("product_card_${product.code}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(width = 56.dp, height = 56.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "کد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        )
                        Text(
                            text = PersianFormat.formatCode(product.code),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = product.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = PersianFormat.formatRial(currentPriceRial),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = PersianFormat.formatToman(currentPriceRial),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = PersianFormat.formatUsd(product.usdValue),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (kotlin.math.abs(changeVsInitialPct) > 0.05) {
                            val deltaColor = if (changeVsInitialPct > 0) RateUpColor else RateDownColor
                            Text(
                                text = "(${PersianFormat.formatPercentDelta(changeVsInitialPct)})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = deltaColor,
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_product_${product.code}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "ویرایش محصول",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_product_${product.code}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف محصول",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Stock, Barcode & Quick IN/OUT Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val stockBg = when {
                        isOut -> MaterialTheme.colorScheme.errorContainer
                        isLow -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val stockFg = when {
                        isOut -> MaterialTheme.colorScheme.onErrorContainer
                        isLow -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val stockText = when {
                        isOut -> "ناموجود (۰)"
                        isLow -> "کم‌موجود: ${PersianFormat.formatCode(product.stockQuantity)} عدد"
                        else -> "موجودی: ${PersianFormat.formatCode(product.stockQuantity)} عدد"
                    }
                    Surface(
                        color = stockBg,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = if (isOut || isLow) Icons.Filled.WarningAmber else Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = stockFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stockText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = stockFg,
                            )
                        }
                    }

                    if (product.barcode.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = product.barcode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onStockMove,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("stock_move_${product.code}"),
                ) {
                    Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ورود / خروج", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun copyCatalogToClipboard(context: Context, data: StoreDashboardData) {
    val sb = StringBuilder()
    sb.appendLine("${data.settings.storeName} — نرخ دلار: ${PersianFormat.formatRial(data.settings.currentUsdRateRial)}")
    sb.appendLine("--------------------")
    data.allProducts.sortedBy { it.code }.forEach { product ->
        val price = PricingCalculator.computeRialPrice(
            usdValue = product.usdValue,
            currentUsdRateRial = data.settings.currentUsdRateRial,
            roundingStepRial = data.settings.roundingStepRial,
        )
        sb.appendLine(
            "کد ${PersianFormat.formatCode(product.code)} | ${product.name} | ${PersianFormat.formatRial(price)} | موجودی: ${PersianFormat.formatCode(product.stockQuantity)}"
        )
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("لیست قیمت فروشگاه", sb.toString()))
}
