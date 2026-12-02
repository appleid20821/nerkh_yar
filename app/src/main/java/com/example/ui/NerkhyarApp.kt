package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.model.PersianFormat
import com.example.data.model.Product
import com.example.data.remote.StoreRepository
import com.example.notifications.AlertNotificationManager
import com.example.ui.components.AboutAppSheet
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.ProductEditorSheet
import com.example.ui.components.QuickRateUpdateSheet
import com.example.ui.components.StockMovementSheet
import com.example.ui.screens.BulkAndSettingsScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ChecksAndRemindersScreen
import com.example.ui.screens.RateControlScreen
import com.example.ui.screens.SalesScreen
import com.example.ui.theme.SeasonTheme
import com.example.ui.viewmodel.StoreDashboardData
import com.example.ui.viewmodel.StoreViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_CATALOG = "catalog"
const val ROUTE_SALES = "sales"
const val ROUTE_RATE = "rate"
const val ROUTE_CHECKS = "checks"
const val ROUTE_TOOLS = "tools"

private enum class StoreTab(
    val route: String,
    val labelFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CATALOG(ROUTE_CATALOG, "کالا", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    SALES(ROUTE_SALES, "فروش", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    RATE(ROUTE_RATE, "دلار", Icons.Filled.CurrencyExchange, Icons.Outlined.CurrencyExchange),
    CHECKS(ROUTE_CHECKS, "چک‌ها", Icons.AutoMirrored.Filled.EventNote, Icons.AutoMirrored.Outlined.EventNote),
    TOOLS(ROUTE_TOOLS, "تنظیمات", Icons.AutoMirrored.Filled.PlaylistAdd, Icons.AutoMirrored.Outlined.PlaylistAdd),
}

private enum class BarcodeScanTarget {
    SEARCH_CATALOG,
    FILL_PRODUCT_EDITOR,
    ADD_TO_SALE,
}

@Composable
fun NerkhyarStoreShell(
    currentUserId: String,
    userEmail: String?,
    selectedSeason: SeasonTheme,
    onSelectSeason: (SeasonTheme) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(StoreRepository(db), currentUserId)
            }
        },
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(StoreTab.CATALOG) }

    var showProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var prefillBarcode by remember { mutableStateOf<String?>(null) }
    var scannedBarcodeForEditor by remember { mutableStateOf<String?>(null) }

    var stockMovementProduct by remember { mutableStateOf<Product?>(null) }
    var barcodeScanTarget by remember { mutableStateOf<BarcodeScanTarget?>(null) }
    var scannedBarcodeForSale by remember { mutableStateOf<String?>(null) }

    var showQuickRateSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    var requestedNotificationOnce by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        AlertNotificationManager.ensureChannel(context)
    }

    LaunchedEffect(Unit) {
        AlertNotificationManager.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AlertNotificationManager.hasNotificationPermission(context) &&
            !requestedNotificationOnce
        ) {
            requestedNotificationOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Schedule / sync OS alerts for checks, reminders, and out-of-stock/low-stock items
    val successData = (dashboardState as? UiState.Success<StoreDashboardData>)?.data
    LaunchedEffect(
        successData?.checks,
        successData?.reminders,
        successData?.outOfStockProducts,
        successData?.lowStockProducts,
    ) {
        val data = successData ?: return@LaunchedEffect
        data.checks.forEach { chk ->
            AlertNotificationManager.scheduleCheckDueAlert(context, chk)
        }
        data.reminders.forEach { rem ->
            AlertNotificationManager.scheduleReminderAlert(context, rem)
        }
        AlertNotificationManager.notifyStockAlertsIfNeeded(context, data.allProducts)
    }

    if (activeTab != StoreTab.CATALOG) {
        BackHandler {
            activeTab = StoreTab.CATALOG
        }
    }

    val checksBadgeCount = (successData?.dueAlertChecks?.size ?: 0) + (successData?.dueReminders?.size ?: 0)
    val catalogBadgeCount = (successData?.outOfStockProducts?.size ?: 0) + (successData?.lowStockProducts?.size ?: 0)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = NavigationBarDefaults.windowInsets,
                    ) {
                        StoreTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val badgeCount = when (tab) {
                                StoreTab.CATALOG -> catalogBadgeCount
                                StoreTab.CHECKS -> checksBadgeCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge {
                                                    Text(PersianFormat.formatCode(badgeCount.toLong()))
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelFa,
                                        )
                                    }
                                },
                                label = { Text(tab.labelFa) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (activeTab == StoreTab.CATALOG && dashboardState is UiState.Success) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingProduct = null
                            prefillBarcode = null
                            scannedBarcodeForEditor = null
                            showProductSheet = true
                        },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("افزودن محصول", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("add_product_fab"),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        StoreTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val badgeCount = when (tab) {
                                StoreTab.CATALOG -> catalogBadgeCount
                                StoreTab.CHECKS -> checksBadgeCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge {
                                                    Text(PersianFormat.formatCode(badgeCount.toLong()))
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelFa,
                                        )
                                    }
                                },
                                label = { Text(tab.labelFa) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = dashboardState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "در حال بارگذاری اطلاعات فروشگاه...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "خطا در ارتباط با پایگاه داده",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Button(
                                    onClick = {
                                        signOut(credentialManager, scope)
                                    }
                                ) {
                                    Text("تغییر حساب کاربری")
                                }
                            }
                        }

                        is UiState.Success<StoreDashboardData> -> {
                            val data = state.data
                            when (activeTab) {
                                StoreTab.CATALOG -> {
                                    CatalogScreen(
                                        data = data,
                                        onSearchChange = viewModel::onSearchQueryChange,
                                        onSelectCategory = viewModel::onCategorySelected,
                                        onSelectSort = viewModel::onSortOptionSelected,
                                        onOpenQuickRateSheet = { showQuickRateSheet = true },
                                        onOpenAddProduct = {
                                            editingProduct = null
                                            prefillBarcode = null
                                            scannedBarcodeForEditor = null
                                            showProductSheet = true
                                        },
                                        onOpenAddProductWithBarcode = { codeOrQuery ->
                                            editingProduct = null
                                            prefillBarcode = codeOrQuery
                                            scannedBarcodeForEditor = codeOrQuery
                                            showProductSheet = true
                                        },
                                        onOpenEditProduct = { product ->
                                            editingProduct = product
                                            prefillBarcode = null
                                            scannedBarcodeForEditor = null
                                            showProductSheet = true
                                        },
                                        onOpenStockMovement = { product ->
                                            stockMovementProduct = product
                                        },
                                        onOpenBarcodeSearchScanner = {
                                            barcodeScanTarget = BarcodeScanTarget.SEARCH_CATALOG
                                        },
                                        onDeleteProduct = viewModel::deleteProduct,
                                        onNavigateToBulkImport = { activeTab = StoreTab.TOOLS },
                                        onNavigateToChecks = { activeTab = StoreTab.CHECKS },
                                        onOpenAboutApp = { showAboutSheet = true },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )
                                }

                                StoreTab.SALES -> {
                                    SalesScreen(
                                        data = data,
                                        isSaving = isMutating,
                                        scannedBarcodeForSale = scannedBarcodeForSale,
                                        onClearScannedBarcodeForSale = { scannedBarcodeForSale = null },
                                        onRequestScanBarcodeForSale = {
                                            barcodeScanTarget = BarcodeScanTarget.ADD_TO_SALE
                                        },
                                        onSearchChange = viewModel::onSalesSearchQueryChange,
                                        onSelectPaymentFilter = viewModel::onSalesPaymentFilterSelected,
                                        onSaveSale = { editId, buyerName, buyerPhone, items, paymentMethod, checkNumber, checkBankName, checkDueMillis, checkDueLabel, alertDays, saleDateMillis, note, deductStock, onSaved ->
                                            viewModel.saveSale(
                                                editingSaleId = editId,
                                                buyerName = buyerName,
                                                buyerPhone = buyerPhone,
                                                items = items,
                                                paymentMethod = paymentMethod,
                                                checkNumber = checkNumber,
                                                checkBankName = checkBankName,
                                                checkDueDateEpochMillis = checkDueMillis,
                                                checkDueDateLabel = checkDueLabel,
                                                checkAlertDaysBefore = alertDays,
                                                saleDateEpochMillis = saleDateMillis,
                                                note = note,
                                                deductStock = deductStock,
                                                onSaved = onSaved,
                                            )
                                        },
                                        onDeleteSale = { sale, deleteCheck ->
                                            viewModel.deleteSale(
                                                sale = sale,
                                                deleteLinkedCheck = deleteCheck,
                                                onDeletedCheckId = { deletedCheckId ->
                                                    AlertNotificationManager.cancelCheckWork(context, deletedCheckId)
                                                },
                                            )
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                    )
                                }

                                StoreTab.RATE -> {
                                    RateControlScreen(
                                        data = data,
                                        isSaving = isMutating,
                                        onApplyNewRate = { newRate, note ->
                                            viewModel.applyNewUsdRate(newRate, note)
                                        },
                                        onDeleteHistory = viewModel::deleteHistoryEntry,
                                    )
                                }

                                StoreTab.CHECKS -> {
                                    ChecksAndRemindersScreen(
                                        data = data,
                                        isSaving = isMutating,
                                        onSaveCheck = { editId, num, type, party, bank, amount, dueMillis, dueLabel, status, alertDays, note ->
                                            viewModel.saveCheck(
                                                editingCheckId = editId,
                                                checkNumber = num,
                                                checkType = type,
                                                partyName = party,
                                                bankName = bank,
                                                amountRial = amount,
                                                dueDateEpochMillis = dueMillis,
                                                dueDateLabel = dueLabel,
                                                status = status,
                                                alertDaysBefore = alertDays,
                                                note = note,
                                            )
                                        },
                                        onUpdateCheckStatus = viewModel::updateCheckStatus,
                                        onDeleteCheck = { chk ->
                                            viewModel.deleteCheck(chk) { deletedId ->
                                                AlertNotificationManager.cancelCheckWork(context, deletedId)
                                            }
                                        },
                                        onSaveReminder = { editId, title, note, remindMillis, completed ->
                                            viewModel.saveReminder(
                                                editingReminderId = editId,
                                                title = title,
                                                note = note,
                                                remindAtEpochMillis = remindMillis,
                                                completed = completed,
                                            )
                                        },
                                        onToggleReminderCompleted = viewModel::toggleReminderCompleted,
                                        onDeleteReminder = { rem ->
                                            viewModel.deleteReminder(rem) { deletedId ->
                                                AlertNotificationManager.cancelReminderWork(context, deletedId)
                                            }
                                        },
                                    )
                                }

                                StoreTab.TOOLS -> {
                                    BulkAndSettingsScreen(
                                        data = data,
                                        userEmail = userEmail,
                                        selectedSeason = selectedSeason,
                                        onSelectSeason = onSelectSeason,
                                        isSaving = isMutating,
                                        onBulkImport = { raw, unit, cat ->
                                            viewModel.importBulkProducts(
                                                rawText = raw,
                                                unit = unit,
                                                defaultCategory = cat,
                                                currentUsdRateRial = data.settings.currentUsdRateRial,
                                                onSuccess = {
                                                    activeTab = StoreTab.CATALOG
                                                },
                                            )
                                        },
                                        onSaveSettings = { name, step ->
                                            viewModel.updateStorePreferences(name, step)
                                        },
                                        onDeleteStockMovement = viewModel::deleteStockMovement,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onSignOut = {
                                            signOut(credentialManager, scope)
                                        },
                                    )
                                }
                            }

                            if (showProductSheet) {
                                ProductEditorSheet(
                                    editingProduct = editingProduct,
                                    prefillBarcode = prefillBarcode,
                                    scannedBarcodeOverride = scannedBarcodeForEditor,
                                    settings = data.settings,
                                    isSaving = isMutating,
                                    onRequestScanBarcode = {
                                        barcodeScanTarget = BarcodeScanTarget.FILL_PRODUCT_EDITOR
                                    },
                                    onDismiss = {
                                        showProductSheet = false
                                        editingProduct = null
                                        prefillBarcode = null
                                        scannedBarcodeForEditor = null
                                    },
                                    onSubmit = { name, category, priceInput, isUsdInput, barcode, stockQty, minThreshold, alertEnabled ->
                                        val target = editingProduct
                                        if (target == null) {
                                            viewModel.addSingleProduct(
                                                name = name,
                                                category = category,
                                                priceInput = priceInput,
                                                isUsdInput = isUsdInput,
                                                currentUsdRateRial = data.settings.currentUsdRateRial,
                                                barcode = barcode,
                                                stockQuantity = stockQty,
                                                minStockThreshold = minThreshold,
                                                stockAlertEnabled = alertEnabled,
                                                onSuccess = {
                                                    showProductSheet = false
                                                    prefillBarcode = null
                                                    scannedBarcodeForEditor = null
                                                },
                                            )
                                        } else {
                                            viewModel.updateExistingProduct(
                                                productId = target.id,
                                                name = name,
                                                category = category,
                                                priceInput = priceInput,
                                                isUsdInput = isUsdInput,
                                                currentUsdRateRial = data.settings.currentUsdRateRial,
                                                barcode = barcode,
                                                stockQuantity = stockQty,
                                                minStockThreshold = minThreshold,
                                                stockAlertEnabled = alertEnabled,
                                                onSuccess = {
                                                    showProductSheet = false
                                                    editingProduct = null
                                                    prefillBarcode = null
                                                    scannedBarcodeForEditor = null
                                                },
                                            )
                                        }
                                    },
                                )
                            }

                            val activeStockProduct = stockMovementProduct?.let { selected ->
                                data.allProducts.firstOrNull { it.id == selected.id } ?: selected
                            }
                            if (activeStockProduct != null) {
                                StockMovementSheet(
                                    product = activeStockProduct,
                                    isSaving = isMutating,
                                    onDismiss = { stockMovementProduct = null },
                                    onSubmitMovement = { mvType, qty, note ->
                                        viewModel.recordStockMovement(
                                            product = activeStockProduct,
                                            movementType = mvType,
                                            quantity = qty,
                                            note = note,
                                            onSuccess = { stockMovementProduct = null },
                                        )
                                    },
                                )
                            }

                            if (barcodeScanTarget != null) {
                                val targetMode = barcodeScanTarget!!
                                BarcodeScannerDialog(
                                    title = when (targetMode) {
                                        BarcodeScanTarget.SEARCH_CATALOG -> "اسکن بارکد برای جستجو"
                                        BarcodeScanTarget.FILL_PRODUCT_EDITOR -> "اسکن بارکد برای محصول"
                                        BarcodeScanTarget.ADD_TO_SALE -> "اسکن بارکد برای افزودن به فاکتور"
                                    },
                                    onBarcodeScanned = { scannedCode ->
                                        barcodeScanTarget = null
                                        when (targetMode) {
                                            BarcodeScanTarget.FILL_PRODUCT_EDITOR -> {
                                                scannedBarcodeForEditor = scannedCode
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("بارکد اسکن شد: $scannedCode")
                                                }
                                            }
                                            BarcodeScanTarget.ADD_TO_SALE -> {
                                                scannedBarcodeForSale = scannedCode
                                            }
                                            BarcodeScanTarget.SEARCH_CATALOG -> {
                                                viewModel.onSearchQueryChange(scannedCode)
                                                val matched = data.allProducts.firstOrNull {
                                                    it.barcode.equals(scannedCode, ignoreCase = true) ||
                                                        it.code.toString() == scannedCode
                                                }
                                                scope.launch {
                                                    if (matched != null) {
                                                        snackbarHostState.showSnackbar(
                                                            "پیدا شد: ${matched.name} (کد ${PersianFormat.formatCode(matched.code)})"
                                                        )
                                                    } else {
                                                        snackbarHostState.showSnackbar(
                                                            "بارکد $scannedCode ثبت نشده؛ می‌توانید محصول جدید بسازید."
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onDismiss = { barcodeScanTarget = null },
                                )
                            }

                            if (showQuickRateSheet) {
                                QuickRateUpdateSheet(
                                    settings = data.settings,
                                    isSaving = isMutating,
                                    onDismiss = { showQuickRateSheet = false },
                                    onApplyNewRate = { newRate, note ->
                                        viewModel.applyNewUsdRate(
                                            newRateRial = newRate,
                                            note = note,
                                            onSuccess = { showQuickRateSheet = false },
                                        )
                                    },
                                )
                            }

                            if (showAboutSheet) {
                                AboutAppSheet(
                                    onDismiss = { showAboutSheet = false },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
